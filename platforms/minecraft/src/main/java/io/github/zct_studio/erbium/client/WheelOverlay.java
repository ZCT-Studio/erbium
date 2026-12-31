// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import io.github.zct_studio.erbium.core.InputDispatcher;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end

final class WheelOverlay {
    static final int PAGE_SIZE = 8;
    private static final double DEADZONE = 12.0;
    private static final double MAX_CURSOR_RADIUS = 36.0;
    private static final long FADE_IN_MS = 70L;

    record Entry(String ref, String name, String category, String iconId, boolean isDefault, InputDispatcher.Binding binding) {}

    private boolean open;
    private List<Entry> entries = List.of();
    private int page;
    private double cursorX;
    private double cursorY;
    private int lastSelected = -1;
    private long openAtMs;

    private int[] cachedRuns = new int[0];
    private int cachedRunLen;
    private int cacheInnerR = -1;
    private int cacheOuterR = -1;
    private int cacheCount = -1;
    private int cacheSelected = -2;
    private int cacheBorder;
    private int cacheAccent;
    private int cacheNormalFill;
    private int cacheCenterFill;
    private int cacheSelectedFill;

    boolean isOpen() { return open; }

    void open(List<Entry> items) {
        if (items == null || items.isEmpty()) {
            cancel();
            return;
        }
        entries = List.copyOf(items);
        page = 0;
        cursorX = 0;
        cursorY = 0;
        lastSelected = -1;
        openAtMs = System.currentTimeMillis();
        open = true;
    }

    void cancel() {
        open = false;
        entries = List.of();
        page = 0;
        cursorX = 0;
        cursorY = 0;
        lastSelected = -1;
    }

    Entry commit() {
        if (!open) return null;
        Entry chosen = selectedEntry();
        cancel();
        if (chosen != null) playSound(1.15f, 0.25f);
        return chosen;
    }

    void onMouseMove(double dx, double dy) {
        if (!open) return;
        double sens = 0.5;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) sens = mc.options.sensitivity().get();
        double f = sens * 0.6 + 0.2;
        double mult = f * f * f * 8.0 * 0.55;
        cursorX += dx * mult;
        cursorY += dy * mult;
        double dist = Math.hypot(cursorX, cursorY);
        if (dist > MAX_CURSOR_RADIUS) {
            double scale = MAX_CURSOR_RADIUS / dist;
            cursorX *= scale;
            cursorY *= scale;
        }
        int nowSel = selectedIndex(pageEntries().size());
        if (nowSel != lastSelected) {
            lastSelected = nowSel;
            if (nowSel >= 0) playSound(1.45f, 0.15f);
        }
    }

    boolean onScroll(double vertical) {
        if (!open) return false;
        if (vertical == 0) return true;
        int pages = pageCount();
        if (pages > 1) {
            page = Math.floorMod(page + (vertical > 0 ? -1 : 1), pages);
            lastSelected = selectedIndex(pageEntries().size());
            playSound(1.3f, 0.15f);
        } else {
            int count = pageEntries().size();
            if (count > 0) {
                int current = selectedIndex(count);
                int next = vertical < 0
                    ? (current < 0 ? 0 : Math.floorMod(current + 1, count))
                    : (current < 0 ? count - 1 : Math.floorMod(current - 1, count));
                double theta = -Math.PI / 2.0 + next * ((Math.PI * 2.0) / count);
                double r = Math.min(MAX_CURSOR_RADIUS - 4.0, Math.max(DEADZONE + 12.0, 26.0));
                cursorX = Math.cos(theta) * r;
                cursorY = Math.sin(theta) * r;
                if (next != lastSelected) {
                    lastSelected = next;
                    playSound(1.45f, 0.15f);
                }
            }
        }
        return true;
    }

    private static void playSound(float pitch, float volume) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
//? if mc >= 26.4
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch, volume));
//? else
//?~             mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, volume));
//? end
        }
    }

    private static int scaleAlpha(int argb, float factor) {
        if (factor >= 0.99f) return argb;
        int a = Math.max(0, Math.min(255, Math.round(((argb >>> 24) & 0xff) * factor)));
        return (a << 24) | (argb & 0x00ffffff);
    }

    private int pageCount() {
        return entries.isEmpty() ? 0 : (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    private List<Entry> pageEntries() {
        if (entries.isEmpty()) return List.of();
        int from = Math.min(page * PAGE_SIZE, entries.size());
        int to = Math.min(from + PAGE_SIZE, entries.size());
        return entries.subList(from, to);
    }

    private int selectedIndex(int count) {
        if (count <= 0) return -1;
        double dist = Math.hypot(cursorX, cursorY);
        if (dist < DEADZONE) return -1;
        double angle = Math.atan2(cursorY, cursorX) + Math.PI / 2.0;
        if (angle < 0) angle += Math.PI * 2.0;
        double span = (Math.PI * 2.0) / count;
        int idx = (int) Math.floor(((angle + span * 0.5) % (Math.PI * 2.0)) / span);
        return Math.min(count - 1, Math.max(0, idx));
    }

    private Entry selectedEntry() {
        List<Entry> visible = pageEntries();
        int idx = selectedIndex(visible.size());
        return idx >= 0 && idx < visible.size() ? visible.get(idx) : null;
    }

//? if mc >= 26
    void render(GuiGraphicsExtractor g, ClientErbium client) {
//? else
//?~     void render(GuiGraphics g, ClientErbium client) {
//? end
        if (!open || entries.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (client.currentScreen() != null) {
            cancel();
            return;
        }
        Font font = mc.font;
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int cx = sw / 2;
        int cy = sh / 2;
        ErbiumTheme theme = client.activeTheme();

        List<Entry> visible = pageEntries();
        int count = visible.size();
        int selected = selectedIndex(count);

        // ~66% of screen short edge
        double guiScale = Math.max(1.0, mc.getWindow().getGuiScale());
        double targetPhysicalR = Math.min(mc.getWindow().getWidth(), mc.getWindow().getHeight()) * 0.33;
        int maxGuiR = Math.max(64, Math.min(sw, sh) * 46 / 100);
        int outerR = Math.max(64, Math.min(maxGuiR, (int) Math.round(targetPhysicalR / guiScale)));
        int innerR = Math.max(26, (int) Math.round(outerR * 0.38));
        double span = (Math.PI * 2.0) / count;
        boolean light = theme.isLight();
        boolean shadow = true;
        int glassRgb = light ? blendArgb(0xff0d0b0c, theme.ink(), 0.34) & 0x00ffffff : (theme.surface() & 0x00ffffff);
        int normalFill = glassRgb | 0x84000000;
        int centerFill = (light ? glassRgb : (theme.tooltipSurface() & 0x00ffffff)) | 0x68000000;
        int selectedFill = light
            ? (blendArgb(0xff000000 | glassRgb, theme.accent(), 0.34) & 0x00ffffff) | 0xb4000000
            : (theme.activeFill() & 0x00ffffff) | 0xc0000000;
        int borderColor = light
            ? (blendArgb(theme.tooltipBorder(), 0xffffffff, 0.14) & 0x00ffffff) | 0xcc000000
            : (theme.tooltipBorder() & 0x00ffffff) | 0xcc000000;
        int accentBorder = light
            ? (blendArgb(theme.accent(), 0xffffffff, 0.28) & 0x00ffffff) | 0xff000000
            : (theme.accent() & 0x00ffffff) | 0xff000000;
        int textNormal = light ? (blendArgb(0xffffffff, theme.surface(), 0.20) & 0x00ffffff) | 0xff000000 : theme.ink();
        int textSelected = light ? (blendArgb(theme.accent(), 0xffffffff, 0.38) & 0x00ffffff) | 0xff000000 : theme.accent();
        int textMuted = light ? (blendArgb(0xffcbc6c0, theme.surface(), 0.24) & 0x00ffffff) | 0xff000000 : theme.muted();

        float fade = Math.min(1.0f, Math.max(0.08f, (System.currentTimeMillis() - openAtMs) / (float) FADE_IN_MS));
        ensureRingCache(innerR, outerR, count, selected, normalFill, centerFill, selectedFill, borderColor, accentBorder);
        int[] runs = cachedRuns;
        if (fade >= 0.99f) {
            for (int i = 0; i < cachedRunLen; i += 5) {
                g.fill(cx + runs[i], cy + runs[i + 1], cx + runs[i + 2], cy + runs[i + 3], runs[i + 4]);
            }
        } else {
            for (int i = 0; i < cachedRunLen; i += 5) {
                g.fill(cx + runs[i], cy + runs[i + 1], cx + runs[i + 2], cy + runs[i + 3], scaleAlpha(runs[i + 4], fade));
            }
            textNormal = scaleAlpha(textNormal, fade);
            textSelected = scaleAlpha(textSelected, fade);
            textMuted = scaleAlpha(textMuted, fade);
            borderColor = scaleAlpha(borderColor, fade);
            accentBorder = scaleAlpha(accentBorder, fade);
            centerFill = scaleAlpha(centerFill, fade);
        }

        // Draw icons and up to 2-line wrapped labels inside each sector
        double midR = (innerR + outerR) * 0.52;
        int chordW = count <= 2
            ? (int) Math.round(outerR * 1.05)
            : (int) Math.round(2.0 * midR * Math.sin(Math.PI / count) * 0.84);
        int maxLabelW = Math.max(44, Math.min(136, chordW));
        int lineStep = font.lineHeight + 2;
        for (int i = 0; i < count; i++) {
            Entry entry = visible.get(i);
            double theta = -Math.PI / 2.0 + i * span;
            int sx = cx + (int) Math.round(Math.cos(theta) * midR);
            int sy = cy + (int) Math.round(Math.sin(theta) * midR);
            boolean isSelected = i == selected;
            int textColor = isSelected ? textSelected : textNormal;
            ErbiumIcons.Icon icon = client.icons().get(entry.iconId());
            boolean hasGlyph = icon == null && entry.iconId() != null && !entry.iconId().isEmpty()
                && client.icons().loaded(entry.iconId()) != null;
            List<String> lines = entry.name().isEmpty() ? List.of() : wrapLines(font, entry.name(), maxLabelW, 2);
            int textBlockH = lines.isEmpty() ? 0 : lines.size() * font.lineHeight + Math.max(0, lines.size() - 1) * 2;
            if (icon != null || hasGlyph) {
                int totalH = 16 + (lines.isEmpty() ? 0 : 3 + textBlockH);
                int topY = sy - totalH / 2;
                if (icon != null) {
                    ErbiumIcons.draw(g, icon, theme, sx - 8, topY, 16);
                } else {
                    int glyphCol = isSelected ? theme.accent() : theme.ink();
                    client.icons().drawGlyph(g, entry.iconId(), sx - 8, topY, symbol -> glyphCol);
                }
                int ty = topY + 19;
                for (String line : lines) {
                    drawText(g, font, line, sx - font.width(line) / 2, ty, textColor, shadow);
                    ty += lineStep;
                }
            } else {
                int ty = sy - textBlockH / 2;
                for (String line : lines) {
                    drawText(g, font, line, sx - font.width(line) / 2, ty, textColor, shadow);
                    ty += lineStep;
                }
            }
            if (entry.isDefault()) {
                int bx = cx + (int) Math.round(Math.cos(theta) * (outerR - 11));
                int by = cy + (int) Math.round(Math.sin(theta) * (outerR - 11));
                drawText(g, font, "★", bx - font.width("★") / 2, by - font.lineHeight / 2, 0xffffdf57, true);
            }
        }

        // Center disc full name (up to 2 lines) + category
        int centerMaxW = Math.max(48, (int) Math.round(innerR * 1.68));
        if (selected >= 0) {
            Entry chosen = visible.get(selected);
            List<String> titleLines = wrapLines(font, chosen.name(), centerMaxW, 2);
            String cat = trim(font, chosen.category(), centerMaxW);
            boolean hasCat = !cat.isEmpty();
            int totalH = titleLines.size() * font.lineHeight + Math.max(0, titleLines.size() - 1) * 2
                + (hasCat ? font.lineHeight + 3 : 0);
            int ty = cy - totalH / 2;
            for (String line : titleLines) {
                drawText(g, font, line, cx - font.width(line) / 2, ty, textSelected, shadow);
                ty += lineStep;
            }
            if (hasCat) {
                drawText(g, font, cat, cx - font.width(cat) / 2, ty + 1, textMuted, shadow);
            }
        } else {
            String cancel = Translations.label("wheel.cancel").getString();
            int pages = pageCount();
            String scrollHint = pages > 1
                ? Translations.label("wheel.scroll_page").getString()
                : (count > 1 ? Translations.label("wheel.scroll_select").getString() : "");
            if (!scrollHint.isEmpty()) {
                String line1 = trim(font, cancel, centerMaxW);
                String line2 = trim(font, scrollHint, centerMaxW);
                int totalH = font.lineHeight * 2 + 3;
                int ty = cy - totalH / 2;
                drawText(g, font, line1, cx - font.width(line1) / 2, ty, textNormal, shadow);
                drawText(g, font, line2, cx - font.width(line2) / 2, ty + font.lineHeight + 3, textMuted, shadow);
            } else {
                String line1 = trim(font, cancel, centerMaxW);
                drawText(g, font, line1, cx - font.width(line1) / 2, cy - font.lineHeight / 2, textMuted, shadow);
            }
        }

        // Direction indicator dot on the inner ring rim
        double dist = Math.hypot(cursorX, cursorY);
        if (dist >= 4.0) {
            double dirScale = Math.min(dist, innerR - 3.0) / dist;
            int dotX = cx + (int) Math.round(cursorX * dirScale);
            int dotY = cy + (int) Math.round(cursorY * dirScale);
            g.fill(dotX - 2, dotY - 2, dotX + 2, dotY + 2, selected >= 0 ? accentBorder : borderColor);
        }

        // Pagination footer below the ring if > 1 page
        int pages = pageCount();
        if (pages > 1) {
            String pageText = (page + 1) + "/" + pages;
            int py = cy + outerR + 6;
            if (py + font.lineHeight < sh) {
                int pw = font.width(pageText) + 10;
                int px0 = cx - pw / 2;
                int py0 = py - 2;
                int px1 = cx + pw / 2;
                int py1 = py + font.lineHeight + 2;
                g.fill(px0, py0, px1, py1, centerFill);
                drawBorder(g, px0, py0, px1, py1, borderColor);
                drawText(g, font, pageText, cx - font.width(pageText) / 2, py, textNormal, shadow);
            }
        }
    }

    private void ensureRingCache(int innerR, int outerR, int count, int selected,
                                 int normalFill, int centerFill, int selectedFill, int borderColor, int accentBorder) {
        if (innerR == cacheInnerR && outerR == cacheOuterR && count == cacheCount && selected == cacheSelected
                && normalFill == cacheNormalFill && centerFill == cacheCenterFill && selectedFill == cacheSelectedFill
                && borderColor == cacheBorder && accentBorder == cacheAccent) {
            return;
        }
        cacheInnerR = innerR;
        cacheOuterR = outerR;
        cacheCount = count;
        cacheSelected = selected;
        cacheNormalFill = normalFill;
        cacheCenterFill = centerFill;
        cacheSelectedFill = selectedFill;
        cacheBorder = borderColor;
        cacheAccent = accentBorder;

        int step = outerR >= 96 ? 2 : 1;
        double span = (Math.PI * 2.0) / count;
        int capacity = Math.max(256, (outerR * 2 / step + 2) * 35);
        int[] buf = new int[capacity];
        int len = 0;

        for (int dy = -outerR; dy <= outerR; dy += step) {
            int bandH = Math.min(step, outerR + 1 - dy);
            double y = dy + bandH * 0.5;
            double maxXSq = (double) outerR * outerR - y * y;
            if (maxXSq < 0) continue;
            int maxX = (int) Math.ceil(Math.sqrt(maxXSq));
            int runStart = 0;
            int runColor = 0;
            for (int dx = -maxX; dx <= maxX + 1; dx++) {
                int pixelColor = 0;
                if (dx <= maxX) {
                    double x = dx + 0.5;
                    double r = Math.hypot(x, y);
                    if (r < innerR) {
                        pixelColor = centerFill;
                    } else if (r <= outerR) {
                        double angle = Math.atan2(y, x) + Math.PI / 2.0;
                        if (angle < 0) angle += Math.PI * 2.0;
                        double shifted = (angle + span * 0.5) % (Math.PI * 2.0);
                        int sector = Math.min(count - 1, (int) (shifted / span));
                        double posInSector = shifted - sector * span;
                        double distToEdge = Math.min(posInSector, span - posInSector) * r;
                        boolean isSel = sector == selected;
                        boolean onRim = r >= outerR - 1.75 || r <= innerR + 1.5;
                        boolean onDivider = count > 1 && distToEdge <= 0.75;
                        if (onRim) {
                            pixelColor = isSel ? accentBorder : borderColor;
                        } else if (onDivider) {
                            int neighbor = posInSector < span * 0.5
                                ? Math.floorMod(sector - 1, count)
                                : Math.floorMod(sector + 1, count);
                            pixelColor = (isSel || neighbor == selected) ? accentBorder : borderColor;
                        } else {
                            pixelColor = isSel ? selectedFill : normalFill;
                        }
                    }
                }
                if (pixelColor != runColor) {
                    if (runColor != 0) {
                        if (len + 5 > buf.length) buf = java.util.Arrays.copyOf(buf, buf.length * 2);
                        buf[len++] = runStart;
                        buf[len++] = dy;
                        buf[len++] = dx;
                        buf[len++] = dy + bandH;
                        buf[len++] = runColor;
                    }
                    runStart = dx;
                    runColor = pixelColor;
                }
            }
        }
        cachedRuns = buf;
        cachedRunLen = len;
    }

    private static List<String> wrapLines(Font font, String text, int maxWidth, int maxLines) {
        if (text == null || text.isEmpty() || maxWidth <= 0) return List.of("");
        if (font.width(text) <= maxWidth || maxLines <= 1) return List.of(trim(font, text, maxWidth));
        String first = font.plainSubstrByWidth(text, maxWidth);
        if (first.isEmpty()) return List.of(trim(font, text, maxWidth));
        // Prefer breaking at a space for Latin words if near the end of the first line
        if (first.length() < text.length() && !Character.isWhitespace(text.charAt(first.length()))) {
            int lastSpace = first.lastIndexOf(' ');
            if (lastSpace >= first.length() / 2) {
                first = first.substring(0, lastSpace);
            }
        }
        String rest = text.substring(first.length()).stripLeading();
        if (rest.isEmpty()) return List.of(first);
        return List.of(first.stripTrailing(), trim(font, rest, maxWidth));
    }

    private static int blendArgb(int base, int tint, double t) {
        int a = (base >>> 24) & 0xff;
        int r = (int) Math.round(((base >> 16) & 0xff) * (1.0 - t) + ((tint >> 16) & 0xff) * t);
        int g = (int) Math.round(((base >> 8) & 0xff) * (1.0 - t) + ((tint >> 8) & 0xff) * t);
        int b = (int) Math.round((base & 0xff) * (1.0 - t) + (tint & 0xff) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static String trim(Font font, String text, int maxWidth) {
        if (text == null || maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        int ellipsis = font.width("...");
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - ellipsis)) + "...";
    }

//? if mc >= 26
    private static void drawBorder(GuiGraphicsExtractor g, int left, int top, int right, int bottom, int color) {
//? else
//?~     private static void drawBorder(GuiGraphics g, int left, int top, int right, int bottom, int color) {
//? end
        g.fill(left, top, right, top + 1, color);
        g.fill(left, bottom - 1, right, bottom, color);
        g.fill(left, top + 1, left + 1, bottom - 1, color);
        g.fill(right - 1, top + 1, right, bottom - 1, color);
    }

//? if mc >= 26
    private static void drawText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.text(font, text, x, y, color, shadow);
    }
//? else
//?~     private static void drawText(GuiGraphics g, Font font, String text, int x, int y, int color, boolean shadow) {
//?~         g.drawString(font, text, x, y, color, shadow);
//?~     }
//? end
}
