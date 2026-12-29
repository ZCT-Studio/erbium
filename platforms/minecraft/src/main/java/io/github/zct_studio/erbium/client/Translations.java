// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import net.minecraft.network.chat.Component;

public final class Translations {
    private Translations() {}

    public static Component label(String key, Object... arguments) {
        return Component.translatable("erbium." + key, arguments);
    }
}
