// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.BindingEvent;
import io.github.zct_studio.erbium.api.BindingEvent.Phase;
import io.github.zct_studio.erbium.api.Erbium.Status;
import io.github.zct_studio.erbium.api.Erbium.Trigger;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.server.Erbium;
import io.github.zct_studio.erbium.api.server.SBindingHandle;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class RemoteBindings {
    public enum Kind { CALLBACK, COMMAND, REDIRECT }

    public record Definition(String owner, String id, String name, String category,
                             Shortcut defaultShortcut, Trigger defaultTrigger, Kind kind, String action,
                             KeyContext context) {
        public Definition(String owner, String id, String name, String category,
                          Shortcut defaultShortcut, Trigger defaultTrigger, Kind kind, String action) {
            this(owner, id, name, category, defaultShortcut, defaultTrigger, kind, action, null);
        }

        public Definition {
            if (!Objects.requireNonNull(owner).matches("[a-z][a-z0-9_-]*")
                || !Objects.requireNonNull(id).matches("[a-z0-9][a-z0-9_./-]*")) {
                throw new IllegalArgumentException("Expected a mod ID and a binding path");
            }
            if (Objects.requireNonNull(name).isBlank() || Objects.requireNonNull(category).isBlank()) {
                throw new IllegalArgumentException("Name and category must be nonempty");
            }
            Objects.requireNonNull(defaultTrigger);
            Objects.requireNonNull(kind);
            Objects.requireNonNull(action);
        }

        public String key() { return owner + ":" + id; }

        public Definition withContext(KeyContext resolved) {
            return Objects.equals(context, resolved) ? this
                : new Definition(owner, id, name, category, defaultShortcut, defaultTrigger, kind, action, resolved);
        }
    }

    public static final RemoteBindings INSTANCE = new RemoteBindings();

    private record Entry(Definition definition, State state) {}

    private int revision;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final KeyContextRules declaredContexts = new KeyContextRules();
    private final Set<UUID> supportedPlayers = new HashSet<>();
    private final Map<UUID, Set<String>> enabledByPlayer = new HashMap<>();

    public synchronized void declareKeyContexts(Map<String, KeyContext> contexts) {
        declaredContexts.add(contexts);
        revision++;
    }

    public synchronized int revision() { return revision; }

    public synchronized List<Definition> definitions() {
        return entries.values().stream().map(entry -> {
            Definition def = entry.definition();
            return def.context() != null ? def : def.withContext(declaredContexts.find(def.key()));
        }).toList();
    }

    public static String fingerprint(List<Definition> definitions) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            try (var output = new DataOutputStream(new DigestOutputStream(OutputStream.nullOutputStream(), digest))) {
                for (Definition binding : definitions.stream().sorted(Comparator.comparing(Definition::key)).toList()) {
                    write(output, binding.owner());
                    write(output, binding.id());
                    write(output, binding.defaultShortcut() == null ? "" : binding.defaultShortcut().toString());
                    write(output, binding.defaultTrigger().name());
                    write(output, binding.kind().name());
                    write(output, binding.action());
                    write(output, binding.context() == null ? "" : String.join(",", binding.context().areas()));
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Cannot compute the Erbium binding fingerprint", e);
        }
    }

    private static void write(DataOutputStream output, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        output.writeInt(bytes.length);
        output.write(bytes);
    }

    private synchronized Erbium.Registration register(Definition definition) {
        if (definition.owner().equals("erbium-server")) throw new IllegalArgumentException("Reserved server configuration owner");
        String key = definition.key();
        if (entries.containsKey(key)) return new Erbium.Registration(Status.DUPLICATE, null);
        State state = new State(this, key, () -> remove(key));
        entries.put(key, new Entry(definition, state));
        revision++;
        return new Erbium.Registration(Status.REGISTERED, state);
    }

    private synchronized void remove(String key) {
        if (entries.remove(key) != null) revision++;
    }

    public synchronized void connect(UUID player, Set<String> enabled) {
        Objects.requireNonNull(player);
        supportedPlayers.add(player);
        enabledByPlayer.put(player, Set.copyOf(enabled));
    }

    public void setEnabled(UUID player, Set<String> enabled) {
        Objects.requireNonNull(player);
        Set<String> next = Set.copyOf(enabled);
        List<State> toRelease;
        synchronized (this) {
            supportedPlayers.add(player);
            enabledByPlayer.put(player, next);
            toRelease = entries.values().stream()
                .filter(entry -> !next.contains(entry.definition().key()) && entry.state().isDown(player))
                .map(Entry::state)
                .toList();
        }
        for (State state : toRelease) state.input(player, false);
    }

    public synchronized boolean isSupported(UUID player) {
        return supportedPlayers.contains(Objects.requireNonNull(player));
    }

    public synchronized boolean isEnabled(String binding, UUID player) {
        Set<String> enabled = enabledByPlayer.get(Objects.requireNonNull(player));
        return enabled != null && enabled.contains(binding);
    }

    public boolean input(String binding, UUID player, boolean pressed) {
        Entry entry;
        synchronized (this) {
            entry = entries.get(binding);
        }
        if (entry == null) return false;
        entry.state().input(Objects.requireNonNull(player), pressed);
        return true;
    }

    public void disconnect(UUID player) {
        Objects.requireNonNull(player);
        List<State> snapshot;
        synchronized (this) {
            supportedPlayers.remove(player);
            enabledByPlayer.remove(player);
            snapshot = entries.values().stream().map(Entry::state).toList();
        }
        for (State state : snapshot) state.disconnect(player);
    }

    public static final class Api implements Erbium {
        @Override
        public Registration registerKey(String owner, String id, String name, String category, Shortcut shortcut,
                                        Trigger defaultTrigger) {
            return INSTANCE.register(new Definition(owner, id, name, category, shortcut, defaultTrigger, Kind.CALLBACK, ""));
        }

        @Override
        public void declareKeyContexts(Map<String, KeyContext> contexts) {
            INSTANCE.declareKeyContexts(contexts);
        }

        @Override
        public boolean isSupported(UUID player) {
            return INSTANCE.isSupported(player);
        }
    }

    private static final class State implements SBindingHandle {
        private static final int MAX_PENDING_CLICKS = 1024;
        private final RemoteBindings owner;
        private final String bindingId;
        private final ArrayDeque<UUID> clicks = new ArrayDeque<>();
        private final Map<UUID, Long> pressedSince = new HashMap<>();
        private final CopyOnWriteArrayList<Consumer<BindingEvent>> listeners = new CopyOnWriteArrayList<>();
        private final Runnable unregister;
        private UUID lastPlayer;
        private boolean closed;

        private State(RemoteBindings owner, String bindingId, Runnable unregister) {
            this.owner = owner;
            this.bindingId = bindingId;
            this.unregister = unregister;
        }

        void input(UUID player, boolean down) {
            long now = System.nanoTime();
            BindingEvent event = null;
            synchronized (this) {
                if (closed) return;
                if (down) {
                    if (pressedSince.putIfAbsent(player, now) == null) {
                        if (clicks.size() < MAX_PENDING_CLICKS) clicks.addLast(player);
                        event = new BindingEvent(bindingId, player, Phase.PRESS, 0L, now);
                    }
                } else {
                    Long start = pressedSince.remove(player);
                    if (start != null) {
                        long held = Math.max(0L, (now - start) / 1_000_000L);
                        event = new BindingEvent(bindingId, player, Phase.RELEASE, held, now);
                    }
                }
            }
            if (event != null) emit(event);
        }

        void disconnect(UUID player) {
            long now = System.nanoTime();
            BindingEvent releaseEvent = null;
            synchronized (this) {
                Long start = pressedSince.remove(player);
                clicks.removeIf(player::equals);
                if (player.equals(lastPlayer)) lastPlayer = null;
                if (start != null && !closed) {
                    long held = Math.max(0L, (now - start) / 1_000_000L);
                    releaseEvent = new BindingEvent(bindingId, player, Phase.RELEASE, held, now);
                }
            }
            if (releaseEvent != null) emit(releaseEvent);
        }

        private void emit(BindingEvent event) {
            for (var listener : listeners) {
                try {
                    listener.accept(event);
                } catch (RuntimeException e) {
                    ErbiumLog.warn("Erbium binding listener threw an exception for " + bindingId, e);
                }
            }
        }

        @Override public synchronized Set<UUID> pressedPlayers() { return Set.copyOf(pressedSince.keySet()); }
        @Override public synchronized boolean isDown() { return !pressedSince.isEmpty(); }
        @Override public synchronized boolean isDown(UUID player) { return pressedSince.containsKey(Objects.requireNonNull(player)); }
        @Override public boolean consumeClick() { return consumePlayer() != null; }

        @Override public synchronized int consumeClicks() {
            int count = clicks.size();
            if (count > 0) {
                lastPlayer = clicks.peekLast();
                clicks.clear();
            }
            return count;
        }

        @Override public synchronized boolean consumeClick(UUID player) {
            if (!clicks.removeFirstOccurrence(Objects.requireNonNull(player))) return false;
            lastPlayer = player;
            return true;
        }

        @Override public synchronized int consumeClicks(UUID player) {
            Objects.requireNonNull(player);
            int count = 0;
            for (var it = clicks.iterator(); it.hasNext(); ) {
                if (player.equals(it.next())) {
                    it.remove();
                    count++;
                }
            }
            if (count > 0) lastPlayer = player;
            return count;
        }

        @Override public synchronized List<UUID> consumePlayers() {
            if (clicks.isEmpty()) return List.of();
            var result = List.copyOf(clicks);
            lastPlayer = result.get(result.size() - 1);
            clicks.clear();
            return result;
        }

        @Override public synchronized UUID consumePlayer() {
            UUID player = clicks.pollFirst();
            if (player != null) lastPlayer = player;
            return player;
        }

        @Override public synchronized int pendingClicks() { return clicks.size(); }

        @Override public synchronized int pendingClicks(UUID player) {
            Objects.requireNonNull(player);
            int count = 0;
            for (UUID queued : clicks) if (player.equals(queued)) count++;
            return count;
        }

        @Override public synchronized long heldMillis() {
            if (pressedSince.isEmpty()) return 0L;
            long now = System.nanoTime();
            long max = 0L;
            for (long start : pressedSince.values()) {
                long held = Math.max(0L, (now - start) / 1_000_000L);
                if (held > max) max = held;
            }
            return max;
        }

        @Override public synchronized long heldMillis(UUID player) {
            Long start = pressedSince.get(Objects.requireNonNull(player));
            return start == null ? 0L : Math.max(0L, (System.nanoTime() - start) / 1_000_000L);
        }

        @Override public boolean isSupported(UUID player) { return owner.isSupported(player); }
        @Override public boolean isEnabled(UUID player) { return owner.isEnabled(bindingId, player); }

        @Override public Subscription onEvent(Consumer<BindingEvent> listener) {
            Objects.requireNonNull(listener);
            synchronized (this) {
                if (closed) return () -> {};
                listeners.add(listener);
            }
            return () -> listeners.remove(listener);
        }

        @Override public synchronized UUID uuid() { return lastPlayer; }

        @Override public void close() {
            synchronized (this) {
                if (closed) return;
                closed = true;
                pressedSince.clear();
                clicks.clear();
                listeners.clear();
                lastPlayer = null;
            }
            unregister.run();
        }
    }
}
