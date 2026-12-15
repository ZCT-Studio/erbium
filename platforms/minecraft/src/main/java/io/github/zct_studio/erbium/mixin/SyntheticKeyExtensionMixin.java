// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.client.SyntheticInputBridge;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Overrides Forge/NeoForge's default {@code isActiveAndMatches(InputConstants.Key)} directly on
 * {@link KeyMapping}. Implementing it on a class mixin (rather than an interface mixin) works on
 * both SpongeMixin 0.8.5 (Forge 1.20.1) and 0.8.7+ (NeoForge 1.21.1+), and bypasses Balm/Kuma's
 * {@code KeyMappingAccessor.getKey()} overwrite during synthetic dispatch.
 */
@Mixin(KeyMapping.class)
abstract class SyntheticKeyExtensionMixin {
    public boolean isActiveAndMatches(InputConstants.Key keyCode) {
        KeyMapping self = (KeyMapping) (Object) this;
        ClientErbium client = ClientErbium.existing();
        if (client != null) {
            KeyMapping synthetic = client.dispatchingSynthetic();
            if (synthetic != null) {
                return self == synthetic && SyntheticInputBridge.isConflictContextActive(self);
            }
        }
        return SyntheticInputBridge.defaultIsActiveAndMatches(self, keyCode);
    }
}
