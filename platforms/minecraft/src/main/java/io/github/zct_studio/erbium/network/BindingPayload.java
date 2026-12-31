// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.network;

import io.github.zct_studio.erbium.core.BindingProtocol;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
//? if !(mc < 26)
import net.minecraft.resources.Identifier;
//? end
//? if mc >= 1.20.5
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BindingPayload(int kind, byte[] data) implements CustomPacketPayload {
    private static final Type<RegisterChannel> REGISTER_TYPE = packetType("minecraft", "register");
    public static final Type<BindingPayload> TYPE = packetType(BindingProtocol.NAMESPACE, BindingProtocol.PATH);

    private static <T extends CustomPacketPayload> Type<T> packetType(String namespace, String path) {
        //? if mc < 26
        try {
            var constructor = Type.class.getConstructors()[0];
            var idClass = constructor.getParameterTypes()[0];
            //? if mc >= 1.21
            //? if loader == fabric
            String factory = net.fabricmc.loader.api.FabricLoader.getInstance().getMappingResolver().mapMethodName(
                "intermediary", "net.minecraft.class_2960", "method_60655", "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/class_2960;");
            //? else
//?~             String factory = "fromNamespaceAndPath";
            //? end
            var id = idClass.getMethod(factory, String.class, String.class)
                .invoke(null, namespace, path);
            //? else
//?~             var id = idClass.getConstructor(String.class, String.class).newInstance(namespace, path);
            //? end
            @SuppressWarnings("unchecked")
            Type<T> type = (Type<T>) constructor.newInstance(id);
            return type;
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot create the Erbium packet type", failure);
        }
        //? else
//?~         return new Type<>(Identifier.fromNamespaceAndPath(namespace, path));
        //? end
    }
    public static final int HELLO = BindingProtocol.HELLO, REQUEST = BindingProtocol.REQUEST,
        DEFINITIONS = BindingProtocol.DEFINITIONS, READY = BindingProtocol.READY, FAILURE = BindingProtocol.FAILURE,
        INPUT = BindingProtocol.INPUT, REFRESH = BindingProtocol.REFRESH, STATE = BindingProtocol.STATE;
    public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, BindingPayload> STREAM_CODEC =
        CustomPacketPayload.codec(BindingPayload::write, BindingPayload::new);
    private static final java.lang.invoke.MethodHandle FORGE_ADD_CHANNELS = forgeAddChannels();
    private static final java.lang.invoke.MethodHandle FORGE_PAYLOAD_FACTORY = forgePayloadFactory();
    private static final java.lang.invoke.MethodHandle NEOFORGE_REGISTER_CTOR = neoforgeRegisterCtor();
    private static final Object FABRIC_REGISTER_TYPE = fabricRegisterType();
    private static final java.lang.invoke.MethodHandle FABRIC_REGISTER_CTOR = fabricRegisterCtor();
    private static final boolean HAS_LOADER_REGISTER =
        FORGE_ADD_CHANNELS != null || FORGE_PAYLOAD_FACTORY != null
            || NEOFORGE_REGISTER_CTOR != null || FABRIC_REGISTER_CTOR != null;

    private static Class<?> findLoaderClass(String name) {
        ClassLoader[] loaders = {
            BindingPayload.class.getClassLoader(),
            net.minecraft.network.Connection.class.getClassLoader(),
            Thread.currentThread().getContextClassLoader()
        };
        for (ClassLoader loader : loaders) {
            if (loader == null) continue;
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException ignored) {
            }
        }
        return null;
    }

    private static java.lang.invoke.MethodHandle forgeAddChannels() {
        var manager = findLoaderClass("net.minecraftforge.network.ChannelListManager");
        if (manager == null) return null;
        try {
            return java.lang.invoke.MethodHandles.publicLookup().unreflect(
                manager.getMethod("addChannels", net.minecraft.network.Connection.class, java.util.Collection.class));
        } catch (ReflectiveOperationException failure) {
            return null;
        }
    }

    private static java.lang.invoke.MethodHandle forgePayloadFactory() {
        var payload = findLoaderClass("net.minecraftforge.network.ForgePayload");
        if (payload == null) return null;
        try {
            return java.lang.invoke.MethodHandles.publicLookup().unreflect(
                payload.getMethod("create", registrationId().getClass(), java.util.function.Consumer.class));
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot access Forge's registration payload factory", failure);
        }
    }

    private static java.lang.invoke.MethodHandle neoforgeRegisterCtor() {
        var payload = findLoaderClass("net.neoforged.neoforge.network.payload.MinecraftRegisterPayload");
        if (payload == null) return null;
        try {
            return java.lang.invoke.MethodHandles.publicLookup().unreflectConstructor(
                payload.getConstructor(java.util.Set.class));
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot access NeoForge's MinecraftRegisterPayload constructor", failure);
        }
    }

    private static Object fabricRegisterType() {
        var payload = findLoaderClass("net.fabricmc.fabric.impl.networking.RegistrationPayload");
        if (payload == null) return null;
        try {
            return payload.getField("REGISTER").get(null);
        } catch (ReflectiveOperationException failure) {
            return null;
        }
    }

    private static java.lang.invoke.MethodHandle fabricRegisterCtor() {
        if (FABRIC_REGISTER_TYPE == null) return null;
        var payload = findLoaderClass("net.fabricmc.fabric.impl.networking.RegistrationPayload");
        if (payload == null) return null;
        try {
            return java.lang.invoke.MethodHandles.publicLookup().unreflectConstructor(
                payload.getConstructor(Type.class, List.class));
        } catch (ReflectiveOperationException failure) {
            return null;
        }
    }

    private static Object registrationId() throws ReflectiveOperationException {
        //? if mc < 26
        return Type.class.getRecordComponents()[0].getAccessor().invoke(REGISTER_TYPE);
        //? else
//?~         return REGISTER_TYPE.id();
        //? end
    }

    private static Object channelId() throws ReflectiveOperationException {
        //? if mc < 26
        return Type.class.getRecordComponents()[0].getAccessor().invoke(TYPE);
        //? else
//?~         return TYPE.id();
        //? end
    }

    public static CustomPacketPayload channelRegistration() {
        if (NEOFORGE_REGISTER_CTOR != null) {
            try {
                return (CustomPacketPayload) NEOFORGE_REGISTER_CTOR.invoke(java.util.Set.of(channelId()));
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("Cannot create a NeoForge registration payload", failure);
            }
        }
        if (FABRIC_REGISTER_CTOR != null) {
            try {
                return (CustomPacketPayload) FABRIC_REGISTER_CTOR.invoke(FABRIC_REGISTER_TYPE, List.of(channelId()));
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("Cannot create a Fabric API registration payload", failure);
            }
        }
        if (FORGE_PAYLOAD_FACTORY != null) {
            try {
                return (CustomPacketPayload) FORGE_PAYLOAD_FACTORY.invoke(registrationId(),
                    (java.util.function.Consumer<FriendlyByteBuf>) new RegisterChannel()::write);
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("Cannot create a Forge registration payload", failure);
            }
        }
        return new RegisterChannel();
    }

    public static void sendChannelRegistration(net.minecraft.network.Connection connection) {
        if (FORGE_ADD_CHANNELS != null) {
            try {
                FORGE_ADD_CHANNELS.invoke(connection, List.of(channelId()));
                return;
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("Cannot advertise Erbium channel through Forge ChannelListManager", failure);
            }
        }
        connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(channelRegistration()));
    }

    private record RegisterChannel() implements CustomPacketPayload {
        private static final byte[] CHANNEL = BindingProtocol.CHANNEL.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        @Override public Type<RegisterChannel> type() { return REGISTER_TYPE; }

        private void write(FriendlyByteBuf buffer) { buffer.writeBytes(CHANNEL); }

        private static RegisterChannel read(FriendlyByteBuf buffer) {
            buffer.skipBytes(buffer.readableBytes());
            return new RegisterChannel();
        }
    }

    private static final int MAX_BYTES = BindingProtocol.MAX_BODY_BYTES;

    public BindingPayload {
        if (data.length > MAX_BYTES) throw new IllegalArgumentException("Erbium binding payload is too large");
    }

    @Override public Type<BindingPayload> type() { return TYPE; }

    private BindingPayload(FriendlyByteBuf input) {
        this(input.readUnsignedByte(), input.readByteArray(MAX_BYTES));
    }

    private void write(FriendlyByteBuf output) {
        output.writeByte(kind).writeByteArray(data);
    }

    public static List<TypeAndCodec<? super FriendlyByteBuf, ?>> add(
            List<TypeAndCodec<? super FriendlyByteBuf, ?>> entries) {
        var result = new ArrayList<>(entries);
        result.add(new TypeAndCodec<>(TYPE, STREAM_CODEC));
        // Only register minecraft:register for outgoing serverbound packets on loaders without native channel registration.
        // ClientboundCustomPayloadPacket must never hijack incoming minecraft:register payloads (breaks Forge's ChannelListManager).
        boolean serverbound = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(frames ->
            frames.limit(5).anyMatch(frame -> frame.getDeclaringClass() == net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket.class));
        if (serverbound && !HAS_LOADER_REGISTER) {
            result.add(new TypeAndCodec<>(REGISTER_TYPE, CustomPacketPayload.codec(RegisterChannel::write, RegisterChannel::read)));
        }
        return result;
    }
}
//? elif mc >= 1.20.2
//?~ import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?~ import net.minecraft.resources.ResourceLocation;
//?~
//?~ public record BindingPayload(int kind, byte[] data) implements CustomPacketPayload {
//?~     public static final int HELLO = BindingProtocol.HELLO, REQUEST = BindingProtocol.REQUEST,
//?~         DEFINITIONS = BindingProtocol.DEFINITIONS, READY = BindingProtocol.READY, FAILURE = BindingProtocol.FAILURE,
//?~         INPUT = BindingProtocol.INPUT, REFRESH = BindingProtocol.REFRESH, STATE = BindingProtocol.STATE;
//?~     public static final ResourceLocation CHANNEL_ID = new ResourceLocation(BindingProtocol.NAMESPACE, BindingProtocol.PATH);
//?~     private static final ResourceLocation REGISTER_ID = new ResourceLocation("minecraft", "register");
//?~     private static final int MAX_BYTES = BindingProtocol.MAX_BODY_BYTES;
//?~
//?~     public BindingPayload {
//?~         if (data.length > MAX_BYTES) throw new IllegalArgumentException("Erbium binding payload is too large");
//?~     }
//?~
//?~     @Override public ResourceLocation id() { return CHANNEL_ID; }
//?~
//?~     @Override public void write(FriendlyByteBuf output) {
//?~         output.writeByte(kind);
//?~         output.writeByteArray(data);
//?~     }
//?~
//?~     public static BindingPayload read(FriendlyByteBuf input) {
//?~         return new BindingPayload(input.readUnsignedByte(), input.readByteArray(MAX_BYTES));
//?~     }
//?~
//?~     public static CustomPacketPayload channelRegistration() {
//?~         return new RegisterChannel();
//?~     }
//?~
//?~     private record RegisterChannel() implements CustomPacketPayload {
//?~         private static final byte[] CHANNEL = BindingProtocol.CHANNEL.getBytes(java.nio.charset.StandardCharsets.UTF_8);
//?~         @Override public ResourceLocation id() { return REGISTER_ID; }
//?~         @Override public void write(FriendlyByteBuf buffer) { buffer.writeBytes(CHANNEL); }
//?~     }
//?~ }
//? else
//?~ public record BindingPayload(int kind, byte[] data) {
//?~     public static final int HELLO = BindingProtocol.HELLO, REQUEST = BindingProtocol.REQUEST,
//?~         DEFINITIONS = BindingProtocol.DEFINITIONS, READY = BindingProtocol.READY, FAILURE = BindingProtocol.FAILURE,
//?~         INPUT = BindingProtocol.INPUT, REFRESH = BindingProtocol.REFRESH, STATE = BindingProtocol.STATE;
//?~     public static final net.minecraft.resources.ResourceLocation CHANNEL_ID = new net.minecraft.resources.ResourceLocation(BindingProtocol.NAMESPACE, BindingProtocol.PATH);
//?~     private static final net.minecraft.resources.ResourceLocation REGISTER_ID = new net.minecraft.resources.ResourceLocation("minecraft", "register");
//?~     private static final byte[] CHANNEL_BYTES = BindingProtocol.CHANNEL.getBytes(java.nio.charset.StandardCharsets.UTF_8);
//?~     private static final int MAX_BYTES = BindingProtocol.MAX_BODY_BYTES;
//?~
//?~     public BindingPayload {
//?~         if (data.length > MAX_BYTES) throw new IllegalArgumentException("Erbium binding payload is too large");
//?~     }
//?~
//?~     public static BindingPayload read(FriendlyByteBuf input) {
//?~         return new BindingPayload(input.readUnsignedByte(), input.readByteArray(MAX_BYTES));
//?~     }
//?~
//?~     public FriendlyByteBuf toBuf() {
//?~         FriendlyByteBuf output = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
//?~         output.writeByte(kind);
//?~         output.writeByteArray(data);
//?~         return output;
//?~     }
//?~
//?~     public static net.minecraft.network.protocol.Packet<?> toClientbound(BindingPayload payload) {
//?~         return new net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket(CHANNEL_ID, payload.toBuf());
//?~     }
//?~
//?~     public static net.minecraft.network.protocol.Packet<?> toServerbound(BindingPayload payload) {
//?~         return new net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket(CHANNEL_ID, payload.toBuf());
//?~     }
//?~
//?~     public static net.minecraft.network.protocol.Packet<?> channelRegistrationPacket() {
//?~         FriendlyByteBuf output = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
//?~         output.writeBytes(CHANNEL_BYTES);
//?~         return new net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket(REGISTER_ID, output);
//?~     }
//?~ }
//? end
