// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.core.BindingConflict;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

final class ErbiumThemes {
    static final ErbiumTheme ERBIUM = new ErbiumDefaultTheme();
    static final ErbiumTheme CHRISTMAS_2026 = new Christmas2026Theme();
    static final ErbiumTheme ER2O3 = new Er2O3Theme();

    private static final List<ErbiumTheme> ALL = List.of(ERBIUM, CHRISTMAS_2026, ER2O3);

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

    private static final class Er2O3Theme extends ErbiumTheme {
        // 12x12 conical Er2O3 pastel-pink powder pile (rendered at 2x2 per pixel = 24x24)
        private static final String[] POWDER_LOGO = {
            ".....23.....",
            "....1342....",
            "...145431...",
            "..13554321..",
            ".1245434210.",
            "124543231210",
            "134454212310",
            "013432123200",
            ".0123312100.",
            "..00112110..",
            "....0000....",
            "............"
        };

        Er2O3Theme() {
            super("er2o3", "theme.er2o3.name", "theme.er2o3.unlock", false);
        }

        @Override int warning() { return 0xffb06200; }
        @Override int ink() { return 0xff492b3c; }
        @Override int muted() { return 0xff7f526c; }
        @Override int accent() { return 0xffc83d7b; }
        @Override int border() { return 0xb0e2b5cf; }
        @Override int surface() { return 0xc8f8edf3; }
        @Override int sidebarSurface() { return 0xdcf3dce8; }
        @Override int toolbarSurface() { return 0xe0f8edf3; }
        @Override int buttonSurface() { return 0xd6fbf3f7; }
        @Override int buttonHover() { return 0xe6f3dce8; }
        @Override int tooltipSurface() { return 0xf4fbf4f8; }
        @Override int tooltipBorder() { return 0xffc83d7b; }

        @Override int activeFill() { return 0xccf3dce8; }
        @Override int softHoverFill() { return 0x70e5cff4; }
        @Override int rowHoverFill() { return 0x4ce5cff4; }
        @Override int keyOnFill() { return 0x90f3dce8; }
        @Override int tabOnFill() { return 0xe2f3dce8; }
        @Override int hoverStroke() { return 0xe8c83d7b; }
        @Override boolean textShadow() { return false; }
        @Override boolean isLight() { return true; }
        @Override boolean replacesLogo() { return true; }

        @Override int highlight() { return 0xff9f2760; }
        @Override int capHoverStroke() { return 0xffc83d7b; }
        @Override int capHoverOverlay() { return 0x32e5cff4; }
        @Override int capUnboundFill() { return 0x99f1e2eb; }
        @Override int capUnboundStroke() { return 0xa8cfa5be; }
        @Override int capUnboundText() { return 0xff7d536b; }
        @Override int capBoundFill() { return 0xeefcf6fa; }
        @Override int mouseBodyFill() { return 0xe6f4e6ef; }
        @Override int visualBg() { return 0xedf8edf3; }
        @Override int legendUnbound() { return 0xff9b718a; }

        @Override int conflictColor(BindingConflict conflict) {
            return switch (conflict) {
                case EXACT -> 0xffc62848;
                case TIMING -> 0xffbd5c00;
                case PARTIAL -> 0xff946b00;
                case UNKNOWN_SCOPE -> 0xff5a6684;
                case NONE -> ink();
            };
        }

        @Override int[] previewColors() {
            return new int[] { 0xfff8edf3, 0xffc83d7b, 0xfff3dce8, 0xffe5cff4 };
        }

        @Override Component searchPlaceholder(ClientErbium client, int seed) {
            String name = client != null ? client.contributorGithubUsername() : null;
            if (name == null || name.isBlank()) {
                var user = Minecraft.getInstance().getUser();
                name = user != null ? user.getName() : "Contributor";
            }
            int idx = Math.floorMod(seed, 3);
            return switch (idx) {
                case 0 -> Translations.label("theme.er2o3.search.0", name);
                case 1 -> Translations.label("theme.er2o3.search.1", name);
                default -> Translations.label("theme.er2o3.search.2");
            };
        }

        private static int powderColor(char c) {
            return switch (c) {
                case '0' -> 0xff8c5a63; // muted mineral rose-brown outline
                case '1' -> 0xffba7d87; // shaded warm rose
                case '2' -> 0xffd99aa5; // dusty chalky rose
                case '3' -> 0xfff0b8c2; // real Er2O3 soft rose-pink
                case '4' -> 0xfff9d4db; // pale powdery blush
                case '5' -> 0xfffff0f3; // creamy rose-white highlight
                default -> 0;
            };
        }

        private static int blendRgb(int c0, int c1, double t) {
            int r = (int) Math.round(((c0 >> 16) & 0xff) * (1.0 - t) + ((c1 >> 16) & 0xff) * t);
            int g = (int) Math.round(((c0 >> 8) & 0xff) * (1.0 - t) + ((c1 >> 8) & 0xff) * t);
            int b = (int) Math.round((c0 & 0xff) * (1.0 - t) + (c1 & 0xff) * t);
            return (r << 16) | (g << 8) | b;
        }

        private static double hash01(long seed) {
            long x = seed * 0x9e3779b97f4a7c15L;
            x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
            x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
            x = x ^ (x >>> 31);
            return ((x >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
        }

//? if mc >= 26
        private static void fillHorizontalGradient3(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                                    int c0, int c1, int c2, int alpha) {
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

        private static void fillVerticalGradient2(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                                  int cTop, int cBottom, int alpha) {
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

        private static void fillTopRightDiagonalWash(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                                     int rgb, int maxAlpha) {
            int w = right - left;
            int h = bottom - top;
            if (w <= 2 || h <= 2) return;
            int spanW = Math.max(6, (int) Math.round(w * 0.62));
            for (int dy = 0; dy < h; dy++) {
                double ny = dy / (double) Math.max(1, h - 1);
                int rowW = (int) Math.round(spanW * (1.0 - ny * 0.85));
                if (rowW <= 0) continue;
                int rowStart = Math.max(left, right - rowW);
                int layers = 3;
                for (int l = 0; l < layers; l++) {
                    int x0 = rowStart + rowW * l / layers;
                    int x1 = rowStart + rowW * (l + 1) / layers;
                    if (x1 <= x0) continue;
                    double strength = ((l + 0.6) / layers) * (1.0 - ny * 0.55);
                    int a = Math.max(0, Math.min(255, (int) Math.round(maxAlpha * strength)));
                    if (a > 4) g.fill(x0, top + dy, x1, top + dy + 1, (a << 24) | rgb);
                }
            }
        }

        @Override boolean drawSelectedCardFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom) {
            return drawControlFill(g, left, top, right, bottom, false, true);
        }

        @Override boolean drawControlFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                          boolean highlighted, boolean selected) {
            int w = right - left;
            boolean compact = w <= 96;
            if (selected) {
                if (compact) {
                    fillVerticalGradient2(g, left, top, right, bottom, 0xf6dfec, 0xefd0e2, 0xe8000000);
                    fillTopRightDiagonalWash(g, left, top, right, bottom, 0xd8b8f2, 165);
                } else {
                    fillHorizontalGradient3(g, left, top, right, bottom, 0xf0cde0, 0xf8eaf2, 0xe1c7f4, 0xe8000000);
                }
                if (bottom - top > 3) {
                    g.fill(left, top + 1, right, top + 2, 0x70ffffff);
                    g.fill(left, bottom - 2, right, bottom - 1, 0x24c83d7b);
                }
            } else if (highlighted) {
                if (compact) {
                    fillVerticalGradient2(g, left, top, right, bottom, 0xf9eaf2, 0xf3dce8, 0xe4000000);
                    fillTopRightDiagonalWash(g, left, top, right, bottom, 0xe2cbf5, 120);
                } else {
                    fillHorizontalGradient3(g, left, top, right, bottom, 0xf5dce9, 0xf9eff5, 0xebd9f5, 0xe4000000);
                }
                if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x62ffffff);
            } else {
                fillVerticalGradient2(g, left, top, right, bottom, 0xfbf1f6, 0xf2dfe9, 0xdc000000);
                if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x52fff9fc);
            }
            return true;
        }

        @Override boolean drawInputFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean focused) {
            if (focused) {
                fillHorizontalGradient3(g, left, top, right, bottom, 0xf5e2ed, 0xfcf5f9, 0xefe2f7, 0xec000000);
                if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x1ea84a7c);
            } else {
                fillVerticalGradient2(g, left, top, right, bottom, 0xf3e2ec, 0xfbf4f8, 0xe2000000);
                if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x229b607e);
            }
            return true;
        }

        @Override void drawCustomLogo(GuiGraphicsExtractor g, int logoX, int logoY) {
            double seconds = System.nanoTime() * 1.0e-9;
            double cycle = seconds % 4.6;
            int sheenDiag = cycle < 0.75 ? (int) Math.round((cycle / 0.75) * 26.0) - 3 : -100;
            for (int row = 0; row < POWDER_LOGO.length; row++) {
                String line = POWDER_LOGO[row];
                for (int col = 0; col < line.length(); col++) {
                    int color = powderColor(line.charAt(col));
                    if (color == 0) continue;
                    int px = logoX + col * 2;
                    int py = logoY + 1 + row * 2;
                    g.fill(px, py, px + 2, py + 2, color);
                    int dist = Math.abs((col + row) - sheenDiag);
                    if (dist == 0) g.fill(px, py, px + 2, py + 2, 0x88fff8fc);
                    else if (dist == 1) g.fill(px, py, px + 2, py + 2, 0x40f8edf3);
                }
            }
        }

        @Override void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {
            if (width <= 0 || height <= 0) return;
            double seconds = System.nanoTime() * 1.0e-9;
            int[] palette = { 0xf8edf3, 0xf3dce8, 0xe5cff4 };
            // Sparse gently drifting pearl light motes
            for (int i = 0; i < 16; i++) {
                double speed = 6.0 + (i % 4) * 2.5;
                double y = (height - ((seconds * speed + i * 47.3) % (height + 16))) - 8;
                double baseX = ((i * 97 + 31) % Math.max(1, width));
                double x = baseX + Math.sin(seconds * (0.5 + (i % 3) * 0.18) + i) * 9.0;
                double twinkle = 0.4 + 0.6 * Math.sin(seconds * (1.2 + (i % 3) * 0.4) + i * 1.3);
                int alpha = Math.max(28, Math.min(150, (int) Math.round(twinkle * 135))) << 24;
                int rgb = palette[i % palette.length];
                int ix = (int) Math.round(x);
                int iy = (int) Math.round(y);
                int size = (i % 5 == 0) ? 2 : 1;
                g.fill(ix, iy, ix + size, iy + size, alpha | rgb);
            }
            // Occasional 4-point star sparkles
            for (int i = 0; i < 6; i++) {
                double wave = Math.sin(seconds * (1.15 + i * 0.23) + i * 2.1);
                if (wave <= 0.45) continue;
                double intensity = (wave - 0.45) / 0.55;
                int coreA = Math.min(220, (int) Math.round(intensity * 210)) << 24;
                int armA = Math.min(150, (int) Math.round(intensity * 135)) << 24;
                int sx = 16 + ((i * 137 + 43) % Math.max(16, width - 32));
                int sy = 20 + ((i * 89 + 29) % Math.max(16, height - 40));
                int armRgb = (i % 2 == 0) ? 0xf3dce8 : 0xe5cff4;
                g.fill(sx, sy, sx + 1, sy + 1, coreA | 0xffffff);
                g.fill(sx - 1, sy, sx, sy + 1, armA | armRgb);
                g.fill(sx + 1, sy, sx + 2, sy + 1, armA | armRgb);
                g.fill(sx, sy - 1, sx + 1, sy, armA | armRgb);
                g.fill(sx, sy + 1, sx + 1, sy + 2, armA | armRgb);
                if (intensity > 0.65) {
                    int tipA = (armA >>> 1) & 0xff000000;
                    g.fill(sx - 2, sy, sx - 1, sy + 1, tipA | armRgb);
                    g.fill(sx + 2, sy, sx + 3, sy + 1, tipA | armRgb);
                    g.fill(sx, sy - 2, sx + 1, sy - 1, tipA | armRgb);
                    g.fill(sx, sy + 2, sx + 1, sy + 3, tipA | armRgb);
                }
            }
            // Occasional random shooting stars gliding diagonally across the background
            double[] meteorPeriods = { 5.8, 8.3 };
            for (int slot = 0; slot < meteorPeriods.length; slot++) {
                double period = meteorPeriods[slot];
                double shifted = seconds + slot * 3.1;
                long epoch = (long) Math.floor(shifted / period);
                double local = shifted - epoch * period;
                long key = epoch * 31L + slot * 131L + 17L;
                if (hash01(key) > 0.68) continue;
                double duration = 0.72 + hash01(key + 1) * 0.42;
                double delay = 0.4 + hash01(key + 2) * Math.max(0.2, period - duration - 0.8);
                if (local < delay || local > delay + duration) continue;
                double progress = (local - delay) / duration;
                double fade = Math.sin(progress * Math.PI);
                boolean goLeft = hash01(key + 3) < 0.72;
                double startX = goLeft
                    ? width * (0.28 + hash01(key + 4) * 0.68)
                    : width * (0.04 + hash01(key + 4) * 0.62);
                double startY = height * (0.04 + hash01(key + 5) * 0.44);
                double angle = Math.toRadians(22.0 + hash01(key + 6) * 20.0);
                double travel = Math.min(width, height) * (0.28 + hash01(key + 7) * 0.24);
                double dirX = (goLeft ? -1.0 : 1.0) * Math.cos(angle);
                double dirY = Math.sin(angle);
                double headX = startX + dirX * travel * progress;
                double headY = startY + dirY * travel * progress;
                int tailMidRgb = (hash01(key + 8) < 0.5) ? 0xd96ba0 : 0xb282e8;
                int tailEndRgb = (hash01(key + 8) < 0.5) ? 0xf3dce8 : 0xe5cff4;
                int tailSteps = 22;
                double tailLen = 28.0 + hash01(key + 9) * 18.0;
                for (int k = tailSteps; k >= 1; k--) {
                    double frac = k / (double) tailSteps;
                    double falloff = Math.pow(1.0 - frac, 1.65) * fade;
                    int a = (int) Math.round(falloff * 185);
                    if (a < 10) continue;
                    int tx = (int) Math.round(headX - dirX * tailLen * frac);
                    int ty = (int) Math.round(headY - dirY * tailLen * frac);
                    int rgb = frac < 0.45
                        ? blendRgb(0xfff7fb, tailMidRgb, frac / 0.45)
                        : blendRgb(tailMidRgb, tailEndRgb, (frac - 0.45) / 0.55);
                    int size = frac < 0.22 ? 2 : 1;
                    g.fill(tx, ty, tx + size, ty + size, (a << 24) | rgb);
                }
                int hx = (int) Math.round(headX);
                int hy = (int) Math.round(headY);
                int headA = Math.min(245, (int) Math.round(fade * 240)) << 24;
                int glowA = Math.min(165, (int) Math.round(fade * 155)) << 24;
                g.fill(hx, hy, hx + 2, hy + 2, headA | 0xffffff);
                g.fill(hx - 1, hy, hx, hy + 1, glowA | tailMidRgb);
                g.fill(hx + 2, hy, hx + 3, hy + 1, glowA | tailMidRgb);
                g.fill(hx, hy - 1, hx + 1, hy, glowA | tailMidRgb);
                g.fill(hx, hy + 2, hx + 1, hy + 3, glowA | tailMidRgb);
            }
        }
//? else
//?~         private static void fillHorizontalGradient3(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                                     int c0, int c1, int c2, int alpha) {
//?~             int w = right - left;
//?~             if (w <= 0 || bottom <= top) return;
//?~             int segs = Math.min(32, Math.max(12, w / 5));
//?~             for (int s = 0; s < segs; s++) {
//?~                 int x0 = left + w * s / segs;
//?~                 int x1 = left + w * (s + 1) / segs;
//?~                 double t = s / (double) (segs - 1);
//?~                 int rgb = t < 0.5
//?~                     ? blendRgb(c0, c1, t * 2.0)
//?~                     : blendRgb(c1, c2, (t - 0.5) * 2.0);
//?~                 g.fill(x0, top, x1, bottom, alpha | rgb);
//?~             }
//?~         }
//?~
//?~         private static void fillVerticalGradient2(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                                   int cTop, int cBottom, int alpha) {
//?~             int h = bottom - top;
//?~             if (h <= 0 || right <= left) return;
//?~             int segs = Math.min(12, Math.max(4, h / 2));
//?~             for (int s = 0; s < segs; s++) {
//?~                 int y0 = top + h * s / segs;
//?~                 int y1 = top + h * (s + 1) / segs;
//?~                 double t = s / (double) (segs - 1);
//?~                 g.fill(left, y0, right, y1, alpha | blendRgb(cTop, cBottom, t));
//?~             }
//?~         }
//?~
//?~         private static void fillTopRightDiagonalWash(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                                      int rgb, int maxAlpha) {
//?~             int w = right - left;
//?~             int h = bottom - top;
//?~             if (w <= 2 || h <= 2) return;
//?~             int spanW = Math.max(6, (int) Math.round(w * 0.62));
//?~             for (int dy = 0; dy < h; dy++) {
//?~                 double ny = dy / (double) Math.max(1, h - 1);
//?~                 int rowW = (int) Math.round(spanW * (1.0 - ny * 0.85));
//?~                 if (rowW <= 0) continue;
//?~                 int rowStart = Math.max(left, right - rowW);
//?~                 int layers = 3;
//?~                 for (int l = 0; l < layers; l++) {
//?~                     int x0 = rowStart + rowW * l / layers;
//?~                     int x1 = rowStart + rowW * (l + 1) / layers;
//?~                     if (x1 <= x0) continue;
//?~                     double strength = ((l + 0.6) / layers) * (1.0 - ny * 0.55);
//?~                     int a = Math.max(0, Math.min(255, (int) Math.round(maxAlpha * strength)));
//?~                     if (a > 4) g.fill(x0, top + dy, x1, top + dy + 1, (a << 24) | rgb);
//?~                 }
//?~             }
//?~         }
//?~
//?~         @Override boolean drawSelectedCardFill(GuiGraphics g, int left, int top, int right, int bottom) {
//?~             return drawControlFill(g, left, top, right, bottom, false, true);
//?~         }
//?~
//?~         @Override boolean drawControlFill(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                           boolean highlighted, boolean selected) {
//?~             int w = right - left;
//?~             boolean compact = w <= 96;
//?~             if (selected) {
//?~                 if (compact) {
//?~                     fillVerticalGradient2(g, left, top, right, bottom, 0xf6dfec, 0xefd0e2, 0xe8000000);
//?~                     fillTopRightDiagonalWash(g, left, top, right, bottom, 0xd8b8f2, 165);
//?~                 } else {
//?~                     fillHorizontalGradient3(g, left, top, right, bottom, 0xf0cde0, 0xf8eaf2, 0xe1c7f4, 0xe8000000);
//?~                 }
//?~                 if (bottom - top > 3) {
//?~                     g.fill(left, top + 1, right, top + 2, 0x70ffffff);
//?~                     g.fill(left, bottom - 2, right, bottom - 1, 0x24c83d7b);
//?~                 }
//?~             } else if (highlighted) {
//?~                 if (compact) {
//?~                     fillVerticalGradient2(g, left, top, right, bottom, 0xf9eaf2, 0xf3dce8, 0xe4000000);
//?~                     fillTopRightDiagonalWash(g, left, top, right, bottom, 0xe2cbf5, 120);
//?~                 } else {
//?~                     fillHorizontalGradient3(g, left, top, right, bottom, 0xf5dce9, 0xf9eff5, 0xebd9f5, 0xe4000000);
//?~                 }
//?~                 if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x62ffffff);
//?~             } else {
//?~                 fillVerticalGradient2(g, left, top, right, bottom, 0xfbf1f6, 0xf2dfe9, 0xdc000000);
//?~                 if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x52fff9fc);
//?~             }
//?~             return true;
//?~         }
//?~
//?~         @Override boolean drawInputFill(GuiGraphics g, int left, int top, int right, int bottom, boolean focused) {
//?~             if (focused) {
//?~                 fillHorizontalGradient3(g, left, top, right, bottom, 0xf5e2ed, 0xfcf5f9, 0xefe2f7, 0xec000000);
//?~                 if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x1ea84a7c);
//?~             } else {
//?~                 fillVerticalGradient2(g, left, top, right, bottom, 0xf3e2ec, 0xfbf4f8, 0xe2000000);
//?~                 if (bottom - top > 2) g.fill(left, top + 1, right, top + 2, 0x229b607e);
//?~             }
//?~             return true;
//?~         }
//?~
//?~         @Override void drawCustomLogo(GuiGraphics g, int logoX, int logoY) {
//?~             double seconds = System.nanoTime() * 1.0e-9;
//?~             double cycle = seconds % 4.6;
//?~             int sheenDiag = cycle < 0.75 ? (int) Math.round((cycle / 0.75) * 26.0) - 3 : -100;
//?~             for (int row = 0; row < POWDER_LOGO.length; row++) {
//?~                 String line = POWDER_LOGO[row];
//?~                 for (int col = 0; col < line.length(); col++) {
//?~                     int color = powderColor(line.charAt(col));
//?~                     if (color == 0) continue;
//?~                     int px = logoX + col * 2;
//?~                     int py = logoY + 1 + row * 2;
//?~                     g.fill(px, py, px + 2, py + 2, color);
//?~                     int dist = Math.abs((col + row) - sheenDiag);
//?~                     if (dist == 0) g.fill(px, py, px + 2, py + 2, 0x88fff8fc);
//?~                     else if (dist == 1) g.fill(px, py, px + 2, py + 2, 0x40f8edf3);
//?~                 }
//?~             }
//?~         }
//?~
//?~         @Override void renderBackgroundDecor(GuiGraphics g, int width, int height) {
//?~             if (width <= 0 || height <= 0) return;
//?~             double seconds = System.nanoTime() * 1.0e-9;
//?~             int[] palette = { 0xf8edf3, 0xf3dce8, 0xe5cff4 };
//?~             for (int i = 0; i < 16; i++) {
//?~                 double speed = 6.0 + (i % 4) * 2.5;
//?~                 double y = (height - ((seconds * speed + i * 47.3) % (height + 16))) - 8;
//?~                 double baseX = ((i * 97 + 31) % Math.max(1, width));
//?~                 double x = baseX + Math.sin(seconds * (0.5 + (i % 3) * 0.18) + i) * 9.0;
//?~                 double twinkle = 0.4 + 0.6 * Math.sin(seconds * (1.2 + (i % 3) * 0.4) + i * 1.3);
//?~                 int alpha = Math.max(28, Math.min(150, (int) Math.round(twinkle * 135))) << 24;
//?~                 int rgb = palette[i % palette.length];
//?~                 int ix = (int) Math.round(x);
//?~                 int iy = (int) Math.round(y);
//?~                 int size = (i % 5 == 0) ? 2 : 1;
//?~                 g.fill(ix, iy, ix + size, iy + size, alpha | rgb);
//?~             }
//?~             for (int i = 0; i < 6; i++) {
//?~                 double wave = Math.sin(seconds * (1.15 + i * 0.23) + i * 2.1);
//?~                 if (wave <= 0.45) continue;
//?~                 double intensity = (wave - 0.45) / 0.55;
//?~                 int coreA = Math.min(220, (int) Math.round(intensity * 210)) << 24;
//?~                 int armA = Math.min(150, (int) Math.round(intensity * 135)) << 24;
//?~                 int sx = 16 + ((i * 137 + 43) % Math.max(16, width - 32));
//?~                 int sy = 20 + ((i * 89 + 29) % Math.max(16, height - 40));
//?~                 int armRgb = (i % 2 == 0) ? 0xf3dce8 : 0xe5cff4;
//?~                 g.fill(sx, sy, sx + 1, sy + 1, coreA | 0xffffff);
//?~                 g.fill(sx - 1, sy, sx, sy + 1, armA | armRgb);
//?~                 g.fill(sx + 1, sy, sx + 2, sy + 1, armA | armRgb);
//?~                 g.fill(sx, sy - 1, sx + 1, sy, armA | armRgb);
//?~                 g.fill(sx, sy + 1, sx + 1, sy + 2, armA | armRgb);
//?~                 if (intensity > 0.65) {
//?~                     int tipA = (armA >>> 1) & 0xff000000;
//?~                     g.fill(sx - 2, sy, sx - 1, sy + 1, tipA | armRgb);
//?~                     g.fill(sx + 2, sy, sx + 3, sy + 1, tipA | armRgb);
//?~                     g.fill(sx, sy - 2, sx + 1, sy - 1, tipA | armRgb);
//?~                     g.fill(sx, sy + 2, sx + 1, sy + 3, tipA | armRgb);
//?~                 }
//?~             }
//?~             double[] meteorPeriods = { 5.8, 8.3 };
//?~             for (int slot = 0; slot < meteorPeriods.length; slot++) {
//?~                 double period = meteorPeriods[slot];
//?~                 double shifted = seconds + slot * 3.1;
//?~                 long epoch = (long) Math.floor(shifted / period);
//?~                 double local = shifted - epoch * period;
//?~                 long key = epoch * 31L + slot * 131L + 17L;
//?~                 if (hash01(key) > 0.68) continue;
//?~                 double duration = 0.72 + hash01(key + 1) * 0.42;
//?~                 double delay = 0.4 + hash01(key + 2) * Math.max(0.2, period - duration - 0.8);
//?~                 if (local < delay || local > delay + duration) continue;
//?~                 double progress = (local - delay) / duration;
//?~                 double fade = Math.sin(progress * Math.PI);
//?~                 boolean goLeft = hash01(key + 3) < 0.72;
//?~                 double startX = goLeft
//?~                     ? width * (0.28 + hash01(key + 4) * 0.68)
//?~                     : width * (0.04 + hash01(key + 4) * 0.62);
//?~                 double startY = height * (0.04 + hash01(key + 5) * 0.44);
//?~                 double angle = Math.toRadians(22.0 + hash01(key + 6) * 20.0);
//?~                 double travel = Math.min(width, height) * (0.28 + hash01(key + 7) * 0.24);
//?~                 double dirX = (goLeft ? -1.0 : 1.0) * Math.cos(angle);
//?~                 double dirY = Math.sin(angle);
//?~                 double headX = startX + dirX * travel * progress;
//?~                 double headY = startY + dirY * travel * progress;
//?~                 int tailMidRgb = (hash01(key + 8) < 0.5) ? 0xd96ba0 : 0xb282e8;
//?~                 int tailEndRgb = (hash01(key + 8) < 0.5) ? 0xf3dce8 : 0xe5cff4;
//?~                 int tailSteps = 22;
//?~                 double tailLen = 28.0 + hash01(key + 9) * 18.0;
//?~                 for (int k = tailSteps; k >= 1; k--) {
//?~                     double frac = k / (double) tailSteps;
//?~                     double falloff = Math.pow(1.0 - frac, 1.65) * fade;
//?~                     int a = (int) Math.round(falloff * 185);
//?~                     if (a < 10) continue;
//?~                     int tx = (int) Math.round(headX - dirX * tailLen * frac);
//?~                     int ty = (int) Math.round(headY - dirY * tailLen * frac);
//?~                     int rgb = frac < 0.45
//?~                         ? blendRgb(0xfff7fb, tailMidRgb, frac / 0.45)
//?~                         : blendRgb(tailMidRgb, tailEndRgb, (frac - 0.45) / 0.55);
//?~                     int size = frac < 0.22 ? 2 : 1;
//?~                     g.fill(tx, ty, tx + size, ty + size, (a << 24) | rgb);
//?~                 }
//?~                 int hx = (int) Math.round(headX);
//?~                 int hy = (int) Math.round(headY);
//?~                 int headA = Math.min(245, (int) Math.round(fade * 240)) << 24;
//?~                 int glowA = Math.min(165, (int) Math.round(fade * 155)) << 24;
//?~                 g.fill(hx, hy, hx + 2, hy + 2, headA | 0xffffff);
//?~                 g.fill(hx - 1, hy, hx, hy + 1, glowA | tailMidRgb);
//?~                 g.fill(hx + 2, hy, hx + 3, hy + 1, glowA | tailMidRgb);
//?~                 g.fill(hx, hy - 1, hx + 1, hy, glowA | tailMidRgb);
//?~                 g.fill(hx, hy + 2, hx + 1, hy + 3, glowA | tailMidRgb);
//?~             }
//?~         }
//? end
    }
}
