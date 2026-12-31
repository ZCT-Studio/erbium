// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.compats.malilib.MaLiLibWheel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "fi.dy.masa.malilib.hotkeys.KeybindMulti", remap = false)
abstract class MaLiLibWheelMixin implements MaLiLibWheel.Key {
    @Shadow private boolean pressed;
    @Shadow private boolean pressedLast;

    @Shadow private boolean triggerKeyAction(boolean wasPressed) { throw new AssertionError(); }

    @Inject(method = "updateIsPressed", at = @At("HEAD"), cancellable = true)
    private void erbium$skipPhysicalWheelInput(CallbackInfoReturnable<Boolean> callback) {
        var client = ClientErbium.existing();
        if (client != null && client.handlesMaLiLibWheel(this)) callback.setReturnValue(false);
    }

    @Override public void erbium$setPressed(boolean down) {
        if (pressed == down) return;
        pressedLast = pressed;
        pressed = down;
        triggerKeyAction(pressedLast);
    }
}
