// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.ponder;

import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public final class PonderCompat {
    private PonderCompat() {}

    public static boolean isPonderKey(String name) {
        return name.equals("create.keyinfo.ponder")
            || name.startsWith("ponder.keyinfo.") || name.startsWith("key.ponder.");
    }

    public static boolean canTriggerInScreen(String name, Gesture gesture, Screen screen) {
        return isPonderKey(name) && gesture == Gesture.HOLD
            && screen instanceof AbstractContainerScreen<?>
            && !(screen.getFocused() instanceof EditBox box && box.canConsumeInput());
    }

    public static void press(KeyMapping mapping) {
        // Ponder polls the mapping state, so no synthetic key event is needed.
        mapping.setDown(true);
    }

    public static void release(KeyMapping mapping) {
        mapping.setDown(false);
    }
}
