// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.compats.jei.JeiKeys;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
    "mezz.jei.fabric.input.FabricKeyMapping",
    "mezz.jei.fabric.input.AmecsKeyMapping"
}, remap = false)
abstract class JeiFabricKeyMappingMixin {
    @Inject(method = "isActiveAndMatches", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$isActiveAndMatches(InputConstants.Key key, boolean allowExtraModifiers, CallbackInfoReturnable<Boolean> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null || !((Object) this instanceof KeyMapping self)) return;
        if (client.nativeOnly(self)) return;
        Boolean scoped = client.scopedSyntheticMatch(self, key);
        if (scoped != null) {
            callback.setReturnValue(scoped && JeiKeys.isFabricContextActive(self));
            return;
        }
        if (client.isCustomVanilla(self)) {
            callback.setReturnValue(JeiKeys.isFabricContextActive(self) && client.matchesVanillaKey(self, key));
        }
    }

    @Inject(method = "getBoundKey", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$getBoundKey(CallbackInfoReturnable<InputConstants.Key> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null || !((Object) this instanceof KeyMapping self)) return;
        if (client.dispatchingSynthetic() == self) {
            InputConstants.Key eventKey = client.syntheticEventKey();
            if (eventKey != null) {
                callback.setReturnValue(eventKey);
                return;
            }
        }
        if (client.hasVanillaOverride(self)) {
            callback.setReturnValue(client.scopedSyntheticKey(self, client.vanillaPollingKey(self)));
        }
    }
}
