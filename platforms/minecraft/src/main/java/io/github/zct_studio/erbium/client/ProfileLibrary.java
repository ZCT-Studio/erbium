// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import io.github.zct_studio.erbium.core.ErbiumLog;

final class ProfileLibrary {
    static final String USER = "_user";
    static final String DEFAULT = "_default";
    static final String MAIN = "_ProfileMain.properties";
    private static final String METADATA = "_profile.properties";
    private static final String ICON = "_icon.json";
    private static final String ICON5 = "_icon.json5";
    private static final int FILE_LIMIT = 1_048_576;
    private static final int ARCHIVE_LIMIT = 16 * FILE_LIMIT;
    private final ClientConfig config;
    private final Path input;
    private final Path output;
    private final String playerName;

    record Card(String id, String name, String note, String iconId, ProfileIcon icon, boolean inWheel) {
        boolean isUser() { return id.equals(USER); }
        boolean isDefault() { return id.equals(DEFAULT); }
        boolean isBuiltIn() { return isUser() || isDefault(); }
    }

    ProfileLibrary(ClientConfig config, Path game, String playerName) {
        this.config = config;
        this.playerName = playerName;
        input = game.resolve("erbium/input");
        output = game.resolve("erbium/output");
    }

    Path inputFolder() throws IOException { return Files.createDirectories(input); }
    Path outputFolder() throws IOException { return Files.createDirectories(output); }

    void scanImports() throws IOException {
        inputFolder();
        if (!Files.isDirectory(config.profiles())) return;
        for (Path folder : List.of(input, config.profiles())) {
            try (var files = Files.list(folder)) {
                for (Path archive : files.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)
                        && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip")).sorted().toList()) {
                    try {
                        importZip(archive);
                    } catch (IOException | RuntimeException error) {
                        ErbiumLog.warn("Could not import Erbium profile " + archive.getFileName(), error);
                    }
                }
            }
        }
    }

    static boolean validId(String id) { return validName(id); }

    private static boolean validName(String value) {
        if (value.isBlank() || value.length() > 64 || value.startsWith("_") || value.startsWith(".")
                || !value.equals(value.strip()) || value.endsWith(".")
                || value.codePoints().anyMatch(Character::isISOControl)
                || value.chars().anyMatch(c -> "<>:\"/\\|?*".indexOf(c) >= 0)) return false;
        String base = value.split("[.]", 2)[0].stripTrailing();
        return !base.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9¹²³]|LPT[1-9¹²³])");
    }

    synchronized List<Card> cards() throws IOException {
        var cards = new ArrayList<Card>();
        cards.add(new Card(USER, "[" + playerName + "]", "", "", ProfileIcon.DEFAULT, config.builtInProfileInWheel(USER, true)));
        cards.add(new Card(DEFAULT, "Default", "", "", ProfileIcon.DEFAULT, config.builtInProfileInWheel(DEFAULT, false)));
        if (!Files.isDirectory(config.profiles())) return cards;
        var creationTimes = new HashMap<String, Instant>();
        try (var dirs = Files.newDirectoryStream(config.profiles())) {
            for (Path dir : dirs) {
                String id = dir.getFileName().toString();
                if (!validId(id) || !Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)
                        || !Files.isRegularFile(dir.resolve(MAIN), LinkOption.NOFOLLOW_LINKS)) continue;
                var metadata = metadata(dir);
                String name = metadata.getProperty("name", id);
                if (!validName(name)) continue;
                String note = metadata.getProperty("note", "");
                String iconId = metadata.getProperty("icon", "").trim();
                boolean inWheel = Boolean.parseBoolean(metadata.getProperty("inWheel", "true"));
                ProfileIcon icon = ProfileIcon.DEFAULT;
                if (iconId.isEmpty()) {
                    try {
                        Path source = icon(dir);
                        if (source != null) icon = ProfileIcon.parse(readIcon(source));
                    } catch (IOException | IllegalArgumentException e) {
                        ErbiumLog.warn("Invalid Erbium profile icon for " + name, e);
                    }
                }
                creationTimes.put(id, creationTime(dir, metadata));
                cards.add(new Card(id, name, note, iconId, icon, inWheel));
            }
        }
        List<String> savedOrder = config.profileOrder();
        Map<String, Integer> orderMap = new HashMap<>();
        for (int i = 0; i < savedOrder.size(); i++) orderMap.put(savedOrder.get(i), i);
        cards.subList(2, cards.size()).sort(Comparator
            .comparingInt((Card card) -> orderMap.getOrDefault(card.id(), Integer.MAX_VALUE))
            .thenComparing(card -> creationTimes.get(card.id()))
            .thenComparing(Card::id));
        return cards;
    }

    synchronized void saveOrder(List<String> customIds) throws IOException {
        List<String> cleaned = new ArrayList<>();
        for (String id : customIds) {
            if (id != null && !id.equals(USER) && !id.equals(DEFAULT) && validId(id) && !cleaned.contains(id)) {
                cleaned.add(id);
            }
        }
        config.saveProfileOrder(cleaned);
    }

    private String uniqueName(String requested, String unnamed, String except) throws IOException {
        String value = requested.strip();
        if (!value.isEmpty() && !validName(value)) {
            throw new IllegalArgumentException("Invalid profile name");
        }
        var taken = new java.util.HashSet<String>();
        for (Card card : cards()) {
            if (!card.isUser() && !card.id().equals(except)) taken.add(card.name().toLowerCase(Locale.ROOT));
        }
        if (value.isEmpty()) {
            int number = 1;
            while (taken.contains((unnamed + "#" + number).toLowerCase(Locale.ROOT))) number++;
            return unnamed + "#" + number;
        }
        if (taken.contains(value.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Profile name already exists");
        return value;
    }

    Path directory(String id) {
        if (!id.equals(USER) && !id.equals(DEFAULT) && !validId(id)) throw new IllegalArgumentException("Invalid profile id");
        Path dir = config.profiles().resolve(id);
        if (Files.isSymbolicLink(dir)) throw new IllegalArgumentException("Symbolic links cannot be used as profiles");
        return dir;
    }

    private Path editable(String id) {
        if (id.equals(USER) || id.equals(DEFAULT)) throw new IllegalArgumentException("The built-in profile is fixed");
        return directory(id);
    }

    synchronized String create(String name, String unnamed, Card copy) throws IOException {
        String title = uniqueName(name, unnamed, null);
        if (copy != null && copy.id().equals(config.activeProfile())) config.flushProfile();
        String id = UUID.randomUUID().toString();
        Path target = editable(id);
        Files.createDirectory(target);
        try {
            if (copy == null || copy.isDefault()) {
                config.createProfile(target.resolve(MAIN));
                copyFiles(config.profileDirectory(true), target, false);
            } else {
                copyFiles(directory(copy.id()), target, true);
            }
            writeMetadata(target, title, copy == null || copy.isBuiltIn() ? "" : copy.note(),
                copy == null || copy.isBuiltIn() ? "" : copy.iconId(),
                copy == null || copy.isBuiltIn() ? true : copy.inWheel(), Instant.now());
            return id;
        } catch (IOException | RuntimeException error) {
            removeFiles(target);
            throw error;
        }
    }

    synchronized void rename(Card card, String name, String unnamed) throws IOException {
        Path dir = editable(card.id());
        writeMetadata(dir, uniqueName(name, unnamed, card.id()), card.note(), card.iconId(), card.inWheel(), creationTime(dir, metadata(dir)));
    }

    synchronized void note(Card card, String note) throws IOException {
        Path dir = editable(card.id());
        writeMetadata(dir, card.name(), note, card.iconId(), card.inWheel(), creationTime(dir, metadata(dir)));
    }

    synchronized void setIconId(Card card, String iconId) throws IOException {
        Path dir = editable(card.id());
        String cleaned = iconId == null ? "" : iconId.trim();
        writeMetadata(dir, card.name(), card.note(), cleaned, card.inWheel(), creationTime(dir, metadata(dir)));
        Files.deleteIfExists(dir.resolve(ICON));
        Files.deleteIfExists(dir.resolve(ICON5));
    }

    synchronized void setInWheel(Card card, boolean inWheel) throws IOException {
        if (card.isBuiltIn()) {
            config.setBuiltInProfileInWheel(card.id(), inWheel);
            return;
        }
        Path dir = editable(card.id());
        writeMetadata(dir, card.name(), card.note(), card.iconId(), inWheel, creationTime(dir, metadata(dir)));
    }

    synchronized void delete(Card card, String shortcutRef) throws IOException {
        Path directory = editable(card.id());
        var previous = config.profileShortcut(shortcutRef);
        config.saveProfileShortcut(shortcutRef, null);
        try {
            removeFiles(directory);
            List<String> order = new ArrayList<>(config.profileOrder());
            if (order.remove(card.id())) config.saveProfileOrder(order);
            if (card.id().equals(config.profileWheelShortTarget())) config.setProfileWheelShortTarget("");
        } catch (IOException | RuntimeException failure) {
            if (previous != null) {
                try { config.saveProfileShortcut(shortcutRef, previous); }
                catch (IOException | RuntimeException rollback) { failure.addSuppressed(rollback); }
            }
            throw failure;
        }
    }

    void export(Card card) throws IOException {
        Path folder = outputFolder();
        String exportName = card.isUser() ? playerName : card.name();
        if (card.isDefault()) exportName = "Default Export";
        if (card.isUser() && !validName(exportName)) exportName = "User Export";
        Path target = folder.resolve(exportName + ".zip");
        for (int suffix = 2; Files.exists(target); suffix++) {
            target = folder.resolve(exportName + " (" + suffix + ").zip");
        }
        if (card.id().equals(config.activeProfile())) config.flushProfile();
        Path destination = target.toAbsolutePath().normalize();
        Path temporary = Files.createTempFile(destination.getParent(), ".erbium-export-", ".zip");
        try {
            try (var zip = new ZipOutputStream(Files.newOutputStream(temporary))) {
                Path dir = directory(card.id());
                String prefix = exportName + "/";
                zip.putNextEntry(new ZipEntry(prefix));
                zip.closeEntry();
                if (card.isDefault()) {
                    zip.putNextEntry(new ZipEntry(prefix + MAIN));
                    config.defaultProfileProperties().store(zip, "Erbium");
                    zip.closeEntry();
                }
                if (Files.isDirectory(dir)) try (var files = Files.newDirectoryStream(dir)) {
                    for (Path file : files) {
                        String name = file.getFileName().toString();
                        if (!allowed(name) || name.equals(METADATA) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
                        if (card.isBuiltIn() && (name.equals(ICON) || name.equals(ICON5))) continue;
                        if (card.isDefault() && name.equals(MAIN)) continue;
                        zip.putNextEntry(new ZipEntry(prefix + name));
                        zip.write(readLimited(file, FILE_LIMIT));
                        zip.closeEntry();
                    }
                }
                zip.putNextEntry(new ZipEntry(prefix + METADATA));
                Properties data = new Properties();
                data.setProperty("name", exportName);
                if (!card.isBuiltIn()) {
                    data.setProperty("note", card.note());
                    if (card.iconId() != null && !card.iconId().isBlank()) data.setProperty("icon", card.iconId());
                    data.setProperty("inWheel", Boolean.toString(card.inWheel()));
                }
                data.store(zip, "Erbium profile");
                zip.closeEntry();
            }
            // Export only to a new path; importing and exporting never overwrite an existing ZIP.
            Files.move(temporary, destination);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    boolean importZip(Path source) throws IOException {
        Path sourceFolder = source.toAbsolutePath().normalize().getParent();
        boolean consume = input.toAbsolutePath().normalize().equals(sourceFolder)
            || config.profiles().toAbsolutePath().normalize().equals(sourceFolder);
        try (var zip = new ZipFile(source.toFile())) {
            var entries = zip.entries();
            if (!entries.hasMoreElements()) throw new IllegalArgumentException("Empty profile ZIP");
            String first = entries.nextElement().getName();
            int separator = first.indexOf('/');
            String name = separator >= 0 ? first.substring(0, separator) : flatArchiveName(zip);
            if (!validName(name)) throw new IllegalArgumentException("Invalid profile name");
            if (hasProfile(name)) return false;
            return extractAndInstall(source, zip, name, consume);
        }
    }

    private boolean extractAndInstall(Path source, ZipFile zip, String name, boolean consume) throws IOException {
        Path staging = Files.createTempDirectory(config.profiles(), "_import-");
        try {
            unpackZip(zip, staging);
            // Close the archive before any successful import removes the source on Windows.
            zip.close();
            if (!Files.isRegularFile(staging.resolve(MAIN))) throw new IllegalArgumentException("Missing profile configuration");
            config.validateProfile(staging.resolve(MAIN));
            Path icon = icon(staging);
            if (icon != null) ProfileIcon.parse(readIcon(icon));
            return installProfile(source, staging, name, consume);
        } finally {
            if (Files.isDirectory(staging)) removeFiles(staging);
        }
    }

    private synchronized boolean hasProfile(String name) throws IOException {
        if (Files.exists(directory(name), LinkOption.NOFOLLOW_LINKS)) return true;
        return cards().stream().anyMatch(card -> !card.isUser() && card.name().equalsIgnoreCase(name));
    }

    private synchronized boolean installProfile(Path source, Path staging, String name, boolean consume) throws IOException {
        if (hasProfile(name)) return false;
        Path destination = directory(name);
        Properties meta = metadata(staging);
        writeMetadata(staging, name, meta.getProperty("note", ""), meta.getProperty("icon", ""),
            Boolean.parseBoolean(meta.getProperty("inWheel", "true")), Instant.now());
        Files.move(staging, destination);
        if (consume) {
            try {
                Files.delete(source);
            } catch (IOException | RuntimeException failure) {
                try { removeFiles(destination); }
                catch (IOException | RuntimeException rollback) { failure.addSuppressed(rollback); }
                throw failure;
            }
        }
        return true;
    }

    private static String flatArchiveName(ZipFile zip) throws IOException {
        ZipEntry entry = zip.getEntry(METADATA);
        if (entry == null) return "";
        var properties = new Properties();
        try (var input = zip.getInputStream(entry)) {
            byte[] bytes = input.readNBytes(FILE_LIMIT + 1);
            if (bytes.length > FILE_LIMIT) throw new IllegalArgumentException("Profile ZIP metadata is too large");
            try (var reader = new java.io.StringReader(new String(bytes, java.nio.charset.StandardCharsets.UTF_8))) {
                properties.load(reader);
            }
        }
        return properties.getProperty("name", "");
    }

    private static void unpackZip(ZipFile zip, Path staging) throws IOException {
        String root = null;
        int total = 0;
        int count = 0;
        var names = new java.util.HashSet<String>();
        var entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String[] parts = entry.getName().split("/", -1);
            if (parts.length > 2 || (parts.length == 2 && !validName(parts[0]))) {
                throw new IllegalArgumentException("Unexpected profile ZIP entry: " + entry.getName());
            }
            String prefix = parts.length == 2 ? parts[0] : "";
            if (root == null) root = prefix;
            if (!root.equals(prefix)) throw new IllegalArgumentException("Profile ZIP must contain one profile folder");
            String name = parts[parts.length - 1];
            if (entry.isDirectory() && parts.length == 2 && name.isEmpty()) continue;
            if (!allowed(name) || !names.add(name.toLowerCase(Locale.ROOT)) || ++count > 256) {
                throw new IllegalArgumentException("Unexpected profile ZIP entry: " + entry.getName());
            }
            try (var in = zip.getInputStream(entry)) {
                byte[] bytes = in.readNBytes(FILE_LIMIT + 1);
                total += bytes.length;
                if (bytes.length > FILE_LIMIT || total > ARCHIVE_LIMIT) throw new IllegalArgumentException("Profile ZIP is too large");
                Files.write(staging.resolve(name), bytes, java.nio.file.StandardOpenOption.CREATE_NEW);
            }
        }
    }

    private static boolean allowed(String name) {
        if (name.equals(MAIN) || name.equals(METADATA) || name.equals(ICON) || name.equals(ICON5)) return true;
        if (!name.endsWith(".properties") || name.length() > 150) return false;
        String base = name.substring(0, name.indexOf('.'));
        return !base.isBlank() && !name.matches(".*[<>:\"/\\\\|?*\\p{Cntrl}].*")
            && !base.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9¹²³]|LPT[1-9¹²³])");
    }

    private static Path icon(Path directory) {
        for (String name : List.of(ICON5, ICON)) {
            Path file = directory.resolve(name);
            if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return file;
        }
        return null;
    }

    private static String readIcon(Path source) throws IOException {
        return new String(readLimited(source, 65_536), java.nio.charset.StandardCharsets.UTF_8);
    }

    private static byte[] readLimited(Path source, int limit) throws IOException {
        try (var in = Files.newInputStream(source)) {
            byte[] data = in.readNBytes(limit + 1);
            if (data.length > limit) throw new IllegalArgumentException("Profile file is too large");
            return data;
        }
    }

    private static Properties metadata(Path directory) throws IOException {
        Path path = directory.resolve(METADATA);
        return Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) ? readProperties(path) : new Properties();
    }

    private static Properties readProperties(Path path) throws IOException {
        var props = new Properties();
        try (var reader = Files.newBufferedReader(path)) { props.load(reader); }
        return props;
    }

    private static Instant creationTime(Path directory, Properties metadata) throws IOException {
        String stored = metadata.getProperty("createdAt");
        if (stored != null) {
            try {
                return Instant.parse(stored);
            } catch (DateTimeParseException ignored) {
                // Use the directory timestamp for legacy or malformed metadata.
            }
        }
        Instant createdAt = Files.readAttributes(directory, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)
            .creationTime().toInstant();
        metadata.setProperty("createdAt", createdAt.toString());
        try {
            ClientConfig.writeProperties(directory.resolve(METADATA), metadata);
        } catch (IOException e) {
            ErbiumLog.warn("Could not save creation time for Erbium profile " + directory.getFileName(), e);
        }
        return createdAt;
    }

    private static void writeMetadata(Path directory, String title, String note, String iconId, boolean inWheel, Instant createdAt) throws IOException {
        if (note.length() > 256 || note.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid profile description");
        }
        var props = new Properties();
        props.setProperty("name", title);
        props.setProperty("note", note);
        if (iconId != null && !iconId.isBlank()) props.setProperty("icon", iconId.trim());
        props.setProperty("inWheel", Boolean.toString(inWheel));
        props.setProperty("createdAt", createdAt.toString());
        ClientConfig.writeProperties(directory.resolve(METADATA), props);
    }

    private static void copyFiles(Path source, Path target, boolean includeMain) throws IOException {
        if (!Files.isDirectory(source)) return;
        try (var files = Files.newDirectoryStream(source)) {
            for (Path file : files) {
                String name = file.getFileName().toString();
                if (!allowed(name) || name.equals(METADATA) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
                if (!includeMain && name.equals(MAIN)) continue;
                Files.copy(file, target.resolve(name));
            }
        }
    }

    private static void removeFiles(Path folder) throws IOException {
        try (var files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
                if (Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Unexpected directory in profile: " + file);
                Files.delete(file);
            }
        }
        Files.delete(folder);
    }
}
