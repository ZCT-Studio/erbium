// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.network;

import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;

public interface ServerBindingAccess {
    MinecraftServer erbium$server();
    Connection erbium$connection();
}
