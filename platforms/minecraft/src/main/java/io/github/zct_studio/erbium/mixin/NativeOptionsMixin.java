// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class NativeOptionsMixin {
    @Inject(method = "save()V", at = @At("HEAD"))
    private void erbium$beforeSave(CallbackInfo ci) {
        var client = ClientErbium.existing();
        if (client != null) client.nativeOptionsSave(true);
    }

    @Inject(method = "save()V", at = @At("RETURN"))
    private void erbium$afterSave(CallbackInfo ci) {
        var client = ClientErbium.existing();
        if (client != null) client.nativeOptionsSave(false);
    }
}
