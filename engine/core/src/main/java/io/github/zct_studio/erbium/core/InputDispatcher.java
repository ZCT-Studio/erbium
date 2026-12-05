// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class InputDispatcher {
    public enum Gesture { SINGLE, DOUBLE, HOLD }
    public static final long DOUBLE_MS = 250;
    public static final long HOLD_MS = 400;
    private long holdMs = HOLD_MS;

    public void setHoldMs(long milliseconds) {
        if (milliseconds < 1) throw new IllegalArgumentException("Hold threshold must be positive");
        holdMs = milliseconds;
    }

    public record Binding(String id, Shortcut shortcut, Gesture gesture, Runnable press, Runnable release) {
        public Binding(String id, Shortcut shortcut, Runnable press, Runnable release) {
            this(id, shortcut, Gesture.SINGLE, press, release);
        }

        public Binding {
            Objects.requireNonNull(id);
            Objects.requireNonNull(shortcut);
            Objects.requireNonNull(gesture);
            Objects.requireNonNull(press);
            Objects.requireNonNull(release);
        }
    }

    private static final class Activation {
        final Binding binding;
        final long start;
        boolean fired;
        boolean firstTap;

        Activation(Binding binding, long start) {
            this.binding = binding;
            this.start = start;
        }

        void fire() {
            fired = true;
            binding.press().run();
        }
    }

    private final Map<String, Activation> active = new LinkedHashMap<>();
    private final Map<String, Long> taps = new HashMap<>();
    private final Set<String> reserved = new java.util.HashSet<>();
    private final Set<String> compatibilityKeys = new java.util.HashSet<>();

    public boolean press(String key, Set<Modifier> modifiers, Shortcut manager, Runnable open, List<Binding> bindings) {
        compatibilityKeys.add(key);
        return press(key, compatibilityKeys, modifiers, manager, open, bindings, now());
    }

    public boolean press(String key, Set<String> held, Set<Modifier> modifiers, Shortcut manager,
                         Runnable open, List<Binding> bindings, long timestamp) {
        if (reserved.contains(key)) return true;
        if (manager != null && manager.matches(key, held, modifiers)) {
            reserved.add(key);
            open.run();
            return true;
        }
        List<Binding> matches = bindings.stream().filter(binding -> binding.shortcut().matches(key, held, modifiers)).toList();
        int specificity = matches.stream().mapToInt(binding -> binding.shortcut().size()).max().orElse(0);
        if (specificity == 0) return false;
        reserved.add(key);
        for (Binding binding : matches) {
            if (binding.shortcut().size() != specificity || active.containsKey(binding.id())) continue;
            Activation action = new Activation(binding, timestamp);
            active.put(binding.id(), action);
            switch (binding.gesture()) {
                case SINGLE -> action.fire();
                case DOUBLE -> {
                    Long first = taps.remove(binding.id());
                    if (first != null && timestamp - first <= DOUBLE_MS) action.fire();
                    else action.firstTap = true;
                }
                case HOLD -> { }
            }
        }
        return true;
    }

    public boolean release(String key, Set<Modifier> modifiers) {
        compatibilityKeys.remove(key);
        return release(key, compatibilityKeys, modifiers, now());
    }

    public boolean release(String key, Set<String> held, Set<Modifier> modifiers, long timestamp) {
        boolean wasReserved = reserved.remove(key);
        List<Activation> released = active.values().stream()
            .filter(action -> !action.binding.shortcut().isHeld(held, modifiers)).toList();
        for (Activation action : released) {
            active.remove(action.binding.id());
            if (action.fired) action.binding.release().run();
            if (action.firstTap && timestamp - action.start <= DOUBLE_MS) taps.put(action.binding.id(), timestamp);
        }
        return wasReserved;
    }

    public void tick(long timestamp) {
        taps.values().removeIf(first -> timestamp - first > DOUBLE_MS);
        for (Activation action : List.copyOf(active.values())) {
            if (!action.fired && action.binding.gesture() == Gesture.HOLD && timestamp - action.start >= holdMs)
                action.fire();
        }
    }

    public void reset() {
        List<Activation> actions = new ArrayList<>(active.values());
        active.clear();
        reserved.clear();
        compatibilityKeys.clear();
        taps.clear();
        for (Activation action : actions) if (action.fired) action.binding.release().run();
    }

    public static long now() { return System.nanoTime() / 1_000_000; }
}
