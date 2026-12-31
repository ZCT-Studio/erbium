// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.kuma;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.compats.Compats;
import io.github.zct_studio.erbium.core.SyntheticInputState;
import io.github.zct_studio.erbium.client.SyntheticInputBridge;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import io.github.zct_studio.erbium.core.ErbiumLog;

public final class KumaKeys {

    public record VirtualEntry(String ref, String name, String category, Shortcut shortcut, Shortcut defaults,
                               KeyContext context, Object managed) {
        public boolean modified() { return !Objects.equals(shortcut, defaults); }
    }

    private record Bridge(
        Class<?> kumaKeyMapping,
        Method isManaged,
        Method getManaged,
        Method getConflictContext,
        Method setModifiers,
        Method getDefaultModifiers,
        Method registryGetAll,
        Method managedGetId,
        Method managedGetBinding,
        Method managedGetDefaultBinding,
        Method managedSetBinding,
        Method managedGetStorage,
        Method storageSave,
        Method bindingKey,
        Method bindingModifiers,
        Method bindingOf,
        Method bindingNone,
        Method modifiersNone,
        Method modifiersAsList,
        Method modifiersCustom,
        Method modifiersAddModifier,
        Method modifiersAddCustom,
        Class<?> keyModifierEnum,
        Method contextIdentifier
    ) {}

    private static volatile boolean initialized;
    private static Bridge bridge;
    private static volatile boolean worldInputInitialized;
    private static WorldInputBridge worldInputBridge;
    private static final Set<Object> DIRTY_MANAGED = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

    private record WorldInputBridge(
        MethodHandle registryGetAll,
        Class<?> vanillaManagedClass,
        Field vanillaMappingField,
        MethodHandle worldEventCtor,
        boolean requiresInput,
        MethodHandle isContextActive,
        MethodHandle handleWorldInput
    ) {}

    static {
        Compats.register(KumaKeys::flush);
    }

    private KumaKeys() {}

    public static boolean isPresent() {
        return bridge() != null;
    }

    public static boolean canDispatchWorldInput() {
        return worldInputBridge() != null;
    }

    /**
     * Dispatches a Kuma {@code WorldInputEvent} directly for {@code mapping} if it is managed by Kuma.
     * Distinguishes an unmatched mapping ({@link SyntheticInputState.KumaDispatch#UNMATCHED}) from a
     * matched mapping whose callback threw ({@link SyntheticInputState.KumaDispatch#FAILED}) so callers
     * never fall back to Balm and double-dispatch after partial handling.
     */
    public static SyntheticInputState.KumaDispatch dispatchWorldInput(KeyMapping mapping) {
        if (mapping == null) return SyntheticInputState.KumaDispatch.UNMATCHED;
        WorldInputBridge wb = worldInputBridge();
        if (wb == null) return SyntheticInputState.KumaDispatch.UNMATCHED;
        Object managed;
        try {
            managed = findManaged(wb, mapping);
        } catch (Throwable failure) {
            ErbiumLog.warn("Failed to resolve Kuma managed mapping for " + mapping.getName(), failure);
            return isManaged(mapping) ? SyntheticInputState.KumaDispatch.FAILED : SyntheticInputState.KumaDispatch.UNMATCHED;
        }
        if (managed == null) return SyntheticInputState.KumaDispatch.UNMATCHED;
        try {
            if (!(boolean) wb.isContextActive().invoke(managed)) return SyntheticInputState.KumaDispatch.INACTIVE;
            invokeWorldInput(wb, managed, shortcut(mapping, false));
            return SyntheticInputState.KumaDispatch.DISPATCHED;
        } catch (Throwable failure) {
            ErbiumLog.warn("Failed to dispatch Kuma WorldInputEvent for " + mapping.getName(), failure);
            return SyntheticInputState.KumaDispatch.FAILED;
        }
    }

    static boolean supportsWheel(Object managed) {
        if (managed == null || worldInputBridge() == null || bridge() == null) return false;
        return !KeyContext.GUI.equals(resolveManagedContext(bridge(), managed));
    }

    static void dispatchWheel(Object managed, Shortcut shortcut) {
        var wb = worldInputBridge();
        if (wb == null || managed == null) return;
        try {
            if ((boolean) wb.isContextActive().invoke(managed)) invokeWorldInput(wb, managed, shortcut);
        } catch (Throwable failure) {
            ErbiumLog.warn("Could not trigger Kuma wheel action", failure);
        }
    }

    private static final int MOD_CONTROL_BIT = readInputModifier("MOD_CONTROL", 2);
    private static final int MOD_SHIFT_BIT = readInputModifier("MOD_SHIFT", 1);
    private static final int MOD_ALT_BIT = readInputModifier("MOD_ALT", 4);
    private static final int MOD_SUPER_BIT = readInputModifier("MOD_SUPER", 8);

    private static int readInputModifier(String field, int fallback) {
        try {
            return InputConstants.class.getField(field).getInt(null);
        } catch (ReflectiveOperationException ignored) {
            return fallback;
        }
    }

    private static void invokeWorldInput(WorldInputBridge wb, Object managed, Shortcut shortcut) throws Throwable {
        if (!wb.requiresInput()) {
            wb.handleWorldInput().invoke(managed, wb.worldEventCtor().invoke(managed));
            return;
        }
//? if mc >= 1.21.9
        if (shortcut == null) return;
        InputConstants.Key key;
        if (io.github.zct_studio.erbium.client.ClientErbium.WHEEL_KEYS.contains(shortcut.key())) {
            key = InputConstants.UNKNOWN;
        } else {
            try {
                key = InputConstants.getKey(shortcut.key());
            } catch (IllegalArgumentException ignored) {
                key = InputConstants.UNKNOWN;
            }
        }
        int modifiers = 0;
        if (shortcut.modifiers().contains(Modifier.CTRL)) modifiers |= MOD_CONTROL_BIT;
        if (shortcut.modifiers().contains(Modifier.SHIFT)) modifiers |= MOD_SHIFT_BIT;
        if (shortcut.modifiers().contains(Modifier.ALT)) modifiers |= MOD_ALT_BIT;
        if (shortcut.modifiers().contains(Modifier.SUPER)) modifiers |= MOD_SUPER_BIT;
        net.minecraft.client.input.InputWithModifiers input = key.getType() == InputConstants.Type.MOUSE
            ? new net.minecraft.client.input.MouseButtonInfo(key.getValue(), modifiers)
//? if mc >= 26.4
//?~             : new net.minecraft.client.input.KeyEvent(key.getValue(), SyntheticInputBridge.keyScanCode(key.getValue()), modifiers, false);
//? else
            : new net.minecraft.client.input.KeyEvent(key.getValue(), SyntheticInputBridge.keyScanCode(key.getValue()), modifiers);
//? end
        wb.handleWorldInput().invoke(managed, wb.worldEventCtor().invoke(input, managed));
//? end
    }

    private static Object findManaged(WorldInputBridge wb, KeyMapping mapping) throws Throwable {
        Bridge api = bridge();
        if (api != null && api.kumaKeyMapping() != null && api.kumaKeyMapping().isInstance(mapping)
                && Boolean.TRUE.equals(api.isManaged().invoke(mapping))) {
            Object managed = api.getManaged().invoke(mapping);
            if (managed != null) return managed;
        }
        if (wb.registryGetAll() == null || wb.vanillaManagedClass() == null || wb.vanillaMappingField() == null) {
            return null;
        }
        Object raw = wb.registryGetAll().invoke();
        if (!(raw instanceof List<?> all)) return null;
        for (Object item : all) {
            if (wb.vanillaManagedClass().isInstance(item) && wb.vanillaMappingField().get(item) == mapping) {
                return item;
            }
        }
        return null;
    }

    private static WorldInputBridge worldInputBridge() {
        if (worldInputInitialized) return worldInputBridge;
        synchronized (KumaKeys.class) {
            if (worldInputInitialized) return worldInputBridge;
            try {
                Class<?> managedClass = loadClass("net.blay09.mods.kuma.api.ManagedKeyMapping");
                Class<?> worldEventClass = loadClass("net.blay09.mods.kuma.api.WorldInputEvent");
                Constructor<?> worldEventCtor;
                boolean requiresInput;
                try {
                    worldEventCtor = worldEventClass.getConstructor(managedClass);
                    requiresInput = false;
                } catch (NoSuchMethodException modern) {
                    worldEventCtor = worldEventClass.getConstructor(loadClass("net.minecraft.client.input.InputWithModifiers"), managedClass);
                    requiresInput = true;
                }
                Method handleWorldInput = managedClass.getMethod("handleWorldInput", worldEventClass);
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();

                MethodHandle registryGetAll = null;
                Class<?> vanillaManagedClass = null;
                Field vanillaMappingField = null;
                try {
                    Class<?> registry = loadClass("net.blay09.mods.kuma.ManagedKeyMappingRegistry");
                    registryGetAll = lookup.unreflect(registry.getMethod("getKeyMappings"));
                    try {
                        vanillaManagedClass = loadClass("net.blay09.mods.kuma.ManagedVanillaKeyMapping");
                    } catch (ClassNotFoundException legacy) {
                        vanillaManagedClass = loadClass("net.blay09.mods.kuma.VanillaManagedKeyMapping");
                    }
                    vanillaMappingField = optionalField(vanillaManagedClass, "mapping");
                } catch (Throwable failure) {
                    ErbiumLog.debug("Optional Kuma VanillaManagedKeyMapping lookup unavailable", failure);
                }

                worldInputBridge = new WorldInputBridge(
                    registryGetAll,
                    vanillaManagedClass,
                    vanillaMappingField,
                    lookup.unreflectConstructor(worldEventCtor),
                    requiresInput,
                    lookup.unreflect(managedClass.getMethod("isContextActive")),
                    lookup.unreflect(handleWorldInput)
                );
            } catch (ClassNotFoundException absent) {
                ErbiumLog.debug("Kuma API not present; WorldInputEvent bridge disabled", absent);
                worldInputBridge = null;
            } catch (Throwable failure) {
                ErbiumLog.debug("Failed to initialize Kuma WorldInputEvent bridge; disabling bridge", failure);
                worldInputBridge = null;
            }
            worldInputInitialized = true;
            return worldInputBridge;
        }
    }

    private static final ThreadLocal<Boolean> resolvingManaged = new ThreadLocal<>();

    public static boolean resolvingManaged() {
        return Boolean.TRUE.equals(resolvingManaged.get());
    }

    static Object managed(KeyMapping mapping) {
        if (mapping == null) return null;
        if (resolvingManaged()) return null;
        Bridge api = bridge();
        if (api == null) return null;
        resolvingManaged.set(true);
        try {
            if (api.kumaKeyMapping() != null) {
                return api.kumaKeyMapping().isInstance(mapping) && Boolean.TRUE.equals(api.isManaged().invoke(mapping))
                    ? api.getManaged().invoke(mapping) : null;
            }
            var wb = worldInputBridge();
            return wb == null ? null : findManaged(wb, mapping);
        } catch (Throwable failure) {
            ErbiumLog.debug("Could not resolve Kuma key mapping", failure);
            return null;
        } finally {
            resolvingManaged.remove();
        }
    }

    public static boolean isManaged(KeyMapping mapping) {
        return managed(mapping) != null;
    }

    public static Shortcut shortcut(KeyMapping mapping, boolean defaults) {
        Bridge api = bridge();
        if (api == null) return null;
        try {
            Object managed = managed(mapping);
            if (managed == null) return null;
            if (defaults && api.managedGetDefaultBinding() == null) {
                var key = mapping.getDefaultKey();
                return key.equals(InputConstants.UNKNOWN) || key.getName().equals(Shortcut.ESCAPE)
                    ? null : new Shortcut(key.getName(), Set.of());
            }
            Object binding = (defaults ? api.managedGetDefaultBinding() : api.managedGetBinding()).invoke(managed);
            return toShortcut(api, binding);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to read Kuma binding for " + mapping.getName(), e);
            return null;
        }
    }

    public static boolean setShortcut(KeyMapping mapping, Shortcut shortcut) {
        Bridge api = bridge();
        if (api == null) return false;
        try {
            Object managed = managed(mapping);
            if (managed == null) return false;
            if (shortcut != null && shortcut.keys().stream().anyMatch(io.github.zct_studio.erbium.client.ClientErbium.WHEEL_KEYS::contains)) {
                shortcut = null;
            }
            if (api.kumaKeyMapping() == null) {
                if (shortcut != null && shortcut.size() != 1) return false;
                mapping.setKey(shortcut == null ? InputConstants.UNKNOWN : InputConstants.getKey(shortcut.key()));
                KeyMapping.resetMapping();
                return true;
            }
            Object binding = toInputBinding(api, shortcut);
            api.managedSetBinding().invoke(managed, binding);
            if (api.setModifiers() != null) {
                Object km = api.bindingModifiers().invoke(binding);
                api.setModifiers().invoke(mapping, km);
            }
            Object rawKey = api.bindingKey().invoke(binding);
            if (rawKey instanceof InputConstants.Key mcKey) mapping.setKey(mcKey);
            markDirty(managed);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to update Kuma binding for " + mapping.getName(), e);
            return false;
        }
    }

    public static boolean reset(KeyMapping mapping) {
        Bridge api = bridge();
        if (api == null) return false;
        try {
            Object managed = managed(mapping);
            if (managed == null) return false;
            if (api.managedGetDefaultBinding() == null) {
                mapping.setKey(mapping.getDefaultKey());
                KeyMapping.resetMapping();
                return true;
            }
            Object defaults = api.managedGetDefaultBinding().invoke(managed);
            if (defaults != null) {
                api.managedSetBinding().invoke(managed, defaults);
                Object rawKey = api.bindingKey().invoke(defaults);
                if (rawKey instanceof InputConstants.Key mcKey) mapping.setKey(mcKey);
            } else {
                mapping.setKey(mapping.getDefaultKey());
            }
            if (api.setModifiers() != null && api.getDefaultModifiers() != null) {
                api.setModifiers().invoke(mapping, api.getDefaultModifiers().invoke(mapping));
            }
            markDirty(managed);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to reset Kuma binding for " + mapping.getName(), e);
            return false;
        }
    }

    private static void markDirty(Object managed) {
        if (managed == null) return;
        synchronized (DIRTY_MANAGED) {
            DIRTY_MANAGED.add(managed);
        }
    }

    public static void flush() {
        List<Object> pending;
        synchronized (DIRTY_MANAGED) {
            if (DIRTY_MANAGED.isEmpty()) return;
            pending = List.copyOf(DIRTY_MANAGED);
            DIRTY_MANAGED.clear();
        }
        Bridge api = bridge();
        if (api == null) return;
        for (Object managed : pending) {
            saveStorage(api, managed);
        }
    }

    private static void saveStorage(Bridge api, Object managed) {
        if (api.managedGetStorage() == null || api.storageSave() == null) return;
        try {
            Object storage = api.managedGetStorage().invoke(managed);
            if (storage != null) api.storageSave().invoke(storage, managed);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to save Kuma key mapping storage", e);
        }
    }

    public static KeyContext context(KeyMapping mapping) {
        Bridge api = bridge();
        if (api == null || !isManaged(mapping)) return null;
        if (api.getConflictContext() == null) return resolveManagedContext(api, managed(mapping));
        try {
            Object raw = api.getConflictContext().invoke(mapping);
            return toKeyContext(api, raw);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static List<VirtualEntry> virtualEntries(Collection<KeyMapping> vanillaMappings) {
        Bridge api = bridge();
        if (api == null || api.registryGetAll() == null || api.managedGetId() == null) return List.of();
        try {
            Set<Object> attached = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            for (KeyMapping mapping : vanillaMappings) {
                Object managed = managed(mapping);
                if (managed != null) attached.add(managed);
            }
            Object raw = api.registryGetAll().invoke(null);
            if (!(raw instanceof List<?> all)) return List.of();
            List<VirtualEntry> result = new ArrayList<>();
            for (Object managed : all) {
                if (managed == null || attached.contains(managed)) continue;
                try {
                    Object idObj = api.managedGetId().invoke(managed);
                    String id = idObj == null ? "kuma:unnamed" : idObj.toString();
                    int colon = id.indexOf(':');
                    String ns = colon >= 0 ? id.substring(0, colon) : "kuma";
                    String path = colon >= 0 ? id.substring(colon + 1) : id;
                    String nameKey = "key." + ns + "." + path;
                    String catKey = "key.categories." + ns;
                    String name = Component.translatable(nameKey).getString();
                    String category = Component.translatable(catKey).getString();
                    if (category.equals(catKey)) category = ns;
                    Shortcut current = toShortcut(api, api.managedGetBinding().invoke(managed));
                    Shortcut defaults = toShortcut(api, api.managedGetDefaultBinding().invoke(managed));
                    KeyContext ctx = resolveManagedContext(api, managed);
                    result.add(new VirtualEntry("kuma:" + id, name, category, current, defaults, ctx, managed));
                } catch (ReflectiveOperationException | RuntimeException e) {
                    ErbiumLog.warn("Skipped virtual Kuma key mapping", e);
                }
            }
            return result;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ErbiumLog.warn("Failed to read virtual Kuma key mappings", e);
            return List.of();
        }
    }

    public static void setVirtualShortcut(VirtualEntry entry, Shortcut shortcut) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.managed() == null) return;
        try {
            api.managedSetBinding().invoke(entry.managed(), toInputBinding(api, shortcut));
            markDirty(entry.managed());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not update Kuma keybind: " + e.getMessage(), e);
        }
    }

    public static void resetVirtual(VirtualEntry entry) {
        Bridge api = bridge();
        if (api == null || entry == null || entry.managed() == null) return;
        try {
            Object defaults = api.managedGetDefaultBinding().invoke(entry.managed());
            if (defaults != null) api.managedSetBinding().invoke(entry.managed(), defaults);
            markDirty(entry.managed());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not reset Kuma keybind: " + e.getMessage(), e);
        }
    }

    public static void resetAllVirtual(Collection<KeyMapping> vanillaMappings) {
        for (VirtualEntry entry : virtualEntries(vanillaMappings)) {
            try { resetVirtual(entry); } catch (RuntimeException ignored) {}
        }
    }

    private static KeyContext resolveManagedContext(Bridge api, Object managed) {
        Field f = optionalField(managed.getClass(), "context");
        if (f == null) f = optionalField(managed.getClass(), "conflictContext");
        if (f != null) {
            try {
                KeyContext ctx = toKeyContext(api, f.get(managed));
                if (ctx != null) return ctx;
            } catch (ReflectiveOperationException | RuntimeException ignored) {}
        }
        return KeyContext.UNIVERSAL;
    }

    private static KeyContext toKeyContext(Bridge api, Object raw) throws ReflectiveOperationException {
        if (raw instanceof Enum<?> context) {
            return switch (context.name()) {
                case "WORLD" -> KeyContext.IN_GAME;
                case "SCREEN" -> KeyContext.GUI;
                default -> KeyContext.UNIVERSAL;
            };
        }
        if (raw == null || api.contextIdentifier() == null) return null;
        Object idObj = api.contextIdentifier().invoke(raw);
        if (idObj == null) return KeyContext.UNIVERSAL;
        String id = idObj.toString();
        return switch (id) {
            case "kuma:universal" -> KeyContext.UNIVERSAL;
            case "kuma:screen" -> KeyContext.GUI;
            case "kuma:world" -> KeyContext.IN_GAME;
            default -> KeyContext.of("kuma:" + id.replace(':', '/'));
        };
    }

    private static Shortcut toShortcut(Bridge api, Object binding) throws ReflectiveOperationException {
        if (binding == null) return null;
        Object rawKey = api.bindingKey().invoke(binding);
        if (!(rawKey instanceof InputConstants.Key mainKey) || mainKey.equals(InputConstants.UNKNOWN)) return null;
        Object rawMods = api.bindingModifiers().invoke(binding);
        Set<Modifier> modifiers = EnumSet.noneOf(Modifier.class);
        Set<String> keys = new LinkedHashSet<>();
        if (rawMods != null) {
            Object listObj = api.modifiersAsList().invoke(rawMods);
            if (listObj instanceof List<?> modList) {
                for (Object item : modList) {
                    if (item instanceof Enum<?> e) {
                        switch (e.name()) {
                            case "SHIFT" -> modifiers.add(Modifier.SHIFT);
                            case "CONTROL" -> modifiers.add(Modifier.CTRL);
                            case "ALT" -> modifiers.add(Modifier.ALT);
                            default -> {}
                        }
                    }
                }
            }
            Object customObj = api.modifiersCustom().invoke(rawMods);
            if (customObj instanceof List<?> customList) {
                for (Object item : customList) {
                    if (item instanceof InputConstants.Key customKey && !customKey.equals(InputConstants.UNKNOWN)) {
                        keys.add(customKey.getName());
                    }
                }
            }
        }
        String mainName = mainKey.getName();
        if (mainName.equals(Shortcut.ESCAPE) && modifiers.isEmpty() && keys.isEmpty()) return null;
        keys.add(mainName);
        return new Shortcut(List.copyOf(keys), modifiers);
    }

    private static Object toInputBinding(Bridge api, Shortcut shortcut) throws ReflectiveOperationException {
        if (shortcut == null || shortcut.keys().stream().anyMatch(io.github.zct_studio.erbium.client.ClientErbium.WHEEL_KEYS::contains)) {
            return api.bindingNone().invoke(null);
        }
        Object km = api.modifiersNone().invoke(null);
        Set<Modifier> stdMods = EnumSet.noneOf(Modifier.class);
        stdMods.addAll(shortcut.modifiers());
        List<String> keys = shortcut.keys();
        String mainKey = null;
        List<String> customKeys = new ArrayList<>();

        if (keys.size() == 1) {
            mainKey = keys.get(0);
        } else {
            List<String> nonModifiers = new ArrayList<>();
            for (String key : keys) {
                Modifier asMod = keyToModifier(key);
                if (asMod != null) stdMods.add(asMod);
                else nonModifiers.add(key);
            }
            if (nonModifiers.isEmpty()) {
                mainKey = keys.get(keys.size() - 1);
                for (int i = 0; i < keys.size() - 1; i++) {
                    Modifier asMod = keyToModifier(keys.get(i));
                    if (asMod != null) stdMods.add(asMod);
                }
            } else {
                mainKey = nonModifiers.get(nonModifiers.size() - 1);
                for (int i = 0; i < nonModifiers.size() - 1; i++) {
                    customKeys.add(nonModifiers.get(i));
                }
            }
        }

        if (mainKey == null || io.github.zct_studio.erbium.client.ClientErbium.WHEEL_KEYS.contains(mainKey)) return api.bindingNone().invoke(null);
        InputConstants.Key mcMain;
        try {
            mcMain = InputConstants.getKey(mainKey);
        } catch (IllegalArgumentException ignored) {
            return api.bindingNone().invoke(null);
        }
        if (mcMain.equals(InputConstants.UNKNOWN)) return api.bindingNone().invoke(null);

        for (Modifier mod : stdMods) {
            String enumName = switch (mod) {
                case SHIFT -> "SHIFT";
                case CTRL -> "CONTROL";
                case ALT -> "ALT";
                case SUPER -> null;
            };
            if (enumName != null) {
                Object constant = enumConstant(api.keyModifierEnum(), enumName);
                if (constant != null) km = api.modifiersAddModifier().invoke(km, constant);
            } else {
                km = api.modifiersAddCustom().invoke(km, InputConstants.getKey("key.keyboard.left.win"));
            }
        }
        for (String custom : customKeys) {
            InputConstants.Key mcCustom = InputConstants.getKey(custom);
            if (!mcCustom.equals(InputConstants.UNKNOWN)) {
                km = api.modifiersAddCustom().invoke(km, mcCustom);
            }
        }
        return api.bindingOf().invoke(null, mcMain, km);
    }

    private static Modifier keyToModifier(String key) {
        return switch (key) {
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> Modifier.SHIFT;
            case "key.keyboard.left.control", "key.keyboard.right.control" -> Modifier.CTRL;
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> Modifier.ALT;
            default -> null;
        };
    }

    private static Object enumConstant(Class<?> enumType, String name) {
        if (enumType == null || !enumType.isEnum()) return null;
        for (Object constant : enumType.getEnumConstants()) {
            if (((Enum<?>) constant).name().equals(name)) return constant;
        }
        return null;
    }

    private static Bridge bridge() {
        if (initialized) return bridge;
        synchronized (KumaKeys.class) {
            if (initialized) return bridge;
            try {
                Class<?> kumaKeyMapping;
                try {
                    kumaKeyMapping = loadClass("net.blay09.mods.kuma.api.KumaKeyMapping");
                } catch (ClassNotFoundException legacy) {
                    kumaKeyMapping = null;
                }
                Class<?> managed = loadClass("net.blay09.mods.kuma.api.ManagedKeyMapping");
                Class<?> inputBinding = loadClass("net.blay09.mods.kuma.api.InputBinding");
                Class<?> keyModifiers = loadClass("net.blay09.mods.kuma.api.KeyModifiers");
                Class<?> keyModifier = loadClass("net.blay09.mods.kuma.api.KeyModifier");
                Class<?> conflictContext = loadClass("net.blay09.mods.kuma.api.KeyConflictContext");
                Method registryGetAll = null;
                try {
                    Class<?> registry = loadClass("net.blay09.mods.kuma.ManagedKeyMappingRegistry");
                    registryGetAll = registry.getMethod("getKeyMappings");
                } catch (ClassNotFoundException | NoSuchMethodException ignored) {}

                Method managedGetStorage = optionalMethod(managed, "getStorage");
                Method storageSave = null;
                try {
                    Class<?> storageClass = loadClass("net.blay09.mods.kuma.api.KeyMappingStorage");
                    storageSave = optionalMethod(storageClass, "saveKeyMapping", managed);
                } catch (ClassNotFoundException ignored) {}

                bridge = new Bridge(
                    kumaKeyMapping,
                    optionalMethod(kumaKeyMapping, "kuma$isManaged"),
                    optionalMethod(kumaKeyMapping, "kuma$getManagedKeyMapping"),
                    optionalMethod(kumaKeyMapping, "kuma$getConflictContext"),
                    optionalMethod(kumaKeyMapping, "kuma$setModifiers", keyModifiers),
                    optionalMethod(kumaKeyMapping, "kuma$getDefaultModifiers"),
                    registryGetAll,
                    optionalMethod(managed, "getId"),
                    managed.getMethod("getBinding"),
                    optionalMethod(managed, "getDefaultBinding"),
                    managed.getMethod("setBinding", inputBinding),
                    managedGetStorage,
                    storageSave,
                    inputBinding.getMethod("key"),
                    inputBinding.getMethod("modifiers"),
                    optionalMethod(inputBinding, "of", InputConstants.Key.class, keyModifiers),
                    inputBinding.getMethod("none"),
                    keyModifiers.getMethod("none"),
                    keyModifiers.getMethod("asList"),
                    keyModifiers.getMethod("getCustomModifiers"),
                    optionalMethod(keyModifiers, "addModifier", keyModifier),
                    keyModifiers.getMethod("addCustomModifier", InputConstants.Key.class),
                    keyModifier,
                    optionalMethod(conflictContext, "identifier")
                );
            } catch (ClassNotFoundException ignored) {
                bridge = null;
            } catch (ReflectiveOperationException e) {
                ErbiumLog.warn("Detected Kuma API but could not bind reflection bridge", e);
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
        if (owner == null) return null;
        try {
            return owner.getMethod(name, params);
        } catch (NoSuchMethodException e) {
            return null;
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
}
