// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.amecs;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import java.lang.reflect.Method;
import java.util.EnumSet;
import net.minecraft.client.KeyMapping;

public final class AmecsKeys {
    private record Bridge(Method current, Method defaults, Method control, Method alt, Method shift) {}
    private static final Bridge BRIDGE = detect();

    private AmecsKeys() {}

    private static Bridge detect() {
        for (String name : new String[]{
            "de.siphalor.amecs.key_modifiers.api.AmecsKeyModifiersApi",
            "de.siphalor.amecs.api.KeyBindingUtils"
        }) {
            try {
                Class<?> api = Class.forName(name, false, AmecsKeys.class.getClassLoader());
                Method current = api.getMethod("getBoundModifiers", KeyMapping.class);
                Class<?> combination = current.getReturnType();
                return new Bridge(current, api.getMethod("getDefaultModifiers", KeyMapping.class),
                    combination.getMethod("getControl"), combination.getMethod("getAlt"),
                    combination.getMethod("getShift"));
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                // Try the other API generation.
            }
        }
        return null;
    }

    public static Shortcut display(KeyMapping mapping, Shortcut original, boolean defaults) {
        if (BRIDGE == null || original == null) return original;
        try {
            Object combination = (defaults ? BRIDGE.defaults() : BRIDGE.current()).invoke(null, mapping);
            if (combination == null) return original;
            EnumSet<Modifier> modifiers = EnumSet.noneOf(Modifier.class);
            modifiers.addAll(original.modifiers());
            if (Boolean.TRUE.equals(BRIDGE.control().invoke(combination))) modifiers.add(Modifier.CTRL);
            if (Boolean.TRUE.equals(BRIDGE.alt().invoke(combination))) modifiers.add(Modifier.ALT);
            if (Boolean.TRUE.equals(BRIDGE.shift().invoke(combination))) modifiers.add(Modifier.SHIFT);
            if (modifiers.equals(original.modifiers()) || original.keys().size() + modifiers.size() > 4) return original;
            return new Shortcut(original.keys(), modifiers);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return original;
        }
    }
}
