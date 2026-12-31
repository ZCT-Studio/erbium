// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

/*
 * Upstream fix in FancyMenu: call KeyMapping.resetMapping() immediately after
 * keyMapping.setKey(...) in the key binding branch of MinecraftOption.set(String).
 * Options.save() only persists the new key.
 * Remove this patch once the supported FancyMenu versions include the fix.
 */

package io.github.zct_studio.erbium.mixin.temporary.patch;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.minecraftoptions.MinecraftOption", remap = false)
abstract class FancyMenuKeyMappingSyncPatch {
    @Shadow private KeyMapping keyMapping;

    @Inject(method = "set(Ljava/lang/String;)V", at = @At("RETURN"), require = 0)
    private void erbium$syncKeyMapping(String value, CallbackInfo ci) {
        if (keyMapping != null) KeyMapping.resetMapping();
    }
}