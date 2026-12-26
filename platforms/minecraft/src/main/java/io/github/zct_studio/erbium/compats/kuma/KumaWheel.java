// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats.kuma;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.InputDispatcher;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;

public final class KumaWheel {
    private final Map<Object, InputDispatcher.Binding> managed = new IdentityHashMap<>();
    private final Map<Object, Boolean> pressed = new IdentityHashMap<>();
    private Object dispatching;

    public static boolean supports(KeyMapping mapping) {
        return KumaKeys.supportsWheel(KumaKeys.managed(mapping));
    }

    public static boolean supports(KumaKeys.VirtualEntry entry) {
        return KumaKeys.supportsWheel(entry.managed());
    }

    public void refresh(Map<String, Gesture> gestures, Collection<KeyMapping> mappings) {
        managed.clear();
        if (gestures.entrySet().stream().noneMatch(e -> e.getValue().isWheel()
                && (e.getKey().startsWith("minecraft:") || e.getKey().startsWith("kuma:")))) return;
        for (var mapping : mappings) {
            String ref = "minecraft:" + mapping.getName();
            var gesture = gestures.get(ref);
            if (gesture == null || !gesture.isWheel() || mapping.getName().startsWith("key.debug.")) continue;
            var target = KumaKeys.managed(mapping);
            if (target != null) register(target, ref, KumaKeys.shortcut(mapping, false), gesture, mapping);
        }
        for (var entry : KumaKeys.virtualEntries(mappings)) {
            var gesture = gestures.get(entry.ref());
            if (gesture != null && gesture.isWheel()) register(entry.managed(), entry.ref(), entry.shortcut(), gesture, null);
        }
    }

    private void register(Object target, String ref, Shortcut shortcut, Gesture gesture, KeyMapping mapping) {
        if (!KumaKeys.supportsWheel(target) || !InputDispatcher.supportsWheelShortcut(shortcut)) return;
        managed.put(target, new InputDispatcher.Binding(ref, shortcut, gesture, () -> {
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
        }));
    }

    public void addBindings(List<InputDispatcher.Binding> target) {
        managed.values().stream().sorted(java.util.Comparator.comparing(InputDispatcher.Binding::id)).forEach(target::add);
    }

    public boolean suppressNative(Object target) {
        return managed.containsKey(target) && dispatching != target;
    }

    public Boolean pressed(Object target) {
        return managed.containsKey(target) ? pressed.containsKey(target) : null;
    }
}
