// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.core.BindingConflict;
import java.util.List;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

final class ErbiumThemes {
    static final ErbiumTheme ERBIUM = new ErbiumDefaultTheme();
    static final ErbiumTheme CHRISTMAS_2026 = new Christmas2026Theme();

    private static final List<ErbiumTheme> ALL = List.of(ERBIUM, CHRISTMAS_2026);

    private ErbiumThemes() {}

    static List<ErbiumTheme> all() { return ALL; }

    static ErbiumTheme defaultTheme() { return ERBIUM; }

    static ErbiumTheme byId(String id) {
        if (id == null) return ERBIUM;
        for (ErbiumTheme theme : ALL) {
            if (theme.id().equals(id)) return theme;
        }
        return ERBIUM;
    }

    private static final class ErbiumDefaultTheme extends ErbiumTheme {
        ErbiumDefaultTheme() {
            super("erbium", "theme.erbium.name", "theme.erbium.unlock", true);
        }

        @Override int[] previewColors() {
            return new int[] { 0xff1c121a, 0xffffedf5, 0xffffadc9, 0xff9b637e };
        }
    }

    private static final class Christmas2026Theme extends ErbiumTheme {
        Christmas2026Theme() {
            super("christmas_2026", "theme.christmas_2026.name", "theme.christmas_2026.unlock", false);
        }

        @Override int warning() { return ChristmasEdition.WARNING_LIGHT; }
        @Override int ink() { return ChristmasEdition.PINE_GREEN; }
        @Override int muted() { return ChristmasEdition.PINE_MUTED; }
        @Override int accent() { return ChristmasEdition.CHRISTMAS_RED; }
        @Override int border() { return ChristmasEdition.BORDER_GOLD; }
        @Override int surface() { return ChristmasEdition.SNOW_SURFACE; }
        @Override int sidebarSurface() { return ChristmasEdition.SNOW_SIDEBAR; }
        @Override int toolbarSurface() { return ChristmasEdition.SNOW_TOOLBAR; }
        @Override int buttonSurface() { return ChristmasEdition.SNOW_BUTTON; }
        @Override int buttonHover() { return ChristmasEdition.SNOW_BUTTON_HOVER; }
        @Override int tooltipSurface() { return ChristmasEdition.SNOW_TOOLTIP; }
        @Override int tooltipBorder() { return ChristmasEdition.WARM_GOLD; }

        @Override int activeFill() { return 0xa0efd9a8; }
        @Override int softHoverFill() { return 0x66d9b66f; }
        @Override int rowHoverFill() { return 0x44d9b66f; }
        @Override int keyOnFill() { return 0x88efd9a8; }
        @Override int tabOnFill() { return 0xd8efd9a8; }
        @Override int hoverStroke() { return 0xe0c4a055; }
        @Override boolean textShadow() { return false; }
        @Override boolean isLight() { return true; }

        @Override int highlight() { return 0xff8f242c; }
        @Override int capHoverStroke() { return 0xffb83e46; }
        @Override int capHoverOverlay() { return 0x30d9b66f; }
        @Override int capUnboundFill() { return 0x88e4ddcc; }
        @Override int capUnboundStroke() { return 0xa0a99a78; }
        @Override int capUnboundText() { return 0xff5b6f64; }
        @Override int capBoundFill() { return 0xe0fbf8ef; }
        @Override int mouseBodyFill() { return 0xe0ece6d6; }
        @Override int visualBg() { return ChristmasEdition.SNOW_VISUAL_BG; }
        @Override int legendUnbound() { return 0xff7b8a80; }

        @Override int conflictColor(BindingConflict conflict) {
            return switch (conflict) {
                case EXACT -> 0xffb3202b;
                case TIMING -> 0xffb35a00;
                case PARTIAL -> 0xff8a6a00;
                case UNKNOWN_SCOPE -> 0xff4f6178;
                case NONE -> ink();
            };
        }

        @Override int[] previewColors() {
            return new int[] { 0xfff5f2ea, 0xff245b45, 0xffb83e46, 0xffd9b66f };
        }

//? if mc >= 26
        @Override void drawLogoOverlay(GuiGraphicsExtractor g, int logoX, int logoY) {
            ChristmasEdition.drawSantaHat(g, logoX, logoY);
        }

        @Override void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {
            ChristmasEdition.renderSnow(g, width, height, true);
        }
//? else
//?~         @Override void drawLogoOverlay(GuiGraphics g, int logoX, int logoY) {
//?~             ChristmasEdition.drawSantaHat(g, logoX, logoY);
//?~         }
//?~
//?~         @Override void renderBackgroundDecor(GuiGraphics g, int width, int height) {
//?~             ChristmasEdition.renderSnow(g, width, height, true);
//?~         }
//? end
    }
}
