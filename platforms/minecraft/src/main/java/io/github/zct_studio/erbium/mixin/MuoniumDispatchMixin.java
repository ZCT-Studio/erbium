// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio
package io.github.zct_studio.erbium.mixin;
import io.github.zct_studio.erbium.compats.muonium.MuoniumSearch;
import java.util.function.Supplier;
import java.util.function.BooleanSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo
@Mixin(targets = "com.muoniumplayer.core.input.MusicKeybindDispatch", remap = false)
abstract class MuoniumDispatchMixin {
    @Inject(method = "reset", at = @At("HEAD"), require = 0)
    private static void erbium$reset(CallbackInfo callback) { MuoniumSearch.reset(); }

    @Inject(method = "register", at = @At("HEAD"), require = 0)
    private static void erbium$register(@Coerce Object action, Supplier<?> key,
        BooleanSupplier defaults, @Coerce Object scope, CallbackInfo callback) {
        MuoniumSearch.register(action, key);
    }

    @Redirect(method = "onKeyPressed", at = @At(value = "INVOKE",
        target = "Ljava/util/function/Supplier;get()Ljava/lang/Object;"), require = 0)
    private static Object erbium$key(Supplier<?> key) {
        return MuoniumSearch.nativeKey(key);
    }
}
