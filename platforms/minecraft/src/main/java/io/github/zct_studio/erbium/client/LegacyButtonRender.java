// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

//? if mc < 26
import net.minecraft.client.gui.GuiGraphics;

public interface LegacyButtonRender {
    void erbium$renderLegacy(GuiGraphics graphics, int x, int y, float delta);
}
//? end
