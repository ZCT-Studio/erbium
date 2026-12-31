// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.ipn;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.client.ClientErbium;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;
import io.github.zct_studio.erbium.core.ErbiumLog;

public final class IpnKeys {
    private static final String IPN = "org.anti_ad.mc.ipnext.config.";
    private static final String LIB = "org.anti_ad.mc.common.";

    public record Entry(String ref, String name, Shortcut current, Shortcut defaults, KeyContext context) {}

    private record Bridge(Object hotkeys, List<Method> options, Method main, Method alternatives,
                          Method current, Method defaults, Method set, Method settings, Method context,
                          List<Integer> mouseCodes, List<Integer> wheelCodes, Object manager, Method save) {}

    private static final Bridge BRIDGE = detect();

    private IpnKeys() {}

    private static Bridge detect() {
        try {
            Class<?> hotkeys = Class.forName(IPN + "Hotkeys");
            Class<?> option = Class.forName(LIB + "config.options.ConfigHotkey");
            Class<?> binding = Class.forName(LIB + "input.IKeybind");
            Class<?> codes = Class.forName(LIB + "input.KeyCodes");
            Class<?> config = Class.forName(IPN + "ConfigScreenSettings");
            Object manager = config.getMethod("getSaveLoadManager").invoke(config.getField("INSTANCE").get(null));
            List<Method> options = java.util.Arrays.stream(hotkeys.getMethods())
                .filter(method -> method.getName().startsWith("get") && method.getParameterCount() == 0
                    && option.isAssignableFrom(method.getReturnType()))
                .sorted(Comparator.comparing(Method::getName)).toList();
            Method settings = binding.getMethod("getSettings");
            List<Integer> mouseCodes = new ArrayList<>();
            for (int button = 1; button <= 8; button++) {
                mouseCodes.add(codes.getField("MOUSE_BUTTON_" + button).getInt(null));
            }
            List<Integer> wheelCodes = new ArrayList<>();
            for (String direction : List.of("UP", "DOWN", "LEFT", "RIGHT")) {
                wheelCodes.add(codes.getField("MOUSE_SCROLL_" + direction).getInt(null));
            }
            return new Bridge(hotkeys.getField("INSTANCE").get(null), options, option.getMethod("getRealMainKeybind"),
                option.getMethod("getAlternativeKeybinds"), binding.getMethod("getKeyCodes"),
                binding.getMethod("getDefaultKeyCodes"), binding.getMethod("setKeyCodes", List.class),
                settings, settings.getReturnType().getMethod("getContext"),
                List.copyOf(mouseCodes), List.copyOf(wheelCodes),
                manager, Class.forName(LIB + "config.builder.ConfigSaveLoadManager").getMethod("save"));
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    public static List<Entry> entries() {
        if (BRIDGE == null) return List.of();
        List<Entry> result = new ArrayList<>();
        try {
            for (Method option : BRIDGE.options()) {
                Object hotkey = option.invoke(BRIDGE.hotkeys());
                String name = option.getName().substring(3).replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
                String key = (String) hotkey.getClass().getMethod("getKey").invoke(hotkey);
                String translation = "inventoryprofiles.config.name." + key;
                if (Language.getInstance().has(translation)) name = Component.translatable(translation).getString();
                add(result, option.getName() + ":0", name, BRIDGE.main().invoke(hotkey));
            }
        } catch (ReflectiveOperationException | RuntimeException failure) {
            ErbiumLog.warn("Could not read IPN shortcuts", failure);
        }
        return result;
    }

    private static void add(List<Entry> result, String ref, String name, Object binding) throws ReflectiveOperationException {
        List<?> current = (List<?>) BRIDGE.current().invoke(binding);
        List<?> defaults = (List<?>) BRIDGE.defaults().invoke(binding);
        Shortcut shortcut = shortcut(current);
        Shortcut defaultShortcut = shortcut(defaults);
        if ((!current.isEmpty() && shortcut == null) || (!defaults.isEmpty() && defaultShortcut == null)) return;
        Object context = BRIDGE.context().invoke(BRIDGE.settings().invoke(binding));
        KeyContext scope = switch (((Enum<?>) context).name()) {
            case "GUI" -> KeyContext.GUI;
            case "INGAME" -> KeyContext.IN_GAME;
            default -> KeyContext.UNIVERSAL;
        };
        result.add(new Entry("ipn:" + ref, name, shortcut, defaultShortcut, scope));
    }

    private static Shortcut shortcut(List<?> codes) {
        if (codes.isEmpty() || codes.size() > 4) return null;
        List<String> keys = new ArrayList<>();
        for (Object raw : codes) {
            int code = (Integer) raw;
            int wheel = BRIDGE.wheelCodes().indexOf(code);
            if (wheel >= 0) {
                keys.add(ClientErbium.WHEEL_KEYS.get(wheel));
                continue;
            }
            int mouse = BRIDGE.mouseCodes().indexOf(code);
            if (mouse < 0 && code < 0) return null;
            var key = mouse >= 0 ? InputConstants.getKey(MOUSE_KEYS.get(mouse)) : keyboard(code);
            if (key.equals(InputConstants.UNKNOWN)) return null;
            keys.add(key.getName());
        }
        return new Shortcut(keys, Set.of());
    }

    private static InputConstants.Key keyboard(int code) {
        //? if mc >= 26
//? if mc >= 26.4
//?~         return InputConstants.getKey(new net.minecraft.client.input.KeyEvent(code, 0, 0, false));
//? else
        return InputConstants.getKey(new net.minecraft.client.input.KeyEvent(code, 0, 0));
//? end
        //? elif mc >= 1.21.9
//?~         return InputConstants.getKey(new net.minecraft.client.input.KeyEvent(code, 0, 0));
        //? else
//?~         return InputConstants.getKey(code, 0);
        //? end
    }

    private static final List<String> MOUSE_KEYS = List.of("key.mouse.left", "key.mouse.right",
        "key.mouse.middle", "key.mouse.4", "key.mouse.5", "key.mouse.6", "key.mouse.7", "key.mouse.8");

    public static final List<String> FIELDS = List.of("ActivateOn", "Context", "AllowExtraKeys",
        "OrderSensitive", "ModifierKey");

    public record Advanced(List<Object> values, List<Object> defaults, List<Shortcut> alternatives) {}

    public static Advanced settings(String ref) {
        try {
            Object hotkey = option(ref);
            Object main = BRIDGE.main().invoke(hotkey);
            Object current = BRIDGE.settings().invoke(main);
            Object defaults = main.getClass().getMethod("getDefaultSettings").invoke(main);
            List<Shortcut> alternatives = new ArrayList<>();
            for (Object binding : (List<?>) BRIDGE.alternatives().invoke(hotkey)) {
                alternatives.add(shortcut((List<?>) BRIDGE.current().invoke(binding)));
            }
            return new Advanced(values(current), values(defaults), alternatives);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalArgumentException("Could not read IPN settings", failure);
        }
    }

    private static List<Object> values(Object settings) throws ReflectiveOperationException {
        List<Object> values = new ArrayList<>();
        for (String field : FIELDS) values.add(settings.getClass().getMethod("get" + field).invoke(settings));
        return values;
    }

    public static List<Object> changedValues(Advanced advanced, int index, boolean reset) {
        return changedValues(advanced, index, reset, 1);
    }

    public static List<Object> changedValues(Advanced advanced, int index, boolean reset, int direction) {
        var values = new ArrayList<>(advanced.values());
        Object old = values.get(index);
        if (reset) values.set(index, advanced.defaults().get(index));
        else if (old instanceof Boolean flag) values.set(index, !flag);
        else {
            Enum<?> value = (Enum<?>) old;
            Object[] constants = value.getDeclaringClass().getEnumConstants();
            values.set(index, constants[Math.floorMod(value.ordinal() + direction, constants.length)]);
        }
        return values;
    }

    public static void setSettings(String ref, List<Object> values) {
        try {
            Object main = BRIDGE.main().invoke(option(ref));
            Object current = BRIDGE.settings().invoke(main);
            Class<?> type = current.getClass();
            Object next = type.getConstructor(values.get(1).getClass(), values.get(0).getClass(),
                boolean.class, boolean.class, values.get(4).getClass())
                .newInstance(values.get(1), values.get(0), values.get(2), values.get(3), values.get(4));
            var setter = main.getClass().getMethod("setSettings", type);
            setter.invoke(main, next);
            try {
                save();
            } catch (IllegalArgumentException failure) {
                setter.invoke(main, current);
                throw failure;
            }
        } catch (ReflectiveOperationException failure) {
            throw new IllegalArgumentException("Could not update IPN settings", failure);
        }
    }

    @SuppressWarnings("unchecked")
    public static void changeAlternative(String ref, int index, Shortcut shortcut) {
        List<Integer> keys = codes(shortcut);
        try {
            Object hotkey = option(ref);
            Object main = BRIDGE.main().invoke(hotkey);
            List<Object> alternatives = (List<Object>) BRIDGE.alternatives().invoke(hotkey);
            if (index >= alternatives.size() && keys.isEmpty()) return;
            if (index > alternatives.size()) throw new IllegalArgumentException("Select the next available alternative");
            if (index == alternatives.size()) {
                Class<?> binding = Class.forName(LIB + "input.IKeybind");
                Object added = Class.forName(LIB + "input.AlternativeKeybind").getConstructor(binding).newInstance(main);
                BRIDGE.set().invoke(added, keys);
                alternatives.add(added);
                try {
                    save();
                } catch (IllegalArgumentException failure) {
                    alternatives.remove(index);
                    throw failure;
                }
            } else {
                Object existing = alternatives.get(index);
                List<?> previous = List.copyOf((List<?>) BRIDGE.current().invoke(existing));
                if (keys.isEmpty()) alternatives.remove(index);
                else BRIDGE.set().invoke(existing, keys);
                try {
                    save();
                } catch (IllegalArgumentException failure) {
                    if (keys.isEmpty()) alternatives.add(index, existing);
                    else BRIDGE.set().invoke(existing, previous);
                    throw failure;
                }
            }
        } catch (ReflectiveOperationException failure) {
            throw new IllegalArgumentException("Could not update IPN alternative", failure);
        }
    }

    public static List<Component> tooltip(String ref) {
        if (BRIDGE == null) return List.of();
        try {
            Object hotkey = option(ref);
            String key = (String) hotkey.getClass().getMethod("getKey").invoke(hotkey);
            String description = "inventoryprofiles.config.description." + key;
            Object binding = BRIDGE.main().invoke(hotkey);
            Object settings = BRIDGE.settings().invoke(binding);
            String context = ((Enum<?>) BRIDGE.context().invoke(settings)).name();
            Class<?> type = settings.getClass();
            String activation = ((Enum<?>) type.getMethod("getActivateOn").invoke(settings)).name();
            List<Component> lines = new ArrayList<>();
            if (Language.getInstance().has(description)) lines.add(Component.translatable(description));
            lines.add(Component.translatable("erbium.ipn.advanced"));
            lines.add(Component.translatable("erbium.ipn.summary",
                Component.translatable("erbium.ipn.context." + context.toLowerCase(java.util.Locale.ROOT)),
                Component.translatable("erbium.ipn.action." + activation.toLowerCase(java.util.Locale.ROOT)),
                ((List<?>) BRIDGE.alternatives().invoke(hotkey)).size()));
            return lines;
        } catch (ReflectiveOperationException failure) {
            return List.of(Component.translatable("erbium.ipn.advanced"));
        }
    }

    public static void save() {
        if (BRIDGE == null) return;
        try {
            BRIDGE.save().invoke(BRIDGE.manager());
        } catch (ReflectiveOperationException failure) {
            throw new IllegalArgumentException("Could not save IPN advanced settings", failure);
        }
    }

    private static Object option(String ref) throws ReflectiveOperationException {
        String name = ref.split(":")[1];
        Method method = BRIDGE.options().stream().filter(candidate -> candidate.getName().equals(name))
            .findFirst().orElseThrow();
        return method.invoke(BRIDGE.hotkeys());
    }

    public static void update(String ref, Shortcut shortcut, boolean reset) {
        if (BRIDGE == null) return;
        String[] parts = ref.split(":");
        try {
            Method option = BRIDGE.options().stream().filter(method -> method.getName().equals(parts[1]))
                .findFirst().orElseThrow();
            Object hotkey = option.invoke(BRIDGE.hotkeys());
            int index = Integer.parseInt(parts[2]);
            Object binding = index == 0 ? BRIDGE.main().invoke(hotkey)
                : ((List<?>) BRIDGE.alternatives().invoke(hotkey)).get(index - 1);
            List<?> before = List.copyOf((List<?>) BRIDGE.current().invoke(binding));
            List<?> keys = reset ? (List<?>) BRIDGE.defaults().invoke(binding) : codes(shortcut);
            BRIDGE.set().invoke(binding, keys);
            try {
                BRIDGE.save().invoke(BRIDGE.manager());
            } catch (ReflectiveOperationException failure) {
                BRIDGE.set().invoke(binding, before);
                throw failure;
            }
        } catch (ReflectiveOperationException failure) {
            throw new IllegalArgumentException("Could not save the IPN shortcut", failure);
        }
    }

    private static List<Integer> codes(Shortcut shortcut) {
        if (shortcut == null) return List.of();
        List<Integer> result = new ArrayList<>();
        for (var modifier : shortcut.modifiers()) {
            String name = switch (modifier) {
                case CTRL -> "control";
                case ALT -> "alt";
                case SHIFT -> "shift";
                case SUPER -> "win";
            };
            result.add(InputConstants.getKey("key.keyboard.left." + name).getValue());
        }
        for (String name : shortcut.keys()) {
            int wheel = ClientErbium.WHEEL_KEYS.indexOf(name);
            if (wheel >= 0) {
                result.add(BRIDGE.wheelCodes().get(wheel));
                continue;
            }
            var key = InputConstants.getKey(name);
            if (key.equals(InputConstants.UNKNOWN) || name.startsWith("scancode.")) {
                throw new IllegalArgumentException("IPN does not support " + name);
            }
            if (key.getType() == InputConstants.Type.MOUSE) {
                int button = MOUSE_KEYS.indexOf(key.getName());
                if (button < 0) throw new IllegalArgumentException("IPN does not support " + name);
                result.add(BRIDGE.mouseCodes().get(button));
            } else {
                result.add(key.getValue());
            }
        }
        return result;
    }
}
