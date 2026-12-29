// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.KeyContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ServerBindingConfigTest {
    @Test void readsOwnerCommandsAndRedirectsFromServerJson(@TempDir Path root) throws IOException {
        assertTrue(ServerBindingConfig.read(root).commands().isEmpty());
        assertTrue(ServerBindingConfig.read(root).redirects().isEmpty());
        Path file = root.resolve("config/erbium/server.json");
        Files.writeString(file, """
            {
              "refreshCooldownSeconds": 30,
              "commands": [{"id":"owner","name":"Owner mapping","key":"F9","msg":"/trigger erbium_check set 137","context":"IN_GAME"}],
              "redirects": [{"id":"jump_macro","name":"Jump macro","key":"R","target":"key.keyboard.space","context":["in_game:server/movement"]}]
            }
            """);
        var config = ServerBindingConfig.read(root);
        assertEquals(30, config.refreshCooldownSeconds());
        assertEquals(2, config.bindings().size());
        var mapping = config.commands().get(0);
        assertEquals("erbium-server:owner", mapping.key());
        assertEquals(RemoteBindings.Kind.COMMAND, mapping.kind());
        assertEquals("/trigger erbium_check set 137", mapping.action());
        assertEquals(KeyContext.IN_GAME, mapping.context());
        var redirect = config.redirects().get(0);
        assertEquals("erbium-server:jump_macro", redirect.key());
        assertEquals(RemoteBindings.Kind.REDIRECT, redirect.kind());
        assertEquals("key.keyboard.space", redirect.action());
        assertEquals(KeyContext.of("in_game:server/movement"), redirect.context());
        Files.writeString(file, """
            {"commands":[{"id":"owner","msg":"not a command"}]}
            """);
        assertThrows(IOException.class, () -> ServerBindingConfig.read(root));
    }
}
