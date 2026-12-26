// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.BindingProtocol;
import io.github.zct_studio.erbium.core.ErbiumLog;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import io.github.zct_studio.erbium.core.RemoteBindings;
import io.github.zct_studio.erbium.core.RemoteBindings.Definition;
import io.github.zct_studio.erbium.core.RemoteBindings.Kind;
import io.github.zct_studio.erbium.core.ServerBindingStore;
import io.github.zct_studio.erbium.network.BindingMessage;
import io.github.zct_studio.erbium.network.BindingPayload;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.Connection;
//? if mc >= 1.20.2
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//? end

public final class ClientRemoteBindings {
//? if mc >= 1.20.3
    private static final SystemToast.SystemToastId FAILURE_TOAST = new SystemToast.SystemToastId();
//? else
//?~     private static final SystemToast.SystemToastIds FAILURE_TOAST = SystemToast.SystemToastIds.PACK_LOAD_FAILURE;
//? end
    private static final java.util.concurrent.Executor CACHE_IO = Executors.newSingleThreadExecutor(task -> {
        var thread = new Thread(task, "Erbium binding cache");
        thread.setDaemon(true);
        return thread;
    });
    private record CachedBindings(Properties preferences, List<Definition> bindings) {}
    private final Minecraft minecraft;
    private final ClientErbium client;
    private Connection connection;
    private ServerBindingStore store;
    private List<Definition> definitions = List.of();
    private Properties choices = new Properties();
    private final Set<String> draftSelection = new HashSet<>();
    private String fingerprint;
    private BindingProtocol.Callbacks callbacks;
    private boolean readySent;
    private String locale;
    private int refreshCooldown;
    private long lastRefresh;
    private boolean review;
    private boolean confirming;
    private Screen previous;
    private ErbiumScreen reviewScreen;
    private int revision;
    private int localRevision = -1;
    private boolean browsingLocal;
    private List<Definition> localLocalized;
    private int localLocalizedRevision = -1;
    private Language localLocalizedLanguage;
    private byte[] download;
    private int downloaded;

    ClientRemoteBindings(Minecraft minecraft, ClientErbium client) {
        this.minecraft = minecraft;
        this.client = client;
    }

    boolean available() { return connection != null && connection.isConnected() && fingerprint != null; }
    List<Definition> definitions() {
        updateLocalView();
        List<Definition> visible = browsingLocal ? localizedLocalDefinitions()
            : available() ? definitions : List.of();
        return visible.stream().filter(d -> !client.hasLocalBinding(d.key())).toList();
    }

    private List<Definition> localizedLocalDefinitions() {
        var lang = Language.getInstance();
        int current = RemoteBindings.INSTANCE.revision();
        if (localLocalized != null && localLocalizedRevision == current && localLocalizedLanguage == lang) {
            return localLocalized;
        }
        localLocalized = RemoteBindings.INSTANCE.definitions().stream().map(definition -> new Definition(
            definition.owner(),
            definition.id(),
            lang.getOrDefault(definition.name()),
            lang.getOrDefault(definition.category()),
            definition.defaultShortcut(),
            definition.defaultTrigger(),
            definition.kind(),
            definition.action(),
            definition.context()
        )).toList();
        localLocalizedRevision = current;
        localLocalizedLanguage = lang;
        return localLocalized;
    }
    private boolean pendingPlayReview;
    private java.lang.ref.WeakReference<Connection> extendedOfferSource;
    private BindingProtocol.Offer extendedOffer;
    int revision() {
        updateLocalView();
        return revision;
    }

    private void updateLocalView() {
        if (connection != null && !connection.isConnected()) {
            close(connection);
        }
        boolean local = connection == null && minecraft.level == null && minecraft.getConnection() == null;
        if (local != browsingLocal) {
            browsingLocal = local;
            revision++;
        }
        if (!local) return;
        int current = RemoteBindings.INSTANCE.revision();
        if (localRevision == current) return;
        localRevision = current;
        revision++;
        if (store != null || RemoteBindings.INSTANCE.definitions().isEmpty()) return;
        var localStore = new ServerBindingStore(minecraft.gameDirectory.toPath(), "local");
        try {
            choices = localStore.readPreferences();
            store = localStore;
        } catch (IOException failure) {
            ErbiumLog.warn("Could not load local SAPI preferences", failure);
            warn();
        }
    }

    public void receive(Connection source, String address, BindingPayload payload, boolean configuration) {
        if (!source.isConnected()) return;
        try (var input = BindingMessage.read(payload)) {
            if (payload.kind() == BindingProtocol.EXTENDED_OFFER) {
                extendedOffer = BindingProtocol.Offer.read(input);
                extendedOfferSource = new java.lang.ref.WeakReference<>(source);
            } else if (payload.kind() == BindingPayload.HELLO && (configuration || connection != source)) {
                var offer = BindingProtocol.Offer.read(input);
                boolean extended = extendedOfferSource != null && extendedOfferSource.get() == source;
                if (extended) offer = extendedOffer;
                extendedOffer = null;
                extendedOfferSource = null;
                open(source, address, offer.fingerprint(), offer.refreshCooldown(), configuration, extended);
                pendingPlayReview = !configuration;
            } else if (source == connection && payload.kind() == BindingPayload.DEFINITIONS) {
                byte[] received = receiveChunk(input);
                if (received == null) return;
                String hash = fingerprint;
                loadAsync(cache -> {
                    try (var data = new DataInputStream(new ByteArrayInputStream(received))) {
                        List<Definition> bindings = ServerBindingStore.decode(data);
                        if (data.read() != -1) throw new IOException("Trailing Erbium server binding data");
                        return bindings;
                    }
                }, bindings -> {
                    validate(bindings);
                    loadAsync(cache -> {
                        cache.write(hash, bindings);
                        return bindings;
                    }, persisted -> {
                        setDefinitions(persisted);
                        revision++;
                        if (configuration || pendingPlayReview) {
                            pendingPlayReview = false;
                            prepareReview();
                        } else {
                            Properties next = copyChoices();
                            next.setProperty("language", locale);
                            saveEdit(next);
                        }
                    });
                });
            } else if (source == connection && payload.kind() == BindingPayload.FAILURE) {
                warn();
                close(source);
            }
        } catch (IOException | RuntimeException e) {
            fail(source, e);
        }
    }

    private void fail(Connection source, Exception error) {
        ErbiumLog.warn("Could not load Erbium server bindings", error);
        warn();
        if (source != connection) return;
        try {
            send(new BindingPayload(BindingPayload.FAILURE, new byte[0]));
        } catch (RuntimeException failure) {
            ErbiumLog.debug("Could not report Erbium binding synchronization failure to the server", failure);
        } finally {
            close(source);
        }
    }

    private void open(Connection source, String address, String hash, int cooldown, boolean configuration, boolean extended) throws IOException {
        close(connection);
        connection = source;
        store = new ServerBindingStore(minecraft.gameDirectory.toPath(), source.isMemoryConnection() ? "local" : address);
        fingerprint = hash;
        refreshCooldown = Math.max(0, cooldown);
        lastRefresh = System.nanoTime();
        locale = minecraft.options.languageCode;
        if (configuration) send(new BindingPayload(BindingProtocol.HELLO_ACK, new byte[0]));
        String language = locale;
        loadAsync(cache -> {
            cache.prepare(hash);
            Properties preferences = cache.readPreferences();
            List<Definition> bindings = null;
            if (language.equals(preferences.getProperty("language"))) {
                try {
                    bindings = cache.read(hash);
                } catch (IOException | RuntimeException e) {
                    ErbiumLog.debug("Discarding unusable cached Erbium server bindings", e);
                }
            }
            return new CachedBindings(preferences, bindings);
        }, cached -> {
            choices = cached.preferences();
            List<Definition> bindings = cached.bindings();
            if (bindings != null) {
                try {
                    validate(bindings);
                } catch (IOException | RuntimeException e) {
                    ErbiumLog.debug("Discarding invalid cached Erbium server bindings", e);
                    bindings = null;
                }
            }
            boolean useCache = bindings != null;
            send(BindingMessage.write(extended ? BindingProtocol.EXTENDED_REQUEST : BindingPayload.REQUEST, new BindingProtocol.Request(language, useCache)::write));
            if (useCache) {
                setDefinitions(bindings);
                pendingPlayReview = false;
                revision++;
                prepareReview();
            }
        });
    }

    @FunctionalInterface
    private interface CacheTask<T> { T run(ServerBindingStore cache) throws IOException; }

    @FunctionalInterface
    private interface CacheResult<T> { void accept(T result) throws IOException; }

    private <T> void loadAsync(CacheTask<T> task, CacheResult<T> completion) {
        var currentStore = store;
        var source = connection;
        CACHE_IO.execute(() -> {
            try {
                T value = task.run(currentStore);
                minecraft.execute(() -> {
                    if (store != currentStore || connection != source) return;
                    if (!source.isConnected()) {
                        finishReview();
                        source.handleDisconnection();
                        return;
                    }
                    try {
                        completion.accept(value);
                    } catch (IOException | RuntimeException e) {
                        fail(source, e);
                    }
                });
            } catch (IOException | RuntimeException e) {
                minecraft.execute(() -> {
                    if (store == currentStore && connection == source && source.isConnected()) {
                        fail(source, e);
                    }
                });
            }
        });
    }

    private byte[] receiveChunk(DataInputStream input) throws IOException {
        int total = input.readInt();
        int offset = input.readInt();
        int length = input.available();
        if (total <= 0 || total > BindingMessage.MAX_DEFINITION_BYTES || offset < 0
            || length <= 0 || length > BindingMessage.DEFINITION_CHUNK_BYTES || offset > total - length) {
            throw new IOException("Invalid Erbium binding data chunk");
        }
        if (offset == 0) {
            download = new byte[total];
            downloaded = 0;
        }
        if (download == null || download.length != total || offset != downloaded) {
            throw new IOException("Out-of-order Erbium binding data chunk");
        }
        input.readFully(download, offset, length);
        downloaded += length;
        if (downloaded < total) return null;
        byte[] complete = download;
        download = null;
        downloaded = 0;
        return complete;
    }

    private static void validate(List<Definition> definitions) throws IOException {
        for (Definition definition : definitions) {
            if (definition.defaultShortcut() != null) definition.defaultShortcut().keys().forEach(ClientErbium::validateKey);
            if (definition.kind() == Kind.COMMAND && (!definition.action().startsWith("/")
                    || definition.action().substring(1).isBlank() || definition.action().length() > 257
                    || definition.action().chars().anyMatch(Character::isISOControl))) {
                throw new IOException("Invalid Erbium server command binding");
            }
            if (definition.kind() == Kind.REDIRECT) {
                if (!definition.owner().equals("erbium-server")) {
                    throw new IOException("Only server configuration may register redirects");
                }
                Shortcut.parse(definition.action()).keys().forEach(ClientErbium::validateKey);
            }
        }
    }

    private void prepareReview() throws IOException {
        if (connection.isMemoryConnection()) {
            ready();
            return;
        }
        List<Definition> activeDefinitions = definitions();
        if (fingerprint.equals(choices.getProperty("confirmed")) || activeDefinitions.isEmpty()) {
            if (activeDefinitions.isEmpty() && !fingerprint.equals(choices.getProperty("confirmed"))) {
                Properties next = copyChoices();
                next.setProperty("confirmed", fingerprint);
                save(next);
            }
            ready();
            return;
        }
        review = true;
        draftSelection.clear();
        for (Definition binding : activeDefinitions) {
            String saved = choices.getProperty(enabledKey(binding.key()));
            boolean enabled = saved != null ? Boolean.parseBoolean(saved) : !binding.owner().equals("erbium-server");
            if (enabled) draftSelection.add(binding.key());
        }
        previous = client.currentScreen();
        reviewScreen = new ErbiumScreen(client, previous, null, true);
        client.screen(reviewScreen);
    }

    void leave() {
        var source = connection;
        if (source == null) {
            finishReview();
            return;
        }
        var reason = Translations.label("server_left");
        finishReview();
        source.disconnect(reason);
        source.handleDisconnection();
    }

    boolean isReviewing() { return review; }

    void tickReview() {
        if (!review) return;
        var source = connection;
        if (source == null) {
            finishReview();
            return;
        }
        if (!source.isConnected()) {
            finishReview();
            source.handleDisconnection();
        }
    }

    void confirm() throws IOException {
        var source = connection;
        if (source == null || !source.isConnected()) {
            finishReview();
            if (source != null) source.handleDisconnection();
            return;
        }
        if (!review || confirming) return;
        Properties next = copyChoices();
        for (Definition binding : definitions) {
            next.setProperty(enabledKey(binding.key()), Boolean.toString(draftSelection.contains(binding.key())));
        }
        next.setProperty("confirmed", fingerprint);
        next.setProperty("language", locale);
        confirming = true;
        loadAsync(cache -> {
            cache.writePreferences(next);
            return next;
        }, persisted -> {
            choices = persisted;
            finishReview();
            ready();
        });
    }

    private void ready() throws IOException {
        if (!locale.equals(choices.getProperty("language"))) {
            Properties next = copyChoices();
            next.setProperty("language", locale);
            save(next);
        }
        send(BindingMessage.write(BindingPayload.READY, this::writeEnabled));
        readySent = true;
    }

    private void setDefinitions(List<Definition> bindings) {
        definitions = bindings;
        callbacks = new BindingProtocol.Callbacks(bindings);
    }

    private void writeEnabled(java.io.DataOutputStream out) throws IOException {
        out.writeUTF(fingerprint);
        callbacks.writeSelection(out, key -> !client.hasLocalBinding(key) && selected(key));
    }

    public void configurationFinished(Connection source) {
        if (source == connection && !readySent) {
            warn();
            close(source);
        }
    }

    public void close(Connection source) {
        if (connection != source) return;
        finishReview();
        connection = null;
        store = null;
        browsingLocal = false;
        localRevision = -1;
        fingerprint = null;
        callbacks = null;
        readySent = false;
        pendingPlayReview = false;
        definitions = List.of();
        download = null;
        downloaded = 0;
        choices = new Properties();
        shortcutOverrides.clear();
        revision++;
    }

    private void finishReview() {
        if (review && client.currentScreen() == reviewScreen) client.screen(previous);
        review = false;
        confirming = false;
        reviewScreen = null;
        previous = null;
        draftSelection.clear();
    }

    private record ShortcutOverride(String value, Shortcut shortcut) {}
    private final java.util.Map<String, ShortcutOverride> shortcutOverrides = new java.util.HashMap<>();

    Shortcut shortcut(Definition binding) {
        String value = choices.getProperty(binding.key() + ".shortcut");
        if (value == null) return binding.defaultShortcut();
        if (value.isEmpty()) return null;
        var cached = shortcutOverrides.get(binding.key());
        if (cached != null && value.equals(cached.value())) return cached.shortcut();
        try {
            Shortcut shortcut = Shortcut.parse(value);
            shortcut.keys().forEach(ClientErbium::validateKey);
            shortcutOverrides.put(binding.key(), new ShortcutOverride(value, shortcut));
            return shortcut;
        } catch (IllegalArgumentException e) {
            return binding.defaultShortcut();
        }
    }

    Gesture gesture(Definition binding) {
        Gesture fallback = Gesture.valueOf(binding.defaultTrigger().name());
        String value = choices.getProperty(binding.key() + ".gesture");
        if (value == null || value.isBlank()) return fallback;
        try {
            return Gesture.valueOf(value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    void addToWheel(List<ClientErbium.Row> rows) throws IOException {
        if (confirming) return;
        Properties next = copyChoices();
        for (var row : rows) {
            String key = row.ref().substring("remote:".length()) + ".gesture";
            if (row.defaultGesture() == Gesture.WHEEL) next.remove(key);
            else next.setProperty(key, Gesture.WHEEL.name());
        }
        saveEdit(next);
    }

    void editGesture(String key, Gesture gesture, Gesture defaultGesture) throws IOException {
        if (confirming) return;
        Properties next = copyChoices();
        if (gesture == null || gesture == defaultGesture) next.remove(key + ".gesture");
        else next.setProperty(key + ".gesture", gesture.name());
        saveEdit(next);
    }

    void edit(String key, Shortcut shortcut, boolean reset) throws IOException {
        if (confirming) return;
        Properties next = copyChoices();
        if (reset) {
            next.remove(key + ".shortcut");
            next.remove(key + ".gesture");
        } else {
            next.setProperty(key + ".shortcut", shortcut == null ? "" : shortcut.toString());
        }
        saveEdit(next);
    }

    void resetShortcutOnly(String key) throws IOException {
        if (confirming) return;
        Properties next = copyChoices();
        if (next.remove(key + ".shortcut") != null) saveEdit(next);
    }

    boolean selected(String key) {
        if (review) return draftSelection.contains(key);
        boolean isOwner = key.startsWith("erbium-server:");
        return (browsingLocal || connection != null && connection.isMemoryConnection()
                || fingerprint != null && fingerprint.equals(choices.getProperty("confirmed")))
            && Boolean.parseBoolean(choices.getProperty(enabledKey(key), isOwner ? "false" : "true"));
    }

    void select(List<String> keys, boolean enabled) throws IOException {
        if (confirming) return;
        if (review) {
            if (enabled) draftSelection.addAll(keys);
            else draftSelection.removeAll(keys);
        } else {
            Properties next = copyChoices();
            for (String key : keys) next.setProperty(enabledKey(key), Boolean.toString(enabled));
            saveEdit(next);
            if (active()) send(BindingMessage.write(BindingPayload.STATE, this::writeEnabled));
        }
    }

    private static String enabledKey(String key) { return key + ".enabled"; }

    int refreshCooldownSeconds() { return refreshCooldown; }

    long refreshSeconds() {
        long remaining = TimeUnit.SECONDS.toNanos(refreshCooldown) - (System.nanoTime() - lastRefresh);
        return remaining <= 0 ? 0 : 1 + TimeUnit.NANOSECONDS.toSeconds(remaining - 1);
    }

    void refresh() throws IOException {
        if (!active() || refreshSeconds() > 0) return;
        locale = minecraft.options.languageCode;
        send(BindingMessage.write(BindingPayload.REFRESH, out -> out.writeUTF(locale)));
        lastRefresh = System.nanoTime();
    }

    void input(String key, boolean pressed) {
        if (!active()) return;
        try {
            send(BindingMessage.write(BindingPayload.INPUT, out -> callbacks.writeInput(out, key, pressed)));
        } catch (IOException | RuntimeException e) {
            ErbiumLog.warn("Could not send Erbium binding input", e);
        }
    }

    boolean active() {
        return available() && readySent && !review && minecraft.getConnection() != null
            && minecraft.getConnection().getConnection() == connection;
    }

    private void send(BindingPayload payload) {
        if (connection != null && connection.isConnected()) {
//? if mc >= 1.20.2
            connection.send(new ServerboundCustomPayloadPacket(payload));
//? else
//?~             connection.send(BindingPayload.toServerbound(payload));
//? end
        }
    }

    private Properties copyChoices() {
        var copy = new Properties();
        copy.putAll(choices);
        return copy;
    }

    private void saveEdit(Properties next) throws IOException {
        if (store == null) throw new IOException("No Erbium server binding preferences available");
        choices = next;
        revision++;
        var currentStore = store;
        CACHE_IO.execute(() -> {
            try {
                currentStore.writePreferences(next);
            } catch (IOException e) {
                ErbiumLog.warn("Could not save Erbium server binding preferences", e);
                minecraft.execute(() -> {
                    if (store == currentStore) warn();
                });
            }
        });
    }

    private void save(Properties next) throws IOException {
        store.writePreferences(next);
        choices = next;
    }

    private void warn() {
        var toasts = ClientGui.toasts(minecraft);
        SystemToast.addOrUpdate(toasts, FAILURE_TOAST, Translations.label("server"), Translations.label("server_sync_failed"));
    }
}
