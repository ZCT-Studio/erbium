// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.api.server;

import io.github.zct_studio.erbium.api.Erbium.Status;
import io.github.zct_studio.erbium.api.Erbium.Trigger;
import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.api.Shortcut;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.UUID;

public interface Erbium {
    static Erbium get() {
        return ServiceLoader.load(Erbium.class, Erbium.class.getClassLoader())
            .findFirst().orElseThrow(() -> new IllegalStateException("Erbium server runtime is unavailable"));
    }

    default Registration registerKey(String owner, String id, String name, String category, Shortcut shortcut) {
        return registerKey(owner, id, name, category, shortcut, Trigger.SINGLE);
    }

    /** Registers a remote binding. Names and categories are Minecraft translation keys. */
    Registration registerKey(String owner, String id, String name, String category, Shortcut shortcut,
                             Trigger defaultTrigger);

    void declareKeyContexts(Map<String, KeyContext> contexts);

    /** Returns true if the connected player has Erbium installed and completed binding handshake. */
    boolean isSupported(UUID player);

    record Registration(Status status, SBindingHandle binding) {
        public Registration {
            Objects.requireNonNull(status);
            if ((status == Status.REGISTERED) != (binding != null)) {
                throw new IllegalArgumentException("A binding handle belongs to a successful registration");
            }
        }
    }
}
