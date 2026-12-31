// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
//? if mc >= 1.21.9
import net.minecraft.client.input.MouseButtonInfo;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseMixin {
    @Shadow private double xpos;
    @Shadow private double ypos;

    //? if mc >= 26
    @Inject(method = "onMove(JDDDD)V", require = 0, at = @At("HEAD"), cancellable = true)
    private void erbium$wheelMove(long window, double x, double y, double dx, double dy, CallbackInfo callback) {
        if (window != Minecraft.getInstance().getWindow().handle()) return;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isWheelOpen()) {
            xpos = x;
            ypos = y;
            client.wheelMouseMove(dx, dy);
            callback.cancel();
        }
    }
    //? end
    //? if mc < 26.4
//?~     @Inject(method = "onMove(JDD)V", require = 0, at = @At("HEAD"), cancellable = true)
//?~     private void erbium$wheelMove(long window, double x, double y, CallbackInfo callback) {
//?~         //? if mc >= 1.21.9
//?~         if (window != Minecraft.getInstance().getWindow().handle()) return;
//?~         //? else
//?~ //?~         if (window != Minecraft.getInstance().getWindow().getWindow()) return;
//?~         //? end
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null && client.isWheelOpen()) {
//?~             double dx = x - xpos;
//?~             double dy = y - ypos;
//?~             xpos = x;
//?~             ypos = y;
//?~             client.wheelMouseMove(dx, dy);
//?~             callback.cancel();
//?~         }
//?~     }
    //? end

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
        ClientErbium client = ClientErbium.get();
        if (client.wheelMouseButton(key, action) || client.mouseInput(key, action, ClientErbium.modifiers(event), xpos, ypos)) callback.cancel();
    }
    //? else
//?~     @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$handle(long window, int button, int action, int modifiers, CallbackInfo callback) {
//?~         if (window != Minecraft.getInstance().getWindow().getWindow()) return;
//?~         String key = InputConstants.Type.MOUSE.getOrCreate(button).getName();
//?~         ClientErbium client = ClientErbium.get();
//?~         if (client.wheelMouseButton(key, action) || client.mouseInput(key, action, ClientErbium.modifiers(modifiers), xpos, ypos)) callback.cancel();
//?~     }
    //? end
}
