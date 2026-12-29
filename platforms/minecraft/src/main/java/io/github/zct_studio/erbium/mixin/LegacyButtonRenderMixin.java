// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

//? if mc < 26
import io.github.zct_studio.erbium.client.LegacyButtonRender;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
abstract class LegacyButtonRenderMixin {
    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void erbium$render(GuiGraphics graphics, int x, int y, float delta, CallbackInfo ci) {
        if (this instanceof LegacyButtonRender button) {
            button.erbium$renderLegacy(graphics, x, y, delta);
            ci.cancel();
        }
    }
}
//? end
