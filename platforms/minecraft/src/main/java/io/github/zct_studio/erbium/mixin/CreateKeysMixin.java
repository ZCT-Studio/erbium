// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.compats.create.CreateCompat;
import net.minecraft.client.KeyMapping;
//? if mc >= 1.21.9
import net.minecraft.client.input.KeyEvent;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.AllKeys", remap = false)
abstract class CreateKeysMixin {
    @Shadow private KeyMapping keybind;

    @Inject(method = "isPressed()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$isPressed(CallbackInfoReturnable<Boolean> callback) {
        if (keybind == null) return;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isCustomVanilla(keybind)) {
            callback.setReturnValue(client.isVanillaShortcutHeld(keybind));
        }
    }

    @Inject(method = "getBoundCode()I", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$getBoundCode(CallbackInfoReturnable<Integer> callback) {
        if (keybind == null) return;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isCustomVanilla(keybind)) {
            callback.setReturnValue(CreateCompat.legacyBoundCode(client, keybind));
        }
    }

    @Inject(method = "doesModifierAndCodeMatch(I)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$doesModifierAndCodeMatch(int code, CallbackInfoReturnable<Boolean> callback) {
        if (keybind == null) return;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isCustomVanilla(keybind)) {
            //? if mc >= 1.21.9
//? if mc >= 26.4
//?~             String keyName = InputConstants.getKey(new KeyEvent(code, 0, 0, false)).getName();
//? else
            String keyName = InputConstants.getKey(new KeyEvent(code, 0, 0)).getName();
//? end
            callback.setReturnValue(client.matchesVanilla(keybind, keyName, null));
            //? else
//?~             String keyName = InputConstants.getKey(code, 0).getName();
//?~             callback.setReturnValue(client.matchesVanilla(keybind, keyName, -1));
            //? end
        }
    }
}
