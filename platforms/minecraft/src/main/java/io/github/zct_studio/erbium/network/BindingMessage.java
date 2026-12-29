// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.network;

import io.github.zct_studio.erbium.core.BindingProtocol;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

public final class BindingMessage {
    public static final int MAX_DEFINITION_BYTES = BindingProtocol.MAX_DEFINITION_BYTES;
    public static final int DEFINITION_CHUNK_BYTES = BindingProtocol.DEFINITION_CHUNK_BYTES;

    private BindingMessage() {}

    public static DataInputStream read(BindingPayload payload) {
        return new DataInputStream(new ByteArrayInputStream(payload.data()));
    }

    public static BindingPayload write(int kind, BindingProtocol.WireWriter writer) throws IOException {
        return new BindingPayload(kind, BindingProtocol.encode(writer));
    }

}
