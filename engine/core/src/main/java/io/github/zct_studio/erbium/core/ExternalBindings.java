// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.BindingEvent;
import io.github.zct_studio.erbium.api.BindingEvent.Phase;
import io.github.zct_studio.erbium.api.CBindingHandle;
import io.github.zct_studio.erbium.api.Erbium;
import io.github.zct_studio.erbium.api.Shortcut;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ExternalBindings {
    private static final System.Logger LOGGER = System.getLogger("Erbium");

    public record Entry(String id, String name, String category, Shortcut defaultShortcut, Action action,
                        State state, InputDispatcher.Gesture defaultGesture) {}

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Supplier<UUID> player;

    public ExternalBindings() { this(() -> null); }

    public ExternalBindings(Supplier<UUID> player) { this.player = Objects.requireNonNull(player); }

    public synchronized Erbium.Registration register(String owner, String id, String name, String category,
                                                   Shortcut shortcut, Action action) {
        return register(owner, id, name, category, shortcut, action, InputDispatcher.Gesture.SINGLE);
    }

    public synchronized Erbium.Registration register(String owner, String id, String name, String category,
                                                   Shortcut shortcut, Action action, InputDispatcher.Gesture defaultGesture) {
        Objects.requireNonNull(defaultGesture);
        if (!owner.matches("[a-z][a-z0-9_-]*") || !id.matches("[a-z0-9][a-z0-9_./-]*"))
            throw new IllegalArgumentException("Expected a mod ID and a binding path");
        if (Objects.requireNonNull(name).isBlank() || Objects.requireNonNull(category).isBlank())
            throw new IllegalArgumentException("Name and category must be nonempty");
        String key = owner + ":" + id;
        if (entries.containsKey(key)) return new Erbium.Registration(Erbium.Status.DUPLICATE, null);
        State state = new State(key, () -> unregister(key), player);
        snapshot = null;
        entries.put(key, new Entry(key, name, category, shortcut, action, state, defaultGesture));
        return new Erbium.Registration(Erbium.Status.REGISTERED, state);
    }

    private synchronized void unregister(String key) { entries.remove(key); snapshot = null; }

    private List<Entry> snapshot = List.of();

    public synchronized List<Entry> entries() {
        if (snapshot == null) snapshot = List.copyOf(entries.values());
        return snapshot;
    }

    public synchronized boolean contains(String key) { return entries.containsKey(key); }

    public static final class State implements CBindingHandle {
        private final String bindingId;
        private final Runnable unregister;
        private final Supplier<UUID> player;
        private final CopyOnWriteArrayList<Consumer<BindingEvent>> listeners = new CopyOnWriteArrayList<>();
        private boolean closed;
        private boolean down;
        private int clicks;
        private long pressedSinceNanos;

        private State(String bindingId, Runnable unregister, Supplier<UUID> player) {
            this.bindingId = bindingId;
            this.unregister = unregister;
            this.player = player;
        }

        @Override public UUID uuid() { return player.get(); }

        public void press() {
            long now = System.nanoTime();
            synchronized (this) {
                if (closed) return;
                if (!down) pressedSinceNanos = now;
                down = true;
                if (clicks < Integer.MAX_VALUE) clicks++;
            }
            emit(new BindingEvent(bindingId, player.get(), Phase.PRESS, 0L, now));
        }

        public void release() {
            long now = System.nanoTime();
            long held;
            synchronized (this) {
                if (!down) return;
                down = false;
                held = pressedSinceNanos == 0L ? 0L : Math.max(0L, (now - pressedSinceNanos) / 1_000_000L);
                pressedSinceNanos = 0L;
            }
            emit(new BindingEvent(bindingId, player.get(), Phase.RELEASE, held, now));
        }

        private void emit(BindingEvent event) {
            for (var listener : listeners) {
                try {
                    listener.accept(event);
                } catch (RuntimeException e) {
                    LOGGER.log(System.Logger.Level.WARNING, "Erbium binding listener threw an exception for " + bindingId, e);
                }
            }
        }

        @Override public synchronized boolean isDown() { return down; }

        @Override public synchronized boolean consumeClick() {
            if (clicks == 0) return false;
            clicks--;
            return true;
        }

        @Override public synchronized int consumeClicks() {
            int count = clicks;
            clicks = 0;
            return count;
        }

        @Override public synchronized int pendingClicks() { return clicks; }

        @Override public synchronized long heldMillis() {
            if (!down || pressedSinceNanos == 0L) return 0L;
            return Math.max(0L, (System.nanoTime() - pressedSinceNanos) / 1_000_000L);
        }

        @Override public Subscription onEvent(Consumer<BindingEvent> listener) {
            Objects.requireNonNull(listener);
            synchronized (this) {
                if (closed) return () -> {};
                listeners.add(listener);
            }
            return () -> listeners.remove(listener);
        }

        @Override public void close() {
            synchronized (this) {
                if (closed) return;
                closed = true;
                down = false;
                clicks = 0;
                pressedSinceNanos = 0L;
                listeners.clear();
            }
            unregister.run();
        }
    }
}
