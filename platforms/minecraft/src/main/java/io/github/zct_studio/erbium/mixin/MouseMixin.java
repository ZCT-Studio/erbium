// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
//? if mc >= 1.21.9
import net.minecraft.client.input.MouseButtonInfo;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void erbium$scroll(long window, double horizontal, double vertical, CallbackInfo callback) {
        //? if mc >= 1.21.9
        if (window != Minecraft.getInstance().getWindow().handle()) return;
        //? else
//?~         if (window != Minecraft.getInstance().getWindow().getWindow()) return;
        //? end
        if (ClientErbium.get().scrollInput(horizontal, vertical)) callback.cancel();
    }

    //? if mc >= 1.21.9
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void erbium$handle(long window, MouseButtonInfo event, int action, CallbackInfo callback) {
        if (window != Minecraft.getInstance().getWindow().handle()) return;
        String key = InputConstants.Type.MOUSE.getOrCreate(event.button()).getName();
        if (ClientErbium.get().input(key, action, event)) callback.cancel();
    }
    //? else
//?~     @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$handle(long window, int button, int action, int modifiers, CallbackInfo callback) {
//?~         if (window != Minecraft.getInstance().getWindow().getWindow()) return;
//?~         String key = InputConstants.Type.MOUSE.getOrCreate(button).getName();
//?~         if (ClientErbium.get().input(key, action, modifiers)) callback.cancel();
//?~     }
    //? end
}
