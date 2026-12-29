// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.google.gson.Gson;
import io.github.zct_studio.erbium.api.KeyContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;

final class KeyContextDump {
    private static final Gson JSON = new Gson();

    private KeyContextDump() {}

    static Path write(Minecraft minecraft, ClientErbium client) throws IOException {
        client.refreshContexts();
        var resources = minecraft.getResourceManager();
        var english = ClientLanguage.loadFrom(resources, List.of("en_us"), false);
        var chinese = ClientLanguage.loadFrom(resources, List.of("zh_cn"), false);
        Map<String, Map<String, String>> categories = new TreeMap<>();
        for (var row : client.rows(true)) {
            String key = client.contextKey(row);
            String en = english.getOrDefault(key, row.name());
            String zh = chinese.getOrDefault(key, en);
            var context = client.context(row);
            String details = comment(zh) + " | " + comment(en);
            if (context.nativeContext() != null && context.kind().equals(KeyContext.UNKNOWN))
                details += " | Native: " + context.nativeContext().getClass().getName();
            var areas = context.kind().areas();
            String encoded = areas.size() == 1 ? JSON.toJson(areas.get(0)) : JSON.toJson(areas);
            String value = "  " + JSON.toJson(key) + ": " + encoded + ", // " + details;
            var mapping = row.vanilla();
            String category = mapping == null ? row.category() : KeyContexts.categoryId(mapping);
            categories.computeIfAbsent(category, ignored -> new TreeMap<>()).put(key, value);
        }
        Path parent = minecraft.gameDirectory.toPath().resolve(".cache/erbium/dump/key_context");
        Files.createDirectories(parent);
        Path directory = Files.createDirectory(parent.resolve(Instant.now().toString().replace(':', '-')));
        for (var category : categories.entrySet()) {
            String name = category.getKey().replaceAll("[^\\p{L}\\p{N}._-]", "_");
            if (name.isBlank()) name = "category";
            if (name.length() > 80) name = name.substring(0, 80);
            Path file = directory.resolve(name + ".json5");
            for (int suffix = 2; Files.exists(file); suffix++) file = directory.resolve(name + "_" + suffix + ".json5");
            Files.writeString(file, "{\n" + String.join("\n", category.getValue().values()) + "\n}\n");
        }
        return directory.toAbsolutePath();
    }

    static void openFolder(Path directory) throws IOException {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        String opener = os.startsWith("windows") ? "explorer.exe" : os.startsWith("mac") ? "open" : "xdg-open";
        try {
            new ProcessBuilder(opener, directory.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        } catch (IOException | SecurityException e) {
            throw new IOException("Could not open the exported folder", e);
        }
    }

    private static String comment(String text) {
        return text.replaceAll("\\R", " ");
    }
}
