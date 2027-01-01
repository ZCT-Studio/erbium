// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.oneconfig;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.ErbiumLog;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;

public final class OneConfigCompat {
    private record Binding(String nativeValue, String value, Gesture gesture, Consumer<Boolean> action) {}

    private final Map<KeyMapping, Binding> applied = new HashMap<>();
    private KeyMapping[] previousMappings;
    private Map<String, String> previousOverrides;
    private Map<String, Gesture> previousGestures;
    private long retryAfter;
    private boolean resolved;
    private Method instance;
    private Method bindFor;
    private Method rebind;
    private Method unbind;
    private Method reset;

    private final java.util.Set<KeyMapping> mirrors = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private static final Method OPEN_UI = findOpenUi();

    private static Method findOpenUi() {
        try {
            return Class.forName("org.polyfrost.oneconfig.api.ui.v1.OneConfigUI", false,
                OneConfigCompat.class.getClassLoader()).getMethod("open");
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    public static boolean hasScreen() { return OPEN_UI != null; }

    public static boolean openScreen() {
        if (OPEN_UI == null) return false;
        try {
            OPEN_UI.invoke(null);
            return true;
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.warn("Could not open OneConfig", failure);
            return false;
        }
    }

    public boolean owns(KeyMapping mapping) {
        if (mapping == null) return false;
        if (mirrors.contains(mapping)) return true;
        String name = mapping.getName();
        return name.startsWith("oneconfig.") || name.startsWith("key.oneconfig.")
            || mapping.getClass().getName().startsWith("org.polyfrost.oneconfig.");
    }

    public boolean hasNativeBridge(KeyMapping mapping) {
        return instance != null && owns(mapping);
    }

    public boolean manages(KeyMapping mapping) {
        return applied.containsKey(mapping);
    }

    public boolean dispatches(KeyMapping mapping) {
        Binding binding = applied.get(mapping);
        return binding != null && binding.action() != null;
    }

    public String nativeKey(KeyMapping mapping) {
        Binding binding = applied.get(mapping);
        return binding == null ? mapping.saveString() : binding.nativeValue();
    }

    public Shortcut shortcut(KeyMapping mapping) {
        String value = applied.get(mapping).value();
        return value == null || value.isEmpty() ? null : Shortcut.parse(value);
    }

    public void trigger(KeyMapping mapping, boolean pressed) {
        Binding binding = applied.get(mapping);
        if (binding != null && binding.action() != null) binding.action().accept(pressed);
    }

    public boolean sync(KeyMapping[] mappings, Map<String, String> overrides, Map<String, Gesture> gestures) {
        if (resolved && instance == null) return false;
        if (Arrays.equals(mappings, previousMappings) && overrides.equals(previousOverrides)
                && gestures.equals(previousGestures)) return false;
        if (retryAfter != 0 && System.nanoTime() < retryAfter
                && overrides.equals(previousOverrides) && gestures.equals(previousGestures)) return false;
        boolean changed = false;
        try {
            if (!resolved) {
                Class<?> type = Class.forName("org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindBridgeImpl",
                    false, OneConfigCompat.class.getClassLoader());
                bindFor = type.getMethod("bindFor", KeyMapping.class);
                rebind = type.getMethod("menuRebind", KeyMapping.class, int[].class, int[].class, boolean.class);
                unbind = type.getMethod("menuUnbind", KeyMapping.class);
                reset = type.getMethod("menuReset", KeyMapping.class);
                instance = type.getMethod("instance");
                resolved = true;
            }
            Object bridge = instance.invoke(null);
            if (bridge == null) return false;
            // OneConfig mirrors other mods' keys as plain KeyMappings with the original names.
            if (!Arrays.equals(mappings, previousMappings)) {
                var registered = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<KeyMapping, Boolean>());
                for (KeyMapping mapping : mappings) {
                    if (bindFor.invoke(bridge, mapping) != null) registered.add(mapping);
                }
                changed = !registered.equals(mirrors);
                mirrors.clear();
                mirrors.addAll(registered);
            }
            previousMappings = null;
            retryAfter = 0;
            boolean success = true;
            for (KeyMapping mapping : mappings) {
                String id = "minecraft:" + mapping.getName();
                String value = overrides.get(id);
                Gesture gesture = owns(mapping) ? Gesture.SINGLE : gestures.getOrDefault(id, Gesture.SINGLE);
                Binding old = applied.get(mapping);
                if (value == null && gesture == Gesture.SINGLE && old == null) continue;
                String nativeValue = nativeKey(mapping);
                if (value == null && gesture != Gesture.SINGLE) value = nativeValue;
                if (old != null && old.value() != null && old.value().equals(value) && gesture == old.gesture()) continue;
                try {
                    Object bind = bindFor.invoke(bridge, mapping);
                    if (bind == null && old == null && !mapping.getName().startsWith("oneconfig.")) continue;
                    if (bind == null) throw new IllegalStateException("Missing OneConfig binding");
                    if (value == null) {
                        if (!(boolean) reset.invoke(bridge, mapping)) throw new IllegalStateException("menuReset failed");
                        applied.remove(mapping);
                    } else {
                        Consumer<Boolean> action = null;
                        if (!owns(mapping) && !value.isEmpty() && (gesture != Gesture.SINGLE || Shortcut.parse(value).keys().stream()
                                .anyMatch(key -> key.startsWith("key.mouse.scroll.") || key.startsWith("scancode.")))) {
                            Shortcut.parse(value);
                            action = actionFor(mapping, bind);
                            if (action == null) throw new IllegalStateException("Missing OneConfig action");
                            if (!(boolean) rebind.invoke(bridge, mapping, new int[0], new int[0], false))
                                throw new IllegalStateException("Could not suspend native binding");
                        } else if (!apply(bridge, mapping, value)) {
                            throw new IllegalStateException("OneConfig rejected the shortcut");
                        }
                        applied.put(mapping, new Binding(nativeValue, value, gesture, action));
                    }
                    changed = true;
                } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
                    success = false;
                    // keep orig-key for retries, but never dispatch the prev profile's action.
                    applied.put(mapping, new Binding(nativeValue, null, gesture, null));
                    changed |= old == null || old.value() != null;
                    try {
                        if (!(boolean) unbind.invoke(bridge, mapping))
                            failure.addSuppressed(new IllegalStateException("OneConfig refused to unbind the old key"));
                    } catch (ReflectiveOperationException | LinkageError | RuntimeException cleanup) {
                        failure.addSuppressed(cleanup);
                    }
                    if (old == null || old.value() != null)
                        ErbiumLog.warn("Could not synchronize " + id + "; disabled Erbium dispatch and will retry", failure);
                }
            }
            if (success) {
                previousMappings = mappings.clone();
                previousOverrides = Map.copyOf(overrides);
                previousGestures = Map.copyOf(gestures);
            } else {
                previousOverrides = Map.copyOf(overrides);
                previousGestures = Map.copyOf(gestures);
                retryAfter = System.nanoTime() + 1_000_000_000L;
            }
        } catch (ClassNotFoundException ignored) {
            resolved = true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            retryAfter = System.nanoTime() + 1_000_000_000L;
            ErbiumLog.warn("Could not synchronize OneConfig keybinds", failure);
        }
        return changed;
    }

    private static Consumer<Boolean> actionFor(KeyMapping mapping, Object bind) throws ReflectiveOperationException {
        // OneConfig registers the menu actions separately from the settings' keybind objects.
        String fieldName = switch (mapping.getName()) {
            case "oneconfig.preferences.keybind.title" -> "openAction";
            case "oneconfig.preferences.minimal_keybind.title" -> "minimalOpenAction";
            default -> null;
        };
        Object action;
        if (fieldName == null) {
            action = bind.getClass().getMethod("getAction").invoke(bind);
        } else {
            Class<?> config = Class.forName("org.polyfrost.oneconfig.internal.OneConfigConfig", false,
                bind.getClass().getClassLoader());
            var field = config.getDeclaredField(fieldName);
            field.setAccessible(true);
            action = field.get(null);
        }
        if (action == null) return null;
        Method invoke = Class.forName("kotlin.jvm.functions.Function1", false, bind.getClass().getClassLoader())
            .getMethod("invoke", Object.class);
        return pressed -> {
            try {
                invoke.invoke(action, pressed);
            } catch (ReflectiveOperationException | RuntimeException failure) {
                ErbiumLog.warn("Could not trigger OneConfig keybind", failure);
            }
        };
    }

    private boolean apply(Object bridge, KeyMapping mapping, String value) throws ReflectiveOperationException {
        if (value.isEmpty()) return (boolean) unbind.invoke(bridge, mapping);
        Shortcut shortcut = Shortcut.parse(value);
        var keys = new ArrayList<Integer>();
        var buttons = new ArrayList<Integer>();
        for (var modifier : shortcut.modifiers()) {
            keys.add(switch (modifier) {
                case CTRL -> InputConstants.getKey("key.keyboard.left.control").getValue();
                case SHIFT -> InputConstants.getKey("key.keyboard.left.shift").getValue();
                case ALT -> InputConstants.getKey("key.keyboard.left.alt").getValue();
                case SUPER -> InputConstants.getKey("key.keyboard.left.win").getValue();
            });
        }
        for (String name : shortcut.keys()) {
            if (io.github.zct_studio.erbium.client.ClientErbium.WHEEL_KEYS.contains(name)) {
                return (boolean) unbind.invoke(bridge, mapping);
            }
            InputConstants.Key key;
            try {
                key = InputConstants.getKey(name);
            } catch (IllegalArgumentException ignored) {
                return false;
            }
            if (key.getType() == InputConstants.Type.MOUSE) buttons.add(key.getValue());
            else if (name.startsWith("key.keyboard.")) keys.add(key.getValue());
            else if (owns(mapping)) return (boolean) unbind.invoke(bridge, mapping);
            else return false;
        }
        return (boolean) rebind.invoke(bridge, mapping, keys.stream().mapToInt(Integer::intValue).toArray(),
            buttons.stream().mapToInt(Integer::intValue).toArray(), true);
    }
}
