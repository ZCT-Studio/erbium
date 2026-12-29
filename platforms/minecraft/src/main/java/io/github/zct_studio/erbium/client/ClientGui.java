// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
//? if mc >= 1.21.2
import net.minecraft.client.gui.components.toasts.ToastManager;
//? else
//?~ import net.minecraft.client.gui.components.toasts.ToastComponent;
//? end

//? if mc >= 26
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import net.minecraft.client.gui.Gui;
//? end

final class ClientGui {
    private ClientGui() {}

    //? if mc >= 26
    private static final boolean HUD_OWNS_SCREEN = hasHudScreen();
    private static final MethodHandle GET_SCREEN = resolve("screen", null, true);
    private static final MethodHandle SET_SCREEN = resolve("setScreen", "setScreen", false, Screen.class);
    private static final MethodHandle GET_TOASTS = resolve("toastManager", "getToastManager", false);

    private static boolean hasHudScreen() {
        try {
            Gui.class.getMethod("screen");
            return true;
        } catch (NoSuchMethodException absent) {
            return false;
        }
    }

    private static MethodHandle resolve(String hudName, String legacyName, boolean legacyField, Class<?>... parameters) {
        var lookup = MethodHandles.lookup();
        try {
            if (HUD_OWNS_SCREEN) return lookup.unreflect(Gui.class.getMethod(hudName, parameters));
            if (legacyField) return lookup.unreflectGetter(Minecraft.class.getField(hudName));
            return lookup.unreflect(Minecraft.class.getMethod(legacyName, parameters));
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot resolve Minecraft client GUI member " + hudName, failure);
        }
    }

    private static Object receiver(Minecraft minecraft) {
        return HUD_OWNS_SCREEN ? minecraft.gui : minecraft;
    }

    static Screen screen(Minecraft minecraft) {
        try {
            return (Screen) GET_SCREEN.invoke(receiver(minecraft));
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("Cannot read the current Minecraft screen", failure);
        }
    }

    static void setScreen(Minecraft minecraft, Screen screen) {
        try {
            SET_SCREEN.invoke(receiver(minecraft), screen);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("Cannot open the Minecraft screen", failure);
        }
    }

    static ToastManager toasts(Minecraft minecraft) {
        try {
            return (ToastManager) GET_TOASTS.invoke(receiver(minecraft));
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("Cannot read the Minecraft toast manager", failure);
        }
    }
    //? else
//?~     static Screen screen(Minecraft minecraft) { return minecraft.screen; }
//?~     static void setScreen(Minecraft minecraft, Screen screen) { minecraft.setScreen(screen); }
    //? if mc >= 1.21.2
//?~     static ToastManager toasts(Minecraft minecraft) { return minecraft.getToastManager(); }
    //? else
//?~     static ToastComponent toasts(Minecraft minecraft) { return minecraft.getToasts(); }
    //? end
    //? end
}
