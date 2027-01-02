// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.amecs;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.core.ErbiumLog;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.EnumSet;
import net.minecraft.client.KeyMapping;

public final class AmecsKeys {
    private record Bridge(Method current, Method defaults, Method control, Method alt, Method shift,
        Method setControl, Method setAlt, Method setShift, Method unset, Method setBound) {}
    private static final Bridge BRIDGE = detect();
    private static boolean matcherRegistered;

    public static boolean handlesNativeInput() {
        return matcherRegistered;
    }

    private AmecsKeys() {}

    // Amecs dispatches directly from its own key index, bypassing vanilla forAllKeyMappings.
    public static void registerMatcher() {
        String api = "de.siphalor.amecs.key_mapping_matchers.api.";
        try {
            Class<?> matchers = Class.forName(api + "AmecsKeyMappingMatchersApi");
            Class<?> matcher = Class.forName(api + "AmecsKeyMappingIsActiveMatcher");
            Class<?> result = Class.forName(api + "AmecsKeyMappingMatchResult");
            Object pass = result.getField("EXACT_MATCH").get(null);
            Object skip = result.getField("NO_MATCH").get(null);
            Object listener = Proxy.newProxyInstance(matcher.getClassLoader(), new Class<?>[]{matcher},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return switch (method.getName()) {
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == args[0];
                            default -> "Erbium Amecs matcher";
                        };
                    }
                    ClientErbium client = ClientErbium.existing();
                    KeyMapping mapping = (KeyMapping) args[0];
                    return client != null && (client.isCustomVanilla(mapping) || client.isRedirected(mapping))
                        ? skip : pass;
                });
            Object event = matchers.getField("IS_ACTIVE").get(null);
            Class.forName("net.fabricmc.fabric.api.event.Event").getMethod("register", Object.class)
                .invoke(event, listener);
            matcherRegistered = true;
        } catch (ClassNotFoundException absent) {
            // Amecs and its matcher API are optional.
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.warn("Could not register the Amecs key matcher", failure);
        }
    }

    private static Bridge detect() {
        for (String name : new String[]{
            "de.siphalor.amecs.key_modifiers.api.AmecsKeyModifiersApi",
            "de.siphalor.amecs.api.KeyBindingUtils"
        }) {
            try {
                Class<?> api = Class.forName(name, false, AmecsKeys.class.getClassLoader());
                Method current = api.getMethod("getBoundModifiers", KeyMapping.class);
                Class<?> combination = current.getReturnType();
                Method setControl = optionalMethod(combination, "setControl", boolean.class);
                Method setAlt = optionalMethod(combination, "setAlt", boolean.class);
                Method setShift = optionalMethod(combination, "setShift", boolean.class);
                Method unset = optionalMethod(combination, "unset");
                Method setBound = optionalMethod(api, "setBoundModifiers", KeyMapping.class, combination);
                return new Bridge(current, api.getMethod("getDefaultModifiers", KeyMapping.class),
                    combination.getMethod("getControl"), combination.getMethod("getAlt"),
                    combination.getMethod("getShift"), setControl, setAlt, setShift, unset, setBound);
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                // Try the other API generation.
            }
        }
        return null;
    }

    private static Method optionalMethod(Class<?> type, String name, Class<?>... params) {
        try {
            return type.getMethod(name, params);
        } catch (NoSuchMethodException absent) {
            return null;
        }
    }

    public static boolean isJeiAmecs(KeyMapping mapping) {
        return BRIDGE != null && BRIDGE.setControl() != null && mapping != null
            && mapping.getClass().getName().equals("mezz.jei.fabric.input.AmecsKeyMapping");
    }

    public static java.util.Set<Modifier> readModifiers(KeyMapping mapping, boolean defaults) {
        if (BRIDGE == null || mapping == null) return java.util.Set.of();
        try {
            Object combination = (defaults ? BRIDGE.defaults() : BRIDGE.current()).invoke(null, mapping);
            if (combination == null) return java.util.Set.of();
            EnumSet<Modifier> modifiers = EnumSet.noneOf(Modifier.class);
            if (Boolean.TRUE.equals(BRIDGE.control().invoke(combination))) modifiers.add(Modifier.CTRL);
            if (Boolean.TRUE.equals(BRIDGE.alt().invoke(combination))) modifiers.add(Modifier.ALT);
            if (Boolean.TRUE.equals(BRIDGE.shift().invoke(combination))) modifiers.add(Modifier.SHIFT);
            return modifiers;
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return java.util.Set.of();
        }
    }

    public static void writeModifiers(KeyMapping mapping, java.util.Set<Modifier> modifiers) {
        if (BRIDGE == null || BRIDGE.setControl() == null || mapping == null) return;
        try {
            Object combination = BRIDGE.current().invoke(null, mapping);
            if (combination == null) return;
            if (BRIDGE.unset() != null) BRIDGE.unset().invoke(combination);
            BRIDGE.setControl().invoke(combination, modifiers != null && modifiers.contains(Modifier.CTRL));
            BRIDGE.setAlt().invoke(combination, modifiers != null && modifiers.contains(Modifier.ALT));
            BRIDGE.setShift().invoke(combination, modifiers != null && modifiers.contains(Modifier.SHIFT));
            if (BRIDGE.setBound() != null) BRIDGE.setBound().invoke(null, mapping, combination);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            ErbiumLog.warn("Could not update Amecs key modifiers", unavailable);
        }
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
