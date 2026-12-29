// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.kuma;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.InputDispatcher;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;

public final class KumaWheel {
    public record SubTrigger(Shortcut shortcut, Gesture gesture) {}

    private final Map<Object, InputDispatcher.Binding> managed = new IdentityHashMap<>();
    private final List<InputDispatcher.Binding> subBindings = new ArrayList<>();
    private final Map<Object, Boolean> pressed = new IdentityHashMap<>();
    private Object dispatching;

    public static boolean supports(KeyMapping mapping) {
        return KumaKeys.supportsWheel(KumaKeys.managed(mapping));
    }

    public static boolean supports(KumaKeys.VirtualEntry entry) {
        return KumaKeys.supportsWheel(entry.managed());
    }

    public void refresh(Map<String, Gesture> gestures, Map<String, List<SubTrigger>> allSubs, Collection<KeyMapping> mappings) {
        managed.clear();
        subBindings.clear();
        boolean hasWheel = gestures.entrySet().stream().anyMatch(e -> e.getValue().isWheel()
            && (e.getKey().startsWith("minecraft:") || e.getKey().startsWith("kuma:")));
        boolean hasSubs = allSubs != null && allSubs.entrySet().stream().anyMatch(e -> !e.getValue().isEmpty()
            && (e.getKey().startsWith("minecraft:") || e.getKey().startsWith("kuma:")));
        if (!hasWheel && !hasSubs) return;
        for (var mapping : mappings) {
            String ref = "minecraft:" + mapping.getName();
            var gesture = gestures.get(ref);
            var subs = allSubs == null ? List.<SubTrigger>of() : allSubs.getOrDefault(ref, List.of());
            boolean wantWheel = gesture != null && gesture.isWheel() && !mapping.getName().startsWith("key.debug.");
            if (!wantWheel && subs.isEmpty()) continue;
            var target = KumaKeys.managed(mapping);
            if (target == null) continue;
            if (wantWheel) register(target, ref, KumaKeys.shortcut(mapping, false), gesture, mapping);
            if (!subs.isEmpty()) registerSubs(target, ref, subs, mapping);
        }
        for (var entry : KumaKeys.virtualEntries(mappings)) {
            var gesture = gestures.get(entry.ref());
            var subs = allSubs == null ? List.<SubTrigger>of() : allSubs.getOrDefault(entry.ref(), List.of());
            if (gesture != null && gesture.isWheel()) register(entry.managed(), entry.ref(), entry.shortcut(), gesture, null);
            if (!subs.isEmpty()) registerSubs(entry.managed(), entry.ref(), subs, null);
        }
    }

    private void register(Object target, String ref, Shortcut shortcut, Gesture gesture, KeyMapping mapping) {
        if (!KumaKeys.supportsWheel(target) || !InputDispatcher.supportsWheelShortcut(shortcut)) return;
        managed.put(target, createBinding(target, ref, shortcut, gesture, mapping));
    }

    private void registerSubs(Object target, String ref, List<SubTrigger> subs, KeyMapping mapping) {
        if (!KumaKeys.supportsWheel(target)) return;
        for (int i = 0; i < subs.size(); i++) {
            var sub = subs.get(i);
            if (sub == null || sub.shortcut() == null) continue;
            subBindings.add(createBinding(target, ref + "#sub:" + i, sub.shortcut(), sub.gesture(), mapping));
        }
    }

    private InputDispatcher.Binding createBinding(Object target, String id, Shortcut shortcut, Gesture gesture, KeyMapping mapping) {
        return new InputDispatcher.Binding(id, shortcut, gesture, () -> {
            pressed.put(target, Boolean.TRUE);
            if (mapping != null) mapping.setDown(true);
            var previous = dispatching;
            dispatching = target;
            try {
                KumaKeys.dispatchWheel(target, shortcut);
            } finally {
                dispatching = previous;
            }
        }, () -> {
            pressed.remove(target);
            if (mapping != null) mapping.setDown(false);
        });
    }

    public void addBindings(List<InputDispatcher.Binding> target) {
        managed.values().stream().sorted(java.util.Comparator.comparing(InputDispatcher.Binding::id)).forEach(target::add);
        subBindings.stream().sorted(java.util.Comparator.comparing(InputDispatcher.Binding::id)).forEach(target::add);
    }

    public boolean suppressNative(Object target) {
        return managed.containsKey(target) && dispatching != target;
    }

    public Boolean pressed(Object target) {
        if (pressed.containsKey(target)) return Boolean.TRUE;
        return managed.containsKey(target) ? Boolean.FALSE : null;
    }
}
