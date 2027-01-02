// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

import io.github.zct_studio.erbium.core.BindingConflict;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.network.chat.Component;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

public abstract class ErbiumTheme {
    public record EffectOption(String key, String labelKey) {}

    private static volatile BiPredicate<String, String> effectResolver = (themeId, effectKey) -> true;

    public static void setEffectResolver(BiPredicate<String, String> resolver) {
        effectResolver = resolver == null ? (themeId, effectKey) -> true : resolver;
    }

    private final String id;
    private final String nameKey;
    private final String unlockHintKey;
    private final boolean defaultUnlocked;

    protected ErbiumTheme(String id, String nameKey, String unlockHintKey, boolean defaultUnlocked) {
        this.id = id;
        this.nameKey = nameKey;
        this.unlockHintKey = unlockHintKey;
        this.defaultUnlocked = defaultUnlocked;
    }

    public final String id() { return id; }
    public final String nameKey() { return nameKey; }
    public final String unlockHintKey() { return unlockHintKey; }
    public final boolean defaultUnlocked() { return defaultUnlocked; }

    /** Resolved display name; polymorphic themes may override to reflect live state. */
    public Component displayName() { return Component.translatable("erbium." + nameKey); }

    /** Monotonic or state-hash token checked per tick so dynamic themes refresh live. */
    public int dynamicRevision() { return 0; }

    /** Independent visual effects supported by this theme (empty for Classic). */
    public List<EffectOption> effectOptions() { return List.of(); }

    /** Whether this theme exposes the side configuration drawer. */
    public boolean hasConfigDrawer() { return !effectOptions().isEmpty(); }

    protected final boolean effectEnabled(String effectKey) {
        return effectResolver.test(id, effectKey);
    }

    public int warning() { return 0xffffdf57; }
    public int ink() { return 0xffffedf5; }
    public int muted() { return 0xffd3a4ba; }
    public int accent() { return 0xffffadc9; }
    public int border() { return 0x80654458; }
    public int surface() { return 0x70160f15; }
    public int sidebarSurface() { return 0xb8140d14; }
    public int toolbarSurface() { return 0xa81c121a; }
    public int buttonSurface() { return 0x70160f15; }
    public int buttonHover() { return 0x993b2938; }
    public int tooltipSurface() { return 0xff221620; }
    public int tooltipBorder() { return 0xff9b637e; }

    public int activeFill() { return 0xcc54334a; }
    public int softHoverFill() { return 0x883b2938; }
    public int rowHoverFill() { return 0x553b2938; }
    public int keyOnFill() { return 0x6654334a; }
    public int tabOnFill() { return 0xcc5a3048; }
    public int hoverStroke() { return 0xa0fff1f8; }
    public boolean textShadow() { return true; }
    public boolean isLight() { return false; }

    public int highlight() { return 0xfffff1f8; }
    public int capHoverStroke() { return 0xffffffff; }
    public int capHoverOverlay() { return 0x28ffffff; }
    public int capUnboundFill() { return 0x661a121a; }
    public int capUnboundStroke() { return 0x804a3444; }
    public int capUnboundText() { return 0xff8f7484; }
    public int capBoundFill() { return 0x993e2438; }
    public int mouseBodyFill() { return 0xff211622; }
    public int visualBg() { return 0xff160f15; }
    public int legendUnbound() { return 0xff6a5262; }

    public int conflictColor(BindingConflict conflict) {
        return switch (conflict) {
            case EXACT -> 0xffff636d;
            case TIMING -> 0xffffa152;
            case PARTIAL -> 0xfff2e6b5;
            case UNKNOWN_SCOPE -> 0xffa6b4c8;
            case NONE -> 0xffffffff;
        };
    }

    public int[] previewColors() {
        return new int[] {
            0xff000000 | (surface() & 0xffffff),
            0xff000000 | (ink() & 0xffffff),
            0xff000000 | (accent() & 0xffffff),
            0xff000000 | (tooltipBorder() & 0xffffff)
        };
    }

    @FunctionalInterface
    public interface LogoEffect {
        int color(int column, int row, char symbol);
    }

    public LogoEffect logoEffect() { return (column, row, symbol) -> 0; }
    public int logoOffsetY() { return 0; }

    public boolean replacesLogo() { return false; }

    public Component searchPlaceholder(String contributorName, int seed) { return null; }

//? if mc >= 26
    public void renderBackgroundDecor(GuiGraphicsExtractor g, int width, int height) {}
    public boolean drawSelectedCardFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom) { return false; }
    public boolean drawControlFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean highlighted, boolean selected) { return false; }
    public boolean drawInputFill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, boolean focused) { return false; }
//? else
//?~     public void renderBackgroundDecor(GuiGraphics g, int width, int height) {}
//?~     public boolean drawSelectedCardFill(GuiGraphics g, int left, int top, int right, int bottom) { return false; }
//?~     public boolean drawControlFill(GuiGraphics g, int left, int top, int right, int bottom, boolean highlighted, boolean selected) { return false; }
//?~     public boolean drawInputFill(GuiGraphics g, int left, int top, int right, int bottom, boolean focused) { return false; }
//? end
}
