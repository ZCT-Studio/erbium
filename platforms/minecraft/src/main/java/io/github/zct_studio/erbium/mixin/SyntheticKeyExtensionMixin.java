// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.client.SyntheticInputBridge;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
    "net.neoforged.neoforge.client.extensions.IKeyMappingExtension",
    "net.minecraftforge.client.extensions.IForgeKeyMapping"
}, remap = false)
interface SyntheticKeyExtensionMixin {
    @Inject(
        method = "isActiveAndMatches(Lcom/mojang/blaze3d/platform/InputConstants$Key;)Z",
        at = @At("HEAD"),
        cancellable = true,
        require = 0,
        remap = false
    )
    private void erbium$isolateSynthetic(InputConstants.Key keyCode, CallbackInfoReturnable<Boolean> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null || !(this instanceof KeyMapping self)) return;
        KeyMapping synthetic = client.dispatchingSynthetic();
        if (synthetic != null) {
            if (self != synthetic) {
                callback.setReturnValue(false);
            } else {
                callback.setReturnValue(SyntheticInputBridge.isConflictContextActive(self));
            }
        }
    }
}
