// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.compats.jei.JeiKeys;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;

// Keeps profile bindings out of options.txt, including the loader's native modifier
final class NativeBindings {
    private record Key(InputConstants.Key code, Enum<?> modifier) {}
    private record Change(Key original, Key active) {}
    private final Map<KeyMapping, Change> changes = new IdentityHashMap<>();
    private int saveDepth;

    private record Access(Method getter, Method setter) {
        static Access find() {
            try {
                Method getter = KeyMapping.class.getMethod("getKeyModifier");
                return new Access(getter, KeyMapping.class.getMethod("setKeyModifierAndCode",
                    getter.getReturnType(), InputConstants.Key.class));
            } catch (NoSuchMethodException ignored) {
                return new Access(null, null);
            }
        }
    }

    private static final Access ACCESS = Access.find();

    private static Enum<?> modifier(Modifier desired) {
        if (ACCESS.getter() == null) return null;
        for (Object constant : ACCESS.getter().getReturnType().getEnumConstants()) {
            Enum<?> value = (Enum<?>) constant;
            if (desired == null ? value.name().equals("NONE") : JeiKeys.modifier(value) == desired) return value;
        }
        return null;
    }

    static boolean isModifierKey(String key) {
        return modifierForKey(key) != null;
    }

    private static Modifier modifierForKey(String key) {
        Modifier requested = switch (key) {
            case "key.keyboard.left.control", "key.keyboard.right.control" -> Modifier.CTRL;
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> Modifier.ALT;
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> Modifier.SHIFT;
            default -> null;
        };
        return requested != null && modifier(requested) != null ? requested : null;
    }

    static Shortcut normalize(Shortcut input) {
        if (input == null) return null;
        if (input.keys().size() == 2 && input.modifiers().isEmpty()) {
            Modifier held = modifierForKey(input.keys().get(0));
            if (held == null) return null;
            input = new Shortcut(input.keys().get(1), Set.of(held));
        }
        if (input.keys().size() != 1 || input.modifiers().size() > 1 || input.key().startsWith("key.mouse.scroll.")) return null;
        if (!input.modifiers().isEmpty() && modifier(input.modifiers().iterator().next()) == null) return null;
        return input;
    }

    boolean contains(KeyMapping mapping) { return changes.containsKey(mapping); }

    boolean originalIsDefault(KeyMapping mapping) {
        Key original = changes.get(mapping).original();
        Modifier held = original.modifier() == null ? null : JeiKeys.modifier(original.modifier());
        return original.code().equals(mapping.getDefaultKey())
            && JeiKeys.modifiers(mapping, true).equals(held == null ? Set.of() : Set.of(held));
    }

    private static void set(KeyMapping mapping, Key key) {
        if (ACCESS.setter() == null) mapping.setKey(key.code());
        else try {
            ACCESS.setter().invoke(mapping, key.modifier(), key.code());
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot update native key modifier", error);
        }
    }

    private static Key read(KeyMapping mapping) throws ReflectiveOperationException {
        return new Key(InputConstants.getKey(mapping.saveString()),
            ACCESS.getter() == null ? null : (Enum<?>) ACCESS.getter().invoke(mapping));
    }

    // Edits made in the vanilla controls screen belong to the current profile too.
    Map<String, String> edits() {
        if (saveDepth != 0 || changes.isEmpty()) return Map.of();
        Map<String, String> result = new java.util.LinkedHashMap<>();
        for (var entry : changes.entrySet()) {
            KeyMapping mapping = entry.getKey();
            try {
                Key current = read(mapping);
                if (current.equals(entry.getValue().active())) continue;
                Modifier held = current.modifier() == null ? null : JeiKeys.modifier(current.modifier());
                String value = current.code().equals(InputConstants.UNKNOWN) ? ""
                    : new Shortcut(current.code().getName(), held == null ? Set.of() : Set.of(held)).toString();
                result.put("minecraft:" + mapping.getName(), value);
            } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
                // Leave unsupported native codes alone.
            }
        }
        return result;
    }

    void sync(Map<KeyMapping, String> selected) {
        boolean dirty = !changes.isEmpty();
        changes.forEach((mapping, change) -> {
            if (!selected.containsKey(mapping)) {
                mapping.setDown(false);
                set(mapping, change.original());
            }
        });
        changes.keySet().retainAll(selected.keySet());
        for (var entry : selected.entrySet()) {
            KeyMapping mapping = entry.getKey();
            String override = entry.getValue();
            try {
                Change previous = changes.get(mapping);
                Key original = previous == null ? read(mapping) : previous.original();
                Key active = original;
                if (override != null) {
                    Shortcut shortcut = override.isEmpty() ? null : normalize(Shortcut.parse(override));
                    if (override.isEmpty()) active = new Key(InputConstants.UNKNOWN, modifier(null));
                    else if (shortcut != null) active = new Key(ClientErbium.physicalKey(shortcut.key()),
                        modifier(shortcut.modifiers().stream().findFirst().orElse(null)));
                }
                if (previous != null && !previous.active().equals(active)) mapping.setDown(false);
                changes.put(mapping, new Change(original, active));
                Key target = saveDepth == 0 ? active : original;
                if (!target.equals(read(mapping))) set(mapping, target);
                dirty = true;
            } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
                // Unknown inputs cannot be projected onto a native key.
            }
        }
        if (dirty) KeyMapping.resetMapping();
    }

    void optionsSave(boolean entering) {
        if (entering) {
            if (saveDepth++ != 0) return;
        } else if (saveDepth == 0 || --saveDepth != 0) return;
        changes.forEach((mapping, change) -> {
            if (!change.active().equals(change.original())) set(mapping, entering ? change.original() : change.active());
        });
        if (!entering && !changes.isEmpty()) KeyMapping.resetMapping();
    }
}
