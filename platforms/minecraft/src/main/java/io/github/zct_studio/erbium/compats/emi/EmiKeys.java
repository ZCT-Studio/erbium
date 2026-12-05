// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats.emi;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class EmiKeys {
    public record Entry(String ref, String name, Shortcut current, Shortcut defaults, KeyContext context) {}
    private record Bridge(Class<?> keyType, Field bound, Field defaults, Field translation,
                          Method key, Method modifiers, Method setBinds, Method save,
                          Constructor<?> constructor, List<Field> fields) {}

    private static final Bridge BRIDGE = detect();
    private static final boolean UNOFFICIAL = detectUnofficial();

    private EmiKeys() {}

    public static boolean isUnofficial() {
        return UNOFFICIAL;
    }

    public static String providerName() {
        return UNOFFICIAL ? "EMI Unofficial Port Unstable" : "EMI";
    }

    public static Screen createConfigScreen(Screen parent) {
        if (BRIDGE == null) return null;
        try {
            Class<?> screenClass = Class.forName("dev.emi.emi.screen.ConfigScreen", false, BRIDGE.keyType().getClassLoader());
            return (Screen) screenClass.getConstructor(Screen.class).newInstance(parent);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    private static boolean detectUnofficial() {
        if (BRIDGE == null) return false;
        String meta = readModMeta("emi");
        if (meta != null && meta.toLowerCase(Locale.ROOT).contains("unofficial")) return true;
        //? if mc >= 1.21.2
        return true;
        //? else
//?~         return false;
        //? end
    }

    private static String readModMeta(String modId) {
        try {
            Class<?> loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader");
            Object loader = loaderClass.getMethod("getInstance").invoke(null);
            Object opt = loaderClass.getMethod("getModContainer", String.class).invoke(loader, modId);
            if (opt instanceof java.util.Optional<?> optional && optional.isPresent()) {
                Object meta = optional.get().getClass().getMethod("getMetadata").invoke(optional.get());
                Object name = meta.getClass().getMethod("getName").invoke(meta);
                Object ver = meta.getClass().getMethod("getVersion").invoke(meta);
                return String.valueOf(name) + " " + ver;
            }
        } catch (Throwable ignored) {}
        for (String modListName : new String[] { "net.neoforged.fml.ModList", "net.minecraftforge.fml.ModList" }) {
            try {
                Class<?> modListClass = Class.forName(modListName);
                Object modList = modListClass.getMethod("get").invoke(null);
                Object opt = modListClass.getMethod("getModContainerById", String.class).invoke(modList, modId);
                if (opt instanceof java.util.Optional<?> optional && optional.isPresent()) {
                    Object info = optional.get().getClass().getMethod("getModInfo").invoke(optional.get());
                    Object name = info.getClass().getMethod("getDisplayName").invoke(info);
                    Object ver = info.getClass().getMethod("getVersion").invoke(info);
                    return String.valueOf(name) + " " + ver;
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static Bridge detect() {
        try {
            Class<?> config = Class.forName("dev.emi.emi.config.EmiConfig", false, EmiKeys.class.getClassLoader());
            Class<?> bind = Class.forName("dev.emi.emi.input.EmiBind", false, config.getClassLoader());
            Class<?> key = Class.forName(bind.getName() + "$ModifiedKey", false, bind.getClassLoader());
            List<Field> fields = java.util.Arrays.stream(config.getFields())
                .filter(field -> field.getType() == bind && java.lang.reflect.Modifier.isStatic(field.getModifiers()))
                .sorted(Comparator.comparing(Field::getName)).toList();
            return new Bridge(key, bind.getField("boundKeys"), bind.getField("defaultKeys"),
                bind.getField("translationKey"), key.getMethod("key"), key.getMethod("modifiers"),
                bind.getMethod("setBinds", Array.newInstance(key, 0).getClass()), config.getMethod("writeConfig"),
                key.getConstructor(InputConstants.Key.class, int.class), fields);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    public static List<Entry> entries() {
        if (BRIDGE == null) return List.of();
        List<Entry> result = new ArrayList<>();
        for (Field field : BRIDGE.fields()) {
            try {
                Object bind = field.get(null);
                List<?> keys = (List<?>) BRIDGE.bound().get(bind);
                List<?> defaults = (List<?>) BRIDGE.defaults().get(bind);
                String name = Component.translatable((String) BRIDGE.translation().get(bind)).getString();
                for (int index = 0; index < Math.max(1, keys.size()); index++) {
                    KeyContext context = field.getName().equals("toggleVisibility") ? KeyContext.UNKNOWN : KeyContext.GUI;
                    result.add(new Entry("emi:" + field.getName() + ":" + index,
                        index == 0 ? name : name + " (" + (index + 1) + ")",
                        decode(keys, index), decode(defaults, index), context));
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
                System.getLogger("Erbium").log(System.Logger.Level.WARNING, "Could not read EMI binding " + field.getName(), failure);
            }
        }
        return result;
    }

    private static Shortcut decode(List<?> keys, int index) throws ReflectiveOperationException {
        if (index >= keys.size()) return null;
        Object entry = keys.get(index);
        var key = (InputConstants.Key) BRIDGE.key().invoke(entry);
        if (key.equals(InputConstants.UNKNOWN)) return null;
        int mask = (int) BRIDGE.modifiers().invoke(entry);
        var modifiers = EnumSet.noneOf(Modifier.class);
        if ((mask & 1) != 0) modifiers.add(Modifier.CTRL);
        if ((mask & 2) != 0) modifiers.add(Modifier.ALT);
        if ((mask & 4) != 0) modifiers.add(Modifier.SHIFT);
        return new Shortcut(key.getName(), modifiers);
    }

    public static void update(String ref, Shortcut shortcut, boolean reset) {
        if (BRIDGE == null) return;
        String[] parts = ref.split(":");
        int index = Integer.parseInt(parts[2]);
        try {
            Field field = BRIDGE.fields().stream().filter(f -> f.getName().equals(parts[1])).findFirst().orElseThrow();
            Object bind = field.get(null);
            List<?> original = List.copyOf((List<?>) BRIDGE.bound().get(bind));
            List<Object> keys = new ArrayList<>(original);
            List<?> defaults = (List<?>) BRIDGE.defaults().get(bind);
            Object next = reset && index < defaults.size() ? defaults.get(index) : encode(reset ? null : shortcut);
            if (index < keys.size()) keys.set(index, next);
            else if (index == keys.size()) keys.add(next);
            set(bind, keys);
            ensureBoundSize(bind, keys);
            try {
                BRIDGE.save().invoke(null);
            } catch (ReflectiveOperationException | LinkageError failure) {
                setDirect(bind, original);
                throw failure;
            }
        } catch (ReflectiveOperationException | LinkageError failure) {
            throw new IllegalArgumentException("Could not save the EMI binding", failure);
        }
    }

    public static void add(String ref) {
        if (BRIDGE == null) return;
        String[] parts = ref.split(":");
        try {
            Field field = BRIDGE.fields().stream().filter(f -> f.getName().equals(parts[1])).findFirst().orElseThrow();
            Object bind = field.get(null);
            List<?> original = List.copyOf((List<?>) BRIDGE.bound().get(bind));
            List<Object> keys = new ArrayList<>(original);
            if (keys.isEmpty()) keys.add(encode(null));
            keys.add(encode(null));
            setDirect(bind, keys);
        } catch (ReflectiveOperationException | LinkageError failure) {
            throw new IllegalArgumentException("Could not add an EMI binding", failure);
        }
    }

    public static void remove(String ref) {
        if (BRIDGE == null) return;
        String[] parts = ref.split(":");
        int index = Integer.parseInt(parts[2]);
        if (index <= 0) return;
        try {
            Field field = BRIDGE.fields().stream().filter(f -> f.getName().equals(parts[1])).findFirst().orElseThrow();
            Object bind = field.get(null);
            List<?> original = List.copyOf((List<?>) BRIDGE.bound().get(bind));
            if (index >= original.size()) return;
            List<Object> keys = new ArrayList<>(original);
            keys.remove(index);
            set(bind, keys);
            ensureBoundSize(bind, keys);
            try {
                BRIDGE.save().invoke(null);
            } catch (ReflectiveOperationException | LinkageError failure) {
                setDirect(bind, original);
                throw failure;
            }
        } catch (ReflectiveOperationException | LinkageError failure) {
            throw new IllegalArgumentException("Could not remove the EMI binding", failure);
        }
    }

    private static void ensureBoundSize(Object bind, List<Object> expected) throws ReflectiveOperationException {
        List<?> actual = (List<?>) BRIDGE.bound().get(bind);
        if (actual == null || actual.size() != expected.size()) {
            setDirect(bind, expected);
        }
    }

    @SuppressWarnings("unchecked")
    private static void setDirect(Object bind, List<?> keys) throws ReflectiveOperationException {
        List<Object> current = (List<Object>) BRIDGE.bound().get(bind);
        if (current != null) {
            try {
                current.clear();
                current.addAll(keys);
                return;
            } catch (UnsupportedOperationException ignored) {
            }
        }
        BRIDGE.bound().set(bind, new ArrayList<>(keys));
    }

    private static void set(Object bind, List<?> keys) throws ReflectiveOperationException {
        Object array = Array.newInstance(BRIDGE.keyType(), keys.size());
        for (int i = 0; i < keys.size(); i++) Array.set(array, i, keys.get(i));
        BRIDGE.setBinds().invoke(bind, array);
    }

    private static Object encode(Shortcut shortcut) throws ReflectiveOperationException {
        if (shortcut == null) return BRIDGE.constructor().newInstance(InputConstants.UNKNOWN, 0);
        int mask = 0;
        for (Modifier modifier : shortcut.modifiers()) mask |= modifierBit(modifier);
        String main = null;
        for (String key : shortcut.keys()) {
            int bit = switch (key) {
                case "key.keyboard.left.control", "key.keyboard.right.control" -> 1;
                case "key.keyboard.left.alt", "key.keyboard.right.alt" -> 2;
                case "key.keyboard.left.shift", "key.keyboard.right.shift" -> 4;
                default -> 0;
            };
            if (bit != 0 && shortcut.size() > 1) mask |= bit;
            else if (main == null) main = key;
            else throw new IllegalArgumentException("EMI accepts one main key with Ctrl, Alt or Shift modifiers");
        }
        if (main == null) main = shortcut.key();
        if (main.endsWith(".control")) mask &= ~1;
        if (main.endsWith(".alt")) mask &= ~2;
        if (main.endsWith(".shift")) mask &= ~4;
        InputConstants.Key key = InputConstants.getKey(main);
        if (key.equals(InputConstants.UNKNOWN)) throw new IllegalArgumentException("Unsupported EMI key: " + main);
        return BRIDGE.constructor().newInstance(key, mask);
    }

    private static int modifierBit(Modifier modifier) {
        return switch (modifier) {
            case CTRL -> 1;
            case ALT -> 2;
            case SHIFT -> 4;
            case SUPER -> throw new IllegalArgumentException("EMI does not support Super as a modifier");
        };
    }
}
