// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.api;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class Shortcut {
    public static final String ESCAPE = "key.keyboard.escape";
    public static final int MAX_KEYS = Integer.MAX_VALUE;
    private static final Pattern KEY = Pattern.compile("key\\.(keyboard|mouse)\\.[a-z0-9._-]+|scancode\\.[0-9]+");

    public enum Modifier { CTRL, ALT, SHIFT, SUPER }

    private final List<String> keys;
    private final Set<Modifier> modifiers;

    public Shortcut(String key, Set<Modifier> modifiers) { this(List.of(key), modifiers); }

    public Shortcut(List<String> keys, Set<Modifier> modifiers) {
        this.keys = keys.stream().map(Shortcut::parseKey).toList();
        this.modifiers = Set.copyOf(modifiers);
        if (this.keys.isEmpty() || Set.copyOf(this.keys).size() != this.keys.size())
            throw new IllegalArgumentException("A shortcut needs at least one distinct input");
        if (size() == 1 && this.keys.contains(ESCAPE)) throw new IllegalArgumentException("Esc requires another key");
    }

    public String key() { return keys.get(keys.size() - 1); }
    public List<String> keys() { return keys; }
    public Set<Modifier> modifiers() { return modifiers; }
    public int size() { return keys.size() + modifiers.size(); }

    public boolean matches(String input, Set<Modifier> held) { return matches(input, Set.of(input), held); }

    public boolean matches(String input, Set<String> heldKeys, Set<Modifier> held) {
        return contains(input) && isHeld(heldKeys, held);
    }

    public boolean isHeld(Set<String> heldKeys, Set<Modifier> held) {
        return heldKeys.containsAll(keys) && held.containsAll(modifiers);
    }

    private boolean contains(String input) {
        if (keys.contains(input)) return true;
        String side = input.replace("key.keyboard.left.", "").replace("key.keyboard.right.", "");
        return switch (side) {
            case "control" -> modifiers.contains(Modifier.CTRL);
            case "alt" -> modifiers.contains(Modifier.ALT);
            case "shift" -> modifiers.contains(Modifier.SHIFT);
            case "win", "super" -> modifiers.contains(Modifier.SUPER);
            default -> false;
        };
    }

    public static String parseKey(String text) {
        String input = Objects.requireNonNull(text).strip().toLowerCase(Locale.ROOT);
        if (input.matches("[a-z0-9]|f([1-9]|1[0-9]|2[0-5])")) input = "key.keyboard." + input;
        if (input.equals("esc") || input.equals("escape")) input = ESCAPE;
        input = switch (input) {
            case "lctrl" -> "key.keyboard.left.control";
            case "rctrl" -> "key.keyboard.right.control";
            case "lalt" -> "key.keyboard.left.alt";
            case "ralt" -> "key.keyboard.right.alt";
            case "lshift" -> "key.keyboard.left.shift";
            case "rshift" -> "key.keyboard.right.shift";
            case "lsuper" -> "key.keyboard.left.win";
            case "rsuper" -> "key.keyboard.right.win";
            case "kpadd", "kpplus" -> "key.keyboard.keypad.add";
            case "kpsubtract", "kpminus" -> "key.keyboard.keypad.subtract";
            case "kpmultiply" -> "key.keyboard.keypad.multiply";
            case "kpdivide" -> "key.keyboard.keypad.divide";
            case "kpdecimal", "kpdot" -> "key.keyboard.keypad.decimal";
            case "kpenter" -> "key.keyboard.keypad.enter";
            case "kpequal", "kpequals" -> "key.keyboard.keypad.equal";
            case "numlock", "kpnumlock" -> "key.keyboard.num.lock";
            default -> input.matches("kp[0-9]") ? "key.keyboard.keypad." + input.charAt(2) : input;
        };
        if (!KEY.matcher(input).matches() || input.equals("key.keyboard.unknown"))
            throw new IllegalArgumentException("Invalid key: " + text);
        return input;
    }

    public static Shortcut parse(String text) {
        List<String> keys = new ArrayList<>();
        Set<Modifier> modifiers = EnumSet.noneOf(Modifier.class);
        for (String part : text.split("\\+", -1)) {
            String normalized = part.strip().toUpperCase(Locale.ROOT);
            switch (normalized) {
                case "CTRL", "ALT", "SHIFT", "SUPER" -> {
                    if (!modifiers.add(Modifier.valueOf(normalized))) throw new IllegalArgumentException("Duplicate modifier: " + part);
                }
                default -> keys.add(part);
            }
        }
        return new Shortcut(keys, modifiers);
    }

    @Override public boolean equals(Object other) {
        return other instanceof Shortcut shortcut && Set.copyOf(keys).equals(Set.copyOf(shortcut.keys))
            && modifiers.equals(shortcut.modifiers);
    }

    @Override public int hashCode() { return Objects.hash(Set.copyOf(keys), modifiers); }

    @Override public String toString() {
        Set<String> parts = new LinkedHashSet<>();
        for (Modifier modifier : Modifier.values()) if (modifiers.contains(modifier)) parts.add(modifier.name());
        parts.addAll(keys);
        return String.join("+", parts);
    }
}
