// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongConsumer;
import java.util.function.Predicate;

public final class InputDispatcher {
    public static boolean supportsWheelShortcut(Shortcut shortcut) {
        return shortcut != null && !shortcut.keys().contains("key.keyboard.f3");
    }

    public enum Gesture {
        SINGLE, DOUBLE, HOLD, RELEASE, CHANGE, WHEEL, WHEEL_DEFAULT;

        public boolean isWheel() { return this == WHEEL || this == WHEEL_DEFAULT; }
    }

    public interface WheelListener {
        void open(Shortcut shortcut, List<Binding> bindings);
        void commit(Shortcut shortcut);
        void cancel();
    }
    public static final long DOUBLE_MS = 250;
    public static final long HOLD_MS = 400;
    public static final int CHORD_MS = 80;
    private long holdMs = HOLD_MS;
    private long doubleMs = DOUBLE_MS;
    private long chordMs = CHORD_MS;
    private boolean preferLonger;
    private boolean strictOrder;

    public void setTiming(long chordMs, long doubleMs, boolean preferLonger) {
        setTiming(chordMs, doubleMs, preferLonger, false);
    }

    public void setTiming(long chordMs, long doubleMs, boolean preferLonger, boolean strictOrder) {
        this.chordMs = chordMs;
        this.doubleMs = doubleMs;
        this.preferLonger = preferLonger;
        this.strictOrder = strictOrder;
    }

    public void setHoldMs(long milliseconds) {
        if (milliseconds < 1) throw new IllegalArgumentException("Hold threshold must be positive");
        holdMs = milliseconds;
    }

    /** onActivation receives the input sequence number even when a gesture delays the press callback. */
    public record Binding(String id, Shortcut shortcut, Gesture gesture, Runnable press, Runnable release,
                          LongConsumer onActivation, long doubleMs, long holdMs) {
        public Binding(String id, Shortcut shortcut, Runnable press, Runnable release) {
            this(id, shortcut, Gesture.SINGLE, press, release);
        }

        public Binding(String id, Shortcut shortcut, Gesture gesture, Runnable press, Runnable release) {
            this(id, shortcut, gesture, press, release, order -> {}, -1, -1);
        }

        public Binding(String id, Shortcut shortcut, Gesture gesture, Runnable press, Runnable release,
                       LongConsumer onActivation) {
            this(id, shortcut, gesture, press, release, onActivation, -1, -1);
        }

        public Binding withHoldMs(long ms) {
            return new Binding(id, shortcut, gesture, press, release, onActivation, doubleMs, ms);
        }

        public Binding {
            Objects.requireNonNull(id);
            Objects.requireNonNull(shortcut);
            Objects.requireNonNull(gesture);
            Objects.requireNonNull(press);
            Objects.requireNonNull(release);
            Objects.requireNonNull(onActivation);
        }
    }

    /** Keeps the latest shortcut by original input order. */
    public final class LatestPress {
        private final Predicate<String> matches;
        private long lastOrder;
        private String pending;

        private LatestPress(Predicate<String> matches) { this.matches = matches; }

        public void offer(String id, long order) {
            if (order <= lastOrder) return;
            lastOrder = order;
            pending = id;
        }

        private boolean waitingForNewer(Activation action) {
            return action.waitUntil != 0 && action.order > lastOrder && matches.test(action.binding.id());
        }

        public String poll() {
            if (pending == null) return null;
            // Applying a switch can reset the dispatcher. Let newer chord candidates resolve first.
            if (active.values().stream().anyMatch(this::waitingForNewer)
                    || releasedWaiting.stream().anyMatch(this::waitingForNewer)) return null;
            // Keep lastOrder so a delayed, older chord cannot replay on a later tick.
            String result = pending;
            pending = null;
            return result;
        }

        public void clear() { pending = null; }

        public void cancel(String id) {
            if (id.equals(pending)) pending = null;
        }
    }

    public LatestPress latestPress(Predicate<String> matches) {
        return new LatestPress(matches);
    }

    private static final class Activation {
        final Binding binding;
        final long start;
        final long order;
        boolean fired;
        boolean wheelOpened;
        boolean firstTap;
        long wheelHoldMs = -1;
        long waitUntil;
        Long releasedAt;

        Activation(Binding binding, long start, long order) {
            this.binding = binding;
            this.start = start;
            this.order = order;
        }

        void fire() {
            fired = true;
            binding.press().run();
            binding.onActivation().accept(order);
        }
    }

    private record Tap(long timestamp, long expiresAt) {}

    private long nextOrder;
    private final Map<String, Activation> active = new LinkedHashMap<>();
    private final List<Activation> releasedWaiting = new ArrayList<>();
    private final Map<String, Tap> taps = new HashMap<>();
    private final Set<String> reserved = new java.util.HashSet<>();
    private final Set<String> compatibilityKeys = new LinkedHashSet<>();
    private WheelListener wheelListener;
    private Shortcut openWheelShortcut;

    public void setWheelListener(WheelListener listener) {
        this.wheelListener = listener;
    }

    public boolean isWheelOpen() {
        return openWheelShortcut != null;
    }

    public boolean press(String key, Set<Modifier> modifiers, Shortcut manager, Runnable open, List<Binding> bindings) {
        compatibilityKeys.add(key);
        return press(key, compatibilityKeys, modifiers, manager, open, bindings, now());
    }

    public boolean press(String key, Set<String> held, Set<Modifier> modifiers, Shortcut manager,
                         Runnable open, List<Binding> bindings, long timestamp) {
        resolveWaiting(timestamp);
        if (reserved.contains(key)) return true;
        if (manager != null && matchesShortcut(manager, key, held, modifiers, strictOrder)) {
            reserved.add(key);
            open.run();
            return true;
        }
        List<Binding> matches = bindings.stream()
            .filter(binding -> matchesShortcut(binding.shortcut(), key, held, modifiers, strictOrder))
            .toList();
        int specificity = matches.stream().mapToInt(binding -> binding.shortcut().size()).max().orElse(0);
        if (specificity == 0) return false;
        reserved.add(key);
        for (Binding binding : matches) {
            if (binding.shortcut().size() != specificity) continue;
            if (active.containsKey(binding.id())) continue;
            if (binding.gesture().isWheel() && openWheelShortcut != null
                    && extendsShortcut(openWheelShortcut, binding.shortcut(), strictOrder, held)) {
                cancelOpenWheel();
            }
            // A shortcut can have several wheel entries, but only one tap action.
            Binding effective = binding;
            if (binding.gesture() == Gesture.WHEEL_DEFAULT && active.values().stream().anyMatch(other ->
                    other.binding.gesture() == Gesture.WHEEL_DEFAULT
                        && BindingConflict.sameShortcut(other.binding.shortcut(), binding.shortcut(), strictOrder))) {
                effective = new Binding(binding.id(), binding.shortcut(), Gesture.WHEEL, binding.press(),
                    binding.release(), binding.onActivation(), binding.doubleMs(), binding.holdMs());
            }
            Activation action = new Activation(effective, timestamp, ++nextOrder);
            active.put(binding.id(), action);
            active.values().removeIf(shorter -> shorter.waitUntil != 0 && shorter.releasedAt == null
                && extendsShortcut(shorter.binding.shortcut(), binding.shortcut(), strictOrder));
            if (preferLonger && bindings.stream().anyMatch(longer ->
                    extendsShortcut(binding.shortcut(), longer.shortcut(), strictOrder, held))) {
                action.waitUntil = timestamp + chordMs;
            } else begin(action);
        }
        assignWheelHoldThresholds();
        tryOpenInstantWheel();
        return true;
    }

    private void assignWheelHoldThresholds() {
        for (Activation action : active.values()) {
            if (!action.binding.gesture().isWheel()) continue;
            Shortcut trigger = action.binding.shortcut();
            long groupHold = Long.MAX_VALUE;
            for (Activation candidate : active.values()) {
                if (candidate.binding.gesture().isWheel()
                        && candidate.binding.holdMs() > 0
                        && BindingConflict.sameShortcut(candidate.binding.shortcut(), trigger, strictOrder)) {
                    groupHold = Math.min(groupHold, candidate.binding.holdMs());
                }
            }
            if (groupHold == Long.MAX_VALUE) groupHold = holdMs;
            for (Activation candidate : active.values()) {
                Gesture g = candidate.binding.gesture();
                if ((g.isWheel() || g == Gesture.RELEASE)
                        && BindingConflict.sameShortcut(candidate.binding.shortcut(), trigger, strictOrder)) {
                    candidate.wheelHoldMs = groupHold;
                }
            }
        }
    }

    private void tryOpenInstantWheel() {
        if (openWheelShortcut != null) return;
        for (Activation action : List.copyOf(active.values())) {
            if (action.waitUntil != 0 || action.wheelOpened || !action.binding.gesture().isWheel()) continue;
            Shortcut trigger = action.binding.shortcut();
            boolean delayWheel = false;
            List<Binding> wheelBindings = new ArrayList<>();
            for (Activation candidate : active.values()) {
                if (candidate.waitUntil == 0
                        && BindingConflict.sameShortcut(candidate.binding.shortcut(), trigger, strictOrder)) {
                    Gesture g = candidate.binding.gesture();
                    if (g == Gesture.WHEEL_DEFAULT || g == Gesture.RELEASE
                            || (g.isWheel() && candidate.binding.holdMs() > 0)) delayWheel = true;
                    if (g.isWheel()) wheelBindings.add(candidate.binding);
                }
            }
            if (!delayWheel && !wheelBindings.isEmpty()) {
                for (Activation candidate : active.values()) {
                    if (candidate.waitUntil == 0 && candidate.binding.gesture().isWheel()
                            && BindingConflict.sameShortcut(candidate.binding.shortcut(), trigger, strictOrder)) {
                        candidate.wheelOpened = true;
                    }
                }
                openWheelShortcut = trigger;
                if (wheelListener != null) wheelListener.open(trigger, List.copyOf(wheelBindings));
                return;
            }
        }
    }

    public boolean commitOpenWheel() {
        if (openWheelShortcut == null) return false;
        Shortcut closing = openWheelShortcut;
        openWheelShortcut = null;
        active.values().removeIf(a -> a.binding.gesture().isWheel()
            && BindingConflict.sameShortcut(a.binding.shortcut(), closing, strictOrder));
        if (wheelListener != null) wheelListener.commit(closing);
        return true;
    }

    public boolean cancelOpenWheel() {
        if (openWheelShortcut == null) return false;
        Shortcut closing = openWheelShortcut;
        openWheelShortcut = null;
        active.values().removeIf(a -> a.binding.gesture().isWheel()
            && BindingConflict.sameShortcut(a.binding.shortcut(), closing, strictOrder));
        if (wheelListener != null) wheelListener.cancel();
        return true;
    }

    public static boolean matchesShortcut(Shortcut shortcut, String input, Set<String> heldKeys,
                                          Set<Modifier> heldModifiers, boolean strictOrder) {
        if (!strictOrder) return shortcut.matches(input, heldKeys, heldModifiers);
        return shortcut.key().equals(input) && isShortcutHeld(shortcut, heldKeys, heldModifiers, true);
    }

    /** heldKeys must iterate in physical press order when strict order is enabled. */
    public static boolean isShortcutHeld(Shortcut shortcut, Set<String> heldKeys,
                                         Set<Modifier> heldModifiers, boolean strictOrder) {
        if (!shortcut.isHeld(heldKeys, heldModifiers)) return false;
        if (!strictOrder || shortcut.size() <= 1) return true;
        List<String> expectedKeys = shortcut.keys();
        Set<Modifier> expectedMods = shortcut.modifiers();
        int keyIdx = 0;
        EnumSet<Modifier> modsBeforeFirstKey = EnumSet.noneOf(Modifier.class);
        EnumSet<Modifier> presentPhysicalMods = EnumSet.noneOf(Modifier.class);
        for (String held : heldKeys) {
            Modifier mod = modifierOfKey(held);
            if (mod != null) {
                presentPhysicalMods.add(mod);
                if (keyIdx == 0 && expectedMods.contains(mod)) {
                    modsBeforeFirstKey.add(mod);
                }
            }
            if (keyIdx < expectedKeys.size() && expectedKeys.get(keyIdx).equals(held)) {
                keyIdx++;
            }
        }
        if (keyIdx != expectedKeys.size()) return false;
        for (Modifier mod : expectedMods) {
            if (!modsBeforeFirstKey.contains(mod) && presentPhysicalMods.contains(mod)) {
                return false;
            }
        }
        return true;
    }

    public static boolean extendsShortcut(Shortcut shorter, Shortcut longer) {
        return extendsShortcut(shorter, longer, false);
    }

    public static boolean extendsShortcut(Shortcut shorter, Shortcut longer, boolean strictOrder) {
        return extendsShortcut(shorter, longer, strictOrder, null);
    }

    public static boolean extendsShortcut(Shortcut shorter, Shortcut longer, boolean strictOrder, Set<String> held) {
        if (longer.size() <= shorter.size()) return false;
        if (!strictOrder) {
            return longer.keys().containsAll(shorter.keys())
                && longer.modifiers().containsAll(shorter.modifiers());
        }
        List<String> shortKeys = shorter.keys();
        List<String> longKeys = longer.keys();
        int i = 0, j = 0;
        if (!shorter.modifiers().equals(longer.modifiers())) {
            // Profiles record physical keys, but a server can use generic modifiers.
            // Match each unmatched modifier once, only at the beginning of the other chord.
            var shortMods = EnumSet.noneOf(Modifier.class);
            shortMods.addAll(shorter.modifiers());
            shortMods.removeAll(longer.modifiers());
            var longMods = EnumSet.noneOf(Modifier.class);
            longMods.addAll(longer.modifiers());
            longMods.removeAll(shorter.modifiers());
            while (i < shortKeys.size() && longMods.remove(modifierOfKey(shortKeys.get(i)))) i++;
            while (j < longKeys.size() && shortMods.remove(modifierOfKey(longKeys.get(j)))) j++;
            if (!shortMods.isEmpty()) return false;
            if (held != null && j > 0 && !containsKeysInOrder(held, longKeys, j)) return false;
            if (i == shortKeys.size()) return true;
            if (!longMods.isEmpty()) return false;
        }
        while (i < shortKeys.size()) {
            if (j >= longKeys.size() || !shortKeys.get(i++).equals(longKeys.get(j++))) return false;
        }
        return true;
    }

    private static boolean containsKeysInOrder(Set<String> held, List<String> expected, int count) {
        int matched = 0;
        for (String key : held) {
            if (expected.get(matched).equals(key) && ++matched == count) return true;
        }
        return false;
    }

    private static Modifier modifierOfKey(String key) {
        if (key == null) return null;
        String side = key.replace("key.keyboard.left.", "").replace("key.keyboard.right.", "");
        return switch (side) {
            case "control" -> Modifier.CTRL;
            case "alt" -> Modifier.ALT;
            case "shift" -> Modifier.SHIFT;
            case "win", "super" -> Modifier.SUPER;
            default -> null;
        };
    }

    private long effectiveDoubleMs(Binding binding) {
        return binding.doubleMs() > 0 ? binding.doubleMs() : doubleMs;
    }

    private long effectiveHoldMs(Binding binding) {
        return binding.holdMs() > 0 ? binding.holdMs() : holdMs;
    }

    private void begin(Activation action) {
        switch (action.binding.gesture()) {
            case SINGLE, CHANGE -> action.fire();
            case DOUBLE -> {
                Tap first = taps.remove(action.binding.id());
                if (first != null && action.start - first.timestamp() <= effectiveDoubleMs(action.binding)) action.fire();
                else action.firstTap = true;
            }
            case HOLD, RELEASE, WHEEL, WHEEL_DEFAULT -> { }
        }
    }

    private void finish(Activation action, long timestamp) {
        active.remove(action.binding.id(), action);
        if (action.binding.gesture().isWheel()) {
            if (action.wheelOpened) {
                if (openWheelShortcut != null
                        && BindingConflict.sameShortcut(openWheelShortcut, action.binding.shortcut(), strictOrder)) {
                    Shortcut closing = openWheelShortcut;
                    openWheelShortcut = null;
                    if (wheelListener != null) wheelListener.commit(closing);
                }
            } else if (action.binding.gesture() == Gesture.WHEEL_DEFAULT
                    && timestamp - action.start < (action.wheelHoldMs > 0 ? action.wheelHoldMs : effectiveHoldMs(action.binding))) {
                action.fire();
                action.binding.release().run();
            }
            return;
        }
        if (!action.fired && action.binding.gesture() == Gesture.HOLD && timestamp - action.start >= effectiveHoldMs(action.binding)) action.fire();
        if (action.fired) action.binding.release().run();
        boolean wheelSuppressed = action.wheelOpened
            || (action.wheelHoldMs > 0 && timestamp - action.start >= action.wheelHoldMs);
        if ((action.binding.gesture() == Gesture.RELEASE && !wheelSuppressed)
                || action.binding.gesture() == Gesture.CHANGE) {
            action.fire();
            action.binding.release().run();
        }
        long doubleWindow = effectiveDoubleMs(action.binding);
        if (action.firstTap && timestamp - action.start <= doubleWindow) {
            taps.put(action.binding.id(), new Tap(timestamp, timestamp + doubleWindow));
        }
    }

    private void resolveWaiting(long timestamp) {
        for (Activation action : List.copyOf(releasedWaiting)) {
            if (action.waitUntil > timestamp || !releasedWaiting.remove(action)) continue;
            begin(action);
            finish(action, action.releasedAt);
        }
        boolean resolved = false;
        for (Activation action : List.copyOf(active.values())) {
            if (action.waitUntil == 0 || action.waitUntil > timestamp || active.get(action.binding.id()) != action) continue;
            action.waitUntil = 0;
            begin(action);
            resolved = true;
        }
        if (resolved) tryOpenInstantWheel();
    }

    public boolean hasWaitingBinding(String key, Set<String> held, Set<Modifier> modifiers) {
        return active.values().stream().anyMatch(action -> action.waitUntil != 0
            && matchesShortcut(action.binding.shortcut(), key, held, modifiers, strictOrder));
    }

    public boolean release(String key, Set<Modifier> modifiers) {
        compatibilityKeys.remove(key);
        return release(key, compatibilityKeys, modifiers, now());
    }

    public boolean release(String key, Set<String> held, Set<Modifier> modifiers, long timestamp) {
        resolveWaiting(timestamp);
        boolean wasReserved = reserved.remove(key);
        List<Activation> released = active.values().stream()
            .filter(action -> {
                Shortcut shortcut = action.binding.shortcut();
                if (action.wheelOpened && !shortcut.keys().isEmpty()) {
                    return !held.contains(shortcut.key());
                }
                return !shortcut.isHeld(held, modifiers);
            }).toList();
        for (Activation action : released) {
            if (active.get(action.binding.id()) != action) continue;
            if (action.waitUntil == 0) {
                finish(action, timestamp);
            } else {
                active.remove(action.binding.id(), action);
                action.releasedAt = timestamp;
                releasedWaiting.add(action);
            }
        }
        return wasReserved;
    }

    public void tick(long timestamp) {
        resolveWaiting(timestamp);
        taps.values().removeIf(tap -> timestamp > tap.expiresAt());
        for (Activation action : List.copyOf(active.values())) {
            if (action.waitUntil == 0 && !action.fired && action.binding.gesture() == Gesture.HOLD
                    && timestamp - action.start >= effectiveHoldMs(action.binding)) {
                action.fire();
            } else if (openWheelShortcut == null && action.waitUntil == 0 && !action.wheelOpened
                    && action.binding.gesture().isWheel()
                    && timestamp - action.start >= (action.wheelHoldMs > 0 ? action.wheelHoldMs : effectiveHoldMs(action.binding))) {
                Shortcut trigger = action.binding.shortcut();
                List<Binding> wheelBindings = new ArrayList<>();
                for (Activation candidate : active.values()) {
                    if (candidate.waitUntil == 0
                            && BindingConflict.sameShortcut(candidate.binding.shortcut(), trigger, strictOrder)) {
                        if (candidate.binding.gesture().isWheel()) {
                            candidate.wheelOpened = true;
                            wheelBindings.add(candidate.binding);
                        } else if (candidate.binding.gesture() == Gesture.RELEASE) {
                            candidate.wheelOpened = true;
                        }
                    }
                }
                if (!wheelBindings.isEmpty()) {
                    openWheelShortcut = trigger;
                    if (wheelListener != null) wheelListener.open(trigger, List.copyOf(wheelBindings));
                }
            }
        }
    }

    public void reset() {
        List<Activation> actions = new ArrayList<>(active.values());
        active.clear();
        releasedWaiting.clear();
        reserved.clear();
        compatibilityKeys.clear();
        taps.clear();
        if (openWheelShortcut != null) {
            openWheelShortcut = null;
            if (wheelListener != null) wheelListener.cancel();
        }
        for (Activation action : actions) if (action.fired) action.binding.release().run();
    }

    public static long now() { return System.nanoTime() / 1_000_000; }
}
