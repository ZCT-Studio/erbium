// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.core.KeyContextRules;
import java.io.IOException;
import java.lang.reflect.Method;
import io.github.zct_studio.erbium.compats.jei.JeiKeys;
import io.github.zct_studio.erbium.compats.kuma.KumaKeys;
import java.nio.file.Files;
import java.util.HashMap;

import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import java.util.List;
import java.util.TreeMap;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class KeyContexts {
    record Resolved(KeyContext kind, Object nativeContext) {
        boolean unknown() { return kind.equals(KeyContext.UNKNOWN) && nativeContext == null; }
    }

    static final KeyContextRules DECLARED = new KeyContextRules();
    private static final System.Logger LOGGER = System.getLogger("Erbium");
    private final Minecraft minecraft;
    private final KeyContextRules overrides = new KeyContextRules();
    private List<PackResources> loadedPacks;
    private KeyContextRules builtinCompat;
    private KeyContextRules builtinVersioned;
    private KeyContextRules packCompat;
    private KeyContextRules packVersioned;
    private final NativeContexts nativeContexts = NativeContexts.discover();

    KeyContexts(Minecraft minecraft) {
        this.minecraft = minecraft;
        var directory = minecraft.gameDirectory.toPath().resolve("config/erbium/compats");
        try {
            Files.createDirectories(directory);
            try (var paths = Files.walk(directory)) {
                for (var path : paths.filter(Files::isRegularFile)
                        .filter(file -> isTable(file.getFileName().toString())).sorted().toList()) {
                    try {
                        addTable(overrides, io.github.zct_studio.erbium.buildlogic.Json5.parseObject(Files.readString(path), true));
                    } catch (IOException | IllegalArgumentException e) {
                        LOGGER.log(System.Logger.Level.WARNING, "Could not read key contexts from " + path, e);
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not access " + directory, e);
        }
    }

    Resolved resolve(String key, KeyMapping mapping) {
        KeyContext local = overrides.find(key);
        if (local != null) return new Resolved(local, null);
        KeyContext declared = DECLARED.find(key);
        if (declared != null) return new Resolved(declared, null);
        if (builtinCompat == null) refresh();
        KeyContext externalPack = findInLayer(key, packVersioned, packCompat);
        if (externalPack != null) return new Resolved(externalPack, null);
        KeyContext builtin = findInLayer(key, builtinVersioned, builtinCompat);
        if (builtin != null) return new Resolved(builtin, null);
        if (mapping != null && KumaKeys.isManaged(mapping)) {
            KeyContext kumaContext = KumaKeys.context(mapping);
            if (kumaContext != null) return new Resolved(kumaContext, null);
        }
        Resolved nativeContext = nativeContexts.resolve(mapping);
        if (nativeContext != null) {
            KeyContext kind = JeiKeys.nativeContext(key, nativeContext.nativeContext(), nativeContext.kind());
            return new Resolved(kind, nativeContext.nativeContext());
        }
        return new Resolved(KeyContext.UNKNOWN, null);
    }

    Resolved resolveRemote(String key, KeyContext declared) {
        KeyContext local = overrides.find(key);
        if (local != null) return new Resolved(local, null);
        if (declared != null) return new Resolved(declared, null);
        if (builtinCompat == null) refresh();
        KeyContext externalPack = findInLayer(key, packVersioned, packCompat);
        if (externalPack != null) return new Resolved(externalPack, null);
        KeyContext builtin = findInLayer(key, builtinVersioned, builtinCompat);
        if (builtin != null) return new Resolved(builtin, null);
        return new Resolved(KeyContext.IN_GAME, null);
    }

    private static KeyContext findInLayer(String key, KeyContextRules specific, KeyContextRules general) {
        KeyContext match = specific.find(key);
        if (match != null) return match;
        return general.find(key);
    }

    io.github.zct_studio.erbium.core.BindingConflict.Policy policy(String key) {
        if (builtinCompat == null) refresh();
        var local = overrides.policy(key);
        if (local != null) return local;
        var externalPack = policyInLayer(key, packVersioned, packCompat);
        if (externalPack != null) return externalPack;
        return policyInLayer(key, builtinVersioned, builtinCompat);
    }

    private static io.github.zct_studio.erbium.core.BindingConflict.Policy policyInLayer(
            String key, KeyContextRules specific, KeyContextRules general) {
        var match = specific.policy(key);
        return match != null ? match : general.policy(key);
    }

    boolean conflicts(Resolved a, Resolved b, boolean conservative) {
        boolean nativeOnlyA = a.kind().equals(KeyContext.UNKNOWN) && a.nativeContext() != null;
        boolean nativeOnlyB = b.kind().equals(KeyContext.UNKNOWN) && b.nativeContext() != null;
        if ((a.kind().equals(KeyContext.UNKNOWN) && !nativeOnlyA)
            || (b.kind().equals(KeyContext.UNKNOWN) && !nativeOnlyB)) return !conservative;
        if (a.kind().equals(KeyContext.UNIVERSAL) || b.kind().equals(KeyContext.UNIVERSAL)) return true;

        if ((a.nativeContext() != null && b.nativeContext() != null) || nativeOnlyA || nativeOnlyB) {
            Boolean nativeResult = nativeContexts.conflicts(a, b);
            if (nativeResult != null) return nativeResult;
        }
        return KeyContextRules.conflicts(a.kind(), b.kind(), conservative);
    }

    void refresh() {
        var packs = minecraft.getResourceManager().listPacks().toList();
        if (packs.equals(loadedPacks)) return;
        loadedPacks = packs;
        builtinCompat = new KeyContextRules();
        builtinVersioned = new KeyContextRules();
        packCompat = new KeyContextRules();
        packVersioned = new KeyContextRules();
        loadDefaults();
        for (var pack : packs) {
            var tables = new TreeMap<String, net.minecraft.server.packs.resources.IoSupplier<InputStream>>();
            //? if mc < 26
            // The resource callback's Java type changed from ResourceLocation to Identifier.
            var outputType = net.minecraft.server.packs.PackResources.ResourceOutput.class;
            var output = (net.minecraft.server.packs.PackResources.ResourceOutput) java.lang.reflect.Proxy.newProxyInstance(
                outputType.getClassLoader(), new Class<?>[] {outputType}, (proxy, method, args) -> {
                    @SuppressWarnings("unchecked")
                    var input = (net.minecraft.server.packs.resources.IoSupplier<InputStream>) args[1];
                    addCompatibilityTable(tables, args[0].toString(), input);
                    return null;
                });
            pack.listResources(PackType.CLIENT_RESOURCES, "erbium", "compats", output);
            //? else
//?~             pack.listResources(PackType.CLIENT_RESOURCES, "erbium", "compats",
//?~                 (id, input) -> addCompatibilityTable(tables, id.toString(), input));
            //? end
            var layer = new java.util.LinkedHashMap<String, Object>();
            var specific = new java.util.LinkedHashMap<String, Object>();
            tables.forEach((name, input) -> {
                try (var stream = input.get()) {
                    loadTable(name, stream, layer, specific);
                } catch (IOException | IllegalArgumentException e) {
                    LOGGER.log(System.Logger.Level.WARNING, "Could not read key contexts from " + name, e);
                }
            });
            packCompat.remove(layer.keySet());
            packVersioned.remove(layer.keySet());
            addTable(packCompat, layer);
            addTable(packVersioned, specific);
        }
    }

    private static void addCompatibilityTable(Map<String, net.minecraft.server.packs.resources.IoSupplier<InputStream>> tables,
                                              String resource, net.minecraft.server.packs.resources.IoSupplier<InputStream> input) {
        String prefix = "erbium:compats/";
        if (resource.startsWith(prefix) && isTable(resource)) tables.put(resource.substring(prefix.length()), input);
    }

    //? if mc < 1.21.9
//?~     private static final java.util.Set<String> VANILLA_CATEGORIES = java.util.Set.of(
//?~         "movement", "misc", "multiplayer", "gameplay", "inventory", "ui", "creative", "spectator", "debug"
//?~     );
    //? end

    static String categoryId(KeyMapping mapping) {
        //? if mc < 1.21.9
//?~         String category = mapping.getCategory();
//?~         if (category.startsWith("key.categories.")) {
//?~             String suffix = category.substring("key.categories.".length());
//?~             if (VANILLA_CATEGORIES.contains(suffix)) return "minecraft:" + suffix;
//?~         }
//?~         return category;
        //? elif mc < 26
        try {
            return CATEGORY_ID.invoke(mapping.getCategory()).toString();
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot read the Minecraft key category ID", failure);
        }
        //? else
//?~         return mapping.getCategory().id().toString();
        //? end
    }

    //? if mc >= 1.21.9 && mc < 26
    private static final java.lang.reflect.Method CATEGORY_ID = KeyMapping.Category.class.getRecordComponents()[0].getAccessor();

    //? end

    private void loadDefaults() {
        String root = "/assets/erbium/compats/";
        try (var index = KeyContexts.class.getResourceAsStream(root + "index.txt")) {
            if (index == null) return;
            var layer = new java.util.LinkedHashMap<String, Object>();
            var specific = new java.util.LinkedHashMap<String, Object>();
            for (String name : new String(index.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                try (var stream = KeyContexts.class.getResourceAsStream(root + name)) {
                    if (stream != null) loadTable(name, stream, layer, specific);
                } catch (IOException | IllegalArgumentException e) {
                    LOGGER.log(System.Logger.Level.WARNING, "Could not read built-in key contexts from " + name, e);
                }
            }
            addTable(builtinCompat, layer);
            addTable(builtinVersioned, specific);
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not read the built-in compatibility index", e);
        }
    }

    private static void loadTable(String name, InputStream input, Map<String, Object> layer,
                                  Map<String, Object> specific) throws IOException {
        String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        int slash = name.indexOf('/');
        if (slash < 0) {
            var object = io.github.zct_studio.erbium.buildlogic.Json5.parseObject(json, true);
            KeyContextRules.readEntries(object);
            KeyContextRules.readPolicies(object);
            layer.putAll(object);
            return;
        }
        String installed = CompatVersions.installed(name.substring(0, slash));
        if (installed == null) return;
        String selector = name.substring(slash + 1, name.lastIndexOf('.'));
        var object = io.github.zct_studio.erbium.buildlogic.Json5.parseObject(json, true);
        if (object.get("versions") instanceof String expression) selector = expression;
        if (!CompatVersions.matches(installed, selector)) return;
        if (object.containsKey("versions")) object.remove("versions");
        KeyContextRules.readEntries(object);
        KeyContextRules.readPolicies(object);
        specific.putAll(object);
    }

    private static void addTable(KeyContextRules rules, Map<String, Object> table) {
        rules.add(KeyContextRules.readEntries(table), KeyContextRules.readPolicies(table));
    }

    private static boolean isTable(String path) {
        return path.endsWith(".json") || path.endsWith(".json5");
    }

    // The shared JAR must load without Forge or NeoForge classes on Fabric and Quilt.
    private record NativeContexts(Method getter, Method conflict, Map<KeyContext, Object> standard) {
        static NativeContexts discover() {
            try {
                Method getter = KeyMapping.class.getMethod("getKeyConflictContext");
                Class<?> contextType = getter.getReturnType();
                Method conflict = contextType.getMethod("conflicts", contextType);
                Class<?> defaults = Class.forName(contextType.getPackageName() + ".KeyConflictContext", false,
                    contextType.getClassLoader());
                var standard = new HashMap<KeyContext, Object>();
                for (Object value : defaults.getEnumConstants()) {
                    String name = ((Enum<?>) value).name();
                    if (name.equals("UNIVERSAL") || name.equals("GUI") || name.equals("IN_GAME"))
                        standard.put(KeyContext.valueOf(name), value);
                }
                return new NativeContexts(getter, conflict, standard);
            } catch (NoSuchMethodException absent) {
                return new NativeContexts(null, null, Map.of());
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.log(System.Logger.Level.WARNING, "Could not bind the native key contexts", e);
                return new NativeContexts(null, null, Map.of());
            }
        }

        Resolved resolve(KeyMapping mapping) {
            if (getter == null || mapping == null) return null;
            try {
                Object context = getter.invoke(mapping);
                if (context == null) return null;
                for (var entry : standard.entrySet()) {
                    if (entry.getValue() == context) {
                        if (entry.getKey().equals(KeyContext.UNIVERSAL)
                                && mapping instanceof ExplicitKeyContext tracked
                                && !tracked.erbium$hasExplicitContext()) {
                            return null;
                        }
                        return new Resolved(entry.getKey(), context);
                    }
                }
                return new Resolved(KeyContext.UNKNOWN, context);
            } catch (ReflectiveOperationException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Could not resolve context for " + mapping.getName(), e);
                return null;
            }
        }

        Boolean conflicts(Resolved a, Resolved b) {
            var left = nativeValues(a);
            var right = nativeValues(b);
            if (left.isEmpty() || right.isEmpty()) return null;
            try {
                for (Object x : left) {
                    for (Object y : right) {
                        if ((Boolean) conflict.invoke(x, y) || (Boolean) conflict.invoke(y, x)) return true;
                    }
                }
                return false;
            } catch (ReflectiveOperationException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Native key context comparison failed", e);
                return null;
            }
        }
        private java.util.List<Object> nativeValues(Resolved resolved) {
            if (resolved.nativeContext() != null) return java.util.List.of(resolved.nativeContext());
            return resolved.kind().areas().stream().map(area -> {
                if (area.startsWith("gui:")) return standard.get(KeyContext.GUI);
                if (area.startsWith("in_game:")) return standard.get(KeyContext.IN_GAME);
                return standard.get(KeyContext.valueOf(area));
            }).filter(java.util.Objects::nonNull).distinct().toList();
        }
    }
}
