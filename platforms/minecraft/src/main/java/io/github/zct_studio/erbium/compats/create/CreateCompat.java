// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.create;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.compats.ponder.PonderCompat;
import net.minecraft.client.KeyMapping;

public final class CreateCompat {
    private CreateCompat() {}

    public static boolean pollsPhysicalInput(String name) {
        return name.startsWith("create.keyinfo.") || name.startsWith("key.create.") || PonderCompat.isPonderKey(name);
    }

    private static int lastKeyCode = -1;
    private static String lastKeyName;
    private static int lastKeyAction = -1;

    public static void recordKeyEvent(int keyCode, String keyName, int action) {
        lastKeyCode = keyCode;
        lastKeyName = keyName;
        lastKeyAction = action;
    }

    public static int legacyBoundCode(ClientErbium client, KeyMapping mapping) {
        Shortcut current = client.effectiveVanillaShortcut(mapping);
        if (current == null) return -1;
        if (current.size() == 1 && current.modifiers().isEmpty()) {
            if (ClientErbium.WHEEL_KEYS.contains(current.key())) return -1;
            try {
                return InputConstants.getKey(current.key()).getValue();
            } catch (IllegalArgumentException ignored) {
                return -1;
            }
        }
        if (lastKeyName != null && lastKeyCode >= 0) {
            if (lastKeyAction == InputConstants.RELEASE) {
                if (current.keys().contains(lastKeyName) || isModifierInShortcut(current, lastKeyName)) {
                    return lastKeyCode;
                }
            } else if (lastKeyAction == InputConstants.PRESS) {
                //? if mc >= 1.21.9
                if (client.matchesVanilla(mapping, lastKeyName, null)) return lastKeyCode;
                //? else
//?~                 if (client.matchesVanilla(mapping, lastKeyName, -1)) return lastKeyCode;
                //? end
            }
        }
        return -1;
    }

    private static boolean isModifierInShortcut(Shortcut shortcut, String keyName) {
        return switch (keyName) {
            case "key.keyboard.left.control", "key.keyboard.right.control" -> shortcut.modifiers().contains(Modifier.CTRL);
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> shortcut.modifiers().contains(Modifier.SHIFT);
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> shortcut.modifiers().contains(Modifier.ALT);
            case "key.keyboard.left.win", "key.keyboard.right.win" -> shortcut.modifiers().contains(Modifier.SUPER);
            default -> false;
        };
    }
}
