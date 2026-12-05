// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.Action;
import io.github.zct_studio.erbium.core.BindingConflict;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

final class ClientConfig {
    private static final System.Logger LOGGER = System.getLogger("Erbium");
    private static final String SCHEMA = "2";
    static final Shortcut DEFAULT_MANAGER = Shortcut.parse("key.keyboard.left.control+K");

    enum BindingKind {
        MESSAGE, REDIRECT;

        Action parse(String expression) {
            if (expression.isBlank()) return null;
            String value = expression.strip();
            if (this == REDIRECT) return new Action.Macro(value);
            if (value.startsWith("/") || value.startsWith("\\")) return Action.parse(value);
            return new Action.Chat(value);
        }

        static BindingKind fromConfig(String kind, String expression) {
            if (kind != null) return valueOf(kind);
            return expression.isBlank() || expression.startsWith("/") || expression.startsWith("\\") ? MESSAGE : REDIRECT;
        }
    }

    record UserBinding(UUID id, String name, String category, Shortcut shortcut, BindingKind kind, String expression) {
        UserBinding {
            if (category.isBlank()) throw new IllegalArgumentException("Category is required");
            kind.parse(expression);
        }

        Action action() { return kind.parse(expression); }
    }

    enum SortMode {
        MOD_FIRST, MINECRAFT_FIRST, TEXT_ASC, TEXT_DESC;

        static SortMode parse(String value) {
            if (value == null || value.isBlank()) return MOD_FIRST;
            try { return valueOf(value.strip().toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException e) { return MOD_FIRST; }
        }
    }

    record ConflictOptions(BindingConflict category, BindingConflict binding, boolean unknownWarning, boolean externalConflicts,
                           boolean displayAll, int holdMs, SortMode sortMode, boolean overrideVanillaDisplay,
                           boolean showTooltips, boolean conflictShowCategory, String conflictHeaderSeparator, String conflictSeparator) {
        static final String DEFAULT_SEPARATOR = "\n > ";
        ConflictOptions {
            if (conflictHeaderSeparator == null) conflictHeaderSeparator = DEFAULT_SEPARATOR;
            if (conflictSeparator == null) conflictSeparator = DEFAULT_SEPARATOR;
        }
        ConflictOptions withCategory(BindingConflict value) { return new ConflictOptions(value, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withBinding(BindingConflict value) { return new ConflictOptions(category, value, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withUnknownWarning(boolean value) { return new ConflictOptions(category, binding, value, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withExternalConflicts(boolean value) { return new ConflictOptions(category, binding, unknownWarning, value, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withDisplayAll(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, value, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withHoldMs(int value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, value, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withSortMode(SortMode value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, value, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withOverrideVanillaDisplay(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, value, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withShowTooltips(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, value, conflictShowCategory, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withConflictShowCategory(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, value, conflictHeaderSeparator, conflictSeparator); }
        ConflictOptions withConflictHeaderSeparator(String value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, value == null ? DEFAULT_SEPARATOR : value, conflictSeparator); }
        ConflictOptions withConflictSeparator(String value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, value == null ? DEFAULT_SEPARATOR : value); }

        static BindingConflict parse(String value) {
            if (value == null || value.isBlank()) return BindingConflict.TIMING;
            if (value.equalsIgnoreCase("true")) return BindingConflict.TIMING;
            if (value.equalsIgnoreCase("false")) return BindingConflict.NONE;
            var level = BindingConflict.valueOf(value.strip().toUpperCase(Locale.ROOT));
            return level == BindingConflict.UNKNOWN_SCOPE ? BindingConflict.TIMING : level;
        }
    }

    record Values(Shortcut manager, List<UserBinding> users, Map<String, String> overrides,
                  Map<String, Gesture> gestures, ConflictOptions conflicts) {
        Values {
            users = List.copyOf(users);
            overrides = Map.copyOf(overrides);
            gestures = Map.copyOf(gestures);
        }
        static Values defaults(ConflictOptions conflicts) { return new Values(DEFAULT_MANAGER, List.of(), Map.of(), Map.of(), conflicts); }
    }

    private static final java.util.concurrent.Executor SETTINGS_IO = new java.util.concurrent.ThreadPoolExecutor(
        0, 1, 1, java.util.concurrent.TimeUnit.SECONDS, new java.util.concurrent.LinkedBlockingQueue<>(),
        task -> new Thread(task, "Erbium settings writer"));
    private final Object writeLock = new Object();
    private long nextWrite;
    private long persistedWrite;
    private final Path file;
    private final ConflictOptions defaultConflicts;
    private Values values;

    ClientConfig(Path game) {
        file = game.resolve("config/erbium/erbium.properties");
        Path source = prepareConfig(game.resolve("config/erbium.properties"));
        defaultConflicts = new ConflictOptions(BindingConflict.TIMING, BindingConflict.TIMING, true, false, false, 400, SortMode.MOD_FIRST, true, true, true, ConflictOptions.DEFAULT_SEPARATOR, ConflictOptions.DEFAULT_SEPARATOR);
        values = load(source);
    }

    Values values() { return values; }

    ConflictOptions defaultConflicts() { return defaultConflicts; }

    void save(Values updated) throws IOException {
        persist(updated, ++nextWrite);
        values = updated;
    }

    void saveSettingsAsync(Values updated, java.util.function.Consumer<IOException> onFailure) {
        if (values.equals(updated)) return;
        long write = ++nextWrite;
        values = updated;
        SETTINGS_IO.execute(() -> {
            try {
                persist(updated, write);
            } catch (IOException e) {
                synchronized (writeLock) {
                    if (write < persistedWrite) return;
                }
                onFailure.accept(e);
            }
        });
    }

    private void persist(Values updated, long write) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("schema", SCHEMA);
        properties.setProperty("holdThresholdMs", Integer.toString(updated.conflicts().holdMs()));
        properties.setProperty("conflicts.category", updated.conflicts().category().name());
        properties.setProperty("conflicts.binding", updated.conflicts().binding().name());
        properties.setProperty("conflicts.unknownScope", Boolean.toString(updated.conflicts().unknownWarning()));
        properties.setProperty("conflicts.external", Boolean.toString(updated.conflicts().externalConflicts()));
        properties.setProperty("displayAllKeyMappings", Boolean.toString(updated.conflicts().displayAll()));
        properties.setProperty("sortMode", updated.conflicts().sortMode().name());
        properties.setProperty("overrideVanillaDisplay", Boolean.toString(updated.conflicts().overrideVanillaDisplay()));
        properties.setProperty("showTooltips", Boolean.toString(updated.conflicts().showTooltips()));
        properties.setProperty("conflicts.showCategory", Boolean.toString(updated.conflicts().conflictShowCategory()));
        properties.setProperty("conflicts.headerSeparator", updated.conflicts().conflictHeaderSeparator());
        properties.setProperty("conflicts.separator", updated.conflicts().conflictSeparator());
        properties.setProperty("manager", updated.manager() == null ? "" : updated.manager().toString());
        properties.setProperty("user.ids", String.join(",", updated.users().stream().map(user -> user.id().toString()).toList()));
        for (UserBinding user : updated.users()) {
            String prefix = "user." + user.id() + ".";
            properties.setProperty(prefix + "name", user.name());
            properties.setProperty(prefix + "category", user.category());
            properties.setProperty(prefix + "shortcut", user.shortcut() == null ? "" : user.shortcut().toString());
            properties.setProperty(prefix + "kind", user.kind().name());
            properties.setProperty(prefix + "action", user.expression());
        }
        updated.overrides().forEach((key, value) -> properties.setProperty("override." + key, value));
        updated.gestures().forEach((key, value) -> properties.setProperty("gesture." + key, value.name()));
        Files.createDirectories(file.getParent());
        Path candidate = Files.createTempFile(file.getParent(), ".erbium-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(candidate)) { properties.store(writer, "Erbium"); }
            synchronized (writeLock) {
                if (write < persistedWrite) return;
                try {
                    Files.move(candidate, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(candidate, file, StandardCopyOption.REPLACE_EXISTING);
                }
                persistedWrite = write;
            }
        } finally {
            Files.deleteIfExists(candidate);
        }
    }

    private static int readHoldMs(String value) {
        try { return Math.max(50, Math.min(2000, Integer.parseInt(value))); }
        catch (NumberFormatException e) { return 400; }
    }

    private Path prepareConfig(Path legacy) {
        try {
            Files.createDirectories(file.getParent().resolve("servers"));
            if (Files.notExists(file) && Files.isRegularFile(legacy)) Files.move(legacy, file);
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not prepare the Erbium configuration directory", e);
        }
        return Files.notExists(file) && Files.isRegularFile(legacy) ? legacy : file;
    }

    private Values load(Path source) {
        if (!Files.exists(source)) return Values.defaults(defaultConflicts);
        try (Reader reader = Files.newBufferedReader(source)) {
            Properties properties = new Properties();
            properties.load(reader);
            if (!SCHEMA.equals(properties.getProperty("schema"))) throw new IllegalArgumentException("Unsupported Erbium configuration schema");
            List<UserBinding> users = new ArrayList<>();
            String ids = properties.getProperty("user.ids", "");
            if (!ids.isEmpty()) {
                for (String id : ids.split(",")) {
                    String prefix = "user." + UUID.fromString(id) + ".";
                    String shortcut = properties.getProperty(prefix + "shortcut");
                    String expression = properties.getProperty(prefix + "action");
                    BindingKind kind = BindingKind.fromConfig(properties.getProperty(prefix + "kind"), expression);
                    users.add(new UserBinding(UUID.fromString(id), properties.getProperty(prefix + "name"),
                        properties.getProperty(prefix + "category"), shortcut.isEmpty() ? null : Shortcut.parse(shortcut),
                        kind, expression));
                }
            }
            Map<String, String> overrides = new LinkedHashMap<>();
            for (String key : properties.stringPropertyNames()) {
                if (!key.startsWith("override.")) continue;
                String value = properties.getProperty(key);
                if (!value.isEmpty()) Shortcut.parse(value);
                overrides.put(key.substring("override.".length()), value);
            }
            Map<String, Gesture> gestures = new LinkedHashMap<>();
            for (String key : properties.stringPropertyNames()) {
                if (key.startsWith("gesture.")) gestures.put(key.substring("gesture.".length()), Gesture.valueOf(properties.getProperty(key)));
            }
            String manager = properties.getProperty("manager", DEFAULT_MANAGER.toString());
            var conflicts = new ConflictOptions(
                ConflictOptions.parse(properties.getProperty("conflicts.category")),
                ConflictOptions.parse(properties.getProperty("conflicts.binding")),
                Boolean.parseBoolean(properties.getProperty("conflicts.unknownScope", Boolean.toString(defaultConflicts.unknownWarning()))),
                Boolean.parseBoolean(properties.getProperty("conflicts.external", Boolean.toString(defaultConflicts.externalConflicts()))),
                Boolean.parseBoolean(properties.getProperty("displayAllKeyMappings", "false")),
                readHoldMs(properties.getProperty("holdThresholdMs")),
                SortMode.parse(properties.getProperty("sortMode")),
                Boolean.parseBoolean(properties.getProperty("overrideVanillaDisplay", "true")),
                Boolean.parseBoolean(properties.getProperty("showTooltips", "true")),
                Boolean.parseBoolean(properties.getProperty("conflicts.showCategory", "true")),
                properties.getProperty("conflicts.headerSeparator", ConflictOptions.DEFAULT_SEPARATOR),
                properties.getProperty("conflicts.separator", ConflictOptions.DEFAULT_SEPARATOR));
            return new Values(manager.isEmpty() ? null : Shortcut.parse(manager), users, overrides, gestures, conflicts);
        } catch (IOException | RuntimeException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not load " + file + "; using defaults", e);
            return Values.defaults(defaultConflicts);
        }
    }
}
