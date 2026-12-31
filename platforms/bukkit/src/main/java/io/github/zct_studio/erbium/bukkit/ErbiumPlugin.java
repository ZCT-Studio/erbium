// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.bukkit;

import io.github.zct_studio.erbium.core.BindingProtocol;
import io.github.zct_studio.erbium.core.ErbiumLog;
import io.github.zct_studio.erbium.core.RemoteBindings;
import io.github.zct_studio.erbium.core.RemoteBindings.Definition;
import io.github.zct_studio.erbium.core.ServerBindingConfig;
import io.github.zct_studio.erbium.core.ServerBindingStore;
import java.io.*;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class ErbiumPlugin extends JavaPlugin implements Listener {
    private static final String CHANNEL = BindingProtocol.CHANNEL;
    private static final MethodHandle PLAYER_SCHEDULER;
    private static final MethodHandle ENTITY_SCHEDULER_RUN;

    static {
        MethodHandle getScheduler = null;
        MethodHandle runTask = null;
        try {
            Method getter = Player.class.getMethod("getScheduler");
            Method run = getter.getReturnType().getMethod("run", Plugin.class, Consumer.class, Runnable.class);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            getScheduler = lookup.unreflect(getter);
            runTask = lookup.unreflect(run);
        } catch (ReflectiveOperationException ignored) {
            // CraftBukkit and Spigot do not expose Paper/Folia's EntityScheduler.
        }
        PLAYER_SCHEDULER = getScheduler;
        ENTITY_SCHEDULER_RUN = runTask;
    }

    private final Map<UUID, Session> sessions = new java.util.concurrent.ConcurrentHashMap<>();
    private ServerBindingConfig config;

    private static final class Session {
        final List<Definition> definitions;
        final BindingProtocol.DefinitionSet fullDefinitions;
        final BindingProtocol.DefinitionSet legacyDefinitions;
        BindingProtocol.DefinitionSet selectedDefinitions;
        final BindingProtocol.Callbacks callbacks;
        boolean requested;
        boolean ready;
        long lastRefresh = System.nanoTime();

        Session(List<Definition> definitions) {
            this.definitions = List.copyOf(definitions);
            fullDefinitions = new BindingProtocol.DefinitionSet(this.definitions);
            legacyDefinitions = fullDefinitions.forLegacyClient();
            selectedDefinitions = legacyDefinitions;
            callbacks = new BindingProtocol.Callbacks(this.definitions);
        }
    }

    @Override public void onEnable() {
        var pluginLogger = getLogger();
        ErbiumLog.setSink((level, message, throwable) -> {
            Level jul = switch (level) {
                case DEBUG -> Level.FINE;
                case INFO -> Level.INFO;
                case WARN -> Level.WARNING;
                case ERROR -> Level.SEVERE;
            };
            if (throwable == null) pluginLogger.log(jul, message);
            else pluginLogger.log(jul, message, throwable);
        });
        try {
            config = ServerBindingConfig.read(Path.of(""));
        } catch (IOException e) {
            getLogger().log(Level.WARNING, "Cannot read config/erbium/server.json", e);
            config = new ServerBindingConfig(ServerBindingConfig.DEFAULT_REFRESH_COOLDOWN_SECONDS, List.of());
        }
        var messenger = getServer().getMessenger();
        messenger.registerOutgoingPluginChannel(this, CHANNEL);
        messenger.registerIncomingPluginChannel(this, CHANNEL, (channel, player, bytes) ->
            scheduleForPlayer(player, () -> receive(player, bytes)));
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override public void onDisable() {
        sessions.keySet().forEach(RemoteBindings.INSTANCE::disconnect);
        sessions.clear();
    }

    @EventHandler public void join(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.getListeningPluginChannels().contains(CHANNEL)) return;
        scheduleForPlayer(player, () -> offer(player));
    }

    @EventHandler public void register(PlayerRegisterChannelEvent event) {
        if (!CHANNEL.equals(event.getChannel())) return;
        Player player = event.getPlayer();
        scheduleForPlayer(player, () -> offer(player));
    }

    private void scheduleForPlayer(Player player, Runnable action) {
        if (PLAYER_SCHEDULER != null && ENTITY_SCHEDULER_RUN != null) {
            try {
                Object scheduler = PLAYER_SCHEDULER.invoke(player);
                if (scheduler != null) {
                    Consumer<Object> consumer = task -> action.run();
                    ENTITY_SCHEDULER_RUN.invoke(scheduler, (Plugin) this, consumer, (Runnable) null);
                    return;
                }
            } catch (Throwable failure) {
                getLogger().log(Level.WARNING, "Failed to schedule Erbium task on player EntityScheduler", failure);
                return;
            }
        }
        getServer().getScheduler().runTask(this, action);
    }

    @EventHandler public void quit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        sessions.remove(player);
        RemoteBindings.INSTANCE.disconnect(player);
    }

    private void offer(Player player) {
        UUID id = player.getUniqueId();
        if (!player.isOnline() || !player.getListeningPluginChannels().contains(CHANNEL)
                || sessions.containsKey(id)) return;
        var all = new ArrayList<>(RemoteBindings.INSTANCE.definitions());
        all.addAll(config.bindings());
        var session = new Session(all);
        sessions.put(id, session);
        try {
            int cooldown = config.refreshCooldownSeconds();
            if (session.fullDefinitions != session.legacyDefinitions) {
                send(player, BindingProtocol.EXTENDED_OFFER,
                    new BindingProtocol.Offer(session.fullDefinitions.fingerprint(), cooldown)::write);
            }
            send(player, BindingProtocol.HELLO, new BindingProtocol.Offer(session.legacyDefinitions.fingerprint(), cooldown)::write);
        } catch (IOException | RuntimeException e) {
            fail(player, e);
        }
    }

    private void receive(Player player, byte[] bytes) {
        UUID id = player.getUniqueId();
        Session session = sessions.get(id);
        if (session == null) return;
        try (var data = new DataInputStream(new ByteArrayInputStream(bytes))) {
            int kind = data.readUnsignedByte();
            BindingProtocol.readBodyLength(data);
            switch (kind) {
                case BindingProtocol.REQUEST, BindingProtocol.EXTENDED_REQUEST -> {
                    if (session.requested) return;
                    var request = BindingProtocol.Request.read(data);
                    session.selectedDefinitions = kind == BindingProtocol.EXTENDED_REQUEST ? session.fullDefinitions : session.legacyDefinitions;
                    session.requested = true;
                    if (!request.cached()) sendDefinitions(player, session);
                }
                case BindingProtocol.READY -> {
                    if (!session.requested || session.ready) return;
                    var enabled = readEnabled(data, session);
                    session.ready = true;
                    RemoteBindings.INSTANCE.connect(id, enabled);
                }
                case BindingProtocol.FAILURE -> {
                    sessions.remove(id);
                    RemoteBindings.INSTANCE.disconnect(id);
                    getLogger().warning("Client could not load Erbium bindings: " + player.getName());
                }
                case BindingProtocol.INPUT -> {
                    if (session.ready) session.callbacks.readInput(data, (key, pressed) -> RemoteBindings.INSTANCE.input(key, id, pressed));
                }
                case BindingProtocol.REFRESH -> {
                    if (!session.ready) return;
                    long now = System.nanoTime();
                    if (now - session.lastRefresh < TimeUnit.SECONDS.toNanos(config.refreshCooldownSeconds())) return;
                    data.readUTF();
                    session.lastRefresh = now;
                    sendDefinitions(player, session);
                }
                case BindingProtocol.STATE -> {
                    if (session.ready) RemoteBindings.INSTANCE.setEnabled(id, readEnabled(data, session));
                }
                default -> { }
            }
        } catch (IOException | RuntimeException e) {
            fail(player, e);
        }
    }

    private static Set<String> readEnabled(DataInputStream data, Session session) throws IOException {
        return BindingProtocol.readSelection(data, session.selectedDefinitions.fingerprint(), session.callbacks);
    }

    private void sendDefinitions(Player player, Session session) throws IOException {
        byte[] definitions = BindingProtocol.encode(out -> ServerBindingStore.encode(out, session.selectedDefinitions.definitions()));
        BindingProtocol.sendDefinitionChunks(definitions, writer -> send(player, BindingProtocol.DEFINITIONS, writer));
    }

    private void send(Player player, int kind, BindingProtocol.WireWriter body) throws IOException {
        player.sendPluginMessage(this, CHANNEL, BindingProtocol.frame(kind, body));
    }

    private void fail(Player player, Exception error) {
        sessions.remove(player.getUniqueId());
        RemoteBindings.INSTANCE.disconnect(player.getUniqueId());
        getLogger().log(Level.WARNING, "Erbium binding sync failed for " + player.getName(), error);
        try {
            send(player, BindingProtocol.FAILURE, out -> {});
        } catch (IOException | RuntimeException ignored) {
            // The connection may already be closed.
        }
    }
}
