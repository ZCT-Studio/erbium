// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Erbium.Trigger;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.RemoteBindings.Definition;
import io.github.zct_studio.erbium.core.RemoteBindings.Kind;
import java.io.IOException;
import io.github.zct_studio.erbium.buildlogic.Json5;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;

/** Server-owner settings. API registrations are independent of these mappings. */
public record ServerBindingConfig(int refreshCooldownSeconds, List<Definition> commands, List<Definition> redirects) {
    public static final int DEFAULT_REFRESH_COOLDOWN_SECONDS = 900;

    public ServerBindingConfig(int refreshCooldownSeconds, List<Definition> commands) {
        this(refreshCooldownSeconds, commands, List.of());
    }

    public ServerBindingConfig {
        commands = List.copyOf(commands);
        redirects = List.copyOf(redirects);
    }

    public List<Definition> bindings() {
        var all = new ArrayList<Definition>(commands.size() + redirects.size());
        all.addAll(commands);
        all.addAll(redirects);
        return List.copyOf(all);
    }

    public static ServerBindingConfig read(Path serverRoot) throws IOException {
        Path file = serverRoot.resolve("config/erbium/server.json");
        Files.createDirectories(file.getParent());
        if (Files.notExists(file)) {
            try {
                Files.writeString(file, """
                    {
                      "refreshCooldownSeconds": 900,
                      "commands": [],
                      "redirects": []
                    }
                    """, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE_NEW);
            } catch (java.nio.file.FileAlreadyExistsException ignored) {
                // Another reader created the file.
            }
        }
        try {
            return parse(Json5.parseObject(Files.readString(file, StandardCharsets.UTF_8), true));
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid Erbium server configuration", e);
        }
    }

    private static ServerBindingConfig parse(Map<String, Object> configuration) {
        Object seconds = configuration.getOrDefault("refreshCooldownSeconds", DEFAULT_REFRESH_COOLDOWN_SECONDS);
        if (!(seconds instanceof Number number) || number.doubleValue() != number.intValue() || number.intValue() < 0) {
            throw new IllegalArgumentException("refreshCooldownSeconds must be a nonnegative integer");
        }
        if (!(configuration.getOrDefault("commands", List.of()) instanceof List<?> commandMappings)) {
            throw new IllegalArgumentException("commands must be an array");
        }
        if (!(configuration.getOrDefault("redirects", List.of()) instanceof List<?> redirectMappings)) {
            throw new IllegalArgumentException("redirects must be an array");
        }
        List<Definition> commands = new ArrayList<>();
        List<Definition> redirects = new ArrayList<>();
        var ids = new HashSet<String>();
        for (Object mapping : commandMappings) {
            if (!(mapping instanceof Map<?, ?> fields)) throw new IllegalArgumentException("Expected a command object");
            String id = field(fields, "id", "");
            if (!ids.add(id)) throw new IllegalArgumentException("Duplicate binding ID: " + id);
            String command = field(fields, "msg", "").strip();
            if (!command.startsWith("/") || command.substring(1).isBlank() || command.length() > 257
                    || command.chars().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException(id + ".msg must contain a single slash-prefixed command");
            }
            String shortcut = field(fields, "key", "").strip();
            Trigger trigger = Trigger.valueOf(field(fields, "trigger", "SINGLE").strip().toUpperCase(Locale.ROOT));
            commands.add(new Definition("erbium-server", id, field(fields, "name", id),
                field(fields, "category", "erbium.server"), shortcut.isEmpty() ? null : Shortcut.parse(shortcut),
                trigger, Kind.COMMAND, command, contextField(fields)));
        }
        for (Object mapping : redirectMappings) {
            if (!(mapping instanceof Map<?, ?> fields)) throw new IllegalArgumentException("Expected a redirect object");
            String id = field(fields, "id", "");
            if (!ids.add(id)) throw new IllegalArgumentException("Duplicate binding ID: " + id);
            String target = field(fields, "target", "").strip();
            if (target.isEmpty()) throw new IllegalArgumentException(id + ".target must contain a shortcut");
            Shortcut targetShortcut = Shortcut.parse(target);
            String shortcut = field(fields, "key", "").strip();
            Trigger trigger = Trigger.valueOf(field(fields, "trigger", "SINGLE").strip().toUpperCase(Locale.ROOT));
            redirects.add(new Definition("erbium-server", id, field(fields, "name", id),
                field(fields, "category", "erbium.server"), shortcut.isEmpty() ? null : Shortcut.parse(shortcut),
                trigger, Kind.REDIRECT, targetShortcut.toString(), contextField(fields)));
        }
        return new ServerBindingConfig(number.intValue(), commands, redirects);
    }

    private static KeyContext contextField(Map<?, ?> fields) {
        if (!fields.containsKey("context")) return null;
        Object raw = fields.get("context");
        if (raw instanceof String value) return KeyContext.valueOf(value.strip());
        if (raw instanceof List<?> list) {
            List<String> areas = new ArrayList<>(list.size());
            for (Object item : list) {
                if (!(item instanceof String s)) throw new IllegalArgumentException("context entries must be strings");
                areas.add(s.strip());
            }
            return new KeyContext(areas);
        }
        throw new IllegalArgumentException("context must be a string or an array of strings");
    }

    private static String field(Map<?, ?> fields, String key, String fallback) {
        if (!fields.containsKey(key)) return fallback;
        if (fields.get(key) instanceof String value) return value;
        throw new IllegalArgumentException(key + " must be a string");
    }
}
