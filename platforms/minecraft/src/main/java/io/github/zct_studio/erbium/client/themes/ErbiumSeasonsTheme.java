// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

import io.github.zct_studio.erbium.core.BindingConflict;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

/**
 * Polymorphic living seasonal &amp; time-of-day theme ({@code erbium_seasons}).
 *
 * <p>Organized season-first: each of the four seasons has its own cohesive color family
 * (Spring celadon/blossom, Summer ocean/firefly, Autumn sandalwood/maple, Winter frost/starlight),
 * while the 24-hour clock continuously modulates brightness, warmth, celestial arcs (sun &amp; real-phase moon),
 * horizon silhouettes, and seasonal particles. All 24 keyframes stay within a crisp, high-contrast
 * translucent dark-glass luminance curve so transitional hours and ±5-day season boundaries never
 * wash out into low-contrast gray.
 */
public final class ErbiumSeasonsTheme extends ErbiumTheme {

    public enum Season {
        SPRING("spring"),
        SUMMER("summer"),
        AUTUMN("autumn"),
        WINTER("winter");

        private final String key;
        Season(String key) { this.key = key; }
        public String key() { return key; }

        public static Season of(LocalDate date) {
            return switch (date.getMonth()) {
                case MARCH, APRIL, MAY -> SPRING;
                case JUNE, JULY, AUGUST -> SUMMER;
                case SEPTEMBER, OCTOBER, NOVEMBER -> AUTUMN;
                case DECEMBER, JANUARY, FEBRUARY -> WINTER;
            };
        }

        public Season next() { return values()[(ordinal() + 1) % 4]; }
        public Season prev() { return values()[(ordinal() + 3) % 4]; }
        public Season opposite() { return values()[(ordinal() + 2) % 4]; }
    }

    public enum Hemisphere {
        AUTO("auto"),
        NORTHERN("northern"),
        SOUTHERN("southern");

        private final String key;
        Hemisphere(String key) { this.key = key; }
        public String key() { return key; }

        public boolean isSouthern() {
            if (this == SOUTHERN) return true;
            if (this == NORTHERN) return false;
            return detectSouthernHemisphere();
        }

        private static boolean detectSouthernHemisphere() {
            String id = java.time.ZoneId.systemDefault().getId();
            return id.startsWith("Australia/")
                || id.startsWith("Antarctica/")
                || id.equals("Pacific/Auckland") || id.equals("Pacific/Chatham") || id.equals("Pacific/Fiji")
                || id.equals("Pacific/Tahiti") || id.equals("Pacific/Tongatapu") || id.equals("Pacific/Apia")
                || id.startsWith("America/Argentina/") || id.equals("America/Sao_Paulo")
                || id.equals("America/Santiago") || id.equals("America/Montevideo")
                || id.equals("America/Lima") || id.equals("America/Asuncion") || id.equals("America/La_Paz")
                || id.equals("Africa/Johannesburg") || id.equals("Africa/Windhoek")
                || id.equals("Africa/Harare") || id.equals("Africa/Maputo")
                || id.equals("Indian/Antananarivo") || id.equals("Indian/Mauritius");
        }
    }

    public record SeasonsConfig(
        boolean customTime,
        Season season,
        int hour,
        int minute,
        Hemisphere hemisphere,
        boolean festivalEnabled,
        String customFestival
    ) {
        public static final SeasonsConfig DEFAULT = new SeasonsConfig(false, Season.SPRING, 12, 0, Hemisphere.AUTO, true, "");

        public SeasonsConfig normalized() {
            return new SeasonsConfig(
                customTime,
                season == null ? Season.SPRING : season,
                Math.floorMod(hour, 24),
                Math.max(0, Math.min(59, minute)),
                hemisphere == null ? Hemisphere.AUTO : hemisphere,
                festivalEnabled,
                customFestival == null ? "" : customFestival
            );
        }
    }

    public enum Period {
        DAWN("dawn", 6.0f),         // 05:00 - 07:00
        MORNING("morning", 9.0f),   // 07:00 - 11:00
        DAYTIME("daytime", 13.5f),  // 11:00 - 16:00
        SUNSET("sunset", 17.5f),    // 16:00 - 19:00
        NIGHT("night", 21.0f),      // 19:00 - 23:00
        MIDNIGHT("midnight", 1.5f); // 23:00 - 05:00

        private final String key;
        private final float anchorHour;

        Period(String key, float anchorHour) {
            this.key = key;
            this.anchorHour = anchorHour;
        }

        public String key() { return key; }
        public float anchorHour() { return anchorHour; }

        public static Period of(int hour) {
            if (hour >= 5 && hour < 7) return DAWN;
            if (hour >= 7 && hour < 11) return MORNING;
            if (hour >= 11 && hour < 16) return DAYTIME;
            if (hour >= 16 && hour < 19) return SUNSET;
            if (hour >= 19 && hour < 23) return NIGHT;
            return MIDNIGHT;
        }
    }

    private static final Period[] CHRONO = {
        Period.MIDNIGHT, Period.DAWN, Period.MORNING, Period.DAYTIME, Period.SUNSET, Period.NIGHT
    };

    /**
     * Cohesive dark-glass seasonal keyframe palette.
     * Staying in a unified high-contrast dark-glass space lets brightness breathe naturally
     * from deep night (~8% luma) to airy daytime (~24% luma) while guaranteeing crisp text
     * at every minute of the day and during season cross-fades.
     */
    public record Palette(
        int skyTop,       // 0xRRGGBB zenith sky color
        int skyMid,       // 0xRRGGBB mid sky color
        int skyHorizon,   // 0xRRGGBB horizon sky color
        int glowRgb,      // 0xRRGGBB celestial / sun / moon / focal glint color
        int ridgeRgb,     // 0xRRGGBB distant horizon silhouette tint
        int baseBg,       // 0xRRGGBB main panel tint
        int sidebarBg,    // 0xRRGGBB sidebar tint
        int ink,          // 0xRRGGBB primary text (always crisp high contrast)
        int muted,        // 0xRRGGBB secondary text
        int accent,       // 0xRRGGBB accent
        int borderRgb,    // 0xRRGGBB border & bracket color
        int activeRgb,    // 0xRRGGBB active fill
        int hoverRgb      // 0xRRGGBB hover fill
    ) {
        public int[] swatch() {
            return new int[] {
                0xff000000 | baseBg,
                0xff000000 | skyHorizon,
                0xff000000 | accent,
                0xff000000 | glowRgb
            };
        }

        static Palette lerp(Palette a, Palette b, float t) {
            if (t <= 0.001f) return a;
            if (t >= 0.999f) return b;
            return new Palette(
                mixRgb(a.skyTop, b.skyTop, t),
                mixRgb(a.skyMid, b.skyMid, t),
                mixRgb(a.skyHorizon, b.skyHorizon, t),
                mixRgb(a.glowRgb, b.glowRgb, t),
                mixRgb(a.ridgeRgb, b.ridgeRgb, t),
                mixRgb(a.baseBg, b.baseBg, t),
                mixRgb(a.sidebarBg, b.sidebarBg, t),
                mixRgb(a.ink, b.ink, t),
                mixRgb(a.muted, b.muted, t),
                mixRgb(a.accent, b.accent, t),
                mixRgb(a.borderRgb, b.borderRgb, t),
                mixRgb(a.activeRgb, b.activeRgb, t),
                mixRgb(a.hoverRgb, b.hoverRgb, t)
            );
        }
    }

    /**
     * Extension point for festival overrides.
     * Festivals only provide the suffix ({@code XXX} in {@code Erbium XXX} / {@code 铒 · XXX})
     * and optional per-period palettes that still blend smoothly across the 6 daily periods.
     */
    public interface FestivalOverride {
        String id();
        default Component label() { return Component.literal(id()); }
        boolean matches(LocalDateTime now);
        Component titleSuffix(Period period, LocalDateTime now);
        default Palette palette(Period period, Season season) { return null; }
        //? if mc >= 26
        default void renderBackground(GuiGraphicsExtractor g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) {}
        default boolean renderParticles(GuiGraphicsExtractor g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) { return false; }
        //? else
//?~         default void renderBackground(GuiGraphics g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) {}
//?~         default boolean renderParticles(GuiGraphics g, int width, int height, float hourOfDay, float sunHeight, float realTime, Palette palette) { return false; }
        //? end

        static Builder builder(String id, Predicate<LocalDate> dateMatcher) {
            return new Builder(id, dateMatcher);
        }

        static Builder fixedDate(String id, Month month, int day) {
            return new Builder(id, d -> d.getMonth() == month && d.getDayOfMonth() == day);
        }

        static Builder fixedRange(String id, Month startMonth, int startDay, Month endMonth, int endDay) {
            int startMd = startMonth.getValue() * 100 + startDay;
            int endMd = endMonth.getValue() * 100 + endDay;
            return new Builder(id, d -> {
                int md = d.getMonthValue() * 100 + d.getDayOfMonth();
                return startMd <= endMd ? (md >= startMd && md <= endMd) : (md >= startMd || md <= endMd);
            });
        }

        final class Builder {
            private final String id;
            private final Predicate<LocalDate> matcher;
            private Component defaultSuffix;
            private final Map<Period, Component> periodSuffixes = new EnumMap<>(Period.class);
            private Palette defaultPalette;
            private final Map<Period, Palette> periodPalettes = new EnumMap<>(Period.class);

            private Builder(String id, Predicate<LocalDate> matcher) {
                this.id = Objects.requireNonNull(id, "id");
                this.matcher = Objects.requireNonNull(matcher, "matcher");
            }

            public Builder suffixLiteral(String suffix) {
                this.defaultSuffix = suffix == null ? null : Component.literal(suffix);
                return this;
            }

            public Builder suffixKey(String translationKey) {
                this.defaultSuffix = translationKey == null ? null : Component.translatable("erbium." + translationKey);
                return this;
            }

            public Builder periodSuffixLiteral(Period period, String suffix) {
                if (period != null && suffix != null) periodSuffixes.put(period, Component.literal(suffix));
                return this;
            }

            public Builder periodSuffixKey(Period period, String translationKey) {
                if (period != null && translationKey != null) {
                    periodSuffixes.put(period, Component.translatable("erbium." + translationKey));
                }
                return this;
            }

            public Builder defaultPalette(Palette palette) {
                this.defaultPalette = palette;
                return this;
            }

            public Builder periodPalette(Period period, Palette palette) {
                if (period != null && palette != null) periodPalettes.put(period, palette);
                return this;
            }

            public FestivalOverride build() {
                Map<Period, Component> suffixCopy = Map.copyOf(periodSuffixes);
                Map<Period, Palette> paletteCopy = Map.copyOf(periodPalettes);
                Component fallbackSuffix = this.defaultSuffix;
                Palette fallbackPalette = this.defaultPalette;
                return new FestivalOverride() {
                    @Override public String id() { return id; }
                    @Override public boolean matches(LocalDateTime now) { return matcher.test(now.toLocalDate()); }
                    @Override public Component titleSuffix(Period period, LocalDateTime now) {
                        return suffixCopy.getOrDefault(period, fallbackSuffix);
                    }
                    @Override public Palette palette(Period period, Season season) {
                        return paletteCopy.getOrDefault(period, fallbackPalette);
                    }
                };
            }
        }
    }

    private static final List<FestivalOverride> FESTIVALS = new CopyOnWriteArrayList<>();

    public static void registerFestival(FestivalOverride override) {
        if (override == null) return;
        FESTIVALS.removeIf(existing -> existing.id().equals(override.id()));
        FESTIVALS.add(override);
    }

    public static void unregisterFestival(String id) {
        if (id == null) return;
        FESTIVALS.removeIf(existing -> existing.id().equals(id));
    }

    public static List<FestivalOverride> registeredFestivals() {
        return List.copyOf(FESTIVALS);
    }

    public static FestivalOverride findFestival(String id) {
        if (id == null || id.isEmpty()) return null;
        for (FestivalOverride candidate : FESTIVALS) {
            if (candidate.id().equals(id)) return candidate;
        }
        return null;
    }

    // =========================================================================
    // 4 Cohesive Seasonal Families × 6 Time Keyframes
    // Every season keeps one unified color identity while brightness & warmth
    // breathe smoothly across 24h (always >= 9:1 text contrast, zero gray wash).
    // =========================================================================

    private static final Palette[][] DEFAULTS = new Palette[Season.values().length][Period.values().length];

    static {
        // --- SPRING (春 · 青黛 / 嫩竹 / 柔樱) ---
        put(Season.SPRING, Period.MIDNIGHT, new Palette(
            0x0c0d18, 0x121224, 0x1c1830, 0xc39ee8, 0x070812,
            0x0f101b, 0x0b0c15, 0xf2eef9, 0xa89dc2, 0xc39ee8, 0x4d4368, 0x30264a, 0x201b33
        ));
        put(Season.SPRING, Period.DAWN, new Palette(
            0x181c2b, 0x262233, 0x3f2936, 0xf2a5be, 0x11121d,
            0x171924, 0x12141e, 0xf8f0f4, 0xc4b0bd, 0xf2a5be, 0x6c5668, 0x473041, 0x312432
        ));
        put(Season.SPRING, Period.MORNING, new Palette(
            0x172b2b, 0x1f3a37, 0x2d4d44, 0x6de0b8, 0x102120,
            0x172625, 0x121f1e, 0xf0faf6, 0xa6ccc1, 0x66d6b0, 0x48756a, 0x254d44, 0x1d3b35
        ));
        put(Season.SPRING, Period.DAYTIME, new Palette(
            0x1d3440, 0x26444c, 0x365757, 0x8de6d4, 0x14262e,
            0x1c2d33, 0x16242a, 0xf2fbfc, 0xabcad1, 0x82ded0, 0x52808a, 0x2b535c, 0x224148
        ));
        put(Season.SPRING, Period.SUNSET, new Palette(
            0x21182b, 0x342030, 0x4f2a33, 0xf5957e, 0x17101e,
            0x201724, 0x18111c, 0xfaf0f0, 0xd1b2ba, 0xf29079, 0x7a5260, 0x54303e, 0x3b232e
        ));
        put(Season.SPRING, Period.NIGHT, new Palette(
            0x0c1820, 0x12232b, 0x1a3036, 0x68ccc4, 0x081117,
            0x101c22, 0x0c151a, 0xecf7f7, 0x99bdc0, 0x68ccc4, 0x3d686e, 0x21454a, 0x183338
        ));

        // --- SUMMER (夏 · 碧海 / 晴空 / 炽霞 / 流萤) ---
        put(Season.SUMMER, Period.MIDNIGHT, new Palette(
            0x080e1c, 0x0f182e, 0x182642, 0x78bbfa, 0x050914,
            0x0c1220, 0x090e1a, 0xedf3fc, 0x95aacf, 0x78bbfa, 0x394f78, 0x203459, 0x162540
        ));
        put(Season.SUMMER, Period.DAWN, new Palette(
            0x132030, 0x1f2b3a, 0x3d2e30, 0xf2ab72, 0x0d1622,
            0x151e29, 0x101822, 0xf5f5f7, 0xb0c2d1, 0xf2ab72, 0x546b80, 0x314559, 0x243342
        ));
        put(Season.SUMMER, Period.MORNING, new Palette(
            0x122c36, 0x1a3c45, 0x275254, 0x52dbd1, 0x0c1f26,
            0x14272d, 0x102026, 0xedfafa, 0x9ec9cc, 0x4fd6cc, 0x42757d, 0x204d54, 0x193c42
        ));
        put(Season.SUMMER, Period.DAYTIME, new Palette(
            0x18334f, 0x214463, 0x315a78, 0x78c0ff, 0x102438,
            0x192d3f, 0x132333, 0xf2f8ff, 0xa8c6e0, 0x70b8ff, 0x4e7aa3, 0x274e73, 0x1f3e5c
        ));
        put(Season.SUMMER, Period.SUNSET, new Palette(
            0x231324, 0x381b25, 0x542622, 0xf78652, 0x160c17,
            0x23151e, 0x1b1017, 0xfdf2ec, 0xd6aea8, 0xf5834e, 0x824e54, 0x592c34, 0x402027
        ));
        put(Season.SUMMER, Period.NIGHT, new Palette(
            0x0a1714, 0x11241d, 0x193327, 0xd6e665, 0x06100d,
            0x0e1b17, 0x0a1411, 0xedf7ed, 0x9abaa4, 0xd6e665, 0x3c634d, 0x244231, 0x1a3024
        ));

        // --- AUTUMN (秋 · 玄檀 / 桂金 / 丹枫 / 银月) ---
        put(Season.AUTUMN, Period.MIDNIGHT, new Palette(
            0x0f0e11, 0x161418, 0x221d1f, 0xc7ab7d, 0x09080a,
            0x121113, 0x0e0d0f, 0xf2ede6, 0xa89d92, 0xc7ab7d, 0x4f463e, 0x332c26, 0x241f1c
        ));
        put(Season.AUTUMN, Period.DAWN, new Palette(
            0x1c191c, 0x292221, 0x422d24, 0xebb173, 0x121012,
            0x1c1818, 0x161313, 0xf8f1e8, 0xc4b3a3, 0xebb173, 0x6b584b, 0x47362b, 0x332720
        ));
        put(Season.AUTUMN, Period.MORNING, new Palette(
            0x22231e, 0x2f2d23, 0x443b29, 0xedca6b, 0x171814,
            0x23201a, 0x1b1914, 0xfaf6ec, 0xc7bda6, 0xe8c264, 0x73684f, 0x4a402c, 0x362f21
        ));
        put(Season.AUTUMN, Period.DAYTIME, new Palette(
            0x232a30, 0x312e2c, 0x4a3428, 0xf08c5b, 0x181c20,
            0x26211d, 0x1e1a17, 0xfcf4ed, 0xcbb7a8, 0xeb8657, 0x7d6252, 0x52392c, 0x3d2b22
        ));
        put(Season.AUTUMN, Period.SUNSET, new Palette(
            0x211513, 0x361e17, 0x522a1a, 0xf09146, 0x160d0b,
            0x231613, 0x1b110f, 0xfcf2ea, 0xd4b2a1, 0xf08f43, 0x80523d, 0x573121, 0x3e2418
        ));
        put(Season.AUTUMN, Period.NIGHT, new Palette(
            0x0e1320, 0x161d30, 0x212a40, 0xe3d2a3, 0x090c15,
            0x121723, 0x0e121c, 0xf5f3ec, 0xaab0c2, 0xe3d2a3, 0x4b5470, 0x2e364f, 0x21273b
        ));

        // --- WINTER (冬 · 玄冰 / 霁青 / 暖冬 / 寂雪) ---
        put(Season.WINTER, Period.MIDNIGHT, new Palette(
            0x0b0f17, 0x111724, 0x1b2433, 0xcce0f2, 0x070a10,
            0x0f131b, 0x0b0e15, 0xf0f5fa, 0x9aa9bd, 0xcce0f2, 0x445269, 0x273345, 0x1c2533
        ));
        put(Season.WINTER, Period.DAWN, new Palette(
            0x141b2b, 0x202438, 0x362a3a, 0xe3abc4, 0x0d121d,
            0x161c28, 0x111621, 0xf5f5fa, 0xb0bdd1, 0xe3abc4, 0x586680, 0x344059, 0x263042
        ));
        put(Season.WINTER, Period.MORNING, new Palette(
            0x162638, 0x1f354a, 0x2e4961, 0x84c6fa, 0x0f1b28,
            0x182534, 0x131e2b, 0xf2f8ff, 0xa6c0d9, 0x80c2f7, 0x4c6e8f, 0x274563, 0x1f374f
        ));
        put(Season.WINTER, Period.DAYTIME, new Palette(
            0x1f2b38, 0x2b3640, 0x423e36, 0xebc270, 0x151e27,
            0x212730, 0x1a2028, 0xf7f8fa, 0xb5bec9, 0xebc270, 0x616c7a, 0x3a434f, 0x2c343e
        ));
        put(Season.WINTER, Period.SUNSET, new Palette(
            0x151929, 0x252233, 0x3d2c32, 0xe6986c, 0x0e101c,
            0x1a1c28, 0x141621, 0xf5f2f2, 0xb5b3c4, 0xe6986c, 0x595e78, 0x393c54, 0x2a2c40
        ));
        put(Season.WINTER, Period.NIGHT, new Palette(
            0x0a1221, 0x101c30, 0x182a42, 0x84c8fa, 0x060c16,
            0x0d1523, 0x0a101c, 0xedf4fc, 0x94acc9, 0x84c8fa, 0x3b5375, 0x213654, 0x17273e
        ));
    }

    private static void put(Season season, Period period, Palette palette) {
        DEFAULTS[season.ordinal()][period.ordinal()] = palette;
    }

    public static Palette defaultPalette(Season season, Period period) {
        return DEFAULTS[season.ordinal()][period.ordinal()];
    }

    // =========================================================================
    // User configuration (custom season/time + hemisphere)
    // =========================================================================

    private static volatile SeasonsConfig userConfig = SeasonsConfig.DEFAULT;
    private static volatile int configStamp;

    public static SeasonsConfig config() { return userConfig; }

    public static void setConfig(SeasonsConfig config) {
        userConfig = config == null ? SeasonsConfig.DEFAULT : config.normalized();
        configStamp++;
    }

    @Override public List<EffectOption> effectOptions() {
        return List.of(
            new EffectOption("sky", "theme.effect.seasons.sky"),
            new EffectOption("celestial", "theme.effect.seasons.celestial"),
            new EffectOption("particles", "theme.effect.seasons.particles"),
            new EffectOption("controls", "theme.effect.seasons.controls")
        );
    }

    // =========================================================================
    // Deterministic particle pool
    // =========================================================================

    private static final int MAX_PARTICLES = 32;
    private static final float[] PX = new float[MAX_PARTICLES];
    private static final float[] PY = new float[MAX_PARTICLES];
    private static final float[] PSPEED = new float[MAX_PARTICLES];
    private static final float[] PPHASE = new float[MAX_PARTICLES];
    private static final float[] PDEPTH = new float[MAX_PARTICLES];
    private static final long EPOCH_NANOS = System.nanoTime();

    static {
        long seed = 0xE4B1_5EA5_2027L;
        for (int i = 0; i < MAX_PARTICLES; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            PX[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            PY[i] = ((seed >>> 16) & 0xffff) / 65536f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            PSPEED[i] = 0.65f + (((seed >>> 16) & 0xffff) / 65536f) * 0.7f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            PPHASE[i] = (((seed >>> 16) & 0xffff) / 65536f) * (float) (Math.PI * 2.0);
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            PDEPTH[i] = 0.45f + (((seed >>> 16) & 0xffff) / 65536f) * 0.55f;
        }
    }

    // =========================================================================
    // Continuous state evaluation
    // =========================================================================

    private record ResolvedState(
        long bucketMs,
        int stamp,
        LocalDateTime clock,
        Season primarySeason,
        Season secondarySeason,
        float seasonBlend,
        Period period,
        float hourOfDay,
        float sunHeight,
        float lightAzimuth,
        float moonPhase,
        FestivalOverride festival,
        Palette palette,
        int revision
    ) {}

    private volatile ResolvedState cached;

    ErbiumSeasonsTheme() {
        super("erbium_seasons", "theme.erbium_seasons.name", "theme.erbium_seasons.unlock", true);
    }

    private ResolvedState state() {
        long bucketMs = System.currentTimeMillis() / 10_000L;
        int stamp = configStamp;
        ResolvedState current = cached;
        if (current != null && current.bucketMs() == bucketMs && current.stamp() == stamp) return current;

        SeasonsConfig cfg = userConfig;
        LocalDateTime now = LocalDateTime.now();
        LocalDate date = now.toLocalDate();
        float hour;
        Season primary;
        Season secondary;
        float seasonBlend = 0f;
        Period period;
        FestivalOverride festival = null;

        if (cfg.customTime()) {
            hour = cfg.hour() + cfg.minute() / 60f;
            primary = cfg.season();
            secondary = primary;
            period = Period.of(cfg.hour());
            if (cfg.festivalEnabled() && !cfg.customFestival().isEmpty()) {
                festival = findFestival(cfg.customFestival());
            }
        } else {
            hour = now.getHour() + now.getMinute() / 60f + now.getSecond() / 3600f;
            boolean southern = cfg.hemisphere().isSouthern();
            Season northPrimary = Season.of(date);
            primary = southern ? northPrimary.opposite() : northPrimary;
            secondary = primary;
            period = Period.of(now.getHour());

            // Smooth ±5-day cross-fade across every season boundary (Mar 1, Jun 1, Sep 1, Dec 1)
            float fracOfDay = hour / 24f;
            int dom = date.getDayOfMonth();
            int monthLen = date.lengthOfMonth();
            int m = date.getMonthValue();
            boolean isTransitionEnd = (m == 2 || m == 5 || m == 8 || m == 11);
            boolean isTransitionStart = (m == 3 || m == 6 || m == 9 || m == 12);
            if (isTransitionEnd && dom > monthLen - 5) {
                float daysToEdge = (monthLen - dom) + (1f - fracOfDay);
                seasonBlend = smoothstep((5f - daysToEdge) / 10f);
                secondary = primary.next();
            } else if (isTransitionStart && dom <= 5) {
                float daysFromEdge = (dom - 1) + fracOfDay;
                seasonBlend = smoothstep((5f - daysFromEdge) / 10f);
                secondary = primary.prev();
            }
            if (cfg.festivalEnabled()) {
                for (FestivalOverride candidate : FESTIVALS) {
                    if (candidate.matches(now)) {
                        festival = candidate;
                        break;
                    }
                }
            }
        }

        Palette pPrimary = sampleDayPalette(primary, hour, festival);
        Palette palette = seasonBlend > 0.001f
            ? Palette.lerp(pPrimary, sampleDayPalette(secondary, hour, festival), seasonBlend)
            : pPrimary;

        float sunHeight = (float) Math.sin(((hour - 6.5f) / 24.0) * Math.PI * 2.0);
        float lightAzimuth = sunHeight >= -0.08f
            ? clamp01((hour - 5.2f) / 13.6f) * 0.76f + 0.12f
            : clamp01((((hour + 5.5f) % 24f)) / 11.0f) * 0.76f + 0.12f;

        double daysSinceRef = ChronoUnit.DAYS.between(LocalDate.of(2000, 1, 6), date) + hour / 24.0;
        float moonPhase = (float) (((daysSinceRef % 29.530588853) + 29.530588853) % 29.530588853 / 29.530588853);

        int rev = Objects.hash(
            palette.baseBg(), palette.accent(), palette.skyHorizon(),
            primary, period, festival == null ? "" : festival.id(), stamp
        );
        ResolvedState next = new ResolvedState(
            bucketMs, stamp, now, primary, secondary, seasonBlend,
            period, hour, sunHeight, lightAzimuth, moonPhase, festival, palette, rev
        );
        cached = next;
        return next;
    }

    private static Palette sampleDayPalette(Season season, float hour, FestivalOverride festival) {
        int nextIdx = 0;
        while (nextIdx < CHRONO.length && CHRONO[nextIdx].anchorHour() <= hour) {
            nextIdx++;
        }
        int prevIdx = (nextIdx - 1 + CHRONO.length) % CHRONO.length;
        nextIdx = nextIdx % CHRONO.length;

        Period p0 = CHRONO[prevIdx];
        Period p1 = CHRONO[nextIdx];
        float h0 = p0.anchorHour();
        float h1 = p1.anchorHour();
        float span = h1 > h0 ? (h1 - h0) : (24f - h0 + h1);
        float delta = hour >= h0 ? (hour - h0) : (24f - h0 + hour);
        float t = smoothstep(clamp01(delta / span));

        return Palette.lerp(keyframePalette(season, p0, festival), keyframePalette(season, p1, festival), t);
    }

    private static Palette keyframePalette(Season season, Period period, FestivalOverride festival) {
        if (festival != null) {
            Palette custom = festival.palette(period, season);
            if (custom != null) return custom;
        }
        return defaultPalette(season, period);
    }

    private Palette p() { return state().palette(); }

    public Season activeSeason() { return state().primarySeason(); }
    public Period activePeriod() { return state().period(); }

    @Override public int dynamicRevision() { return state().revision(); }

    @Override public Component displayName() {
        ResolvedState s = state();
        Component suffix = null;
        if (s.festival() != null) {
            suffix = s.festival().titleSuffix(s.period(), s.clock());
        }
        if (suffix == null) {
            String specificKey = "erbium.theme.erbium_seasons." + s.primarySeason().key() + "." + s.period().key();
            if (Language.getInstance().has(specificKey)) {
                suffix = Component.translatable(specificKey);
            } else {
                suffix = Component.translatable(
                    "erbium.theme.erbium_seasons.default_slot",
                    Component.translatable("erbium.theme.erbium_seasons.period." + s.period().key()),
                    Component.translatable("erbium.theme.erbium_seasons.season." + s.primarySeason().key())
                );
            }
        }
        return Component.translatable("erbium.theme.erbium_seasons.format", suffix);
    }

    // =========================================================================
    // Math & color helpers
    // =========================================================================

    private static float clamp01(float v) { return v < 0f ? 0f : Math.min(1f, v); }
    private static float smoothstep(float t) { float c = clamp01(t); return c * c * (3f - 2f * c); }

    private static int mixRgb(int a, int b, float t) {
        int ar = (a >> 16) & 0xff, ag = (a >> 8) & 0xff, ab = a & 0xff;
        int br = (b >> 16) & 0xff, bg = (b >> 8) & 0xff, bb = b & 0xff;
        int r = Math.round(ar + (br - ar) * t);
        int g = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int argb(int alpha, int rgb) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgb & 0xffffff);
    }

    // =========================================================================
    // Semantic color derivation (guaranteed crisp contrast at all hours)
    // =========================================================================

    @Override public int warning() { return 0xffffdb63; }
    @Override public int ink() { return 0xff000000 | p().ink(); }
    @Override public int muted() { return 0xff000000 | p().muted(); }
    @Override public int accent() { return 0xff000000 | p().accent(); }
    @Override public int border() { return argb(0xa8, p().borderRgb()); }
    @Override public int surface() { return argb(0x7a, p().baseBg()); }
    @Override public int sidebarSurface() { return argb(0xc4, p().sidebarBg()); }
    @Override public int toolbarSurface() { return argb(0xb8, mixRgb(p().sidebarBg(), p().baseBg(), 0.45f)); }
    @Override public int buttonSurface() { return argb(0x9c, mixRgb(p().baseBg(), 0x000000, 0.14f)); }
    @Override public int buttonHover() { return argb(0xbe, p().hoverRgb()); }
    @Override public int tooltipSurface() { return argb(0xf4, mixRgb(p().sidebarBg(), 0x000000, 0.18f)); }
    @Override public int tooltipBorder() { return 0xff000000 | p().borderRgb(); }

    @Override public int activeFill() { return argb(0xd4, p().activeRgb()); }
    @Override public int softHoverFill() { return argb(0x96, p().hoverRgb()); }
    @Override public int rowHoverFill() { return argb(0x5c, p().hoverRgb()); }
    @Override public int keyOnFill() { return argb(0x88, p().activeRgb()); }
    @Override public int tabOnFill() { return argb(0xd6, p().activeRgb()); }
    @Override public int hoverStroke() { return argb(0xc8, mixRgb(p().accent(), 0xffffff, 0.35f)); }
    @Override public boolean textShadow() { return true; }
    @Override public boolean isLight() { return false; }

    @Override public int highlight() { return 0xff000000 | mixRgb(p().accent(), 0xffffff, 0.45f); }
    @Override public int capHoverStroke() { return 0xff000000 | p().accent(); }
    @Override public int capHoverOverlay() { return argb(0x2c, p().accent()); }
    @Override public int capUnboundFill() { return argb(0x84, mixRgb(p().sidebarBg(), 0x000000, 0.20f)); }
    @Override public int capUnboundStroke() { return argb(0x94, p().borderRgb()); }
    @Override public int capUnboundText() { return 0xff000000 | p().muted(); }
    @Override public int capBoundFill() { return argb(0xb0, p().hoverRgb()); }
    @Override public int mouseBodyFill() { return 0xff000000 | p().sidebarBg(); }
    @Override public int visualBg() { return 0xff000000 | p().baseBg(); }
    @Override public int legendUnbound() { return 0xff000000 | p().muted(); }

    @Override public int conflictColor(BindingConflict conflict) {
        return switch (conflict) {
            case EXACT -> 0xffff6b74;
            case TIMING -> 0xffffa659;
            case PARTIAL -> 0xfff2e3a8;
            case UNKNOWN_SCOPE -> 0xffa8b8cf;
            case NONE -> ink();
        };
    }

    @Override public int[] previewColors() {
        return p().swatch();
    }

    // =========================================================================
    // Original Controls: Celestial Glass + Azimuth Glint + Corner Brackets
    // =========================================================================

//? if mc >= 26
    private static void drawCornerBrackets(GuiGraphicsExtractor g, int left, int top, int right, int bottom, int color, int len) {
//? else
//?~     private static void drawCornerBrackets(GuiGraphics g, int left, int top, int right, int bottom, int color, int len) {
//? end
        if (right - left < len * 2 + 2 || bottom - top < len * 2 + 2) return;
        g.fill(left, top, left + len, top + 1, color);
        g.fill(left, top, left + 1, top + len, color);
        g.fill(right - len, top, right, top + 1, color);
        g.fill(right - 1, top, right, top + len, color);
        g.fill(left, bottom - 1, left + len, bottom, color);
        g.fill(left, bottom - len, left + 1, bottom, color);
        g.fill(right - len, bottom - 1, right, bottom, color);
        g.fill(right - 1, bottom - len, right, bottom, color);
    }

//? if mc >= 26
    private static void drawAzimuthGlint(GuiGraphicsExtractor g, int left, int right, int y, int height, float azimuth, int rgb, int maxAlpha) {
//? else
//?~     private static void drawAzimuthGlint(GuiGraphics g, int left, int right, int y, int height, float azimuth, int rgb, int maxAlpha) {
//? end
        int w = right - left;
        if (w <= 8) return;
        int segs = Math.min(18, Math.max(8, w / 10));
        for (int s = 0; s < segs; s++) {
            int x0 = left + w * s / segs;
            int x1 = left + w * (s + 1) / segs;
            float u = (s + 0.5f) / segs;
            float dist = Math.abs(u - azimuth);
            float intensity = Math.max(0f, 1f - dist * 2.4f);
            int a = Math.round(maxAlpha * intensity * intensity);
            if (a > 2) g.fill(x0, y, x1, y + height, argb(a, rgb));
        }
    }

//? if mc >= 26
    @Override public boolean drawSelectedCardFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom) {
//? else
//?~     @Override public boolean drawSelectedCardFill(GuiGraphics g, int left, int top, int right, int bottom) {
//? end
        if (!effectEnabled("controls")) return false;
        ResolvedState s = state();
        Palette pal = s.palette();
        g.fill(left, top, right, bottom, argb(0xcc, pal.activeRgb()));
        drawAzimuthGlint(g, left + 2, right - 2, bottom - 2, 2, s.lightAzimuth(), pal.accent(), 0xe8);
        drawAzimuthGlint(g, left + 2, right - 2, top + 1, 1, s.lightAzimuth(), pal.glowRgb(), 0x55);
        drawCornerBrackets(g, left + 1, top + 1, right - 1, bottom - 1, argb(0xd8, pal.accent()), 4);
        return true;
    }

//? if mc >= 26
    @Override public boolean drawControlFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                             boolean highlighted, boolean selected) {
//? else
//?~     @Override public boolean drawControlFill(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                              boolean highlighted, boolean selected) {
//? end
        if (!effectEnabled("controls")) return false;
        ResolvedState s = state();
        Palette pal = s.palette();
        if (selected) {
            g.fill(left, top, right, bottom, argb(0xcc, pal.activeRgb()));
            drawAzimuthGlint(g, left + 1, right - 1, bottom - 2, 2, s.lightAzimuth(), pal.accent(), 0xe0);
            drawCornerBrackets(g, left + 1, top + 1, right - 1, bottom - 1, argb(0xc0, pal.accent()), 3);
        } else if (highlighted) {
            g.fill(left, top, right, bottom, argb(0xb6, pal.hoverRgb()));
            drawAzimuthGlint(g, left + 1, right - 1, top + 1, 1, s.lightAzimuth(), pal.glowRgb(), 0x58);
            drawCornerBrackets(g, left + 1, top + 1, right - 1, bottom - 1, argb(0x90, pal.accent()), 3);
        } else {
            g.fill(left, top, right, bottom, argb(0x96, mixRgb(pal.baseBg(), 0x000000, 0.14f)));
            if (bottom - top > 2) {
                drawAzimuthGlint(g, left + 1, right - 1, top + 1, 1, s.lightAzimuth(), pal.glowRgb(), 0x2a);
            }
        }
        return true;
    }

//? if mc >= 26
    @Override public boolean drawInputFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean focused) {
//? else
//?~     @Override public boolean drawInputFill(GuiGraphics g, int left, int top, int right, int bottom, boolean focused) {
//? end
        if (!effectEnabled("controls")) return false;
        ResolvedState s = state();
        Palette pal = s.palette();
        int bg = mixRgb(pal.sidebarBg(), 0x000000, focused ? 0.10f : 0.24f);
        g.fill(left, top, right, bottom, argb(0xb0, bg));
        if (focused && bottom - top > 2) {
            drawAzimuthGlint(g, left + 1, right - 1, bottom - 1, 1, s.lightAzimuth(), pal.accent(), 0xe8);
        }
        return true;
    }

    // =========================================================================
    // Living Sky Canvas: Crisp, Low-Haze 36-band Sky + Sun/Moon + Horizon + Ecology
    // =========================================================================

//? if mc >= 26
    @Override public void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {
//? else
//?~     @Override public void renderBackgroundDecor(GuiGraphics g, int width, int height) {
//? end
        if (width <= 0 || height <= 0) return;
        ResolvedState s = state();
        Palette pal = s.palette();
        float realTime = (System.nanoTime() - EPOCH_NANOS) * 1.0e-9f;

        boolean showSky = effectEnabled("sky");
        boolean showCelestial = effectEnabled("celestial");
        boolean showParticles = effectEnabled("particles");
        if (!showSky && !showCelestial && !showParticles) return;

        // 1. Crisp 36-band continuous sky gradient
        if (showSky) {
            int bands = 36;
            for (int b = 0; b < bands; b++) {
                int y0 = height * b / bands;
                int y1 = height * (b + 1) / bands;
                float u = b / (float) (bands - 1);
                int rgb = u < 0.52f
                    ? mixRgb(pal.skyTop(), pal.skyMid(), u / 0.52f)
                    : mixRgb(pal.skyMid(), pal.skyHorizon(), (u - 0.52f) / 0.48f);
                int alpha = Math.round(0x4a + 0x16 * Math.abs(u - 0.45f));
                g.fill(0, y0, width, y1, argb(alpha, rgb));
            }
        }

        // 2. Real-time sun & moon celestial arcs
        if (showCelestial) {
            renderCelestialBodies(g, width, height, s, pal);
        }

        // 3. Soft twilight horizon band & 4. Layered distant horizon silhouette
        if (showSky) {
            float twilight = Math.max(
                gaussian(s.hourOfDay(), 6.0f, 1.45f),
                gaussian(s.hourOfDay(), 17.75f, 1.55f)
            );
            if (twilight > 0.04f) {
                int bandH = Math.max(32, height * 26 / 100);
                int steps = 12;
                int maxA = Math.round(0x28 * twilight);
                for (int i = 0; i < steps; i++) {
                    int y0 = height - bandH + bandH * i / steps;
                    int y1 = height - bandH + bandH * (i + 1) / steps;
                    float frac = (i + 1) / (float) steps;
                    int a = Math.round(maxA * frac * frac);
                    if (a > 0) g.fill(0, y0, width, y1, argb(a, pal.glowRgb()));
                }
            }
            renderHorizonSilhouette(g, width, height, s, pal);
        }

        // 5. Continuous night sky stars + occasional subtle shooting star + optional festival sky overlay
        if (showCelestial) {
            float nightWeight = smoothstep((-s.sunHeight() - 0.02f) / 0.42f);
            if (nightWeight > 0.03f) {
                renderStarfield(g, width, height, realTime, pal, nightWeight);
            }
        }
        if (s.festival() != null && (showSky || showCelestial)) {
            s.festival().renderBackground(g, width, height, s.hourOfDay(), s.sunHeight(), realTime, pal);
        }

        // 6. Seasonal particle ecology with smooth ±5-day cross-fade across season boundaries
        if (showParticles) {
            boolean handledByFestival = s.festival() != null
                && s.festival().renderParticles(g, width, height, s.hourOfDay(), s.sunHeight(), realTime, pal);
            if (!handledByFestival) {
                float primaryWeight = 1f - s.seasonBlend();
                if (primaryWeight > 0.02f) {
                    renderSeasonParticles(g, width, height, realTime, s.primarySeason(), s.hourOfDay(), s.sunHeight(), pal, primaryWeight);
                }
                if (s.seasonBlend() > 0.02f && s.secondarySeason() != s.primarySeason()) {
                    renderSeasonParticles(g, width, height, realTime, s.secondarySeason(), s.hourOfDay(), s.sunHeight(), pal, s.seasonBlend());
                }
            }
        }
    }

    private static float gaussian(float x, float center, float sigma) {
        float d = (x - center) / sigma;
        return (float) Math.exp(-0.5 * d * d);
    }

//? if mc >= 26
    private static void renderCelestialBodies(GuiGraphicsExtractor g, int width, int height, ResolvedState s, Palette pal) {
//? else
//?~     private static void renderCelestialBodies(GuiGraphics g, int width, int height, ResolvedState s, Palette pal) {
//? end
        float hour = s.hourOfDay();

        // Sun: rises ~05:00, zenith ~12:30, sets ~19:12
        if (hour >= 5.0f && hour <= 19.2f) {
            float progress = clamp01((hour - 5.0f) / 14.2f);
            float arc = (float) Math.sin(progress * Math.PI);
            float fade = smoothstep(Math.min(progress * 6f, (1f - progress) * 6f));
            int cx = Math.round(width * (0.10f + 0.80f * progress));
            int cy = Math.round(height * (0.76f - 0.62f * arc));
            int sunColor = mixRgb(pal.glowRgb(), 0xfff8e6, arc * 0.55f);
            drawSoftDisc(g, cx, cy, 42, Math.round(0x0b * fade), sunColor);
            drawSoftDisc(g, cx, cy, 24, Math.round(0x14 * fade), sunColor);
            drawSoftDisc(g, cx, cy, 12, Math.round(0x22 * fade), sunColor);
            drawSoftDisc(g, cx, cy, 5, Math.round(0x3c * fade), 0xfffdf5);
        }

        // Moon: visible 18:00 -> 06:00 with real lunar phase
        float moonHour = hour >= 18.0f ? (hour - 18.0f) : (hour <= 6.0f ? hour + 6.0f : -1f);
        if (moonHour >= 0f && moonHour <= 12.0f) {
            float progress = moonHour / 12.0f;
            float arc = (float) Math.sin(progress * Math.PI);
            float fade = smoothstep(Math.min(progress * 5f, (1f - progress) * 5f));
            int cx = Math.round(width * (0.14f + 0.72f * progress));
            int cy = Math.round(height * (0.72f - 0.56f * arc));
            int moonGlow = mixRgb(pal.glowRgb(), 0xe8f0ff, 0.45f);
            drawSoftDisc(g, cx, cy, 34, Math.round(0x0a * fade), moonGlow);
            drawSoftDisc(g, cx, cy, 20, Math.round(0x13 * fade), moonGlow);
            drawMoonPhaseDisc(g, cx, cy, 6, s.moonPhase(), Math.round(0x52 * fade), 0xf5f4e6);
        }
    }

//? if mc >= 26
    private static void drawSoftDisc(GuiGraphicsExtractor g, int cx, int cy, int r, int alpha, int rgb) {
//? else
//?~     private static void drawSoftDisc(GuiGraphics g, int cx, int cy, int r, int alpha, int rgb) {
//? end
        if (alpha <= 1 || r <= 0) return;
        int col = argb(alpha, rgb);
        int step = r > 16 ? 2 : 1;
        for (int dy = -r; dy <= r; dy += step) {
            int dx = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            if (dx > 0) g.fill(cx - dx, cy + dy, cx + dx, cy + dy + step, col);
        }
    }

//? if mc >= 26
    private static void drawMoonPhaseDisc(GuiGraphicsExtractor g, int cx, int cy, int r, float phase, int alpha, int rgb) {
//? else
//?~     private static void drawMoonPhaseDisc(GuiGraphics g, int cx, int cy, int r, float phase, int alpha, int rgb) {
//? end
        if (alpha <= 1) return;
        int lit = argb(alpha, rgb);
        double cosPhase = Math.cos(phase * Math.PI * 2.0);
        boolean waxing = phase < 0.5f;
        for (int dy = -r; dy <= r; dy++) {
            float halfW = (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            if (halfW < 0.5f) continue;
            int xLeft = Math.round(cx - halfW);
            int xRight = Math.round(cx + halfW);
            int terminator = Math.round(cx + (float) (halfW * cosPhase * (waxing ? 1.0 : -1.0)));
            int start = waxing ? Math.max(xLeft, terminator) : xLeft;
            int end = waxing ? xRight : Math.min(xRight, terminator);
            if (end > start) g.fill(start, cy + dy, end, cy + dy + 1, lit);
        }
    }

//? if mc >= 26
    private static void renderHorizonSilhouette(GuiGraphicsExtractor g, int width, int height, ResolvedState s, Palette pal) {
//? else
//?~     private static void renderHorizonSilhouette(GuiGraphics g, int width, int height, ResolvedState s, Palette pal) {
//? end
        int baseH = Math.max(22, height / 9);
        int slice = Math.max(4, width / 96);
        int farColor = argb(0x22, pal.ridgeRgb());
        int nearColor = argb(0x2e, mixRgb(pal.ridgeRgb(), pal.sidebarBg(), 0.45f));
        float seasonShift = s.primarySeason().ordinal() * 1.35f;
        for (int x = 0; x < width; x += slice) {
            float u = x / (float) width;
            float farWave = (float) (Math.sin(u * 5.2 + seasonShift) * 0.45
                + Math.sin(u * 11.7 + 1.1) * 0.25 + 0.55);
            float nearWave = (float) (Math.sin(u * 7.8 + 2.4 + seasonShift) * 0.35
                + Math.cos(u * 15.3) * 0.18 + 0.38);
            int x1 = Math.min(width, x + slice);
            int yFar = height - Math.max(6, Math.round(baseH * farWave));
            int yNear = height - Math.max(4, Math.round(baseH * 0.68f * nearWave));
            g.fill(x, yFar, x1, height, farColor);
            g.fill(x, yNear, x1, height, nearColor);
        }
    }

//? if mc >= 26
    private static void renderStarfield(GuiGraphicsExtractor g, int width, int height, float t,
                                        Palette pal, float weight) {
//? else
//?~     private static void renderStarfield(GuiGraphics g, int width, int height, float t,
//?~                                         Palette pal, float weight) {
//? end
        int starLimitY = height * 72 / 100;
        int starRgb = mixRgb(pal.glowRgb(), 0xf4f8ff, 0.55f);
        for (int i = 0; i < 24; i++) {
            int px = Math.floorMod(Math.round(PX[i] * width), width);
            int py = Math.floorMod(Math.round(PY[i] * starLimitY), Math.max(1, starLimitY));
            float twinkle = 0.25f + 0.75f * (0.5f + 0.5f * (float) Math.sin(t * (0.8f + PSPEED[i] * 0.7f) + PPHASE[i]));
            int a = Math.round(0x52 * weight * twinkle * PDEPTH[i]);
            if (a <= 2) continue;
            int col = argb(a, starRgb);
            if (i % 7 == 0 && PDEPTH[i] > 0.75f) {
                g.fill(px, py - 1, px + 1, py + 2, col);
                g.fill(px - 1, py, px + 2, py + 1, col);
            } else {
                g.fill(px, py, px + 1, py + 1, col);
            }
        }
        float cycle = t % 12.0f;
        if (cycle < 0.75f && weight > 0.35f) {
            float p = cycle / 0.75f;
            float fade = (float) Math.sin(p * Math.PI) * weight;
            int seedIdx = (int) (t / 12.0f) & 7;
            int sx = Math.round(width * (0.18f + seedIdx * 0.08f) + p * width * 0.16f);
            int sy = Math.round(height * (0.10f + (seedIdx % 3) * 0.07f) + p * height * 0.10f);
            for (int k = 0; k < 5; k++) {
                int a = Math.round((0x48 - k * 8) * fade);
                if (a > 2) g.fill(sx - k * 3, sy - k * 2, sx - k * 3 + 2, sy - k * 2 + 1, argb(a, starRgb));
            }
        }
    }

//? if mc >= 26
    private static void renderSeasonParticles(GuiGraphicsExtractor g, int width, int height, float t,
                                              Season season, float hour, float sunHeight, Palette pal, float seasonWeight) {
//? else
//?~     private static void renderSeasonParticles(GuiGraphics g, int width, int height, float t,
//?~                                               Season season, float hour, float sunHeight, Palette pal, float seasonWeight) {
//? end
        int spanH = height + 16;
        float nightWeight = smoothstep((-sunHeight - 0.02f) / 0.42f);
        float dayWeight = 1f - nightWeight;

        switch (season) {
            case SPRING -> {
                float petalWeight = seasonWeight * (0.35f + 0.65f * dayWeight);
                for (int i = 0; i < 16; i++) {
                    float depth = PDEPTH[i];
                    float x = PX[i] * width + (float) Math.sin(t * 0.75f + PPHASE[i]) * (12f * depth) + t * 5f * depth;
                    float y = PY[i] * spanH + t * (10f * PSPEED[i] * depth);
                    int px = Math.floorMod(Math.round(x), width);
                    int py = Math.floorMod(Math.round(y), spanH) - 8;
                    int a = Math.round(0x4a * petalWeight * depth);
                    if (a <= 2) continue;
                    int c = argb(a, (i & 1) == 0 ? 0xf2a6be : 0xf7cdd9);
                    g.fill(px, py, px + 2, py + 1, c);
                    g.fill(px + 1, py + 1, px + 3, py + 2, c);
                }
                float rainWeight = seasonWeight * gaussian(hour >= 12f ? hour : hour + 24f, 21.0f, 2.2f);
                if (rainWeight > 0.06f) {
                    for (int i = 0; i < 20; i++) {
                        float prog = t * 46f * PSPEED[i];
                        int px = Math.floorMod(Math.round(PX[i] * width - prog * 0.22f), width);
                        int py = Math.floorMod(Math.round(PY[i] * spanH + prog), spanH) - 6;
                        int a = Math.round(0x3a * rainWeight * PDEPTH[i]);
                        if (a > 2) g.fill(px, py, px + 1, py + 5, argb(a, 0x8ce0d8));
                    }
                }
            }
            case SUMMER -> {
                if (dayWeight > 0.05f) {
                    for (int i = 0; i < 14; i++) {
                        float depth = PDEPTH[i];
                        float x = PX[i] * width + (float) Math.sin(t * 0.65f + PPHASE[i]) * 9f;
                        float y = PY[i] * spanH - t * (6f * PSPEED[i] * depth);
                        int px = Math.floorMod(Math.round(x), width);
                        int py = Math.floorMod(Math.round(y), spanH) - 6;
                        float pulse = 0.45f + 0.55f * (float) Math.sin(t * 1.4f + PPHASE[i]);
                        int a = Math.round(0x38 * seasonWeight * dayWeight * pulse * depth);
                        if (a > 2) g.fill(px, py, px + 2, py + 2, argb(a, pal.glowRgb()));
                    }
                }
                if (nightWeight > 0.05f) {
                    for (int i = 0; i < 18; i++) {
                        float depth = PDEPTH[i];
                        float x = PX[i] * width + (float) Math.sin(t * 0.85f + PPHASE[i]) * (18f * depth);
                        float y = (0.28f + PY[i] * 0.68f) * height + (float) Math.cos(t * 0.6f + PPHASE[i] * 1.3f) * 10f;
                        int px = Math.floorMod(Math.round(x), width);
                        int py = Math.floorMod(Math.round(y), height);
                        float pulse = 0.25f + 0.75f * (0.5f + 0.5f * (float) Math.sin(t * (1.3f + PSPEED[i]) + PPHASE[i]));
                        float w = seasonWeight * nightWeight * pulse * depth;
                        int haloA = Math.round(0x22 * w);
                        int coreA = Math.round(0x62 * w);
                        int rgb = (i % 3 == 0) ? 0x9ef08a : 0xdef268;
                        if (haloA > 2) g.fill(px - 1, py - 1, px + 2, py + 2, argb(haloA, rgb));
                        if (coreA > 2) g.fill(px, py, px + 1, py + 1, argb(coreA, 0xf7ffad));
                    }
                }
            }
            case AUTUMN -> {
                float leafWeight = seasonWeight * (0.45f + 0.55f * (1f - nightWeight * 0.6f));
                for (int i = 0; i < 16; i++) {
                    float depth = PDEPTH[i];
                    float x = PX[i] * width + (float) Math.sin(t * 0.65f + PPHASE[i]) * (16f * depth) + t * 4f * depth;
                    float y = PY[i] * spanH + t * (11f * PSPEED[i] * depth);
                    int px = Math.floorMod(Math.round(x), width);
                    int py = Math.floorMod(Math.round(y), spanH) - 8;
                    int a = Math.round(0x4a * leafWeight * depth);
                    if (a <= 2) continue;
                    int rgb = (i % 3 == 0) ? 0xe06938 : (i % 3 == 1) ? 0xeba644 : 0xd48348;
                    int c = argb(a, rgb);
                    g.fill(px + 1, py, px + 2, py + 3, c);
                    g.fill(px, py + 1, px + 3, py + 2, c);
                }
            }
            case WINTER -> {
                for (int i = 0; i < 24; i++) {
                    float depth = PDEPTH[i];
                    float x = PX[i] * width + (float) Math.sin(t * 0.7f + PPHASE[i]) * (11f * depth);
                    float y = PY[i] * spanH + t * (13f * PSPEED[i] * depth);
                    int px = Math.floorMod(Math.round(x), width);
                    int py = Math.floorMod(Math.round(y), spanH) - 8;
                    int a = Math.round(0x4e * seasonWeight * depth);
                    if (a <= 2) continue;
                    int rgb = (i & 1) == 0 ? 0xeaf3fc : 0xaac4de;
                    int c = argb(a, rgb);
                    if (depth > 0.82f && i % 3 == 0) {
                        g.fill(px, py - 1, px + 1, py + 2, c);
                        g.fill(px - 1, py, px + 2, py + 1, c);
                    } else {
                        int sz = depth > 0.65f ? 2 : 1;
                        g.fill(px, py, px + sz, py + sz, c);
                    }
                }
            }
        }
    }
}
