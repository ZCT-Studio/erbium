// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Erbium.Trigger;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.core.RemoteBindings.Definition;
import io.github.zct_studio.erbium.core.RemoteBindings.Kind;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Persists downloaded data separately from choices made by the player. */
public final class ServerBindingStore {
    private static final int FORMAT = 1;
    private static final int MAX_BINDINGS = 1024;
    private static final int MAX_CONTEXT_AREAS = 64;
    private final Path cache;
    private final Path preferences;

    public ServerBindingStore(Path gameDirectory, String connection) {
        cache = gameDirectory.resolve(".cache/erbium/servers").resolve("server_" + hash(connection));
        String filename = connection.replace(':', '：').replace('?', '？').replaceAll("[<>\"/\\\\|*\\p{Cntrl}]", "_");
        preferences = gameDirectory.resolve("config/erbium/servers").resolve("server_" + filename + ".properties");
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Path data(String fingerprint) {
        if (!fingerprint.matches("[0-9a-f]{64}")) throw new IllegalArgumentException("Invalid server binding fingerprint");
        return cache.resolve(fingerprint).resolve(".data");
    }

    public void prepare(String fingerprint) throws IOException {
        Files.createDirectories(data(fingerprint).getParent());
    }

    public List<Definition> read(String fingerprint) throws IOException {
        Path file = data(fingerprint);
        if (Files.notExists(file)) return null;
        try (var input = new DataInputStream(new GZIPInputStream(Files.newInputStream(file)))) {
            List<Definition> bindings = decode(input);
            verify(fingerprint, bindings);
            if (input.read() != -1) throw new IOException("Trailing server binding data");
            return bindings;
        }
    }

    public void write(String fingerprint, List<Definition> bindings) throws IOException {
        verify(fingerprint, bindings);
        atomicWrite(data(fingerprint), temp -> {
            try (var output = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(temp)))) {
                encode(output, bindings);
            }
        });
    }

    private static void verify(String fingerprint, List<Definition> bindings) throws IOException {
        if (!RemoteBindings.fingerprint(bindings).equals(fingerprint)) {
            throw new IOException("Server binding data does not match its fingerprint");
        }
    }

    public Properties readPreferences() throws IOException {
        Properties properties = new Properties();
        if (Files.exists(preferences)) {
            try (var reader = Files.newBufferedReader(preferences, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid Erbium server binding preferences", e);
            }
        }
        return properties;
    }

    public void writePreferences(Properties properties) throws IOException {
        atomicWrite(preferences, temp -> {
            try (var writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                properties.store(writer, "Erbium server binding preferences");
            }
        });
    }

    public static void encode(DataOutputStream output, List<Definition> bindings) throws IOException {
        if (bindings.size() > MAX_BINDINGS) throw new IOException("Too many server bindings");
        output.writeInt(FORMAT);
        output.writeInt(bindings.size());
        for (Definition binding : bindings) {
            output.writeUTF(binding.owner());
            output.writeUTF(binding.id());
            output.writeUTF(binding.name());
            output.writeUTF(binding.category());
            output.writeUTF(binding.defaultShortcut() == null ? "" : binding.defaultShortcut().toString());
            output.writeUTF(binding.defaultTrigger().name());
            output.writeUTF(binding.kind().name());
            output.writeUTF(binding.action());
            KeyContext context = binding.context();
            if (context == null) {
                output.writeInt(0);
            } else {
                var areas = context.areas();
                if (areas.size() > MAX_CONTEXT_AREAS) throw new IOException("Too many server binding context areas");
                output.writeInt(areas.size());
                for (String area : areas) output.writeUTF(area);
            }
        }
    }

    public static List<Definition> decode(DataInputStream input) throws IOException {
        if (input.readInt() != FORMAT) throw new IOException("Unsupported Erbium binding data format");
        int count = input.readInt();
        if (count < 0 || count > MAX_BINDINGS) throw new IOException("Invalid server binding count");
        List<Definition> bindings = new ArrayList<>(count);
        var keys = new HashSet<String>();
        try {
            for (int i = 0; i < count; i++) {
                String owner = input.readUTF();
                String id = input.readUTF();
                String name = input.readUTF();
                String category = input.readUTF();
                String shortcut = input.readUTF();
                Trigger trigger = Trigger.valueOf(input.readUTF());
                Kind kind = Kind.valueOf(input.readUTF());
                String action = input.readUTF();
                int areaCount = input.readInt();
                if (areaCount < 0 || areaCount > MAX_CONTEXT_AREAS) throw new IOException("Invalid server binding context count");
                KeyContext context = null;
                if (areaCount > 0) {
                    List<String> areas = new ArrayList<>(areaCount);
                    for (int a = 0; a < areaCount; a++) areas.add(input.readUTF());
                    context = new KeyContext(areas);
                }
                var binding = new Definition(owner, id, name, category,
                    shortcut.isEmpty() ? null : Shortcut.parse(shortcut), trigger, kind, action, context);
                if (!keys.add(binding.key())) throw new IOException("Duplicate server binding: " + binding.key());
                bindings.add(binding);
            }
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid server binding data", e);
        }
        return List.copyOf(bindings);
    }

    private static void atomicWrite(Path target, FileWriter writer) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), ".erbium-", ".tmp");
        try {
            writer.write(temp);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @FunctionalInterface
    private interface FileWriter { void write(Path path) throws IOException; }
}
