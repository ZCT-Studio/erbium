// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats.effortless;

import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.mixin.KeyMappingMixin;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.KeyMapping;

/**
 * Compatibility bridge for Effortless Structure ({@code huskuraft/effortless} and forks).
 *
 * <p>Effortless's {@code AbstractWheelScreen#onAnimateTick} checks {@code getAssignedKeyBinds().isKeyDown()},
 * which polls the underlying raw key instead of Erbium's rebound shortcut state. When the wheel's
 * {@link KeyMapping} is customized in Erbium, resolve its physical held state through {@link ClientErbium}
 * so both single-key rebinds and chords keep the radial wheel open until released.
 */
public final class EffortlessCompat {
    private static final Map<Class<?>, Method> ASSIGNED_KEY_METHODS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> KEY_NAME_METHODS = new ConcurrentHashMap<>();

    private EffortlessCompat() {}

    /**
     * Returns whether the wheel screen's assigned keybind is physically held according to Erbium,
     * or {@code null} when Erbium does not override that binding (letting Effortless decide).
     */
    public static Boolean isWheelKeyHeld(Object wheelScreen) {
        if (wheelScreen == null) return null;
        ClientErbium client = ClientErbium.existing();
        if (client == null) return null;
        try {
            Method getAssigned = findMethod(ASSIGNED_KEY_METHODS, wheelScreen.getClass(), "getAssignedKeyBinds");
            if (getAssigned == null) return null;
            Object binding = getAssigned.invoke(wheelScreen);
            if (binding == null) return null;
            Method getName = findMethod(KEY_NAME_METHODS, binding.getClass(), "getName");
            if (getName == null) return null;
            Object nameObj = getName.invoke(binding);
            if (!(nameObj instanceof String name) || name.isBlank()) return null;
            KeyMapping mapping = KeyMappingMixin.erbium$all().get(name);
            if (mapping == null || !client.isCustomVanilla(mapping)) return null;
            return client.isVanillaShortcutPhysicallyHeld(mapping);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Method findMethod(Map<Class<?>, Method> cache, Class<?> type, String name) {
        Method cached = cache.get(type);
        if (cached != null) return cached;
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Method method = current.getDeclaredMethod(name);
                method.setAccessible(true);
                cache.put(type, method);
                return method;
            } catch (NoSuchMethodException ignored) {
            }
        }
        try {
            Method method = type.getMethod(name);
            method.setAccessible(true);
            cache.put(type, method);
            return method;
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }
}
