// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.client.themes.ErbiumThemes;
import io.github.zct_studio.erbium.core.Action;
import io.github.zct_studio.erbium.core.BindingConflict;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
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

    record SubBinding(Shortcut shortcut, Gesture gesture) {}

    record BindingExtras(
        Map<String, List<SubBinding>> subBindings,
        Map<String, String> wheelIcons,
        Map<String, String> wheelNames,
        Map<String, Integer> wheelOrders,
        Map<String, Integer> doubleMs,
        Map<String, Integer> holdMs,
        Set<String> nativeCategories
    ) {
        static final BindingExtras EMPTY = new BindingExtras(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Set.of());

        BindingExtras withNativeCategories(Set<String> categories) {
            return new BindingExtras(subBindings, wheelIcons, wheelNames, wheelOrders, doubleMs, holdMs, categories);
        }

        BindingExtras {
            nativeCategories = Set.copyOf(nativeCategories);
            Map<String, List<SubBinding>> copiedSubs = new LinkedHashMap<>();
            if (subBindings != null) {
                subBindings.forEach((k, v) -> {
                    if (k != null && !k.isBlank() && v != null && !v.isEmpty()) copiedSubs.put(k, List.copyOf(v));
                });
            }
            subBindings = Map.copyOf(copiedSubs);
            wheelIcons = wheelIcons == null ? Map.of() : Map.copyOf(wheelIcons);
            wheelNames = wheelNames == null ? Map.of() : Map.copyOf(wheelNames);
            wheelOrders = wheelOrders == null ? Map.of() : Map.copyOf(wheelOrders);
            doubleMs = doubleMs == null ? Map.of() : Map.copyOf(doubleMs);
            holdMs = holdMs == null ? Map.of() : Map.copyOf(holdMs);
        }

        boolean isEmpty() {
            return subBindings.isEmpty() && wheelIcons.isEmpty() && wheelNames.isEmpty()
                && wheelOrders.isEmpty() && doubleMs.isEmpty() && holdMs.isEmpty() && nativeCategories.isEmpty();
        }

        BindingExtras withSubBindings(String ref, List<SubBinding> subs) {
            var next = new LinkedHashMap<>(subBindings);
            if (subs == null || subs.isEmpty()) next.remove(ref);
            else next.put(ref, List.copyOf(subs));
            return new BindingExtras(next, wheelIcons, wheelNames, wheelOrders, doubleMs, holdMs, nativeCategories);
        }

        BindingExtras withWheelIcon(String ref, String icon) {
            var next = new LinkedHashMap<>(wheelIcons);
            if (icon == null || icon.isBlank()) next.remove(ref);
            else next.put(ref, icon.trim());
            return new BindingExtras(subBindings, next, wheelNames, wheelOrders, doubleMs, holdMs, nativeCategories);
        }

        BindingExtras withWheelName(String ref, String name) {
            var next = new LinkedHashMap<>(wheelNames);
            if (name == null || name.isBlank()) next.remove(ref);
            else next.put(ref, name.trim());
            return new BindingExtras(subBindings, wheelIcons, next, wheelOrders, doubleMs, holdMs, nativeCategories);
        }

        BindingExtras withWheelOrder(String ref, int order) {
            var next = new LinkedHashMap<>(wheelOrders);
            next.put(ref, order);
            return new BindingExtras(subBindings, wheelIcons, wheelNames, next, doubleMs, holdMs, nativeCategories);
        }

        BindingExtras withDoubleMs(String ref, int ms) {
            var next = new LinkedHashMap<>(doubleMs);
            if (ms < 50) next.remove(ref);
            else next.put(ref, Math.min(2000, ms));
            return new BindingExtras(subBindings, wheelIcons, wheelNames, wheelOrders, next, holdMs, nativeCategories);
        }

        BindingExtras withHoldMs(List<String> refs, int ms) {
            var next = new LinkedHashMap<>(holdMs);
            for (String ref : refs) {
                if (ms < 50) next.remove(ref);
                else next.put(ref, Math.min(2000, ms));
            }
            return new BindingExtras(subBindings, wheelIcons, wheelNames, wheelOrders, doubleMs, next, nativeCategories);
        }

        BindingExtras without(String ref) {
            var nextSubs = new LinkedHashMap<>(subBindings); nextSubs.remove(ref);
            var nextIcons = new LinkedHashMap<>(wheelIcons); nextIcons.remove(ref);
            var nextNames = new LinkedHashMap<>(wheelNames); nextNames.remove(ref);
            var nextOrders = new LinkedHashMap<>(wheelOrders); nextOrders.remove(ref);
            var nextDouble = new LinkedHashMap<>(doubleMs); nextDouble.remove(ref);
            var nextHold = new LinkedHashMap<>(holdMs); nextHold.remove(ref);
            return new BindingExtras(nextSubs, nextIcons, nextNames, nextOrders, nextDouble, nextHold, nativeCategories);
        }

        BindingExtras restore(String ref, BindingExtras defaults) {
            BindingExtras base = defaults == null ? EMPTY : defaults;
            var nextSubs = new LinkedHashMap<>(subBindings);
            if (base.subBindings().containsKey(ref)) nextSubs.put(ref, base.subBindings().get(ref)); else nextSubs.remove(ref);
            var nextIcons = new LinkedHashMap<>(wheelIcons);
            if (base.wheelIcons().containsKey(ref)) nextIcons.put(ref, base.wheelIcons().get(ref)); else nextIcons.remove(ref);
            var nextNames = new LinkedHashMap<>(wheelNames);
            if (base.wheelNames().containsKey(ref)) nextNames.put(ref, base.wheelNames().get(ref)); else nextNames.remove(ref);
            var nextOrders = new LinkedHashMap<>(wheelOrders);
            if (base.wheelOrders().containsKey(ref)) nextOrders.put(ref, base.wheelOrders().get(ref)); else nextOrders.remove(ref);
            var nextDouble = new LinkedHashMap<>(doubleMs);
            if (base.doubleMs().containsKey(ref)) nextDouble.put(ref, base.doubleMs().get(ref)); else nextDouble.remove(ref);
            var nextHold = new LinkedHashMap<>(holdMs);
            if (base.holdMs().containsKey(ref)) nextHold.put(ref, base.holdMs().get(ref)); else nextHold.remove(ref);
            return new BindingExtras(nextSubs, nextIcons, nextNames, nextOrders, nextDouble, nextHold, nativeCategories);
        }

        boolean differsFor(String ref, BindingExtras defaults) {
            BindingExtras base = defaults == null ? EMPTY : defaults;
            return !subBindings.getOrDefault(ref, List.of()).equals(base.subBindings().getOrDefault(ref, List.of()))
                || differsAdvancedFor(ref, base);
        }

        boolean differsAdvancedFor(String ref, BindingExtras defaults) {
            BindingExtras base = defaults == null ? EMPTY : defaults;
            return !wheelIcons.getOrDefault(ref, "").equals(base.wheelIcons().getOrDefault(ref, ""))
                || !wheelNames.getOrDefault(ref, "").equals(base.wheelNames().getOrDefault(ref, ""))
                || !doubleMs.getOrDefault(ref, -1).equals(base.doubleMs().getOrDefault(ref, -1))
                || !holdMs.getOrDefault(ref, -1).equals(base.holdMs().getOrDefault(ref, -1));
        }

        BindingExtras restoreAdvanced(String ref, BindingExtras defaults) {
            BindingExtras base = defaults == null ? EMPTY : defaults;
            var nextIcons = new LinkedHashMap<>(wheelIcons);
            if (base.wheelIcons().containsKey(ref)) nextIcons.put(ref, base.wheelIcons().get(ref)); else nextIcons.remove(ref);
            var nextNames = new LinkedHashMap<>(wheelNames);
            if (base.wheelNames().containsKey(ref)) nextNames.put(ref, base.wheelNames().get(ref)); else nextNames.remove(ref);
            var nextDouble = new LinkedHashMap<>(doubleMs);
            if (base.doubleMs().containsKey(ref)) nextDouble.put(ref, base.doubleMs().get(ref)); else nextDouble.remove(ref);
            var nextHold = new LinkedHashMap<>(holdMs);
            if (base.holdMs().containsKey(ref)) nextHold.put(ref, base.holdMs().get(ref)); else nextHold.remove(ref);
            return new BindingExtras(subBindings, nextIcons, nextNames, wheelOrders, nextDouble, nextHold, nativeCategories);
        }

        BindingExtras mergeDefaults(BindingExtras legacy) {
            if (legacy == null || legacy.isEmpty()) return this;
            var nextSubs = new LinkedHashMap<>(legacy.subBindings()); nextSubs.putAll(subBindings);
            var nextIcons = new LinkedHashMap<>(legacy.wheelIcons()); nextIcons.putAll(wheelIcons);
            var nextNames = new LinkedHashMap<>(legacy.wheelNames()); nextNames.putAll(wheelNames);
            var nextOrders = new LinkedHashMap<>(legacy.wheelOrders()); nextOrders.putAll(wheelOrders);
            var nextDouble = new LinkedHashMap<>(legacy.doubleMs()); nextDouble.putAll(doubleMs);
            var nextHold = new LinkedHashMap<>(legacy.holdMs()); nextHold.putAll(holdMs);
            return new BindingExtras(nextSubs, nextIcons, nextNames, nextOrders, nextDouble, nextHold, nativeCategories);
        }
    }

    record Values(Shortcut manager, List<UserBinding> users, Map<String, String> overrides,
                  Map<String, Gesture> gestures, ConflictOptions conflicts, BindingExtras extras) {
        Values {
            users = List.copyOf(users);
            overrides = Map.copyOf(overrides);
            gestures = Map.copyOf(gestures);
            extras = extras == null ? BindingExtras.EMPTY : extras;
        }
        Values withExtras(BindingExtras next) {
            return new Values(manager, users, overrides, gestures, conflicts, next);
        }
        static Values defaults(ConflictOptions conflicts) {
            return new Values(DEFAULT_MANAGER, List.of(), Map.of(), Map.of(), conflicts, BindingExtras.EMPTY);
        }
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
        migrateLegacyExtrasFromSettings();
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

    void resetProfileToBuiltInDefaults(String id) throws IOException {
        Values builtIn = Values.defaults(defaultConflicts);
        if (id.equals(activeProfile)) save(builtIn);
        else writeProperties(profileFile(id), encode(builtIn));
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

    boolean builtInProfileInWheel(String id, boolean defaultValue) {
        String stored = profileShortcuts.getProperty("inWheel." + id);
        return stored == null ? defaultValue : Boolean.parseBoolean(stored);
    }

    void setBuiltInProfileInWheel(String id, boolean value) throws IOException {
        var updated = new Properties();
        updated.putAll(profileShortcuts);
        updated.setProperty("inWheel." + id, Boolean.toString(value));
        writeProperties(profileShortcutsFile, updated);
        profileShortcuts = updated;
    }

    String profileWheelShortTarget() {
        String stored = profileShortcuts.getProperty("wheel.shortTarget", "");
        return stored == null ? "" : stored.trim();
    }

    void setProfileWheelShortTarget(String profileId) throws IOException {
        String clean = profileId == null ? "" : profileId.trim();
        var updated = new Properties();
        updated.putAll(profileShortcuts);
        updated.remove("wheel.shortAction");
        if (clean.isEmpty()) updated.remove("wheel.shortTarget");
        else updated.setProperty("wheel.shortTarget", clean);
        writeProperties(profileShortcutsFile, updated);
        profileShortcuts = updated;
    }

    List<String> profileOrder() {
        String stored = profileShortcuts.getProperty("profile.order", "");
        if (stored == null || stored.isBlank()) return List.of();
        List<String> ids = new ArrayList<>();
        for (String part : stored.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty() && !ids.contains(trimmed)) ids.add(trimmed);
        }
        return List.copyOf(ids);
    }

    void saveProfileOrder(List<String> ids) throws IOException {
        var updated = new Properties();
        updated.putAll(profileShortcuts);
        if (ids == null || ids.isEmpty()) updated.remove("profile.order");
        else updated.setProperty("profile.order", String.join(",", ids));
        writeProperties(profileShortcutsFile, updated);
        profileShortcuts = updated;
    }

    int profileWheelHoldMs() {
        String stored = profileShortcuts.getProperty("wheel.holdMs");
        if (stored == null) return -1;
        try {
            int ms = Integer.parseInt(stored.trim());
            return ms > 0 ? ms : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    void setProfileWheelHoldMs(int ms) throws IOException {
        var updated = new Properties();
        updated.putAll(profileShortcuts);
        if (ms <= 0) updated.remove("wheel.holdMs");
        else updated.setProperty("wheel.holdMs", Integer.toString(ms));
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

    enum SidebarIcons { HIDDEN, AUTO, LINKS, ALL }

    SidebarIcons sidebarIcons() {
        try {
            return SidebarIcons.valueOf(settings.getProperty("sidebarIcons", SidebarIcons.LINKS.name()));
        } catch (IllegalArgumentException invalid) {
            return SidebarIcons.LINKS;
        }
    }

    void setSidebarIcons(SidebarIcons mode) throws IOException {
        saveSetting("sidebarIcons", mode.name());
    }

    boolean thickScrollbars() {
        return Boolean.parseBoolean(settings.getProperty("thickScrollbars", "false"));
    }

    void setThickScrollbars(boolean value) throws IOException {
        saveSetting("thickScrollbars", value);
    }

    boolean autoHideScrollbars() {
        return Boolean.parseBoolean(settings.getProperty("autoHideScrollbars", "true"));
    }

    void setAutoHideScrollbars(boolean value) throws IOException {
        saveSetting("autoHideScrollbars", value);
    }

    List<String> themeOrder() {
        String stored = settings.getProperty("themeOrder", "");
        if (stored == null || stored.isBlank()) return List.of();
        List<String> ids = new ArrayList<>();
        for (String part : stored.split(",")) {
            String trimmed = ErbiumThemes.normalizeId(part.trim());
            if (trimmed != null && !trimmed.isEmpty() && !ids.contains(trimmed)) ids.add(trimmed);
        }
        return List.copyOf(ids);
    }

    void saveThemeOrder(List<String> ids) throws IOException {
        saveSetting("themeOrder", ids == null || ids.isEmpty() ? "" : String.join(",", ids));
    }

    boolean themeEffectEnabled(String themeId, String effectKey) {
        if (themeId == null || effectKey == null) return true;
        return Boolean.parseBoolean(settings.getProperty("themeEffect." + themeId + "." + effectKey, "true"));
    }

    void setThemeEffectEnabled(String themeId, String effectKey, boolean value) throws IOException {
        if (themeId == null || effectKey == null) return;
        saveSetting("themeEffect." + themeId + "." + effectKey, value);
    }

    io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig seasonsConfig() {
        boolean customTime = Boolean.parseBoolean(settings.getProperty("seasons.customTime", "false"));
        io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Season season =
            io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Season.SPRING;
        try {
            season = io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Season.valueOf(
                settings.getProperty("seasons.season", "SPRING"));
        } catch (IllegalArgumentException ignored) {}
        int hour = 12;
        try {
            hour = Integer.parseInt(settings.getProperty("seasons.hour", "12").trim());
        } catch (NumberFormatException ignored) {}
        int minute = 0;
        try {
            minute = Integer.parseInt(settings.getProperty("seasons.minute", "0").trim());
        } catch (NumberFormatException ignored) {}
        io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Hemisphere hemisphere =
            io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Hemisphere.AUTO;
        try {
            hemisphere = io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.Hemisphere.valueOf(
                settings.getProperty("seasons.hemisphere", "AUTO"));
        } catch (IllegalArgumentException ignored) {}
        boolean festivalEnabled = Boolean.parseBoolean(settings.getProperty("seasons.festival", "true"));
        String customFestival = settings.getProperty("seasons.festivalId", "");
        return new io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig(
            customTime, season, hour, minute, hemisphere, festivalEnabled, customFestival
        ).normalized();
    }

    void saveSeasonsConfig(io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig cfg) throws IOException {
        var norm = cfg == null
            ? io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig.DEFAULT
            : cfg.normalized();
        var updated = new Properties();
        updated.putAll(settings);
        updated.setProperty("seasons.customTime", Boolean.toString(norm.customTime()));
        updated.setProperty("seasons.season", norm.season().name());
        updated.setProperty("seasons.hour", Integer.toString(norm.hour()));
        updated.setProperty("seasons.minute", Integer.toString(norm.minute()));
        updated.setProperty("seasons.hemisphere", norm.hemisphere().name());
        updated.setProperty("seasons.festival", Boolean.toString(norm.festivalEnabled()));
        updated.setProperty("seasons.festivalId", norm.customFestival());
        writeProperties(settingsFile, updated);
        settings = updated;
    }

    boolean tooltipShowBindings() {
        return Boolean.parseBoolean(settings.getProperty("tooltipShowBindings", "true"));
    }

    void setTooltipShowBindings(boolean value) throws IOException {
        saveSetting("tooltipShowBindings", value);
    }

    String wheelIcon(String ref) {
        return ref == null ? "" : values.extras().wheelIcons().getOrDefault(ref, "");
    }

    void setWheelIcon(String ref, String iconId) throws IOException {
        if (ref == null || ref.isBlank()) return;
        save(values.withExtras(values.extras().withWheelIcon(ref, iconId)));
    }

    String wheelName(String ref) {
        return ref == null ? "" : values.extras().wheelNames().getOrDefault(ref, "");
    }

    void setWheelName(String ref, String name) throws IOException {
        if (ref == null || ref.isBlank()) return;
        save(values.withExtras(values.extras().withWheelName(ref, name)));
    }

    int wheelOrder(String ref) {
        if (ref == null) return Integer.MAX_VALUE;
        return values.extras().wheelOrders().getOrDefault(ref, Integer.MAX_VALUE);
    }

    void setWheelOrder(String ref, int order) throws IOException {
        if (ref == null || ref.isBlank()) return;
        save(values.withExtras(values.extras().withWheelOrder(ref, order)));
    }

    int bindingDoubleMs(String ref) {
        if (ref == null) return -1;
        return values.extras().doubleMs().getOrDefault(ref, -1);
    }

    void setBindingDoubleMs(String ref, int ms) throws IOException {
        if (ref == null || ref.isBlank()) return;
        save(values.withExtras(values.extras().withDoubleMs(ref, ms)));
    }

    int bindingHoldMs(String ref) {
        if (ref == null) return -1;
        return values.extras().holdMs().getOrDefault(ref, -1);
    }

    void setBindingHoldMs(String ref, int ms) throws IOException {
        if (ref == null || ref.isBlank()) return;
        save(values.withExtras(values.extras().withHoldMs(List.of(ref), ms)));
    }

    List<SubBinding> subBindings(String ref) {
        if (ref == null || ref.isBlank()) return List.of();
        return values.extras().subBindings().getOrDefault(ref, List.of());
    }

    void setSubBindings(String ref, List<SubBinding> subs) throws IOException {
        if (ref == null || ref.isBlank()) return;
        List<SubBinding> cleaned = subs == null ? List.of() : subs.stream()
            .map(sb -> new SubBinding(sb.shortcut(), sb.gesture() == null || sb.gesture().isWheel() ? Gesture.SINGLE : sb.gesture()))
            .toList();
        save(values.withExtras(values.extras().withSubBindings(ref, cleaned)));
    }

    Map<String, List<SubBinding>> allSubBindings() {
        return values.extras().subBindings();
    }

    private void migrateLegacyExtrasFromSettings() {
        BindingExtras legacy = readExtras(settings);
        if (legacy.isEmpty()) return;
        try {
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return;
                read(file);
            }
            try (var directories = Files.newDirectoryStream(profiles)) {
                for (Path directory : directories) {
                    if (!isSelectableProfile(directory.getFileName().toString())
                            || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) continue;
                    Path target = directory.resolve(ProfileLibrary.MAIN);
                    if (target.equals(file) || !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) continue;
                    migrateProfileExtras(target, legacy);
                }
            }
            save(values.withExtras(values.extras().mergeDefaults(legacy)));
            var cleaned = new Properties();
            cleaned.putAll(settings);
            cleaned.keySet().removeIf(k -> k instanceof String s && isExtraPropertyKey(s));
            writeProperties(settingsFile, cleaned);
            settings = cleaned;
        } catch (IOException | IllegalArgumentException | DirectoryIteratorException e) {
            ErbiumLog.warn("Could not migrate per-binding settings into Erbium profiles", e);
        }
    }

    private void migrateProfileExtras(Path target, BindingExtras legacy) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(target)) {
            properties.load(reader);
        }
        BindingExtras current = readExtras(properties);
        BindingExtras merged = current.mergeDefaults(legacy);
        if (!merged.equals(current)) {
            encodeExtras(properties, merged);
            writeProperties(target, properties);
        }
        if (target.equals(defaultFile)) defaults = defaults.withExtras(merged);
    }

    private static boolean isExtraPropertyKey(String key) {
        return key.startsWith("sub.")
            || key.startsWith("wheelIcon.")
            || key.startsWith("wheelName.")
            || key.startsWith("wheelOrder.")
            || key.startsWith("doubleMs.")
            || key.startsWith("holdMs.");
    }

    private static BindingExtras readExtras(Properties properties) {
        Map<String, List<SubBinding>> subs = new LinkedHashMap<>();
        Map<String, String> icons = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, Integer> orders = new LinkedHashMap<>();
        Map<String, Integer> doubles = new LinkedHashMap<>();
        Map<String, Integer> holds = new LinkedHashMap<>();
        for (String key : properties.stringPropertyNames()) {
            if (key.startsWith("sub.") && key.endsWith(".count")) {
                String ref = key.substring("sub.".length(), key.length() - ".count".length());
                if (ref.isBlank()) continue;
                int count;
                try { count = Integer.parseInt(properties.getProperty(key, "0").trim()); }
                catch (NumberFormatException ignored) { continue; }
                if (count <= 0) continue;
                String prefix = "sub." + ref + ".";
                List<SubBinding> list = new ArrayList<>(Math.min(count, 16));
                for (int i = 0; i < Math.min(count, 16); i++) {
                    String rawKey = properties.getProperty(prefix + i + ".key", "");
                    Shortcut sc = null;
                    if (!rawKey.isBlank()) {
                        try { sc = Shortcut.parse(rawKey); } catch (IllegalArgumentException ignored) {}
                    }
                    Gesture g = Gesture.SINGLE;
                    String rawG = properties.getProperty(prefix + i + ".gesture", "SINGLE");
                    try {
                        Gesture parsed = Gesture.valueOf(rawG);
                        if (!parsed.isWheel()) g = parsed;
                    } catch (IllegalArgumentException ignored) {}
                    list.add(new SubBinding(sc, g));
                }
                if (!list.isEmpty()) subs.put(ref, list);
            } else if (key.startsWith("wheelIcon.")) {
                String ref = key.substring("wheelIcon.".length());
                String val = properties.getProperty(key, "").trim();
                if (!ref.isBlank() && !val.isEmpty()) icons.put(ref, val);
            } else if (key.startsWith("wheelName.")) {
                String ref = key.substring("wheelName.".length());
                String val = properties.getProperty(key, "").trim();
                if (!ref.isBlank() && !val.isEmpty()) names.put(ref, val);
            } else if (key.startsWith("wheelOrder.")) {
                String ref = key.substring("wheelOrder.".length());
                String raw = properties.getProperty(key);
                if (!ref.isBlank() && raw != null && !raw.isBlank()) {
                    try { orders.put(ref, Integer.parseInt(raw.trim())); } catch (NumberFormatException ignored) {}
                }
            } else if (key.startsWith("doubleMs.")) {
                String ref = key.substring("doubleMs.".length());
                int val = readOptionalTimingValue(properties.getProperty(key));
                if (!ref.isBlank() && val >= 50) doubles.put(ref, val);
            } else if (key.startsWith("holdMs.")) {
                String ref = key.substring("holdMs.".length());
                int val = readOptionalTimingValue(properties.getProperty(key));
                if (!ref.isBlank() && val >= 50) holds.put(ref, val);
            }
        }
        Set<String> nativeCategories = new java.util.LinkedHashSet<>();
        for (String key : properties.stringPropertyNames()) {
            if (key.startsWith("nativeCategory.") && Boolean.parseBoolean(properties.getProperty(key))) {
                nativeCategories.add(key.substring("nativeCategory.".length()));
            }
        }
        return new BindingExtras(subs, icons, names, orders, doubles, holds, nativeCategories);
    }

    private static int readOptionalTimingValue(String raw) {
        if (raw == null || raw.isBlank()) return -1;
        try {
            int val = Integer.parseInt(raw.trim());
            return val < 50 ? -1 : Math.min(2000, val);
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static void encodeExtras(Properties properties, BindingExtras extras) {
        if (extras == null || extras.isEmpty()) return;
        extras.nativeCategories().forEach(id -> properties.setProperty("nativeCategory." + id, "true"));
        extras.subBindings().forEach((ref, list) -> {
            if (list.isEmpty()) return;
            String prefix = "sub." + ref + ".";
            properties.setProperty(prefix + "count", Integer.toString(list.size()));
            for (int i = 0; i < list.size(); i++) {
                SubBinding sb = list.get(i);
                properties.setProperty(prefix + i + ".key", sb.shortcut() == null ? "" : sb.shortcut().toString());
                Gesture g = sb.gesture() == null || sb.gesture().isWheel() ? Gesture.SINGLE : sb.gesture();
                properties.setProperty(prefix + i + ".gesture", g.name());
            }
        });
        extras.wheelIcons().forEach((ref, icon) -> properties.setProperty("wheelIcon." + ref, icon));
        extras.wheelNames().forEach((ref, name) -> properties.setProperty("wheelName." + ref, name));
        extras.wheelOrders().forEach((ref, order) -> properties.setProperty("wheelOrder." + ref, Integer.toString(order)));
        extras.doubleMs().forEach((ref, ms) -> properties.setProperty("doubleMs." + ref, Integer.toString(ms)));
        extras.holdMs().forEach((ref, ms) -> properties.setProperty("holdMs." + ref, Integer.toString(ms)));
    }

    private void saveSetting(String key, boolean value) throws IOException {
        saveSetting(key, Boolean.toString(value));
    }

    private void saveSetting(String key, String value) throws IOException {
        var updated = new Properties();
        updated.putAll(settings);
        updated.setProperty(key, value);
        writeProperties(settingsFile, updated);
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
        encodeExtras(properties, updated.extras());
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
        Files.createDirectories(file.getParent());
        Path candidate = Files.createTempFile(file.getParent(), ".erbium-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(candidate)) { properties.store(writer, "Erbium"); }
            replaceFile(candidate, file);
        } finally {
            Files.deleteIfExists(candidate);
        }
    }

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
                    boolean changed = properties.remove("christmasGreetingShown") != null;
                    String storedTheme = properties.getProperty("selectedTheme");
                    String normalizedTheme = ErbiumThemes.normalizeId(storedTheme);
                    if (storedTheme != null && !storedTheme.equals(normalizedTheme)) {
                        properties.setProperty("selectedTheme", normalizedTheme);
                        changed = true;
                    }
                    if (changed) writeProperties(settingsFile, properties);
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
            BindingExtras extras = readExtras(properties);
            return new Values(manager.isEmpty() ? null : Shortcut.parse(manager), users, overrides, gestures, conflicts, extras);
        }
    }

}
