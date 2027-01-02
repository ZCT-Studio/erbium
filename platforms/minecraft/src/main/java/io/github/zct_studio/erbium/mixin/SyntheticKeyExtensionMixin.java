// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.compats.modernui.ModernUiCompat;
import io.github.zct_studio.erbium.client.SyntheticInputBridge;
import java.lang.invoke.MethodHandles;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Isolates Forge/NeoForge {@code isActiveAndMatches(InputConstants.Key)} during synthetic dispatch
 * while delegating all normal input and unrelated keys directly to the loader's native default
 * interface implementation via a cached {@code findSpecial} handle.
 *
 * <p>Implemented on a class mixin (rather than an interface mixin) so it works on both
 * SpongeMixin 0.8.5 (Forge 1.20.1) and 0.8.7+ (NeoForge 1.21.1 / 26.x), and bypasses Balm/Kuma's
 * {@code KeyMappingAccessor.getKey()} overwrite during synthetic dispatch.
 */
@Mixin(KeyMapping.class)
abstract class SyntheticKeyExtensionMixin {
    public boolean isActiveAndMatches(InputConstants.Key keyCode) {
        KeyMapping self = (KeyMapping) (Object) this;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.nativeOnly(self)) {
            return SyntheticInputBridge.invokeNativeIsActiveAndMatches(self, keyCode, MethodHandles.lookup());
        }
        if (client != null) {
            Boolean scoped = client.scopedSyntheticMatch(self, keyCode);
            if (scoped != null) {
                return scoped && SyntheticInputBridge.isConflictContextActive(self);
            }
        }
        if (ModernUiCompat.isOpenCenter(self) && ModernUiCompat.available()) {
            return false;
        }
        if (client != null && client.isCustomVanilla(self)) {
            return SyntheticInputBridge.isConflictContextActive(self) && client.matchesVanillaKey(self, keyCode);
        }
        return SyntheticInputBridge.invokeNativeIsActiveAndMatches(self, keyCode, MethodHandles.lookup());
    }
}
