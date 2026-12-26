// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.buildlogic.Json5;
import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import io.github.zct_studio.erbium.core.ErbiumLog;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
//? if mc >= 26
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class ErbiumIcons {
//? if mc >= 1.20.3
    private static final SystemToast.SystemToastId DUPLICATE_TOAST = new SystemToast.SystemToastId();
//? else
//?~     private static final SystemToast.SystemToastIds DUPLICATE_TOAST = SystemToast.SystemToastIds.PACK_LOAD_FAILURE;
//? end
    static final String ITEM_PREFIX = "item:";
    private static final int MAX_JSON_SIZE = 64;
    private static final int MAX_PNG_SAMPLE = 16;

    interface Icon {
        String id();
        String namespace();
        int width();
        int height();
        int pixelColor(int x, int y, ErbiumTheme theme);
        default String displayName() { return translatedName(id()); }
    }

    static String translatedName(String id) {
        if (id == null || id.isEmpty()) return "";
        String key = "erbium.icon." + id;
        if (net.minecraft.locale.Language.getInstance().has(key)) {
            return Component.translatable(key).getString();
        }
        return id;
    }

    private record FallbackTex(
//? if mc >= 26
        Identifier tex,
//? else
//?~         Object tex,
//? end
        int regionW, int regionH, int texW, int texH) {}

    record ItemIcon(String id, String namespace, String itemKey, ItemStack stack, String displayName,
                    java.util.function.Supplier<FallbackTex> fallback2d) implements Icon {
        @Override public int width() { return 16; }
        @Override public int height() { return 16; }
        @Override public int pixelColor(int x, int y, ErbiumTheme theme) { return 0; }
        boolean needsInWorldPreview() {
            return stack == null && (fallback2d == null || fallback2d.get() == null);
        }
        boolean is2dFallback() {
            return stack == null && fallback2d != null && fallback2d.get() != null;
        }
    }

    private record PaletteEntry(boolean transparent, int fixedArgb, String themeToken) {
        static final PaletteEntry TRANSPARENT = new PaletteEntry(true, 0, null);

        int resolve(ErbiumTheme theme) {
            if (transparent) return 0;
            if (themeToken != null) return resolveThemeColor(theme, themeToken);
            return fixedArgb;
        }
    }

    private record Run(int x, int y, int end, char symbol, PaletteEntry color) {}

    private record JsonIcon(String id, String namespace, int width, int height,
                            List<String> rows, Map<Character, PaletteEntry> palette, List<Run> runs) implements Icon {
        @Override public int pixelColor(int x, int y, ErbiumTheme theme) {
            char c = rows.get(y).charAt(x);
            PaletteEntry entry = palette.get(c);
            return entry == null ? 0 : entry.resolve(theme);
        }
    }

    private record PngIcon(String id, String namespace, int width, int height, int[] pixels) implements Icon {
        @Override public int pixelColor(int x, int y, ErbiumTheme theme) {
            return pixels[y * width + x];
        }
    }

    private static final FallbackTex MISSING_FALLBACK = new FallbackTex(null, 0, 0, 0, 0);

    private final Minecraft minecraft;
    private List<PackResources> loadedPacks;
    private final Map<String, Icon> icons = new LinkedHashMap<>();
    private Map<String, ItemIcon> itemIcons;
    private List<ItemIcon> itemList;
    private boolean itemsHaveStacks;
    private final Map<String, FallbackTex> fallbackItemTextures = new java.util.HashMap<>();

    ErbiumIcons(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    List<Icon> all() {
        refresh();
        return List.copyOf(icons.values());
    }

    List<ItemIcon> allItems() {
        ensureItemsLoaded();
        return itemList == null ? List.of() : itemList;
    }

    Icon get(String id) {
        if (id == null || id.isBlank()) return null;
        if (id.startsWith(ITEM_PREFIX)) {
            ensureItemsLoaded();
            return itemIcons == null ? null : itemIcons.get(id);
        }
        refresh();
        return loaded(id);
    }

    Icon loaded(String id) {
        return icons.get(id);
    }

    private void ensureItemsLoaded() {
        if (itemIcons != null && itemsHaveStacks) return;
        boolean stacksReady = false;
        for (Item probe : BuiltInRegistries.ITEM) {
            if (probe == Items.AIR) continue;
            try {
                new ItemStack(probe);
                stacksReady = true;
            } catch (RuntimeException ignored) {
                stacksReady = false;
            }
            break;
        }
        if (itemIcons != null && !stacksReady) return;
        Map<String, ItemIcon> map = new LinkedHashMap<>();
        List<ItemIcon> list = new ArrayList<>();
        java.lang.reflect.Method getKeyMethod = null;
        try {
            getKeyMethod = BuiltInRegistries.ITEM.getClass().getMethod("getKey", Object.class);
        } catch (ReflectiveOperationException ignored) {}
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            String key;
            try {
                Object rawKey = getKeyMethod != null ? getKeyMethod.invoke(BuiltInRegistries.ITEM, item) : null;
                key = rawKey != null ? rawKey.toString() : item.getDescriptionId();
            } catch (ReflectiveOperationException ignored) {
                key = item.getDescriptionId();
            }
            int colon = key.indexOf(':');
            String ns = colon > 0 ? key.substring(0, colon) : "minecraft";
            String path = colon > 0 ? key.substring(colon + 1) : key;
            ItemStack stack = null;
            String name;
            if (stacksReady) {
                try {
                    stack = new ItemStack(item);
                    name = stack.getHoverName().getString();
                } catch (RuntimeException ignored) {
                    name = Component.translatable(item.getDescriptionId()).getString();
                }
            } else {
                name = Component.translatable(item.getDescriptionId()).getString();
            }
            String id = ITEM_PREFIX + key;
            java.util.function.Supplier<FallbackTex> fallback = () -> loadFallbackItemTexture(ns, path, id);
            ItemIcon icon = new ItemIcon(id, ns, key, stack, name, fallback);
            map.put(id, icon);
            list.add(icon);
        }
        if (!list.isEmpty()) {
            itemIcons = map;
            itemList = List.copyOf(list);
            itemsHaveStacks = stacksReady;
        }
    }

    private FallbackTex loadFallbackItemTexture(String ns, String path, String id) {
        FallbackTex cached = fallbackItemTextures.get(id);
        if (cached != null) return cached == MISSING_FALLBACK ? null : cached;
        FallbackTex loaded = tryLoadTexture(ns, "textures/item/" + path + ".png");
        if (loaded == null) loaded = tryLoadTexture(ns, "textures/block/" + path + ".png");
        fallbackItemTextures.put(id, loaded != null ? loaded : MISSING_FALLBACK);
        return loaded;
    }

    private FallbackTex tryLoadTexture(String ns, String relPath) {
//? if mc >= 26
        try {
            Identifier texId = Identifier.fromNamespaceAndPath(ns, relPath);
            var res = minecraft.getResourceManager().getResource(texId);
            if (res.isEmpty()) return null;
            int texW = 16;
            int texH = 16;
            try (InputStream in = res.get().open()) {
                byte[] header = in.readNBytes(24);
                if (header.length == 24
                        && (header[0] & 0xff) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G') {
                    int w = ((header[16] & 0xff) << 24) | ((header[17] & 0xff) << 16)
                        | ((header[18] & 0xff) << 8) | (header[19] & 0xff);
                    int h = ((header[20] & 0xff) << 24) | ((header[21] & 0xff) << 16)
                        | ((header[22] & 0xff) << 8) | (header[23] & 0xff);
                    if (w > 0 && h > 0) {
                        texW = w;
                        texH = h;
                    }
                }
            }
            int regionW = texW;
            int regionH = (texH > texW && texH % texW == 0) ? texW : texH;
            return new FallbackTex(texId, regionW, regionH, texW, texH);
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
//? else
//?~         return null;
//? end
    }

    void refresh() {
        var packs = minecraft.getResourceManager().listPacks().toList();
        if (packs.equals(loadedPacks)) return;
        loadedPacks = packs;
        icons.clear();
//? if mc >= 26
        clearBakedIcons();
//? end

        // Track distinct extensions seen for each base ID (<namespace>:<name>) to detect duplicates.
        Map<String, Set<String>> seenFiles = new LinkedHashMap<>();
        Map<String, String> namespaceById = new LinkedHashMap<>();
        Map<String, IoSupplier<InputStream>> chosenSupplier = new TreeMap<>();
        Map<String, String> chosenExt = new LinkedHashMap<>();

        for (var pack : packs) {
            for (String namespace : pack.getNamespaces(PackType.CLIENT_RESOURCES)) {
                var discovered = new TreeMap<String, IoSupplier<InputStream>>();
//? if mc < 26
//?~                 var outputType = PackResources.ResourceOutput.class;
//?~                 var output = (PackResources.ResourceOutput) java.lang.reflect.Proxy.newProxyInstance(
//?~                     outputType.getClassLoader(), new Class<?>[] {outputType}, (proxy, method, args) -> {
//?~                         @SuppressWarnings("unchecked")
//?~                         var input = (IoSupplier<InputStream>) args[1];
//?~                         collectResource(discovered, args[0].toString(), input);
//?~                         return null;
//?~                     });
//?~                 pack.listResources(PackType.CLIENT_RESOURCES, namespace, "erbium/icons", output);
//? else
                pack.listResources(PackType.CLIENT_RESOURCES, namespace, "erbium/icons",
                    (id, input) -> collectResource(discovered, id.toString(), input));
//? end
                String expectedPrefix = namespace + ":erbium/icons/";
                for (var entry : discovered.entrySet()) {
                    String fullId = entry.getKey();
                    if (!fullId.startsWith(expectedPrefix)) continue;
                    String ext = supportedExtension(fullId);
                    if (ext == null) continue;
                    String relPath = fullId.substring(expectedPrefix.length(), fullId.length() - ext.length());
                    if (relPath.isEmpty()) continue;
                    String baseId = namespace + ":" + relPath;
                    int lastSlash = relPath.lastIndexOf('/');
                    String fileName = (lastSlash >= 0 ? relPath.substring(lastSlash + 1) : relPath) + ext;
                    seenFiles.computeIfAbsent(baseId, ignored -> new LinkedHashSet<>()).add(fileName);
                    namespaceById.put(baseId, namespace);
                    chosenSupplier.put(baseId, entry.getValue());
                    chosenExt.put(baseId, ext);
                }
            }
        }

        List<String> duplicateNotices = new ArrayList<>();
        for (var entry : seenFiles.entrySet()) {
            if (entry.getValue().size() > 1) {
                String baseId = entry.getKey();
                String ns = namespaceById.getOrDefault(baseId, "");
                String files = String.join(", ", entry.getValue());
                ErbiumLog.warn("Duplicate wheel icon in namespace '" + ns + "': " + baseId + " (" + files + ")");
                duplicateNotices.add(ns + " (" + baseId + ": " + files + ")");
            }
        }
        if (!duplicateNotices.isEmpty()) {
            String summary = duplicateNotices.size() == 1
                ? duplicateNotices.get(0)
                : duplicateNotices.get(0) + " (+" + (duplicateNotices.size() - 1) + ")";
            var toasts = ClientGui.toasts(minecraft);
            SystemToast.addOrUpdate(toasts, DUPLICATE_TOAST,
                Translations.label("wheel.icon.duplicate.title"),
                Translations.label("wheel.icon.duplicate.desc", summary));
        }

        for (var entry : chosenSupplier.entrySet()) {
            String baseId = entry.getKey();
            String ns = namespaceById.get(baseId);
            String ext = chosenExt.get(baseId);
            try (var stream = entry.getValue().get()) {
                Icon icon = ext.equals(".png")
                    ? parsePng(baseId, ns, stream)
                    : parseJson(baseId, ns, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                if (icon != null) icons.put(baseId, icon);
            } catch (IOException | IllegalArgumentException failure) {
                ErbiumLog.warn("Could not load wheel icon " + baseId + ext, failure);
            }
        }
    }

    private static void collectResource(Map<String, IoSupplier<InputStream>> target, String resource, IoSupplier<InputStream> input) {
        if (supportedExtension(resource) != null) target.put(resource, input);
    }

    private static String supportedExtension(String resource) {
        String lower = resource.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".json5")) return ".json5";
        if (lower.endsWith(".json")) return ".json";
        if (lower.endsWith(".png")) return ".png";
        return null;
    }

    private static Icon parsePng(String id, String namespace, InputStream stream) throws IOException {
        BufferedImage image = ImageIO.read(stream);
        if (image == null) throw new IllegalArgumentException("Invalid PNG image");
        int srcW = image.getWidth();
        int srcH = image.getHeight();
        if (srcW <= 0 || srcH <= 0) throw new IllegalArgumentException("Empty PNG image");
        int dstW = Math.min(srcW, MAX_PNG_SAMPLE);
        int dstH = Math.min(srcH, MAX_PNG_SAMPLE);
        int[] pixels = new int[dstW * dstH];
        for (int y = 0; y < dstH; y++) {
            int sy = y * srcH / dstH;
            for (int x = 0; x < dstW; x++) {
                int sx = x * srcW / dstW;
                pixels[y * dstW + x] = image.getRGB(sx, sy);
            }
        }
        return new PngIcon(id, namespace, dstW, dstH, pixels);
    }

    private static Icon parseJson(String id, String namespace, String text) {
        if (text.length() > 65_536) throw new IllegalArgumentException("Wheel icon JSON is too large");
        var root = Json5.parseObject(text, true);
        int width;
        int height;
        Object rawSize = root.get("size");
        if (rawSize instanceof String sizeStr) {
            String[] parts = sizeStr.trim().toLowerCase(Locale.ROOT).split("x");
            if (parts.length != 2) throw new IllegalArgumentException("Expected size like 8x8: " + sizeStr);
            width = Integer.parseInt(parts[0].trim());
            height = Integer.parseInt(parts[1].trim());
        } else {
            throw new IllegalArgumentException("Wheel icon requires 'size' (e.g. \"8x8\")");
        }
        if (width <= 0 || height <= 0 || width > MAX_JSON_SIZE || height > MAX_JSON_SIZE) {
            throw new IllegalArgumentException("Wheel icon size must be between 1x1 and 64x64");
        }
        if (!(root.get("palette") instanceof Map<?, ?> rawPalette)) {
            throw new IllegalArgumentException("Wheel icon requires 'palette' object");
        }
        Map<Character, PaletteEntry> palette = new LinkedHashMap<>();
        for (var entry : rawPalette.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (key.length() != 1) throw new IllegalArgumentException("Palette key must be a single character: " + key);
            Object val = entry.getValue();
            if (val == null) {
                palette.put(key.charAt(0), PaletteEntry.TRANSPARENT);
            } else if (val instanceof String colorStr) {
                palette.put(key.charAt(0), parsePaletteValue(colorStr.trim()));
            } else {
                throw new IllegalArgumentException("Unsupported palette value for '" + key + "'");
            }
        }
        if (!(root.get("pixels") instanceof List<?> rawPixels) || rawPixels.size() != height) {
            throw new IllegalArgumentException("Wheel icon 'pixels' must have exactly " + height + " rows");
        }
        List<String> rows = new ArrayList<>(height);
        for (Object rowObj : rawPixels) {
            if (!(rowObj instanceof String row) || row.length() != width) {
                throw new IllegalArgumentException("Each pixel row must be a string of length " + width);
            }
            for (int i = 0; i < row.length(); i++) {
                if (!palette.containsKey(row.charAt(i))) {
                    throw new IllegalArgumentException("Undefined palette symbol '" + row.charAt(i) + "'");
                }
            }
            rows.add(row);
        }
        List<Run> runs = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            String row = rows.get(y);
            int x = 0;
            while (x < width) {
                char symbol = row.charAt(x);
                int end = x + 1;
                while (end < width && row.charAt(end) == symbol) end++;
                PaletteEntry color = palette.get(symbol);
                if (!color.transparent()) runs.add(new Run(x, y, end, symbol, color));
                x = end;
            }
        }
        return new JsonIcon(id, namespace, width, height, List.copyOf(rows), Map.copyOf(palette), List.copyOf(runs));
    }

    private static PaletteEntry parsePaletteValue(String value) {
        if (value.startsWith("${") && value.endsWith("}") && value.length() > 3) {
            String token = value.substring(2, value.length() - 1).trim();
            return new PaletteEntry(false, 0, token);
        }
        if (value.matches("#[0-9a-fA-F]{6}")) {
            return new PaletteEntry(false, 0xff000000 | Integer.parseInt(value.substring(1), 16), null);
        }
        if (value.matches("#[0-9a-fA-F]{8}")) {
            return new PaletteEntry(false, (int) Long.parseLong(value.substring(1), 16), null);
        }
        throw new IllegalArgumentException("Expected #RRGGBB, #AARRGGBB, null, or ${themeColor}: " + value);
    }

    static int resolveThemeColor(ErbiumTheme theme, String token) {
        String key = token.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        return switch (key) {
            case "ink", "text" -> theme.ink();
            case "muted" -> theme.muted();
            case "accent" -> theme.accent();
            case "warning" -> theme.warning();
            case "border" -> theme.border();
            case "surface" -> theme.surface();
            case "sidebarsurface", "sidebar" -> theme.sidebarSurface();
            case "toolbarsurface", "toolbar" -> theme.toolbarSurface();
            case "buttonsurface", "button" -> theme.buttonSurface();
            case "buttonhover" -> theme.buttonHover();
            case "tooltipsurface", "tooltip" -> theme.tooltipSurface();
            case "tooltipborder" -> theme.tooltipBorder();
            case "activefill", "active" -> theme.activeFill();
            case "highlight" -> theme.highlight();
            default -> theme.accent();
        };
    }

//? if mc >= 26
    private static boolean blitResolved;
    private static Object blitPipeline;
    private static java.lang.reflect.Method blitMethod;
    private static String bakedThemeId;
    private static int bakedGeneration;
    private static final Map<String, FallbackTex> BAKED_ICONS = new java.util.HashMap<>();

    private static void clearBakedIcons() {
        if (BAKED_ICONS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        var tm = mc != null ? mc.getTextureManager() : null;
        if (tm != null) {
            for (FallbackTex tex : BAKED_ICONS.values()) {
                if (tex != null && tex.tex() != null) {
                    try { tm.release(tex.tex()); } catch (RuntimeException ignored) {}
                }
            }
        }
        BAKED_ICONS.clear();
        bakedGeneration++;
    }

    private static boolean registerGpuTexture(Identifier texId, NativeImage image) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getTextureManager() == null) {
            image.close();
            return false;
        }
        var tm = mc.getTextureManager();
        java.util.function.Supplier<String> label = texId::toString;
        // MC 26.4+: TextureResources.from2dImage + ExternalTextureProvider + TextureManager.registerProvider
        try {
            Class<?> resClass = Class.forName("net.minecraft.client.renderer.texture.TextureResources");
            var from2d = resClass.getMethod("from2dImage", java.util.function.Supplier.class, NativeImage.class);
            Object res = from2d.invoke(null, label, image);
            image.close();
            Class<?> extClass = Class.forName("net.minecraft.client.renderer.texture.ExternalTextureProvider");
            Object provider = extClass.getConstructor(resClass).newInstance(res);
            Class<?> provIface = Class.forName("net.minecraft.client.renderer.texture.TextureProvider");
            tm.getClass().getMethod("registerProvider", Identifier.class, provIface).invoke(tm, texId, provider);
            return true;
        } catch (Throwable ignored) {}
        // MC 26.1-26.3: DynamicTexture(Supplier<String>, NativeImage) + TextureManager.register
        try {
            Class<?> dynClass = Class.forName("net.minecraft.client.renderer.texture.DynamicTexture");
            Object dynTex = dynClass.getConstructor(java.util.function.Supplier.class, NativeImage.class).newInstance(label, image);
            Class<?> absTex = Class.forName("net.minecraft.client.renderer.texture.AbstractTexture");
            tm.getClass().getMethod("register", Identifier.class, absTex).invoke(tm, texId, dynTex);
            return true;
        } catch (Throwable ignored) {
            if (!image.isClosed()) image.close();
            return false;
        }
    }

    private static FallbackTex getOrBakeIcon(Icon icon, ErbiumTheme theme) {
        String themeKey = theme != null ? theme.id() : "";
        if (!themeKey.equals(bakedThemeId)) {
            clearBakedIcons();
            bakedThemeId = themeKey;
        }
        FallbackTex cached = BAKED_ICONS.get(icon.id());
        if (cached != null) return cached == MISSING_FALLBACK ? null : cached;
        int w = icon.width();
        int h = icon.height();
        if (w <= 0 || h <= 0) {
            BAKED_ICONS.put(icon.id(), MISSING_FALLBACK);
            return null;
        }
        NativeImage image = new NativeImage(w, h, true);
        if (icon instanceof JsonIcon json) {
            for (Run run : json.runs()) {
                int argb = run.color().resolve(theme);
                if ((argb >>> 24) == 0) continue;
                int py = run.y();
                for (int px = run.x(); px < run.end(); px++) {
                    image.setPixel(px, py, argb);
                }
            }
        } else {
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int argb = icon.pixelColor(px, py, theme);
                    if ((argb >>> 24) != 0) image.setPixel(px, py, argb);
                }
            }
        }
        Identifier texId = Identifier.fromNamespaceAndPath("erbium",
            "baked_icon/" + bakedGeneration + "/" + BAKED_ICONS.size());
        if (registerGpuTexture(texId, image)) {
            FallbackTex baked = new FallbackTex(texId, w, h, w, h);
            BAKED_ICONS.put(icon.id(), baked);
            return baked;
        }
        BAKED_ICONS.put(icon.id(), MISSING_FALLBACK);
        return null;
    }

    private static boolean blitFallback(GuiGraphicsExtractor g, FallbackTex fallback, int x, int y, int drawW, int drawH) {
        if (!blitResolved) {
            blitResolved = true;
            try {
                Object pipe;
                try {
                    pipe = Class.forName("net.minecraft.client.gui.GuiPipeline").getField("TEXTURED").get(null);
                } catch (ReflectiveOperationException ignored) {
                    pipe = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
                }
                if (pipe != null) {
                    for (var m : GuiGraphicsExtractor.class.getMethods()) {
                        if (!m.getName().equals("blit")) continue;
                        var p = m.getParameterTypes();
                        if (p.length == 12 && p[0].isInstance(pipe) && p[1] == Identifier.class
                                && p[2] == int.class && p[3] == int.class
                                && p[4] == float.class && p[5] == float.class
                                && p[6] == int.class && p[7] == int.class
                                && p[8] == int.class && p[9] == int.class
                                && p[10] == int.class && p[11] == int.class) {
                            blitPipeline = pipe;
                            blitMethod = m;
                            break;
                        }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {}
        }
        if (blitMethod == null || blitPipeline == null) return false;
        try {
            blitMethod.invoke(g, blitPipeline, fallback.tex(), x, y, 0.0f, 0.0f,
                drawW, drawH, fallback.regionW(), fallback.regionH(), fallback.texW(), fallback.texH());
            return true;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }
//? end

//? if mc >= 26
    static void drawProfileFrame(GuiGraphicsExtractor g, ProfileIcon.Frame frame, int x, int y, int theme) {
//? else
//?~     static void drawProfileFrame(GuiGraphics g, ProfileIcon.Frame frame, int x, int y, int theme) {
//? end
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

//? if mc >= 26
    void drawThemeLogo(GuiGraphicsExtractor g, ErbiumTheme theme, int x, int y) {
//? else
//?~     void drawThemeLogo(GuiGraphics g, ErbiumTheme theme, int x, int y) {
//? end
        Icon icon = loaded("erbium:theme/" + theme.id());
        int top = y + theme.logoOffsetY();
        draw(g, icon, theme, x, top, 24);
        if (!(icon instanceof JsonIcon logo) || logo.width() != 12 || logo.height() != 12) return;
        ErbiumTheme.LogoEffect effect = theme.logoEffect();
        for (Run run : logo.runs()) {
            for (int col = run.x(); col < run.end(); col++) {
                int overlay = effect.color(col, run.y(), run.symbol());
                if (overlay == 0) continue;
                int px = x + col * 2;
                int py = top + run.y() * 2;
                g.fill(px, py, px + 2, py + 2, overlay);
            }
        }
    }

//? if mc >= 26
    void drawGlyph(GuiGraphicsExtractor g, String id, int x, int y, java.util.function.IntUnaryOperator colors) {
//? else
//?~     void drawGlyph(GuiGraphics g, String id, int x, int y, java.util.function.IntUnaryOperator colors) {
//? end
        Icon icon = loaded(id);
        if (icon instanceof PngIcon png) {
            for (int py = 0; py < png.height(); py++) {
                for (int px = 0; px < png.width(); px++) {
                    int argb = png.pixels()[py * png.width() + px];
                    if ((argb >>> 24) != 0) g.fill(x + px, y + py, x + px + 1, y + py + 1, argb);
                }
            }
            return;
        }
        if (!(icon instanceof JsonIcon json)) return;
        for (Run run : json.runs()) {
            int top = y + run.y();
            g.fill(x + run.x(), top, x + run.end(), top + 1, colors.applyAsInt(run.symbol()));
        }
    }

//? if mc >= 26
    static void draw(GuiGraphicsExtractor g, Icon icon, ErbiumTheme theme, int x, int y, int boxSize) {
//? else
//?~     static void draw(GuiGraphics g, Icon icon, ErbiumTheme theme, int x, int y, int boxSize) {
//? end
        if (icon == null || boxSize <= 0) return;
        if (icon instanceof ItemIcon itemIcon) {
            if (itemIcon.stack() != null) {
                int ox = x + (boxSize - 16) / 2;
                int oy = y + (boxSize - 16) / 2;
//? if mc >= 26
                g.item(itemIcon.stack(), ox, oy);
//? else
//?~                 g.renderItem(itemIcon.stack(), ox, oy);
//? end
                return;
            }
            FallbackTex fallback = itemIcon.fallback2d() != null ? itemIcon.fallback2d().get() : null;
            if (fallback != null && fallback.tex() != null) {
//? if mc >= 26
                if (blitFallback(g, fallback, x, y, boxSize, boxSize)) return;
//? end
            }
            // Classic Minecraft black-and-magenta missing-texture mosaic
            g.fill(x, y, x + boxSize, y + boxSize, 0xff101010);
            int half = Math.max(1, boxSize / 2);
            int q = Math.max(1, half / 2);
            for (int cy = 0; cy < 4; cy++) {
                int y0 = y + (cy * boxSize) / 4;
                int y1 = y + ((cy + 1) * boxSize) / 4;
                for (int cx = 0; cx < 4; cx++) {
                    if (((cx + cy) & 1) == 0) continue;
                    int x0 = x + (cx * boxSize) / 4;
                    int x1 = x + ((cx + 1) * boxSize) / 4;
                    g.fill(x0, y0, x1, y1, 0xfff800f8);
                }
            }
            return;
        }
        int w = icon.width();
        int h = icon.height();
        int maxDim = Math.max(w, h);
        if (maxDim <= boxSize) {
            int pixelSize = Math.max(1, boxSize / maxDim);
            int drawW = w * pixelSize;
            int drawH = h * pixelSize;
            int ox = x + (boxSize - drawW) / 2;
            int oy = y + (boxSize - drawH) / 2;
//? if mc >= 26
            FallbackTex baked = getOrBakeIcon(icon, theme);
            if (baked != null && blitFallback(g, baked, ox, oy, drawW, drawH)) return;
//? end
            if (icon instanceof JsonIcon json) {
                for (Run run : json.runs()) {
                    int argb = run.color().resolve(theme);
                    if ((argb >>> 24) == 0) continue;
                    int top = oy + run.y() * pixelSize;
                    g.fill(ox + run.x() * pixelSize, top, ox + run.end() * pixelSize, top + pixelSize, argb);
                }
                return;
            }
            for (int py = 0; py < h; py++) {
                int px = 0;
                while (px < w) {
                    int argb = icon.pixelColor(px, py, theme);
                    if ((argb >>> 24) == 0) { px++; continue; }
                    int end = px + 1;
                    while (end < w && icon.pixelColor(end, py, theme) == argb) end++;
                    g.fill(ox + px * pixelSize, oy + py * pixelSize,
                        ox + end * pixelSize, oy + (py + 1) * pixelSize, argb);
                    px = end;
                }
            }
        } else {
            int drawW = Math.max(1, w * boxSize / maxDim);
            int drawH = Math.max(1, h * boxSize / maxDim);
            int ox = x + (boxSize - drawW) / 2;
            int oy = y + (boxSize - drawH) / 2;
//? if mc >= 26
            FallbackTex baked = getOrBakeIcon(icon, theme);
            if (baked != null && blitFallback(g, baked, ox, oy, drawW, drawH)) return;
//? end
            for (int py = 0; py < drawH; py++) {
                int sy = py * h / drawH;
                int px = 0;
                while (px < drawW) {
                    int argb = icon.pixelColor(px * w / drawW, sy, theme);
                    if ((argb >>> 24) == 0) { px++; continue; }
                    int end = px + 1;
                    while (end < drawW && icon.pixelColor(end * w / drawW, sy, theme) == argb) end++;
                    g.fill(ox + px, oy + py, ox + end, oy + py + 1, argb);
                    px = end;
                }
            }
        }
    }
}
