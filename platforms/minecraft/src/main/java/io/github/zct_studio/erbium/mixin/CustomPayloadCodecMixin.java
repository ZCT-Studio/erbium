// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

//? if mc >= 1.20.5
import io.github.zct_studio.erbium.network.BindingPayload;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.TypeAndCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({ClientboundCustomPayloadPacket.class, ServerboundCustomPayloadPacket.class})
abstract class CustomPayloadCodecMixin {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;codec(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$FallbackProvider;Ljava/util/List;)Lnet/minecraft/network/codec/StreamCodec;"),
        index = 1)
    private static List<TypeAndCodec<? super FriendlyByteBuf, ?>> erbium$registerCodec(
            List<TypeAndCodec<? super FriendlyByteBuf, ?>> entries) {
        return BindingPayload.add(entries);
    }
}
//? elif mc >= 1.20.2
//?~ import io.github.zct_studio.erbium.network.BindingPayload;
//?~ import net.minecraft.network.FriendlyByteBuf;
//?~ import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//?~ import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?~ import net.minecraft.resources.ResourceLocation;
//?~ import org.spongepowered.asm.mixin.Mixin;
//?~ import org.spongepowered.asm.mixin.injection.At;
//?~ import org.spongepowered.asm.mixin.injection.Inject;
//?~ import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?~
//?~ @Mixin(ClientboundCustomPayloadPacket.class)
//?~ abstract class CustomPayloadCodecMixin {
//?~     @Inject(method = "readPayload", at = @At("HEAD"), cancellable = true)
//?~     private static void erbium$readPayload(ResourceLocation id, FriendlyByteBuf buffer,
//?~                                            CallbackInfoReturnable<CustomPacketPayload> cir) {
//?~         if (id.equals(BindingPayload.CHANNEL_ID)) cir.setReturnValue(BindingPayload.read(buffer));
//?~     }
//?~ }
//? end
