// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.compats.create.CreateCompat;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
//? if mc >= 1.21.9
import net.minecraft.client.input.KeyEvent;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardMixin {
    //? if mc >= 1.21.9
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void erbium$handle(long window, int action, KeyEvent event, CallbackInfo callback) {
        if (window != Minecraft.getInstance().getWindow().handle()) return;
        String key = ClientErbium.normalizeKey(InputConstants.getKey(event).getName());
        CreateCompat.recordKeyEvent(event.key(), key, action);
        if (ClientErbium.get().input(key, action, event)) callback.cancel();
    }
    //? else
//?~     @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$handle(long window, int keyCode, int scanCode, int action, int modifiers, CallbackInfo callback) {
//?~         if (window != Minecraft.getInstance().getWindow().getWindow()) return;
//?~         String key = ClientErbium.normalizeKey(InputConstants.getKey(keyCode, scanCode).getName());
//?~         CreateCompat.recordKeyEvent(keyCode, key, action);
//?~         if (ClientErbium.get().input(key, action, modifiers)) callback.cancel();
//?~     }
    //? end
}
