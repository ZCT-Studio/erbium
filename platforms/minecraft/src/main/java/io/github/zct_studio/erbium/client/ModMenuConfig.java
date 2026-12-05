// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import java.lang.reflect.Method;
import net.minecraft.client.gui.screens.Screen;

final class ModMenuConfig {
    private record Bridge(Method hasScreen, Method getScreen) {}

    private static final Bridge BRIDGE = detect();

    private ModMenuConfig() {}

    private static Bridge detect() {
        try {
            Class<?> menu = Class.forName("com.terraformersmc.modmenu.ModMenu", false,
                ModMenuConfig.class.getClassLoader());
            return new Bridge(menu.getMethod("hasConfigScreen", String.class),
                menu.getMethod("getConfigScreen", String.class, Screen.class));
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    static boolean hasScreen(String modId) {
        if (BRIDGE == null) return false;
        try {
            return Boolean.TRUE.equals(BRIDGE.hasScreen().invoke(null, modId));
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return false;
        }
    }

    static Screen open(String modId, Screen parent) {
        if (!hasScreen(modId)) return null;
        try {
            return (Screen) BRIDGE.getScreen().invoke(null, modId, parent);
        } catch (ReflectiveOperationException | LinkageError failure) {
            System.getLogger("Erbium").log(System.Logger.Level.WARNING,
                "Could not open Mod Menu configuration for " + modId, failure);
            return null;
        }
    }
}
