// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.blay09.mods.kuma.AbstractManagedKeyMapping", remap = false)
abstract class KumaWheelMixin {
    @Inject(method = "handleWorldInput", at = @At("HEAD"), cancellable = true)
    private void erbium$skipNativeWheel(CallbackInfoReturnable<Boolean> callback) {
        var client = ClientErbium.existing();
        if (client != null && client.suppressKumaWheel(this)) callback.setReturnValue(false);
    }

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void erbium$wheelState(CallbackInfoReturnable<Boolean> callback) {
        var client = ClientErbium.existing();
        if (client == null) return;
        var pressed = client.kumaWheelPressed(this);
        if (pressed != null) callback.setReturnValue(pressed);
    }
}
