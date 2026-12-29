// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.compats.effortless.EffortlessCompat;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.huskuraft.effortless.screen.wheel.AbstractWheelScreen", remap = false)
abstract class EffortlessWheelMixin {
    @Shadow private boolean detached;

    @Inject(
        method = "onAnimateTick(F)V",
        at = @At(
            value = "FIELD",
            target = "Ldev/huskuraft/effortless/screen/wheel/AbstractWheelScreen;detached:Z",
            opcode = Opcodes.PUTFIELD,
            shift = At.Shift.AFTER
        ),
        require = 0
    )
    private void erbium$syncWheelDetached(float partialTick, CallbackInfo callback) {
        Boolean held = EffortlessCompat.isWheelKeyHeld(this);
        if (held != null) {
            this.detached = !held;
        }
    }
}
