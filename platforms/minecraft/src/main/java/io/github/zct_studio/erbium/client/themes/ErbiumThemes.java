// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

import java.util.List;

public final class ErbiumThemes {
    public static final ErbiumTheme ERBIUM = new ErbiumDefaultTheme();
    public static final ErbiumTheme ERBIUM_SEASONS = new ErbiumSeasonsTheme();
    public static final ErbiumTheme ER2O3 = new Er2O3Theme();
    public static final ErbiumTheme OPTICAL_FIBER = new OpticalFiberTheme();
    public static final ErbiumTheme ERBIUM_ENCOUNTER = new ErbiumEncounterTheme();
    public static final ErbiumTheme CHRISTMAS_ANNUAL = new ChristmasAnnualTheme();

    private static final List<ErbiumTheme> ALL = List.of(
        ERBIUM, ERBIUM_SEASONS, ER2O3, OPTICAL_FIBER, ERBIUM_ENCOUNTER, CHRISTMAS_ANNUAL
    );

    static {
        ErbiumSeasonsTheme.registerFestival(NewYear2027Festival.INSTANCE);
    }

    private ErbiumThemes() {}

    public static List<ErbiumTheme> all() { return ALL; }

    public static ErbiumTheme defaultTheme() { return ERBIUM; }

    public static String normalizeId(String id) {
        return "christmas_2026".equals(id) ? CHRISTMAS_ANNUAL.id() : id;
    }

    public static ErbiumTheme byId(String id) {
        String normalized = normalizeId(id);
        if (normalized == null) return ERBIUM;
        for (ErbiumTheme theme : ALL) {
            if (theme.id().equals(normalized)) return theme;
        }
        return ERBIUM;
    }
}
