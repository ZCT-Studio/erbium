// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.buildlogic.Json5;
import io.github.zct_studio.erbium.core.ErbiumLog;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public final class ErbiumContributors {
    private static final String CONTRIBUTORS_PATH = "/assets/erbium/contributors.json5";
    private static final String RESOURCE_PATH = "/assets/erbium/contributors_mc.json5";
    private static volatile Map<UUID, String> byUuid;

    private ErbiumContributors() {}

    public static List<String> githubUsernames() {
        return Contributors.USERNAMES;
    }

    private static final class Contributors {
        private static final List<String> USERNAMES = loadUsernames();
    }

    private static List<String> loadUsernames() {
        try (InputStream stream = ErbiumContributors.class.getResourceAsStream(CONTRIBUTORS_PATH)) {
            if (stream == null) return List.of();
            Object raw = Json5.parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            if (!(raw instanceof List<?> names)) return List.of();
            return names.stream().filter(String.class::isInstance).map(String.class::cast)
                .map(String::strip).filter(name -> !name.isEmpty()).toList();
        } catch (IOException | RuntimeException failure) {
            ErbiumLog.warn("Could not load " + CONTRIBUTORS_PATH, failure);
            return List.of();
        }
    }

    static String currentDisplayName(Minecraft minecraft) {
        if (minecraft == null || minecraft.getUser() == null) return null;
        var user = minecraft.getUser();
        UUID uuid = user.getProfileId();
        if (uuid == null) return null;
        String name = entries().get(uuid);
        return "${PROFILE_NAME}".equals(name) ? user.getName() : name;
    }

    private static Map<UUID, String> entries() {
        Map<UUID, String> cached = byUuid;
        if (cached != null) return cached;
        Map<UUID, String> loaded = load();
        byUuid = loaded;
        return loaded;
    }

    private static Map<UUID, String> load() {
        try (InputStream stream = ErbiumContributors.class.getResourceAsStream(RESOURCE_PATH)) {
            if (stream == null) return Map.of();
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            Map<String, Object> raw = Json5.parseObject(json, true);
            Map<UUID, String> map = new HashMap<>(raw.size());
            for (var entry : raw.entrySet()) {
                if (!(entry.getValue() instanceof String username)) continue;
                String trimmedName = username.strip();
                if (trimmedName.isEmpty()) continue;
                UUID uuid = parseUuid(entry.getKey());
                if (uuid != null) map.put(uuid, trimmedName);
            }
            return Map.copyOf(map);
        } catch (IOException | RuntimeException failure) {
            ErbiumLog.warn("Could not load " + RESOURCE_PATH, failure);
            return Map.of();
        }
    }

    private static UUID parseUuid(String raw) {
        if (raw == null) return null;
        String text = raw.strip();
        if (text.length() == 32 && text.indexOf('-') < 0) {
            text = text.substring(0, 8) + "-" + text.substring(8, 12) + "-"
                + text.substring(12, 16) + "-" + text.substring(16, 20) + "-" + text.substring(20);
        }
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
