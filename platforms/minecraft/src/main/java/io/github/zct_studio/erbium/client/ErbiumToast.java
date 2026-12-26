// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import io.github.zct_studio.erbium.client.themes.ErbiumThemes;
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

    private final Component header;
    private final Component title;
    private final Component description;
    private final int titleColor;
    private final ErbiumAchievement.Icon achievementIcon;
    private final int[] themeSwatch;
    private final ProfileLibrary.Card profileCard;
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
        this(header, title, description, titleColor, achievementIcon, themeSwatch, null, sound);
    }

    private ErbiumToast(Component header, Component title, Component description, int titleColor,
                        ErbiumAchievement.Icon achievementIcon, int[] themeSwatch, ProfileLibrary.Card profileCard,
                        ErbiumAchievement.Sound sound) {
        this.header = header;
        this.title = title;
        this.description = description;
        this.titleColor = titleColor;
        this.achievementIcon = achievementIcon;
        this.themeSwatch = themeSwatch;
        this.profileCard = profileCard;
        this.sound = sound;
        Font font = Minecraft.getInstance().font;
        int needed = Math.max(font.width(header), Math.min(240, Math.max(font.width(title), font.width(description))));
        this.toastWidth = Math.max(DEFAULT_TOAST_W, Math.min(278, TEXT_X + needed + 10));
        int maxTextW = this.toastWidth - TEXT_X - 8;
        this.titleLines = title.getString().isEmpty() ? List.of() : font.split(title, maxTextW);
        this.descLines = description.getString().isEmpty() ? List.of() : font.split(description, maxTextW);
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

    static ErbiumToast profileSwitch(ProfileLibrary.Card card, Component status, boolean failed) {
        Component desc = card.isUser() ? Translations.label("profiles.user_note")
            : card.isDefault() ? Translations.label("profiles.default_note")
            : Component.literal(card.note());
        return new ErbiumToast(
            status,
            Component.literal(card.name()),
            desc,
            failed ? 0xFFFF7A7A : ErbiumAchievement.DEFAULT_TITLE_COLOR,
            null,
            null,
            card,
            ErbiumAchievement.Sound.COMMON
        );
    }

    static ErbiumToast serverWarning(Component message) {
        return new ErbiumToast(
            Translations.label("server"),
            message,
            Component.empty(),
            0xFFFFC857,
            null,
            null,
            null,
            ErbiumAchievement.Sound.COMMON
        );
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
        ClientErbium iconClient = ClientErbium.existing();
        ErbiumTheme theme = iconClient != null ? iconClient.activeTheme() : ErbiumThemes.defaultTheme();
        int accent = theme.accent();
        int bgColor = (theme.tooltipSurface() & 0x00ffffff) | 0xdc000000;
        int borderInner = (theme.tooltipBorder() & 0x00ffffff) | 0x66000000;
        int descColor = theme.muted();
        int resolvedTitleColor = titleColor == ErbiumAchievement.DEFAULT_TITLE_COLOR ? theme.ink() : titleColor;
        boolean shadow = theme.textShadow();

        g.fill(0, 0, w, h, bgColor);
        g.fill(0, 0, w, 1, accent);
        g.fill(0, h - 1, w, h, accent);
        g.fill(0, 1, 1, h - 1, accent);
        g.fill(w - 1, 1, w, h - 1, accent);
        g.fill(1, 1, 3, h - 1, accent);
        g.fill(3, 1, w - 1, 2, borderInner);

        int iconX = 9;
        int iconY = (h - ICON_SIZE) / 2;
        if (iconClient != null) iconClient.icons().refresh();
        if (achievementIcon != null) {
            drawAchievementIcon(g, achievementIcon, iconX, iconY, false);
        } else if (themeSwatch != null) {
            drawThemeSwatchIcon(g, themeSwatch, iconX, iconY);
        } else if (profileCard != null) {
            if (iconClient != null) {
                ErbiumIcons.Icon chosen = profileCard.iconId() != null && !profileCard.iconId().isBlank()
                    ? iconClient.icons().get(profileCard.iconId()) : null;
                if (chosen != null) {
                    ErbiumIcons.draw(g, chosen, theme, iconX, iconY, ICON_SIZE);
                } else if (profileCard.isUser()) {
                    iconClient.icons().drawPlayerHead(g, theme, iconX, iconY, ICON_SIZE, resolvedTitleColor);
                } else if (profileCard.isDefault()) {
                    iconClient.icons().drawGlyph(g, "erbium:profile/default", iconX, iconY, symbol -> resolvedTitleColor);
                } else {
                    iconClient.icons().drawGlyph(g, "erbium:settings/profiles", iconX, iconY, symbol -> accent);
                }
            }
        } else {
            if (iconClient != null) {
                iconClient.icons().drawGlyph(g, "erbium:warning", iconX, iconY, symbol -> resolvedTitleColor);
            }
        }

        int y = 3;
//? if mc >= 26
        g.text(font, header, TEXT_X, y, accent, shadow);
//? else
//?~         g.drawString(font, header, TEXT_X, y, accent, shadow);
//? end
        y += 9;
        for (FormattedCharSequence line : titleLines) {
//? if mc >= 26
            g.text(font, line, TEXT_X, y, resolvedTitleColor, shadow);
//? else
//?~             g.drawString(font, line, TEXT_X, y, resolvedTitleColor, shadow);
//? end
            y += 9;
        }
        for (FormattedCharSequence line : descLines) {
//? if mc >= 26
            g.text(font, line, TEXT_X, y, descColor, shadow);
//? else
//?~             g.drawString(font, line, TEXT_X, y, descColor, shadow);
//? end
            y += 9;
        }
    }

//? if mc >= 26
    static void drawChristmasTreeIcon(GuiGraphicsExtractor g, int x, int y) {
//? else
//?~     static void drawChristmasTreeIcon(GuiGraphics g, int x, int y) {
//? end
        ClientErbium client = ClientErbium.existing();
        if (client != null) {
            ErbiumIcons.draw(g, client.icons().get("erbium:christmas_tree"), client.activeTheme(), x - 1, y, 11);
        }
    }

//? if mc >= 26
    static void drawAchievementIcon(GuiGraphicsExtractor g, ErbiumAchievement.Icon icon, int x, int y, boolean locked) {
//? else
//?~     static void drawAchievementIcon(GuiGraphics g, ErbiumAchievement.Icon icon, int x, int y, boolean locked) {
//? end
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        if (icon == ErbiumAchievement.Icon.CHRISTMAS_TREE) {
            drawChristmasTreeIcon(g, x + 3, y + 2);
            return;
        }
        String id = "erbium:achievement/" + icon.name().toLowerCase(java.util.Locale.ROOT);
        if (locked) {
            client.icons().drawGlyph(g, id, x, y, ErbiumToast::lockedPixelColor);
        } else {
            ErbiumIcons.draw(g, client.icons().loaded(id), client.activeTheme(), x, y, 16);
        }
    }

    private static int lockedPixelColor(int c) {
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

//? if mc >= 26
    static void drawThemeSwatchIcon(GuiGraphicsExtractor g, int[] colors, int x, int y) {
//? else
//?~     static void drawThemeSwatchIcon(GuiGraphics g, int[] colors, int x, int y) {
//? end
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        client.icons().drawGlyph(g, "erbium:theme_swatch", x, y, symbol ->
            colors == null || colors.length < 4 || symbol < '0' || symbol > '3' ? 0xff2d202a : colors[symbol - '0']);
    }
}
