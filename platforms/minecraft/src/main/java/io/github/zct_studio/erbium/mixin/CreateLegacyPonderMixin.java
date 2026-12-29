// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

//? if mc < 1.21
//?~ import com.mojang.blaze3d.platform.InputConstants;
//?~ import io.github.zct_studio.erbium.client.ClientErbium;
//?~ import net.minecraft.client.KeyMapping;
//?~ import org.spongepowered.asm.mixin.Mixin;
//?~ import org.spongepowered.asm.mixin.Pseudo;
//?~ import org.spongepowered.asm.mixin.Shadow;
//?~ import org.spongepowered.asm.mixin.injection.At;
//?~ import org.spongepowered.asm.mixin.injection.Redirect;
//?~
//?~ @Pseudo
//?~ @Mixin(targets = "com.simibubi.create.foundation.ponder.PonderTooltipHandler")
//?~ abstract class CreateLegacyPonderMixin {
//?~     @Shadow(remap = false)
//?~     private static KeyMapping ponderKeybind() {
//?~         throw new AssertionError();
//?~     }
//?~
//?~     @Redirect(method = "deferredTick()V",
//?~         at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/InputConstants;isKeyDown(JI)Z"),
//?~         require = 0)
//?~     private static boolean erbium$isLegacyPonderDown(long window, int keyCode) {
//?~         KeyMapping mapping = ponderKeybind();
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null && mapping != null && client.isCustomVanilla(mapping)) {
//?~             return client.isVanillaShortcutHeld(mapping);
//?~         }
//?~         return InputConstants.isKeyDown(window, keyCode);
//?~     }
//?~ }
//? end
