// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

import io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.FestivalOverride;
import io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Palette;
import io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Period;
import io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Season;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

public final class NewYear2027Festival implements FestivalOverride {
    public static final String ID = "new_year_2027";
    public static final NewYear2027Festival INSTANCE = new NewYear2027Festival();

    private static final Map<Period, Palette> PALETTES = new EnumMap<>(Period.class);

    static {
        // 黎明 · 岁初拂晓 (05:00 - 07:00): plum-indigo zenith -> warm rose-cinnabar horizon + first gold light
        PALETTES.put(Period.DAWN, new Palette(
            0x181326, 0x2a1b30, 0x4f2834, 0xf6c46d, 0x110c19,
            0x1b1320, 0x150f1a, 0xfbf3ec, 0xc9b0b8, 0xf5be69, 0x724b5d, 0x4a2939, 0x331d29
        ));
        // 清晨 · 元日晴光 (07:00 - 11:00): airy festive dawn-sky with warm cinnabar & champagne gold
        PALETTES.put(Period.MORNING, new Palette(
            0x241721, 0x3a2029, 0x623131, 0xffd785, 0x180f16,
            0x22161d, 0x1b1117, 0xfdf5ec, 0xd4b6b2, 0xf7c36a, 0x805152, 0x542c30, 0x3a1f24
        ));
        // 白昼 · 岁启新阳 (11:00 - 16:00): sunlit auspicious garnet-amber dark glass, crisp & bright
        PALETTES.put(Period.DAYTIME, new Palette(
            0x2c191f, 0x442426, 0x6e372c, 0xffe199, 0x1e1114,
            0x27191d, 0x1f1417, 0xfff8ef, 0xd9bdb2, 0xf9cb72, 0x8a594d, 0x5c332c, 0x402420
        ));
        // 黄昏 · 华灯初上 (16:00 - 19:00): crimson-violet twilight -> molten lantern amber horizon
        PALETTES.put(Period.SUNSET, new Palette(
            0x1e1226, 0x381d2c, 0x6c2f26, 0xffae54, 0x150d1a,
            0x20141e, 0x180f17, 0xfdf2ea, 0xd1b0b4, 0xff9f57, 0x7e4c54, 0x532a32, 0x391e26
        ));
        // 夜晚 · 礼花迎岁 (19:00 - 23:00): deep midnight indigo sky + champagne-gold fireworks accents
        PALETTES.put(Period.NIGHT, new Palette(
            0x0b1124, 0x121b38, 0x1d274c, 0xffd573, 0x070b18,
            0x101628, 0x0c1120, 0xf4f6fc, 0x9aa8cc, 0xf6c558, 0x3f4e78, 0x253257, 0x1a2340
        ));
        // 深夜 · 守岁星宵 (23:00 - 05:00): serene cosmic indigo-violet + quiet warm starlight embers
        PALETTES.put(Period.MIDNIGHT, new Palette(
            0x080c1b, 0x0f142b, 0x181c38, 0xe8c47a, 0x050812,
            0x0d1020, 0x090c18, 0xf0f2fa, 0x949ec0, 0xe4b65c, 0x394168, 0x212747, 0x171c36
        ));
    }

    private static final int FIREWORK_SLOTS = 11;
    private static final float[] FW_X = { 0.09f, 0.18f, 0.27f, 0.36f, 0.46f, 0.54f, 0.63f, 0.72f, 0.80f, 0.88f, 0.94f };
    private static final float[] FW_Y = { 0.26f, 0.17f, 0.33f, 0.21f, 0.15f, 0.30f, 0.19f, 0.35f, 0.22f, 0.28f, 0.16f };
    private static final float[] FW_CYCLE = { 4.8f, 5.7f, 5.1f, 6.2f, 4.9f, 5.9f, 5.3f, 6.5f, 5.0f, 5.6f, 6.1f };
    private static final float[] FW_OFFSET = { 0.3f, 1.8f, 3.2f, 0.9f, 2.5f, 4.1f, 1.3f, 3.7f, 2.1f, 4.6f, 0.6f };
    private static final int[] FW_COLORS = { 0xffd573, 0xff8c7a, 0xffe8a8, 0xf5a8c8, 0xffb85c, 0x9ed2ff };
    private static final int[] FW_INNER_COLORS = { 0xfff4cf, 0xffd573, 0xff9e80, 0xffe6a8, 0xfff0d4, 0xffd573 };

    private static final int MOTE_COUNT = 26;
    private static final float[] MX = new float[MOTE_COUNT];
    private static final float[] MY = new float[MOTE_COUNT];
    private static final float[] MSPEED = new float[MOTE_COUNT];
    private static final float[] MPHASE = new float[MOTE_COUNT];

    static {
        long seed = 0x2027_0101_E4B1L;
        for (int i = 0; i < MOTE_COUNT; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            MX[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            MY[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            MSPEED[i] = 0.55f + (((seed >>> 16) & 0xffff) / 65536f) * 0.65f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            MPHASE[i] = (((seed >>> 16) & 0xffff) / 65536f) * (float) (Math.PI * 2.0);
        }
    }

    private NewYear2027Festival() {}

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Component label() {
        return Component.translatable("erbium.theme.festival.new_year_2027.label");
    }

    @Override
    public boolean matches(LocalDateTime now) {
        return true;
    }

    @Override
    public Component titleSuffix(Period period, LocalDateTime now) {
        Period p = period == null ? Period.DAYTIME : period;
        return Component.translatable("erbium.theme.festival.new_year_2027." + p.key());
    }

    @Override
    public Palette palette(Period period, Season season) {
        return PALETTES.get(period == null ? Period.DAYTIME : period);
    }

    @Override
//? if mc >= 26
    public void renderBackground(GuiGraphicsExtractor g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) {
//? else
//?~     public void renderBackground(GuiGraphics g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) {
//? end
        // 1. Warm distant horizon lantern lights at sunset & evening (16:00 - 23:30)
        float duskWeight = gaussian(hourOfDay, 18.2f, 2.2f) * 0.85f
            + (hourOfDay >= 19.0f && hourOfDay <= 23.5f ? 0.45f : 0f);
        duskWeight = clamp01(duskWeight);
        if (duskWeight > 0.05f) {
            int baseY = height - Math.max(12, height / 14);
            for (int i = 0; i < 14; i++) {
                float u = (i + 0.5f) / 14f;
                int lx = Math.round(width * (0.04f + 0.92f * u));
                int ly = baseY + (i % 3) * 3 - 2;
                float twinkle = 0.65f + 0.35f * (float) Math.sin(realTime * (1.2f + (i % 4) * 0.35f) + i * 1.9f);
                int coreA = Math.round(0x4a * duskWeight * twinkle);
                int haloA = Math.round(0x16 * duskWeight * twinkle);
                int lanternRgb = (i % 3 == 0) ? 0xff9466 : 0xffca6b;
                if (haloA > 1) g.fill(lx - 2, ly - 1, lx + 3, ly + 2, argb(haloA, lanternRgb));
                if (coreA > 2) g.fill(lx, ly, lx + 1, ly + 1, argb(coreA, 0xffe8a6));
            }
        }

        // 2. Festive distant pixel fireworks during night & midnight (18:30 - 05:30)
        // Livelier during peak Night (19:00-23:30), calmer during deep Midnight (00:30-04:30)
        float nightWeight = smoothstep((-sunHeight - 0.02f) / 0.35f);
        if (nightWeight <= 0.04f) return;
        boolean deepMidnight = hourOfDay >= 0.5f && hourOfDay <= 4.5f;
        int activeSlots = deepMidnight ? 7 : FIREWORK_SLOTS;

        for (int i = 0; i < activeSlots; i++) {
            float cycle = FW_CYCLE[i];
            float local = (realTime + FW_OFFSET[i]) % cycle;
            int burstIndex = (int) ((realTime + FW_OFFSET[i]) / cycle);
            float jitterX = (((burstIndex * 37 + i * 19) & 31) / 31f - 0.5f) * 0.10f;
            float jitterY = (((burstIndex * 23 + i * 13) & 15) / 15f - 0.5f) * 0.09f;
            int cx = Math.round(width * clamp01(FW_X[i] + jitterX));
            int cy = Math.round(height * clamp01(FW_Y[i] + jitterY));
            int colorIdx = (burstIndex + i) % FW_COLORS.length;
            int color = FW_COLORS[colorIdx];
            int innerColor = FW_INNER_COLORS[colorIdx];

            if (local < 0.72f) {
                // Rising golden spark with soft tail
                float rise = local / 0.72f;
                int ry = Math.round(height * 0.82f - (height * 0.82f - cy) * smoothstep(rise));
                int a = Math.round(0x36 * nightWeight * (0.4f + 0.6f * rise));
                if (a > 2) {
                    g.fill(cx, ry, cx + 1, ry + 2, argb(a, 0xfff0be));
                    g.fill(cx, ry + 2, cx + 1, ry + 6, argb(a / 2, color));
                    g.fill(cx, ry + 6, cx + 1, ry + 9, argb(a / 4, color));
                }
            } else if (local < 2.92f) {
                // Blooming double-ring pixel firework burst
                float bloom = (local - 0.72f) / 2.20f;
                float expand = 1f - (1f - bloom) * (1f - bloom);
                float fade = bloom < 0.22f ? (bloom / 0.22f) : (1f - (bloom - 0.22f) / 0.78f);
                fade = clamp01(fade) * nightWeight;
                float scale = 0.82f + ((burstIndex + i) % 3) * 0.18f;
                float radius = (7f + expand * 26f) * scale;
                float gravity = bloom * bloom * 9.5f;

                // Soft center flash
                int glowA = Math.round(0x1c * fade * (1f - bloom * 0.65f));
                if (glowA > 1) {
                    g.fill(cx - 4, cy - 4, cx + 5, cy + 5, argb(glowA, color));
                }

                // Outer ring: 10 rays with trailing sparks
                int sparkA = Math.round(0x52 * fade);
                int trailA = Math.round(0x26 * fade);
                int outerRays = ((burstIndex + i) % 2 == 0) ? 12 : 10;
                if (sparkA > 2) {
                    for (int r = 0; r < outerRays; r++) {
                        double angle = r * (Math.PI * 2.0 / outerRays) + (burstIndex & 3) * 0.16;
                        int sx = cx + Math.round((float) Math.cos(angle) * radius);
                        int sy = cy + Math.round((float) Math.sin(angle) * radius + gravity);
                        int tx = cx + Math.round((float) Math.cos(angle) * (radius * 0.68f));
                        int ty = cy + Math.round((float) Math.sin(angle) * (radius * 0.68f) + gravity * 0.60f);
                        int t2x = cx + Math.round((float) Math.cos(angle) * (radius * 0.44f));
                        int t2y = cy + Math.round((float) Math.sin(angle) * (radius * 0.44f) + gravity * 0.35f);
                        g.fill(sx, sy, sx + 2, sy + 2, argb(sparkA, color));
                        if (trailA > 1) {
                            g.fill(tx, ty, tx + 1, ty + 1, argb(trailA, innerColor));
                            g.fill(t2x, t2y, t2x + 1, t2y + 1, argb(trailA / 2, color));
                        }
                    }
                    // Inner contrasting ring: 6 sparks
                    float innerRadius = radius * 0.52f;
                    int innerA = Math.round(0x3e * fade * (1f - bloom * 0.25f));
                    if (innerA > 2) {
                        for (int r = 0; r < 6; r++) {
                            double angle = r * (Math.PI / 3.0) + 0.28 + (burstIndex & 3) * 0.16;
                            int ix = cx + Math.round((float) Math.cos(angle) * innerRadius);
                            int iy = cy + Math.round((float) Math.sin(angle) * innerRadius + gravity * 0.65f);
                            g.fill(ix, iy, ix + 1, iy + 1, argb(innerA, innerColor));
                        }
                    }
                }
            }
        }
    }

    @Override
//? if mc >= 26
    public boolean renderParticles(GuiGraphicsExtractor g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) {
//? else
//?~     public boolean renderParticles(GuiGraphics g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) {
//? end
        boolean night = sunHeight < -0.02f;
        int count = night ? 22 : 14;
        for (int i = 0; i < count; i++) {
            float speed = MSPEED[i];
            float y = ((MY[i] + realTime * (night ? 0.012f : 0.018f) * speed) % 1.0f) * height;
            float x = ((MX[i] + (float) Math.sin(realTime * 0.55f + MPHASE[i]) * 0.022f + 1f) % 1.0f) * width;
            float twinkle = 0.55f + 0.45f * (float) Math.sin(realTime * (1.4f + speed) + MPHASE[i]);
            int alpha = Math.round((night ? 0x30 : 0x22) * twinkle);
            if (alpha <= 2) continue;
            int rgb = (i % 4 == 0) ? 0xff9a82 : (i % 3 == 0) ? 0xfff0c2 : palette.glowRgb();
            int ix = Math.round(x);
            int iy = Math.round(y);
            int size = (i % 5 == 0) ? 2 : 1;
            g.fill(ix, iy, ix + size, iy + size, argb(alpha, rgb));
        }
        return true;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static float smoothstep(float t) {
        float x = clamp01(t);
        return x * x * (3f - 2f * x);
    }

    private static float gaussian(float x, float center, float sigma) {
        float d = (x - center) / sigma;
        return (float) Math.exp(-0.5 * d * d);
    }

    private static int argb(int alpha, int rgb) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgb & 0x00ffffff);
    }
}
