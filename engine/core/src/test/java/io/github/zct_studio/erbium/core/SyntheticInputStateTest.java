// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.core.SyntheticInputState.Dispatcher;
import io.github.zct_studio.erbium.core.SyntheticInputState.KumaDispatch;
import io.github.zct_studio.erbium.core.SyntheticInputState.PressOutcome;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SyntheticInputStateTest {
    private static final String UNKNOWN = "key.keyboard.unknown";

    private record FakeMapping(String name) {}

    private static final class RecordingDispatcher implements Dispatcher<FakeMapping, String> {
        boolean bridgeAvailable = true;
        boolean kumaAvailable = false;
        boolean fmlBus = true;
        boolean inWorld = true;
        boolean cancelNextPress = false;
        KumaDispatch kumaResult = KumaDispatch.UNMATCHED;
        Runnable onBridgePress;
        final List<String> events = new ArrayList<>();

        @Override public boolean isBridgeAvailable() { return bridgeAvailable; }
        @Override public boolean isKumaAvailable() { return kumaAvailable; }
        @Override public boolean isFmlBus() { return fmlBus; }
        @Override public boolean isInWorld() { return inWorld; }

        @Override public KumaDispatch dispatchKumaPress(FakeMapping target) {
            events.add("kuma:press:" + target.name() + ":" + kumaResult);
            return kumaResult;
        }

        @Override public boolean dispatchBridge(String eventKey, boolean press) {
            events.add("bridge:" + (press ? "press" : "release") + ":" + eventKey);
            if (press && onBridgePress != null) {
                Runnable hook = onBridgePress;
                onBridgePress = null;
                hook.run();
            }
            if (press && cancelNextPress) {
                cancelNextPress = false;
                return true;
            }
            return false;
        }
    }

    @Test void ordinaryUnmodifiedBindingsAreUntouchedOutsideSyntheticDispatch() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var normal = new FakeMapping("key.normal");

        assertNull(state.dispatchingTarget());
        assertNull(state.dispatchingKey());
        assertNull(state.scopedMatch(normal, "key.keyboard.r"));
        assertEquals("key.keyboard.r", state.scopedKey(normal, "key.keyboard.r", UNKNOWN));
    }

    @Test void scopedMatchingPreservesUnrelatedBindingsAndIsolatesSameKeyCollisions() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        var target = new FakeMapping("key.tacz.refit");
        var sameKey = new FakeMapping("key.other.same_z");
        var unrelated = new FakeMapping("key.vanilla.forward");

        dispatcher.onBridgePress = () -> {
            assertSame(target, state.dispatchingTarget());
            assertEquals("key.keyboard.z", state.dispatchingKey());

            // Supplied key equals synthetic event key: isolate to target only.
            assertEquals(Boolean.TRUE, state.scopedMatch(target, "key.keyboard.z"));
            assertEquals(Boolean.FALSE, state.scopedMatch(sameKey, "key.keyboard.z"));
            assertEquals(Boolean.FALSE, state.scopedMatch(unrelated, "key.keyboard.z"));

            // Listener inspecting another key falls through (null) to native matching.
            assertNull(state.scopedMatch(target, "key.keyboard.w"));
            assertNull(state.scopedMatch(unrelated, "key.keyboard.w"));

            // getKey(): target gets eventKey; same-key collision gets UNKNOWN; unrelated keeps real key.
            assertEquals("key.keyboard.z", state.scopedKey(target, "key.keyboard.x", UNKNOWN));
            assertEquals(UNKNOWN, state.scopedKey(sameKey, "key.keyboard.z", UNKNOWN));
            assertEquals("key.keyboard.w", state.scopedKey(unrelated, "key.keyboard.w", UNKNOWN));
        };

        assertEquals(PressOutcome.ACTIVE, state.press(target, m -> "key.keyboard.z", dispatcher));
        assertNull(state.dispatchingTarget());
        assertNull(state.dispatchingKey());
    }

    @Test void profileChangeWhileHeldReleasesWithOriginalDispatchedKey() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        var mapping = new FakeMapping("key.mod.ability");
        Map<FakeMapping, String> activeProfileKeys = new HashMap<>();
        activeProfileKeys.put(mapping, "key.keyboard.z");

        assertEquals(PressOutcome.ACTIVE, state.press(mapping, activeProfileKeys::get, dispatcher));

        // Simulate switching profile / rebinding while the key is held.
        activeProfileKeys.put(mapping, "key.keyboard.g");
        state.releaseAll(dispatcher);

        assertEquals(List.of("bridge:press:key.keyboard.z", "bridge:release:key.keyboard.z"), dispatcher.events);
        assertFalse(state.isActive(mapping));

        // Subsequent release after releaseAll is a no-op.
        state.release(mapping, dispatcher);
        assertEquals(2, dispatcher.events.size());
    }

    @Test void skippedDispatchesDoNotRecordActivePress() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        var mapping = new FakeMapping("key.unbound");

        assertEquals(PressOutcome.SKIPPED, state.press(mapping, m -> null, dispatcher));
        assertFalse(state.isActive(mapping));
        state.release(mapping, dispatcher);
        assertTrue(dispatcher.events.isEmpty());

        dispatcher.bridgeAvailable = false;
        assertEquals(PressOutcome.SKIPPED, state.press(mapping, m -> "key.keyboard.z", dispatcher));
        assertFalse(state.isActive(mapping));
    }

    @Test void nestedDispatchRestoresOuterScopeAndBlocksSameTargetReentrancy() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        var outer = new FakeMapping("key.outer");
        var inner = new FakeMapping("key.inner");
        var reentrantOutcome = new AtomicReference<PressOutcome>();

        dispatcher.onBridgePress = () -> {
            reentrantOutcome.set(state.press(outer, m -> "key.keyboard.a", dispatcher));
            assertEquals(PressOutcome.ACTIVE, state.press(inner, m -> "key.keyboard.b", dispatcher));
            // Outer scope must be restored immediately after inner finishes.
            assertSame(outer, state.dispatchingTarget());
            assertEquals("key.keyboard.a", state.dispatchingKey());
        };

        assertEquals(PressOutcome.ACTIVE, state.press(outer, m -> "key.keyboard.a", dispatcher));
        assertEquals(PressOutcome.SKIPPED, reentrantOutcome.get());
        assertNull(state.dispatchingTarget());
        assertNull(state.dispatchingKey());

        state.release(inner, dispatcher);
        state.release(outer, dispatcher);
        assertEquals(
            List.of("bridge:press:key.keyboard.a", "bridge:press:key.keyboard.b",
                "bridge:release:key.keyboard.b", "bridge:release:key.keyboard.a"),
            dispatcher.events
        );
    }

    @Test void synchronousReleaseAllDuringPressDefersReleaseWithOriginalKey() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        var refit = new FakeMapping("key.tacz.refit");

        // Simulates a PRESS listener opening a GUI which calls resetBindings() -> releaseAll().
        dispatcher.onBridgePress = () -> state.releaseAll(dispatcher);

        assertEquals(PressOutcome.ACTIVE, state.press(refit, m -> "key.keyboard.z", dispatcher));
        assertFalse(state.isActive(refit));
        assertEquals(List.of("bridge:press:key.keyboard.z", "bridge:release:key.keyboard.z"), dispatcher.events);
    }

    @Test void mousePreCancellationSuppressesTrackingAndFutureRelease() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        var mouseBind = new FakeMapping("key.mod.mouse_action");

        dispatcher.cancelNextPress = true;
        assertEquals(PressOutcome.CANCELED, state.press(mouseBind, m -> "key.mouse.4", dispatcher));
        assertFalse(state.isActive(mouseBind));

        // Release must not emit a synthetic release because the press was canceled.
        state.release(mouseBind, dispatcher);
        assertEquals(List.of("bridge:press:key.mouse.4"), dispatcher.events);
    }

    @Test void kumaFailedCallbackDoesNotFallBackToBalmAndWithholdsRelease() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        dispatcher.fmlBus = false;
        dispatcher.kumaAvailable = true;
        dispatcher.bridgeAvailable = true;
        dispatcher.kumaResult = KumaDispatch.FAILED;
        var kumaBind = new FakeMapping("key.kuma.throwing");

        assertEquals(PressOutcome.ACTIVE, state.press(kumaBind, m -> "key.keyboard.k", dispatcher));
        state.release(kumaBind, dispatcher);

        // Balm (bridge) must receive neither press nor release.
        assertEquals(List.of("kuma:press:key.kuma.throwing:FAILED"), dispatcher.events);
    }

    @Test void kumaInactiveContextSkipsInputWithoutFallingBackToBalm() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        dispatcher.fmlBus = false;
        dispatcher.kumaAvailable = true;
        dispatcher.kumaResult = KumaDispatch.INACTIVE;
        var mapping = new FakeMapping("key.kuma.screen_only");

        assertEquals(PressOutcome.SKIPPED, state.press(mapping, m -> "key.keyboard.k", dispatcher));
        assertFalse(state.isActive(mapping));
        state.release(mapping, dispatcher);
        assertEquals(List.of("kuma:press:key.kuma.screen_only:INACTIVE"), dispatcher.events);
    }

    @Test void kumaUnmatchedFallsBackToBalmWithPairedPressAndRelease() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        dispatcher.fmlBus = false;
        dispatcher.kumaAvailable = true;
        dispatcher.bridgeAvailable = true;
        dispatcher.kumaResult = KumaDispatch.UNMATCHED;
        var balmBind = new FakeMapping("key.balm.only");

        assertEquals(PressOutcome.ACTIVE, state.press(balmBind, m -> "key.keyboard.b", dispatcher));
        state.release(balmBind, dispatcher);

        assertEquals(
            List.of("kuma:press:key.balm.only:UNMATCHED", "bridge:press:key.keyboard.b", "bridge:release:key.keyboard.b"),
            dispatcher.events
        );
    }

    @Test void depthLimitSkipsOverflowWithoutRecordingPress() {
        var state = new SyntheticInputState<FakeMapping, String>();
        var dispatcher = new RecordingDispatcher();
        List<FakeMapping> chain = new ArrayList<>();
        for (int i = 0; i <= SyntheticInputState.MAX_DEPTH; i++) {
            chain.add(new FakeMapping("key.chain." + i));
        }

        PressOutcome[] outcomes = new PressOutcome[chain.size()];
        int[] index = {0};
        Runnable triggerNext = new Runnable() {
            @Override public void run() {
                int next = ++index[0];
                if (next < chain.size()) {
                    dispatcher.onBridgePress = this;
                    outcomes[next] = state.press(chain.get(next), m -> "key.keyboard." + next, dispatcher);
                }
            }
        };
        dispatcher.onBridgePress = triggerNext;
        outcomes[0] = state.press(chain.get(0), m -> "key.keyboard.0", dispatcher);

        for (int i = 0; i < SyntheticInputState.MAX_DEPTH; i++) {
            assertEquals(PressOutcome.ACTIVE, outcomes[i], "depth " + i);
            assertTrue(state.isActive(chain.get(i)));
        }
        assertEquals(PressOutcome.SKIPPED, outcomes[SyntheticInputState.MAX_DEPTH]);
        assertFalse(state.isActive(chain.get(SyntheticInputState.MAX_DEPTH)));
    }

    @Test void delayedChordFlushedDuringAnotherPressPreservesPressReleaseOrder() {
        var inputDispatcher = new InputDispatcher();
        inputDispatcher.setTiming(120, 250, true);
        var state = new SyntheticInputState<FakeMapping, String>();
        var bridge = new RecordingDispatcher();

        var shortMapping = new FakeMapping("key.short.alt_j");
        var otherMapping = new FakeMapping("key.other.f8");
        record Queued(FakeMapping mapping, boolean press) {}
        var queue = new ArrayList<Queued>();
        var capturing = new boolean[] {false};

        Runnable shortPress = () -> {
            if (capturing[0]) queue.add(new Queued(shortMapping, true));
            else state.press(shortMapping, m -> "key.keyboard.j", bridge);
        };
        Runnable shortRelease = () -> {
            if (capturing[0]) queue.add(new Queued(shortMapping, false));
            else state.release(shortMapping, bridge);
        };
        Runnable otherPress = () -> {
            if (capturing[0]) queue.add(new Queued(otherMapping, true));
            else state.press(otherMapping, m -> "key.keyboard.f8", bridge);
        };
        Runnable otherRelease = () -> {
            if (capturing[0]) queue.add(new Queued(otherMapping, false));
            else state.release(otherMapping, bridge);
        };

        var chordBindings = List.of(
            new InputDispatcher.Binding("short", io.github.zct_studio.erbium.api.Shortcut.parse("alt+j"),
                InputDispatcher.Gesture.SINGLE, shortPress, shortRelease),
            new InputDispatcher.Binding("long", io.github.zct_studio.erbium.api.Shortcut.parse("alt+j+i"),
                InputDispatcher.Gesture.SINGLE, () -> {}, () -> {})
        );
        var otherBindings = List.of(
            new InputDispatcher.Binding("other", io.github.zct_studio.erbium.api.Shortcut.parse("f8"),
                InputDispatcher.Gesture.SINGLE, otherPress, otherRelease)
        );

        // Press and release short chord Alt+J quickly while preferLongerChords is enabled.
        assertTrue(inputDispatcher.press("key.keyboard.j", java.util.Set.of("key.keyboard.left.alt", "key.keyboard.j"),
            java.util.Set.of(io.github.zct_studio.erbium.api.Shortcut.Modifier.ALT), null, () -> {}, chordBindings, 0L));
        inputDispatcher.release("key.keyboard.j", java.util.Set.of("key.keyboard.left.alt"),
            java.util.Set.of(io.github.zct_studio.erbium.api.Shortcut.Modifier.ALT), 10L);
        inputDispatcher.release("key.keyboard.left.alt", java.util.Set.of(), java.util.Set.of(), 20L);

        // Wait past the 120ms chord delay and press another binding BEFORE tick() runs.
        capturing[0] = true;
        try {
            assertTrue(inputDispatcher.press("key.keyboard.f8", java.util.Set.of("key.keyboard.f8"),
                java.util.Set.of(), null, () -> {}, otherBindings, 200L));
        } finally {
            capturing[0] = false;
        }
        for (Queued item : queue) {
            if (item.press()) state.press(item.mapping(), m -> m == shortMapping ? "key.keyboard.j" : "key.keyboard.f8", bridge);
            else state.release(item.mapping(), bridge);
        }
        inputDispatcher.release("key.keyboard.f8", java.util.Set.of(), java.util.Set.of(), 210L);

        assertEquals(
            List.of("bridge:press:key.keyboard.j", "bridge:release:key.keyboard.j",
                "bridge:press:key.keyboard.f8", "bridge:release:key.keyboard.f8"),
            bridge.events
        );
        assertFalse(state.isActive(shortMapping));
        assertFalse(state.isActive(otherMapping));
    }
}
