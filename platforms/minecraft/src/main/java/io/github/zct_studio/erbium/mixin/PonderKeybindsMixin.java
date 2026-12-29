// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.compats.ponder.PonderCompat;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
//? if mc >= 26
@Mixin(targets = {
    "net.createmod.catnip.platform.FabricClientHooksHelper",
    "net.createmod.catnip.platform.ForgeClientHooksHelper",
    "net.createmod.catnip.platform.NeoForgeClientHooksHelper"
}, remap = false)
//? elif loader == forge
//?~ @Mixin(targets = "net.createmod.catnip.platform.ForgeClientHooksHelper", remap = false)
//? elif loader == neoforge
//?~ @Mixin(targets = "net.createmod.catnip.platform.NeoForgeClientHooksHelper", remap = false)
//? else
//?~ @Mixin(targets = "net.createmod.catnip.platform.FabricClientHooksHelper", remap = false)
//? end
abstract class PonderKeybindsMixin {
    // Both the tooltip handler and newer PonderKeybinds delegate to Catnip.
    @Inject(method = "isKeyPressed", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$isPonderDown(KeyMapping mapping, CallbackInfoReturnable<Boolean> callback) {
        if (mapping == null) return;
        if (!PonderCompat.isPonderKey(mapping.getName())) return;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isCustomVanilla(mapping)) {
            callback.setReturnValue(client.isVanillaShortcutHeld(mapping));
        }
    }
}
