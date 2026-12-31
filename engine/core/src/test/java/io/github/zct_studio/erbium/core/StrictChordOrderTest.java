// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrictChordOrderTest {

    @Test
    void requiresExactKeyOrderWhenStrictOrderEnabled() {
        var dispatcher = new InputDispatcher();
        dispatcher.setTiming(80, 250, false, true);
        var fired = new ArrayList<String>();
        var bindings = List.of(
            new InputDispatcher.Binding("ab", Shortcut.parse("a+b"), () -> fired.add("ab"), () -> {}),
            new InputDispatcher.Binding("ctrl_f", Shortcut.parse("CTRL+f"), () -> fired.add("ctrl_f"), () -> {})
        );

        // Wrong order: B then A should NOT fire A+B
        var held = new LinkedHashSet<String>();
        held.add("key.keyboard.b");
        dispatcher.press("key.keyboard.b", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 10);
        held.add("key.keyboard.a");
        dispatcher.press("key.keyboard.a", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 20);
        assertTrue(fired.isEmpty());
        held.clear();
        dispatcher.reset();

        // Right order: A then B fires A+B
        held.add("key.keyboard.a");
        dispatcher.press("key.keyboard.a", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 100);
        held.add("key.keyboard.b");
        dispatcher.press("key.keyboard.b", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 110);
        assertEquals(List.of("ab"), fired);
        fired.clear();
        held.clear();
        dispatcher.reset();

        // Wrong order: F then Left Ctrl should NOT fire CTRL+F
        held.add("key.keyboard.f");
        dispatcher.press("key.keyboard.f", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 200);
        held.add("key.keyboard.left.control");
        dispatcher.press("key.keyboard.left.control", held, EnumSet.of(Modifier.CTRL), null, () -> {}, bindings, 210);
        assertTrue(fired.isEmpty());
        held.clear();
        dispatcher.reset();

        // Right order: Left Ctrl then F fires CTRL+F
        held.add("key.keyboard.left.control");
        dispatcher.press("key.keyboard.left.control", held, EnumSet.of(Modifier.CTRL), null, () -> {}, bindings, 300);
        held.add("key.keyboard.f");
        dispatcher.press("key.keyboard.f", held, EnumSet.of(Modifier.CTRL), null, () -> {}, bindings, 310);
        assertEquals(List.of("ctrl_f"), fired);
    }

    @Test
    void avoidsDelayForNonPrefixShortBindingsWithPreferLonger() {
        var dispatcher = new InputDispatcher();
        dispatcher.setTiming(80, 250, true, true);
        var fired = new ArrayList<String>();
        var bindings = List.of(
            new InputDispatcher.Binding("f", Shortcut.parse("f"), () -> fired.add("f"), () -> {}),
            new InputDispatcher.Binding("ctrl_f", Shortcut.parse("CTRL+f"), () -> fired.add("ctrl_f"), () -> {}),
            new InputDispatcher.Binding("a", Shortcut.parse("a"), () -> fired.add("a"), () -> {}),
            new InputDispatcher.Binding("ab", Shortcut.parse("a+b"), () -> fired.add("ab"), () -> {})
        );

        // Pressing F alone fires IMMEDIATELY (0ms delay) because F is NOT a strict prefix of CTRL+F
        var held = new LinkedHashSet<String>(List.of("key.keyboard.f"));
        dispatcher.press("key.keyboard.f", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 10);
        assertEquals(List.of("f"), fired);
        assertFalse(dispatcher.hasWaitingBinding("key.keyboard.f", held, EnumSet.noneOf(Modifier.class)));
        fired.clear();
        dispatcher.reset();

        // Pressing A alone STILL waits because A IS a strict prefix of A+B
        held = new LinkedHashSet<>(List.of("key.keyboard.a"));
        dispatcher.press("key.keyboard.a", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 100);
        assertTrue(fired.isEmpty());
        assertTrue(dispatcher.hasWaitingBinding("key.keyboard.a", held, EnumSet.noneOf(Modifier.class)));

        // Pressing B within 80ms cancels waiting A and fires A+B
        held.add("key.keyboard.b");
        dispatcher.press("key.keyboard.b", held, EnumSet.noneOf(Modifier.class), null, () -> {}, bindings, 130);
        assertEquals(List.of("ab"), fired);
    }

    @Test
    void extendsShortcutStrictPrefixRules() {
        assertFalse(InputDispatcher.extendsShortcut(Shortcut.parse("f"), Shortcut.parse("CTRL+f"), true));
        assertFalse(InputDispatcher.extendsShortcut(Shortcut.parse("b"), Shortcut.parse("a+b"), true));
        assertTrue(InputDispatcher.extendsShortcut(Shortcut.parse("a"), Shortcut.parse("a+b"), true));
        assertTrue(InputDispatcher.extendsShortcut(Shortcut.parse("lctrl"), Shortcut.parse("CTRL+f"), true));
        assertTrue(InputDispatcher.extendsShortcut(Shortcut.parse("CTRL+a"), Shortcut.parse("CTRL+a+b"), true));
        assertFalse(InputDispatcher.extendsShortcut(Shortcut.parse("CTRL+b"), Shortcut.parse("CTRL+a+b"), true));
        assertFalse(InputDispatcher.extendsShortcut(Shortcut.parse("CTRL+a"), Shortcut.parse("CTRL+SHIFT+a"), true));
        // Non-strict mode keeps original subset semantics
        assertTrue(InputDispatcher.extendsShortcut(Shortcut.parse("f"), Shortcut.parse("CTRL+f"), false));
        assertTrue(InputDispatcher.extendsShortcut(Shortcut.parse("b"), Shortcut.parse("a+b"), false));
    }

    @Test
    void mixedModifiersWaitAndCancelOnlyOnTheMatchingSide() {
        assertEquals(List.of("long"), press("lctrl+a", "CTRL+a+b", "lctrl+a+b"));
        assertEquals(List.of("long"), press("CTRL+a", "lctrl+a+b", "lctrl+a+b"));
        assertEquals(List.of("short"), press("CTRL+a", "lctrl+a+b", "rctrl+a"));
        assertEquals(List.of("short"), press("lctrl+a", "rctrl+a+b", "lctrl+a"));
        // Two modifiers: matching order waits for longer chord; reversed order fires shorter immediately
        assertEquals(List.of("long"), press("CTRL+SHIFT+a", "lctrl+lshift+a+b", "lctrl+lshift+a+b"));
        assertEquals(List.of("short"), press("CTRL+SHIFT+a", "lctrl+lshift+a+b", "lshift+lctrl+a"));
    }

    private static List<String> press(String shorter, String longer, String sequence) {
        var dispatcher = new InputDispatcher();
        dispatcher.setTiming(80, 250, true, true);
        var fired = new ArrayList<String>();
        var bindings = List.of(
            new InputDispatcher.Binding("short", Shortcut.parse(shorter), () -> fired.add("short"), () -> {}),
            new InputDispatcher.Binding("long", Shortcut.parse(longer), () -> fired.add("long"), () -> {}));
        var held = new LinkedHashSet<String>();
        var mods = EnumSet.noneOf(Modifier.class);
        for (String key : Shortcut.parse(sequence).keys()) {
            held.add(key);
            if (key.endsWith(".control")) mods.add(Modifier.CTRL);
            else if (key.endsWith(".shift")) mods.add(Modifier.SHIFT);
            else if (key.endsWith(".alt")) mods.add(Modifier.ALT);
            else if (key.endsWith(".win") || key.endsWith(".super")) mods.add(Modifier.SUPER);
            dispatcher.press(key, held, mods, null, () -> {}, bindings, held.size() * 10L);
        }
        return fired;
    }
    
    @Test
    void heldStateUsesPressOrderEvenWithOtherKeysDown() {
        var ab = Shortcut.parse("a+b");
        var held = new LinkedHashSet<>(Shortcut.parse("b+a+j").keys());
        assertFalse(InputDispatcher.isShortcutHeld(ab, held, Set.of(), true));
        assertTrue(InputDispatcher.isShortcutHeld(ab, held, Set.of(), false));
        held.remove(Shortcut.parseKey("b"));
        held.add(Shortcut.parseKey("b"));
        assertTrue(InputDispatcher.isShortcutHeld(ab, held, Set.of(), true));
    }

    @Test
    void reverseOrderOnlyChangesConflictAndResetInStrictMode() {
        var ab = Shortcut.parse("lctrl+f");
        var ba = Shortcut.parse("f+lctrl");
        var a = BindingConflict.Entry.regular("focus", ab, InputDispatcher.Gesture.SINGLE);
        var b = BindingConflict.Entry.regular("other", ba, InputDispatcher.Gesture.SINGLE);
        assertEquals(BindingConflict.EXACT, BindingConflict.between(a, b, false));
        assertEquals(BindingConflict.PARTIAL, BindingConflict.between(a, b, true));
        assertFalse(BindingConflict.sameShortcut(ab, ba, true));
        assertTrue(BindingConflict.sameShortcut(ab, ba, false));
        assertTrue(BindingConflict.sameShortcut(null, null, true));
        assertFalse(BindingConflict.sameShortcut(ab, null, true));
    }
}
