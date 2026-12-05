// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.createmod.ponder.enums.PonderKeybinds", remap = false)
abstract class PonderKeybindsMixin {
    @Shadow private KeyMapping mapping;

    @Inject(method = "isDown()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$isPonderDown(CallbackInfoReturnable<Boolean> callback) {
        if (mapping == null) return;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isCustomVanilla(mapping)) {
            callback.setReturnValue(client.isVanillaShortcutHeld(mapping));
        }
    }
}
