// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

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

final class ErbiumToast implements Toast {
    private static final int ERBIUM_PINK = 0xffffadc9;
    private static final int BG_COLOR = 0xb8281c26;
    private static final int BORDER_INNER = 0x669b637e;
    private static final int DESC_COLOR = 0xffe4d6df;
    private static final long DISPLAY_TIME_MS = 5000L;
    private static final int ICON_SIZE = 16;
    private static final int TEXT_X = 30;
    private static final int RIGHT_PADDING = 10;
    private static final int MIN_WIDTH = 160;
    private static final int WIDTH_STEP = 32;
    private static final int HEIGHT = 32;
    private static final Object DUPLICATE_ICON = new Object();

    private record Layout(int width, Component header, Component title, Component description) {}

    private Layout layout;
    private Object token = Toast.NO_TOKEN;
    private long visibleMs;
    private long refreshedAtMs;
    private final int titleColor;
    private final ErbiumAchievement.Icon achievementIcon;
    private final int[] themeSwatch;
    private final ProfileLibrary.Card profileCard;
    private final ErbiumAchievement.Sound sound;
    record Action(Component text, Runnable onClick) {}
    private static ErbiumToast interactive;
    private static final Object INTERACTIVE_TOKEN = new Object();
    private static boolean consumeRelease;
    private List<Action> actions = List.of();
    private String iconId;
    private Runnable iconClick;
    private float left, top;
    private long drawnAt;
    private boolean dismissed;

    static void interactive(Minecraft mc, Component title, Component description, String iconId,
                            Runnable iconClick, List<Action> actions) {
        if (ClientGui.toasts(mc).getToast(ErbiumToast.class, INTERACTIVE_TOKEN) != null) return;
        String buttons = String.join("   ", actions.stream().map(a -> a.text().getString()).toList());
        var toast = new ErbiumToast(title, description, Component.literal(buttons),
            ErbiumAchievement.DEFAULT_TITLE_COLOR, null, null, null);
        toast.actions = List.copyOf(actions);
        toast.token = INTERACTIVE_TOKEN;
        toast.iconId = iconId;
        toast.iconClick = iconClick;
        show(mc, toast);
    }

    static boolean handleClick(Minecraft mc, String key, int action, double rawX, double rawY) {
        if (!key.equals("key.mouse.left")) return false;
        if (action == com.mojang.blaze3d.platform.InputConstants.RELEASE) {
            boolean consumed = consumeRelease;
            consumeRelease = false;
            return consumed;
        }
        ErbiumToast toast = interactive;
        if (action != com.mojang.blaze3d.platform.InputConstants.PRESS || toast == null || toast.dismissed || ClientGui.screen(mc) == null
                || System.nanoTime() - toast.drawnAt > 250_000_000L) return false;
        var window = mc.getWindow();
        double x = rawX * window.getGuiScaledWidth() / window.getScreenWidth() - toast.left;
        double y = rawY * window.getGuiScaledHeight() / window.getScreenHeight() - toast.top;
        if (x < 0 || x >= toast.width() || y < 0 || y >= HEIGHT) return false;
        consumeRelease = true;
        Runnable callback = null;
        if (x >= 9 && x < 9 + ICON_SIZE && y >= 8 && y < 8 + ICON_SIZE) callback = toast.iconClick;
        if (y >= 20 && y < 31) {
            int offset = TEXT_X;
            for (Action button : toast.actions) {
                int end = offset + mc.font.width(button.text());
                if (x >= offset && x < end) callback = button.onClick();
                offset = end + mc.font.width("   ");
            }
        }
        if (callback != null) {
            toast.dismissed = true;
            interactive = null;
            callback.run();
        }
        return true;
    }

//? if mc >= 1.21.2
    private static final List<ErbiumToast> ACTIVE_TOASTS = new java.util.ArrayList<>();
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
        this.layout = layout(header, title, description);
        this.titleColor = titleColor;
        this.achievementIcon = achievementIcon;
        this.themeSwatch = themeSwatch;
        this.profileCard = profileCard;
        this.sound = sound;
    }

    private static Layout layout(Component header, Component title, Component description) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        header = singleLine(header);
        title = singleLine(title);
        description = singleLine(description);
        int longest = Math.max(font.width(header), Math.max(font.width(title), font.width(description)));
        int required = TEXT_X + longest + RIGHT_PADDING;
        int steps = (required + WIDTH_STEP - 1) / WIDTH_STEP;
        int screenSteps = minecraft.getWindow().getGuiScaledWidth() / WIDTH_STEP;
        int width = Math.max(MIN_WIDTH, Math.min(steps, screenSteps) * WIDTH_STEP);
        int available = width - TEXT_X - RIGHT_PADDING;
        return new Layout(width, fit(font, header, available), fit(font, title, available), fit(font, description, available));
    }

    private static Component singleLine(Component text) {
        String value = text.getString();
        if (value.indexOf('\n') < 0 && value.indexOf('\r') < 0) return text;
        return Component.literal(value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' '));
    }

    private static Component fit(Font font, Component text, int available) {
        if (font.width(text) <= available) return text;
        return Component.literal(font.plainSubstrByWidth(text.getString(), available - font.width("...")) + "...");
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

    static void showDuplicateIcon(Minecraft minecraft, String summary) {
        var manager = ClientGui.toasts(minecraft);
        Component header = Translations.label("wheel.icon.duplicate.title");
        Component message = Translations.label("wheel.icon.duplicate.desc", summary);
        ErbiumToast existing = manager.getToast(ErbiumToast.class, DUPLICATE_ICON);
        if (existing != null) {
            existing.layout = layout(header, message, Component.empty());
            existing.refreshedAtMs = existing.visibleMs;
            return;
        }
        ErbiumToast toast = new ErbiumToast(header, message, Component.empty(), 0xFFFFC857, null, null, null);
        toast.token = DUPLICATE_ICON;
        manager.addToast(toast);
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
            theme.displayName(),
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

    @Override public Object getToken() { return token; }
    @Override public int width() { return layout.width(); }
    @Override public int height() { return HEIGHT; }

    private Toast.Visibility visibility(long fullyVisibleForMs, double multiplier) {
        visibleMs = fullyVisibleForMs;
        long duration = actions.isEmpty() ? DISPLAY_TIME_MS : 20000L;
        return dismissed || visibleMs - refreshedAtMs >= duration * multiplier ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }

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
        wantedVisibility = visibility(fullyVisibleForMs, mult);
    }

    private static boolean occupied(int slot) {
        for (ErbiumToast other : ACTIVE_TOASTS) {
            if (other.virtualSlot == slot) return true;
        }
        return false;
    }

    @Override public float yPos(int firstSlotIndex) {
        long now = System.nanoTime();
        lastSeenNs = now;
        ACTIVE_TOASTS.removeIf(t -> t != this && now - t.lastSeenNs > 1_000_000_000L);
        if (virtualSlot < 0) {
            int slot = firstSlotIndex;
            while (occupied(slot)) {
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
                : other.virtualSlot * HEIGHT;
            if (other == this) {
                targetY = y;
                break;
            }
            targetY = y + HEIGHT + 2;
            prevEndSlot = other.virtualSlot + 1;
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
        ACTIVE_TOASTS.remove(this);
        virtualSlot = -1;
        if (freedStart < 0) return;
        ACTIVE_TOASTS.sort(java.util.Comparator.comparingInt(t -> t.virtualSlot));
        int cursor = freedStart + 1;
        for (ErbiumToast other : ACTIVE_TOASTS) {
            if (other.virtualSlot < cursor) continue;
            if (other.virtualSlot == cursor) {
                other.virtualSlot--;
                cursor++;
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
//?~         return visibility(fullyVisibleForMs, mult);
//?~     }
//? end

//? if mc >= 26
    private void drawToast(GuiGraphicsExtractor g, Font font) {
//? else
//?~     private void drawToast(GuiGraphics g, Font font) {
//? end
        int w = width();
        int h = height();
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
        if (!actions.isEmpty()) {
//? if mc >= 1.21.6
            left = g.pose().m20();
            top = g.pose().m21();
//? else
//?~             left = g.pose().last().pose().m30();
//?~             top = g.pose().last().pose().m31();
//? end
            drawnAt = System.nanoTime();
            interactive = this;
            if (iconClient != null) iconClient.icons().drawGlyph(g, iconId, iconX, iconY, symbol -> accent);
        } else if (achievementIcon != null) {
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

//? if mc >= 26
        g.text(font, layout.header(), TEXT_X, 3, accent, shadow);
        g.text(font, layout.title(), TEXT_X, 12, resolvedTitleColor, shadow);
        g.text(font, layout.description(), TEXT_X, 21, actions.isEmpty() ? descColor : accent, shadow);
//? else
//?~         g.drawString(font, layout.header(), TEXT_X, 3, accent, shadow);
//?~         g.drawString(font, layout.title(), TEXT_X, 12, resolvedTitleColor, shadow);
//?~         g.drawString(font, layout.description(), TEXT_X, 21, actions.isEmpty() ? descColor : accent, shadow);
//? end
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
        if (icon == ErbiumAchievement.Icon.SODIUM) {
            var logo = client.icons().modLogo("sodium");
            if (logo == null) logo = client.icons().modLogo("embeddium");
            if (logo != null) {
                ErbiumIcons.draw(g, logo, client.activeTheme(), x, y, 16);
                if (locked) g.fill(x, y, x + 16, y + 16, 0x99181219);
                return;
            }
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
