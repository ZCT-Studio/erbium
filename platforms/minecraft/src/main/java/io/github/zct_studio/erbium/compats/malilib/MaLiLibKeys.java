// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.malilib;

import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.compats.Compats;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import io.github.zct_studio.erbium.core.ErbiumLog;

public final class MaLiLibKeys {

    public enum Trigger {
        PRESS, RELEASE, BOTH;

        public Trigger next() {
            Trigger[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    public enum Context {
        INGAME, GUI, ANY;

        public Context next() {
            Context[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public KeyContext toKeyContext() {
            return switch (this) {
                case INGAME -> KeyContext.IN_GAME;
                case GUI -> KeyContext.GUI;
                case ANY -> KeyContext.UNIVERSAL;
            };
        }
    }

    public record Settings(Context context, Trigger activateOn, boolean allowExtraKeys, boolean orderSensitive,
                           boolean exclusive, boolean cancel, boolean allowEmpty, boolean supportsAllowEmpty) {
        public Settings withContext(Context value) { return new Settings(value, activateOn, allowExtraKeys, orderSensitive, exclusive, cancel, allowEmpty, supportsAllowEmpty); }
        public Settings withActivateOn(Trigger value) { return new Settings(context, value, allowExtraKeys, orderSensitive, exclusive, cancel, allowEmpty, supportsAllowEmpty); }
        public Settings withAllowExtraKeys(boolean value) { return new Settings(context, activateOn, value, orderSensitive, exclusive, cancel, allowEmpty, supportsAllowEmpty); }
        public Settings withOrderSensitive(boolean value) { return new Settings(context, activateOn, allowExtraKeys, value, exclusive, cancel, allowEmpty, supportsAllowEmpty); }
        public Settings withExclusive(boolean value) { return new Settings(context, activateOn, allowExtraKeys, orderSensitive, value, cancel, allowEmpty, supportsAllowEmpty); }
        public Settings withCancel(boolean value) { return new Settings(context, activateOn, allowExtraKeys, orderSensitive, exclusive, value, allowEmpty, supportsAllowEmpty); }
        public Settings withAllowEmpty(boolean value) { return new Settings(context, activateOn, allowExtraKeys, orderSensitive, exclusive, cancel, value, supportsAllowEmpty); }
    }

    public record Entry(String ref, String modName, String category, String subCategory, String name,
                        Shortcut shortcut, Shortcut defaults, Settings settings, boolean settingsModified,
                        boolean hasToggle, boolean toggled, boolean modified, Object hotkey, Object keybind) {
        public Trigger trigger() { return settings.activateOn(); }
        public KeyContext context() { return settings.context().toKeyContext(); }
    }

    private static final Map<String, String> MALILIB_TO_MC = Map.ofEntries(
        Map.entry("RETURN", "key.keyboard.enter"),
        Map.entry("GRAVE", "key.keyboard.grave.accent"),
        Map.entry("LEFT_SUPER", "key.keyboard.left.win"),
        Map.entry("RIGHT_SUPER", "key.keyboard.right.win"),
        Map.entry("LEFT_GUI", "key.keyboard.left.win"),
        Map.entry("RIGHT_GUI", "key.keyboard.right.win"),
        Map.entry("KP_PLUS", "key.keyboard.keypad.add"),
        Map.entry("KP_MINUS", "key.keyboard.keypad.subtract"),
        Map.entry("KP_EQUALS", "key.keyboard.keypad.equal"),
        Map.entry("MOUSE_LEFT", "key.mouse.left"),
        Map.entry("BUTTON_1", "key.mouse.left"),
        Map.entry("MOUSE_RIGHT", "key.mouse.right"),
        Map.entry("BUTTON_2", "key.mouse.right"),
        Map.entry("MOUSE_MIDDLE", "key.mouse.middle"),
        Map.entry("BUTTON_3", "key.mouse.middle"),
        Map.entry("MOUSE_BACK", "key.mouse.4"),
        Map.entry("BUTTON_4", "key.mouse.4"),
        Map.entry("MOUSE_FORWARD", "key.mouse.5"),
        Map.entry("BUTTON_5", "key.mouse.5"),
        Map.entry("MOUSE_EXTRA_3", "key.mouse.6"),
        Map.entry("BUTTON_6", "key.mouse.6"),
        Map.entry("MOUSE_EXTRA_4", "key.mouse.7"),
        Map.entry("BUTTON_7", "key.mouse.7"),
        Map.entry("MOUSE_EXTRA_5", "key.mouse.8"),
        Map.entry("BUTTON_8", "key.mouse.8")
    );

    private static final Map<String, List<String>> MC_TO_MALILIB_CANDIDATES = Map.ofEntries(
        Map.entry("key.keyboard.enter", List.of("ENTER", "RETURN")),
        Map.entry("key.keyboard.grave.accent", List.of("GRAVE_ACCENT", "GRAVE")),
        Map.entry("key.keyboard.left.win", List.of("LEFT_SUPER", "LEFT_GUI")),
        Map.entry("key.keyboard.right.win", List.of("RIGHT_SUPER", "RIGHT_GUI")),
        Map.entry("key.keyboard.keypad.add", List.of("KP_ADD", "KP_PLUS")),
        Map.entry("key.keyboard.keypad.subtract", List.of("KP_SUBTRACT", "KP_MINUS")),
        Map.entry("key.keyboard.keypad.equal", List.of("KP_EQUAL", "KP_EQUALS")),
        Map.entry("key.mouse.left", List.of("BUTTON_1", "MOUSE_LEFT")),
        Map.entry("key.mouse.right", List.of("BUTTON_2", "MOUSE_RIGHT")),
        Map.entry("key.mouse.middle", List.of("BUTTON_3", "MOUSE_MIDDLE")),
        Map.entry("key.mouse.4", List.of("BUTTON_4", "MOUSE_BACK")),
        Map.entry("key.mouse.5", List.of("BUTTON_5", "MOUSE_FORWARD")),
        Map.entry("key.mouse.6", List.of("BUTTON_6", "MOUSE_EXTRA_3")),
        Map.entry("key.mouse.7", List.of("BUTTON_7", "MOUSE_EXTRA_4")),
        Map.entry("key.mouse.8", List.of("BUTTON_8", "MOUSE_EXTRA_5"))
    );

    private record Bridge(
        Method getKeybindManager,
        Method getKeybindCategories,
        Method updateUsedKeys,
        Method getConfigManager,
        Method saveAllConfigs,
        Method onConfigsChanged,
        Method modIdSet,
        Method keyCodeFromName,
        int keyNone,
        Method catModName,
        Method catName,
        Method catHotkeys,
        Method hotkeyName,
        Method hotkeyDisplayName,
        Method hotkeyKeybind,
        Class<?> configBooleanInterface,
        Method boolGetValue,
        Method boolGetDefault,
        Method boolSetValue,
        Method boolToggleValue,
        Method kbStringValue,
        Method kbDefaultStringValue,
        Method kbSetValueFromString,
        Method kbClearKeys,
        Method kbAddKey,
        Method kbGetKeys,
        Method kbResetToDefault,
        Method kbResetSettings,
        Method kbIsModified,
        Method kbAreSettingsModified,
        Method kbGetSettings,
        Method kbSetSettings,
        Method settingsContext,
        Method settingsActivateOn,
        Method settingsAllowExtra,
        Method settingsOrderSensitive,
        Method settingsExclusive,
        Method settingsCancel,
        Method settingsAllowEmpty,
        Method settingsCreate7,
        Method settingsCreate6,
        Class<?> contextEnum,
        Class<?> keyActionEnum
    ) {}

    private static volatile boolean initialized;
    private static Bridge bridge;
    private static volatile String providerName;
    private static final Set<String> DIRTY_MODS = new LinkedHashSet<>();
    private static boolean dirty;

    static {
        Compats.register(MaLiLibKeys::flush);
    }

    private MaLiLibKeys() {}

    public static boolean isPresent() {
        return bridge() != null;
    }

    public static String providerName() {
        String cached = providerName;
        if (cached != null) return cached;
        String resolved = detectProviderName();
        providerName = resolved;
        return resolved;
    }

    private static String detectProviderName() {
        for (String modListClass : List.of("net.neoforged.fml.ModList", "net.minecraftforge.fml.ModList")) {
            try {
                Class<?> modList = loadClass(modListClass);
                Object instance = modList.getMethod("get").invoke(null);
                if (instance != null && Boolean.TRUE.equals(modList.getMethod("isLoaded", String.class).invoke(instance, "mafglib"))) {
                    return "MaFgLib";
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {}
        }
        try {
            Class<?> ref = loadClass("fi.dy.masa.malilib.MaLiLibReference");
            Object modType = ref.getField("MOD_TYPE").get(null);
            if (modType instanceof String s) {
                String lower = s.toLowerCase(Locale.ROOT);
                if (lower.contains("neoforge") || lower.contains("forge")) return "MaFgLib";
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {}
        return "MaLiLib";
    }

    private record ScreenAccess(Method name, Method id, Method supplier) {}

    private static final ClassValue<ScreenAccess> SCREEN_ACCESS = new ClassValue<>() {
        @Override
        protected ScreenAccess computeValue(Class<?> type) {
            return new ScreenAccess(
                accessor(type, "modName", "getModName"),
                accessor(type, "modId", "getModId"),
                accessor(type, "configScreenSupplier", "getConfigScreenSupplier"));
        }

        private Method accessor(Class<?> type, String name, String legacy) {
            Method method = optionalMethod(type, name);
            return method != null ? method : optionalMethod(type, legacy);
        }
    };

    private static Supplier<?> configScreenFactory(String modName) {
        if (modName == null || modName.isBlank()) return null;
        try {
            Class<?> registryClass = loadClass("fi.dy.masa.malilib.registry.Registry");
            Object configScreenRegistry = registryClass.getField("CONFIG_SCREEN").get(null);
            if (configScreenRegistry == null) return null;
            Object rawMods = configScreenRegistry.getClass().getMethod("getAllModsWithConfigScreens").invoke(configScreenRegistry);
            if (!(rawMods instanceof List<?> mods)) return null;
            for (Object modInfo : mods) {
                if (modInfo == null) continue;
                try {
                    ScreenAccess access = SCREEN_ACCESS.get(modInfo.getClass());
                    if (access.name() == null || access.id() == null || access.supplier() == null) continue;
                    String name = (String) access.name().invoke(modInfo);
                    String id = (String) access.id().invoke(modInfo);
                    if (!modName.equalsIgnoreCase(name) && !modName.equalsIgnoreCase(id)) continue;
                    Object supplier = access.supplier().invoke(modInfo);
                    if (supplier instanceof Supplier<?> factory) return factory;
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    ErbiumLog.warn("Failed to read config screen from " + modInfo.getClass().getName(), e);
                }
            }
        } catch (ClassNotFoundException ignored) {
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to find MaLiLib/MaFgLib config screen for " + modName, e);
        }
        return null;
    }

    public static boolean hasConfigScreen(String modName) {
        return configScreenFactory(modName) != null;
    }

    public static Screen createConfigScreen(String modName, Screen parent) {
        var factory = configScreenFactory(modName);
        if (factory == null) return null;
        try {
            if (!(factory.get() instanceof Screen screen)) return null;
            Method setParent = optionalMethod(screen.getClass(), "setParent", Screen.class);
            if (setParent != null) {
                try { setParent.invoke(screen, parent); } catch (ReflectiveOperationException ignored) {}
            }
            return screen;
        } catch (RuntimeException | LinkageError e) {
            ErbiumLog.warn("Failed to open MaLiLib/MaFgLib config screen for " + modName, e);
            return null;
        }
    }

    public static List<Entry> entries() {
        Bridge api = bridge();
        if (api == null) return List.of();
        try {
            Object manager = api.getKeybindManager().invoke(null);
            if (manager == null) return List.of();
            Object rawCategories = api.getKeybindCategories().invoke(manager);
            if (!(rawCategories instanceof List<?> categories)) return List.of();
            List<Entry> result = new ArrayList<>();
            Set<String> seen = new LinkedHashSet<>();
            for (Object categoryObj : categories) {
                if (categoryObj == null) continue;
                try {
                    String modName = nonBlank((String) api.catModName().invoke(categoryObj), "MaLiLib");
                    String rawSub = nonBlank((String) api.catName().invoke(categoryObj), "General");
                    String subCategory = Component.translatable(rawSub).getString();
                    Object rawHotkeys = api.catHotkeys().invoke(categoryObj);
                    if (!(rawHotkeys instanceof List<?> hotkeys)) continue;
                    for (Object hotkeyObj : hotkeys) {
                        if (hotkeyObj == null) continue;
                        try {
                            Object keybind = api.hotkeyKeybind().invoke(hotkeyObj);
                            if (keybind == null) continue;
                            String rawName = nonBlank((String) api.hotkeyName().invoke(hotkeyObj), "unnamed");
                            String displayName = safeDisplayName(api, hotkeyObj, rawName);
                            String baseRef = "malilib:" + modName + ":" + rawSub + ":" + rawName;
                            String ref = baseRef;
                            int suffix = 2;
                            while (!seen.add(ref)) ref = baseRef + "#" + suffix++;

                            Shortcut current = parseShortcut((String) api.kbStringValue().invoke(keybind));
                            Shortcut defaults = parseShortcut((String) api.kbDefaultStringValue().invoke(keybind));
                            Object rawSettings = api.kbGetSettings().invoke(keybind);
                            Settings parsedSettings = readSettings(api, rawSettings);
                            boolean settingsModified = api.kbAreSettingsModified() != null
                                && Boolean.TRUE.equals(api.kbAreSettingsModified().invoke(keybind));
                            boolean hasToggle = api.configBooleanInterface() != null
                                && api.configBooleanInterface().isInstance(hotkeyObj)
                                && api.boolGetValue() != null;
                            boolean toggled = hasToggle && Boolean.TRUE.equals(api.boolGetValue().invoke(hotkeyObj));
                            boolean toggleModified = hasToggle && api.boolGetDefault() != null
                                && toggled != Boolean.TRUE.equals(api.boolGetDefault().invoke(hotkeyObj));
                            boolean modified = Boolean.TRUE.equals(api.kbIsModified().invoke(keybind)) || settingsModified || toggleModified;
                            result.add(new Entry(ref, modName, modName, subCategory, displayName, current, defaults,
                                parsedSettings, settingsModified, hasToggle, toggled, modified, hotkeyObj, keybind));
                        } catch (ReflectiveOperationException | RuntimeException e) {
                            ErbiumLog.warn("Skipped MaLiLib hotkey in " + modName, e);
                        }
                    }
                } catch (ReflectiveOperationException | RuntimeException e) {
                    ErbiumLog.warn("Skipped MaLiLib category", e);
                }
            }
            return result;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to read MaLiLib keybinds", e);
            return List.of();
        }
    }

    private static Settings readSettings(Bridge api, Object raw) throws ReflectiveOperationException {
        if (raw == null) return new Settings(Context.INGAME, Trigger.PRESS, false, true, false, true, false, false);
        Context context = parseContext(api.settingsContext().invoke(raw));
        Trigger trigger = parseTrigger(api.settingsActivateOn().invoke(raw));
        boolean allowExtra = Boolean.TRUE.equals(api.settingsAllowExtra().invoke(raw));
        boolean orderSensitive = Boolean.TRUE.equals(api.settingsOrderSensitive().invoke(raw));
        boolean exclusive = Boolean.TRUE.equals(api.settingsExclusive().invoke(raw));
        boolean cancel = Boolean.TRUE.equals(api.settingsCancel().invoke(raw));
        boolean supportsEmpty = api.settingsAllowEmpty() != null && api.settingsCreate7() != null;
        boolean allowEmpty = supportsEmpty && Boolean.TRUE.equals(api.settingsAllowEmpty().invoke(raw));
        return new Settings(context, trigger, allowExtra, orderSensitive, exclusive, cancel, allowEmpty, supportsEmpty);
    }

    private static String safeDisplayName(Bridge api, Object hotkeyObj, String fallback) {
        if (api.hotkeyDisplayName() != null) {
            try {
                String value = (String) api.hotkeyDisplayName().invoke(hotkeyObj);
                if (value != null && !value.isBlank()) return value;
            } catch (ReflectiveOperationException | RuntimeException ignored) {}
        }
        return Component.translatable(fallback).getString();
    }

    public static void setShortcut(Entry entry, Shortcut shortcut) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.keybind() == null) return;
        try {
            Object kb = entry.keybind();
            if (shortcut == null) {
                api.kbClearKeys().invoke(kb);
            } else {
                List<Integer> codes = resolveKeyCodes(api, shortcut);
                if (!codes.isEmpty()) {
                    api.kbClearKeys().invoke(kb);
                    for (int code : codes) api.kbAddKey().invoke(kb, code);
                } else {
                    api.kbSetValueFromString().invoke(kb, formatShortcut(shortcut));
                }
            }
            syncMemoryAndMarkDirty(api, entry.modName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not update MaLiLib keybind: " + e.getMessage(), e);
        }
    }

    public static void updateSettings(Entry entry, Settings updated) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.keybind() == null || updated == null) return;
        try {
            Object ctx = enumConstant(api.contextEnum(), updated.context().name());
            Object action = enumConstant(api.keyActionEnum(), updated.activateOn().name());
            if (ctx == null || action == null) return;
            Object settings;
            if (api.settingsCreate7() != null && updated.supportsAllowEmpty()) {
                settings = api.settingsCreate7().invoke(null, ctx, action, updated.allowExtraKeys(),
                    updated.orderSensitive(), updated.exclusive(), updated.cancel(), updated.allowEmpty());
            } else if (api.settingsCreate6() != null) {
                settings = api.settingsCreate6().invoke(null, ctx, action, updated.allowExtraKeys(),
                    updated.orderSensitive(), updated.exclusive(), updated.cancel());
            } else {
                return;
            }
            api.kbSetSettings().invoke(entry.keybind(), settings);
            syncMemoryAndMarkDirty(api, entry.modName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not update MaLiLib settings: " + e.getMessage(), e);
        }
    }

    public static Settings defaultSettings(Entry entry) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.keybind() == null) return null;
        try {
            var field = entry.keybind().getClass().getDeclaredField("defaultSettings");
            if (!field.trySetAccessible()) return null;
            return readSettings(api, field.get(entry.keybind()));
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            return null;
        }
    }

    public static void resetSettings(Entry entry) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.keybind() == null || api.kbResetSettings() == null) return;
        try {
            api.kbResetSettings().invoke(entry.keybind());
            syncMemoryAndMarkDirty(api, entry.modName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not reset MaLiLib settings: " + e.getMessage(), e);
        }
    }

    public static void toggleBoolean(Entry entry) {
        Bridge api = bridge();
        if (api == null || entry == null || !entry.hasToggle() || entry.hotkey() == null) return;
        try {
            if (api.boolToggleValue() != null) {
                api.boolToggleValue().invoke(entry.hotkey());
            } else if (api.boolSetValue() != null) {
                api.boolSetValue().invoke(entry.hotkey(), !entry.toggled());
            }
            syncMemoryAndMarkDirty(api, entry.modName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not toggle MaLiLib option: " + e.getMessage(), e);
        }
    }

    public static void resetShortcutOnly(Entry entry) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.keybind() == null) return;
        try {
            api.kbResetToDefault().invoke(entry.keybind());
            syncMemoryAndMarkDirty(api, entry.modName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not reset MaLiLib keybind: " + e.getMessage(), e);
        }
    }

    public static void reset(Entry entry) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.keybind() == null) return;
        try {
            api.kbResetToDefault().invoke(entry.keybind());
            if (api.kbResetSettings() != null) api.kbResetSettings().invoke(entry.keybind());
            if (entry.hasToggle() && api.boolGetDefault() != null && api.boolSetValue() != null) {
                boolean def = Boolean.TRUE.equals(api.boolGetDefault().invoke(entry.hotkey()));
                if (entry.toggled() != def) api.boolSetValue().invoke(entry.hotkey(), def);
            }
            syncMemoryAndMarkDirty(api, entry.modName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not reset MaLiLib keybind: " + e.getMessage(), e);
        }
    }

    private static List<Integer> resolveKeyCodes(Bridge api, Shortcut shortcut) throws ReflectiveOperationException {
        if (api.keyCodeFromName() == null) return List.of();
        List<Integer> codes = new ArrayList<>();
        for (String mcKey : expandedMcKeys(shortcut)) {
            int code = resolveOneKeyCode(api, mcKey);
            if (code == api.keyNone()) return List.of();
            if (!codes.contains(code)) codes.add(code);
        }
        return codes;
    }

    private static int resolveOneKeyCode(Bridge api, String mcKey) throws ReflectiveOperationException {
        for (String candidate : mcKeyToMalilibCandidates(mcKey)) {
            int code = (int) api.keyCodeFromName().invoke(null, candidate);
            if (code != api.keyNone()) return code;
        }
        return api.keyNone();
    }

    private static void syncMemoryAndMarkDirty(Bridge api, String modName) {
        updateUsedKeys(api);
        synchronized (DIRTY_MODS) {
            dirty = true;
            if (modName != null && !modName.isBlank()) DIRTY_MODS.add(modName);
        }
    }

    private static void updateUsedKeys(Bridge api) {
        try {
            Object manager = api.getKeybindManager().invoke(null);
            if (manager != null) api.updateUsedKeys().invoke(manager);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to update MaLiLib keybind map", e);
        }
    }

    public static void flush() {
        List<String> mods;
        synchronized (DIRTY_MODS) {
            if (!dirty) return;
            mods = List.copyOf(DIRTY_MODS);
            DIRTY_MODS.clear();
            dirty = false;
        }
        Bridge api = bridge();
        if (api == null) return;
        updateUsedKeys(api);
        if (api.getConfigManager() == null) return;
        try {
            Object configs = api.getConfigManager().invoke(null);
            if (configs == null) return;
            Set<?> knownIds = null;
            if (api.modIdSet() != null) {
                try {
                    Object raw = api.modIdSet().invoke(configs);
                    if (raw instanceof Set<?> set) knownIds = set;
                } catch (ReflectiveOperationException | RuntimeException ignored) {}
            }
            boolean needFallbackSaveAll = mods.isEmpty();
            for (String modName : mods) {
                String modId = modName.toLowerCase(Locale.ROOT);
                if (api.onConfigsChanged() != null && (knownIds == null || knownIds.contains(modId))) {
                    try {
                        api.onConfigsChanged().invoke(configs, modId);
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                        needFallbackSaveAll = true;
                    }
                    if (knownIds == null) needFallbackSaveAll = true;
                } else {
                    needFallbackSaveAll = true;
                }
            }
            if (needFallbackSaveAll && api.saveAllConfigs() != null) api.saveAllConfigs().invoke(configs);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to save MaLiLib configs", e);
        }
    }

    public static Shortcut parseShortcut(String storage) {
        if (storage == null || storage.isBlank()) return null;
        Set<String> keys = new LinkedHashSet<>();
        for (String token : storage.split(",")) {
            String mcKey = malilibKeyToMc(token.strip());
            if (mcKey != null) keys.add(mcKey);
        }
        if (keys.isEmpty()) return null;
        if (keys.size() == 1 && keys.contains(Shortcut.ESCAPE)) return null;
        try {
            return new Shortcut(List.copyOf(keys), Set.of());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static String formatShortcut(Shortcut shortcut) {
        if (shortcut == null) return "";
        Set<String> parts = new LinkedHashSet<>();
        for (String mcKey : expandedMcKeys(shortcut)) {
            List<String> candidates = mcKeyToMalilibCandidates(mcKey);
            if (!candidates.isEmpty()) parts.add(candidates.get(0));
        }
        return String.join(",", parts);
    }

    private static List<String> expandedMcKeys(Shortcut shortcut) {
        Set<String> keys = new LinkedHashSet<>();
        for (Modifier modifier : Modifier.values()) {
            if (shortcut.modifiers().contains(modifier)) {
                keys.add(switch (modifier) {
                    case CTRL -> "key.keyboard.left.control";
                    case SHIFT -> "key.keyboard.left.shift";
                    case ALT -> "key.keyboard.left.alt";
                    case SUPER -> "key.keyboard.left.win";
                });
            }
        }
        keys.addAll(shortcut.keys());
        return List.copyOf(keys);
    }

    static String malilibKeyToMc(String name) {
        if (name == null || name.isBlank()) return null;
        String upper = name.strip().toUpperCase(Locale.ROOT);
        if (upper.equals("NONE") || upper.equals("UNKNOWN")) return null;
        String special = MALILIB_TO_MC.get(upper);
        if (special != null) return special;
        if (upper.startsWith("KP_")) return "key.keyboard.keypad." + upper.substring(3).toLowerCase(Locale.ROOT).replace('_', '.');
        return "key.keyboard." + upper.toLowerCase(Locale.ROOT).replace('_', '.');
    }

    static List<String> mcKeyToMalilibCandidates(String mcKey) {
        if (mcKey == null || mcKey.isBlank()) return List.of();
        String lower = mcKey.strip().toLowerCase(Locale.ROOT);
        List<String> special = MC_TO_MALILIB_CANDIDATES.get(lower);
        if (special != null) return special;
        if (lower.startsWith("key.keyboard.keypad.")) {
            return List.of("KP_" + lower.substring("key.keyboard.keypad.".length()).toUpperCase(Locale.ROOT).replace('.', '_'));
        }
        if (lower.startsWith("key.keyboard.")) {
            return List.of(lower.substring("key.keyboard.".length()).toUpperCase(Locale.ROOT).replace('.', '_'));
        }
        if (lower.startsWith("key.mouse.")) {
            String suffix = lower.substring("key.mouse.".length());
            if (suffix.matches("[0-9]+")) return List.of("BUTTON_" + suffix);
            return List.of("MOUSE_" + suffix.toUpperCase(Locale.ROOT));
        }
        return List.of();
    }

    private static Trigger parseTrigger(Object action) {
        if (action instanceof Enum<?> value) {
            return switch (value.name()) {
                case "RELEASE" -> Trigger.RELEASE;
                case "BOTH" -> Trigger.BOTH;
                default -> Trigger.PRESS;
            };
        }
        return Trigger.PRESS;
    }

    private static Context parseContext(Object context) {
        if (context instanceof Enum<?> value) {
            return switch (value.name()) {
                case "GUI" -> Context.GUI;
                case "ANY" -> Context.ANY;
                default -> Context.INGAME;
            };
        }
        return Context.INGAME;
    }

    private static Object enumConstant(Class<?> enumType, String name) {
        if (enumType == null || !enumType.isEnum()) return null;
        for (Object constant : enumType.getEnumConstants()) {
            if (((Enum<?>) constant).name().equals(name)) return constant;
        }
        return null;
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static Bridge bridge() {
        if (initialized) return bridge;
        synchronized (MaLiLibKeys.class) {
            if (initialized) return bridge;
            try {
                Class<?> inputHandler = loadClass("fi.dy.masa.malilib.event.InputEventHandler");
                Class<?> keybindManager = loadClass("fi.dy.masa.malilib.hotkeys.IKeybindManager");
                Class<?> category = loadClass("fi.dy.masa.malilib.hotkeys.KeybindCategory");
                Class<?> hotkey = loadClass("fi.dy.masa.malilib.hotkeys.IHotkey");
                Class<?> keybind = loadClass("fi.dy.masa.malilib.hotkeys.IKeybind");
                Class<?> settings = loadClass("fi.dy.masa.malilib.hotkeys.KeybindSettings");
                Class<?> contextEnum = loadClass("fi.dy.masa.malilib.hotkeys.KeybindSettings$Context");
                Class<?> keyAction = loadClass("fi.dy.masa.malilib.hotkeys.KeyAction");

                Class<?> configBoolean = null;
                Method boolGet = null, boolGetDefault = null, boolSet = null, boolToggle = null;
                try {
                    configBoolean = loadClass("fi.dy.masa.malilib.config.IConfigBoolean");
                    boolGet = optionalMethod(configBoolean, "getBooleanValue");
                    boolGetDefault = optionalMethod(configBoolean, "getDefaultBooleanValue");
                    boolSet = optionalMethod(configBoolean, "setBooleanValue", boolean.class);
                    boolToggle = optionalMethod(configBoolean, "toggleBooleanValue");
                } catch (ClassNotFoundException ignored) {}

                Method getConfigManager = null;
                Method saveAllConfigs = null;
                Method onConfigsChanged = null;
                Method modIdSet = null;
                try {
                    Class<?> configManager = loadClass("fi.dy.masa.malilib.config.ConfigManager");
                    Class<?> iConfigManager = loadClass("fi.dy.masa.malilib.config.IConfigManager");
                    getConfigManager = configManager.getMethod("getInstance");
                    saveAllConfigs = optionalMethod(iConfigManager, "saveAllConfigs");
                    if (saveAllConfigs == null) saveAllConfigs = optionalMethod(configManager, "saveAllConfigs");
                    onConfigsChanged = optionalMethod(iConfigManager, "onConfigsChanged", String.class);
                    if (onConfigsChanged == null) onConfigsChanged = optionalMethod(configManager, "onConfigsChanged", String.class);
                    modIdSet = optionalMethod(configManager, "modIdSet");
                } catch (ClassNotFoundException ignored) {}

                Method keyCodeFromName = null;
                int keyNone = -1;
                try {
                    Class<?> keyCodes = loadClass("fi.dy.masa.malilib.util.KeyCodes");
                    keyCodeFromName = optionalMethod(keyCodes, "getKeyCodeFromName", String.class);
                    try { keyNone = keyCodes.getField("KEY_NONE").getInt(null); } catch (ReflectiveOperationException ignored) {}
                } catch (ClassNotFoundException ignored) {}

                bridge = new Bridge(
                    inputHandler.getMethod("getKeybindManager"),
                    keybindManager.getMethod("getKeybindCategories"),
                    keybindManager.getMethod("updateUsedKeys"),
                    getConfigManager,
                    saveAllConfigs,
                    onConfigsChanged,
                    modIdSet,
                    keyCodeFromName,
                    keyNone,
                    category.getMethod("getModName"),
                    category.getMethod("getCategory"),
                    category.getMethod("getHotkeys"),
                    hotkey.getMethod("getName"),
                    optionalMethod(hotkey, "getConfigGuiDisplayName"),
                    hotkey.getMethod("getKeybind"),
                    configBoolean,
                    boolGet,
                    boolGetDefault,
                    boolSet,
                    boolToggle,
                    keybind.getMethod("getStringValue"),
                    keybind.getMethod("getDefaultStringValue"),
                    keybind.getMethod("setValueFromString", String.class),
                    keybind.getMethod("clearKeys"),
                    keybind.getMethod("addKey", int.class),
                    keybind.getMethod("getKeys"),
                    keybind.getMethod("resetToDefault"),
                    optionalMethod(keybind, "resetSettingsToDefaults"),
                    keybind.getMethod("isModified"),
                    optionalMethod(keybind, "areSettingsModified"),
                    keybind.getMethod("getSettings"),
                    keybind.getMethod("setSettings", settings),
                    settings.getMethod("getContext"),
                    settings.getMethod("getActivateOn"),
                    settings.getMethod("getAllowExtraKeys"),
                    settings.getMethod("isOrderSensitive"),
                    settings.getMethod("isExclusive"),
                    settings.getMethod("shouldCancel"),
                    optionalMethod(settings, "getAllowEmpty"),
                    optionalMethod(settings, "create", contextEnum, keyAction, boolean.class, boolean.class, boolean.class, boolean.class, boolean.class),
                    optionalMethod(settings, "create", contextEnum, keyAction, boolean.class, boolean.class, boolean.class, boolean.class),
                    contextEnum,
                    keyAction
                );
            } catch (ClassNotFoundException ignored) {
                bridge = null;
            } catch (ReflectiveOperationException e) {
                ErbiumLog.warn("Detected MaLiLib/MaFgLib but could not bind reflection bridge", e);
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

    private static Method optionalMethod(Class<?> owner, String name, Class<?>... params) {
        try {
            return owner.getMethod(name, params);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
