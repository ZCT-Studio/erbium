// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.buildlogic.Json5;
import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import io.github.zct_studio.erbium.core.ErbiumLog;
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
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end
//? if mc >= 1.21.11
import net.minecraft.resources.Identifier;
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
    static final String ITEM_PREFIX = "item:";
    static final String PLAYER_HEAD_ID = "erbium:player_head";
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

    private final Map<String, Icon> modLogos = new java.util.HashMap<>();
    private Icon embedLogo;

    Icon embedLogo() {
        if (embedLogo != null) return embedLogo;
        var id = textureId("proprietary/erbium_embed.png");
        var resource = minecraft.getResourceManager().getResource(id);
        if (resource.isEmpty()) return null;
        try (var stream = resource.get().open()) {
            embedLogo = parsePng("erbium:erbium", "erbium", id, stream);
        } catch (IOException | IllegalArgumentException failure) {
            ErbiumLog.warn("Could not load the Erbium embed logo", failure);
        }
        return embedLogo;
    }

    Icon modLogo(String modId) {
        if (modLogos.containsKey(modId)) return modLogos.get(modId);
        Icon icon = null;
        // Keep the source resolution and alpha. Only the GUI blit scales the texture.
        try (InputStream input = openModLogo(modId)) {
            if (input != null) {
                var image = NativeImage.read(input);
                int width = image.getWidth();
                int height = image.getHeight();
                if (width > 4096 || height > 4096) {
                    image.close();
                    throw new IOException("Oversized mod icon");
                }
                var id = textureId("mod_logo/" + modId);
                //? if mc >= 26
                if (registerGpuTexture(id, image)) {
                    icon = new PngIcon("erbium:mod_logo/" + modId, "erbium", width, height, id);
                }
                //? else
//?~                 //? if mc >= 1.21.9
//?~                 var texture = new net.minecraft.client.renderer.texture.DynamicTexture(id::toString, image);
//?~                 //? else
//?~ //?~                 var texture = new net.minecraft.client.renderer.texture.DynamicTexture(image);
//?~                 //? end
//?~                 minecraft.getTextureManager().register(id, texture);
//?~                 icon = new PngIcon("erbium:mod_logo/" + modId, "erbium", width, height, id);
                //? end
            }
        } catch (IOException | ReflectiveOperationException | RuntimeException | LinkageError failure) {
            ErbiumLog.warn("Could not load mod logo " + modId, failure);
        }
        modLogos.put(modId, icon);
        return icon;
    }

    //? if mc >= 1.21.11
    private static Identifier textureId(String path) {
        return Identifier.fromNamespaceAndPath("erbium", path);
    }
    //? else
//?~     private static net.minecraft.resources.ResourceLocation textureId(String path) {
//?~         //? if mc >= 1.21
//?~         return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("erbium", path);
//?~         //? else
//?~ //?~         return new net.minecraft.resources.ResourceLocation("erbium", path);
//?~         //? end
//?~     }
    //? end

    private static InputStream openModLogo(String modId) throws IOException, ReflectiveOperationException {
        InputStream fabric = openFabricModLogo(modId);
        if (fabric != null) return fabric;
        InputStream neoforge = openFmlModLogo(modId, "net.neoforged.", "net.neoforged.neoforgespi.");
        if (neoforge != null) return neoforge;
        return openFmlModLogo(modId, "net.minecraftforge.", "net.minecraftforge.forgespi.");
    }

    private static InputStream openFabricModLogo(String modId) throws IOException, ReflectiveOperationException {
        Class<?> loaderType;
        try {
            loaderType = Class.forName("net.fabricmc.loader.api.FabricLoader");
        } catch (ClassNotFoundException absent) {
            return null;
        }
        Class<?> containerType = Class.forName("net.fabricmc.loader.api.ModContainer");
        Class<?> metadataType = Class.forName("net.fabricmc.loader.api.metadata.ModMetadata");
        Object loader = loaderType.getMethod("getInstance").invoke(null);
        var container = (java.util.Optional<?>) loaderType.getMethod("getModContainer", String.class).invoke(loader, modId);
        if (container.isEmpty()) return null;
        Object mod = container.get();
        Object metadata = containerType.getMethod("getMetadata").invoke(mod);
        var iconPath = (java.util.Optional<?>) metadataType.getMethod("getIconPath", int.class).invoke(metadata, 16);
        if (iconPath.isEmpty()) return null;
        var resolved = (java.util.Optional<?>) containerType.getMethod("findPath", String.class).invoke(mod, iconPath.get());
        if (resolved.isEmpty()) return null;
        return java.nio.file.Files.newInputStream((java.nio.file.Path) resolved.get());
    }

    private static InputStream openFmlModLogo(String modId, String root, String spi) throws IOException, ReflectiveOperationException {
        Class<?> listType;
        try {
            listType = Class.forName(root + "fml.ModList");
        } catch (ClassNotFoundException absent) {
            return null;
        }
        Object list = listType.getMethod("get").invoke(null);
        if (list == null) return null;
        Class<?> infoType = Class.forName(spi + "language.IModInfo");
        for (Object info : (List<?>) listType.getMethod("getMods").invoke(list)) {
            if (!modId.equals(infoType.getMethod("getModId").invoke(info))) continue;
            var logo = (java.util.Optional<?>) infoType.getMethod("getLogoFile").invoke(info);
            if (logo.isEmpty()) return null;
            String name = (String) logo.get();
            Object owner = infoType.getMethod("getOwningFile").invoke(info);
            Object file = Class.forName(spi + "language.IModFileInfo").getMethod("getFile").invoke(owner);
            Class<?> fileType = Class.forName(spi + "locating.IModFile");
            try {
                var path = (java.nio.file.Path) fileType.getMethod("findResource", String[].class)
                    .invoke(file, (Object) new String[]{name});
                return java.nio.file.Files.isRegularFile(path) ? java.nio.file.Files.newInputStream(path) : null;
            } catch (NoSuchMethodException newerNeoForge) {
                var getContents = fileType.getMethod("getContents");
                Object contents = getContents.invoke(file);
                return (InputStream) getContents.getReturnType().getMethod("openFile", String.class).invoke(contents, name);
            }
        }
        return null;
    }

    private record PngIcon(String id, String namespace, int width, int height, Object textureId) implements Icon {
        @Override public int pixelColor(int x, int y, ErbiumTheme theme) { return 0; }
    }

    private record PlayerHeadIcon(String id, String namespace, ErbiumIcons owner) implements Icon {
        @Override public int width() { return 16; }
        @Override public int height() { return 16; }
        @Override public int pixelColor(int x, int y, ErbiumTheme theme) { return 0; }
    }

    private static final FallbackTex MISSING_FALLBACK = new FallbackTex(null, 0, 0, 0, 0);

    private final Minecraft minecraft;
    private List<PackResources> loadedPacks;
    private final Map<String, Icon> icons = new LinkedHashMap<>();
    private Map<String, ItemIcon> itemIcons;
    private List<ItemIcon> itemList;
    private boolean itemsHaveStacks;
    private final Map<String, FallbackTex> fallbackItemTextures = new java.util.HashMap<>();
    private String skinLookupKey;
    private java.util.function.Supplier<?> skinLookupSupplier;
    private java.util.concurrent.CompletableFuture<?> skinLookupFuture;
    private Object cachedSkinTexture;
    private boolean skinLookupFinished;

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
        // Preserve saved wheel selections and explicit resource-pack overrides.
        if ("erbium:crystal".equals(id) && !icons.containsKey(id)) return icons.get("erbium:erbium");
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
        embedLogo = null;
        icons.clear();
        icons.put(PLAYER_HEAD_ID, new PlayerHeadIcon(PLAYER_HEAD_ID, "erbium", this));
//? if mc >= 26
        clearBakedIcons();
//? end

        // Track distinct extensions seen for each base ID (<namespace>:<name>) to detect duplicates.
        Map<String, Set<String>> seenFiles = new LinkedHashMap<>();
        Map<String, String> namespaceById = new LinkedHashMap<>();
        Map<String, IoSupplier<InputStream>> chosenSupplier = new TreeMap<>();
        Map<String, String> chosenExt = new LinkedHashMap<>();
        Map<String, Object> chosenResourceId = new LinkedHashMap<>();

        for (var pack : packs) {
            for (String namespace : pack.getNamespaces(PackType.CLIENT_RESOURCES)) {
                var discovered = new TreeMap<String, IoSupplier<InputStream>>();
                var discoveredIds = new java.util.HashMap<String, Object>();
//? if mc < 26
//?~                 var outputType = PackResources.ResourceOutput.class;
//?~                 var output = (PackResources.ResourceOutput) java.lang.reflect.Proxy.newProxyInstance(
//?~                     outputType.getClassLoader(), new Class<?>[] {outputType}, (proxy, method, args) -> {
//?~                         @SuppressWarnings("unchecked")
//?~                         var input = (IoSupplier<InputStream>) args[1];
//?~                         String key = args[0].toString();
//?~                         collectResource(discovered, key, input);
//?~                         if (supportedExtension(key) != null) discoveredIds.put(key, args[0]);
//?~                         return null;
//?~                     });
//?~                 pack.listResources(PackType.CLIENT_RESOURCES, namespace, "erbium/icons", output);
//? else
                pack.listResources(PackType.CLIENT_RESOURCES, namespace, "erbium/icons", (id, input) -> {
                    String key = id.toString();
                    collectResource(discovered, key, input);
                    if (supportedExtension(key) != null) discoveredIds.put(key, id);
                });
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
                    chosenResourceId.put(baseId, discoveredIds.get(fullId));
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
            ErbiumToast.showDuplicateIcon(minecraft, summary);
        }

        for (var entry : chosenSupplier.entrySet()) {
            String baseId = entry.getKey();
            String ns = namespaceById.get(baseId);
            String ext = chosenExt.get(baseId);
            try (var stream = entry.getValue().get()) {
                Icon icon = ext.equals(".png")
                    ? parsePng(baseId, ns, chosenResourceId.get(baseId), stream)
                    : parseJson(baseId, ns, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                if (icon != null) icons.put(baseId, icon);
            } catch (IOException | IllegalArgumentException failure) {
                ErbiumLog.warn("Could not load wheel icon " + baseId + ext, failure);
            }
        }
        Icon logo = embedLogo();
        if (logo != null) icons.putIfAbsent(logo.id(), logo);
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

    private static Icon parsePng(String id, String namespace, Object textureId, InputStream stream) throws IOException {
        byte[] header = stream.readNBytes(24);
        int srcW = 0;
        int srcH = 0;
        if (header.length == 24
                && (header[0] & 0xff) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G') {
            srcW = ((header[16] & 0xff) << 24) | ((header[17] & 0xff) << 16)
                | ((header[18] & 0xff) << 8) | (header[19] & 0xff);
            srcH = ((header[20] & 0xff) << 24) | ((header[21] & 0xff) << 16)
                | ((header[22] & 0xff) << 8) | (header[23] & 0xff);
        }
        if (srcW <= 0 || srcH <= 0 || srcW > 4096 || srcH > 4096) {
            throw new IllegalArgumentException("Invalid PNG image dimensions");
        }
        if (textureId == null) throw new IllegalArgumentException("Missing PNG texture id");
        return new PngIcon(id, namespace, srcW, srcH, textureId);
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
        return blitRegion(g, fallback.tex(), x, y, 0.0f, 0.0f,
            drawW, drawH, fallback.regionW(), fallback.regionH(), fallback.texW(), fallback.texH());
    }

    private static boolean blitRegion(GuiGraphicsExtractor g, Identifier tex, int x, int y,
                                      float u, float v, int drawW, int drawH, int regionW, int regionH, int texW, int texH) {
        if (tex == null) return false;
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
            blitMethod.invoke(g, blitPipeline, tex, x, y, u, v,
                drawW, drawH, regionW, regionH, texW, texH);
            return true;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }
//? end

    private static boolean faceDrawResolved;
    private static java.lang.reflect.Method faceDrawMethod;
    private static int faceDrawParamCount;

    private Object resolvePlayerSkinTexture() {
        // Check live client player first (supports in-world skin mods).
        if (minecraft.player != null) {
            Object live = extractSkinFromPlayer(minecraft.player);
            if (live != null) return live;
        }
        try {
            // Build the authlib profile from the stable User identity fields shared across Minecraft versions.
            var user = minecraft.getUser();
            Object profile = user != null && user.getProfileId() != null
                ? new com.mojang.authlib.GameProfile(user.getProfileId(), user.getName()) : null;
            if (profile == null) return null;
            String key = profile.toString();
            if (!key.equals(skinLookupKey)) {
                skinLookupKey = key;
                skinLookupSupplier = null;
                cachedSkinTexture = null;
                skinLookupFinished = false;
                skinLookupFuture = null;
                Object skinManager = minecraft.getSkinManager();
                if (skinManager != null) {
                    // Prefer SkinManager.createLookup(GameProfile, boolean): live Supplier that
                    // automatically updates when Mojang, authlib-injector, or CustomSkinLoader finishes loading.
                    for (var m : skinManager.getClass().getMethods()) {
                        if (m.getName().equals("createLookup") && m.getParameterCount() == 2
                                && m.getParameterTypes()[0].isInstance(profile)
                                && m.getParameterTypes()[1] == boolean.class) {
                            Object res = m.invoke(skinManager, profile, false);
                            if (res instanceof java.util.function.Supplier<?> supplier) {
                                skinLookupSupplier = supplier;
                            }
                            break;
                        }
                    }
                    if (skinLookupSupplier == null) {
                        for (var m : skinManager.getClass().getMethods()) {
                            if ((m.getName().equals("get") || m.getName().equals("getOrLoad"))
                                    && m.getParameterCount() == 1
                                    && m.getParameterTypes()[0].isInstance(profile)) {
                                Object res = m.invoke(skinManager, profile);
                                if (res instanceof java.util.concurrent.CompletableFuture<?> future) {
                                    skinLookupFuture = future;
                                }
                                break;
                            }
                        }
                    }
                }
            }
            if (skinLookupSupplier != null) {
                Object live = extractSkinTexture(skinLookupSupplier.get());
                if (live != null) return live;
            }
            if (!skinLookupFinished && skinLookupFuture != null && skinLookupFuture.isDone()) {
                skinLookupFinished = true;
                if (!skinLookupFuture.isCompletedExceptionally() && !skinLookupFuture.isCancelled()) {
                    cachedSkinTexture = extractSkinTexture(skinLookupFuture.getNow(null));
                }
            }
            return cachedSkinTexture;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Object extractSkinFromPlayer(Object player) {
        try {
            for (var m : player.getClass().getMethods()) {
                if (m.getParameterCount() != 0) continue;
                String name = m.getName();
                if (name.equals("getSkin") || name.equals("getSkinTextureLocation")) {
                    Object tex = extractSkinTexture(m.invoke(player));
                    if (tex != null) return tex;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {}
        return null;
    }

    private static Object extractSkinTexture(Object skin) {
        if (skin instanceof java.util.Optional<?> opt) skin = opt.orElse(null);
        if (skin == null) return null;
        Object tex = null;
        String simple = skin.getClass().getSimpleName();
        if (simple.equals("Identifier") || simple.equals("ResourceLocation")) {
            tex = skin;
        } else {
            try {
                // MC 1.21.9+ / 26.x: PlayerSkin.body().texturePath()
                Object body = skin.getClass().getMethod("body").invoke(skin);
                if (body != null) {
                    tex = body.getClass().getMethod("texturePath").invoke(body);
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                try {
                    // MC 1.20.2 - 1.21.8: PlayerSkin.texture()
                    tex = skin.getClass().getMethod("texture").invoke(skin);
                } catch (ReflectiveOperationException | RuntimeException ignored2) {}
            }
        }
        if (tex == null) return null;
        String path = tex.toString().toLowerCase(Locale.ROOT);
        if (path.contains("entity/player/wide/") || path.contains("entity/player/slim/")
                || path.endsWith("/steve.png") || path.endsWith("/alex.png")
                || path.endsWith(":steve") || path.endsWith(":alex")) {
            return null;
        }
        return tex;
    }

//? if mc >= 26
    boolean drawPlayerHead(GuiGraphicsExtractor g, ErbiumTheme theme, int x, int y, int boxSize, int fallbackColor) {
//? else
//?~     boolean drawPlayerHead(GuiGraphics g, ErbiumTheme theme, int x, int y, int boxSize, int fallbackColor) {
//? end
        Object tex = resolvePlayerSkinTexture();
        if (tex != null && drawSkinFace(g, tex, x, y, boxSize)) return true;
        int ox = x + (boxSize - 16) / 2;
        int oy = y + (boxSize - 16) / 2;
        drawGlyph(g, "erbium:profile/user", ox, oy, symbol -> fallbackColor);
        return false;
    }

//? if mc >= 26
    private static boolean drawSkinFace(GuiGraphicsExtractor g, Object tex, int x, int y, int size) {
        if (!(tex instanceof Identifier id)) return false;
        boolean base = blitRegion(g, id, x, y, 8.0f, 8.0f, size, size, 8, 8, 64, 64);
        if (!base) return false;
        blitRegion(g, id, x, y, 40.0f, 8.0f, size, size, 8, 8, 64, 64);
        return true;
    }
//? else
//?~     private static boolean drawSkinFace(GuiGraphics g, Object tex, int x, int y, int size) {
//?~         if (!faceDrawResolved) {
//?~             faceDrawResolved = true;
//?~             try {
//?~                 Class<?> cls = Class.forName("net.minecraft.client.gui.components.PlayerFaceRenderer");
//?~                 for (var m : cls.getMethods()) {
//?~                     if (!m.getName().equals("draw")) continue;
//?~                     var p = m.getParameterTypes();
//?~                     if ((p.length == 8 || p.length == 7)
//?~                             && p[0].isInstance(g) && p[1].isInstance(tex)
//?~                             && p[2] == int.class && p[3] == int.class && p[4] == int.class
//?~                             && p[5] == boolean.class && p[6] == boolean.class) {
//?~                         faceDrawMethod = m;
//?~                         faceDrawParamCount = p.length;
//?~                         break;
//?~                     }
//?~                 }
//?~             } catch (ReflectiveOperationException | RuntimeException ignored) {}
//?~         }
//?~         if (faceDrawMethod == null) return false;
//?~         try {
//?~             if (faceDrawParamCount == 8) {
//?~                 faceDrawMethod.invoke(null, g, tex, x, y, size, true, false, -1);
//?~             } else {
//?~                 faceDrawMethod.invoke(null, g, tex, x, y, size, true, false);
//?~             }
//?~             return true;
//?~         } catch (ReflectiveOperationException | RuntimeException ignored) {
//?~             return false;
//?~         }
//?~     }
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
    void drawEmbedOverlay(GuiGraphicsExtractor g, ErbiumTheme theme, int x, int y, String id) {
//? else
//?~     void drawEmbedOverlay(GuiGraphics g, ErbiumTheme theme, int x, int y, String id) {
//? end
        draw(g, embedLogo(), theme, x, y, 16);
        draw(g, loaded(id), theme, x, y, 16);
    }

//? if mc >= 26
    void drawGlyph(GuiGraphicsExtractor g, String id, int x, int y, java.util.function.IntUnaryOperator colors) {
//? else
//?~     void drawGlyph(GuiGraphics g, String id, int x, int y, java.util.function.IntUnaryOperator colors) {
//? end
        Icon icon = loaded(id);
        if (icon instanceof PngIcon png) {
            drawPngIcon(g, png, x, y, 16);
            return;
        }
        if (!(icon instanceof JsonIcon json)) return;
        for (Run run : json.runs()) {
            int top = y + run.y();
            g.fill(x + run.x(), top, x + run.end(), top + 1, colors.applyAsInt(run.symbol()));
        }
    }

    private static boolean legacyBlitResolved;
    private static java.lang.reflect.Method legacyBlitMethod;
    private static Object legacyBlitFirstArg;
    private static int legacyBlitKind; // 1: (firstArg, tex, x, y, u, v, drawW, drawH, regW, regH, texW, texH), 2: (tex, x, y, drawW, drawH, u, v, regW, regH, texW, texH)

//? if mc >= 26
    private static void drawPngIcon(GuiGraphicsExtractor g, PngIcon png, int x, int y, int boxSize) {
        int w = png.width();
        int h = png.height();
        int maxDim = Math.max(w, h);
        int drawW = Math.max(1, (int) Math.round((double) w * boxSize / maxDim));
        int drawH = Math.max(1, (int) Math.round((double) h * boxSize / maxDim));
        int ox = x + (boxSize - drawW) / 2;
        int oy = y + (boxSize - drawH) / 2;
        if (png.textureId() instanceof Identifier id) {
            blitRegion(g, id, ox, oy, 0.0f, 0.0f, drawW, drawH, w, h, w, h);
        }
    }
//? else
//?~     private static void drawPngIcon(GuiGraphics g, PngIcon png, int x, int y, int boxSize) {
//?~         Object tex = png.textureId();
//?~         if (tex == null) return;
//?~         int w = png.width();
//?~         int h = png.height();
//?~         int maxDim = Math.max(w, h);
//?~         int drawW = Math.max(1, (int) Math.round((double) w * boxSize / maxDim));
//?~         int drawH = Math.max(1, (int) Math.round((double) h * boxSize / maxDim));
//?~         int ox = x + (boxSize - drawW) / 2;
//?~         int oy = y + (boxSize - drawH) / 2;
//?~         if (!legacyBlitResolved) {
//?~             legacyBlitResolved = true;
//?~             try {
//?~                 Object firstArg = null;
//?~                 try {
//?~                     firstArg = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
//?~                 } catch (ReflectiveOperationException ignored) {
//?~                     try {
//?~                         Class<?> rt = Class.forName("net.minecraft.client.renderer.RenderType");
//?~                         for (var m : rt.getMethods()) {
//?~                             if (m.getName().equals("guiTextured") && m.getParameterCount() == 1) {
//?~                                 var method = m;
//?~                                 firstArg = (java.util.function.Function<Object, Object>) rl -> {
//?~                                     try { return method.invoke(null, rl); }
//?~                                     catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
//?~                                 };
//?~                                 break;
//?~                             }
//?~                         }
//?~                     } catch (ReflectiveOperationException ignored2) {}
//?~                 }
//?~                 for (var m : g.getClass().getMethods()) {
//?~                     if (!m.getName().equals("blit")) continue;
//?~                     var p = m.getParameterTypes();
//?~                     if (firstArg != null && p.length == 12 && p[0].isInstance(firstArg) && p[1].isInstance(tex)
//?~                             && p[2] == int.class && p[3] == int.class
//?~                             && p[4] == float.class && p[5] == float.class
//?~                             && p[6] == int.class && p[7] == int.class
//?~                             && p[8] == int.class && p[9] == int.class
//?~                             && p[10] == int.class && p[11] == int.class) {
//?~                         legacyBlitMethod = m;
//?~                         legacyBlitFirstArg = firstArg;
//?~                         legacyBlitKind = 1;
//?~                         break;
//?~                     }
//?~                     if (p.length == 11 && p[0].isInstance(tex)
//?~                             && p[1] == int.class && p[2] == int.class
//?~                             && p[3] == int.class && p[4] == int.class
//?~                             && p[5] == float.class && p[6] == float.class
//?~                             && p[7] == int.class && p[8] == int.class
//?~                             && p[9] == int.class && p[10] == int.class) {
//?~                         legacyBlitMethod = m;
//?~                         legacyBlitKind = 2;
//?~                         break;
//?~                     }
//?~                 }
//?~             } catch (RuntimeException ignored) {}
//?~         }
//?~         if (legacyBlitMethod == null) return;
//?~         try {
//?~             if (legacyBlitKind == 1) {
//?~                 legacyBlitMethod.invoke(g, legacyBlitFirstArg, tex, ox, oy, 0.0f, 0.0f, drawW, drawH, w, h, w, h);
//?~             } else if (legacyBlitKind == 2) {
//?~                 legacyBlitMethod.invoke(g, tex, ox, oy, drawW, drawH, 0.0f, 0.0f, w, h, w, h);
//?~             }
//?~         } catch (ReflectiveOperationException | RuntimeException ignored) {}
//?~     }
//? end

//? if mc >= 26
    static void draw(GuiGraphicsExtractor g, Icon icon, ErbiumTheme theme, int x, int y, int boxSize) {
//? else
//?~     static void draw(GuiGraphics g, Icon icon, ErbiumTheme theme, int x, int y, int boxSize) {
//? end
        if (icon == null || boxSize <= 0) return;
        if (icon instanceof PlayerHeadIcon playerHead) {
            playerHead.owner().drawPlayerHead(g, theme, x, y, boxSize, theme.ink());
            return;
        }
        if (icon instanceof PngIcon png) {
            drawPngIcon(g, png, x, y, boxSize);
            return;
        }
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
