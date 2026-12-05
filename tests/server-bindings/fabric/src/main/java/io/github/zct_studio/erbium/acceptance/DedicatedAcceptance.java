// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.acceptance;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.server.Erbium;
import io.github.zct_studio.erbium.api.server.SBindingHandle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.minecraft.server.dedicated.DedicatedServer;

public final class DedicatedAcceptance implements DedicatedServerModInitializer {
    private static SBindingHandle handle;
    private static UUID pressed;
    private static boolean released;

    @Override public void onInitializeServer() {
        if (!Boolean.getBoolean("erbium.serverBindingAcceptance")) return;
        handle = Erbium.get().registerKey("erbium_acceptance", "callback", "Acceptance callback",
            "Acceptance tests", Shortcut.parse("F8")).binding();
    }

    public static void tick(DedicatedServer server) throws IOException {
        if (handle == null) return;
        Path root = server.getServerDirectory();
        if (Files.exists(root.resolve("acceptance-stop"))) {
            server.halt(false);
            return;
        }
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        var player = players.getFirst();
        var scoreboard = server.getScoreboard();
        var objective = scoreboard.getObjective("erbium_check");
        if (objective == null) {
            var source = server.createCommandSourceStack();
            server.getCommands().performPrefixedCommand(source, "scoreboard objectives add erbium_check trigger");
            server.getCommands().performPrefixedCommand(source, "scoreboard players enable " + player.getScoreboardName() + " erbium_check");
            Files.writeString(root.resolve("acceptance-ready"), "");
            return;
        }
        if (pressed == null && handle.isDown(player.getUUID())) {
            pressed = handle.consumePlayer();
            Files.writeString(root.resolve("acceptance-pressed"), pressed.toString());
        }
        if (pressed != null && !released && !handle.isDown(pressed)) {
            released = true;
            Files.writeString(root.resolve("acceptance-released"), "");
        }
        var score = scoreboard.getPlayerScoreInfo(player, objective);
        if (score != null && score.value() == 137 && !Files.exists(root.resolve("acceptance-score"))) {
            Files.writeString(root.resolve("acceptance-score"), "137");
        }
    }
}
