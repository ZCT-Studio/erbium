// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats.modernui;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.client.SyntheticInputBridge;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class ModernUiCompat {
    public static final String OPEN_CENTER_KEY = "key.modernui.openCenter";
    private static final System.Logger LOGGER = System.getLogger("Erbium");

    private static volatile boolean resolved;
    private static volatile boolean present;
    private static MethodHandle openScreenHandle;
    private static MethodHandle centerConstructor;
    private static Class<?> muiScreenClass;

    private ModernUiCompat() {}

    public static boolean isOpenCenter(KeyMapping mapping) {
        return mapping != null && OPEN_CENTER_KEY.equals(mapping.getName());
    }

    public static boolean available() {
        if (resolved) return present;
        synchronized (ModernUiCompat.class) {
            if (resolved) return present;
            try {
                ClassLoader loader = ModernUiCompat.class.getClassLoader();
                Class<?> apiClass = Class.forName("icyllis.modernui.mc.MuiModApi", false, loader);
                Class<?> fragmentClass = Class.forName("icyllis.modernui.fragment.Fragment", false, loader);
                Class<?> centerClass = Class.forName("icyllis.modernui.mc.ui.CenterFragment2", false, loader);
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                openScreenHandle = lookup.findStatic(apiClass, "openScreen",
                    MethodType.methodType(void.class, fragmentClass));
                centerConstructor = lookup.findConstructor(centerClass,
                    MethodType.methodType(void.class));
                try {
                    muiScreenClass = Class.forName("icyllis.modernui.mc.MuiScreen", false, loader);
                } catch (ClassNotFoundException ignored) {
                    muiScreenClass = null;
                }
                present = true;
            } catch (ClassNotFoundException ignored) {
                present = false;
            } catch (ReflectiveOperationException | LinkageError failure) {
                LOGGER.log(System.Logger.Level.DEBUG, "Modern UI compatibility unavailable", failure);
                openScreenHandle = null;
                centerConstructor = null;
                muiScreenClass = null;
                present = false;
            }
            resolved = true;
            return present;
        }
    }

    public static boolean canOpen(Screen screen) {
        if (screen == null) return true;
        if (screen instanceof ChatScreen) return false;
        Class<?> mui = muiScreenClass;
        if (mui != null && mui.isInstance(screen)) return false;
        if (screen.getFocused() instanceof EditBox box && box.canConsumeInput()) return false;
        return screen.shouldCloseOnEsc() || screen instanceof TitleScreen;
    }

    public static boolean openCenter(Minecraft minecraft) {
        if (!available()) return false;
        try {
            Object fragment = centerConstructor.invoke();
            openScreenHandle.invoke(fragment);
            return true;
        } catch (Throwable failure) {
            LOGGER.log(System.Logger.Level.DEBUG, "Failed to open Modern UI center screen", failure);
            return false;
        }
    }

    public static Shortcut effectiveNativeShortcut(KeyMapping mapping, Shortcut nativeShortcut) {
        if (!isOpenCenter(mapping) || nativeShortcut == null || !nativeShortcut.modifiers().isEmpty()) {
            return nativeShortcut;
        }
        if (!SyntheticInputBridge.isFmlBus()) {
            return new Shortcut(nativeShortcut.keys(),
                Set.of(isMacOs() ? Shortcut.Modifier.SUPER : Shortcut.Modifier.CTRL));
        }
        return nativeShortcut;
    }

    private static boolean isMacOs() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }
}
