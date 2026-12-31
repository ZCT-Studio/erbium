// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.api.server;

import io.github.zct_studio.erbium.api.BindingHandle;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** A remote binding tracked separately for each connected player. */
public interface SBindingHandle extends BindingHandle {
    /** Returns an immutable snapshot of all players currently holding this binding. */
    Set<UUID> pressedPlayers();

    boolean isDown(UUID player);
    default boolean isPressed(UUID player) { return isDown(player); }
    boolean consumeClick(UUID player);
    default boolean wasPressed(UUID player) { return consumeClick(player); }

    /** Consumes all pending clicks for the given player and returns how many were consumed. */
    int consumeClicks(UUID player);

    /** Consumes all pending clicks in FIFO order and returns their players. */
    List<UUID> consumePlayers();

    /** Consumes the oldest pending click and returns its player, or null if empty. */
    UUID consumePlayer();

    /** Subscribes to per-player press events. */
    default Subscription onPress(Consumer<UUID> listener) {
        Objects.requireNonNull(listener);
        return onEvent(event -> { if (event.isPress()) listener.accept(event.player()); });
    }

    /** Subscribes to per-player release events. */
    default Subscription onRelease(Consumer<UUID> listener) {
        Objects.requireNonNull(listener);
        return onEvent(event -> { if (event.isRelease()) listener.accept(event.player()); });
    }

    /** Subscribes to per-player press/release transitions (true = pressed, false = released). */
    default Subscription listen(BiConsumer<UUID, Boolean> listener) {
        Objects.requireNonNull(listener);
        return onEvent(event -> listener.accept(event.player(), event.isPress()));
    }

    /** Returns the number of pending unconsumed clicks for the given player. */
    int pendingClicks(UUID player);

    /** Returns how long the given player has held this binding in milliseconds, or 0 if not held. */
    long heldMillis(UUID player);

    /** Returns true if the connected player has Erbium installed and completed binding handshake. */
    boolean isSupported(UUID player);

    /** Returns true if the connected player has Erbium installed and enabled this binding. */
    boolean isEnabled(UUID player);

    /** Returns the player of the most recently consumed click, or null before the first click. */
    @Override UUID uuid();
}
