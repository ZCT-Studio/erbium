// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.rei;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.compats.Compats;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import io.github.zct_studio.erbium.core.ErbiumLog;

public final class ReiKeys {
    public static final String CATEGORY = "Roughly Enough Items";

    private record BindingSpec(String field, String translationKey) {}

    private static final List<BindingSpec> SPECS = List.of(
        new BindingSpec("recipeKeybind", "config.rei.options.input.recipe"),
        new BindingSpec("usageKeybind", "config.rei.options.input.usage"),
        new BindingSpec("hideKeybind", "config.rei.options.input.hide"),
        new BindingSpec("previousPageKeybind", "config.rei.options.input.previous_page"),
        new BindingSpec("nextPageKeybind", "config.rei.options.input.next_page"),
        new BindingSpec("focusSearchFieldKeybind", "config.rei.options.input.focus_search"),
        new BindingSpec("copyRecipeIdentifierKeybind", "config.rei.options.input.copy_recipe_id"),
        new BindingSpec("favoriteKeybind", "config.rei.options.input.favorite"),
        new BindingSpec("previousScreenKeybind", "config.rei.options.input.back")
    );

    public record Entry(String ref, String fieldName, String name, Shortcut shortcut, Shortcut defaults,
                        boolean modified, Object defaultKeyCode) {
        public String category() { return CATEGORY; }
        public KeyContext context() { return KeyContext.GUI; }
    }

    private record Bridge(
        Method getConfigManager,
        Method getConfig,
        Method saveConfig,
        Method getConfigScreen,
        Class<?> modifierKeyCodeClass,
        Method mkcOf,
        Method mkcUnknown,
        Method mkcGetKeyCode,
        Method mkcGetModifier,
        Method modOf,
        Method modHasAlt,
        Method modHasControl,
        Method modHasShift
    ) {}

    private static volatile boolean initialized;
    private static Bridge bridge;
    private static volatile boolean dirty;

    static {
        Compats.register(ReiKeys::flush);
    }

    private ReiKeys() {}

    public static boolean isPresent() {
        return bridge() != null;
    }

    public static boolean hasConfigScreen() {
        Bridge api = bridge();
        return api != null && api.getConfigScreen() != null && api.getConfigManager() != null;
    }

    public static Screen createConfigScreen(Screen parent) {
        Bridge api = bridge();
        if (api == null || api.getConfigScreen() == null) return null;
        try {
            Object manager = api.getConfigManager().invoke(null);
            if (manager == null) return null;
            Object screen = api.getConfigScreen().invoke(manager, parent);
            return screen instanceof Screen s ? s : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to open REI config screen", e);
            return null;
        }
    }

    public static List<Entry> entries() {
        Bridge api = bridge();
        if (api == null) return List.of();
        try {
            Object keyBindings = keyBindingsObject(api);
            if (keyBindings == null) return List.of();
            Field nativeField = optionalField(keyBindings.getClass(), "useNativeKeybinds");
            if (nativeField != null && Boolean.TRUE.equals(nativeField.get(keyBindings))) {
                return List.of();
            }
            Object defaultHolder = null;
            try {
                var ctor = keyBindings.getClass().getDeclaredConstructor();
                ctor.setAccessible(true);
                defaultHolder = ctor.newInstance();
            } catch (ReflectiveOperationException | RuntimeException ignored) {}

            List<Entry> result = new ArrayList<>();
            for (BindingSpec spec : SPECS) {
                Field field = optionalField(keyBindings.getClass(), spec.field());
                if (field == null || !api.modifierKeyCodeClass().isAssignableFrom(field.getType())) continue;
                Object currentMkc = field.get(keyBindings);
                Object defaultMkc = defaultHolder != null ? field.get(defaultHolder) : api.mkcUnknown().invoke(null);
                Shortcut current = toShortcut(api, currentMkc);
                Shortcut defaults = toShortcut(api, defaultMkc);
                String name = Component.translatable(spec.translationKey()).getString();
                boolean modified = !Objects.equals(current, defaults);
                result.add(new Entry("rei:" + spec.field(), spec.field(), name, current, defaults, modified, defaultMkc));
            }
            return result;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to read REI keybinds", e);
            return List.of();
        }
    }

    public static void setShortcut(Entry entry, Shortcut shortcut) {
        Bridge api = bridge();
        if (api == null || entry == null) return;
        try {
            Object keyBindings = keyBindingsObject(api);
            if (keyBindings == null) return;
            Field field = optionalField(keyBindings.getClass(), entry.fieldName());
            if (field == null) return;
            Object mkc = toModifierKeyCode(api, shortcut);
            field.set(keyBindings, mkc);
            dirty = true;
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not update REI keybind: " + e.getMessage(), e);
        }
    }

    public static void reset(Entry entry) {
        Bridge api = bridge();
        if (api == null || entry == null) return;
        try {
            Object keyBindings = keyBindingsObject(api);
            if (keyBindings == null) return;
            Field field = optionalField(keyBindings.getClass(), entry.fieldName());
            if (field == null) return;
            Object value = entry.defaultKeyCode() != null ? entry.defaultKeyCode() : api.mkcUnknown().invoke(null);
            field.set(keyBindings, value);
            dirty = true;
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not reset REI keybind: " + e.getMessage(), e);
        }
    }

    public static void flush() {
        if (!dirty) return;
        dirty = false;
        Bridge api = bridge();
        if (api == null) return;
        try {
            save(api);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to save REI config", e);
        }
    }

    private static void save(Bridge api) throws ReflectiveOperationException {
        Object manager = api.getConfigManager().invoke(null);
        if (manager != null && api.saveConfig() != null) {
            api.saveConfig().invoke(manager);
        }
    }

    private static Object keyBindingsObject(Bridge api) throws ReflectiveOperationException {
        Object manager = api.getConfigManager().invoke(null);
        if (manager == null) return null;
        Object config = api.getConfig().invoke(manager);
        if (config == null) return null;
        Field basicsField = optionalField(config.getClass(), "basics");
        if (basicsField == null) return null;
        Object basics = basicsField.get(config);
        if (basics == null) return null;
        Field kbField = optionalField(basics.getClass(), "keyBindings");
        return kbField == null ? null : kbField.get(basics);
    }

    private static Shortcut toShortcut(Bridge api, Object mkc) throws ReflectiveOperationException {
        if (mkc == null) return null;
        Object rawKey = api.mkcGetKeyCode().invoke(mkc);
        if (!(rawKey instanceof InputConstants.Key key) || key.equals(InputConstants.UNKNOWN)) return null;
        Object rawMod = api.mkcGetModifier().invoke(mkc);
        Set<Modifier> modifiers = EnumSet.noneOf(Modifier.class);
        if (rawMod != null) {
            if (Boolean.TRUE.equals(api.modHasAlt().invoke(rawMod))) modifiers.add(Modifier.ALT);
            if (Boolean.TRUE.equals(api.modHasControl().invoke(rawMod))) modifiers.add(Modifier.CTRL);
            if (Boolean.TRUE.equals(api.modHasShift().invoke(rawMod))) modifiers.add(Modifier.SHIFT);
        }
        String name = key.getName();
        if (name.equals(Shortcut.ESCAPE) && modifiers.isEmpty()) return null;
        return new Shortcut(name, modifiers);
    }

    private static Object toModifierKeyCode(Bridge api, Shortcut shortcut) throws ReflectiveOperationException {
        if (shortcut == null || shortcut.keys().stream().anyMatch(io.github.zct_studio.erbium.client.ClientErbium.WHEEL_KEYS::contains)) {
            return api.mkcUnknown().invoke(null);
        }
        boolean alt = shortcut.modifiers().contains(Modifier.ALT);
        boolean ctrl = shortcut.modifiers().contains(Modifier.CTRL);
        boolean shift = shortcut.modifiers().contains(Modifier.SHIFT);
        String mainKey = null;
        List<String> keys = shortcut.keys();
        if (keys.size() == 1) {
            mainKey = keys.get(0);
        } else {
            for (String key : keys) {
                switch (key) {
                    case "key.keyboard.left.alt", "key.keyboard.right.alt" -> alt = true;
                    case "key.keyboard.left.control", "key.keyboard.right.control" -> ctrl = true;
                    case "key.keyboard.left.shift", "key.keyboard.right.shift" -> shift = true;
                    default -> { if (mainKey == null) mainKey = key; }
                }
            }
            if (mainKey == null && !keys.isEmpty()) mainKey = keys.get(keys.size() - 1);
        }
        if (mainKey == null) return api.mkcUnknown().invoke(null);
        InputConstants.Key mcKey;
        try {
            mcKey = InputConstants.getKey(mainKey);
        } catch (IllegalArgumentException ignored) {
            return api.mkcUnknown().invoke(null);
        }
        if (mcKey.equals(InputConstants.UNKNOWN)) return api.mkcUnknown().invoke(null);
        Object mod = api.modOf().invoke(null, alt, ctrl, shift);
        return api.mkcOf().invoke(null, mcKey, mod);
    }

    private static Bridge bridge() {
        if (initialized) return bridge;
        synchronized (ReiKeys.class) {
            if (initialized) return bridge;
            try {
                Class<?> configManager = loadClass("me.shedaniel.rei.api.client.config.ConfigManager");
                Class<?> modifierKeyCode = loadClass("me.shedaniel.clothconfig2.api.ModifierKeyCode");
                Class<?> modifier = loadClass("me.shedaniel.clothconfig2.api.Modifier");
                bridge = new Bridge(
                    configManager.getMethod("getInstance"),
                    configManager.getMethod("getConfig"),
                    optionalMethod(configManager, "saveConfig"),
                    optionalMethod(configManager, "getConfigScreen", Screen.class),
                    modifierKeyCode,
                    modifierKeyCode.getMethod("of", InputConstants.Key.class, modifier),
                    modifierKeyCode.getMethod("unknown"),
                    modifierKeyCode.getMethod("getKeyCode"),
                    modifierKeyCode.getMethod("getModifier"),
                    modifier.getMethod("of", boolean.class, boolean.class, boolean.class),
                    modifier.getMethod("hasAlt"),
                    modifier.getMethod("hasControl"),
                    modifier.getMethod("hasShift")
                );
            } catch (ClassNotFoundException ignored) {
                bridge = null;
            } catch (ReflectiveOperationException e) {
                ErbiumLog.warn("Detected REI but could not bind reflection bridge", e);
                bridge = null;
            }
            initialized = true;
            return bridge;
        }
    }

    private static Class<?> loadClass(String name) throws ClassNotFoundException {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException first) {
            ClassLoader context = Thread.currentThread().getContextClassLoader();
            if (context == null) throw first;
            try {
                return Class.forName(name, true, context);
            } catch (ClassNotFoundException ignored) {
                throw first;
            }
        }
    }

    private static Field optionalField(Class<?> owner, String name) {
        Class<?> current = owner;
        while (current != null && current != Object.class) {
            try {
                Field f = current.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private static Method optionalMethod(Class<?> owner, String name, Class<?>... params) {
        try {
            return owner.getMethod(name, params);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
