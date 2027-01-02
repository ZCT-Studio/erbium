// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.jei;

import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.api.KeyContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.KeyMapping;
//? if mc >= 1.21.9
import net.minecraft.client.input.InputQuirks;
//? end

public final class JeiKeys {
    private static final String FABRIC = "mezz.jei.fabric.input.";
    private static final String FML_CONTEXT = "mezz.jei.neoforge.input.JeiForgeKeyConflictContexts";
    private static final ThreadLocal<Integer> NATIVE_READ_DEPTH = ThreadLocal.withInitial(() -> 0);

    private record Access(Method modifiers, Method defaults) {}
    private record ContextAccess(Field contextField, Method isActiveMethod) {}

    private static final ClassValue<Access> ACCESS = new ClassValue<>() {
        @Override protected Access computeValue(Class<?> type) {
            try {
                if (type.getName().startsWith(FABRIC)) return new Access(type.getMethod("getModifiers"), type.getMethod("getDefaultModifiers"));
                return new Access(type.getMethod("getKeyModifier"), type.getMethod("getDefaultKeyModifier"));
            } catch (NoSuchMethodException e) {
                return new Access(null, null);
            }
        }
    };

    private static final ClassValue<ContextAccess> FABRIC_CONTEXT = new ClassValue<>() {
        @Override protected ContextAccess computeValue(Class<?> type) {
            if (!type.getName().startsWith(FABRIC)) return new ContextAccess(null, null);
            try {
                Field field = type.getDeclaredField("context");
                field.setAccessible(true);
                Method isActive = field.getType().getMethod("isActive");
                return new ContextAccess(field, isActive);
            } catch (ReflectiveOperationException e) {
                return new ContextAccess(null, null);
            }
        }
    };

    private JeiKeys() {}

    public static boolean resolvingNative() {
        return NATIVE_READ_DEPTH.get() > 0;
    }

    public static void beginNativeRead() {
        NATIVE_READ_DEPTH.set(NATIVE_READ_DEPTH.get() + 1);
    }

    public static void endNativeRead() {
        int depth = NATIVE_READ_DEPTH.get() - 1;
        if (depth <= 0) NATIVE_READ_DEPTH.remove();
        else NATIVE_READ_DEPTH.set(depth);
    }

    public static boolean isFabricContextActive(KeyMapping mapping) {
        if (mapping == null) return true;
        ContextAccess access = FABRIC_CONTEXT.get(mapping.getClass());
        if (access.contextField() == null || access.isActiveMethod() == null) return true;
        try {
            Object context = access.contextField().get(mapping);
            return context == null || Boolean.TRUE.equals(access.isActiveMethod().invoke(context));
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    public static KeyContext nativeContext(String key, Object context, KeyContext kind) {
        if (!key.startsWith("key.jei.")) return kind;
        if (context instanceof Enum<?> value && value.getDeclaringClass().getName().equals(FML_CONTEXT))
            return KeyContext.of("gui:jei/" + value.name().substring("JEI_GUI_".length()).toLowerCase(Locale.ROOT));
        return kind.equals(KeyContext.GUI) ? KeyContext.of("gui:jei/general") : kind;
    }

    public static boolean isGui(KeyContext context) {
        return context.areas().stream().anyMatch(area -> area.startsWith("gui:jei/"));
    }

    public static Set<Modifier> modifiers(KeyMapping mapping, boolean defaults) {
        Access access = ACCESS.get(mapping.getClass());
        Method getter = defaults ? access.defaults() : access.modifiers();
        if (getter == null) return Set.of();
        beginNativeRead();
        try {
            Object value = getter.invoke(mapping);
            if (value instanceof Set<?> values) {
                var modifiers = EnumSet.noneOf(Modifier.class);
                for (Object item : values) {
                    if (item instanceof Enum<?> key) {
                        Modifier modifier = modifier(key);
                        if (modifier != null) modifiers.add(modifier);
                    }
                }
                return modifiers;
            }
            Modifier modifier = value instanceof Enum<?> key ? modifier(key) : null;
            return modifier == null ? Set.of() : Set.of(modifier);
        } catch (ReflectiveOperationException e) {
            return Set.of();
        } finally {
            endNativeRead();
        }
    }

    public static Modifier modifier(Enum<?> key) {
        return switch (key.name()) {
            case "CONTROL" -> Modifier.CTRL;
//? if mc >= 1.21.9
            case "CONTROL_OR_COMMAND" -> InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY ? Modifier.SUPER : Modifier.CTRL;
//? else
//?~             case "CONTROL_OR_COMMAND" -> net.minecraft.client.Minecraft.ON_OSX ? Modifier.SUPER : Modifier.CTRL;
//? end
            case "COMMAND", "SUPER" -> Modifier.SUPER;
            case "SHIFT" -> Modifier.SHIFT;
            case "ALT" -> Modifier.ALT;
            default -> null;
        };
    }
}
