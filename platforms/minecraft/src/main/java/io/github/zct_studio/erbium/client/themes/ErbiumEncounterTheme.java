// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

import io.github.zct_studio.erbium.core.BindingConflict;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

final class ErbiumEncounterTheme extends ErbiumTheme {
    private static final String[] ENVELOPE_LOGO = {
        "............",
        "OOOOOOOOOOOO",
        "OFPPPPPPPPFO",
        "OPFPPEHPPFPO",
        "OPPFREHRFPPO",
        "OPPFREHRFPPO",
        "OPFPPREPPFPO",
        "OFPPSSSSPPFO",
        "OSSSSSSSSSSO",
        "OOOOOOOOOOOO",
        "............",
        "............"
    };

    private static final int CONFETTI_COUNT = 24;
    private static final float[] CONFETTI_X = new float[CONFETTI_COUNT];
    private static final float[] CONFETTI_Y = new float[CONFETTI_COUNT];
    private static final float[] CONFETTI_SPEED = new float[CONFETTI_COUNT];
    private static final float[] CONFETTI_SWAY = new float[CONFETTI_COUNT];
    private static final float[] CONFETTI_PHASE = new float[CONFETTI_COUNT];
    private static final boolean[] CONFETTI_ROSE = new boolean[CONFETTI_COUNT];
    private static final long EPOCH_NANOS = System.nanoTime();

    static {
        long seed = 0x520_E4B1_0001L;
        for (int i = 0; i < CONFETTI_COUNT; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            CONFETTI_X[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            CONFETTI_Y[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            CONFETTI_SPEED[i] = 9f + (((seed >>> 16) & 0xffff) / 65536f) * 14f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            CONFETTI_SWAY[i] = 7f + (((seed >>> 16) & 0xffff) / 65536f) * 12f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            CONFETTI_PHASE[i] = (((seed >>> 16) & 0xffff) / 65536f) * (float) (Math.PI * 2.0);
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            CONFETTI_ROSE[i] = ((seed >>> 24) & 0xff) < 102;
        }
    }

    ErbiumEncounterTheme() {
        super("erbium_encounter", "theme.erbium_encounter.name", "theme.erbium_encounter.unlock", true);
    }

    @Override public int warning() { return 0xffa85f10; }
    @Override public int ink() { return 0xff594636; }
    @Override public int muted() { return 0xff876c54; }
    @Override public int accent() { return 0xff96713c; }
    @Override public int border() { return 0xd8c5ae8e; }
    @Override public int surface() { return 0xd4f6efe1; }
    @Override public int sidebarSurface() { return 0xe0e8dac4; }
    @Override public int toolbarSurface() { return 0xe2f9f2e4; }
    @Override public int buttonSurface() { return 0xe6f8f0e1; }
    @Override public int buttonHover() { return 0xe8f2e4c8; }
    @Override public int tooltipSurface() { return 0xf5fffcf4; }
    @Override public int tooltipBorder() { return 0xffb39560; }

    @Override public int activeFill() { return 0xdce9d3ac; }
    @Override public int softHoverFill() { return 0x70e8d3b3; }
    @Override public int rowHoverFill() { return 0x48e8d3b3; }
    @Override public int keyOnFill() { return 0xa0e9d3ac; }
    @Override public int tabOnFill() { return 0xe4e9d3ac; }
    @Override public int hoverStroke() { return 0xe8aa8953; }
    @Override public boolean textShadow() { return false; }
    @Override public boolean isLight() { return true; }
    @Override public boolean replacesLogo() { return true; }

    @Override public int highlight() { return 0xff795d49; }
    @Override public int capHoverStroke() { return 0xffaa8953; }
    @Override public int capHoverOverlay() { return 0x32d5b47c; }
    @Override public int capUnboundFill() { return 0x99e7dbc7; }
    @Override public int capUnboundStroke() { return 0xa8b8a07e; }
    @Override public int capUnboundText() { return 0xff7c644e; }
    @Override public int capBoundFill() { return 0xf0fffaf0; }
    @Override public int mouseBodyFill() { return 0xe8ede2cf; }
    @Override public int visualBg() { return 0xedf4ebdc; }
    @Override public int legendUnbound() { return 0xff8f765d; }

    @Override public int conflictColor(BindingConflict conflict) {
        return switch (conflict) {
            case EXACT -> 0xffb53445;
            case TIMING -> 0xffb85d12;
            case PARTIAL -> 0xff946c10;
            case UNKNOWN_SCOPE -> 0xff5a6b7d;
            case NONE -> ink();
        };
    }

    @Override public int[] previewColors() {
        return new int[] { 0xfffffaef, 0xffd5b47c, 0xffede2cf, 0xffc38c94 };
    }

    private static int envelopeColor(char c) {
        return switch (c) {
            case 'O' -> 0xffa68a61;
            case 'F' -> 0xffbca17c;
            case 'P' -> 0xfffffaef;
            case 'S' -> 0xfff3eadb;
            case 'R' -> 0xffa36b77;
            case 'E' -> 0xffc38c94;
            case 'H' -> 0xfff0bfc7;
            default -> 0;
        };
    }

    private static boolean isSealPixel(char c) {
        return c == 'R' || c == 'E' || c == 'H';
    }

    private static int blendRgb(int c0, int c1, double t) {
        int r = (int) Math.round(((c0 >> 16) & 0xff) * (1.0 - t) + ((c1 >> 16) & 0xff) * t);
        int g = (int) Math.round(((c0 >> 8) & 0xff) * (1.0 - t) + ((c1 >> 8) & 0xff) * t);
        int b = (int) Math.round((c0 & 0xff) * (1.0 - t) + (c1 & 0xff) * t);
        return (r << 16) | (g << 8) | b;
    }

//? if mc >= 26
    private static void fillHorizontalGradient3(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                                int c0, int c1, int c2, int alpha) {
//? else
//?~     private static void fillHorizontalGradient3(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                                 int c0, int c1, int c2, int alpha) {
//? end
        int w = right - left;
        if (w <= 0 || bottom <= top) return;
        int segs = Math.min(32, Math.max(12, w / 5));
        for (int s = 0; s < segs; s++) {
            int x0 = left + w * s / segs;
            int x1 = left + w * (s + 1) / segs;
            double t = s / (double) (segs - 1);
            int rgb = t < 0.5
                ? blendRgb(c0, c1, t * 2.0)
                : blendRgb(c1, c2, (t - 0.5) * 2.0);
            g.fill(x0, top, x1, bottom, alpha | rgb);
        }
    }

//? if mc >= 26
    private static void fillVerticalGradient2(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                              int cTop, int cBottom, int alpha) {
//? else
//?~     private static void fillVerticalGradient2(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                               int cTop, int cBottom, int alpha) {
//? end
        int h = bottom - top;
        if (h <= 0 || right <= left) return;
        int segs = Math.min(12, Math.max(4, h / 2));
        for (int s = 0; s < segs; s++) {
            int y0 = top + h * s / segs;
            int y1 = top + h * (s + 1) / segs;
            double t = s / (double) (segs - 1);
            g.fill(left, y0, right, y1, alpha | blendRgb(cTop, cBottom, t));
        }
    }

//? if mc >= 26
    @Override public boolean drawSelectedCardFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom) {
//? else
//?~     @Override public boolean drawSelectedCardFill(GuiGraphics g, int left, int top, int right, int bottom) {
//? end
        fillHorizontalGradient3(g, left, top, right, bottom, 0xf2e4c8, 0xf9efdb, 0xe8d3b3, 0xec000000);
        if (right - left > 4) g.fill(left, top, left + 3, bottom, 0xffb39560);
        if (bottom - top > 3) {
            g.fill(left + 3, top + 1, right, top + 2, 0x66fffcf4);
            g.fill(left + 3, bottom - 2, right, bottom - 1, 0x26aa8953);
        }
        return true;
    }

//? if mc >= 26
    @Override public boolean drawControlFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                             boolean highlighted, boolean selected) {
//? else
//?~     @Override public boolean drawControlFill(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                              boolean highlighted, boolean selected) {
//? end
        if (selected) {
            fillHorizontalGradient3(g, left, top, right, bottom, 0xf2e4c8, 0xf9efdb, 0xe8d3b3, 0xe8000000);
            if (bottom - top > 3) {
                g.fill(left, top + 1, right, top + 2, 0x66fffcf4);
                g.fill(left, bottom - 2, right, bottom - 1, 0x24aa8953);
            }
        } else if (highlighted) {
            fillVerticalGradient2(g, left, top, right, bottom, 0xfbf3e2, 0xf2e4c8, 0xe6000000);
            if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x5cfffcf4);
        } else {
            fillVerticalGradient2(g, left, top, right, bottom, 0xfffaef, 0xf3eadb, 0xe0000000);
            if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x50fffcf4);
        }
        return true;
    }

//? if mc >= 26
    @Override public boolean drawInputFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean focused) {
//? else
//?~     @Override public boolean drawInputFill(GuiGraphics g, int left, int top, int right, int bottom, boolean focused) {
//? end
        if (focused) {
            fillVerticalGradient2(g, left, top, right, bottom, 0xfffcf4, 0xfaf1df, 0xee000000);
            if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x20aa8953);
        } else {
            fillVerticalGradient2(g, left, top, right, bottom, 0xfbf5e8, 0xf4ead6, 0xe4000000);
            if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x20a68a61);
        }
        return true;
    }

//? if mc >= 26
    @Override public void drawCustomLogo(GuiGraphicsExtractor g, int logoX, int logoY) {
//? else
//?~     @Override public void drawCustomLogo(GuiGraphics g, int logoX, int logoY) {
//? end
        double seconds = (System.nanoTime() - EPOCH_NANOS) * 1.0e-9;
        double cycle = seconds % 5.2;
        int sheenDiag = cycle < 0.7 ? (int) Math.round((cycle / 0.7) * 10.0) + 6 : -100;
        for (int row = 0; row < ENVELOPE_LOGO.length; row++) {
            String line = ENVELOPE_LOGO[row];
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                int color = envelopeColor(c);
                if (color == 0) continue;
                int px = logoX + col * 2;
                int py = logoY + row * 2;
                g.fill(px, py, px + 2, py + 2, color);
                if (isSealPixel(c)) {
                    int dist = Math.abs((col + row) - sheenDiag);
                    if (dist == 0) g.fill(px, py, px + 2, py + 2, 0x80fff7f8);
                    else if (dist == 1) g.fill(px, py, px + 2, py + 2, 0x38f0bfc7);
                }
            }
        }
    }

//? if mc >= 26
    @Override public void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {
//? else
//?~     @Override public void renderBackgroundDecor(GuiGraphics g, int width, int height) {
//? end
        if (width <= 0 || height <= 0) return;
        float t = (System.nanoTime() - EPOCH_NANOS) * 1.0e-9f;
        int spanH = height + 10;
        for (int i = 0; i < CONFETTI_COUNT; i++) {
            float baseX = CONFETTI_X[i] * width;
            float sway = (float) Math.sin(t * 0.7f + CONFETTI_PHASE[i]) * CONFETTI_SWAY[i];
            int px = Math.floorMod(Math.round(baseX + sway), width);
            int py = Math.floorMod(Math.round(CONFETTI_Y[i] * spanH + t * CONFETTI_SPEED[i]), spanH) - 5;
            double flutter = Math.sin(t * 2.1 + CONFETTI_PHASE[i] * 1.7);
            int w = flutter > 0.35 ? 3 : 2;
            int h = Math.abs(flutter) < 0.25 ? 1 : (flutter < -0.35 ? 3 : 2);
            int alpha = (int) Math.round(92 + 36 * Math.abs(flutter)) << 24;
            int rgb = CONFETTI_ROSE[i] ? 0xc38c94 : 0xd5b47c;
            g.fill(px, py, px + w, py + h, alpha | rgb);
        }
    }
}
