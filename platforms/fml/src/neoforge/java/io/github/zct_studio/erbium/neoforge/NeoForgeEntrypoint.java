// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.neoforge;

import com.mojang.logging.LogUtils;
import io.github.zct_studio.erbium.network.BindingPayload;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;
import io.github.zct_studio.erbium.client.ClientErbium;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod("erbium")
public final class NeoForgeEntrypoint {
    private static final Logger LOGGER = LogUtils.getLogger();

    public NeoForgeEntrypoint(ModContainer container) {
        registerOptionalPayloadChannel(container);
        registerConfigScreen(container);
    }

    private static void registerConfigScreen(ModContainer container) {
        try {
            ClassLoader loader = NeoForgeEntrypoint.class.getClassLoader();
            Class.forName("net.minecraft.client.gui.screens.Screen", false, loader);
            Class<?> factory = loadGameClass("net.neoforged.neoforge.client.gui.IConfigScreenFactory", loader);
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
        } catch (ClassNotFoundException | NoClassDefFoundError dedicatedServer) {
            // The mod list is available only on clients.
        } catch (ReflectiveOperationException failure) {
            LOGGER.warn("Cannot register the Erbium config screen on NeoForge", failure);
        }
    }

    private static Class<?> loadGameClass(String name, ClassLoader fallback) throws ClassNotFoundException {
        ClassLoader[] loaders = {
            NeoForgeEntrypoint.class.getClassLoader(),
            Thread.currentThread().getContextClassLoader(),
            fallback
        };
        for (ClassLoader loader : loaders) {
            if (loader == null) continue;
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException ignored) {
            }
        }
        throw new ClassNotFoundException(name);
    }

    private static void registerOptionalPayloadChannel(ModContainer container) {
        try {
            Object modBus = ModContainer.class.getMethod("getEventBus").invoke(container);
            if (modBus == null) {
                LOGGER.warn("NeoForge ModContainer returned a null event bus; Erbium payload channel was not registered");
                return;
            }
            ClassLoader busLoader = modBus.getClass().getClassLoader();
            Class<?> eventClass = loadGameClass("net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent", busLoader);
            Class<?> handlerClass = loadGameClass("net.neoforged.neoforge.network.handling.IPayloadHandler", busLoader);
            Object noopHandler = Proxy.newProxyInstance(
                handlerClass.getClassLoader(),
                new Class<?>[]{handlerClass},
                (proxy, method, args) -> null
            );
            Consumer<Object> listener = event -> {
                try {
                    Object registrar = eventClass.getMethod("registrar", String.class).invoke(event, "1");
                    Object optional = registrar.getClass().getMethod("optional").invoke(registrar);
                    try {
                        optional.getClass()
                            .getMethod("commonBidirectional", CustomPacketPayload.Type.class, StreamCodec.class, handlerClass, handlerClass)
                            .invoke(optional, BindingPayload.TYPE, BindingPayload.STREAM_CODEC, noopHandler, noopHandler);
                    } catch (NoSuchMethodException legacy) {
                        optional.getClass()
                            .getMethod("commonBidirectional", CustomPacketPayload.Type.class, StreamCodec.class, handlerClass)
                            .invoke(optional, BindingPayload.TYPE, BindingPayload.STREAM_CODEC, noopHandler);
                    }
                } catch (ReflectiveOperationException failure) {
                    throw new IllegalStateException("Cannot register Erbium payload channel on NeoForge", failure);
                }
            };
            modBus.getClass().getMethod("addListener", Class.class, Consumer.class).invoke(modBus, eventClass, listener);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot subscribe to NeoForge RegisterPayloadHandlersEvent", failure);
        }
    }
}
