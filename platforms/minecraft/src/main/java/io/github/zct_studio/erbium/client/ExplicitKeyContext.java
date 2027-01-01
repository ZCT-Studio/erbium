// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

public interface ExplicitKeyContext {
    boolean erbium$hasExplicitContext();
    void erbium$markBalmRegistration();
    boolean erbium$registeredByBalm();
}
