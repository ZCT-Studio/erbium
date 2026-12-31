// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Wire constants and encoding shared by the Minecraft mod and Bukkit plugin. */
public final class BindingProtocol {
    public static final String NAMESPACE = "erbium";
    public static final String PATH = "bindings_v1";
    public static final String CHANNEL = NAMESPACE + ":" + PATH;
    public static final int HELLO = 0, REQUEST = 1, DEFINITIONS = 2, READY = 3, FAILURE = 4,
        INPUT = 5, REFRESH = 6, STATE = 7, HELLO_ACK = 8, EXTENDED_OFFER = 9, EXTENDED_REQUEST = 10;
    public static final int MAX_BODY_BYTES = 32_700;
    public static final int MAX_DEFINITION_BYTES = 1_048_576;
    public static final int DEFINITION_CHUNK_BYTES = 24_000;

    private static final int WIRE_REVISION = 1;

    private BindingProtocol() {}

    public record DefinitionSet(List<RemoteBindings.Definition> definitions, String fingerprint) {
        public DefinitionSet(List<RemoteBindings.Definition> definitions) {
            this(List.copyOf(definitions), RemoteBindings.fingerprint(definitions));
        }

        public DefinitionSet forLegacyClient() {
            var compatible = definitions.stream().map(definition -> switch (definition.defaultTrigger()) {
                case RELEASE, CHANGE -> new RemoteBindings.Definition(definition.owner(), definition.id(),
                    definition.name(), definition.category(), definition.defaultShortcut(),
                    io.github.zct_studio.erbium.api.Erbium.Trigger.SINGLE, definition.kind(),
                    definition.action(), definition.context());
                default -> definition;
            }).toList();
            return definitions.equals(compatible) ? this : new DefinitionSet(compatible);
        }
    }

    public record Offer(String fingerprint, int refreshCooldown) {
        public void write(DataOutputStream out) throws IOException {
            out.writeUTF(fingerprint);
            out.writeInt(refreshCooldown);
            out.writeInt(WIRE_REVISION);
        }

        public static Offer read(DataInputStream in) throws IOException {
            String fingerprint = in.readUTF();
            int cooldown = in.readInt();
            requireRevision(in);
            return new Offer(fingerprint, cooldown);
        }
    }

    public record Request(String locale, boolean cached) {
        public void write(DataOutputStream out) throws IOException {
            out.writeUTF(locale);
            out.writeBoolean(cached);
            out.writeInt(WIRE_REVISION);
        }

        public static Request read(DataInputStream in) throws IOException {
            String locale = in.readUTF();
            boolean cached = in.readBoolean();
            requireRevision(in);
            return new Request(locale, cached);
        }
    }

    private static void requireRevision(DataInputStream in) throws IOException {
        if (in.available() != Integer.BYTES || in.readInt() != WIRE_REVISION) {
            throw new IOException("Unsupported Erbium wire revision");
        }
    }

    public static Set<String> readSelection(DataInputStream in, String fingerprint, Callbacks callbacks)
            throws IOException {
        if (!fingerprint.equals(in.readUTF())) throw new IOException("Erbium selection fingerprint does not match");
        return callbacks.readSelection(in);
    }

    /** Callback indices are stable across translation, cache reuse and definition ordering. */
    public static final class Callbacks {
        private final List<String> keys;

        public Callbacks(List<RemoteBindings.Definition> definitions) {
            keys = definitions.stream().filter(d -> d.kind() == RemoteBindings.Kind.CALLBACK)
                .map(RemoteBindings.Definition::key).distinct().sorted().toList();
        }

        public void writeSelection(DataOutputStream out, Predicate<String> selected) throws IOException {
            byte[] bits = new byte[(keys.size() + 7) / 8];
            for (int i = 0; i < keys.size(); i++) {
                if (selected.test(keys.get(i))) bits[i / 8] |= (byte) (1 << (i % 8));
            }
            out.write(bits);
        }

        public Set<String> readSelection(DataInputStream in) throws IOException {
            if (in.available() != (keys.size() + 7) / 8) throw new IOException("Invalid Erbium callback selection size");
            var enabled = new HashSet<String>();
            for (int first = 0; first < keys.size(); first += 8) {
                int bits = in.readUnsignedByte();
                int count = Math.min(8, keys.size() - first);
                if ((bits >>> count) != 0) throw new IOException("Invalid Erbium callback selection bits");
                for (int bit = 0; bit < count; bit++) {
                    if ((bits & (1 << bit)) != 0) enabled.add(keys.get(first + bit));
                }
            }
            return Set.copyOf(enabled);
        }

        public void writeInput(DataOutputStream out, String key, boolean pressed) throws IOException {
            int index = java.util.Collections.binarySearch(keys, key);
            if (index < 0 || index > 0xffff) throw new IOException("Unknown Erbium callback key");
            out.writeShort(index);
            out.writeBoolean(pressed);
        }

        public void readInput(DataInputStream in, InputReceiver receiver) throws IOException {
            int index = in.readUnsignedShort();
            boolean pressed = in.readBoolean();
            if (index >= keys.size() || in.read() != -1) throw new IOException("Invalid Erbium callback input");
            receiver.accept(keys.get(index), pressed);
        }
    }

    @FunctionalInterface public interface InputReceiver { void accept(String key, boolean pressed); }

    public static byte[] encode(WireWriter writer) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(bytes)) {
            writer.write(output);
        }
        return bytes.toByteArray();
    }

    public static byte[] frame(int kind, WireWriter writer) throws IOException {
        byte[] body = encode(writer);
        if (body.length > MAX_BODY_BYTES) throw new IOException("Erbium binding payload is too large");
        var packet = new ByteArrayOutputStream(body.length + 4);
        packet.write(kind);
        int size = body.length;
        while ((size & ~127) != 0) {
            packet.write((size & 127) | 128);
            size >>>= 7;
        }
        packet.write(size);
        packet.writeBytes(body);
        return packet.toByteArray();
    }

    /** Checks the body length after the caller reads the opcode. */
    public static void readBodyLength(DataInputStream data) throws IOException {
        int length = 0;
        for (int shift = 0; shift < 21; shift += 7) {
            int next = data.readUnsignedByte();
            length |= (next & 127) << shift;
            if ((next & 128) == 0) {
                if (length > MAX_BODY_BYTES || length != data.available()) break;
                return;
            }
        }
        throw new IOException("Invalid Erbium payload length");
    }

    public static void sendDefinitionChunks(byte[] definitions, ChunkSender sender) throws IOException {
        if (definitions.length > MAX_DEFINITION_BYTES) throw new IOException("Erbium binding list is too large");
        for (int offset = 0; offset < definitions.length; offset += DEFINITION_CHUNK_BYTES) {
            int start = offset;
            int length = Math.min(DEFINITION_CHUNK_BYTES, definitions.length - start);
            sender.send(out -> {
                out.writeInt(definitions.length);
                out.writeInt(start);
                out.write(definitions, start, length);
            });
        }
    }

    @FunctionalInterface public interface WireWriter { void write(DataOutputStream output) throws IOException; }

    @FunctionalInterface public interface ChunkSender { void send(WireWriter writer) throws IOException; }
}
