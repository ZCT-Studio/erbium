// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.forge;

import io.github.zct_studio.erbium.MinecraftLog;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.core.ErbiumLog;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.common.Mod;

@Mod("erbium")
public final class ForgeEntrypoint {
    public ForgeEntrypoint() {
        MinecraftLog.install();
        try {
            ClassLoader loader = ForgeEntrypoint.class.getClassLoader();
            Class.forName("net.minecraft.client.gui.screens.Screen", false, loader);
            Class<?> factory = Class.forName("net.minecraftforge.client.ConfigScreenHandler$ConfigScreenFactory", false, loader);
            Class<?> context = Class.forName("net.minecraftforge.fml.ModLoadingContext", false, loader);
            var constructor = factory.getConstructor(BiFunction.class);
            BiFunction<Object, Object, Object> open = (minecraft, parent) -> ClientErbium.openBindings((Screen) parent);
            Supplier<Object> extension = () -> {
                try {
                    return constructor.newInstance(open);
                } catch (ReflectiveOperationException failure) {
                    throw new IllegalStateException("Cannot create the Erbium config screen factory", failure);
                }
            };
            context.getMethod("registerExtensionPoint", Class.class, Supplier.class)
                .invoke(context.getMethod("get").invoke(null), factory, extension);
        } catch (ClassNotFoundException | NoClassDefFoundError dedicatedServer) {
            // The mod list is available only on clients.
        } catch (ReflectiveOperationException failure) {
            ErbiumLog.warn("Cannot register the Erbium config screen on Forge", failure);
        }
    }
}
