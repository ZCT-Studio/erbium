// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.Minecraft;
//? if mc >= 26
import net.minecraft.client.gui.Gui;
//? end
import net.minecraft.client.gui.screens.Screen;
//? if mc >= 1.21
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//? else
//?~ import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if mc >= 26
@Mixin({Minecraft.class, Gui.class})
//? else
//?~ @Mixin(Minecraft.class)
//? end
abstract class ScreenSwitchMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$screen(Screen screen, CallbackInfo callback) {
        ClientErbium client = ClientErbium.existing();
        if (screen instanceof KeyBindsScreen) client = ClientErbium.get();
        if (client == null) return;
        Screen replacement = client.replaceVanilla(screen);
        if (replacement != screen) {
            client.screen(replacement);
            callback.cancel();
        }
    }
}
