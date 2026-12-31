// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "fi.dy.masa.malilib.event.InputEventHandler", remap = false)
abstract class MaLiLibInputMixin {
    @Inject(method = "updateUsedKeys", at = @At("RETURN"), require = 0)
    private void erbium$refreshWheelKeys(CallbackInfo callback) {
        var client = ClientErbium.existing();
        if (client != null) client.refreshMaLiLibWheel();
    }
}
