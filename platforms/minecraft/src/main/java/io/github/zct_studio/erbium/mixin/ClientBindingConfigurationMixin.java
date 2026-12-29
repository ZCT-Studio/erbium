// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

//? if mc >= 1.20.2
import io.github.zct_studio.erbium.client.ClientErbium;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.configuration.ClientboundFinishConfigurationPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConfigurationPacketListenerImpl.class)
abstract class ClientBindingConfigurationMixin extends ClientCommonPacketListenerImpl {
    protected ClientBindingConfigurationMixin(Minecraft minecraft, Connection connection, CommonListenerCookie cookie) {
        super(minecraft, connection, cookie);
    }

    @Inject(method = "handleConfigurationFinished", at = @At("RETURN"))
    private void erbium$finish(ClientboundFinishConfigurationPacket packet, CallbackInfo ci) {
        var client = ClientErbium.existing();
        if (client != null) client.remote().configurationFinished(connection);
    }
}
//? end
