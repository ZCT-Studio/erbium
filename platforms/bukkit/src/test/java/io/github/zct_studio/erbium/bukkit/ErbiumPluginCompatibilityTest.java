// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.bukkit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

class ErbiumPluginCompatibilityTest {
    @Test
    void pluginBytecodeAvoidsDirectPaperOnlyReferences() throws IOException {
        try (InputStream stream = ErbiumPlugin.class.getResourceAsStream("ErbiumPlugin.class")) {
            assertNotNull(stream, "ErbiumPlugin.class must be readable");
            String raw = new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
            assertFalse(raw.contains("io/papermc/"), "ErbiumPlugin must not directly reference io.papermc.* for CraftBukkit/Spigot compatibility");
            assertFalse(raw.contains("net/kyori/"), "ErbiumPlugin must not directly reference net.kyori.* for CraftBukkit/Spigot compatibility");
        }
    }

    @Test
    void pluginDescriptorDeclaresWideApiVersionAndFoliaSupport() throws IOException {
        try (InputStream stream = ErbiumPlugin.class.getResourceAsStream("/plugin.yml")) {
            assertNotNull(stream, "plugin.yml must be present on classpath");
            String yml = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(yml.contains("api-version: '1.20'"), "plugin.yml must declare api-version '1.20' for 1.20+ Bukkit/Spigot/Paper/Purpur/Folia");
            assertTrue(yml.contains("folia-supported: true"), "plugin.yml must declare folia-supported: true");
        }
    }

    @Test
    void entitySchedulerMethodHandlesInvokeOnPaperAndFolia() throws Throwable {
        Field getterField = ErbiumPlugin.class.getDeclaredField("PLAYER_SCHEDULER");
        Field runField = ErbiumPlugin.class.getDeclaredField("ENTITY_SCHEDULER_RUN");
        getterField.setAccessible(true);
        runField.setAccessible(true);
        MethodHandle getter = (MethodHandle) getterField.get(null);
        MethodHandle run = (MethodHandle) runField.get(null);
        assertNotNull(getter, "PLAYER_SCHEDULER must be resolved on Paper/Folia");
        assertNotNull(run, "ENTITY_SCHEDULER_RUN must be resolved on Paper/Folia");

        AtomicBoolean ran = new AtomicBoolean();
        EntityScheduler scheduler = (EntityScheduler) Proxy.newProxyInstance(
            EntityScheduler.class.getClassLoader(),
            new Class<?>[]{EntityScheduler.class},
            (proxy, method, args) -> {
                if ("run".equals(method.getName())) {
                    @SuppressWarnings("unchecked")
                    Consumer<Object> task = (Consumer<Object>) args[1];
                    task.accept(null);
                }
                return null;
            }
        );
        Player player = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (proxy, method, args) -> "getScheduler".equals(method.getName()) ? scheduler : null
        );
        Object resolved = getter.invoke(player);
        assertNotNull(resolved);
        Consumer<Object> consumer = task -> ran.set(true);
        run.invoke(resolved, (Plugin) null, consumer, (Runnable) null);
        assertTrue(ran.get(), "EntityScheduler.run handle must execute the scheduled callback");
    }
}
