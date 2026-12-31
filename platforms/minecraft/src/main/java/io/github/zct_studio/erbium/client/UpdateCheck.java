// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class UpdateCheck {
    private static final String MIRROR = "https://ungh.cc/repos/ZCT-Studio/erbium/releases";
    private static final String GITHUB = "https://api.github.com/repos/ZCT-Studio/erbium/releases";
    private static final Pattern VERSION = Pattern.compile(
        "(\\d+)\\.(\\d+)\\.(\\d+)(?:-(snapshot|alpha|beta|rc)(?:[.-](\\d+))?)?(?:\\+[a-zA-Z0-9.-]+)?");

    private UpdateCheck() {}

    private static Runnable reopen;

    static boolean available() { return reopen != null; }

    static void reopen() {
        if (reopen != null) reopen.run();
    }

    private record Version(String text, int major, int minor, int patch, int channel, int revision)
            implements Comparable<Version> {
        static Version parse(String text) {
            var m = VERSION.matcher(text);
            if (!m.matches()) return null;
            int channel = m.group(4) == null ? 4 : switch (m.group(4)) {
                case "snapshot" -> 0;
                case "alpha" -> 1;
                case "beta" -> 2;
                default -> 3;
            };
            return new Version(text, Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                Integer.parseInt(m.group(3)), channel, m.group(5) == null ? 0 : Integer.parseInt(m.group(5)));
        }

        @Override public int compareTo(Version other) {
            int result = Integer.compare(major, other.major);
            if (result == 0) result = Integer.compare(minor, other.minor);
            if (result == 0) result = Integer.compare(patch, other.patch);
            if (result == 0) result = Integer.compare(channel, other.channel);
            return result == 0 ? Integer.compare(revision, other.revision) : result;
        }
    }

    static void start(Minecraft mc) {
        if (UpdateCheck.class.getResource("/erbium.release") == null) return;
        Version current = Version.parse(ErbiumScreen.modVersion());
        if (current == null) return;
        //? if mc >= 1.21.6
        String game = SharedConstants.getCurrentVersion().name();
        //? else
//?~         String game = SharedConstants.getCurrentVersion().getName();
        //? end
        String loader = ErbiumScreen.loaderId();
        Path cache = mc.gameDirectory.toPath().resolve(".cache/erbium/update-check.json");
        CompletableFuture.supplyAsync(() -> find(current, game, loader))
            .thenAccept(next -> {
                if (next != null && !ignored(cache, next.text())) {
                    mc.execute(() -> {
                        reopen = () -> show(mc, current.text(), next.text(), game, loader, cache);
                        reopen();
                    });
                }
            });
    }

    private static Version find(Version current, String game, String loader) {
        String group = switch (game) {
            case "1.20", "1.20.1" -> "1.20";
            case "1.21", "1.21.1" -> "1.21";
            case "1.21.9", "1.21.10", "1.21.11" -> "1.21.9";
            case "26.1", "26.1.1", "26.1.2", "26.2", "26.3" -> "26.1";
            case "26.4", "26.4.1" -> "26.4";
            default -> null;
        };
        if (group == null || (group.equals("1.20") && loader.equals("neoforge"))) return null;
        boolean stable = current.channel() == 4;
        for (String url : List.of(stable ? MIRROR + "/latest" : MIRROR,
                                  stable ? GITHUB + "/latest" : GITHUB + "?per_page=10")) {
            try {
                return select(current, group, request(url));
            } catch (IOException | RuntimeException ignored) {
                // Try the next provider only if the request or response failed.
            }
        }
        return null;
    }

    private static Version select(Version current, String group, JsonElement data) {
        boolean stable = current.channel() == 4;
        var releases = new JsonArray();
        if (stable) {
            JsonObject root = data.getAsJsonObject();
            JsonObject release = root.has("release") ? root.getAsJsonObject("release") : root;
            if (!release.has("tag") && !release.has("tag_name")) throw new IllegalArgumentException("Missing release tag");
            releases.add(release);
        }
        else if (data.isJsonArray()) releases = data.getAsJsonArray();
        else releases = data.getAsJsonObject().getAsJsonArray("releases");
        Version best = current;
        for (JsonElement item : releases) {
            JsonObject release = item.getAsJsonObject();
            if (flag(release, "draft") || (stable && flag(release, "prerelease"))) continue;
            if (!release.has("tag_name") && !release.has("tag")) continue;
            String tag = release.get(release.has("tag_name") ? "tag_name" : "tag").getAsString();
            if (!tag.startsWith("MOD/v")) continue;
            Version candidate = Version.parse(tag.substring(5));
            if (candidate == null || (stable && candidate.channel() != 4) || candidate.compareTo(best) <= 0) continue;
            if (!release.has("assets")) continue;
            for (JsonElement asset : release.getAsJsonArray("assets")) {
                JsonObject file = asset.getAsJsonObject();
                if (!file.has("name") && !file.has("downloadUrl")) continue;
                String name = file.has("name") ? file.get("name").getAsString()
                    : URLDecoder.decode(file.get("downloadUrl").getAsString(), StandardCharsets.UTF_8);
                name = name.toLowerCase(Locale.ROOT);
                if (name.endsWith("+universal" + group + ".jar")) {
                    best = candidate;
                    break;
                }
            }
        }
        return best == current ? null : best;
    }

    private static boolean flag(JsonObject release, String key) {
        return release.has(key) && release.get(key).getAsBoolean();
    }

    private static JsonElement request(String url) throws IOException {
        var connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
        connection.setConnectTimeout(3000);
        connection.setReadTimeout(4000);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "Erbium");
        connection.setRequestProperty("Accept-Encoding", "gzip");
        try {
            if (connection.getResponseCode() != 200) throw new IOException("Update request failed");
            try (var input = connection.getInputStream()) {
                var stream = "gzip".equalsIgnoreCase(connection.getContentEncoding())
                    ? new java.util.zip.GZIPInputStream(input) : input;
                byte[] bytes = stream.readNBytes(2_000_001);
                if (bytes.length > 2_000_000) throw new IOException("Update response too large");
                return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
            }
        } finally {
            connection.disconnect();
        }
    }

    private static boolean ignored(Path cache, String version) {
        try {
            return version.equals(JsonParser.parseString(Files.readString(cache)).getAsJsonObject()
                .get("ignoredVersion").getAsString());
        } catch (IOException | RuntimeException ignored) {
            return false;
        }
    }

    private static void show(Minecraft mc, String current, String next, String game, String loader, Path cache) {
        String url = "https://er-gl.zct-studio.cn/download-card/?mc=" + game + "&loader=" + loader
            + "&version=" + URLEncoder.encode(next, StandardCharsets.UTF_8);
        Runnable update = () -> CompletableFuture.runAsync(() -> ErbiumScreen.openExternalUrl(url));
        Runnable suppress = () -> {
            reopen = null;
            CompletableFuture.runAsync(() -> {
                try {
                    Files.createDirectories(cache.getParent());
                    var data = new JsonObject();
                    data.addProperty("ignoredVersion", next);
                    Files.writeString(cache, data.toString());
                } catch (IOException ignored) {
                    // A read-only instance can still dismiss the current notification.
                }
            });
        };
        ErbiumToast.interactive(mc, Translations.label("update.title"), Component.literal(current + " → " + next),
            "erbium:update", update, List.of(
                new ErbiumToast.Action(Translations.label("update.open"), update),
                new ErbiumToast.Action(Translations.label("update.ignore"), () -> {}),
                new ErbiumToast.Action(Translations.label("update.suppress"), suppress)));
    }
}
