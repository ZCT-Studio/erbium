// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import net.minecraft.client.KeyboardHandler;
//? if mc >= 1.21.9
import net.minecraft.client.input.KeyEvent;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(KeyboardHandler.class)
public interface DebugKeyHandler {
    //? if mc >= 1.21.9
    @Invoker("handleDebugKeys")
    boolean erbium$handleDebugKeys(KeyEvent event);
    //? else
//?~     @Invoker("handleDebugKeys")
//?~     boolean erbium$handleDebugKeys(int keyCode);
    //? end
}
