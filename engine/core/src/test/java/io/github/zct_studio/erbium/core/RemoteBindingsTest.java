// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.BindingEvent;
import io.github.zct_studio.erbium.api.Erbium.Trigger;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.server.Erbium;
import io.github.zct_studio.erbium.core.RemoteBindings.Definition;
import io.github.zct_studio.erbium.core.RemoteBindings.Kind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class RemoteBindingsTest {
    @Test void bindingFramesUseMinecraftVarIntLengths() throws Exception {
        byte[] body = new byte[128];
        byte[] frame = BindingProtocol.frame(BindingProtocol.DEFINITIONS, out -> out.write(body));
        assertEquals((byte) 0x80, frame[1]);
        assertEquals((byte) 0x01, frame[2]);
        try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(frame))) {
            assertEquals(BindingProtocol.DEFINITIONS, in.readUnsignedByte());
            BindingProtocol.readBodyLength(in);
            assertArrayEquals(body, in.readAllBytes());
        }
        byte[] truncated = java.util.Arrays.copyOf(frame, frame.length - 1);
        try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(truncated))) {
            in.readUnsignedByte();
            assertThrows(java.io.IOException.class, () -> BindingProtocol.readBodyLength(in));
        }
    }

    @Test void definitionChunksHaveStableOffsetsAndSharedBounds() throws Exception {
        byte[] definitions = new byte[BindingProtocol.DEFINITION_CHUNK_BYTES + 1];
        var frames = new ArrayList<byte[]>();
        BindingProtocol.sendDefinitionChunks(definitions,
            writer -> frames.add(BindingProtocol.frame(BindingProtocol.DEFINITIONS, writer)));
        assertEquals(2, frames.size());
        try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(frames.get(1)))) {
            assertEquals(BindingProtocol.DEFINITIONS, in.readUnsignedByte());
            BindingProtocol.readBodyLength(in);
            assertEquals(definitions.length, in.readInt());
            assertEquals(BindingProtocol.DEFINITION_CHUNK_BYTES, in.readInt());
            assertEquals(1, in.available());
        }
        assertThrows(java.io.IOException.class, () -> BindingProtocol.sendDefinitionChunks(
            new byte[BindingProtocol.MAX_DEFINITION_BYTES + 1], writer -> fail("oversized list was sent")));
    }

    @Test void callbackWireIndicesSurviveReorderingAndLongIds() throws Exception {
        var alpha = new Definition("sample", "a".repeat(500), "name", "group", null, Trigger.SINGLE, Kind.CALLBACK, "");
        var beta = new Definition("sample", "b", "name", "group", null, Trigger.SINGLE, Kind.CALLBACK, "");
        var client = new BindingProtocol.Callbacks(List.of(beta, alpha));
        var server = new BindingProtocol.Callbacks(List.of(alpha, beta));
        byte[] selection = BindingProtocol.encode(out -> client.writeSelection(out, alpha.key()::equals));
        assertEquals(1, selection.length);
        try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(selection))) {
            assertEquals(Set.of(alpha.key()), server.readSelection(in));
        }
        byte[] input = BindingProtocol.encode(out -> client.writeInput(out, beta.key(), true));
        assertEquals(3, input.length);
        try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(input))) {
            server.readInput(in, (key, pressed) -> {
                assertEquals(beta.key(), key);
                assertTrue(pressed);
            });
        }
    }

    @Test void wireHandshakeRejectsPreRevisionRequests() throws Exception {
        var request = new BindingProtocol.Request("zh_cn", true);
        byte[] current = BindingProtocol.encode(request::write);
        try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(current))) {
            assertEquals(request, BindingProtocol.Request.read(in));
        }
        byte[] old = BindingProtocol.encode(out -> {
            out.writeUTF("zh_cn");
            out.writeBoolean(true);
        });
        try (var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(old))) {
            assertThrows(java.io.IOException.class, () -> BindingProtocol.Request.read(in));
        }
    }

    @Test void localRegistryRevisionTracksRegistrationAndRemoval() {
        var registry = RemoteBindings.INSTANCE;
        int before = registry.revision();
        var registration = Erbium.get().registerKey("test", "local_view", "name", "category", Shortcut.parse("J"));
        int registered;
        try (var binding = registration.binding()) {
            registered = registry.revision();
            assertNotEquals(before, registered);
            assertTrue(registry.definitions().stream().anyMatch(def -> def.key().equals("test:local_view")));
        }
        assertNotEquals(registered, registry.revision());
        assertFalse(registry.definitions().stream().anyMatch(def -> def.key().equals("test:local_view")));
    }

    @Test void callbackStateTracksEachPlayerAndConsumesInOrder() {
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();
        var api = Erbium.get();
        var registration = api.registerKey("test", "remote", "name", "category", Shortcut.parse("Alt+B"));
        try (var binding = registration.binding()) {
            var registry = RemoteBindings.INSTANCE;
            assertTrue(registry.input("test:remote", first, true));
            assertTrue(registry.input("test:remote", first, true));
            assertTrue(registry.input("test:remote", second, true));
            assertTrue(binding.isDown(first));
            assertEquals(first, binding.consumePlayer());
            assertEquals(first, binding.uuid());
            assertTrue(binding.consumeClick(second));
            assertEquals(second, binding.uuid());
            assertFalse(binding.consumeClick());
            registry.disconnect(first);
            assertFalse(binding.isDown(first));
            assertTrue(binding.isDown(second));
        }
        assertFalse(RemoteBindings.INSTANCE.input("test:remote", first, true));
    }

    @Test void onlyChangesToBindingBehaviorChangeFingerprint() {
        var callback = new Definition("test", "remote", "name", "category", Shortcut.parse("Alt+B"),
            Trigger.HOLD, Kind.CALLBACK, "");
        var a = new Definition("erbium-server", "example", "first", "group", null, Trigger.SINGLE, Kind.COMMAND, "/a");
        var translated = new Definition(a.owner(), a.id(), "translated", "different", null, a.defaultTrigger(), a.kind(), a.action());
        var b = new Definition(a.owner(), a.id(), a.name(), a.category(), null, a.defaultTrigger(), a.kind(), "/b");
        String fingerprint = RemoteBindings.fingerprint(List.of(a, callback));
        assertEquals(fingerprint, RemoteBindings.fingerprint(List.of(callback, translated)));
        assertNotEquals(fingerprint, RemoteBindings.fingerprint(List.of(callback, b)));
    }

    @Test void windowsDeviceNameUsesPrefixedPaths(@TempDir Path directory) throws Exception {
        var store = new ServerBindingStore(directory, "CON");
        var bindings = List.of(new Definition("test", "remote", "name", "category", Shortcut.parse("B"),
            Trigger.SINGLE, Kind.CALLBACK, "", KeyContext.of("in_game:test/combat")));
        String fingerprint = RemoteBindings.fingerprint(bindings);
        store.prepare(fingerprint);
        assertNull(store.read(fingerprint));
        store.write(fingerprint, bindings);
        assertEquals(bindings, store.read(fingerprint));
        var prefs = new Properties();
        prefs.setProperty("confirmed", fingerprint);
        store.writePreferences(prefs);
        assertEquals(prefs, store.readPreferences());
        assertTrue(Files.isRegularFile(directory.resolve("config/erbium/servers/server_CON.properties")));
        try (var directories = Files.list(directory.resolve(".cache/erbium/servers"))) {
            assertTrue(directories.findFirst().orElseThrow().getFileName().toString().startsWith("server_"));
        }
    }

    @Test void serverApiDeclaresKeyContextsForRemoteBindings() {
        var api = Erbium.get();
        api.declareKeyContexts(Map.of("ctxtest:ability", KeyContext.of("in_game:ctxtest/combat")));
        var registration = api.registerKey("ctxtest", "ability", "name", "category", Shortcut.parse("G"));
        try (var ignored = registration.binding()) {
            var resolved = RemoteBindings.INSTANCE.definitions().stream()
                .filter(d -> d.key().equals("ctxtest:ability")).findFirst().orElseThrow();
            assertEquals(KeyContext.of("in_game:ctxtest/combat"), resolved.context());
        }
    }

    @Test void serverHandleSupportsMultiplayerQueriesBatchingEventsAndCapabilities() {
        var p1 = UUID.randomUUID();
        var p2 = UUID.randomUUID();
        var api = Erbium.get();
        var reg = api.registerKey("mp", "skill", "name", "category", Shortcut.parse("H"));
        var events = new ArrayList<BindingEvent>();
        var transitions = new ArrayList<String>();
        try (var handle = reg.binding();
             var eventSub = handle.onEvent(events::add);
             var listenSub = handle.listen((u, down) -> transitions.add((down ? "+" : "-") + u))) {
            var registry = RemoteBindings.INSTANCE;
            assertFalse(api.isSupported(p1));
            assertFalse(handle.isSupported(p1));
            assertFalse(handle.isEnabled(p1));

            registry.connect(p1, Set.of("mp:skill"));
            registry.connect(p2, Set.of());
            assertTrue(api.isSupported(p1));
            assertTrue(handle.isSupported(p1));
            assertTrue(handle.isEnabled(p1));
            assertTrue(handle.isSupported(p2));
            assertFalse(handle.isEnabled(p2));

            registry.input("mp:skill", p1, true);
            registry.input("mp:skill", p2, true);
            assertEquals(Set.of(p1, p2), handle.pressedPlayers());
            assertTrue(handle.isPressed(p1));
            assertEquals(2, handle.pendingClicks());
            assertEquals(1, handle.pendingClicks(p1));
            assertTrue(handle.heldMillis(p1) >= 0);

            registry.input("mp:skill", p1, false);
            registry.input("mp:skill", p1, true);
            assertEquals(2, handle.pendingClicks(p1));
            assertEquals(2, handle.consumeClicks(p1));
            assertEquals(0, handle.pendingClicks(p1));
            assertEquals(List.of(p2), handle.consumePlayers());
            assertEquals(0, handle.pendingClicks());

            // Disabling while held releases the player cleanly
            registry.setEnabled(p1, Set.of());
            assertFalse(handle.isEnabled(p1));
            assertFalse(handle.isDown(p1));

            // Disconnect releases held player and clears support
            registry.disconnect(p2);
            assertFalse(handle.isSupported(p2));
            assertFalse(handle.isDown(p2));
            assertTrue(events.stream().anyMatch(e -> e.isRelease() && p2.equals(e.player())));
            assertEquals(6, transitions.size());
        } finally {
            RemoteBindings.INSTANCE.disconnect(p1);
        }
    }

    @Test void clientHandleSupportsBatchingHoldTimeAndEvents() {
        var player = UUID.randomUUID();
        var external = new ExternalBindings(() -> player);
        var reg = external.register("clientmod", "dash", "name", "category", Shortcut.parse("V"), new Action.KeyState());
        var state = external.entries().get(0).state();
        var phases = new ArrayList<BindingEvent.Phase>();
        try (var handle = reg.binding();
             var sub = handle.onEvent(e -> phases.add(e.phase()))) {
            state.press();
            state.release();
            state.press();
            assertEquals(2, handle.pendingClicks());
            assertTrue(handle.heldMillis() >= 0);
            assertEquals(2, handle.consumeClicks());
            assertEquals(0, handle.pendingClicks());
            state.release();
            assertEquals(0L, handle.heldMillis());
            assertEquals(List.of(BindingEvent.Phase.PRESS, BindingEvent.Phase.RELEASE,
                BindingEvent.Phase.PRESS, BindingEvent.Phase.RELEASE), phases);
        }
    }
}
