// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.acceptance.mixin;

import io.github.zct_studio.erbium.client.ServerBindingAcceptance;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class AcceptanceMinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void erbium$acceptanceTick(CallbackInfo callback) throws IOException {
        ServerBindingAcceptance.tick((Minecraft) (Object) this);
    }
}
