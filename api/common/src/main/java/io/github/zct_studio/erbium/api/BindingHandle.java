// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.api;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/** State shared by client and server bindings. */
public interface BindingHandle extends AutoCloseable {
    /** Handle returned by event subscriptions; close to unsubscribe. */
    interface Subscription extends AutoCloseable {
        @Override void close();
    }

    boolean isDown();
    default boolean isPressed() { return isDown(); }
    boolean consumeClick();
    default boolean wasPressed() { return consumeClick(); }

    /** Consumes all pending clicks and returns how many were consumed. */
    int consumeClicks();

    /** Returns the number of pending unconsumed clicks. */
    int pendingClicks();

    /** Returns how long this binding has been held in milliseconds, or 0 if not held. */
    long heldMillis();

    /** Subscribes to structured press and release events. */
    Subscription onEvent(Consumer<BindingEvent> listener);

    /** Subscribes to press events. */
    default Subscription onPress(Runnable listener) {
        Objects.requireNonNull(listener);
        return onEvent(event -> { if (event.isPress()) listener.run(); });
    }

    /** Subscribes to release events. */
    default Subscription onRelease(Runnable listener) {
        Objects.requireNonNull(listener);
        return onEvent(event -> { if (event.isRelease()) listener.run(); });
    }

    /** The player associated with this handle, or null when unavailable. */
    UUID uuid();

    @Override void close();
}
