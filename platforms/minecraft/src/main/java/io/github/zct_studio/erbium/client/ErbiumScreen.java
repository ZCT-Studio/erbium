// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.client.ClientConfig.BindingKind;
import io.github.zct_studio.erbium.client.ClientConfig.SortMode;
import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import io.github.zct_studio.erbium.client.themes.ErbiumThemes;
import io.github.zct_studio.erbium.compats.Compats;
import io.github.zct_studio.erbium.compats.emi.EmiKeys;
import io.github.zct_studio.erbium.compats.jech.JechSearch;
import io.github.zct_studio.erbium.compats.malilib.MaLiLibKeys;
import io.github.zct_studio.erbium.compats.amecs.AmecsKeys;
import io.github.zct_studio.erbium.compats.oneconfig.OneConfigCompat;
import io.github.zct_studio.erbium.compats.rei.ReiKeys;
import io.github.zct_studio.erbium.compats.ipn.IpnKeys;
import io.github.zct_studio.erbium.core.BindingConflict;
import io.github.zct_studio.erbium.core.InputDispatcher;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.ChatFormatting;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
//? if mc >= 1.21
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//? else
//?~ import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//? end
//? if mc >= 1.21.9
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//? end
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class ErbiumScreen extends Screen {
    private enum Page { BINDINGS, SERVER, CUSTOM, SETTINGS, ABOUT, DEBUG }
    private enum SettingsTab {
        GENERAL, PROFILES, BINDINGS, PERSONALIZATION, CONFLICTS, THEMES, ACHIEVEMENTS;

        private final String iconId = "erbium:settings/" + name().toLowerCase(Locale.ROOT);
    }
    private static ErbiumTheme ACTIVE_THEME = ErbiumThemes.defaultTheme();
    private static int WARNING = ACTIVE_THEME.warning();
    private static int INK = ACTIVE_THEME.ink();
    private static int MUTED = ACTIVE_THEME.muted();
    private static int ACCENT = ACTIVE_THEME.accent();
    private static int BORDER = ACTIVE_THEME.border();
    private static int SURFACE = ACTIVE_THEME.surface();
    private static int SIDEBAR_SURFACE = ACTIVE_THEME.sidebarSurface();
    private static int TOOLBAR_SURFACE = ACTIVE_THEME.toolbarSurface();
    private static int BUTTON_SURFACE = ACTIVE_THEME.buttonSurface();
    private static int BUTTON_HOVER = ACTIVE_THEME.buttonHover();
    private static int TOOLTIP_SURFACE = ACTIVE_THEME.tooltipSurface();
    private static int TOOLTIP_BORDER = ACTIVE_THEME.tooltipBorder();
    private static int ACTIVE_FILL = ACTIVE_THEME.activeFill();
    private static int SOFT_HOVER_FILL = ACTIVE_THEME.softHoverFill();
    private static int ROW_HOVER_FILL = ACTIVE_THEME.rowHoverFill();
    private static int KEY_ON_FILL = ACTIVE_THEME.keyOnFill();
    private static int TAB_ON_FILL = ACTIVE_THEME.tabOnFill();
    private static int HOVER_STROKE = ACTIVE_THEME.hoverStroke();
    private static boolean TEXT_SHADOW = ACTIVE_THEME.textShadow();
    private static int HILITE = ACTIVE_THEME.highlight();
    private static int CAP_HOVER_STROKE = ACTIVE_THEME.capHoverStroke();
    private static int CAP_HOVER_OVERLAY = ACTIVE_THEME.capHoverOverlay();
    private static int CAP_UNBOUND_FILL = ACTIVE_THEME.capUnboundFill();
    private static int CAP_UNBOUND_STROKE = ACTIVE_THEME.capUnboundStroke();
    private static int CAP_UNBOUND_TEXT = ACTIVE_THEME.capUnboundText();
    private static int CAP_BOUND_FILL = ACTIVE_THEME.capBoundFill();
    private static int MOUSE_BODY_FILL = ACTIVE_THEME.mouseBodyFill();
    private static final long AUTOSAVE_DELAY_NANOS = 350_000_000L;
    private static final int BODY_TOP = 48;
    private static final int SETTINGS_TAB_WIDTH = 32;
    private static final int SETTINGS_TAB_HEIGHT = 20;
    private static final int SETTINGS_TAB_BAR = SETTINGS_TAB_HEIGHT + 8;
    private static final int ABOUT_FOOTER = 18;
    private static final int PROFILE_CARD_HEIGHT = 62;
    private static final int PROFILE_CARD_GAP = 6;
    private static final int PROFILE_CARD_MIN_WIDTH = 186;
    private static final int TITLE_X = 36;
    private static final int VERSION_Y = 27;
    private static final int ROW = 25;
    private static final int NAV_ROW = 21;
    private static final String VERSION = readVersion();

    static String modVersion() { return VERSION; }
    private static final String AUTHORS = "WJiangzhi";
    private static final String WEBSITE_URL = "https://er-gl.zct-studio.cn";
    private static final String WIKI_URL = "https://wiki.er.zct-studio.cn";
    private static final String GITHUB_URL = "https://github.com/ZCT-Studio/erbium";
    private static final String SODIUM_GITHUB_URL = "https://github.com/CaffeineMC/sodium";
    private static final String MODRINTH_URL = "https://modrinth.com/mod/erbium-ukm";
    private static final String CURSEFORGE_URL = "https://www.curseforge.com/minecraft/mc-mods/erbium-ukm";
    private static final String MCMOD_URL = "https://www.mcmod.cn/class/33800.html";

    private enum SourceBadge {
        MINECRAFT("Minecraft"),
        NEOFORGE("NeoForge"),
        FORGE("Forge"),
        FABRIC("Fabric"),
        QUILT("Quilt"),
        ERBIUM("Erbium API"),
        AMECS("Amecs"),
        BALM("Balm - Kuma API"),
        JEI("JEI");

        private final String label;

        SourceBadge(String label) { this.label = label; }
        String label() { return label; }
    }

    private static final SourceBadge LOADER_BADGE = detectLoaderBadge();
    private static final boolean BALM_INSTALLED = CompatVersions.installed("balm") != null;

    static String loaderId() {
        return LOADER_BADGE.name().toLowerCase(Locale.ROOT);
    }

    private static SourceBadge detectLoaderBadge() {
        if (isClassPresent("net.neoforged.fml.ModList") || isClassPresent("net.neoforged.neoforge.common.NeoForge"))
            return SourceBadge.NEOFORGE;
        if (isClassPresent("net.minecraftforge.fml.ModList") || isClassPresent("net.minecraftforge.common.MinecraftForge"))
            return SourceBadge.FORGE;
        if (isClassPresent("org.quiltmc.loader.api.QuiltLoader"))
            return SourceBadge.QUILT;
        if (isClassPresent("net.fabricmc.loader.api.FabricLoader"))
            return SourceBadge.FABRIC;
        return SourceBadge.MINECRAFT;
    }

    private static boolean isClassPresent(String name) {
        ClassLoader[] loaders = {
            ErbiumScreen.class.getClassLoader(),
            net.minecraft.client.Minecraft.class.getClassLoader(),
            Thread.currentThread().getContextClassLoader()
        };
        for (ClassLoader loader : loaders) {
            if (loader == null) continue;
            try {
                Class.forName(name, false, loader);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    private record Section(String title, List<ClientErbium.Row> rows, int top, String externalProvider,
                           SourceBadge badge, boolean collapsed, List<String> remoteKeys,
                           String nativeId, boolean disconnected, boolean configLink) {
        boolean remote() { return !remoteKeys.isEmpty(); }
        boolean thirdPartyLink() { return configLink && !"Erbium".equals(externalProvider); }
        SourceBadge nativeBadge() {
            return badge != SourceBadge.JEI && nativeId != null && AmecsKeys.handlesNativeInput() ? SourceBadge.AMECS : badge;
        }
        String id() { return (remote() ? remoteCategoryPrefix(rows.get(0)) : "local:") + title; }
        Section(String title, List<ClientErbium.Row> rows, int top) {
            this(title, rows, top, null, null, false, List.of(), null, false, false);
        }
        boolean external() { return externalProvider != null; }
        boolean defaultCollapsed() { return externalProvider != null; }
    }
    private record Draft(String name, String expression) {}
    private record Confirmation(Component title, Component message, Component yes, Component no,
                                java.util.function.Consumer<Boolean> action) {}
    private static final List<BindingConflict> ALERT_LEVELS = List.of(
        BindingConflict.NONE, BindingConflict.PARTIAL, BindingConflict.TIMING, BindingConflict.EXACT);
    private static final List<ClientConfig.SidebarIcons> SIDEBAR_ICON_LEVELS = List.of(ClientConfig.SidebarIcons.values());

    private record ConflictItem(BindingConflict severity, String ref, String category, String name, Shortcut shortcut) {}
    private record ConflictTarget(BindingConflict severity, String ref, String label) {}

//? if mc < 26
    private abstract static class ThemedButton extends Button implements LegacyButtonRender {
        protected ThemedButton(int x, int y, int width, int height, Component text, OnPress press, CreateNarration narration) {
            super(x, y, width, height, text, press, narration);
        }

        // In Fabric's runtime namespace this 1.21.11 method is method_75752.
        //? if loader == fabric && mc < 1.21.11
        protected void method_75752(GuiGraphics graphics, int x, int y, float delta) {
        //? else
//?~         protected void renderContents(GuiGraphics graphics, int x, int y, float delta) {
        //? end
            drawThemedContents(graphics, x, y, delta);
        }

        protected abstract void drawThemedContents(GuiGraphics graphics, int x, int y, float delta);

        @Override public void erbium$renderLegacy(GuiGraphics graphics, int x, int y, float delta) {
            drawThemedContents(graphics, x, y, delta);
        }
    }
//? else
//?~     private abstract class ThemedButton extends Button {
//?~         protected ThemedButton(int x, int y, int width, int height, Component text, OnPress press, CreateNarration narration) {
//?~             super(x, y, width, height, text, press, narration);
//?~         }
//?~
        //? if mc >= 26.4
//?~         @Override protected void extractContents(GuiGraphicsExtractor g) {
//?~             extractContents(g, g.mouseX(), g.mouseY(), g.partialTicks());
//?~         }
//?~
        //? else
//?~         @Override
        //? end
//?~         protected abstract void extractContents(GuiGraphicsExtractor g, int x, int y, float delta);
//?~     }
//? end

    private final class SidebarButton extends ThemedButton {
        private final BooleanSupplier selected;
        private final BindingConflict severity;
        private final Section section;

        SidebarButton(Component name, int y, BooleanSupplier selected, BindingConflict severity, Section section, Runnable click) {
            super(7, y, sidebar - (client.thickScrollbars() && maxNavScroll() > 0 ? 17 : 14), 20, name, ignored -> click.run(), DEFAULT_NARRATION);
            this.section = section;
            this.selected = selected;
            this.severity = severity;
        }

        private boolean hasIcon() {
            if (section == null) return false;
            if (serverReview && section.remote()) return true;
            return client.sidebarIcons() != ClientConfig.SidebarIcons.HIDDEN
                && (section.configLink() || section.remote() || section.nativeId() != null);
        }

        private boolean alwaysShowIcon() {
            if (serverReview && section.remote()) return true;
            var mode = client.sidebarIcons();
            return mode == ClientConfig.SidebarIcons.ALL
                || (mode == ClientConfig.SidebarIcons.LINKS && section.configLink() && section.nativeId() == null);
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (event.hasShiftDown() && clickCategoryIconAt(this, section, event.x(), event.y())) return;
            super.onClick(event, doubleClick);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             if (Screen.hasShiftDown() && clickCategoryIconAt(this, section, mouseX, mouseY)) return;
//?~             super.onClick(mouseX, mouseY);
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean active = selected.getAsBoolean();
            int left = getX();
            int top = getY();
            if (active) {
                fillControl(g, left, top, left + getWidth(), top + getHeight(), false, true, ACTIVE_FILL);
            } else if (isHovered() || isFocused()) {
                g.fill(left, top, left + getWidth(), top + getHeight(), SOFT_HOVER_FILL);
            }
            if (active) g.fill(left, top + 3, left + 2, top + 17, ACCENT);
            boolean remote = section != null && section.remote();
            boolean switchable = section != null && section.nativeId() != null;
            boolean showIcon = hasIcon() && (active || isHovered() || alwaysShowIcon());
            int rightReserve = showIcon ? (active ? 38 : 30) : (active ? 24 : 15);
            Component text = Component.literal(fitText(this, getMessage(), Math.max(8, getWidth() - rightReserve)));
            if (active) text = text.copy().withStyle(ChatFormatting.BOLD);
            int color = client.conflictOptions().category().shows(severity)
                ? conflictColor(severity) : active ? ACCENT : INK;
//? if mc >= 26
            g.text(font, text, left + 8, top + 6, color, TEXT_SHADOW);
//? else
//?~             g.drawString(font, text, left + 8, top + 6, color, TEXT_SHADOW);
//? end
            if (showIcon) {
                int iconHitLeft = left + getWidth() - 20;
                boolean iconHovered = x >= iconHitLeft && x < left + getWidth() && y >= top && y < top + getHeight();
                if (switchable) {
                    if (section.disconnected()) drawDisconnected(g, left + getWidth() - 18, top + 2);
                    else drawBuiltinIcon(g, "erbium:connected", left + getWidth() - 18, top + 2);
                } else if (remote) {
                    drawRemoteIcon(g, left + getWidth() - 18, top + 2, section, iconHovered);
                } else {
                    drawShareIcon(g, left + getWidth() - 18, top + 2, iconHovered ? INK : active ? ACCENT : MUTED);
                }
                addCategoryIconHint(section, iconHitLeft, top);
            }
        }
    }

    private final class SectionHeaderButton extends ThemedButton {
        private final Section section;

        SectionHeaderButton(Section section, int x, int y, int width) {
            super(x, y, width, 20, Component.literal(section.title()),
                ignored -> toggleSection(section), DEFAULT_NARRATION);
            this.section = section;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (event.hasShiftDown() && clickCategoryIconAt(this, section, event.x(), event.y())) return;
            super.onClick(event, doubleClick);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             if (Screen.hasShiftDown() && clickCategoryIconAt(this, section, mouseX, mouseY)) return;
//?~             super.onClick(mouseX, mouseY);
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
            int left = getX();
            int top = getY();
            int right = left + getWidth();
            boolean selected = section.id().equals(activeSection);
            if ((isHovered() || isFocused())) g.fill(left, top + 2, right, top + 19, ROW_HOVER_FILL);
            int color = selected || (isHovered() || isFocused()) ? ACCENT : INK;

            int rightCursor = right - 2;
            if (section.remote()) {
                int iconHitLeft = right - 20;
                boolean iconHovered = mouseX >= iconHitLeft && mouseX < right && mouseY >= top && mouseY < top + 20;
                drawRemoteIcon(g, right - 18, top + 2, section, iconHovered);
                addCategoryIconHint(section, iconHitLeft, top);
                rightCursor = right - 22;
            } else if (section.external()) {
                int iconHitLeft = right - 20;
                drawExternalIcon(g, section.externalProvider(), right - 18, top + 2);
                if (section.configLink()) addCategoryIconHint(section, iconHitLeft, top);
                rightCursor = right - 22;
            } else if (section.badge() != null) {
                drawCategoryBadge(g, section, right - 18, top + 2);
                if (section.nativeId() != null || section.configLink()) addCategoryIconHint(section, right - 20, top);
                rightCursor = right - 22;
            }

            String providerText = section.remote() ? "Erbium SAPI"
                : section.externalProvider() != null ? section.externalProvider()
                : section.badge() != null ? section.nativeBadge().label() : null;
            if (providerText != null) {
                int maxProvider = Math.max(8, rightCursor - (left + 12));
                Component providerComp = section.nativeId() != null && !section.disconnected()
                    ? Component.literal("Erbiumed " + providerText)
                    : Component.literal(providerText);
                int drawW = Math.min(maxProvider, font.width(providerComp));
                int providerX = Math.max(left + 12, rightCursor - drawW);
                Component visibleProvider = font.width(providerComp) <= maxProvider ? providerComp
                    : Component.literal(fitText(providerComp, maxProvider, providerX, top, drawW, 20, providerComp));
//? if mc >= 26
                g.text(font, visibleProvider, providerX, top + 8, MUTED, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, visibleProvider, providerX, top + 8, MUTED, TEXT_SHADOW);
//? end
                rightCursor = providerX - 6;
            }

            drawFoldArrow(g, left + 2, top + 7, section.collapsed(), color);
            String countSuffix = section.collapsed() ? " (" + section.rows().size() + ")" : "";
            int countW = font.width(countSuffix);
            int titleX = left + 14;
            int maxTitle = Math.max(8, rightCursor - titleX - countW);
//? if mc >= 26
            g.text(font, fitText(this, Component.literal(section.title()), maxTitle), titleX, top + 8, color, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, Component.literal(section.title()), maxTitle), titleX, top + 8, color, TEXT_SHADOW);
//? end
            if (!countSuffix.isEmpty()) {
                int sx = titleX + Math.min(maxTitle, font.width(section.title()));
//? if mc >= 26
                if (sx + countW <= rightCursor) g.text(font, countSuffix, sx, top + 8, MUTED, TEXT_SHADOW);
//? else
//?~                 if (sx + countW <= rightCursor) g.drawString(font, countSuffix, sx, top + 8, MUTED, TEXT_SHADOW);
//? end
            }
            graphicsLine(g, left, right, top + 19);
        }
    }

    private final class OptionCheckbox extends ThemedButton {
        private final boolean checked;

        OptionCheckbox(Component name, int x, int y, int width, boolean checked, Runnable toggle) {
            super(x, y, width, 20, name, ignored -> toggle.run(), DEFAULT_NARRATION);
            this.checked = checked;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            drawSettingsFrame(g, this);
            int left = getX() + getWidth() - 17;
            int top = getY() + 3;
            boolean hot = isHovered() || isFocused();
            if (ACTIVE_THEME.isLight()) {
                int border = checked || hot ? ACCENT : MUTED;
                int boxBg = 0xff000000 | (BUTTON_SURFACE & 0xffffff);
                g.fill(left, top, left + 14, top + 14, border);
                g.fill(left + 1, top + 1, left + 13, top + 13, boxBg);
                if (checked) g.fill(left + 3, top + 3, left + 11, top + 11, ACCENT);
            } else {
                int border = hot ? INK : MUTED;
                g.fill(left, top, left + 14, top + 14, border);
                g.fill(left + 1, top + 1, left + 13, top + 13, 0xff242424);
                if (checked) g.fill(left + 3, top + 3, left + 11, top + 11, INK);
            }
//? if mc >= 26
            g.text(font, fitText(this, getMessage(), getWidth() - 33), getX() + 8, getY() + 6, INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, getMessage(), getWidth() - 33), getX() + 8, getY() + 6, INK, TEXT_SHADOW);
//? end
        }

        @Override public void updateWidgetNarration(NarrationElementOutput output) {
            super.updateWidgetNarration(output);
            output.add(net.minecraft.client.gui.narration.NarratedElementType.USAGE,
                label(checked ? "enabled" : "disabled"));
        }
    }

    private final class InlineCheckbox extends ThemedButton {
        private final boolean checked;

        InlineCheckbox(int x, int y, boolean checked, Runnable toggle) {
            super(x, y, 20, 20, Component.empty(), ignored -> toggle.run(), DEFAULT_NARRATION);
            this.checked = checked;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            drawSettingsFrame(g, this);
            int left = getX() + 3;
            int top = getY() + 3;
            boolean hot = isHovered() || isFocused();
            if (ACTIVE_THEME.isLight()) {
                int border = checked || hot ? ACCENT : MUTED;
                int boxBg = 0xff000000 | (BUTTON_SURFACE & 0xffffff);
                g.fill(left, top, left + 14, top + 14, border);
                g.fill(left + 1, top + 1, left + 13, top + 13, boxBg);
                if (checked) g.fill(left + 3, top + 3, left + 11, top + 11, ACCENT);
            } else {
                int border = hot ? INK : MUTED;
                g.fill(left, top, left + 14, top + 14, border);
                g.fill(left + 1, top + 1, left + 13, top + 13, 0xff242424);
                if (checked) g.fill(left + 3, top + 3, left + 11, top + 11, INK);
            }
        }
    }

    private final class AdvancedSettingsButton extends OutlineButton {
        private final boolean modified;
        private final BindingConflict conflict;
        private final Runnable onOpenConfig;
        private final Consumer<Integer> onCycleMode;

        AdvancedSettingsButton(int x, int y, boolean modified, Runnable onOpenConfig) {
            this(x, y, modified, BindingConflict.NONE, onOpenConfig, null);
        }

        AdvancedSettingsButton(int x, int y, boolean modified, BindingConflict conflict, Runnable onOpenConfig) {
            this(x, y, modified, conflict, onOpenConfig, null);
        }

        AdvancedSettingsButton(int x, int y, boolean modified, BindingConflict conflict, Runnable onOpenConfig, Consumer<Integer> onCycleMode) {
            super(Component.empty(), x, y, 22, ButtonStyle.STANDARD, () -> {});
            this.modified = modified;
            this.conflict = conflict == null ? BindingConflict.NONE : conflict;
            this.onOpenConfig = onOpenConfig;
            this.onCycleMode = onCycleMode;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (onCycleMode != null && !event.hasShiftDown()) {
                onCycleMode.accept(1);
            } else if (onOpenConfig != null) {
                onOpenConfig.run();
            }
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             if (onCycleMode != null && !Screen.hasShiftDown()) {
//?~                 onCycleMode.accept(1);
//?~             } else if (onOpenConfig != null) {
//?~                 onOpenConfig.run();
//?~             }
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 26
            super.extractContents(g, x, y, delta);
//? else
//?~             super.drawThemedContents(g, x, y, delta);
//? end
            int left = getX() + 5;
            int top = getY() + 5;
            boolean hasConflict = active && conflict != BindingConflict.NONE;
            int color = !active ? MUTED
                : hasConflict ? conflictColor(conflict)
                : (isHovered() || isFocused()) ? INK : modified ? ACCENT : INK;
            if (hasConflict) {
                int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                g.fill(bx, by, br, by + 1, color);
                g.fill(bx, bb - 1, br, bb, color);
                g.fill(bx, by + 1, bx + 1, bb - 1, color);
                g.fill(br - 1, by + 1, br, bb - 1, color);
            }
            client.icons().drawGlyph(g, "erbium:advanced", left, top, symbol -> symbol == 'B' && !hasConflict ? BORDER : color);
        }
    }

    private final class PopupCloseButton extends OutlineButton {
        private final boolean accentIdle;

        PopupCloseButton(int x, int y, Runnable click) {
            this(x, y, 18, false, click);
        }

        PopupCloseButton(int x, int y, int width, boolean accentIdle, Runnable click) {
            super(Component.empty(), x, y, width, ButtonStyle.STANDARD, click);
            this.accentIdle = accentIdle;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 26
            super.extractContents(g, x, y, delta);
//? else
//?~             super.drawThemedContents(g, x, y, delta);
//? end
            int size = 8;
            int left = getX() + (getWidth() - size - 1) / 2;
            int top = getY() + (getHeight() - size) / 2;
            int color = accentIdle ? ACCENT : (isHovered() || isFocused()) ? ACCENT : INK;
            client.icons().drawGlyph(g, "erbium:close", left, top, symbol -> color);
        }
    }

    private final class PlusButton extends OutlineButton {
        PlusButton(int x, int y, Runnable click) {
            super(Component.empty(), x, y, 20, ButtonStyle.STANDARD, click);
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 26
            super.extractContents(g, x, y, delta);
//? else
//?~             super.drawThemedContents(g, x, y, delta);
//? end
            int color = (isHovered() || isFocused()) ? ACCENT : INK;
            int cx = getX() + getWidth() / 2;
            int cy = getY() + getHeight() / 2;
            client.icons().drawGlyph(g, "erbium:plus", cx - 4, cy - 4, symbol -> color);
        }
    }

    private abstract class SettingsSlider extends AbstractWidget {
        SettingsSlider(int x, int y, int width, Component name) {
            super(x, y, width, 20, name);
        }

        protected final int valueWidth() { return Math.min(62, Math.max(44, getWidth() / 4)); }

        protected final int trackRight() { return getX() + getWidth() - valueWidth() - 10; }

        protected final int trackLeft() {
            int trackWidth = Math.min(116, Math.max(48, getWidth() / 3));
            return Math.max(getX() + 56, trackRight() - trackWidth);
        }

        protected final int trackSpan() { return Math.max(1, trackRight() - trackLeft()); }

//? if mc >= 26
        protected final void drawValue(GuiGraphicsExtractor g, Component value, int color) {
//? else
//?~         protected final void drawValue(GuiGraphics g, Component value, int color) {
//? end
            String text = fitText(this, value, valueWidth());
//? if mc >= 26
            g.text(font, text, getX() + getWidth() - 8 - font.width(text), getY() + 6, color, TEXT_SHADOW);
//? else
//?~             g.drawString(font, text, getX() + getWidth() - 8 - font.width(text), getY() + 6, color, TEXT_SHADOW);
//? end
        }
    }

    private final class StepSlider<T> extends SettingsSlider {
        private final List<T> levels;
        private final Function<T, Component> valueLabel;
        private final ToIntFunction<T> valueColor;
        private final Consumer<T> onChange;
        private int index;
        private boolean sliding;

        StepSlider(Component name, int x, int y, int width, List<T> levels, T initial,
                   Function<T, Component> valueLabel, ToIntFunction<T> valueColor, Consumer<T> onChange) {
            super(x, y, width, name);
            this.levels = levels;
            this.index = Math.max(0, levels.indexOf(initial));
            this.valueLabel = valueLabel;
            this.valueColor = valueColor;
            this.onChange = onChange;
        }

        private void setFromMouse(double mouseX) {
            double ratio = Math.max(0.0, Math.min(1.0, (mouseX - trackLeft()) / (double) trackSpan()));
            setIndex((int) Math.round(ratio * (levels.size() - 1)));
        }

        private void setIndex(int next) {
            if (next == index) return;
            index = next;
            onChange.accept(levels.get(index));
        }

        private boolean step(String key) {
            if (key.equals("key.keyboard.left") && index > 0) setIndex(index - 1);
            else if (key.equals("key.keyboard.right") && index < levels.size() - 1) setIndex(index + 1);
            else return false;
            return true;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            sliding = true;
            setFromMouse(event.x());
        }

        @Override protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            if (sliding) setFromMouse(event.x());
        }

        @Override public void onRelease(MouseButtonEvent event) {
            sliding = false;
        }

        @Override public boolean keyPressed(KeyEvent input) {
            String key = InputConstants.getKey(input).getName();
            return step(key) || super.keyPressed(input);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             sliding = true;
//?~             setFromMouse(mouseX);
//?~         }
//?~
//?~         @Override protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
//?~             if (sliding) setFromMouse(mouseX);
//?~         }
//?~
//?~         @Override public void onRelease(double mouseX, double mouseY) {
//?~             sliding = false;
//?~         }
//?~
//?~         @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//?~             String key = InputConstants.getKey(keyCode, scanCode).getName();
//?~             return step(key) || super.keyPressed(keyCode, scanCode, modifiers);
//?~         }
//? end

//? if mc >= 26
//? if mc >= 26.4
//?~         @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
//?~             int mouseX = g.mouseX(), mouseY = g.mouseY();
//? else
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? end
//? else
//?~         @Override public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
            boolean highlighted = (isHovered() || isFocused()) || sliding;
            int left = getX();
            int top = getY();
            int right = left + getWidth();
            int bottom = top + getHeight();
            fillControl(g, left, top, right, bottom, highlighted, false, highlighted ? BUTTON_HOVER : BUTTON_SURFACE);
            int stroke = 0x40000000 | ((highlighted ? (HILITE & 0xffffff) : ACCENT) & 0xffffff);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);

            int tLeft = trackLeft();
            int tRight = trackRight();
            int span = trackSpan();
            int cy = top + getHeight() / 2;
            int maxOrdinal = levels.size() - 1;
            int thumbX = tLeft + span * index / maxOrdinal;
            T value = levels.get(index);
            int fillColor = valueColor.applyAsInt(value);

//? if mc >= 26
            g.text(font, fitText(this, getMessage(), Math.max(8, tLeft - left - 16)), left + 8, top + 6, INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, getMessage(), Math.max(8, tLeft - left - 16)), left + 8, top + 6, INK, TEXT_SHADOW);
//? end
            g.fill(tLeft, cy - 1, tRight, cy + 1, BORDER);
            if (thumbX > tLeft) g.fill(tLeft, cy - 1, thumbX, cy + 1, fillColor);
            for (int i = 0; i <= maxOrdinal; i++) {
                int tickX = tLeft + span * i / maxOrdinal;
                g.fill(tickX, cy - 3, tickX + 1, cy + 3, i <= index ? fillColor : BORDER);
            }
            g.fill(thumbX - 3, cy - 5, thumbX + 3, cy + 5, highlighted ? HILITE : ACCENT);

            drawValue(g, valueLabel.apply(value), fillColor);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class TimingSlider extends SettingsSlider {
        private int milliseconds;
        private final java.util.function.IntConsumer saveValue;
        private final boolean allowGlobal;
        private final boolean inPopup;
        private String defaultTimingLabel = "timing.follow_global";
        private boolean sliding;

        TimingSlider(int x, int y, int width, String title, int milliseconds, java.util.function.IntConsumer saveValue) {
            this(x, y, width, title, milliseconds, false, false, saveValue);
        }

        TimingSlider(int x, int y, int width, String title, int milliseconds, boolean allowGlobal, boolean inPopup,
                     java.util.function.IntConsumer saveValue) {
            super(x, y, width, label(title));
            this.milliseconds = milliseconds;
            this.allowGlobal = allowGlobal;
            this.inPopup = inPopup;
            this.saveValue = saveValue;
        }

        private void slide(double x) {
            double ratio = Math.max(0.0, Math.min(1.0, (x - trackLeft()) / trackSpan()));
            if (allowGlobal) {
                int stepped = 40 + (int) Math.round(ratio * 196) * 10;
                milliseconds = stepped <= 40 ? -1 : stepped;
            } else {
                milliseconds = 50 + (int) Math.round(ratio * 195) * 10;
            }
        }

        private void save(int value) {
            error = null;
            saveValue.accept(value);
            milliseconds = value;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (event.x() >= trackRight() + 4) {
                if (doubleClick) minecraft.schedule(this::editValue);
            } else if (event.x() >= trackLeft() - 4) {
                sliding = true;
                slide(event.x());
            }
        }

        @Override protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            if (sliding) slide(event.x());
        }

        @Override public void onRelease(MouseButtonEvent event) {
            if (!sliding) return;
            sliding = false;
            save(milliseconds);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             if (mouseX >= trackRight() + 4) {
//?~                 if (lastClickDouble) minecraft.tell(this::editValue);
//?~             } else if (mouseX >= trackLeft() - 4) {
//?~                 sliding = true;
//?~                 slide(mouseX);
//?~             }
//?~         }
//?~
//?~         @Override protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
//?~             if (sliding) slide(mouseX);
//?~         }
//?~
//?~         @Override public void onRelease(double mouseX, double mouseY) {
//?~             if (!sliding) return;
//?~             sliding = false;
//?~             save(milliseconds);
//?~         }
//? end

        private SearchField activeInput;

        private void editValue() {
            if (activeInput != null) return;
            var input = new SearchField(trackRight() + 4, getY(), valueWidth() - 2, 20, Component.literal("ms")) {
                private boolean committed;

                private void commit() {
                    if (committed) return;
                    committed = true;
                    activeInput = null;
                    String text = getValue().trim();
                    if (allowGlobal && text.equals("-1")) {
                        save(-1);
                    } else if (text.matches("[0-9]{1,4}")) {
                        int parsed = Integer.parseInt(text);
                        save(allowGlobal && parsed < 50 ? -1 : Math.max(50, Math.min(2000, parsed)));
                    }
                    if (inPopup) popupWidgets.remove(this);
                    else paneWidgets.remove(this);
                    removeWidget(this);
                }

                @Override public void setFocused(boolean focused) {
                    boolean wasFocused = isFocused();
                    super.setFocused(focused);
                    if (wasFocused && !focused) commit();
                }

//? if mc >= 1.21.9
                @Override public boolean keyPressed(KeyEvent event) {
                    if (InputConstants.getKey(event).getName().equals("key.keyboard.enter")) {
                        ErbiumScreen.this.setFocused(null);
                        return true;
                    }
                    return super.keyPressed(event);
                }
//? else
//?~                 @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//?~                     if (InputConstants.getKey(keyCode, scanCode).getName().equals("key.keyboard.enter")) {
//?~                         ErbiumScreen.this.setFocused(null);
//?~                         return true;
//?~                     }
//?~                     return super.keyPressed(keyCode, scanCode, modifiers);
//?~                 }
//? end
            };
            input.setMaxLength(4);
            input.setValue(Integer.toString(milliseconds));
            activeInput = input;
            addWidget(input);
            if (inPopup) popupWidgets.add(input);
            else paneWidgets.add(0, input);
            ErbiumScreen.this.setFocused(input);
        }

//? if mc >= 26
//? if mc >= 26.4
//?~         @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
//?~             int x = g.mouseX(), y = g.mouseY();
//? else
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
//? end
//? else
//?~         @Override public void renderWidget(GuiGraphics g, int x, int y, float delta) {
//? end
            int center = getY() + 10;
            int thumb = allowGlobal
                ? (milliseconds < 0 ? trackLeft() : trackLeft() + (milliseconds - 40) * trackSpan() / 1960)
                : trackLeft() + (milliseconds - 50) * trackSpan() / 1950;
            drawSettingsFrame(g, this);
//? if mc >= 26
            g.text(font, fitText(this, getMessage(), trackLeft() - getX() - 14), getX() + 8, getY() + 6, INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, getMessage(), trackLeft() - getX() - 14), getX() + 8, getY() + 6, INK, TEXT_SHADOW);
//? end
            g.fill(trackLeft(), center - 1, trackRight(), center + 1, BORDER);
            g.fill(trackLeft(), center - 1, thumb, center + 1, ACCENT);
            g.fill(thumb - 2, center - 5, thumb + 3, center + 5, ACCENT);
            if (activeInput == null) {
                Component valComp = allowGlobal && milliseconds < 0 ? label(defaultTimingLabel) : Component.literal(milliseconds + " ms");
                drawValue(g, valComp, ACCENT);
            }
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

//? if mc >= 26
    private static void fillControl(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                    boolean highlighted, boolean selected, int fallback) {
        if (!ACTIVE_THEME.drawControlFill(g, left, top, right, bottom, highlighted, selected)) {
            g.fill(left, top, right, bottom, fallback);
        }
    }

    private static void fillInput(GuiGraphicsExtractor g, int left, int top, int right, int bottom,
                                  boolean focused, int fallback) {
        if (!ACTIVE_THEME.drawInputFill(g, left, top, right, bottom, focused)) {
            g.fill(left, top, right, bottom, fallback);
        }
    }

    private static void drawSettingsFrame(GuiGraphicsExtractor g, AbstractWidget widget) {
//? else
//?~     private static void fillControl(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                     boolean highlighted, boolean selected, int fallback) {
//?~         if (!ACTIVE_THEME.drawControlFill(g, left, top, right, bottom, highlighted, selected)) {
//?~             g.fill(left, top, right, bottom, fallback);
//?~         }
//?~     }
//?~
//?~     private static void fillInput(GuiGraphics g, int left, int top, int right, int bottom,
//?~                                   boolean focused, int fallback) {
//?~         if (!ACTIVE_THEME.drawInputFill(g, left, top, right, bottom, focused)) {
//?~             g.fill(left, top, right, bottom, fallback);
//?~         }
//?~     }
//?~
//?~     private static void drawSettingsFrame(GuiGraphics g, AbstractWidget widget) {
//? end
        int left = widget.getX(), top = widget.getY(), right = left + widget.getWidth(), bottom = top + widget.getHeight();
        boolean focused = widget.isHovered() || widget.isFocused();
        int stroke = focused ? 0x40fff1f8 : (ACCENT & 0xffffff) | 0x40000000;
        fillControl(g, left, top, right, bottom, focused, false, focused ? BUTTON_HOVER : BUTTON_SURFACE);
        g.fill(left, top, right, top + 1, stroke);
        g.fill(left, bottom - 1, right, bottom, stroke);
        g.fill(left, top + 1, left + 1, bottom - 1, stroke);
        g.fill(right - 1, top + 1, right, bottom - 1, stroke);
    }

    private enum ButtonStyle { STANDARD, ADD, LINK, PROFILE_SHORTCUT, DROPDOWN }

    private class OutlineButton extends ThemedButton {
        private final ButtonStyle style;
        private int bindingColor;
        private boolean cycleHotbar;

        OutlineButton(Component name, int x, int y, int width, ButtonStyle style, Runnable click) {
            this(name, x, y, width, 20, style, click);
        }

        OutlineButton(Component name, int x, int y, int width, int height, ButtonStyle style, Runnable click) {
            super(x, y, width, height, name, ignored -> click.run(), DEFAULT_NARRATION);
            this.style = style;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean highlighted = active && ((isHovered() || isFocused()) || recordingButton == this);
            int rgb = (!active ? MUTED : highlighted ? (HILITE & 0xffffff) : ACCENT) & 0xffffff;
            int opacity = !active ? 0x26000000 : style == ButtonStyle.ADD ? 0x80000000 : 0x40000000;
            int left = getX();
            int top = getY();
            int right = left + getWidth();
            int bottom = top + getHeight();
            if (style == ButtonStyle.DROPDOWN) {
                g.fill(left, top, right, bottom, TOOLTIP_SURFACE | 0xff000000);
            }
            fillControl(g, left, top, right, bottom, highlighted, false, highlighted ? BUTTON_HOVER : BUTTON_SURFACE);
            int stroke = opacity | rgb;
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);

            int color = !active ? MUTED : bindingColor != 0 ? bindingColor : highlighted || style == ButtonStyle.ADD ? ACCENT : INK;
            if (style == ButtonStyle.ADD) {
//? if mc >= 26
                centeredPlain(g, fitText(this, getMessage(), getWidth() - 8), left + getWidth() / 2, top + (getHeight() - font.lineHeight) / 2, color);
//? else
//?~                 centeredPlain(g, fitText(this, getMessage(), getWidth() - 8), left + getWidth() / 2, top + (getHeight() - font.lineHeight) / 2, color);
//? end
            } else if (style == ButtonStyle.LINK) {
//? if mc >= 26
                g.text(font, fitText(this, getMessage(), getWidth() - 26), left + 9, top + 6, color, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitText(this, getMessage(), getWidth() - 26), left + 9, top + 6, color, TEXT_SHADOW);
//? end
                client.icons().drawGlyph(g, "erbium:action_arrow", right - 13, top + 6, symbol -> color);
            } else if (!(this instanceof SortButton) && !(this instanceof FilterButton) && !(this instanceof KeyboardButton) && !(this instanceof ResetButton)
                    && !(this instanceof AdvancedSettingsButton) && !(this instanceof PopupCloseButton)
                    && !(this instanceof PlusButton)) {
                var message = getMessage();
                if (cycleHotbar && !hotbarLabels.isEmpty()) {
                    int slot = (int) Math.floorMod(TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - hotbarCycleStart), hotbarLabels.size());
                    message = message.copy().append(" + ").append(fixedKeyLabel(hotbarLabels.get(slot)));
                }
                int inset = style == ButtonStyle.PROFILE_SHORTCUT ? 14 : 0;
                if (inset != 0) {
                    client.icons().drawGlyph(g, "erbium:profile/shortcut", left + 5, top + 7, symbol -> color);
                }
//? if mc >= 26
                centeredPlain(g, fitComponent(this, message, getWidth() - inset - 6), left + (getWidth() + inset) / 2, top + 6, color);
//? else
//?~                 centeredPlain(g, fitComponent(this, message, getWidth() - inset - 6), left + (getWidth() + inset) / 2, top + 6, color);
//? end
            }
        }
    }

    private final class SortButton extends OutlineButton {
        SortButton(int x) {
            super(Component.empty(), x, 15, 22, ButtonStyle.STANDARD, ErbiumScreen.this::cycleSort);
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 26
            super.extractContents(g, x, y, delta);
//? else
//?~             super.drawThemedContents(g, x, y, delta);
//? end
            int left = getX() + 5;
            int top = getY() + 5;
            String id = switch (sortMode) {
                case MOD_FIRST -> "erbium:sort/mod_first";
                case MINECRAFT_FIRST -> "erbium:sort/minecraft_first";
                case TEXT_ASC -> "erbium:sort/text_asc";
                case TEXT_DESC -> "erbium:sort/text_desc";
            };
            client.icons().drawGlyph(g, id, left, top, symbol -> ACCENT);
        }
    }

    private enum FilterMode {
        ALL, CONFLICTS, UNBOUND;

        private final String iconId = "erbium:filter/" + name().toLowerCase(Locale.ROOT);
    }

    private final class FilterButton extends OutlineButton {
        FilterButton(int x) {
            super(Component.empty(), x, 15, 22, ButtonStyle.STANDARD, ErbiumScreen.this::cycleFilter);
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 26
            super.extractContents(g, x, y, delta);
//? else
//?~             super.drawThemedContents(g, x, y, delta);
//? end
            int left = getX() + 5;
            int top = getY() + 5;
            client.icons().drawGlyph(g, filterMode.iconId, left, top, symbol -> ACCENT);
        }
    }

    private final class KeyboardButton extends OutlineButton {
        KeyboardButton(int x) {
            super(Component.empty(), x, 15, 22, ButtonStyle.STANDARD, ErbiumScreen.this::toggleVisualKeyboard);
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 26
            super.extractContents(g, x, y, delta);
//? else
//?~             super.drawThemedContents(g, x, y, delta);
//? end
            if (visualKeyboardOpen) {
                int l = getX(), t = getY(), r = l + getWidth(), b = t + getHeight();
                fillControl(g, l + 1, t + 1, r - 1, b - 1, false, true, KEY_ON_FILL);
                g.fill(l, t, r, t + 1, ACCENT);
                g.fill(l, b - 1, r, b, ACCENT);
                g.fill(l, t + 1, l + 1, b - 1, ACCENT);
                g.fill(r - 1, t + 1, r, b - 1, ACCENT);
            }
            int left = getX() + 5;
            int top = getY() + 6;
            client.icons().drawGlyph(g, "erbium:keyboard", left, top, symbol -> ACCENT);
        }
    }

    private final class ResetButton extends OutlineButton {
        private final Consumer<Boolean> onReset;

        ResetButton(Component name, int x, int y, int width, Runnable action) {
            this(name, x, y, width, ignored -> action.run());
        }

        ResetButton(Component name, int x, int y, int width, Consumer<Boolean> onReset) {
            super(name, x, y + Math.max(0, (20 - width) / 2), width, Math.min(width, 20), ButtonStyle.STANDARD, () -> onReset.accept(false));
            this.onReset = onReset;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            onReset.accept(event.hasShiftDown());
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             onReset.accept(Screen.hasShiftDown());
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 26
            super.extractContents(g, x, y, delta);
//? else
//?~             super.drawThemedContents(g, x, y, delta);
//? end
            int left = getX() + (getWidth() < 24 ? (getWidth() - 11) / 2 : getWidth() - 16);
            int top = getY() + (getHeight() - 11) / 2;
            int color = (isHovered() || isFocused()) ? ACCENT : INK;
            client.icons().drawGlyph(g, "erbium:reset", left, top, symbol -> color);
//? if mc >= 26
            if (getWidth() >= 24) g.text(font, fitText(this, getMessage(), getWidth() - 27), getX() + 8, getY() + 6, color, TEXT_SHADOW);
//? else
//?~             if (getWidth() >= 24) g.drawString(font, fitText(this, getMessage(), getWidth() - 27), getX() + 8, getY() + 6, color, TEXT_SHADOW);
//? end
        }
    }

    private ResetButton addReset(Component name, int x, int y, int width, Runnable action) {
        var button = new ResetButton(name, x, y, width, action);
        addWidget(button);
        paneWidgets.add(button);
        return button;
    }

    private enum ClipArea { FREE, NAV, PANE, POPUP }

    private record ClippedText(ClipArea area, int x, int y, int w, int h, List<Component> lines) {
        ClippedText(ClipArea area, int x, int y, int w, int h, Component full) {
            this(area, x, y, w, h, List.of(full));
        }
    }

    private static final String ELLIPSIS = "...";
    private final List<ClippedText> clippedTexts = new ArrayList<>();
    private ClipArea clipArea = ClipArea.FREE;

    private String fitText(Component text, int width) {
        return font.width(text) <= width ? text.getString()
            : font.plainSubstrByWidth(text.getString(), Math.max(0, width - font.width(ELLIPSIS))) + ELLIPSIS;
    }

    /** Fits text into a width, and remembers the full text so hovering the given area shows it in a tooltip. */
    private String fitText(Component text, int width, int x, int y, int w, int h, Component full) {
        if (font.width(text) > width) clippedTexts.add(new ClippedText(clipArea, x, y, w, h, full));
        return fitText(text, width);
    }

    private String fitText(AbstractWidget owner, Component text, int width) {
        return fitText(text, width, owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight(), text);
    }

    private String fitText(AbstractWidget owner, Component text, int width, Component full) {
        return fitText(text, width, owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight(), full);
    }

    /** Keeps the message's own styling when it fits; otherwise falls back to a truncated plain string. */
    private Component fitComponent(AbstractWidget owner, Component text, int width) {
        if (font.width(text) <= width) return text;
        return Component.literal(fitText(owner, text, width));
    }

    private List<Component> hoveredClip(int mouseX, int mouseY) {
        for (int i = clippedTexts.size() - 1; i >= 0; i--) {
            var clip = clippedTexts.get(i);
            if (popupOpen() ? clip.area() != ClipArea.POPUP : clip.area() == ClipArea.POPUP) continue;
            if (mouseX < clip.x() || mouseX >= clip.x() + clip.w() || mouseY < clip.y() || mouseY >= clip.y() + clip.h()) continue;
            switch (clip.area()) {
                case PANE -> { if (mouseX < sidebar + 1 || mouseY < paneTop() || mouseY >= bodyBottom) continue; }
                case NAV -> { if (mouseX >= sidebar || mouseY < BODY_TOP || mouseY >= navBottom) continue; }
                default -> {}
            }
            return clip.lines();
        }
        return null;
    }

    private class SearchField extends EditBox {
        private static final int HORIZONTAL_INSET = 5;
        private static final int VERTICAL_INSET = 6;
        private static final int CLEAR_WIDTH = 14;
        private final Component prompt;
        private final boolean mainSearch;

        SearchField(int x, int y, int width, int height) {
            this(x, y, width, height, label("search"), true);
        }

        SearchField(int x, int y, int width, int height, Component prompt) {
            this(x, y, width, height, prompt, false);
        }

        SearchField(int x, int y, int width, int height, Component prompt, boolean mainSearch) {
            super(font, x + HORIZONTAL_INSET, y + VERTICAL_INSET, Math.max(1, width - 2 * HORIZONTAL_INSET - CLEAR_WIDTH),
                height - 2 * VERTICAL_INSET, prompt);
            this.prompt = prompt;
            this.mainSearch = mainSearch;
            setBordered(false);
            refreshTheme();
        }

        private Component activePrompt() {
            if (mainSearch) {
                Component themed = ACTIVE_THEME.searchPlaceholder(client != null ? client.contributorDisplayName() : null, searchHintSeed);
                if (themed != null) return themed;
            }
            return prompt;
        }

        void refreshTheme() {
            Component hintText = activePrompt();
            setHint(TEXT_SHADOW ? hintText.copy().withStyle(s -> s.withColor(MUTED & 0xffffff)) : Component.empty());
            setTextColor(INK);
            setTextColorUneditable(MUTED);
//? if mc >= 1.21.9
            setTextShadow(TEXT_SHADOW);
//? end
        }

        void show(boolean shown) { visible = shown; }

        boolean canClear() { return isActive() && !getValue().isEmpty(); }

        boolean clearOnRightClick(double x, double y) {
            return isMouseOver(x, y) && clearValue();
        }

        private boolean clearValue() {
            if (!canClear()) return false;
            playDownSound(minecraft.getSoundManager());
            ErbiumScreen.this.setFocused(this);
            setValue("");
            return true;
        }

        private int outerRight() { return getX() + getWidth() + HORIZONTAL_INSET + CLEAR_WIDTH; }

        private boolean clearHit(double x, double y) {
            return canClear() && x >= outerRight() - CLEAR_WIDTH && isMouseOver(x, y);
        }

        // The clear icon sits outside EditBox's text bounds. Handle it before vanilla checks those bounds.
//? if mc >= 1.21.9
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (event.button() == 0 && clearHit(event.x(), event.y())) return clearValue();
            return super.mouseClicked(event, doubleClick);
        }
//? else
//?~         @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
//?~             if (button == 0 && clearHit(mouseX, mouseY)) return clearValue();
//?~             return super.mouseClicked(mouseX, mouseY, button);
//?~         }
//? end

        @Override public boolean isMouseOver(double x, double y) {
            return isActive() && isVisible()
                && x >= getX() - HORIZONTAL_INSET && x < outerRight()
                && y >= getY() - VERTICAL_INSET && y < getY() + getHeight() + VERTICAL_INSET;
        }

//? if mc >= 26
//? if mc >= 26.4
//?~         @Override public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
//?~             int x = graphics.mouseX(), y = graphics.mouseY();
//? else
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
//? end
//? else
//?~         @Override public void renderWidget(GuiGraphics graphics, int x, int y, float delta) {
//? end
            int left = getX() - HORIZONTAL_INSET;
            int top = getY() - VERTICAL_INSET;
            int right = outerRight();
            int bottom = getY() + getHeight() + VERTICAL_INSET;
            boolean highlighted = isFocused() || isHovered();
            int stroke = 0x40000000 | ((highlighted ? (HILITE & 0xffffff) : ACCENT) & 0xffffff);
            fillInput(graphics, left, top, right, bottom, highlighted, highlighted ? BUTTON_HOVER : BUTTON_SURFACE);
            graphics.fill(left, top, right, top + 1, stroke);
            graphics.fill(left, bottom - 1, right, bottom, stroke);
            graphics.fill(left, top + 1, left + 1, bottom - 1, stroke);
            graphics.fill(right - 1, top + 1, right, bottom - 1, stroke);
            graphics.enableScissor(getX(), top + 1, getX() + getWidth(), bottom - 1);
//? if mc >= 26
//? if mc >= 26.4
//?~             super.extractWidgetRenderState(graphics);
//? else
            super.extractWidgetRenderState(graphics, x, y, delta);
//? end
//? else
//?~             super.renderWidget(graphics, x, y, delta);
//? end
            if (!TEXT_SHADOW && getValue().isEmpty() && !isFocused()) {
//? if mc >= 26
                graphics.text(font, activePrompt(), getX(), getY(), MUTED, false);
//? else
//?~                 graphics.drawString(font, activePrompt(), getX(), getY(), MUTED, false);
//? end
            }
            graphics.disableScissor();
//? if mc >= 26
            if (canClear()) centeredPlain(graphics, "×", right - CLEAR_WIDTH / 2, top + 6,
//? else
//?~             if (canClear()) centeredPlain(graphics, "×", right - CLEAR_WIDTH / 2, top + 6,
//? end
                clearHit(x, y) ? INK : MUTED);
        }
    }

    private final class CustomName extends SearchField {
        private final String ref;
        private boolean editing;

        CustomName(ClientErbium.Row row, int x, int y, int width, String value) {
            super(x, y, width, 20, label("unnamed"));
            ref = row.ref();
            setMaxLength(80);
            setValue(value);
            setEditable(false);
        }

        @Override boolean canClear() { return editing && super.canClear(); }

        void beginEditing() {
            editing = true;
            setEditable(true);
            ErbiumScreen.this.setFocused(this);
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (doubleClick) beginEditing();
            if (editing) super.onClick(event, doubleClick);
        }
//? else
//?~         @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
//?~             if (button != 0 || !isMouseOver(mouseX, mouseY)) return false;
//?~             if (lastClickDouble && !editing) beginEditing();
//?~             if (editing) super.mouseClicked(mouseX, mouseY, button);
//?~             return true;
//?~         }
//? end

        @Override public void setFocused(boolean focused) {
            super.setFocused(focused);
            if (!focused) {
                editing = false;
                setEditable(false);
            }
        }

//? if mc >= 26
//? if mc >= 26.4
//?~         @Override public void extractWidgetRenderState(GuiGraphicsExtractor g) {
//? else
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
//? end
//? else
//?~         @Override public void renderWidget(GuiGraphics g, int x, int y, float delta) {
//? end
            int color = failedRows.contains(ref) ? WARNING : INK;
            setTextColor(color);
            if (editing) {
//? if mc >= 26
//? if mc >= 26.4
//?~                 super.extractWidgetRenderState(g);
//? else
                super.extractWidgetRenderState(g, x, y, delta);
//? end
//? else
//?~                 super.renderWidget(g, x, y, delta);
//? end
                return;
            }
            Component title = getValue().isBlank() ? label("unnamed") : Component.literal(getValue());
            String text = fitText(this, title, getWidth());
//? if mc >= 26
            g.text(font, text, getX(), getY(), color, TEXT_SHADOW);
//? else
//?~             g.drawString(font, text, getX(), getY(), color, TEXT_SHADOW);
//? end
            g.fill(getX(), getY() + 9, getX() + font.width(text), getY() + 10, color);
        }
    }

    @FunctionalInterface
    private interface Edit { void apply() throws IOException; }
    private interface ProfileEdit { void apply(String value) throws IOException; }
    private record ProfilePrompt(Component title, String initial, int maxLength, ProfileEdit edit) {}

    private final ClientErbium client;
    private final Screen parent;
    private final KeyBindsScreen vanilla;
    private final List<AbstractWidget> navWidgets = new ArrayList<>();
    private final List<AbstractWidget> settingsTabWidgets = new ArrayList<>();
    private final List<AbstractWidget> paneWidgets = new ArrayList<>();
    private final List<AbstractWidget> popupWidgets = new ArrayList<>();
    private final Map<AbstractWidget, List<Component>> tooltips = new HashMap<>();
    private final Map<AbstractWidget, List<ConflictTarget>> conflictTargets = new HashMap<>();
    private final Map<AbstractWidget, List<ConflictTarget>> visualKeyTargets = new HashMap<>();
    private final Map<AbstractWidget, VisualKeySummary> visualKeySummaries = new HashMap<>();
    private final List<AbstractWidget> visualWidgets = new ArrayList<>();
    private VisualKeyboardLayout.Tab visualTab = VisualKeyboardLayout.Tab.LEFT;
    private boolean visualSingleOnly;
    private int visualX, visualY, visualW, visualH;
    private int mouseBodyX, mouseBodyY, mouseBodyW, mouseBodyH;
    private boolean visualKeyboardOpen;
    private Button visualKeyboardButton;
    private record VisualKeySummary(VisualKeyboardLayout.KeySpec spec, BindingConflict highest, List<ConflictTarget> entries) {}
    private AbstractWidget conflictJumpWidget;
    private int conflictJumpIndex;
    private String flashRowRef;
    private long flashRowUntil;
    private String popupRef;
    private Confirmation confirmation;
    private ProfilePrompt profilePrompt;
    private ProfileLibrary.Card profileMenu;
    private SearchField profilePromptField;
    private List<ProfileLibrary.Card> profileCards = List.of();
    private String namingProfile;
    private String pressedProfile;
    private boolean profileCardsDirty;
    private boolean profileWindowActive;
    private List<ProfileFooterButton> profileFooterButtons = List.of();
    private SearchField profileSearch;
    private String profileQuery = "";
    private SearchField themeSearch;
    private String themeQuery = "";
    private ProfileFooterButton themeLocateButton;
    private String dragCandidateThemeId;
    private String draggingThemeId;
    private int themeDragGridLeft, themeDragGridTop, themeDragCardW, themeDragColumns, themeDragTargetIndex = -1;
    private double themeDragStartX, themeDragStartY, themeDragMouseX, themeDragMouseY;
    private ErbiumTheme themeDrawerTarget;
    private boolean themeDrawerRight = true;
    private String themeDrawerOpenDropdown; // "season", "hour", "hemisphere", or null
    private int themeDropX, themeDropY, themeDropW, themeDropH;
    private boolean profileRefreshPending;
    private boolean vanillaControlsPending;
    private List<FormattedCharSequence> confirmationLines = List.of();
    private ClientErbium.Row popupRow;
    private int popupX, popupY, popupW, popupH;
    private boolean rowsDirty;
    private final Map<String, Draft> drafts = new HashMap<>();
    private final Set<String> failedRows = new java.util.HashSet<>();
    private final Set<String> held = new LinkedHashSet<>();
    private final Set<String> captured = new LinkedHashSet<>();
    private final Map<String, List<ConflictItem>> conflicts = new HashMap<>();
    private final Map<String, BindingConflict> categoryConflicts = new HashMap<>();
    private BindingConflict customConflict = BindingConflict.NONE;
    private List<Section> categories = List.of();
    private final Map<String, Boolean> collapsedCategories = new HashMap<>();
    private String autoExpandedCategory;
    private final long hotbarCycleStart = System.nanoTime();
    private List<String> hotbarLabels = List.of();
    private List<ClientErbium.Row> allRows = List.of();
    private List<Section> sections = List.of();
    private Page page = Page.BINDINGS;
    private SettingsTab settingsTab = SettingsTab.GENERAL;
    private boolean creditsCollapsed;
    private final boolean serverReview;
    private int serverRevision;
    private double scroll;
    private final SmoothListScroll paneWheel = new SmoothListScroll();
    private final SmoothListScroll navWheel = new SmoothListScroll();
    private double navScroll;
    private boolean draggingPane, draggingNav;
    private long lastNavScrollAt, lastPaneScrollAt;
    private double trackedNavScroll = Double.NaN, trackedPaneScroll = Double.NaN;
    private double thumbOffset;
    private String query = "";
    private String activeSection;
    private String recording;
    private boolean nativeCapture;
    private net.minecraft.client.KeyMapping nativeCaptureMapping;
    private boolean oneConfigCapture;
    private boolean redirectTarget;
    private Button recordingButton;
    private Component error;
    private long saveAfter = Long.MAX_VALUE;
    private SearchField search;
    private final int searchHintSeed = java.util.concurrent.ThreadLocalRandom.current().nextInt(3);
    private Button done;
    private Button leaveServer;
    private long errorUntil;
    private long reviewHintUntil;
    private Button conflictFilter;
    private Button settingsButton;
    private Button logoButton;
    private Button aboutButton;
    private String versionText = "";
    private SortButton sortButton;
    private SortMode sortMode = SortMode.MOD_FIRST;
    private FilterMode filterMode = FilterMode.ALL;
    private int sidebar;
    private int bodyBottom;
    private int navBottom;
    private int debugClicks;
    private long lastDebugClick;
    private int titleDebugClicks;
    private long titleDebugClickStart;
//? if mc < 1.21.9
//?~     private long lastClickAt;
//?~     private double lastClickX;
//?~     private double lastClickY;
//?~     private boolean lastClickDouble;
//? end
    private int bodyHeight;
    private int contentEnd;
    private ClientErbium.Row wheelIconRow;
    private ProfileLibrary.Card profileIconCard;
    private boolean closingProfileMenu;
    private String dragCandidateProfileId;
    private String draggingProfileId;
    private double dragStartX, dragStartY, dragMouseX, dragMouseY;
    private int dragTargetIndex = -1;
    private int dragGridLeft, dragGridTop, dragCardW, dragColumns;
    private int wheelIconPage;
    private final Map<String, BindingConflict> subConflicts = new HashMap<>();
    private final Set<String> expandedSubBindings = new LinkedHashSet<>();
    private final Map<String, List<ClientErbium.Row>> emiAlternatives = new LinkedHashMap<>();
    private final Map<String, List<Shortcut>> ipnAlternatives = new LinkedHashMap<>();
    private boolean triggerDropdownOpen;
    private int triggerMenuX, triggerMenuY, triggerMenuW, triggerMenuH;
    private boolean contextDropdownOpen;
    private int contextMenuX, contextMenuY, contextMenuW, contextMenuH;
    private int unifiedConflictPage;
    private int unifiedWheelSelectedIdx;
    private int wheelActionHeight;
    private int unifiedWheelPage;
    private int unifiedWheelSwapIdx = -1;
    private String unifiedIconPickerNs;
    private int wheelIconNsOffset;
    private int wheelIconNsMaxOffset;
    private boolean wheelIconNsOverflow;
    private int wheelIconTotalPages = 1;
    private String wheelIconSearch = "";
    private boolean wheelIconSearchFocused;
    private SearchField unifiedWheelNameField;

    ErbiumScreen(ClientErbium client, Screen parent, KeyBindsScreen vanilla) {
        this(client, parent, vanilla, false);
    }

    static ErbiumScreen openProfiles(ClientErbium client, Screen parent) {
        var screen = new ErbiumScreen(client, parent, null, false);
        screen.page = Page.SETTINGS;
        screen.settingsTab = SettingsTab.PROFILES;
        return screen;
    }

    ErbiumScreen(ClientErbium client, Screen parent, KeyBindsScreen vanilla, boolean serverReview) {
        super(label(serverReview ? "server_review" : "title"));
        this.serverReview = serverReview;
        if (serverReview) reviewHintUntil = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        this.client = client;
        this.parent = parent;
        this.vanilla = vanilla;
        this.sortMode = client.conflictOptions().sortMode();
        if (serverReview && hasOwnerBindings()) this.page = Page.SERVER;
    }

    static Component label(String key, Object... args) { return Translations.label(key, args); }

    private static String readVersion() {
        try (var stream = ErbiumScreen.class.getResourceAsStream("/erbium.version")) {
            return stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) { return ""; }
    }

    private static String displayKey(String key) {
        return ClientErbium.bindingKeyName(key).getString();
    }

    private static String displayShortcut(Shortcut shortcut) {
        if (shortcut == null) return label("unbound").getString();
        var parts = new ArrayList<String>();
        for (var modifier : Shortcut.Modifier.values()) if (shortcut.modifiers().contains(modifier)) parts.add(modifier.name());
        shortcut.keys().forEach(key -> parts.add(displayKey(key)));
        return String.join(" + ", parts);
    }

    // Shadowless text helpers (centeredText/drawCenteredString have no shadow overload)
//? if mc >= 26
    private void centeredPlain(GuiGraphicsExtractor g, String text, int cx, int y, int color) {
        g.text(font, text, cx - font.width(text) / 2, y, color, TEXT_SHADOW);
    }

    private void centeredPlain(GuiGraphicsExtractor g, Component text, int cx, int y, int color) {
        g.text(font, text, cx - font.width(text) / 2, y, color, TEXT_SHADOW);
    }
//? else
//?~     private void centeredPlain(GuiGraphics g, String text, int cx, int y, int color) {
//?~         g.drawString(font, text, cx - font.width(text) / 2, y, color, TEXT_SHADOW);
//?~     }
//?~
//?~     private void centeredPlain(GuiGraphics g, Component text, int cx, int y, int color) {
//?~         g.drawString(font, text, cx - font.width(text) / 2, y, color, TEXT_SHADOW);
//?~     }
//? end

    private int activeThemeRevision;

    private void applyThemeColors() {
        ErbiumTheme theme = client.activeTheme();
        ACTIVE_THEME = theme;
        activeThemeRevision = theme.dynamicRevision();
        WARNING = theme.warning();
        INK = theme.ink();
        MUTED = theme.muted();
        ACCENT = theme.accent();
        BORDER = theme.border();
        SURFACE = theme.surface();
        SIDEBAR_SURFACE = theme.sidebarSurface();
        TOOLBAR_SURFACE = theme.toolbarSurface();
        BUTTON_SURFACE = theme.buttonSurface();
        BUTTON_HOVER = theme.buttonHover();
        TOOLTIP_SURFACE = theme.tooltipSurface();
        TOOLTIP_BORDER = theme.tooltipBorder();
        ACTIVE_FILL = theme.activeFill();
        SOFT_HOVER_FILL = theme.softHoverFill();
        ROW_HOVER_FILL = theme.rowHoverFill();
        KEY_ON_FILL = theme.keyOnFill();
        TAB_ON_FILL = theme.tabOnFill();
        HOVER_STROKE = theme.hoverStroke();
        TEXT_SHADOW = theme.textShadow();
        HILITE = theme.highlight();
        CAP_HOVER_STROKE = theme.capHoverStroke();
        CAP_HOVER_OVERLAY = theme.capHoverOverlay();
        CAP_UNBOUND_FILL = theme.capUnboundFill();
        CAP_UNBOUND_STROKE = theme.capUnboundStroke();
        CAP_UNBOUND_TEXT = theme.capUnboundText();
        CAP_BOUND_FILL = theme.capBoundFill();
        MOUSE_BODY_FILL = theme.mouseBodyFill();
        if (search != null) search.refreshTheme();
        if (profileSearch != null) profileSearch.refreshTheme();
        if (themeSearch != null) themeSearch.refreshTheme();
        if (profilePromptField != null) profilePromptField.refreshTheme();
        if (visualKeyboardOpen) buildVisualKeyboardDrawer();
    }

    @Override protected void init() {
        applyThemeColors();
        sidebar = Math.max(76, Math.min(152, width / 4));
        bodyBottom = height;
        bodyHeight = Math.max(1, bodyBottom - BODY_TOP);
        navBottom = Math.max(BODY_TOP, bodyBottom - 2 * NAV_ROW - 7);
        search = new SearchField(sidebar + 12, 15, Math.max(40, width - sidebar - (serverReview ? 152 : 126)), 20);
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            scroll = navScroll = 0;
            rebuild(false);
        });
        addRenderableWidget(search);
        done = addRenderableWidget(serverReview
            ? toolbarIcon("server_continue", width - 34, true, () -> {
                if (!client.remote().isReviewing()) {
                    client.screen(parent);
                    return;
                }
                if (commitDrafts()) update(client.remote()::confirm, false);
            })
            : new PopupCloseButton(width - 34, 15, 22, true, this::onClose));
        setThemedTooltip(done, label(serverReview ? "server_continue" : "close"));
        if (serverReview) {
            leaveServer = addRenderableWidget(toolbarIcon("server_leave", width - 60, false, client.remote()::leave));
            setThemedTooltip(leaveServer, label("server_leave"));
        }
        int offset = serverReview ? 26 : 0;
        conflictFilter = addRenderableWidget(new FilterButton(width - 60 - offset));
        updateFilterButton();
        sortButton = addRenderableWidget(new SortButton(width - 86 - offset));
        updateSortButton();
        visualKeyboardButton = addRenderableWidget(new KeyboardButton(width - 112 - offset));
        setThemedTooltip(visualKeyboardButton, label("visual_keyboard"));
        String version = VERSION.startsWith("v") || VERSION.startsWith("V") ? VERSION.substring(1) : VERSION;
        versionText = fitText(Component.literal(version), Math.max(1, sidebar - TITLE_X - 15));
        int aboutX = sidebar - 17;
        int titleWidth = Math.max(1, aboutX - TITLE_X - 2);
        Component title = Component.literal("Erbium");
        float titleScale = Math.min(1.5f, (float) titleWidth / font.width(title));
        settingsButton = addRenderableWidget(new ThemedButton(TITLE_X, 5, titleWidth, 20, title, ignored -> {
                openPage(Page.SETTINGS);
            }, narration -> narration.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
//? if mc >= 1.21.6
                g.pose().pushMatrix().translate(TITLE_X, 10.5f).scale(titleScale, titleScale);
//? else
//?~                 g.pose().pushPose();
//?~                 g.pose().translate(TITLE_X, 10.5f, 0);
//?~                 g.pose().scale(titleScale, titleScale, 1f);
//? end
//? if mc >= 26
                g.text(font, getMessage(), 0, 0, ACCENT, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, getMessage(), 0, 0, ACCENT, TEXT_SHADOW);
//? end
//? if mc >= 1.21.6
                g.pose().popMatrix();
//? else
//?~                 g.pose().popPose();
//? end
                if (!versionText.isBlank()) {
//? if mc >= 26
                    g.text(font, versionText, TITLE_X, VERSION_Y, MUTED, TEXT_SHADOW);
//? else
//?~                     g.drawString(font, versionText, TITLE_X, VERSION_Y, MUTED, TEXT_SHADOW);
//? end
                    if (UpdateCheck.available()) {
                        int xStar = updateStarX();
                        int yStar = VERSION_Y - 2;
                        double pulse = (1 + Math.sin(System.nanoTime() / 250_000_000.0)) / 2;
                        int glow = (int) (40 + pulse * 100) << 24 | 0xffcf44;
                        g.fill(xStar - 1, yStar + 2, xStar + 7, yStar + 3, glow);
                        g.fill(xStar + 2, yStar - 1, xStar + 3, yStar + 7, glow);
                        drawPixelStar(g, xStar, yStar, pulse > 0.7 ? 0xfffff4ac : 0xffffcb42);
                        if (pulse > 0.5) g.fill(xStar + 6, yStar, xStar + 7, yStar + 1, 0xffffffff);
                    }
                }
            }
        });
        setThemedTooltip(settingsButton, label("open_settings"));
        logoButton = addRenderableWidget(new ThemedButton(7, 9, 25, 26, label("open_settings"),
            ignored -> openPage(Page.SETTINGS), narration -> narration.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
                if (ACTIVE_THEME.replacesLogo()) {
                    client.icons().drawThemeLogo(g, ACTIVE_THEME, getX(), getY());
                } else {
                    ErbiumIcons.draw(g, client.icons().embedLogo(), ACTIVE_THEME, getX(), getY(), 26);
                }
                if (ACTIVE_THEME.id().equals("christmas_annual")) {
                    ErbiumIcons.draw(g, client.icons().loaded("erbium:christmas_hat"), ACTIVE_THEME, getX() - 2, getY() - 6, 22);
                }
            }
        });
        setThemedTooltip(logoButton, label("open_settings"));
        aboutButton = addRenderableWidget(new ThemedButton(aboutX, 8, 15, 16, label("tab.about"),
            ignored -> openPage(Page.ABOUT), narration -> narration.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
                int color = page == Page.ABOUT || isHovered() || isFocused() ? ACCENT : INK;
                client.icons().drawGlyph(g, "erbium:about", getX() + 2, getY() + 2, symbol -> color);
            }
        });
        setThemedTooltip(aboutButton, label("tab.about"));
        profileWindowActive = minecraft.isWindowActive();
        profileFooterButtons = List.of(
            addRenderableWidget(new ProfileFooterButton(width - 106, "profiles.new", ProfileFooterIcon.ADD, () -> newProfile(null))),
            addRenderableWidget(new ProfileFooterButton(width - 82, "profiles.import", ProfileFooterIcon.IMPORT, () -> openProfileFolder(true))),
            addRenderableWidget(new ProfileFooterButton(width - 58, "profiles.locate", ProfileFooterIcon.LOCATE, this::locateActiveProfile)),
            addRenderableWidget(new ProfileFooterButton(width - 34, "profiles.refresh", ProfileFooterIcon.REFRESH, this::reloadProfiles)));
        profileFooterButtons.forEach(button -> setThemedTooltip(button, button.getMessage()));
        int profileAvailable = width - sidebar - 26;
        int profileCols = profileColumns(profileAvailable);
        int profileCardW = Math.max(48, (profileAvailable - (profileCols - 1) * PROFILE_CARD_GAP) / profileCols);
        int profileSearchW = Math.min(profileCardW, Math.max(48, width - 112 - (sidebar + 12)));
        profileSearch = new SearchField(sidebar + 12, height - 28, profileSearchW, 20, label("profiles.search"));
        profileSearch.setValue(profileQuery);
        profileSearch.setResponder(value -> {
            profileQuery = value;
            scroll = 0;
            rebuild(false);
        });
        profileSearch.show(onProfilesPage());
        addRenderableWidget(profileSearch);
        themeLocateButton = addRenderableWidget(new ProfileFooterButton(width - 34, "themes.locate", ProfileFooterIcon.LOCATE, this::locateActiveTheme));
        setThemedTooltip(themeLocateButton, themeLocateButton.getMessage());
        themeLocateButton.show(onThemesPage());
        int themeSearchW = Math.min(profileCardW, Math.max(48, width - 44 - (sidebar + 12)));
        themeSearch = new SearchField(sidebar + 12, height - 28, themeSearchW, 20, label("themes.search"));
        themeSearch.setValue(themeQuery);
        themeSearch.setResponder(value -> {
            themeQuery = value;
            scroll = 0;
            rebuild(false);
        });
        themeSearch.show(onThemesPage());
        addRenderableWidget(themeSearch);
        navWidgets.clear();
        settingsTabWidgets.clear();
        paneWidgets.clear();
        popupWidgets.clear();
        visualWidgets.clear();
        visualKeyTargets.clear();
        visualKeySummaries.clear();
        conflictTargets.clear();
        conflictJumpWidget = null;
        conflictJumpIndex = 0;
        rebuild();
    }

    private void openPage(Page target) {
        commitDrafts();
        cancelCapture();
        collapseAutoExpanded(null);
        boolean returningToProfiles = page != Page.SETTINGS && target == Page.SETTINGS && settingsTab == SettingsTab.PROFILES;
        if (page == Page.SETTINGS && target != Page.SETTINGS && settingsTab == SettingsTab.BINDINGS) {
            settingsTab = SettingsTab.GENERAL;
        }
        page = target;
        if (returningToProfiles) scanProfileImports();
        scroll = 0;
        rebuild(false);
    }

    private void cycleSort() {
        commitDrafts();
        cancelCapture();
        var modes = SortMode.values();
        var next = modes[(sortMode.ordinal() + 1) % modes.length];
        update(() -> client.saveConflictOptions(client.conflictOptions().withSortMode(next)), false);
        scroll = navScroll = 0;
        rebuild(false);
    }

    private void updateSortButton() {
        Component mode = label("sort." + sortMode.name().toLowerCase(Locale.ROOT));
        sortButton.setMessage(mode);
        setThemedTooltip(sortButton, label("sort", mode));
    }

    private boolean isMinecraftBinding(ClientErbium.Row row) {
        return row.vanilla() != null && client.isVanillaMinecraftMapping(row.vanilla());
    }

    private Comparator<ClientErbium.Row> bindingOrder() {
        Comparator<String> text = String.CASE_INSENSITIVE_ORDER;
        if (sortMode == SortMode.TEXT_DESC) text = text.reversed();
        var byText = Comparator.comparing(ClientErbium.Row::category, text)
            .thenComparing((ClientErbium.Row row) -> !ClientErbium.isProfileWheel(row.ref()))
            .thenComparing(ClientErbium.Row::name, text);
        Comparator<ClientErbium.Row> order = switch (sortMode) {
            case MOD_FIRST -> Comparator.comparing(this::isMinecraftBinding).thenComparing(byText);
            case MINECRAFT_FIRST -> Comparator.comparing((ClientErbium.Row row) -> !isMinecraftBinding(row)).thenComparing(byText);
            case TEXT_ASC, TEXT_DESC -> byText;
        };
        // Stable sorting preserves the saved creation order within the custom page.
        return Comparator.comparing((ClientErbium.Row row) -> row.user() != null)
            .thenComparing((a, b) -> a.user() == null ? order.compare(a, b) : 0);
    }

    private void cycleFilter() {
        commitDrafts();
        cancelCapture();
        var modes = FilterMode.values();
        filterMode = modes[(filterMode.ordinal() + 1) % modes.length];
        updateFilterButton();
        scroll = navScroll = 0;
        rebuild(false);
    }

    private void updateFilterButton() {
        Component mode = label("filter_" + filterMode.name().toLowerCase(Locale.ROOT));
        conflictFilter.setMessage(mode);
        setThemedTooltip(conflictFilter, mode);
    }

    private boolean clickCategoryIconAt(AbstractWidget button, Section section, double x, double y) {
        if (button instanceof SidebarButton sidebarButton && !sidebarButton.hasIcon()) return false;
        if (!button.isMouseOver(x, y) || x < button.getX() + button.getWidth() - 20) return false;
        if (!clickCategoryIcon(section)) return false;
        return true;
    }

    private boolean rightClickCategoryIcon(AbstractWidget button, Section section, double x, double y) {
        if (!clickCategoryIconAt(button, section, x, y)) return false;
        button.playDownSound(minecraft.getSoundManager());
        return true;
    }

    private boolean clickCategoryIcon(Section section) {
        if (section == null) return false;
        if (section.remote()) {
            toggleRemoteGroup(section);
            return true;
        }
        if (section.nativeId() != null) {
            return toggleNativeCategory(section);
        }
        if (section.configLink()) {
            String provider = section.badge() == SourceBadge.JEI ? "JEI" : section.externalProvider();
            return openExternalConfig(section.title(), provider);
        }
        return false;
    }

    private Component categoryIconResult(Section section) {
        if (section.remote()) {
            boolean enabled = section.remoteKeys().stream().anyMatch(client.remote()::selected);
            return label(enabled ? "server_group_disable" : "server_group_enable");
        }
        if (section.nativeId() != null) {
            String provider = section.nativeBadge().label();
            return label("compat.switch", section.disconnected() ? provider : "Erbium",
                section.disconnected() ? "Erbium" : provider);
        }
        String provider = section.externalProvider();
        if (ClientErbium.profileCategory().equals(section.title())) return label("profiles.open_hint");
        if ("Erbium".equals(provider)) return label("settings.open_hint");
        return label("external_open_hint", section.title());
    }

    private static boolean hasConfigLink(String modName, String provider, SourceBadge badge) {
        if ("OneConfig".equals(provider)) return OneConfigCompat.hasScreen();
        if (badge == SourceBadge.JEI) return ModMenuConfig.hasScreen("jei");
        if (provider == null) return false;
        if (EmiKeys.providerName().equals(provider)) return EmiKeys.hasConfigScreen() || ModMenuConfig.hasScreen("emi");
        return switch (provider) {
            case "Erbium" -> true;
            case "REI" -> ReiKeys.hasConfigScreen();
            case "libIPN" -> ModMenuConfig.hasScreen("inventoryprofilesnext");
            default -> MaLiLibKeys.hasConfigScreen(modName);
        };
    }

    private boolean openExternalConfig(String modName, String provider) {
        if (!commitDrafts()) return true;
        cancelCapture();
        if ("OneConfig".equals(provider)) return OneConfigCompat.openScreen();
        if ("Erbium".equals(provider)) {
            settingsTab = ClientErbium.profileCategory().equals(modName)
                ? SettingsTab.PROFILES : SettingsTab.BINDINGS;
            openPage(Page.SETTINGS);
            return true;
        }
        Compats.flushAll();
        if (EmiKeys.providerName().equals(provider)) {
            Screen target = EmiKeys.createConfigScreen(this);
            if (target == null) target = ModMenuConfig.open("emi", this);
            if (target == null) return false;
            client.screen(target);
            return true;
        }
        Screen target = switch (provider) {
            case "REI" -> ReiKeys.createConfigScreen(this);
            case "JEI" -> ModMenuConfig.open("jei", this);
            case "libIPN" -> ModMenuConfig.open("inventoryprofilesnext", this);
            default -> MaLiLibKeys.createConfigScreen(modName, this);
        };
        if (target == null) return false;
        client.screen(target);
        return true;
    }

    private void collapseAutoExpanded(String keepTitle) {
        if (autoExpandedCategory != null && !autoExpandedCategory.equals(keepTitle)) {
            collapsedCategories.put(autoExpandedCategory, true);
            autoExpandedCategory = null;
        }
    }

    private void addCategoryIconHint(Section section, int x, int y) {
        clippedTexts.add(new ClippedText(clipArea, x, y, 20, 20,
            List.of(label(section.thirdPartyLink() ? "category.external_action" : "category.icon_action"),
                categoryIconResult(section))));
    }

    private boolean toggleNativeCategory(Section section) {
        if (section.nativeId() == null) return false;
        if (!commitDrafts()) return true;
        cancelCapture();
        if (section.disconnected()) {
            update(() -> client.setNativeCategory(section.nativeId(), false));
        } else {
            Component warning = label("compat.warning", section.nativeBadge().label());
            if (LOADER_BADGE == SourceBadge.FORGE || LOADER_BADGE == SourceBadge.NEOFORGE) {
                warning = warning.copy().append(" ").append(label("compat.modifiers", LOADER_BADGE.label()));
            }
            showConfirmation(label("compat.title", section.title()), warning,
                label("compat.disable"), Component.translatable("gui.cancel"), confirmed -> {
                    if (confirmed) update(() -> client.setNativeCategory(section.nativeId(), true));
                });
        }
        return true;
    }

    private void toggleSection(Section section) {
        commitDrafts();
        cancelCapture();
        update(() -> {
            String id = section.id();
            boolean collapsed = !section.collapsed();
            client.saveCategoryCollapsed(id, collapsed);
            if (id.equals(autoExpandedCategory)) autoExpandedCategory = null;
            collapsedCategories.put(id, collapsed);
            rebuild(false);
        }, false);
    }

    private boolean isSectionCollapsed(String title, boolean external, boolean searching) {
        if (searching) return false;
        Boolean collapsed = collapsedCategories.get(title);
        return collapsed != null ? collapsed : client.categoryCollapsed(title, external);
    }

    private void rebuild() { rebuild(true); }

    private void rebuild(boolean refreshBindings) {
        paneWheel.cancel();
        navWheel.cancel();
        var prevSort = sortMode;
        sortMode = client.conflictOptions().sortMode();
        if (sortButton != null) updateSortButton();
        String filter = query.strip().toLowerCase(Locale.ROOT);
        boolean searching = !filter.isEmpty();
        Map<String, List<ClientErbium.Row>> groups = new LinkedHashMap<>();
        Map<String, String> externalProviders = new LinkedHashMap<>();
        Map<String, SourceBadge> sourceBadges = new LinkedHashMap<>();
        Map<String, String> nativeIds = new HashMap<>();
        var remote = client.remote();
        if (page == Page.SERVER && !hasOwnerBindings()) page = Page.BINDINGS;
        if (refreshBindings || rowsDirty || serverRevision != remote.revision() || allRows.isEmpty()) {
            rowsDirty = false;
            var rows = new ArrayList<>(client.rows());
            rows.addAll(client.remoteRows());
            serverRevision = remote.revision();
            allRows = rows.stream().sorted(bindingOrder()).toList();
            var bindings = new HashMap<net.minecraft.client.KeyMapping, Shortcut>();
            for (var row : allRows) if (row.vanilla() != null) bindings.put(row.vanilla(), row.shortcut());
            hotbarLabels = java.util.Arrays.stream(minecraft.options.keyHotbarSlots)
                .map(mapping -> displayShortcut(bindings.get(mapping))).toList();
            refreshIpnAlternatives();
            calculateConflicts();
        } else if (prevSort != sortMode) {
            allRows = allRows.stream().sorted(bindingOrder()).toList();
        }
        Map<String, List<String>> remoteKeys = new LinkedHashMap<>();
        emiAlternatives.clear();
        for (var row : allRows) {
            if (isEmiAlt(row.ref())) {
                String primary = emiPrimaryRef(row.ref());
                if (primary != null) {
                    emiAlternatives.computeIfAbsent(primary, ignored -> new ArrayList<>()).add(row);
                }
            }
        }
        for (var list : emiAlternatives.values()) {
            list.sort(Comparator.comparingInt(r -> emiAltIndex(r.ref())));
        }
        boolean ownerPage = page == Page.SERVER;
        for (boolean remoteFirst : List.of(true, false)) {
            for (var row : allRows) {
                if (row.user() != null || remoteRow(row) != remoteFirst) continue;
                if (ownerPage ? !ownerBinding(row) : ownerBinding(row)) continue;
                if (isEmiAlt(row.ref())) continue;
                String category = categoryId(row);
                if (remoteFirst) remoteKeys.computeIfAbsent(category, ignored -> new ArrayList<>()).add(remoteKey(row));
                String provider = client.isOneConfig(row.vanilla()) ? "OneConfig" : row.externalProvider();
                if (provider != null) externalProviders.putIfAbsent(category, provider);
                else if (!remoteFirst) {
                    SourceBadge badge = sourceBadgeFor(row);
                    if (badge != null) sourceBadges.putIfAbsent(category, badge);
                    // A translated title may cover multiple categories. Only switch a single native ID.
                    String id = client.nativeCategoryId(row);
                    nativeIds.merge(category, id == null ? "" : id, (first, next) -> first.equals(next) ? first : "");
                }
                boolean matched = matches(row, filter);
                if (!matched && isEmiPrimary(row)) {
                    for (var alt : emiAlternatives.getOrDefault(row.ref(), List.of())) {
                        if (matches(alt, filter)) { matched = true; break; }
                    }
                }
                if (matched) groups.computeIfAbsent(category, ignored -> new ArrayList<>()).add(row);
            }
        }
        var next = new ArrayList<Section>();
        int top = serverReview && hasReviewableKeys(page) ? 28 : 0;
        for (var entry : groups.entrySet()) {
            String provider = externalProviders.get(entry.getKey());
            var keys = remoteKeys.getOrDefault(entry.getKey(), List.of());
            SourceBadge badge = provider == null && keys.isEmpty() ? sourceBadges.get(entry.getKey()) : null;
            boolean collapsed = isSectionCollapsed(entry.getKey(), provider != null, searching);
            String nativeId = badge == null ? null : nativeIds.get(entry.getKey());
            if (nativeId != null && nativeId.isEmpty()) nativeId = null;
            var first = entry.getValue().get(0);
            next.add(new Section(first.category(), entry.getValue(), top, provider, badge, collapsed, keys,
                nativeId, nativeId != null && client.nativeOnly(first.vanilla()),
                hasConfigLink(first.category(), provider, badge)));
            top += collapsed ? 28 : 24 + sectionRowsHeight(entry.getValue()) + 8;
        }
        categories = next;
        sections = categories;
        navBottom = Math.max(BODY_TOP, bodyBottom - (hasOwnerBindings() ? 2 : 1) * NAV_ROW - 7);
        if (page == Page.CUSTOM) {
            var custom = allRows.stream().filter(row -> row.user() != null && matches(row, filter)).toList();
            sections = List.of(new Section(label("custom").getString(), custom, 0));
            top = 23 + sectionRowsHeight(custom) + ROW;
        } else if (page == Page.SETTINGS) {
            top = switch (settingsTab) {
                case GENERAL -> 244;
                case CONFLICTS -> 192;
                case PROFILES -> profileGridHeight();
                case BINDINGS -> 14 + erbiumBindings().size() * ROW;
                case PERSONALIZATION -> 244;
                case THEMES -> themeGridHeight();
                case ACHIEVEMENTS -> 28 + ErbiumAchievements.all().size() * 54;
            };
        } else if (page == Page.ABOUT) {
            top = (creditsCollapsed ? 120 : 144) + 64;
        } else if (page == Page.DEBUG) {
            top = 134;
        } else if (page != Page.BINDINGS && page != Page.SERVER) {
            top = 0;
        }
        contentEnd = top;
        if (visualKeyboardOpen) buildVisualKeyboardDrawer();
        else {
            visualH = 0;
            mouseBodyW = 0;
        }
        scroll = clamp(scroll, maxScroll());
        navScroll = clamp(navScroll, maxNavScroll());
        buildPane();
        buildNav();
        buildPopup();
    }

    private void calculateConflicts() {
        client.refreshContexts();
        conflicts.clear();
        categoryConflicts.clear();
        customConflict = BindingConflict.NONE;
        var policies = new HashMap<String, BindingConflict.Policy>();
        for (var row : allRows) {
            var policy = client.conflictPolicy(row);
            if (policy != null) policies.put(row.ref(), policy);
        }
        var remote = client.remote();
        var conflictRows = new ArrayList<ClientErbium.Row>(allRows.size() + 32);
        for (var row : allRows) {
            if (!remoteRow(row) || serverReview || remote.selected(remoteKey(row))) conflictRows.add(row);
        }
        if (!client.conflictOptions().displayAll()) {
            for (var extra : client.extraHiddenVanillaRows()) {
                conflictRows.add(extra);
                var policy = client.conflictPolicy(extra);
                if (policy != null) policies.put(extra.ref(), policy);
            }
        }
        var resolved = BindingConflict.resolve(conflictRows.stream()
            .map(row -> new BindingConflict.Binding(row.ref(), row.shortcut(), row.gesture()))
            .toList(), policies);
        boolean externalConflicts = client.conflictOptions().externalConflicts();
        boolean strictOrder = client.conflictOptions().triggers().strictOrder();
        var activeRows = new ArrayList<ClientErbium.Row>(allRows.size());
        var contexts = new HashMap<String, KeyContexts.Resolved>();
        for (var row : allRows) {
            if (!externalConflicts && row.isExternalLibrary()) continue;
            var entry = resolved.get(row.ref());
            if (entry == null || entry.chords().isEmpty()) continue;
            activeRows.add(row);
            contexts.put(row.ref(), client.context(row));
        }
        var byKey = new HashMap<String, List<ClientErbium.Row>>();
        for (var row : activeRows) {
            for (String key : conflictKeys(resolved.get(row.ref()))) {
                byKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(row);
            }
        }
        boolean hasAnyConflict = false;
        subConflicts.clear();
        for (var row : activeRows) {
            BindingConflict severity = BindingConflict.NONE;
            var items = new ArrayList<ConflictItem>();
            var entry = resolved.get(row.ref());
            var first = contexts.get(row.ref());
            var candidates = new LinkedHashSet<ClientErbium.Row>();
            for (String key : conflictKeys(entry)) candidates.addAll(byKey.get(key));
            for (var other : candidates) {
                if (other.ref().equals(row.ref())) continue;
                var conflict = BindingConflict.between(entry, resolved.get(other.ref()), strictOrder);
                if (conflict == BindingConflict.NONE) continue;
                var second = contexts.get(other.ref());
                if (row.ref().startsWith("erbium:") || other.ref().startsWith("erbium:")) {
                    if (!client.contextsConflict(first, second)) continue;
                } else if (first.unknown() || second.unknown()) {
                    hasAnyConflict = true;
                    if (!client.conflictOptions().unknownWarning()) continue;
                    conflict = BindingConflict.UNKNOWN_SCOPE;
                } else if (!client.contextsConflict(first, second)) continue;
                hasAnyConflict = true;
                if (client.conflictOptions().category().shows(conflict)) severity = higher(severity, conflict);
                items.add(new ConflictItem(conflict, other.ref(), other.category(), other.name().isBlank() ? label("unnamed").getString() : other.name(), other.shortcut()));
            }
            if (items.isEmpty()) continue;
            conflicts.put(row.ref(), items);
            if (isEmiAlt(row.ref())) {
                String primary = emiPrimaryRef(row.ref());
                if (primary != null) {
                    BindingConflict altSev = BindingConflict.NONE;
                    for (var item : items) {
                        if (client.conflictOptions().binding().shows(item.severity())) {
                            altSev = higher(altSev, item.severity());
                        }
                    }
                    if (altSev != BindingConflict.NONE) {
                        subConflicts.merge(primary, altSev, ErbiumScreen::higher);
                    }
                }
            }
            if (row.user() != null) customConflict = higher(customConflict, severity);
            else categoryConflicts.merge(categoryId(row), severity, ErbiumScreen::higher);
        }
        // Check native sub-bindings for conflicts symmetrically (respecting binding & category thresholds)
        record SubParticipant(ClientErbium.Row parent, int idx, String ref, String displayName, Shortcut shortcut,
                              BindingConflict.Entry entry, KeyContexts.Resolved ctx) {}
        List<SubParticipant> allSubs = new ArrayList<>();
        Map<String, List<SubParticipant>> subsByKey = new HashMap<>();
        for (var row : allRows) {
            if (isIpnPrimary(row) && externalConflicts) {
                List<Shortcut> alts = ipnAlternatives.getOrDefault(row.ref(), List.of());
                if (!alts.isEmpty()) {
                    var ctx = contexts.computeIfAbsent(row.ref(), ignored -> client.context(row));
                    String baseName = row.name().isBlank() ? label("unnamed").getString() : row.name();
                    for (int ai = 0; ai < alts.size(); ai++) {
                        Shortcut altSc = alts.get(ai);
                        if (altSc == null) continue;
                        String altRef = "ipnalt:" + ai + ":" + row.ref();
                        String altName = baseName + " +" + (ai + 1);
                        var altEntry = BindingConflict.Entry.regular(altRef, altSc, Gesture.SINGLE);
                        var sp = new SubParticipant(row, ai, altRef, altName, altSc, altEntry, ctx);
                        allSubs.add(sp);
                        for (String key : conflictKeys(altEntry)) {
                            subsByKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(sp);
                        }
                    }
                }
            }
            List<ClientConfig.SubBinding> subs = client.subBindings(row.ref());
            if (subs.isEmpty()) continue;
            var ctx = contexts.computeIfAbsent(row.ref(), ignored -> client.context(row));
            String baseName = row.name().isBlank() ? label("unnamed").getString() : row.name();
            for (int si = 0; si < subs.size(); si++) {
                var sub = subs.get(si);
                if (sub.shortcut() == null) continue;
                String subRef = "sub:" + si + ":" + row.ref();
                String subName = baseName + " +" + (si + 1);
                var subEntry = BindingConflict.Entry.regular(subRef, sub.shortcut(), sub.gesture());
                var sp = new SubParticipant(row, si, subRef, subName, sub.shortcut(), subEntry, ctx);
                allSubs.add(sp);
                for (String key : conflictKeys(subEntry)) {
                    subsByKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(sp);
                }
            }
        }
        var bindingThreshold = client.conflictOptions().binding();
        var categoryThreshold = client.conflictOptions().category();
        for (var sp : allSubs) {
            // !) sb = Sub-bindings
            BindingConflict subBindingSev = BindingConflict.NONE;
            BindingConflict subCatSev = BindingConflict.NONE;
            var subItems = conflicts.computeIfAbsent(sp.ref(), ignored -> new ArrayList<>());
            // 1) sb vs main rows
            var rowCandidates = new LinkedHashSet<ClientErbium.Row>();
            for (String key : conflictKeys(sp.entry())) {
                var list = byKey.get(key);
                if (list != null) rowCandidates.addAll(list);
            }
            for (var other : rowCandidates) {
                if (other.ref().equals(sp.parent().ref())) continue;
                var conflict = BindingConflict.between(sp.entry(), resolved.get(other.ref()), strictOrder);
                if (conflict == BindingConflict.NONE) continue;
                var second = contexts.get(other.ref());
                if (sp.parent().ref().startsWith("erbium:") || other.ref().startsWith("erbium:")) {
                    if (!client.contextsConflict(sp.ctx(), second)) continue;
                } else if (sp.ctx().unknown() || second.unknown()) {
                    hasAnyConflict = true;
                    if (!client.conflictOptions().unknownWarning()) continue;
                    conflict = BindingConflict.UNKNOWN_SCOPE;
                } else if (!client.contextsConflict(sp.ctx(), second)) continue;
                hasAnyConflict = true;
                if (bindingThreshold.shows(conflict)) subBindingSev = higher(subBindingSev, conflict);
                if (categoryThreshold.shows(conflict)) subCatSev = higher(subCatSev, conflict);
                String otherName = other.name().isBlank() ? label("unnamed").getString() : other.name();
                var itemForSub = new ConflictItem(conflict, other.ref(), other.category(), otherName, other.shortcut());
                subItems.add(itemForSub);
                conflicts.computeIfAbsent(other.ref(), ignored -> new ArrayList<>())
                    .add(new ConflictItem(conflict, sp.ref(), sp.parent().category(), sp.displayName(), sp.shortcut()));
                if (categoryThreshold.shows(conflict)) {
                    if (other.user() != null) customConflict = higher(customConflict, conflict);
                    else categoryConflicts.merge(categoryId(other), conflict, ErbiumScreen::higher);
                }
            }
            // 2) sb vs other sb
            var subCandidates = new LinkedHashSet<SubParticipant>();
            for (String key : conflictKeys(sp.entry())) {
                var list = subsByKey.get(key);
                if (list != null) subCandidates.addAll(list);
            }
            for (var otherSp : subCandidates) {
                if (otherSp.ref().equals(sp.ref())) continue;
                var conflict = BindingConflict.between(sp.entry(), otherSp.entry(), strictOrder);
                if (conflict == BindingConflict.NONE) continue;
                if (sp.ctx().unknown() || otherSp.ctx().unknown()) {
                    hasAnyConflict = true;
                    if (!client.conflictOptions().unknownWarning()) continue;
                    conflict = BindingConflict.UNKNOWN_SCOPE;
                } else if (!client.contextsConflict(sp.ctx(), otherSp.ctx())) continue;
                hasAnyConflict = true;
                if (bindingThreshold.shows(conflict)) subBindingSev = higher(subBindingSev, conflict);
                if (categoryThreshold.shows(conflict)) subCatSev = higher(subCatSev, conflict);
                var itemForSub = new ConflictItem(conflict, otherSp.ref(), otherSp.parent().category(), otherSp.displayName(), otherSp.shortcut());
                subItems.add(itemForSub);
            }
            if (subItems.isEmpty()) conflicts.remove(sp.ref());
            if (subBindingSev != BindingConflict.NONE) {
                subConflicts.merge(sp.parent().ref(), subBindingSev, ErbiumScreen::higher);
            }
            if (subCatSev != BindingConflict.NONE) {
                if (sp.parent().user() != null) customConflict = higher(customConflict, subCatSev);
                else categoryConflicts.merge(categoryId(sp.parent()), subCatSev, ErbiumScreen::higher);
            }
        }
        if (!allRows.isEmpty() && conflicts.values().stream()
                .flatMap(List::stream).noneMatch(item -> item.severity() == BindingConflict.EXACT)) {
            client.unlockAchievement(ErbiumAchievements.KEYBOARD_PEACE);
        }
        var editableRows = allRows.stream()
            .filter(row -> !row.isReadOnly() && !row.isExternalLibrary())
            .toList();
        if (!editableRows.isEmpty()) {
            if (!hasAnyConflict && editableRows.stream().allMatch(row -> row.shortcut() != null)) {
                client.unlockAchievement(ErbiumAchievements.PERFECTIONIST);
            }
            if (editableRows.stream().allMatch(row -> row.shortcut() == null)) {
                client.unlockAchievement(ErbiumAchievements.SILENCE_AT_LAST);
            }
        }
    }

    private static Set<String> conflictKeys(BindingConflict.Entry entry) {
        Set<String> keys = new LinkedHashSet<>();
        for (var chord : entry.chords()) {
            for (String key : chord.keys()) {
                keys.add(key);
                String side = key.replace("key.keyboard.left.", "").replace("key.keyboard.right.", "");
                switch (side) {
                    case "control" -> keys.add("@CTRL");
                    case "alt" -> keys.add("@ALT");
                    case "shift" -> keys.add("@SHIFT");
                    case "win", "super" -> keys.add("@SUPER");
                }
            }
            chord.modifiers().forEach(modifier -> keys.add("@" + modifier.name()));
        }
        return keys;
    }

    private static BindingConflict higher(BindingConflict first, BindingConflict second) {
        return first.ordinal() >= second.ordinal() ? first : second;
    }

    private static int conflictColor(BindingConflict conflict) {
        return ACTIVE_THEME.conflictColor(conflict);
    }

    private void openManagerBinding() {
        if (!commitDrafts()) return;
        filterMode = FilterMode.ALL;
        updateFilterButton();
        if (!query.isEmpty()) search.setValue("");
        openPage(Page.BINDINGS);
        for (var section : sections) {
            if (section.rows().stream().noneMatch(row -> row.ref().equals("manager"))) continue;
            if (section.collapsed()) {
                collapsedCategories.put(section.id(), false);
                rebuild(false);
                for (var updated : sections) {
                    if (updated.id().equals(section.id())) {
                        section = updated;
                        break;
                    }
                }
            }
            scroll = clamp(section.top(), maxScroll());
            buildPane();
            showActiveCategory();
            break;
        }
    }

    private boolean matchesFilterMode(ClientErbium.Row row) {
        if (filterMode == FilterMode.UNBOUND && row.shortcut() != null) return false;
        if (filterMode == FilterMode.CONFLICTS && conflicts.getOrDefault(row.ref(), List.of()).stream()
                .noneMatch(item -> client.conflictOptions().binding().shows(item.severity()))) return false;
        return true;
    }

    private boolean matches(ClientErbium.Row row, String filter) {
        if (!matchesFilterMode(row)) return false;
        if (filter.isEmpty()) return true;
        if (filter.startsWith("#")) {
            String expr = extractRequiredKeysExpr(filter);
            if (!expr.isEmpty() && row.shortcut() != null && matchesRequiredKeys(row, expr)) return true;
        }
        String binding = bindingText(row, displayShortcut(row.shortcut()), row.shortcut() != null).getString();
        if (filter.startsWith("%")) {
            String keyFilter = filter.substring(1).strip();
            if (!keyFilter.isEmpty() && row.shortcut() != null && matchesBindingText(binding, keyFilter)) return true;
        }
        Draft draft = drafts.get(row.ref());
        String name = draft == null ? row.name() : draft.name();
        String value = row.category() + " " + name + " " + binding;
        if (row.malilib() != null) value += " " + row.malilib().subCategory() + " " + MaLiLibKeys.providerName();
        if (row.rei() != null) value += " rei";
        if (isToolbarActivator(row)) value += " " + String.join(" ", hotbarLabels);
        if (row.user() != null) value += " " + (draft == null ? row.user().expression() : draft.expression());
        return JechSearch.contains(value.toLowerCase(Locale.ROOT), filter);
    }

    private static String extractRequiredKeysExpr(String filter) {
        if (filter.startsWith("#{")) {
            String inner = filter.substring(2);
            if (inner.endsWith("}")) inner = inner.substring(0, inner.length() - 1);
            return inner.strip();
        }
        return filter.substring(1).strip();
    }

    private boolean matchesRequiredKeys(ClientErbium.Row row, String expr) {
        List<String> required = splitRequiredKeyTokens(expr);
        if (required.isEmpty()) return false;
        Set<String> present = rowKeyTokens(row);
        for (String token : required) {
            if (!present.contains(token)) return false;
        }
        return true;
    }

    private static List<String> splitRequiredKeyTokens(String expr) {
        if (expr.equals("+")) return List.of("+");
        List<String> tokens = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            if (c == '+') {
                String part = cur.toString().strip();
                cur.setLength(0);
                if (!part.isEmpty()) {
                    tokens.add(part);
                } else if (!tokens.isEmpty() && i == expr.length() - 1) {
                    tokens.add("+");
                }
            } else {
                cur.append(c);
            }
        }
        String tail = cur.toString().strip();
        if (!tail.isEmpty()) tokens.add(tail);
        return tokens;
    }

    private Set<String> rowKeyTokens(ClientErbium.Row row) {
        Set<String> tokens = new java.util.HashSet<>();
        addShortcutTokens(tokens, row.shortcut());
        String ref = row.ref();
        if (ref.startsWith("minecraft:key.debug.") && !ref.equals("minecraft:key.debug.overlay")
                && !ref.equals("minecraft:key.debug.modifier")) {
            for (var candidate : allRows) {
                if (candidate.ref().equals("minecraft:key.debug.modifier") && candidate.shortcut() != null) {
                    addShortcutTokens(tokens, candidate.shortcut());
                    break;
                }
            }
        }
        return tokens;
    }

    private static void addShortcutTokens(Set<String> tokens, Shortcut shortcut) {
        if (shortcut == null) return;
        for (var mod : shortcut.modifiers()) {
             addModifierAliases(tokens, mod, true);
        }
        for (String keyName : shortcut.keys()) {
            addKeyToken(tokens, keyName);
            addKeyToken(tokens, displayKey(keyName));
            switch (keyName) {
                case "key.keyboard.left.control", "key.keyboard.right.control" -> addModifierAliases(tokens, Shortcut.Modifier.CTRL, false);
                case "key.keyboard.left.shift", "key.keyboard.right.shift" -> addModifierAliases(tokens, Shortcut.Modifier.SHIFT, false);
                case "key.keyboard.left.alt", "key.keyboard.right.alt" -> addModifierAliases(tokens, Shortcut.Modifier.ALT, false);
                case "key.keyboard.left.win", "key.keyboard.right.win" -> addModifierAliases(tokens, Shortcut.Modifier.SUPER, false);
                default -> {}
            }
        }
    }

    private static void addModifierAliases(Set<String> tokens, Shortcut.Modifier mod, boolean includePhysicalKeys) {
        switch (mod) {
            case CTRL -> {
                tokens.add("ctrl");
                tokens.add("control");
                if (includePhysicalKeys) {
                    addKeyToken(tokens, displayKey("key.keyboard.left.control"));
                    addKeyToken(tokens, displayKey("key.keyboard.right.control"));
                }
            }
            case SHIFT -> {
                tokens.add("shift");
                if (includePhysicalKeys) {
                    addKeyToken(tokens, displayKey("key.keyboard.left.shift"));
                    addKeyToken(tokens, displayKey("key.keyboard.right.shift"));
                }
            }
            case ALT -> {
                tokens.add("alt");
                tokens.add("opt");
                tokens.add("option");
                if (includePhysicalKeys) {
                    addKeyToken(tokens, displayKey("key.keyboard.left.alt"));
                    addKeyToken(tokens, displayKey("key.keyboard.right.alt"));
                }
            }
            case SUPER -> {
                tokens.add("super");
                tokens.add("sup");
                tokens.add("win");
                tokens.add("cmd");
                tokens.add("command");
                if (includePhysicalKeys) {
                    addKeyToken(tokens, displayKey("key.keyboard.left.win"));
                    addKeyToken(tokens, displayKey("key.keyboard.right.win"));
                }
            }
        }
    }

    private static void addKeyToken(Set<String> tokens, String raw) {
        if (raw == null) return;
        String lower = raw.strip().toLowerCase(Locale.ROOT);
        if (!lower.isEmpty()) tokens.add(lower);
    }

    private static boolean matchesBindingText(String binding, String keyFilter) {
        String lower = binding.toLowerCase(Locale.ROOT);
        if (JechSearch.contains(lower, keyFilter)) return true;
        if (keyFilter.indexOf('+') >= 0) {
            String normalized = keyFilter.replaceAll("\\s*\\+\\s*", " + ");
            return JechSearch.contains(lower, normalized);
        }
        return false;
    }

    private void buildNav() {
        if (navWidgets.contains(getFocused())) setFocused(null);
        navWidgets.forEach(w -> { tooltips.remove(w); removeWidget(w); });
        navWidgets.clear();
        int index = 0;
        for (var section : categories) {
            int y = BODY_TOP + index++ * NAV_ROW - (int) navScroll;
            if (y + NAV_ROW <= BODY_TOP || y >= navBottom) continue;
            sidebarButton(Component.literal(section.title()), y,
                () -> (page == Page.BINDINGS || page == Page.SERVER) && section.id().equals(activeSection),
                categoryConflicts.getOrDefault(section.id(), BindingConflict.NONE),
                section, () -> {
                commitDrafts();
                cancelCapture();
                collapseAutoExpanded(section.id());
                if (page != Page.SERVER) page = Page.BINDINGS;
                if (section.collapsed()) {
                    collapsedCategories.put(section.id(), false);
                    if (section.defaultCollapsed()) autoExpandedCategory = section.id();
                }
                rebuild(false);
                for (var updated : sections) {
                    if (updated.id().equals(section.id())) {
                        scroll = clamp(updated.top(), maxScroll());
                        buildPane();
                        showActiveCategory();
                        break;
                    }
                }
            });
        }
        int bottom = navBottom + 5;
        if (hasOwnerBindings()) {
            navLink(page == Page.SERVER ? Page.BINDINGS : Page.SERVER, page == Page.SERVER ? "server_local" : "server", bottom);
            bottom += NAV_ROW;
        }
        navLink(Page.CUSTOM, "custom", bottom);
    }

    private void navLink(Page target, String label, int y) {
        sidebarButton(label(label), y, () -> page == target || (target == Page.SETTINGS && page == Page.DEBUG),
            target == Page.CUSTOM ? customConflict : BindingConflict.NONE, null, () -> {
            commitDrafts();
            cancelCapture();
            collapseAutoExpanded(null);
            page = target;
            scroll = 0;
            rebuild(false);
        });
    }

    private void sidebarButton(Component name, int y, BooleanSupplier selected, BindingConflict severity,
                               Section section, Runnable click) {
        var button = new SidebarButton(name, y, selected, severity, section, click);
        addWidget(button);
        navWidgets.add(button);
    }

    private int contentTop() {
        return visualKeyboardOpen ? BODY_TOP + visualH : BODY_TOP;
    }

    private int paneTop() {
        return page == Page.SETTINGS ? contentTop() + SETTINGS_TAB_BAR : contentTop();
    }

    private int paneBottom() {
        if (page == Page.ABOUT) return Math.max(paneTop(), bodyBottom - ABOUT_FOOTER);
        return (onProfilesPage() || onThemesPage()) ? Math.max(paneTop(), height - 32) : bodyBottom;
    }

    private List<ClientErbium.Row> erbiumBindings() {
        return allRows.stream()
            .filter(row -> row.ref().equals("manager") || row.ref().startsWith("erbium:"))
            .toList();
    }

    private static String escapeSeparator(String raw) {
        return raw.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t");
    }

    private static String unescapeSeparator(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                switch (next) {
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case '\\' -> out.append('\\');
                    default -> { out.append('\\'); out.append(next); }
                }
            } else {
                out.append(ch);
            }
        }
        return out.toString();
    }

    private void openUrl(String url) {
        if (!openExternalUrl(url)) showError(Component.literal(url));
    }

    static boolean openExternalUrl(String url) {
        if (url == null || (!url.startsWith("https://") && !url.startsWith("http://"))) return false;
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String[] cmd = os.startsWith("windows") ? new String[] { "explorer.exe", url }
            : os.startsWith("mac") ? new String[] { "open", url }
            : new String[] { "xdg-open", url };
        try {
            new ProcessBuilder(cmd)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private void selectSettingsTab(SettingsTab tab) {
        if (settingsTab == tab || !commitDrafts()) return;
        cancelCapture();
        settingsTab = tab;
        scroll = 0;
        if (tab == SettingsTab.PROFILES) scanProfileImports();
        rebuild(false);
    }

    private final class SettingsTabButton extends ThemedButton {
        private final SettingsTab tab;

        SettingsTabButton(SettingsTab tab, int x, int y) {
            super(x, y, SETTINGS_TAB_WIDTH, SETTINGS_TAB_HEIGHT, label("tab." + tab.name().toLowerCase(Locale.ROOT)),
                ignored -> selectSettingsTab(tab), DEFAULT_NARRATION);
            this.tab = tab;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean selected = settingsTab == tab;
            boolean hot = isHovered() || isFocused();
            int fill = selected ? BUTTON_HOVER : hot ? BUTTON_HOVER : BUTTON_SURFACE;
            int border = selected ? ACCENT : hot ? ACCENT : BORDER;
            fillControl(g, getX(), getY(), getX() + width, getY() + height, hot, selected, fill);
            g.fill(getX(), getY(), getX() + width, getY() + 1, border);
            g.fill(getX(), getY() + height - 1, getX() + width, getY() + height, selected ? ACCENT : border);
            g.fill(getX(), getY() + 1, getX() + 1, getY() + height - 1, border);
            g.fill(getX() + width - 1, getY() + 1, getX() + width, getY() + height - 1, border);
            if (selected) g.fill(getX() + 1, getY() + height - 2, getX() + width - 1, getY() + height - 1, ACCENT);
            int color = !active ? MUTED : selected || isHovered() || isFocused() ? ACCENT : INK;
            var icon = client.icons().loaded(tab.iconId);
            if (icon != null) {
                int iconX = getX() + (width - icon.width()) / 2;
                int iconY = getY() + (height - icon.height()) / 2;
                client.icons().drawGlyph(g, tab.iconId, iconX, iconY, symbol -> color);
            }
        }
    }

//? if mc >= 26
    private void drawFoldArrow(GuiGraphicsExtractor g, int x, int y, boolean collapsed, int color) {
//? else
//?~     private void drawFoldArrow(GuiGraphics g, int x, int y, boolean collapsed, int color) {
//? end
        client.icons().drawGlyph(g, collapsed ? "erbium:fold_right" : "erbium:fold_down", x, y, symbol -> color);
    }

    private final class CollapsibleButton extends ThemedButton {
        private final boolean collapsed;

        CollapsibleButton(Component title, int x, int y, int width, boolean collapsed, Runnable click) {
            super(x, y, width, 20, title, ignored -> click.run(), DEFAULT_NARRATION);
            this.collapsed = collapsed;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth();
            boolean hot = isHovered() || isFocused();
            if (hot) g.fill(left, top + 2, right, top + 19, ROW_HOVER_FILL);
            int color = hot ? ACCENT : INK;
            drawFoldArrow(g, left + 2, top + 7, collapsed, color);
//? if mc >= 26
            g.text(font, fitText(this, getMessage(), Math.max(8, getWidth() - 16)), left + 14, top + 8, color, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, getMessage(), Math.max(8, getWidth() - 16)), left + 14, top + 8, color, TEXT_SHADOW);
//? end
            graphicsLine(g, left, right, top + 19);
        }
    }

    private final class AboutHeaderButton extends ThemedButton {
        private final boolean wiki;

        AboutHeaderButton(int x, int y, int width, boolean wiki) {
            super(x, y, width, 40, Component.literal(wiki ? "Wiki" : "Erbium"),
                ignored -> openUrl(wiki ? WIKI_URL : WEBSITE_URL), DEFAULT_NARRATION);
            this.wiki = wiki;
            setThemedTooltip(this, Component.literal(wiki ? WIKI_URL : WEBSITE_URL));
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean hot = isHovered() || isFocused();
            int fill = hot ? BUTTON_HOVER : BUTTON_SURFACE;
            int border = hot ? ACCENT : BORDER;
            fillControl(g, getX(), getY(), getX() + width, getY() + height, hot, false, fill);
            g.fill(getX(), getY(), getX() + width, getY() + 1, border);
            g.fill(getX(), getY() + height - 1, getX() + width, getY() + height, border);
            g.fill(getX(), getY() + 1, getX() + 1, getY() + height - 1, border);
            g.fill(getX() + width - 1, getY() + 1, getX() + width, getY() + height - 1, border);
            if (wiki) {
                int center = getX() + width / 2;
                ErbiumIcons.draw(g, client.icons().loaded("erbium:wiki"), ACTIVE_THEME, center - 9, getY() + 6, 18);
                int textX = center - font.width(getMessage()) / 2;
//? if mc >= 26
                g.text(font, getMessage(), textX, getY() + 26, ACCENT, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, getMessage(), textX, getY() + 26, ACCENT, TEXT_SHADOW);
//? end
                return;
            }
            ErbiumIcons.draw(g, client.icons().embedLogo(), ACTIVE_THEME, getX() + 10, getY() + 8, 26);
//? if mc >= 1.21.6
            g.pose().pushMatrix().translate(getX() + 40, getY() + 6).scale(1.5f, 1.5f);
//? else
//?~             g.pose().pushPose();
//?~             g.pose().translate(getX() + 40, getY() + 6, 0);
//?~             g.pose().scale(1.5f, 1.5f, 1f);
//? end
//? if mc >= 26
            g.text(font, Component.literal("Erbium"), 0, 0, ACCENT, TEXT_SHADOW);
//? else
//?~             g.drawString(font, Component.literal("Erbium"), 0, 0, ACCENT, TEXT_SHADOW);
//? end
//? if mc >= 1.21.6
            g.pose().popMatrix();
//? else
//?~             g.pose().popPose();
//? end
            if (!VERSION.isBlank()) {
                String ver = VERSION.startsWith("v") || VERSION.startsWith("V") ? VERSION : "v" + VERSION;
//? if mc >= 26
                g.text(font, fitText(Component.literal(ver), Math.max(8, width - 48)), getX() + 40, getY() + 24, MUTED, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitText(Component.literal(ver), Math.max(8, width - 48)), getX() + 40, getY() + 24, MUTED, TEXT_SHADOW);
//? end
            }
        }
    }

    private boolean onProfilesPage() { return page == Page.SETTINGS && settingsTab == SettingsTab.PROFILES; }

    private boolean onThemesPage() { return page == Page.SETTINGS && settingsTab == SettingsTab.THEMES; }

    private List<ErbiumTheme> visibleThemes() {
        List<ErbiumTheme> ordered = client.orderedUnlockedThemes();
        if (themeQuery == null || themeQuery.isBlank()) return ordered;
        String needle = themeQuery.trim().toLowerCase(Locale.ROOT);
        List<ErbiumTheme> filtered = new ArrayList<>();
        for (ErbiumTheme t : ordered) {
            String name = t.displayName().getString().toLowerCase(Locale.ROOT);
            String hint = label(t.unlockHintKey()).getString().toLowerCase(Locale.ROOT);
            if (name.contains(needle) || hint.contains(needle) || t.id().toLowerCase(Locale.ROOT).contains(needle)
                    || JechSearch.contains(name, needle) || JechSearch.contains(hint, needle)) {
                filtered.add(t);
            }
        }
        return filtered;
    }

    private int themeGridHeight() {
        int available = Math.max(120, width - sidebar - 26);
        int cols = profileColumns(available);
        int count = visibleThemes().size();
        int rows = Math.max(1, (count + cols - 1) / cols);
        return 24 + rows * (PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP) + 8;
    }

    private void locateActiveTheme() {
        String activeId = ACTIVE_THEME.id();
        List<ErbiumTheme> shown = visibleThemes();
        int idx = indexOfTheme(shown, activeId);
        if (idx < 0 && !themeQuery.isBlank()) {
            if (themeSearch != null) themeSearch.setValue("");
            else {
                themeQuery = "";
                rebuild(false);
            }
            shown = visibleThemes();
            idx = indexOfTheme(shown, activeId);
        }
        if (idx < 0) return;
        int columns = profileColumns(width - sidebar - 26);
        int row = idx / columns;
        paneWheel.cancel();
        scroll = clamp(20 + row * (PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP), maxScroll());
        buildPane();
    }

    private static int indexOfTheme(List<ErbiumTheme> themes, String id) {
        for (int i = 0; i < themes.size(); i++) {
            if (themes.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    @Override public void onFilesDrop(List<java.nio.file.Path> paths) {
        if (onProfilesPage() && !popupOpen() && !serverReview) client.importDroppedProfiles(paths);
    }

    private void scanProfileImports() {
        refreshProfileCards();
        client.scanProfileImports();
    }

    void profileImportFinished(Component error) {
        if (onProfilesPage() && error != null) showError(error);
        profileCardsDirty = true;
    }

    private void reloadProfiles() {
        scanProfileImports();
        rebuild();
    }

    private void openProfileFolder(boolean importing) {
        try {
            KeyContextDump.openFolder(importing ? client.profiles.inputFolder() : client.profiles.outputFolder());
        } catch (IOException | RuntimeException failure) {
            showError(label(importing ? "profiles.open_input_failed" : "profiles.open_output_failed"));
        }
    }

    private void locateActiveProfile() {
        String activeId = client.activeProfile();
        List<ProfileLibrary.Card> shown = visibleProfileCards();
        int idx = indexOfProfile(shown, activeId);
        if (idx < 0 && !profileQuery.isBlank()) {
            if (profileSearch != null) profileSearch.setValue("");
            else {
                profileQuery = "";
                rebuild(false);
            }
            shown = visibleProfileCards();
            idx = indexOfProfile(shown, activeId);
        }
        if (idx < 0) return;
        int columns = profileColumns(width - sidebar - 26);
        int row = idx / columns;
        paneWheel.cancel();
        scroll = clamp(row * (PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP), maxScroll());
        buildPane();
    }

    private static int indexOfProfile(List<ProfileLibrary.Card> cards, String id) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    private enum ProfileFooterIcon {
        ADD, IMPORT, LOCATE, REFRESH;

        private final String id = "erbium:profile/" + name().toLowerCase(Locale.ROOT);
    }

    private final class ProfileFooterButton extends ThemedButton {
        private final ProfileFooterIcon icon;

        ProfileFooterButton(int x, String title, ProfileFooterIcon icon, Runnable action) {
            super(x, ErbiumScreen.this.height - 28, 20, 20, label(title), ignored -> action.run(), narration -> narration.get());
            this.icon = icon;
        }

        void show(boolean shown) { visible = shown; }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
            drawSettingsFrame(g, this);
            int x = getX() + 4, y = getY() + 4;
            int color = isHovered() || isFocused() ? ACCENT : INK;
            client.icons().drawGlyph(g, icon.id, x, y, symbol -> color);
        }
    }

    private int profileColumns(int available) {
        return Math.max(1, (available + PROFILE_CARD_GAP) / (PROFILE_CARD_MIN_WIDTH + PROFILE_CARD_GAP));
    }

    private List<ProfileLibrary.Card> visibleProfileCards() {
        String filter = profileQuery.strip().toLowerCase(Locale.ROOT);
        if (filter.isEmpty()) return profileCards;
        List<ProfileLibrary.Card> result = new ArrayList<>();
        for (var card : profileCards) {
            if (card.id().equals(namingProfile)) {
                result.add(card);
                continue;
            }
            String text = card.name() + " " + profileNote(card).getString();
            String ref = ClientErbium.profileShortcutRef(card);
            var shortcutRow = allRows.stream().filter(row -> row.ref().equals(ref)).findFirst().orElse(null);
            if (shortcutRow != null && shortcutRow.shortcut() != null) {
                text += " " + displayShortcut(shortcutRow.shortcut());
            }
            if (JechSearch.contains(text.toLowerCase(Locale.ROOT), filter)) {
                result.add(card);
            }
        }
        return result;
    }

    private int profileGridHeight() {
        int columns = profileColumns(width - sidebar - 26);
        int count = visibleProfileCards().size();
        return 12 + ((count + columns - 1) / columns) * (PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP);
    }

    private void refreshProfileCards() {
        try {
            profileCards = client.profiles.cards();
            client.syncProfileShortcuts(profileCards);
        } catch (IOException | IllegalArgumentException failure) {
            showError(label("save_failed", failure.getMessage()));
        }
    }

    private void syncAfterProfileEdit() {
        refreshProfileCards();
        allRows = client.rows();
        buildPane();
    }

    private boolean hasProfileIcon(ProfileLibrary.Card card) {
        if (card.iconId() != null && !card.iconId().isBlank() && client.icons().get(card.iconId()) != null) return true;
        String type = card.icon().type();
        if ("pixel".equals(type) || "text".equals(type)) return true;
        return card.isUser() || card.isDefault();
    }

    boolean acceptsProfileShortcuts() {
        return !serverReview && !isCapturing() && !popupOpen()
            && !(getFocused() instanceof EditBox box && box.canConsumeInput());
    }

    void switchProfile(ProfileLibrary.Card card) {
        if (card.id().equals(client.activeProfile())) return;
        finishProfileChanges(() -> editProfiles(() -> {
            client.activateProfile(card);
            sortMode = client.conflictOptions().sortMode();
        }));
    }

    private void editProfiles(Edit edit) {
        update(() -> {
            edit.apply();
            refreshProfileCards();
        });
    }

    private Component profileNote(ProfileLibrary.Card card) {
        if (card.isUser()) return label("profiles.user_note");
        if (card.isDefault()) return label("profiles.default_note");
        return Component.literal(card.note());
    }

    private void buildProfileCards(int left, int top, int available) {
        int columns = profileColumns(available);
        int cardWidth = Math.max(48, (available - (columns - 1) * PROFILE_CARD_GAP) / columns);
        int step = PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP;
        dragGridLeft = left;
        dragGridTop = top;
        dragCardW = cardWidth;
        dragColumns = columns;
        List<ProfileLibrary.Card> shown = visibleProfileCards();
        for (int i = 0; i < shown.size(); i++) {
            int x = left + i % columns * (cardWidth + PROFILE_CARD_GAP);
            int y = top + i / columns * step;
            if (!visible(y, PROFILE_CARD_HEIGHT)) continue;
            var card = shown.get(i);
            var tile = new ProfileTile(card, i, x, y, cardWidth);
            addWidget(tile);
            paneWidgets.add(tile);
            var menu = new ThemedButton(x + cardWidth - 22, y + 3, 18, 18, Component.empty(), ignored -> {
                profileMenu = card;
                profileIconCard = null;
                buildPopup();
            }, s -> s.get()) {
//? if mc >= 26
                @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~                 @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                    int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                    boolean hot = isHovered() || isFocused();
                    g.fill(bx, by, br, bb, hot ? BUTTON_HOVER : SURFACE);
                    int bc = hot ? ACCENT : BORDER;
                    g.fill(bx, by, br, by + 1, bc);
                    g.fill(bx, bb - 1, br, bb, bc);
                    g.fill(bx, by + 1, bx + 1, bb - 1, bc);
                    g.fill(br - 1, by + 1, br, bb - 1, bc);
                    int col = hot ? ACCENT : INK;
                    client.icons().drawGlyph(g, "erbium:advanced", bx + 3, by + 4, symbol -> symbol == 'B' ? BORDER : col);
                }
            };
            setThemedTooltip(menu, label("profiles.actions"));
            addWidget(menu);
            paneWidgets.add(0, menu);
            String ref = ClientErbium.profileShortcutRef(card);
            allRows.stream().filter(row -> row.ref().equals(ref)).findFirst().ifPresent(row -> {
                int buttonWidth = Math.min(72, Math.min(cardWidth - 8, Math.max(48, cardWidth / 2)));
                var shortcut = bindingButton(row, x + cardWidth - buttonWidth - 4, y + 38, buttonWidth,
                    ButtonStyle.PROFILE_SHORTCUT);
                paneWidgets.remove(shortcut);
                paneWidgets.add(0, shortcut);
            });
            if (card.id().equals(namingProfile)) {
                var input = new SearchField(x + 26, y + 10, Math.max(16, cardWidth - 50), 18, label("profiles.name")) {
                    @Override public void setFocused(boolean focused) {
                        boolean wasFocused = isFocused();
                        super.setFocused(focused);
                        if (wasFocused && !focused) finishProfileName(card, getValue());
                    }
                };
                input.setMaxLength(64);
                addWidget(input);
                paneWidgets.add(0, input);
                setFocused(input);
            }
        }
    }

    private final class ProfileTile extends ThemedButton {
        private final ProfileLibrary.Card card;
        private final int index;

        ProfileTile(ProfileLibrary.Card card, int index, int x, int y, int width) {
            super(x, y, width, PROFILE_CARD_HEIGHT, Component.literal(card.name()), ignored -> {
                if (card.isBuiltIn() || !profileQuery.isBlank() || card.id().equals(namingProfile)) {
                    pressedProfile = card.id();
                    ErbiumScreen.this.setFocused(null);
                    switchProfile(card);
                }
            }, narration -> narration.get());
            this.card = card;
            this.index = index;
        }

//? if mc >= 1.21.9
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (!card.isBuiltIn() && profileQuery.isBlank() && !card.id().equals(namingProfile)
                    && isMouseOver(event.x(), event.y())
                    && "key.mouse.left".equals(InputConstants.Type.MOUSE.getOrCreate(event.button()).getName())) {
                playDownSound(minecraft.getSoundManager());
                ErbiumScreen.this.setFocused(null);
                pressedProfile = card.id();
                dragCandidateProfileId = card.id();
                draggingProfileId = null;
                dragStartX = dragMouseX = event.x();
                dragStartY = dragMouseY = event.y();
                dragTargetIndex = index;
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
//? else
//?~         @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
//?~             if (!card.isBuiltIn() && profileQuery.isBlank() && !card.id().equals(namingProfile)
//?~                     && isMouseOver(mouseX, mouseY)
//?~                     && "key.mouse.left".equals(InputConstants.Type.MOUSE.getOrCreate(button).getName())) {
//?~                 playDownSound(minecraft.getSoundManager());
//?~                 ErbiumScreen.this.setFocused(null);
//?~                 pressedProfile = card.id();
//?~                 dragCandidateProfileId = card.id();
//?~                 draggingProfileId = null;
//?~                 dragStartX = dragMouseX = mouseX;
//?~                 dragStartY = dragMouseY = mouseY;
//?~                 dragTargetIndex = index;
//?~                 return true;
//?~             }
//?~             return super.mouseClicked(mouseX, mouseY, button);
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
            int x = getX(), y = getY(), r = x + getWidth(), b = y + getHeight();
            if (card.id().equals(draggingProfileId)) {
                g.fill(x, y, r, b, SURFACE);
                g.fill(x, y, r, y + 1, BORDER);
                g.fill(x, b - 1, r, b, BORDER);
                g.fill(x, y + 1, x + 1, b - 1, BORDER);
                g.fill(r - 1, y + 1, r, b - 1, BORDER);
                return;
            }
            drawSettingsFrame(g, this);
            boolean current = card.id().equals(client.activeProfile());
            if (current) g.fill(x + 1, y + 1, x + 3, b - 1, ACCENT);
            if (draggingProfileId != null && !card.isBuiltIn() && index == dragTargetIndex) {
                g.fill(x, y, r, y + 2, ACCENT);
                g.fill(x, b - 2, r, b, ACCENT);
                g.fill(x, y + 2, x + 2, b - 2, ACCENT);
                g.fill(r - 2, y + 2, r, b - 2, ACCENT);
            }
            ProfileIcon.State state = card.id().equals(pressedProfile) && isHovered() ? ProfileIcon.State.PRESSED
                : isHovered() ? ProfileIcon.State.HOVERED : ProfileIcon.State.NORMAL;
            boolean showIcon = hasProfileIcon(card);
            if (showIcon) drawProfileIcon(g, card, x + 7, y + 8, state);
            int textX = showIcon ? x + 29 : x + 7;
            int nameWidth = Math.max(8, getWidth() - (showIcon ? 54 : 32));
//? if mc >= 26
            if (!card.id().equals(namingProfile)) g.text(font, fitText(this, getMessage(), nameWidth), textX, y + 10, INK, TEXT_SHADOW);
            g.text(font, fitText(this, profileNote(card), getWidth() - 14), x + 7, y + 29, MUTED, TEXT_SHADOW);
            if (current) g.text(font, fitText(this, label("profiles.current"), Math.max(8, getWidth() / 2 - 8)), x + 7, y + 44, ACCENT, TEXT_SHADOW);
//? else
//?~             if (!card.id().equals(namingProfile)) g.drawString(font, fitText(this, getMessage(), nameWidth), textX, y + 10, INK, TEXT_SHADOW);
//?~             g.drawString(font, fitText(this, profileNote(card), getWidth() - 14), x + 7, y + 29, MUTED, TEXT_SHADOW);
//?~             if (current) g.drawString(font, fitText(this, label("profiles.current"), Math.max(8, getWidth() / 2 - 8)), x + 7, y + 44, ACCENT, TEXT_SHADOW);
//? end
        }
    }

//? if mc >= 26
    private void drawProfileIcon(GuiGraphicsExtractor g, ProfileLibrary.Card card, int x, int y, ProfileIcon.State state) {
//? else
//?~     private void drawProfileIcon(GuiGraphics g, ProfileLibrary.Card card, int x, int y, ProfileIcon.State state) {
//? end
        int theme = state == ProfileIcon.State.PRESSED ? ACCENT : INK;
        if (card.iconId() != null && !card.iconId().isBlank()) {
            ErbiumIcons.Icon chosen = client.icons().get(card.iconId());
            if (chosen != null) {
                ErbiumIcons.draw(g, chosen, ACTIVE_THEME, x, y, 16);
                return;
            }
        }
        ProfileIcon icon = card.icon();
        switch (icon.type()) {
            case "empty" -> { }
            case "pixel" -> ErbiumIcons.drawProfileFrame(g, icon.pixels().get(state), x, y, theme);
            case "text" -> {
                var text = Component.empty();
                for (var glyph : icon.text()) {
                    Integer color = glyph.colors().get(state);
                    text.append(Component.literal(glyph.text()).withStyle(style -> style.withColor((color == null ? theme : color) & 0xffffff)));
                }
//? if mc >= 26
                g.enableScissor(x, y, x + 19, y + 18);
                g.text(font, text, x, y + 3, theme, TEXT_SHADOW);
                g.disableScissor();
//? else
//?~                 g.enableScissor(x, y, x + 19, y + 18);
//?~                 g.drawString(font, text, x, y + 3, theme, TEXT_SHADOW);
//?~                 g.disableScissor();
//? end
            }
            default -> {
                if (card.isUser()) client.icons().drawPlayerHead(g, ACTIVE_THEME, x, y, 16, theme);
                else if (card.isDefault()) client.icons().drawGlyph(g, "erbium:profile/default", x, y, symbol -> theme);
            }
        }
    }

    private void newProfile(ProfileLibrary.Card source) {
        editProfiles(() -> {
            if (source != null && source.id().equals(client.activeProfile())) client.snapshotProfile();
            namingProfile = client.profiles.create("", label("profiles.unnamed").getString(), source);
            refreshProfileCards();
            List<ProfileLibrary.Card> shown = visibleProfileCards();
            for (int i = 0; i < shown.size(); i++) {
                if (shown.get(i).id().equals(namingProfile)) {
                    int row = i / profileColumns(width - sidebar - 26);
                    scroll = row * (PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP);
                    break;
                }
            }
        });
    }

    private void finishProfileName(ProfileLibrary.Card card, String input) {
        if (!card.id().equals(namingProfile)) return;
        namingProfile = null;
        profileCardsDirty = true;
        if (input.isBlank()) return;
        try {
            client.profiles.rename(card, input, label("profiles.unnamed").getString());
        } catch (IOException | IllegalArgumentException error) {
            showError(label("save_failed", error.getMessage()));
        }
    }

    private static java.nio.file.Path profilePath(String value) {
        String path = value.strip();
        if (path.length() > 1 && path.startsWith("\"") && path.endsWith("\"")) path = path.substring(1, path.length() - 1);
        if (path.isBlank()) throw new IllegalArgumentException("A file path is required");
        return java.nio.file.Path.of(path);
    }

    private void promptProfile(Component title, String initial, int length, ProfileEdit edit) {
        profileMenu = null;
        profilePrompt = new ProfilePrompt(title, initial, length, edit);
        buildPopup();
    }

    private void submitProfilePrompt() {
        if (profilePrompt == null || profilePromptField == null) return;
        var prompt = profilePrompt;
        try {
            prompt.edit().apply(profilePromptField.getValue());
            closePopup();
            refreshProfileCards();
            rebuild();
        } catch (IOException | IllegalArgumentException error) {
            showError(label("save_failed", error.getMessage()));
        }
    }

    private void buildProfilePrompt() {
        layoutProfileDialog(260, 91);
        var field = new SearchField(popupX + 10, popupY + 34, popupW - 20, 20, profilePrompt.title());
        field.setMaxLength(profilePrompt.maxLength());
        field.setValue(profilePrompt.initial());
        addWidget(field);
        popupWidgets.add(field);
        profilePromptField = field;
        addProfilePopupAction(Component.translatable("gui.done"), popupY + 61, this::submitProfilePrompt);
        addProfilePopupClose();
        setFocused(field);
    }

    private void buildProfileMenu() {
        var card = profileMenu;
        for (var refreshed : profileCards) {
            if (refreshed.id().equals(card.id())) {
                card = refreshed;
                profileMenu = refreshed;
                break;
            }
        }
        final var activeCard = card;
        popupW = Math.max(220, Math.min(width - 12, 524));
        popupH = Math.max(168, Math.min(height - 12, 316));
        popupX = Math.max(4, (width - popupW) / 2);
        popupY = Math.max(4, (height - popupH) / 2);

        int closeX = popupX + popupW - 24;
        var close = new PopupCloseButton(closeX, popupY + 5, this::closePopup);
        setThemedTooltip(close, label("close"));
        addWidget(close);
        popupWidgets.add(close);

        // Left column: Profile preview + quick-switch shortcut + actions
        int leftX = popupX + 8;
        int leftW = unifiedLeftWidth();
        int ly = popupY + 32;

        // Live preview card
        boolean isCurrent = activeCard.id().equals(client.activeProfile());
        boolean showPreviewIcon = hasProfileIcon(activeCard);
        var previewCard = new AbstractWidget(leftX, ly, leftW, 44, Component.literal(activeCard.name())) {
//? if mc >= 26.4
            @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
                g.fill(bx, by, br, by + 1, BORDER);
                g.fill(bx, bb - 1, br, bb, BORDER);
                g.fill(bx, by + 1, bx + 1, bb - 1, BORDER);
                g.fill(br - 1, by + 1, br, bb - 1, BORDER);
                if (isCurrent) g.fill(bx + 1, by + 1, bx + 3, bb - 1, ACCENT);
                int tx = bx + 9;
                int tw = Math.max(16, getWidth() - 16);
                if (showPreviewIcon) {
                    g.fill(bx + 7, by + 8, bx + 35, by + 36, SURFACE);
                    g.fill(bx + 7, by + 8, bx + 35, by + 9, ACCENT);
                    g.fill(bx + 7, by + 35, bx + 35, by + 36, ACCENT);
                    g.fill(bx + 7, by + 9, bx + 8, by + 35, ACCENT);
                    g.fill(bx + 34, by + 9, bx + 35, by + 35, ACCENT);
                    drawProfileIcon(g, activeCard, bx + 13, by + 14, ProfileIcon.State.NORMAL);
                    tx = bx + 41;
                    tw = Math.max(16, getWidth() - 47);
                }
                g.text(font, fitText(Component.literal(activeCard.name()), tw, tx, by + 10, tw, 11, Component.literal(activeCard.name())),
                    tx, by + 10, INK, TEXT_SHADOW);
                Component sub = isCurrent ? label("profiles.current") : profileNote(activeCard);
                g.text(font, fitText(sub, tw, tx, by + 24, tw, 11, sub),
                    tx, by + 24, isCurrent ? ACCENT : MUTED, TEXT_SHADOW);
            }
//? elif mc >= 26
//?~             @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//?~                 int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
//?~                 g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
//?~                 g.fill(bx, by, br, by + 1, BORDER);
//?~                 g.fill(bx, bb - 1, br, bb, BORDER);
//?~                 g.fill(bx, by + 1, bx + 1, bb - 1, BORDER);
//?~                 g.fill(br - 1, by + 1, br, bb - 1, BORDER);
//?~                 if (isCurrent) g.fill(bx + 1, by + 1, bx + 3, bb - 1, ACCENT);
//?~                 int tx = bx + 9;
//?~                 int tw = Math.max(16, getWidth() - 16);
//?~                 if (showPreviewIcon) {
//?~                     g.fill(bx + 7, by + 8, bx + 35, by + 36, SURFACE);
//?~                     g.fill(bx + 7, by + 8, bx + 35, by + 9, ACCENT);
//?~                     g.fill(bx + 7, by + 35, bx + 35, by + 36, ACCENT);
//?~                     g.fill(bx + 7, by + 9, bx + 8, by + 35, ACCENT);
//?~                     g.fill(bx + 34, by + 9, bx + 35, by + 35, ACCENT);
//?~                     drawProfileIcon(g, activeCard, bx + 13, by + 14, ProfileIcon.State.NORMAL);
//?~                     tx = bx + 41;
//?~                     tw = Math.max(16, getWidth() - 47);
//?~                 }
//?~                 g.text(font, fitText(Component.literal(activeCard.name()), tw, tx, by + 10, tw, 11, Component.literal(activeCard.name())),
//?~                     tx, by + 10, INK, TEXT_SHADOW);
//?~                 Component sub = isCurrent ? label("profiles.current") : profileNote(activeCard);
//?~                 g.text(font, fitText(sub, tw, tx, by + 24, tw, 11, sub),
//?~                     tx, by + 24, isCurrent ? ACCENT : MUTED, TEXT_SHADOW);
//?~             }
//? else
//?~             @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//?~                 int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
//?~                 g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
//?~                 g.fill(bx, by, br, by + 1, BORDER);
//?~                 g.fill(bx, bb - 1, br, bb, BORDER);
//?~                 g.fill(bx, by + 1, bx + 1, bb - 1, BORDER);
//?~                 g.fill(br - 1, by + 1, br, bb - 1, BORDER);
//?~                 if (isCurrent) g.fill(bx + 1, by + 1, bx + 3, bb - 1, ACCENT);
//?~                 int tx = bx + 9;
//?~                 int tw = Math.max(16, getWidth() - 16);
//?~                 if (showPreviewIcon) {
//?~                     g.fill(bx + 7, by + 8, bx + 35, by + 36, SURFACE);
//?~                     g.fill(bx + 7, by + 8, bx + 35, by + 9, ACCENT);
//?~                     g.fill(bx + 7, by + 35, bx + 35, by + 36, ACCENT);
//?~                     g.fill(bx + 7, by + 9, bx + 8, by + 35, ACCENT);
//?~                     g.fill(bx + 34, by + 9, bx + 35, by + 35, ACCENT);
//?~                     drawProfileIcon(g, activeCard, bx + 13, by + 14, ProfileIcon.State.NORMAL);
//?~                     tx = bx + 41;
//?~                     tw = Math.max(16, getWidth() - 47);
//?~                 }
//?~                 g.drawString(font, fitText(Component.literal(activeCard.name()), tw, tx, by + 10, tw, 11, Component.literal(activeCard.name())),
//?~                     tx, by + 10, INK, TEXT_SHADOW);
//?~                 Component sub = isCurrent ? label("profiles.current") : profileNote(activeCard);
//?~                 g.drawString(font, fitText(sub, tw, tx, by + 24, tw, 11, sub),
//?~                     tx, by + 24, isCurrent ? ACCENT : MUTED, TEXT_SHADOW);
//?~             }
//? end
            @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
            @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~             @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
        };
        previewCard.active = false;
        addWidget(previewCard);
        popupWidgets.add(previewCard);
        ly += 52;

        // Profile quick-switch shortcut
        String shortcutRef = ClientErbium.profileShortcutRef(activeCard);
        var shortcutRow = allRows.stream().filter(r -> r.ref().equals(shortcutRef)).findFirst().orElse(null);
        if (shortcutRow != null) {
            addPopupLabel(label("profiles.shortcut"), leftX, ly, leftW);
            ly += 13;
            boolean rec = shortcutRow.ref().equals(recording) && !redirectTarget;
            String keyStr = rec ? captureLabel().getString() : displayShortcut(shortcutRow.shortcut());
            var keyBtn = new OutlineButton(Component.literal(keyStr), leftX, ly, leftW - 20, ButtonStyle.STANDARD, () -> {
                startCapture(shortcutRow, false);
            });
            if (rec) recordingButton = keyBtn;
            addWidget(keyBtn);
            popupWidgets.add(keyBtn);
            var resetKey = new ResetButton(label("reset_binding"), leftX + leftW - 16, ly, 16, () -> {
                update(() -> client.resetShortcutOnly(shortcutRow));
            });
            resetKey.active = shortcutRow.shortcut() != null;
            setThemedTooltip(resetKey, label("reset_binding"));
            addWidget(resetKey);
            popupWidgets.add(resetKey);
            ly += 28;
        }

        // Actions: [Copy] [Export]
        int halfW = (leftW - 4) / 2;
        var copyBtn = new OutlineButton(label("profiles.copy"), leftX, ly, halfW, ButtonStyle.STANDARD, () -> {
            closePopup();
            newProfile(activeCard);
        });
        var exportBtn = new OutlineButton(label("profiles.export"), leftX + halfW + 4, ly, leftW - halfW - 4, ButtonStyle.STANDARD, () -> {
            closePopup();
            update(() -> {
                if (activeCard.id().equals(client.activeProfile())) client.snapshotProfile();
                client.profiles.export(activeCard);
                openProfileFolder(false);
            }, false);
        });
        addWidget(copyBtn);
        popupWidgets.add(copyBtn);
        addWidget(exportBtn);
        popupWidgets.add(exportBtn);
        ly += 24;

        if (activeCard.isDefault()) {
            String activeId = client.activeProfile();
            String currentProfileName = profileCards.stream()
                .filter(c -> c.id().equals(activeId))
                .map(ProfileLibrary.Card::name)
                .findFirst().orElse(activeId);
            var syncBtn = new OutlineButton(label("profiles.sync_current"), leftX, ly, leftW, ButtonStyle.STANDARD, () ->
                confirmProfileAction(label("profiles.sync_current"),
                    label("profiles.confirm_sync_current", currentProfileName), client::syncDefaultToCurrent));
            syncBtn.active = !activeId.equals(ProfileLibrary.DEFAULT);
            addWidget(syncBtn);
            popupWidgets.add(syncBtn);
            ly += 24;
            var resetBuiltinBtn = new OutlineButton(label("profiles.reset_builtin"), leftX, ly, leftW, ButtonStyle.STANDARD, () ->
                confirmProfileAction(label("profiles.reset_builtin"), label("profiles.confirm_reset_builtin"),
                    () -> client.resetProfileToDefaults(activeCard)));
            addWidget(resetBuiltinBtn);
            popupWidgets.add(resetBuiltinBtn);
        } else {
            var resetDefaultBtn = new OutlineButton(label("profiles.reset_default"), leftX, ly, leftW, ButtonStyle.STANDARD, () ->
                confirmProfileAction(label("profiles.reset_default"), label("profiles.confirm_reset_default", activeCard.name()),
                    () -> client.resetProfileToDefaults(activeCard)));
            addWidget(resetDefaultBtn);
            popupWidgets.add(resetDefaultBtn);
            ly += 24;
            var resetBuiltinBtn = new OutlineButton(label("profiles.reset_builtin"), leftX, ly, leftW, ButtonStyle.STANDARD, () ->
                confirmProfileAction(label("profiles.reset_builtin"), label("profiles.confirm_reset_profile_builtin", activeCard.name()),
                    () -> client.resetProfileToBuiltInDefaults(activeCard)));
            addWidget(resetBuiltinBtn);
            popupWidgets.add(resetBuiltinBtn);
        }

        if (!activeCard.isBuiltIn()) {
            int delY = popupY + popupH - 28;
            var delBtn = new OutlineButton(label("delete"), leftX, delY, leftW, ButtonStyle.STANDARD, () -> {
                closePopup();
                showConfirmation(label("delete"), label("profiles.confirm_delete", activeCard.name()),
                    Component.translatable("gui.yes"), Component.translatable("gui.cancel"), confirmed -> {
                        if (confirmed) editProfiles(() -> {
                            if (activeCard.id().equals(client.activeProfile())) client.activateProfile(profileCards.get(0));
                            client.profiles.delete(activeCard, ClientErbium.profileShortcutRef(activeCard));
                        });
                    });
            });
            addWidget(delBtn);
            popupWidgets.add(delBtn);
        }

        // Right column: Name, Note, and Wheel-style Icon Inspector (opening secondary Erbium Icon Picker)
        int rx = leftX + leftW + 10;
        int rw = Math.max(96, popupX + popupW - 8 - rx);
        int ry = popupY + 32;

        if (activeCard.isBuiltIn()) {
            addPopupLabel(label("profiles.rename"), rx, ry, rw);
            var nameRO = new SearchField(rx, ry + 13, rw, 20, label("profiles.rename"));
            nameRO.setValue(activeCard.name());
            nameRO.setEditable(false);
            nameRO.active = false;
            addWidget(nameRO);
            popupWidgets.add(nameRO);
            ry += 40;

            addPopupLabel(label("profiles.note"), rx, ry, rw);
            var noteRO = new SearchField(rx, ry + 13, rw, 20, label("profiles.note"));
            noteRO.setValue(profileNote(activeCard).getString());
            noteRO.setEditable(false);
            noteRO.active = false;
            addWidget(noteRO);
            popupWidgets.add(noteRO);
            ry += 42;

            addProfileWheelToggle(activeCard, rx, ry, rw);
            ry += 28;

            addPopupLabel(label("profiles.builtin_hint"), rx, ry, rw);
            return;
        }

        // Editable Name field
        addPopupLabel(label("profiles.rename"), rx, ry, rw);
        var nameField = new SearchField(rx, ry + 13, rw, 20, label("profiles.rename")) {
            private void commit() {
                String typed = getValue().strip();
                if (typed.isEmpty() || typed.equals(activeCard.name())) {
                    setValue(activeCard.name());
                    return;
                }
                try {
                    client.profiles.rename(activeCard, typed, label("profiles.unnamed").getString());
                    syncAfterProfileEdit();
                    if (!closingProfileMenu) buildPopup();
                } catch (IOException | IllegalArgumentException err) {
                    showError(label("save_failed", err.getMessage()));
                    setValue(activeCard.name());
                }
            }
            @Override public void setFocused(boolean focused) {
                boolean was = isFocused();
                super.setFocused(focused);
                if (was && !focused) commit();
            }
//? if mc >= 1.21.9
            @Override public boolean keyPressed(KeyEvent event) {
                if (InputConstants.getKey(event).getName().equals("key.keyboard.enter")) {
                    ErbiumScreen.this.setFocused(null);
                    return true;
                }
                return super.keyPressed(event);
            }
//? else
//?~             @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//?~                 if (InputConstants.getKey(keyCode, scanCode).getName().equals("key.keyboard.enter")) {
//?~                     ErbiumScreen.this.setFocused(null);
//?~                     return true;
//?~                 }
//?~                 return super.keyPressed(keyCode, scanCode, modifiers);
//?~             }
//? end
        };
        nameField.setMaxLength(64);
        nameField.setValue(activeCard.name());
        addWidget(nameField);
        popupWidgets.add(nameField);
        ry += 40;

        // Editable Note field
        addPopupLabel(label("profiles.note"), rx, ry, rw);
        var noteField = new SearchField(rx, ry + 13, rw, 20, label("profiles.note")) {
            private void commit() {
                String typed = getValue();
                if (typed.equals(activeCard.note())) return;
                try {
                    client.profiles.note(activeCard, typed);
                    syncAfterProfileEdit();
                    if (!closingProfileMenu) buildPopup();
                } catch (IOException | IllegalArgumentException err) {
                    showError(label("save_failed", err.getMessage()));
                    setValue(activeCard.note());
                }
            }
            @Override public void setFocused(boolean focused) {
                boolean was = isFocused();
                super.setFocused(focused);
                if (was && !focused) commit();
            }
//? if mc >= 1.21.9
            @Override public boolean keyPressed(KeyEvent event) {
                if (InputConstants.getKey(event).getName().equals("key.keyboard.enter")) {
                    ErbiumScreen.this.setFocused(null);
                    return true;
                }
                return super.keyPressed(event);
            }
//? else
//?~             @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//?~                 if (InputConstants.getKey(keyCode, scanCode).getName().equals("key.keyboard.enter")) {
//?~                     ErbiumScreen.this.setFocused(null);
//?~                     return true;
//?~                 }
//?~                 return super.keyPressed(keyCode, scanCode, modifiers);
//?~             }
//? end
        };
        noteField.setMaxLength(256);
        noteField.setValue(activeCard.note());
        addWidget(noteField);
        popupWidgets.add(noteField);
        ry += 42;

        // Wheel-style Icon Inspector opening secondary Erbium Icon Picker
        addPopupLabel(label("profiles.icon"), rx, ry, rw);
        ry += 14;
        String iconId = activeCard.iconId();
        ErbiumIcons.Icon curIcon = iconId == null || iconId.isBlank() ? null : client.icons().get(iconId);
        int iconBoxSize = 28;
        var iconBox = new ThemedButton(rx, ry, iconBoxSize, iconBoxSize, Component.empty(), ignored -> {
            setFocused(null);
            profileIconCard = profileMenu != null ? profileMenu : activeCard;
            wheelIconPage = 0;
            wheelIconNsOffset = 0;
            wheelIconSearch = "";
            wheelIconSearchFocused = false;
            unifiedIconPickerNs = curIcon != null ? curIcon.namespace() : null;
            buildPopup();
        }, s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                boolean hover = isHovered() || isFocused();
                g.fill(bx, by, br, bb, hover ? ACTIVE_FILL : SIDEBAR_SURFACE);
                int bc = hover || curIcon != null ? ACCENT : BORDER;
                g.fill(bx, by, br, by + 1, bc);
                g.fill(bx, bb - 1, br, bb, bc);
                g.fill(bx, by + 1, bx + 1, bb - 1, bc);
                g.fill(br - 1, by + 1, br, bb - 1, bc);
                if (curIcon != null) {
                    ErbiumIcons.draw(g, curIcon, ACTIVE_THEME, bx + 5, by + 5, 18);
                }
            }
        };
        List<Component> iconTip = new ArrayList<>();
        if (curIcon != null) {
            if (!curIcon.displayName().equals(curIcon.id())) iconTip.add(Component.literal(curIcon.displayName()));
            iconTip.add(Component.literal(curIcon.id()));
        } else {
            iconTip.add(label("wheel.icon.none"));
        }
        setThemedTooltip(iconBox, iconTip);
        addWidget(iconBox);
        popupWidgets.add(iconBox);

        int clearReserve = curIcon != null ? 22 : 0;
        int metaX = rx + iconBoxSize + 8;
        int metaW = Math.max(24, rw - iconBoxSize - 8 - clearReserve);
        Component iconTitle = curIcon != null ? Component.literal(curIcon.displayName()) : label("wheel.icon.none");
        Component iconSub = curIcon != null ? Component.literal(curIcon.id()) : Component.empty();
        var iconMeta = new AbstractWidget(metaX, ry, metaW, iconBoxSize, iconTitle) {
//? if mc >= 26.4
            @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                int titleY = iconSub.getString().isEmpty() ? getY() + 10 : getY() + 3;
                g.text(font, fitText(iconTitle, getWidth(), getX(), titleY, getWidth(), 11, iconTitle), getX(), titleY, curIcon != null ? INK : MUTED, TEXT_SHADOW);
                if (!iconSub.getString().isEmpty()) {
                    g.text(font, fitText(iconSub, getWidth(), getX(), getY() + 16, getWidth(), 11, iconSub), getX(), getY() + 16, MUTED, TEXT_SHADOW);
                }
            }
//? elif mc >= 26
//?~             @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//?~                 int titleY = iconSub.getString().isEmpty() ? getY() + 10 : getY() + 3;
//?~                 g.text(font, fitText(iconTitle, getWidth(), getX(), titleY, getWidth(), 11, iconTitle), getX(), titleY, curIcon != null ? INK : MUTED, TEXT_SHADOW);
//?~                 if (!iconSub.getString().isEmpty()) {
//?~                     g.text(font, fitText(iconSub, getWidth(), getX(), getY() + 16, getWidth(), 11, iconSub), getX(), getY() + 16, MUTED, TEXT_SHADOW);
//?~                 }
//?~             }
//? else
//?~             @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//?~                 int titleY = iconSub.getString().isEmpty() ? getY() + 10 : getY() + 3;
//?~                 g.drawString(font, fitText(iconTitle, getWidth(), getX(), titleY, getWidth(), 11, iconTitle), getX(), titleY, curIcon != null ? INK : MUTED, TEXT_SHADOW);
//?~                 if (!iconSub.getString().isEmpty()) {
//?~                     g.drawString(font, fitText(iconSub, getWidth(), getX(), getY() + 16, getWidth(), 11, iconSub), getX(), getY() + 16, MUTED, TEXT_SHADOW);
//?~                 }
//?~             }
//? end
            @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
            @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~             @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
        };
        iconMeta.active = false;
        addWidget(iconMeta);
        popupWidgets.add(iconMeta);

        if (curIcon != null) {
            var clearBtn = new PopupCloseButton(rx + rw - 18, ry + 5, 18, false, () -> {
                try {
                    client.profiles.setIconId(activeCard, "");
                    syncAfterProfileEdit();
                    buildPopup();
                } catch (IOException | IllegalArgumentException err) {
                    showError(label("save_failed", err.getMessage()));
                }
            });
            setThemedTooltip(clearBtn, label("unified.icon_clear"));
            addWidget(clearBtn);
            popupWidgets.add(clearBtn);
        }
        ry += 38;
        addProfileWheelToggle(activeCard, rx, ry, rw);
    }

    private void addProfileWheelToggle(ProfileLibrary.Card activeCard, int rx, int ry, int rw) {
        int toggleW = 54;
        addPopupLabel(label("profiles.in_wheel"), rx, ry + 6, Math.max(24, rw - toggleW - 6));
        var toggleBtn = new OutlineButton(label(activeCard.inWheel() ? "ipn.on" : "ipn.off"),
            rx + rw - toggleW, ry, toggleW, activeCard.inWheel() ? ButtonStyle.ADD : ButtonStyle.STANDARD, () -> {
                try {
                    client.profiles.setInWheel(activeCard, !activeCard.inWheel());
                    if (activeCard.inWheel() && activeCard.id().equals(client.profileWheelShortTarget())) {
                        client.setProfileWheelShortTarget("");
                    }
                    syncAfterProfileEdit();
                    buildPopup();
                } catch (IOException | IllegalArgumentException err) {
                    showError(label("save_failed", err.getMessage()));
                }
            });
        setThemedTooltip(toggleBtn, label("profiles.in_wheel_hint"));
        addWidget(toggleBtn);
        popupWidgets.add(toggleBtn);
    }

    private void confirmProfileAction(Component title, Component message, Edit action) {
        closePopup();
        showConfirmation(title, message, Component.translatable("gui.yes"), Component.translatable("gui.cancel"), confirmed -> {
            if (confirmed) editProfiles(() -> {
                action.apply();
                sortMode = client.conflictOptions().sortMode();
            });
        });
    }

    private void layoutProfileDialog(int preferredWidth, int dialogHeight) {
        popupW = Math.min(Math.max(1, width - 16), preferredWidth);
        popupH = dialogHeight;
        popupX = (width - popupW) / 2;
        popupY = Math.max(0, (height - popupH) / 2);
    }

    private void addProfilePopupAction(Component name, int y, Runnable action) {
        var button = new OutlineButton(name, popupX + 10, y, popupW - 20, ButtonStyle.STANDARD, action);
        addWidget(button);
        popupWidgets.add(button);
    }

    private void addProfilePopupClose() {
        var close = new PopupCloseButton(popupX + popupW - 24, popupY + 5, this::closePopup);
        setThemedTooltip(close, label("close"));
        addWidget(close);
        popupWidgets.add(close);
    }

    private void buildPane() {
        if (settingsTabWidgets.contains(getFocused())) setFocused(null);
        settingsTabWidgets.forEach(w -> { tooltips.remove(w); removeWidget(w); });
        settingsTabWidgets.clear();
        if (paneWidgets.contains(getFocused())) setFocused(null);
        paneWidgets.forEach(w -> { tooltips.remove(w); conflictTargets.remove(w); removeWidget(w); });
        paneWidgets.clear();
        conflictJumpWidget = null;
        conflictJumpIndex = 0;
        recordingButton = null;
        activeSection = null;
        profileFooterButtons.forEach(button -> button.show(onProfilesPage()));
        if (profileSearch != null) {
            boolean show = onProfilesPage();
            profileSearch.show(show);
            if (!show && getFocused() == profileSearch) setFocused(null);
        }
        if (themeLocateButton != null) themeLocateButton.show(onThemesPage());
        if (themeSearch != null) {
            boolean show = onThemesPage();
            themeSearch.show(show);
            if (!show && getFocused() == themeSearch) setFocused(null);
        }
        int left = sidebar + 12;
        int right = width - 14;
        if (serverReview && hasReviewableKeys(page)) buildServerControls(left, right);
        if (page == Page.DEBUG) {
            int top = contentTop() - (int) scroll;
            var options = client.conflictOptions();
            if (visible(top + 26)) checkbox(Component.literal("Display All Keymapping"),
                left, top + 26, right - left, options.displayAll(),
                () -> update(() -> client.saveConflictOptions(options.withDisplayAll(!options.displayAll()))));
            if (visible(top + 52)) control(Component.literal("Dump key context"), left, top + 52, right - left, ButtonStyle.LINK,
                () -> update(() -> KeyContextDump.openFolder(KeyContextDump.write(minecraft, client))));
            if (visible(top + 78)) {
                var override = VisualKeyboardLayout.platformOverride();
                String modeLabel = override == null
                    ? "Auto (" + VisualKeyboardLayout.platformName(VisualKeyboardLayout.PLATFORM) + ")"
                    : VisualKeyboardLayout.platformName(override);
                control(Component.literal("Visual Keyboard Platform: " + modeLabel), left, top + 78, right - left,
                    ButtonStyle.STANDARD, () -> {
                        var current = VisualKeyboardLayout.platformOverride();
                        var next = current == null ? VisualKeyboardLayout.Platform.WINDOWS
                            : current == VisualKeyboardLayout.Platform.WINDOWS ? VisualKeyboardLayout.Platform.MACOS
                            : current == VisualKeyboardLayout.Platform.MACOS ? VisualKeyboardLayout.Platform.LINUX
                            : null;
                        VisualKeyboardLayout.setPlatformOverride(next);
                        rebuild(false);
                    });
            }
            if (visible(top + 104)) {
                var rarities = ErbiumAchievement.Rarity.values();
                int gap = 4;
                int totalW = right - left;
                int btnW = (totalW - gap * (rarities.length - 1)) / rarities.length;
                for (int i = 0; i < rarities.length; i++) {
                    var rarity = rarities[i];
                    int bx = left + i * (btnW + gap);
                    int bw = i == rarities.length - 1 ? right - bx : btnW;
                    Component text = Component.literal(rarity.isCollector() ? "◆ " : rarity.stars() + "★ ")
                        .append(label(rarity.labelKey()));
                    control(text, bx, top + 104, bw, ButtonStyle.STANDARD,
                        () -> ErbiumToast.playSound(minecraft, rarity.sound()));
                }
            }
            return;
        }
        if (page == Page.SETTINGS) {
            int w = right - left;
            int tabX = left;
            for (var tab : SettingsTab.values()) {
                if (tab == SettingsTab.BINDINGS) continue;
                var tabBtn = new SettingsTabButton(tab, tabX, contentTop() + 4);
                setThemedTooltip(tabBtn, tabBtn.getMessage());
                addWidget(tabBtn);
                settingsTabWidgets.add(tabBtn);
                tabX += SETTINGS_TAB_WIDTH + 4;
            }
            int top = paneTop() + 6 - (int) scroll;
            var options = client.conflictOptions();
            switch (settingsTab) {
                case GENERAL -> {
                    var triggers = options.triggers();
                    addTimingSlider(left, top, w, "chord_interval", triggers.chordMs(), value ->
                        saveTriggerOptions(current -> new ClientConfig.TriggerOptions(value, current.doubleMs(), current.preferLonger(), current.strictOrder(), current.showHints()), false));
                    addTimingSlider(left, top + 26, w, "double_click_interval", triggers.doubleMs(), value ->
                        saveTriggerOptions(current -> new ClientConfig.TriggerOptions(current.chordMs(), value, current.preferLonger(), current.strictOrder(), current.showHints()), false));
                    addTimingSlider(left, top + 52, w, "hold_threshold", options.holdMs(), value ->
                        client.saveHoldThreshold(value, failure -> showError(label("save_failed", failure.getMessage()))));
                    if (visible(top + 78)) {
                        var preferLonger = checkbox(label("prefer_longer_chords"), left, top + 78, w, triggers.preferLonger(),
                            () -> saveTriggerOptions(current -> new ClientConfig.TriggerOptions(
                                current.chordMs(), current.doubleMs(), !current.preferLonger(), current.strictOrder(), current.showHints()), true));
                        setThemedTooltip(preferLonger, label("prefer_longer_chords_hint"));
                    }
                    if (visible(top + 104)) {
                        var strictOrder = checkbox(label("strict_chord_order"), left, top + 104, w, triggers.strictOrder(),
                            () -> saveTriggerOptions(current -> new ClientConfig.TriggerOptions(
                                current.chordMs(), current.doubleMs(), current.preferLonger(), !current.strictOrder(), current.showHints()), true));
                        setThemedTooltip(strictOrder, label("strict_chord_order_hint"));
                    }
                    if (visible(top + 130)) {
                        var resetKeys = addReset(label("reset_keybindings"), left, top + 130, w,
                            () -> confirmReset(label("reset_keybindings"), () -> update(client::resetKeybindingsOnly)));
                        setThemedTooltip(resetKeys, label("reset_keybindings_hint"));
                    }
                    if (visible(top + 156)) {
                        addReset(label("profile_reset_third_party"), left, top + 156, w,
                            () -> confirmReset(label("profile_reset_third_party"), () -> update(client::resetThirdParty)));
                    }
                    if (visible(top + 182)) {
                        var resetDefaults = addReset(label("reset_defaults"), left, top + 182, w,
                            () -> confirmReset(label("reset_defaults"), () -> update(() -> {
                                client.resetSettingsOnly();
                                sortMode = client.conflictOptions().sortMode();
                                updateSortButton();
                            })));
                        setThemedTooltip(resetDefaults, label("reset_defaults_hint"));
                    }
                    if (visible(top + 208)) {
                        var refreshBtn = control(label("server_refresh"), left, top + 208, w, ButtonStyle.LINK,
                            this::refreshServerTranslations);
                        if (serverReview || !client.remote().available()) refreshBtn.active = false;
                    }
                }
                case CONFLICTS -> {
                    if (visible(top)) slider(label("conflicts_category_label"), left, top, w, options.category(),
                        level -> update(() -> {
                            client.saveConflictOptions(client.conflictOptions().withCategory(level));
                            calculateConflicts();
                            buildNav();
                        }, false));
                    if (visible(top + 26)) slider(label("conflicts_binding_label"), left, top + 26, w, options.binding(),
                        level -> update(() -> {
                            client.saveConflictOptions(client.conflictOptions().withBinding(level));
                            if (visualKeyboardOpen) buildVisualKeyboardDrawer();
                        }, false));
                    if (visible(top + 52)) checkbox(label("unknown_scope_warning"), left, top + 52, w,
                        options.unknownWarning(), () -> update(() -> client.saveConflictOptions(
                            client.conflictOptions().withUnknownWarning(!options.unknownWarning()))));
                    if (visible(top + 78)) checkbox(label("external_library_conflicts"), left, top + 78, w,
                        options.externalConflicts(), () -> update(() -> client.saveConflictOptions(
                            client.conflictOptions().withExternalConflicts(!options.externalConflicts()))));
                    if (visible(top + 104)) {
                        var catBox = checkbox(label("conflict_show_category"), left, top + 104, w,
                            options.conflictShowCategory(), () -> update(() -> client.saveConflictOptions(
                                client.conflictOptions().withConflictShowCategory(!options.conflictShowCategory()))));
                        setThemedTooltip(catBox, label("conflict_show_category_hint"));
                    }
                    if (visible(top + 130)) {
                        int sepW = Math.min(120, Math.max(60, w / 3));
                        var headerSepField = new SearchField(right - sepW, top + 130, sepW, 20, label("conflict_header_separator"));
                        headerSepField.setMaxLength(32);
                        headerSepField.setValue(escapeSeparator(options.conflictHeaderSeparator()));
                        headerSepField.setResponder(text -> {
                            String unescaped = unescapeSeparator(text);
                            if (!unescaped.equals(client.conflictOptions().conflictHeaderSeparator())) {
                                update(() -> client.saveConflictOptions(
                                    client.conflictOptions().withConflictHeaderSeparator(unescaped)), false);
                            }
                        });
                        setThemedTooltip(headerSepField, label("conflict_header_separator_hint"));
                        addWidget(headerSepField);
                        paneWidgets.add(headerSepField);
                    }
                    if (visible(top + 156)) {
                        int sepW = Math.min(120, Math.max(60, w / 3));
                        var sepField = new SearchField(right - sepW, top + 156, sepW, 20, label("conflict_separator"));
                        sepField.setMaxLength(32);
                        sepField.setValue(escapeSeparator(options.conflictSeparator()));
                        sepField.setResponder(text -> {
                            String unescaped = unescapeSeparator(text);
                            if (!unescaped.equals(client.conflictOptions().conflictSeparator())) {
                                update(() -> client.saveConflictOptions(
                                    client.conflictOptions().withConflictSeparator(unescaped)), false);
                            }
                        });
                        setThemedTooltip(sepField, label("conflict_separator_hint"));
                        addWidget(sepField);
                        paneWidgets.add(sepField);
                    }
                }
                case PROFILES -> buildProfileCards(left, top, w);
                case BINDINGS -> {
                    var rows = erbiumBindings();
                    for (int i = 0; i < rows.size(); i++) {
                        int y = top + i * ROW;
                        if (!visible(y)) continue;
                        buildRow(rows.get(i), y);
                    }
                }
                case PERSONALIZATION -> {
                    if (visible(top)) addSidebarIconSlider(left, top, w);
                    top += 26;
                    if (visible(top)) {
                        checkbox(label("show_tooltips"), left, top, w, options.showTooltips(),
                            () -> update(() -> client.saveConflictOptions(
                                client.conflictOptions().withShowTooltips(!options.showTooltips()))));
                    }
                    if (visible(top + 26)) {
                        var overrideBox = checkbox(label("override_vanilla_display"), left, top + 26, w,
                            options.overrideVanillaDisplay(), () -> update(() -> client.saveConflictOptions(
                                client.conflictOptions().withOverrideVanillaDisplay(!options.overrideVanillaDisplay()))));
                        setThemedTooltip(overrideBox, label("override_vanilla_display_hint"));
                    }
                    if (visible(top + 52)) {
                        checkbox(label("profile_skip_third_party"), left, top + 52, w, !client.saveThirdParty(),
                            () -> update(() -> client.setSaveThirdParty(!client.saveThirdParty())));
                    }
                    if (visible(top + 78)) {
                        checkbox(label("show_trigger_hints"), left, top + 78, w, options.triggers().showHints(),
                            () -> saveTriggerOptions(current -> new ClientConfig.TriggerOptions(
                                current.chordMs(), current.doubleMs(), current.preferLonger(), current.strictOrder(), !current.showHints()), true));
                    }
                    if (visible(top + 104)) {
                        checkbox(label("remember_category_collapse"), left, top + 104, w,
                            client.rememberCategoryCollapse(),
                            () -> update(() -> client.setRememberCategoryCollapse(!client.rememberCategoryCollapse())));
                    }
                    if (visible(top + 130)) {
                        var bindingBox = checkbox(label("tooltip_show_bindings"), left, top + 130, w,
                            client.tooltipShowBindings(),
                            () -> update(() -> client.setTooltipShowBindings(!client.tooltipShowBindings())));
                        setThemedTooltip(bindingBox, label("tooltip_show_bindings_hint"));
                    }
                    if (visible(top + 156)) {
                        checkbox(label("thick_scrollbars"), left, top + 156, w, client.thickScrollbars(),
                            () -> update(() -> client.setThickScrollbars(!client.thickScrollbars())));
                    }
                    if (visible(top + 182)) {
                        checkbox(label("auto_hide_scrollbars"), left, top + 182, w, client.autoHideScrollbars(),
                            () -> update(() -> client.setAutoHideScrollbars(!client.autoHideScrollbars())));
                    }
                }
                case THEMES -> buildThemesTab(left, top, w);
                case ACHIEVEMENTS -> buildAchievementsTab(left, top, w);
            }
            return;
        }
        if (page == Page.ABOUT) {
            int top = paneTop() + 6 - (int) scroll;
            int w = right - left;
        if (visible(top, 40)) {
            int wikiWidth = 44;
            var header = new AboutHeaderButton(left, top, w - wikiWidth, false);
            var wiki = new AboutHeaderButton(right - wikiWidth, top, wikiWidth, true);
            addWidget(header);
            addWidget(wiki);
            paneWidgets.add(header);
            paneWidgets.add(wiki);
        }
        int creditsY = top + 92;
        if (visible(creditsY)) {
            var creditsBtn = new CollapsibleButton(label("about.credits"), left, creditsY, w, creditsCollapsed, () -> {
                creditsCollapsed = !creditsCollapsed;
                rebuild(false);
            });
            addWidget(creditsBtn);
            paneWidgets.add(creditsBtn);
        }
        if (!creditsCollapsed) {
            int sodiumY = top + 114;
            if (visible(sodiumY)) {
                int sodiumW = Math.min(w, font.width("Sodium") + 32);
                var sodiumBtn = control(Component.literal("Sodium"), left, sodiumY, sodiumW,
                    ButtonStyle.LINK, () -> openUrl(SODIUM_GITHUB_URL));
                setThemedTooltip(sodiumBtn, Component.literal(SODIUM_GITHUB_URL));
            }
        }
        int linksTop = top + (creditsCollapsed ? 120 : 144);
        int btnW = Math.max(40, (w - 8) / 3);
        int row1Y = linksTop + 14;
        if (visible(row1Y)) {
            var gh = control(label("about.link_github"), left, row1Y, btnW, ButtonStyle.LINK,
                () -> openUrl(GITHUB_URL));
            setThemedTooltip(gh, Component.literal(GITHUB_URL));
            var issue = control(label("about.link_issue"), left + btnW + 4, row1Y, btnW, ButtonStyle.LINK,
                () -> openUrl(GITHUB_URL + "/issues"));
            setThemedTooltip(issue, Component.literal(GITHUB_URL + "/issues"));
            var rel = control(label("about.link_release"), left + (btnW + 4) * 2, row1Y,
                right - (left + (btnW + 4) * 2), ButtonStyle.LINK, () -> openUrl(GITHUB_URL + "/releases"));
            setThemedTooltip(rel, Component.literal(GITHUB_URL + "/releases"));
        }
        int row2Y = linksTop + 38;
        if (visible(row2Y)) {
            var mr = control(label("about.link_modrinth"), left, row2Y, btnW, ButtonStyle.LINK,
                () -> openUrl(MODRINTH_URL));
            setThemedTooltip(mr, Component.literal(MODRINTH_URL));
            var cf = control(label("about.link_curseforge"), left + btnW + 4, row2Y, btnW, ButtonStyle.LINK,
                () -> openUrl(CURSEFORGE_URL));
            setThemedTooltip(cf, Component.literal(CURSEFORGE_URL));
            var mcmod = control(label("about.link_mcmod"), left + (btnW + 4) * 2, row2Y,
                right - (left + (btnW + 4) * 2), ButtonStyle.LINK, () -> openUrl(MCMOD_URL));
            setThemedTooltip(mcmod, Component.literal(MCMOD_URL));
        }
            return;
        }
        for (Section section : sections) {
            if (section.top() <= scroll || activeSection == null) activeSection = section.id();
            int headerY = contentTop() + section.top() - (int) scroll;
            if ((page == Page.BINDINGS || page == Page.SERVER) && visible(headerY)) {
                var header = new SectionHeaderButton(section, left, headerY, right - left);
                addWidget(header);
                paneWidgets.add(header);
            }
            if (section.collapsed()) continue;
            int y = headerY + 23;
            for (int i = 0; i < section.rows().size(); i++) {
                var row = section.rows().get(i);
                if (isEmiPrimary(row)) {
                    List<ClientErbium.Row> emiAlts = emiAlternatives.getOrDefault(row.ref(), List.of());
                    if (visible(y)) {
                        if (emiAlts.isEmpty()) {
                            if (row.shortcut() != null) addEmiQuickAddButton(row, left, y);
                        } else addSubBindingFoldButton(row, left, y, emiAlts.size());
                        buildRow(row, y);
                    }
                    y += ROW;
                    if (!emiAlts.isEmpty() && expandedSubBindings.contains(row.ref())) {
                        for (var altRow : emiAlts) {
                            if (visible(y)) buildEmiAltRow(row, altRow, y, left, right);
                            y += ROW;
                        }
                        if (row.shortcut() != null) {
                            if (visible(y)) buildEmiAltAddRow(row, y, left, right);
                            y += ROW;
                        }
                    }
                    continue;
                }
                if (isIpnPrimary(row)) {
                    List<Shortcut> ipnAlts = ipnAlternatives.getOrDefault(row.ref(), List.of());
                    boolean capturingNew = isIpnCapturingNew(row.ref(), ipnAlts.size());
                    if (visible(y)) {
                        if (ipnAlts.isEmpty() && !capturingNew) addIpnQuickAddButton(row, left, y);
                        else addSubBindingFoldButton(row, left, y, ipnAlts.size());
                        buildRow(row, y);
                    }
                    y += ROW;
                    if ((!ipnAlts.isEmpty() || capturingNew) && expandedSubBindings.contains(row.ref())) {
                        for (int ai = 0; ai < ipnAlts.size(); ai++) {
                            if (visible(y)) buildIpnAltRow(row, ai, ipnAlts.get(ai), y, left, right);
                            y += ROW;
                        }
                        if (visible(y)) buildIpnAltAddRow(row, ipnAlts.size(), y, left, right);
                        y += ROW;
                    }
                    continue;
                }
                List<ClientConfig.SubBinding> subs = client.subBindings(row.ref());
                if (visible(y)) {
                    if (!subs.isEmpty()) addSubBindingFoldButton(row, left, y, subs.size());
                    else if (supportsNativeSubBindings(row)) addNativeSubQuickAddButton(row, left, y);
                    if (remoteRow(row)) buildServerRow(row, y, left + 12, right);
                    else buildRow(row, y);
                }
                y += ROW;
                if (!subs.isEmpty() && expandedSubBindings.contains(row.ref())) {
                    for (int si = 0; si < subs.size(); si++) {
                        if (visible(y)) buildSubBindingRow(row, si, subs.get(si), y, left, right);
                        y += ROW;
                    }
                    if (supportsNativeSubBindings(row)) {
                        if (visible(y)) buildSubBindingAddRow(row, y, left, right);
                        y += ROW;
                    }
                }
            }
        }
        if (page == Page.CUSTOM) {
            int y = contentTop() + 23 + sectionRowsHeight(sections.get(0).rows()) - (int) scroll;
            if (visible(y)) {
                int half = (right - left - 4) / 2;
                control(label("add_message"), left, y, half, ButtonStyle.ADD, () -> addCustom(BindingKind.MESSAGE));
                control(label("add_redirect"), left + half + 4, y, right - left - half - 4, ButtonStyle.ADD,
                    () -> addCustom(BindingKind.REDIRECT));
            }
        }
    }

    private static boolean remoteRow(ClientErbium.Row row) { return row.ref().startsWith("remote:"); }

    private static String remoteKey(ClientErbium.Row row) { return row.ref().substring("remote:".length()); }

    private static boolean ownerBinding(ClientErbium.Row row) { return row.ref().startsWith("remote:erbium-server:"); }

    private static String categoryId(ClientErbium.Row row) {
        return (remoteRow(row) ? remoteCategoryPrefix(row) : "local:") + row.category();
    }

    private static String remoteCategoryPrefix(ClientErbium.Row row) {
        if (ownerBinding(row)) return "owner:";
        String key = remoteKey(row);
        return "remote:" + key.substring(0, key.indexOf(':')) + ":";
    }

    private boolean hasOwnerBindings() {
        return client.remote().definitions().stream().anyMatch(binding -> binding.owner().equals("erbium-server"));
    }

    private boolean hasReviewableKeys(Page current) {
        if (current != Page.BINDINGS && current != Page.SERVER) return false;
        boolean ownerPage = current == Page.SERVER;
        return client.remote().definitions().stream()
            .anyMatch(binding -> binding.owner().equals("erbium-server") == ownerPage);
    }

    private void toggleRemoteGroup(Section section) {
        var remote = client.remote();
        boolean enabled = section.remoteKeys().stream().anyMatch(remote::selected);
        update(() -> remote.select(section.remoteKeys(), !enabled));
    }

//? if mc >= 26
    private void drawDisconnected(GuiGraphicsExtractor g, int x, int y) {
//? else
//?~     private void drawDisconnected(GuiGraphics g, int x, int y) {
//? end
        client.icons().drawGlyph(g, "erbium:disconnected", x, y, symbol -> MUTED);
    }

//? if mc >= 26
    private void drawBuiltinIcon(GuiGraphicsExtractor g, String id, int x, int y) {
//? else
//?~     private void drawBuiltinIcon(GuiGraphics g, String id, int x, int y) {
//? end
        ErbiumIcons.draw(g, client.icons().loaded(id), ACTIVE_THEME, x, y, 16);
    }
//? if mc >= 26
    private void drawShareIcon(GuiGraphicsExtractor g, int x, int y, int color) {
//? else
//?~     private void drawShareIcon(GuiGraphics g, int x, int y, int color) {
//? end
        client.icons().drawGlyph(g, "erbium:share", x, y, symbol -> color);
    }

    private boolean isBalmBinding(ClientErbium.Row row) {
        // Crafting Tweaks registers through Kuma, which is bundled with Balm.
        return client.isKumaBinding(row) && BALM_INSTALLED;
    }

    private SourceBadge sourceBadgeFor(ClientErbium.Row row) {
        if (row.ref().startsWith("external:")) return SourceBadge.ERBIUM;
        if (row.vanilla() != null) {
            String category = KeyContexts.categoryId(row.vanilla());
            if (row.ref().startsWith("minecraft:key.amecs.") || category.startsWith("amecs:")) return SourceBadge.AMECS;
            if (row.ref().startsWith("minecraft:key.jei.") || category.startsWith("jei:")
                    || category.equals("key.categories.jei") || row.vanilla().getClass().getName().startsWith("mezz.jei.")) {
                return SourceBadge.JEI;
            }
        }
        if (isBalmBinding(row)) return SourceBadge.BALM;
        if (isMinecraftBinding(row)) return SourceBadge.MINECRAFT;
        if (row.vanilla() != null || row.kuma() != null) return LOADER_BADGE;
        return null;
    }

//? if mc >= 26
    private void drawExternalIcon(GuiGraphicsExtractor g, String provider, int x, int y) {
//? else
//?~     private void drawExternalIcon(GuiGraphics g, String provider, int x, int y) {
//? end
        if ("Erbium".equals(provider)) {
            ErbiumIcons.draw(g, client.icons().embedLogo(), ACTIVE_THEME, x, y, 16);
            return;
        }
        // Pick the registration library, never the mod named by the category.
        String modId = switch (provider) {
            case "REI" -> "roughlyenoughitems";
            case "MaLiLib" -> "malilib";
            case "MaFgLib" -> "mafglib";
            case "libIPN" -> "libipn";
            case "OneConfig" -> "oneconfig";
            default -> EmiKeys.providerName().equals(provider) ? "emi" : null;
        };
        if (modId == null) {
            drawShareIcon(g, x, y, MUTED);
            return;
        }
        var logo = client.icons().modLogo(modId);
        if (logo == null && "libipn".equals(modId)) {
            logo = client.icons().modLogo("inventoryprofilesnext");
        }
        if (logo != null) {
            ErbiumIcons.draw(g, logo, ACTIVE_THEME, x, y, 16);
            return;
        }
        drawBuiltinIcon(g, "erbium:mod_fallback", x, y);
    }

//? if mc >= 26
    private void drawCategoryBadge(GuiGraphicsExtractor g, Section section, int x, int y) {
//? else
//?~     private void drawCategoryBadge(GuiGraphics g, Section section, int x, int y) {
//? end
        drawSourceBadgeIcon(g, x, y, section.nativeBadge());
        if (section.nativeId() == null || section.disconnected()) return;
        ErbiumIcons.draw(g, client.icons().embedLogo(), ACTIVE_THEME, x + 10, y, 6);
    }

//? if mc >= 26
    private void drawSourceBadgeIcon(GuiGraphicsExtractor g, int x, int y, SourceBadge badge) {
//? else
//?~     private void drawSourceBadgeIcon(GuiGraphics g, int x, int y, SourceBadge badge) {
//? end
        switch (badge) {
            case MINECRAFT -> drawBuiltinIcon(g, "erbium:minecraft", x, y);
            case NEOFORGE -> drawBuiltinIcon(g, "erbium:neoforge", x, y);
            case FORGE -> drawBuiltinIcon(g, "erbium:forge", x, y);
            case FABRIC -> drawBuiltinIcon(g, "erbium:fabric", x, y);
            case QUILT -> drawBuiltinIcon(g, "erbium:quilt", x, y);
            case ERBIUM -> client.icons().drawEmbedOverlay(g, ACTIVE_THEME, x, y, "erbium:erbium_api");
            case AMECS, BALM, JEI -> {
                String id = badge.name().toLowerCase(Locale.ROOT);
                var logo = client.icons().modLogo(id);
                if (logo != null) ErbiumIcons.draw(g, logo, ACTIVE_THEME, x, y, 16);
                else drawBuiltinIcon(g, "erbium:mod_fallback", x, y);
            }
        }
    }

//? if mc >= 26
    private void drawRemoteIcon(GuiGraphicsExtractor g, int x, int y, Section section, boolean hovered) {
//? else
//?~     private void drawRemoteIcon(GuiGraphics g, int x, int y, Section section, boolean hovered) {
//? end
        boolean enabled = section.remoteKeys().stream().anyMatch(client.remote()::selected);
        String id = enabled ? "erbium:sapi_on" : hovered ? "erbium:sapi_off_hover" : "erbium:sapi_off";
        client.icons().drawEmbedOverlay(g, ACTIVE_THEME, x, y, id);
    }

    private Button toolbarIcon(String message, int x, boolean check, Runnable click) {
        return new OutlineButton(label(message), x, 15, 22, ButtonStyle.STANDARD, click) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
                drawSettingsFrame(g, this);
                int left = getX() + 6;
                int top = getY() + 5;
                int color = (isHovered() || isFocused()) ? ACCENT : INK;
                client.icons().drawGlyph(g, check ? "erbium:confirm" : "erbium:enter", left, top, symbol -> color);
            }
        };
    }

    private void refreshServerTranslations() {
        var remote = client.remote();
        long remaining = remote.refreshSeconds();
        if (remaining > 0) showError(label("server_refresh_wait", remaining));
        else update(remote::refresh);
    }

    private void buildServerControls(int left, int right) {
        int y = contentTop() + 3 - (int) scroll;
        if (!visible(y)) return;
        var remote = client.remote();
        boolean ownerPage = page == Page.SERVER;
        var keys = remote.definitions().stream()
            .filter(binding -> binding.owner().equals("erbium-server") == ownerPage)
            .map(io.github.zct_studio.erbium.core.RemoteBindings.Definition::key)
            .toList();
        if (keys.isEmpty()) return;
        boolean all = keys.stream().allMatch(remote::selected);
        control(label(all ? "server_select_none" : "server_select_all"), left, y, right - left,
            () -> update(() -> remote.select(keys, !all)));
    }

    private void buildServerRow(ClientErbium.Row row, int y, int left, int right) {
        var remote = client.remote();
        String key = remoteKey(row);
        int advX = right - 19 - 22;
        int keyWidth = standardKeyWidth(left, right, 24);
        int keyX = advX - 4 - keyWidth;
        boolean selected = remote.selected(key);
        var toggle = new InlineCheckbox(keyX - 4 - 20, y, selected,
            () -> update(() -> remote.select(List.of(key), !selected)));
        addWidget(toggle);
        paneWidgets.add(toggle);
        setThemedTooltip(toggle, label(selected ? "server_group_disable" : "server_group_enable"));
        bindingButton(row, keyX, y, keyWidth);
        addBindingOptionsButton(row, advX, y, true);
        if (client.differsFromDefaults(row)) addRowReset(row, right - 16, y);
    }

    private void addRowReset(ClientErbium.Row row, int x, int y) {
        Component subTarget = null;
        if (isEmiPrimary(row) && !emiAlternatives.getOrDefault(row.ref(), List.of()).isEmpty()) {
            subTarget = label("emi.alt_binding");
        } else if (isIpnPrimary(row) && !ipnAlternatives.getOrDefault(row.ref(), List.of()).isEmpty()) {
            subTarget = label("ipn.alt_binding");
        } else if (!client.subBindings(row.ref()).isEmpty()) {
            subTarget = label("unified.sub_keys");
        }
        var btn = new ResetButton(label("reset_binding"), x, y, 16,
            shift -> update(() -> save(row, remoteRow(row) ? null : row.defaults(), false, true, shift)));
        if (subTarget != null) setThemedTooltip(btn, label("reset_binding_shift_hint", subTarget));
        else setThemedTooltip(btn, label("reset_binding"));
        addWidget(btn);
        paneWidgets.add(btn);
    }

    private static Component conflictLevelLabel(BindingConflict level) {
        return label("conflict.level." + level.name().toLowerCase(Locale.ROOT));
    }

    private OptionCheckbox checkbox(Component name, int x, int y, int width, boolean checked, Runnable toggle) {
        var checkbox = new OptionCheckbox(name, x, y, width, checked, toggle);
        addWidget(checkbox);
        paneWidgets.add(checkbox);
        return checkbox;
    }

    private void slider(Component name, int x, int y, int width, BindingConflict value, Consumer<BindingConflict> onChange) {
        var control = new StepSlider<>(name, x, y, width, ALERT_LEVELS, value, ErbiumScreen::conflictLevelLabel,
            level -> level == BindingConflict.NONE ? MUTED : conflictColor(level), onChange);
        addWidget(control);
        paneWidgets.add(control);
    }

    private void addSidebarIconSlider(int x, int y, int width) {
        var control = new StepSlider<>(label("sidebar_icons"), x, y, width, SIDEBAR_ICON_LEVELS, client.sidebarIcons(),
            mode -> label("sidebar_icons." + mode.name().toLowerCase(Locale.ROOT)),
            mode -> switch (mode) {
                case HIDDEN -> MUTED;
                case AUTO -> INK;
                case LINKS -> ACCENT;
                case ALL -> HILITE;
            }, mode -> update(() -> client.setSidebarIcons(mode), false));
        addWidget(control);
        paneWidgets.add(control);
    }

    private void addCustom(BindingKind kind) {
        commitDrafts();
        filterMode = FilterMode.ALL;
        updateFilterButton();
        if (!query.isBlank()) search.setValue("");
        update(() -> {
            String ref = client.addCustom(kind, label("custom").getString());
            rebuild();
            scroll = maxScroll();
            buildPane();
            for (var widget : paneWidgets) {
                if (widget instanceof CustomName name && name.ref.equals(ref)) name.beginEditing();
            }
        }, false);
    }

    private boolean visible(int y) { return visible(y, 20); }

    private boolean visible(int y, int height) { return y + height > paneTop() && y < paneBottom(); }

    private static boolean isEmiPrimary(ClientErbium.Row row) {
        return row != null && row.ref().startsWith("emi:") && row.ref().endsWith(":0");
    }

    private static boolean isEmiAlt(String ref) {
        return ref != null && ref.startsWith("emi:") && !ref.endsWith(":0") && ref.lastIndexOf(':') > 3;
    }

    private static String emiPrimaryRef(String ref) {
        if (!isEmiAlt(ref)) return null;
        int last = ref.lastIndexOf(':');
        return ref.substring(0, last + 1) + "0";
    }

    private static int emiAltIndex(String ref) {
        if (!isEmiAlt(ref)) return -1;
        int last = ref.lastIndexOf(':');
        try {
            int slot = Integer.parseInt(ref.substring(last + 1));
            return slot >= 1 ? slot - 1 : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static boolean isIpnPrimary(ClientErbium.Row row) {
        return row != null && row.ref().startsWith("ipn:");
    }

    private boolean isIpnCapturingNew(String parentRef, int altCount) {
        return ("ipnalt:" + altCount + ":" + parentRef).equals(recording);
    }

    private void refreshIpnAlternatives() {
        ipnAlternatives.clear();
        for (var row : allRows) {
            if (!isIpnPrimary(row)) continue;
            try {
                ipnAlternatives.put(row.ref(), List.copyOf(client.thirdParty.ipnSettings(row).alternatives()));
            } catch (RuntimeException ignored) {
                ipnAlternatives.put(row.ref(), List.of());
            }
        }
    }

    private boolean supportsNativeSubBindings(ClientErbium.Row row) {
        return row != null && !client.nativeOnly(row.vanilla())
            && row.shortcut() != null
            && !row.isReadOnly()
            && !row.hasFixedTrigger()
            && row.malilib() == null
            && row.rei() == null
            && client.supportsKumaSubBindings(row)
            && !row.ref().startsWith("ipn:")
            && !row.ref().startsWith("emi:")
            && !ClientErbium.isProfileShortcut(row.ref());
    }

    private int expandedSubCount(ClientErbium.Row row) {
        if (row == null || !expandedSubBindings.contains(row.ref())) return 0;
        if (isEmiPrimary(row)) {
            List<ClientErbium.Row> alts = emiAlternatives.getOrDefault(row.ref(), List.of());
            return alts.isEmpty() ? 0 : alts.size() + (row.shortcut() != null ? 1 : 0);
        }
        if (isIpnPrimary(row)) {
            List<Shortcut> alts = ipnAlternatives.getOrDefault(row.ref(), List.of());
            boolean capturingNew = isIpnCapturingNew(row.ref(), alts.size());
            if (alts.isEmpty()) return capturingNew ? 1 : 0;
            return alts.size() + 1;
        }
        List<ClientConfig.SubBinding> subs = client.subBindings(row.ref());
        if (subs.isEmpty()) return 0;
        return supportsNativeSubBindings(row) ? subs.size() + 1 : subs.size();
    }

    private void addNativeSubQuickAddButton(ClientErbium.Row row, int x, int y) {
        var btn = new ThemedButton(x, y, 12, 20, Component.empty(), ignored -> {
            if (!commitDrafts()) return;
            var nextSubs = new ArrayList<>(client.subBindings(row.ref()));
            Gesture initG = row.gesture().isWheel() ? Gesture.SINGLE : row.gesture();
            nextSubs.add(new ClientConfig.SubBinding(null, initG));
            expandedSubBindings.add(row.ref());
            update(() -> client.setSubBindings(row.ref(), nextSubs));
        }, s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                boolean hot = isHovered() || isFocused();
                int color = hot ? ACCENT : MUTED;
                int px = getX() + 3;
                int py = getY() + 7;
                client.icons().drawGlyph(g, "erbium:plus_small", px, py, symbol -> color);
            }
        };
        setThemedTooltip(btn, label("unified.add_sub_binding"));
        addWidget(btn);
        paneWidgets.add(btn);
    }

    private void addIpnQuickAddButton(ClientErbium.Row row, int x, int y) {
        var btn = new ThemedButton(x, y, 12, 20, Component.empty(), ignored -> {
            setFocused(null);
            commitDrafts();
            expandedSubBindings.add(row.ref());
            recording = "ipnalt:0:" + row.ref();
            redirectTarget = false;
            held.clear();
            captured.clear();
            rebuild(false);
        }, s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                boolean hot = isHovered() || isFocused();
                int color = hot ? ACCENT : MUTED;
                int px = getX() + 3;
                int py = getY() + 7;
                client.icons().drawGlyph(g, "erbium:plus_small", px, py, symbol -> color);
            }
        };
        setThemedTooltip(btn, label("ipn.add_binding"));
        addWidget(btn);
        paneWidgets.add(btn);
    }

    private void buildIpnAltRow(ClientErbium.Row parent, int idx, Shortcut sc, int y, int left, int right) {
        String recRef = "ipnalt:" + idx + ":" + parent.ref();
        boolean isRec = recRef.equals(recording);
        int rowLeft = left + 12;
        int advX = right - 19 - 22;
        int keyWidth = standardKeyWidth(rowLeft, right, 0);
        int keyX = advX - 4 - keyWidth;
        Component keyLabel = isRec ? captureLabel() : Component.literal(displayShortcut(sc));
        var keyBtn = new OutlineButton(keyLabel, keyX, y, keyWidth, ButtonStyle.STANDARD, () -> {
            setFocused(null);
            commitDrafts();
            recording = recRef;
            redirectTarget = false;
            held.clear();
            captured.clear();
            buildPane();
        });
        if (isRec) recordingButton = keyBtn;
        applyBindingConflict(keyBtn, recRef);
        var adv = new AdvancedSettingsButton(advX, y, false, BindingConflict.NONE, null);
        adv.active = false;
        Component modeLabel = label("gesture.single");
        try {
            var ipnAdv = client.thirdParty.ipnSettings(parent);
            if (!ipnAdv.values().isEmpty() && ipnAdv.values().get(0) instanceof Enum<?> act) {
                modeLabel = label("ipn.action." + act.name().toLowerCase(Locale.ROOT));
            }
        } catch (RuntimeException ignored) {
        }
        setThemedTooltip(adv, List.of(label("unified.mode_current", modeLabel)));
        var delBtn = new PopupCloseButton(right - 16, y, 16, false, () -> {
            if (ipnAlternatives.getOrDefault(parent.ref(), List.of()).size() <= 1) {
                expandedSubBindings.remove(parent.ref());
            }
            update(() -> client.thirdParty.changeIpnAlternative(parent, idx, null));
        });
        setThemedTooltip(delBtn, label("delete"));
        addWidget(keyBtn);
        paneWidgets.add(keyBtn);
        addWidget(adv);
        paneWidgets.add(adv);
        addWidget(delBtn);
        paneWidgets.add(delBtn);
    }

    private void buildIpnAltAddRow(ClientErbium.Row parent, int nextIdx, int y, int left, int right) {
        String recRef = "ipnalt:" + nextIdx + ":" + parent.ref();
        boolean isRec = recRef.equals(recording);
        int rowLeft = left + 12;
        int advX = right - 19 - 22;
        int keyWidth = standardKeyWidth(rowLeft, right, 0);
        int keyX = advX - 4 - keyWidth;
        OutlineButton btn;
        if (isRec) {
            btn = new OutlineButton(captureLabel(), keyX, y, keyWidth, ButtonStyle.STANDARD, () -> {
                cancelCapture();
                if (nextIdx == 0) expandedSubBindings.remove(parent.ref());
                rebuild(false);
            });
            recordingButton = btn;
        } else {
            btn = new OutlineButton(Component.literal("+ ").append(label("ipn.add_binding")),
                keyX, y, keyWidth, ButtonStyle.ADD, () -> {
                    setFocused(null);
                    commitDrafts();
                    recording = recRef;
                    redirectTarget = false;
                    held.clear();
                    captured.clear();
                    buildPane();
                });
        }
        addWidget(btn);
        paneWidgets.add(btn);
    }

    private void addEmiQuickAddButton(ClientErbium.Row row, int x, int y) {
        var btn = new ThemedButton(x, y, 12, 20, Component.empty(), ignored -> {
            expandedSubBindings.add(row.ref());
            update(() -> client.thirdParty.changeEmiSlot(row, true));
        }, s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                boolean hot = isHovered() || isFocused();
                int color = hot ? ACCENT : MUTED;
                int px = getX() + 3;
                int py = getY() + 7;
                client.icons().drawGlyph(g, "erbium:plus_small", px, py, symbol -> color);
            }
        };
        setThemedTooltip(btn, label("emi.add_binding"));
        addWidget(btn);
        paneWidgets.add(btn);
    }

    private void buildEmiAltRow(ClientErbium.Row parent, ClientErbium.Row altRow, int y, int left, int right) {
        int rowLeft = left + 12;
        int advX = right - 19 - 22;
        int keyWidth = standardKeyWidth(rowLeft, right, 0);
        int keyX = advX - 4 - keyWidth;
        bindingButton(altRow, keyX, y, keyWidth);
        addBindingOptionsButton(altRow, advX, y, false);
        var delBtn = new PopupCloseButton(right - 16, y, 16, false, () -> {
            if (emiAlternatives.getOrDefault(parent.ref(), List.of()).size() <= 1) {
                expandedSubBindings.remove(parent.ref());
            }
            update(() -> client.thirdParty.changeEmiSlot(altRow, false));
        });
        setThemedTooltip(delBtn, label("delete"));
        addWidget(delBtn);
        paneWidgets.add(delBtn);
    }

    private void buildEmiAltAddRow(ClientErbium.Row parent, int y, int left, int right) {
        int rowLeft = left + 12;
        int advX = right - 19 - 22;
        int keyWidth = standardKeyWidth(rowLeft, right, 0);
        int keyX = advX - 4 - keyWidth;
        var addBtn = new OutlineButton(Component.literal("+ ").append(label("emi.add_binding")),
            keyX, y, keyWidth, ButtonStyle.ADD, () -> update(() -> client.thirdParty.changeEmiSlot(parent, true)));
        addWidget(addBtn);
        paneWidgets.add(addBtn);
    }

    private int sectionRowsHeight(List<ClientErbium.Row> rows) {
        int h = 0;
        for (var row : rows) h += ROW + expandedSubCount(row) * ROW;
        return h;
    }

    private void addSubBindingFoldButton(ClientErbium.Row row, int x, int y, int subCount) {
        boolean expanded = expandedSubBindings.contains(row.ref());
        BindingConflict subConf = subConflicts.getOrDefault(row.ref(), BindingConflict.NONE);
        var btn = new ThemedButton(x, y, 12, 20, Component.empty(), ignored -> {
            if (!expandedSubBindings.remove(row.ref())) expandedSubBindings.add(row.ref());
            rebuild(false);
        }, s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                boolean hot = isHovered() || isFocused();
                int color = subConf != BindingConflict.NONE ? conflictColor(subConf)
                    : (hot || expanded) ? ACCENT : MUTED;
                drawSmallFoldArrow(g, getX() + 3, getY() + 8, !expanded, color);
            }
        };
        String tipKey = isEmiPrimary(row) ? "emi.alt_binding" : isIpnPrimary(row) ? "ipn.alt_binding" : "unified.sub_keys";
        setThemedTooltip(btn, Component.literal(label(tipKey).getString() + " (" + subCount + ")"));
        addWidget(btn);
        paneWidgets.add(btn);
    }

//? if mc >= 26
    private void drawSmallFoldArrow(GuiGraphicsExtractor g, int x, int y, boolean collapsed, int color) {
//? else
//?~     private void drawSmallFoldArrow(GuiGraphics g, int x, int y, boolean collapsed, int color) {
//? end
        client.icons().drawGlyph(g, collapsed ? "erbium:fold_small_right" : "erbium:fold_small_down", x, y, symbol -> color);
    }

    private static int standardKeyWidth(int rowLeft, int right, int extraReserve) {
        int advX = right - 19 - 22;
        int keysWidth = Math.min(150, (right - rowLeft) / 2);
        return Math.min(keysWidth, Math.max(36, advX - 4 - rowLeft - extraReserve));
    }

    private static int subParentKeyX(ClientErbium.Row parent, int left, int right) {
        int rowLeft = left + 12;
        int advX = right - 19 - 22;
        if (parent.user() != null) {
            int available = advX - 4 - rowLeft - 8;
            int nameWidth = Math.max(22, available / 4);
            int keysWidth = Math.min(standardKeyWidth(rowLeft, right, 0), Math.max(36, available / 3));
            int macroWidth = Math.max(22, available - nameWidth - keysWidth);
            return rowLeft + nameWidth + 4 + macroWidth + 4;
        }
        int extraReserve = remoteRow(parent) ? 24 : 0;
        return advX - 4 - standardKeyWidth(rowLeft, right, extraReserve);
    }

    private void buildSubBindingAddRow(ClientErbium.Row parent, int y, int left, int right) {
        int advX = right - 19 - 22;
        int keyX = subParentKeyX(parent, left, right);
        int keyW = Math.max(36, advX - 4 - keyX);
        var addBtn = new OutlineButton(Component.literal("+ ").append(label("unified.add_sub_binding")),
            keyX, y, keyW, ButtonStyle.ADD, () -> {
                if (!commitDrafts()) return;
                var nextSubs = new ArrayList<>(client.subBindings(parent.ref()));
                Gesture initG = parent.gesture().isWheel() ? Gesture.SINGLE : parent.gesture();
                nextSubs.add(new ClientConfig.SubBinding(null, initG));
                update(() -> client.setSubBindings(parent.ref(), nextSubs));
            });
        addWidget(addBtn);
        paneWidgets.add(addBtn);
    }

    private void buildSubBindingRow(ClientErbium.Row parent, int idx, ClientConfig.SubBinding sub, int y, int left, int right) {
        String recRef = "sub:" + idx + ":" + parent.ref();
        boolean isRec = recRef.equals(recording);
        int parentKeyX = subParentKeyX(parent, left, right);
        int delX = right - 16;
        int advX = right - 19 - 22;
        int keyX = parentKeyX;
        int keyW = Math.max(36, advX - 4 - keyX);
        boolean hasKeys = isRec ? hasCapturedKeys() : sub.shortcut() != null;
        Component keyLabel = isRec ? captureLabel() : Component.literal(displayShortcut(sub.shortcut()));
        var keyBtn = new OutlineButton(keyLabel, keyX, y, keyW, ButtonStyle.STANDARD, () -> {
            recording = recRef;
            redirectTarget = false;
            held.clear();
            captured.clear();
            buildPane();
        });
        keyBtn.cycleHotbar = hasKeys && isToolbarActivator(parent);
        if (isRec) recordingButton = keyBtn;
        applyBindingConflict(keyBtn, recRef);
        Gesture[] subGestures = { Gesture.SINGLE, Gesture.DOUBLE, Gesture.HOLD, Gesture.RELEASE, Gesture.CHANGE };
        var trigBtn = new AdvancedSettingsButton(advX, y, sub.gesture() != Gesture.SINGLE,
            BindingConflict.NONE, null, direction -> {
                var nextSubs = new ArrayList<>(client.subBindings(parent.ref()));
                if (idx < nextSubs.size()) {
                    int gIdx = 0;
                    for (int gi = 0; gi < subGestures.length; gi++) if (subGestures[gi] == sub.gesture()) { gIdx = gi; break; }
                    Gesture nextG = subGestures[Math.floorMod(gIdx + direction, subGestures.length)];
                    nextSubs.set(idx, new ClientConfig.SubBinding(sub.shortcut(), nextG));
                    update(() -> client.setSubBindings(parent.ref(), nextSubs));
                }
            });
        trigBtn.active = sub.shortcut() != null;
        Component modeLabel = label("gesture." + gestureDisplayKey(sub.gesture()));
        List<Component> tip = new ArrayList<>();
        tip.add(label("unified.mode_current", modeLabel));
        if (client.conflictOptions().triggers().showHints()) {
            tip.add(label("gesture.hint." + gestureDisplayKey(sub.gesture())));
        }
        tip.add(sub.shortcut() == null ? label("unified.unbind_disabled") : label("unified.sub_options_hint"));
        setThemedTooltip(trigBtn, tip);
        var delBtn = new PopupCloseButton(delX, y, 16, false, () -> {
            var nextSubs = new ArrayList<>(client.subBindings(parent.ref()));
            if (idx < nextSubs.size()) {
                nextSubs.remove(idx);
                if (nextSubs.isEmpty()) expandedSubBindings.remove(parent.ref());
                update(() -> client.setSubBindings(parent.ref(), nextSubs));
            }
        });
        setThemedTooltip(delBtn, label("delete"));
        addWidget(keyBtn);
        paneWidgets.add(keyBtn);
        addWidget(trigBtn);
        paneWidgets.add(trigBtn);
        addWidget(delBtn);
        paneWidgets.add(delBtn);
    }

    private void addNativeBadge(int x, int y) {
        var badge = new ThemedButton(x, y, 22, 20, Component.empty(), ignored -> {}, s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                drawDisconnected(g, getX() + 3, getY() + 2);
            }
        };
        badge.active = false;
        addWidget(badge);
        paneWidgets.add(badge);
    }

    private void buildRow(ClientErbium.Row row, int y) {
        int left = sidebar + 12 + 12;
        int right = width - 14;
        int advX = right - 19 - 22;
        if (row.user() != null) {
            Draft value = drafts.getOrDefault(row.ref(), new Draft(row.name(), row.user().expression()));
            int available = advX - 4 - left - 8;
            int nameWidth = Math.max(22, available / 4);
            int keysWidth = Math.min(standardKeyWidth(left, right, 0), Math.max(36, available / 3));
            int macroWidth = Math.max(22, available - nameWidth - keysWidth);
            var name = new CustomName(row, left, y, nameWidth, value.name());
            addWidget(name);
            paneWidgets.add(name);
            int outputX = left + nameWidth + 4;
            if (row.user().kind() == BindingKind.REDIRECT) {
                name.setResponder(text -> draft(row, text, drafts.getOrDefault(row.ref(), value).expression()));
                redirectButton(row, outputX, y, macroWidth, value.expression());
            } else {
                var expression = field(outputX, y, macroWidth, "message_hint", value.expression());
                name.setResponder(ignored -> draft(row, name.getValue(), expression.getValue()));
                expression.setResponder(ignored -> draft(row, name.getValue(), expression.getValue()));
            }
            bindingButton(row, outputX + macroWidth + 4, y, keysWidth);
            addBindingOptionsButton(row, advX, y, true);
            control(Component.literal("×"), right - 16, y, 16, () -> update(() -> save(row, row.shortcut(), true, false)));
            return;
        }
        if (row.malilib() != null) {
            var entry = row.malilib();
            var adv = new AdvancedSettingsButton(advX, y, entry.settingsModified() || row.gesture().isWheel(),
                subConflicts.getOrDefault(row.ref(), BindingConflict.NONE),
                () -> openPopup(row.ref()),
                direction -> cycleTrigger(row, direction));
            adv.active = row.shortcut() != null;
            List<Component> tip = new ArrayList<>();
            if (row.shortcut() == null) {
                tip.add(label("unified.unbind_disabled"));
            } else {
                tip.addAll(malilibPreviewTooltip(entry, row.gesture()));
                if (client.conflictOptions().triggers().showHints()) {
                    tip.add(label("gesture.hint." + (row.gesture().isWheel() ? "wheel" : entry.trigger().name().toLowerCase(Locale.ROOT))));
                }
                tip.add(label("unified.options_hint"));
            }
            setThemedTooltip(adv, tip);
            addWidget(adv);
            paneWidgets.add(adv);
            int toggleReserve = entry.hasToggle() ? 24 : 0;
            int keyWidth = standardKeyWidth(left, right, toggleReserve);
            int keyX = advX - 4 - keyWidth;
            if (entry.hasToggle()) {
                var toggle = new InlineCheckbox(keyX - 4 - 20, y, client.thirdParty.maLiLibToggle(row),
                    () -> update(() -> client.thirdParty.toggleMaLiLib(row)));
                addWidget(toggle);
                paneWidgets.add(toggle);
            }
            bindingButton(row, keyX, y, keyWidth);
            if (client.differsFromDefaults(row)) {
                addRowReset(row, right - 16, y);
            }
            return;
        }
        if (row.ref().startsWith("ipn:")) {
            boolean hasAlts = !ipnAlternatives.getOrDefault(row.ref(), List.of()).isEmpty();
            boolean settingsModified = false;
            try {
                var ipnAdv = client.thirdParty.ipnSettings(row);
                settingsModified = !ipnAdv.values().equals(ipnAdv.defaults());
            } catch (RuntimeException ignored) {
            }
            var advanced = new AdvancedSettingsButton(advX, y, hasAlts || settingsModified,
                subConflicts.getOrDefault(row.ref(), BindingConflict.NONE),
                () -> openPopup(row.ref()),
                direction -> cycleIpnTrigger(row, direction));
            advanced.active = row.shortcut() != null;
            List<Component> tip = new ArrayList<>();
            if (row.shortcut() == null) {
                tip.add(label("unified.unbind_disabled"));
            } else {
                tip.addAll(IpnKeys.tooltip(row.ref()));
                tip.add(label("unified.options_hint"));
            }
            setThemedTooltip(advanced, tip);
            addWidget(advanced);
            paneWidgets.add(advanced);
            int keyWidth = standardKeyWidth(left, right, 0);
            bindingButton(row, advX - 4 - keyWidth, y, keyWidth);
            if (client.differsFromDefaults(row)) {
                addRowReset(row, right - 16, y);
            }
            return;
        }
        if (row.ref().startsWith("emi:")) {
            int keyWidth = standardKeyWidth(left, right, 0);
            int keyX = advX - 4 - keyWidth;
            bindingButton(row, keyX, y, keyWidth);
            addBindingOptionsButton(row, advX, y, false);
            if (client.differsFromDefaults(row)) {
                addRowReset(row, right - 16, y);
            }
            return;
        }
        if (row.rei() != null) {
            int keyWidth = standardKeyWidth(left, right, 0);
            bindingButton(row, advX - 4 - keyWidth, y, keyWidth);
            addBindingOptionsButton(row, advX, y, false);
            if (client.differsFromDefaults(row)) {
                addRowReset(row, right - 16, y);
            }
            return;
        }
        if (ClientErbium.isProfileShortcut(row.ref())) {
            int keyWidth = standardKeyWidth(left, right, 0);
            bindingButton(row, advX - 4 - keyWidth, y, keyWidth);
            var adv = new AdvancedSettingsButton(advX, y, false, BindingConflict.NONE, () -> openProfileMenuForRow(row), null);
            setThemedTooltip(adv, label("profiles.actions"));
            addWidget(adv);
            paneWidgets.add(adv);
            if (client.differsFromDefaults(row)) {
                addRowReset(row, right - 16, y);
            }
            return;
        }
        if (ClientErbium.isProfileWheel(row.ref())) {
            int keyWidth = standardKeyWidth(left, right, 0);
            bindingButton(row, advX - 4 - keyWidth, y, keyWidth);
            boolean modified = !client.profileWheelShortTarget().isEmpty() || client.profileWheelHoldMs() > 0;
            var adv = new AdvancedSettingsButton(advX, y, modified, BindingConflict.NONE, () -> openPopup(row.ref()), null);
            adv.active = row.shortcut() != null;
            setThemedTooltip(adv, row.shortcut() == null ? label("unified.unbind_disabled") : label("profiles.wheel.open_config"));
            addWidget(adv);
            paneWidgets.add(adv);
            if (client.differsFromDefaults(row)) {
                addRowReset(row, right - 16, y);
            }
            return;
        }
        boolean hasOptions = !row.isReadOnly() && !row.hasFixedTrigger();
        int keyW = standardKeyWidth(left, right, 0);
        var keyBtn = bindingButton(row, advX - 4 - keyW, y, keyW);
        if (row.isReadOnly()) keyBtn.active = false;
        if (client.isOneConfig(row.vanilla()) || isBalmBinding(row)) {
            addBindingOptionsButton(row, advX, y, false);
        } else if (client.nativeOnly(row.vanilla())) {
            addNativeBadge(advX, y);
        } else {
            addBindingOptionsButton(row, advX, y, hasOptions);
        }
        if (client.differsFromDefaults(row)) {
            addRowReset(row, right - 16, y);
        }
    }

    private void cycleIpnTrigger(ClientErbium.Row row, int direction) {
        if (!commitDrafts()) return;
        triggerDropdownOpen = false;
        contextDropdownOpen = false;
        update(() -> client.thirdParty.changeIpnSetting(row, 0, false, direction));
    }

    private void cycleTrigger(ClientErbium.Row row, int direction) {
        if (!commitDrafts()) return;
        triggerDropdownOpen = false;
        contextDropdownOpen = false;
        if (row.malilib() == null) {
            update(() -> client.cycleGesture(row, direction));
        } else {
            var settings = client.thirdParty.maLiLibSettings(row);
            var modes = MaLiLibKeys.Trigger.values();
            int wheelIndex = modes.length;
            int current = row.gesture().isWheel() ? wheelIndex : settings.activateOn().ordinal();
            int next = Math.floorMod(current + direction, wheelIndex + (client.supportsWheel(row) ? 1 : 0));
            if (next == wheelIndex) {
                update(() -> client.saveGesture(row, Gesture.WHEEL));
            } else {
                update(() -> setMaLiLibTrigger(row, modes[next]));
            }
        }
    }

    private void setMaLiLibTrigger(ClientErbium.Row row, MaLiLibKeys.Trigger trigger) throws IOException {
        if (row.gesture().isWheel()) client.saveGesture(row, Gesture.SINGLE);
        var settings = client.thirdParty.maLiLibSettings(row);
        if (settings.activateOn() != trigger) client.thirdParty.maLiLibSettings(row, settings.withActivateOn(trigger));
    }

    private void addBindingOptionsButton(ClientErbium.Row row, int advX, int y, boolean canConfigure) {
        Gesture g = row.gesture();
        boolean modified = canConfigure && (
            g != row.defaultGesture()
                || !client.subBindings(row.ref()).isEmpty()
                || (g == Gesture.DOUBLE && client.bindingDoubleMs(row.ref()) >= 0)
                || ((g == Gesture.HOLD || g.isWheel()) && client.bindingHoldMs(row.ref()) >= 0)
                || (g.isWheel() && (!client.wheelIcon(row.ref()).isEmpty() || !client.wheelName(row.ref()).isEmpty()))
        );
        var adv = new AdvancedSettingsButton(advX, y, modified,
            subConflicts.getOrDefault(row.ref(), BindingConflict.NONE),
            canConfigure ? () -> openPopup(row.ref()) : null,
            canConfigure ? direction -> cycleTrigger(row, direction) : null);
        adv.active = canConfigure && row.shortcut() != null;
        Component modeLabel = row.gesture() == Gesture.WHEEL_DEFAULT
            ? label("unified.mode_wheel_default")
            : label("gesture." + gestureDisplayKey(row.gesture()));
        if (client.needsWheelWarning(row)) {
            modeLabel = label("unified.mode_with_warning", modeLabel, label("unified.wheel_warning"));
        }
        List<Component> tip = new ArrayList<>();
        tip.add(label("unified.mode_current", modeLabel));
        if (client.conflictOptions().triggers().showHints()) {
            tip.add(label("gesture.hint." + gestureDisplayKey(row.gesture())));
        }
        if (canConfigure) {
            tip.add(row.shortcut() == null ? label("unified.unbind_disabled") : label("unified.options_hint"));
        }
        setThemedTooltip(adv, tip);
        addWidget(adv);
        paneWidgets.add(adv);
    }

    private EditBox field(int x, int y, int width, String hint, String value) {
        EditBox field = new SearchField(x, y, width, 20, label(hint));
        field.setMaxLength(256);
        field.setValue(value);
        addWidget(field);
        paneWidgets.add(field);
        return field;
    }

    private void draft(ClientErbium.Row row, String name, String expression) {
        drafts.put(row.ref(), new Draft(name, expression));
        saveAfter = System.nanoTime() + AUTOSAVE_DELAY_NANOS;
    }

    @Override public void tick() {
        if (vanillaControlsPending) {
            vanillaControlsPending = false;
            if (client.currentScreen() == this) {
                openVanillaNow();
                return;
            }
        }
        boolean activeWindow = minecraft.isWindowActive();
        if (activeWindow && !profileWindowActive && onProfilesPage()) profileRefreshPending = true;
        profileWindowActive = activeWindow;
        if (onProfilesPage() && profileRefreshPending && !popupOpen()) {
            profileRefreshPending = false;
            reloadProfiles();
        }
        if (profileCardsDirty) {
            profileCardsDirty = false;
            refreshProfileCards();
            rebuild();
        }
        if (ACTIVE_THEME != null && ACTIVE_THEME.dynamicRevision() != activeThemeRevision) {
            applyThemeColors();
        }
        super.tick();
        if (isCapturing() && !captured.isEmpty()) {
            held.removeIf(k -> !client.isKeyPhysicallyDown(k));
            if (held.isEmpty()) finishCapture();
        }
        if (serverReview) client.remote().tickReview();
        if (System.nanoTime() >= saveAfter) commitDrafts();
        if (serverRevision != client.remote().revision()) rebuild();
    }

    private void addTimingSlider(int x, int y, int width, String title, int milliseconds, java.util.function.IntConsumer save) {
        if (!visible(y)) return;
        var slider = new TimingSlider(x, y, width, title, milliseconds, save);
        addWidget(slider);
        paneWidgets.add(slider);
    }

    private void saveTriggerOptions(java.util.function.UnaryOperator<ClientConfig.TriggerOptions> edit, boolean rebuild) {
        var options = client.conflictOptions();
        update(() -> client.saveConflictOptions(options.withTriggers(edit.apply(options.triggers()))), rebuild);
    }

    private static String gestureDisplayKey(Gesture g) {
        return g == Gesture.WHEEL_DEFAULT ? "wheel" : g.name().toLowerCase(Locale.ROOT);
    }

    private void typeButton(ClientErbium.Row row, int x, int y, int width) {
        Component text = row.malilib() != null && !row.gesture().isWheel()
            ? label("malilib.trigger." + row.malilib().trigger().name().toLowerCase(Locale.ROOT))
            : label("gesture." + gestureDisplayKey(row.gesture()));
        var button = control(text, x, y, width, () -> {
            if (!commitDrafts()) return;
            update(() -> client.cycleGesture(row, 1));
        });
        if (client.conflictOptions().triggers().showHints()) {
            String hint = row.malilib() == null || row.gesture().isWheel() ? gestureDisplayKey(row.gesture())
                : row.malilib().trigger().name().toLowerCase(Locale.ROOT);
            setThemedTooltip(button, label("gesture.hint." + hint));
        }
    }

    private static boolean isToolbarActivator(ClientErbium.Row row) {
        return row.ref().equals("minecraft:key.saveToolbarActivator")
            || row.ref().equals("minecraft:key.loadToolbarActivator");
    }

    private static Component fixedKeyLabel(String text) {
        return Component.literal(text).withStyle(ChatFormatting.GRAY);
    }

    private Component bindingText(ClientErbium.Row row, String editable, boolean hasKeys) {
        if (!hasKeys) return Component.literal(editable);
        String ref = row.ref();
        if (ref.startsWith("minecraft:key.debug.") && !ref.equals("minecraft:key.debug.overlay")
                && !ref.equals("minecraft:key.debug.modifier")) {
            for (var candidate : allRows) {
                if (candidate.ref().equals("minecraft:key.debug.modifier") && candidate.shortcut() != null)
                    return Component.empty().append(fixedKeyLabel(displayShortcut(candidate.shortcut()))).append(" + " + editable);
            }
        }
        return Component.literal(editable);
    }

    private OutlineButton bindingButton(ClientErbium.Row row, int x, int y, int width) {
        return bindingButton(row, x, y, width, ButtonStyle.STANDARD);
    }

    private OutlineButton bindingButton(ClientErbium.Row row, int x, int y, int width, ButtonStyle style) {
        boolean selected = row.ref().equals(recording) && !redirectTarget;
        String editable = selected ? captureLabel().getString() : displayShortcut(row.shortcut());
        boolean hasKeys = selected ? hasCapturedKeys() : row.shortcut() != null;
        OutlineButton button = control(bindingText(row, editable, hasKeys),
            x, y, width, style, () -> startCapture(row, false));
        button.cycleHotbar = hasKeys && isToolbarActivator(row);
        if (selected) {
            recordingButton = button;
            return button;
        }
        applyBindingConflict(button, row);
        return button;
    }

    private static final BindingConflict[] CONFLICT_DISPLAY_ORDER = {
        BindingConflict.EXACT, BindingConflict.TIMING, BindingConflict.PARTIAL, BindingConflict.UNKNOWN_SCOPE
    };

    private String formatTooltipEntryLabel(String category, String name, Shortcut shortcut,
                                           boolean showCategory, boolean showBinding) {
        String text = showCategory ? category + ":" + name : name;
        if (showBinding && shortcut != null) {
            text += " (" + displayShortcut(shortcut) + ")";
        }
        return text;
    }

    private void applyBindingConflict(OutlineButton button, ClientErbium.Row row) {
        applyBindingConflict(button, row.ref());
    }

    private void applyBindingConflict(OutlineButton button, String ref) {
        var opts = client.conflictOptions();
        var threshold = opts.binding();
        boolean showBindings = client.tooltipShowBindings();
        var items = conflicts.get(ref);
        BindingConflict highest = BindingConflict.NONE;
        var grouped = new java.util.EnumMap<BindingConflict, List<ConflictTarget>>(BindingConflict.class);
        if (items != null) {
            for (var item : items) {
                if (!threshold.shows(item.severity())) continue;
                if (item.severity().ordinal() > highest.ordinal()) highest = item.severity();
                String text = formatTooltipEntryLabel(item.category(), item.name(), item.shortcut(),
                    opts.conflictShowCategory(), showBindings);
                grouped.computeIfAbsent(item.severity(), ignored -> new ArrayList<>())
                    .add(new ConflictTarget(item.severity(), item.ref(), text));
            }
        }
        button.bindingColor = conflictColor(highest);
        if (highest == BindingConflict.NONE) {
            conflictTargets.remove(button);
            setThemedTooltip(button, List.of());
            return;
        }
        var ordered = new ArrayList<ConflictTarget>();
        for (var level : CONFLICT_DISPLAY_ORDER) {
            var list = grouped.get(level);
            if (list != null) ordered.addAll(list);
        }
        conflictTargets.put(button, ordered);
    }

    private boolean isInVisualDrawer(double x, double y) {
        return visualKeyboardOpen && x >= visualX && x < visualX + visualW && y >= visualY && y < visualY + visualH;
    }

    private AbstractWidget hoveredConflictWidget(int mouseX, int mouseY) {
        if (isCapturing() || popupOpen()) return null;
        if (isInVisualDrawer(mouseX, mouseY)) {
            for (var widget : visualWidgets) {
                if (widget.isMouseOver(mouseX, mouseY) && visualKeyTargets.containsKey(widget)) return widget;
            }
            return null;
        }
        if (mouseX < sidebar || mouseY < paneTop() || mouseY >= paneBottom()) return null;
        for (var widget : paneWidgets) {
            if (widget.isMouseOver(mouseX, mouseY) && conflictTargets.containsKey(widget)) return widget;
        }
        return null;
    }

    private void updateConflictJump(int mouseX, int mouseY) {
        if (isCapturing() || popupOpen() || !client.conflictOptions().showTooltips()) {
            conflictJumpWidget = null;
            conflictJumpIndex = 0;
            return;
        }
        boolean held = client.isScreenShortcutHeld(ClientErbium.SCREEN_JUMP_CONFLICT);
        AbstractWidget hovered = hoveredConflictWidget(mouseX, mouseY);
        if (conflictJumpWidget != null) {
            if (hovered != conflictJumpWidget || !held) {
                conflictJumpWidget = null;
                conflictJumpIndex = 0;
            }
        } else if (held && hovered != null) {
            var targets = visualKeyTargets.containsKey(hovered) ? visualKeyTargets.get(hovered) : conflictTargets.get(hovered);
            if (targets != null && !targets.isEmpty()) {
                conflictJumpWidget = hovered;
                conflictJumpIndex = 0;
            }
        }
    }

    private boolean handleConflictJumpClick(double mouseX, double mouseY, int button) {
        if (popupOpen() || isCapturing()) return false;
        if (!"key.mouse.left".equals(InputConstants.Type.MOUSE.getOrCreate(button).getName())) return false;
        updateConflictJump((int) mouseX, (int) mouseY);
        if (conflictJumpWidget == null || !client.isScreenShortcutHeld(ClientErbium.SCREEN_JUMP_CONFLICT)
                || !conflictJumpWidget.isMouseOver(mouseX, mouseY)) return false;
        var targets = visualKeyTargets.containsKey(conflictJumpWidget)
            ? visualKeyTargets.get(conflictJumpWidget)
            : conflictTargets.get(conflictJumpWidget);
        int idx = conflictJumpIndex;
        conflictJumpWidget = null;
        conflictJumpIndex = 0;
        if (targets != null && !targets.isEmpty()) {
            jumpToBinding(targets.get(Math.floorMod(idx, targets.size())).ref());
        }
        return true;
    }

    private List<Component> buildConflictTooltip(AbstractWidget widget) {
        var targets = conflictTargets.get(widget);
        if (targets == null || targets.isEmpty()) return List.of();
        var opts = client.conflictOptions();
        boolean selecting = conflictJumpWidget == widget;
        int selectedIdx = selecting ? Math.floorMod(conflictJumpIndex, targets.size()) : -1;
        var lines = new ArrayList<Component>();
        if (selecting) {
            lines.add(label("conflict.jump_hint").copy().withStyle(ChatFormatting.GRAY));
        }
        int flatIndex = 0;
        for (var level : CONFLICT_DISPLAY_ORDER) {
            int start = flatIndex;
            while (flatIndex < targets.size() && targets.get(flatIndex).severity() == level) flatIndex++;
            if (flatIndex == start) continue;
            String prefix = label("conflict." + level.name().toLowerCase(Locale.ROOT), "").getString();
            int headerRgb = conflictColor(level) & 0xffffff;
            var current = Component.empty().append(Component.literal(prefix).withStyle(s -> s.withColor(headerRgb)));
            String headerSep = opts.conflictHeaderSeparator();
            String itemSep = opts.conflictSeparator();
            for (int i = start; i < flatIndex; i++) {
                String sep = i == start ? headerSep : itemSep;
                String[] sepParts = sep.split("\n", -1);
                if (!sepParts[0].isEmpty()) current.append(Component.literal(sepParts[0]));
                for (int p = 1; p < sepParts.length; p++) {
                    lines.add(current);
                    current = Component.empty();
                    if (!sepParts[p].isEmpty()) current.append(Component.literal(sepParts[p]));
                }
                Component itemText = Component.literal(targets.get(i).label());
                if (i == selectedIdx) {
                    itemText = itemText.copy().withStyle(s -> s.withColor(ACCENT & 0xffffff).withBold(true));
                }
                current.append(itemText);
            }
            lines.add(current);
        }
        return lines;
    }

    private void jumpToBinding(String ref) {
        if (!commitDrafts()) return;
        cancelCapture();
        String lookupRef = ref;
        int targetSubIdx = -1;
        if (ref != null && ref.startsWith("sub:")) {
            int secondColon = ref.indexOf(':', 4);
            if (secondColon > 4) {
                try {
                    targetSubIdx = Integer.parseInt(ref.substring(4, secondColon));
                    lookupRef = ref.substring(secondColon + 1);
                } catch (NumberFormatException ignored) {}
            }
        } else if (ref != null && ref.startsWith("ipnalt:")) {
            int secondColon = ref.indexOf(':', 7);
            if (secondColon > 7) {
                try {
                    targetSubIdx = Integer.parseInt(ref.substring(7, secondColon));
                    lookupRef = ref.substring(secondColon + 1);
                } catch (NumberFormatException ignored) {}
            }
        } else if (isEmiAlt(ref)) {
            int altIdx = emiAltIndex(ref);
            String primary = emiPrimaryRef(ref);
            if (altIdx >= 0 && primary != null) {
                targetSubIdx = altIdx;
                lookupRef = primary;
            }
        }
        String parentRef = lookupRef;
        var targetRow = allRows.stream().filter(r -> r.ref().equals(parentRef)).findFirst().orElse(null);
        if (targetRow == null) return;
        if (targetSubIdx >= 0) expandedSubBindings.add(parentRef);
        if (filterMode != FilterMode.ALL) {
            filterMode = FilterMode.ALL;
            updateFilterButton();
        }
        if (!query.isEmpty()) search.setValue("");
        collapseAutoExpanded(null);
        page = targetRow.user() != null ? Page.CUSTOM : ownerBinding(targetRow) ? Page.SERVER : Page.BINDINGS;
        rebuild(false);
        if (page == Page.CUSTOM) {
            var rows = sections.isEmpty() ? List.<ClientErbium.Row>of() : sections.get(0).rows();
            int offsetY = 23;
            for (int i = 0; i < rows.size(); i++) {
                var r = rows.get(i);
                if (r.ref().equals(parentRef)) {
                    int targetY = offsetY + (targetSubIdx >= 0 ? (targetSubIdx + 1) * ROW : 0);
                    scroll = clamp(Math.max(0, targetY - (paneBottom() - paneTop()) / 3), maxScroll());
                    break;
                }
                offsetY += ROW + expandedSubCount(r) * ROW;
            }
        } else {
            Section found = null;
            for (var section : sections) {
                if (section.rows().stream().anyMatch(r -> r.ref().equals(parentRef))) {
                    found = section;
                    break;
                }
            }
            if (found != null) {
                if (found.collapsed()) {
                    collapsedCategories.put(found.id(), false);
                    if (found.defaultCollapsed()) autoExpandedCategory = found.id();
                    String foundId = found.id();
                    rebuild(false);
                    found = sections.stream().filter(s -> s.id().equals(foundId)).findFirst().orElse(null);
                }
                if (found != null) {
                    int offsetY = found.top() + 23;
                    for (int i = 0; i < found.rows().size(); i++) {
                        var r = found.rows().get(i);
                        if (r.ref().equals(parentRef)) {
                            int targetY = offsetY + (targetSubIdx >= 0 ? (targetSubIdx + 1) * ROW : 0);
                            scroll = clamp(Math.max(0, targetY - (paneBottom() - paneTop()) / 3), maxScroll());
                            break;
                        }
                        offsetY += ROW + expandedSubCount(r) * ROW;
                    }
                }
            }
        }
        flashRowRef = ref;
        flashRowUntil = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(1500);
        buildPane();
        showActiveCategory();
    }

    private void redirectButton(ClientErbium.Row row, int x, int y, int width, String expression) {
        boolean selected = row.ref().equals(recording) && redirectTarget;
        Component key = expression.isBlank() ? label("redirect_target") : Component.literal(displayShortcut(Shortcut.parse(expression)));
        OutlineButton button = control(selected ? captureLabel() : key, x, y, width, () -> startCapture(row, true));
        if (selected) recordingButton = button;
    }

    private void startCapture(ClientErbium.Row row, boolean output) {
        if (row.isReadOnly()) return;
        setFocused(null);
        if (!commitDrafts()) return;
        // Capture must use the saved name and expression, even after an earlier autosave.
        if (rowsDirty) rebuild();
        recording = row.ref();
        oneConfigCapture = client.isOneConfig(row.vanilla()) && client.nativeOnly(row.vanilla());
        nativeCapture = !oneConfigCapture && client.nativeOnly(row.vanilla());
        nativeCaptureMapping = nativeCapture ? row.vanilla() : null;
        redirectTarget = output;
        held.clear();
        captured.clear();
        error = null;
        buildPane();
    }

    private OutlineButton control(Component name, int x, int y, int width, Runnable action) {
        return control(name, x, y, width, ButtonStyle.STANDARD, action);
    }

    private OutlineButton control(Component name, int x, int y, int width, ButtonStyle style, Runnable action) {
        var button = new OutlineButton(name, x, y, width, style, action);
        addWidget(button);
        paneWidgets.add(button);
        return button;
    }

    private Component captureLabel() {
        if (captured.isEmpty()) return label("capture");
        if (captured.size() == 1 && captured.contains(Shortcut.ESCAPE)) return label("unbound");
        return Component.literal(String.join(" + ", captured.stream().map(ErbiumScreen::displayKey).toList()));
    }

    private boolean hasCapturedKeys() {
        return !captured.isEmpty() && !(captured.size() == 1 && captured.contains(Shortcut.ESCAPE));
    }

    boolean isCapturing() { return recording != null; }

    boolean capturesWheel() { return isCapturing() && !nativeCapture && !oneConfigCapture && !redirectTarget && captured.size() < 4; }

    boolean rightClickAtCursor(double rawX, double rawY, boolean shift) {
        if (isCapturing()) return false;
        var window = minecraft.getWindow();
        double x = rawX * window.getGuiScaledWidth() / window.getScreenWidth();
        double y = rawY * window.getGuiScaledHeight() / window.getScreenHeight();
        if (popupOpen()) {
            for (var widget : popupWidgets) {
                if (widget instanceof SearchField field && field.clearOnRightClick(x, y)) return true;
            }
            return false;
        }
        if (search.clearOnRightClick(x, y)
                || (profileSearch != null && profileSearch.clearOnRightClick(x, y))
                || (themeSearch != null && themeSearch.clearOnRightClick(x, y))) return true;
        if (x < sidebar) {
            if (y < BODY_TOP || y >= navBottom) return false;
            for (var widget : navWidgets) {
                if (widget instanceof SidebarButton button && rightClickCategoryIcon(button, button.section, x, y)) return true;
            }
            return false;
        }
        if (y < paneTop() || y >= paneBottom() || isInVisualDrawer(x, y)) return false;
        for (var widget : paneWidgets) {
            if (widget instanceof SectionHeaderButton header && rightClickCategoryIcon(header, header.section, x, y)) return true;
            if (widget instanceof SearchField field && field.clearOnRightClick(x, y)) return true;
            if (!shift && widget instanceof AdvancedSettingsButton button && button.onCycleMode != null
                    && button.active && button.isMouseOver(x, y)) {
                button.playDownSound(minecraft.getSoundManager());
                button.onCycleMode.accept(-1);
                return true;
            }
        }
        return false;
    }

    boolean captureInput(String key, int action) {
        if (!isCapturing()) return false;
        if (nativeCapture) return captureNativeInput(key, action);
        if (oneConfigCapture && (key.startsWith("key.mouse.scroll.") || key.startsWith("scancode."))) return true;
        if (action == InputConstants.PRESS) {
            if (key.equals(InputConstants.UNKNOWN.getName())) return true;
            held.add(key);
            captured.add(key);
            if (recordingButton != null) {
                Component capturedLabel = captureLabel();
                String targetRef = recording;
                if (targetRef != null && targetRef.startsWith("sub:")) {
                    int secondColon = targetRef.indexOf(':', 4);
                    if (secondColon > 0) targetRef = targetRef.substring(secondColon + 1);
                }
                final String lookupRef = targetRef;
                var row = allRows.stream().filter(candidate -> candidate.ref().equals(lookupRef)).findFirst();
                boolean hasKeys = hasCapturedKeys();
                if (recordingButton instanceof OutlineButton button) {
                    button.cycleHotbar = !redirectTarget && hasKeys && row.filter(ErbiumScreen::isToolbarActivator).isPresent();
                }
                recordingButton.setMessage(redirectTarget || row.isEmpty() ? capturedLabel
                    : bindingText(row.get(), capturedLabel.getString(), hasKeys));
            }
        } else if (action == InputConstants.RELEASE && !captured.isEmpty()) {
            held.remove(key);
            held.removeIf(k -> !client.isKeyPhysicallyDown(k));
            if (held.isEmpty()) finishCapture();
        }
        return true;
    }

    private boolean captureNativeInput(String key, int action) {
        if (action == InputConstants.RELEASE) {
            if (captured.contains(key)) finishCapture();
            return true;
        }
        if (action != InputConstants.PRESS || key.equals(InputConstants.UNKNOWN.getName())
                || key.startsWith("key.mouse.scroll.")) return true;
        // Forge can bind a single modifier or combine it with the first non-modifier key;
        // JEI Fabric supports combining multiple modifiers with a non-modifier key.
        if (NativeBindings.isModifierKey(nativeCaptureMapping, key)) {
            if (!NativeBindings.isFabricJei(nativeCaptureMapping)) {
                held.clear();
                captured.clear();
            }
            held.add(key);
            if (!captured.contains(key)) captured.add(key);
            if (recordingButton != null) recordingButton.setMessage(captureLabel());
        } else {
            if (key.equals(Shortcut.ESCAPE)) captured.clear();
            captured.add(key);
            finishCapture();
        }
        return true;
    }

    private void finishCapture() {
        String ref = recording;
        boolean output = redirectTarget;
        var keys = List.copyOf(captured);
        boolean cleared = keys.equals(List.of(Shortcut.ESCAPE));
        cancelCapture();
        if (ClientErbium.isProfileWheel(ref) && !cleared
                && !InputDispatcher.supportsWheelShortcut(new Shortcut(keys, Set.of()))) {
            showError(label("profiles.wheel.debug_key"));
            return;
        }
        if (ref.startsWith("ipnalt:")) {
            int sep = ref.indexOf(':', 7);
            if (sep > 7) {
                int index = Integer.parseInt(ref.substring(7, sep));
                String parentRef = ref.substring(sep + 1);
                allRows.stream().filter(r -> r.ref().equals(parentRef)).findFirst().ifPresent(parent -> {
                    int size = ipnAlternatives.getOrDefault(parentRef, List.of()).size();
                    if (cleared && index >= size) {
                        if (size == 0) expandedSubBindings.remove(parentRef);
                        rebuild(false);
                    } else {
                        if (cleared && size <= 1) expandedSubBindings.remove(parentRef);
                        update(() -> client.thirdParty.changeIpnAlternative(parent, index, cleared ? null : new Shortcut(keys, Set.of())));
                    }
                });
            }
            return;
        }
        if (ref.startsWith("sub:")) {
            int sep = ref.indexOf(':', 4);
            if (sep > 4) {
                int index = Integer.parseInt(ref.substring(4, sep));
                String parentRef = ref.substring(sep + 1);
                var subs = new ArrayList<>(client.subBindings(parentRef));
                if (index >= 0 && index < subs.size()) {
                    var old = subs.get(index);
                    subs.set(index, new ClientConfig.SubBinding(cleared ? null : new Shortcut(keys, Set.of()), old.gesture()));
                    update(() -> client.setSubBindings(parentRef, subs));
                }
            }
            return;
        }
        allRows.stream().filter(row -> row.ref().equals(ref)).findFirst().ifPresent(row -> {
            if (output) {
                String name = drafts.getOrDefault(ref, new Draft(row.name(), row.user().expression())).name();
                draft(row, name, cleared ? "" : new Shortcut(keys, Set.of()).toString());
                commitDrafts();
                rebuild();
            } else {
                boolean closeAfter = cleared && ref.equals(popupRef);
                update(() -> save(row, cleared ? null : new Shortcut(keys, Set.of()), false, false));
                if (closeAfter) closePopup();
            }
        });
    }

    void cancelCapture() {
        if (!isCapturing()) return;
        recording = null;
        nativeCapture = false;
        nativeCaptureMapping = null;
        oneConfigCapture = false;
        redirectTarget = false;
        held.clear();
        captured.clear();
        buildPane();
    }

    private void save(ClientErbium.Row row, Shortcut shortcut, boolean delete, boolean reset) throws IOException {
        save(row, shortcut, delete, reset, true);
    }

    private void save(ClientErbium.Row row, Shortcut shortcut, boolean delete, boolean reset, boolean includeSubs) throws IOException {
        if (remoteRow(row)) {
            client.remote().edit(remoteKey(row), shortcut, reset);
            if (reset) {
                if (includeSubs) {
                    client.restoreBindingExtras(row.ref());
                    if (client.subBindings(row.ref()).isEmpty()) expandedSubBindings.remove(row.ref());
                } else {
                    client.resetNativeAdvancedSettings(row);
                }
            }
            return;
        }
        Draft draft = drafts.getOrDefault(row.ref(), new Draft(row.name(), row.user() == null ? "" : row.user().expression()));
        try {
            client.save(row, draft.name(), row.category(), shortcut, draft.expression(), delete, reset, includeSubs);
        } catch (IOException | IllegalArgumentException e) {
            if (row.user() != null) failedRows.add(row.ref());
            throw e;
        }
        if (reset && includeSubs && client.subBindings(row.ref()).isEmpty()) expandedSubBindings.remove(row.ref());
        drafts.remove(row.ref());
        failedRows.remove(row.ref());
    }

    private boolean commitDrafts() {
        saveAfter = Long.MAX_VALUE;
        if (drafts.isEmpty()) return true;
        error = null;
        var source = allRows.isEmpty() ? client.rows() : allRows;
        for (var row : source) {
            if (!drafts.containsKey(row.ref())) continue;
            try {
                save(row, row.shortcut(), false, false);
                rowsDirty = true;
            } catch (IOException | IllegalArgumentException e) {
                failedRows.add(row.ref());
                if (error == null) showError(label("save_failed", e.getMessage()));
            }
        }
        return drafts.isEmpty();
    }

    private void update(Edit edit) { update(edit, true); }

    private void update(Edit edit, boolean refresh) {
        try {
            error = null;
            edit.apply();
            if (refresh) rebuild();
        } catch (IOException | IllegalArgumentException e) {
            showError(label("save_failed", e.getMessage()));
        }
    }

    private void openVanilla() {
        // Let the character event from Shift+P finish on this screen.
        vanillaControlsPending = true;
    }

    private void openVanillaNow() {
        if (commitDrafts()) {
            cancelCapture();
            Compats.flushAll();
            client.unlockAchievement(ErbiumAchievements.BACK_TO_PAST);
            client.openVanilla(vanilla != null ? vanilla : new KeyBindsScreen(this, minecraft.options));
        }
    }

    private int maxScroll() {
        int last = (page == Page.BINDINGS || page == Page.SERVER) && !sections.isEmpty() ? sections.get(sections.size() - 1).top() : 0;
        return Math.max(last, contentEnd - (paneBottom() - paneTop()));
    }

    private int maxNavScroll() {
        return Math.max(0, categories.size() * NAV_ROW - (navBottom - BODY_TOP));
    }

    private void showActiveCategory() {
        if ((page != Page.BINDINGS && page != Page.SERVER) || activeSection == null) return;
        for (int i = 0; i < categories.size(); i++) {
            if (!categories.get(i).id().equals(activeSection)) continue;
            int top = i * NAV_ROW;
            int bottom = top + NAV_ROW - (navBottom - BODY_TOP);
            double updated = clamp(Math.max(bottom, Math.min(top, navScroll)), maxNavScroll());
            if (updated != navScroll) {
                navScroll = updated;
                buildNav();
            }
            return;
        }
    }

    private static double clamp(double value, int max) { return Math.max(0, Math.min(max, value)); }

//? if mc >= 1.20.2
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (handleScroll(x, y, vertical)) return true;
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
//? else
//?~     @Override public boolean mouseScrolled(double x, double y, double vertical) {
//?~         if (handleScroll(x, y, vertical)) return true;
//?~         return super.mouseScrolled(x, y, vertical);
//?~     }
//? end

    private boolean handleScroll(double x, double y, double vertical) {
        if (iconPickerOpen() && vertical != 0) {
            if (wheelIconSearch.trim().isEmpty() && wheelIconNsOverflow
                    && y >= popupY + 28 && y <= popupY + 52) {
                int next = Math.max(0, Math.min(wheelIconNsMaxOffset, wheelIconNsOffset + (vertical > 0 ? -1 : 1)));
                if (next != wheelIconNsOffset) {
                    wheelIconNsOffset = next;
                    wheelIconSearchFocused = false;
                    buildPopup();
                }
                return true;
            }
            if (wheelIconTotalPages > 1) {
                wheelIconPage = Math.floorMod(wheelIconPage + (vertical > 0 ? -1 : 1), wheelIconTotalPages);
                wheelIconSearchFocused = false;
                buildPopup();
            }
            return true;
        }
        if (popupRow != null && wheelIconRow == null && !triggerDropdownOpen && popupRow.gesture().isWheel() && vertical != 0) {
            int count = ClientErbium.isProfileWheel(popupRow.ref())
                ? client.wheelProfileCards().size() : wheelGroupFor(popupRow).size();
            int pages = Math.max(1, (count + WheelOverlay.PAGE_SIZE - 1) / WheelOverlay.PAGE_SIZE);
            if (pages > 1) {
                unifiedWheelPage = Math.floorMod(unifiedWheelPage + (vertical > 0 ? -1 : 1), pages);
                buildPopup();
            }
            return true;
        }
        if (popupOpen()) return true;
        if (visualKeyboardOpen && conflictJumpWidget != null && visualKeyTargets.containsKey(conflictJumpWidget)
                && client.isScreenShortcutHeld(ClientErbium.SCREEN_JUMP_CONFLICT)) {
            var targets = visualKeyTargets.get(conflictJumpWidget);
            if (targets != null && !targets.isEmpty()) {
                int step = vertical < 0 ? 1 : -1;
                conflictJumpIndex = Math.floorMod(conflictJumpIndex + step, targets.size());
                return true;
            }
        }
        if (isInVisualDrawer(x, y)) return true;
        if (conflictJumpWidget != null && client.isScreenShortcutHeld(ClientErbium.SCREEN_JUMP_CONFLICT)) {
            var targets = conflictTargets.get(conflictJumpWidget);
            if (targets != null && !targets.isEmpty()) {
                int step = vertical < 0 ? 1 : -1;
                conflictJumpIndex = Math.floorMod(conflictJumpIndex + step, targets.size());
                return true;
            }
        }
        if (x < sidebar && y >= BODY_TOP && y < navBottom) {
            if (navWheel.offer(navScroll, vertical, 32, maxNavScroll())) return true;
            navScroll = clamp(navScroll - vertical * 32, maxNavScroll());
            buildNav();
            return true;
        }
        if (x >= sidebar && y >= paneTop() && y < paneBottom() && !isCapturing()) {
            if (paneWheel.offer(scroll, vertical, 42, maxScroll())) return true;
            scroll = clamp(scroll - vertical * 42, maxScroll());
            buildPane();
            showActiveCategory();
            return true;
        }
        return false;
    }

//? if mc >= 1.21.9
    private boolean startScrollbarDrag(MouseButtonEvent event) {
        return startScrollbarDrag(event.x(), event.y(), event.button());
    }
//? end

    private int scrollbarWidth() { return client.thickScrollbars() ? 7 : 2; }

    private int scrollbarLeft(boolean nav) {
        return (nav ? sidebar - 2 : width - 3) - scrollbarWidth();
    }

    private boolean startScrollbarDrag(double mouseX, double mouseY, int button) {
        if (isCapturing() || mouseY < BODY_TOP
            || !InputConstants.Type.MOUSE.getOrCreate(button).getName().equals("key.mouse.left")) return false;
        boolean nav = mouseX >= scrollbarLeft(true) - 2 && mouseX < sidebar && mouseY < navBottom;
        boolean pane = mouseX >= scrollbarLeft(false) - 2 && mouseY >= paneTop() && mouseY < paneBottom();
        if (!nav && !pane) return false;
        int max = nav ? maxNavScroll() : maxScroll();
        int topEdge = nav ? BODY_TOP : paneTop();
        int height = nav ? navBottom - BODY_TOP : paneBottom() - paneTop();
        if (max <= 0 || height <= 10) return false;
        paneWheel.cancel();
        navWheel.cancel();
        int thumb = thumbHeight(height, max);
        double top = topEdge + (height - thumb) * (nav ? navScroll : scroll) / max;
        boolean onThumb = mouseY >= top && mouseY < top + thumb;
        if (client.thickScrollbars() && !onThumb) {
            double step = mouseY < top ? -height : height;
            if (nav) {
                navScroll = clamp(navScroll + step, max);
                buildNav();
            } else {
                scroll = clamp(scroll + step, max);
                buildPane();
                showActiveCategory();
            }
            return true;
        }
        thumbOffset = onThumb ? mouseY - top : thumb / 2.0;
        draggingNav = nav;
        draggingPane = pane;
        dragScrollbar(mouseY);
        return true;
    }

    private void dragScrollbar(double y) {
        int max = draggingNav ? maxNavScroll() : maxScroll();
        int topEdge = draggingNav ? BODY_TOP : paneTop();
        int height = draggingNav ? navBottom - BODY_TOP : paneBottom() - paneTop();
        int travel = height - thumbHeight(height, max);
        if (travel <= 0) return;
        double position = clamp((y - topEdge - thumbOffset) * max / travel, max);
        if (draggingNav) {
            navScroll = position;
            buildNav();
        } else {
            scroll = position;
            buildPane();
            showActiveCategory();
        }
    }

    private boolean handleProfileDrag(double mx, double my) {
        if (dragCandidateProfileId == null && draggingProfileId == null) return false;
        dragMouseX = mx;
        dragMouseY = my;
        if (draggingProfileId == null && Math.hypot(mx - dragStartX, my - dragStartY) >= 5.0) {
            draggingProfileId = dragCandidateProfileId;
        }
        if (draggingProfileId != null && dragColumns > 0 && dragCardW > 0 && profileCards.size() > 2) {
            int stepX = dragCardW + PROFILE_CARD_GAP;
            int stepY = PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP;
            int col = Math.max(0, Math.min(dragColumns - 1, (int) Math.floor((mx - dragGridLeft) / stepX)));
            int row = Math.max(0, (int) Math.floor((my - dragGridTop) / stepY));
            int idx = row * dragColumns + col;
            dragTargetIndex = Math.max(2, Math.min(profileCards.size() - 1, idx));
        }
        return true;
    }

    private boolean finishProfileDrag() {
        if (draggingProfileId != null) {
            String movedId = draggingProfileId;
            int targetIdx = dragTargetIndex;
            draggingProfileId = null;
            dragCandidateProfileId = null;
            dragTargetIndex = -1;
            pressedProfile = null;
            if (profileCards.size() > 2 && targetIdx >= 2) {
                List<String> customIds = new ArrayList<>();
                for (int i = 2; i < profileCards.size(); i++) customIds.add(profileCards.get(i).id());
                int from = customIds.indexOf(movedId);
                int to = Math.max(0, Math.min(customIds.size() - 1, targetIdx - 2));
                if (from >= 0 && from != to) {
                    customIds.remove(from);
                    customIds.add(to, movedId);
                    try {
                        client.profiles.saveOrder(customIds);
                        syncAfterProfileEdit();
                    } catch (IOException | IllegalArgumentException err) {
                        showError(label("save_failed", err.getMessage()));
                    }
                }
            }
            return true;
        }
        if (dragCandidateProfileId != null) {
            String clickedId = dragCandidateProfileId;
            dragCandidateProfileId = null;
            dragTargetIndex = -1;
            pressedProfile = null;
            profileCards.stream().filter(c -> c.id().equals(clickedId)).findFirst().ifPresent(this::switchProfile);
            return true;
        }
        return false;
    }

//? if mc >= 26
    private void renderDraggedProfileCard(GuiGraphicsExtractor g) {
//? else
//?~     private void renderDraggedProfileCard(GuiGraphics g) {
//? end
        if (draggingProfileId == null || !onProfilesPage() || popupOpen()) return;
        ProfileLibrary.Card card = profileCards.stream().filter(c -> c.id().equals(draggingProfileId)).findFirst().orElse(null);
        if (card == null) return;
        int w = Math.max(80, dragCardW);
        int h = PROFILE_CARD_HEIGHT;
        int x = (int) Math.round(dragMouseX) - w / 2;
        int y = (int) Math.round(dragMouseY) - h / 2;
        int r = x + w, b = y + h;
        g.fill(x, y, r, b, (SIDEBAR_SURFACE & 0x00ffffff) | 0xe8000000);
        g.fill(x, y, r, y + 1, ACCENT);
        g.fill(x, b - 1, r, b, ACCENT);
        g.fill(x, y + 1, x + 1, b - 1, ACCENT);
        g.fill(r - 1, y + 1, r, b - 1, ACCENT);
        boolean showIcon = hasProfileIcon(card);
        if (showIcon) drawProfileIcon(g, card, x + 7, y + 8, ProfileIcon.State.HOVERED);
        int textX = showIcon ? x + 29 : x + 7;
        int nameW = Math.max(8, w - (showIcon ? 36 : 14));
//? if mc >= 26
        g.text(font, fitText(Component.literal(card.name()), nameW), textX, y + 10, ACCENT, TEXT_SHADOW);
        g.text(font, fitText(profileNote(card), w - 14), x + 7, y + 29, MUTED, TEXT_SHADOW);
//? else
//?~         g.drawString(font, fitText(Component.literal(card.name()), nameW), textX, y + 10, ACCENT, TEXT_SHADOW);
//?~         g.drawString(font, fitText(profileNote(card), w - 14), x + 7, y + 29, MUTED, TEXT_SHADOW);
//? end
    }

    private boolean handleThemeDrag(double mx, double my) {
        if (dragCandidateThemeId == null && draggingThemeId == null) return false;
        themeDragMouseX = mx;
        themeDragMouseY = my;
        if (draggingThemeId == null && Math.hypot(mx - themeDragStartX, my - themeDragStartY) >= 5.0) {
            draggingThemeId = dragCandidateThemeId;
        }
        List<ErbiumTheme> shown = visibleThemes();
        if (draggingThemeId != null && themeDragColumns > 0 && themeDragCardW > 0 && shown.size() > 1) {
            int stepX = themeDragCardW + PROFILE_CARD_GAP;
            int stepY = PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP;
            int col = Math.max(0, Math.min(themeDragColumns - 1, (int) Math.floor((mx - themeDragGridLeft) / stepX)));
            int row = Math.max(0, (int) Math.floor((my - themeDragGridTop) / stepY));
            int idx = row * themeDragColumns + col;
            themeDragTargetIndex = Math.max(0, Math.min(shown.size() - 1, idx));
        }
        return true;
    }

    private boolean finishThemeDrag() {
        if (draggingThemeId != null) {
            String movedId = draggingThemeId;
            int targetIdx = themeDragTargetIndex;
            draggingThemeId = null;
            dragCandidateThemeId = null;
            themeDragTargetIndex = -1;
            List<ErbiumTheme> ordered = client.orderedUnlockedThemes();
            if (ordered.size() > 1 && targetIdx >= 0) {
                List<String> ids = new ArrayList<>();
                for (ErbiumTheme t : ordered) ids.add(t.id());
                int from = ids.indexOf(movedId);
                int to = Math.max(0, Math.min(ids.size() - 1, targetIdx));
                if (from >= 0 && from != to) {
                    ids.remove(from);
                    ids.add(to, movedId);
                    update(() -> client.saveThemeOrder(ids));
                }
            }
            return true;
        }
        if (dragCandidateThemeId != null) {
            String clickedId = dragCandidateThemeId;
            dragCandidateThemeId = null;
            themeDragTargetIndex = -1;
            if (!ACTIVE_THEME.id().equals(clickedId)) {
                update(() -> {
                    client.selectTheme(clickedId);
                    applyThemeColors();
                });
            }
            return true;
        }
        return false;
    }

//? if mc >= 26
    private void renderDraggedThemeCard(GuiGraphicsExtractor g) {
//? else
//?~     private void renderDraggedThemeCard(GuiGraphics g) {
//? end
        if (draggingThemeId == null || !onThemesPage() || popupOpen()) return;
        ErbiumTheme theme = ErbiumThemes.byId(draggingThemeId);
        if (theme == null) return;
        int w = Math.max(80, themeDragCardW);
        int h = PROFILE_CARD_HEIGHT;
        int x = (int) Math.round(themeDragMouseX - w / 2.0);
        int y = (int) Math.round(themeDragMouseY - h / 2.0);
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);
        g.fill(x, y, x + w, y + h, (ACTIVE_FILL & 0x00ffffff) | 0xd8000000);
        g.fill(x, y, x + w, y + 1, ACCENT);
        g.fill(x, y + h - 1, x + w, y + h, ACCENT);
        g.fill(x, y + 1, x + 1, y + h - 1, ACCENT);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, ACCENT);
        ErbiumToast.drawThemeSwatchIcon(g, theme.previewColors(), x + 8, y + 10);
        int textX = x + 30;
        int nameW = Math.max(16, w - 38);
//? if mc >= 26
        g.text(font, fitText(theme.displayName(), nameW), textX, y + 12, ACCENT, TEXT_SHADOW);
        g.text(font, fitText(label(theme.unlockHintKey()), w - 16), x + 8, y + 34, MUTED, TEXT_SHADOW);
//? else
//?~         g.drawString(font, fitText(theme.displayName(), nameW), textX, y + 12, ACCENT, TEXT_SHADOW);
//?~         g.drawString(font, fitText(label(theme.unlockHintKey()), w - 16), x + 8, y + 34, MUTED, TEXT_SHADOW);
//? end
    }

//? if mc >= 1.21.9
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (handleProfileDrag(event.x(), event.y())) return true;
        if (handleThemeDrag(event.x(), event.y())) return true;
        if (!draggingNav && !draggingPane) return super.mouseDragged(event, dx, dy);
        dragScrollbar(event.y());
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (finishProfileDrag()) return true;
        if (finishThemeDrag()) return true;
        pressedProfile = null;
        if (!draggingNav && !draggingPane) return super.mouseReleased(event);
        long now = System.currentTimeMillis();
        if (draggingNav) lastNavScrollAt = Math.max(lastNavScrollAt, now - 500L);
        if (draggingPane) lastPaneScrollAt = Math.max(lastPaneScrollAt, now - 500L);
        draggingNav = draggingPane = false;
        return true;
    }

//? else
//?~     @Override public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
//?~         if (handleProfileDrag(mouseX, mouseY)) return true;
//?~         if (handleThemeDrag(mouseX, mouseY)) return true;
//?~         if (!draggingNav && !draggingPane) return super.mouseDragged(mouseX, mouseY, button, dx, dy);
//?~         dragScrollbar(mouseY);
//?~         return true;
//?~     }
//?~
//?~     @Override public boolean mouseReleased(double mouseX, double mouseY, int button) {
//?~         if (finishProfileDrag()) return true;
//?~         if (finishThemeDrag()) return true;
//?~         pressedProfile = null;
//?~         if (!draggingNav && !draggingPane) return super.mouseReleased(mouseX, mouseY, button);
//?~         long now = System.currentTimeMillis();
//?~         if (draggingNav) lastNavScrollAt = Math.max(lastNavScrollAt, now - 500L);
//?~         if (draggingPane) lastPaneScrollAt = Math.max(lastPaneScrollAt, now - 500L);
//?~         draggingNav = draggingPane = false;
//?~         return true;
//?~     }
//? end

    private int updateStarX() {
        return TITLE_X + font.width(versionText) + 4;
    }

    private boolean debugClick(double mouseX, double mouseY, int button, boolean titleModifiers) {
        if (serverReview || !"key.mouse.left".equals(InputConstants.Type.MOUSE.getOrCreate(button).getName())) {
            debugClicks = titleDebugClicks = 0;
            return false;
        }
        long now = System.nanoTime();
        if (UpdateCheck.available() && !versionText.isBlank() && mouseX >= TITLE_X - 1
                && mouseX < updateStarX() + 8 && mouseY >= VERSION_Y - 4
                && mouseY < VERSION_Y + font.lineHeight + 2) {
            debugClicks = 0;
            UpdateCheck.reopen();
            return true;
        }
        if (titleModifiers && settingsButton.isMouseOver(mouseX, mouseY)) {
            debugClicks = 0;
            if (titleDebugClicks == 0 || now - titleDebugClickStart > TimeUnit.SECONDS.toNanos(10)) {
                titleDebugClicks = 0;
                titleDebugClickStart = now;
            }
            if (++titleDebugClicks == 10) openDebugPage();
            return true;
        }
        titleDebugClicks = 0;
        if (versionText.isBlank()
                || mouseX < TITLE_X - 1 || mouseX >= Math.min(sidebar, TITLE_X + font.width(versionText) + 2)
                || mouseY < VERSION_Y - 2 || mouseY >= VERSION_Y + font.lineHeight + 2) {
            debugClicks = 0;
            return false;
        }
//? if mc >= 26.4
//?~         minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
//?~             net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
//? else
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
//? end
        if (debugClicks > 0 && now - lastDebugClick >= TimeUnit.SECONDS.toNanos(1)) debugClicks = 0;
        lastDebugClick = now;
        if (++debugClicks == 7) {
            client.unlockAchievement(ErbiumAchievements.ANDROID_DEV);
            openDebugPage();
        }
        return true;
    }

    private void openDebugPage() {
        debugClicks = titleDebugClicks = 0;
        openPage(Page.DEBUG);
    }

//? if mc >= 1.21.9
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (popupOpen()) {
            if (themeDrawerTarget != null && isInThemeDrawerTab(event.x(), event.y())) {
                playUiClick();
                themeDrawerRight = !themeDrawerRight;
                themeDrawerOpenDropdown = null;
                setFocused(null);
                buildPopup();
                return true;
            }
            if (event.x() < popupX || event.x() >= popupX + popupW || event.y() < popupY || event.y() >= popupY + popupH) {
                setFocused(null);
                if (themeDrawerTarget != null && themeDrawerOpenDropdown != null) {
                    themeDrawerOpenDropdown = null;
                    buildPopup();
                    return true;
                }
                dismissPopup();
                return true;
            }
            if (themeDrawerTarget != null && themeDrawerOpenDropdown != null
                    && (event.x() < themeDropX || event.x() >= themeDropX + themeDropW
                        || event.y() < themeDropY || event.y() >= themeDropY + themeDropH)) {
                themeDrawerOpenDropdown = null;
                setFocused(null);
                buildPopup();
                return true;
            }
            if (triggerDropdownOpen && (event.x() < triggerMenuX || event.x() >= triggerMenuX + triggerMenuW
                    || event.y() < triggerMenuY || event.y() >= triggerMenuY + triggerMenuH)) {
                triggerDropdownOpen = false;
                setFocused(null);
                buildPopup();
                return true;
            }
            if (contextDropdownOpen && (event.x() < contextMenuX || event.x() >= contextMenuX + contextMenuW
                    || event.y() < contextMenuY || event.y() >= contextMenuY + contextMenuH)) {
                contextDropdownOpen = false;
                setFocused(null);
                buildPopup();
                return true;
            }
            var snapshot = List.copyOf(popupWidgets);
            for (int i = snapshot.size() - 1; i >= 0; i--) {
                var widget = snapshot.get(i);
                if (widget.mouseClicked(event, doubleClick)) {
                    if (popupWidgets.contains(widget)) {
                        setFocused(widget);
                        setDragging(true);
                    } else {
                        setFocused(null);
                    }
                    return true;
                }
            }
            setFocused(null);
            return true;
        }
        if (handleConflictJumpClick(event.x(), event.y(), event.button())) return true;
        boolean titleModifiers = event.hasControlDown() && event.hasAltDown() && event.hasShiftDown();
        if (debugClick(event.x(), event.y(), event.button(), titleModifiers) || startScrollbarDrag(event)) return true;
        if (aboutButton.mouseClicked(event, doubleClick)) {
            setFocused(aboutButton);
            return true;
        }
        if (logoButton.mouseClicked(event, doubleClick)) {
            setFocused(logoButton);
            return true;
        }
        if (settingsButton.mouseClicked(event, doubleClick)) {
            setFocused(settingsButton);
            return true;
        }
        if (event.x() < sidebar) {
            if (event.y() < BODY_TOP) return true;
            boolean categoriesHit = event.y() < navBottom;
            if (!categoriesHit && event.y() < navBottom + 5) return true;
            return clickWidget(event, doubleClick, navWidgets, categoriesHit ? BODY_TOP - NAV_ROW : navBottom + 5,
                categoriesHit ? navBottom : height);
        }
        if (onProfilesPage()) {
            if (profileSearch != null && profileSearch.mouseClicked(event, doubleClick)) {
                setFocused(profileSearch);
                setDragging(true);
                return true;
            }
            if (profileFooterButtons.stream().anyMatch(button -> button.mouseClicked(event, doubleClick))) return true;
        }
        if (onThemesPage()) {
            if (themeSearch != null && themeSearch.mouseClicked(event, doubleClick)) {
                setFocused(themeSearch);
                setDragging(true);
                return true;
            }
            if (themeLocateButton != null && themeLocateButton.mouseClicked(event, doubleClick)) return true;
        }
        if (event.y() >= BODY_TOP) {
            if (isInVisualDrawer(event.x(), event.y())) {
                for (var widget : List.copyOf(visualWidgets)) {
                    if (widget.active && widget.mouseClicked(event, doubleClick)) {
                        if (visualWidgets.contains(widget)) setFocused(widget);
                        return true;
                    }
                }
                return true;
            }
            if (page == Page.SETTINGS && event.y() < paneTop()) {
                return clickWidget(event, doubleClick, settingsTabWidgets, contentTop(), paneTop());
            }
            if (event.y() >= paneBottom()) return true;
            return clickWidget(event, doubleClick, paneWidgets, paneTop() - 40, paneBottom());
        }
        if (leaveServer != null && leaveServer.mouseClicked(event, doubleClick)) return true;
        if (search.mouseClicked(event, doubleClick)) {
            setFocused(search);
            setDragging(true);
            return true;
        }
        if (visualKeyboardButton.mouseClicked(event, doubleClick)) {
            setFocused(visualKeyboardButton);
            return true;
        }
        if (sortButton.mouseClicked(event, doubleClick)) {
            setFocused(sortButton);
            return true;
        }
        if (conflictFilter.mouseClicked(event, doubleClick)) {
            setFocused(conflictFilter);
            return true;
        }
        if (done.mouseClicked(event, doubleClick)) return true;
        setFocused(null);
        return true;
    }

    private boolean clickWidget(MouseButtonEvent event, boolean doubleClick, List<AbstractWidget> widgets,
                                int top, int bottom) {
        for (var widget : List.copyOf(widgets)) {
            if (!widget.active || widget.getY() < top || widget.getY() >= bottom || !widget.mouseClicked(event, doubleClick)) continue;
            if (widgets.contains(widget)) {
                setFocused(widget);
                setDragging(true);
            } else if (getFocused() == search) {
                setFocused(null);
            }
            return true;
        }
        setFocused(null);
        return true;
    }
//? else
//?~     @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
//?~         long now = System.nanoTime();
//?~         lastClickDouble = button == 0 && now - lastClickAt < TimeUnit.MILLISECONDS.toNanos(250)
//?~             && Math.abs(mouseX - lastClickX) < 4 && Math.abs(mouseY - lastClickY) < 4;
//?~         lastClickAt = lastClickDouble ? 0 : now;
//?~         lastClickX = mouseX;
//?~         lastClickY = mouseY;
//?~         if (popupOpen()) {
//?~             if (themeDrawerTarget != null && isInThemeDrawerTab(mouseX, mouseY)) {
//?~                 playUiClick();
//?~                 themeDrawerRight = !themeDrawerRight;
//?~                 themeDrawerOpenDropdown = null;
//?~                 setFocused(null);
//?~                 buildPopup();
//?~                 return true;
//?~             }
//?~             if (mouseX < popupX || mouseX >= popupX + popupW || mouseY < popupY || mouseY >= popupY + popupH) {
//?~                 setFocused(null);
//?~                 if (themeDrawerTarget != null && themeDrawerOpenDropdown != null) {
//?~                     themeDrawerOpenDropdown = null;
//?~                     buildPopup();
//?~                     return true;
//?~                 }
//?~                 dismissPopup();
//?~                 return true;
//?~             }
//?~             if (themeDrawerTarget != null && themeDrawerOpenDropdown != null
//?~                     && (mouseX < themeDropX || mouseX >= themeDropX + themeDropW
//?~                         || mouseY < themeDropY || mouseY >= themeDropY + themeDropH)) {
//?~                 themeDrawerOpenDropdown = null;
//?~                 setFocused(null);
//?~                 buildPopup();
//?~                 return true;
//?~             }
//?~             if (triggerDropdownOpen && (mouseX < triggerMenuX || mouseX >= triggerMenuX + triggerMenuW
//?~                     || mouseY < triggerMenuY || mouseY >= triggerMenuY + triggerMenuH)) {
//?~                 triggerDropdownOpen = false;
//?~                 setFocused(null);
//?~                 buildPopup();
//?~                 return true;
//?~             }
//?~             if (contextDropdownOpen && (mouseX < contextMenuX || mouseX >= contextMenuX + contextMenuW
//?~                     || mouseY < contextMenuY || mouseY >= contextMenuY + contextMenuH)) {
//?~                 contextDropdownOpen = false;
//?~                 setFocused(null);
//?~                 buildPopup();
//?~                 return true;
//?~             }
//?~             var snapshot = List.copyOf(popupWidgets);
//?~             for (int i = snapshot.size() - 1; i >= 0; i--) {
//?~                 var widget = snapshot.get(i);
//?~                 if (widget.mouseClicked(mouseX, mouseY, button)) {
//?~                     if (popupWidgets.contains(widget)) {
//?~                         setFocused(widget);
//?~                         setDragging(true);
//?~                     } else {
//?~                         setFocused(null);
//?~                     }
//?~                     return true;
//?~                 }
//?~             }
//?~             setFocused(null);
//?~             return true;
//?~         }
//?~         if (handleConflictJumpClick(mouseX, mouseY, button)) return true;
//?~         boolean titleModifiers = Screen.hasControlDown() && Screen.hasAltDown() && Screen.hasShiftDown();
//?~         if (debugClick(mouseX, mouseY, button, titleModifiers) || startScrollbarDrag(mouseX, mouseY, button)) return true;
//?~         if (aboutButton.mouseClicked(mouseX, mouseY, button)) {
//?~             setFocused(aboutButton);
//?~             return true;
//?~         }
//?~         if (logoButton.mouseClicked(mouseX, mouseY, button)) {
//?~             setFocused(logoButton);
//?~             return true;
//?~         }
//?~         if (settingsButton.mouseClicked(mouseX, mouseY, button)) {
//?~             setFocused(settingsButton);
//?~             return true;
//?~         }
//?~         if (mouseX < sidebar) {
//?~             if (mouseY < BODY_TOP) return true;
//?~             boolean categoriesHit = mouseY < navBottom;
//?~             if (!categoriesHit && mouseY < navBottom + 5) return true;
//?~             return clickWidget(mouseX, mouseY, button, navWidgets, categoriesHit ? BODY_TOP - NAV_ROW : navBottom + 5,
//?~                 categoriesHit ? navBottom : height);
//?~         }
//?~         if (onProfilesPage()) {
//?~             if (profileSearch != null && profileSearch.mouseClicked(mouseX, mouseY, button)) {
//?~                 setFocused(profileSearch);
//?~                 setDragging(true);
//?~                 return true;
//?~             }
//?~             if (profileFooterButtons.stream().anyMatch(control -> control.mouseClicked(mouseX, mouseY, button))) return true;
//?~         }
//?~         if (onThemesPage()) {
//?~             if (themeSearch != null && themeSearch.mouseClicked(mouseX, mouseY, button)) {
//?~                 setFocused(themeSearch);
//?~                 setDragging(true);
//?~                 return true;
//?~             }
//?~             if (themeLocateButton != null && themeLocateButton.mouseClicked(mouseX, mouseY, button)) return true;
//?~         }
//?~         if (mouseY >= BODY_TOP) {
//?~             if (isInVisualDrawer(mouseX, mouseY)) {
//?~                 for (var widget : List.copyOf(visualWidgets)) {
//?~                     if (widget.active && widget.mouseClicked(mouseX, mouseY, button)) {
//?~                         if (visualWidgets.contains(widget)) setFocused(widget);
//?~                         return true;
//?~                     }
//?~                 }
//?~                 return true;
//?~             }
//?~             if (page == Page.SETTINGS && mouseY < paneTop()) {
//?~                 return clickWidget(mouseX, mouseY, button, settingsTabWidgets, contentTop(), paneTop());
//?~             }
//?~             if (mouseY >= paneBottom()) return true;
//?~             return clickWidget(mouseX, mouseY, button, paneWidgets, paneTop() - 40, paneBottom());
//?~         }
//?~         if (leaveServer != null && leaveServer.mouseClicked(mouseX, mouseY, button)) return true;
//?~         if (search.mouseClicked(mouseX, mouseY, button)) {
//?~             setFocused(search);
//?~             setDragging(true);
//?~             return true;
//?~         }
//?~         if (visualKeyboardButton.mouseClicked(mouseX, mouseY, button)) {
//?~             setFocused(visualKeyboardButton);
//?~             return true;
//?~         }
//?~         if (sortButton.mouseClicked(mouseX, mouseY, button)) {
//?~             setFocused(sortButton);
//?~             return true;
//?~         }
//?~         if (conflictFilter.mouseClicked(mouseX, mouseY, button)) {
//?~             setFocused(conflictFilter);
//?~             return true;
//?~         }
//?~         if (done.mouseClicked(mouseX, mouseY, button)) return true;
//?~         setFocused(null);
//?~         return true;
//?~     }
//?~
//?~     private boolean clickWidget(double mouseX, double mouseY, int button, List<AbstractWidget> widgets,
//?~                                 int top, int bottom) {
//?~         for (var widget : List.copyOf(widgets)) {
//?~             if (!widget.active || widget.getY() < top || widget.getY() >= bottom || !widget.mouseClicked(mouseX, mouseY, button)) continue;
//?~             if (widgets.contains(widget)) {
//?~                 setFocused(widget);
//?~                 setDragging(true);
//?~             } else if (getFocused() == search) {
//?~                 setFocused(null);
//?~             }
//?~             return true;
//?~         }
//?~         setFocused(null);
//?~         return true;
//?~     }
//? end

    private void stepCategory(int delta) {
        if ((page != Page.BINDINGS && page != Page.SERVER) || categories.isEmpty()) return;
        int current = 0;
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).id().equals(activeSection)) {
                current = i;
                break;
            }
        }
        int nextIdx = Math.max(0, Math.min(categories.size() - 1, current + delta));
        if (nextIdx == current) return;
        var target = categories.get(nextIdx);
        commitDrafts();
        cancelCapture();
        collapseAutoExpanded(target.id());
        if (target.collapsed()) {
            collapsedCategories.put(target.id(), false);
            if (target.defaultCollapsed()) autoExpandedCategory = target.id();
        }
        rebuild(false);
        for (var updated : sections) {
            if (updated.id().equals(target.id())) {
                scroll = clamp(updated.top(), maxScroll());
                buildPane();
                showActiveCategory();
                break;
            }
        }
    }

//? if mc >= 1.21.9
    @Override public boolean keyPressed(KeyEvent input) {
        if (isCapturing()) return true;
        String key = InputConstants.getKey(input).getName();
        if (confirmation != null) return confirmationKey(key);
        if (profilePrompt != null && key.equals("key.keyboard.enter")) {
            submitProfilePrompt();
            return true;
        }
        if (namingProfile != null && getFocused() instanceof EditBox && key.equals("key.keyboard.enter")) {
            setFocused(null);
            return true;
        }
        if (popupOpen()) {
            if (key.equals(Shortcut.ESCAPE)) {
                dismissPopup();
                return true;
            }
            return super.keyPressed(input);
        }
        if (visualKeyboardOpen && key.equals(Shortcut.ESCAPE) && !(getFocused() instanceof EditBox)) {
            closeVisualKeyboard();
            return true;
        }
        if (client.matchesScreenShortcut(ClientErbium.SCREEN_UNFOCUS_SEARCH, key, input)) {
            if (getFocused() == search || getFocused() == profileSearch) {
                setFocused(null);
                return true;
            }
        }
        boolean typingText = getFocused() instanceof EditBox box && box.canConsumeInput();
        if (!(getFocused() instanceof CustomName name && name.editing)) {
            if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_FOCUS_SEARCH))
                    && client.matchesScreenShortcut(ClientErbium.SCREEN_FOCUS_SEARCH, key, input)) {
                setFocused(onProfilesPage() && profileSearch != null ? profileSearch : search);
                return true;
            }
            if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_PREV_CATEGORY))
                    && client.matchesScreenShortcut(ClientErbium.SCREEN_PREV_CATEGORY, key, input)) {
                stepCategory(-1);
                return true;
            }
            if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_NEXT_CATEGORY))
                    && client.matchesScreenShortcut(ClientErbium.SCREEN_NEXT_CATEGORY, key, input)) {
                stepCategory(1);
                return true;
            }
            if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_SCROLL_TOP))
                    && client.matchesScreenShortcut(ClientErbium.SCREEN_SCROLL_TOP, key, input)) {
                scroll = 0;
                navScroll = 0;
                buildPane();
                buildNav();
                return true;
            }
        }
        if (!serverReview && input.hasShiftDown() && key.equals("key.keyboard.p") && !typingText) {
            openVanilla();
            return true;
        }
        if (getFocused() instanceof EditBox field && field != search && field != profileSearch && key.equals("key.keyboard.enter")) {
            if (commitDrafts()) rebuild();
            return true;
        }
        return super.keyPressed(input);
    }
//? else
//?~     @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//?~         if (isCapturing()) return true;
//?~         String key = InputConstants.getKey(keyCode, scanCode).getName();
//?~         if (confirmation != null) return confirmationKey(key);
//?~         if (profilePrompt != null && key.equals("key.keyboard.enter")) {
//?~             submitProfilePrompt();
//?~             return true;
//?~         }
//?~         if (namingProfile != null && getFocused() instanceof EditBox && key.equals("key.keyboard.enter")) {
//?~             setFocused(null);
//?~             return true;
//?~         }
//?~         if (popupOpen()) {
//?~             if (key.equals(Shortcut.ESCAPE)) {
//?~                 dismissPopup();
//?~                 return true;
//?~             }
//?~             return super.keyPressed(keyCode, scanCode, modifiers);
//?~         }
//?~         if (visualKeyboardOpen && key.equals(Shortcut.ESCAPE) && !(getFocused() instanceof EditBox)) {
//?~             closeVisualKeyboard();
//?~             return true;
//?~         }
//?~         if (client.matchesScreenShortcut(ClientErbium.SCREEN_UNFOCUS_SEARCH, key, modifiers)) {
//?~             if (getFocused() == search || getFocused() == profileSearch) {
//?~                 setFocused(null);
//?~                 return true;
//?~             }
//?~         }
//?~         boolean typingText = getFocused() instanceof EditBox box && box.canConsumeInput();
//?~         if (!(getFocused() instanceof CustomName name && name.editing)) {
//?~             if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_FOCUS_SEARCH))
//?~                     && client.matchesScreenShortcut(ClientErbium.SCREEN_FOCUS_SEARCH, key, modifiers)) {
//?~                 setFocused(onProfilesPage() && profileSearch != null ? profileSearch : search);
//?~                 return true;
//?~             }
//?~             if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_PREV_CATEGORY))
//?~                     && client.matchesScreenShortcut(ClientErbium.SCREEN_PREV_CATEGORY, key, modifiers)) {
//?~                 stepCategory(-1);
//?~                 return true;
//?~             }
//?~             if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_NEXT_CATEGORY))
//?~                     && client.matchesScreenShortcut(ClientErbium.SCREEN_NEXT_CATEGORY, key, modifiers)) {
//?~                 stepCategory(1);
//?~                 return true;
//?~             }
//?~             if ((!typingText || client.screenShortcutSafeWhileTyping(ClientErbium.SCREEN_SCROLL_TOP))
//?~                     && client.matchesScreenShortcut(ClientErbium.SCREEN_SCROLL_TOP, key, modifiers)) {
//?~                 scroll = 0;
//?~                 navScroll = 0;
//?~                 buildPane();
//?~                 buildNav();
//?~                 return true;
//?~             }
//?~         }
//?~         if (!serverReview && Screen.hasShiftDown() && key.equals("key.keyboard.p") && !typingText) {
//?~             openVanilla();
//?~             return true;
//?~         }
//?~         if (getFocused() instanceof EditBox field && field != search && field != profileSearch && key.equals("key.keyboard.enter")) {
//?~             if (commitDrafts()) rebuild();
//?~             return true;
//?~         }
//?~         return super.keyPressed(keyCode, scanCode, modifiers);
//?~     }
//? end

//? if mc >= 26
//? if mc >= 26.4
//?~     private static void extractWidget26(AbstractWidget widget, GuiGraphicsExtractor g, int x, int y, float delta) {
//?~         if (x < 0 || y < 0) g.extractWithoutMouse(() -> widget.extractRenderState(g));
//?~         else widget.extractRenderState(g);
//?~     }
//?~
//?~     @Override public void extractBackground(GuiGraphicsExtractor graphics) {
//?~         if (minecraft.level == null) extractPanorama(graphics);
//?~         extractBlurredBackground(graphics);
//?~     }
//? else
    private static void extractWidget26(AbstractWidget widget, GuiGraphicsExtractor g, int x, int y, float delta) {
        widget.extractRenderState(g, x, y, delta);
    }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) extractPanorama(graphics, delta);
        extractBlurredBackground(graphics);
    }
//? end
//? elif mc >= 1.20.2
//?~     @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {}
//? else
//?~     @Override public void renderBackground(GuiGraphics graphics) {}
//? end

//? if mc >= 26
//? if mc >= 26.4
//?~     @Override public void extractRenderState(GuiGraphicsExtractor graphics) {
//?~         int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
//?~         float delta = graphics.partialTicks();
//? else
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
//? end
//? else
//?~     @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
//? if mc >= 1.20.5
//?~         if (minecraft.level == null) renderPanorama(graphics, delta);
//? if mc >= 1.21.2
//?~         renderBlurredBackground(graphics);
//? else
//?~         renderBlurredBackground(delta);
//? end
//? elif mc >= 1.20.2
//?~         super.renderBackground(graphics, mouseX, mouseY, delta);
//? else
//?~         super.renderBackground(graphics);
//? end
//? end
        client.icons().refresh();
        if (!popupOpen() && !isCapturing()) {
            long now = System.nanoTime();
            double panePosition = paneWheel.advance(scroll, maxScroll(), now);
            if (panePosition != scroll) {
                scroll = panePosition;
                buildPane();
                showActiveCategory();
            }
            double navPosition = navWheel.advance(navScroll, maxNavScroll(), now);
            if (navPosition != navScroll) {
                navScroll = navPosition;
                buildNav();
            }
        } else {
            paneWheel.cancel();
            navWheel.cancel();
        }
        clippedTexts.clear();
        clipArea = ClipArea.FREE;
        graphics.fill(sidebar + 1, BODY_TOP, width, height, SURFACE);
        graphics.fill(0, 0, sidebar, height, SIDEBAR_SURFACE);
        graphics.fill(sidebar, 0, sidebar + 1, height, BORDER);
        graphics.fill(sidebar + 1, 0, width, BODY_TOP - 1, TOOLBAR_SURFACE);
        graphics.fill(sidebar + 1, BODY_TOP - 1, width, BODY_TOP, BORDER);
        ACTIVE_THEME.renderBackgroundDecor(graphics, width, height);
        renderError(graphics);
        graphicsLine(graphics, 0, sidebar, BODY_TOP - 1);
        int bgMouseX = popupOpen() ? -1 : mouseX;
        int bgMouseY = popupOpen() ? -1 : mouseY;
        boolean overVisual = !popupOpen() && isInVisualDrawer(mouseX, mouseY);
        renderNav(graphics, bgMouseX, bgMouseY, delta);
        int curPaneTop = paneTop();
        int curPaneBottom = paneBottom();
        if (page == Page.SETTINGS) {
            clipArea = ClipArea.FREE;
            int tabMouseY = !overVisual && bgMouseY >= contentTop() && bgMouseY < curPaneTop ? bgMouseY : -1;
            for (var widget : settingsTabWidgets) {
//? if mc >= 26
                extractWidget26(widget, graphics, bgMouseX, tabMouseY, delta);
//? else
//?~                 widget.render(graphics, bgMouseX, tabMouseY, delta);
//? end
            }
            graphicsLine(graphics, sidebar + 1, width, curPaneTop - 1);
        }
        clipArea = ClipArea.PANE;
        graphics.enableScissor(sidebar + 1, curPaneTop, width, curPaneBottom);
        renderPane(graphics);
        int paneMouseY = !overVisual && bgMouseY >= curPaneTop && bgMouseY < curPaneBottom ? bgMouseY : -1;
        for (int i = paneWidgets.size() - 1; i >= 0; i--) {
            var widget = paneWidgets.get(i);
//? if mc >= 26
            extractWidget26(widget, graphics, bgMouseX, paneMouseY, delta);
//? else
//?~             widget.render(graphics, bgMouseX, paneMouseY, delta);
//? end
        }
        graphics.disableScissor();
        clipArea = ClipArea.FREE;
        if (page == Page.ABOUT) {
            int footerTop = curPaneBottom;
            graphicsLine(graphics, sidebar + 1, width, footerTop);
            Component license = label("about.license");
            int areaW = Math.max(8, width - sidebar - 24);
            String fitted = fitText(license, areaW);
            int lx = sidebar + 12 + Math.max(0, (areaW - font.width(fitted)) / 2);
//? if mc >= 26
            graphics.text(font, fitted, lx, footerTop + 5, MUTED, TEXT_SHADOW);
//? else
//?~             graphics.drawString(font, fitted, lx, footerTop + 5, MUTED, TEXT_SHADOW);
//? end
        }
        scrollbar(graphics, false, curPaneTop, curPaneBottom - curPaneTop, scroll, maxScroll(), bgMouseX, paneMouseY);
//? if mc >= 26
//? if mc >= 26.4
//?~         if (bgMouseX < 0 || bgMouseY < 0) graphics.extractWithoutMouse(() -> super.extractRenderState(graphics));
//?~         else super.extractRenderState(graphics);
//? else
        super.extractRenderState(graphics, bgMouseX, bgMouseY, delta);
//? end
//? else
//?~         super.render(graphics, bgMouseX, bgMouseY, delta);
//? end
        clipArea = ClipArea.FREE;
        if (visualKeyboardOpen) {
            renderVisualKeyboardDrawer(graphics, bgMouseX, bgMouseY, delta);
        }
        renderDraggedProfileCard(graphics);
        renderDraggedThemeCard(graphics);
        clipArea = ClipArea.POPUP;
        renderPopup(graphics, mouseX, mouseY, delta);
        clipArea = ClipArea.FREE;
        updateConflictJump(mouseX, mouseY);
        renderThemedTooltip(graphics, mouseX, mouseY);
    }

    private void setThemedTooltip(AbstractWidget widget, Component... lines) {
        setThemedTooltip(widget, List.of(lines));
    }

    private void setThemedTooltip(AbstractWidget widget, List<Component> lines) {
        if (lines == null || lines.isEmpty()) tooltips.remove(widget);
        else tooltips.put(widget, List.copyOf(lines));
    }

    private List<Component> malilibPreviewTooltip(MaLiLibKeys.Entry entry, Gesture gesture) {
        var s = entry.settings();
        List<Component> lines = new ArrayList<>();
        lines.add(label("malilib.advanced_title").copy().withStyle(st -> st.withColor(ACCENT & 0xffffff)));
        lines.add(previewLine("malilib.opt.context", label("malilib.context." + s.context().name().toLowerCase(Locale.ROOT))));
        Component activation = gesture.isWheel()
            ? label(gesture == Gesture.WHEEL_DEFAULT ? "unified.mode_wheel_default" : "gesture.wheel")
            : label("malilib.trigger." + s.activateOn().name().toLowerCase(Locale.ROOT));
        lines.add(previewLine("malilib.opt.activate_on", activation));
        lines.add(previewLine("malilib.opt.allow_extra", label(s.allowExtraKeys() ? "enabled" : "disabled")));
        lines.add(previewLine("malilib.opt.order_sensitive", label(s.orderSensitive() ? "enabled" : "disabled")));
        lines.add(previewLine("malilib.opt.exclusive", label(s.exclusive() ? "enabled" : "disabled")));
        lines.add(previewLine("malilib.opt.cancel", label(s.cancel() ? "enabled" : "disabled")));
        if (s.supportsAllowEmpty()) lines.add(previewLine("malilib.opt.allow_empty", label(s.allowEmpty() ? "enabled" : "disabled")));
        lines.add(label("malilib.advanced_hint").copy().withStyle(st -> st.withColor(MUTED & 0xffffff)));
        return lines;
    }

    private static Component previewLine(String key, Component value) {
        return Component.empty().append(label(key).copy().withStyle(s -> s.withColor(INK & 0xffffff)))
            .append(Component.literal(": ").withStyle(s -> s.withColor(MUTED & 0xffffff)))
            .append(value.copy().withStyle(s -> s.withColor(ACCENT & 0xffffff)));
    }

    private void openPopup(String ref) {
        commitDrafts();
        cancelCapture();
        var row = allRows.stream().filter(r -> r.ref().equals(ref)).findFirst().orElse(null);
        if (row == null || client.nativeOnly(row.vanilla()) || row.shortcut() == null
                || client.isOneConfig(row.vanilla()) || isBalmBinding(row)) return;
        popupRef = ref;
        triggerDropdownOpen = false;
        unifiedConflictPage = 0;
        unifiedWheelSelectedIdx = -1;
        unifiedWheelPage = 0;
        unifiedWheelSwapIdx = -1;
        wheelIconRow = null;
        buildPopup();
    }

    private void openWheelIconPopup(ClientErbium.Row row) {
        commitDrafts();
        cancelCapture();
        closePopup();
        wheelIconRow = row;
        wheelIconPage = 0;
        buildPopup();
    }

    private boolean iconPickerOpen() { return wheelIconRow != null || profileIconCard != null; }

    private boolean popupOpen() { return confirmation != null || popupRef != null || profileMenu != null || profilePrompt != null || iconPickerOpen() || themeDrawerTarget != null; }

    private void dismissPopup() {
        if (profileIconCard != null) {
            profileIconCard = null;
            wheelIconSearchFocused = false;
            buildPopup();
            return;
        }
        if (wheelIconRow != null && popupRef != null) {
            wheelIconRow = null;
            wheelIconSearchFocused = false;
            buildPopup();
            return;
        }
        if (confirmation == null) closePopup();
        else resolveConfirmation(null);
    }

    private boolean confirmationKey(String key) {
        if (key.equals(Shortcut.ESCAPE)) dismissPopup();
        else if (key.equals("key.keyboard.tab")) {
            int next = (popupWidgets.indexOf(getFocused()) + 1) % popupWidgets.size();
            setFocused(popupWidgets.get(next));
        } else if (key.equals("key.keyboard.enter") || key.equals("key.keyboard.space")) {
            if (getFocused() == popupWidgets.get(0)) resolveConfirmation(true);
            else if (getFocused() == popupWidgets.get(1)) resolveConfirmation(false);
            else if (getFocused() == popupWidgets.get(2)) dismissPopup();
        }
        return true;
    }

    private void openProfileMenuForRow(ClientErbium.Row row) {
        refreshProfileCards();
        for (var card : profileCards) {
            if (ClientErbium.profileShortcutRef(card).equals(row.ref())) {
                profileMenu = card;
                profileIconCard = null;
                buildPopup();
                return;
            }
        }
    }

    private void closePopup() {
        closingProfileMenu = profileMenu != null;
        try {
            setFocused(null);
        } finally {
            closingProfileMenu = false;
        }
        cancelCapture();
        confirmation = null;
        profileMenu = null;
        profilePrompt = null;
        profilePromptField = null;
        popupRef = null;
        popupRow = null;
        wheelIconRow = null;
        profileIconCard = null;
        themeDrawerTarget = null;
        themeDrawerOpenDropdown = null;
        wheelIconPage = 0;
        triggerDropdownOpen = false;
        contextDropdownOpen = false;
        unifiedConflictPage = 0;
        unifiedWheelSwapIdx = -1;
        unifiedWheelNameField = null;
        clearPopupWidgets();
    }

    private void clearPopupWidgets() {
        if (popupWidgets.contains(getFocused())) setFocused(null);
        popupWidgets.forEach(w -> { tooltips.remove(w); removeWidget(w); });
        popupWidgets.clear();
    }

    private void buildPopup() {
        clearPopupWidgets();
        popupRow = null;
        if (profilePrompt != null) {
            buildProfilePrompt();
            return;
        }
        if (themeDrawerTarget != null) {
            buildThemeConfigDrawer(themeDrawerTarget);
            return;
        }
        if (profileIconCard != null) {
            var targetCard = profileIconCard;
            buildIconPickerPopup(targetCard.iconId(), iconId -> {
                try {
                    client.profiles.setIconId(targetCard, iconId);
                    syncAfterProfileEdit();
                } catch (IOException | IllegalArgumentException err) {
                    showError(label("save_failed", err.getMessage()));
                }
                profileIconCard = null;
                wheelIconSearchFocused = false;
                buildPopup();
            }, () -> {
                profileIconCard = null;
                wheelIconSearchFocused = false;
                buildPopup();
            });
            return;
        }
        if (profileMenu != null) {
            buildProfileMenu();
            return;
        }
        if (confirmation != null) {
            buildConfirmation();
            return;
        }
        if (wheelIconRow != null) {
            var targetRow = wheelIconRow;
            buildIconPickerPopup(client.wheelIcon(targetRow.ref()), iconId -> {
                update(() -> client.setWheelIcon(targetRow.ref(), iconId), false);
                wheelIconRow = null;
                wheelIconSearchFocused = false;
                buildPopup();
            }, () -> {
                wheelIconRow = null;
                wheelIconSearchFocused = false;
                buildPopup();
            });
            return;
        }
        if (popupRef == null) return;
        var row = allRows.stream().filter(r -> r.ref().equals(popupRef)).findFirst().orElse(null);
        if (row == null || row.shortcut() == null) {
            popupRef = null;
            return;
        }
        popupRow = row;
        buildUnifiedEditor(row);
    }

    private void buildLegacyMalilibBody(ClientErbium.Row row, int rx, int ry, int rw) {
        var s = client.thirdParty.maLiLibSettings(row);
        int dropW = Math.min(112, Math.max(64, rw / 2));
        int dropX = rx + rw - dropW;
        int ctxY = ry;
        addPopupLabel(label("malilib.opt.context"), rx, ctxY + 6, Math.max(24, rw - dropW - 6));
        Component ctxText = label("malilib.context." + s.context().name().toLowerCase(Locale.ROOT));
        var ctxDropBtn = new OutlineButton(Component.literal(ctxText.getString() + (contextDropdownOpen ? " ▲" : " ▼")),
            dropX, ctxY, dropW, ButtonStyle.STANDARD, () -> {
                contextDropdownOpen = !contextDropdownOpen;
                triggerDropdownOpen = false;
                buildPopup();
            });
        addWidget(ctxDropBtn);
        popupWidgets.add(ctxDropBtn);

        int y = ry + 24;
        addPopupCheckbox(label("malilib.opt.allow_extra"), rx, y, rw, s.allowExtraKeys(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withAllowExtraKeys(!s.allowExtraKeys()))));
        y += 24;
        addPopupCheckbox(label("malilib.opt.order_sensitive"), rx, y, rw, s.orderSensitive(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withOrderSensitive(!s.orderSensitive()))));
        y += 24;
        addPopupCheckbox(label("malilib.opt.exclusive"), rx, y, rw, s.exclusive(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withExclusive(!s.exclusive()))));
        y += 24;
        addPopupCheckbox(label("malilib.opt.cancel"), rx, y, rw, s.cancel(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withCancel(!s.cancel()))));
        if (s.supportsAllowEmpty()) {
            y += 24;
            addPopupCheckbox(label("malilib.opt.allow_empty"), rx, y, rw, s.allowEmpty(),
                () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withAllowEmpty(!s.allowEmpty()))));
        }

        int resetY = Math.max(y + 28, popupY + popupH - 28);
        var resetAdvBtn = new OutlineButton(label("malilib.reset_advanced"), rx, resetY, rw, ButtonStyle.STANDARD, () -> {
            contextDropdownOpen = false;
            triggerDropdownOpen = false;
            update(() -> client.thirdParty.resetMaLiLibSettings(row));
        });
        resetAdvBtn.active = row.malilib().settingsModified();
        addWidget(resetAdvBtn);
        popupWidgets.add(resetAdvBtn);

        if (contextDropdownOpen) {
            int menuTop = ctxY + 20;
            int itemH = 19;
            var contexts = MaLiLibKeys.Context.values();
            int menuH = contexts.length * itemH + 2;
            contextMenuX = dropX;
            contextMenuY = ctxY;
            contextMenuW = dropW;
            contextMenuH = 20 + menuH;
            addOpaqueDropdownBackdrop(dropX, menuTop, dropW, menuH, -1);
            int menuY = menuTop + 1;
            for (var c : contexts) {
                boolean sel = s.context() == c;
                addOpaqueDropdownOption(label("malilib.context." + c.name().toLowerCase(Locale.ROOT)),
                    dropX + 1, menuY, dropW - 2, itemH, sel, () -> {
                        contextDropdownOpen = false;
                        update(() -> client.thirdParty.maLiLibSettings(row, s.withContext(c)));
                    });
                menuY += itemH;
            }
        }
    }

    private void buildLegacyIpnBody(ClientErbium.Row row, int rx, int ry, int rw) {
        var settings = client.thirdParty.ipnSettings(row);
        int dropW = Math.min(112, Math.max(64, rw / 2));
        int dropX = rx + rw - dropW;
        int ctxY = ry;
        addPopupLabel(label("malilib.opt.context"), rx, ctxY + 6, Math.max(24, rw - dropW - 6));
        Object curCtx = settings.values().get(1);
        Component ctxText = ipnSettingValue(1, curCtx);
        var ctxDropBtn = new OutlineButton(Component.literal(ctxText.getString() + (contextDropdownOpen ? " ▲" : " ▼")),
            dropX, ctxY, dropW, ButtonStyle.STANDARD, () -> {
                contextDropdownOpen = !contextDropdownOpen;
                triggerDropdownOpen = false;
                buildPopup();
            });
        addWidget(ctxDropBtn);
        popupWidgets.add(ctxDropBtn);

        int y = ry + 24;
        boolean allowExtra = Boolean.TRUE.equals(settings.values().get(2));
        addPopupCheckbox(label("malilib.opt.allow_extra"), rx, y, rw, allowExtra,
            () -> update(() -> client.thirdParty.changeIpnSetting(row, 2, false)));
        y += 24;
        boolean orderSensitive = Boolean.TRUE.equals(settings.values().get(3));
        addPopupCheckbox(label("malilib.opt.order_sensitive"), rx, y, rw, orderSensitive,
            () -> update(() -> client.thirdParty.changeIpnSetting(row, 3, false)));
        y += 24;
        addPopupLabel(label("ipn.modifier"), rx, y + 6, Math.max(24, rw - dropW - 6));
        var modBtn = new OutlineButton(ipnSettingValue(4, settings.values().get(4)), dropX, y, dropW,
            ButtonStyle.STANDARD, () -> update(() -> client.thirdParty.changeIpnSetting(row, 4, false)));
        addWidget(modBtn);
        popupWidgets.add(modBtn);

        int resetY = Math.max(y + 28, popupY + popupH - 28);
        var resetAdvBtn = new OutlineButton(label("malilib.reset_advanced"), rx, resetY, rw, ButtonStyle.STANDARD, () -> {
            contextDropdownOpen = false;
            triggerDropdownOpen = false;
            update(() -> client.thirdParty.resetIpnSettings(row));
        });
        resetAdvBtn.active = !settings.values().equals(settings.defaults());
        addWidget(resetAdvBtn);
        popupWidgets.add(resetAdvBtn);

        if (contextDropdownOpen && curCtx instanceof Enum<?> curEnum) {
            Object[] constants = curEnum.getDeclaringClass().getEnumConstants();
            int menuTop = ctxY + 20;
            int itemH = 19;
            int menuH = constants.length * itemH + 2;
            contextMenuX = dropX;
            contextMenuY = ctxY;
            contextMenuW = dropW;
            contextMenuH = 20 + menuH;
            addOpaqueDropdownBackdrop(dropX, menuTop, dropW, menuH, -1);
            int menuY = menuTop + 1;
            for (Object c : constants) {
                boolean sel = c.equals(curCtx);
                addOpaqueDropdownOption(ipnSettingValue(1, c), dropX + 1, menuY, dropW - 2, itemH, sel, () -> {
                    contextDropdownOpen = false;
                    update(() -> client.thirdParty.setIpnSettingValue(row, 1, c));
                });
                menuY += itemH;
            }
        }
    }

    private void addPopupLabel(Component text, int x, int y, int w) {
        var lbl = new AbstractWidget(x, y, Math.max(8, w), 12, text) {
//? if mc >= 26.4
            @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                g.text(font, fitText(getMessage(), getWidth(), getX(), getY(), getWidth(), getHeight(), getMessage()),
                    getX(), getY(), MUTED, TEXT_SHADOW);
            }
//? elif mc >= 26
//?~             @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//?~                 g.text(font, fitText(getMessage(), getWidth(), getX(), getY(), getWidth(), getHeight(), getMessage()),
//?~                     getX(), getY(), MUTED, TEXT_SHADOW);
//?~             }
//? else
//?~             @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//?~                 g.drawString(font, fitText(getMessage(), getWidth(), getX(), getY(), getWidth(), getHeight(), getMessage()),
//?~                     getX(), getY(), MUTED, TEXT_SHADOW);
//?~             }
//? end
            @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
            @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~             @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
        };
        lbl.active = false;
        addWidget(lbl);
        popupWidgets.add(lbl);
    }

    private List<ConflictItem> unifiedConflictItems(ClientErbium.Row row) {
        if (row == null) return List.of();
        var threshold = client.conflictOptions().binding();
        List<ConflictItem> out = new ArrayList<>();
        for (var item : conflicts.getOrDefault(row.ref(), List.of())) {
            if (threshold.shows(item.severity())) out.add(item);
        }
        return out;
    }

    private int unifiedLeftWidth() {
        return Math.min(162, Math.max(86, (popupW - 24) * 30 / 100));
    }

    private void buildUnifiedEditor(ClientErbium.Row row) {
        popupW = Math.max(220, Math.min(width - 12, 524));
        popupH = Math.max(168, Math.min(height - 12, 316));
        popupX = Math.max(4, (width - popupW) / 2);
        popupY = Math.max(4, (height - popupH) / 2);

        int closeX = popupX + popupW - 24;
        var close = new PopupCloseButton(closeX, popupY + 5, this::closePopup);
        setThemedTooltip(close, label("close"));
        addWidget(close);
        popupWidgets.add(close);

        int leftX = popupX + 8;
        int leftW = unifiedLeftWidth();
        int keyY = popupY + 32;
        boolean recMain = row.ref().equals(recording) && !redirectTarget;
        String keyStr = recMain ? captureLabel().getString() : displayShortcut(row.shortcut());
        var mainKeyBtn = new OutlineButton(Component.literal(keyStr), leftX, keyY, leftW - 20, ButtonStyle.STANDARD, () -> {
            startCapture(row, false);
        });
        if (recMain) recordingButton = mainKeyBtn;
        addWidget(mainKeyBtn);
        popupWidgets.add(mainKeyBtn);

        var resetKeyBtn = new ResetButton(label("reset_binding"), leftX + leftW - 16, keyY, 16, () -> {
            boolean willUnbind = row.defaults() == null;
            update(() -> client.resetShortcutOnly(row));
            if (willUnbind) closePopup();
        });
        resetKeyBtn.active = client.shortcutDiffersFromDefaults(row);
        setThemedTooltip(resetKeyBtn, label("reset_binding"));
        addWidget(resetKeyBtn);
        popupWidgets.add(resetKeyBtn);

        List<ConflictItem> rowConflicts = unifiedConflictItems(row);
        var candidates = client.supportsWheel(row) ? client.wheelCandidates(row.shortcut()) : List.<ClientErbium.Row>of();
        long pending = candidates.stream().filter(candidate -> !candidate.gesture().isWheel()).count();
        wheelActionHeight = candidates.size() > 1 && pending > 0 ? 22 : 0;
        if (wheelActionHeight > 0) {
            var groupBtn = new OutlineButton(label("unified.wheel_all", pending), leftX, keyY + 22, leftW,
                ButtonStyle.STANDARD, () -> {
                    if (!commitDrafts()) return;
                    triggerDropdownOpen = false;
                    unifiedWheelSelectedIdx = -1;
                    update(() -> client.groupInWheel(row.shortcut()));
                });
            setThemedTooltip(groupBtn, label("unified.wheel_all_hint"));
            addWidget(groupBtn);
            popupWidgets.add(groupBtn);
        }

        int confTop = popupY + 72 + wheelActionHeight;
        int confAvailH = Math.max(34, popupY + popupH - 6 - confTop);
        int perPageFull = Math.max(1, confAvailH / 34);
        boolean needsConfPager = rowConflicts.size() > perPageFull;
        int perPage = needsConfPager ? Math.max(1, (confAvailH - 34) / 34) : perPageFull;
        int confPages = Math.max(1, (rowConflicts.size() + perPage - 1) / perPage);
        unifiedConflictPage = Math.max(0, Math.min(unifiedConflictPage, confPages - 1));
        int cStart = unifiedConflictPage * perPage;
        int cEnd = Math.min(rowConflicts.size(), cStart + perPage);
        int cy = confTop;
        for (int i = cStart; i < cEnd && cy + 32 <= popupY + popupH - (confPages > 1 ? 26 : 4); i++) {
            ConflictItem item = rowConflicts.get(i);
            var other = allRows.stream().filter(r -> r.ref().equals(item.ref())).findFirst().orElse(null);
            boolean canAdd = other != null && !other.gesture().isWheel()
                && candidates.stream().anyMatch(r -> r.ref().equals(item.ref()));
            var chip = new ConflictRowChip(item, leftX, cy, leftW - (canAdd ? 24 : 0), 32, () -> {
                closePopup();
                jumpToBinding(item.ref());
            });
            var hint = new ArrayList<Component>();
            hint.add(Component.literal(item.name()));
            hint.add(Component.literal(displayShortcut(item.shortcut())));
            if (other != null) {
                if (other.malilib() != null && !other.gesture().isWheel()) {
                    hint.add(label("malilib.trigger." + other.malilib().trigger().name().toLowerCase(Locale.ROOT)));
                } else {
                    hint.add(label(other.gesture() == Gesture.WHEEL_DEFAULT ? "unified.mode_wheel_default"
                        : "gesture." + gestureDisplayKey(other.gesture())));
                }
            }
            setThemedTooltip(chip, hint);
            if (canAdd) {
                var add = new OutlineButton(Component.literal("+"), leftX + leftW - 22, cy, 22, 32,
                    ButtonStyle.ADD, () -> {
                        if (!commitDrafts()) return;
                        update(() -> client.saveGesture(other, Gesture.WHEEL));
                    });
                setThemedTooltip(add, label("gesture.wheel"), Component.literal(item.name()));
                addWidget(add);
                popupWidgets.add(add);
            }
            addWidget(chip);
            popupWidgets.add(chip);
            cy += 34;
        }
        if (confPages > 1) {
            int navY = popupY + popupH - 24;
            var prev = new OutlineButton(Component.literal("<"), leftX, navY, 22, ButtonStyle.STANDARD, () -> {
                unifiedConflictPage = Math.floorMod(unifiedConflictPage - 1, confPages);
                buildPopup();
            });
            var next = new OutlineButton(Component.literal(">"), leftX + leftW - 22, navY, 22, ButtonStyle.STANDARD, () -> {
                unifiedConflictPage = Math.floorMod(unifiedConflictPage + 1, confPages);
                buildPopup();
            });
            addWidget(prev);
            popupWidgets.add(prev);
            addWidget(next);
            popupWidgets.add(next);
        }

        int rightX = leftX + leftW + 10;
        int rightW = Math.max(96, popupX + popupW - 8 - rightX);
        int trigY = popupY + 32;
        int dropW = Math.min(112, Math.max(64, rightW / 2));
        int actionWidth = Math.max(24, rightW - dropW - 6);
        addPopupLabel(label("unified.trigger"), rightX, trigY + 6, actionWidth);

        boolean isIpn = row.ref().startsWith("ipn:");
        boolean canChangeTrigger = isIpn || (!row.hasFixedTrigger() && row.rei() == null
            && (!client.isKumaBinding(row) || client.supportsWheel(row))
            && !row.ref().startsWith("emi:"));
        Component trigText = row.malilib() != null && !row.gesture().isWheel()
            ? label("malilib.trigger." + client.thirdParty.maLiLibSettings(row).activateOn().name().toLowerCase(Locale.ROOT))
            : isIpn
                ? ipnSettingValue(0, client.thirdParty.ipnSettings(row).values().get(0))
                : label("gesture." + gestureDisplayKey(row.gesture()));
        int dropX = rightX + rightW - dropW;
        Component dropCaption = canChangeTrigger
            ? Component.literal(trigText.getString() + (triggerDropdownOpen ? " ▲" : " ▼"))
            : trigText;
        var dropBtn = new OutlineButton(dropCaption, dropX, trigY, dropW, canChangeTrigger ? ButtonStyle.DROPDOWN : ButtonStyle.STANDARD, () -> {
            if (!canChangeTrigger) return;
            triggerDropdownOpen = !triggerDropdownOpen;
            contextDropdownOpen = false;
            buildPopup();
        });
        dropBtn.active = canChangeTrigger;
        addWidget(dropBtn);
        popupWidgets.add(dropBtn);

        int bodyY = popupY + (row.gesture().isWheel() && popupH < 184 ? 54 : 58);
        int bodyH = popupY + popupH - 8 - bodyY;
        if (ClientErbium.isProfileWheel(row.ref())) {
            buildProfileWheelBody(row, rightX, bodyY, rightW, bodyH);
        } else if (row.malilib() != null && !row.gesture().isWheel()) {
            buildLegacyMalilibBody(row, rightX, bodyY, rightW);
        } else if (row.ref().startsWith("ipn:")) {
            buildLegacyIpnBody(row, rightX, bodyY, rightW);
        } else if (row.ref().startsWith("emi:")) {
            buildUnifiedEmiBody(row, rightX, bodyY, rightW);
        } else if (row.gesture().isWheel()) {
            buildUnifiedWheelBody(row, rightX, bodyY, rightW, bodyH);
        } else {
            buildUnifiedNativeBody(row, rightX, bodyY, rightW, bodyH);
        }

        if (triggerDropdownOpen && canChangeTrigger) {
            int menuTop = trigY + 20;
            int itemH = 19;
            if (isIpn) {
                var ipnSettings = client.thirdParty.ipnSettings(row);
                Object curAct = ipnSettings.values().get(0);
                if (curAct instanceof Enum<?> curEnum) {
                    Object[] constants = curEnum.getDeclaringClass().getEnumConstants();
                    int menuH = constants.length * itemH + 2;
                    triggerMenuX = dropX;
                    triggerMenuY = trigY;
                    triggerMenuW = dropW;
                    triggerMenuH = 20 + menuH;
                    addOpaqueDropdownBackdrop(dropX, menuTop, dropW, menuH, -1);
                    int menuY = menuTop + 1;
                    for (Object c : constants) {
                        boolean sel = c.equals(curAct);
                        addOpaqueDropdownOption(ipnSettingValue(0, c), dropX + 1, menuY, dropW - 2, itemH, sel, () -> {
                            triggerDropdownOpen = false;
                            update(() -> client.thirdParty.setIpnSettingValue(row, 0, c));
                        });
                        menuY += itemH;
                    }
                }
            } else {
                boolean allowWheel = client.supportsWheel(row);
                int itemCount = client.isKumaBinding(row) ? 2
                    : row.malilib() != null ? MaLiLibKeys.Trigger.values().length + (allowWheel ? 1 : 0) : (allowWheel ? 6 : 5);
                int sepExtra = allowWheel ? 5 : 0;
                int menuH = itemCount * itemH + sepExtra + 2;
                triggerMenuX = dropX;
                triggerMenuY = trigY;
                triggerMenuW = dropW;
                triggerMenuH = 20 + menuH;

                int sepY = allowWheel ? menuTop + 1 + (itemCount - 1) * itemH + 2 : -1;
                addOpaqueDropdownBackdrop(dropX, menuTop, dropW, menuH, sepY);

                int menuY = menuTop + 1;
                if (row.malilib() != null) {
                    var s = client.thirdParty.maLiLibSettings(row);
                    for (var t : MaLiLibKeys.Trigger.values()) {
                        boolean sel = !row.gesture().isWheel() && s.activateOn() == t;
                        addOpaqueDropdownOption(label("malilib.trigger." + t.name().toLowerCase(Locale.ROOT)),
                            dropX + 1, menuY, dropW - 2, itemH, sel, () -> {
                                triggerDropdownOpen = false;
                                update(() -> setMaLiLibTrigger(row, t));
                            });
                        menuY += itemH;
                    }
                    if (allowWheel) {
                        addOpaqueDropdownOption(label("gesture.wheel"), dropX + 1, menuY + sepExtra, dropW - 2,
                            itemH, row.gesture().isWheel(), () -> {
                                triggerDropdownOpen = false;
                                unifiedWheelSelectedIdx = -1;
                                if (!row.gesture().isWheel()) update(() -> client.saveGesture(row, Gesture.WHEEL));
                                else buildPopup();
                            });
                    }
                } else {
                    Gesture[] choices = client.isKumaBinding(row) ? new Gesture[] { Gesture.SINGLE, Gesture.WHEEL }
                        : allowWheel ? new Gesture[] { Gesture.SINGLE, Gesture.DOUBLE, Gesture.HOLD, Gesture.RELEASE, Gesture.CHANGE, Gesture.WHEEL }
                        : new Gesture[] { Gesture.SINGLE, Gesture.DOUBLE, Gesture.HOLD, Gesture.RELEASE, Gesture.CHANGE };
                    Gesture curG = row.gesture() == Gesture.WHEEL_DEFAULT ? Gesture.WHEEL : row.gesture();
                    for (int i = 0; i < choices.length; i++) {
                        Gesture gChoice = choices[i];
                        if (gChoice.isWheel()) menuY += sepExtra;
                        boolean sel = curG == gChoice;
                        addOpaqueDropdownOption(label("gesture." + gestureDisplayKey(gChoice)),
                            dropX + 1, menuY, dropW - 2, itemH, sel, () -> {
                                triggerDropdownOpen = false;
                                if (gChoice.isWheel()) unifiedWheelSelectedIdx = -1;
                                if (sel) buildPopup();
                                else update(() -> client.saveGesture(row, gChoice));
                            });
                        menuY += itemH;
                    }
                }
            }
        }
    }

    private void addOpaqueDropdownBackdrop(int x, int y, int w, int h, int sepY) {
        var backdrop = new AbstractWidget(x, y, w, h, Component.empty()) {
//? if mc >= 26.4
            @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
//? elif mc >= 26
//?~             @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//? end
                // Keep the backdrop and all following options above the wheel editor and its text field.
//? if mc >= 1.21.6
                g.nextStratum();
//? else
//?~                 g.pose().translate(0, 0, 100); // renderPopup restores the pose after the options.
//? end
                int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                g.fill(bx, by, br, bb, TOOLTIP_SURFACE | 0xff000000);
                g.fill(bx, by, br, by + 1, TOOLTIP_BORDER | 0xff000000);
                g.fill(bx, bb - 1, br, bb, TOOLTIP_BORDER | 0xff000000);
                g.fill(bx, by + 1, bx + 1, bb - 1, TOOLTIP_BORDER | 0xff000000);
                g.fill(br - 1, by + 1, br, bb - 1, TOOLTIP_BORDER | 0xff000000);
                if (sepY > 0) g.fill(bx + 5, sepY, br - 5, sepY + 1, BORDER | 0xff000000);
            }
            @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
            @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~             @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
        };
        backdrop.active = false;
        addWidget(backdrop);
        popupWidgets.add(backdrop);
    }

    private void addOpaqueDropdownOption(Component text, int x, int y, int w, int h, boolean selected, Runnable action) {
        var opt = new ThemedButton(x, y, w, h, text, ignored -> action.run(), s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                boolean hover = isHovered() || isFocused();
                int bg = hover ? (BUTTON_HOVER | 0xff000000) : selected ? (ACTIVE_FILL | 0xff000000) : (TOOLTIP_SURFACE | 0xff000000);
                g.fill(bx, by, br, bb, bg);
                int tc = (selected || hover) ? ACCENT : INK;
                String fitted = fitText(getMessage(), Math.max(8, getWidth() - 10));
//? if mc >= 26
                g.text(font, fitted, bx + 6, by + (getHeight() - font.lineHeight) / 2, tc, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitted, bx + 6, by + (getHeight() - font.lineHeight) / 2, tc, TEXT_SHADOW);
//? end
            }
        };
        addWidget(opt);
        popupWidgets.add(opt);
    }

    private void buildUnifiedEmiBody(ClientErbium.Row row, int rx, int ry, int rw) {
        addPopupLabel(label("unified.emi_hint"), rx, ry + 4, rw);
        if (row.ref().endsWith(":0")) {
            var add = new OutlineButton(label("emi.add_binding"), rx, ry + 26, Math.min(140, rw), ButtonStyle.STANDARD, () -> {
                expandedSubBindings.add(row.ref());
                update(() -> client.thirdParty.changeEmiSlot(row, true));
            });
            addWidget(add);
            popupWidgets.add(add);
        } else {
            var del = new OutlineButton(label("delete"), rx, ry + 26, Math.min(100, rw), ButtonStyle.STANDARD, () -> {
                String primary = emiPrimaryRef(row.ref());
                if (primary != null && emiAlternatives.getOrDefault(primary, List.of()).size() <= 1) {
                    expandedSubBindings.remove(primary);
                }
                update(() -> client.thirdParty.changeEmiSlot(row, false));
                closePopup();
            });
            addWidget(del);
            popupWidgets.add(del);
        }
    }

    private void buildProfileWheelBody(ClientErbium.Row row, int rx, int ry, int rw, int rh) {
        int resetY = popupY + popupH - 28;
        List<ProfileLibrary.Card> included = client.wheelProfileCards();
        String shortTarget = client.profileWheelShortTarget();
        int pages = Math.max(1, (included.size() + WheelOverlay.PAGE_SIZE - 1) / WheelOverlay.PAGE_SIZE);
        if (included.isEmpty()) {
            unifiedWheelSelectedIdx = -1;
            unifiedWheelPage = 0;
        } else {
            if (unifiedWheelSelectedIdx < 0 || unifiedWheelSelectedIdx >= included.size()) {
                unifiedWheelSelectedIdx = 0;
                for (int i = 0; i < included.size(); i++) {
                    if (included.get(i).id().equals(shortTarget)) { unifiedWheelSelectedIdx = i; break; }
                }
                unifiedWheelPage = unifiedWheelSelectedIdx / WheelOverlay.PAGE_SIZE;
            }
            unifiedWheelPage = Math.max(0, Math.min(unifiedWheelPage, pages - 1));
        }

        int maxWheelW = Math.max(68, rw - 98);
        int maxWheelH = Math.max(40, rh - 78);
        int wheelBoxSize = Math.min(168, Math.min(maxWheelW, maxWheelH));
        var wheelWidget = new ProfileWheelPreviewWidget(rx, ry, wheelBoxSize, wheelBoxSize, included, unifiedWheelPage,
            unifiedWheelSelectedIdx, shortTarget, clickedIdx -> {
                unifiedWheelSelectedIdx = clickedIdx;
                buildPopup();
            });
        addWidget(wheelWidget);
        popupWidgets.add(wheelWidget);

        int navY = ry + wheelBoxSize + (rh < 120 ? 1 : 3);
        int navBtnW = wheelBoxSize < 62 ? 16 : wheelBoxSize < 84 ? 18 : 22;
        var prevBtn = new OutlineButton(Component.literal("<"), rx, navY, navBtnW, ButtonStyle.STANDARD, () -> {
            unifiedWheelPage = Math.floorMod(unifiedWheelPage - 1, pages);
            buildPopup();
        });
        prevBtn.active = pages > 1;
        var pageChip = new OutlineButton(Component.literal((unifiedWheelPage + 1) + "/" + pages),
            rx + navBtnW + 2, navY, Math.max(22, wheelBoxSize - navBtnW * 2 - 4), ButtonStyle.STANDARD, () -> {});
        pageChip.active = false;
        var nextBtn = new OutlineButton(Component.literal(">"), rx + wheelBoxSize - navBtnW, navY, navBtnW, ButtonStyle.STANDARD, () -> {
            unifiedWheelPage = Math.floorMod(unifiedWheelPage + 1, pages);
            buildPopup();
        });
        nextBtn.active = pages > 1;
        addWidget(prevBtn);
        popupWidgets.add(prevBtn);
        if (wheelBoxSize >= 62) {
            addWidget(pageChip);
            popupWidgets.add(pageChip);
        }
        addWidget(nextBtn);
        popupWidgets.add(nextBtn);

        // Right Inspector Card (matching buildUnifiedWheelBody visual design)
        int ex = rx + wheelBoxSize + 8;
        int ew = Math.max(64, rx + rw - ex);
        int ey = ry;
        boolean compact = rh < 184;

        if (!included.isEmpty() && unifiedWheelSelectedIdx >= 0 && unifiedWheelSelectedIdx < included.size()) {
            ProfileLibrary.Card selCard = included.get(unifiedWheelSelectedIdx);
            boolean showIcon = hasProfileIcon(selCard);
            int iconBoxSize = compact ? 24 : 28;
            var iconPreview = new AbstractWidget(ex, ey, iconBoxSize, iconBoxSize, Component.empty()) {
//? if mc >= 26.4
                @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                    int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                    g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
                    int bc = showIcon ? ACCENT : BORDER;
                    g.fill(bx, by, br, by + 1, bc);
                    g.fill(bx, bb - 1, br, bb, bc);
                    g.fill(bx, by + 1, bx + 1, bb - 1, bc);
                    g.fill(br - 1, by + 1, br, bb - 1, bc);
                    if (showIcon) drawProfileIcon(g, selCard, bx + (getWidth() - 16) / 2, by + (getHeight() - 16) / 2, ProfileIcon.State.NORMAL);
                }
//? elif mc >= 26
//?~                 @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//?~                     int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
//?~                     g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
//?~                     int bc = showIcon ? ACCENT : BORDER;
//?~                     g.fill(bx, by, br, by + 1, bc);
//?~                     g.fill(bx, bb - 1, br, bb, bc);
//?~                     g.fill(bx, by + 1, bx + 1, bb - 1, bc);
//?~                     g.fill(br - 1, by + 1, br, bb - 1, bc);
//?~                     if (showIcon) drawProfileIcon(g, selCard, bx + (getWidth() - 16) / 2, by + (getHeight() - 16) / 2, ProfileIcon.State.NORMAL);
//?~                 }
//? else
//?~                 @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//?~                     int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
//?~                     g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
//?~                     int bc = showIcon ? ACCENT : BORDER;
//?~                     g.fill(bx, by, br, by + 1, bc);
//?~                     g.fill(bx, bb - 1, br, bb, bc);
//?~                     g.fill(bx, by + 1, bx + 1, bb - 1, bc);
//?~                     g.fill(br - 1, by + 1, br, bb - 1, bc);
//?~                     if (showIcon) drawProfileIcon(g, selCard, bx + (getWidth() - 16) / 2, by + (getHeight() - 16) / 2, ProfileIcon.State.NORMAL);
//?~                 }
//? end
                @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
                @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~                 @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
            };
            iconPreview.active = false;
            addWidget(iconPreview);
            popupWidgets.add(iconPreview);

            int metaX = ex + iconBoxSize + 6;
            int metaW = Math.max(20, ew - iconBoxSize - 6);
            Component nameComp = Component.literal(selCard.name());
            boolean isCur = selCard.id().equals(client.activeProfile());
            Component subComp = isCur ? label("profiles.current") : Component.literal("#" + (unifiedWheelSelectedIdx + 1));
            var titleWidget = new AbstractWidget(metaX, ey, metaW, iconBoxSize, nameComp) {
//? if mc >= 26.4
                @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                    g.text(font, fitText(nameComp, getWidth(), getX(), getY() + 2, getWidth(), 11, nameComp), getX(), getY() + 2, INK, TEXT_SHADOW);
                    g.text(font, fitText(subComp, getWidth(), getX(), getY() + 14, getWidth(), 11, subComp), getX(), getY() + 14, isCur ? ACCENT : MUTED, TEXT_SHADOW);
                }
//? elif mc >= 26
//?~                 @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//?~                     g.text(font, fitText(nameComp, getWidth(), getX(), getY() + 2, getWidth(), 11, nameComp), getX(), getY() + 2, INK, TEXT_SHADOW);
//?~                     g.text(font, fitText(subComp, getWidth(), getX(), getY() + 14, getWidth(), 11, subComp), getX(), getY() + 14, isCur ? ACCENT : MUTED, TEXT_SHADOW);
//?~                 }
//? else
//?~                 @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//?~                     g.drawString(font, fitText(nameComp, getWidth(), getX(), getY() + 2, getWidth(), 11, nameComp), getX(), getY() + 2, INK, TEXT_SHADOW);
//?~                     g.drawString(font, fitText(subComp, getWidth(), getX(), getY() + 14, getWidth(), 11, subComp), getX(), getY() + 14, isCur ? ACCENT : MUTED, TEXT_SHADOW);
//?~                 }
//? end
                @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
                @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~                 @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
            };
            titleWidget.active = false;
            addWidget(titleWidget);
            popupWidgets.add(titleWidget);
            ey += iconBoxSize + (compact ? 6 : 8);

            // Profile description box (matching wheel name box height/style)
            Component noteComp = profileNote(selCard);
            List<FormattedCharSequence> noteLines = noteComp.getString().isBlank() ? List.of() : font.split(noteComp, Math.max(24, ew - 8));
            int descH = Math.min(compact ? 28 : 38, Math.max(0, resetY - 54 - ey));
            var descBox = new AbstractWidget(ex, ey, ew, descH, noteComp) {
//? if mc >= 26.4
                @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                    int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                    g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
                    g.fill(bx, by, br, by + 1, BORDER);
                    g.fill(bx, bb - 1, br, bb, BORDER);
                    g.fill(bx, by + 1, bx + 1, bb - 1, BORDER);
                    g.fill(br - 1, by + 1, br, bb - 1, BORDER);
                    int ly = by + 4;
                    int maxLines = Math.max(1, (getHeight() - 6) / 11);
                    for (int i = 0; i < Math.min(noteLines.size(), maxLines); i++) {
                        g.text(font, noteLines.get(i), bx + 4, ly, MUTED, TEXT_SHADOW);
                        ly += 11;
                    }
                }
//? elif mc >= 26
//?~                 @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//?~                     int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
//?~                     g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
//?~                     g.fill(bx, by, br, by + 1, BORDER);
//?~                     g.fill(bx, bb - 1, br, bb, BORDER);
//?~                     g.fill(bx, by + 1, bx + 1, bb - 1, BORDER);
//?~                     g.fill(br - 1, by + 1, br, bb - 1, BORDER);
//?~                     int ly = by + 4;
//?~                     int maxLines = Math.max(1, (getHeight() - 6) / 11);
//?~                     for (int i = 0; i < Math.min(noteLines.size(), maxLines); i++) {
//?~                         g.text(font, noteLines.get(i), bx + 4, ly, MUTED, TEXT_SHADOW);
//?~                         ly += 11;
//?~                     }
//?~                 }
//? else
//?~                 @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//?~                     int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
//?~                     g.fill(bx, by, br, bb, SIDEBAR_SURFACE);
//?~                     g.fill(bx, by, br, by + 1, BORDER);
//?~                     g.fill(bx, bb - 1, br, bb, BORDER);
//?~                     g.fill(bx, by + 1, bx + 1, bb - 1, BORDER);
//?~                     g.fill(br - 1, by + 1, br, bb - 1, BORDER);
//?~                     int ly = by + 4;
//?~                     int maxLines = Math.max(1, (getHeight() - 6) / 11);
//?~                     for (int i = 0; i < Math.min(noteLines.size(), maxLines); i++) {
//?~                         g.drawString(font, noteLines.get(i), bx + 4, ly, MUTED, TEXT_SHADOW);
//?~                         ly += 11;
//?~                     }
//?~                 }
//? end
                @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
                @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~                 @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
            };
            descBox.active = false;
            if (descH >= 14) {
                addWidget(descBox);
                popupWidgets.add(descBox);
                ey += descH + (compact ? 6 : 8);
            }

            // [Set as short-press default] button (matching buildUnifiedWheelBody)
            boolean isDefault = selCard.id().equals(shortTarget);
            var defBtn = new OutlineButton(label(isDefault ? "unified.wheel_default_on" : "unified.wheel_default_off"),
                ex, ey, ew, isDefault ? ButtonStyle.ADD : ButtonStyle.STANDARD, () -> {
                    update(() -> client.setProfileWheelShortTarget(isDefault ? "" : selCard.id()));
                });
            addWidget(defBtn);
            popupWidgets.add(defBtn);
            ey += compact ? 23 : 26;
        }

        if (ey + 16 <= resetY - 24) addPopupLabel(label("profiles.wheel.hint"), ex, ey, ew);

        var resetAdvBtn = new OutlineButton(label("malilib.reset_advanced"), rx, resetY, rw, ButtonStyle.STANDARD, () -> {
            contextDropdownOpen = false;
            triggerDropdownOpen = false;
            update(() -> {
                resetWheelHold(row);
                client.resetProfileWheelAdvanced();
            });
        });
        resetAdvBtn.active = !shortTarget.isEmpty() || client.profileWheelHoldMs() > 0;
        addWheelHoldSlider(row, rx, resetY, rw, resetAdvBtn);
        addWidget(resetAdvBtn);
        popupWidgets.add(resetAdvBtn);
    }

    private void buildUnifiedNativeBody(ClientErbium.Row row, int rx, int ry, int rw, int rh) {
        int resetY = popupY + popupH - 28;
        var resetAdvBtn = new OutlineButton(label("malilib.reset_advanced"), rx, resetY, rw, ButtonStyle.STANDARD, () -> {
            contextDropdownOpen = false;
            triggerDropdownOpen = false;
            update(() -> client.resetNativeAdvancedSettings(row));
        });
        resetAdvBtn.active = client.hasModifiedNativeAdvanced(row);
        Runnable refreshResetButtons = () -> resetAdvBtn.active = client.hasModifiedNativeAdvanced(row);
        if (row.gesture() == Gesture.DOUBLE) {
            var slider = new TimingSlider(rx, ry, rw, "double_click_interval", client.bindingDoubleMs(row.ref()), true, true,
                ms -> {
                    update(() -> client.setBindingDoubleMs(row.ref(), ms), false);
                    refreshResetButtons.run();
                });
            addWidget(slider);
            popupWidgets.add(slider);
        } else if (row.gesture() == Gesture.HOLD) {
            var slider = new TimingSlider(rx, ry, rw, "hold_threshold", client.bindingHoldMs(row.ref()), true, true,
                ms -> {
                    update(() -> client.setBindingHoldMs(row.ref(), ms), false);
                    refreshResetButtons.run();
                });
            addWidget(slider);
            popupWidgets.add(slider);
        }
        addWidget(resetAdvBtn);
        popupWidgets.add(resetAdvBtn);
    }

    private List<ClientErbium.Row> wheelTimingGroup(ClientErbium.Row row) {
        boolean strictOrder = client.conflictOptions().triggers().strictOrder();
        return allRows.stream().filter(candidate -> candidate.gesture().isWheel()
            && BindingConflict.sameShortcut(candidate.shortcut(), row.shortcut(), strictOrder)).toList();
    }

    private void resetWheelHold(ClientErbium.Row row) throws IOException {
        var group = wheelTimingGroup(row);
        if (client.wheelHoldMs(group) > 0) client.setWheelHoldMs(group, -1);
    }

    private void addWheelHoldSlider(ClientErbium.Row row, int x, int resetY, int width, OutlineButton reset) {
        var group = wheelTimingGroup(row);
        if (client.wheelHoldMs(group) > 0) reset.active = true;
        var slider = new TimingSlider(x, resetY - 24, width, "hold_threshold", client.wheelHoldMs(group), true, true,
            ms -> {
                update(() -> client.setWheelHoldMs(group, ms), false);
                reset.active = ms > 0 || (ClientErbium.isProfileWheel(row.ref())
                    ? !client.profileWheelShortTarget().isEmpty()
                    : client.hasModifiedNativeAdvanced(row) || (row.malilib() != null && row.malilib().settingsModified()));
            });
        slider.defaultTimingLabel = "timing.wheel_default";
        addWidget(slider);
        popupWidgets.add(slider);
    }

    private List<ClientErbium.Row> wheelGroupFor(ClientErbium.Row row) {
        if (row == null || row.shortcut() == null) return List.of();
        boolean strictOrder = client.conflictOptions().triggers().strictOrder();
        List<ClientErbium.Row> group = new ArrayList<>();
        for (var candidate : allRows) {
            if (!ClientErbium.isProfileWheel(candidate.ref()) && candidate.gesture().isWheel() && candidate.shortcut() != null
                    && BindingConflict.sameShortcut(candidate.shortcut(), row.shortcut(), strictOrder)) {
                group.add(candidate);
            }
        }
        group.sort(Comparator.comparingInt(r -> client.wheelOrder(r.ref())));
        return group;
    }

    private void buildUnifiedWheelBody(ClientErbium.Row row, int rx, int ry, int rw, int rh) {
        List<ClientErbium.Row> group = wheelGroupFor(row);
        if (group.isEmpty()) return;
        int pages = Math.max(1, (group.size() + WheelOverlay.PAGE_SIZE - 1) / WheelOverlay.PAGE_SIZE);
        if (unifiedWheelSelectedIdx < 0 || unifiedWheelSelectedIdx >= group.size()) {
            unifiedWheelSelectedIdx = 0;
            for (int i = 0; i < group.size(); i++) {
                if (group.get(i).ref().equals(row.ref())) { unifiedWheelSelectedIdx = i; break; }
            }
            unifiedWheelPage = unifiedWheelSelectedIdx / WheelOverlay.PAGE_SIZE;
        }
        unifiedWheelPage = Math.max(0, Math.min(unifiedWheelPage, pages - 1));
        ClientErbium.Row selRow = group.get(unifiedWheelSelectedIdx);

        int maxWheelW = Math.max(68, rw - 98);
        int maxWheelH = Math.max(40, rh - 78);
        int wheelBoxSize = Math.min(168, Math.min(maxWheelW, maxWheelH));
        var wheelWidget = new WheelEditorWidget(rx, ry, wheelBoxSize, wheelBoxSize, group, unifiedWheelPage,
            unifiedWheelSelectedIdx, unifiedWheelSwapIdx, clickedIdx -> {
                if (unifiedWheelSwapIdx >= 0) {
                    int from = unifiedWheelSwapIdx;
                    unifiedWheelSwapIdx = -1;
                    if (from != clickedIdx) {
                        unifiedWheelSelectedIdx = clickedIdx;
                        update(() -> client.swapWheelOrder(group, from, clickedIdx));
                    } else {
                        buildPopup();
                    }
                } else {
                    unifiedWheelSelectedIdx = clickedIdx;
                    buildPopup();
                }
            });
        addWidget(wheelWidget);
        popupWidgets.add(wheelWidget);

        int navY = ry + wheelBoxSize + (rh < 120 ? 1 : 3);
        int navBtnW = wheelBoxSize < 62 ? 16 : wheelBoxSize < 84 ? 18 : 22;
        var prevBtn = new OutlineButton(Component.literal("<"), rx, navY, navBtnW, ButtonStyle.STANDARD, () -> {
            unifiedWheelPage = Math.floorMod(unifiedWheelPage - 1, pages);
            buildPopup();
        });
        prevBtn.active = pages > 1;
        var pageChip = new OutlineButton(Component.literal((unifiedWheelPage + 1) + "/" + pages),
            rx + navBtnW + 2, navY, Math.max(22, wheelBoxSize - navBtnW * 2 - 4), ButtonStyle.STANDARD, () -> {});
        pageChip.active = false;
        var nextBtn = new OutlineButton(Component.literal(">"), rx + wheelBoxSize - navBtnW, navY, navBtnW, ButtonStyle.STANDARD, () -> {
            unifiedWheelPage = Math.floorMod(unifiedWheelPage + 1, pages);
            buildPopup();
        });
        nextBtn.active = pages > 1;
        addWidget(prevBtn);
        popupWidgets.add(prevBtn);
        if (wheelBoxSize >= 62) {
            addWidget(pageChip);
            popupWidgets.add(pageChip);
        }
        addWidget(nextBtn);
        popupWidgets.add(nextBtn);

        // Right Inspector Card
        int ex = rx + wheelBoxSize + 8;
        int ew = Math.max(64, rx + rw - ex);
        int ey = ry;
        boolean compact = rh < 184;
        boolean warn = client.needsWheelWarning(selRow);
        boolean narrowHeight = rh < (warn ? 154 : 138);

        String iconId = client.wheelIcon(selRow.ref());
        ErbiumIcons.Icon curIcon = client.icons().get(iconId);
        String curName = client.wheelName(selRow.ref());
        String displayName = curName.isEmpty() ? selRow.name() : curName;

        int iconBoxSize = compact ? 24 : 28;
        var iconBox = new ThemedButton(ex, ey, iconBoxSize, iconBoxSize, Component.empty(), ignored -> {
            wheelIconRow = selRow;
            wheelIconPage = 0;
            wheelIconNsOffset = 0;
            wheelIconSearch = "";
            wheelIconSearchFocused = false;
            unifiedIconPickerNs = curIcon != null ? curIcon.namespace() : null;
            buildPopup();
        }, s -> s.get()) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                boolean hover = isHovered() || isFocused();
                g.fill(bx, by, br, bb, hover ? ACTIVE_FILL : SIDEBAR_SURFACE);
                int bc = hover ? ACCENT : (curIcon != null ? ACCENT : BORDER);
                g.fill(bx, by, br, by + 1, bc);
                g.fill(bx, bb - 1, br, bb, bc);
                g.fill(bx, by + 1, bx + 1, bb - 1, bc);
                g.fill(br - 1, by + 1, br, bb - 1, bc);
                if (curIcon != null) {
                    int iconDraw = Math.min(18, getWidth() - 6);
                    int pad = (getWidth() - iconDraw) / 2;
                    ErbiumIcons.draw(g, curIcon, ACTIVE_THEME, bx + pad, by + pad, iconDraw);
                } else {
//? if mc >= 26
                    g.text(font, "+", bx + (getWidth() - font.width("+")) / 2, by + (getHeight() - font.lineHeight) / 2, MUTED, TEXT_SHADOW);
//? else
//?~                     g.drawString(font, "+", bx + (getWidth() - font.width("+")) / 2, by + (getHeight() - font.lineHeight) / 2, MUTED, TEXT_SHADOW);
//? end
                }
            }
        };
        List<Component> iconBoxTip = new ArrayList<>();
        if (curIcon != null) {
            String curDisplay = curIcon.displayName();
            if (!curDisplay.equals(curIcon.id())) iconBoxTip.add(Component.literal(curDisplay));
            iconBoxTip.add(Component.literal(curIcon.id()));
        } else {
            iconBoxTip.add(label("wheel.icon.none"));
        }
        if (curIcon instanceof ErbiumIcons.ItemIcon ii) {
            if (ii.needsInWorldPreview()) iconBoxTip.add(label("unified.item_in_world_only"));
            else if (ii.is2dFallback()) iconBoxTip.add(label("unified.item_2d_preview"));
        }
        setThemedTooltip(iconBox, iconBoxTip);
        addWidget(iconBox);
        popupWidgets.add(iconBox);

        int clearReserve = curIcon != null ? 20 : 0;
        int metaX = ex + iconBoxSize + 6;
        int metaW = Math.max(24, ew - iconBoxSize - 6 - clearReserve);
        var metaWidget = new AbstractWidget(metaX, ey, metaW, iconBoxSize, Component.literal(displayName)) {
//? if mc >= 26.4
            @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                g.text(font, fitText(Component.literal(displayName), getWidth(), getX(), getY() + 2, getWidth(), 11, Component.literal(displayName)),
                    getX(), getY() + 2, INK, TEXT_SHADOW);
                g.text(font, fitText(Component.literal(selRow.category()), getWidth(), getX(), getY() + 15, getWidth(), 11, Component.literal(selRow.category())),
                    getX(), getY() + 15, MUTED, TEXT_SHADOW);
            }
//? elif mc >= 26
//?~             @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
//?~                 g.text(font, fitText(Component.literal(displayName), getWidth(), getX(), getY() + 2, getWidth(), 11, Component.literal(displayName)),
//?~                     getX(), getY() + 2, INK, TEXT_SHADOW);
//?~                 g.text(font, fitText(Component.literal(selRow.category()), getWidth(), getX(), getY() + 15, getWidth(), 11, Component.literal(selRow.category())),
//?~                     getX(), getY() + 15, MUTED, TEXT_SHADOW);
//?~             }
//? else
//?~             @Override public void renderWidget(GuiGraphics g, int mx, int my, float delta) {
//?~                 g.drawString(font, fitText(Component.literal(displayName), getWidth(), getX(), getY() + 2, getWidth(), 11, Component.literal(displayName)),
//?~                     getX(), getY() + 2, INK, TEXT_SHADOW);
//?~                 g.drawString(font, fitText(Component.literal(selRow.category()), getWidth(), getX(), getY() + 15, getWidth(), 11, Component.literal(selRow.category())),
//?~                     getX(), getY() + 15, MUTED, TEXT_SHADOW);
//?~             }
//? end
            @Override protected void updateWidgetNarration(NarrationElementOutput narration) {}
//? if mc >= 1.21.9
            @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~             @Override public boolean mouseClicked(double mx, double my, int btn) { return false; }
//? end
        };
        metaWidget.active = false;
        if (!narrowHeight) {
            addWidget(metaWidget);
            popupWidgets.add(metaWidget);
        }

        if (curIcon != null) {
            var clearIconBtn = new PopupCloseButton(ex + ew - 18, ey + 5, 18, false, () -> {
                if (displayName.isBlank()) return;
                update(() -> client.setWheelIcon(selRow.ref(), ""), false);
                buildPopup();
            });
            setThemedTooltip(clearIconBtn, label("unified.icon_clear"));
            addWidget(clearIconBtn);
            popupWidgets.add(clearIconBtn);
        }
        if (!narrowHeight) ey += iconBoxSize + (compact ? 4 : 6);

        // dpy name label + input
        if (!compact) {
            addPopupLabel(label("unified.wheel_name_hint"), ex, ey, ew);
            ey += 13;
        }
        int nameInset = narrowHeight ? iconBoxSize + 4 : 0;
        int nameWidth = ew - nameInset - (narrowHeight && curIcon != null ? 20 : 0);
        var nameField = new SearchField(ex + nameInset, ey, nameWidth, 20, label("unified.wheel_name_hint")) {
            private void commitName() {
                String typed = getValue().trim();
                String curIconId = client.wheelIcon(selRow.ref());
                if (typed.isEmpty() && curIconId.isEmpty()) {
                    setValue(selRow.name());
                    return;
                }
                String toSave = typed.equals(selRow.name()) ? "" : typed;
                update(() -> client.setWheelName(selRow.ref(), toSave), false);
            }

            @Override public void setFocused(boolean focused) {
                boolean was = isFocused();
                super.setFocused(focused);
                if (was && !focused) commitName();
            }

//? if mc >= 1.21.9
            @Override public boolean keyPressed(KeyEvent event) {
                if (InputConstants.getKey(event).getName().equals("key.keyboard.enter")) {
                    ErbiumScreen.this.setFocused(null);
                    return true;
                }
                return super.keyPressed(event);
            }
//? else
//?~             @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//?~                 if (InputConstants.getKey(keyCode, scanCode).getName().equals("key.keyboard.enter")) {
//?~                     ErbiumScreen.this.setFocused(null);
//?~                     return true;
//?~                 }
//?~                 return super.keyPressed(keyCode, scanCode, modifiers);
//?~             }
//? end
        };
        nameField.setMaxLength(48);
        nameField.setValue(displayName);
        unifiedWheelNameField = nameField;
        addWidget(nameField);
        popupWidgets.add(nameField);
        ey += narrowHeight ? 26 : compact ? 23 : 26;

        // Default toggle button (高亮 when ON)
        boolean isDefault = selRow.gesture() == Gesture.WHEEL_DEFAULT;
        var defBtn = new OutlineButton(label(isDefault ? "unified.wheel_default_on" : "unified.wheel_default_off"),
            ex, ey, ew, isDefault ? ButtonStyle.ADD : ButtonStyle.STANDARD, () -> {
                update(() -> client.setWheelDefault(selRow, group, !isDefault));
            });
        addWidget(defBtn);
        popupWidgets.add(defBtn);
        ey += compact ? 23 : 26;

        // [◀] [▶] [⇄ Swap]
        int stepW = ew < 104 ? 18 : 24;
        int gapW = ew < 104 ? 2 : 4;
        int swapW = Math.max(24, ew - stepW * 2 - gapW * 2);
        boolean canReorder = group.size() > 1;
        var movePrev = new OutlineButton(Component.literal("◀"), ex, ey, stepW, ButtonStyle.STANDARD, () -> {
            int target = Math.floorMod(unifiedWheelSelectedIdx - 1, group.size());
            int from = unifiedWheelSelectedIdx;
            unifiedWheelSwapIdx = -1;
            unifiedWheelSelectedIdx = target;
            unifiedWheelPage = target / WheelOverlay.PAGE_SIZE;
            update(() -> client.swapWheelOrder(group, from, target));
        });
        movePrev.active = canReorder;
        setThemedTooltip(movePrev, label("unified.wheel_move_prev"));

        var moveNext = new OutlineButton(Component.literal("▶"), ex + stepW + gapW, ey, stepW, ButtonStyle.STANDARD, () -> {
            int target = Math.floorMod(unifiedWheelSelectedIdx + 1, group.size());
            int from = unifiedWheelSelectedIdx;
            unifiedWheelSwapIdx = -1;
            unifiedWheelSelectedIdx = target;
            unifiedWheelPage = target / WheelOverlay.PAGE_SIZE;
            update(() -> client.swapWheelOrder(group, from, target));
        });
        moveNext.active = canReorder;
        setThemedTooltip(moveNext, label("unified.wheel_move_next"));

        boolean swapping = unifiedWheelSwapIdx >= 0;
        Component swapLabel = swapW < 42
            ? Component.literal(swapping ? "×" : "⇄")
            : label(swapping ? "unified.wheel_swap_cancel" : "unified.wheel_swap");
        var swapBtn = new OutlineButton(swapLabel,
            ex + stepW * 2 + gapW * 2, ey, swapW, swapping ? ButtonStyle.ADD : ButtonStyle.STANDARD, () -> {
                unifiedWheelSwapIdx = swapping ? -1 : unifiedWheelSelectedIdx;
                buildPopup();
            });
        swapBtn.active = canReorder;
        if (swapW < 42) setThemedTooltip(swapBtn, label(swapping ? "unified.wheel_swap_cancel" : "unified.wheel_swap"));

        addWidget(movePrev);
        popupWidgets.add(movePrev);
        addWidget(moveNext);
        popupWidgets.add(moveNext);
        addWidget(swapBtn);
        popupWidgets.add(swapBtn);

        int resetY = popupY + popupH - 28;
        if (warn) {
            Component warning = label("unified.wheel_warning");
            int warningY = ey + swapBtn.getHeight() + 3;
            if (warningY + 12 <= resetY - 24) {
                addPopupLabel(warning, ex, warningY, ew);
            } else if (canReorder) {
                setThemedTooltip(swapBtn, label(swapping ? "unified.wheel_swap_cancel" : "unified.wheel_swap"), warning);
            } else {
                setThemedTooltip(defBtn, warning);
            }
        }
        var resetAdvBtn = new OutlineButton(label("malilib.reset_advanced"), rx, resetY, rw, ButtonStyle.STANDARD, () -> {
            contextDropdownOpen = false;
            triggerDropdownOpen = false;
            unifiedWheelSelectedIdx = -1;
            unifiedWheelSwapIdx = -1;
            update(() -> {
                resetWheelHold(row);
                client.resetNativeAdvancedSettings(row);
                if (row.malilib() != null && row.malilib().settingsModified()) {
                    client.thirdParty.resetMaLiLibSettings(row);
                }
            });
        });
        resetAdvBtn.active = client.hasModifiedNativeAdvanced(row)
            || (row.malilib() != null && row.malilib().settingsModified());
        addWheelHoldSlider(row, rx, resetY, rw, resetAdvBtn);
        addWidget(resetAdvBtn);
        popupWidgets.add(resetAdvBtn);
    }

    private static Component ipnSettingValue(int index, Object value) {
        if (value instanceof Enum<?> option) {
            String key = option.name().toLowerCase(Locale.ROOT);
            if (index == 0) return label("ipn.action." + key);
            if (index == 1) return label("ipn.context." + key);
            return Component.literal(option.toString());
        }
        return label(Boolean.TRUE.equals(value) ? "ipn.on" : "ipn.off");
    }

    private void popupReset(int x, int y, boolean enabled, Runnable action) {
        if (!enabled) return;
        var reset = new ResetButton(label("reset_binding"), x, y, 18, action);
        setThemedTooltip(reset, label("reset"));
        addWidget(reset);
        popupWidgets.add(reset);
    }

    private void addPopupCycle(Component title, Component value, int x, int y, int rowWidth, int controlWidth, Runnable click) {
        int labelWidth = Math.max(8, rowWidth - controlWidth - 8);
        var button = new OutlineButton(value, x + rowWidth - controlWidth, y, controlWidth, ButtonStyle.STANDARD, click) {
//? if mc >= 26
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~             @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
//? if mc >= 26
                super.extractContents(g, mx, my, delta);
//? else
//?~                 super.drawThemedContents(g, mx, my, delta);
//? end
//? if mc >= 26
                g.text(font, fitText(title, labelWidth, x, y, labelWidth + 4, 20, title), x + 4, y + 6, INK, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitText(title, labelWidth, x, y, labelWidth + 4, 20, title), x + 4, y + 6, INK, TEXT_SHADOW);
//? end
            }
        };
        addWidget(button);
        popupWidgets.add(button);
    }

    private void addPopupCheckbox(Component title, int x, int y, int width, boolean checked, Runnable toggle) {
        var box = new OptionCheckbox(title, x, y, width, checked, toggle);
        addWidget(box);
        popupWidgets.add(box);
    }

//? if mc >= 26
    private void renderPopup(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? else
//?~     private void renderPopup(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
        if (!popupOpen()) return;
//? if mc >= 1.21.6 && mc < 26
//?~         g.nextStratum();
//? elif mc < 1.21.6
//?~         g.pose().pushPose();
//?~         g.pose().translate(0, 0, 200);
//? end
        if (themeDrawerTarget == null) {
            g.fill(0, 0, width, height, 0x55000000);
        }
        g.fill(popupX, popupY, popupX + popupW, popupY + popupH, TOOLTIP_SURFACE);
        g.fill(popupX, popupY, popupX + popupW, popupY + 1, TOOLTIP_BORDER);
        g.fill(popupX, popupY + popupH - 1, popupX + popupW, popupY + popupH, TOOLTIP_BORDER);
        g.fill(popupX, popupY + 1, popupX + 1, popupY + popupH - 1, TOOLTIP_BORDER);
        g.fill(popupX + popupW - 1, popupY + 1, popupX + popupW, popupY + popupH - 1, TOOLTIP_BORDER);
        if (themeDrawerTarget != null) {
            renderThemeDrawerTab(g, mouseX, mouseY);
        }
        graphicsLine(g, popupX + 8, popupX + popupW - 8, popupY + 26);
        var row = popupRow;
        int maxTitle = Math.max(16, popupW - 36);
        Component titleComp = iconPickerOpen() ? Component.empty()
            : themeDrawerTarget != null ? themeDrawerTarget.displayName()
            : profilePrompt != null ? profilePrompt.title()
            : profileMenu != null ? Component.literal(label("profiles.title_prefix").getString() + " | " + profileMenu.name())
            : confirmation != null ? confirmation.title()
            : Component.literal(row.category() + " | " + row.name());
        int titleX = popupX + 10;
        if (!iconPickerOpen()) {
            if (themeDrawerTarget != null) {
                ErbiumToast.drawThemeSwatchIcon(g, themeDrawerTarget.previewColors(), popupX + 8, popupY + 5);
                titleX = popupX + 28;
                maxTitle = Math.max(16, maxTitle - 20);
            } else if (profileMenu != null) {
                if (client.icons().loaded(SettingsTab.PROFILES.iconId) != null) {
                    client.icons().drawGlyph(g, SettingsTab.PROFILES.iconId, popupX + 8, popupY + 6, symbol -> ACCENT);
                    titleX = popupX + 26;
                    maxTitle = Math.max(16, maxTitle - 18);
                }
            } else if (row != null) {
                if (drawProviderBadgeIcon(g, row, popupX + 8, popupY + 5)) {
                    titleX = popupX + 28;
                    maxTitle = Math.max(16, maxTitle - 18);
                }
            }
//? if mc >= 26
            g.text(font, fitText(titleComp, maxTitle, titleX, popupY + 6, maxTitle, 16, titleComp), titleX, popupY + 10, ACCENT, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(titleComp, maxTitle, titleX, popupY + 6, maxTitle, 16, titleComp), titleX, popupY + 10, ACCENT, TEXT_SHADOW);
//? end
        }
        if (profileMenu != null && !iconPickerOpen()) {
            int leftW = unifiedLeftWidth();
            int divX = popupX + 8 + leftW + 5;
            g.fill(divX, popupY + 30, divX + 1, popupY + popupH - 8, BORDER);
        }
        if (row != null && !iconPickerOpen()) {
            int leftW = unifiedLeftWidth();
            int divX = popupX + 8 + leftW + 5;
            g.fill(divX, popupY + 30, divX + 1, popupY + popupH - 8, BORDER);
            graphicsLine(g, popupX + 8, popupX + 8 + leftW, popupY + 56 + wheelActionHeight);
            int confCount = unifiedConflictItems(row).size();
            Component confTitle = label("unified.conflicts", confCount);
//? if mc >= 26
            g.text(font, confTitle, popupX + 8, popupY + 61 + wheelActionHeight, MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, confTitle, popupX + 8, popupY + 61 + wheelActionHeight, MUTED, TEXT_SHADOW);
//? end
            if (confCount == 0) {
                Component none = label("unified.no_conflicts");
//? if mc >= 26
                g.text(font, none, popupX + 8 + Math.max(0, (leftW - font.width(none)) / 2), popupY + 96 + wheelActionHeight, MUTED, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, none, popupX + 8 + Math.max(0, (leftW - font.width(none)) / 2), popupY + 96 + wheelActionHeight, MUTED, TEXT_SHADOW);
//? end
            }
        }
        if (confirmation != null) {
            int lineY = popupY + 34;
            for (var line : confirmationLines) {
//? if mc >= 26
                g.text(font, line, popupX + 10, lineY, INK, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, line, popupX + 10, lineY, INK, TEXT_SHADOW);
//? end
                lineY += font.lineHeight + 2;
            }
        }
//? if mc >= 26
        for (var widget : popupWidgets) extractWidget26(widget, g, mouseX, mouseY, delta);
//? else
//?~         for (var widget : popupWidgets) widget.render(g, mouseX, mouseY, delta);
//? end
//? if mc < 1.21.6
//?~         g.pose().popPose();
//? end
    }

    private record TooltipLine(FormattedCharSequence text, boolean prefixed) {}

//? if mc >= 26
    private void renderThemedTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
//? else
//?~     private void renderThemedTooltip(GuiGraphics g, int mouseX, int mouseY) {
//? end
        List<Component> lines = hoveredTooltip(mouseX, mouseY);
        if (lines == null || lines.isEmpty()) return;
        int pad = 6;
        int maxTextW = Math.max(60, width - 8 - pad * 2);
        boolean wrapped = false;
        for (Component line : lines) {
            if (font.width(line) > maxTextW) {
                wrapped = true;
                break;
            }
        }
        Component prefix = Component.literal("> ").withStyle(s -> s.withColor(ACCENT & 0xffffff));
        int prefixW = wrapped ? font.width(prefix) : 0;
        int contentMaxW = Math.max(40, maxTextW - prefixW);
        List<TooltipLine> visual = new ArrayList<>();
        int textWidth = 0;
        for (Component line : lines) {
            if (!wrapped) {
                FormattedCharSequence seq = line.getVisualOrderText();
                visual.add(new TooltipLine(seq, false));
                textWidth = Math.max(textWidth, font.width(seq));
            } else {
                List<FormattedCharSequence> parts = font.split(line, contentMaxW);
                if (parts.isEmpty()) {
                    visual.add(new TooltipLine(FormattedCharSequence.EMPTY, true));
                    textWidth = Math.max(textWidth, prefixW);
                } else {
                    for (int i = 0; i < parts.size(); i++) {
                        FormattedCharSequence part = parts.get(i);
                        visual.add(new TooltipLine(part, i == 0));
                        textWidth = Math.max(textWidth, prefixW + font.width(part));
                    }
                }
            }
        }
        int boxW = textWidth + pad * 2;
        int boxH = visual.size() * 11 - 2 + pad * 2;
        int x = mouseX + 10;
        int y = mouseY - 10;
        if (x + boxW > width - 4) x = Math.max(4, mouseX - 10 - boxW);
        if (x + boxW > width - 4) x = Math.max(4, width - 4 - boxW);
        if (y + boxH > height - 4) y = Math.max(4, height - 4 - boxH);
        if (y < 4) y = 4;
//? if mc >= 1.21.6 && mc < 26
//?~         g.nextStratum();
//? elif mc < 1.21.6
//?~         g.pose().pushPose();
//?~         g.pose().translate(0, 0, 400);
//? end
        g.fill(x, y, x + boxW, y + boxH, TOOLTIP_SURFACE);
        g.fill(x, y, x + boxW, y + 1, TOOLTIP_BORDER);
        g.fill(x, y + boxH - 1, x + boxW, y + boxH, TOOLTIP_BORDER);
        g.fill(x, y + 1, x + 1, y + boxH - 1, TOOLTIP_BORDER);
        g.fill(x + boxW - 1, y + 1, x + boxW, y + boxH - 1, TOOLTIP_BORDER);
        int ty = y + pad;
//? if mc < 1.21.6
//?~         g.pose().translate(0, 0, 1);
//? end
        for (TooltipLine line : visual) {
//? if mc >= 26
            if (line.prefixed()) g.text(font, prefix, x + pad, ty, ACCENT, TEXT_SHADOW);
//? else
//?~             if (line.prefixed()) g.drawString(font, prefix, x + pad, ty, ACCENT, TEXT_SHADOW);
//? end
//? if mc >= 26
            g.text(font, line.text(), x + pad + prefixW, ty, INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, line.text(), x + pad + prefixW, ty, INK, TEXT_SHADOW);
//? end
            ty += 11;
        }
//? if mc < 1.21.6
//?~         g.pose().popPose();
//? end
    }

    private List<Component> hoveredTooltip(int mouseX, int mouseY) {
        if (!client.conflictOptions().showTooltips()) return null;
        if (triggerDropdownOpen && mouseX >= triggerMenuX && mouseX < triggerMenuX + triggerMenuW
                && mouseY >= triggerMenuY + 20 && mouseY < triggerMenuY + triggerMenuH) return null;
        if (!popupOpen() && page == Page.SETTINGS && mouseY >= contentTop() && mouseY < paneTop()) {
            for (var tab : settingsTabWidgets) {
                if (mouseX >= tab.getX() && mouseX < tab.getX() + tab.getWidth()
                        && mouseY >= tab.getY() && mouseY < tab.getY() + tab.getHeight()) return tooltips.get(tab);
            }
        }
        List<Component> widgetTip = hoveredWidgetTooltip(mouseX, mouseY);
        List<Component> clipTip = hoveredClip(mouseX, mouseY);
        if (widgetTip == null || widgetTip.isEmpty()) return clipTip;
        if (clipTip == null) return widgetTip;
        List<Component> combined = new ArrayList<>(clipTip.size() + widgetTip.size());
        for (Component line : clipTip) {
            if (widgetTip.stream().noneMatch(existing -> existing.getString().contains(line.getString()))) {
                combined.add(line);
            }
        }
        combined.addAll(widgetTip);
        return combined;
    }

    private List<Component> hoveredWidgetTooltip(int mouseX, int mouseY) {
        if (popupOpen()) {
            for (var widget : popupWidgets) {
                if (widget.isMouseOver(mouseX, mouseY) && tooltips.containsKey(widget)) return tooltips.get(widget);
            }
            return null;
        }
        if (isInVisualDrawer(mouseX, mouseY)) {
            for (var widget : visualWidgets) {
                if (!widget.isMouseOver(mouseX, mouseY)) continue;
                if (visualKeySummaries.containsKey(widget)) return buildVisualKeyTooltip(widget);
                if (tooltips.containsKey(widget)) return tooltips.get(widget);
            }
            return null;
        }
        if (onProfilesPage()) {
            for (var button : profileFooterButtons) {
                if (button.isMouseOver(mouseX, mouseY)) return tooltips.get(button);
            }
        }
        if (leaveServer != null && leaveServer.isMouseOver(mouseX, mouseY) && tooltips.containsKey(leaveServer)) {
            return tooltips.get(leaveServer);
        }
        for (AbstractWidget top : List.of(done, conflictFilter, sortButton, visualKeyboardButton, settingsButton, logoButton, aboutButton)) {
            if (top != null && top.isMouseOver(mouseX, mouseY) && tooltips.containsKey(top)) return tooltips.get(top);
        }
        if (mouseX >= sidebar && mouseY >= paneTop() && mouseY < paneBottom()) {
            for (var widget : paneWidgets) {
                boolean hovered = widget.isMouseOver(mouseX, mouseY)
                    || (!widget.active && widgetVisible(widget) && mouseX >= widget.getX() && mouseX < widget.getX() + widget.getWidth()
                        && mouseY >= widget.getY() && mouseY < widget.getY() + widget.getHeight());
                if (!hovered) continue;
                if (conflictTargets.containsKey(widget)) return buildConflictTooltip(widget);
                if (tooltips.containsKey(widget)) return tooltips.get(widget);
            }
        }
        if (mouseX < sidebar && mouseY >= BODY_TOP) {
            for (var widget : navWidgets) {
                if (widget.isMouseOver(mouseX, mouseY) && tooltips.containsKey(widget)) return tooltips.get(widget);
            }
        }
        return null;
    }

    private static boolean widgetVisible(AbstractWidget widget) {
//? if mc >= 26.4
        return widget.isVisible();
//? else
//?~         return widget.visible;
//? end
    }

    private void showError(Component message) {
        error = message;
        errorUntil = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
    }

//? if mc >= 26
    private void renderError(GuiGraphicsExtractor g) {
//? else
//?~     private void renderError(GuiGraphics g) {
//? end
        if (error != null && System.nanoTime() - errorUntil >= 0) error = null;
        int left = sidebar + 12;
        Component hint = error;
        if (hint == null && serverReview && System.nanoTime() - reviewHintUntil < 0) hint = label("server_review");
//? if mc >= 26
        if (hint != null) g.text(font, fitText(hint, width - left - 14, left, 36, width - left - 14, 12, hint),
//? else
//?~         if (hint != null) g.drawString(font, fitText(hint, width - left - 14, left, 36, width - left - 14, 12, hint),
//? end
            left, 38, error == null ? MUTED : WARNING, TEXT_SHADOW);
    }

//? if mc >= 26
    private void renderNav(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~     private void renderNav(GuiGraphics g, int x, int y, float delta) {
//? end
        graphicsLine(g, 7, sidebar - 7, navBottom);
        clipArea = ClipArea.NAV;
        g.enableScissor(0, BODY_TOP, sidebar, navBottom);
        for (var widget : navWidgets) {
            if (widget.getY() >= navBottom + 5) continue;
//? if mc >= 26
            extractWidget26(widget, g, x, y >= BODY_TOP && y < navBottom ? y : -1, delta);
//? else
//?~             widget.render(g, x, y >= BODY_TOP && y < navBottom ? y : -1, delta);
//? end
        }
        g.disableScissor();
        clipArea = ClipArea.FREE;
        scrollbar(g, true, BODY_TOP, navBottom - BODY_TOP, navScroll, maxNavScroll(), x, y);
        for (var widget : navWidgets) {
            if (widget.getY() < navBottom + 5) continue;
//? if mc >= 26
            extractWidget26(widget, g, x, y, delta);
//? else
//?~             widget.render(g, x, y, delta);
//? end
        }
    }

    private int rowLabelWidth(ClientErbium.Row row, int left, int right) {
        int advX = right - 19 - 22;
        int extraReserve = remoteRow(row) ? 24 : (row.malilib() != null && row.malilib().hasToggle() ? 24 : 0);
        int keyWidth = standardKeyWidth(left, right, extraReserve);
        int controlsLeft = advX - 4 - keyWidth - extraReserve;
        return Math.max(8, controlsLeft - left - 8);
    }

//? if mc >= 26
    private void renderPane(GuiGraphicsExtractor g) {
//? else
//?~     private void renderPane(GuiGraphics g) {
//? end
        int left = sidebar + 12;
        int right = width - 14;
        if (page == Page.DEBUG) {
            int top = contentTop() - (int) scroll;
//? if mc >= 26
            g.text(font, Component.literal("Debug"), left, top + 8, INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, Component.literal("Debug"), left, top + 8, INK, TEXT_SHADOW);
//? end
            return;
        }
        if (page == Page.SETTINGS) {
            int top = paneTop() + 6 - (int) scroll;
            switch (settingsTab) {
                case GENERAL, PERSONALIZATION, PROFILES -> {}
                case THEMES -> {
                    Component summary = label("themes.summary", client.unlockedThemeCount());
                    if (visible(top)) {
//? if mc >= 26
                        g.text(font, summary, left, top + 4, MUTED, TEXT_SHADOW);
//? else
//?~                         g.drawString(font, summary, left, top + 4, MUTED, TEXT_SHADOW);
//? end
                    }
                }
                case ACHIEVEMENTS -> {
                    Component summary = label("achievements.summary",
                        client.unlockedAchievementCount(), ErbiumAchievements.all().size());
                    if (visible(top)) {
//? if mc >= 26
                        g.text(font, summary, left, top + 4, MUTED, TEXT_SHADOW);
//? else
//?~                         g.drawString(font, summary, left, top + 4, MUTED, TEXT_SHADOW);
//? end
                    }
                }
                case BINDINGS -> {
                    var rows = erbiumBindings();
                    for (int i = 0; i < rows.size(); i++) {
                        int rowY = top + i * ROW;
                        if (!visible(rowY)) continue;
                        var row = rows.get(i);
                        int textWidth = rowLabelWidth(row, left, right);
                        Component nameComp = Component.literal(row.name());
//? if mc >= 26
                        g.text(font, fitText(nameComp, textWidth, left, rowY, textWidth, 20, nameComp), left, rowY + 6, INK, TEXT_SHADOW);
//? else
//?~                         g.drawString(font, fitText(nameComp, textWidth, left, rowY, textWidth, 20, nameComp), left, rowY + 6, INK, TEXT_SHADOW);
//? end
                    }
                }
                case CONFLICTS -> {
                    int w = right - left;
                    int sepW = Math.min(120, Math.max(60, w / 3));
                    int labelW = Math.max(8, w - sepW - 8);
                    int headerSepY = top + 130;
                    if (visible(headerSepY)) {
                        Component headerSepLabel = label("conflict_header_separator");
//? if mc >= 26
                        g.text(font, fitText(headerSepLabel, labelW, left, headerSepY, labelW, 20, headerSepLabel), left, headerSepY + 6, INK, TEXT_SHADOW);
//? else
//?~                         g.drawString(font, fitText(headerSepLabel, labelW, left, headerSepY, labelW, 20, headerSepLabel), left, headerSepY + 6, INK, TEXT_SHADOW);
//? end
                    }
                    int sepY = top + 156;
                    if (visible(sepY)) {
                        Component sepLabel = label("conflict_separator");
//? if mc >= 26
                        g.text(font, fitText(sepLabel, labelW, left, sepY, labelW, 20, sepLabel), left, sepY + 6, INK, TEXT_SHADOW);
//? else
//?~                         g.drawString(font, fitText(sepLabel, labelW, left, sepY, labelW, 20, sepLabel), left, sepY + 6, INK, TEXT_SHADOW);
//? end
                    }
                }
            }
            return;
        }
        if (page == Page.ABOUT) {
            int top = paneTop() + 6 - (int) scroll;
        graphicsLine(g, left, right, top + 46);
//? if mc >= 26
        g.text(font, label("about.authors"), left, top + 54, ACCENT, TEXT_SHADOW);
        g.text(font, fitText(Component.literal(AUTHORS), Math.max(8, right - left)), left, top + 68, INK, TEXT_SHADOW);
//? else
//?~                     g.drawString(font, label("about.authors"), left, top + 54, ACCENT, TEXT_SHADOW);
//?~                     g.drawString(font, fitText(Component.literal(AUTHORS), Math.max(8, right - left)), left, top + 68, INK, TEXT_SHADOW);
//? end
        graphicsLine(g, left, right, top + 84);
        if (!creditsCollapsed) {
            int sodiumY = top + 114;
            if (visible(sodiumY)) {
                int sodiumW = Math.min(right - left, font.width("Sodium") + 32);
                int descX = left + sodiumW + 6;
                int descW = Math.max(8, right - descX);
                Component desc = Component.literal("- ").append(label("about.credits_sodium"));
//? if mc >= 26
                g.text(font, fitText(desc, descW, descX, sodiumY, descW, 20, desc), descX, sodiumY + 6, MUTED, TEXT_SHADOW);
//? else
//?~                             g.drawString(font, fitText(desc, descW, descX, sodiumY, descW, 20, desc), descX, sodiumY + 6, MUTED, TEXT_SHADOW);
//? end
            }
        }
        int linksTop = top + (creditsCollapsed ? 120 : 144);
//? if mc >= 26
        g.text(font, label("about.links"), left, linksTop, ACCENT, TEXT_SHADOW);
//? else
//?~                     g.drawString(font, label("about.links"), left, linksTop, ACCENT, TEXT_SHADOW);
//? end
            return;
        }
//? if mc >= 26
        if (sections.isEmpty()) g.text(font, label("no_results"), left, contentTop() + (page == Page.SERVER ? 38 : 14), MUTED, TEXT_SHADOW);
//? else
//?~         if (sections.isEmpty()) g.drawString(font, label("no_results"), left, contentTop() + (page == Page.SERVER ? 38 : 14), MUTED, TEXT_SHADOW);
//? end
        for (var section : sections) {
            int y = contentTop() + section.top() - (int) scroll;
            if (page == Page.CUSTOM) {
                Component titleComp = Component.literal(section.title());
                int titleW = Math.max(8, right - left);
//? if mc >= 26
                g.text(font, fitText(titleComp, titleW, left, y, titleW, 20, titleComp), left, y + 8, ACCENT, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitText(titleComp, titleW, left, y, titleW, 20, titleComp), left, y + 8, ACCENT, TEXT_SHADOW);
//? end
                graphicsLine(g, left, right, y + 19);
            }
            if (section.collapsed()) continue;
            boolean flashActive = flashRowRef != null && System.nanoTime() < flashRowUntil;
            int rowY = y + 23;
            int labelLeft = left + 12;
            for (int i = 0; i < section.rows().size(); i++) {
                var row = section.rows().get(i);
                List<ClientConfig.SubBinding> subs = client.subBindings(row.ref());
                if (visible(rowY)) {
                    if (flashActive && row.ref().equals(flashRowRef)) {
                        g.fill(left - 4, rowY - 1, right + 4, rowY + 21, 0x38ffadc9);
                    }
                    if (page != Page.CUSTOM) {
                        int textWidth = rowLabelWidth(row, labelLeft, right);
                        Component nameComp = Component.literal(row.name());
                        if (ownerBinding(row)) {
                            var definition = client.remote().definitions().stream()
                                .filter(binding -> binding.key().equals(remoteKey(row))).findFirst().orElse(null);
                            if (definition != null) {
                                nameComp = nameComp.copy().append(" · ").append(definition.action().isBlank()
                                    ? label("server_callback") : Component.literal(definition.action()));
                            }
                        }
//? if mc >= 26
                        g.text(font, fitText(nameComp, textWidth, labelLeft, rowY, textWidth, 20, nameComp), labelLeft, rowY + 6, INK, TEXT_SHADOW);
//? else
//?~                         g.drawString(font, fitText(nameComp, textWidth, labelLeft, rowY, textWidth, 20, nameComp), labelLeft, rowY + 6, INK, TEXT_SHADOW);
//? end
                    }
                }
                rowY += ROW;
                if (isEmiPrimary(row)) {
                    List<ClientErbium.Row> emiAlts = emiAlternatives.getOrDefault(row.ref(), List.of());
                    if (!emiAlts.isEmpty() && expandedSubBindings.contains(row.ref())) {
                        int treeX = left + 5;
                        int lineCol = (ACCENT & 0x00ffffff) | 0x88000000;
                        boolean hasAddRow = row.shortcut() != null;
                        for (int ai = 0; ai < emiAlts.size(); ai++) {
                            var altRow = emiAlts.get(ai);
                            boolean isLast = !hasAddRow && ai == emiAlts.size() - 1;
                            if (visible(rowY)) {
                                if (flashActive && altRow.ref().equals(flashRowRef)) {
                                    g.fill(left - 4, rowY - 1, right + 4, rowY + 21, 0x38ffadc9);
                                }
                                int topConnect = ai == 0 ? rowY - 6 : rowY - 2;
                                int botConnect = isLast ? rowY + 11 : rowY + ROW;
                                g.fill(treeX, topConnect, treeX + 1, botConnect, lineCol);
                                g.fill(treeX + 1, rowY + 10, treeX + 13, rowY + 11, lineCol);
                                g.fill(treeX + 13, rowY + 9, treeX + 15, rowY + 11, ACCENT);
                                String altLabel = label("emi.alt_binding").getString() + " " + (ai + 1);
                                int subTextX = left + 22;
//? if mc >= 26
                                g.text(font, altLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? else
//?~                                 g.drawString(font, altLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? end
                            }
                            rowY += ROW;
                        }
                        if (hasAddRow) {
                            if (visible(rowY)) {
                                int topConnect = rowY - 2;
                                int botConnect = rowY + 11;
                                int btnX = subParentKeyX(row, left, right);
                                int lineEnd = Math.max(treeX + 13, btnX - 2);
                                g.fill(treeX, topConnect, treeX + 1, botConnect, lineCol);
                                g.fill(treeX + 1, rowY + 10, lineEnd, rowY + 11, lineCol);
                                g.fill(lineEnd, rowY + 9, lineEnd + 2, rowY + 11, ACCENT);
                            }
                            rowY += ROW;
                        }
                    }
                    continue;
                }
                if (isIpnPrimary(row)) {
                    List<Shortcut> ipnAlts = ipnAlternatives.getOrDefault(row.ref(), List.of());
                    boolean capturingNew = isIpnCapturingNew(row.ref(), ipnAlts.size());
                    if ((!ipnAlts.isEmpty() || capturingNew) && expandedSubBindings.contains(row.ref())) {
                        int treeX = left + 5;
                        int lineCol = (ACCENT & 0x00ffffff) | 0x88000000;
                        for (int ai = 0; ai < ipnAlts.size(); ai++) {
                            if (visible(rowY)) {
                                if (flashActive && ("ipnalt:" + ai + ":" + row.ref()).equals(flashRowRef)) {
                                    g.fill(left - 4, rowY - 1, right + 4, rowY + 21, 0x38ffadc9);
                                }
                                int topConnect = ai == 0 ? rowY - 6 : rowY - 2;
                                int botConnect = rowY + ROW;
                                g.fill(treeX, topConnect, treeX + 1, botConnect, lineCol);
                                g.fill(treeX + 1, rowY + 10, treeX + 13, rowY + 11, lineCol);
                                g.fill(treeX + 13, rowY + 9, treeX + 15, rowY + 11, ACCENT);
                                String altLabel = label("ipn.alt_binding").getString() + " " + (ai + 1);
                                int subTextX = left + 22;
//? if mc >= 26
                                g.text(font, altLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? else
//?~                                 g.drawString(font, altLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? end
                            }
                            rowY += ROW;
                        }
                        if (visible(rowY)) {
                            int topConnect = ipnAlts.isEmpty() ? rowY - 6 : rowY - 2;
                            int botConnect = rowY + 11;
                            g.fill(treeX, topConnect, treeX + 1, botConnect, lineCol);
                            if (capturingNew) {
                                g.fill(treeX + 1, rowY + 10, treeX + 13, rowY + 11, lineCol);
                                g.fill(treeX + 13, rowY + 9, treeX + 15, rowY + 11, ACCENT);
                                String altLabel = label("ipn.alt_binding").getString() + " " + (ipnAlts.size() + 1);
                                int subTextX = left + 22;
//? if mc >= 26
                                g.text(font, altLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? else
//?~                                 g.drawString(font, altLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? end
                            } else {
                                int btnX = subParentKeyX(row, left, right);
                                int lineEnd = Math.max(treeX + 13, btnX - 2);
                                g.fill(treeX + 1, rowY + 10, lineEnd, rowY + 11, lineCol);
                                g.fill(lineEnd, rowY + 9, lineEnd + 2, rowY + 11, ACCENT);
                            }
                        }
                        rowY += ROW;
                    }
                    continue;
                }
                if (!subs.isEmpty() && expandedSubBindings.contains(row.ref())) {
                    int treeX = left + 5;
                    int lineCol = (ACCENT & 0x00ffffff) | 0x88000000;
                    boolean hasAddRow = supportsNativeSubBindings(row);
                    for (int si = 0; si < subs.size(); si++) {
                        boolean isLast = !hasAddRow && si == subs.size() - 1;
                        if (visible(rowY)) {
                            if (flashActive && ("sub:" + si + ":" + row.ref()).equals(flashRowRef)) {
                                g.fill(left - 4, rowY - 1, right + 4, rowY + 21, 0x38ffadc9);
                            }
                            int topConnect = si == 0 ? rowY - 6 : rowY - 2;
                            int botConnect = isLast ? rowY + 11 : rowY + ROW;
                            g.fill(treeX, topConnect, treeX + 1, botConnect, lineCol);
                            g.fill(treeX + 1, rowY + 10, treeX + 13, rowY + 11, lineCol);
                            g.fill(treeX + 13, rowY + 9, treeX + 15, rowY + 11, ACCENT);
                            String subLabel = label("unified.sub_keys").getString() + " " + (si + 1);
                            int subTextX = left + 22;
//? if mc >= 26
                            g.text(font, subLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? else
//?~                             g.drawString(font, subLabel, subTextX, rowY + 6, MUTED, TEXT_SHADOW);
//? end
                        }
                        rowY += ROW;
                    }
                    if (hasAddRow) {
                        if (visible(rowY)) {
                            int topConnect = rowY - 2;
                            int botConnect = rowY + 11;
                            int btnX = subParentKeyX(row, left, right);
                            int lineEnd = Math.max(treeX + 13, btnX - 2);
                            g.fill(treeX, topConnect, treeX + 1, botConnect, lineCol);
                            g.fill(treeX + 1, rowY + 10, lineEnd, rowY + 11, lineCol);
                            g.fill(lineEnd, rowY + 9, lineEnd + 2, rowY + 11, ACCENT);
                        }
                        rowY += ROW;
                    }
                }
            }
        }
    }

//? if mc >= 26
    private static void graphicsLine(GuiGraphicsExtractor g, int left, int right, int y) {
//? else
//?~     private static void graphicsLine(GuiGraphics g, int left, int right, int y) {
//? end
        g.fill(left, y, right, y + 1, BORDER);
    }

    private static int thumbHeight(int height, int max) {
        return Math.min(height, Math.max(10, height * height / (height + max)));
    }

//? if mc >= 26
    private void scrollbar(GuiGraphicsExtractor g, boolean nav, int y, int height, double scroll, int max, int mouseX, int mouseY) {
//? else
//?~     private void scrollbar(GuiGraphics g, boolean nav, int y, int height, double scroll, int max, int mouseX, int mouseY) {
//? end
        if (max == 0 || height <= 0) return;
        long now = System.currentTimeMillis();
        double prev = nav ? trackedNavScroll : trackedPaneScroll;
        if (!Double.isNaN(prev) && Math.abs(scroll - prev) > 0.01) {
            if (nav) lastNavScrollAt = now;
            else lastPaneScrollAt = now;
        }
        if (nav) trackedNavScroll = scroll;
        else trackedPaneScroll = scroll;

        int thumb = thumbHeight(height, max);
        int top = y + (int) ((height - thumb) * scroll / max);
        int x = scrollbarLeft(nav);
        int barWidth = scrollbarWidth();
        boolean hovered = mouseX >= x - 2 && mouseX < x + barWidth + 2 && mouseY >= y && mouseY < y + height;
        boolean dragging = nav ? draggingNav : draggingPane;
        if (hovered) {
            if (nav) lastNavScrollAt = Math.max(lastNavScrollAt, now - 500L);
            else lastPaneScrollAt = Math.max(lastPaneScrollAt, now - 500L);
        }
        long lastAt = nav ? lastNavScrollAt : lastPaneScrollAt;
        if (client.autoHideScrollbars() && !hovered && !dragging && now - lastAt >= 1000L) {
            return;
        }
        int color = client.thickScrollbars() && (hovered || dragging) ? ACCENT : MUTED;
        g.fill(x, y, x + barWidth, y + height, BORDER);
        g.fill(x, top, x + barWidth, top + thumb, color);
    }

    private void showConfirmation(Component title, Component message, Component yes, Component no,
                                  java.util.function.Consumer<Boolean> action) {
        cancelCapture();
        setDragging(false);
        setFocused(null);
        confirmation = new Confirmation(title, message, yes, no, action);
        buildPopup();
    }

    private void buildConfirmation() {
        popupW = Math.min(Math.max(1, width - 16), 300);
        confirmationLines = font.split(confirmation.message(), Math.max(1, popupW - 20));
        popupH = 66 + confirmationLines.size() * (font.lineHeight + 2);
        popupX = (width - popupW) / 2;
        popupY = Math.max(8, (height - popupH) / 2);
        int left = popupX + 10;
        int buttonY = popupY + popupH - 30;
        int buttonWidth = Math.max(1, (popupW - 26) / 2);
        var yes = new OutlineButton(confirmation.yes(), left, buttonY, buttonWidth, ButtonStyle.STANDARD,
            () -> resolveConfirmation(true));
        var no = new OutlineButton(confirmation.no(), left + buttonWidth + 6, buttonY, buttonWidth, ButtonStyle.STANDARD,
            () -> resolveConfirmation(false));
        var close = new PopupCloseButton(popupX + popupW - 24, popupY + 5, () -> resolveConfirmation(null));
        setThemedTooltip(close, label("close"));
        for (var button : List.of(yes, no, close)) {
            addWidget(button);
            popupWidgets.add(button);
        }
    }

    private void resolveConfirmation(Boolean answer) {
        if (confirmation == null) return;
        var action = confirmation.action();
        confirmation = null;
        buildPopup();
        if (answer != null) action.accept(answer);
    }

    private void confirmReset(Component title, Runnable action) {
        if (!commitDrafts()) return;
        showConfirmation(title, label("profile_confirm_reset"),
            Component.translatable("gui.yes"), Component.translatable("gui.cancel"),
            confirmed -> { if (confirmed) action.run(); });
    }

    private void finishProfileChanges(Runnable next) {
        if (!commitDrafts()) return;
        if (!client.defaultChangesPending()) {
            next.run();
            return;
        }
        showConfirmation(label("profiles.save_default_title"), label("profiles.save_default_prompt"),
            label("profiles.sync_user"), label("profile_save_only"), sync -> {
                try {
                    if (sync) client.syncDefaultToUser();
                    else client.saveDefaultOnly();
                    next.run();
                } catch (IOException | IllegalArgumentException failure) {
                    showError(label("save_failed", failure.getMessage()));
                }
            });
    }

    private void toggleVisualKeyboard() {
        if (visualKeyboardOpen) {
            closeVisualKeyboard();
            return;
        }
        commitDrafts();
        cancelCapture();
        visualKeyboardOpen = true;
        rebuild(false);
    }

    private void closeVisualKeyboard() {
        if (conflictJumpWidget != null && visualKeyTargets.containsKey(conflictJumpWidget)) {
            conflictJumpWidget = null;
            conflictJumpIndex = 0;
        }
        visualKeyboardOpen = false;
        visualH = 0;
        mouseBodyW = 0;
        clearVisualWidgets();
        rebuild(false);
    }

    private void clearVisualWidgets() {
        if (visualWidgets.contains(getFocused())) setFocused(null);
        visualWidgets.forEach(w -> { tooltips.remove(w); removeWidget(w); });
        visualWidgets.clear();
        visualKeyTargets.clear();
        visualKeySummaries.clear();
    }

    private static void addVisualKeyTarget(Map<String, List<ConflictTarget>> byKey, Shortcut sc, ConflictTarget target) {
        for (String keyName : sc.keys()) {
            byKey.computeIfAbsent(keyName, ignored -> new ArrayList<>()).add(target);
        }
        for (var mod : sc.modifiers()) {
            switch (mod) {
                case CTRL -> {
                    byKey.computeIfAbsent("key.keyboard.left.control", ignored -> new ArrayList<>()).add(target);
                    byKey.computeIfAbsent("key.keyboard.right.control", ignored -> new ArrayList<>()).add(target);
                }
                case SHIFT -> {
                    byKey.computeIfAbsent("key.keyboard.left.shift", ignored -> new ArrayList<>()).add(target);
                    byKey.computeIfAbsent("key.keyboard.right.shift", ignored -> new ArrayList<>()).add(target);
                }
                case ALT -> {
                    byKey.computeIfAbsent("key.keyboard.left.alt", ignored -> new ArrayList<>()).add(target);
                    byKey.computeIfAbsent("key.keyboard.right.alt", ignored -> new ArrayList<>()).add(target);
                }
                case SUPER -> {
                    byKey.computeIfAbsent("key.keyboard.left.win", ignored -> new ArrayList<>()).add(target);
                    byKey.computeIfAbsent("key.keyboard.right.win", ignored -> new ArrayList<>()).add(target);
                }
            }
        }
    }

    private void buildVisualKeyboardDrawer() {
        clearVisualWidgets();
        mouseBodyW = 0;
        visualX = sidebar + 1;
        visualY = BODY_TOP;
        visualW = Math.max(120, width - sidebar - 1);

        int tx = visualX + 6;
        var tabs = new VisualKeyboardLayout.Tab[] {
            VisualKeyboardLayout.Tab.LEFT, VisualKeyboardLayout.Tab.RIGHT,
            VisualKeyboardLayout.Tab.MOUSE, VisualKeyboardLayout.Tab.VIRTUAL
        };
        for (var tab : tabs) {
            Component text = label("visual_keyboard.tab." + tab.name().toLowerCase(Locale.ROOT));
            int tw = Math.max(26, font.width(text) + 10);
            var tabBtn = new VisualTabButton(tab, text, tx, visualY + 2, tw, 14);
            addWidget(tabBtn);
            visualWidgets.add(tabBtn);
            tx += tw + 3;
        }

        Component singleText = label("visual_keyboard.single_only");
        int sw = Math.max(28, font.width(singleText) + 10);
        int singleX = visualX + visualW - 23 - sw;
        var singleToggle = new VisualToggleButton(singleText, singleX, visualY + 2, sw, 14,
            () -> visualSingleOnly, () -> {
                visualSingleOnly = !visualSingleOnly;
                rebuild(false);
            });
        setThemedTooltip(singleToggle, label("visual_keyboard.single_only_hint"));
        addWidget(singleToggle);
        visualWidgets.add(singleToggle);

        var help = new VisualHelpButton(visualX + visualW - 20, visualY + 2, 16, 14);
        setThemedTooltip(help, label("visual_keyboard.hint"));
        addWidget(help);
        visualWidgets.add(help);

        int[] legendColors = {
            ACTIVE_THEME.legendUnbound(), ACCENT, conflictColor(BindingConflict.UNKNOWN_SCOPE),
            conflictColor(BindingConflict.PARTIAL),
            conflictColor(BindingConflict.TIMING), conflictColor(BindingConflict.EXACT)
        };
        Component[] legendLabels = {
            label("visual_keyboard.unbound_key"), label("visual_keyboard.bound"),
            label("conflict.level.unknown_scope"),
            label("conflict.level.partial"), label("conflict.level.timing"), label("conflict.level.exact")
        };
        int swatchSize = 9;
        int swatchGap = 3;
        int legendW = legendColors.length * swatchSize + (legendColors.length - 1) * swatchGap;
        int startX = singleX - 5 - legendW;
        if (startX >= tx + 4) {
            for (int i = 0; i < legendColors.length; i++) {
                var swatch = new VisualLegendSwatch(legendColors[i], startX + i * (swatchSize + swatchGap),
                    visualY + 4, swatchSize, swatchSize);
                setThemedTooltip(swatch, legendLabels[i]);
                addWidget(swatch);
                visualWidgets.add(swatch);
            }
        }

        Map<String, List<ConflictTarget>> byKey = new HashMap<>();
        var bindingThreshold = client.conflictOptions().binding();
        boolean showCategory = client.conflictOptions().conflictShowCategory();
        boolean showBindings = client.tooltipShowBindings();
        for (var row : allRows) {
            Shortcut sc = row.shortcut();
            if (sc != null && (!visualSingleOnly || (sc.size() == 1 && sc.modifiers().isEmpty()))) {
                BindingConflict highest = BindingConflict.NONE;
                for (var item : conflicts.getOrDefault(row.ref(), List.of())) {
                    if (bindingThreshold.shows(item.severity())) {
                        highest = higher(highest, item.severity());
                    }
                }
                if (filterMode != FilterMode.CONFLICTS || highest != BindingConflict.NONE) {
                    String text = formatTooltipEntryLabel(row.category(), row.name(), sc, showCategory, showBindings);
                    addVisualKeyTarget(byKey, sc, new ConflictTarget(highest, row.ref(), text));
                }
            }
            List<ClientConfig.SubBinding> subs = client.subBindings(row.ref());
            for (int si = 0; si < subs.size(); si++) {
                Shortcut subSc = subs.get(si).shortcut();
                if (subSc == null) continue;
                if (visualSingleOnly && (subSc.size() != 1 || !subSc.modifiers().isEmpty())) continue;
                String subRef = "sub:" + si + ":" + row.ref();
                BindingConflict subHighest = BindingConflict.NONE;
                for (var item : conflicts.getOrDefault(subRef, List.of())) {
                    if (bindingThreshold.shows(item.severity())) {
                        subHighest = higher(subHighest, item.severity());
                    }
                }
                if (filterMode == FilterMode.CONFLICTS && subHighest == BindingConflict.NONE) continue;
                String baseName = row.name().isBlank() ? label("unnamed").getString() : row.name();
                String text = formatTooltipEntryLabel(row.category(), baseName + " +" + (si + 1), subSc, showCategory, showBindings);
                addVisualKeyTarget(byKey, subSc, new ConflictTarget(subHighest, subRef, text));
            }
            if (isIpnPrimary(row)) {
                List<Shortcut> ipnAlts = ipnAlternatives.getOrDefault(row.ref(), List.of());
                for (int ai = 0; ai < ipnAlts.size(); ai++) {
                    Shortcut altSc = ipnAlts.get(ai);
                    if (altSc == null) continue;
                    if (visualSingleOnly && (altSc.size() != 1 || !altSc.modifiers().isEmpty())) continue;
                    String altRef = "ipnalt:" + ai + ":" + row.ref();
                    BindingConflict altHighest = BindingConflict.NONE;
                    for (var item : conflicts.getOrDefault(altRef, List.of())) {
                        if (bindingThreshold.shows(item.severity())) {
                            altHighest = higher(altHighest, item.severity());
                        }
                    }
                    if (filterMode == FilterMode.CONFLICTS && altHighest == BindingConflict.NONE) continue;
                    String baseName = row.name().isBlank() ? label("unnamed").getString() : row.name();
                    String text = formatTooltipEntryLabel(row.category(), baseName + " +" + (ai + 1), altSc, showCategory, showBindings);
                    addVisualKeyTarget(byKey, altSc, new ConflictTarget(altHighest, altRef, text));
                }
            }
        }

        int maxDrawerH = Math.max(70, (height - BODY_TOP) * 3 / 5);
        float maxKeyAreaH = Math.max(36f, maxDrawerH - 22f);

        List<VisualKeyboardLayout.KeySpec> specs;
        float colUnit;
        float rowUnit;
        float cols;
        float rows;
        switch (visualTab) {
            case LEFT -> {
                specs = VisualKeyboardLayout.leftKeys();
                cols = VisualKeyboardLayout.LEFT_COLS;
                rows = VisualKeyboardLayout.PHYSICAL_ROWS;
                colUnit = Math.max(11f, Math.min(24f, (visualW - 14f) / cols));
                rowUnit = Math.max(13f, Math.min(15f, Math.min(maxKeyAreaH / rows, colUnit * 0.72f)));
            }
            case RIGHT -> {
                specs = VisualKeyboardLayout.rightKeys();
                cols = VisualKeyboardLayout.RIGHT_COLS;
                rows = VisualKeyboardLayout.PHYSICAL_ROWS;
                colUnit = Math.max(14f, Math.min(24f, (visualW - 14f) / cols));
                rowUnit = Math.max(13f, Math.min(15f, Math.min(maxKeyAreaH / rows, colUnit * 0.72f)));
            }
            case MOUSE -> {
                specs = VisualKeyboardLayout.MOUSE_KEYS;
                cols = VisualKeyboardLayout.MOUSE_COLS;
                rows = VisualKeyboardLayout.MOUSE_ROWS;
                float unit = Math.max(13f, Math.min(16f, Math.min((visualW - 16f) / cols, maxKeyAreaH / rows)));
                colUnit = unit;
                rowUnit = unit;
            }
            case VIRTUAL -> {
                List<String> extras = new ArrayList<>();
                for (String key : byKey.keySet()) {
                    if (!VisualKeyboardLayout.isCoveredKey(key)) extras.add(key);
                }
                int gridCols = Math.max(6, Math.min(12, (visualW - 16) / 34));
                specs = VisualKeyboardLayout.buildVirtualKeys(extras, gridCols);
                cols = gridCols;
                rows = Math.max(1f, (float) specs.stream().mapToDouble(s -> s.row() + s.height()).max().orElse(1.0));
                colUnit = Math.max(24f, Math.min(44f, (visualW - 16f) / cols));
                rowUnit = Math.max(13f, Math.min(14f, maxKeyAreaH / rows));
            }
            default -> throw new IllegalStateException();
        }

        int boardW = Math.round(cols * colUnit);
        int boardH = Math.round(rows * rowUnit);
        visualH = Math.min(maxDrawerH, boardH + 22);
        int gridLeft = visualX + (visualW - boardW) / 2;
        int gridTop = visualY + 20;

        if (visualTab == VisualKeyboardLayout.Tab.MOUSE) {
            mouseBodyX = gridLeft + Math.round(VisualKeyboardLayout.MOUSE_BODY_COL * colUnit);
            mouseBodyY = gridTop + Math.round(VisualKeyboardLayout.MOUSE_BODY_ROW * rowUnit);
            mouseBodyW = Math.round(VisualKeyboardLayout.MOUSE_BODY_WIDTH * colUnit);
            mouseBodyH = Math.round(VisualKeyboardLayout.MOUSE_BODY_HEIGHT * rowUnit);
        }

        Comparator<ConflictTarget> order = Comparator
            .<ConflictTarget>comparingInt(t -> t.severity().ordinal()).reversed()
            .thenComparing(ConflictTarget::label, String.CASE_INSENSITIVE_ORDER);

        for (var spec : specs) {
            List<ConflictTarget> raw = byKey.get(spec.keyName());
            List<ConflictTarget> entries;
            BindingConflict highest = BindingConflict.NONE;
            if (raw == null || raw.isEmpty()) {
                entries = List.of();
            } else {
                entries = new ArrayList<>(raw);
                entries.sort(order);
                for (var entry : entries) highest = higher(highest, entry.severity());
                entries = List.copyOf(entries);
            }
            int x1 = gridLeft + Math.round(spec.col() * colUnit);
            int x2 = gridLeft + Math.round((spec.col() + spec.width()) * colUnit);
            int y1 = gridTop + Math.round(spec.row() * rowUnit);
            int y2 = gridTop + Math.round((spec.row() + spec.height()) * rowUnit);
            int w = Math.max(9, x2 - x1 - 1);
            int h = Math.max(10, y2 - y1 - 1);
            if (y1 + h > visualY + visualH - 1) continue;
            var summary = new VisualKeySummary(spec, highest, entries);
            var button = new VisualKeyButton(summary, x1, y1, w, h);
            addWidget(button);
            visualWidgets.add(button);
            visualKeySummaries.put(button, summary);
            if (!entries.isEmpty()) visualKeyTargets.put(button, entries);
        }
    }

//? if mc >= 26
    private void renderVisualKeyboardDrawer(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? else
//?~     private void renderVisualKeyboardDrawer(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
        if (!visualKeyboardOpen) return;
        g.fill(visualX, visualY, visualX + visualW, visualY + visualH, ACTIVE_THEME.visualBg());
        graphicsLine(g, visualX + 6, visualX + visualW - 6, visualY + 18);
        g.fill(visualX, visualY + visualH - 1, visualX + visualW, visualY + visualH, TOOLTIP_BORDER);
        if (visualTab == VisualKeyboardLayout.Tab.MOUSE && mouseBodyW > 12 && mouseBodyH > 16) {
            renderMouseSilhouette(g, mouseBodyX, mouseBodyY, mouseBodyW, mouseBodyH);
        }
        int mx = isInVisualDrawer(mouseX, mouseY) ? mouseX : -1;
        int my = isInVisualDrawer(mouseX, mouseY) ? mouseY : -1;
        for (var widget : visualWidgets) {
//? if mc >= 26
            extractWidget26(widget, g, mx, my, delta);
//? else
//?~             widget.render(g, mx, my, delta);
//? end
        }
    }

//? if mc >= 26
    private static void renderMouseSilhouette(GuiGraphicsExtractor g, int x, int y, int w, int h) {
//? else
//?~     private static void renderMouseSilhouette(GuiGraphics g, int x, int y, int w, int h) {
//? end
        int fill = MOUSE_BODY_FILL;
        int r = x + w;
        int b = y + h;
        // Rounded/chamfered mouse body (3px top corners, 5px bottom corners)
        g.fill(x + 3, y, r - 3, y + 1, BORDER);
        g.fill(x + 2, y + 1, r - 2, y + 2, fill);
        g.fill(x + 1, y + 2, r - 1, y + 3, fill);
        g.fill(x, y + 3, r, b - 5, fill);
        g.fill(x + 1, b - 5, r - 1, b - 4, fill);
        g.fill(x + 2, b - 4, r - 2, b - 2, fill);
        g.fill(x + 3, b - 2, r - 3, b - 1, fill);
        g.fill(x + 5, b - 1, r - 5, b, BORDER);
        // Side outlines
        g.fill(x, y + 3, x + 1, b - 5, BORDER);
        g.fill(r - 1, y + 3, r, b - 5, BORDER);
        g.fill(x + 1, y + 1, x + 3, y + 2, BORDER);
        g.fill(r - 3, y + 1, r - 1, y + 2, BORDER);
        g.fill(x + 1, b - 5, x + 2, b - 3, BORDER);
        g.fill(r - 2, b - 5, r - 1, b - 3, BORDER);
        g.fill(x + 2, b - 3, x + 4, b - 2, BORDER);
        g.fill(r - 4, b - 3, r - 2, b - 2, BORDER);
        g.fill(x + 4, b - 2, x + 5, b - 1, BORDER);
        g.fill(r - 5, b - 2, r - 4, b - 1, BORDER);
        // Subtle divider separating button area from palm rest
        int divY = y + Math.round(h * 0.57f);
        g.fill(x + 2, divY, r - 2, divY + 1, BORDER);
    }

    private void filterByVisualKey(VisualKeyboardLayout.KeySpec spec) {
        String keyQuery = "#{" + displayKey(spec.keyName()) + "}";
        if (filterMode != FilterMode.ALL && filterMode != FilterMode.CONFLICTS) {
            filterMode = FilterMode.ALL;
            updateFilterButton();
        }
        if (page == Page.SETTINGS || page == Page.ABOUT || page == Page.DEBUG) {
            page = Page.BINDINGS;
        }
        scroll = navScroll = 0;
        if (search != null) search.setValue(keyQuery);
        else {
            query = keyQuery;
            rebuild(false);
        }
    }

    private List<Component> buildVisualKeyTooltip(AbstractWidget widget) {
        var summary = visualKeySummaries.get(widget);
        if (summary == null) return List.of();
        var entries = summary.entries();
        var lines = new ArrayList<Component>();
        String cap = summary.spec().label();
        String trigger = displayKey(summary.spec().keyName());
        String keyTitle = cap.equalsIgnoreCase(trigger) ? trigger : cap + " (" + trigger + ")";
        boolean selecting = conflictJumpWidget == widget;
        int selectedIdx = selecting && !entries.isEmpty() ? Math.floorMod(conflictJumpIndex, entries.size()) : -1;
        var header = Component.literal(keyTitle).withStyle(s -> s.withColor(ACCENT & 0xffffff).withBold(true));
        if (!entries.isEmpty()) {
            String countText = selecting ? (selectedIdx + 1) + "/" + entries.size() : String.valueOf(entries.size());
            header.append(Component.literal(" · " + countText).withStyle(s -> s.withColor(MUTED & 0xffffff).withBold(false)));
        }
        lines.add(header);
        if (entries.isEmpty()) {
            String emptyKey = filterMode == FilterMode.CONFLICTS
                ? "visual_keyboard.no_conflicts"
                : visualSingleOnly ? "visual_keyboard.no_single_key" : "visual_keyboard.unbound_key";
            lines.add(label(emptyKey).copy().withStyle(ChatFormatting.GRAY));
            return lines;
        }
        if (selecting) {
            lines.add(label("conflict.jump_hint").copy().withStyle(ChatFormatting.GRAY));
        }
        int maxVisible = 12;
        int start = 0;
        int end = Math.min(entries.size(), maxVisible);
        if (entries.size() > maxVisible && selectedIdx >= 0) {
            start = Math.max(0, Math.min(selectedIdx - maxVisible / 2, entries.size() - maxVisible));
            end = start + maxVisible;
        }
        if (start > 0) {
            lines.add(Component.literal("↑ ").append(label("visual_keyboard.more", start)).withStyle(ChatFormatting.GRAY));
        }
        for (int i = start; i < end; i++) {
            var entry = entries.get(i);
            int rgb = (entry.severity() == BindingConflict.NONE ? INK : conflictColor(entry.severity())) & 0xffffff;
            boolean selected = i == selectedIdx;
            lines.add(Component.literal(entry.label()).withStyle(s -> s
                .withColor(selected ? (ACCENT & 0xffffff) : rgb)
                .withBold(selected)));
        }
        if (end < entries.size()) {
            int remaining = entries.size() - end;
            var more = start > 0
                ? Component.literal("↓ ").append(label("visual_keyboard.more", remaining))
                : label("visual_keyboard.more", remaining).copy();
            lines.add(more.withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private final class VisualLegendSwatch extends ThemedButton {
        private final int color;

        VisualLegendSwatch(int color, int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), ignored -> {}, DEFAULT_NARRATION);
            this.color = color;
        }

//? if mc >= 1.21.9
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~         @Override public boolean mouseClicked(double mouseX, double mouseY, int button) { return false; }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            int stroke = (isHovered() || isFocused()) ? CAP_HOVER_STROKE : BORDER;
            g.fill(left, top, right, bottom, color);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);
        }
    }

    private final class VisualHelpButton extends ThemedButton {
        VisualHelpButton(int x, int y, int width, int height) {
            super(x, y, width, height, Component.literal("?"), ignored -> {}, DEFAULT_NARRATION);
        }

//? if mc >= 1.21.9
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }
//? else
//?~         @Override public boolean mouseClicked(double mouseX, double mouseY, int button) { return false; }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean hover = isHovered() || isFocused();
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            int stroke = hover ? HOVER_STROKE : BORDER;
            fillControl(g, left, top, right, bottom, hover, false, hover ? BUTTON_HOVER : BUTTON_SURFACE);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);
            int tx = left + (getWidth() - font.width(getMessage()) + 1) / 2;
            int ty = top + Math.max(1, (getHeight() - 7) / 2);
//? if mc >= 26
            g.text(font, getMessage(), tx, ty, hover ? ACCENT : MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, getMessage(), tx, ty, hover ? ACCENT : MUTED, TEXT_SHADOW);
//? end
        }
    }

    private final class VisualTabButton extends ThemedButton {
        private final VisualKeyboardLayout.Tab tab;

        VisualTabButton(VisualKeyboardLayout.Tab tab, Component text, int x, int y, int width, int height) {
            super(x, y, width, height, text, ignored -> {
                if (visualTab != tab) {
                    visualTab = tab;
                    rebuild(false);
                }
            }, DEFAULT_NARRATION);
            this.tab = tab;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean on = visualTab == tab;
            boolean hover = isHovered() || isFocused();
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            int fill = on ? TAB_ON_FILL : hover ? BUTTON_HOVER : BUTTON_SURFACE;
            int stroke = on ? ACCENT : hover ? HOVER_STROKE : BORDER;
            fillControl(g, left, top, right, bottom, hover, on, fill);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);
            int textColor = on ? ACCENT : hover ? INK : MUTED;
            int tx = left + (getWidth() - font.width(getMessage()) + 1) / 2;
            int ty = top + Math.max(1, (getHeight() - 7) / 2);
//? if mc >= 26
            g.text(font, getMessage(), tx, ty, textColor, TEXT_SHADOW);
//? else
//?~             g.drawString(font, getMessage(), tx, ty, textColor, TEXT_SHADOW);
//? end
        }
    }

    private final class VisualToggleButton extends ThemedButton {
        private final BooleanSupplier activeState;

        VisualToggleButton(Component text, int x, int y, int width, int height,
                           BooleanSupplier activeState, Runnable onToggle) {
            super(x, y, width, height, text, ignored -> onToggle.run(), DEFAULT_NARRATION);
            this.activeState = activeState;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean on = activeState.getAsBoolean();
            boolean hover = isHovered() || isFocused();
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            int fill = on ? TAB_ON_FILL : hover ? BUTTON_HOVER : BUTTON_SURFACE;
            int stroke = on ? ACCENT : hover ? HOVER_STROKE : BORDER;
            fillControl(g, left, top, right, bottom, hover, on, fill);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);
            int textColor = on ? ACCENT : hover ? INK : MUTED;
            int tx = left + (getWidth() - font.width(getMessage()) + 1) / 2;
            int ty = top + Math.max(1, (getHeight() - 7) / 2);
//? if mc >= 26
            g.text(font, getMessage(), tx, ty, textColor, TEXT_SHADOW);
//? else
//?~             g.drawString(font, getMessage(), tx, ty, textColor, TEXT_SHADOW);
//? end
        }
    }

    private final class VisualKeyButton extends ThemedButton {
        private final VisualKeySummary summary;

        VisualKeyButton(VisualKeySummary summary, int x, int y, int width, int height) {
            super(x, y, width, height, Component.literal(summary.spec().label()),
                ignored -> filterByVisualKey(summary.spec()), DEFAULT_NARRATION);
            this.summary = summary;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            boolean bound = !summary.entries().isEmpty();
            BindingConflict highest = summary.highest();
            boolean hover = isHovered() || isFocused();
            boolean jumpTarget = conflictJumpWidget == this;
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            int fill;
            int stroke;
            int textColor;
            if (filterMode == FilterMode.UNBOUND) {
                if (!bound) {
                    fill = CAP_BOUND_FILL;
                    stroke = ACCENT;
                    textColor = INK;
                } else {
                    fill = CAP_UNBOUND_FILL;
                    stroke = CAP_UNBOUND_STROKE;
                    textColor = CAP_UNBOUND_TEXT;
                }
            } else if (!bound) {
                fill = CAP_UNBOUND_FILL;
                stroke = CAP_UNBOUND_STROKE;
                textColor = CAP_UNBOUND_TEXT;
            } else if (highest == BindingConflict.NONE) {
                fill = CAP_BOUND_FILL;
                stroke = ACCENT;
                textColor = INK;
            } else {
                int c = conflictColor(highest);
                fill = (c & 0x00ffffff) | 0x40000000;
                stroke = c;
                textColor = c;
            }
            if (hover || jumpTarget) {
                stroke = jumpTarget ? ACCENT : CAP_HOVER_STROKE;
            }
            g.fill(left, top, right, bottom, fill);
            if (hover || jumpTarget) g.fill(left, top, right, bottom, CAP_HOVER_OVERLAY);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);

            int cx = left + getWidth() / 2;
            int cy = top + getHeight() / 2;
            var icon = summary.spec().icon();
            if (icon == VisualKeyboardLayout.Icon.WIN11) {
                client.icons().drawGlyph(g, "erbium:key/windows", cx - 3, cy - 3, symbol -> textColor);
            } else if (icon == VisualKeyboardLayout.Icon.COMMAND) {
                client.icons().drawGlyph(g, "erbium:key/command", cx - 4, cy - 4, symbol -> textColor);
            } else if (icon == VisualKeyboardLayout.Icon.MENU) {
                client.icons().drawGlyph(g, "erbium:key/menu", cx - 4, cy - 4, symbol -> textColor);
            } else {
                String label = fitText(getMessage(), Math.max(4, getWidth() - 4));
                int tx = left + (getWidth() - font.width(label) + 1) / 2;
                int ty = top + Math.max(1, (getHeight() - 7) / 2);
//? if mc >= 26
                g.text(font, label, tx, ty, textColor, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, label, tx, ty, textColor, TEXT_SHADOW);
//? end
            }
            if (summary.entries().size() > 1) {
                int dot = highest != BindingConflict.NONE ? conflictColor(highest) : ACCENT;
                g.fill(right - 4, top + 2, right - 2, top + 4, dot);
            }
        }
    }

    private static final int THEME_TAB_W = 14;
    private static final int THEME_TAB_H = 56;

    private void playUiClick() {
        if (done != null) done.playDownSound(minecraft.getSoundManager());
    }

    private void openThemeDrawer(ErbiumTheme theme) {
        if (theme == null || !theme.hasConfigDrawer()) return;
        commitDrafts();
        cancelCapture();
        closePopup();
        themeDrawerTarget = theme;
        themeDrawerOpenDropdown = null;
        buildPopup();
    }

    private int themeDrawerTabX() {
        return themeDrawerRight ? popupX - THEME_TAB_W : popupX + popupW;
    }

    private int themeDrawerTabY() {
        return popupY + (popupH - THEME_TAB_H) / 2;
    }

    private boolean isInThemeDrawerTab(double mx, double my) {
        if (themeDrawerTarget == null) return false;
        int tx = themeDrawerTabX();
        int ty = themeDrawerTabY();
        return mx >= tx && mx < tx + THEME_TAB_W && my >= ty && my < ty + THEME_TAB_H;
    }

//? if mc >= 26
    private void renderThemeDrawerTab(GuiGraphicsExtractor g, int mouseX, int mouseY) {
//? else
//?~     private void renderThemeDrawerTab(GuiGraphics g, int mouseX, int mouseY) {
//? end
        int tx = themeDrawerTabX();
        int ty = themeDrawerTabY();
        boolean hot = isInThemeDrawerTab(mouseX, mouseY);
        int fill = hot ? BUTTON_HOVER : TOOLTIP_SURFACE;
        int stroke = hot ? ACCENT : TOOLTIP_BORDER;
        int bevel = 8;
        for (int dy = 0; dy < THEME_TAB_H; dy++) {
            int inset = dy < bevel ? (bevel - dy) * THEME_TAB_W / bevel
                : dy >= THEME_TAB_H - bevel ? (dy - (THEME_TAB_H - bevel) + 1) * THEME_TAB_W / bevel
                : 0;
            inset = Math.min(THEME_TAB_W - 2, inset);
            int x0 = themeDrawerRight ? tx + inset : tx;
            int x1 = themeDrawerRight ? tx + THEME_TAB_W : tx + THEME_TAB_W - inset;
            if (x1 <= x0) continue;
            g.fill(x0, ty + dy, x1, ty + dy + 1, fill);
            if (dy == 0 || dy == THEME_TAB_H - 1) {
                g.fill(x0, ty + dy, x1, ty + dy + 1, stroke);
            } else if (themeDrawerRight) {
                g.fill(x0, ty + dy, x0 + 1, ty + dy + 1, stroke);
            } else {
                g.fill(x1 - 1, ty + dy, x1, ty + dy + 1, stroke);
            }
        }
        String arrow = themeDrawerRight ? "<" : ">";
        int ax = tx + (THEME_TAB_W - font.width(arrow)) / 2;
        int ay = ty + (THEME_TAB_H - font.lineHeight) / 2;
//? if mc >= 26
        g.text(font, arrow, ax, ay, hot ? ACCENT : INK, TEXT_SHADOW);
//? else
//?~         g.drawString(font, arrow, ax, ay, hot ? ACCENT : INK, TEXT_SHADOW);
//? end
    }

    private void buildThemeConfigDrawer(ErbiumTheme theme) {
        popupW = Math.min(256, Math.max(204, width * 32 / 100));
        popupH = height;
        popupY = 0;
        popupX = themeDrawerRight ? Math.max(0, width - popupW) : 0;

        var closeBtn = new OutlineButton(Component.literal("×"), popupX + popupW - 24, popupY + 4, 20, ButtonStyle.STANDARD, this::closePopup);
        addWidget(closeBtn);
        popupWidgets.add(closeBtn);

        int lx = popupX + 10;
        int lw = popupW - 20;
        int y = popupY + 34;

        var effects = theme.effectOptions();
        if (!effects.isEmpty()) {
            addPopupLabel(label("themes.drawer.effects"), lx, y, lw);
            y += 16;
            for (var eff : effects) {
                boolean enabled = client.themeEffectEnabled(theme.id(), eff.key());
                addPopupCheckbox(label(eff.labelKey()), lx, y, lw, enabled, () -> update(() -> {
                    client.setThemeEffectEnabled(theme.id(), eff.key(), !enabled);
                    applyThemeColors();
                    buildPopup();
                }));
                y += 24;
            }
        }

        if (theme == ErbiumThemes.ERBIUM_SEASONS) {
            y += 4;
            addPopupLabel(label("themes.drawer.seasons_time"), lx, y, lw);
            y += 16;
            var cfg = client.seasonsConfig();
            boolean festivalEnabled = cfg.festivalEnabled();
            addPopupCheckbox(label("themes.seasons.festival"), lx, y, lw, festivalEnabled, () -> {
                themeDrawerOpenDropdown = null;
                update(() -> {
                    client.saveSeasonsConfig(new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                        cfg.customTime(), cfg.season(), cfg.hour(), cfg.minute(), cfg.hemisphere(),
                        !festivalEnabled, festivalEnabled ? "" : cfg.customFestival()));
                    applyThemeColors();
                    buildPopup();
                });
            });
            y += 24;

            boolean custom = cfg.customTime();
            addPopupCheckbox(label("themes.seasons.custom_time"), lx, y, lw, custom, () -> {
                themeDrawerOpenDropdown = null;
                update(() -> {
                    client.saveSeasonsConfig(new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                        !custom, cfg.season(), cfg.hour(), cfg.minute(), cfg.hemisphere(),
                        cfg.festivalEnabled(), cfg.customFestival()));
                    applyThemeColors();
                    buildPopup();
                });
            });
            y += 24;

            int dropW = Math.max(76, lw * 52 / 100);
            int dropX = lx + lw - dropW;
            int lblW = Math.max(24, dropX - lx - 6);

            // Season / festival dropdown (active only when custom time is ON)
            int seasonY = y;
            addPopupLabel(label("themes.seasons.season"), lx, seasonY + 6, lblW);
            var activeFestival = festivalEnabled && !cfg.customFestival().isEmpty()
                ? io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.findFestival(cfg.customFestival())
                : null;
            Component seasonLabel = activeFestival != null
                ? activeFestival.label()
                : label("theme.erbium_seasons.season." + cfg.season().key());
            var seasonBtn = new OutlineButton(
                seasonLabel,
                dropX, seasonY, dropW, ButtonStyle.DROPDOWN, () -> {
                    themeDrawerOpenDropdown = "season".equals(themeDrawerOpenDropdown) ? null : "season";
                    buildPopup();
                });
            seasonBtn.active = custom;
            addWidget(seasonBtn);
            popupWidgets.add(seasonBtn);
            y += 24;

            // Hour dropdown (00-23, active only when custom time is ON)
            int hourY = y;
            addPopupLabel(label("themes.seasons.hour"), lx, hourY + 6, lblW);
            var hourBtn = new OutlineButton(
                Component.literal(String.format("%02d:00", cfg.hour())),
                dropX, hourY, dropW, ButtonStyle.DROPDOWN, () -> {
                    themeDrawerOpenDropdown = "hour".equals(themeDrawerOpenDropdown) ? null : "hour";
                    buildPopup();
                });
            hourBtn.active = custom;
            addWidget(hourBtn);
            popupWidgets.add(hourBtn);
            y += 24;

            // Minute slider (0-59, active only when custom time is ON)
            var minSlider = new MinuteSlider(lx, y, lw, cfg.minute(), custom, m -> {
                var latest = client.seasonsConfig();
                var next = new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                    latest.customTime(), latest.season(), latest.hour(), m, latest.hemisphere(),
                    latest.festivalEnabled(), latest.customFestival());
                io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.setConfig(next);
                applyThemeColors();
            }, m -> update(() -> {
                var latest = client.seasonsConfig();
                client.saveSeasonsConfig(new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                    latest.customTime(), latest.season(), latest.hour(), m, latest.hemisphere(),
                    latest.festivalEnabled(), latest.customFestival()));
                applyThemeColors();
            }));
            addWidget(minSlider);
            popupWidgets.add(minSlider);
            y += 26;

            // Hemisphere dropdown (Auto / North / South; DISABLED when custom time is ON)
            int hemiY = y;
            addPopupLabel(label("themes.seasons.hemisphere"), lx, hemiY + 6, lblW);
            var hemiBtn = new OutlineButton(
                label("themes.seasons.hemisphere." + cfg.hemisphere().key()),
                dropX, hemiY, dropW, ButtonStyle.DROPDOWN, () -> {
                    themeDrawerOpenDropdown = "hemisphere".equals(themeDrawerOpenDropdown) ? null : "hemisphere";
                    buildPopup();
                });
            hemiBtn.active = !custom;
            addWidget(hemiBtn);
            popupWidgets.add(hemiBtn);

            // Render open dropdown menu on top
            if ("season".equals(themeDrawerOpenDropdown) && custom) {
                var seasons = io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Season.values();
                var festivals = festivalEnabled
                    ? io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.registeredFestivals()
                    : List.<io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.FestivalOverride>of();
                int itemH = 19;
                int totalItems = seasons.length + festivals.size();
                int menuTop = seasonY + 20;
                int menuH = totalItems * itemH + 2;
                if (menuTop + menuH > height - 6) menuTop = Math.max(popupY + 28, seasonY - menuH);
                themeDropX = dropX; themeDropY = Math.min(seasonY, menuTop); themeDropW = dropW; themeDropH = Math.max(seasonY + 20, menuTop + menuH) - themeDropY;
                addOpaqueDropdownBackdrop(dropX, menuTop, dropW, menuH, -1);
                int my = menuTop + 1;
                for (var s : seasons) {
                    addOpaqueDropdownOption(label("theme.erbium_seasons.season." + s.key()),
                        dropX + 1, my, dropW - 2, itemH, activeFestival == null && s == cfg.season(), () -> {
                            themeDrawerOpenDropdown = null;
                            update(() -> {
                                client.saveSeasonsConfig(new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                                    cfg.customTime(), s, cfg.hour(), cfg.minute(), cfg.hemisphere(),
                                    cfg.festivalEnabled(), ""));
                                applyThemeColors();
                                buildPopup();
                            });
                        });
                    my += itemH;
                }
                for (var fest : festivals) {
                    addOpaqueDropdownOption(fest.label(),
                        dropX + 1, my, dropW - 2, itemH, activeFestival != null && fest.id().equals(activeFestival.id()), () -> {
                            themeDrawerOpenDropdown = null;
                            update(() -> {
                                client.saveSeasonsConfig(new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                                    cfg.customTime(), cfg.season(), cfg.hour(), cfg.minute(), cfg.hemisphere(),
                                    cfg.festivalEnabled(), fest.id()));
                                applyThemeColors();
                                buildPopup();
                            });
                        });
                    my += itemH;
                }
            } else if ("hour".equals(themeDrawerOpenDropdown) && custom) {
                int cols = 4, rows = 6, cellH = 18;
                int menuW = Math.max(dropW, 136);
                int menuX = Math.min(popupX + popupW - menuW - 6, Math.max(popupX + 6, dropX + dropW - menuW));
                int menuTop = hourY + 20;
                int menuH = rows * cellH + 2;
                if (menuTop + menuH > height - 6) menuTop = Math.max(popupY + 28, hourY - menuH);
                themeDropX = menuX; themeDropY = Math.min(hourY, menuTop); themeDropW = menuW; themeDropH = Math.max(hourY + 20, menuTop + menuH) - themeDropY;
                addOpaqueDropdownBackdrop(menuX, menuTop, menuW, menuH, -1);
                int cellW = (menuW - 2) / cols;
                for (int h = 0; h < 24; h++) {
                    int col = h % cols;
                    int row = h / cols;
                    int cx = menuX + 1 + col * cellW;
                    int cy = menuTop + 1 + row * cellH;
                    int cw = col == cols - 1 ? (menuX + menuW - 1 - cx) : cellW;
                    int chosenHour = h;
                    addOpaqueDropdownOption(Component.literal(String.format("%02d", h)),
                        cx, cy, cw, cellH, h == cfg.hour(), () -> {
                            themeDrawerOpenDropdown = null;
                            update(() -> {
                                client.saveSeasonsConfig(new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                                    cfg.customTime(), cfg.season(), chosenHour, cfg.minute(), cfg.hemisphere(),
                                    cfg.festivalEnabled(), cfg.customFestival()));
                                applyThemeColors();
                                buildPopup();
                            });
                        });
                }
            } else if ("hemisphere".equals(themeDrawerOpenDropdown) && !custom) {
                var hemis = io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Hemisphere.values();
                int itemH = 19;
                int menuTop = hemiY + 20;
                int menuH = hemis.length * itemH + 2;
                if (menuTop + menuH > height - 6) menuTop = Math.max(popupY + 28, hemiY - menuH);
                themeDropX = dropX; themeDropY = Math.min(hemiY, menuTop); themeDropW = dropW; themeDropH = Math.max(hemiY + 20, menuTop + menuH) - themeDropY;
                addOpaqueDropdownBackdrop(dropX, menuTop, dropW, menuH, -1);
                int my = menuTop + 1;
                for (var h : hemis) {
                    addOpaqueDropdownOption(label("themes.seasons.hemisphere." + h.key()),
                        dropX + 1, my, dropW - 2, itemH, h == cfg.hemisphere(), () -> {
                            themeDrawerOpenDropdown = null;
                            update(() -> {
                                client.saveSeasonsConfig(new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
                                    cfg.customTime(), cfg.season(), cfg.hour(), cfg.minute(), h,
                                    cfg.festivalEnabled(), cfg.customFestival()));
                                applyThemeColors();
                                buildPopup();
                            });
                        });
                    my += itemH;
                }
            }
        }
    }

    private final class MinuteSlider extends SettingsSlider {
        private int minute;
        private final java.util.function.IntConsumer onPreview;
        private final java.util.function.IntConsumer onCommit;
        private boolean sliding;

        MinuteSlider(int x, int y, int width, int minute, boolean enabled,
                     java.util.function.IntConsumer onPreview, java.util.function.IntConsumer onCommit) {
            super(x, y, width, label("themes.seasons.minute"));
            this.minute = Math.max(0, Math.min(59, minute));
            this.onPreview = onPreview;
            this.onCommit = onCommit;
            this.active = enabled;
        }

        private void slide(double x) {
            double r = Math.max(0.0, Math.min(1.0, (x - trackLeft()) / trackSpan()));
            int next = Math.max(0, Math.min(59, (int) Math.round(r * 59.0)));
            if (next != minute) {
                minute = next;
                onPreview.accept(minute);
            }
        }

//? if mc >= 26
//? if mc >= 26.4
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
//? else
//?~         @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? end
//? else
//?~         @Override public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
            boolean highlighted = active && (isHovered() || isFocused() || sliding);
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            fillControl(g, left, top, right, bottom, highlighted, false, highlighted ? BUTTON_HOVER : BUTTON_SURFACE);
            int stroke = !active ? (BORDER & 0x00ffffff) | 0x48000000
                : (0x40000000 | ((highlighted ? (HILITE & 0xffffff) : ACCENT) & 0xffffff));
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);

            int tLeft = trackLeft();
            int tRight = trackRight();
            int span = trackSpan();
            int cy = top + getHeight() / 2;
            int thumbX = tLeft + (int) Math.round(span * (minute / 59.0));
            int textCol = active ? INK : (MUTED & 0x00ffffff) | 0x80000000;
            int fillCol = active ? ACCENT : (MUTED & 0x00ffffff) | 0x60000000;

//? if mc >= 26
            g.text(font, fitText(this, getMessage(), Math.max(8, tLeft - left - 12)), left + 8, top + 6, textCol, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, getMessage(), Math.max(8, tLeft - left - 12)), left + 8, top + 6, textCol, TEXT_SHADOW);
//? end
            g.fill(tLeft, cy - 1, tRight, cy + 1, BORDER);
            if (thumbX > tLeft) g.fill(tLeft, cy - 1, thumbX, cy + 1, fillCol);
            g.fill(thumbX - 2, cy - 5, thumbX + 3, cy + 5, !active ? fillCol : highlighted ? HILITE : ACCENT);
            drawValue(g, Component.literal(String.format("%02d", minute)), textCol);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (!active) return;
            if (event.x() >= trackLeft() - 4 && event.x() <= trackRight() + 4) {
                sliding = true;
                slide(event.x());
            }
        }

        @Override protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            if (active && sliding) slide(event.x());
        }

        @Override public void onRelease(MouseButtonEvent event) {
            if (!sliding) return;
            sliding = false;
            onCommit.accept(minute);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             if (!active) return;
//?~             if (mouseX >= trackLeft() - 4 && mouseX <= trackRight() + 4) {
//?~                 sliding = true;
//?~                 slide(mouseX);
//?~             }
//?~         }
//?~
//?~         @Override protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
//?~             if (active && sliding) slide(mouseX);
//?~         }
//?~
//?~         @Override public void onRelease(double mouseX, double mouseY) {
//?~             if (!sliding) return;
//?~             sliding = false;
//?~             onCommit.accept(minute);
//?~         }
//? end
    }

    private void buildThemesTab(int left, int top, int available) {
        int gridTop = top + 20;
        int columns = profileColumns(available);
        int cardWidth = Math.max(48, (available - (columns - 1) * PROFILE_CARD_GAP) / columns);
        int step = PROFILE_CARD_HEIGHT + PROFILE_CARD_GAP;
        themeDragGridLeft = left;
        themeDragGridTop = gridTop;
        themeDragCardW = cardWidth;
        themeDragColumns = columns;
        List<ErbiumTheme> shown = visibleThemes();
        for (int i = 0; i < shown.size(); i++) {
            int x = left + i % columns * (cardWidth + PROFILE_CARD_GAP);
            int y = gridTop + i / columns * step;
            if (!visible(y, PROFILE_CARD_HEIGHT)) continue;
            ErbiumTheme theme = shown.get(i);
            boolean active = ACTIVE_THEME.id().equals(theme.id());
            var card = new ThemeCardButton(theme, i, x, y, cardWidth, PROFILE_CARD_HEIGHT, true, active);
            addWidget(card);
            paneWidgets.add(card);

            boolean canConfigure = theme.hasConfigDrawer();
            var cfgBtn = new ThemedButton(x + cardWidth - 22, y + 4, 18, 18, Component.empty(), ignored -> {
                if (!canConfigure) return;
                openThemeDrawer(theme);
            }, s -> s.get()) {
//? if mc >= 26
                @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~                 @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                    int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                    boolean hot = active && (isHovered() || isFocused());
                    g.fill(bx, by, br, bb, hot ? BUTTON_HOVER : SURFACE);
                    int bc = !active ? (BORDER & 0x00ffffff) | 0x48000000 : hot ? ACCENT : BORDER;
                    g.fill(bx, by, br, by + 1, bc);
                    g.fill(bx, bb - 1, br, bb, bc);
                    g.fill(bx, by + 1, bx + 1, bb - 1, bc);
                    g.fill(br - 1, by + 1, br, bb - 1, bc);
                    int col = !active ? (MUTED & 0x00ffffff) | 0x60000000 : hot ? ACCENT : INK;
                    client.icons().drawGlyph(g, "erbium:advanced", bx + 3, by + 4, symbol -> symbol == 'B' ? bc : col);
                }
            };
            cfgBtn.active = canConfigure;
            setThemedTooltip(cfgBtn, label(canConfigure ? "themes.configure" : "themes.no_options"));
            addWidget(cfgBtn);
            paneWidgets.add(0, cfgBtn);
        }
    }

    private void buildAchievementsTab(int left, int top, int width) {
        int y = top + 20;
        for (ErbiumAchievement achievement : ErbiumAchievements.sortedForDisplay(client)) {
            if (visible(y, 48)) {
                boolean unlocked = client.hasAchievement(achievement.id());
                var card = new AchievementCardButton(achievement, left, y, width, 48, unlocked);
                addWidget(card);
                paneWidgets.add(card);
            }
            y += 54;
        }
    }

//? if mc >= 26
    private void drawPixelStar(GuiGraphicsExtractor g, int x, int y, int color) {
//? else
//?~     private void drawPixelStar(GuiGraphics g, int x, int y, int color) {
//? end
        client.icons().drawGlyph(g, "erbium:rarity_star", x, y, symbol -> color);
    }

//? if mc >= 26
    private void drawPixelDiamond(GuiGraphicsExtractor g, int x, int y, int rimColor, int coreColor) {
//? else
//?~     private void drawPixelDiamond(GuiGraphics g, int x, int y, int rimColor, int coreColor) {
//? end
        client.icons().drawGlyph(g, "erbium:rarity_diamond", x, y,
            symbol -> symbol == 'O' ? coreColor : rimColor);
    }

    private static int pearlIridescentRgb(double phase) {
        double p = phase - Math.floor(phase);
        int c0, c1;
        double t;
        if (p < 1.0 / 3.0) {
            c0 = 0xffadc9; // erbium pink
            c1 = 0xf4f2fa; // silver white
            t = p * 3.0;
        } else if (p < 2.0 / 3.0) {
            c0 = 0xf4f2fa; // silver white
            c1 = 0xc8a2ff; // soft lavender
            t = (p - 1.0 / 3.0) * 3.0;
        } else {
            c0 = 0xc8a2ff; // soft lavender
            c1 = 0xffadc9; // erbium pink
            t = (p - 2.0 / 3.0) * 3.0;
        }
        int r = (int) Math.round(((c0 >> 16) & 0xff) * (1.0 - t) + ((c1 >> 16) & 0xff) * t);
        int g = (int) Math.round(((c0 >> 8) & 0xff) * (1.0 - t) + ((c1 >> 8) & 0xff) * t);
        int b = (int) Math.round((c0 & 0xff) * (1.0 - t) + (c1 & 0xff) * t);
        return (r << 16) | (g << 8) | b;
    }

    private void buildIconPickerPopup(String current, Consumer<String> onSelect, Runnable onClose) {
        popupW = Math.max(200, Math.min(width - 12, 336));
        popupH = Math.max(156, Math.min(height - 12, 268));
        popupX = Math.max(4, (width - popupW) / 2);
        popupY = Math.max(4, (height - popupH) / 2);

        // Top bar: Search bar across top + close button (no Clear button here; inspector has Clear)
        var searchBox = new SearchField(popupX + 10, popupY + 4, popupW - 40, 20, label("unified.icon_search_hint"));
        searchBox.setMaxLength(64);
        searchBox.setValue(wheelIconSearch);
        searchBox.setResponder(q -> {
            if (!q.equals(wheelIconSearch)) {
                wheelIconSearch = q;
                wheelIconPage = 0;
                wheelIconSearchFocused = true;
                buildPopup();
            }
        });
        addWidget(searchBox);
        popupWidgets.add(searchBox);
        if (wheelIconSearchFocused) setFocused(searchBox);

        var close = new PopupCloseButton(popupX + popupW - 24, popupY + 5, onClose);
        setThemedTooltip(close, label("close"));
        addWidget(close);
        popupWidgets.add(close);

        // merge all icos
        List<ErbiumIcons.Icon> merged = new ArrayList<>(client.icons().all());
        merged.addAll(client.icons().allItems());

        // build ns list: erbium, minecraft... others
        LinkedHashSet<String> nsSet = new LinkedHashSet<>();
        boolean hasErbium = false, hasMinecraft = false;
        List<String> otherNs = new ArrayList<>();
        for (ErbiumIcons.Icon ic : merged) {
            String ns = ic.namespace();
            if ("erbium".equals(ns)) hasErbium = true;
            else if ("minecraft".equals(ns)) hasMinecraft = true;
            else if (nsSet.add(ns)) otherNs.add(ns);
        }
        otherNs.sort(String::compareToIgnoreCase);
        List<String> namespaces = new ArrayList<>();
        if (hasErbium) namespaces.add("erbium");
        if (hasMinecraft) namespaces.add("minecraft");
        namespaces.addAll(otherNs);

        String rawQ = wheelIconSearch.trim();
        String q = rawQ.toLowerCase(Locale.ROOT);
        boolean searching = !q.isEmpty();

        List<ErbiumIcons.Icon> filtered;
        int gridTop;
        if (searching) {
            wheelIconNsOverflow = false;
            wheelIconNsMaxOffset = 0;
            filtered = merged.stream().filter(ic -> {
                if (ic.id().toLowerCase(Locale.ROOT).contains(q)) return true;
                String disp = ic.displayName();
                if (disp.toLowerCase(Locale.ROOT).contains(q) || JechSearch.contains(disp, rawQ)) return true;
                if (ic instanceof ErbiumIcons.ItemIcon ii) {
                    return ii.itemKey().toLowerCase(Locale.ROOT).contains(q);
                }
                return JechSearch.contains(ic.id(), rawQ);
            }).toList();
            gridTop = popupY + 32;
        } else {
            if (unifiedIconPickerNs == null || !namespaces.contains(unifiedIconPickerNs)) {
                unifiedIconPickerNs = namespaces.isEmpty() ? null : namespaces.get(0);
            }
            int[] tabWidths = new int[namespaces.size()];
            int totalTabsW = 0;
            for (int ti = 0; ti < namespaces.size(); ti++) {
                tabWidths[ti] = Math.min(86, font.width(namespaces.get(ti)) + 12);
                totalTabsW += tabWidths[ti] + (ti > 0 ? 4 : 0);
            }
            int availTabsW = popupW - 20;
            int tabY = popupY + 30;
            wheelIconNsOverflow = totalTabsW > availTabsW;
            if (!wheelIconNsOverflow) {
                wheelIconNsOffset = 0;
                wheelIconNsMaxOffset = 0;
                int tabX = popupX + 10;
                for (int ti = 0; ti < namespaces.size(); ti++) {
                    String ns = namespaces.get(ti);
                    boolean activeNs = ns.equals(unifiedIconPickerNs);
                    var nsBtn = new OutlineButton(Component.literal(ns), tabX, tabY, tabWidths[ti],
                        activeNs ? ButtonStyle.ADD : ButtonStyle.STANDARD, () -> {
                            unifiedIconPickerNs = ns;
                            wheelIconPage = 0;
                            wheelIconSearchFocused = false;
                            buildPopup();
                        });
                    addWidget(nsBtn);
                    popupWidgets.add(nsBtn);
                    tabX += tabWidths[ti] + 4;
                }
            } else {
                int arrowW = 18;
                int stripLeft = popupX + 10 + arrowW + 3;
                int stripRight = popupX + popupW - 10 - arrowW - 3;
                int stripW = Math.max(40, stripRight - stripLeft);
                int maxOff = namespaces.size() - 1;
                int tailW = 0;
                for (int ti = namespaces.size() - 1; ti >= 0; ti--) {
                    int nextW = tailW + tabWidths[ti] + (tailW > 0 ? 4 : 0);
                    if (nextW > stripW) break;
                    tailW = nextW;
                    maxOff = ti;
                }
                wheelIconNsMaxOffset = Math.max(0, maxOff);
                wheelIconNsOffset = Math.max(0, Math.min(wheelIconNsOffset, wheelIconNsMaxOffset));

                var prevNs = new OutlineButton(Component.literal("<"), popupX + 10, tabY, arrowW, ButtonStyle.STANDARD, () -> {
                    if (wheelIconNsOffset > 0) {
                        wheelIconNsOffset--;
                        wheelIconSearchFocused = false;
                        buildPopup();
                    }
                });
                prevNs.active = wheelIconNsOffset > 0;
                addWidget(prevNs);
                popupWidgets.add(prevNs);

                int tabX = stripLeft;
                for (int ti = wheelIconNsOffset; ti < namespaces.size(); ti++) {
                    int tw = tabWidths[ti];
                    if (tabX + tw > stripRight && tabX > stripLeft) break;
                    String ns = namespaces.get(ti);
                    boolean activeNs = ns.equals(unifiedIconPickerNs);
                    var nsBtn = new OutlineButton(Component.literal(ns), tabX, tabY, Math.min(tw, stripRight - tabX),
                        activeNs ? ButtonStyle.ADD : ButtonStyle.STANDARD, () -> {
                            unifiedIconPickerNs = ns;
                            wheelIconPage = 0;
                            wheelIconSearchFocused = false;
                            buildPopup();
                        });
                    addWidget(nsBtn);
                    popupWidgets.add(nsBtn);
                    tabX += tw + 4;
                }

                var nextNs = new OutlineButton(Component.literal(">"), popupX + popupW - 10 - arrowW, tabY, arrowW, ButtonStyle.STANDARD, () -> {
                    if (wheelIconNsOffset < wheelIconNsMaxOffset) {
                        wheelIconNsOffset++;
                        wheelIconSearchFocused = false;
                        buildPopup();
                    }
                });
                nextNs.active = wheelIconNsOffset < wheelIconNsMaxOffset;
                addWidget(nextNs);
                popupWidgets.add(nextNs);
            }
            String activeNs = unifiedIconPickerNs;
            filtered = activeNs == null ? List.of() : merged.stream().filter(ic -> ic.namespace().equals(activeNs)).toList();
            gridTop = popupY + 56;
        }

        // Unified 22x22 icon grid
        int cell = 24;
        int gridBottom = popupY + popupH - 28;
        int cols = Math.max(4, (popupW - 20) / cell);
        int rowsCount = Math.max(2, (gridBottom - gridTop) / cell);
        int perPage = cols * rowsCount;
        int pages = Math.max(1, (filtered.size() + perPage - 1) / perPage);
        wheelIconTotalPages = pages;
        wheelIconPage = Math.max(0, Math.min(wheelIconPage, pages - 1));
        int start = wheelIconPage * perPage;
        int end = Math.min(filtered.size(), start + perPage);
        int gridW = cols * cell - 2;
        int gridX0 = popupX + (popupW - gridW) / 2;

        for (int idx = start; idx < end; idx++) {
            int local = idx - start;
            int c = local % cols;
            int r = local / cols;
            ErbiumIcons.Icon icon = filtered.get(idx);
            String iconId = icon.id();
            boolean selected = iconId.equals(current);
            int gx = gridX0 + c * cell;
            int gy = gridTop + r * cell;
            var slot = new ThemedButton(gx, gy, 22, 22, Component.empty(), ignored -> {
                onSelect.accept(iconId);
            }, s -> s.get()) {
//? if mc >= 26
                @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~                 @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
                    int bx = getX(), by = getY(), br = bx + getWidth(), bb = by + getHeight();
                    boolean hover = isHovered() || isFocused();
                    g.fill(bx, by, br, bb, selected ? ACTIVE_FILL : hover ? BUTTON_HOVER : SIDEBAR_SURFACE);
                    int bc = selected || hover ? ACCENT : BORDER;
                    g.fill(bx, by, br, by + 1, bc);
                    g.fill(bx, bb - 1, br, bb, bc);
                    g.fill(bx, by + 1, bx + 1, bb - 1, bc);
                    g.fill(br - 1, by + 1, br, bb - 1, bc);
                    ErbiumIcons.draw(g, icon, ACTIVE_THEME, bx + 3, by + 3, 16);
                }
            };
            List<Component> slotTip = new ArrayList<>();
            String iconDisplay = icon.displayName();
            if (!iconDisplay.equals(iconId)) slotTip.add(Component.literal(iconDisplay));
            slotTip.add(Component.literal(iconId));
            if (icon instanceof ErbiumIcons.ItemIcon itemIcon) {
                if (itemIcon.needsInWorldPreview()) {
                    slotTip.add(label("unified.item_in_world_only"));
                } else if (itemIcon.is2dFallback()) {
                    slotTip.add(label("unified.item_2d_preview"));
                }
            }
            setThemedTooltip(slot, slotTip);
            addWidget(slot);
            popupWidgets.add(slot);
        }

        int navY = popupY + popupH - 24;
        var prev = new OutlineButton(Component.literal("<"), popupX + 10, navY, 24, ButtonStyle.STANDARD, () -> {
            wheelIconPage = Math.floorMod(wheelIconPage - 1, pages);
            wheelIconSearchFocused = false;
            buildPopup();
        });
        prev.active = pages > 1;
        var pageLbl = new OutlineButton(Component.literal((wheelIconPage + 1) + " / " + pages),
            popupX + 38, navY, popupW - 76, ButtonStyle.STANDARD, () -> {});
        pageLbl.active = false;
        var next = new OutlineButton(Component.literal(">"), popupX + popupW - 34, navY, 24, ButtonStyle.STANDARD, () -> {
            wheelIconPage = Math.floorMod(wheelIconPage + 1, pages);
            wheelIconSearchFocused = false;
            buildPopup();
        });
        next.active = pages > 1;
        addWidget(prev);
        popupWidgets.add(prev);
        addWidget(pageLbl);
        popupWidgets.add(pageLbl);
        addWidget(next);
        popupWidgets.add(next);
    }

    private Section sectionForRow(ClientErbium.Row row) {
        if (row == null) return null;
        for (Section s : sections) {
            for (ClientErbium.Row r : s.rows()) {
                if (r.ref().equals(row.ref())) return s;
            }
        }
        return null;
    }

//? if mc >= 26
    private boolean drawProviderBadgeIcon(GuiGraphicsExtractor g, ClientErbium.Row row, int x, int y) {
//? else
//?~     private boolean drawProviderBadgeIcon(GuiGraphics g, ClientErbium.Row row, int x, int y) {
//? end
        Section sec = sectionForRow(row);
        if (sec != null) {
            if (sec.remote()) {
                drawRemoteIcon(g, x, y, sec, false);
                return true;
            }
            if (sec.external()) {
                drawExternalIcon(g, sec.externalProvider(), x, y);
                return true;
            }
            if (sec.badge() != null) {
                drawCategoryBadge(g, sec, x, y);
                return true;
            }
        }
        if (row.malilib() != null) { drawExternalIcon(g, row.externalProvider() != null ? row.externalProvider() : "MaLiLib", x, y); return true; }
        if (row.ref().startsWith("emi:")) { drawExternalIcon(g, EmiKeys.providerName(), x, y); return true; }
        if (row.ref().startsWith("ipn:")) { drawExternalIcon(g, "libIPN", x, y); return true; }
        if (row.ref().startsWith("external:") || row.ref().startsWith("user:")) {
            if (row.externalProvider() == null && row.ref().startsWith("external:")) {
                drawSourceBadgeIcon(g, x, y, SourceBadge.ERBIUM);
            } else {
                drawExternalIcon(g, "Erbium", x, y);
            }
            return true;
        }
        drawSourceBadgeIcon(g, x, y, SourceBadge.MINECRAFT);
        return true;
    }

    private final class ConflictRowChip extends ThemedButton {
        private final ConflictItem item;

        ConflictRowChip(ConflictItem item, int x, int y, int width, int height, Runnable onJump) {
            super(x, y, width, height, Component.literal(item.name()), ignored -> onJump.run(), DEFAULT_NARRATION);
            this.item = item;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            boolean hover = isHovered() || isFocused();
            int bc = hover ? ACCENT : BORDER;
            g.fill(left, top, right, bottom, hover ? BUTTON_HOVER : BUTTON_SURFACE);
            g.fill(left, top, right, top + 1, bc);
            g.fill(left, bottom - 1, right, bottom, bc);
            g.fill(left, top + 1, left + 1, bottom - 1, bc);
            g.fill(right - 1, top + 1, right, bottom - 1, bc);
            int dot = conflictColor(item.severity());
            g.fill(left + 4, top + 7, left + 8, top + 11, dot);
            int tx = left + 11;
            int avail = Math.max(8, right - tx - 4);
            boolean showCat = client.conflictOptions().conflictShowCategory();
            String labelText = showCat ? item.category() + ":" + item.name() : item.name();
            String fitted = fitText(Component.literal(labelText), avail, tx, top, avail, getHeight(),
                Component.literal(labelText));
//? if mc >= 26
            g.text(font, fitText(this, Component.literal(displayShortcut(item.shortcut())), avail), tx, top + 17, MUTED, TEXT_SHADOW);
            g.text(font, fitted, tx, top + 4, hover ? ACCENT : INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, Component.literal(displayShortcut(item.shortcut())), avail), tx, top + 17, MUTED, TEXT_SHADOW);
//?~             g.drawString(font, fitted, tx, top + 4, hover ? ACCENT : INK, TEXT_SHADOW);
//? end
        }
    }

    private final class WheelEditorWidget extends ThemedButton {
        private final List<ClientErbium.Row> group;
        private final int page;
        private final int selectedIdx;
        private final int swapIdx;
        private final java.util.function.IntConsumer onSelect;

        WheelEditorWidget(int x, int y, int width, int height, List<ClientErbium.Row> group, int page,
                          int selectedIdx, int swapIdx, java.util.function.IntConsumer onSelect) {
            super(x, y, width, height, Component.empty(), ignored -> {}, DEFAULT_NARRATION);
            this.group = group;
            this.page = page;
            this.selectedIdx = selectedIdx;
            this.swapIdx = swapIdx;
            this.onSelect = onSelect;
        }

        private int hitSlot(double mx, double my) {
            int cx = getX() + getWidth() / 2;
            int cy = getY() + getHeight() / 2;
            double dx = mx - cx;
            double dy = my - cy;
            double r = Math.hypot(dx, dy);
            int outerR = Math.min(getWidth(), getHeight()) / 2 - 4;
            int innerR = Math.max(14, outerR * 36 / 100);
            if (r < innerR || r > outerR) return -1;
            int start = page * WheelOverlay.PAGE_SIZE;
            int count = Math.min(WheelOverlay.PAGE_SIZE, Math.max(0, group.size() - start));
            if (count <= 0) return -1;
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
            if (angle < 0) angle += Math.PI * 2.0;
            double span = (Math.PI * 2.0) / count;
            int local = Math.min(count - 1, (int) Math.floor(((angle + span * 0.5) % (Math.PI * 2.0)) / span));
            return start + local;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            int hit = hitSlot(event.x(), event.y());
            if (hit >= 0) onSelect.accept(hit);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             int hit = hitSlot(mouseX, mouseY);
//?~             if (hit >= 0) onSelect.accept(hit);
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            g.fill(left, top, right, bottom, SIDEBAR_SURFACE);
            g.fill(left, top, right, top + 1, BORDER);
            g.fill(left, bottom - 1, right, bottom, BORDER);
            g.fill(left, top + 1, left + 1, bottom - 1, BORDER);
            g.fill(right - 1, top + 1, right, bottom - 1, BORDER);

            int cx = left + getWidth() / 2;
            int cy = top + getHeight() / 2;
            int outerR = Math.min(getWidth(), getHeight()) / 2 - 4;
            int innerR = Math.max(14, outerR * 36 / 100);
            int start = page * WheelOverlay.PAGE_SIZE;
            int count = Math.min(WheelOverlay.PAGE_SIZE, Math.max(0, group.size() - start));
            if (count <= 0) return;

            int hoverIdx = isHovered() ? hitSlot(mx, my) : -1;
            double span = (Math.PI * 2.0) / count;
            int normalFill = 0x84181418;
            int hoverFill = 0xa8262026;
            int centerFill = 0x74161316;
            int selFill = (ACCENT & 0x00ffffff) | 0x70000000;
            int swapFill = (WARNING & 0x00ffffff) | 0x70000000;
            int borderC = (TOOLTIP_BORDER & 0x00ffffff) | 0xcc000000;
            int accentC = (ACCENT & 0x00ffffff) | 0xff000000;

            for (int dy = -outerR; dy <= outerR; dy++) {
                double y = dy + 0.5;
                double maxXSq = (double) outerR * outerR - y * y;
                if (maxXSq < 0) continue;
                int maxX = (int) Math.ceil(Math.sqrt(maxXSq));
                int runStart = 0;
                int runColor = 0;
                for (int dx = -maxX; dx <= maxX + 1; dx++) {
                    int pc = 0;
                    if (dx <= maxX) {
                        double x = dx + 0.5;
                        double r = Math.hypot(x, y);
                        if (r < innerR) {
                            pc = centerFill;
                        } else if (r <= outerR) {
                            double angle = Math.atan2(y, x) + Math.PI / 2.0;
                            if (angle < 0) angle += Math.PI * 2.0;
                            double shifted = (angle + span * 0.5) % (Math.PI * 2.0);
                            int local = Math.min(count - 1, (int) (shifted / span));
                            int absIdx = start + local;
                            double pos = shifted - local * span;
                            double edge = Math.min(pos, span - pos) * r;
                            boolean isSel = absIdx == selectedIdx;
                            boolean isSwap = absIdx == swapIdx;
                            boolean isHov = absIdx == hoverIdx;
                            if (r >= outerR - 1.5 || r <= innerR + 1.5 || (count > 1 && edge <= 0.8)) {
                                pc = isSwap ? WARNING : (isSel || isHov) ? accentC : borderC;
                            } else {
                                pc = isSwap ? swapFill : isSel ? selFill : isHov ? hoverFill : normalFill;
                            }
                        }
                    }
                    if (pc != runColor) {
                        if (runColor != 0) g.fill(cx + runStart, cy + dy, cx + dx, cy + dy + 1, runColor);
                        runStart = dx;
                        runColor = pc;
                    }
                }
            }

            double midR = (innerR + outerR) * 0.52;
            for (int i = 0; i < count; i++) {
                int absIdx = start + i;
                ClientErbium.Row rItem = group.get(absIdx);
                double theta = -Math.PI / 2.0 + i * span;
                int sx = cx + (int) Math.round(Math.cos(theta) * midR);
                int sy = cy + (int) Math.round(Math.sin(theta) * midR);
                ErbiumIcons.Icon icon = client.icons().get(client.wheelIcon(rItem.ref()));
                String custom = client.wheelName(rItem.ref());
                String text = custom.isEmpty() ? rItem.name() : custom;
                String shortText = fitText(Component.literal(text), Math.max(26, outerR / 2));
                if (icon != null) {
                    ErbiumIcons.draw(g, icon, ACTIVE_THEME, sx - 7, sy - 7, 14);
                } else {
//? if mc >= 26
                    g.text(font, shortText, sx - font.width(shortText) / 2, sy - font.lineHeight / 2, 0xfff5f0eb, true);
//? else
//?~                     g.drawString(font, shortText, sx - font.width(shortText) / 2, sy - font.lineHeight / 2, 0xfff5f0eb, true);
//? end
                }
                if (rItem.gesture() == Gesture.WHEEL_DEFAULT) {
                    int bx = cx + (int) Math.round(Math.cos(theta) * (outerR - 7));
                    int by = cy + (int) Math.round(Math.sin(theta) * (outerR - 7));
//? if mc >= 26
                    g.text(font, "★", bx - font.width("★") / 2, by - font.lineHeight / 2, 0xffffdf57, true);
//? else
//?~                     g.drawString(font, "★", bx - font.width("★") / 2, by - font.lineHeight / 2, 0xffffdf57, true);
//? end
                }
            }
            int focusIdx = hoverIdx >= 0 ? hoverIdx : selectedIdx;
            String centerTop = swapIdx >= 0 ? label("unified.wheel_swap_pick").getString() : "#" + (focusIdx + 1);
            ClientErbium.Row focusRow = focusIdx >= 0 && focusIdx < group.size() ? group.get(focusIdx) : null;
            String focusCustom = focusRow != null ? client.wheelName(focusRow.ref()) : "";
            String centerSub = focusRow != null ? fitText(Component.literal(focusCustom.isEmpty() ? focusRow.name() : focusCustom), innerR * 2 - 8) : "";
//? if mc >= 26
            g.text(font, centerTop, cx - font.width(centerTop) / 2, cy - (centerSub.isEmpty() ? font.lineHeight / 2 : font.lineHeight), swapIdx >= 0 ? WARNING : ACCENT, true);
            if (!centerSub.isEmpty()) g.text(font, centerSub, cx - font.width(centerSub) / 2, cy + 1, 0xfff5f0eb, true);
//? else
//?~             g.drawString(font, centerTop, cx - font.width(centerTop) / 2, cy - (centerSub.isEmpty() ? font.lineHeight / 2 : font.lineHeight), swapIdx >= 0 ? WARNING : ACCENT, true);
//?~             if (!centerSub.isEmpty()) g.drawString(font, centerSub, cx - font.width(centerSub) / 2, cy + 1, 0xfff5f0eb, true);
//? end
        }
    }

    private final class ProfileWheelPreviewWidget extends ThemedButton {
        private final List<ProfileLibrary.Card> cards;
        private final int page;
        private final int selectedIdx;
        private final String shortTargetId;
        private final java.util.function.IntConsumer onSelect;

        ProfileWheelPreviewWidget(int x, int y, int w, int h, List<ProfileLibrary.Card> cards, int page,
                                  int selectedIdx, String shortTargetId, java.util.function.IntConsumer onSelect) {
            super(x, y, w, h, Component.empty(), ignored -> {}, DEFAULT_NARRATION);
            this.cards = cards;
            this.page = page;
            this.selectedIdx = selectedIdx;
            this.shortTargetId = shortTargetId == null ? "" : shortTargetId;
            this.onSelect = onSelect;
        }

        private int hitSlot(double mx, double my) {
            int cx = getX() + getWidth() / 2;
            int cy = getY() + getHeight() / 2;
            double dx = mx - cx;
            double dy = my - cy;
            double r = Math.hypot(dx, dy);
            int outerR = Math.min(getWidth(), getHeight()) / 2 - 4;
            int innerR = Math.max(14, outerR * 36 / 100);
            if (r < innerR || r > outerR) return -1;
            int start = page * WheelOverlay.PAGE_SIZE;
            int count = Math.min(WheelOverlay.PAGE_SIZE, Math.max(0, cards.size() - start));
            if (count <= 0) return -1;
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
            if (angle < 0) angle += Math.PI * 2.0;
            double span = (Math.PI * 2.0) / count;
            int local = Math.min(count - 1, (int) Math.floor(((angle + span * 0.5) % (Math.PI * 2.0)) / span));
            return start + local;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            int hit = hitSlot(event.x(), event.y());
            if (hit >= 0) onSelect.accept(hit);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             int hit = hitSlot(mouseX, mouseY);
//?~             if (hit >= 0) onSelect.accept(hit);
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int mx, int my, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            g.fill(left, top, right, bottom, SIDEBAR_SURFACE);
            g.fill(left, top, right, top + 1, BORDER);
            g.fill(left, bottom - 1, right, bottom, BORDER);
            g.fill(left, top + 1, left + 1, bottom - 1, BORDER);
            g.fill(right - 1, top + 1, right, bottom - 1, BORDER);

            int cx = left + getWidth() / 2;
            int cy = top + getHeight() / 2;
            int outerR = Math.min(getWidth(), getHeight()) / 2 - 4;
            int innerR = Math.max(14, outerR * 36 / 100);
            int start = page * WheelOverlay.PAGE_SIZE;
            int count = Math.min(WheelOverlay.PAGE_SIZE, Math.max(0, cards.size() - start));
            if (count <= 0) {
                Component empty = label("profiles.wheel.empty");
                String txt = fitText(empty, Math.max(16, getWidth() - 12));
//? if mc >= 26
                g.text(font, txt, cx - font.width(txt) / 2, cy - font.lineHeight / 2, MUTED, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, txt, cx - font.width(txt) / 2, cy - font.lineHeight / 2, MUTED, TEXT_SHADOW);
//? end
                return;
            }

            int hoverIdx = isHovered() ? hitSlot(mx, my) : -1;
            double span = (Math.PI * 2.0) / count;
            int normalFill = 0x84181418;
            int hoverFill = 0xa8262026;
            int centerFill = 0x74161316;
            int selFill = (ACCENT & 0x00ffffff) | 0x70000000;
            int borderC = (TOOLTIP_BORDER & 0x00ffffff) | 0xcc000000;
            int accentC = (ACCENT & 0x00ffffff) | 0xff000000;

            for (int dy = -outerR; dy <= outerR; dy++) {
                double y = dy + 0.5;
                double maxXSq = (double) outerR * outerR - y * y;
                if (maxXSq < 0) continue;
                int maxX = (int) Math.ceil(Math.sqrt(maxXSq));
                int runStart = 0;
                int runColor = 0;
                for (int dx = -maxX; dx <= maxX + 1; dx++) {
                    int pc = 0;
                    if (dx <= maxX) {
                        double x = dx + 0.5;
                        double r = Math.hypot(x, y);
                        if (r < innerR) {
                            pc = centerFill;
                        } else if (r <= outerR) {
                            double angle = Math.atan2(y, x) + Math.PI / 2.0;
                            if (angle < 0) angle += Math.PI * 2.0;
                            double shifted = (angle + span * 0.5) % (Math.PI * 2.0);
                            int local = Math.min(count - 1, (int) (shifted / span));
                            int absIdx = start + local;
                            double pos = shifted - local * span;
                            double edge = Math.min(pos, span - pos) * r;
                            boolean isSel = absIdx == selectedIdx;
                            boolean isHov = absIdx == hoverIdx;
                            if (r >= outerR - 1.5 || r <= innerR + 1.5 || (count > 1 && edge <= 0.8)) {
                                pc = (isSel || isHov) ? accentC : borderC;
                            } else {
                                pc = isSel ? selFill : isHov ? hoverFill : normalFill;
                            }
                        }
                    }
                    if (pc != runColor) {
                        if (runColor != 0) g.fill(cx + runStart, cy + dy, cx + dx, cy + dy + 1, runColor);
                        runStart = dx;
                        runColor = pc;
                    }
                }
            }

            double midR = (innerR + outerR) * 0.52;
            for (int i = 0; i < count; i++) {
                int absIdx = start + i;
                ProfileLibrary.Card c = cards.get(absIdx);
                double theta = -Math.PI / 2.0 + i * span;
                int sx = cx + (int) Math.round(Math.cos(theta) * midR);
                int sy = cy + (int) Math.round(Math.sin(theta) * midR);
                ErbiumIcons.Icon icon = c.iconId() != null && !c.iconId().isBlank() ? client.icons().get(c.iconId()) : null;
                if (icon != null) {
                    ErbiumIcons.draw(g, icon, ACTIVE_THEME, sx - 7, sy - 7, 14);
                } else if (c.isUser()) {
                    client.icons().drawPlayerHead(g, ACTIVE_THEME, sx - 7, sy - 7, 14, 0xfff5f0eb);
                } else if (c.isDefault()) {
                    client.icons().drawGlyph(g, "erbium:profile/default", sx - 8, sy - 8, symbol -> 0xfff5f0eb);
                } else {
                    String shortText = fitText(Component.literal(c.name()), Math.max(26, outerR / 2));
//? if mc >= 26
                    g.text(font, shortText, sx - font.width(shortText) / 2, sy - font.lineHeight / 2, 0xfff5f0eb, true);
//? else
//?~                     g.drawString(font, shortText, sx - font.width(shortText) / 2, sy - font.lineHeight / 2, 0xfff5f0eb, true);
//? end
                }
                if (c.id().equals(shortTargetId)) {
                    int bx = cx + (int) Math.round(Math.cos(theta) * (outerR - 7));
                    int by = cy + (int) Math.round(Math.sin(theta) * (outerR - 7));
//? if mc >= 26
                    g.text(font, "★", bx - font.width("★") / 2, by - font.lineHeight / 2, 0xffffdf57, true);
//? else
//?~                     g.drawString(font, "★", bx - font.width("★") / 2, by - font.lineHeight / 2, 0xffffdf57, true);
//? end
                }
            }
            int focusIdx = hoverIdx >= 0 ? hoverIdx : selectedIdx;
            ProfileLibrary.Card focusCard = focusIdx >= 0 && focusIdx < cards.size() ? cards.get(focusIdx) : null;
            String centerTop = "#" + (focusIdx + 1);
            String centerSub = focusCard != null ? fitText(Component.literal(focusCard.name()), innerR * 2 - 8) : "";
//? if mc >= 26
            g.text(font, centerTop, cx - font.width(centerTop) / 2, cy - (centerSub.isEmpty() ? font.lineHeight / 2 : font.lineHeight), ACCENT, true);
            if (!centerSub.isEmpty()) g.text(font, centerSub, cx - font.width(centerSub) / 2, cy + 1, 0xfff5f0eb, true);
//? else
//?~             g.drawString(font, centerTop, cx - font.width(centerTop) / 2, cy - (centerSub.isEmpty() ? font.lineHeight / 2 : font.lineHeight), ACCENT, true);
//?~             if (!centerSub.isEmpty()) g.drawString(font, centerSub, cx - font.width(centerSub) / 2, cy + 1, 0xfff5f0eb, true);
//? end
        }
    }

    private final class WheelIconOptionButton extends ThemedButton {
        private final ErbiumIcons.Icon icon;
        private final boolean selected;

        WheelIconOptionButton(ErbiumIcons.Icon icon, Component text, int x, int y, int width, int height,
                              boolean selected, Runnable click) {
            super(x, y, width, height, text, ignored -> click.run(), DEFAULT_NARRATION);
            this.icon = icon;
            this.selected = selected;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            boolean hover = isHovered() || isFocused();
            int fill = selected ? ACTIVE_FILL : hover ? BUTTON_HOVER : BUTTON_SURFACE;
            int stroke = selected ? ACCENT : hover ? HOVER_STROKE : BORDER;
            fillControl(g, left, top, right, bottom, hover, selected, fill);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);
            if (selected) g.fill(left + 1, top + 1, left + 3, bottom - 1, ACCENT);
            int textX = left + 8;
            if (icon != null) {
                ErbiumIcons.draw(g, icon, ACTIVE_THEME, left + 6, top + (getHeight() - 16) / 2, 16);
                textX = left + 26;
            }
            int avail = Math.max(12, right - textX - 6);
            String fitted = fitText(getMessage(), avail, textX, top, avail, getHeight(), getMessage());
            int textY = top + (getHeight() - font.lineHeight) / 2;
//? if mc >= 26
            g.text(font, fitted, textX, textY, selected ? ACCENT : INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitted, textX, textY, selected ? ACCENT : INK, TEXT_SHADOW);
//? end
        }
    }

    private final class ThemeCardButton extends ThemedButton {
        private final ErbiumTheme theme;
        private final int index;
        private final boolean unlocked;
        private final boolean selected;

        ThemeCardButton(ErbiumTheme theme, int index, int x, int y, int width, int height,
                        boolean unlocked, boolean selected) {
            super(x, y, width, height, theme.displayName(), ignored -> {
                if (!themeQuery.isBlank() && !selected) {
                    update(() -> {
                        client.selectTheme(theme.id());
                        applyThemeColors();
                    });
                }
            }, DEFAULT_NARRATION);
            this.theme = theme;
            this.index = index;
            this.unlocked = unlocked;
            this.selected = selected;
            this.active = unlocked;
        }

//? if mc >= 1.21.9
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (unlocked && themeQuery.isBlank() && isMouseOver(event.x(), event.y())
                    && "key.mouse.left".equals(InputConstants.Type.MOUSE.getOrCreate(event.button()).getName())) {
                playDownSound(minecraft.getSoundManager());
                ErbiumScreen.this.setFocused(null);
                dragCandidateThemeId = theme.id();
                draggingThemeId = null;
                themeDragStartX = themeDragMouseX = event.x();
                themeDragStartY = themeDragMouseY = event.y();
                themeDragTargetIndex = index;
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
//? else
//?~         @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
//?~             if (unlocked && themeQuery.isBlank() && isMouseOver(mouseX, mouseY)
//?~                     && "key.mouse.left".equals(InputConstants.Type.MOUSE.getOrCreate(button).getName())) {
//?~                 playDownSound(minecraft.getSoundManager());
//?~                 ErbiumScreen.this.setFocused(null);
//?~                 dragCandidateThemeId = theme.id();
//?~                 draggingThemeId = null;
//?~                 themeDragStartX = themeDragMouseX = mouseX;
//?~                 themeDragStartY = themeDragMouseY = mouseY;
//?~                 themeDragTargetIndex = index;
//?~                 return true;
//?~             }
//?~             return super.mouseClicked(mouseX, mouseY, button);
//?~         }
//? end

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            boolean isDraggingSelf = draggingThemeId != null && draggingThemeId.equals(theme.id());
            boolean isDropTarget = draggingThemeId != null && !isDraggingSelf && themeDragTargetIndex == index;
            boolean hover = unlocked && draggingThemeId == null && (isHovered() || isFocused());
            int fill = isDraggingSelf ? (SURFACE & 0x00ffffff) | 0x44000000
                : selected ? ACTIVE_FILL : hover ? BUTTON_HOVER : BUTTON_SURFACE;
            int stroke = isDropTarget ? ACCENT : selected ? ACCENT : hover ? HOVER_STROKE : BORDER;
            fillControl(g, left, top, right, bottom, hover, selected && !isDraggingSelf, fill);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);
            if (isDropTarget) g.fill(left, top, left + 3, bottom, ACCENT);
            else if (selected && !isDraggingSelf) g.fill(left + 1, top + 1, left + 3, bottom - 1, ACCENT);

            ErbiumToast.drawThemeSwatchIcon(g, theme.previewColors(), left + 8, top + 8);

            int textX = left + 30;
            int titleW = Math.max(16, (right - 26) - textX);
            Component nameComp = theme.displayName();
            if (selected) nameComp = nameComp.copy().withStyle(ChatFormatting.BOLD);
            String fittedName = fitText(nameComp, titleW, textX, top + 8, titleW, 12, nameComp);
//? if mc >= 26
            g.text(font, fittedName, textX, top + 10, unlocked ? (selected ? ACCENT : INK) : MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fittedName, textX, top + 10, unlocked ? (selected ? ACCENT : INK) : MUTED, TEXT_SHADOW);
//? end

            int descW = Math.max(16, right - left - 16);
            Component hintComp = label(theme.unlockHintKey());
            String fittedHint = fitText(hintComp, descW, left + 8, top + 28, descW, 12, hintComp);
//? if mc >= 26
            g.text(font, fittedHint, left + 8, top + 30, MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fittedHint, left + 8, top + 30, MUTED, TEXT_SHADOW);
//? end

            Component status = label(selected ? "themes.active" : unlocked ? "themes.owned" : "themes.locked");
            int statusColor = selected ? ACCENT : MUTED;
//? if mc >= 26
            g.text(font, status, left + 8, top + 45, statusColor, TEXT_SHADOW);
//? else
//?~             g.drawString(font, status, left + 8, top + 45, statusColor, TEXT_SHADOW);
//? end
        }
    }

    private final class AchievementCardButton extends ThemedButton {
        private final ErbiumAchievement achievement;
        private final boolean unlocked;

        AchievementCardButton(ErbiumAchievement achievement, int x, int y, int width, int height, boolean unlocked) {
            super(x, y, width, height, label(achievement.titleKey()), ignored -> {}, DEFAULT_NARRATION);
            this.achievement = achievement;
            this.unlocked = unlocked;
            this.active = false;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            int cardW = right - left;
            int cardH = bottom - top;
            boolean hover = isMouseOver(x, y);
            ErbiumAchievement.Rarity rarity = achievement.rarity();
            double seconds = System.nanoTime() * 1.0e-9;
            boolean collector = rarity.isCollector();
            boolean fiberCollector = collector && ErbiumAchievements.TESTER.id().equals(achievement.id());
            int rarityColor = collector
                ? (ACTIVE_THEME.isLight()
                    ? (fiberCollector ? 0xff4d56c8 : 0xffa83878)
                    : (0xff000000 | collectorShimmerRgb(fiberCollector, seconds * 0.22)))
                : rarity.color(ACTIVE_THEME.isLight());
            int accentRgb = rarityColor & 0xffffff;

            fillControl(g, left, top, right, bottom, hover, false, hover ? BUTTON_HOVER : BUTTON_SURFACE);

            int stroke = BORDER;
            if (unlocked) {
                if (collector) {
                    int segs = 12;
                    for (int s = 0; s < segs; s++) {
                        int sx0 = left + 1 + (cardW - 2) * s / segs;
                        int sx1 = left + 1 + (cardW - 2) * (s + 1) / segs;
                        int segRgb = collectorShimmerRgb(fiberCollector, seconds * 0.18 + s / (double) segs);
                        int a = hover ? 0x36000000 : 0x24000000;
                        g.fill(sx0, top + 1, sx1, bottom - 1, a | segRgb);
                    }
                    stroke = 0xd8000000 | collectorShimmerRgb(fiberCollector, seconds * 0.25);
                } else {
                    int tintAlpha = hover ? 0x26000000 : 0x16000000;
                    g.fill(left + 1, top + 1, right - 1, bottom - 1, tintAlpha | accentRgb);
                    stroke = switch (rarity) {
                        case COMMON -> 0xc8000000 | accentRgb;
                        case UNCOMMON -> {
                            float breath = 0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(seconds * 1.75));
                            yield (Math.round(breath * 255f) << 24) | accentRgb;
                        }
                        default -> 0xb8000000 | accentRgb;
                    };
                }
            }

            // 4-star (Epic), 5-star (Legendary), & 5-star Collector: periodic background light sweep
            if (unlocked && rarity.stars() >= 4) {
                double period = collector ? 3.2 : rarity == ErbiumAchievement.Rarity.LEGENDARY ? 3.8 : 4.4;
                double phase = (seconds % period) / period;
                if (phase < 0.45) {
                    double progress = phase / 0.45;
                    int sweepCenter = left + (int) Math.round(progress * (cardW + 64)) - 32;
                    int bright = collector ? collectorShimmerRgb(fiberCollector, seconds * 0.45 + 0.33) : lightenRgb(accentRgb);
                    drawBackgroundSweep(g, left + 1, top + 1, right - 1, bottom - 1, sweepCenter, bright);
                }
            }

            // 5-star Collector: iridescent floating diamond motes
            if (unlocked && collector && cardW > 48) {
                for (int i = 0; i < 8; i++) {
                    double wave = Math.sin(seconds * (1.8 + i * 0.37) + i * 1.5);
                    if (wave <= 0.15) continue;
                    int alpha = Math.min(230, (int) Math.round(((wave - 0.15) / 0.85) * 215)) << 24;
                    int px = left + 36 + ((i * 47 + 13) % Math.max(12, cardW - 48));
                    int py = top + 5 + ((i * 23 + 9) % Math.max(8, cardH - 10));
                    int moteRgb = collectorShimmerRgb(fiberCollector, seconds * 0.3 + i * 0.19);
                    int c = alpha | moteRgb;
                    g.fill(px, py, px + 1, py + 1, c);
                    if (wave > 0.6) {
                        int soft = ((alpha >>> 1) & 0xff000000) | (fiberCollector ? 0xeaf8ff : 0xf4f2fa);
                        g.fill(px - 1, py, px, py + 1, soft);
                        g.fill(px + 1, py, px + 2, py + 1, soft);
                        g.fill(px, py - 1, px + 1, py, soft);
                        g.fill(px, py + 1, px + 1, py + 2, soft);
                    }
                }
            } else if (unlocked && rarity == ErbiumAchievement.Rarity.LEGENDARY && cardW > 48) {
                // 5-star (Legendary): subtle twinkling starlight particles
                int sparkleRgb = lightenRgb(accentRgb);
                for (int i = 0; i < 6; i++) {
                    double wave = Math.sin(seconds * (2.1 + i * 0.43) + i * 1.7);
                    if (wave <= 0.25) continue;
                    int alpha = Math.min(220, (int) Math.round(((wave - 0.25) / 0.75) * 200)) << 24;
                    int px = left + 36 + ((i * 53 + 17) % Math.max(12, cardW - 48));
                    int py = top + 6 + ((i * 29 + 7) % Math.max(8, cardH - 12));
                    int c = alpha | sparkleRgb;
                    g.fill(px, py, px + 1, py + 1, c);
                    if (wave > 0.75) {
                        int soft = (alpha >>> 1) & 0xff000000 | sparkleRgb;
                        g.fill(px - 1, py, px, py + 1, soft);
                        g.fill(px + 1, py, px + 2, py + 1, soft);
                        g.fill(px, py - 1, px + 1, py, soft);
                        g.fill(px, py + 1, px + 1, py + 2, soft);
                    }
                }
            }

            // Card border
            if (unlocked && collector) {
                int segs = 16;
                for (int s = 0; s < segs; s++) {
                    int bx0 = left + cardW * s / segs;
                    int bx1 = left + cardW * (s + 1) / segs;
                    int topC = 0xff000000 | collectorShimmerRgb(fiberCollector, seconds * 0.25 + s / (double) segs);
                    int botC = 0xff000000 | collectorShimmerRgb(fiberCollector, seconds * 0.25 + 0.5 - s / (double) segs);
                    g.fill(bx0, top, bx1, top + 1, topC);
                    g.fill(bx0, bottom - 1, bx1, bottom, botC);
                }
                int vSegs = 6;
                for (int s = 0; s < vSegs; s++) {
                    int by0 = top + 1 + (cardH - 2) * s / vSegs;
                    int by1 = top + 1 + (cardH - 2) * (s + 1) / vSegs;
                    int leftC = 0xff000000 | collectorShimmerRgb(fiberCollector, seconds * 0.25 + s * 0.14);
                    int rightC = 0xff000000 | collectorShimmerRgb(fiberCollector, seconds * 0.25 + 0.5 + s * 0.14);
                    g.fill(left, by0, left + 1, by1, leftC);
                    g.fill(right - 1, by0, right, by1, rightC);
                    g.fill(left + 1, by0, left + 4, by1, leftC);
                }
            } else {
                g.fill(left, top, right, top + 1, stroke);
                g.fill(left, bottom - 1, right, bottom, stroke);
                g.fill(left, top + 1, left + 1, bottom - 1, stroke);
                g.fill(right - 1, top + 1, right, bottom - 1, stroke);
            }

            if (unlocked && !collector) {
                if (rarity == ErbiumAchievement.Rarity.UNCOMMON) {
                    // 2-star: slow breathing border glow & left stripe
                    float breath = 0.55f + 0.45f * (0.5f + 0.5f * (float) Math.sin(seconds * 1.75));
                    int barAlpha = Math.round(breath * 255f) << 24;
                    int glowAlpha = Math.round(breath * 70f) << 24;
                    g.fill(left + 1, top + 1, left + 4, bottom - 1, barAlpha | accentRgb);
                    g.fill(left + 1, top + 1, right - 1, top + 2, glowAlpha | accentRgb);
                    g.fill(left + 1, bottom - 2, right - 1, bottom - 1, glowAlpha | accentRgb);
                } else if (rarity.stars() >= 3) {
                    // 3/4/5-star: looping border sheen
                    g.fill(left + 1, top + 1, left + 4, bottom - 1, 0xff000000 | accentRgb);
                    int span = Math.max(1, cardW + 44);
                    int pos = (int) Math.floorMod(Math.round(seconds * 72.0), span) - 22;
                    drawBorderSheen(g, left + 1, right - 1, top, left + pos, accentRgb);
                    drawBorderSheen(g, left + 1, right - 1, bottom - 1, right - pos, accentRgb);
                } else {
                    // 1-star (Common): static clean stripe, no animation
                    g.fill(left + 1, top + 1, left + 4, bottom - 1, 0xff000000 | accentRgb);
                }
            }

            ErbiumToast.drawAchievementIcon(g, achievement.icon(), left + 10, top + (cardH - 16) / 2, !unlocked);

            // Top-right rarity indicator: Collector uses independent diamond badges; others use 5 stars (x/5)
            String rarityLabel = collector
                ? label(rarity.labelKey()).getString()
                : rarity.stars() + "/" + ErbiumAchievement.MAX_RARITY;
            int rarityTextW = font.width(rarityLabel);
            int starsW = ErbiumAchievement.MAX_RARITY * 7 - 2;
            int rarityRight = right - 10;
            int starsX = rarityRight - rarityTextW - 5 - starsW;
            int starColor = unlocked ? rarityColor : 0xff8a7d65;
            if (collector) {
                for (int i = 0; i < ErbiumAchievement.MAX_RARITY; i++) {
                    int rim = unlocked
                        ? (0xff000000 | collectorShimmerRgb(fiberCollector, seconds * 0.25 + i * 0.16))
                        : 0xff9a8a9c;
                    int core = unlocked ? (fiberCollector ? 0xffebf9ff : 0xfffff7fc) : 0xff6e6270;
                    drawPixelDiamond(g, starsX + i * 7, top + 9, rim, core);
                }
            } else {
                for (int i = 0; i < ErbiumAchievement.MAX_RARITY; i++) {
                    drawPixelStar(g, starsX + i * 7, top + 9, i < rarity.stars() ? starColor : BORDER);
                }
            }
//? if mc >= 26
            g.text(font, rarityLabel, rarityRight - rarityTextW, top + 8, unlocked ? starColor : MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, rarityLabel, rarityRight - rarityTextW, top + 8, unlocked ? starColor : MUTED, TEXT_SHADOW);
//? end

            int textX = left + 34;
            int rightLimit = starsX - 8;
            if (!unlocked && achievement.isRetired()) {
                Component retired = label("achievements.retired");
                int rw = font.width(retired);
                int rx = rightLimit - rw;
                if (rx > textX + 24) {
//? if mc >= 26
                    g.text(font, retired, rx, top + 8, WARNING, TEXT_SHADOW);
//? else
//?~                     g.drawString(font, retired, rx, top + 8, WARNING, TEXT_SHADOW);
//? end
                    rightLimit = rx - 6;
                }
            }

            boolean showTitle = unlocked || achievement.showsTitleWhenLocked();
            boolean showDesc = unlocked || achievement.showsDescWhenLocked();

            int titleW = Math.max(16, rightLimit - textX);
            Component resolvedTitle = ErbiumAchievements.titleComponent(achievement, client, unlocked);
            Component titleComp = showTitle
                ? (unlocked ? resolvedTitle.copy().withStyle(ChatFormatting.BOLD) : resolvedTitle)
                : label("achievements.locked_title");
            int titleColor = unlocked ? rarityColor : MUTED;
            String fittedTitle = fitText(titleComp, titleW, textX, top + 6, titleW, 12, titleComp);
//? if mc >= 26
            g.text(font, fittedTitle, textX, top + 8, titleColor, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fittedTitle, textX, top + 8, titleColor, TEXT_SHADOW);
//? end

            String unlockDate = unlocked ? formatUnlockDate(client.achievementUnlockedAt(achievement.id())) : null;
            int dateReserve = 0;
            if (unlockDate != null) {
                int dateW = font.width(unlockDate);
                int dateX = right - 10 - dateW;
                if (dateX > textX + 40) {
//? if mc >= 26
                    g.text(font, unlockDate, dateX, top + 26, MUTED, TEXT_SHADOW);
//? else
//?~                     g.drawString(font, unlockDate, dateX, top + 26, MUTED, TEXT_SHADOW);
//? end
                    dateReserve = dateW + 8;
                }
            }

            int descW = Math.max(16, right - textX - 10 - dateReserve);
            Component descComp = showDesc ? label(achievement.descriptionKey()) : label("achievements.locked_desc");
            String fittedDesc = fitText(descComp, descW, textX, top + 24, descW, 14, descComp);
//? if mc >= 26
            g.text(font, fittedDesc, textX, top + 26, unlocked ? INK : MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fittedDesc, textX, top + 26, unlocked ? INK : MUTED, TEXT_SHADOW);
//? end
        }

        private static String formatUnlockDate(String raw) {
            if (raw == null || raw.isBlank()) return null;
            try {
                return java.time.Instant.parse(raw).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
            } catch (RuntimeException ignored) {
                return raw.length() >= 10 ? raw.substring(0, 10) : raw;
            }
        }

//? if mc >= 26
        private void drawBackgroundSweep(GuiGraphicsExtractor g, int minX, int minY, int maxX, int maxY, int center, int rgb) {
//? else
//?~         private void drawBackgroundSweep(GuiGraphics g, int minX, int minY, int maxX, int maxY, int center, int rgb) {
//? end
            int bands = 4;
            int stepH = Math.max(1, (maxY - minY) / bands);
            for (int row = 0; row < bands; row++) {
                int y0 = minY + row * stepH;
                int y1 = row == bands - 1 ? maxY : Math.min(maxY, y0 + stepH);
                int cx = center - row * 4;
                int a1 = Math.max(minX, cx - 18), b1 = Math.min(maxX, cx + 18);
                if (b1 > a1) g.fill(a1, y0, b1, y1, 0x16000000 | rgb);
                int a2 = Math.max(minX, cx - 8), b2 = Math.min(maxX, cx + 8);
                if (b2 > a2) g.fill(a2, y0, b2, y1, 0x24000000 | rgb);
            }
        }

//? if mc >= 26
        private void drawBorderSheen(GuiGraphicsExtractor g, int minX, int maxX, int y, int center, int rgb) {
//? else
//?~         private void drawBorderSheen(GuiGraphics g, int minX, int maxX, int y, int center, int rgb) {
//? end
            int bright = lightenRgb(rgb);
            int a1 = Math.max(minX, center - 16), b1 = Math.min(maxX, center + 16);
            if (b1 > a1) g.fill(a1, y, b1, y + 1, 0x55000000 | bright);
            int a2 = Math.max(minX, center - 8), b2 = Math.min(maxX, center + 8);
            if (b2 > a2) g.fill(a2, y, b2, y + 1, 0xaa000000 | bright);
            int a3 = Math.max(minX, center - 3), b3 = Math.min(maxX, center + 3);
            if (b3 > a3) g.fill(a3, y, b3, y + 1, 0xff000000 | bright);
        }

        private static int collectorShimmerRgb(boolean fiber, double phase) {
            return fiber ? io.github.zct_studio.erbium.client.themes.OpticalFiberTheme.fiberIridescentRgb(phase)
                : pearlIridescentRgb(phase);
        }

        private int lightenRgb(int rgb) {
            int r = Math.min(255, ((rgb >>> 16) & 0xff) + 75);
            int g = Math.min(255, ((rgb >>> 8) & 0xff) + 75);
            int b = Math.min(255, (rgb & 0xff) + 75);
            return (r << 16) | (g << 8) | b;
        }
    }

    @Override public void removed() {
        vanillaControlsPending = false;
        if (namingProfile != null) setFocused(null);
        pressedProfile = null;
        commitDrafts();
        Compats.flushAll();
        super.removed();
    }

    @Override public boolean shouldCloseOnEsc() { return !serverReview; }
    @Override public void onClose() {
        if (serverReview) return;
        finishProfileChanges(() -> client.screen(parent));
    }
    @Override public boolean isPauseScreen() { return true; }
}
