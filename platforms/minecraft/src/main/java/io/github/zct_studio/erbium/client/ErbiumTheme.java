// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.core.BindingConflict;
import net.minecraft.network.chat.Component;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

/**
 * Base class for Erbium UI themes. Subclasses override palette values and optional decorative hooks.
 */
abstract class ErbiumTheme {
    private final String id;
    private final String nameKey;
    private final String unlockHintKey;
    private final boolean defaultUnlocked;

    protected ErbiumTheme(String id, String nameKey, String unlockHintKey, boolean defaultUnlocked) {
        this.id = id;
        this.nameKey = nameKey;
        this.unlockHintKey = unlockHintKey;
        this.defaultUnlocked = defaultUnlocked;
    }

    final String id() { return id; }
    final String nameKey() { return nameKey; }
    final String unlockHintKey() { return unlockHintKey; }
    final boolean defaultUnlocked() { return defaultUnlocked; }

    int warning() { return 0xffffdf57; }
    int ink() { return 0xffffedf5; }
    int muted() { return 0xffd3a4ba; }
    int accent() { return 0xffffadc9; }
    int border() { return 0x80654458; }
    int surface() { return 0x70160f15; }
    int sidebarSurface() { return 0xb8140d14; }
    int toolbarSurface() { return 0xa81c121a; }
    int buttonSurface() { return 0x70160f15; }
    int buttonHover() { return 0x993b2938; }
    int tooltipSurface() { return 0xff221620; }
    int tooltipBorder() { return 0xff9b637e; }

    int activeFill() { return 0xcc54334a; }
    int softHoverFill() { return 0x883b2938; }
    int rowHoverFill() { return 0x553b2938; }
    int keyOnFill() { return 0x6654334a; }
    int tabOnFill() { return 0xcc5a3048; }
    int hoverStroke() { return 0xa0fff1f8; }
    boolean textShadow() { return true; }
    boolean isLight() { return false; }

    int highlight() { return 0xfffff1f8; }
    int capHoverStroke() { return 0xffffffff; }
    int capHoverOverlay() { return 0x28ffffff; }
    int capUnboundFill() { return 0x661a121a; }
    int capUnboundStroke() { return 0x804a3444; }
    int capUnboundText() { return 0xff8f7484; }
    int capBoundFill() { return 0x993e2438; }
    int mouseBodyFill() { return 0xff211622; }
    int visualBg() { return 0xff160f15; }
    int legendUnbound() { return 0xff6a5262; }

    int conflictColor(BindingConflict conflict) {
        return switch (conflict) {
            case EXACT -> 0xffff636d;
            case TIMING -> 0xffffa152;
            case PARTIAL -> 0xfff2e6b5;
            case UNKNOWN_SCOPE -> 0xffa6b4c8;
            case NONE -> 0xffffffff;
        };
    }

    int[] previewColors() {
        return new int[] {
            0xff000000 | (surface() & 0xffffff),
            0xff000000 | (ink() & 0xffffff),
            0xff000000 | (accent() & 0xffffff),
            0xff000000 | (tooltipBorder() & 0xffffff)
        };
    }

    boolean replacesLogo() { return false; }

    Component searchPlaceholder(ClientErbium client, int seed) { return null; }

//? if mc >= 26
    void drawCustomLogo(GuiGraphicsExtractor g, int logoX, int logoY) {}
    void drawLogoOverlay(GuiGraphicsExtractor g, int logoX, int logoY) {}
    void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {}
    boolean drawSelectedCardFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom) { return false; }
    boolean drawControlFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean highlighted, boolean selected) { return false; }
    boolean drawInputFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean focused) { return false; }
//? else
//?~     void drawCustomLogo(GuiGraphics g, int logoX, int logoY) {}
//?~     void drawLogoOverlay(GuiGraphics g, int logoX, int logoY) {}
//?~     void renderBackgroundDecor(GuiGraphics g, int width, int height) {}
//?~     boolean drawSelectedCardFill(GuiGraphics g, int left, int top, int right, int bottom) { return false; }
//?~     boolean drawControlFill(GuiGraphics g, int left, int top, int right, int bottom, boolean highlighted, boolean selected) { return false; }
//?~     boolean drawInputFill(GuiGraphics g, int left, int top, int right, int bottom, boolean focused) { return false; }
//? end
}
