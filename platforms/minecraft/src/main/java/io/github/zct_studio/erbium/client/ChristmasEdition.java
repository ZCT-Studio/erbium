// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio
// [CHRISTMAS_1_4_0] Temporary Christmas Edition helper — remove entirely after Christmas

package io.github.zct_studio.erbium.client;

import java.time.LocalDate;
import java.time.Month;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

final class ChristmasEdition {
    static final int WARNING_LIGHT = 0xffb87a14;
    // Palette: pine green #245B45 / christmas red #B83E46 / warm gold #D9B66F / snow white #F5F2EA.
    // Text and borders use slightly deepened variants and the panels are semi-transparent for readability.
    static final int PINE_GREEN = 0xff123628;
    static final int PINE_MUTED = 0xff2f5646;
    static final int CHRISTMAS_RED = 0xffb83e46;
    static final int WARM_GOLD = 0xffd9b66f;
    static final int BORDER_GOLD = 0xe0c4a055;
    static final int SNOW_SURFACE = 0xc8f5f2ea;
    static final int SNOW_SIDEBAR = 0xd8f0ebdf;
    static final int SNOW_TOOLBAR = 0xd0f5f2ea;
    static final int SNOW_BUTTON = 0xe6f8f5ee;
    static final int SNOW_BUTTON_HOVER = 0xe0f0dfbf;
    static final int SNOW_TOOLTIP = 0xf5f5f2ea;
    static final int SNOW_VISUAL_BG = 0xe6efece3;

    private static final int HAT_RED = CHRISTMAS_RED;
    private static final int HAT_RED_DARK = 0xff962d34;
    private static final int HAT_RED_LIGHT = 0xffd9535b;
    private static final int HAT_BRIM = 0xfff5f2ea;
    private static final int HAT_BRIM_SHADE = 0xffe4ddd0;
    private static final int TRUNK = 0xff6e4a2d;

    private static final String[] TREE_ICON = {
        "....G....",
        "...GGG...",
        "....P....",
        "...PPP...",
        "..PPBPP..",
        "...PPP...",
        "..PGPPP..",
        ".PPPPBPP.",
        "PPPBPPGPP",
        "...TTT...",
        "...TTT..."
    };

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

    private ChristmasEdition() {}

    static boolean isChristmasDay() {
        LocalDate today = LocalDate.now();
        return today.getMonth() == Month.DECEMBER && today.getDayOfMonth() == 25;
    }

//? if mc >= 26
    static void drawSantaHat(GuiGraphicsExtractor g, int logoX, int logoY) {
//? else
//?~     static void drawSantaHat(GuiGraphics g, int logoX, int logoY) {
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
        g.fill(hx + 20, hy + 6, hx + 22, hy + 7, WARM_GOLD);
    }

//? if mc >= 26
    static void drawTreeIcon(GuiGraphicsExtractor g, int x, int y) {
//? else
//?~     static void drawTreeIcon(GuiGraphics g, int x, int y) {
//? end
        for (int row = 0; row < TREE_ICON.length; row++) {
            String line = TREE_ICON[row];
            for (int col = 0; col < line.length(); col++) {
                int color = switch (line.charAt(col)) {
                    case 'G' -> WARM_GOLD;
                    case 'P' -> PINE_GREEN;
                    case 'B' -> CHRISTMAS_RED;
                    case 'T' -> TRUNK;
                    default -> 0;
                };
                if (color != 0) g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

//? if mc >= 26
    static void renderSnow(GuiGraphicsExtractor g, int width, int height, boolean lightTheme) {
//? else
//?~     static void renderSnow(GuiGraphics g, int width, int height, boolean lightTheme) {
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
            int color = lightTheme
                ? (i % 3 == 0 ? 0xccd9b66f : i % 3 == 1 ? 0xcc8fb0c4 : 0xe6ffffff)
                : (i % 3 == 0 ? 0x66f5f2ea : 0x44ffffff);
            if (size == 3) {
                g.fill(px, py - 1, px + 1, py + 2, color);
                g.fill(px - 1, py, px + 2, py + 1, color);
            } else {
                g.fill(px, py, px + size, py + size, color);
            }
        }
    }
}
