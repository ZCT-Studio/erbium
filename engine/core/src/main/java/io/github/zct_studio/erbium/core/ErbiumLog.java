// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

/**
 * Centralized logging facade for Erbium.
 *
 * <p>Defaults to {@link System#getLogger(String) System.getLogger("Erbium")}.
 * Platform entrypoints may install a native sink (for example SLF4J on Minecraft
 * or {@code JavaPlugin#getLogger()} on Bukkit) via {@link #setSink(Sink)}.
 */
public final class ErbiumLog {
    public enum Level {
        DEBUG,
        INFO,
        WARN,
        ERROR
    }

    @FunctionalInterface
    public interface Sink {
        void log(Level level, String message, Throwable throwable);
    }

    private static final System.Logger FALLBACK = System.getLogger("Erbium");
    private static final Sink DEFAULT_SINK = (level, message, throwable) -> {
        System.Logger.Level target = switch (level) {
            case DEBUG -> System.Logger.Level.DEBUG;
            case INFO -> System.Logger.Level.INFO;
            case WARN -> System.Logger.Level.WARNING;
            case ERROR -> System.Logger.Level.ERROR;
        };
        if (throwable == null) FALLBACK.log(target, message);
        else FALLBACK.log(target, message, throwable);
    };

    private static volatile Sink sink = DEFAULT_SINK;

    private ErbiumLog() {}

    public static void setSink(Sink customSink) {
        sink = customSink == null ? DEFAULT_SINK : customSink;
    }

    public static void debug(String message) { log(Level.DEBUG, message, null); }
    public static void debug(String message, Throwable throwable) { log(Level.DEBUG, message, throwable); }

    public static void info(String message) { log(Level.INFO, message, null); }
    public static void info(String message, Throwable throwable) { log(Level.INFO, message, throwable); }

    public static void warn(String message) { log(Level.WARN, message, null); }
    public static void warn(String message, Throwable throwable) { log(Level.WARN, message, throwable); }

    public static void error(String message) { log(Level.ERROR, message, null); }
    public static void error(String message, Throwable throwable) { log(Level.ERROR, message, throwable); }

    private static void log(Level level, String message, Throwable throwable) {
        sink.log(level, message, throwable);
    }
}
