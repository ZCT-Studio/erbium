// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import java.time.LocalDate;

record ErbiumAchievement(
    String id,
    String titleKey,
    String descriptionKey,
    Category category,
    Rarity rarity,
    int toastTitleColor,
    Icon icon,
    String unlocksThemeId,
    LocalDate limitedUntil
) {
    static final int MAX_RARITY = 5;
    static final int DEFAULT_TITLE_COLOR = 0xffffffff;

    enum Category {
        /** Locked: title + description visible. */
        PUBLIC,
        /** Locked: title visible, description hidden. */
        NORMAL,
        /** Locked: before deadline description only; after deadline title + description + retired badge. */
        LIMITED,
        /** Locked: icon only, title and description hidden. */
        EASTER_EGG
    }

    enum Sound {
        COMMON,
        UNCOMMON,
        RARE,
        EPIC,
        LEGENDARY,
        COLLECTOR
    }

    enum Rarity {
        COMMON(1, "rarity.common", 0xffe8e8ec, 0xff4a5258, Sound.COMMON),
        UNCOMMON(2, "rarity.uncommon", 0xff3ddc84, 0xff19874c, Sound.UNCOMMON),
        RARE(3, "rarity.rare", 0xff4da6ff, 0xff1a6ec7, Sound.RARE),
        EPIC(4, "rarity.epic", 0xffb56cff, 0xff7a34c9, Sound.EPIC),
        LEGENDARY(5, "rarity.legendary", 0xfff2c14e, 0xffb57d08, Sound.LEGENDARY),
        COLLECTOR(5, "rarity.collector", 0xffffc4e2, 0xffb84488, Sound.COLLECTOR);

        private final int stars;
        private final String labelKey;
        private final int colorDark;
        private final int colorLight;
        private final Sound sound;

        Rarity(int stars, String labelKey, int colorDark, int colorLight, Sound sound) {
            this.stars = stars;
            this.labelKey = labelKey;
            this.colorDark = colorDark;
            this.colorLight = colorLight;
            this.sound = sound;
        }

        int stars() { return stars; }
        String labelKey() { return labelKey; }
        int color(boolean lightTheme) { return lightTheme ? colorLight : colorDark; }
        Sound sound() { return sound; }
        boolean isCollector() { return this == COLLECTOR; }
    }

    enum Icon {
        CHRISTMAS_TREE,
        ANDROID,
        PEACE,
        HANDS,
        MOUSE,
        CLOCK,
        SODIUM,
        ERBIUM,
        F24,
        SPARKLE,
        SLASHED_KEYBOARD,
        HOURGLASS,
        PEARL_BLOCK,
        OPTICAL_FIBER
    }

    int resolvedToastTitleColor() {
        return toastTitleColor != DEFAULT_TITLE_COLOR ? toastTitleColor : rarity.color(false);
    }

    boolean isRetired() {
        return category == Category.LIMITED && limitedUntil != null && LocalDate.now().isAfter(limitedUntil);
    }

    boolean showsTitleWhenLocked() {
        return category == Category.PUBLIC || category == Category.NORMAL || isRetired();
    }

    boolean showsDescWhenLocked() {
        return category == Category.PUBLIC || category == Category.LIMITED;
    }
}
