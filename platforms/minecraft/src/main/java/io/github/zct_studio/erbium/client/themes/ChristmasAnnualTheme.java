// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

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

    @Override public java.util.List<EffectOption> effectOptions() {
        return java.util.List.of(new EffectOption("snow", "theme.effect.christmas.snow"));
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
    @Override public void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {
//? else
//?~     @Override public void renderBackgroundDecor(GuiGraphics g, int width, int height) {
//? end
        if (width <= 0 || height <= 0 || !effectEnabled("snow")) return;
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
