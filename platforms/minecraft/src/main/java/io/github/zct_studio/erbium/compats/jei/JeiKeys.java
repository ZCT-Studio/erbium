// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.jei;

import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.api.KeyContext;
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

    private record Access(Method modifiers, Method defaults) {}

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

    private JeiKeys() {}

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
