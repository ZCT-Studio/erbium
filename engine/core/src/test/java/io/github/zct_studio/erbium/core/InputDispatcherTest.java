// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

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

    private InputDispatcher.Binding binding(String id, String expression) {
        return new InputDispatcher.Binding(id, Shortcut.parse(expression), () -> calls.add("+" + id),
            () -> calls.add("-" + id));
    }
}
