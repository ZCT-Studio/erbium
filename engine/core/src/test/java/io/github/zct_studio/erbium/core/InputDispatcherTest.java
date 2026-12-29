// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.api.Erbium;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InputDispatcherTest {
    private final InputDispatcher dispatcher = new InputDispatcher();
    private final List<String> calls = new ArrayList<>();
    private final Shortcut manager = Shortcut.parse("ctrl+k");

    @Test void wheelExcludesDebugKeyEvenInsideCombinations() {
        assertFalse(InputDispatcher.supportsWheelShortcut(Shortcut.parse("F3")));
        assertFalse(InputDispatcher.supportsWheelShortcut(Shortcut.parse("F3+A")));
        assertFalse(InputDispatcher.supportsWheelShortcut(Shortcut.parse("Ctrl+F3")));
        assertTrue(InputDispatcher.supportsWheelShortcut(Shortcut.parse("F4+A")));
    }

    @Test void customWheelThresholdDelaysInstantWheelAndOverridesGlobalTiming() {
        String key = "key.keyboard.r";
        Shortcut trigger = Shortcut.parse("R");
        var first = new InputDispatcher.Binding("first", trigger, InputDispatcher.Gesture.WHEEL, () -> fail(), () -> {});
        var second = new InputDispatcher.Binding("second", trigger, InputDispatcher.Gesture.WHEEL, () -> fail(), () -> {});
        dispatcher.setHoldMs(200);
        var bindings = List.of(first, second.withHoldMs(600));
        dispatcher.press(key, Set.of(key), Set.of(), null, () -> fail(), bindings, 1000);
        assertFalse(dispatcher.isWheelOpen());
        dispatcher.tick(1599);
        assertFalse(dispatcher.isWheelOpen());
        dispatcher.release(key, Set.of(), Set.of(), 1599);
        dispatcher.press(key, Set.of(key), Set.of(), null, () -> fail(), bindings, 2000);
        dispatcher.tick(2600);
        assertTrue(dispatcher.isWheelOpen());
        dispatcher.release(key, Set.of(), Set.of(), 2601);
        dispatcher.press(key, Set.of(key), Set.of(), null, () -> fail(), List.of(first, second), 3000);
        assertTrue(dispatcher.isWheelOpen());
    }

    @Test void duplicateWheelDefaultsFireOnlyOnceAndKeepBothEntries() {
        Shortcut shortcut = Shortcut.parse("R");
        String key = "key.keyboard.r";
        var profile = new InputDispatcher.Binding("profile", shortcut, InputDispatcher.Gesture.WHEEL_DEFAULT,
            () -> calls.add("profile"), () -> {}, order -> {}, -1, 200);
        var ordinary = new InputDispatcher.Binding("ordinary", shortcut, InputDispatcher.Gesture.WHEEL_DEFAULT,
            () -> calls.add("ordinary"), () -> {});
        List<InputDispatcher.Binding> bindings = List.of(profile, ordinary);
        dispatcher.setHoldMs(400);
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut trigger, List<InputDispatcher.Binding> entries) {
                assertEquals(List.of(InputDispatcher.Gesture.WHEEL_DEFAULT, InputDispatcher.Gesture.WHEEL),
                    entries.stream().map(InputDispatcher.Binding::gesture).toList());
                calls.add("open");
            }
            @Override public void commit(Shortcut trigger) { calls.add("commit"); }
            @Override public void cancel() { fail(); }
        });
        dispatcher.press(key, Set.of(key), Set.of(), null, () -> fail(), bindings, 1000);
        dispatcher.release(key, Set.of(), Set.of(), 1199);
        assertEquals(List.of("profile"), calls);
        dispatcher.press(key, Set.of(key), Set.of(), null, () -> fail(), bindings, 2000);
        dispatcher.tick(2199);
        assertEquals(List.of("profile"), calls);
        dispatcher.tick(2200);
        dispatcher.release(key, Set.of(), Set.of(), 2201);
        assertEquals(List.of("profile", "open", "commit"), calls);
    }

    @Test void managerWinsAndReservesRelease() {
        var custom = binding("custom", "Ctrl+Shift+K");
        assertTrue(dispatcher.press("key.keyboard.k", Set.of(Modifier.CTRL, Modifier.SHIFT), manager,
            () -> calls.add("manager"), List.of(custom)));
        assertFalse(dispatcher.release("key.keyboard.left.control", Set.of(Modifier.SHIFT)));
        assertTrue(dispatcher.release("key.keyboard.k", Set.of()));
        assertEquals(List.of("manager"), calls);
    }

    @Test void mostSpecificBindingsFireInOrderAndReleaseOnce() {
        var targets = List.of(binding("single", "B"), binding("one", "Alt+B"), binding("two", "Alt+B"));
        assertTrue(dispatcher.press("key.keyboard.b", Set.of(Modifier.ALT), manager, () -> fail(), targets));
        assertTrue(dispatcher.press("key.keyboard.b", Set.of(Modifier.ALT), manager, () -> fail(), targets));
        assertFalse(dispatcher.release("key.keyboard.left.alt", Set.of()));
        assertTrue(dispatcher.release("key.keyboard.b", Set.of()));
        assertEquals(List.of("+one", "+two", "-one", "-two"), calls);
    }

    @Test void focusResetReleasesEveryActiveBinding() {
        var targets = List.of(binding("first", "B"), binding("second", "C"));
        dispatcher.press("key.keyboard.b", Set.of(), manager, () -> fail(), targets);
        dispatcher.press("key.keyboard.c", Set.of(), manager, () -> fail(), targets);
        dispatcher.reset();
        dispatcher.reset();
        assertEquals(List.of("+first", "+second", "-first", "-second"), calls);
        assertFalse(dispatcher.release("key.keyboard.b", Set.of()));
    }

    @Test void actionsKeepTheirSeparateSyntax() {
        assertEquals(new Action.Macro("X"), Action.parse("x"));
        assertEquals(new Action.Macro("key.keyboard.space"), Action.parse("key.keyboard.space"));
        assertEquals(new Action.Command("say hello"), Action.parse("/say hello"));
        assertEquals(new Action.Chat("hi"), Action.parse("\\hi"));
        assertEquals(new Action.Chat("/say hi"), Action.parse("\\/say hi"));
        assertThrows(IllegalArgumentException.class, () -> Action.parse("hello everyone"));
        assertThrows(IllegalArgumentException.class, () -> Action.parse("say hello"));
        assertThrows(IllegalArgumentException.class, () -> Action.parse("${K}"));
        assertEquals(4, ((Action.Macro) Action.parse("Ctrl+A+B+C")).shortcut().size());
        assertEquals(5, ((Action.Macro) Action.parse("Ctrl+A+B+C+D")).shortcut().size());
        assertThrows(IllegalArgumentException.class, () -> Action.parse("/"));
        assertThrows(IllegalArgumentException.class, () -> Action.parse("\\"));
    }

    @Test void externalHandleConsumesClicksAndCanBeReRegistered() {
        var registry = new ExternalBindings();
        var first = registry.register("example", "open", "Open", "Example", null, new Action.KeyState());
        assertEquals(Erbium.Status.REGISTERED, first.status());
        assertEquals(Erbium.Status.DUPLICATE,
            registry.register("example", "open", "Open", "Example", null, new Action.KeyState()).status());
        var state = registry.entries().get(0).state();
        state.press();
        assertTrue(first.binding().isDown());
        assertTrue(first.binding().consumeClick());
        assertFalse(first.binding().consumeClick());
        state.release();
        assertFalse(first.binding().isDown());
        first.binding().close();
        assertEquals(Erbium.Status.REGISTERED,
            registry.register("example", "open", "Open", "Example", null, new Action.KeyState()).status());
    }

    @Test void ordinaryPrefixDoesNotDelayChordWheel() {
        var chord = Shortcut.parse("A+B");
        var bindings = List.of(binding("prefix", "A"),
            new InputDispatcher.Binding("chord", chord, InputDispatcher.Gesture.WHEEL, () -> fail(), () -> fail()));
        String a = Shortcut.parse("A").key();
        String b = chord.key();
        dispatcher.press(a, Set.of(a), Set.of(), null, () -> fail(), bindings, 1000);
        assertFalse(dispatcher.isWheelOpen());
        dispatcher.press(b, Set.of(a, b), Set.of(), null, () -> fail(), bindings, 1030);
        assertTrue(dispatcher.isWheelOpen());
    }

    @Test void chordWheelReplacesPrefixWheelOnSecondKey() {
        var prefix = Shortcut.parse("A");
        var chord = Shortcut.parse("A+B");
        var bindings = List.of(
            new InputDispatcher.Binding("prefix", prefix, InputDispatcher.Gesture.WHEEL, () -> fail(), () -> fail()),
            new InputDispatcher.Binding("chord", chord, InputDispatcher.Gesture.WHEEL, () -> fail(), () -> fail()));
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> items) {
                calls.add("open:" + items.get(0).id());
            }
            @Override public void commit(Shortcut shortcut) { calls.add("commit"); }
            @Override public void cancel() { calls.add("cancel"); }
        });
        String a = prefix.key();
        String b = chord.key();
        dispatcher.press(a, Set.of(a), Set.of(), null, () -> fail(), bindings, 1000);
        dispatcher.press(b, Set.of(a, b), Set.of(), null, () -> fail(), bindings, 1030);
        assertEquals(List.of("open:prefix", "cancel", "open:chord"), calls);
        dispatcher.release(b, Set.of(a), Set.of(), 1050);
        dispatcher.release(a, Set.of(), Set.of(), 1060);
        assertEquals(List.of("open:prefix", "cancel", "open:chord", "commit"), calls);
    }

    @Test void wheelWithDefaultRespectsConfiguredHoldThresholdOnShortPress() {
        dispatcher.setHoldMs(400);
        List<String> wheelEvents = new ArrayList<>();
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> bindings) {
                wheelEvents.add("open");
            }
            @Override public void commit(Shortcut shortcut) {
                wheelEvents.add("commit");
            }
            @Override public void cancel() {
                wheelEvents.add("cancel");
            }
        });
        Shortcut r = Shortcut.parse("R");
        var def = new InputDispatcher.Binding("default", r, InputDispatcher.Gesture.WHEEL_DEFAULT,
            () -> calls.add("+default"), () -> calls.add("-default"));
        var extra = new InputDispatcher.Binding("extra", r, InputDispatcher.Gesture.WHEEL,
            () -> calls.add("+extra"), () -> calls.add("-extra"));
        List<InputDispatcher.Binding> targets = List.of(def, extra);

        // Short press: hold 250 ms (< 400 ms threshold) -> wheel must NOT open, default fires on release
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 1000));
        dispatcher.tick(1250);
        assertFalse(dispatcher.isWheelOpen());
        assertEquals(List.of(), wheelEvents);
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 1250));
        assertEquals(List.of("+default", "-default"), calls);
        assertEquals(List.of(), wheelEvents);

        // Long hold: hold 400 ms (>= 400 ms threshold) -> wheel opens and commits on release without firing default
        calls.clear();
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 2000));
        dispatcher.tick(2399);
        assertFalse(dispatcher.isWheelOpen());
        dispatcher.tick(2400);
        assertTrue(dispatcher.isWheelOpen());
        assertEquals(List.of("open"), wheelEvents);
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 2450));
        assertFalse(dispatcher.isWheelOpen());
        assertEquals(List.of(), calls);
        assertEquals(List.of("open", "commit"), wheelEvents);
    }

    @Test void wheelWithReleaseRespectsConfiguredHoldThreshold() {
        dispatcher.setHoldMs(400);
        List<String> wheelEvents = new ArrayList<>();
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> bindings) {
                wheelEvents.add("open");
            }
            @Override public void commit(Shortcut shortcut) {
                wheelEvents.add("commit");
            }
            @Override public void cancel() {
                wheelEvents.add("cancel");
            }
        });
        Shortcut r = Shortcut.parse("R");
        var rel = new InputDispatcher.Binding("rel", r, InputDispatcher.Gesture.RELEASE,
            () -> calls.add("+rel"), () -> calls.add("-rel"));
        var wheel = new InputDispatcher.Binding("wheel", r, InputDispatcher.Gesture.WHEEL,
            () -> calls.add("+wheel"), () -> calls.add("-wheel"));
        List<InputDispatcher.Binding> targets = List.of(rel, wheel);

        // Short press (250 ms < 400 ms) -> fires RELEASE, wheel does not open
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 1000));
        dispatcher.tick(1250);
        assertFalse(dispatcher.isWheelOpen());
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 1250));
        assertEquals(List.of("+rel", "-rel"), calls);
        assertEquals(List.of(), wheelEvents);

        // Long hold (400 ms >= 400 ms) -> opens wheel and suppresses RELEASE
        calls.clear();
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 2000));
        dispatcher.tick(2400);
        assertTrue(dispatcher.isWheelOpen());
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 2450));
        assertEquals(List.of(), calls);
        assertEquals(List.of("open", "commit"), wheelEvents);
    }

    @Test void wheelDefaultNotFiredWhenReleasedPastThresholdBetweenTicks() {
        dispatcher.setHoldMs(400);
        List<String> wheelEvents = new ArrayList<>();
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> bindings) {
                wheelEvents.add("open");
            }
            @Override public void commit(Shortcut shortcut) {
                wheelEvents.add("commit");
            }
            @Override public void cancel() {
                wheelEvents.add("cancel");
            }
        });
        Shortcut r = Shortcut.parse("R");
        var def = new InputDispatcher.Binding("default", r, InputDispatcher.Gesture.WHEEL_DEFAULT,
            () -> calls.add("+default"), () -> calls.add("-default"));
        var extra = new InputDispatcher.Binding("extra", r, InputDispatcher.Gesture.WHEEL,
            () -> calls.add("+extra"), () -> calls.add("-extra"));
        List<InputDispatcher.Binding> targets = List.of(def, extra);

        // Last tick at 390 ms (< 400 ms), release at 410 ms (>= 400 ms) -> must NOT fire default action
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 1000));
        dispatcher.tick(1390);
        assertFalse(dispatcher.isWheelOpen());
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 1410));
        assertFalse(dispatcher.isWheelOpen());
        assertEquals(List.of(), calls);
        assertEquals(List.of(), wheelEvents);
    }

    @Test void openedWheelClosesOnMainKeyRelease() {
        String ctrl = "key.keyboard.left.control";
        String key = "key.keyboard.k";
        var modifiers = Set.of(Modifier.CTRL);
        var wheel = new InputDispatcher.Binding("wheel", new Shortcut(key, modifiers),
            InputDispatcher.Gesture.WHEEL, () -> fail(), () -> fail());
        for (boolean strict : List.of(false, true)) {
            dispatcher.setTiming(0, 200, false, strict);
            for (long hold : List.of(0L, 100L)) {
                for (boolean modifierFirst : List.of(false, true)) {
                    dispatcher.press(key, new java.util.LinkedHashSet<>(List.of(ctrl, key)), modifiers,
                        null, () -> fail(), List.of(wheel.withHoldMs(hold)), 1000);
                    dispatcher.tick(1100);
                    assertTrue(dispatcher.isWheelOpen());
                    if (modifierFirst) {
                        dispatcher.release(ctrl, Set.of(key), Set.of(), 1101);
                        assertTrue(dispatcher.isWheelOpen());
                    }
                    dispatcher.release(key, modifierFirst ? Set.of() : Set.of(ctrl),
                        modifierFirst ? Set.of() : modifiers, 1102);
                    assertFalse(dispatcher.isWheelOpen());
                }
            }
        }
    }

    @Test void wheelReleaseNotFiredWhenReleasedPastThresholdBetweenTicks() {
        dispatcher.setHoldMs(400);
        List<String> wheelEvents = new ArrayList<>();
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> bindings) {
                wheelEvents.add("open");
            }
            @Override public void commit(Shortcut shortcut) {
                wheelEvents.add("commit");
            }
            @Override public void cancel() {
                wheelEvents.add("cancel");
            }
        });
        Shortcut r = Shortcut.parse("R");
        var wheel = new InputDispatcher.Binding("wheel", r, InputDispatcher.Gesture.WHEEL,
            () -> calls.add("+wheel"), () -> calls.add("-wheel"));
        var rel = new InputDispatcher.Binding("rel", r, InputDispatcher.Gesture.RELEASE,
            () -> calls.add("+rel"), () -> calls.add("-rel"));
        // Place wheel before rel to also ensure ordering does not affect suppression
        List<InputDispatcher.Binding> targets = List.of(wheel, rel);

        // Last tick at 390 ms (< 400 ms), release at 410 ms (>= 400 ms) -> must NOT fire RELEASE
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 1000));
        dispatcher.tick(1390);
        assertFalse(dispatcher.isWheelOpen());
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 1410));
        assertFalse(dispatcher.isWheelOpen());
        assertEquals(List.of(), calls);
        assertEquals(List.of(), wheelEvents);
    }

    @Test void wheelGroupUsesSingleSharedHoldThresholdRegardlessOfTickTiming() {
        List<String> wheelEvents = new ArrayList<>();
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> bindings) {
                wheelEvents.add("open");
            }
            @Override public void commit(Shortcut shortcut) {
                wheelEvents.add("commit");
            }
            @Override public void cancel() {
                wheelEvents.add("cancel");
            }
        });
        Shortcut r = Shortcut.parse("R");
        // Default has 600 ms, other wheel binding has 200 ms -> shared group threshold is 200 ms
        var def = new InputDispatcher.Binding("default", r, InputDispatcher.Gesture.WHEEL_DEFAULT,
            () -> calls.add("+default"), () -> calls.add("-default"), order -> {}, -1, 600);
        var extra = new InputDispatcher.Binding("extra", r, InputDispatcher.Gesture.WHEEL,
            () -> calls.add("+extra"), () -> calls.add("-extra"), order -> {}, -1, 200);
        List<InputDispatcher.Binding> targets = List.of(def, extra);

        // Case 1: tick at 250 ms, release at 300 ms -> wheel opens at 250 ms, default does NOT fire
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 1000));
        dispatcher.tick(1250);
        assertTrue(dispatcher.isWheelOpen());
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 1300));
        assertEquals(List.of(), calls);
        assertEquals(List.of("open", "commit"), wheelEvents);

        // Case 2: tick at 190 ms, release at 300 ms -> still >= shared 200 ms threshold, default must NOT fire
        calls.clear();
        wheelEvents.clear();
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 2000));
        dispatcher.tick(2190);
        assertFalse(dispatcher.isWheelOpen());
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 2300));
        assertEquals(List.of(), calls);
        assertEquals(List.of(), wheelEvents);

        // Case 3: release at 150 ms (< shared 200 ms threshold) -> default DOES fire
        calls.clear();
        wheelEvents.clear();
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 3000));
        dispatcher.tick(3100);
        assertFalse(dispatcher.isWheelOpen());
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 3150));
        assertEquals(List.of("+default", "-default"), calls);
        assertEquals(List.of(), wheelEvents);
    }

    @Test void wheelReleaseNotFiredWhenReleasedPastThresholdDuringPreferLongerWait() {
        dispatcher.setTiming(500, InputDispatcher.DOUBLE_MS, true, false);
        dispatcher.setHoldMs(400);
        List<String> wheelEvents = new ArrayList<>();
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> bindings) {
                wheelEvents.add("open");
            }
            @Override public void commit(Shortcut shortcut) {
                wheelEvents.add("commit");
            }
            @Override public void cancel() {
                wheelEvents.add("cancel");
            }
        });
        Shortcut r = Shortcut.parse("R");
        Shortcut rt = Shortcut.parse("R+T");
        var wheel = new InputDispatcher.Binding("wheel", r, InputDispatcher.Gesture.WHEEL,
            () -> calls.add("+wheel"), () -> calls.add("-wheel"));
        var rel = new InputDispatcher.Binding("rel", r, InputDispatcher.Gesture.RELEASE,
            () -> calls.add("+rel"), () -> calls.add("-rel"));
        var longer = new InputDispatcher.Binding("longer", rt, InputDispatcher.Gesture.SINGLE,
            () -> calls.add("+longer"), () -> calls.add("-longer"));
        List<InputDispatcher.Binding> targets = List.of(wheel, rel, longer);

        // Press R at 1000 (waits until 1500 for R+T), release R at 1410 (410 ms >= 400 ms), tick at 1500 -> RELEASE must NOT fire
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 1000));
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 1410));
        dispatcher.tick(1500);
        assertEquals(List.of(), calls);
        assertEquals(List.of(), wheelEvents);

        // Press R at 2000, release R at 2250 (250 ms < 400 ms), tick at 2500 -> RELEASE DOES fire
        assertTrue(dispatcher.press("key.keyboard.r", Set.of("key.keyboard.r"), Set.of(), manager, () -> fail(), targets, 2000));
        assertTrue(dispatcher.release("key.keyboard.r", Set.of(), Set.of(), 2250));
        dispatcher.tick(2500);
        assertEquals(List.of("+rel", "-rel"), calls);
        assertEquals(List.of(), wheelEvents);
    }

    @Test void perBindingDoubleClickSurvivesGlobalExpiryTick() {
        dispatcher.setTiming(InputDispatcher.CHORD_MS, 250, false, false);
        var dbl = new InputDispatcher.Binding("dbl", Shortcut.parse("G"), InputDispatcher.Gesture.DOUBLE,
            () -> calls.add("+dbl"), () -> calls.add("-dbl"), order -> {}, 600, -1);
        List<InputDispatcher.Binding> targets = List.of(dbl);

        // First tap at 0 ms, released at 20 ms
        assertTrue(dispatcher.press("key.keyboard.g", Set.of("key.keyboard.g"), Set.of(), manager, () -> fail(), targets, 0));
        assertTrue(dispatcher.release("key.keyboard.g", Set.of(), Set.of(), 20));
        assertEquals(List.of(), calls);

        // Tick past global 250 ms double-click window, still inside per-binding 600 ms window
        dispatcher.tick(271);

        // Second tap at 400 ms -> must still trigger DOUBLE
        assertTrue(dispatcher.press("key.keyboard.g", Set.of("key.keyboard.g"), Set.of(), manager, () -> fail(), targets, 400));
        assertTrue(dispatcher.release("key.keyboard.g", Set.of(), Set.of(), 420));
        assertEquals(List.of("+dbl", "-dbl"), calls);

        // Verify expiry still happens after per-binding 600 ms window
        calls.clear();
        assertTrue(dispatcher.press("key.keyboard.g", Set.of("key.keyboard.g"), Set.of(), manager, () -> fail(), targets, 1000));
        assertTrue(dispatcher.release("key.keyboard.g", Set.of(), Set.of(), 1020));
        dispatcher.tick(1621);
        assertTrue(dispatcher.press("key.keyboard.g", Set.of("key.keyboard.g"), Set.of(), manager, () -> fail(), targets, 1621));
        assertTrue(dispatcher.release("key.keyboard.g", Set.of(), Set.of(), 1640));
        assertEquals(List.of(), calls);
    }

    private InputDispatcher.Binding binding(String id, String expression) {
        return new InputDispatcher.Binding(id, Shortcut.parse(expression), () -> calls.add("+" + id),
            () -> calls.add("-" + id));
    }
}
