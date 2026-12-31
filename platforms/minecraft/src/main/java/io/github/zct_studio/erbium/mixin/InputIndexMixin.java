// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
abstract class InputIndexMixin {
    @Inject(method = "setKey", at = @At("RETURN"))
    private void erbium$keyChanged(InputConstants.Key key, CallbackInfo ci) {
        erbium$invalidateIndex();
    }

    @Inject(method = "resetMapping", at = @At("RETURN"))
    private static void erbium$mappingReset(CallbackInfo ci) {
        erbium$invalidateIndex();
    }

    private static void erbium$invalidateIndex() {
        var client = ClientErbium.existing();
        if (client != null) client.invalidateInputIndex();
    }
}
