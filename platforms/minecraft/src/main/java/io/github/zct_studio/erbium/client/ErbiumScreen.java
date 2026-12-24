// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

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
import io.github.zct_studio.erbium.compats.rei.ReiKeys;
import io.github.zct_studio.erbium.compats.ipn.IpnKeys;
import io.github.zct_studio.erbium.core.BindingConflict;
import io.github.zct_studio.erbium.core.ErbiumLog; // [CHRISTMAS_1_4_0]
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
        GENERAL(
                "....XXX....",
                ".X..XXX..X.",
                ".XX.XXX.XX.",
                "..XXXXXXX..",
                "XXXX...XXXX",
                "XXXX...XXXX",
                "XXXX...XXXX",
                "..XXXXXXX..",
                ".XX.XXX.XX.",
                ".X..XXX..X.",
                "....XXX...."
        ),
        PROFILES(
                ".XXXX........",
                "X....X.......",
                "X.....XXXXXX.",
                "X...........X",
                "XXXXXXXXXXXXX",
                "X...........X",
                "X..XXX.XXX..X",
                "X..X.X.X.X..X",
                "X..XXX.XXX..X",
                "X...........X",
                ".XXXXXXXXXXX."
        ),
        BINDINGS(
                "...........",
                "...........",
                "XXXXXXXXXXX",
                "X.........X",
                "X.X.X.X.X.X",
                "X.........X",
                "X.X.XXX.X.X",
                "X.........X",
                "XXXXXXXXXXX",
                "...........",
                "..........."
        ),
        PERSONALIZATION(
                "........XX.",
                ".......XXXX",
                "......XX.XX",
                ".....XX.XX.",
                "....XX.XX..",
                "...XX.XX...",
                "..XX.XX....",
                ".XX.XX.....",
                ".XXXX......",
                ".XXX.......",
                "XXX........"
        ),
        CONFLICTS(
                ".....X.....",
                "....X.X....",
                "....X.X....",
                "...X.X.X...",
                "...X.X.X...",
                "..X..X..X..",
                "..X.....X..",
                ".X...X...X.",
                ".X.......X.",
                "XXXXXXXXXXX",
                "..........."
        ),
        THEMES(
                "..XXXXXXX..",
                ".XX.....XX.",
                "XX.XX.XX.XX",
                "X..XX.XX..X",
                "X.........X",
                "X.XX...XX.X",
                "X.XX...XX.X",
                "XX.....XXX.",
                ".XX...XX...",
                "..XXXXX....",
                "..........."
        ),
        ACHIEVEMENTS(
                ".XXXXXXXXX.",
                "XX.XXXXX.XX",
                "X..XXXXX..X",
                "X..XXXXX..X",
                ".XX.XXX.XX.",
                "...XXXXX...",
                "....XXX....",
                "....XXX....",
                "...XXXXX...",
                "..XXXXXXX..",
                "..........."
        );

        private final String[] icon;

        SettingsTab(String... icon) { this.icon = icon; }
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
    private static final int EDGE_MARGIN = 8;
    private static final long AUTOSAVE_DELAY_NANOS = 350_000_000L;
    private static final int BODY_TOP = 48;
    private static final int SETTINGS_TAB_WIDTH = 32;
    private static final int SETTINGS_TAB_HEIGHT = 20;
    private static final int SETTINGS_TAB_BAR = SETTINGS_TAB_HEIGHT + 8;
    private static final int ABOUT_FOOTER = 18;
    private static final int PROFILE_CARD_HEIGHT = 62;
    private static final int PROFILE_CARD_GAP = 6;
    private static final int TITLE_X = 36;
    private static final int VERSION_Y = 27;
    private static final String[] ABOUT_ICON = {
            "...XXXXX...",
            "..X.....X..",
            ".X...X...X.",
            "X...X.X...X",
            "X.....X...X",
            "X....X....X",
            "X....X....X",
            "X.........X",
            ".X...X...X.",
            "..X.....X..",
            "...XXXXX..."
    };
    private static final int ROW = 25;
    private static final int NAV_ROW = 21;
    private static final String VERSION = readVersion();
    private static final String AUTHORS = "WJiangzhi";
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
        ERBIUM("Erbium API");

        private final String label;

        SourceBadge(String label) { this.label = label; }
        String label() { return label; }
    }

    private static final SourceBadge LOADER_BADGE = detectLoaderBadge();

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
                           SourceBadge badge, boolean collapsed, List<String> remoteKeys) {
        boolean remote() { return !remoteKeys.isEmpty(); }
        String id() { return (remote() ? remoteCategoryPrefix(rows.get(0)) : "local:") + title; }
        Section(String title, List<ClientErbium.Row> rows, int top) {
            this(title, rows, top, null, null, false, List.of());
        }
        boolean external() { return externalProvider != null; }
        boolean defaultCollapsed() { return externalProvider != null; }
    }
    private record Draft(String name, String expression) {}
    private record Confirmation(Component title, Component message, Component yes, Component no,
                                java.util.function.Consumer<Boolean> action) {}
    private static final BindingConflict[] ALERT_LEVELS = {
        BindingConflict.NONE, BindingConflict.PARTIAL, BindingConflict.TIMING, BindingConflict.EXACT
    };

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
        private final String externalProvider;
        private final Section section;

        SidebarButton(Component name, int y, BooleanSupplier selected, BindingConflict severity, String externalProvider, Section section, Runnable click) {
            super(7, y, sidebar - 14, 20, name, ignored -> click.run(), DEFAULT_NARRATION);
            this.section = section;
            this.selected = selected;
            this.severity = severity;
            this.externalProvider = externalProvider;
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            boolean leftClick = InputConstants.Type.MOUSE.getOrCreate(event.button()).getName().equals("key.mouse.left");
            boolean triggerAction = (leftClick && event.x() >= getX() + getWidth() - 20) || isShiftLeftClick(event);
            if (section != null && section.remote() && triggerAction) {
                toggleRemoteGroup(section);
                return;
            }
            if (externalProvider != null && triggerAction && openExternalConfig(getMessage().getString(), externalProvider)) return;
            super.onClick(event, doubleClick);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             boolean triggerAction = mouseX >= getX() + getWidth() - 20 || Screen.hasShiftDown();
//?~             if (section != null && section.remote() && triggerAction) {
//?~                 toggleRemoteGroup(section);
//?~                 return;
//?~             }
//?~             if (externalProvider != null && triggerAction && openExternalConfig(getMessage().getString(), externalProvider)) return;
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
            boolean externalPage = externalProvider != null || remote;
            int rightReserve = externalPage ? (active ? 38 : 30) : (active ? 24 : 15);
            Component text = Component.literal(fitText(this, getMessage(), Math.max(8, getWidth() - rightReserve)));
            if (active) text = text.copy().withStyle(ChatFormatting.BOLD);
            int color = client.conflictOptions().category().shows(severity)
                ? conflictColor(severity) : active ? ACCENT : INK;
//? if mc >= 26
            g.text(font, text, left + 8, top + 6, color, TEXT_SHADOW);
//? else
//?~             g.drawString(font, text, left + 8, top + 6, color, TEXT_SHADOW);
//? end
            if (externalPage) {
                int iconHitLeft = left + getWidth() - 20;
                boolean iconHovered = x >= iconHitLeft && x < left + getWidth() && y >= top && y < top + getHeight();
                if (remote) drawRemoteIcon(g, left + getWidth() - 18, top + 2, section, iconHovered);
                else drawShareIcon(g, left + getWidth() - 18, top + 2, iconHovered ? INK : active ? ACCENT : MUTED);
                clippedTexts.add(new ClippedText(clipArea, iconHitLeft, top, 20, getHeight(),
                    label(remote ? "server_group_shift" : externalOpenHint(section == null ? getMessage().getString() : section.title(), externalProvider))));
            }
        }

//? if mc >= 26
        private static void drawShareIcon(GuiGraphicsExtractor g, int x, int y, int color) {
//? else
//?~         private static void drawShareIcon(GuiGraphics g, int x, int y, int color) {
//? end
            // 16x16 external-link icon (2px padding, 2px crisp stroke)
            // Open box with one pixel cut from each closed corner.
            g.fill(x + 2, y + 5, x + 4, y + 13, color);
            g.fill(x + 3, y + 12, x + 11, y + 14, color);
            g.fill(x + 3, y + 4, x + 7, y + 6, color);
            g.fill(x + 10, y + 10, x + 12, y + 13, color);
            // Arrow head (top-right)
            g.fill(x + 8, y + 2, x + 14, y + 4, color);
            g.fill(x + 12, y + 2, x + 14, y + 8, color);
            // Diagonal arrow shaft (2px thick)
            for (int i = 1; i < 6; i++) {
                g.fill(x + 6 + i, y + 8 - i, x + 8 + i, y + 10 - i, color);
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
            boolean leftClick = InputConstants.Type.MOUSE.getOrCreate(event.button()).getName().equals("key.mouse.left");
            boolean triggerAction = (leftClick && event.x() >= getX() + getWidth() - 20) || isShiftLeftClick(event);
            if (section.remote() && triggerAction) {
                toggleRemoteGroup(section);
                return;
            }
            if (section.external() && triggerAction && openExternalConfig(section.title(), section.externalProvider())) return;
            super.onClick(event, doubleClick);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             boolean triggerAction = mouseX >= getX() + getWidth() - 20 || Screen.hasShiftDown();
//?~             if (section.remote() && triggerAction) {
//?~                 toggleRemoteGroup(section);
//?~                 return;
//?~             }
//?~             if (section.external() && triggerAction && openExternalConfig(section.title(), section.externalProvider())) return;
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
                clippedTexts.add(new ClippedText(clipArea, iconHitLeft, top, 20, 20, label("server_group_shift")));
                rightCursor = right - 22;
            } else if (section.external()) {
                int iconHitLeft = right - 20;
                boolean iconHovered = mouseX >= iconHitLeft && mouseX < right && mouseY >= top && mouseY < top + 20;
                if ("Erbium".equals(section.externalProvider())) {
                    SPRITE_ERBIUM.draw(g, right - 18, top + 2);
                } else if ("REI".equals(section.externalProvider())) {
                    SPRITE_REI.draw(g, right - 18, top + 2);
                } else if ("MaFgLib".equals(section.externalProvider())) {
                    SPRITE_MAFGLIB.draw(g, right - 18, top + 2);
                } else if ("libIPN".equals(section.externalProvider())) {
                    SPRITE_LIBIPN.draw(g, right - 18, top + 2);
                } else if (EmiKeys.providerName().equals(section.externalProvider())) {
                    (EmiKeys.isUnofficial() ? SPRITE_EMI_UNOFFICIAL : SPRITE_EMI).draw(g, right - 18, top + 2);
                } else if ("MaLiLib".equals(section.externalProvider())) {
                    SPRITE_MALILIB.draw(g, right - 18, top + 2);
                } else {
                    SidebarButton.drawShareIcon(g, right - 18, top + 2, iconHovered ? INK : selected ? ACCENT : MUTED);
                }
                clippedTexts.add(new ClippedText(clipArea, iconHitLeft, top, 20, 20, label("libIPN".equals(section.externalProvider())
                    && ModMenuConfig.hasScreen("inventoryprofilesnext") ? "ipn.open_config" : externalOpenHint(section.title(), section.externalProvider()))));
                rightCursor = right - 22;
            } else if (section.badge() != null) {
                drawSourceBadgeIcon(g, right - 18, top + 2, section.badge());
                rightCursor = right - 22;
            }

            String providerText = section.remote() ? "Erbium SAPI"
                : section.externalProvider() != null ? section.externalProvider()
                : section.badge() != null ? section.badge().label() : null;
            if (providerText != null) {
                int maxProvider = Math.max(8, rightCursor - (left + 12));
                Component providerComp = Component.literal(providerText);
                int drawW = Math.min(maxProvider, font.width(providerComp));
                int providerX = Math.max(left + 12, rightCursor - drawW);
//? if mc >= 26
                g.text(font, fitText(providerComp, maxProvider, providerX, top, drawW, 20, providerComp), providerX, top + 8, MUTED, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitText(providerComp, maxProvider, providerX, top, drawW, 20, providerComp), providerX, top + 8, MUTED, TEXT_SHADOW);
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

        AdvancedSettingsButton(int x, int y, boolean modified, Runnable click) {
            super(Component.empty(), x, y, 22, ButtonStyle.STANDARD, click);
            this.modified = modified;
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
            int color = (isHovered() || isFocused()) ? INK : modified ? ACCENT : MUTED;
            int[] knobs = { 2, 8, 4 };
            for (int row = 0; row < 3; row++) {
                int ly = top + 1 + row * 4;
                g.fill(left, ly, left + 12, ly + 1, BORDER);
                g.fill(left, ly, left + knobs[row], ly + 1, color);
                g.fill(left + knobs[row], ly - 1, left + knobs[row] + 2, ly + 2, color);
            }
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
            for (int i = 0; i < size; i++) {
                g.fill(left + i, top + i, left + i + 2, top + i + 1, color);
                g.fill(left + size - 1 - i, top + i, left + size + 1 - i, top + i + 1, color);
            }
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
            g.fill(cx - 4, cy - 1, cx + 4, cy + 1, color);
            g.fill(cx - 1, cy - 4, cx + 1, cy + 4, color);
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

    private final class ConflictSlider extends SettingsSlider {
        private BindingConflict value;
        private final Consumer<BindingConflict> onChange;
        private boolean sliding;

        ConflictSlider(Component name, int x, int y, int width, BindingConflict initial, Consumer<BindingConflict> onChange) {
            super(x, y, width, name);
            this.value = initial;
            this.onChange = onChange;
        }

        private void setFromMouse(double mouseX) {
            double ratio = Math.max(0.0, Math.min(1.0, (mouseX - trackLeft()) / (double) trackSpan()));
            BindingConflict[] levels = ALERT_LEVELS;
            setValue(levels[(int) Math.round(ratio * (levels.length - 1))]);
        }

        private void setValue(BindingConflict next) {
            if (next == value) return;
            value = next;
            onChange.accept(next);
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
            BindingConflict[] levels = ALERT_LEVELS;
            if (key.equals("key.keyboard.left") && java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) > 0) {
                setValue(levels[java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) - 1]);
                return true;
            }
            if (key.equals("key.keyboard.right") && java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) + 1 < levels.length) {
                setValue(levels[java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) + 1]);
                return true;
            }
            return super.keyPressed(input);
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
//?~             BindingConflict[] levels = ALERT_LEVELS;
//?~             if (key.equals("key.keyboard.left") && java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) > 0) {
//?~                 setValue(levels[java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) - 1]);
//?~                 return true;
//?~             }
//?~             if (key.equals("key.keyboard.right") && java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) + 1 < levels.length) {
//?~                 setValue(levels[java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) + 1]);
//?~                 return true;
//?~             }
//?~             return super.keyPressed(keyCode, scanCode, modifiers);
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
            int maxOrdinal = ALERT_LEVELS.length - 1;
            int thumbX = tLeft + span * java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) / maxOrdinal;
            int fillColor = value == BindingConflict.NONE ? MUTED : conflictColor(value);

//? if mc >= 26
            g.text(font, fitText(this, getMessage(), Math.max(8, tLeft - left - 16)), left + 8, top + 6, INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, getMessage(), Math.max(8, tLeft - left - 16)), left + 8, top + 6, INK, TEXT_SHADOW);
//? end
            g.fill(tLeft, cy - 1, tRight, cy + 1, BORDER);
            if (thumbX > tLeft) g.fill(tLeft, cy - 1, thumbX, cy + 1, fillColor);
            for (int i = 0; i <= maxOrdinal; i++) {
                int tickX = tLeft + span * i / maxOrdinal;
                g.fill(tickX, cy - 3, tickX + 1, cy + 3, i <= java.util.Arrays.asList(ALERT_LEVELS).indexOf(value) ? fillColor : BORDER);
            }
            g.fill(thumbX - 3, cy - 5, thumbX + 3, cy + 5, highlighted ? HILITE : ACCENT);

            drawValue(g, conflictLevelLabel(value), fillColor);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class TimingSlider extends SettingsSlider {
        private int milliseconds;
        private final java.util.function.IntConsumer saveValue;
        private boolean sliding;

        TimingSlider(int x, int y, int width, String title, int milliseconds, java.util.function.IntConsumer saveValue) {
            super(x, y, width, label(title));
            this.milliseconds = milliseconds;
            this.saveValue = saveValue;
        }

        private void slide(double x) {
            double ratio = Math.max(0.0, Math.min(1.0, (x - trackLeft()) / trackSpan()));
            milliseconds = 50 + (int) Math.round(ratio * 195) * 10;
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

        private void editValue() {
            var input = new SearchField(trackRight() + 4, getY(), valueWidth() - 2, 20, Component.literal("ms")) {
                private void commit() {
                    if (getValue().matches("[0-9]{1,4}")) save(Math.max(50, Math.min(2000, Integer.parseInt(getValue()))));
                    paneWidgets.remove(this);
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
            addWidget(input);
            paneWidgets.add(0, input);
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
            int thumb = trackLeft() + (milliseconds - 50) * trackSpan() / 1950;
            drawSettingsFrame(g, this);
//? if mc >= 26
            g.text(font, fitText(this, getMessage(), trackLeft() - getX() - 14), getX() + 8, getY() + 6, INK, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fitText(this, getMessage(), trackLeft() - getX() - 14), getX() + 8, getY() + 6, INK, TEXT_SHADOW);
//? end
            g.fill(trackLeft(), center - 1, trackRight(), center + 1, BORDER);
            g.fill(trackLeft(), center - 1, thumb, center + 1, ACCENT);
            g.fill(thumb - 2, center - 5, thumb + 3, center + 5, ACCENT);
            drawValue(g, Component.literal(milliseconds + " ms"), ACCENT);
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

    private enum ButtonStyle { STANDARD, ADD, LINK, PROFILE_SHORTCUT }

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
            fillControl(g, left, top, right, bottom, highlighted, false, highlighted ? BUTTON_HOVER : BUTTON_SURFACE);
            int stroke = opacity | rgb;
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);

            int color = !active ? MUTED : bindingColor != 0 ? bindingColor : highlighted || style == ButtonStyle.ADD ? ACCENT : INK;
            if (style == ButtonStyle.ADD) {
//? if mc >= 26
                centeredPlain(g, fitText(this, getMessage(), getWidth() - 8), left + getWidth() / 2, top + 6, color);
//? else
//?~                 centeredPlain(g, fitText(this, getMessage(), getWidth() - 8), left + getWidth() / 2, top + 6, color);
//? end
            } else if (style == ButtonStyle.LINK) {
//? if mc >= 26
                g.text(font, fitText(this, getMessage(), getWidth() - 26), left + 9, top + 6, color, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitText(this, getMessage(), getWidth() - 26), left + 9, top + 6, color, TEXT_SHADOW);
//? end
                for (int column = 0; column < 5; column++) {
                    int arrow = right - 13 + column;
                    g.fill(arrow, top + 6 + column, arrow + 1, top + 15 - column, color);
                }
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
                    int iconX = left + 5;
                    int iconY = top + 7;
                    g.fill(iconX, iconY, iconX + 9, iconY + 1, color);
                    g.fill(iconX, iconY + 5, iconX + 9, iconY + 6, color);
                    g.fill(iconX, iconY, iconX + 1, iconY + 6, color);
                    g.fill(iconX + 8, iconY, iconX + 9, iconY + 6, color);
                    for (int key = 2; key <= 6; key += 2)
                        g.fill(iconX + key, iconY + 2, iconX + key + 1, iconY + 3, color);
                    g.fill(iconX + 3, iconY + 4, iconX + 6, iconY + 5, color);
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
            boolean reverse = sortMode == SortMode.TEXT_DESC || sortMode == SortMode.MINECRAFT_FIRST;
            for (int row = 0; row < 3; row++) {
                int line = top + 1 + row * 4;
                int length = 3 + (reverse ? row : 2 - row) * 2;
                g.fill(left, line, left + length, line + 1, ACCENT);
            }
            if (sortMode == SortMode.MOD_FIRST || sortMode == SortMode.MINECRAFT_FIRST) {
                g.fill(left + 9, top + 3, left + 12, top + 8, ACCENT);
            } else {
                g.fill(left + 10, top + 1, left + 11, top + 9, ACCENT);
                int tip = reverse ? top + 1 : top + 8;
                g.fill(left + 9, tip, left + 12, tip + 1, ACCENT);
            }
        }
    }

    private enum FilterMode { ALL, CONFLICTS, UNBOUND }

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
            switch (filterMode) {
                case ALL -> {
                    for (int row = 0; row < 3; row++) {
                        int line = top + row * 4;
                        g.fill(left, line, left + 2, line + 2, ACCENT);
                        g.fill(left + 4, line, left + 12, line + 2, ACCENT);
                    }
                }
                case CONFLICTS -> {
                    g.fill(left, top + 1, left + 2, top + 3, ACCENT);
                    g.fill(left + 3, top + 1, left + 8, top + 3, ACCENT);
                    g.fill(left, top + 7, left + 2, top + 9, ACCENT);
                    g.fill(left + 3, top + 7, left + 8, top + 9, ACCENT);
                    g.fill(left + 10, top, left + 12, top + 6, ACCENT);
                    g.fill(left + 10, top + 8, left + 12, top + 10, ACCENT);
                }
                case UNBOUND -> {
                    g.fill(left + 1, top + 1, left + 11, top + 2, ACCENT);
                    g.fill(left, top + 2, left + 1, top + 8, ACCENT);
                    g.fill(left + 11, top + 2, left + 12, top + 8, ACCENT);
                    g.fill(left + 1, top + 8, left + 11, top + 9, ACCENT);
                    g.fill(left + 4, top + 5, left + 8, top + 6, ACCENT);
                }
            }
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
            // 12x8 keyboard frame
            g.fill(left, top, left + 12, top + 1, ACCENT);
            g.fill(left, top + 7, left + 12, top + 8, ACCENT);
            g.fill(left, top + 1, left + 1, top + 7, ACCENT);
            g.fill(left + 11, top + 1, left + 12, top + 7, ACCENT);
            // Two rows of key dots
            for (int col = 0; col < 4; col++) {
                int kx = left + 2 + col * 2;
                g.fill(kx, top + 2, kx + 1, top + 3, ACCENT);
                g.fill(kx, top + 4, kx + 1, top + 5, ACCENT);
            }
            // Spacebar
            g.fill(left + 3, top + 5, left + 9, top + 6, ACCENT);
        }
    }

    private final class ResetButton extends OutlineButton {
        ResetButton(Component name, int x, int y, int width, Runnable action) {
            super(name, x, y + Math.max(0, (20 - width) / 2), width, Math.min(width, 20), ButtonStyle.STANDARD, action);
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
            int left = getX() + (getWidth() < 24 ? (getWidth() - 11) / 2 : getWidth() - 16);
            int top = getY() + (getHeight() - 11) / 2;
            int color = (isHovered() || isFocused()) ? ACCENT : INK;
            g.fill(left + 3, top, left + 8, top + 1, color);
            g.fill(left + 4, top + 10, left + 8, top + 11, color);
            g.fill(left + 10, top + 3, left + 11, top + 8, color);
            g.fill(left + 9, top + 2, left + 10, top + 3, color);
            g.fill(left + 8, top + 1, left + 9, top + 2, color);
            g.fill(left + 9, top + 8, left + 10, top + 9, color);
            g.fill(left + 8, top + 9, left + 9, top + 10, color);
            g.fill(left + 2, top + 1, left + 3, top + 2, color);
            g.fill(left + 1, top + 2, left + 2, top + 3, color);
            g.fill(left, top, left + 1, top + 5, color);
            g.fill(left, top + 4, left + 5, top + 5, color);
//? if mc >= 26
            if (getWidth() >= 24) g.text(font, fitText(this, getMessage(), getWidth() - 27), getX() + 8, getY() + 6, color, TEXT_SHADOW);
//? else
//?~             if (getWidth() >= 24) g.drawString(font, fitText(this, getMessage(), getWidth() - 27), getX() + 8, getY() + 6, color, TEXT_SHADOW);
//? end
        }
    }

//? if mc >= 26
    private static void drawCrystal(GuiGraphicsExtractor g, int x, int y) {
//? else
//?~     private static void drawCrystal(GuiGraphics g, int x, int y) {
//? end
        crystalFace(g, x, y, 0xff9d386d, 20, 0, 24, 4, 24, 22, 20, 26, 13, 26, 10, 23, 10, 11, 1, 11, 0, 8, 0, 4, 3, 0);
        crystalFace(g, x, y, 0xfffff3fa, 3, 0, 20, 0, 17, 5, 5, 5);
        crystalFace(g, x, y, 0xfff3b1d4, 0, 4, 3, 0, 5, 5, 1, 11, 0, 8);
        crystalFace(g, x, y, 0xffffcde5, 5, 5, 17, 5, 13, 11, 1, 11);
        crystalFace(g, x, y, 0xffffebf6, 17, 5, 17, 20, 10, 23, 10, 11, 13, 11);
        crystalFace(g, x, y, 0xffdc75ad, 20, 0, 24, 4, 24, 22, 17, 20, 17, 5);
        crystalFace(g, x, y, 0xffed98c4, 10, 23, 17, 20, 24, 22, 20, 26, 13, 26);
        int arrow = 0xffd55f9c;
        g.fill(x + 15, y + 9, x + 16, y + 17, arrow);
        g.fill(x + 12, y + 16, x + 16, y + 17, arrow);
        g.fill(x + 12, y + 15, x + 13, y + 18, arrow);
        g.fill(x + 13, y + 14, x + 14, y + 15, arrow);
        g.fill(x + 13, y + 18, x + 14, y + 19, arrow);
    }

//? if mc >= 26
    private static void crystalFace(GuiGraphicsExtractor g, int x, int y, int color, int... points) {
//? else
//?~     private static void crystalFace(GuiGraphics g, int x, int y, int color, int... points) {
//? end
        for (int row = 0; row < 26; row++) {
            double scanY = row + 0.5;
            double left = Double.POSITIVE_INFINITY, right = Double.NEGATIVE_INFINITY;
            for (int i = 0, j = points.length - 2; i < points.length; j = i, i += 2) {
                int a = points[j + 1], b = points[i + 1];
                if ((a > scanY) == (b > scanY)) continue;
                double edge = points[j] + (scanY - a) * (points[i] - points[j]) / (b - a);
                left = Math.min(left, edge);
                right = Math.max(right, edge);
            }
            if (left < right) g.fill(x + (int) Math.round(left), y + row, x + (int) Math.round(right), y + row + 1, color);
        }
    }

    private ResetButton addReset(Component name, int x, int y, int width, Runnable action) {
        var button = new ResetButton(name, x, y, width, action);
        addWidget(button);
        paneWidgets.add(button);
        return button;
    }

    private enum ClipArea { FREE, NAV, PANE, POPUP }

    private record ClippedText(ClipArea area, int x, int y, int w, int h, Component full) {}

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

    private Component hoveredClip(int mouseX, int mouseY) {
        for (int i = clippedTexts.size() - 1; i >= 0; i--) {
            var clip = clippedTexts.get(i);
            if (popupOpen() ? clip.area() != ClipArea.POPUP : clip.area() == ClipArea.POPUP) continue;
            if (mouseX < clip.x() || mouseX >= clip.x() + clip.w() || mouseY < clip.y() || mouseY >= clip.y() + clip.h()) continue;
            switch (clip.area()) {
                case PANE -> { if (mouseX < sidebar + 1 || mouseY < paneTop() || mouseY >= bodyBottom) continue; }
                case NAV -> { if (mouseX >= sidebar || mouseY < BODY_TOP || mouseY >= navBottom) continue; }
                default -> {}
            }
            return clip.full();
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

        boolean canClear() { return !getValue().isEmpty(); }

        private int outerRight() { return getX() + getWidth() + HORIZONTAL_INSET + CLEAR_WIDTH; }

        private boolean clearHit(double x, double y) {
            return canClear() && x >= outerRight() - CLEAR_WIDTH && isMouseOver(x, y);
        }

//? if mc >= 1.21.9
        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (clearHit(event.x(), event.y())) {
                setValue("");
                return;
            }
            super.onClick(event, doubleClick);
        }
//? else
//?~         @Override public void onClick(double mouseX, double mouseY) {
//?~             if (clearHit(mouseX, mouseY)) {
//?~                 setValue("");
//?~                 return;
//?~             }
//?~             super.onClick(mouseX, mouseY);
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
    private boolean profileRefreshPending;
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
    private double thumbOffset;
    private String query = "";
    private String activeSection;
    private String recording;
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
    // [CHRISTMAS_1_4_0] START
    private boolean christmasGreetingOpen;
    private List<FormattedCharSequence> christmasGreetingLines = List.of();
    // [CHRISTMAS_1_4_0] END

    ErbiumScreen(ClientErbium client, Screen parent, KeyBindsScreen vanilla) {
        this(client, parent, vanilla, false);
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

    private void applyThemeColors() {
        ErbiumTheme theme = client.activeTheme();
        ACTIVE_THEME = theme;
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
        if (profilePromptField != null) profilePromptField.refreshTheme();
        if (visualKeyboardOpen) buildVisualKeyboardDrawer();
    }

    @Override protected void init() {
        applyThemeColors();
        sidebar = Math.max(76, Math.min(152, width / 4));
        bodyBottom = height - EDGE_MARGIN;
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
        versionText = fitText(Component.literal(version), Math.max(1, sidebar - TITLE_X - 4));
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
                if (ACTIVE_THEME.replacesLogo()) ACTIVE_THEME.drawCustomLogo(g, getX(), getY());
                else drawCrystal(g, getX(), getY());
                ACTIVE_THEME.drawLogoOverlay(g, getX(), getY());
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
                for (int row = 0; row < ABOUT_ICON.length; row++) {
                    for (int col = 0; col < ABOUT_ICON[row].length(); col++) {
                        if (ABOUT_ICON[row].charAt(col) == 'X') {
                            g.fill(getX() + 2 + col, getY() + 2 + row,
                                getX() + 3 + col, getY() + 3 + row, color);
                        }
                    }
                }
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
        // [CHRISTMAS_1_4_0] START
        if (!popupOpen() && ChristmasEdition.isChristmasDay() && !client.christmasGreetingShown()) {
            christmasGreetingOpen = true;
            try {
                client.setChristmasGreetingShown(true);
            } catch (IOException e) {
                ErbiumLog.warn("Could not persist Christmas greeting marker", e);
            }
            buildPopup();
        }
        // [CHRISTMAS_1_4_0] END
    }

    private void openPage(Page target) {
        commitDrafts();
        cancelCapture();
        collapseAutoExpanded(null);
        boolean returningToProfiles = page != Page.SETTINGS && target == Page.SETTINGS && settingsTab == SettingsTab.PROFILES;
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
            .thenComparing(ClientErbium.Row::name, text);
        return switch (sortMode) {
            case MOD_FIRST -> Comparator.comparing(this::isMinecraftBinding).thenComparing(byText);
            case MINECRAFT_FIRST -> Comparator.comparing((ClientErbium.Row row) -> !isMinecraftBinding(row)).thenComparing(byText);
            case TEXT_ASC, TEXT_DESC -> byText;
        };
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

//? if mc >= 1.21.9
    private static boolean isShiftLeftClick(MouseButtonEvent event) {
        return event.hasShiftDown()
            && InputConstants.Type.MOUSE.getOrCreate(event.button()).getName().equals("key.mouse.left");
    }
//? end

    private static String externalOpenHint(String category, String provider) {
        if (ClientErbium.PROFILE_SHORTCUT_CATEGORY.equals(category)) return "profiles.open_hint";
        if ("Erbium".equals(provider)) return "settings.open_hint";
        return "external_open_hint";
    }

    private boolean openExternalConfig(String modName, String provider) {
        commitDrafts();
        cancelCapture();
        if ("Erbium".equals(provider)) {
            settingsTab = ClientErbium.PROFILE_SHORTCUT_CATEGORY.equals(modName)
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
            calculateConflicts();
        } else if (prevSort != sortMode) {
            allRows = allRows.stream().sorted(bindingOrder()).toList();
        }
        Map<String, List<String>> remoteKeys = new LinkedHashMap<>();
        boolean ownerPage = page == Page.SERVER;
        for (boolean remoteFirst : List.of(true, false)) {
            for (var row : allRows) {
                if (row.user() != null || remoteRow(row) != remoteFirst) continue;
                if (ownerPage ? !ownerBinding(row) : ownerBinding(row)) continue;
                String category = categoryId(row);
                if (remoteFirst) remoteKeys.computeIfAbsent(category, ignored -> new ArrayList<>()).add(remoteKey(row));
                String provider = row.externalProvider();
                if (provider != null) externalProviders.putIfAbsent(category, provider);
                else if (!remoteFirst) {
                    SourceBadge badge = sourceBadgeFor(row);
                    if (badge != null) sourceBadges.putIfAbsent(category, badge);
                }
                if (matches(row, filter)) groups.computeIfAbsent(category, ignored -> new ArrayList<>()).add(row);
            }
        }
        var next = new ArrayList<Section>();
        int top = serverReview && hasReviewableKeys(page) ? 28 : 0;
        for (var entry : groups.entrySet()) {
            String provider = externalProviders.get(entry.getKey());
            var keys = remoteKeys.getOrDefault(entry.getKey(), List.of());
            SourceBadge badge = provider == null && keys.isEmpty() ? sourceBadges.get(entry.getKey()) : null;
            boolean collapsed = isSectionCollapsed(entry.getKey(), provider != null, searching);
            next.add(new Section(entry.getValue().get(0).category(), entry.getValue(), top, provider, badge, collapsed, keys));
            top += collapsed ? 28 : 24 + ROW * entry.getValue().size() + 8;
        }
        categories = next;
        sections = categories;
        navBottom = Math.max(BODY_TOP, bodyBottom - (hasOwnerBindings() ? 2 : 1) * NAV_ROW - 7);
        if (page == Page.CUSTOM) {
            var custom = allRows.stream().filter(row -> row.user() != null && matches(row, filter)).toList();
            sections = List.of(new Section(label("custom").getString(), custom, 0));
            top = 23 + (custom.size() + 1) * ROW;
        } else if (page == Page.SETTINGS) {
            top = switch (settingsTab) {
                case GENERAL -> 244;
                case CONFLICTS -> 192;
                case PROFILES -> profileGridHeight();
                case BINDINGS -> 14 + erbiumBindings().size() * ROW;
                case PERSONALIZATION -> 192;
                case THEMES -> 28 + client.unlockedThemeCount() * 48;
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
            if (row.user() != null) customConflict = higher(customConflict, severity);
            else categoryConflicts.merge(categoryId(row), severity, ErbiumScreen::higher);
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
                section.externalProvider(), section, () -> {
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
            target == Page.CUSTOM ? customConflict : BindingConflict.NONE, null, null, () -> {
            commitDrafts();
            cancelCapture();
            collapseAutoExpanded(null);
            page = target;
            scroll = 0;
            rebuild(false);
        });
    }

    private void sidebarButton(Component name, int y, BooleanSupplier selected, BindingConflict severity,
                               String externalProvider, Section section, Runnable click) {
        var button = new SidebarButton(name, y, selected, severity, externalProvider, section, click);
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
        return onProfilesPage() ? Math.max(paneTop(), height - 32) : bodyBottom;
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
        if (url == null || (!url.startsWith("https://") && !url.startsWith("http://"))) return;
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String[] cmd = os.startsWith("windows") ? new String[] { "explorer.exe", url }
            : os.startsWith("mac") ? new String[] { "open", url }
            : new String[] { "xdg-open", url };
        try {
            new ProcessBuilder(cmd)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        } catch (IOException | SecurityException e) {
            showError(Component.literal(url));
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
            int iconX = getX() + (width - tab.icon[0].length()) / 2;
            int iconY = getY() + (height - tab.icon.length) / 2;
            for (int row = 0; row < tab.icon.length; row++) {
                String pixels = tab.icon[row];
                for (int col = 0; col < pixels.length(); col++) {
                    if (pixels.charAt(col) == 'X') g.fill(iconX + col, iconY + row, iconX + col + 1, iconY + row + 1, color);
                }
            }
        }
    }

//? if mc >= 26
    private static void drawFoldArrow(GuiGraphicsExtractor g, int x, int y, boolean collapsed, int color) {
//? else
//?~     private static void drawFoldArrow(GuiGraphics g, int x, int y, boolean collapsed, int color) {
//? end
        if (collapsed) {
            for (int col = 0; col < 5; col++) {
                g.fill(x + 2 + col, y + col, x + 3 + col, y + 9 - col, color);
            }
        } else {
            for (int row = 0; row < 5; row++) {
                g.fill(x + row, y + 2 + row, x + 9 - row, y + 3 + row, color);
            }
        }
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
        AboutHeaderButton(int x, int y, int width) {
            super(x, y, width, 40, Component.literal("Erbium"), ignored -> openUrl(GITHUB_URL), DEFAULT_NARRATION);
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
            drawCrystal(g, getX() + 10, getY() + 8);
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

    private enum ProfileFooterIcon { ADD, IMPORT, LOCATE, REFRESH }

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
            if (icon == ProfileFooterIcon.ADD) {
                g.fill(x + 1, y + 5, x + 11, y + 7, color);
                g.fill(x + 5, y + 1, x + 7, y + 11, color);
                return;
            }
            if (icon == ProfileFooterIcon.IMPORT) {
                g.fill(x + 5, y, x + 7, y + 6, color);
                for (int row = 0; row < 3; row++) {
                    g.fill(x + 3 + row, y + 4 + row, x + 9 - row, y + 5 + row, color);
                }
                g.fill(x + 1, y + 10, x + 11, y + 11, color);
                g.fill(x + 1, y + 8, x + 2, y + 10, color);
                g.fill(x + 10, y + 8, x + 11, y + 10, color);
                return;
            }
            if (icon == ProfileFooterIcon.LOCATE) {
                g.fill(x + 3, y + 2, x + 9, y + 3, color);
                g.fill(x + 3, y + 9, x + 9, y + 10, color);
                g.fill(x + 2, y + 3, x + 3, y + 9, color);
                g.fill(x + 9, y + 3, x + 10, y + 9, color);
                g.fill(x + 5, y, x + 7, y + 2, color);
                g.fill(x + 5, y + 10, x + 7, y + 12, color);
                g.fill(x, y + 5, x + 2, y + 7, color);
                g.fill(x + 10, y + 5, x + 12, y + 7, color);
                g.fill(x + 5, y + 5, x + 7, y + 7, color);
                return;
            }
            g.fill(x + 3, y + 1, x + 9, y + 2, color);
            g.fill(x + 9, y + 2, x + 10, y + 6, color);
            g.fill(x + 3, y + 10, x + 9, y + 11, color);
            g.fill(x + 2, y + 6, x + 3, y + 10, color);
            for (int row = 0; row < 3; row++) {
                g.fill(x + 7 + row, y + 5 + row, x + 12 - row, y + 6 + row, color);
                g.fill(x + row, y + 6 - row, x + 5 - row, y + 7 - row, color);
            }
        }
    }

    private int profileColumns(int available) {
        return Math.max(1, (available + PROFILE_CARD_GAP) / (118 + PROFILE_CARD_GAP));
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
        List<ProfileLibrary.Card> shown = visibleProfileCards();
        for (int i = 0; i < shown.size(); i++) {
            int x = left + i % columns * (cardWidth + PROFILE_CARD_GAP);
            int y = top + i / columns * step;
            if (!visible(y, PROFILE_CARD_HEIGHT)) continue;
            var card = shown.get(i);
            var tile = new ProfileTile(card, x, y, cardWidth);
            addWidget(tile);
            paneWidgets.add(tile);
            var menu = new OutlineButton(Component.literal("…"), x + cardWidth - 22, y + 3, 18, ButtonStyle.STANDARD, () -> {
                profileMenu = card;
                buildPopup();
            });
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

        ProfileTile(ProfileLibrary.Card card, int x, int y, int width) {
            super(x, y, width, PROFILE_CARD_HEIGHT, Component.literal(card.name()), ignored -> {
                pressedProfile = card.id();
                ErbiumScreen.this.setFocused(null);
                switchProfile(card);
            }, narration -> narration.get());
            this.card = card;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
//? end
            drawSettingsFrame(g, this);
            int x = getX(), y = getY();
            boolean current = card.id().equals(client.activeProfile());
            if (current) g.fill(x + 1, y + 1, x + 3, y + getHeight() - 1, ACCENT);
            ProfileIcon.State state = card.id().equals(pressedProfile) && isHovered() ? ProfileIcon.State.PRESSED
                : isHovered() ? ProfileIcon.State.HOVERED : ProfileIcon.State.NORMAL;
            drawProfileIcon(g, card, x + 7, y + 8, state);
            int textX = x + 29;
            int nameWidth = Math.max(8, getWidth() - 54);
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
        ProfileIcon icon = card.icon();
        switch (icon.type()) {
            case "empty" -> { }
            case "pixel" -> {
                var frame = icon.pixels().get(state);
                int size = Math.max(frame.width(), frame.rows().size());
                int w = Math.max(1, frame.width() * 18 / size);
                int h = Math.max(1, frame.rows().size() * 18 / size);
                for (int py = 0; py < h; py++) {
                    String row = frame.rows().get(py * frame.rows().size() / h);
                    for (int px = 0; px < w; px++) {
                        char pixel = row.charAt(px * frame.width() / w);
                        if (pixel != '.') g.fill(x + px, y + py, x + px + 1, y + py + 1, frame.color(pixel, theme));
                    }
                }
            }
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
                if (card.isUser()) {
                    g.fill(x + 5, y + 1, x + 11, y + 7, theme);
                    g.fill(x + 3, y + 9, x + 13, y + 11, theme);
                    g.fill(x + 1, y + 11, x + 15, y + 15, theme);
                } else if (card.isDefault()) {
                    g.fill(x + 2, y + 1, x + 12, y + 2, theme);
                    g.fill(x + 2, y + 2, x + 3, y + 16, theme);
                    g.fill(x + 12, y + 2, x + 13, y + 16, theme);
                    g.fill(x + 2, y + 15, x + 12, y + 16, theme);
                    g.fill(x + 5, y + 5, x + 10, y + 6, theme);
                    g.fill(x + 5, y + 8, x + 10, y + 9, theme);
                    g.fill(x + 5, y + 11, x + 8, y + 12, theme);
                } else {
                    g.fill(x, y + 3, x + 16, y + 4, theme);
                    g.fill(x, y + 4, x + 1, y + 13, theme);
                    g.fill(x + 15, y + 4, x + 16, y + 13, theme);
                    g.fill(x, y + 13, x + 16, y + 14, theme);
                    for (int key = 3; key <= 11; key += 4) g.fill(x + key, y + 6, x + key + 2, y + 8, theme);
                    g.fill(x + 4, y + 10, x + 12, y + 11, theme);
                }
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
        layoutProfileDialog(194, card.isDefault() ? 132 : card.isUser() ? 108 : 204);
        int y = popupY + 32;
        if (card.isDefault()) {
            addProfilePopupAction(label("profiles.sync_user"), y, () ->
                confirmProfileAction(label("profiles.sync_user"), label("profiles.confirm_sync_user"), client::syncDefaultToUser));
            y += 24;
        }
        addProfilePopupAction(label(card.isDefault() ? "profiles.reset_builtin" : "profiles.reset_default"), y, () ->
            confirmProfileAction(label(card.isDefault() ? "profiles.reset_builtin" : "profiles.reset_default"),
                card.isDefault() ? label("profiles.confirm_reset_builtin") : label("profiles.confirm_reset_default", card.name()),
                () -> client.resetProfileToDefaults(card)));
        y += 24;
        if (!card.isBuiltIn()) {
            addProfilePopupAction(label("delete"), y, () -> {
                closePopup();
                showConfirmation(label("delete"), label("profiles.confirm_delete", card.name()),
                    Component.translatable("gui.yes"), Component.translatable("gui.cancel"), confirmed -> {
                        if (confirmed) editProfiles(() -> {
                            if (card.id().equals(client.activeProfile())) client.activateProfile(profileCards.get(0));
                            client.profiles.delete(card, ClientErbium.profileShortcutRef(card));
                        });
                    });
            });
            addProfilePopupAction(label("profiles.rename"), y + 24, () -> promptProfile(label("profiles.rename"), card.name(), 64,
                value -> client.profiles.rename(card, value, label("profiles.unnamed").getString())));
            addProfilePopupAction(label("profiles.note"), y + 48, () -> promptProfile(label("profiles.note"), card.note(), 256,
                value -> client.profiles.note(card, value)));
            addProfilePopupAction(label("profiles.icon"), y + 72, () -> promptProfile(label("profiles.icon_path"), "", 512,
                value -> client.profiles.setIcon(card, profilePath(value))));
            y += 96;
        }
        addProfilePopupAction(label("profiles.copy"), y, () -> {
            closePopup();
            newProfile(card);
        });
        addProfilePopupAction(label("profiles.export"), y + 24, () -> {
            closePopup();
            update(() -> {
                if (card.id().equals(client.activeProfile())) client.snapshotProfile();
                client.profiles.export(card);
                openProfileFolder(false);
            }, false);
        });
        addProfilePopupClose();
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
                        checkbox(label("theme_decorations"), left, top + 130, w,
                            client.themeDecorations(),
                            () -> update(() -> client.setThemeDecorations(!client.themeDecorations())));
                    }
                    if (visible(top + 156)) {
                        var bindingBox = checkbox(label("tooltip_show_bindings"), left, top + 156, w,
                            client.tooltipShowBindings(),
                            () -> update(() -> client.setTooltipShowBindings(!client.tooltipShowBindings())));
                        setThemedTooltip(bindingBox, label("tooltip_show_bindings_hint"));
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
            var header = new AboutHeaderButton(left, top, w);
            setThemedTooltip(header, Component.literal(GITHUB_URL));
            addWidget(header);
            paneWidgets.add(header);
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
            int start = headerY + 23;
            for (int i = 0; i < section.rows().size(); i++) {
                int y = start + i * ROW;
                if (!visible(y)) continue;
                if (remoteRow(section.rows().get(i))) buildServerRow(section.rows().get(i), y, left, right);
                else buildRow(section.rows().get(i), y);
            }
        }
        if (page == Page.CUSTOM) {
            int y = contentTop() + 23 + sections.get(0).rows().size() * ROW - (int) scroll;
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

    private record PixelSprite(String[] rows, int[] palette) {
        static PixelSprite of(String[] rows, Object... entries) {
            int[] pal = new int[128];
            for (int i = 0; i < entries.length; i += 2) {
                pal[(Character) entries[i]] = (Integer) entries[i + 1];
            }
            return new PixelSprite(rows, pal);
        }

//? if mc >= 26
        void draw(GuiGraphicsExtractor g, int x, int y) {
//? else
//?~         void draw(GuiGraphics g, int x, int y) {
//? end
            for (int r = 0; r < rows.length; r++) {
                String row = rows[r];
                int len = row.length();
                int c = 0;
                while (c < len) {
                    char ch = row.charAt(c);
                    int color = ch < 128 ? palette[ch] : 0;
                    if (color == 0) { c++; continue; }
                    int end = c + 1;
                    while (end < len && row.charAt(end) == ch) end++;
                    g.fill(x + c, y + r, x + end, y + r + 1, color);
                    c = end;
                }
            }
        }

//? if mc >= 26
        void drawScaled(GuiGraphicsExtractor g, int x, int y, int scale) {
//? else
//?~         void drawScaled(GuiGraphics g, int x, int y, int scale) {
//? end
            for (int r = 0; r < rows.length; r++) {
                String row = rows[r];
                int len = row.length();
                int c = 0;
                while (c < len) {
                    char ch = row.charAt(c);
                    int color = ch < 128 ? palette[ch] : 0;
                    if (color == 0) { c++; continue; }
                    int end = c + 1;
                    while (end < len && row.charAt(end) == ch) end++;
                    g.fill(x + c * scale, y + r * scale, x + end * scale, y + (r + 1) * scale, color);
                    c = end;
                }
            }
        }
    }

    private static final PixelSprite SPRITE_FABRIC = PixelSprite.of(new String[] {
        "................",
        ".........o......",
        "........olo.....",
        "........owlo....",
        ".......olohlo...",
        "......owllohlo..",
        ".....ollwllohoo.",
        "....ollllwwhodo.",
        "...ollwlllhhoo..",
        "..omlllwwlho....",
        "..osmlllhho.....",
        "...osmllho......",
        "....osmho.......",
        ".....osoo.......",
        "......oo........",
        "................"
    }, 'o', 0xff38342a, 'd', 0xff807a6d, 's', 0xff9a927e, 'm', 0xffaea694,
       'h', 0xffbcb29c, 'w', 0xffc6bca5, 'l', 0xffdbd0b4);

    private static final PixelSprite SPRITE_NEOFORGE = PixelSprite.of(new String[] {
        "................",
        "................",
        ".....ee..ee.....",
        "....eke..eke....",
        "...ekieddeike...",
        "...depdccdped...",
        "...dccmllmccd...",
        "...cmmmllmmmc...",
        "..cmwsmlmmswmc..",
        "...cwnmmmmnwc...",
        "..dmsnmccmnsmd..",
        "...dmmmmmmmmd...",
        "...dccwnnwccd...",
        "....ddwsswdd....",
        "......dddd......",
        "................"
    }, 'e', 0xff66534d, 'k', 0xff8d7168, 'i', 0xffe7d9d3, 'p', 0xffc7a3b9, 'd', 0xffa44e37,
       'c', 0xffbf6134, 'm', 0xffd7742f, 'l', 0xffe68c37, 'w', 0xffe6f2f1, 's', 0xffe7d9d3, 'n', 0xff18191e);

    private static final PixelSprite SPRITE_QUILT = PixelSprite.of(new String[] {
        "................",
        ".PPPP.MMMM.CCCC.",
        ".PPPP.MMMM.CCCC.",
        ".PPPP.MMMM.CCCC.",
        ".PPPP.MMMM.CCCC.",
        "................",
        ".MMMM.CCCC.BBBB.",
        ".MMMM.CCCC.BBBB.",
        ".MMMM.CCCC.BBBB.",
        ".MMMM.CCCC.BBBB.",
        "................",
        ".PPPP.BBBB...P..",
        ".PPPP.BBBB..PPP.",
        ".PPPP.BBBB.PPPPP",
        ".PPPP.BBBB..PPP.",
        ".............P.."
    }, 'P', 0xff9722ff, 'M', 0xffdc29dd, 'C', 0xff27a2fd, 'B', 0xff3344ff);

    private static final PixelSprite SPRITE_FORGE = PixelSprite.of(new String[] {
        "................",
        "................",
        "................",
        "wwwwww.wwwwwwwww",
        ".wwwwwwwwwwwww..",
        "..wwwwwwwwww....",
        "...wwwwwwww.....",
        ".......wwww.....",
        ".......wwww.....",
        "......wwwwww....",
        ".....wwwwwwww...",
        ".....ww....ww...",
        "................",
        "................",
        "................",
        "................"
    }, 'w', 0xffffffff);

    private static final PixelSprite SPRITE_MINECRAFT = PixelSprite.of(new String[] {
        "aabbccaaccbbccbb",
        "aabbccaaccbbccbb",
        "bbdebbffbbcceecc",
        "bbdebbffbbcceecc",
        "eegheeeecceeiibb",
        "djkhejeelcmmnobb",
        "ppoippqqeeiipree",
        "ppiippqqeeiippee",
        "iieeeeppiiqqedee",
        "iieeeeppiiqqeeee",
        "sstieeeeuhiivpii",
        "qqiieeeehhiipvii",
        "iivpeeqqppqqiipp",
        "iivpeeqqppqqiipp",
        "eeiihhiiiippejqq",
        "eeiihhiiiippejqq"
    }, 'a', 0xff91da6e, 'b', 0xff5bae3c, 'c', 0xff76c953, 'd', 0xff714b34,
       'e', 0xff714c32, 'f', 0xff44912b, 'g', 0xffa39b98, 'h', 0xffa39c96,
       'i', 0xff8c6043, 'j', 0xff704c32, 'k', 0xffa59a94, 'l', 0xff76c955,
       'm', 0xff734b32, 'n', 0xff8c6141, 'o', 0xff8a6145, 'p', 0xffa27150,
       'q', 0xffb6855d, 'r', 0xffa2724e, 's', 0xffb6845f, 't', 0xff8d5f45,
       'u', 0xffa49b96, 'v', 0xffa37150);

    private static final PixelSprite SPRITE_ERBIUM = PixelSprite.of(new String[] {
        "..tttttttttttt..",
        ".lttttttttttttr.",
        "llttccccccccctrr",
        "llcccccccccccrrr",
        "llccccccccfffrrr",
        ".lcccccffffffrrr",
        "..ooooofffffarrr",
        "......offfffarrr",
        "......offfafarrr",
        "......offaaafrrr",
        "......offfaffrrr",
        "......offffffrrr",
        "......offffffrrr",
        ".......bbbbbbbr.",
        "........bbbbbb..",
        "................"
    }, 't', 0xfffff3fa, 'l', 0xfff3b1d4, 'c', 0xffffcde5, 'f', 0xffffebf6,
       'r', 0xffdc75ad, 'b', 0xffed98c4, 'a', 0xffd55f9c, 'o', 0xff9d386d);

    private static final PixelSprite SPRITE_ERBIUM_API = PixelSprite.of(new String[] {
        ".ttttttttt......",
        "ltttttttttr.....",
        "lccccccccrr.....",
        "lcccccfffrr.....",
        ".oooooffarr.....",
        ".....offarr.....",
        ".....ofafar.....",
        ".....ofaaar.....",
        ".....offafr.y...",
        ".....obbby.yuy.y",
        "......bbb.yu.uy.",
        ".........yy.v.yy",
        "..........yu.uy.",
        ".........y.yuy.y",
        "............y...",
        "................"
    }, 't', 0xfffff3fa, 'l', 0xfff3b1d4, 'c', 0xffffcde5, 'f', 0xffffebf6,
       'r', 0xffdc75ad, 'b', 0xffed98c4, 'a', 0xffd55f9c, 'o', 0xff9d386d,
       'y', 0xffffe28a, 'u', 0xffd9a54c, 'v', 0xff8c5e22);

    private static final PixelSprite SPRITE_REI = PixelSprite.of(new String[] {
        "tttttttttttttttt",
        "tttttttttttttttt",
        "tttttttttttttttt",
        "tttttttttttttttt",
        "dddddddddddddddd",
        "ddwwwddwwwwdwwdd",
        "ddwddwdwddddwwdd",
        "ddmmmddmmmddmmdd",
        "ddmdmddmddddmmdd",
        "ddsddsdssssdssdd",
        "dddddddddddddddd",
        "kkkkkkkkkkkkkkkk",
        "kkkkkkkkkkkkkkkk",
        "kkkkkkkkkkkkkkkk",
        "kkkkkkkkkkkkkkkk",
        "kkkkkkkkkkkkkkkk"
    }, 't', 0xff323235, 'd', 0xff2b2b2e, 'k', 0xff242427,
       'w', 0xfff2f2f4, 'm', 0xffdcdce0, 's', 0xffc2c2c8);

    private static final PixelSprite SPRITE_MAFGLIB = PixelSprite.of(new String[] {
        "................",
        "...PP.GG........",
        "...pp.gg........",
        "...PP.GGRRBB....",
        "...PP.GGrrbb....",
        "...PP.GGRR.BB...",
        "...PP.GGRR.BB...",
        "...pp.ggrr..bb..",
        "...PP.GGRR..BB..",
        ".YYYYYYYYYYYYY..",
        ".YYYYYYYYAAAAAA.",
        "...L....aAAAAA..",
        "...L......aaa...",
        "...L......AAA...",
        ".........AA.AA..",
        "................"
    }, 'P', 0xff7b1fa2, 'p', 0xff9f4cc9, 'G', 0xff0b6e35, 'g', 0xff249454,
       'R', 0xffb71c29, 'r', 0xffd94854, 'B', 0xff0077d4, 'b', 0xff35a8f5,
       'Y', 0xffffcf54, 'L', 0xffd18a00, 'A', 0xff98a2ad, 'a', 0xff626c77);

    private static final PixelSprite SPRITE_EMI = PixelSprite.of(new String[] {
        "ddppppppppppppdd",
        "dpppppplpppppppd",
        "ppplppplppplpppp",
        "pppppppppppppppp",
        "pppppppppppppppp",
        "pEEEEpMMpMMpIIIp",
        "pEepppMMMMMpiIip",
        "pEEEppMpMpMppIpp",
        "pEepppMpmpMppIpp",
        "pEEEEpMpppMpIIIp",
        "peeeepmpppmpiiip",
        "pppppppppppppppp",
        "ppplppplppplpppp",
        "dppppplllppppppd",
        "dppppppppppppppd",
        "ddppppppppppppdd"
    }, 'd', 0xff241731, 'p', 0xff352347, 'l', 0xff47315c,
       'E', 0xfff58cff, 'e', 0xff5a2863,
       'M', 0xff7dff9e, 'm', 0xff1e4d2d,
       'I', 0xff75f0ff, 'i', 0xff1c4752);

    private static final PixelSprite SPRITE_EMI_UNOFFICIAL = PixelSprite.of(new String[] {
        "ddppppppppppppdd",
        "dpppppplpppppppd",
        "pEEEEpMMpMMpIIIp",
        "pEepppMMMMMpiIip",
        "pEEEppMpMpMppIpp",
        "pEEEEpMpppMpIIIp",
        "peeeepmpppmpiiip",
        "pppppppppppppppp",
        "pppppppppppppppp",
        "pppppppppppppppp",
        "pEpEEpMpMMpIpIIp",
        "pEpEEpMpMMpIpIIp",
        "pepeepmpmmpipiip",
        "dppppppppppppppd",
        "dppppppppppppppd",
        "ddppppppppppppdd"
    }, 'd', 0xff241731, 'p', 0xff352347, 'l', 0xff47315c,
       'E', 0xfff58cff, 'e', 0xff5a2863,
       'M', 0xff7dff9e, 'm', 0xff1e4d2d,
       'I', 0xff75f0ff, 'i', 0xff1c4752);

    private static final PixelSprite SPRITE_LIBIPN = PixelSprite.of(new String[] {
        "0bbbbbbbbbbbbbb0",
        "bwwwwwwwwwwwwwwb",
        "bwwlwwlwlwwwwwwb",
        "bwwlwwwwlwwwwwwb",
        "bwwlwwlwlblwwwwb",
        "bwwlwwlwllwwwwwb",
        "bwwwwwwwwwwwwwwb",
        "bwTwwTTTwwTwwTwb",
        "bwTwwTwwTwTTwTwb",
        "bwTwwTwwTwTTwTwb",
        "bwTwwTTTwwTwTTwb",
        "bwTwwTwwwwTwTTwb",
        "bwTwwTwwwwTwwTwb",
        "bwwwwwwwwwwwwwwb",
        "bwwwwwwwwwwwwwwb",
        "0bbbbbbbbbbbbbb0"
    }, 'b', 0xffb7bed0, 'w', 0xfff4f5fa, 'l', 0xff817db3, 'T', 0xff328e99, '0', 0x00000000);

    private static final PixelSprite SPRITE_MALILIB = PixelSprite.of(new String[] {
        "uwwuwuwwuuwuwuwu",
        "dsssssssssssbBsu",
        "dsssrrssssyybBsu",
        "drnnrrssgghhbBtu",
        "drnnrrbsggyybBtu",
        "0000000000000000",
        "dRnnRRBsGGYYBBTu",
        "uw0w0w0w0w0w0wwu",
        "du000u000u0u00dd",
        "drRsbBbgGrrsggsu",
        "0000000000000000",
        "dhhTbBbgGrrsggtu",
        "drRTbBBgGRRsgghu",
        "drRTbBBGGrrsggtu",
        "dRRTBBBGGRRsGGTu",
        "dudduududduududd"
    }, 'w', 0xffb8935e, 'u', 0xff9c7949, 'd', 0xff826238, 's', 0xff241b12,
       'r', 0xffa62420, 'R', 0xff7c1916, 'n', 0xff6e4224, 'b', 0xff2e60a4,
       'B', 0xff204478, 'g', 0xff628226, 'G', 0xff48621b, 'y', 0xff9e8e26,
       'Y', 0xff7e701c, 't', 0xff1e7468, 'T', 0xff16544c, 'h', 0xffc4c2c8,
       '0', 0xff0c0906);

    private static final PixelSprite SPRITE_SAPI_ON = PixelSprite.of(new String[] {
        ".ttttttttt......",
        "ltttttttttr.....",
        "lccccccccrr.....",
        "lcccccfffrr.....",
        ".oooooffarr.....",
        ".....offarr.ww..",
        ".....ofafarwwww.",
        ".....ofaaarwwww.",
        ".....offafrwwwww",
        ".....obbbgggggwg",
        "....wwgggwwwwggg",
        "...wwwwggggggggg",
        "..wwwwgggggggggg",
        "..ssssssssssssss",
        "...ssssssssssss.",
        "................"
    }, 't', 0xfffff3fa, 'l', 0xfff3b1d4, 'c', 0xffffcde5, 'f', 0xffffebf6,
       'r', 0xffdc75ad, 'b', 0xffed98c4, 'a', 0xffd55f9c, 'o', 0xff9d386d,
       'w', 0xfff8f2f6, 'g', 0xffe0d3dd, 's', 0xffbba9b8);

    private static final PixelSprite SPRITE_SAPI_OFF = PixelSprite.of(new String[] {
        ".ttttttttt......",
        "ltttttttttr.....",
        "lccccccccrr.....",
        "lcccccfffrr.....",
        ".oooooffarr.....",
        ".....offarr.ww..",
        ".....ofafarwwww.",
        ".....ofaaarwwww.",
        ".....off00ww00ww",
        ".....obb0100010g",
        "....wwgg0010100g",
        "...wwwwg0001000g",
        "..wwwwgg0010100g",
        "..ssssss0100010s",
        "...sssss00sss00.",
        "................"
    }, 't', 0xffcfc6cd, 'l', 0xffb3aab1, 'c', 0xff9d949b, 'f', 0xffb8afb6,
       'r', 0xff80777e, 'b', 0xff8c828a, 'a', 0xff6b636a, 'o', 0xff5a5259,
       'w', 0xffa69ca4, 'g', 0xff8a8088, 's', 0xff6e656c, '0', 0xff160f15, '1', ACCENT);

    private static final PixelSprite SPRITE_SAPI_OFF_HOVER = PixelSprite.of(SPRITE_SAPI_OFF.rows(),
       't', 0xffcfc6cd, 'l', 0xffb3aab1, 'c', 0xff9d949b, 'f', 0xffb8afb6,
       'r', 0xff80777e, 'b', 0xff8c828a, 'a', 0xff6b636a, 'o', 0xff5a5259,
       'w', 0xffa69ca4, 'g', 0xff8a8088, 's', 0xff6e656c, '0', 0xff160f15, '1', INK);

    private SourceBadge sourceBadgeFor(ClientErbium.Row row) {
        if (row.ref().startsWith("external:")) return SourceBadge.ERBIUM;
        if (isMinecraftBinding(row)) return SourceBadge.MINECRAFT;
        if (row.vanilla() != null || row.kuma() != null) return LOADER_BADGE;
        return null;
    }

//? if mc >= 26
    private static void drawSourceBadgeIcon(GuiGraphicsExtractor g, int x, int y, SourceBadge badge) {
//? else
//?~     private static void drawSourceBadgeIcon(GuiGraphics g, int x, int y, SourceBadge badge) {
//? end
        switch (badge) {
            case MINECRAFT -> SPRITE_MINECRAFT.draw(g, x, y);
            case NEOFORGE -> SPRITE_NEOFORGE.draw(g, x, y);
            case FORGE -> SPRITE_FORGE.draw(g, x, y);
            case FABRIC -> SPRITE_FABRIC.draw(g, x, y);
            case QUILT -> SPRITE_QUILT.draw(g, x, y);
            case ERBIUM -> SPRITE_ERBIUM_API.draw(g, x, y);
        }
    }

//? if mc >= 26
    private void drawRemoteIcon(GuiGraphicsExtractor g, int x, int y, Section section, boolean hovered) {
//? else
//?~     private void drawRemoteIcon(GuiGraphics g, int x, int y, Section section, boolean hovered) {
//? end
        boolean enabled = section.remoteKeys().stream().anyMatch(client.remote()::selected);
        if (enabled) SPRITE_SAPI_ON.draw(g, x, y);
        else (hovered ? SPRITE_SAPI_OFF_HOVER : SPRITE_SAPI_OFF).draw(g, x, y);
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
                if (check) {
                    for (int i = 0; i < 4; i++) g.fill(left + i, top + 5 + i, left + i + 2, top + 7 + i, color);
                    for (int i = 0; i < 7; i++) g.fill(left + 3 + i, top + 8 - i, left + 5 + i, top + 10 - i, color);
                } else {
                    g.fill(left + 6, top, left + 11, top + 1, color);
                    g.fill(left + 10, top, left + 11, top + 10, color);
                    g.fill(left + 6, top + 9, left + 11, top + 10, color);
                    g.fill(left + 1, top + 4, left + 8, top + 6, color);
                    for (int i = 0; i < 3; i++) {
                        g.fill(left + i, top + 4 - i, left + i + 1, top + 6 + i, color);
                    }
                }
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
        int typeWidth = Math.min(61, (right - left) / 4);
        int keysWidth = Math.min(146, (right - left) / 2);
        int triggerX = right - typeWidth - 19;
        int keyWidth = Math.min(keysWidth, Math.max(36, triggerX - 4 - left - 24));
        int keyX = triggerX - 4 - keyWidth;
        boolean selected = remote.selected(key);
        var toggle = new InlineCheckbox(keyX - 4 - 20, y, selected,
            () -> update(() -> remote.select(List.of(key), !selected)));
        addWidget(toggle);
        paneWidgets.add(toggle);
        setThemedTooltip(toggle, label(selected ? "server_group_disable" : "server_group_enable"));
        bindingButton(row, keyX, y, keyWidth);
        typeButton(row, triggerX, y, typeWidth);
        if (client.differsFromDefaults(row)) addReset(label("reset"), right - 16, y, 16,
            () -> update(() -> remote.edit(key, null, true)));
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

    private ConflictSlider slider(Component name, int x, int y, int width, BindingConflict value, Consumer<BindingConflict> onChange) {
        var control = new ConflictSlider(name, x, y, width, value, onChange);
        addWidget(control);
        paneWidgets.add(control);
        return control;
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

    private void buildRow(ClientErbium.Row row, int y) {
        int left = sidebar + 12;
        int right = width - 14;
        int typeWidth = Math.min(61, (right - left) / 4);
        if (row.user() != null) {
            Draft value = drafts.getOrDefault(row.ref(), new Draft(row.name(), row.user().expression()));
            int available = right - left - typeWidth - 33;
            int nameWidth = Math.max(22, available / 4);
            int keysWidth = Math.max(36, available / 3);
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
            typeButton(row, right - typeWidth - 19, y, typeWidth);
            control(Component.literal("×"), right - 16, y, 16, () -> update(() -> save(row, row.shortcut(), true, false)));
            return;
        }
        int keysWidth = Math.min(146, (right - left) / 2);
        if (row.malilib() != null) {
            var entry = row.malilib();
            int advX = right - 19 - 22;
            var adv = new AdvancedSettingsButton(advX, y, entry.settingsModified(), () -> openPopup(row.ref()));
            setThemedTooltip(adv, malilibPreviewTooltip(entry));
            addWidget(adv);
            paneWidgets.add(adv);
            int toggleReserve = entry.hasToggle() ? 24 : 0;
            int keyWidth = Math.min(keysWidth, Math.max(36, advX - 4 - left - toggleReserve));
            int keyX = advX - 4 - keyWidth;
            if (entry.hasToggle()) {
                var toggle = new InlineCheckbox(keyX - 4 - 20, y, client.thirdParty.maLiLibToggle(row),
                    () -> update(() -> client.thirdParty.toggleMaLiLib(row)));
                addWidget(toggle);
                paneWidgets.add(toggle);
            }
            bindingButton(row, keyX, y, keyWidth);
            if (client.differsFromDefaults(row)) {
                addReset(label("reset_binding"), right - 16, y, 16, () ->
                    update(() -> save(row, row.defaults(), false, true)));
            }
            return;
        }
        if (row.ref().startsWith("ipn:")) {
            int advX = right - 19 - 22;
            var advanced = new AdvancedSettingsButton(advX, y, false, () -> openPopup(row.ref()));
            setThemedTooltip(advanced, IpnKeys.tooltip(row.ref()));
            addWidget(advanced);
            paneWidgets.add(advanced);
            int keyWidth = Math.min(keysWidth, Math.max(36, advX - 4 - left));
            bindingButton(row, advX - 4 - keyWidth, y, keyWidth);
            if (client.differsFromDefaults(row)) {
                addReset(label("reset_binding"), right - 16, y, 16,
                    () -> update(() -> save(row, row.defaults(), false, true)));
            }
            return;
        }
        if (row.ref().startsWith("emi:")) {
            int keyWidth = Math.min(keysWidth, Math.max(36, right - 19 - 24 - left));
            int keyX = right - 19 - keyWidth;
            int actionX = keyX - 24;
            if (row.ref().endsWith(":0")) {
                var add = new PlusButton(actionX, y, () -> update(() -> client.thirdParty.changeEmiSlot(row, true)));
                setThemedTooltip(add, label("emi.add_binding"));
                addWidget(add);
                paneWidgets.add(add);
            } else {
                var del = new PopupCloseButton(actionX, y, 20, false, () -> update(() -> client.thirdParty.changeEmiSlot(row, false)));
                setThemedTooltip(del, label("delete"));
                addWidget(del);
                paneWidgets.add(del);
            }
            bindingButton(row, keyX, y, keyWidth);
            if (client.differsFromDefaults(row)) {
                addReset(label("reset_binding"), right - 16, y, 16, () ->
                    update(() -> save(row, row.defaults(), false, true)));
            }
            return;
        }
        if (row.rei() != null || row.kuma() != null || ClientErbium.isProfileShortcut(row.ref())) {
            int keyWidth = Math.min(keysWidth, Math.max(36, right - 19 - left));
            bindingButton(row, right - 19 - keyWidth, y, keyWidth);
            if (client.differsFromDefaults(row)) {
                addReset(label("reset_binding"), right - 16, y, 16, () ->
                    update(() -> save(row, row.defaults(), false, true)));
            }
            return;
        }
        var keyBtn = bindingButton(row, right - typeWidth - keysWidth - 23, y, keysWidth);
        if (row.isReadOnly()) keyBtn.active = false;
        if (row.hasFixedTrigger()) {
            var trigger = control(label("gesture.single"), right - typeWidth - 19, y, typeWidth, () -> {});
            trigger.active = false;
        } else {
            typeButton(row, right - typeWidth - 19, y, typeWidth);
        }
        if (client.differsFromDefaults(row)) {
            addReset(label("reset_binding"), right - 16, y, 16, () ->
                update(() -> save(row, row.defaults(), false, true)));
        }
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

    private void typeButton(ClientErbium.Row row, int x, int y, int width) {
        Component text = row.malilib() != null
            ? label("malilib.trigger." + row.malilib().trigger().name().toLowerCase(Locale.ROOT))
            : label("gesture." + row.gesture().name().toLowerCase(Locale.ROOT));
        var button = control(text, x, y, width, () -> { if (commitDrafts()) update(() -> client.saveGesture(row)); });
        if (client.conflictOptions().triggers().showHints()) {
            String hint = row.malilib() == null ? row.gesture().name().toLowerCase(Locale.ROOT)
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
        var opts = client.conflictOptions();
        var threshold = opts.binding();
        boolean showBindings = client.tooltipShowBindings();
        var items = conflicts.get(row.ref());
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
        var targetRow = allRows.stream().filter(r -> r.ref().equals(ref)).findFirst().orElse(null);
        if (targetRow == null) return;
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
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).ref().equals(ref)) {
                    int targetY = 23 + i * ROW;
                    scroll = clamp(Math.max(0, targetY - (paneBottom() - paneTop()) / 3), maxScroll());
                    break;
                }
            }
        } else {
            Section found = null;
            for (var section : sections) {
                if (section.rows().stream().anyMatch(r -> r.ref().equals(ref))) {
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
                    for (int i = 0; i < found.rows().size(); i++) {
                        if (found.rows().get(i).ref().equals(ref)) {
                            int targetY = found.top() + 23 + i * ROW;
                            scroll = clamp(Math.max(0, targetY - (paneBottom() - paneTop()) / 3), maxScroll());
                            break;
                        }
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
        commitDrafts();
        recording = row.ref();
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

    boolean capturesWheel() { return isCapturing() && !redirectTarget && captured.size() < 4; }

    boolean captureInput(String key, int action) {
        if (!isCapturing()) return false;
        if (action == InputConstants.PRESS) {
            if (key.equals(InputConstants.UNKNOWN.getName())) return true;
            held.add(key);
            captured.add(key);
            if (recordingButton != null) {
                Component capturedLabel = captureLabel();
                var row = allRows.stream().filter(candidate -> candidate.ref().equals(recording)).findFirst();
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

    private void finishCapture() {
        String ref = recording;
        boolean output = redirectTarget;
        var keys = List.copyOf(captured);
        boolean cleared = keys.equals(List.of(Shortcut.ESCAPE));
        cancelCapture();
        if (ref.startsWith("ipn:alternative:") && popupRef != null) {
            int index = Integer.parseInt(ref.substring("ipn:alternative:".length()));
            update(() -> client.thirdParty.changeIpnAlternative(popupRow, index, cleared ? null : new Shortcut(keys, Set.of())));
            return;
        }
        allRows.stream().filter(row -> row.ref().equals(ref)).findFirst().ifPresent(row -> {
            if (output) {
                String name = drafts.getOrDefault(ref, new Draft(row.name(), row.user().expression())).name();
                draft(row, name, cleared ? "" : new Shortcut(keys, Set.of()).toString());
                commitDrafts();
                rebuild();
            } else {
                update(() -> save(row, cleared ? null : new Shortcut(keys, Set.of()), false, false));
            }
        });
    }

    void cancelCapture() {
        if (!isCapturing()) return;
        recording = null;
        redirectTarget = false;
        held.clear();
        captured.clear();
        buildPane();
    }

    private void save(ClientErbium.Row row, Shortcut shortcut, boolean delete, boolean reset) throws IOException {
        if (remoteRow(row)) {
            client.remote().edit(remoteKey(row), shortcut, reset);
            return;
        }
        Draft draft = drafts.getOrDefault(row.ref(), new Draft(row.name(), row.user() == null ? "" : row.user().expression()));
        try {
            client.save(row, draft.name(), row.category(), shortcut, draft.expression(), delete, reset);
        } catch (IOException | IllegalArgumentException e) {
            if (row.user() != null) failedRows.add(row.ref());
            throw e;
        }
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

    private boolean startScrollbarDrag(double mouseX, double mouseY, int button) {
        if (isCapturing() || mouseY < BODY_TOP
            || !InputConstants.Type.MOUSE.getOrCreate(button).getName().equals("key.mouse.left")) return false;
        boolean nav = mouseX >= sidebar - 6 && mouseX < sidebar && mouseY < navBottom;
        boolean pane = mouseX >= width - 7 && mouseY >= paneTop() && mouseY < paneBottom();
        if (!nav && !pane) return false;
        int max = nav ? maxNavScroll() : maxScroll();
        int topEdge = nav ? BODY_TOP : paneTop();
        int height = nav ? navBottom - BODY_TOP : paneBottom() - paneTop();
        if (max <= 0 || height <= 10) return false;
        paneWheel.cancel();
        navWheel.cancel();
        int thumb = thumbHeight(height, max);
        double top = topEdge + (height - thumb) * (nav ? navScroll : scroll) / max;
        thumbOffset = mouseY >= top && mouseY < top + thumb ? mouseY - top : thumb / 2.0;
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

//? if mc >= 1.21.9
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!draggingNav && !draggingPane) return super.mouseDragged(event, dx, dy);
        dragScrollbar(event.y());
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        pressedProfile = null;
        if (!draggingNav && !draggingPane) return super.mouseReleased(event);
        draggingNav = draggingPane = false;
        return true;
    }

//? else
//?~     @Override public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
//?~         if (!draggingNav && !draggingPane) return super.mouseDragged(mouseX, mouseY, button, dx, dy);
//?~         dragScrollbar(mouseY);
//?~         return true;
//?~     }
//?~
//?~     @Override public boolean mouseReleased(double mouseX, double mouseY, int button) {
//?~         pressedProfile = null;
//?~         if (!draggingNav && !draggingPane) return super.mouseReleased(mouseX, mouseY, button);
//?~         draggingNav = draggingPane = false;
//?~         return true;
//?~     }
//? end

    private boolean debugClick(double mouseX, double mouseY, int button, boolean titleModifiers) {
        if (serverReview || !"key.mouse.left".equals(InputConstants.Type.MOUSE.getOrCreate(button).getName())) {
            debugClicks = titleDebugClicks = 0;
            return false;
        }
        long now = System.nanoTime();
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
            if (event.x() < popupX || event.x() >= popupX + popupW || event.y() < popupY || event.y() >= popupY + popupH) {
                dismissPopup();
                return true;
            }
            for (var widget : List.copyOf(popupWidgets)) {
                if (widget.mouseClicked(event, doubleClick)) {
                    if (popupWidgets.contains(widget)) setFocused(widget);
                    return true;
                }
            }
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
//?~             if (mouseX < popupX || mouseX >= popupX + popupW || mouseY < popupY || mouseY >= popupY + popupH) {
//?~                 dismissPopup();
//?~                 return true;
//?~             }
//?~             for (var widget : List.copyOf(popupWidgets)) {
//?~                 if (widget.mouseClicked(mouseX, mouseY, button)) {
//?~                     if (popupWidgets.contains(widget)) setFocused(widget);
//?~                     return true;
//?~                 }
//?~             }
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
            if (key.equals(Shortcut.ESCAPE)
                    || (christmasGreetingOpen && (key.equals("key.keyboard.enter") || key.equals("key.keyboard.space")))) { // [CHRISTMAS_1_4_0]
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
//?~             if (key.equals(Shortcut.ESCAPE)
//?~                     || (christmasGreetingOpen && (key.equals("key.keyboard.enter") || key.equals("key.keyboard.space")))) { // [CHRISTMAS_1_4_0]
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
        if (client.themeDecorations()) ACTIVE_THEME.renderBackgroundDecor(graphics, width, height);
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
        scrollbar(graphics, width - 5, curPaneTop, curPaneBottom - curPaneTop, scroll, maxScroll());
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

    private List<Component> malilibPreviewTooltip(MaLiLibKeys.Entry entry) {
        var s = entry.settings();
        List<Component> lines = new ArrayList<>();
        lines.add(label("malilib.advanced_title").copy().withStyle(st -> st.withColor(ACCENT & 0xffffff)));
        lines.add(previewLine("malilib.opt.context", label("malilib.context." + s.context().name().toLowerCase(Locale.ROOT))));
        lines.add(previewLine("malilib.opt.activate_on", label("malilib.trigger." + s.activateOn().name().toLowerCase(Locale.ROOT))));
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
        popupRef = ref;
        buildPopup();
    }

    private boolean popupOpen() { return confirmation != null || popupRef != null || profileMenu != null || profilePrompt != null || christmasGreetingOpen; } // [CHRISTMAS_1_4_0]

    private void dismissPopup() {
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

    private void closePopup() {
        cancelCapture();
        confirmation = null;
        profileMenu = null;
        profilePrompt = null;
        profilePromptField = null;
        popupRef = null;
        popupRow = null;
        // [CHRISTMAS_1_4_0] START
        christmasGreetingOpen = false;
        christmasGreetingLines = List.of();
        // [CHRISTMAS_1_4_0] END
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
        if (profileMenu != null) {
            buildProfileMenu();
            return;
        }
        if (confirmation != null) {
            buildConfirmation();
            return;
        }
        // [CHRISTMAS_1_4_0] START
        if (christmasGreetingOpen) {
            buildChristmasGreeting();
            return;
        }
        // [CHRISTMAS_1_4_0] END
        if (popupRef == null) return;
        var row = allRows.stream().filter(r -> r.ref().equals(popupRef) && (r.isMalilib() || r.ref().startsWith("ipn:"))).findFirst().orElse(null);
        if (row == null) {
            popupRef = null;
            return;
        }
        popupRow = row;
        if (row.ref().startsWith("ipn:")) {
            buildIpnPopup(row);
            return;
        }
        var entry = row.malilib();
        var s = client.thirdParty.maLiLibSettings(row);
        List<Component> labels = new ArrayList<>();
        labels.add(label("malilib.opt.context"));
        labels.add(label("malilib.opt.activate_on"));
        labels.add(label("malilib.opt.allow_extra"));
        labels.add(label("malilib.opt.order_sensitive"));
        labels.add(label("malilib.opt.exclusive"));
        labels.add(label("malilib.opt.cancel"));
        if (s.supportsAllowEmpty()) labels.add(label("malilib.opt.allow_empty"));

        int maxLabel = labels.stream().mapToInt(font::width).max().orElse(100);
        int controlWidth = 84;
        layoutAdvancedPopup(maxLabel, controlWidth, 30 + labels.size() * 24 + 8);

        int closeX = popupX + popupW - 24;
        var close = new PopupCloseButton(closeX, popupY + 5, this::closePopup);
        setThemedTooltip(close, label("close"));
        addWidget(close);
        popupWidgets.add(close);
        if (entry.settingsModified()) {
            var reset = new ResetButton(label("reset_binding"), closeX - 20, popupY + 5, 18,
                () -> update(() -> client.thirdParty.resetMaLiLibSettings(row)));
            setThemedTooltip(reset, label("reset"));
            addWidget(reset);
            popupWidgets.add(reset);
        }

        int rowX = popupX + 10;
        int rowW = popupW - 20;
        int y = popupY + 30;
        addPopupCycle(label("malilib.opt.context"), label("malilib.context." + s.context().name().toLowerCase(Locale.ROOT)),
            rowX, y, rowW, controlWidth, () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withContext(s.context().next()))));
        y += 24;
        addPopupCycle(label("malilib.opt.activate_on"), label("malilib.trigger." + s.activateOn().name().toLowerCase(Locale.ROOT)),
            rowX, y, rowW, controlWidth, () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withActivateOn(s.activateOn().next()))));
        y += 24;
        addPopupCheckbox(label("malilib.opt.allow_extra"), rowX, y, rowW, s.allowExtraKeys(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withAllowExtraKeys(!s.allowExtraKeys()))));
        y += 24;
        addPopupCheckbox(label("malilib.opt.order_sensitive"), rowX, y, rowW, s.orderSensitive(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withOrderSensitive(!s.orderSensitive()))));
        y += 24;
        addPopupCheckbox(label("malilib.opt.exclusive"), rowX, y, rowW, s.exclusive(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withExclusive(!s.exclusive()))));
        y += 24;
        addPopupCheckbox(label("malilib.opt.cancel"), rowX, y, rowW, s.cancel(),
            () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withCancel(!s.cancel()))));
        y += 24;
        if (s.supportsAllowEmpty()) {
            addPopupCheckbox(label("malilib.opt.allow_empty"), rowX, y, rowW, s.allowEmpty(),
                () -> update(() -> client.thirdParty.maLiLibSettings(row, s.withAllowEmpty(!s.allowEmpty()))));
        }
    }

    private void layoutAdvancedPopup(int maxLabel, int controlWidth, int popupHeight) {
        popupW = Math.min(width - 16, Math.max(220, maxLabel + controlWidth + 40));
        popupH = popupHeight;
        if (popupW + 16 <= width - sidebar) {
            popupX = sidebar + (width - sidebar - popupW) / 2;
        } else {
            popupX = (width - popupW) / 2;
        }
        popupY = Math.max(8, (height - popupH) / 2);
    }

    private void buildIpnPopup(ClientErbium.Row row) {
        var settings = client.thirdParty.ipnSettings(row);
        int count = Math.max(3, settings.alternatives().size());
        List<Component> names = List.of(label("malilib.opt.activate_on"), label("malilib.opt.context"),
            label("malilib.opt.allow_extra"), label("malilib.opt.order_sensitive"), label("ipn.modifier"));
        int maxLabel = names.stream().mapToInt(font::width).max().orElse(100);
        int controlWidth = 84;
        layoutAdvancedPopup(maxLabel, controlWidth, 36 + 20 * (names.size() + count));
        var close = new PopupCloseButton(popupX + popupW - 24, popupY + 5, this::closePopup);
        setThemedTooltip(close, label("close"));
        addWidget(close);
        popupWidgets.add(close);
        int x = popupX + 8;
        int w = popupW - 16;
        int y = popupY + 29;
        for (int i = 0; i < names.size(); i++, y += 20) {
            int index = i;
            Object value = settings.values().get(i);
            addPopupCycle(names.get(i), ipnSettingValue(i, value), x, y, w - 24, controlWidth,
                () -> update(() -> client.thirdParty.changeIpnSetting(row, index, false)));
            popupReset(x + w - 20, y, !value.equals(settings.defaults().get(i)),
                () -> update(() -> client.thirdParty.changeIpnSetting(row, index, true)));
        }
        for (int i = 0; i < count; i++, y += 20) {
            int index = i;
            String ref = "ipn:alternative:" + i;
            Shortcut key = i < settings.alternatives().size() ? settings.alternatives().get(i) : null;
            addPopupCycle(label("ipn.alternative", i + 1), ref.equals(recording) ? captureLabel()
                : Component.literal(displayShortcut(key)), x, y, w - 24, controlWidth, () -> {
                    if (index > settings.alternatives().size()) return;
                    recording = ref;
                    redirectTarget = false;
                    held.clear();
                    captured.clear();
                    buildPopup();
                });
            if (ref.equals(recording)) recordingButton = (OutlineButton) popupWidgets.get(popupWidgets.size() - 1);
            popupReset(x + w - 20, y, key != null,
                () -> update(() -> client.thirdParty.changeIpnAlternative(row, index, null)));
        }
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
        g.fill(0, 0, width, height, 0x55000000);
        g.fill(popupX, popupY, popupX + popupW, popupY + popupH, TOOLTIP_SURFACE);
        g.fill(popupX, popupY, popupX + popupW, popupY + 1, TOOLTIP_BORDER);
        g.fill(popupX, popupY + popupH - 1, popupX + popupW, popupY + popupH, TOOLTIP_BORDER);
        g.fill(popupX, popupY + 1, popupX + 1, popupY + popupH - 1, TOOLTIP_BORDER);
        g.fill(popupX + popupW - 1, popupY + 1, popupX + popupW, popupY + popupH - 1, TOOLTIP_BORDER);
        graphicsLine(g, popupX + 8, popupX + popupW - 8, popupY + 26);
        var row = popupRow;
        int maxTitle = Math.max(16, popupW - (row != null && row.malilib() != null && row.malilib().settingsModified() ? 56 : 36));
        Component titleComp = christmasGreetingOpen ? label("christmas.greeting.title") // [CHRISTMAS_1_4_0]
            : profilePrompt != null ? profilePrompt.title() : profileMenu != null ? Component.literal(profileMenu.name())
            : confirmation != null ? confirmation.title() : Component.literal(row.name());
        // [CHRISTMAS_1_4_0] START
        int titleX = popupX + 10;
        if (christmasGreetingOpen) {
            ErbiumToast.drawChristmasTreeIcon(g, popupX + 10, popupY + 8);
            titleX += 13;
            maxTitle = Math.max(16, maxTitle - 13);
        }
        // [CHRISTMAS_1_4_0] END
//? if mc >= 26
        g.text(font, fitText(titleComp, maxTitle, titleX, popupY + 6, maxTitle, 16, titleComp), titleX, popupY + 10, ACCENT, TEXT_SHADOW);
//? else
//?~         g.drawString(font, fitText(titleComp, maxTitle, titleX, popupY + 6, maxTitle, 16, titleComp), titleX, popupY + 10, ACCENT, TEXT_SHADOW);
//? end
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
        // [CHRISTMAS_1_4_0] START
        if (christmasGreetingOpen) {
            int lineY = popupY + 34;
            for (var line : christmasGreetingLines) {
//? if mc >= 26
                g.text(font, line, popupX + 10, lineY, INK, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, line, popupX + 10, lineY, INK, TEXT_SHADOW);
//? end
                lineY += font.lineHeight + 3;
            }
        }
        // [CHRISTMAS_1_4_0] END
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
        if (!popupOpen() && page == Page.SETTINGS && mouseY >= contentTop() && mouseY < paneTop()) {
            for (var tab : settingsTabWidgets) {
                if (mouseX >= tab.getX() && mouseX < tab.getX() + tab.getWidth()
                        && mouseY >= tab.getY() && mouseY < tab.getY() + tab.getHeight()) return tooltips.get(tab);
            }
        }
        List<Component> widgetTip = hoveredWidgetTooltip(mouseX, mouseY);
        Component clipTip = hoveredClip(mouseX, mouseY);
        if (widgetTip == null || widgetTip.isEmpty()) {
            return clipTip == null ? null : List.of(clipTip);
        }
        if (clipTip == null) return widgetTip;
        String clipText = clipTip.getString();
        for (Component existing : widgetTip) {
            if (existing.getString().contains(clipText)) return widgetTip;
        }
        List<Component> combined = new ArrayList<>(widgetTip.size() + 1);
        combined.add(clipTip);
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
        scrollbar(g, sidebar - 4, BODY_TOP, navBottom - BODY_TOP, navScroll, maxNavScroll());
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
        int keysWidth = Math.min(146, (right - left) / 2);
        if (remoteRow(row)) {
            int typeWidth = Math.min(61, (right - left) / 4);
            int triggerX = right - typeWidth - 19;
            int keyWidth = Math.min(keysWidth, Math.max(36, triggerX - 4 - left - 24));
            int controlsLeft = triggerX - 4 - keyWidth - 24;
            return Math.max(8, controlsLeft - left - 8);
        }
        if (row.malilib() != null) {
            int advX = right - 19 - 22;
            int toggleReserve = row.malilib().hasToggle() ? 24 : 0;
            int keyWidth = Math.min(keysWidth, Math.max(36, advX - 4 - left - toggleReserve));
            int controlsLeft = advX - 4 - keyWidth - toggleReserve;
            return Math.max(8, controlsLeft - left - 8);
        }
        if (row.ref().startsWith("emi:")) {
            int keyWidth = Math.min(keysWidth, Math.max(36, right - 19 - 24 - left));
            int controlsLeft = right - 19 - keyWidth - 24;
            return Math.max(8, controlsLeft - left - 8);
        }
        if (row.rei() != null || row.kuma() != null || ClientErbium.isProfileShortcut(row.ref())) {
            int keyWidth = Math.min(keysWidth, Math.max(36, right - 19 - left));
            int controlsLeft = right - 19 - keyWidth;
            return Math.max(8, controlsLeft - left - 8);
        }
        int typeWidth = Math.min(61, (right - left) / 4);
        int controlsLeft = right - typeWidth - keysWidth - 23;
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
            if (page == Page.CUSTOM || section.collapsed()) continue;
            boolean flashActive = flashRowRef != null && System.nanoTime() < flashRowUntil;
            for (int i = 0; i < section.rows().size(); i++) {
                int rowY = y + 23 + i * ROW;
                if (!visible(rowY)) continue;
                var row = section.rows().get(i);
                if (flashActive && row.ref().equals(flashRowRef)) {
                    g.fill(left - 4, rowY - 1, right + 4, rowY + 21, 0x38ffadc9);
                }
                int textWidth = rowLabelWidth(row, left, right);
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
                g.text(font, fitText(nameComp, textWidth, left, rowY, textWidth, 20, nameComp), left, rowY + 6, INK, TEXT_SHADOW);
//? else
//?~                 g.drawString(font, fitText(nameComp, textWidth, left, rowY, textWidth, 20, nameComp), left, rowY + 6, INK, TEXT_SHADOW);
//? end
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
    private static void scrollbar(GuiGraphicsExtractor g, int x, int y, int height, double scroll, int max) {
//? else
//?~     private static void scrollbar(GuiGraphics g, int x, int y, int height, double scroll, int max) {
//? end
        if (max == 0 || height <= 0) return;
        int thumb = thumbHeight(height, max);
        int top = y + (int) ((height - thumb) * scroll / max);
        g.fill(x, y, x + 2, y + height, BORDER);
        g.fill(x, top, x + 2, top + thumb, MUTED);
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

    // [CHRISTMAS_1_4_0] START
    private void buildChristmasGreeting() {
        popupW = Math.min(Math.max(1, width - 16), 300);
        int textWidth = Math.max(1, popupW - 20);
        var wrapped = new ArrayList<FormattedCharSequence>();
        for (String paragraph : label("christmas.greeting.body").getString().split("\n")) {
            wrapped.addAll(font.split(Component.literal(paragraph), textWidth));
        }
        christmasGreetingLines = List.copyOf(wrapped);
        popupH = 68 + christmasGreetingLines.size() * (font.lineHeight + 3);
        popupX = (width - popupW) / 2;
        popupY = Math.max(8, (height - popupH) / 2);
        int buttonWidth = Math.min(Math.max(60, popupW - 20), 120);
        int buttonX = popupX + (popupW - buttonWidth) / 2;
        int buttonY = popupY + popupH - 28;
        var ok = new OutlineButton(label("christmas.greeting.ok"), buttonX, buttonY, buttonWidth,
            ButtonStyle.STANDARD, this::closePopup);
        var close = new PopupCloseButton(popupX + popupW - 24, popupY + 5, this::closePopup);
        setThemedTooltip(close, label("close"));
        for (var button : List.of(ok, close)) {
            addWidget(button);
            popupWidgets.add(button);
        }
    }
    // [CHRISTMAS_1_4_0] END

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
            if (sc == null) continue;
            if (visualSingleOnly && (sc.size() != 1 || !sc.modifiers().isEmpty())) continue;
            BindingConflict highest = BindingConflict.NONE;
            for (var item : conflicts.getOrDefault(row.ref(), List.of())) {
                if (bindingThreshold.shows(item.severity())) {
                    highest = higher(highest, item.severity());
                }
            }
            if (filterMode == FilterMode.CONFLICTS && highest == BindingConflict.NONE) continue;
            String text = formatTooltipEntryLabel(row.category(), row.name(), sc, showCategory, showBindings);
            var target = new ConflictTarget(highest, row.ref(), text);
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
                int ix = cx - 3;
                int iy = cy - 3;
                g.fill(ix, iy, ix + 3, iy + 3, textColor);
                g.fill(ix + 4, iy, ix + 7, iy + 3, textColor);
                g.fill(ix, iy + 4, ix + 3, iy + 7, textColor);
                g.fill(ix + 4, iy + 4, ix + 7, iy + 7, textColor);
            } else if (icon == VisualKeyboardLayout.Icon.COMMAND) {
                // 9x9 Command (⌘) icon
                g.fill(cx - 2, cy - 4, cx - 1, cy + 5, textColor);
                g.fill(cx + 2, cy - 4, cx + 3, cy + 5, textColor);
                g.fill(cx - 4, cy - 2, cx + 5, cy - 1, textColor);
                g.fill(cx - 4, cy + 2, cx + 5, cy + 3, textColor);
                g.fill(cx - 4, cy - 4, cx - 2, cy - 3, textColor);
                g.fill(cx - 4, cy - 4, cx - 3, cy - 2, textColor);
                g.fill(cx + 3, cy - 4, cx + 5, cy - 3, textColor);
                g.fill(cx + 4, cy - 4, cx + 5, cy - 2, textColor);
                g.fill(cx - 4, cy + 4, cx - 2, cy + 5, textColor);
                g.fill(cx - 4, cy + 3, cx - 3, cy + 5, textColor);
                g.fill(cx + 3, cy + 4, cx + 5, cy + 5, textColor);
                g.fill(cx + 4, cy + 3, cx + 5, cy + 5, textColor);
            } else if (icon == VisualKeyboardLayout.Icon.MENU) {
                int ix = cx - 4;
                int iy = cy - 4;
                g.fill(ix, iy, ix + 9, iy + 1, textColor);
                g.fill(ix, iy + 8, ix + 9, iy + 9, textColor);
                g.fill(ix, iy + 1, ix + 1, iy + 8, textColor);
                g.fill(ix + 8, iy + 1, ix + 9, iy + 8, textColor);
                g.fill(ix + 2, iy + 2, ix + 7, iy + 3, textColor);
                g.fill(ix + 2, iy + 4, ix + 7, iy + 5, textColor);
                g.fill(ix + 2, iy + 6, ix + 7, iy + 7, textColor);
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

    private static final String[] PIXEL_STAR = {
        "..X..",
        ".XXX.",
        "XXXXX",
        ".XXX.",
        ".X.X."
    };

    private static final String[] PIXEL_DIAMOND = {
        "..X..",
        ".XOX.",
        "XOOOX",
        ".XXX.",
        "..X.."
    };

    private void buildThemesTab(int left, int top, int width) {
        int y = top + 20;
        for (ErbiumTheme theme : ErbiumThemes.all()) {
            if (!client.hasTheme(theme.id())) continue;
            if (visible(y, 42)) {
                boolean active = ACTIVE_THEME.id().equals(theme.id());
                var card = new ThemeCardButton(theme, left, y, width, 42, true, active, () -> {
                    if (active) return;
                    update(() -> {
                        client.selectTheme(theme.id());
                        applyThemeColors();
                    });
                });
                addWidget(card);
                paneWidgets.add(card);
            }
            y += 48;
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
    private static void drawPixelStar(GuiGraphicsExtractor g, int x, int y, int color) {
//? else
//?~     private static void drawPixelStar(GuiGraphics g, int x, int y, int color) {
//? end
        for (int row = 0; row < PIXEL_STAR.length; row++) {
            String line = PIXEL_STAR[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == 'X') g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

//? if mc >= 26
    private static void drawPixelDiamond(GuiGraphicsExtractor g, int x, int y, int rimColor, int coreColor) {
//? else
//?~     private static void drawPixelDiamond(GuiGraphics g, int x, int y, int rimColor, int coreColor) {
//? end
        for (int row = 0; row < PIXEL_DIAMOND.length; row++) {
            String line = PIXEL_DIAMOND[row];
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                if (c == 'X') g.fill(x + col, y + row, x + col + 1, y + row + 1, rimColor);
                else if (c == 'O') g.fill(x + col, y + row, x + col + 1, y + row + 1, coreColor);
            }
        }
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

    private final class ThemeCardButton extends ThemedButton {
        private final ErbiumTheme theme;
        private final boolean unlocked;
        private final boolean selected;

        ThemeCardButton(ErbiumTheme theme, int x, int y, int width, int height,
                        boolean unlocked, boolean selected, Runnable click) {
            super(x, y, width, height, label(theme.nameKey()), ignored -> click.run(), DEFAULT_NARRATION);
            this.theme = theme;
            this.unlocked = unlocked;
            this.selected = selected;
            this.active = unlocked;
        }

//? if mc >= 26
        @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float delta) {
//? else
//?~         @Override protected void drawThemedContents(GuiGraphics g, int x, int y, float delta) {
//? end
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            boolean hover = unlocked && (isHovered() || isFocused());
            int fill = selected ? ACTIVE_FILL : hover ? BUTTON_HOVER : BUTTON_SURFACE;
            int stroke = selected ? ACCENT : hover ? HOVER_STROKE : BORDER;
            fillControl(g, left, top, right, bottom, hover, selected, fill);
            g.fill(left, top, right, top + 1, stroke);
            g.fill(left, bottom - 1, right, bottom, stroke);
            g.fill(left, top + 1, left + 1, bottom - 1, stroke);
            g.fill(right - 1, top + 1, right, bottom - 1, stroke);
            if (selected) g.fill(left + 1, top + 1, left + 3, bottom - 1, ACCENT);

            ErbiumToast.drawThemeSwatchIcon(g, theme.previewColors(), left + 10, top + (getHeight() - 16) / 2);

            Component status = label(selected ? "themes.active" : unlocked ? "themes.owned" : "themes.locked");
            int statusW = font.width(status);
            int statusX = right - statusW - 10;
            int statusColor = selected ? ACCENT : unlocked ? INK : MUTED;
//? if mc >= 26
            g.text(font, status, statusX, top + 8, statusColor, TEXT_SHADOW);
//? else
//?~             g.drawString(font, status, statusX, top + 8, statusColor, TEXT_SHADOW);
//? end

            int textX = left + 34;
            int titleW = Math.max(16, statusX - textX - 8);
            Component nameComp = label(theme.nameKey());
            if (selected) nameComp = nameComp.copy().withStyle(ChatFormatting.BOLD);
            String fittedName = fitText(nameComp, titleW, textX, top + 6, titleW, 12, nameComp);
//? if mc >= 26
            g.text(font, fittedName, textX, top + 8, unlocked ? (selected ? ACCENT : INK) : MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fittedName, textX, top + 8, unlocked ? (selected ? ACCENT : INK) : MUTED, TEXT_SHADOW);
//? end

            int descW = Math.max(16, right - textX - 10);
            Component hintComp = label(theme.unlockHintKey());
            String fittedHint = fitText(hintComp, descW, textX, top + 22, descW, 12, hintComp);
//? if mc >= 26
            g.text(font, fittedHint, textX, top + 24, MUTED, TEXT_SHADOW);
//? else
//?~             g.drawString(font, fittedHint, textX, top + 24, MUTED, TEXT_SHADOW);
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
            int rarityColor = collector
                ? (ACTIVE_THEME.isLight() ? 0xffa83878 : (0xff000000 | pearlIridescentRgb(seconds * 0.22)))
                : rarity.color(ACTIVE_THEME.isLight());
            int accentRgb = rarityColor & 0xffffff;

            fillControl(g, left, top, right, bottom, hover, false, hover ? BUTTON_HOVER : BUTTON_SURFACE);

            int stroke = BORDER;
            if (unlocked) {
                if (collector) {
                    // Pearl-iridescent horizontal gradient tint (erbium pink -> silver white -> soft lavender)
                    int segs = 12;
                    for (int s = 0; s < segs; s++) {
                        int sx0 = left + 1 + (cardW - 2) * s / segs;
                        int sx1 = left + 1 + (cardW - 2) * (s + 1) / segs;
                        int segRgb = pearlIridescentRgb(seconds * 0.18 + s / (double) segs);
                        int a = hover ? 0x36000000 : 0x24000000;
                        g.fill(sx0, top + 1, sx1, bottom - 1, a | segRgb);
                    }
                    stroke = 0xd8000000 | pearlIridescentRgb(seconds * 0.25);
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
                    int bright = collector ? pearlIridescentRgb(seconds * 0.45 + 0.33) : lightenRgb(accentRgb);
                    drawBackgroundSweep(g, left + 1, top + 1, right - 1, bottom - 1, sweepCenter, bright);
                }
            }

            // 5-star Collector: pearlescent floating diamond motes
            if (unlocked && collector && cardW > 48) {
                for (int i = 0; i < 8; i++) {
                    double wave = Math.sin(seconds * (1.8 + i * 0.37) + i * 1.5);
                    if (wave <= 0.15) continue;
                    int alpha = Math.min(230, (int) Math.round(((wave - 0.15) / 0.85) * 215)) << 24;
                    int px = left + 36 + ((i * 47 + 13) % Math.max(12, cardW - 48));
                    int py = top + 5 + ((i * 23 + 9) % Math.max(8, cardH - 10));
                    int moteRgb = pearlIridescentRgb(seconds * 0.3 + i * 0.19);
                    int c = alpha | moteRgb;
                    g.fill(px, py, px + 1, py + 1, c);
                    if (wave > 0.6) {
                        int soft = ((alpha >>> 1) & 0xff000000) | 0xf4f2fa;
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
                    int topC = 0xff000000 | pearlIridescentRgb(seconds * 0.25 + s / (double) segs);
                    int botC = 0xff000000 | pearlIridescentRgb(seconds * 0.25 + 0.5 - s / (double) segs);
                    g.fill(bx0, top, bx1, top + 1, topC);
                    g.fill(bx0, bottom - 1, bx1, bottom, botC);
                }
                int vSegs = 6;
                for (int s = 0; s < vSegs; s++) {
                    int by0 = top + 1 + (cardH - 2) * s / vSegs;
                    int by1 = top + 1 + (cardH - 2) * (s + 1) / vSegs;
                    int leftC = 0xff000000 | pearlIridescentRgb(seconds * 0.25 + s * 0.14);
                    int rightC = 0xff000000 | pearlIridescentRgb(seconds * 0.25 + 0.5 + s * 0.14);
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
                        ? (0xff000000 | pearlIridescentRgb(seconds * 0.25 + i * 0.16))
                        : 0xff9a8a9c;
                    int core = unlocked ? 0xfffff7fc : 0xff6e6270;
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

        private int lightenRgb(int rgb) {
            int r = Math.min(255, ((rgb >>> 16) & 0xff) + 75);
            int g = Math.min(255, ((rgb >>> 8) & 0xff) + 75);
            int b = Math.min(255, (rgb & 0xff) + 75);
            return (r << 16) | (g << 8) | b;
        }
    }

    @Override public void removed() {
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