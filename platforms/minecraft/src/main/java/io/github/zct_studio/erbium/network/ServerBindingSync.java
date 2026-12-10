// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.network;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import io.github.zct_studio.erbium.core.BindingProtocol;
import io.github.zct_studio.erbium.core.RemoteBindings;
import io.github.zct_studio.erbium.core.RemoteBindings.Definition;
import io.github.zct_studio.erbium.core.ServerBindingConfig;
import io.github.zct_studio.erbium.core.ServerBindingStore;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.minecraft.locale.Language;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
//? if mc >= 1.20.2
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.ConfigurationTask;
//? end
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

//? if mc >= 1.20.2
public final class ServerBindingSync implements ConfigurationTask {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Type TYPE = new Type("erbium:bindings");
//? else
//?~ public final class ServerBindingSync {
//?~     private static final Logger LOGGER = LogUtils.getLogger();
//? end
    private static final Map<Connection, ServerBindingSync> SESSIONS = new WeakHashMap<>();
    private static final Map<MinecraftServer, ServerBindingConfig> CONFIGS = new WeakHashMap<>();
    private record TranslationKey(List<Definition> definitions, String language) {}
    private static final Map<TranslationKey, byte[]> TRANSLATED = new java.util.LinkedHashMap<>(16, 0.75f, true);
    private static final int MAX_CACHED_TRANSLATIONS = 16;

    private static final java.util.concurrent.Executor TRANSLATION_WORK = new java.util.concurrent.ThreadPoolExecutor(
        2, 2, 0, TimeUnit.SECONDS, new java.util.concurrent.ArrayBlockingQueue<>(64), task -> {
            var thread = new Thread(task, "Erbium server binding preparation");
            thread.setDaemon(true);
            return thread;
        });
    private final java.lang.ref.WeakReference<MinecraftServer> server;
    private final java.lang.ref.WeakReference<Connection> connection;
    private final List<Definition> definitions;
    private final BindingProtocol.Callbacks callbacks;
    private final int cooldown;
    private final BindingProtocol.DefinitionSet fullDefinitions;
    private final BindingProtocol.DefinitionSet legacyDefinitions;
    private BindingProtocol.DefinitionSet selectedDefinitions;
    private long deadline;
    private long lastRefresh = System.nanoTime();
    private boolean helloAcknowledged;
    private boolean playHandshake;
    private boolean retryInPlay;
    private boolean answered;
    private volatile boolean done;
    private boolean ready;
    private long delivery;
    private java.util.Set<String> enabledBindings = java.util.Set.of();
    private UUID playerId;

    private ServerBindingSync(MinecraftServer server, Connection connection, List<Definition> definitions, int cooldown) {
        this.server = new java.lang.ref.WeakReference<>(server);
        this.connection = new java.lang.ref.WeakReference<>(connection);
        this.definitions = List.copyOf(definitions);
        this.cooldown = cooldown;
        fullDefinitions = new BindingProtocol.DefinitionSet(this.definitions);
        legacyDefinitions = fullDefinitions.forLegacyClient();
        selectedDefinitions = legacyDefinitions;
        callbacks = new BindingProtocol.Callbacks(definitions);
        //? if mc < 1.20.2
//?~         playHandshake = true;
        //? end
    }

    public static ServerBindingSync open(MinecraftServer server, Connection connection) {
        synchronized (SESSIONS) {
            ServerBindingConfig config = CONFIGS.computeIfAbsent(server, ServerBindingSync::load);
            var definitions = new ArrayList<>(RemoteBindings.INSTANCE.definitions());
            definitions.addAll(config.bindings());
            var sync = new ServerBindingSync(server, connection, definitions, config.refreshCooldownSeconds());
            SESSIONS.put(connection, sync);
            return sync;
        }
    }

    private void sendPacket(Consumer<Packet<?>> fallback, Packet<?> packet) {
        Connection target = connection.get();
        if (target != null && target.isConnected()) target.send(packet);
        else fallback.accept(packet);
    }

    private static ServerBindingConfig load(MinecraftServer server) {
        try {
//? if mc >= 1.21
            return ServerBindingConfig.read(server.getServerDirectory());
//? else
//?~             return ServerBindingConfig.read(server.getServerDirectory().toPath());
//? end
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Cannot read Erbium server binding configuration", e);
            return new ServerBindingConfig(ServerBindingConfig.DEFAULT_REFRESH_COOLDOWN_SECONDS, List.of());
        }
    }

    public static ServerBindingSync get(Connection connection) {
        synchronized (SESSIONS) { return SESSIONS.get(connection); }
    }

    public static void attachPlayer(Connection connection, UUID player) {
        ServerBindingSync sync = get(connection);
        if (sync == null || player == null) return;
        synchronized (sync) {
            sync.playerId = player;
            if (sync.ready) RemoteBindings.INSTANCE.connect(player, sync.enabledBindings);
        }
    }

    public static void close(Connection connection, UUID player) {
        ServerBindingSync sync;
        synchronized (SESSIONS) { sync = SESSIONS.remove(connection); }
        UUID target = player != null ? player : sync == null ? null : sync.playerId;
        if (target != null) RemoteBindings.INSTANCE.disconnect(target);
    }

    //? if mc >= 1.20.2
    @Override public Type type() { return TYPE; }

    @Override
    //? end
    public synchronized void start(Consumer<Packet<?>> send) {
        deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        offer(send);
    }

    public synchronized void resumeInPlay(Consumer<Packet<?>> send) {
        if (!retryInPlay || !done || ready || playerId == null) return;
        retryInPlay = false;
        playHandshake = true;
        helloAcknowledged = false;
        answered = false;
        done = false;
        delivery++;
        offer(send);
    }

    private void offer(Consumer<Packet<?>> send) {
        try {
            if (fullDefinitions != legacyDefinitions) sendOffer(send, BindingProtocol.EXTENDED_OFFER, fullDefinitions);
            sendOffer(send, BindingPayload.HELLO, legacyDefinitions);
        } catch (IOException | RuntimeException e) {
            retryInPlay = !playHandshake && !definitions.isEmpty();
            fail(send, e);
        }
    }

    private void sendOffer(Consumer<Packet<?>> send, int kind, BindingProtocol.DefinitionSet variant) throws IOException {
        var offer = new BindingProtocol.Offer(variant.fingerprint(), cooldown);
        var payload = BindingMessage.write(kind, offer::write);
        //? if mc >= 1.20.2
        sendPacket(send, new ClientboundCustomPayloadPacket(payload));
        //? else
//?~         sendPacket(send, BindingPayload.toClientbound(payload));
        //? end
    }

//? if mc >= 1.21.9
    @Override
//? end
    public synchronized boolean tick() {
        if (!done && System.nanoTime() - deadline >= 0) {
            retryInPlay = !answered && !definitions.isEmpty();
            done = true;
            if (helloAcknowledged || answered) LOGGER.warn("Timed out waiting for Erbium server binding confirmation");
        }
        return done;
    }

    public synchronized void receive(BindingPayload payload, UUID player, Consumer<Packet<?>> send) {
        try (var input = BindingMessage.read(payload)) {
            switch (payload.kind()) {
                case BindingProtocol.HELLO_ACK -> {
                    if (!playHandshake && player == null && !done && !answered && !helloAcknowledged) {
                        helloAcknowledged = true;
                        deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
                    }
                }
                case BindingPayload.REQUEST, BindingProtocol.EXTENDED_REQUEST -> {
                    if (!acceptsHandshake(player) || answered) return;
                    var request = BindingProtocol.Request.read(input);
                    selectedDefinitions = payload.kind() == BindingProtocol.EXTENDED_REQUEST ? fullDefinitions : legacyDefinitions;
                    answered = true;
                    deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(5);
                    if (!request.cached()) prepareDefinitions(send, request.locale(), true);
                }
                case BindingPayload.READY -> {
                    if (!acceptsHandshake(player) || !answered) return;
                    enabledBindings = BindingProtocol.readSelection(input, selectedDefinitions.fingerprint(), callbacks);
                    done = true;
                    ready = true;
                    if (playerId != null) RemoteBindings.INSTANCE.connect(playerId, enabledBindings);
                }
                case BindingPayload.FAILURE -> {
                    if (acceptsHandshake(player) || (player != null && ready)) {
                        endHandshake();
                        LOGGER.warn("Client could not load Erbium server bindings");
                    }
                }
                case BindingPayload.REFRESH -> {
                    if (player == null || !ready) return;
                    long now = System.nanoTime();
                    if (now - lastRefresh < TimeUnit.SECONDS.toNanos(cooldown)) return;
                    lastRefresh = now;
                    prepareDefinitions(send, input.readUTF(), false);
                }
                case BindingPayload.INPUT -> {
                    if (player == null || !ready) return;
                    callbacks.readInput(input, (key, pressed) -> RemoteBindings.INSTANCE.input(key, player, pressed));
                }
                case BindingPayload.STATE -> {
                    if (player == null || !ready) return;
                    enabledBindings = BindingProtocol.readSelection(input, selectedDefinitions.fingerprint(), callbacks);
                    RemoteBindings.INSTANCE.setEnabled(player, enabledBindings);
                }
                default -> { }
            }
        } catch (IOException | RuntimeException e) {
            fail(send, e);
        }
    }

    private boolean acceptsHandshake(UUID player) {
        return !done && (playHandshake ? player != null : player == null);
    }

    private void prepareDefinitions(Consumer<Packet<?>> send, String locale, boolean configuration) {
        MinecraftServer owner = server.get();
        if (owner == null) return;
        long request = ++delivery;
        String language = locale.matches("[a-z0-9_]{1,32}") ? locale : "en_us";
        var bindings = selectedDefinitions.definitions();
        TRANSLATION_WORK.execute(() -> {
            try {
                byte[] bytes = translatedDefinitions(bindings, language);
                owner.execute(() -> {
                    if (request != delivery || (configuration && done)) return;
                    try {
                        sendDefinitions(send, bytes);
                    } catch (IOException | RuntimeException e) {
                        fail(send, e);
                    }
                });
            } catch (IOException | RuntimeException e) {
                owner.execute(() -> {
                    if (request == delivery && (!configuration || !done)) fail(send, e);
                });
            }
        });
    }

    private void sendDefinitions(Consumer<Packet<?>> send, byte[] bytes) throws IOException {
        BindingProtocol.sendDefinitionChunks(bytes, writer -> {
            //? if mc >= 1.20.2
            sendPacket(send, new ClientboundCustomPayloadPacket(BindingMessage.write(BindingPayload.DEFINITIONS, writer)));
            //? else
//?~             sendPacket(send, BindingPayload.toClientbound(BindingMessage.write(BindingPayload.DEFINITIONS, writer)));
            //? end
        });
    }

    private byte[] translatedDefinitions(List<Definition> definitions, String language) throws IOException {
        var key = new TranslationKey(definitions, language);
        synchronized (TRANSLATED) {
            byte[] cached = TRANSLATED.get(key);
            if (cached != null) return cached;
        }
        var tables = new HashMap<String, Map<String, String>>();
        var localized = definitions.stream().map(definition -> {
            var table = tables.computeIfAbsent(definition.owner(), owner -> language(owner, language));
            return new Definition(definition.owner(), definition.id(), translate(table, definition.name()),
                translate(table, definition.category()), definition.defaultShortcut(), definition.defaultTrigger(),
                definition.kind(), definition.action(), definition.context());
        }).toList();
        byte[] bytes = BindingProtocol.encode(out -> ServerBindingStore.encode(out, localized));
        if (bytes.length > BindingProtocol.MAX_DEFINITION_BYTES) throw new IOException("Erbium binding list is too large");
        synchronized (TRANSLATED) {
            TRANSLATED.put(key, bytes);
            while (TRANSLATED.size() > MAX_CACHED_TRANSLATIONS) {
                TRANSLATED.remove(TRANSLATED.keySet().iterator().next());
            }
        }
        return bytes;
    }

    private static String translate(Map<String, String> table, String key) {
        return table.getOrDefault(key, Language.getInstance().getOrDefault(key));
    }

    private static Map<String, String> language(String owner, String locale) {
        if (owner.equals("erbium-server")) owner = "erbium";
        Map<String, String> translations = new HashMap<>();
        loadLanguage(translations, owner, "en_us");
        if (!locale.equals("en_us")) loadLanguage(translations, owner, locale);
        return translations;
    }

    private static void loadLanguage(Map<String, String> table, String owner, String locale) {
        String path = "/assets/" + owner + "/lang/" + locale + ".json";
        try (var input = ServerBindingSync.class.getResourceAsStream(path)) {
            if (input == null) return;
            var json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            json.entrySet().forEach(entry -> {
                if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString()) {
                    table.put(entry.getKey(), entry.getValue().getAsString());
                }
            });
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Cannot read Erbium translation resource {}", path, e);
        }
    }

    private void endHandshake() {
        done = true;
        delivery++;
        if (ready && playerId != null) RemoteBindings.INSTANCE.disconnect(playerId);
        ready = false;
        enabledBindings = java.util.Set.of();
    }

    private synchronized void fail(Consumer<Packet<?>> send, Exception error) {
        endHandshake();
        LOGGER.warn("Could not synchronize Erbium server bindings", error);
        try {
            //? if mc >= 1.20.2
            sendPacket(send, new ClientboundCustomPayloadPacket(new BindingPayload(BindingPayload.FAILURE, new byte[0])));
            //? else
//?~             sendPacket(send, BindingPayload.toClientbound(new BindingPayload(BindingPayload.FAILURE, new byte[0])));
            //? end
        } catch (RuntimeException e) {
            LOGGER.debug("Could not report Erbium binding synchronization failure to the client", e);
        }
    }
}
