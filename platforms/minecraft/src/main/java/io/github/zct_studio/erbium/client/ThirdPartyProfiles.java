// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.compats.emi.EmiKeys;
import io.github.zct_studio.erbium.compats.ipn.IpnKeys;
import io.github.zct_studio.erbium.compats.kuma.KumaKeys;
import io.github.zct_studio.erbium.compats.malilib.MaLiLibKeys;
import io.github.zct_studio.erbium.compats.rei.ReiKeys;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import io.github.zct_studio.erbium.core.ErbiumLog;

final class ThirdPartyProfiles {
    private record Binding(String category, String value, String settings, String alternatives, String toggle) {
        Binding withShortcut(Shortcut shortcut) { return new Binding(category, encode(shortcut), settings, alternatives, toggle); }
        Binding withSettings(String value) { return new Binding(category, this.value, value, alternatives, toggle); }
        Binding withAlternatives(String value) { return new Binding(category, this.value, settings, value, toggle); }
        Binding withToggle(boolean value) { return new Binding(category, this.value, settings, alternatives, Boolean.toString(value)); }
        Shortcut shortcut() { return value.isEmpty() ? null : Shortcut.parse(value); }
    }

    private final ClientConfig config;
    private Map<String, Binding> defaults;

    ThirdPartyProfiles(ClientConfig config) {
        this.config = config;
        try {
            defaults = read(config.profileDirectory(true));
        } catch (IOException | IllegalArgumentException e) {
            ErbiumLog.warn("Could not read the Erbium third-party default profile", e);
            defaults = Map.of();
        }
    }

    static boolean handles(ClientErbium.Row row) {
        return row.isExternalLibrary() || row.kuma() != null || row.vanilla() != null && KumaKeys.isManaged(row.vanilla());
    }

    private Map<String, Binding> resetValues() {
        return config.usingDefaultProfile() ? Map.of() : defaults;
    }

    List<EmiKeys.Entry> emiEntries() {
        var entries = EmiKeys.entries();
        if (resetValues().isEmpty()) return entries;
        var result = new ArrayList<EmiKeys.Entry>();
        for (var entry : entries) {
            String ref = emiPrimary(entry.ref());
            if (!entry.ref().equals(ref)) continue;
            var standard = emiDefaults(ref);
            var effective = EmiKeys.profileBindings(ref, false);
            for (int i = 0; i < effective.size(); i++) {
                result.add(new EmiKeys.Entry(ref.substring(0, ref.length() - 1) + i,
                    i == 0 ? entry.name() : entry.name() + " (" + (i + 1) + ")", effective.get(i),
                    i < standard.size() ? standard.get(i) : null, entry.context()));
            }
        }
        return result;
    }

    private static String emiPrimary(String ref) { return ref.substring(0, ref.lastIndexOf(':') + 1) + "0"; }

    private List<Shortcut> emiDefaults(String ref) {
        Binding binding = resetValues().get(ref);
        if (binding == null) return EmiKeys.profileBindings(ref, true);
        return decodeEmi(binding);
    }

    private static List<Shortcut> decodeEmi(Binding binding) {
        var keys = new ArrayList<Shortcut>();
        keys.add(binding.shortcut());
        if (!binding.alternatives().isEmpty()) {
            for (String key : binding.alternatives().split("[|]", -1)) keys.add(key.equals("-") ? null : Shortcut.parse(key));
        }
        return keys;
    }

    void changeEmiSlot(ClientErbium.Row row, boolean add) throws IOException {
        String ref = emiPrimary(row.ref());
        var values = new ArrayList<>(EmiKeys.profileBindings(ref, false));
        if (add) values.add(null);
        else {
            int index = Integer.parseInt(row.ref().substring(row.ref().lastIndexOf(':') + 1));
            if (index <= 0 || index >= values.size()) return;
            values.remove(index);
        }
        saveEmi(row, ref, values);
    }

    private void saveEmi(ClientErbium.Row row, String ref, List<Shortcut> values) throws IOException {
        EmiKeys.applyProfileBindings(ref, values);
        var data = new Binding(row.category(), encode(values.get(0)), "",
            String.join("|", values.subList(1, values.size()).stream()
                .map(key -> key == null ? "-" : encode(key)).toList()), "");
        remember(ref, data);
    }

    ClientErbium.Row display(ClientErbium.Row row) {
        if (!handles(row) || row.ref().startsWith("emi:")) return row;
        Binding value = resetValues().get(row.ref());
        if (value == null) return row;
        return new ClientErbium.Row(row.ref(), row.name(), row.category(), row.shortcut(), value.shortcut(),
            row.user(), row.vanilla(), row.gesture(), row.defaultGesture(), row.malilib(), row.rei(), row.kuma(), row.remoteContext());
    }

    boolean differs(ClientErbium.Row row) {
        if (row.ref().startsWith("emi:")) {
            String ref = emiPrimary(row.ref());
            if (row.ref().equals(ref)) {
                try {
                    return !EmiKeys.profileBindings(ref, false).equals(emiDefaults(ref));
                } catch (RuntimeException ignored) {
                }
            }
        }
        if (row.ref().startsWith("ipn:")) {
            try {
                var adv = ipnSettings(row);
                if (!adv.values().equals(adv.defaults())) return true;
                Binding base = resetValues().get(row.ref());
                List<Shortcut> baseAlts = base == null ? List.of() : decodeAlternatives(base.alternatives());
                if (!adv.alternatives().equals(baseAlts)) return true;
            } catch (RuntimeException ignored) {
            }
        }
        if (row.malilib() != null && resetValues().containsKey(row.ref())) {
            Binding base = resetValues().get(row.ref());
            if (!Objects.equals(row.shortcut(), row.defaults())) return true;
            if (!base.settings().isEmpty() && !encodeMaLiLib(row.malilib().settings()).equals(base.settings())) return true;
            if (row.malilib().hasToggle() && !base.toggle().isEmpty()
                && row.malilib().toggled() != Boolean.parseBoolean(base.toggle())) return true;
            return false;
        }
        return resetValues().containsKey(row.ref())
            ? !Objects.equals(row.shortcut(), row.defaults()) : row.differsFromDefaults(false);
    }

    void resetShortcutOnly(ClientErbium.Row row) throws IOException {
        if (row.ref().startsWith("emi:")) {
            String ref = emiPrimary(row.ref());
            var values = new ArrayList<>(EmiKeys.profileBindings(ref, false));
            int index = Integer.parseInt(row.ref().substring(row.ref().lastIndexOf(':') + 1));
            if (index < values.size()) values.set(index, row.defaults());
            saveEmi(row, ref, values);
            return;
        }
        Binding value = resetValues().get(row.ref());
        Shortcut updated = value == null ? row.defaults() : value.shortcut();
        if (row.malilib() != null) {
            if (value == null) MaLiLibKeys.resetShortcutOnly(row.malilib());
            else MaLiLibKeys.setShortcut(row.malilib(), updated);
        } else {
            apply(row, updated, value == null);
        }
        if (config.saveThirdParty()) remember(row, snapshot(row).withShortcut(updated));
    }

    void edit(ClientErbium.Row row, Shortcut shortcut, boolean reset) throws IOException {
        edit(row, shortcut, reset, true);
    }

    void edit(ClientErbium.Row row, Shortcut shortcut, boolean reset, boolean includeSubs) throws IOException {
        if (row.ref().startsWith("emi:")) {
            String ref = emiPrimary(row.ref());
            int index = Integer.parseInt(row.ref().substring(row.ref().lastIndexOf(':') + 1));
            if (reset && index == 0 && includeSubs) {
                saveEmi(row, ref, new ArrayList<>(emiDefaults(ref)));
                return;
            }
            var values = new ArrayList<>(EmiKeys.profileBindings(ref, false));
            Shortcut sanitized = shortcut != null && shortcut.keys().stream().anyMatch(ClientErbium.WHEEL_KEYS::contains) ? null : shortcut;
            if (index < values.size()) values.set(index, reset ? row.defaults() : sanitized);
            saveEmi(row, ref, values);
            return;
        }
        Binding value = reset ? resetValues().get(row.ref()) : null;
        Shortcut updated = reset ? (value == null ? row.defaults() : value.shortcut()) : shortcut;
        if ((row.rei() != null || row.kuma() != null || KumaKeys.isManaged(row.vanilla()))
                && updated != null && updated.keys().stream().anyMatch(ClientErbium.WHEEL_KEYS::contains)) {
            updated = null;
        }
        apply(row, updated, reset && value == null);
        if (reset) {
            if (row.ref().startsWith("ipn:")) {
                if (includeSubs) {
                    applyIpnAdvanced(row.ref(), value == null ? "" : value.settings(), value == null ? "" : value.alternatives());
                } else {
                    resetIpnSettings(row);
                }
            } else if (value != null) {
                applyAdvanced(row, value);
            }
        }
        if (config.saveThirdParty()) remember(row, value == null || !includeSubs ? snapshot(row).withShortcut(updated) : value);
    }

    private void remember(ClientErbium.Row row, Binding binding) throws IOException { remember(row.ref(), binding); }

    private void remember(String ref, Binding binding) throws IOException {
        if (!config.saveThirdParty()) return;
        Path folder = config.profileDirectory(false);
        var entries = read(folder);
        if (!Objects.equals(entries.put(ref, binding), binding)) saveLiveProfile(folder, entries);
    }

    private void saveLiveProfile(Path folder, Map<String, Binding> entries) throws IOException {
        write(folder, entries);
        if (config.usingDefaultProfile() && !defaults.equals(entries)) {
            defaults = Map.copyOf(entries);
            config.markDefaultChanged();
        }
    }

    private static Binding snapshot(ClientErbium.Row row) {
        if (row.malilib() != null) {
            return new Binding(row.category(), encode(row.shortcut()), encodeMaLiLib(row.malilib().settings()), "",
                row.malilib().hasToggle() ? Boolean.toString(row.malilib().toggled()) : "");
        }
        if (row.ref().startsWith("ipn:")) {
            var advanced = IpnKeys.settings(row.ref());
            return new Binding(row.category(), encode(row.shortcut()), encodeValues(advanced.values()),
                encodeAlternatives(advanced.alternatives()), "");
        }
        return new Binding(row.category(), encode(row.shortcut()), "", "", "");
    }

    MaLiLibKeys.Settings maLiLibSettings(ClientErbium.Row row) {
        return row.malilib().settings();
    }

    void maLiLibSettings(ClientErbium.Row row, MaLiLibKeys.Settings settings) throws IOException {
        MaLiLibKeys.updateSettings(row.malilib(), settings);
        remember(row, snapshot(row).withSettings(encodeMaLiLib(settings)));
    }

    void resetMaLiLibSettings(ClientErbium.Row row) throws IOException {
        Binding value = resetValues().get(row.ref());
        if (value != null && !value.settings().isEmpty()) {
            maLiLibSettings(row, decodeMaLiLib(value.settings(), row.malilib().settings()));
            return;
        }
        MaLiLibKeys.resetSettings(row.malilib());
        var actual = MaLiLibKeys.entries().stream().filter(candidate -> candidate.ref().equals(row.ref())).findFirst();
        if (actual.isPresent()) remember(row, snapshot(row).withSettings(encodeMaLiLib(actual.get().settings())));
    }

    boolean maLiLibToggle(ClientErbium.Row row) {
        return row.malilib().toggled();
    }

    void toggleMaLiLib(ClientErbium.Row row) throws IOException {
        boolean next = !maLiLibToggle(row);
        MaLiLibKeys.toggleBoolean(row.malilib());
        remember(row, snapshot(row).withToggle(next));
    }

    IpnKeys.Advanced ipnSettings(ClientErbium.Row row) {
        var actual = IpnKeys.settings(row.ref());
        Binding standard = resetValues().get(row.ref());
        List<Object> base = standard == null || standard.settings().isEmpty()
            ? actual.defaults() : decodeValues(standard.settings(), actual.defaults());
        return new IpnKeys.Advanced(actual.values(), base, actual.alternatives());
    }

    void changeIpnSetting(ClientErbium.Row row, int index, boolean reset) throws IOException {
        changeIpnSetting(row, index, reset, 1);
    }

    void changeIpnSetting(ClientErbium.Row row, int index, boolean reset, int direction) throws IOException {
        var current = ipnSettings(row);
        var next = IpnKeys.changedValues(current, index, reset, direction);
        IpnKeys.setSettings(row.ref(), next);
        remember(row, snapshot(row).withSettings(encodeValues(next)));
    }

    void setIpnSettingValue(ClientErbium.Row row, int index, Object value) throws IOException {
        var current = ipnSettings(row);
        var next = new ArrayList<>(current.values());
        next.set(index, value);
        IpnKeys.setSettings(row.ref(), next);
        remember(row, snapshot(row).withSettings(encodeValues(next)));
    }

    void resetIpnSettings(ClientErbium.Row row) throws IOException {
        var current = ipnSettings(row);
        IpnKeys.setSettings(row.ref(), current.defaults());
        remember(row, snapshot(row).withSettings(encodeValues(current.defaults())));
    }

    void changeIpnAlternative(ClientErbium.Row row, int index, Shortcut shortcut) throws IOException {
        var alternatives = new ArrayList<>(ipnSettings(row).alternatives());
        if (index > alternatives.size() || (index == alternatives.size() && shortcut == null)) return;
        if (index == alternatives.size()) alternatives.add(shortcut);
        else if (shortcut == null) alternatives.remove(index);
        else alternatives.set(index, shortcut);
        IpnKeys.changeAlternative(row.ref(), index, shortcut);
        remember(row, snapshot(row).withAlternatives(encodeAlternatives(alternatives)));
    }

    private static String encodeValues(List<?> values) {
        return String.join(",", values.stream().map(value -> value instanceof Enum<?> e ? e.name() : value.toString()).toList());
    }

    private static List<Object> decodeValues(String encoded, List<Object> types) {
        String[] values = encoded.split(",", -1);
        if (values.length != types.size()) throw new IllegalArgumentException("Invalid third-party settings");
        var result = new ArrayList<Object>();
        for (int i = 0; i < values.length; i++) {
            Object type = types.get(i);
            if (type instanceof Enum<?> e) {
                String value = values[i];
                result.add(java.util.Arrays.stream(e.getDeclaringClass().getEnumConstants())
                    .filter(item -> item.name().equals(value)).findFirst().orElseThrow(() -> new IllegalArgumentException("Invalid third-party setting: " + value)));
            } else result.add(Boolean.parseBoolean(values[i]));
        }
        return result;
    }

    private static String encodeMaLiLib(MaLiLibKeys.Settings settings) {
        return encodeValues(List.of(settings.context(), settings.activateOn(), settings.allowExtraKeys(),
            settings.orderSensitive(), settings.exclusive(), settings.cancel(), settings.allowEmpty()));
    }

    private static MaLiLibKeys.Settings decodeMaLiLib(String encoded, MaLiLibKeys.Settings fallback) {
        List<Object> values = decodeValues(encoded, List.of(fallback.context(), fallback.activateOn(),
            false, false, false, false, false));
        return new MaLiLibKeys.Settings((MaLiLibKeys.Context) values.get(0), (MaLiLibKeys.Trigger) values.get(1),
            (boolean) values.get(2), (boolean) values.get(3), (boolean) values.get(4), (boolean) values.get(5),
            (boolean) values.get(6), fallback.supportsAllowEmpty());
    }

    private static String encodeAlternatives(List<Shortcut> shortcuts) {
        return String.join("|", shortcuts.stream().filter(Objects::nonNull).map(ThirdPartyProfiles::encode).toList());
    }

    private static List<Shortcut> decodeAlternatives(String value) {
        return value.isEmpty() ? List.of() : java.util.Arrays.stream(value.split("[|]")).map(Shortcut::parse).toList();
    }

    void captureProfile(Path folder, List<ClientErbium.Row> rows) throws IOException {
        if (!config.saveThirdParty()) return;
        var entries = read(folder);
        for (var row : rows) {
            if (!handles(row)) continue;
            if (row.ref().startsWith("emi:")) {
                if (!row.ref().equals(emiPrimary(row.ref()))) continue;
                var keys = EmiKeys.profileBindings(row.ref(), false);
                entries.put(row.ref(), new Binding(row.category(), encode(keys.get(0)), "",
                    String.join("|", keys.subList(1, keys.size()).stream()
                        .map(key -> key == null ? "-" : encode(key)).toList()), ""));
            } else entries.put(row.ref(), snapshot(row));
        }
        write(folder, entries);
    }

    void resetDefaultProfile() throws IOException {
        write(config.profileDirectory(true), Map.of());
        if (!defaults.isEmpty()) config.markDefaultChanged();
        defaults = Map.of();
    }

    void copyDefaultsToProfile(Path folder) throws IOException {
        write(folder, defaults);
    }

    void clearProfile(Path folder) throws IOException {
        write(folder, Map.of());
    }

    void switchProfile(Path folder, List<ClientErbium.Row> rows) throws IOException {
        var entries = read(folder);
        for (var row : rows) {
            if (!handles(row)) continue;
            var value = entries.get(row.ref());
            if (value == null && !config.saveThirdParty()) continue;
            if (row.ref().startsWith("emi:")) {
                if (row.ref().equals(emiPrimary(row.ref()))) applyEmi(row.ref(), value);
            } else {
                if (value == null) {
                    apply(row, row.defaults(), true);
                    if (row.ref().startsWith("ipn:")) applyIpnAdvanced(row.ref(), "", "");
                }
                else {
                    if (!Objects.equals(row.shortcut(), value.shortcut())) apply(row, value.shortcut(), false);
                    applyAdvanced(row, value);
                }
            }
        }
    }

    void applyUserProfile(java.util.function.Supplier<List<ClientErbium.Row>> bindings) throws IOException {
        Map<String, Binding> entries = read(config.profileDirectory(false));
        if (entries.isEmpty()) return;
        for (var row : bindings.get()) {
            Binding value = entries.get(row.ref());
            if (value == null || !handles(row)) continue;
            if (row.ref().startsWith("emi:")) {
                applyEmi(row.ref(), value);
            } else {
                if (!Objects.equals(row.shortcut(), value.shortcut())) apply(row, value.shortcut(), false);
                applyAdvanced(row, value);
            }
        }
    }

    void restore(List<ClientErbium.Row> rows, boolean onlyProfileEntries) throws IOException {
        for (var row : rows) {
            if (!handles(row)) continue;
            Binding value = resetValues().get(row.ref());
            if (onlyProfileEntries && value == null) continue;
            if (row.ref().startsWith("emi:")) {
                if (row.ref().equals(emiPrimary(row.ref()))) applyEmi(row.ref(), value);
                continue;
            }
            apply(row, value == null ? row.defaults() : value.shortcut(), value == null);
            if (value != null) applyAdvanced(row, value);
            else if (row.ref().startsWith("ipn:")) applyIpnAdvanced(row.ref(), "", "");
        }
        if (config.saveThirdParty()) {
            Path folder = config.profileDirectory(false);
            var user = read(folder);
            for (var row : rows) {
                if (!handles(row)) continue;
                if (row.ref().startsWith("emi:") && !row.ref().equals(emiPrimary(row.ref()))) continue;
                Binding value = resetValues().get(row.ref());
                if (onlyProfileEntries && value == null) continue;
                if (row.ref().startsWith("emi:") && value == null) {
                    var keys = EmiKeys.profileBindings(row.ref(), true);
                    value = new Binding(row.category(), encode(keys.get(0)), "",
                        String.join("|", keys.subList(1, keys.size()).stream()
                            .map(key -> key == null ? "-" : encode(key)).toList()), "");
                }
                user.put(row.ref(), value == null ? snapshot(row).withShortcut(row.defaults()) : value);
            }
            saveLiveProfile(folder, user);
        }
    }

    private static void applyEmi(String ref, Binding value) {
        var keys = value == null ? EmiKeys.profileBindings(ref, true) : decodeEmi(value);
        if (!keys.equals(EmiKeys.profileBindings(ref, false))) EmiKeys.applyProfileBindings(ref, keys);
    }

    private static void applyAdvanced(ClientErbium.Row row, Binding value) {
        if (row.malilib() != null) {
            if (!value.settings().isEmpty()) {
                var settings = decodeMaLiLib(value.settings(), row.malilib().settings());
                if (!settings.equals(row.malilib().settings())) MaLiLibKeys.updateSettings(row.malilib(), settings);
            }
            if (row.malilib().hasToggle() && !value.toggle().isEmpty()
                    && row.malilib().toggled() != Boolean.parseBoolean(value.toggle())) {
                MaLiLibKeys.toggleBoolean(row.malilib());
            }
        } else if (row.ref().startsWith("ipn:")) {
            applyIpnAdvanced(row.ref(), value.settings(), value.alternatives());
        }
    }

    private static void applyIpnAdvanced(String ref, String settings, String alternatives) {
        var current = IpnKeys.settings(ref);
        var selected = settings.isEmpty() ? current.defaults() : decodeValues(settings, current.defaults());
        if (!selected.equals(current.values())) IpnKeys.setSettings(ref, selected);
        var shortcuts = decodeAlternatives(alternatives);
        for (int i = current.alternatives().size() - 1; i >= shortcuts.size(); i--) {
            IpnKeys.changeAlternative(ref, i, null);
        }
        for (int i = 0; i < shortcuts.size(); i++) {
            if (i >= current.alternatives().size() || !Objects.equals(current.alternatives().get(i), shortcuts.get(i))) {
                IpnKeys.changeAlternative(ref, i, shortcuts.get(i));
            }
        }
    }

    private static void apply(ClientErbium.Row row, Shortcut value, boolean nativeReset) {
        if (row.ref().startsWith("ipn:")) IpnKeys.update(row.ref(), value, nativeReset);
        else if (row.malilib() != null) {
            if (nativeReset) MaLiLibKeys.reset(row.malilib());
            else MaLiLibKeys.setShortcut(row.malilib(), value);
        } else if (row.rei() != null) {
            if (nativeReset) ReiKeys.reset(row.rei());
            else ReiKeys.setShortcut(row.rei(), value);
        } else if (row.kuma() != null) {
            if (nativeReset) KumaKeys.resetVirtual(row.kuma());
            else KumaKeys.setVirtualShortcut(row.kuma(), value);
        } else if (row.vanilla() != null && KumaKeys.isManaged(row.vanilla())) {
            boolean changed = nativeReset ? KumaKeys.reset(row.vanilla()) : KumaKeys.setShortcut(row.vanilla(), value);
            if (changed) {
                net.minecraft.client.KeyMapping.resetMapping();
                net.minecraft.client.Minecraft.getInstance().options.save();
            }
        }
    }

    private static String encode(Shortcut shortcut) { return shortcut == null ? "" : shortcut.toString(); }

    private static Map<String, Binding> read(Path folder) throws IOException {
        Map<String, Binding> result = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) return result;
        try (var files = Files.newDirectoryStream(folder, "*.properties")) {
            for (Path file : files) {
                if (!Files.isRegularFile(file) || file.getFileName().toString().equals("_ProfileMain.properties")) continue;
                var properties = new Properties();
                try (var reader = Files.newBufferedReader(file)) { properties.load(reader); }
                String category = properties.getProperty("category");
                if (category == null) continue;
                for (String key : properties.stringPropertyNames()) {
                    if (key.startsWith("binding.")) {
                        String ref = key.substring("binding.".length());
                        var binding = new Binding(category, properties.getProperty(key), properties.getProperty("settings." + ref, ""),
                            properties.getProperty("alternatives." + ref, ""), properties.getProperty("toggle." + ref, ""));
                        binding.shortcut();
                        result.put(ref, binding);
                    }
                }
            }
        }
        return result;
    }

    private static void write(Path folder, Map<String, Binding> bindings) throws IOException {
        if (!Files.isDirectory(folder) && bindings.isEmpty()) return;
        Map<String, Properties> categories = new LinkedHashMap<>();
        bindings.forEach((ref, binding) -> {
            var properties = categories.computeIfAbsent(binding.category(), category -> {
                var group = new Properties();
                group.setProperty("category", category);
                return group;
            });
            properties.setProperty("binding." + ref, binding.value());
            if (!binding.settings().isEmpty()) properties.setProperty("settings." + ref, binding.settings());
            if (!binding.alternatives().isEmpty()) properties.setProperty("alternatives." + ref, binding.alternatives());
            if (!binding.toggle().isEmpty()) properties.setProperty("toggle." + ref, binding.toggle());
        });
        for (var category : categories.entrySet()) {
            Path path = categoryFile(folder, category.getKey());
            if (Files.isRegularFile(path)) {
                var previous = new Properties();
                try (var reader = Files.newBufferedReader(path)) { previous.load(reader); }
                if (previous.equals(category.getValue())) continue;
            }
            ClientConfig.writeProperties(path, category.getValue());
        }
        // Empty categories are retained as empty files so a removed override cannot reappear.
        try (var files = Files.newDirectoryStream(folder, "*.properties")) {
            for (Path file : files) {
                if (file.getFileName().toString().equals("_ProfileMain.properties") || !Files.isRegularFile(file)) continue;
                var existing = new Properties();
                try (var reader = Files.newBufferedReader(file)) { existing.load(reader); }
                String category = existing.getProperty("category");
                if (category != null && !categories.containsKey(category) && existing.size() > 1) {
                    var empty = new Properties();
                    empty.setProperty("category", category);
                    ClientConfig.writeProperties(file, empty);
                }
            }
        }
    }

    private static Path categoryFile(Path folder, String category) throws IOException {
        String name = category.replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_").strip();
        name = name.substring(0, Math.min(name.length(), 80)).replaceAll("[. ]+$", "");
        String base = name.contains(".") ? name.substring(0, name.indexOf('.')) : name;
        boolean reserved = base.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9¹²³]|LPT[1-9¹²³])");
        if (!reserved && !name.isEmpty() && !name.equalsIgnoreCase("_ProfileMain")) {
            Path preferred = folder.resolve(name + ".properties");
            if (Files.notExists(preferred)) return preferred;
            var existing = new Properties();
            try (var reader = Files.newBufferedReader(preferred)) { existing.load(reader); }
            if (category.equals(existing.getProperty("category"))) return preferred;
        }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(category.getBytes(StandardCharsets.UTF_8));
            return folder.resolve("category-" + name + "-" + HexFormat.of().formatHex(hash, 0, 6) + ".properties");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
