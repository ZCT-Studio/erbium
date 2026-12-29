// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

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
            registerLegacyForgeWheelHud(loader);
        } catch (ClassNotFoundException | NoClassDefFoundError dedicatedServer) {
            // The mod list is available only on clients.
        } catch (ReflectiveOperationException failure) {
            ErbiumLog.warn("Cannot register the Erbium config screen on Forge", failure);
        }
    }

    private static void registerLegacyForgeWheelHud(ClassLoader loader) {
        try {
            Class.forName("net.minecraftforge.client.gui.overlay.ForgeGui", false, loader);
            Class<?> forgeClass = Class.forName("net.minecraftforge.common.MinecraftForge", false, loader);
            Object eventBus = forgeClass.getField("EVENT_BUS").get(null);
            Class<?> postClass = Class.forName("net.minecraftforge.client.event.RenderGuiEvent$Post", false, loader);
            var getGuiGraphics = postClass.getMethod("getGuiGraphics");
            Class<?> guiGraphicsClass = getGuiGraphics.getReturnType();
            var renderWheelHud = ClientErbium.class.getMethod("renderWheelHud", guiGraphicsClass);
            java.util.function.Consumer<Object> listener = event -> {
                ClientErbium client = ClientErbium.existing();
                if (client == null || !client.isWheelOpen()) return;
                try {
                    Object graphics = getGuiGraphics.invoke(event);
                    if (graphics != null) renderWheelHud.invoke(client, graphics);
                } catch (ReflectiveOperationException failure) {
                    ErbiumLog.warn("Cannot render Erbium wheel HUD on ForgeGui", failure);
                }
            };
            Class<?> priorityClass = Class.forName("net.minecraftforge.eventbus.api.EventPriority", false, loader);
            Object normal = priorityClass.getField("NORMAL").get(null);
            try {
                eventBus.getClass()
                    .getMethod("addListener", priorityClass, boolean.class, Class.class, java.util.function.Consumer.class)
                    .invoke(eventBus, normal, false, postClass, listener);
            } catch (NoSuchMethodException fallback) {
                eventBus.getClass()
                    .getMethod("addListener", Class.class, java.util.function.Consumer.class)
                    .invoke(eventBus, postClass, listener);
            }
        } catch (ClassNotFoundException | NoClassDefFoundError notLegacyForge) {
            // Forge 1.21+ vanilla is ok
        } catch (ReflectiveOperationException failure) {
            ErbiumLog.warn("Cannot register Erbium wheel HUD listener on Forge", failure);
        }
    }
}
