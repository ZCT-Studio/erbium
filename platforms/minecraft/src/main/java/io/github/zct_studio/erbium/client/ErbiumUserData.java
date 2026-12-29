// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import io.github.zct_studio.erbium.client.themes.ErbiumThemes;
import io.github.zct_studio.erbium.core.ErbiumLog;
import java.io.IOException;
import java.io.Reader;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Stores user-global unlocked themes and achievements as JSON under the platform user data directory
 * ({@code %APPDATA%\io.github.zct_studio.erbium\data\}, {@code ~/.local/share/io.github.zct_studio.erbium/data/},
 * or {@code ~/Library/Application Support/io.github.zct_studio.erbium/data/}).
 */
final class ErbiumUserData {
    private static final String APP_DIR = "io.github.zct_studio.erbium";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // File locks coordinate processes. Serialize local instances too (overlapping JVM locks throw).
    private static final Object WRITE_LOCK = new Object();

    private final Path dataDir;
    private final Path achievementsFile;
    private final Path themesFile;
    private final Map<String, String> unlockedAchievements = new LinkedHashMap<>();
    private final Set<String> unlockedThemes = new LinkedHashSet<>();

    ErbiumUserData() {
        this(defaultRoot(), legacyRoot());
    }

    ErbiumUserData(Path rootDir) {
        this(rootDir, null);
    }

    private ErbiumUserData(Path rootDir, Path legacyRoot) {
        this.dataDir = rootDir.resolve("data");
        this.achievementsFile = dataDir.resolve("achievements.json");
        this.themesFile = dataDir.resolve("themes.json");
        for (ErbiumTheme theme : ErbiumThemes.all()) {
            if (theme.defaultUnlocked()) unlockedThemes.add(theme.id());
        }
        if (legacyRoot != null && !legacyRoot.equals(rootDir)) {
            migrateLegacyRoot(legacyRoot);
        }
        load();
        // A previous run may have ended after persisting the achievement but before its reward.
        for (ErbiumAchievement achievement : ErbiumAchievements.all()) {
            if (achievement.unlocksThemeId() != null && hasAchievement(achievement.id())) {
                recordTheme(achievement.unlocksThemeId());
            }
        }
    }

    private static Path defaultRoot() {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        String home = System.getProperty("user.home", ".");
        if (os.contains("win")) {
            return resolveWindowsAppData(home);
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return Path.of(home, "Library", "Application Support", APP_DIR);
        }
        String xdg = System.getenv("XDG_DATA_HOME");
        if (xdg != null && !xdg.isBlank()) {
            try {
                Path xdgPath = Path.of(xdg);
                if (xdgPath.isAbsolute()) return xdgPath.resolve(APP_DIR);
            } catch (java.nio.file.InvalidPathException ignored) {
            }
        }
        return Path.of(home, ".local", "share", APP_DIR);
    }

    private static Path resolveWindowsAppData(String home) {
        String fromRegistry = readWindowsUserShellFolder("AppData", home);
        if (fromRegistry != null && !fromRegistry.isBlank()) {
            try {
                return Path.of(fromRegistry, APP_DIR);
            } catch (java.nio.file.InvalidPathException ignored) {
            }
        }
        Path standard = Path.of(home, "AppData", "Roaming");
        if (Files.isDirectory(standard)) return standard.resolve(APP_DIR);
        String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) return Path.of(appData, APP_DIR);
        return standard.resolve(APP_DIR);
    }

    private static String readWindowsUserShellFolder(String valueName, String home) {
        Process process = null;
        try {
            process = new ProcessBuilder(
                "reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\User Shell Folders",
                "/v", valueName
            ).redirectErrorStream(true).start();
            String enc = System.getProperty("sun.stdout.encoding",
                System.getProperty("native.encoding", java.nio.charset.Charset.defaultCharset().name()));
            java.nio.charset.Charset charset;
            try {
                charset = java.nio.charset.Charset.forName(enc);
            } catch (IllegalArgumentException ignored) {
                charset = java.nio.charset.Charset.defaultCharset();
            }
            String output = new String(process.getInputStream().readAllBytes(), charset);
            if (!process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return null;
            }
            if (process.exitValue() != 0) return null;
            var linePattern = java.util.regex.Pattern.compile(
                "^\\s*" + java.util.regex.Pattern.quote(valueName) + "\\s+REG_(?:EXPAND_)?SZ\\s+(.+?)\\s*$",
                java.util.regex.Pattern.CASE_INSENSITIVE
            );
            for (String line : output.split("\\R")) {
                var m = linePattern.matcher(line);
                if (m.matches()) {
                    return expandWindowsEnvVars(m.group(1).trim(), home);
                }
            }
        } catch (IOException | InterruptedException | RuntimeException ignored) {
            if (process != null) process.destroyForcibly();
            if (Thread.currentThread().isInterrupted()) Thread.currentThread().interrupt();
        }
        return null;
    }

    private static String expandWindowsEnvVars(String raw, String home) {
        if (raw == null || raw.isBlank()) return null;
        var matcher = java.util.regex.Pattern.compile("%([^%]+)%").matcher(raw);
        var sb = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String replacement = System.getenv(key);
            if ((replacement == null || replacement.isBlank()) && key.equalsIgnoreCase("USERPROFILE")) {
                replacement = home;
            }
            if (replacement == null) return null;
            matcher.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static Path legacyRoot() {
        String home = System.getProperty("user.home", ".");
        return Path.of(home, ".erbium");
    }

    private void migrateLegacyRoot(Path legacyRoot) {
        Path legacyData = legacyRoot.resolve("data");
        if (!Files.isDirectory(legacyData)) return;
        Path legacyAchievements = legacyData.resolve("achievements.json");
        Path legacyThemes = legacyData.resolve("themes.json");
        boolean hasLegacyAch = Files.isRegularFile(legacyAchievements);
        boolean hasLegacyThemes = Files.isRegularFile(legacyThemes);
        if (!hasLegacyAch && !hasLegacyThemes) return;
        synchronized (WRITE_LOCK) {
            try {
                ensureDataDirectory();
                try (var channel = FileChannel.open(dataDir.resolve("unlocks.lock"),
                        StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                     var lock = channel.lock()) {
                    if (hasLegacyAch) {
                        mergeFromDisk(achievementsFile);
                        mergeLegacyAchievements(legacyAchievements);
                        var unlocked = new JsonObject();
                        unlockedAchievements.forEach(unlocked::addProperty);
                        writeJson(achievementsFile, unlocked);
                        Files.deleteIfExists(legacyAchievements);
                    }
                    if (hasLegacyThemes) {
                        mergeFromDisk(themesFile);
                        mergeLegacyThemes(legacyThemes);
                        var unlocked = new com.google.gson.JsonArray();
                        unlockedThemes.forEach(unlocked::add);
                        writeJson(themesFile, unlocked);
                        Files.deleteIfExists(legacyThemes);
                    }
                }
                Files.deleteIfExists(legacyData.resolve("unlocks.lock"));
                deleteIfEmpty(legacyData);
                deleteIfEmpty(legacyRoot);
            } catch (IOException | RuntimeException failure) {
                ErbiumLog.warn("Could not migrate legacy Erbium user data from " + legacyRoot, failure);
            }
        }
    }

    private void mergeLegacyAchievements(Path legacyFile) throws IOException {
        try (Reader reader = Files.newBufferedReader(legacyFile, StandardCharsets.UTF_8)) {
            JsonElement unlocked = JsonParser.parseReader(reader).getAsJsonObject().get("unlocked");
            if (unlocked == null || !unlocked.isJsonObject()) return;
            for (var entry : unlocked.getAsJsonObject().entrySet()) {
                unlockedAchievements.putIfAbsent(entry.getKey(),
                    entry.getValue().isJsonPrimitive() ? entry.getValue().getAsString() : "");
            }
        }
    }

    private void mergeLegacyThemes(Path legacyFile) throws IOException {
        try (Reader reader = Files.newBufferedReader(legacyFile, StandardCharsets.UTF_8)) {
            JsonElement unlocked = JsonParser.parseReader(reader).getAsJsonObject().get("unlocked");
            if (unlocked == null || !unlocked.isJsonArray()) return;
            for (JsonElement element : unlocked.getAsJsonArray()) {
                if (!element.isJsonPrimitive()) continue;
                unlockedThemes.add(ErbiumThemes.normalizeId(element.getAsString()));
            }
        }
    }

    private static void deleteIfEmpty(Path dir) {
        try (var stream = Files.list(dir)) {
            if (stream.findAny().isEmpty()) Files.deleteIfExists(dir);
        } catch (IOException ignored) {
        }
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
        String normalized = ErbiumThemes.normalizeId(id);
        ErbiumTheme theme = ErbiumThemes.byId(normalized);
        if (theme.id().equals(normalized) && theme.defaultUnlocked()) return true;
        return unlockedThemes.contains(normalized);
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
        return update(achievementsFile, () -> {
            if (unlockedAchievements.containsKey(id)) return false;
            var unlocked = new JsonObject();
            unlockedAchievements.forEach(unlocked::addProperty);
            unlocked.addProperty(id, at.toString());
            writeJson(achievementsFile, unlocked);
            unlockedAchievements.put(id, at.toString());
            return true;
        });
    }

    synchronized boolean recordTheme(String id) {
        String normalized = ErbiumThemes.normalizeId(id);
        if (normalized == null || normalized.isBlank() || unlockedThemes.contains(normalized)) return false;
        return update(themesFile, () -> {
            if (unlockedThemes.contains(normalized)) return false;
            var unlocked = new com.google.gson.JsonArray();
            unlockedThemes.forEach(unlocked::add);
            unlocked.add(normalized);
            writeJson(themesFile, unlocked);
            unlockedThemes.add(normalized);
            return true;
        });
    }

    @FunctionalInterface
    private interface Update {
        boolean save() throws IOException;
    }

    private boolean update(Path target, Update change) {
        synchronized (WRITE_LOCK) {
            try {
                ensureDataDirectory();
                // Lock a stable sibling: replacing the JSON changes the file being addressed.
                try (var channel = FileChannel.open(dataDir.resolve("unlocks.lock"),
                        StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                     var lock = channel.lock()) {
                    mergeFromDisk(target);
                    return change.save();
                }
            } catch (IOException | RuntimeException failure) {
                ErbiumLog.warn("Could not update Erbium user data at " + target, failure);
                return false;
            }
        }
    }

    private void load() {
        boolean migrateThemes = false;
        for (Path file : java.util.List.of(achievementsFile, themesFile)) {
            try {
                if (mergeFromDisk(file) && file.equals(themesFile)) migrateThemes = true;
            } catch (IOException | RuntimeException failure) {
                ErbiumLog.warn("Could not load Erbium user data from " + file, failure);
            }
        }
        if (migrateThemes) {
            update(themesFile, () -> {
                var unlocked = new com.google.gson.JsonArray();
                unlockedThemes.forEach(unlocked::add);
                writeJson(themesFile, unlocked);
                return true;
            });
        }
    }

    private boolean mergeFromDisk(Path file) throws IOException {
        if (Files.notExists(file)) return false;
        boolean migrated = false;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement unlocked = JsonParser.parseReader(reader).getAsJsonObject().get("unlocked");
            if (unlocked == null) throw new IOException("Missing unlocked field in " + file);
            if (file.equals(achievementsFile)) {
                for (var entry : unlocked.getAsJsonObject().entrySet()) {
                    unlockedAchievements.put(entry.getKey(),
                        entry.getValue().isJsonPrimitive() ? entry.getValue().getAsString() : "");
                }
            } else {
                for (JsonElement element : unlocked.getAsJsonArray()) {
                    if (!element.isJsonPrimitive()) continue;
                    String raw = element.getAsString();
                    String normalized = ErbiumThemes.normalizeId(raw);
                    if (!raw.equals(normalized)) migrated = true;
                    unlockedThemes.add(normalized);
                }
            }
        }
        return migrated;
    }

    private void writeJson(Path target, JsonElement unlocked) throws IOException {
        JsonObject document = new JsonObject();
        document.add("unlocked", unlocked);
        Path candidate = Files.createTempFile(dataDir, ".erbium-", ".tmp");
        try {
            Files.writeString(candidate, GSON.toJson(document) + "\n", StandardCharsets.UTF_8);
            ClientConfig.replaceFile(candidate, target);
        } finally {
            Files.deleteIfExists(candidate);
        }
    }

    private void ensureDataDirectory() throws IOException {
        Files.createDirectories(dataDir);
    }
}
