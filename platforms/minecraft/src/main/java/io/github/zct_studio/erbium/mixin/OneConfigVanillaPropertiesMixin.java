// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.polyfrost.oneconfig.internal.ui.keybind.VanillaKeyMappingProperties", remap = false)
abstract class OneConfigVanillaPropertiesMixin {
    @Inject(method = "write", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$protectManagedKeys(KeyMapping mapping, @Coerce Object bind, CallbackInfo callback) {
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.protectsFromOneConfig(mapping)) callback.cancel();
    }
}
