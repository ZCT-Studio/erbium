// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public enum BindingConflict {
    NONE, PARTIAL, UNKNOWN_SCOPE, TIMING, EXACT;

    public boolean shows(BindingConflict severity) {
        return severity == UNKNOWN_SCOPE || this != NONE && severity != NONE && severity.ordinal() >= this.ordinal();
    }

    public record Chord(Set<String> keys, Set<Modifier> modifiers) {
        public Chord {
            keys = Set.copyOf(keys);
            modifiers = Set.copyOf(modifiers);
        }

        public static Chord of(Shortcut shortcut) {
            return new Chord(Set.copyOf(shortcut.keys()), shortcut.modifiers());
        }

        public static Chord combine(Shortcut first, Shortcut second) {
            Set<String> keys = new HashSet<>(first.keys());
            keys.addAll(second.keys());
            Set<Modifier> modifiers = EnumSet.noneOf(Modifier.class);
            modifiers.addAll(first.modifiers());
            modifiers.addAll(second.modifiers());
            return new Chord(keys, modifiers);
        }

        public boolean covers(Chord required) {
            for (Modifier modifier : required.modifiers) {
                if (!modifiers.contains(modifier) && keys.stream().noneMatch(key -> modifierOf(key) == modifier))
                    return false;
            }
            for (String key : required.keys) {
                Modifier modifier = modifierOf(key);
                if (!keys.contains(key) && (modifier == null || !modifiers.contains(modifier)))
                    return false;
            }
            return true;
        }
    }

    public record Binding(String ref, Shortcut shortcut, Gesture gesture) {}

    public record Entry(String ref, Shortcut shortcut, Gesture gesture, List<Chord> chords, boolean implicitCombo) {
        public Entry {
            chords = List.copyOf(chords);
        }

        public static Entry regular(String ref, Shortcut shortcut, Gesture gesture) {
            return new Entry(ref, shortcut, gesture, shortcut == null ? List.of() : List.of(Chord.of(shortcut)), false);
        }

        public static Entry implicitCombo(String ref, Shortcut shortcut, Gesture gesture, List<Chord> chords) {
            return new Entry(ref, shortcut, gesture, chords, true);
        }
    }

    public record Policy(boolean ignore, List<String> combineWith) {
        public static final Policy DEFAULT = new Policy(false, List.of());

        public Policy { combineWith = List.copyOf(combineWith); }
    }

    public static Map<String, Entry> resolve(List<Binding> bindings, Map<String, Policy> policies) {
        Map<String, Entry> resolved = new LinkedHashMap<>();
        for (Binding binding : bindings) {
            var policy = policies.getOrDefault(binding.ref(), Policy.DEFAULT);
            var shortcut = binding.shortcut();
            var ref = binding.ref();
            var gesture = binding.gesture();
            if (!policy.ignore() && policy.combineWith().isEmpty()) {
                resolved.put(ref, Entry.regular(ref, shortcut, gesture));
                continue;
            }
            List<Chord> chords = new ArrayList<>();
            if (!policy.ignore() && shortcut != null) {
                for (var other : bindings) {
                    if (other.shortcut() != null && !other.ref().equals(ref) && policy.combineWith().stream()
                            .anyMatch(pattern -> KeyContextRules.matches(pattern, other.ref()))) {
                        var chord = Chord.combine(shortcut, other.shortcut());
                        if (!chords.contains(chord)) chords.add(chord);
                    }
                }
            }
            resolved.put(ref, Entry.implicitCombo(ref, shortcut, gesture, chords));
        }
        return resolved;
    }

    public static BindingConflict between(Entry first, Entry second) {
        return between(first, second, false);
    }

    public static boolean sameShortcut(Shortcut first, Shortcut second, boolean strictOrder) {
        if (first == null || second == null) return first == second;
        if (!strictOrder) return first.equals(second);
        return first.keys().equals(second.keys()) && first.modifiers().equals(second.modifiers());
    }

    public static BindingConflict between(Entry first, Entry second, boolean strictOrder) {
        if (first == null || second == null || first.chords().isEmpty() || second.chords().isEmpty()) return NONE;
        if (!first.implicitCombo() && !second.implicitCombo()) {
            return between(first.shortcut(), first.gesture(), second.shortcut(), second.gesture(), strictOrder);
        }
        BindingConflict severity = NONE;
        for (Chord a : first.chords()) {
            for (Chord b : second.chords()) {
                BindingConflict pair = compareCombo(a, first.implicitCombo(), first.gesture(),
                    b, second.implicitCombo(), second.gesture());
                if (pair.ordinal() > severity.ordinal()) severity = pair;
                if (severity == EXACT) return EXACT;
            }
        }
        return severity;
    }

    public static BindingConflict between(Shortcut first, Gesture firstGesture, Shortcut second, Gesture secondGesture) {
        return between(first, firstGesture, second, secondGesture, false);
    }

    private static BindingConflict between(Shortcut first, Gesture firstGesture, Shortcut second, Gesture secondGesture,
                                           boolean strictOrder) {
        if (first == null || second == null) return NONE;
        if (sameShortcut(first, second, strictOrder)) return gestureConflict(firstGesture, secondGesture);
        return sharesKey(first, second) || sharesKey(second, first) ? PARTIAL : NONE;
    }

    private static BindingConflict compareCombo(Chord first, boolean firstCombo, Gesture firstGesture,
                                                Chord second, boolean secondCombo, Gesture secondGesture) {
        boolean firstCoversSecond = first.covers(second);
        boolean secondCoversFirst = second.covers(first);
        if (firstCoversSecond && secondCoversFirst) {
            return gestureConflict(firstGesture, secondGesture);
        }
        boolean partial = (firstCombo && secondCoversFirst) || (secondCombo && firstCoversSecond);
        return partial ? PARTIAL : NONE;
    }

    private static BindingConflict gestureConflict(Gesture first, Gesture second) {
        if (first == Gesture.WHEEL && (second == Gesture.WHEEL || second == Gesture.WHEEL_DEFAULT || second == Gesture.RELEASE)) {
            return NONE;
        }
        if (second == Gesture.WHEEL && (first == Gesture.WHEEL_DEFAULT || first == Gesture.RELEASE)) {
            return NONE;
        }
        return first == second ? EXACT : TIMING;
    }

    private static boolean sharesKey(Shortcut first, Shortcut second) {
        var keys = Set.copyOf(first.keys());
        return second.keys().stream().anyMatch(key -> first.matches(key, keys, first.modifiers()));
    }

    private static Modifier modifierOf(String key) {
        String side = key.replace("key.keyboard.left.", "").replace("key.keyboard.right.", "");
        return switch (side) {
            case "control" -> Modifier.CTRL;
            case "alt" -> Modifier.ALT;
            case "shift" -> Modifier.SHIFT;
            case "win", "super" -> Modifier.SUPER;
            default -> null;
        };
    }
}
