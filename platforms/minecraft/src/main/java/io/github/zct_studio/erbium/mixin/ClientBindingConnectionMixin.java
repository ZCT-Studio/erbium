// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.network.BindingPayload;
import net.minecraft.client.Minecraft;
//? if mc >= 1.20.2
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
//? else
//?~ import net.minecraft.client.multiplayer.ClientPacketListener;
//? end
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.Connection;
//? if mc >= 1.21
import net.minecraft.network.DisconnectionDetails;
//? else
//?~ import net.minecraft.network.chat.Component;
//? end
//? if mc >= 1.20.2
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//? else
//?~ import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
//? end
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if mc >= 1.20.2
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class ClientBindingConnectionMixin {
    @Shadow @Final protected Minecraft minecraft;
    @Shadow @Final protected Connection connection;
    @Shadow @Final protected ServerData serverData;

    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V",
        at = @At("HEAD"), cancellable = true)
    private void erbium$receiveBindings(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (!(packet.payload() instanceof BindingPayload payload)) return;
        ci.cancel();
        boolean configuration = (Object) this instanceof ClientConfigurationPacketListenerImpl;
        String address = serverData == null ? "local" : serverData.ip;
        minecraft.execute(() -> ClientErbium.get().remote().receive(connection, address, payload, configuration));
    }

    //? if mc >= 1.21
    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void erbium$clearBindings(DisconnectionDetails details, CallbackInfo ci) {
        minecraft.execute(() -> {
            var client = ClientErbium.existing();
            if (client != null) client.remote().close(connection);
        });
    }
    //? else
//?~     @Inject(method = "onDisconnect", at = @At("HEAD"))
//?~     private void erbium$clearBindings(Component reason, CallbackInfo ci) {
//?~         minecraft.execute(() -> {
//?~             var client = ClientErbium.existing();
//?~             if (client != null) client.remote().close(connection);
//?~         });
//?~     }
    //? end
}
//? else
//?~ @Mixin(ClientPacketListener.class)
//?~ abstract class ClientBindingConnectionMixin {
//?~     @Shadow @Final private Minecraft minecraft;
//?~     @Shadow @Final private Connection connection;
//?~     @Shadow @Final private ServerData serverData;
//?~
//?~     @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$receiveBindings(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
//?~         if (!packet.getIdentifier().equals(BindingPayload.CHANNEL_ID)) return;
//?~         var data = packet.getData();
//?~         BindingPayload payload;
//?~         try {
//?~             payload = BindingPayload.read(data);
//?~         } finally {
//?~             data.release();
//?~         }
//?~         ci.cancel();
//?~         String address = serverData == null ? "local" : serverData.ip;
//?~         minecraft.execute(() -> ClientErbium.get().remote().receive(connection, address, payload, false));
//?~     }
//?~
//?~     @Inject(method = "onDisconnect", at = @At("HEAD"))
//?~     private void erbium$clearBindings(Component reason, CallbackInfo ci) {
//?~         minecraft.execute(() -> {
//?~             var client = ClientErbium.existing();
//?~             if (client != null) client.remote().close(connection);
//?~         });
//?~     }
//?~ }
//? end
