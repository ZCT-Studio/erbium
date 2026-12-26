// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
//? if mc >= 26.4
//?~ import net.minecraft.core.Holder;
//?~ import net.minecraft.sounds.SoundEvent;
//? elif mc >= 1.21.2
//?~ import net.minecraft.sounds.SoundEvent;
//? end
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
//? elif mc >= 1.21.2
//?~ import net.minecraft.client.gui.GuiGraphics;
//?~ import net.minecraft.client.gui.components.toasts.ToastManager;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//?~ import net.minecraft.client.gui.components.toasts.ToastComponent;
//? end
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class ErbiumToast implements Toast {
    private static final int ERBIUM_PINK = 0xffffadc9;
    private static final int BG_COLOR = 0xb8281c26;
    private static final int BORDER_INNER = 0x669b637e;
    private static final int DESC_COLOR = 0xffe4d6df;
    private static final long DISPLAY_TIME_MS = 5000L;
    private static final int ICON_SIZE = 16;
    private static final int TEXT_X = 30;
    private static final int DEFAULT_TOAST_W = 196;

    private static final String[] ANDROID_ICON = {
        "...G......G...",
        "....G....G....",
        "...GGGGGGGG...",
        "..GGGGGGGGGG..",
        ".GGGWGGGGWGGG.",
        ".GGGGGGGGGGGG.",
        "..............",
        "G.GGGGGGGGGG.G",
        "G.GGGGGGGGGG.G",
        "G.GGGGGGGGGG.G",
        "G.GGGGGGGGGG.G",
        "..GGGGGGGGGG..",
        "....GG..GG....",
        "....GG..GG...."
    };

    private static final String[] PEACE_ICON = {
        "....GGGGGG....",
        "..GG......GG..",
        ".G....GG....G.",
        ".G....GG....G.",
        "G.....GG.....G",
        "G.....GG.....G",
        "G.....GG.....G",
        "G....GGGG....G",
        "G...GG..GG...G",
        ".G.GG.GG.GG.G.",
        ".GG...GG...GG.",
        "..GG..GG..GG..",
        "....GGGGGG....",
        ".............."
    };

    private static final String[] HANDS_ICON = {
        ".PP..PP..PP...",
        ".PP..PP..PP...",
        ".PP..PP..PP.PP",
        ".PPPPPPPPPP.PP",
        ".PPPPPPPPPPPP.",
        "..PPPPPPPPPP..",
        "..PPWWPPWWPP..",
        "..PPPPPPPPPP..",
        "...PPPPPPPP...",
        "...PPGGGGPP...",
        "....PPPPPP....",
        "....PPPPPP....",
        "..............",
        ".............."
    };

    private static final String[] MOUSE_ICON = {
        "....WWWWWW....",
        "...WBBBBBBW...",
        "..WBBWBBWBBW..",
        "..WBBWBBWBBW..",
        "..WBBWWWWBBW..",
        "..WBBBBBBBBW..",
        "..WBBBBBBBBW..",
        "..WBBBBBBBBW..",
        "..WBBBBBBBBW..",
        "..WBBBBBBBBW..",
        "...WBBBBBBW...",
        "....WWWWWW....",
        "..............",
        ".............."
    };

    private static final String[] CLOCK_ICON = {
        "....YYYYYY....",
        "..YYWWWWWWYY..",
        ".YWWWWWWWWWWY.",
        ".YWWWWBBWWWWY.",
        "YWWWWWBBWWWWWY",
        "YWWWWWBBWWWWWY",
        "YWWWWWBBWWWWWY",
        "YWWWWWBBBBBWY.",
        "YWWWWWWWWWWWY.",
        ".YWWWWWWWWWWY.",
        ".YWWWWWWWWWWY.",
        "..YYWWWWWWYY..",
        "....YYYYYY....",
        ".............."
    };

    private static final String[] SODIUM_ICON = {
        ".LLLLGGGGGGGG.",
        "LBBBBBBBBBBBBG",
        "LBBLBLBBBBBBBG",
        "LBBLBLBBBBBBBG",
        "LBBBBBBBBBBBBG",
        "LBWBBWBBBBBBBG",
        "LBWWBWBBWWBBBG",
        "LBWBWWBBBBWBBG",
        "LBWBBWBBWWWBBG",
        "LBWBBWBWBBWBBG",
        "LBWBBWBBWWWBBG",
        "LBBBBBBBBBBBBG",
        "GBBBBBBBBBBBBG",
        ".GGGGGGGGGGGG."
    };

    private static final String[] ERBIUM_ICON = {
        "..PPPPPPPPPP..",
        ".PPPPPPPPPPPP.",
        ".PPP......PPP.",
        ".PP.PPPPPP.PP.",
        "....PPPPPP.PP.",
        "......PPPP.PP.",
        "......PPPP.PP.",
        "......PPPP.PP.",
        "......PPPP.PP.",
        "......PPPP.PP.",
        "......PPPPPPP.",
        ".......PPPPP..",
        "........PPP...",
        ".............."
    };

    private static final String[] F24_ICON = {
        ".DDDDDDDD.....",
        "DBBBBBBBBD....",
        "DBDDDBDBBD....",
        "DBDBBBDBBD....",
        "DBB.YYYYYYYYY.",
        "DBBYBBBBBBBBBY",
        "DBBYWWWBWBWWWY",
        "DBBYWBBBWBBBWY",
        ".DDYWWBBWBWWWY",
        "...YWBBBWBWBBY",
        "...YWBBBWBWWWY",
        "...YBBBBBBBBBY",
        "....YYYYYYYYY.",
        ".............."
    };

    private static final String[] SPARKLE_ICON = {
        "......YY......",
        "......YY......",
        "..W..YWWY.....",
        ".WWW.YWWY.....",
        "..W.YYWWYY....",
        "...YYYWWYYY...",
        ".YYYYWWWWYYYY.",
        ".YYYYWWWWYYYY.",
        "...YYYWWYYY...",
        "....YYWWYY.W..",
        ".....YWWY.WWW.",
        ".....YWWY..W..",
        "......YY......",
        "......YY......"
    };

    private static final String[] SLASHED_KEYBOARD_ICON = {
        "..............",
        ".RR...........",
        "..RR..........",
        ".WWRRWWWWWWWW.",
        "WBBBRRBBBBBBBW",
        "WBWBBRRWBWBWBW",
        "WBBBBBRRBBBBBW",
        "WBWBWBBRRWBWBW",
        "WBBBBBBBRRBBBW",
        "WBBWWWWWWRRBBW",
        ".WWWWWWWWWRRW.",
        "...........RR.",
        "............RR",
        ".............."
    };

    private static final String[] HOURGLASS_ICON = {
        "..YYYYYYYYYY..",
        "..YBBBBBBBBY..",
        "...YWWCCWWY...",
        "...YWCCCCWY...",
        "....YWCCWY....",
        ".....YCCY.....",
        "......CC......",
        "......CC......",
        ".....YPCY.....",
        "....YPPCPY....",
        "...YPPCCPPY...",
        "...YPPPPPPY...",
        "..YBBBBBBBBY..",
        "..YYYYYYYYYY.."
    };

    private static final String[] PEARL_BLOCK_ICON = {
        "......WW...W..",
        "....WWLLWWWW..",
        "..WWLLLLLLWW..",
        ".WLLPPPPPPVLW.",
        ".WPPWWWWWWVVW.",
        ".WPPPW..WVVVW.",
        ".WPPPPWWVVVVW.",
        ".WPPPPWWVVVVW.",
        ".WPPPPWWVVVVW.",
        ".WPPPPWWVVVVW.",
        "..WPPPWWVVVW..",
        "....WPWWVW....",
        "......WW......",
        ".............."
    };

    private static final String[] OPTICAL_FIBER_ICON = {
        ".........C.W..",
        "......W.VCW...",
        ".....CVVVV....",
        "....VVV.VV.W..",
        "...VVV.CV.CV..",
        "...VV.CVVVV...",
        "..VV.CVVVV....",
        "..BVVVVVV.....",
        ".BVVVVV.......",
        ".BVVV.........",
        "..BB..........",
        "..............",
        "..............",
        ".............."
    };

    private static final String[] CHRISTMAS_TREE_ICON = {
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

    private final Component header;
    private final Component title;
    private final Component description;
    private final int titleColor;
    private final ErbiumAchievement.Icon achievementIcon;
    private final int[] themeSwatch;
    private final ErbiumAchievement.Sound sound;
    private final int toastWidth;
    private final int toastHeight;
    private final List<FormattedCharSequence> titleLines;
    private final List<FormattedCharSequence> descLines;

//? if mc >= 1.21.2
    private static final java.util.List<ErbiumToast> ACTIVE_TOASTS = new java.util.ArrayList<>();
    private Toast.Visibility wantedVisibility = Toast.Visibility.SHOW;
    private int virtualSlot = -1;
    private float animatedY = Float.NaN;
    private long lastYFrameNs = 0L;
    private long lastSeenNs = 0L;
//? end

    private ErbiumToast(Component header, Component title, Component description, int titleColor,
                        ErbiumAchievement.Icon achievementIcon, int[] themeSwatch, ErbiumAchievement.Sound sound) {
        this.header = header;
        this.title = title;
        this.description = description;
        this.titleColor = titleColor;
        this.achievementIcon = achievementIcon;
        this.themeSwatch = themeSwatch;
        this.sound = sound;
        Font font = Minecraft.getInstance().font;
        int needed = Math.max(font.width(header), Math.min(240, Math.max(font.width(title), font.width(description))));
        this.toastWidth = Math.max(DEFAULT_TOAST_W, Math.min(278, TEXT_X + needed + 10));
        int maxTextW = this.toastWidth - TEXT_X - 8;
        this.titleLines = font.split(title, maxTextW);
        this.descLines = font.split(description, maxTextW);
        int extraLines = Math.max(0, this.titleLines.size() + this.descLines.size() - 2);
        this.toastHeight = extraLines == 0 ? 32 : 32 + extraLines * 9;
    }

    static ErbiumToast achievement(ErbiumAchievement achievement) {
        return achievement(achievement, null);
    }

    static ErbiumToast achievement(ErbiumAchievement achievement, ClientErbium client) {
        return new ErbiumToast(
            Translations.label("toast.achievement_unlocked"),
            ErbiumAchievements.titleComponent(achievement, client, true),
            Translations.label(achievement.descriptionKey()),
            achievement.resolvedToastTitleColor(),
            achievement.icon(),
            null,
            achievement.rarity().sound()
        );
    }

    static ErbiumToast wheelCompatibility(Component title) {
        return new ErbiumToast(Translations.label("unified.wheel_warning_title"), title,
            Translations.label("unified.wheel_warning"), 0xFFFFC857, null, null, null);
    }

    static ErbiumToast theme(ErbiumTheme theme) {
        return new ErbiumToast(
            Translations.label("toast.theme_unlocked"),
            Translations.label(theme.nameKey()),
            Translations.label(theme.unlockHintKey()),
            ErbiumAchievement.DEFAULT_TITLE_COLOR,
            null,
            theme.previewColors(),
            ErbiumAchievement.Sound.COMMON
        );
    }

    private static final long SOUND_COOLDOWN_NS = 250_000_000L;
    private static ErbiumAchievement.Sound pendingSound;
    private static ErbiumAchievement.Sound lastPlayedSound;
    private static long lastPlayedAtNs;

    static void show(Minecraft minecraft, ErbiumToast toast) {
        if (minecraft == null || toast == null) return;
        queueSound(toast.sound);
        ClientGui.toasts(minecraft).addToast(toast);
    }

    private static void queueSound(ErbiumAchievement.Sound sound) {
        if (sound == null) return;
        if (pendingSound == null || sound.ordinal() > pendingSound.ordinal()) {
            pendingSound = sound;
        }
    }

    static void flushPendingSound(Minecraft minecraft) {
        ErbiumAchievement.Sound sound = pendingSound;
        if (sound == null || minecraft == null) return;
        pendingSound = null;
        long now = System.nanoTime();
        if (lastPlayedSound != null && now - lastPlayedAtNs < SOUND_COOLDOWN_NS
                && sound.ordinal() <= lastPlayedSound.ordinal()) {
            return;
        }
        lastPlayedSound = sound;
        lastPlayedAtNs = now;
        playSound(minecraft, sound);
    }

    static void playSound(Minecraft minecraft, ErbiumAchievement.Sound sound) {
        if (sound == null || minecraft.getSoundManager() == null) return;
//? if mc >= 26.4
//?~         switch (sound) {
//?~             case COMMON -> minecraft.getSoundManager().play(
//?~                 SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
//?~             case UNCOMMON -> {
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(Holder.direct(SoundEvents.EXPERIENCE_ORB_PICKUP), 1.15f, 0.7f));
//?~             }
//?~             case RARE -> {
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(Holder.direct(SoundEvents.PLAYER_LEVELUP), 1.2f, 0.55f));
//?~             }
//?~             case EPIC -> {
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(Holder.direct(SoundEvents.BEACON_POWER_SELECT), 1.15f, 0.9f));
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(Holder.direct(SoundEvents.EXPERIENCE_ORB_PICKUP), 1.45f, 0.45f));
//?~             }
//?~             case LEGENDARY -> minecraft.getSoundManager().play(
//?~                 SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f));
//?~             case COLLECTOR -> {
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.25f, 0.9f));
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(Holder.direct(SoundEvents.PLAYER_LEVELUP), 1.5f, 0.65f));
//?~                 minecraft.getSoundManager().play(
//?~                     SimpleSoundInstance.forUI(Holder.direct(SoundEvents.FIREWORK_ROCKET_TWINKLE), 1.2f, 0.75f));
//?~             }
//?~         }
//? else
        switch (sound) {
            case COMMON -> minecraft.getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
            case UNCOMMON -> {
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.15f, 0.7f));
            }
            case RARE -> {
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.2f, 0.55f));
            }
            case EPIC -> {
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0f, 1.0f));
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.BEACON_POWER_SELECT, 1.15f, 0.9f));
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.45f, 0.45f));
            }
            case LEGENDARY -> minecraft.getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f));
            case COLLECTOR -> {
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.25f, 0.9f));
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.5f, 0.65f));
                minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.2f, 0.75f));
            }
        }
//? end
    }

    @Override public int width() { return toastWidth; }
    @Override public int height() { return toastHeight; }

//? if mc >= 26.4
//?~     @Override public Holder<SoundEvent> getSoundEvent() { return null; }
//? elif mc >= 1.21.2
//?~     @Override public SoundEvent getSoundEvent() { return null; }
//? end

//? if mc >= 1.21.2
    @Override public Toast.Visibility getWantedVisibility() { return wantedVisibility; }

    @Override public void update(ToastManager manager, long fullyVisibleForMs) {
        lastSeenNs = System.nanoTime();
        double mult = manager.getNotificationDisplayTimeMultiplier();
        wantedVisibility = fullyVisibleForMs >= DISPLAY_TIME_MS * mult
            ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }

    private int slotSpan() {
        return Math.max(1, (toastHeight + 31) / 32);
    }

    private static boolean overlapsActive(int start, int span) {
        int end = start + span;
        for (ErbiumToast other : ACTIVE_TOASTS) {
            int oStart = other.virtualSlot;
            int oEnd = oStart + other.slotSpan();
            if (start < oEnd && oStart < end) return true;
        }
        return false;
    }

    @Override public float yPos(int firstSlotIndex) {
        long now = System.nanoTime();
        lastSeenNs = now;
        ACTIVE_TOASTS.removeIf(t -> t != this && now - t.lastSeenNs > 1_000_000_000L);
        if (virtualSlot < 0) {
            int span = slotSpan();
            int slot = firstSlotIndex;
            while (overlapsActive(slot, span)) {
                slot++;
            }
            virtualSlot = slot;
            ACTIVE_TOASTS.add(this);
            ACTIVE_TOASTS.sort(java.util.Comparator.comparingInt(t -> t.virtualSlot));
        }
        float targetY = 0f;
        int prevEndSlot = -1;
        for (ErbiumToast other : ACTIVE_TOASTS) {
            float y = (prevEndSlot >= 0 && other.virtualSlot == prevEndSlot)
                ? targetY
                : other.virtualSlot * 32f;
            if (other == this) {
                targetY = y;
                break;
            }
            targetY = y + other.toastHeight + 2;
            prevEndSlot = other.virtualSlot + other.slotSpan();
        }
        if (Float.isNaN(animatedY)) {
            animatedY = targetY;
        } else {
            double dt = lastYFrameNs == 0L ? 0.016 : Math.min(0.1, (now - lastYFrameNs) * 1.0e-9);
            float factor = (float) (1.0 - Math.exp(-14.0 * dt));
            animatedY += (targetY - animatedY) * factor;
            if (Math.abs(targetY - animatedY) < 0.25f) animatedY = targetY;
        }
        lastYFrameNs = now;
        return animatedY;
    }

    @Override public void onFinishedRendering() {
        int freedStart = virtualSlot;
        int freedSpan = slotSpan();
        ACTIVE_TOASTS.remove(this);
        virtualSlot = -1;
        if (freedStart < 0) return;
        ACTIVE_TOASTS.sort(java.util.Comparator.comparingInt(t -> t.virtualSlot));
        int cursor = freedStart + freedSpan;
        for (ErbiumToast other : ACTIVE_TOASTS) {
            if (other.virtualSlot < cursor) continue;
            if (other.virtualSlot == cursor) {
                int span = other.slotSpan();
                other.virtualSlot -= freedSpan;
                cursor += span;
            } else {
                break;
            }
        }
    }
//? end

//? if mc >= 26
    @Override public void extractRenderState(GuiGraphicsExtractor g, Font font, long fullyVisibleForMs) {
        drawToast(g, font);
    }
//? elif mc >= 1.21.2
//?~     @Override public void render(GuiGraphics g, Font font, long fullyVisibleForMs) {
//?~         drawToast(g, font);
//?~     }
//? else
//?~     @Override public Toast.Visibility render(GuiGraphics g, ToastComponent component, long fullyVisibleForMs) {
//?~         drawToast(g, component.getMinecraft().font);
//?~         double mult = component.getNotificationDisplayTimeMultiplier();
//?~         return fullyVisibleForMs >= DISPLAY_TIME_MS * mult
//?~             ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
//?~     }
//? end

//? if mc >= 26
    private void drawToast(GuiGraphicsExtractor g, Font font) {
//? else
//?~     private void drawToast(GuiGraphics g, Font font) {
//? end
        int w = toastWidth;
        int h = toastHeight;
        g.fill(0, 0, w, h, BG_COLOR);
        g.fill(0, 0, w, 1, ERBIUM_PINK);
        g.fill(0, h - 1, w, h, ERBIUM_PINK);
        g.fill(0, 1, 1, h - 1, ERBIUM_PINK);
        g.fill(w - 1, 1, w, h - 1, ERBIUM_PINK);
        g.fill(1, 1, 3, h - 1, ERBIUM_PINK);
        g.fill(3, 1, w - 1, 2, BORDER_INNER);

        int iconX = 9;
        int iconY = (h - ICON_SIZE) / 2;
        if (achievementIcon != null) {
            drawAchievementIcon(g, achievementIcon, iconX, iconY, false);
        } else if (themeSwatch != null) {
            drawThemeSwatchIcon(g, themeSwatch, iconX, iconY);
        } else {
            int center = iconX + ICON_SIZE / 2;
            g.fill(center - 1, iconY + 3, center + 1, iconY + ICON_SIZE - 6, titleColor);
            g.fill(center - 1, iconY + ICON_SIZE - 4, center + 1, iconY + ICON_SIZE - 2, titleColor);
        }

        int y = 3;
//? if mc >= 26
        g.text(font, header, TEXT_X, y, ERBIUM_PINK);
//? else
//?~         g.drawString(font, header, TEXT_X, y, ERBIUM_PINK);
//? end
        y += 9;
        for (FormattedCharSequence line : titleLines) {
//? if mc >= 26
            g.text(font, line, TEXT_X, y, titleColor);
//? else
//?~             g.drawString(font, line, TEXT_X, y, titleColor);
//? end
            y += 9;
        }
        for (FormattedCharSequence line : descLines) {
//? if mc >= 26
            g.text(font, line, TEXT_X, y, DESC_COLOR);
//? else
//?~             g.drawString(font, line, TEXT_X, y, DESC_COLOR);
//? end
            y += 9;
        }
    }

//? if mc >= 26
    static void drawChristmasTreeIcon(GuiGraphicsExtractor g, int x, int y) {
//? else
//?~     static void drawChristmasTreeIcon(GuiGraphics g, int x, int y) {
//? end
        for (int row = 0; row < CHRISTMAS_TREE_ICON.length; row++) {
            String line = CHRISTMAS_TREE_ICON[row];
            for (int col = 0; col < line.length(); col++) {
                int color = switch (line.charAt(col)) {
                    case 'G' -> 0xffd9b66f;
                    case 'P' -> 0xff123628;
                    case 'B' -> 0xffb83e46;
                    case 'T' -> 0xff6e4a2d;
                    default -> 0;
                };
                if (color != 0) g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

//? if mc >= 26
    static void drawAchievementIcon(GuiGraphicsExtractor g, ErbiumAchievement.Icon icon, int x, int y, boolean locked) {
//? else
//?~     static void drawAchievementIcon(GuiGraphics g, ErbiumAchievement.Icon icon, int x, int y, boolean locked) {
//? end
        if (icon == ErbiumAchievement.Icon.CHRISTMAS_TREE) {
            if (locked) {
                g.fill(x + 6, y + 2, x + 10, y + 4, 0xff6e6a60);
                g.fill(x + 5, y + 4, x + 11, y + 7, 0xff5a6660);
                g.fill(x + 4, y + 7, x + 12, y + 10, 0xff5a6660);
                g.fill(x + 3, y + 10, x + 13, y + 12, 0xff5a6660);
                g.fill(x + 7, y + 12, x + 9, y + 15, 0xff544c44);
            } else {
                drawChristmasTreeIcon(g, x + 3, y + 2);
            }
            return;
        }
        String[] bitmap = switch (icon) {
            case ANDROID -> ANDROID_ICON;
            case PEACE -> PEACE_ICON;
            case HANDS -> HANDS_ICON;
            case MOUSE -> MOUSE_ICON;
            case CLOCK -> CLOCK_ICON;
            case SODIUM -> SODIUM_ICON;
            case ERBIUM -> ERBIUM_ICON;
            case F24 -> F24_ICON;
            case SPARKLE -> SPARKLE_ICON;
            case SLASHED_KEYBOARD -> SLASHED_KEYBOARD_ICON;
            case HOURGLASS -> HOURGLASS_ICON;
            case PEARL_BLOCK -> PEARL_BLOCK_ICON;
            case OPTICAL_FIBER -> OPTICAL_FIBER_ICON;
            default -> ERBIUM_ICON;
        };
        for (int row = 0; row < bitmap.length; row++) {
            String line = bitmap[row];
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                if (c == '.') continue;
                int color = locked ? lockedPixelColor(c) : unlockedPixelColor(icon, c);
                g.fill(x + 1 + col, y + 1 + row, x + 2 + col, y + 2 + row, color);
            }
        }
    }

    private static int lockedPixelColor(char c) {
        return switch (c) {
            case 'W' -> 0xff9a969c;
            case 'B' -> 0xff3d3840;
            case 'D' -> 0xff56515a;
            case 'R' -> 0xff8a7a80;
            case 'C' -> 0xff788890;
            case 'V' -> 0xff7b7388;
            default -> 0xff6c6670;
        };
    }

    private static int unlockedPixelColor(ErbiumAchievement.Icon icon, char c) {
        return switch (c) {
            case 'G' -> icon == ErbiumAchievement.Icon.SODIUM ? 0xff3fd47e : ErbiumAchievements.ANDROID_GREEN;
            case 'L' -> icon == ErbiumAchievement.Icon.PEARL_BLOCK ? 0xfff2eeff : 0xff9affc4;
            case 'W' -> 0xffffffff;
            case 'P' -> (icon == ErbiumAchievement.Icon.HANDS || icon == ErbiumAchievement.Icon.HOURGLASS)
                ? 0xffb56cff : 0xffffadc9;
            case 'V' -> icon == ErbiumAchievement.Icon.OPTICAL_FIBER ? 0xff787de8 : 0xffc8a2ff;
            case 'Y' -> 0xfff2c14e;
            case 'D' -> 0xffb88c2e;
            case 'R' -> 0xffff5566;
            case 'C' -> icon == ErbiumAchievement.Icon.OPTICAL_FIBER ? 0xff6ce6ff : 0xff4de8ff;
            case 'B' -> icon == ErbiumAchievement.Icon.SODIUM ? 0xff182226
                : icon == ErbiumAchievement.Icon.CLOCK ? 0xff2b384c
                : icon == ErbiumAchievement.Icon.MOUSE ? 0xff3b4d5e : 0xff282032;
            default -> 0xffffffff;
        };
    }

//? if mc >= 26
    static void drawThemeSwatchIcon(GuiGraphicsExtractor g, int[] colors, int x, int y) {
//? else
//?~     static void drawThemeSwatchIcon(GuiGraphics g, int[] colors, int x, int y) {
//? end
        g.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, 0xff2d202a);
        if (colors == null || colors.length < 4) return;
        g.fill(x + 1, y + 1, x + 8, y + 8, colors[0]);
        g.fill(x + 8, y + 1, x + 15, y + 8, colors[1]);
        g.fill(x + 1, y + 8, x + 8, y + 15, colors[2]);
        g.fill(x + 8, y + 8, x + 15, y + 15, colors[3]);
    }
}
