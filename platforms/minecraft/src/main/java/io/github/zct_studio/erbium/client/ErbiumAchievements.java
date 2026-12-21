// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.Shortcut;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Central registry, trigger helpers, and display sorting for Erbium achievements.
 */
final class ErbiumAchievements {
    static final int ANDROID_GREEN = 0xff3ddc84;
    private static final Set<String> ERBIUM_CHORD_KEYS = Set.of(
        "key.keyboard.e", "key.keyboard.r", "key.keyboard.b",
        "key.keyboard.i", "key.keyboard.u", "key.keyboard.m"
    );
    static final String F24_KEY = "key.keyboard.f24";
    private static final Set<String> LEFT_ZONE_KEYS = collectLeftZoneKeys();
    private static final Set<String> FUNCTION_ZONE_KEYS = Set.of(
        "key.keyboard.print.screen", "key.keyboard.scroll.lock", "key.keyboard.pause",
        "key.keyboard.insert", "key.keyboard.home", "key.keyboard.page.up",
        "key.keyboard.delete", "key.keyboard.end", "key.keyboard.page.down",
        "key.keyboard.up", "key.keyboard.left", "key.keyboard.down", "key.keyboard.right"
    );

    private static Set<String> collectLeftZoneKeys() {
        var keys = new java.util.HashSet<String>();
        for (var spec : VisualKeyboardLayout.leftKeys(VisualKeyboardLayout.Platform.WINDOWS)) {
            keys.add(spec.keyName());
        }
        keys.add("key.keyboard.menu");
        keys.add("key.keyboard.application");
        return Set.copyOf(keys);
    }

    static final ErbiumAchievement CHRISTMAS_2026 = new ErbiumAchievement(
        "christmas_2026",
        "achievement.christmas_2026.title",
        "achievement.christmas_2026.desc",
        ErbiumAchievement.Category.LIMITED,
        ErbiumAchievement.Rarity.LEGENDARY,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.CHRISTMAS_TREE,
        ErbiumThemes.CHRISTMAS_2026.id(),
        LocalDate.of(2026, Month.DECEMBER, 25)
    );

    static final ErbiumAchievement ANDROID_DEV = new ErbiumAchievement(
        "android_dev",
        "achievement.android_dev.title",
        "achievement.android_dev.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.UNCOMMON,
        ANDROID_GREEN,
        ErbiumAchievement.Icon.ANDROID,
        null,
        null
    );

    static final ErbiumAchievement KEYBOARD_PEACE = new ErbiumAchievement(
        "keyboard_peace",
        "achievement.keyboard_peace.title",
        "achievement.keyboard_peace.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.COMMON,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.PEACE,
        null,
        null
    );

    static final ErbiumAchievement ALL_THUMBS = new ErbiumAchievement(
        "all_thumbs",
        "achievement.all_thumbs.title",
        "achievement.all_thumbs.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.EPIC,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.HANDS,
        null,
        null
    );

    static final ErbiumAchievement MOUSE_IS_KEYBOARD = new ErbiumAchievement(
        "mouse_is_keyboard",
        "achievement.mouse_is_keyboard.title",
        "achievement.mouse_is_keyboard.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.UNCOMMON,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.MOUSE,
        null,
        null
    );

    static final ErbiumAchievement BACK_TO_PAST = new ErbiumAchievement(
        "back_to_past",
        "achievement.back_to_past.title",
        "achievement.back_to_past.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.RARE,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.CLOCK,
        null,
        null
    );

    static final ErbiumAchievement PERIODIC_TABLE = new ErbiumAchievement(
        "periodic_table",
        "achievement.periodic_table.title",
        "achievement.periodic_table.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.COMMON,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.SODIUM,
        null,
        null
    );

    static final ErbiumAchievement BACK_TO_BASICS = new ErbiumAchievement(
        "back_to_basics",
        "achievement.back_to_basics.title",
        "achievement.back_to_basics.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.EPIC,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.ERBIUM,
        null,
        null
    );

    static final ErbiumAchievement LEGENDARY_F24 = new ErbiumAchievement(
        "legendary_f24",
        "achievement.legendary_f24.title",
        "achievement.legendary_f24.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.LEGENDARY,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.F24,
        null,
        null
    );

    static final ErbiumAchievement PERFECTIONIST = new ErbiumAchievement(
        "perfectionist",
        "achievement.perfectionist.title",
        "achievement.perfectionist.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.LEGENDARY,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.SPARKLE,
        null,
        null
    );

    static final ErbiumAchievement SILENCE_AT_LAST = new ErbiumAchievement(
        "silence_at_last",
        "achievement.silence_at_last.title",
        "achievement.silence_at_last.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.EPIC,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.SLASHED_KEYBOARD,
        null,
        null
    );

    static final ErbiumAchievement TIME_TRAVEL = new ErbiumAchievement(
        "time_travel",
        "achievement.time_travel.title",
        "achievement.time_travel.desc",
        ErbiumAchievement.Category.EASTER_EGG,
        ErbiumAchievement.Rarity.LEGENDARY,
        ErbiumAchievement.DEFAULT_TITLE_COLOR,
        ErbiumAchievement.Icon.HOURGLASS,
        null,
        null
    );

    private static final List<ErbiumAchievement> ALL = List.of(
        CHRISTMAS_2026,
        ANDROID_DEV,
        KEYBOARD_PEACE,
        ALL_THUMBS,
        MOUSE_IS_KEYBOARD,
        BACK_TO_PAST,
        PERIODIC_TABLE,
        BACK_TO_BASICS,
        LEGENDARY_F24,
        PERFECTIONIST,
        SILENCE_AT_LAST,
        TIME_TRAVEL
    );

    private ErbiumAchievements() {}

    static List<ErbiumAchievement> all() { return ALL; }

    static ErbiumAchievement byId(String id) {
        if (id == null) return null;
        for (ErbiumAchievement achievement : ALL) {
            if (achievement.id().equals(id)) return achievement;
        }
        return null;
    }

    /**
     * Unlocked achievements first (ordered by unlock timestamp, newest first),
     * then locked achievements ordered by rarity ascending (rarer ones further down).
     */
    static List<ErbiumAchievement> sortedForDisplay(ClientErbium client) {
        var list = new ArrayList<>(ALL);
        list.sort(Comparator
            .comparing((ErbiumAchievement a) -> !client.hasAchievement(a.id()))
            .thenComparing((a, b) -> {
                boolean ua = client.hasAchievement(a.id());
                if (ua) {
                    String ta = client.achievementUnlockedAt(a.id());
                    String tb = client.achievementUnlockedAt(b.id());
                    if (ta == null) ta = "";
                    if (tb == null) tb = "";
                    int cmp = tb.compareTo(ta);
                    if (cmp != 0) return cmp;
                } else {
                    int cmp = Integer.compare(a.rarity().stars(), b.rarity().stars());
                    if (cmp != 0) return cmp;
                }
                return Integer.compare(ALL.indexOf(a), ALL.indexOf(b));
            }));
        return list;
    }

    static void checkStartup(ClientErbium client) {
        LocalDate today = LocalDate.now();
        if (today.getYear() == 2026 && today.getMonth() == Month.DECEMBER && today.getDayOfMonth() == 25) {
            client.unlockAchievement(CHRISTMAS_2026);
        }
        if (isSodiumInstalled()) {
            client.unlockAchievement(PERIODIC_TABLE);
        }
    }

    static void checkShortcutSaved(ClientErbium client, String ref, Shortcut shortcut) {
        if (shortcut == null) return;
        boolean hasMouse = shortcut.keys().stream().anyMatch(key -> key.startsWith("key.mouse."));
        if (hasMouse && (shortcut.size() > 1 || !shortcut.modifiers().isEmpty())) {
            client.unlockAchievement(MOUSE_IS_KEYBOARD);
        }
        if ("manager".equals(ref) && shortcut.modifiers().isEmpty()
                && shortcut.keys().size() == ERBIUM_CHORD_KEYS.size()
                && Set.copyOf(shortcut.keys()).equals(ERBIUM_CHORD_KEYS)) {
            client.unlockAchievement(BACK_TO_BASICS);
        }
    }

    static boolean tracksTrigger(Shortcut shortcut) {
        return isAllThumbsShortcut(shortcut) || isF24Shortcut(shortcut);
    }

    static void checkShortcutTriggered(ClientErbium client, Shortcut shortcut) {
        if (isAllThumbsShortcut(shortcut)) {
            client.unlockAchievement(ALL_THUMBS);
        }
        if (isF24Shortcut(shortcut)) {
            client.unlockAchievement(LEGENDARY_F24);
        }
    }

    static boolean isF24Key(String key) {
        return F24_KEY.equals(key);
    }

    private static boolean isF24Shortcut(Shortcut shortcut) {
        return shortcut != null && shortcut.keys().contains(F24_KEY);
    }

    private static boolean isAllThumbsShortcut(Shortcut shortcut) {
        if (shortcut == null) return false;
        boolean hasLeft = !shortcut.modifiers().isEmpty();
        boolean hasFunction = false;
        boolean hasNumpad = false;
        boolean hasMouse = false;
        for (String key : shortcut.keys()) {
            if (key == null) continue;
            if (key.startsWith("key.mouse.")) {
                hasMouse = true;
            } else if (key.startsWith("key.keyboard.keypad.") || "key.keyboard.num.lock".equals(key)) {
                hasNumpad = true;
            } else if (FUNCTION_ZONE_KEYS.contains(key)) {
                hasFunction = true;
            } else if (LEFT_ZONE_KEYS.contains(key)) {
                hasLeft = true;
            }
        }
        return hasLeft && hasFunction && hasNumpad && hasMouse;
    }

    private static boolean isSodiumInstalled() {
        ClassLoader loader = ErbiumAchievements.class.getClassLoader();
        for (String className : List.of(
            "net.caffeinemc.mods.sodium.client.SodiumClientMod",
            "me.jellysquid.mods.sodium.client.SodiumClientMod"
        )) {
            try {
                Class.forName(className, false, loader);
                return true;
            } catch (ClassNotFoundException | LinkageError ignored) {
            }
        }
        return false;
    }
}
