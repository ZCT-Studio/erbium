// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

//? if mc >= 1.20.2
import io.github.zct_studio.erbium.network.BindingPayload;
import io.github.zct_studio.erbium.network.ServerBindingAccess;
import io.github.zct_studio.erbium.network.ServerBindingSync;
import net.minecraft.network.Connection;
//? if mc >= 1.21
import net.minecraft.network.DisconnectionDetails;
//? else
//?~ import net.minecraft.network.chat.Component;
//? end
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerBindingConnectionMixin implements ServerBindingAccess {
    @Shadow @Final protected MinecraftServer server;
    @Shadow @Final protected Connection connection;

    public MinecraftServer erbium$server() { return server; }
    public Connection erbium$connection() { return connection; }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void erbium$readConfiguration(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (!(packet.payload() instanceof BindingPayload payload)) return;
        ci.cancel();
        //? if mc >= 1.20.5
        if (!((Object) this instanceof ServerConfigurationPacketListenerImpl)) return;
        server.execute(() -> {
            var sync = ServerBindingSync.get(connection);
            if (sync != null && connection.isConnected()) sync.receive(payload, null, connection::send);
        });
        //? else
//?~         java.util.UUID playerId;
//?~         if ((Object) this instanceof ServerConfigurationPacketListenerImpl) {
//?~             playerId = null;
//?~         } else if ((Object) this instanceof net.minecraft.server.network.ServerGamePacketListenerImpl game) {
//?~             playerId = game.player.getUUID();
//?~         } else {
//?~             return;
//?~         }
//?~         server.execute(() -> {
//?~             var sync = ServerBindingSync.get(connection);
//?~             if (sync != null && connection.isConnected()) sync.receive(payload, playerId, connection::send);
//?~         });
        //? end
    }

    //? if mc >= 1.21
    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void erbium$disconnect(DisconnectionDetails details, CallbackInfo ci) {
        if ((Object) this instanceof ServerConfigurationPacketListenerImpl) ServerBindingSync.close(connection, null);
    }
    //? else
//?~     @Inject(method = "onDisconnect", at = @At("HEAD"))
//?~     private void erbium$disconnect(Component reason, CallbackInfo ci) {
//?~         if ((Object) this instanceof ServerConfigurationPacketListenerImpl) ServerBindingSync.close(connection, null);
//?~     }
    //? end
}
//? end
