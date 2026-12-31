// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyMappingMixin {
    @Accessor("key") com.mojang.blaze3d.platform.InputConstants.Key erbium$rawKey();
    @Accessor("ALL") static Map<String, KeyMapping> erbium$all() { throw new AssertionError(); }
    @Accessor("clickCount") int erbium$clickCount();
    @Accessor("clickCount") void erbium$clickCount(int value);
}
