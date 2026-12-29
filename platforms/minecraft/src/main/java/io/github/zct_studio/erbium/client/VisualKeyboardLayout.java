// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Declarative layout split into four tabs with platform-aware key legends and bottom row:
 * <ul>
 *   <li>{@link Tab#LEFT}: Main ANSI block from {@code Esc} through {@code Right Ctrl} ({@code 15u × 6}).</li>
 *   <li>{@link Tab#RIGHT}: Function/nav cluster + numpad ({@code 7.5u × 6}).</li>
 *   <li>{@link Tab#MOUSE}: Mouse-shaped layout with primary, scroll, thumb, and extra buttons.</li>
 *   <li>{@link Tab#VIRTUAL}: F13–F24, {@code KP=}, and any other bound keys not covered above.</li>
 * </ul>
 */
final class VisualKeyboardLayout {
    enum Platform { WINDOWS, MACOS, LINUX }
    enum Tab { LEFT, RIGHT, MOUSE, VIRTUAL }
    enum Icon { NONE, WIN11, COMMAND, MENU }

    record KeySpec(String keyName, String label, float col, float row, float width, float height, Icon icon) {}

    static final Platform PLATFORM = detectPlatform();
    private static final String MENU_KEY = resolveMenuKey();

    static final float LEFT_COLS = 15f;
    static final float RIGHT_COLS = 7.5f;
    static final float PHYSICAL_ROWS = 6f;

    static final float MOUSE_COLS = 9.2f;
    static final float MOUSE_ROWS = 5.4f;
    static final float MOUSE_BODY_COL = 1.25f;
    static final float MOUSE_BODY_ROW = 0.0f;
    static final float MOUSE_BODY_WIDTH = 6.1f;
    static final float MOUSE_BODY_HEIGHT = 5.3f;

    static final List<KeySpec> MOUSE_KEYS = List.of(
        // Thumb buttons (left of mouse body)
        sk("key.mouse.5", "M5", 0.0f, 1.0f, 1.15f, 1.3f),
        sk("key.mouse.4", "M4", 0.0f, 2.5f, 1.15f, 1.3f),

        // Primary buttons + 1:1 middle button & scroll wheel inside mouse body
        sk("key.mouse.left", "M1", 1.45f, 0.2f, 2.1f, 2.75f),
        sk("key.mouse.scroll.up", "↑", 3.675f, 0.2f, 1.25f, 0.72f),
        sk("key.mouse.middle", "M3", 3.675f, 0.96f, 1.25f, 1.25f),
        sk("key.mouse.scroll.down", "↓", 3.675f, 2.25f, 1.25f, 0.72f),
        sk("key.mouse.right", "M2", 5.05f, 0.2f, 2.1f, 2.75f),

        // Horizontal tilt / wheel left-right
        sk("key.mouse.scroll.left", "←", 2.85f, 3.15f, 1.35f, 0.95f),
        sk("key.mouse.scroll.right", "→", 4.40f, 3.15f, 1.35f, 0.95f),

        // Extra buttons (right of mouse body)
        sk("key.mouse.6", "M6", 7.9f, 0.7f, 1.2f, 1.1f),
        sk("key.mouse.7", "M7", 7.9f, 2.0f, 1.2f, 1.1f),
        sk("key.mouse.8", "M8", 7.9f, 3.3f, 1.2f, 1.1f)
    );

    private record VirtualDef(String keyName, String label) {}

    private static final List<VirtualDef> VIRTUAL_DEFAULTS = List.of(
        new VirtualDef("key.keyboard.f13", "F13"),
        new VirtualDef("key.keyboard.f14", "F14"),
        new VirtualDef("key.keyboard.f15", "F15"),
        new VirtualDef("key.keyboard.f16", "F16"),
        new VirtualDef("key.keyboard.f17", "F17"),
        new VirtualDef("key.keyboard.f18", "F18"),
        new VirtualDef("key.keyboard.f19", "F19"),
        new VirtualDef("key.keyboard.f20", "F20"),
        new VirtualDef("key.keyboard.f21", "F21"),
        new VirtualDef("key.keyboard.f22", "F22"),
        new VirtualDef("key.keyboard.f23", "F23"),
        new VirtualDef("key.keyboard.f24", "F24"),
        new VirtualDef("key.keyboard.keypad.equal", "KP=")
    );

    private static final Map<Platform, List<KeySpec>> LEFT_BY_PLATFORM = buildLeftMap();
    private static final Map<Platform, List<KeySpec>> RIGHT_BY_PLATFORM = buildRightMap();
    private static final Map<Platform, Set<String>> COVERED_BY_PLATFORM = buildCoveredMap();
    private static final Set<String> VIRTUAL_DEFAULT_KEYS = collectVirtualDefaultKeys();
    private static volatile Platform overridePlatform;

    private VisualKeyboardLayout() {}

    static Platform activePlatform() {
        Platform override = overridePlatform;
        return override != null ? override : PLATFORM;
    }

    static Platform platformOverride() {
        return overridePlatform;
    }

    static void setPlatformOverride(Platform platform) {
        overridePlatform = platform;
    }

    static String platformName(Platform platform) {
        return switch (platform) {
            case WINDOWS -> "Windows";
            case MACOS -> "macOS";
            case LINUX -> "Linux";
        };
    }

    static List<KeySpec> leftKeys() {
        return LEFT_BY_PLATFORM.get(activePlatform());
    }

    static List<KeySpec> rightKeys() {
        return RIGHT_BY_PLATFORM.get(activePlatform());
    }

    private static Platform detectPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac") || os.contains("darwin")) return Platform.MACOS;
        if (os.contains("win")) return Platform.WINDOWS;
        return Platform.LINUX;
    }

    private static String resolveMenuKey() {
        try {
            InputConstants.Key app = InputConstants.getKey("key.keyboard.application");
            if (app != null && !app.equals(InputConstants.UNKNOWN)) return "key.keyboard.application";
        } catch (IllegalArgumentException ignored) {}
        return "key.keyboard.menu";
    }

    static List<KeySpec> leftKeys(Platform platform) {
        boolean mac = platform == Platform.MACOS;
        List<KeySpec> keys = new ArrayList<>(64);
        // Row 0: Function row (15u)
        keys.add(k("key.keyboard.escape", "Esc", 0f, 0f, 1f));
        keys.add(k("key.keyboard.f1", "F1", 2f, 0f, 1f));
        keys.add(k("key.keyboard.f2", "F2", 3f, 0f, 1f));
        keys.add(k("key.keyboard.f3", "F3", 4f, 0f, 1f));
        keys.add(k("key.keyboard.f4", "F4", 5f, 0f, 1f));
        keys.add(k("key.keyboard.f5", "F5", 6.5f, 0f, 1f));
        keys.add(k("key.keyboard.f6", "F6", 7.5f, 0f, 1f));
        keys.add(k("key.keyboard.f7", "F7", 8.5f, 0f, 1f));
        keys.add(k("key.keyboard.f8", "F8", 9.5f, 0f, 1f));
        keys.add(k("key.keyboard.f9", "F9", 11f, 0f, 1f));
        keys.add(k("key.keyboard.f10", "F10", 12f, 0f, 1f));
        keys.add(k("key.keyboard.f11", "F11", 13f, 0f, 1f));
        keys.add(k("key.keyboard.f12", "F12", 14f, 0f, 1f));

        // Row 1: Number row (15u)
        keys.add(k("key.keyboard.grave.accent", "`", 0f, 1f, 1f));
        keys.add(k("key.keyboard.1", "1", 1f, 1f, 1f));
        keys.add(k("key.keyboard.2", "2", 2f, 1f, 1f));
        keys.add(k("key.keyboard.3", "3", 3f, 1f, 1f));
        keys.add(k("key.keyboard.4", "4", 4f, 1f, 1f));
        keys.add(k("key.keyboard.5", "5", 5f, 1f, 1f));
        keys.add(k("key.keyboard.6", "6", 6f, 1f, 1f));
        keys.add(k("key.keyboard.7", "7", 7f, 1f, 1f));
        keys.add(k("key.keyboard.8", "8", 8f, 1f, 1f));
        keys.add(k("key.keyboard.9", "9", 9f, 1f, 1f));
        keys.add(k("key.keyboard.0", "0", 10f, 1f, 1f));
        keys.add(k("key.keyboard.minus", "-", 11f, 1f, 1f));
        keys.add(k("key.keyboard.equal", "=", 12f, 1f, 1f));
        keys.add(k("key.keyboard.backspace", mac ? "Del" : "Bksp", 13f, 1f, 2f));

        // Row 2: QWERTY row (15u)
        keys.add(k("key.keyboard.tab", "Tab", 0f, 2f, 1.5f));
        keys.add(k("key.keyboard.q", "Q", 1.5f, 2f, 1f));
        keys.add(k("key.keyboard.w", "W", 2.5f, 2f, 1f));
        keys.add(k("key.keyboard.e", "E", 3.5f, 2f, 1f));
        keys.add(k("key.keyboard.r", "R", 4.5f, 2f, 1f));
        keys.add(k("key.keyboard.t", "T", 5.5f, 2f, 1f));
        keys.add(k("key.keyboard.y", "Y", 6.5f, 2f, 1f));
        keys.add(k("key.keyboard.u", "U", 7.5f, 2f, 1f));
        keys.add(k("key.keyboard.i", "I", 8.5f, 2f, 1f));
        keys.add(k("key.keyboard.o", "O", 9.5f, 2f, 1f));
        keys.add(k("key.keyboard.p", "P", 10.5f, 2f, 1f));
        keys.add(k("key.keyboard.left.bracket", "[", 11.5f, 2f, 1f));
        keys.add(k("key.keyboard.right.bracket", "]", 12.5f, 2f, 1f));
        keys.add(k("key.keyboard.backslash", "\\", 13.5f, 2f, 1.5f));

        // Row 3: Home row (15u)
        keys.add(k("key.keyboard.caps.lock", "Caps", 0f, 3f, 1.75f));
        keys.add(k("key.keyboard.a", "A", 1.75f, 3f, 1f));
        keys.add(k("key.keyboard.s", "S", 2.75f, 3f, 1f));
        keys.add(k("key.keyboard.d", "D", 3.75f, 3f, 1f));
        keys.add(k("key.keyboard.f", "F", 4.75f, 3f, 1f));
        keys.add(k("key.keyboard.g", "G", 5.75f, 3f, 1f));
        keys.add(k("key.keyboard.h", "H", 6.75f, 3f, 1f));
        keys.add(k("key.keyboard.j", "J", 7.75f, 3f, 1f));
        keys.add(k("key.keyboard.k", "K", 8.75f, 3f, 1f));
        keys.add(k("key.keyboard.l", "L", 9.75f, 3f, 1f));
        keys.add(k("key.keyboard.semicolon", ";", 10.75f, 3f, 1f));
        keys.add(k("key.keyboard.apostrophe", "'", 11.75f, 3f, 1f));
        keys.add(k("key.keyboard.enter", mac ? "Return" : "Enter", 12.75f, 3f, 2.25f));

        // Row 4: Shift row (15u)
        keys.add(k("key.keyboard.left.shift", "Shift", 0f, 4f, 2.25f));
        keys.add(k("key.keyboard.z", "Z", 2.25f, 4f, 1f));
        keys.add(k("key.keyboard.x", "X", 3.25f, 4f, 1f));
        keys.add(k("key.keyboard.c", "C", 4.25f, 4f, 1f));
        keys.add(k("key.keyboard.v", "V", 5.25f, 4f, 1f));
        keys.add(k("key.keyboard.b", "B", 6.25f, 4f, 1f));
        keys.add(k("key.keyboard.n", "N", 7.25f, 4f, 1f));
        keys.add(k("key.keyboard.m", "M", 8.25f, 4f, 1f));
        keys.add(k("key.keyboard.comma", ",", 9.25f, 4f, 1f));
        keys.add(k("key.keyboard.period", ".", 10.25f, 4f, 1f));
        keys.add(k("key.keyboard.slash", "/", 11.25f, 4f, 1f));
        keys.add(k("key.keyboard.right.shift", "Shift", 12.25f, 4f, 2.75f));

        // Row 5: Bottom row (15u)
        if (mac) {
            keys.add(k("key.keyboard.left.control", "Ctrl", 0f, 5f, 1.5f));
            keys.add(k("key.keyboard.left.alt", "Opt", 1.5f, 5f, 1.25f));
            keys.add(ik("key.keyboard.left.win", "Cmd", 2.75f, 5f, 1.5f, Icon.COMMAND));
            keys.add(k("key.keyboard.space", "Space", 4.25f, 5f, 6.5f));
            keys.add(ik("key.keyboard.right.win", "Cmd", 10.75f, 5f, 1.5f, Icon.COMMAND));
            keys.add(k("key.keyboard.right.alt", "Opt", 12.25f, 5f, 1.25f));
            keys.add(k("key.keyboard.right.control", "Ctrl", 13.5f, 5f, 1.5f));
        } else {
            boolean win = platform == Platform.WINDOWS;
            String superLabel = win ? "Win" : "Sup";
            Icon superIcon = win ? Icon.WIN11 : Icon.NONE;
            keys.add(k("key.keyboard.left.control", "Ctrl", 0f, 5f, 1.25f));
            keys.add(ik("key.keyboard.left.win", superLabel, 1.25f, 5f, 1.25f, superIcon));
            keys.add(k("key.keyboard.left.alt", "Alt", 2.5f, 5f, 1.25f));
            keys.add(k("key.keyboard.space", "Space", 3.75f, 5f, 6.25f));
            keys.add(k("key.keyboard.right.alt", "Alt", 10f, 5f, 1.25f));
            keys.add(ik("key.keyboard.right.win", superLabel, 11.25f, 5f, 1.25f, superIcon));
            keys.add(ik(MENU_KEY, "Menu", 12.5f, 5f, 1.25f, Icon.MENU));
            keys.add(k("key.keyboard.right.control", "Ctrl", 13.75f, 5f, 1.25f));
        }
        return List.copyOf(keys);
    }

    static List<KeySpec> rightKeys(Platform platform) {
        boolean mac = platform == Platform.MACOS;
        return List.of(
            // Row 0: System keys
            k("key.keyboard.print.screen", "Prt", 0f, 0f, 1f),
            k("key.keyboard.scroll.lock", "Scr", 1f, 0f, 1f),
            k("key.keyboard.pause", "Pau", 2f, 0f, 1f),

            // Row 1: Nav top + Numpad top
            k("key.keyboard.insert", "Ins", 0f, 1f, 1f),
            k("key.keyboard.home", "Hm", 1f, 1f, 1f),
            k("key.keyboard.page.up", "PgU", 2f, 1f, 1f),
            k("key.keyboard.num.lock", mac ? "Clear" : "Num", 3.5f, 1f, 1f),
            k("key.keyboard.keypad.divide", "/", 4.5f, 1f, 1f),
            k("key.keyboard.keypad.multiply", "*", 5.5f, 1f, 1f),
            k("key.keyboard.keypad.subtract", "-", 6.5f, 1f, 1f),

            // Row 2: Nav bottom + Numpad 7-9 + Add (2 rows tall)
            k("key.keyboard.delete", mac ? "Fwd" : "Del", 0f, 2f, 1f),
            k("key.keyboard.end", "End", 1f, 2f, 1f),
            k("key.keyboard.page.down", "PgD", 2f, 2f, 1f),
            k("key.keyboard.keypad.7", "7", 3.5f, 2f, 1f),
            k("key.keyboard.keypad.8", "8", 4.5f, 2f, 1f),
            k("key.keyboard.keypad.9", "9", 5.5f, 2f, 1f),
            sk("key.keyboard.keypad.add", "+", 6.5f, 2f, 1f, 2f),

            // Row 3: Numpad 4-6
            k("key.keyboard.keypad.4", "4", 3.5f, 3f, 1f),
            k("key.keyboard.keypad.5", "5", 4.5f, 3f, 1f),
            k("key.keyboard.keypad.6", "6", 5.5f, 3f, 1f),

            // Row 4: Up arrow + Numpad 1-3 + Enter (2 rows tall)
            k("key.keyboard.up", "↑", 1f, 4f, 1f),
            k("key.keyboard.keypad.1", "1", 3.5f, 4f, 1f),
            k("key.keyboard.keypad.2", "2", 4.5f, 4f, 1f),
            k("key.keyboard.keypad.3", "3", 5.5f, 4f, 1f),
            sk("key.keyboard.keypad.enter", "Ent", 6.5f, 4f, 1f, 2f),

            // Row 5: Arrow row + Numpad 0 (2u) + Decimal
            k("key.keyboard.left", "←", 0f, 5f, 1f),
            k("key.keyboard.down", "↓", 1f, 5f, 1f),
            k("key.keyboard.right", "→", 2f, 5f, 1f),
            k("key.keyboard.keypad.0", "0", 3.5f, 5f, 2f),
            k("key.keyboard.keypad.decimal", ".", 5.5f, 5f, 1f)
        );
    }

    static boolean isCoveredKey(String keyName) {
        return COVERED_BY_PLATFORM.get(activePlatform()).contains(keyName);
    }

    static List<KeySpec> buildVirtualKeys(Collection<String> extraBoundKeys, int cols) {
        int safeCols = Math.max(1, cols);
        Set<String> covered = COVERED_BY_PLATFORM.get(activePlatform());
        List<VirtualDef> defs = new ArrayList<>(VIRTUAL_DEFAULTS);
        Set<String> extras = new TreeSet<>();
        if (extraBoundKeys != null) {
            for (String key : extraBoundKeys) {
                if (key == null || key.isBlank() || covered.contains(key) || VIRTUAL_DEFAULT_KEYS.contains(key)) {
                    continue;
                }
                extras.add(key);
            }
        }
        for (String extra : extras) {
            defs.add(new VirtualDef(extra, shortLabel(extra)));
        }
        List<KeySpec> result = new ArrayList<>(defs.size());
        for (int i = 0; i < defs.size(); i++) {
            VirtualDef def = defs.get(i);
            result.add(k(def.keyName(), def.label(), i % safeCols, i / safeCols, 1f));
        }
        return List.copyOf(result);
    }

    private static String shortLabel(String keyName) {
        String s = keyName;
        if (s.startsWith("key.keyboard.")) s = s.substring("key.keyboard.".length());
        else if (s.startsWith("key.mouse.")) s = "M:" + s.substring("key.mouse.".length());
        return s;
    }

    private static Map<Platform, List<KeySpec>> buildLeftMap() {
        Map<Platform, List<KeySpec>> map = new EnumMap<>(Platform.class);
        for (Platform platform : Platform.values()) map.put(platform, leftKeys(platform));
        return map;
    }

    private static Map<Platform, List<KeySpec>> buildRightMap() {
        Map<Platform, List<KeySpec>> map = new EnumMap<>(Platform.class);
        for (Platform platform : Platform.values()) map.put(platform, rightKeys(platform));
        return map;
    }

    private static Map<Platform, Set<String>> buildCoveredMap() {
        Map<Platform, Set<String>> map = new EnumMap<>(Platform.class);
        for (Platform platform : Platform.values()) {
            Set<String> set = new LinkedHashSet<>();
            for (KeySpec spec : LEFT_BY_PLATFORM.get(platform)) set.add(spec.keyName());
            for (KeySpec spec : RIGHT_BY_PLATFORM.get(platform)) set.add(spec.keyName());
            for (KeySpec spec : MOUSE_KEYS) set.add(spec.keyName());
            map.put(platform, Set.copyOf(set));
        }
        return map;
    }

    private static Set<String> collectVirtualDefaultKeys() {
        Set<String> set = new LinkedHashSet<>();
        for (VirtualDef def : VIRTUAL_DEFAULTS) set.add(def.keyName());
        return Set.copyOf(set);
    }

    private static KeySpec k(String keyName, String label, float col, float row, float width) {
        return new KeySpec(keyName, label, col, row, width, 1f, Icon.NONE);
    }

    private static KeySpec sk(String keyName, String label, float col, float row, float width, float height) {
        return new KeySpec(keyName, label, col, row, width, height, Icon.NONE);
    }

    private static KeySpec ik(String keyName, String label, float col, float row, float width, Icon icon) {
        return new KeySpec(keyName, label, col, row, width, 1f, icon);
    }
}
