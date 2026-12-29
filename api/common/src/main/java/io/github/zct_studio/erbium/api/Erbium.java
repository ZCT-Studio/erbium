// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.api;

import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;

public interface Erbium {
    static Erbium get() {
        return ServiceLoader.load(Erbium.class, Erbium.class.getClassLoader())
            .stream().map(ServiceLoader.Provider::get).filter(Erbium::isAvailable)
            .findFirst().orElseThrow(() -> new IllegalStateException("Erbium client runtime is unavailable"));
    }

    /** Whether this provider can run in the current client environment. */
    default boolean isAvailable() {
        return true;
    }

    /** Registers a binding whose name and category are Minecraft translation keys. */
    default Registration registerKey(String owner, String id, String name, String category, Shortcut defaultShortcut) {
        return registerKey(owner, id, name, category, defaultShortcut, Trigger.SINGLE);
    }

    /** Registers a binding with the initial trigger. Players can override it. */
    Registration registerKey(String owner, String id, String name, String category, Shortcut defaultShortcut,
                             Trigger defaultTrigger);

    enum Trigger { SINGLE, DOUBLE, HOLD, RELEASE, CHANGE }

    /** Registers a command binding whose name and category are Minecraft translation keys. */
    Registration registerCommand(String owner, String id, String name, String category,
                                 Shortcut defaultShortcut, String command);

    /** Registers a key redirect binding whose name and category are Minecraft translation keys. */
    default Registration registerRedirect(String owner, String id, String name, String category,
                                          Shortcut defaultShortcut, Shortcut target) {
        return registerRedirect(owner, id, name, category, defaultShortcut, Trigger.SINGLE, target);
    }

    /** Registers a key redirect binding with the initial trigger. Players can override it. */
    Registration registerRedirect(String owner, String id, String name, String category, Shortcut defaultShortcut,
                                  Trigger defaultTrigger, Shortcut target);

    void declareKeyContexts(Map<String, KeyContext> contexts);

    enum Status { REGISTERED, MODE_DISABLED, DUPLICATE }

    record Registration(Status status, CBindingHandle binding) {
        public Registration {
            Objects.requireNonNull(status);
            if ((status == Status.REGISTERED) != (binding != null)) {
                throw new IllegalArgumentException("A binding handle belongs to a successful registration");
            }
        }
    }
}
