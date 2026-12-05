// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.api.Erbium.Status;
import io.github.zct_studio.erbium.api.Erbium.Trigger;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.server.Erbium;
import io.github.zct_studio.erbium.api.server.SBindingHandle;
import io.github.zct_studio.erbium.core.RemoteBindings.Kind;
import io.github.zct_studio.erbium.core.ServerBindingStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import java.nio.file.Path;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class ServerBindingAcceptance implements ClientModInitializer {
    private static final boolean ENABLED = Boolean.getBoolean("erbium.serverBindingAcceptance");
    private static final boolean BUKKIT = Boolean.getBoolean("erbium.bukkitAcceptance");
    private static final String ADDRESS = System.getProperty("erbium.acceptanceAddress");
    private static final Path ROOT = ADDRESS == null ? null : Path.of(System.getProperty("erbium.acceptanceServerRoot"));
    private static final String CALLBACK = "erbium_acceptance:callback";
    private static final String MAPPING = "erbium-server:owner";
    private static final String OBJECTIVE = "erbium_check";
    private static final String COMMAND = "/trigger " + OBJECTIVE + " set 137";

    private enum Stage { TITLE, REVIEW, JOIN, SCORE_SETUP, PRESS, RELEASE, COMMAND, DONE }

    private static SBindingHandle handle;
    private static Stage stage = Stage.TITLE;
    private static long deadline;
    private static UUID playerId;
    private static String fingerprint;
    private static CompletableFuture<Void> objectiveReady;
    private static CompletableFuture<Integer> score;

    @Override public void onInitializeClient() {
        if (!ENABLED || ADDRESS != null) return;
        var registration = Erbium.get().registerKey("erbium_acceptance", "callback", "Acceptance callback",
            "Acceptance tests", Shortcut.parse("F8"), Trigger.SINGLE);
        check(registration.status() == Status.REGISTERED, "Server API rejected the callback");
        handle = registration.binding();
    }

    public static void tick(Minecraft minecraft) throws IOException {
        if (!ENABLED) return;
        if (deadline == 0) deadline = System.nanoTime() + Duration.ofSeconds(150).toNanos();
        check(stage == Stage.DONE || System.nanoTime() - deadline < 0, "Timed out at " + stage);
        var client = ClientErbium.get();
        var remote = client.remote();
        switch (stage) {
            case TITLE -> {
                if (!(client.currentScreen() instanceof TitleScreen title)) return;
                if (ADDRESS != null) {
                    stage = Stage.REVIEW;
                    ConnectScreen.startConnecting(title, minecraft, ServerAddress.parseString(ADDRESS),
                        new ServerData("Erbium acceptance", ADDRESS, ServerData.Type.OTHER), false, null);
                    return;
                }
                var config = minecraft.gameDirectory.toPath().resolve("config/erbium/server.json");
                Files.createDirectories(config.getParent());
                Files.writeString(config, """
                    {"commands":[{"id":"owner","name":"Owner mapping","category":"Acceptance tests",
                      "key":"F9","trigger":"SINGLE","msg":"%s"}]}
                    """.formatted(COMMAND), StandardOpenOption.CREATE_NEW);
                stage = Stage.REVIEW;
                minecraft.createWorldOpenFlows().createFreshLevel("erbium-acceptance",
                    new LevelSettings("Erbium acceptance", GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                        false, WorldDataConfiguration.DEFAULT), WorldOptions.defaultWithRandomSeed(),
                    WorldPresets::createNormalWorldDimensions, title);
            }
            case REVIEW -> {
                check(BUKKIT || minecraft.player == null, "Entered the world without receiving a binding review");
                if (!(client.currentScreen() instanceof ErbiumScreen screen)) return;
                if (BUKKIT) {
                    var mapping = remote.definitions().stream().filter(binding -> binding.key().equals(MAPPING)).findFirst().orElseThrow();
                    check(mapping.kind() == Kind.COMMAND && Shortcut.parse("F9").equals(mapping.defaultShortcut())
                        && mapping.action().equals("/me ERBIUM_PAPER_ACCEPTANCE"), "Incorrect Bukkit command mapping");
                    remote.select(java.util.List.of(MAPPING), true);
                    pressButton(screen, "server_continue");
                    stage = Stage.JOIN;
                    return;
                }
                var callback = remote.definitions().stream().filter(binding -> binding.key().equals(CALLBACK)).findFirst().orElseThrow();
                check(callback.kind() == Kind.CALLBACK && Shortcut.parse("F8").equals(callback.defaultShortcut())
                    && callback.defaultTrigger() == Trigger.SINGLE, "Client received incorrect callback metadata");
                var command = remote.definitions().stream().filter(binding -> binding.key().equals(MAPPING)).findFirst().orElseThrow();
                check(command.kind() == Kind.COMMAND && Shortcut.parse("F9").equals(command.defaultShortcut())
                    && command.defaultTrigger() == Trigger.SINGLE && COMMAND.equals(command.action()),
                    "Client received incorrect owner command metadata");
                check(remote.selected(CALLBACK) && !remote.selected(MAPPING), "Unexpected review defaults for mod binding and owner command");
                fingerprint = io.github.zct_studio.erbium.core.RemoteBindings.fingerprint(remote.definitions());
                System.out.println("[Erbium acceptance] Client received both bindings before entering the world");
                remote.select(java.util.List.of(MAPPING), true);
                pressButton(screen, "server_continue");
                stage = Stage.JOIN;
            }
            case JOIN -> {
                if (minecraft.player == null || client.currentScreen() != null) return;
                if (BUKKIT) {
                    if (!remote.active()) return;
                    key(client, InputConstants.KEY_F9, InputConstants.PRESS);
                    key(client, InputConstants.KEY_F9, InputConstants.RELEASE);
                    stage = Stage.COMMAND;
                    return;
                }
                check(remote.active(), "Remote bindings were lost during entry to the world");
                var store = new ServerBindingStore(minecraft.gameDirectory.toPath(), ADDRESS == null ? "local" : ADDRESS);
                check(store.read(fingerprint) != null, "Client did not persist the binding cache");
                var preferences = store.readPreferences();
                check(fingerprint.equals(preferences.getProperty("confirmed"))
                    && "true".equals(preferences.getProperty(CALLBACK + ".enabled"))
                    && "true".equals(preferences.getProperty(MAPPING + ".enabled")), "Client did not save its confirmation");
                playerId = minecraft.player.getUUID();
                if (ROOT != null) {
                    stage = Stage.SCORE_SETUP;
                    return;
                }
                var server = minecraft.getSingleplayerServer();
                objectiveReady = server.submit(() -> {
                    var player = server.getPlayerList().getPlayer(playerId);
                    var source = server.createCommandSourceStack();
                    server.getCommands().performPrefixedCommand(source, "scoreboard objectives add " + OBJECTIVE + " trigger");
                    server.getCommands().performPrefixedCommand(source,
                        "scoreboard players enable " + player.getScoreboardName() + " " + OBJECTIVE);
                });
                stage = Stage.SCORE_SETUP;
            }
            case SCORE_SETUP -> {
                if (ROOT != null ? !Files.exists(ROOT.resolve("acceptance-ready")) : !objectiveReady.isDone()) return;
                if (objectiveReady != null) objectiveReady.join();
                key(client, InputConstants.KEY_F8, InputConstants.PRESS);
                stage = Stage.PRESS;
            }
            case PRESS -> {
                if (ROOT != null) {
                    Path proof = ROOT.resolve("acceptance-pressed");
                    if (!Files.exists(proof) || Files.size(proof) == 0) return;
                    check(playerId.toString().equals(Files.readString(proof)), "Dedicated server returned the wrong UUID");
                } else {
                    if (!handle.isDown(playerId)) return;
                    check(playerId.equals(handle.consumePlayer()), "Server callback returned the wrong player UUID");
                    check(handle.consumePlayer() == null, "Server callback recorded duplicate clicks");
                }
                key(client, InputConstants.KEY_F8, InputConstants.RELEASE);
                stage = Stage.RELEASE;
            }
            case RELEASE -> {
                if (ROOT != null ? !Files.exists(ROOT.resolve("acceptance-released")) : handle.isDown(playerId)) return;
                System.out.println("[Erbium acceptance] Server callback verified press, player UUID and release");
                key(client, InputConstants.KEY_F9, InputConstants.PRESS);
                key(client, InputConstants.KEY_F9, InputConstants.RELEASE);
                stage = Stage.COMMAND;
            }
            case COMMAND -> {
                if (BUKKIT) {
                    if (Files.readString(ROOT.resolve("logs/latest.log")).contains("ERBIUM_PAPER_ACCEPTANCE")) {
                        Files.writeString(minecraft.gameDirectory.toPath().resolve("acceptance-passed.txt"),
                            "PASS: Bukkit owner command delivery and execution");
                        stage = Stage.DONE;
                        minecraft.stop();
                    }
                    return;
                }
                if (score != null && !score.isDone()) return;
                if (ROOT != null ? Files.exists(ROOT.resolve("acceptance-score")) : score != null && score.join() == 137) {
                    String result = "PASS: remote callback, player UUID, release, owner mapping delivery, server scoreboard value 137";
                    Files.writeString(minecraft.gameDirectory.toPath().resolve("acceptance-passed.txt"), result);
                    System.out.println("[Erbium acceptance] " + result);
                    stage = Stage.DONE;
                    if (handle != null) handle.close();
                    if (ROOT != null && !Boolean.getBoolean("erbium.acceptanceKeepServer")) {
                        Files.writeString(ROOT.resolve("acceptance-stop"), "");
                    }
                    minecraft.stop();
                    return;
                }
                if (ROOT != null) return;
                var server = minecraft.getSingleplayerServer();
                score = server.submit(() -> {
                    var scoreboard = server.getScoreboard();
                    var player = server.getPlayerList().getPlayer(playerId);
                    var info = scoreboard.getPlayerScoreInfo(player, scoreboard.getObjective(OBJECTIVE));
                    return info == null ? 0 : info.value();
                });
            }
            case DONE -> { }
        }
    }

    private static void pressButton(Screen screen, String label) {
        String text = ErbiumScreen.label(label).getString();
        var button = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(widget -> widget.visible && widget.getMessage().getString().equals(text)).findFirst().orElseThrow();
        button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
    }

    private static void key(ClientErbium client, int code, int action) {
        var event = new KeyEvent(code, 0, 0);
        client.input(InputConstants.getKey(event).getName(), action, event);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
