// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
//? if mc >= 26.4
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
//? elif mc >= 26
//?~ import net.minecraft.client.DeltaTracker;
//?~ import org.spongepowered.asm.mixin.Pseudo;
//?~ import net.minecraft.client.gui.GuiGraphicsExtractor;
//? elif mc >= 1.21
//?~ import net.minecraft.client.DeltaTracker;
//?~ import net.minecraft.client.gui.Gui;
//?~ import net.minecraft.client.gui.GuiGraphics;
//? else
//?~ import net.minecraft.client.gui.Gui;
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if mc >= 26.4
@Mixin(Hud.class)
abstract class GuiMixin {
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void erbium$hideCrosshair(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isWheelOpen()) ci.cancel();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void erbium$renderWheel(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ClientErbium client = ClientErbium.existing();
        if (client != null) client.renderWheelHud(graphics);
    }
}
//? elif mc >= 26
//?~ @Pseudo
//?~ @Mixin(targets = {"net.minecraft.client.gui.Gui", "net.minecraft.client.gui.Hud"})
//?~ abstract class GuiMixin {
//?~     @Inject(method = "extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", require = 0, at = @At("HEAD"), cancellable = true)
//?~     private void erbium$hideCrosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null && client.isWheelOpen()) ci.cancel();
//?~     }
//?~
//?~     @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", require = 0, at = @At("TAIL"))
//?~     private void erbium$renderWheel(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null) client.renderWheelHud(graphics);
//?~     }
//?~ }
//? elif mc >= 1.21
//?~ @Mixin(Gui.class)
//?~ abstract class GuiMixin {
//?~     @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$hideCrosshair(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null && client.isWheelOpen()) ci.cancel();
//?~     }
//?~
//?~     @Inject(method = "render", at = @At("TAIL"))
//?~     private void erbium$renderWheel(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null) client.renderWheelHud(graphics);
//?~     }
//?~ }
//? else
//?~ @Mixin(Gui.class)
//?~ abstract class GuiMixin {
//?~     @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$hideCrosshair(GuiGraphics graphics, CallbackInfo ci) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null && client.isWheelOpen()) ci.cancel();
//?~     }
//?~
//?~     @Inject(method = "render", at = @At("TAIL"))
//?~     private void erbium$renderWheel(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client != null) client.renderWheelHud(graphics);
//?~     }
//?~ }
//? end
