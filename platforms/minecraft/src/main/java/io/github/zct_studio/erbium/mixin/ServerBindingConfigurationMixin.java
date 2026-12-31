// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

//? if mc >= 1.20.2
import io.github.zct_studio.erbium.network.ServerBindingAccess;
import io.github.zct_studio.erbium.network.ServerBindingSync;
import java.util.Queue;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerConfigurationPacketListenerImpl.class)
abstract class ServerBindingConfigurationMixin {
    @Shadow @Final private Queue<ConfigurationTask> configurationTasks;
    //? if mc < 1.21.9
//?~     @Shadow private ConfigurationTask currentTask;
//?~     @Shadow private void finishCurrentTask(ConfigurationTask.Type type) {}
    //? end

    @Inject(method = "startConfiguration", at = @At("HEAD"))
    private void erbium$offerBindings(CallbackInfo ci) {
        var access = (ServerBindingAccess) this;
        configurationTasks.add(ServerBindingSync.open(access.erbium$server(), access.erbium$connection()));
    }

    //? if mc < 1.21.9
//?~     @Inject(method = "tick", at = @At("TAIL"))
//?~     private void erbium$tickBindings(CallbackInfo ci) {
//?~         if (currentTask instanceof ServerBindingSync sync && sync.tick()) finishCurrentTask(sync.type());
//?~     }
    //? end
}
//? end
