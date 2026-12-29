// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.fabric;

import io.github.zct_studio.erbium.MinecraftLog;
import net.fabricmc.api.ClientModInitializer;

public final class FabricEntrypoint implements ClientModInitializer {
    @Override public void onInitializeClient() {
        MinecraftLog.install();
    }
}
