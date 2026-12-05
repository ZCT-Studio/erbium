// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.acceptance.mixin;

import io.github.zct_studio.erbium.acceptance.DedicatedAcceptance;
import java.io.IOException;
import java.util.function.BooleanSupplier;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DedicatedServer.class)
abstract class AcceptanceDedicatedMixin {
    @Inject(method = "tickServer", at = @At("TAIL"))
    private void erbium$acceptanceServerTick(BooleanSupplier timeRemaining, CallbackInfo callback) throws IOException {
        DedicatedAcceptance.tick((DedicatedServer) (Object) this);
    }
}
