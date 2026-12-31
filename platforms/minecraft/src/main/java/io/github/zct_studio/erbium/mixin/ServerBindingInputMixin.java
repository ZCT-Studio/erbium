// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import io.github.zct_studio.erbium.network.BindingPayload;
import io.github.zct_studio.erbium.network.ServerBindingAccess;
import io.github.zct_studio.erbium.network.ServerBindingSync;
//? if mc >= 1.21
import net.minecraft.network.DisconnectionDetails;
//? else
//?~ import net.minecraft.network.chat.Component;
//? end
//? if mc >= 1.20.2
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//? else
//?~ import net.minecraft.network.Connection;
//?~ import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
//?~ import net.minecraft.server.MinecraftServer;
//?~ import org.spongepowered.asm.mixin.Final;
//? end
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerBindingInputMixin {
    @Shadow public ServerPlayer player;
    //? if mc < 1.20.2
//?~     @Shadow @Final private MinecraftServer server;
//?~     @Shadow @Final public Connection connection;
    //? end

    //? if mc >= 1.20.2
    @Inject(method = "<init>", at = @At("TAIL"))
    private void erbium$attachPlayer(CallbackInfo ci) {
        var access = (ServerBindingAccess) this;
        ServerBindingSync.attachPlayer(access.erbium$connection(), player.getUUID());
    }

    @Unique private boolean erbium$checkedPlayFallback;

    @Inject(method = "tick", at = @At("TAIL"))
    private void erbium$resumeInPlay(CallbackInfo ci) {
        if (erbium$checkedPlayFallback) return;
        erbium$checkedPlayFallback = true;
        var access = (ServerBindingAccess) this;
        var connection = access.erbium$connection();
        var sync = ServerBindingSync.get(connection);
        if (sync != null && connection.isConnected()) sync.resumeInPlay(connection::send);
    }

    //? if mc >= 1.20.5
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void erbium$readInput(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (!(packet.payload() instanceof BindingPayload payload)) return;
        ci.cancel();
        var access = (ServerBindingAccess) this;
        var connection = access.erbium$connection();
        access.erbium$server().execute(() -> {
            var sync = ServerBindingSync.get(connection);
            if (sync != null && connection.isConnected()) sync.receive(payload, player.getUUID(), connection::send);
        });
    }
    //? end

    //? if mc >= 1.21
    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void erbium$disconnect(DisconnectionDetails details, CallbackInfo ci) {
        var access = (ServerBindingAccess) this;
        ServerBindingSync.close(access.erbium$connection(), player.getUUID());
    }
    //? else
//?~     @Inject(method = "onDisconnect", at = @At("HEAD"))
//?~     private void erbium$disconnect(Component reason, CallbackInfo ci) {
//?~         var access = (ServerBindingAccess) this;
//?~         ServerBindingSync.close(access.erbium$connection(), player.getUUID());
//?~     }
    //? end
    //? else
//?~     @Inject(method = "<init>", at = @At("TAIL"))
//?~     private void erbium$attachPlayer(CallbackInfo ci) {
//?~         var sync = ServerBindingSync.open(server, connection);
//?~         ServerBindingSync.attachPlayer(connection, player.getUUID());
//?~         sync.start(connection::send);
//?~     }
//?~
//?~     @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$readInput(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
//?~         if (!packet.getIdentifier().equals(BindingPayload.CHANNEL_ID)) return;
//?~         BindingPayload payload = BindingPayload.read(packet.getData());
//?~         ci.cancel();
//?~         server.execute(() -> {
//?~             var sync = ServerBindingSync.get(connection);
//?~             if (sync != null && connection.isConnected()) sync.receive(payload, player.getUUID(), connection::send);
//?~         });
//?~     }
//?~
//?~     @Inject(method = "onDisconnect", at = @At("HEAD"))
//?~     private void erbium$disconnect(Component reason, CallbackInfo ci) {
//?~         ServerBindingSync.close(connection, player.getUUID());
//?~     }
    //? end
}
