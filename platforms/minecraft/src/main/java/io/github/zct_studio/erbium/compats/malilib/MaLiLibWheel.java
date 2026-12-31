// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.malilib;

import io.github.zct_studio.erbium.core.InputDispatcher;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class MaLiLibWheel {
    public interface Key {
        void erbium$setPressed(boolean pressed);
    }

    private final Map<Object, Boolean> managed = new IdentityHashMap<>();
    private final List<InputDispatcher.Binding> bindings = new ArrayList<>();

    public static boolean supports(MaLiLibKeys.Entry entry) {
        return entry.keybind() instanceof Key && entry.settings().context() != MaLiLibKeys.Context.GUI
            && InputDispatcher.supportsWheelShortcut(entry.shortcut());
    }

    public void refresh(Map<String, Gesture> gestures) {
        managed.clear();
        bindings.clear();
        if (gestures.entrySet().stream().noneMatch(e -> e.getKey().startsWith("malilib:") && e.getValue().isWheel())) return;
        for (var entry : MaLiLibKeys.entries()) {
            var gesture = gestures.get(entry.ref());
            if (gesture == null || !gesture.isWheel() || !supports(entry)) continue;
            var key = (Key) entry.keybind();
            if (managed.put(key, Boolean.TRUE) != null) continue;
            bindings.add(new InputDispatcher.Binding(entry.ref(), entry.shortcut(), gesture,
                () -> key.erbium$setPressed(true), () -> key.erbium$setPressed(false)));
        }
    }

    public boolean contains(Object key) { return managed.containsKey(key); }

    public void addBindings(List<InputDispatcher.Binding> target) {
        target.addAll(bindings);
    }
}
