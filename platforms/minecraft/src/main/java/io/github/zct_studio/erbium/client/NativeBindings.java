// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.compats.amecs.AmecsKeys;
import io.github.zct_studio.erbium.compats.jei.JeiKeys;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;

// Keeps profile bindings out of options.txt, including the loader's native modifier
final class NativeBindings {
    private record Key(InputConstants.Key code, Enum<?> modifier, Set<?> fabricModifiers) {}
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

    private record FabricJeiAccess(Method getter, Method setter, Class<?> modifierEnum) {}

    private static final Access ACCESS = Access.find();
    private static final ClassValue<FabricJeiAccess> FABRIC_JEI = new ClassValue<>() {
        @Override protected FabricJeiAccess computeValue(Class<?> type) {
            if (!type.getName().equals("mezz.jei.fabric.input.FabricKeyMapping")) {
                return new FabricJeiAccess(null, null, null);
            }
            try {
                Method getter = type.getMethod("getModifiers");
                Method setter = type.getMethod("setKeyAndModifiers", InputConstants.Key.class, Set.class);
                Class<?> modEnum = Class.forName("mezz.jei.fabric.input.FabricKeyModifier", false, type.getClassLoader());
                return new FabricJeiAccess(getter, setter, modEnum);
            } catch (ReflectiveOperationException ignored) {
                return new FabricJeiAccess(null, null, null);
            }
        }
    };

    static boolean isFabricJei(KeyMapping mapping) {
        return mapping != null && (FABRIC_JEI.get(mapping.getClass()).setter() != null || AmecsKeys.isJeiAmecs(mapping));
    }

    private static Enum<?> modifier(Modifier desired) {
        if (ACCESS.getter() == null) return null;
        for (Object constant : ACCESS.getter().getReturnType().getEnumConstants()) {
            Enum<?> value = (Enum<?>) constant;
            if (desired == null ? value.name().equals("NONE") : JeiKeys.modifier(value) == desired) return value;
        }
        return null;
    }

    private static Set<?> toFabricModifiers(Class<?> modEnum, Set<Modifier> desired) {
        if (modEnum == null || desired == null || desired.isEmpty()) return Set.of();
        var result = new java.util.LinkedHashSet<Object>();
        for (Object constant : modEnum.getEnumConstants()) {
            if (constant instanceof Enum<?> value) {
                Modifier mapped = JeiKeys.modifier(value);
                if (mapped != null && desired.contains(mapped)) result.add(value);
            }
        }
        return Set.copyOf(result);
    }

    private static Set<Modifier> fromFabricModifiers(Set<?> values) {
        if (values == null || values.isEmpty()) return Set.of();
        var result = java.util.EnumSet.noneOf(Modifier.class);
        for (Object item : values) {
            if (item instanceof Enum<?> value) {
                Modifier mapped = JeiKeys.modifier(value);
                if (mapped != null) result.add(mapped);
            }
        }
        return result;
    }

    static boolean isModifierKey(String key) {
        return modifierForKey(key) != null;
    }

    static boolean isModifierKey(KeyMapping mapping, String key) {
        return isFabricJei(mapping) ? fabricModifierForKey(key) != null : isModifierKey(key);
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

    private static Modifier fabricModifierForKey(String key) {
        return switch (key) {
            case "key.keyboard.left.control", "key.keyboard.right.control" -> Modifier.CTRL;
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> Modifier.ALT;
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> Modifier.SHIFT;
            case "key.keyboard.left.win", "key.keyboard.right.win",
                 "key.keyboard.left.super", "key.keyboard.right.super" -> Modifier.SUPER;
            default -> null;
        };
    }

    static Shortcut normalize(KeyMapping mapping, Shortcut input) {
        if (input == null) return null;
        if (!isFabricJei(mapping)) return normalize(input);
        if (input.keys().size() >= 2 && input.modifiers().isEmpty()) {
            var mods = java.util.EnumSet.noneOf(Modifier.class);
            for (int i = 0; i < input.keys().size() - 1; i++) {
                Modifier held = fabricModifierForKey(input.keys().get(i));
                if (held == null) return null;
                mods.add(held);
            }
            input = new Shortcut(input.keys().get(input.keys().size() - 1), mods);
        }
        if (input.keys().size() != 1 || input.key().startsWith("key.mouse.scroll.")) return null;
        return input;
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
        if (AmecsKeys.isJeiAmecs(mapping)) {
            return original.code().equals(mapping.getDefaultKey())
                && AmecsKeys.readModifiers(mapping, true).equals(original.fabricModifiers() == null ? Set.of() : original.fabricModifiers());
        }
        if (original.fabricModifiers() != null) {
            return original.code().equals(mapping.getDefaultKey())
                && JeiKeys.modifiers(mapping, true).equals(fromFabricModifiers(original.fabricModifiers()));
        }
        Modifier held = original.modifier() == null ? null : JeiKeys.modifier(original.modifier());
        return original.code().equals(mapping.getDefaultKey())
            && JeiKeys.modifiers(mapping, true).equals(held == null ? Set.of() : Set.of(held));
    }

    private static void set(KeyMapping mapping, Key key) {
        if (AmecsKeys.isJeiAmecs(mapping)) {
            mapping.setKey(key.code());
            @SuppressWarnings("unchecked")
            Set<Modifier> mods = key.fabricModifiers() == null ? Set.of() : (Set<Modifier>) key.fabricModifiers();
            AmecsKeys.writeModifiers(mapping, key.code().equals(InputConstants.UNKNOWN) ? Set.of() : mods);
            return;
        }
        FabricJeiAccess fabricJei = FABRIC_JEI.get(mapping.getClass());
        if (fabricJei.setter() != null) {
            try {
                fabricJei.setter().invoke(mapping, key.code(), key.fabricModifiers() == null ? Set.of() : key.fabricModifiers());
                return;
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Cannot update JEI Fabric key modifiers", error);
            }
        }
        if (ACCESS.setter() == null) mapping.setKey(key.code());
        else try {
            ACCESS.setter().invoke(mapping, key.modifier(), key.code());
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot update native key modifier", error);
        }
    }

    private static Key read(KeyMapping mapping) throws ReflectiveOperationException {
        if (AmecsKeys.isJeiAmecs(mapping)) {
            return new Key(InputConstants.getKey(mapping.saveString()), null, Set.copyOf(AmecsKeys.readModifiers(mapping, false)));
        }
        FabricJeiAccess fabricJei = FABRIC_JEI.get(mapping.getClass());
        if (fabricJei.getter() != null) {
            JeiKeys.beginNativeRead();
            try {
                Object raw = fabricJei.getter().invoke(mapping);
                Set<?> mods = raw instanceof Set<?> set ? Set.copyOf(set) : Set.of();
                return new Key(InputConstants.getKey(mapping.saveString()), null, mods);
            } finally {
                JeiKeys.endNativeRead();
            }
        }
        if (ACCESS.getter() == null) {
            return new Key(InputConstants.getKey(mapping.saveString()), null, null);
        }
        JeiKeys.beginNativeRead();
        try {
            return new Key(InputConstants.getKey(mapping.saveString()),
                (Enum<?>) ACCESS.getter().invoke(mapping), null);
        } finally {
            JeiKeys.endNativeRead();
        }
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
                Set<Modifier> held;
                if (AmecsKeys.isJeiAmecs(mapping)) {
                    @SuppressWarnings("unchecked")
                    Set<Modifier> mods = current.fabricModifiers() == null ? Set.of() : (Set<Modifier>) current.fabricModifiers();
                    held = mods;
                } else if (current.fabricModifiers() != null) {
                    held = fromFabricModifiers(current.fabricModifiers());
                } else {
                    Modifier mod = current.modifier() == null ? null : JeiKeys.modifier(current.modifier());
                    held = mod == null ? Set.of() : Set.of(mod);
                }
                String value = current.code().equals(InputConstants.UNKNOWN) ? ""
                    : new Shortcut(current.code().getName(), held).toString();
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
                    Shortcut shortcut = override.isEmpty() ? null : normalize(mapping, Shortcut.parse(override));
                    FabricJeiAccess fabricJei = FABRIC_JEI.get(mapping.getClass());
                    if (AmecsKeys.isJeiAmecs(mapping)) {
                        if (override.isEmpty()) active = new Key(InputConstants.UNKNOWN, null, Set.of());
                        else if (shortcut != null) active = new Key(ClientErbium.physicalKey(shortcut.key()),
                            null, Set.copyOf(shortcut.modifiers()));
                    } else if (fabricJei.setter() != null) {
                        if (override.isEmpty()) active = new Key(InputConstants.UNKNOWN, null, Set.of());
                        else if (shortcut != null) active = new Key(ClientErbium.physicalKey(shortcut.key()),
                            null, toFabricModifiers(fabricJei.modifierEnum(), shortcut.modifiers()));
                    } else {
                        if (override.isEmpty()) active = new Key(InputConstants.UNKNOWN, modifier(null), null);
                        else if (shortcut != null) active = new Key(ClientErbium.physicalKey(shortcut.key()),
                            modifier(shortcut.modifiers().stream().findFirst().orElse(null)), null);
                    }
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
