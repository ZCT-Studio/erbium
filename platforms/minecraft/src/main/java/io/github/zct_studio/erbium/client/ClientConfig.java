// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.client.themes.ErbiumThemes;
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
import io.github.zct_studio.erbium.core.ErbiumLog;

final class ClientConfig {
    private static final String SCHEMA = "2";
    static final Shortcut DEFAULT_MANAGER = null;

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

    record TriggerOptions(int chordMs, int doubleMs, boolean preferLonger, boolean strictOrder, boolean showHints) {
        static final TriggerOptions DEFAULT = new TriggerOptions(80, 250, false, false, true);
    }

    record ConflictOptions(BindingConflict category, BindingConflict binding, boolean unknownWarning, boolean externalConflicts,
                           boolean displayAll, int holdMs, SortMode sortMode, boolean overrideVanillaDisplay,
                           boolean showTooltips, boolean conflictShowCategory, String conflictHeaderSeparator, String conflictSeparator, TriggerOptions triggers) {
        static final String DEFAULT_SEPARATOR = "\n > ";
        ConflictOptions {
            if (conflictHeaderSeparator == null) conflictHeaderSeparator = DEFAULT_SEPARATOR;
            if (conflictSeparator == null) conflictSeparator = DEFAULT_SEPARATOR;
        }
        ConflictOptions withCategory(BindingConflict value) { return new ConflictOptions(value, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withBinding(BindingConflict value) { return new ConflictOptions(category, value, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withUnknownWarning(boolean value) { return new ConflictOptions(category, binding, value, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withExternalConflicts(boolean value) { return new ConflictOptions(category, binding, unknownWarning, value, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withDisplayAll(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, value, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withHoldMs(int value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, value, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withSortMode(SortMode value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, value, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withOverrideVanillaDisplay(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, value, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withShowTooltips(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, value, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withConflictShowCategory(boolean value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, value, conflictHeaderSeparator, conflictSeparator, triggers); }
        ConflictOptions withConflictHeaderSeparator(String value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, value == null ? DEFAULT_SEPARATOR : value, conflictSeparator, triggers); }
        ConflictOptions withConflictSeparator(String value) { return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs, sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, value == null ? DEFAULT_SEPARATOR : value, triggers); }

        ConflictOptions withTriggers(TriggerOptions value) {
            return new ConflictOptions(category, binding, unknownWarning, externalConflicts, displayAll, holdMs,
                sortMode, overrideVanillaDisplay, showTooltips, conflictShowCategory, conflictHeaderSeparator, conflictSeparator, value);
        }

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
    private Path file;
    private final Path profiles;
    private String activeProfile = ProfileLibrary.USER;
    private final Path defaultFile;
    private Values defaults;
    private boolean defaultChangesPending;
    private final Path settingsFile;
    private Properties settings = new Properties();
    private final Path profileShortcutsFile;
    private Properties profileShortcuts = new Properties();
    private boolean initializeThirdParty;
    private final ConflictOptions defaultConflicts;
    private Values values;

    ClientConfig(Path game) {
        Path folder = game.resolve("config/erbium");
        profiles = folder.resolve("profiles");
        settingsFile = profiles.resolve("settings.properties");
        profileShortcutsFile = profiles.resolve("shortcuts.properties");
        loadProfileShortcuts();
        file = profiles.resolve("_user/_ProfileMain.properties");
        defaultFile = folder.resolve("profiles/_default/_ProfileMain.properties");
        defaultConflicts = new ConflictOptions(BindingConflict.TIMING, BindingConflict.TIMING, true, false, false, 400, SortMode.MOD_FIRST, true, true, true, ConflictOptions.DEFAULT_SEPARATOR, ConflictOptions.DEFAULT_SEPARATOR, TriggerOptions.DEFAULT);
        defaults = load(defaultFile);
        Path source = prepareConfig(folder, game.resolve("config/erbium.properties"));
        initializeThirdParty = Files.notExists(source) && Files.isRegularFile(defaultFile);
        values = Files.exists(source) ? load(source) : defaults;
        try {
            Path selection = profiles.resolve("active.txt");
            if (Files.isRegularFile(selection)) {
                String id = Files.readString(selection).strip();
                if (isSelectableProfile(id) && !id.equals(ProfileLibrary.USER)) {
                    Path selected = profiles.resolve(id).resolve(ProfileLibrary.MAIN);
                    if (Files.isRegularFile(selected)) {
                        values = read(selected);
                        file = selected;
                        activeProfile = id;
                        initializeThirdParty = false;
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            ErbiumLog.warn("Could not reopen selected Erbium profile", e);
        }
    }

    Path profiles() { return profiles; }
    String activeProfile() { return activeProfile; }
    Path profileFile(String id) { return profiles.resolve(id).resolve(ProfileLibrary.MAIN); }

    void flushProfile() throws IOException { persist(values, ++nextWrite); }

    Properties defaultProfileProperties() { return encode(defaults); }

    void createProfile(Path destination) throws IOException { writeProperties(destination, defaultProfileProperties()); }

    void resetProfileToDefaults(String id) throws IOException {
        if (id.equals(activeProfile)) save(defaults);
        else createProfile(profileFile(id));
    }

    void resetDefaultProfile() throws IOException {
        // Materialize the current User values before changing its fallback defaults.
        Path user = profileFile(ProfileLibrary.USER);
        if (Files.notExists(user)) {
            if (activeProfile.equals(ProfileLibrary.USER)) flushProfile();
            else createProfile(user);
        }
        Values builtIn = Values.defaults(defaultConflicts);
        if (usingDefaultProfile()) {
            save(builtIn);
        } else {
            writeProperties(defaultFile, encode(builtIn));
            defaults = builtIn;
        }
    }

    void validateProfile(Path source) throws IOException { read(source); }

    private static boolean isSelectableProfile(String id) {
        return id.equals(ProfileLibrary.USER) || id.equals(ProfileLibrary.DEFAULT) || ProfileLibrary.validId(id);
    }

    void activateProfile(String id) throws IOException {
        if (!isSelectableProfile(id)) throw new IllegalArgumentException("Invalid profile id");
        if (id.equals(activeProfile)) return;
        Path next = profileFile(id);
        Values loaded = id.equals(ProfileLibrary.DEFAULT) ? defaults : read(next);
        if (id.equals(ProfileLibrary.DEFAULT) && Files.notExists(next)) createProfile(next);
        flushProfile();
        Path marker = profiles.resolve("active.txt");
        Path temporary = Files.createTempFile(profiles, ".active-", ".tmp");
        try {
            Files.writeString(temporary, id);
            replaceFile(temporary, marker);
        } finally {
            Files.deleteIfExists(temporary);
        }
        file = next;
        values = loaded;
        activeProfile = id;
    }

    Values values() { return values; }
    Values liveValues() { return values; }
    Values defaults() { return usingDefaultProfile() ? Values.defaults(defaultConflicts) : defaults; }
    boolean hasDefaultProfile() { return Files.isRegularFile(defaultFile); }
    boolean usingDefaultProfile() { return activeProfile.equals(ProfileLibrary.DEFAULT); }
    boolean defaultChangesPending() { return usingDefaultProfile() && defaultChangesPending; }
    void markDefaultChanged() { if (usingDefaultProfile()) defaultChangesPending = true; }
    void acknowledgeDefaultChanges() { defaultChangesPending = false; }

    private void updateLiveValues(Values updated) {
        if (usingDefaultProfile()) {
            if (!updated.equals(values)) markDefaultChanged();
            defaults = updated;
        }
        values = updated;
    }

    Path profileDirectory(boolean defaults) { return (defaults ? defaultFile : file).getParent(); }
    boolean initializeThirdParty() { return initializeThirdParty; }
    void initializedThirdParty() throws IOException {
        persist(values, ++nextWrite);
        initializeThirdParty = false;
    }
    private void loadProfileShortcuts() {
        if (!Files.isRegularFile(profileShortcutsFile)) return;
        try (Reader reader = Files.newBufferedReader(profileShortcutsFile)) {
            var properties = new Properties();
            properties.load(reader);
            profileShortcuts = properties;
        } catch (IOException | IllegalArgumentException failure) {
            ErbiumLog.warn("Could not load Erbium profile shortcuts", failure);
        }
    }

    Shortcut profileShortcut(String ref) {
        String stored = profileShortcuts.getProperty(ref);
        if (stored == null) return null;
        try {
            return Shortcut.parse(stored);
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    void saveProfileShortcut(String ref, Shortcut shortcut) throws IOException {
        if (shortcut == null && !profileShortcuts.containsKey(ref)) return;
        var updated = new Properties();
        updated.putAll(profileShortcuts);
        if (shortcut == null) updated.remove(ref);
        else updated.setProperty(ref, shortcut.toString());
        writeProperties(profileShortcutsFile, updated);
        profileShortcuts = updated;
    }

    boolean saveThirdParty() { return Boolean.parseBoolean(settings.getProperty("saveThirdParty", "true")); }

    void setSaveThirdParty(boolean value) throws IOException { saveSetting("saveThirdParty", value); }

    boolean rememberCategoryCollapse() {
        return Boolean.parseBoolean(settings.getProperty("rememberCategoryCollapse", "false"));
    }

    void setRememberCategoryCollapse(boolean value) throws IOException {
        saveSetting("rememberCategoryCollapse", value);
    }

    boolean categoryCollapsed(String id, boolean defaultValue) {
        return rememberCategoryCollapse()
            ? Boolean.parseBoolean(settings.getProperty("categoryCollapsed." + id, Boolean.toString(defaultValue)))
            : defaultValue;
    }

    void saveCategoryCollapsed(String id, boolean collapsed) throws IOException {
        if (rememberCategoryCollapse()) saveSetting("categoryCollapsed." + id, collapsed);
    }

    String selectedTheme() {
        return ErbiumThemes.normalizeId(settings.getProperty("selectedTheme", ErbiumThemes.defaultTheme().id()));
    }

    void setSelectedTheme(String id) throws IOException {
        String normalized = ErbiumThemes.normalizeId(id);
        saveSetting("selectedTheme", normalized == null || normalized.isBlank() ? ErbiumThemes.defaultTheme().id() : normalized);
    }

    boolean themeDecorations() {
        String stored = settings.getProperty("themeDecorations");
        if (stored != null) return Boolean.parseBoolean(stored);
        return Boolean.parseBoolean(settings.getProperty("christmasSnow", "true"));
    }

    void setThemeDecorations(boolean value) throws IOException {
        saveSetting("themeDecorations", value);
    }

    boolean tooltipShowBindings() {
        return Boolean.parseBoolean(settings.getProperty("tooltipShowBindings", "true"));
    }

    void setTooltipShowBindings(boolean value) throws IOException {
        saveSetting("tooltipShowBindings", value);
    }

    record SubBinding(Shortcut shortcut, Gesture gesture) {}

    String wheelIcon(String ref) {
        return ref == null ? "" : settings.getProperty("wheelIcon." + ref, "");
    }

    void setWheelIcon(String ref, String iconId) throws IOException {
        saveOptionalSetting("wheelIcon." + ref, iconId);
    }

    String wheelName(String ref) {
        return ref == null ? "" : settings.getProperty("wheelName." + ref, "");
    }

    void setWheelName(String ref, String name) throws IOException {
        saveOptionalSetting("wheelName." + ref, name == null ? "" : name.trim());
    }

    int wheelOrder(String ref) {
        if (ref == null) return Integer.MAX_VALUE;
        String raw = settings.getProperty("wheelOrder." + ref);
        if (raw == null || raw.isBlank()) return Integer.MAX_VALUE;
        try { return Integer.parseInt(raw.trim()); }
        catch (NumberFormatException ignored) { return Integer.MAX_VALUE; }
    }

    void setWheelOrder(String ref, int order) throws IOException {
        if (ref == null || ref.isBlank()) return;
        saveSetting("wheelOrder." + ref, Integer.toString(order));
    }

    int bindingDoubleMs(String ref) {
        return readOptionalTiming("doubleMs." + ref);
    }

    void setBindingDoubleMs(String ref, int ms) throws IOException {
        saveOptionalTiming("doubleMs." + ref, ms);
    }

    int bindingHoldMs(String ref) {
        return readOptionalTiming("holdMs." + ref);
    }

    void setBindingHoldMs(String ref, int ms) throws IOException {
        saveOptionalTiming("holdMs." + ref, ms);
    }

    private int readOptionalTiming(String key) {
        String raw = settings.getProperty(key);
        if (raw == null || raw.isBlank()) return -1;
        try {
            int val = Integer.parseInt(raw.trim());
            return val < 50 ? -1 : Math.min(2000, val);
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private void saveOptionalTiming(String key, int ms) throws IOException {
        if (ms < 50) saveOptionalSetting(key, "");
        else saveSetting(key, Integer.toString(Math.min(2000, ms)));
    }

    private void saveOptionalSetting(String key, String value) throws IOException {
        if (key == null || key.endsWith(".")) return;
        if (value == null || value.isBlank()) {
            if (!settings.containsKey(key)) return;
            var updated = new Properties();
            updated.putAll(settings);
            updated.remove(key);
            writeProperties(settingsFile, updated, SETTINGS_COMMENT);
            settings = updated;
        } else {
            saveSetting(key, value);
        }
    }

    List<SubBinding> subBindings(String ref) {
        if (ref == null || ref.isBlank()) return List.of();
        String prefix = "sub." + ref + ".";
        int count;
        try { count = Integer.parseInt(settings.getProperty(prefix + "count", "0")); }
        catch (NumberFormatException ignored) { return List.of(); }
        if (count <= 0) return List.of();
        List<SubBinding> list = new ArrayList<>(Math.min(count, 16));
        for (int i = 0; i < Math.min(count, 16); i++) {
            String rawKey = settings.getProperty(prefix + i + ".key", "");
            Shortcut sc = null;
            if (!rawKey.isBlank()) {
                try { sc = Shortcut.parse(rawKey); } catch (IllegalArgumentException ignored) {}
            }
            Gesture g = Gesture.SINGLE;
            String rawG = settings.getProperty(prefix + i + ".gesture", "SINGLE");
            try {
                Gesture parsed = Gesture.valueOf(rawG);
                if (!parsed.isWheel()) g = parsed;
            } catch (IllegalArgumentException ignored) {}
            list.add(new SubBinding(sc, g));
        }
        return List.copyOf(list);
    }

    void setSubBindings(String ref, List<SubBinding> subs) throws IOException {
        if (ref == null || ref.isBlank()) return;
        String prefix = "sub." + ref + ".";
        var updated = new Properties();
        updated.putAll(settings);
        updated.keySet().removeIf(k -> k instanceof String s && s.startsWith(prefix));
        if (subs != null && !subs.isEmpty()) {
            updated.setProperty(prefix + "count", Integer.toString(subs.size()));
            for (int i = 0; i < subs.size(); i++) {
                SubBinding sb = subs.get(i);
                updated.setProperty(prefix + i + ".key", sb.shortcut() == null ? "" : sb.shortcut().toString());
                Gesture g = sb.gesture() == null || sb.gesture().isWheel() ? Gesture.SINGLE : sb.gesture();
                updated.setProperty(prefix + i + ".gesture", g.name());
            }
        }
        writeProperties(settingsFile, updated, SETTINGS_COMMENT);
        settings = updated;
    }

    Map<String, List<SubBinding>> allSubBindings() {
        Map<String, List<SubBinding>> result = new LinkedHashMap<>();
        for (String name : settings.stringPropertyNames()) {
            if (name.startsWith("sub.") && name.endsWith(".count")) {
                String ref = name.substring("sub.".length(), name.length() - ".count".length());
                List<SubBinding> subs = subBindings(ref);
                if (!subs.isEmpty()) result.put(ref, subs);
            }
        }
        return result;
    }

    // [CHRISTMAS_1_4_0] START
    private static final String SETTINGS_COMMENT =
        "Erbium\n[Temporary 1.4.0+christmas] Christmas greeting marker (christmasGreetingShown) will be automatically removed in the next version update.";

    boolean christmasGreetingShown() {
        return Boolean.parseBoolean(settings.getProperty("christmasGreetingShown", "false"));
    }

    void setChristmasGreetingShown(boolean value) throws IOException {
        saveSetting("christmasGreetingShown", value);
    }
    // [CHRISTMAS_1_4_0] END

    private void saveSetting(String key, boolean value) throws IOException {
        saveSetting(key, Boolean.toString(value));
    }

    private void saveSetting(String key, String value) throws IOException {
        var updated = new Properties();
        updated.putAll(settings);
        updated.setProperty(key, value);
        writeProperties(settingsFile, updated, SETTINGS_COMMENT); // [CHRISTMAS_1_4_0]
        settings = updated;
    }

    void save(Values updated) throws IOException {
        persist(updated, ++nextWrite);
        updateLiveValues(updated);
    }

    void saveSettingsAsync(Values updated, java.util.function.Consumer<IOException> onFailure) {
        if (values.equals(updated)) return;
        long write = ++nextWrite;
        Path target = file;
        updateLiveValues(updated);
        SETTINGS_IO.execute(() -> {
            try {
                persist(updated, write, target);
            } catch (IOException e) {
                synchronized (writeLock) {
                    if (write < persistedWrite) return;
                }
                onFailure.accept(e);
            }
        });
    }

    private Properties encode(Values updated) {
        Properties properties = new Properties();
        properties.setProperty("schema", SCHEMA);
        var triggers = updated.conflicts().triggers();
        properties.setProperty("chordIntervalMs", Integer.toString(triggers.chordMs()));
        properties.setProperty("doubleClickIntervalMs", Integer.toString(triggers.doubleMs()));
        properties.setProperty("preferLongerChords", Boolean.toString(triggers.preferLonger()));
        properties.setProperty("strictChordOrder", Boolean.toString(triggers.strictOrder()));
        properties.setProperty("showTriggerHints", Boolean.toString(triggers.showHints()));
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
        return properties;
    }

    private void persist(Values updated, long write) throws IOException { persist(updated, write, file); }

    private void persist(Values updated, long write, Path target) throws IOException {
        Properties properties = encode(updated);
        synchronized (writeLock) {
            if (write < persistedWrite) return;
            writeProperties(target, properties);
            persistedWrite = write;
        }
    }

    static void writeProperties(Path file, Properties properties) throws IOException {
        writeProperties(file, properties, "Erbium");
    }

    // [CHRISTMAS_1_4_0] START
    static void writeProperties(Path file, Properties properties, String comment) throws IOException {
        Files.createDirectories(file.getParent());
        Path candidate = Files.createTempFile(file.getParent(), ".erbium-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(candidate)) { properties.store(writer, comment); }
            replaceFile(candidate, file);
        } finally {
            Files.deleteIfExists(candidate);
        }
    }
    // [CHRISTMAS_1_4_0] END

    static void replaceFile(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static int readInterval(String value, int fallback) {
        try { return Math.max(50, Math.min(2000, Integer.parseInt(value))); }
        catch (NumberFormatException e) { return fallback; }
    }

    private static int readHoldMs(String value) {
        try { return Math.max(50, Math.min(2000, Integer.parseInt(value))); }
        catch (NumberFormatException e) { return 400; }
    }

    private Path prepareConfig(Path folder, Path older) {
        Path legacy = folder.resolve("erbium.properties");
        if (!Files.isRegularFile(legacy)) legacy = older;
        try {
            Files.createDirectories(folder.resolve("servers"));
            Files.createDirectories(file.getParent());
            if (Files.notExists(file) && Files.isRegularFile(legacy)) Files.move(legacy, file);
            if (Files.isRegularFile(settingsFile)) {
                try (Reader reader = Files.newBufferedReader(settingsFile)) {
                    var properties = new Properties();
                    properties.load(reader);
                    String storedTheme = properties.getProperty("selectedTheme");
                    String normalizedTheme = ErbiumThemes.normalizeId(storedTheme);
                    if (storedTheme != null && !storedTheme.equals(normalizedTheme)) {
                        properties.setProperty("selectedTheme", normalizedTheme);
                        writeProperties(settingsFile, properties, SETTINGS_COMMENT);
                    }
                    settings = properties;
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            ErbiumLog.warn("Could not prepare the Erbium profile directory", e);
        }
        return Files.notExists(file) && Files.isRegularFile(legacy) ? legacy : file;
    }

    private Values load(Path source) {
        if (!Files.exists(source)) return Values.defaults(defaultConflicts);
        try {
            return read(source);
        } catch (IOException | RuntimeException e) {
            ErbiumLog.warn("Could not load " + source + "; using defaults", e);
            return Values.defaults(defaultConflicts);
        }
    }
    private Values read(Path source) throws IOException {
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
            String manager = properties.getProperty("manager", DEFAULT_MANAGER == null ? "" : DEFAULT_MANAGER.toString());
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
                properties.getProperty("conflicts.separator", ConflictOptions.DEFAULT_SEPARATOR),
                new TriggerOptions(readInterval(properties.getProperty("chordIntervalMs"), 80),
                    readInterval(properties.getProperty("doubleClickIntervalMs"), 250),
                    Boolean.parseBoolean(properties.getProperty("preferLongerChords", "false")),
                    Boolean.parseBoolean(properties.getProperty("strictChordOrder", "false")),
                    Boolean.parseBoolean(properties.getProperty("showTriggerHints", "true"))));
            return new Values(manager.isEmpty() ? null : Shortcut.parse(manager), users, overrides, gestures, conflicts);
        }
    }

}
