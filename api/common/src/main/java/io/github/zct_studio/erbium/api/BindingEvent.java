// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.api;

import java.util.Objects;
import java.util.UUID;

/** Structured press or release event emitted by a binding handle. */
public record BindingEvent(String bindingId, UUID player, Phase phase, long heldMillis, long timestampNanos) {
    public enum Phase { PRESS, RELEASE }

    public BindingEvent {
        Objects.requireNonNull(bindingId);
        Objects.requireNonNull(phase);
        if (heldMillis < 0) throw new IllegalArgumentException("heldMillis must be nonnegative");
    }

    public boolean isPress() { return phase == Phase.PRESS; }
    public boolean isRelease() { return phase == Phase.RELEASE; }
}
