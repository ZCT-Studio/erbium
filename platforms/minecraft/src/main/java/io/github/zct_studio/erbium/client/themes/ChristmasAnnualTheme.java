// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

import io.github.zct_studio.erbium.core.BindingConflict;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

final class ChristmasAnnualTheme extends ErbiumTheme {
    // Palette: pine green #245B45 / christmas red #B83E46 / warm gold #D9B66F / snow white #F5F2EA.
    // Text and borders use slightly deepened variants and the panels are semi-transparent for readability.
    private static final int HAT_RED = 0xffb83e46;
    private static final int HAT_RED_DARK = 0xff962d34;
    private static final int HAT_RED_LIGHT = 0xffd9535b;
    private static final int HAT_BRIM = 0xfff5f2ea;
    private static final int HAT_BRIM_SHADE = 0xffe4ddd0;
    private static final int HAT_POM_SHADE = 0xffd9b66f;

    private static final int FLAKE_COUNT = 48;
    private static final float[] FLAKE_X = new float[FLAKE_COUNT];
    private static final float[] FLAKE_Y = new float[FLAKE_COUNT];
    private static final float[] FLAKE_SPEED = new float[FLAKE_COUNT];
    private static final float[] FLAKE_SWAY = new float[FLAKE_COUNT];
    private static final float[] FLAKE_PHASE = new float[FLAKE_COUNT];
    private static final int[] FLAKE_SIZE = new int[FLAKE_COUNT];
    private static final long EPOCH_NANOS = System.nanoTime();

    static {
        long seed = 0x2026_12_25L;
        for (int i = 0; i < FLAKE_COUNT; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            FLAKE_X[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            FLAKE_Y[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            FLAKE_SPEED[i] = 14f + (((seed >>> 16) & 0xffff) / 65536f) * 22f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            FLAKE_SWAY[i] = 6f + (((seed >>> 16) & 0xffff) / 65536f) * 14f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            FLAKE_PHASE[i] = (((seed >>> 16) & 0xffff) / 65536f) * (float) (Math.PI * 2.0);
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int roll = (int) ((seed >>> 24) & 0xff);
            FLAKE_SIZE[i] = roll > 228 ? 3 : roll > 120 ? 2 : 1;
        }
    }

    ChristmasAnnualTheme() {
        super("christmas_annual", "theme.christmas_annual.name", "theme.christmas_annual.unlock", false);
    }

    @Override public int warning() { return 0xffb87a14; }
    @Override public int ink() { return 0xff123628; }
    @Override public int muted() { return 0xff2f5646; }
    @Override public int accent() { return 0xffb83e46; }
    @Override public int border() { return 0xe0c4a055; }
    @Override public int surface() { return 0xc8f5f2ea; }
    @Override public int sidebarSurface() { return 0xd8f0ebdf; }
    @Override public int toolbarSurface() { return 0xd0f5f2ea; }
    @Override public int buttonSurface() { return 0xe6f8f5ee; }
    @Override public int buttonHover() { return 0xe0f0dfbf; }
    @Override public int tooltipSurface() { return 0xf5f5f2ea; }
    @Override public int tooltipBorder() { return 0xffd9b66f; }

    @Override public int activeFill() { return 0xa0efd9a8; }
    @Override public int softHoverFill() { return 0x66d9b66f; }
    @Override public int rowHoverFill() { return 0x44d9b66f; }
    @Override public int keyOnFill() { return 0x88efd9a8; }
    @Override public int tabOnFill() { return 0xd8efd9a8; }
    @Override public int hoverStroke() { return 0xe0c4a055; }
    @Override public boolean textShadow() { return false; }
    @Override public boolean isLight() { return true; }

    @Override public int highlight() { return 0xff8f242c; }
    @Override public int capHoverStroke() { return 0xffb83e46; }
    @Override public int capHoverOverlay() { return 0x30d9b66f; }
    @Override public int capUnboundFill() { return 0x88e4ddcc; }
    @Override public int capUnboundStroke() { return 0xa0a99a78; }
    @Override public int capUnboundText() { return 0xff5b6f64; }
    @Override public int capBoundFill() { return 0xe0fbf8ef; }
    @Override public int mouseBodyFill() { return 0xe0ece6d6; }
    @Override public int visualBg() { return 0xe6efece3; }
    @Override public int legendUnbound() { return 0xff7b8a80; }

    @Override public int conflictColor(BindingConflict conflict) {
        return switch (conflict) {
            case EXACT -> 0xffb3202b;
            case TIMING -> 0xffb35a00;
            case PARTIAL -> 0xff8a6a00;
            case UNKNOWN_SCOPE -> 0xff4f6178;
            case NONE -> ink();
        };
    }

    @Override public int[] previewColors() {
        return new int[] { 0xfff5f2ea, 0xff245b45, 0xffb83e46, 0xffd9b66f };
    }

//? if mc >= 26
    @Override public void drawLogoOverlay(GuiGraphicsExtractor g, int logoX, int logoY) {
//? else
//?~     @Override public void drawLogoOverlay(GuiGraphics g, int logoX, int logoY) {
//? end
        int hx = logoX - 2;
        int hy = logoY - 6;
        // Slouching red crown perched on top of the crystal logo
        g.fill(hx + 7, hy, hx + 13, hy + 1, HAT_RED_LIGHT);
        g.fill(hx + 5, hy + 1, hx + 15, hy + 2, HAT_RED);
        g.fill(hx + 14, hy + 1, hx + 17, hy + 3, HAT_RED_DARK);
        g.fill(hx + 4, hy + 2, hx + 14, hy + 3, HAT_RED);
        g.fill(hx + 5, hy + 2, hx + 9, hy + 3, HAT_RED_LIGHT);
        g.fill(hx + 3, hy + 3, hx + 15, hy + 4, HAT_RED);
        g.fill(hx + 15, hy + 2, hx + 19, hy + 4, HAT_RED);
        g.fill(hx + 18, hy + 3, hx + 20, hy + 5, HAT_RED_DARK);
        g.fill(hx + 2, hy + 4, hx + 16, hy + 6, HAT_RED);
        g.fill(hx + 3, hy + 4, hx + 7, hy + 5, HAT_RED_LIGHT);
        g.fill(hx + 11, hy + 5, hx + 16, hy + 6, HAT_RED_DARK);
        // Fluffy snow-white brim
        g.fill(hx + 1, hy + 6, hx + 18, hy + 8, HAT_BRIM);
        g.fill(hx + 2, hy + 8, hx + 17, hy + 9, HAT_BRIM_SHADE);
        g.fill(hx + 1, hy + 7, hx + 2, hy + 8, 0xffffffff);
        g.fill(hx + 17, hy + 7, hx + 18, hy + 8, 0xffffffff);
        // Pom-pom hanging on the right tip
        g.fill(hx + 19, hy + 4, hx + 22, hy + 7, HAT_BRIM);
        g.fill(hx + 20, hy + 4, hx + 21, hy + 5, 0xffffffff);
        g.fill(hx + 20, hy + 6, hx + 22, hy + 7, HAT_POM_SHADE);
    }

//? if mc >= 26
    @Override public void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {
//? else
//?~     @Override public void renderBackgroundDecor(GuiGraphics g, int width, int height) {
//? end
        if (width <= 0 || height <= 0) return;
        float t = (System.nanoTime() - EPOCH_NANOS) * 1.0e-9f;
        int spanH = height + 8;
        for (int i = 0; i < FLAKE_COUNT; i++) {
            float baseX = FLAKE_X[i] * width;
            float sway = (float) Math.sin(t * 0.85f + FLAKE_PHASE[i]) * FLAKE_SWAY[i];
            int px = Math.floorMod(Math.round(baseX + sway), width);
            int py = Math.floorMod(Math.round(FLAKE_Y[i] * spanH + t * FLAKE_SPEED[i]), spanH) - 4;
            int size = FLAKE_SIZE[i];
            int color = i % 3 == 0 ? 0xccd9b66f : i % 3 == 1 ? 0xcc8fb0c4 : 0xe6ffffff;
            if (size == 3) {
                g.fill(px, py - 1, px + 1, py + 2, color);
                g.fill(px - 1, py, px + 2, py + 1, color);
            } else {
                g.fill(px, py, px + size, py + size, color);
            }
        }
    }
}
