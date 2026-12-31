// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.neoforge;

import io.github.zct_studio.erbium.MinecraftLog;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.core.ErbiumLog;
import java.lang.reflect.Proxy;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(value = "erbium", dist = Dist.CLIENT)
public final class NeoForgeClientEntrypoint {
    public NeoForgeClientEntrypoint(ModContainer container) {
        MinecraftLog.install();
        registerConfigScreen(container);
    }

    private static void registerConfigScreen(ModContainer container) {
        try {
            Class<?> factory = Class.forName("net.neoforged.neoforge.client.gui.IConfigScreenFactory", false,
                NeoForgeClientEntrypoint.class.getClassLoader());
            Object extension = Proxy.newProxyInstance(factory.getClassLoader(), new Class<?>[]{factory},
                (proxy, method, args) -> switch (method.getName()) {
                    case "createScreen" -> ClientErbium.openBindings((Screen) args[1]);
                    case "toString" -> "Erbium config screen factory";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.toString());
                });
            ModContainer.class.getMethod("registerExtensionPoint", Class.class, Supplier.class)
                .invoke(container, factory, (Supplier<Object>) () -> extension);
        } catch (ReflectiveOperationException failure) {
            ErbiumLog.warn("Cannot register the Erbium config screen on NeoForge", failure);
        }
    }
}
