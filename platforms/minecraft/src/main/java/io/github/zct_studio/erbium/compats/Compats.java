// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class Compats {
    private static final System.Logger LOGGER = System.getLogger("Erbium");
    private static final List<DeferredSaveCompat> REGISTERED = new CopyOnWriteArrayList<>();

    private Compats() {}

    public static void register(DeferredSaveCompat compat) {
        if (compat != null && !REGISTERED.contains(compat)) {
            REGISTERED.add(compat);
        }
    }

    public static void flushAll() {
        for (DeferredSaveCompat compat : REGISTERED) {
            try {
                compat.flush();
            } catch (RuntimeException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Failed to flush deferred compat config", e);
            }
        }
    }
}
