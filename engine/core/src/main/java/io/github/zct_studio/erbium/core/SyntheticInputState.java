// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Tracks active synthetic input presses, nested dispatch scopes, reentrancy guards,
 * deferred releases, Kuma/Balm routing, and mouse-pre cancellation semantics.
 *
 * @param <T> target key-mapping type (compared by identity)
 * @param <K> resolved event-key type (compared by {@link Object#equals})
 */
public final class SyntheticInputState<T, K> {
    public static final int MAX_DEPTH = 8;

    public enum Route {
        BRIDGE,
        KUMA
    }

    public enum KumaDispatch {
        /** Mapping is not managed by Kuma; caller may fall back to the platform bridge. */
        UNMATCHED,
        /** Mapping is managed by Kuma, but its input context is inactive. */
        INACTIVE,
        /** Mapping was dispatched through Kuma; caller must not dispatch through Balm. */
        DISPATCHED,
        /** Mapping is managed by Kuma, but invoking its callback failed; do not fall back to Balm. */
        FAILED
    }

    public enum PressOutcome {
        /** Press was dispatched (or ref-counted on an already-active press). */
        ACTIVE,
        /** Press was not dispatched (unavailable, invalid key, reentrant, or depth limit). */
        SKIPPED,
        /** Press was canceled by a mouse Pre listener; caller should roll back state updates. */
        CANCELED
    }

    public interface Dispatcher<T, K> {
        boolean isBridgeAvailable();
        boolean isKumaAvailable();
        boolean isFmlBus();
        boolean isInWorld();
        KumaDispatch dispatchKumaPress(T target);
        /**
         * Dispatches a key or mouse event through the platform bridge.
         *
         * @return {@code true} if a mouse Pre listener canceled the event (Post suppressed)
         */
        boolean dispatchBridge(K eventKey, boolean press);
    }

    private static final class ActivePress<K> {
        final K eventKey;
        Route route;
        int refCount = 1;

        ActivePress(K eventKey, Route route) {
            this.eventKey = eventKey;
            this.route = route;
        }
    }

    private T dispatchingTarget;
    private K dispatchingKey;
    private int depth;
    private final Set<T> activeDispatch = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<T, ActivePress<K>> activePresses = new IdentityHashMap<>();
    private final Map<T, ActivePress<K>> deferredReleases = new IdentityHashMap<>();

    public T dispatchingTarget() {
        return dispatchingTarget;
    }

    public K dispatchingKey() {
        return dispatchingKey;
    }

    public boolean isActive(T target) {
        return target != null && activePresses.containsKey(target);
    }

    /**
     * Scoped matching helper for {@code KeyMapping.matches(...)} and {@code isActiveAndMatches(...)}.
     * Only intercepts calls whose {@code suppliedKey} equals the currently dispatching synthetic key;
     * queries for unrelated keys return {@code null} so native matching proceeds normally.
     */
    public Boolean scopedMatch(T candidate, K suppliedKey) {
        T target = dispatchingTarget;
        K eventKey = dispatchingKey;
        if (target == null || eventKey == null || suppliedKey == null) return null;
        if (!eventKey.equals(suppliedKey)) return null;
        return candidate == target;
    }

    /**
     * Scoped {@code getKey()} override during synthetic dispatch:
     * <ul>
     *   <li>For the active synthetic target, returns the dispatched {@code eventKey}.</li>
     *   <li>For an unrelated mapping whose own key collides with {@code eventKey}, returns {@code unknownKey}
     *       so direct {@code mapping.getKey().equals(eventKey)} listeners cannot misfire.</li>
     *   <li>For an unrelated mapping bound to any other key, returns {@code actualKey} untouched.</li>
     * </ul>
     */
    public K scopedKey(T candidate, K actualKey, K unknownKey) {
        T target = dispatchingTarget;
        K eventKey = dispatchingKey;
        if (target == null || eventKey == null) return actualKey;
        if (candidate == target) return eventKey;
        return eventKey.equals(actualKey) ? unknownKey : actualKey;
    }

    public PressOutcome press(T target, Function<T, K> keyResolver, Dispatcher<T, K> dispatcher) {
        if (target == null) return PressOutcome.SKIPPED;
        if (activeDispatch.contains(target)) return PressOutcome.SKIPPED;
        ActivePress<K> existing = activePresses.get(target);
        if (existing != null) {
            existing.refCount++;
            return PressOutcome.ACTIVE;
        }
        if (!dispatcher.isBridgeAvailable() && !dispatcher.isKumaAvailable()) {
            return PressOutcome.SKIPPED;
        }
        if (depth >= MAX_DEPTH) {
            return PressOutcome.SKIPPED;
        }
        K eventKey = keyResolver.apply(target);
        if (eventKey == null) {
            return PressOutcome.SKIPPED;
        }

        // Track the active press with its resolved key before entering listeners so synchronous
        // resetBindings() / releaseAll() during PRESS can queue a paired deferred release.
        ActivePress<K> entry = new ActivePress<>(eventKey, Route.BRIDGE);
        activePresses.put(target, entry);

        boolean dispatched = false;
        boolean canceled = false;
        activeDispatch.add(target);
        T previousTarget = dispatchingTarget;
        K previousKey = dispatchingKey;
        dispatchingTarget = target;
        dispatchingKey = eventKey;
        depth++;
        try {
            // On Fabric/Quilt (non-FML bus), Kuma's WorldInputEvent only fires in-world (screen == null).
            // Route Kuma-managed mappings there and never fall back to Balm even if the callback throws.
            boolean tryKuma = !dispatcher.isFmlBus() && dispatcher.isInWorld() && dispatcher.isKumaAvailable();
            if (tryKuma) {
                KumaDispatch result = dispatcher.dispatchKumaPress(target);
                if (result == KumaDispatch.INACTIVE) return PressOutcome.SKIPPED;
                if (result == KumaDispatch.DISPATCHED || result == KumaDispatch.FAILED) {
                    entry.route = Route.KUMA;
                    dispatched = true;
                }
            }
            if (!dispatched && dispatcher.isBridgeAvailable()) {
                entry.route = Route.BRIDGE;
                canceled = dispatcher.dispatchBridge(eventKey, true);
                dispatched = !canceled;
            }
        } finally {
            depth--;
            dispatchingTarget = previousTarget;
            dispatchingKey = previousKey;
            activeDispatch.remove(target);
            if (!dispatched) {
                activePresses.remove(target);
                deferredReleases.remove(target);
            }
        }

        if (!dispatched) {
            return canceled ? PressOutcome.CANCELED : PressOutcome.SKIPPED;
        }

        ActivePress<K> deferred = deferredReleases.remove(target);
        if (deferred != null && !activePresses.containsKey(target)) {
            dispatchRelease(target, deferred, dispatcher);
        }
        return PressOutcome.ACTIVE;
    }

    public void release(T target, Dispatcher<T, K> dispatcher) {
        if (target == null) return;
        ActivePress<K> entry = activePresses.get(target);
        if (entry == null) return;
        if (entry.refCount > 1) {
            entry.refCount--;
            return;
        }
        activePresses.remove(target);
        dispatchRelease(target, entry, dispatcher);
    }

    public void releaseAll(Dispatcher<T, K> dispatcher) {
        if (activePresses.isEmpty()) return;
        List<Map.Entry<T, ActivePress<K>>> open = List.copyOf(activePresses.entrySet());
        activePresses.clear();
        for (Map.Entry<T, ActivePress<K>> item : open) {
            dispatchRelease(item.getKey(), item.getValue(), dispatcher);
        }
    }

    private void dispatchRelease(T target, ActivePress<K> entry, Dispatcher<T, K> dispatcher) {
        if (entry.route == Route.KUMA) {
            // Kuma WorldInputEvent is press-only; withhold release from Balm to keep pairs consistent.
            return;
        }
        if (!dispatcher.isBridgeAvailable()) return;
        if (depth >= MAX_DEPTH) return;
        if (!activeDispatch.add(target)) {
            deferredReleases.put(target, entry);
            return;
        }
        T previousTarget = dispatchingTarget;
        K previousKey = dispatchingKey;
        dispatchingTarget = target;
        dispatchingKey = entry.eventKey;
        depth++;
        try {
            dispatcher.dispatchBridge(entry.eventKey, false);
        } finally {
            depth--;
            dispatchingTarget = previousTarget;
            dispatchingKey = previousKey;
            activeDispatch.remove(target);
        }
    }
}
