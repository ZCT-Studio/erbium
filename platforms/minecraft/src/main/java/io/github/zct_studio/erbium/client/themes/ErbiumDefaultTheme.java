// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client.themes;

final class ErbiumDefaultTheme extends ErbiumTheme {
    ErbiumDefaultTheme() {
        super("erbium", "theme.erbium.name", "theme.erbium.unlock", true);
    }

    @Override public int[] previewColors() {
        return new int[] { 0xff1c121a, 0xffffedf5, 0xffffadc9, 0xff9b637e };
    }
}
