// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ExplicitKeyContext;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Balm registers ordinary KeyMappings under the calling mod's name and category.
@Pseudo
@Mixin(targets = {
    "net.blay09.mods.balm.common.client.keymappings.CommonBalmKeyMappings",
    "net.blay09.mods.balm.fabric.client.keymappings.FabricBalmKeyMappings",
    "net.blay09.mods.balm.forge.client.keymappings.ForgeBalmKeyMappings",
    "net.blay09.mods.balm.neoforge.client.keymappings.NeoForgeBalmKeyMappings",
    "net.blay09.mods.balm.fabric.client.internal.FabricBalmKeyMappingRegistrar",
    "net.blay09.mods.balm.forge.client.internal.ForgeBalmKeyMappingRegistrar",
    "net.blay09.mods.balm.neoforge.client.internal.NeoForgeBalmKeyMappingRegistrar"
}, remap = false)
abstract class BalmKeyMappingMixin {
    @Inject(method = {"registerKeyMapping", "register"}, at = @At("RETURN"), require = 0)
    private void erbium$trackRegistration(CallbackInfoReturnable<KeyMapping> callback) {
        if (callback.getReturnValue() instanceof ExplicitKeyContext tracked) {
            tracked.erbium$markBalmRegistration();
        }
    }
}
