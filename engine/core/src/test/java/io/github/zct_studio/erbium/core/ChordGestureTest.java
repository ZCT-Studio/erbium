// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.InputDispatcher.Binding;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChordGestureTest {
    private final InputDispatcher dispatcher = new InputDispatcher();
    private final Set<String> held = new HashSet<>();
    private final List<String> events = new ArrayList<>();
    private final InputDispatcher.LatestPress latest = dispatcher.latestPress(Set.of("G", "U")::contains);

    @Test void distinguishesExactTimingAndPartialConflicts() {
        Shortcut k = Shortcut.parse("K");
        Shortcut ctrlK = Shortcut.parse("Ctrl+K");
        assertEquals(BindingConflict.EXACT, BindingConflict.between(k, Gesture.SINGLE, k, Gesture.SINGLE));
        assertEquals(BindingConflict.TIMING, BindingConflict.between(k, Gesture.SINGLE, k, Gesture.DOUBLE));
        assertEquals(BindingConflict.PARTIAL, BindingConflict.between(k, Gesture.SINGLE, ctrlK, Gesture.SINGLE));
        assertEquals(BindingConflict.PARTIAL, BindingConflict.between(Shortcut.parse("B+A"), Gesture.HOLD,
            Shortcut.parse("B+C"), Gesture.HOLD));
        assertEquals(BindingConflict.NONE, BindingConflict.between(ctrlK, Gesture.SINGLE, Shortcut.parse("Ctrl+B"), Gesture.SINGLE));
        assertEquals(BindingConflict.NONE, BindingConflict.between(k, Gesture.HOLD, null, Gesture.SINGLE));
    }

    @Test void creativeHotbarActivatorsOnlyConflictWithActivatorPlusHotbarChords() {
        List<BindingConflict.Binding> bindings = new ArrayList<>();
        bindings.add(new BindingConflict.Binding("minecraft:key.saveToolbarActivator", Shortcut.parse("C"), Gesture.SINGLE));
        bindings.add(new BindingConflict.Binding("minecraft:key.loadToolbarActivator", Shortcut.parse("X"), Gesture.SINGLE));
        for (int i = 1; i <= 9; i++) {
            bindings.add(new BindingConflict.Binding("minecraft:key.hotbar." + i, Shortcut.parse(Integer.toString(i)), Gesture.SINGLE));
        }
        bindings.add(new BindingConflict.Binding("user:singleC", Shortcut.parse("C"), Gesture.SINGLE));
        bindings.add(new BindingConflict.Binding("user:singleX", Shortcut.parse("X"), Gesture.SINGLE));
        bindings.add(new BindingConflict.Binding("user:cPlus1", Shortcut.parse("C+1"), Gesture.SINGLE));
        bindings.add(new BindingConflict.Binding("user:xPlus9Double", Shortcut.parse("X+9"), Gesture.DOUBLE));
        bindings.add(new BindingConflict.Binding("user:ctrlCPlus5", Shortcut.parse("Ctrl+C+5"), Gesture.SINGLE));
        bindings.add(new BindingConflict.Binding("user:cPlus0", Shortcut.parse("C+0"), Gesture.SINGLE));

        var resolved = resolve(bindings);
        var save = resolved.get("minecraft:key.saveToolbarActivator");
        var load = resolved.get("minecraft:key.loadToolbarActivator");

        assertEquals(BindingConflict.NONE, BindingConflict.between(save, load));
        assertEquals(BindingConflict.NONE, BindingConflict.between(save, resolved.get("minecraft:key.hotbar.1")));
        assertEquals(BindingConflict.NONE, BindingConflict.between(resolved.get("minecraft:key.hotbar.1"), save));
        assertEquals(BindingConflict.NONE, BindingConflict.between(save, resolved.get("user:singleC")));
        assertEquals(BindingConflict.NONE, BindingConflict.between(load, resolved.get("user:singleX")));
        assertEquals(BindingConflict.NONE, BindingConflict.between(save, resolved.get("user:cPlus0")));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(save, resolved.get("user:cPlus1")));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(resolved.get("user:cPlus1"), save));
        assertEquals(BindingConflict.TIMING, BindingConflict.between(load, resolved.get("user:xPlus9Double")));
        assertEquals(BindingConflict.PARTIAL, BindingConflict.between(save, resolved.get("user:ctrlCPlus5")));
        assertEquals(BindingConflict.PARTIAL, BindingConflict.between(resolved.get("user:ctrlCPlus5"), save));
    }

    @Test void debugKeysOnlyConflictWhenMatchingDebugModifierPlusDebugKey() {
        var resolved = resolve(List.of(
            new BindingConflict.Binding("minecraft:key.debug.overlay", Shortcut.parse("F3"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.modifier", Shortcut.parse("F3"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.reloadChunk", Shortcut.parse("A"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.showHitboxes", Shortcut.parse("B"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.crash", Shortcut.parse("C"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.copyLocation", Shortcut.parse("C"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.profilingChart", Shortcut.parse("1"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.left", Shortcut.parse("A"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.hotbar.1", Shortcut.parse("1"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.saveToolbarActivator", Shortcut.parse("C"), Gesture.SINGLE),
            new BindingConflict.Binding("user:f3A", Shortcut.parse("F3+A"), Gesture.SINGLE),
            new BindingConflict.Binding("user:f3C", Shortcut.parse("F3+C"), Gesture.SINGLE),
            new BindingConflict.Binding("user:shiftF3A", Shortcut.parse("Shift+F3+A"), Gesture.SINGLE),
            new BindingConflict.Binding("user:f3Only", Shortcut.parse("F3"), Gesture.SINGLE)
        ));

        var overlay = resolved.get("minecraft:key.debug.overlay");
        var modifier = resolved.get("minecraft:key.debug.modifier");
        var reload = resolved.get("minecraft:key.debug.reloadChunk");
        var hitboxes = resolved.get("minecraft:key.debug.showHitboxes");
        var crash = resolved.get("minecraft:key.debug.crash");
        var copyLocation = resolved.get("minecraft:key.debug.copyLocation");
        var chart = resolved.get("minecraft:key.debug.profilingChart");

        assertEquals(BindingConflict.NONE, BindingConflict.between(overlay, modifier));
        assertEquals(BindingConflict.NONE, BindingConflict.between(reload, resolved.get("minecraft:key.left")));
        assertEquals(BindingConflict.NONE, BindingConflict.between(reload, overlay));
        assertEquals(BindingConflict.NONE, BindingConflict.between(reload, modifier));
        assertEquals(BindingConflict.NONE, BindingConflict.between(reload, hitboxes));
        assertEquals(BindingConflict.NONE, BindingConflict.between(chart, resolved.get("minecraft:key.hotbar.1")));
        assertEquals(BindingConflict.NONE, BindingConflict.between(copyLocation, resolved.get("minecraft:key.saveToolbarActivator")));
        assertEquals(BindingConflict.NONE, BindingConflict.between(crash, copyLocation));
        assertEquals(BindingConflict.NONE, BindingConflict.between(crash, resolved.get("user:f3C")));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(copyLocation, resolved.get("user:f3C")));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(reload, resolved.get("user:f3A")));
        assertEquals(BindingConflict.PARTIAL, BindingConflict.between(reload, resolved.get("user:shiftF3A")));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(overlay, resolved.get("user:f3Only")));
    }

    @Test void reboundAndUnboundModifiersUpdateVanillaComboConflictsDynamically() {
        var rebound = resolve(List.of(
            new BindingConflict.Binding("minecraft:key.debug.modifier", Shortcut.parse("C"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.profilingChart", Shortcut.parse("1"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.saveToolbarActivator", Shortcut.parse("C"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.hotbar.1", Shortcut.parse("1"), Gesture.SINGLE)
        ));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(
            rebound.get("minecraft:key.debug.profilingChart"),
            rebound.get("minecraft:key.saveToolbarActivator")));

        var unboundModifier = resolve(List.of(
            new BindingConflict.Binding("minecraft:key.debug.modifier", null, Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.reloadChunk", Shortcut.parse("A"), Gesture.SINGLE),
            new BindingConflict.Binding("user:f3A", Shortcut.parse("F3+A"), Gesture.SINGLE)
        ));
        assertEquals(BindingConflict.NONE, BindingConflict.between(
            unboundModifier.get("minecraft:key.debug.reloadChunk"),
            unboundModifier.get("user:f3A")));

        var nonF3Overlay = resolve(List.of(
            new BindingConflict.Binding("minecraft:key.debug.overlay", Shortcut.parse("V"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.modifier", Shortcut.parse("F3"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.debug.reloadChunk", Shortcut.parse("A"), Gesture.SINGLE),
            new BindingConflict.Binding("user:vPlusA", Shortcut.parse("V+A"), Gesture.SINGLE)
        ));
        assertEquals(BindingConflict.NONE, BindingConflict.between(
            nonF3Overlay.get("minecraft:key.debug.overlay"),
            nonF3Overlay.get("minecraft:key.debug.reloadChunk")));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(
            nonF3Overlay.get("minecraft:key.debug.reloadChunk"),
            nonF3Overlay.get("user:vPlusA")));
    }

    @Test void conflictDisplayThresholdsFilterByMinimumSeverity() {
        assertFalse(BindingConflict.NONE.shows(BindingConflict.EXACT));
        assertFalse(BindingConflict.PARTIAL.shows(BindingConflict.NONE));
        assertTrue(BindingConflict.PARTIAL.shows(BindingConflict.PARTIAL));
        assertTrue(BindingConflict.PARTIAL.shows(BindingConflict.TIMING));
        assertTrue(BindingConflict.PARTIAL.shows(BindingConflict.EXACT));
        assertFalse(BindingConflict.TIMING.shows(BindingConflict.PARTIAL));
        assertTrue(BindingConflict.TIMING.shows(BindingConflict.TIMING));
        assertTrue(BindingConflict.TIMING.shows(BindingConflict.EXACT));
        assertFalse(BindingConflict.EXACT.shows(BindingConflict.TIMING));
        assertTrue(BindingConflict.EXACT.shows(BindingConflict.EXACT));
    }

    @Test void spectatorHotbarDoesNotConflictWithPickItem() {
        var resolved = resolve(List.of(
            new BindingConflict.Binding("minecraft:key.spectatorHotbar", Shortcut.parse("key.mouse.middle"), Gesture.SINGLE),
            new BindingConflict.Binding("minecraft:key.pickItem", Shortcut.parse("key.mouse.middle"), Gesture.SINGLE),
            new BindingConflict.Binding("user:middleClick", Shortcut.parse("key.mouse.middle"), Gesture.SINGLE)
        ));
        var spectator = resolved.get("minecraft:key.spectatorHotbar");
        var pickItem = resolved.get("minecraft:key.pickItem");
        var custom = resolved.get("user:middleClick");

        var contexts = KeyContextRules.readEntries(vanillaTable());
        assertFalse(KeyContextRules.conflicts(contexts.get("key.spectatorHotbar"), contexts.get("key.pickItem"), true));
        assertTrue(KeyContextRules.conflicts(contexts.get("key.spectatorHotbar"), contexts.get("key.toggleSpectatorShaderEffects"), true));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(spectator, pickItem));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(spectator, custom));
        assertEquals(BindingConflict.EXACT, BindingConflict.between(pickItem, custom));
    }

    @Test void fourOrdinaryKeysMatchInEitherOrderAndReleaseTogether() {
        var chord = binding("A+B+C+D", Gesture.SINGLE);
        assertFalse(press("D", 0, chord));
        assertFalse(press("B", 10, chord));
        assertFalse(press("A", 20, chord));
        assertTrue(press("C", 30, chord));
        assertEquals(List.of("down"), events);
        release("B", 40);
        release("C", 50);
        assertEquals(List.of("down", "up"), events);
        assertEquals(chord.shortcut(), Shortcut.parse("D+C+B+A"));
    }

    @Test void escapeRequiresASecondKeyAndChordsAllowMoreThanFourKeys() {
        assertThrows(IllegalArgumentException.class, () -> Shortcut.parse("Esc"));
        assertEquals(5, Shortcut.parse("A+B+C+D+E").size());
        assertThrows(IllegalArgumentException.class, () -> Shortcut.parse("A+B+A"));
        var chord = binding("Esc+A", Gesture.SINGLE);
        assertFalse(press("Esc", 0, chord));
        assertTrue(press("A", 10, chord));
        release("Esc", 20);
        assertEquals(List.of("down", "up"), events);
        var mixed = Shortcut.parse("Ctrl+A+B+Esc");
        assertEquals(mixed, Shortcut.parse(mixed.toString()));
    }

    @Test void doubleClickNeedsTwoCompletedChordsBeforeTheTimeout() {
        var chord = binding("A", Gesture.DOUBLE);
        press("A", 0, chord);
        release("A", 15);
        press("A", 270, chord);
        assertTrue(events.isEmpty());
        release("A", 275);
        press("A", 300, chord);
        assertEquals(List.of("down"), events);
        release("A", 320);
        assertEquals(List.of("down", "up"), events);
    }

    @Test void holdOnlyFiresAfterThresholdAndReleasedChordsDisappear() {
        var chord = binding("A+B", Gesture.HOLD);
        press("A", 0, chord);
        press("B", 10, chord);
        dispatcher.tick(409);
        assertTrue(events.isEmpty());
        release("A", 409);
        dispatcher.tick(450);
        assertTrue(events.isEmpty());
        press("A", 500, chord);
        dispatcher.tick(900);
        dispatcher.tick(1000);
        dispatcher.reset();
        assertEquals(List.of("down", "up"), events);
    }

    @Test void releaseAndChangeFireOnTheirConfiguredEdges() {
        var onRelease = binding("A", Gesture.RELEASE);
        press("A", 10, onRelease);
        assertTrue(events.isEmpty());
        release("A", 20);
        assertEquals(List.of("down", "up"), events);

        events.clear();
        var onChange = binding("A", Gesture.CHANGE);
        press("A", 30, onChange);
        assertEquals(List.of("down"), events);
        release("A", 40);
        assertEquals(List.of("down", "up", "down", "up"), events);
    }

    @Test void waitsOnlyForAConfiguredLongerChord() {
        dispatcher.setTiming(80, 250, true);
        var shorter = binding("A", Gesture.SINGLE);
        var longer = new Binding("longer", Shortcut.parse("A+B"), Gesture.SINGLE,
            () -> events.add("long down"), () -> events.add("long up"));
        press("A", 10, shorter, longer);
        dispatcher.tick(89);
        assertTrue(events.isEmpty());
        press("B", 89, shorter, longer);
        release("A", 90);
        release("B", 91);
        dispatcher.tick(100);
        assertEquals(List.of("long down", "long up"), events);

        events.clear();
        press("A", 150, shorter, longer);
        release("A", 170);
        dispatcher.tick(229);
        assertTrue(events.isEmpty());
        dispatcher.tick(230);
        assertEquals(List.of("down", "up"), events);

        events.clear();
        press("A", 300, shorter);
        assertEquals(List.of("down"), events);
    }

    @Test void latestPressFollowsBothInputOrdersAndCanBeCancelled() {
        var g = tracked("G");
        var u = tracked("U");
        press("G", 0, g);
        press("U", 1, u);
        assertEquals("U", latest.poll());
        release("U", 2);
        release("G", 3);
        press("U", 4, u);
        press("G", 5, g);
        latest.cancel("U");
        assertEquals("G", latest.poll());
        release("U", 6);
        press("U", 7, u);
        latest.cancel("U");
        assertNull(latest.poll());
    }

    @Test void latestPressUsesInputOrderWhenALongerChordDelaysTheFirstKey() {
        dispatcher.setTiming(50, 250, true);
        press("G", 0, tracked("G"), binding("G+J", Gesture.SINGLE));
        press("U", 45, tracked("U"));
        dispatcher.tick(50);

        assertEquals(List.of("U", "G"), events);
        assertEquals("U", latest.poll());
        assertNull(latest.poll());
    }

    @Test void releasedChordCannotReplayAfterANewerPressInTheSameMillisecond() {
        dispatcher.setTiming(50, 250, true);
        press("G", 10, tracked("G"), binding("G+J", Gesture.SINGLE));
        release("G", 10);
        press("U", 10, tracked("U"));
        assertEquals("U", latest.poll());

        dispatcher.tick(60);
        assertEquals(List.of("U", "G"), events);
        assertNull(latest.poll());
    }

    @Test void laterShortKeyWinsOnlyIfTheLongerChordDoesNotComplete() {
        dispatcher.setTiming(50, 250, true);
        var longer = binding("G+J", Gesture.SINGLE);
        press("U", 0, tracked("U"));
        press("G", 5, tracked("G"), longer);
        dispatcher.tick(50);
        assertNull(latest.poll());
        dispatcher.tick(55);
        assertEquals("G", latest.poll());
        release("U", 60);
        release("G", 60);

        press("U", 100, tracked("U"));
        press("G", 105, tracked("G"), longer);
        assertNull(latest.poll());
        press("J", 110, longer);
        dispatcher.tick(155);
        assertEquals("U", latest.poll());
    }

    @Test void newerReleasedShortcutDefersTheSwitchButUnrelatedShortcutsDoNot() {
        dispatcher.setTiming(50, 250, true);
        press("U", 0, tracked("U"));
        press("G", 10, tracked("G"), binding("G+J", Gesture.SINGLE));
        release("G", 20);
        dispatcher.tick(50);
        assertNull(latest.poll());
        var other = new Binding("other", Shortcut.parse("H"), () -> {}, () -> {});
        press("H", 55, other, binding("H+K", Gesture.SINGLE));
        dispatcher.tick(60);
        assertEquals("G", latest.poll());
    }

    @Test void repeatedShortChordDoesNotFlushThePreviousWait() {
        dispatcher.setTiming(80, 250, true);
        var shorter = binding("A", Gesture.SINGLE);
        var longer = new Binding("longer", Shortcut.parse("A+B"), Gesture.SINGLE,
            () -> events.add("long down"), () -> events.add("long up"));
        press("A", 10, shorter, longer);
        release("A", 20);
        press("A", 30, shorter, longer);
        press("B", 40, shorter, longer);
        assertEquals(List.of("long down"), events);
        dispatcher.tick(90);
        assertEquals(List.of("long down", "down", "up"), events);
        release("B", 100);
        assertEquals(List.of("long down", "down", "up", "long up"), events);
    }

    @Test void doublePressUsesTheConfiguredInterval() {
        dispatcher.setTiming(80, 400, false);
        var chord = binding("A", Gesture.DOUBLE);
        press("A", 10, chord);
        release("A", 20);
        dispatcher.tick(300);
        press("A", 360, chord);
        assertEquals(List.of("down"), events);
    }

    private boolean press(String key, long timestamp, Binding... bindings) {
        String input = Shortcut.parseKey(key);
        held.add(input);
        return dispatcher.press(input, held, Set.of(), null, () -> fail(), List.of(bindings), timestamp);
    }

    private void release(String key, long timestamp) {
        String input = Shortcut.parseKey(key);
        held.remove(input);
        dispatcher.release(input, held, Set.of(), timestamp);
    }

    private Binding tracked(String key) {
        return new Binding(key, Shortcut.parse(key), Gesture.SINGLE, () -> events.add(key), () -> {},
            order -> latest.offer(key, order));
    }

    private Binding binding(String keys, Gesture gesture) {
        return new Binding("binding", Shortcut.parse(keys), gesture, () -> events.add("down"), () -> events.add("up"));
    }
    private static java.util.Map<String, BindingConflict.Entry> resolve(java.util.List<BindingConflict.Binding> bindings) {
        var policies = new java.util.HashMap<String, BindingConflict.Policy>();
        KeyContextRules.readPolicies(vanillaTable()).forEach((key, policy) -> policies.put("minecraft:" + key, policy));
        return BindingConflict.resolve(bindings, policies);
    }

    private static java.util.Map<String, Object> vanillaTable() {
        var path = java.nio.file.Path.of("..", "..", "compats", "context", "minecraft.json5");
        try {
            return io.github.zct_studio.erbium.buildlogic.Json5.parseObject(java.nio.file.Files.readString(path), true);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
