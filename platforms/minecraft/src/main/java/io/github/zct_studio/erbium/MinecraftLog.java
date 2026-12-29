// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium;

import io.github.zct_studio.erbium.core.ErbiumLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Installs an SLF4J sink named {@code "Erbium"} for {@link ErbiumLog}.
 */
public final class MinecraftLog {
    private static final Logger SLF4J = LoggerFactory.getLogger("Erbium");
    private static volatile boolean installed;

    private MinecraftLog() {}

    public static void install() {
        if (installed) return;
        synchronized (MinecraftLog.class) {
            if (installed) return;
            ErbiumLog.setSink((level, message, throwable) -> {
                switch (level) {
                    case DEBUG -> {
                        if (throwable == null) SLF4J.debug(message);
                        else SLF4J.debug(message, throwable);
                    }
                    case INFO -> {
                        if (throwable == null) SLF4J.info(message);
                        else SLF4J.info(message, throwable);
                    }
                    case WARN -> {
                        if (throwable == null) SLF4J.warn(message);
                        else SLF4J.warn(message, throwable);
                    }
                    case ERROR -> {
                        if (throwable == null) SLF4J.error(message);
                        else SLF4J.error(message, throwable);
                    }
                }
            });
            installed = true;
        }
    }
}
