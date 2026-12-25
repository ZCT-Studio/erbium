// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

import io.github.zct_studio.erbium.core.BindingConflict;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

public final class OpticalFiberTheme extends ErbiumTheme {
    // 12x12 optical fiber bundle (rendered at 2x2 per pixel = 24x24)
    private static final String[] FIBER_LOGO = {
        "........6.7.",
        ".....7.436..",
        "....64324...",
        "...432.32.7.",
        "..432.43.64.",
        "..32.43243..",
        ".32.43232...",
        ".2133232....",
        "0123322.....",
        "012321......",
        ".0110.......",
        "............"
    };

    private static final int[][] LOGO_PULSE_PATH = {
        {9, 1}, {8, 2}, {7, 3}, {6, 4}, {5, 5}, {4, 6}, {3, 7}, {2, 8}, {1, 10}, {0, 10}
    };

    OpticalFiberTheme() {
        super("optical_fiber", "theme.optical_fiber.name", "theme.optical_fiber.unlock", false);
    }

    @Override public int warning() { return 0xffffdf57; }
    @Override public int ink() { return 0xffedf0ff; }
    @Override public int muted() { return 0xff8690c4; }
    @Override public int accent() { return 0xff787de8; }
    @Override public int border() { return 0xd86873c8; }
    @Override public int surface() { return 0xda080a12; }
    @Override public int sidebarSurface() { return 0xe60c0f1c; }
    @Override public int toolbarSurface() { return 0xe80e1222; }
    @Override public int buttonSurface() { return 0xc810131d; }
    @Override public int buttonHover() { return 0xdc191e30; }
    @Override public int tooltipSurface() { return 0xf60b0e1a; }
    @Override public int tooltipBorder() { return 0xff6ce6ff; }

    @Override public int activeFill() { return 0xcc222a4d; }
    @Override public int softHoverFill() { return 0x801f2747; }
    @Override public int rowHoverFill() { return 0x55191e30; }
    @Override public int keyOnFill() { return 0x88242c54; }
    @Override public int tabOnFill() { return 0xd4222c52; }
    @Override public int hoverStroke() { return 0xe86ce6ff; }
    @Override public boolean textShadow() { return true; }
    @Override public boolean isLight() { return false; }
    @Override public boolean replacesLogo() { return true; }

    @Override public int highlight() { return 0xffc4c8ff; }
    @Override public int capHoverStroke() { return 0xff6ce6ff; }
    @Override public int capHoverOverlay() { return 0x2c6ce6ff; }
    @Override public int capUnboundFill() { return 0x8810131d; }
    @Override public int capUnboundStroke() { return 0xb0555c91; }
    @Override public int capUnboundText() { return 0xff6e76a8; }
    @Override public int capBoundFill() { return 0xb8191e30; }
    @Override public int mouseBodyFill() { return 0xe80e1220; }
    @Override public int visualBg() { return 0xf0080a12; }
    @Override public int legendUnbound() { return 0xff6870a0; }

    @Override public int conflictColor(BindingConflict conflict) {
        return switch (conflict) {
            case EXACT -> 0xffff5f7e;
            case TIMING -> 0xffffae57;
            case PARTIAL -> 0xffece2a8;
            case UNKNOWN_SCOPE -> 0xff8ea2d6;
            case NONE -> ink();
        };
    }

    @Override public int[] previewColors() {
        return new int[] { 0xff080a12, 0xff191e30, 0xff787de8, 0xff6ce6ff };
    }

    public static int fiberIridescentRgb(double phase) {
        double p = phase - Math.floor(phase);
        int[] stops = { 0x6ce6ff, 0x787de8, 0xb692ff, 0xc4c8ff, 0x6ce6ff };
        double scaled = p * (stops.length - 1);
        int idx = Math.min(stops.length - 2, (int) Math.floor(scaled));
        double local = scaled - idx;
        return blendRgb(stops[idx], stops[idx + 1], local);
    }

    private static int blendRgb(int c0, int c1, double t) {
        int r = (int) Math.round(((c0 >> 16) & 0xff) * (1.0 - t) + ((c1 >> 16) & 0xff) * t);
        int g = (int) Math.round(((c0 >> 8) & 0xff) * (1.0 - t) + ((c1 >> 8) & 0xff) * t);
        int b = (int) Math.round((c0 & 0xff) * (1.0 - t) + (c1 & 0xff) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static int logoColor(char c) {
        return switch (c) {
            case '0' -> 0xff252b4a;
            case '1' -> 0xff3e467a;
            case '2' -> 0xff555c91;
            case '3' -> 0xff787de8;
            case '4' -> 0xffa5aaff;
            case '5' -> 0xffc4c8ff;
            case '6' -> 0xff6ce6ff;
            case '7' -> 0xffebf9ff;
            default -> 0;
        };
    }

//? if mc >= 26
    @Override public void drawCustomLogo(GuiGraphicsExtractor g, int logoX, int logoY) {
//? else
//?~     @Override public void drawCustomLogo(GuiGraphics g, int logoX, int logoY) {
//? end
        double seconds = System.nanoTime() * 1.0e-9;
        int pulseIdx = (int) Math.floorMod((long) Math.floor(seconds * 5.0), LOGO_PULSE_PATH.length);
        int pr = LOGO_PULSE_PATH[pulseIdx][0];
        int pc = LOGO_PULSE_PATH[pulseIdx][1];
        int pulseHalo = 0xff000000 | fiberIridescentRgb(seconds * 0.45);
        for (int row = 0; row < FIBER_LOGO.length; row++) {
            String line = FIBER_LOGO[row];
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                if (c == '.') continue;
                int argb = logoColor(c);
                if (row == pr && col == pc) {
                    argb = 0xffebf9ff;
                } else if (Math.abs(row - pr) + Math.abs(col - pc) == 1 && (c == '3' || c == '4' || c == '6')) {
                    argb = pulseHalo;
                }
                int px = logoX + col * 2;
                int py = logoY + row * 2;
                g.fill(px, py, px + 2, py + 2, argb);
            }
        }
    }

//? if mc >= 26
    @Override public void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {
//? else
//?~     @Override public void renderBackgroundDecor(GuiGraphics g, int width, int height) {
//? end
        if (width <= 80 || height <= 60) return;
        double seconds = System.nanoTime() * 1.0e-9;
        // 3 graceful dark-tech optical fiber arcs with traveling ice-blue <-> violet pulses
        double[][] strands = {
            { 0.14, 0.86, 0.54, 0.42, 1.00, 0.16, 0.24, 0.00 },
            { 0.10, 0.96, 0.58, 0.58, 1.00, 0.38, 0.19, 0.37 },
            { 0.22, 0.78, 0.62, 0.70, 1.00, 0.64, 0.29, 0.71 }
        };
        int steps = 28;
        for (int s = 0; s < strands.length; s++) {
            double[] st = strands[s];
            double x0 = st[0] * width, y0 = st[1] * height;
            double cx = st[2] * width, cy = st[3] * height;
            double x1 = st[4] * width, y1 = st[5] * height;
            double pulseU = (seconds * st[6] + st[7]) % 1.0;
            int baseRgb = fiberIridescentRgb(seconds * 0.12 + s * 0.31);
            for (int i = 0; i <= steps; i++) {
                double u = i / (double) steps;
                double inv = 1.0 - u;
                int px = (int) Math.round(inv * inv * x0 + 2 * inv * u * cx + u * u * x1);
                int py = (int) Math.round(inv * inv * y0 + 2 * inv * u * cy + u * u * y1);
                double dist = Math.abs(u - pulseU);
                if (dist > 0.5) dist = 1.0 - dist;
                int alpha;
                int rgb = baseRgb;
                if (dist < 0.08) {
                    double k = 1.0 - dist / 0.08;
                    alpha = (int) Math.round(36 + k * 140);
                    rgb = blendRgb(baseRgb, 0x6ce6ff, k);
                    g.fill(px - 1, py - 1, px + 2, py + 2, ((alpha / 2) << 24) | rgb);
                } else {
                    alpha = 26;
                }
                g.fill(px, py, px + 1, py + 1, (alpha << 24) | rgb);
            }
        }
        // Subtle optical terminal nodes
        for (int i = 0; i < 10; i++) {
            double wave = 0.5 + 0.5 * Math.sin(seconds * (1.2 + i * 0.23) + i * 1.9);
            if (wave < 0.35) continue;
            int nx = (int) (((i * 197 + 83) % Math.max(1, width - 32)) + 16);
            int ny = (int) (((i * 131 + 41) % Math.max(1, height - 32)) + 16);
            int a = (int) Math.round((wave - 0.35) / 0.65 * 110);
            int rgb = fiberIridescentRgb(seconds * 0.2 + i * 0.17);
            g.fill(nx, ny, nx + 1, ny + 1, (a << 24) | rgb);
        }
    }

//? if mc >= 26
    @Override public boolean drawSelectedCardFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom) {
//? else
//?~     @Override public boolean drawSelectedCardFill(GuiGraphics g, int left, int top, int right, int bottom) {
//? end
        double seconds = System.nanoTime() * 1.0e-9;
        int w = Math.max(1, right - left);
        int segs = 10;
        for (int s = 0; s < segs; s++) {
            int x0 = left + w * s / segs;
            int x1 = left + w * (s + 1) / segs;
            int rgb = fiberIridescentRgb(seconds * 0.18 + s / (double) segs);
            g.fill(x0, top, x1, bottom, 0x26000000 | rgb);
        }
        return true;
    }

//? if mc >= 26
    @Override public boolean drawControlFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean highlighted, boolean selected) {
//? else
//?~     @Override public boolean drawControlFill(GuiGraphics g, int left, int top, int right, int bottom, boolean highlighted, boolean selected) {
//? end
        if (!highlighted && !selected) return false;
        double seconds = System.nanoTime() * 1.0e-9;
        int rgb = fiberIridescentRgb(seconds * 0.22 + (selected ? 0.15 : 0.0));
        g.fill(left, top, right, bottom, selected ? 0xcc192242 : 0xd0141a32);
        g.fill(left, top, right, top + 1, (selected ? 0x60000000 : 0x38000000) | rgb);
        return true;
    }

//? if mc >= 26
    @Override public boolean drawInputFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean focused) {
//? else
//?~     @Override public boolean drawInputFill(GuiGraphics g, int left, int top, int right, int bottom, boolean focused) {
//? end
        g.fill(left, top, right, bottom, focused ? 0xf20b0f1e : 0xe4080a12);
        if (focused) {
            double seconds = System.nanoTime() * 1.0e-9;
            int rgb = fiberIridescentRgb(seconds * 0.25);
            g.fill(left, bottom - 1, right, bottom, 0xaa000000 | rgb);
        }
        return true;
    }
}
