// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import net.minecraft.client.gui.screens.Screen;
//? if mc >= 1.21
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
//? else
//?~ import net.minecraft.client.gui.screens.OptionsSubScreen;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionsSubScreen.class)
public interface KeyBindsParent {
    @Accessor("lastScreen") Screen erbium$parent();
}
