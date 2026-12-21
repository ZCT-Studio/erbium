// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.zct_studio.erbium.core.ErbiumLog;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Stores user-global unlocked themes and achievements as JSON under {@code ~/.erbium/data/}.
 */
final class ErbiumUserData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path rootDir;
    private final Path dataDir;
    private final Path achievementsFile;
    private final Path themesFile;
    private final Map<String, String> unlockedAchievements = new LinkedHashMap<>();
    private final Set<String> unlockedThemes = new LinkedHashSet<>();

    ErbiumUserData() {
        this(defaultRoot());
    }

    ErbiumUserData(Path rootDir) {
        this.rootDir = rootDir;
        this.dataDir = rootDir.resolve("data");
        this.achievementsFile = dataDir.resolve("achievements.json");
        this.themesFile = dataDir.resolve("themes.json");
        for (ErbiumTheme theme : ErbiumThemes.all()) {
            if (theme.defaultUnlocked()) unlockedThemes.add(theme.id());
        }
        load();
    }

    private static Path defaultRoot() {
        String home = System.getProperty("user.home", ".");
        return Path.of(home, ".erbium");
    }

    synchronized boolean hasAchievement(String id) {
        return id != null && unlockedAchievements.containsKey(id);
    }

    synchronized String achievementUnlockedAt(String id) {
        return id == null ? null : unlockedAchievements.get(id);
    }

    synchronized int unlockedAchievementCount() {
        int count = 0;
        for (ErbiumAchievement achievement : ErbiumAchievements.all()) {
            if (unlockedAchievements.containsKey(achievement.id())) count++;
        }
        return count;
    }

    synchronized boolean hasTheme(String id) {
        if (id == null) return false;
        ErbiumTheme theme = ErbiumThemes.byId(id);
        if (theme.id().equals(id) && theme.defaultUnlocked()) return true;
        return unlockedThemes.contains(id);
    }

    synchronized int unlockedThemeCount() {
        int count = 0;
        for (ErbiumTheme theme : ErbiumThemes.all()) {
            if (hasTheme(theme.id())) count++;
        }
        return count;
    }

    synchronized Instant latestAchievementTimeExcluding(String excludedId) {
        Instant latest = null;
        for (var entry : unlockedAchievements.entrySet()) {
            if (excludedId != null && excludedId.equals(entry.getKey())) continue;
            String raw = entry.getValue();
            if (raw == null || raw.isBlank()) continue;
            try {
                Instant parsed = Instant.parse(raw);
                if (latest == null || parsed.isAfter(latest)) latest = parsed;
            } catch (RuntimeException ignored) {
            }
        }
        return latest;
    }

    synchronized boolean recordAchievement(String id) {
        return recordAchievement(id, Instant.now());
    }

    synchronized boolean recordAchievement(String id, Instant unlockedAt) {
        if (id == null || id.isBlank() || unlockedAchievements.containsKey(id)) return false;
        Instant at = unlockedAt != null ? unlockedAt : Instant.now();
        unlockedAchievements.put(id, at.toString());
        saveAchievements();
        return true;
    }

    synchronized boolean recordTheme(String id) {
        if (id == null || id.isBlank() || unlockedThemes.contains(id)) return false;
        unlockedThemes.add(id);
        saveThemes();
        return true;
    }

    private void load() {
        if (Files.isRegularFile(achievementsFile)) {
            try (Reader reader = Files.newBufferedReader(achievementsFile, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed.isJsonObject()) {
                    JsonObject obj = parsed.getAsJsonObject();
                    JsonElement unlocked = obj.get("unlocked");
                    if (unlocked != null && unlocked.isJsonObject()) {
                        for (var entry : unlocked.getAsJsonObject().entrySet()) {
                            unlockedAchievements.put(entry.getKey(),
                                entry.getValue().isJsonPrimitive() ? entry.getValue().getAsString() : "");
                        }
                    }
                }
            } catch (IOException | RuntimeException failure) {
                ErbiumLog.warn("Could not load Erbium achievements from " + achievementsFile, failure);
            }
        }
        if (Files.isRegularFile(themesFile)) {
            try (Reader reader = Files.newBufferedReader(themesFile, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed.isJsonObject()) {
                    JsonObject obj = parsed.getAsJsonObject();
                    JsonElement unlocked = obj.get("unlocked");
                    if (unlocked != null && unlocked.isJsonArray()) {
                        for (JsonElement element : unlocked.getAsJsonArray()) {
                            if (element.isJsonPrimitive()) unlockedThemes.add(element.getAsString());
                        }
                    }
                }
            } catch (IOException | RuntimeException failure) {
                ErbiumLog.warn("Could not load Erbium themes from " + themesFile, failure);
            }
        }
    }

    private void saveAchievements() {
        JsonObject root = new JsonObject();
        JsonObject unlocked = new JsonObject();
        unlockedAchievements.forEach(unlocked::addProperty);
        root.add("unlocked", unlocked);
        writeJson(achievementsFile, root);
    }

    private void saveThemes() {
        JsonObject root = new JsonObject();
        var array = new com.google.gson.JsonArray();
        unlockedThemes.forEach(array::add);
        root.add("unlocked", array);
        writeJson(themesFile, root);
    }

    private void writeJson(Path target, JsonObject document) {
        try {
            ensureDataDirectory();
            Path candidate = Files.createTempFile(dataDir, ".erbium-", ".tmp");
            try {
                Files.writeString(candidate, GSON.toJson(document) + "\n", StandardCharsets.UTF_8);
                ClientConfig.replaceFile(candidate, target);
            } finally {
                Files.deleteIfExists(candidate);
            }
        } catch (IOException failure) {
            ErbiumLog.warn("Could not save Erbium user data to " + target, failure);
        }
    }

    private void ensureDataDirectory() throws IOException {
        boolean rootCreated = Files.notExists(rootDir);
        Files.createDirectories(dataDir);
        if (rootCreated) {
            try {
                Files.setAttribute(rootDir, "dos:hidden", true);
            } catch (UnsupportedOperationException | IOException ignored) {
                // Non-Windows filesystems hide dot-prefixed directories automatically.
            }
        }
    }
}
