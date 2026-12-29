// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import java.lang.reflect.Field;

final class SmoothListScroll {
    private record Settings(Field smoothness, Field amount) {}

    private static final Settings SETTINGS = detect();

    private static Settings detect() {
        try {
            Class<?> config = Class.forName("io.github.smajloslovakian.smoothscroll.cfg.SmScCfg",
                false, SmoothListScroll.class.getClassLoader());
            return new Settings(config.getField("entryListSmoothness"), config.getField("entryListAmount"));
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    private boolean active;
    private double target;
    private double displayed;
    private double position;
    private double retention;
    private long previousFrame;

    boolean offer(double current, double wheel, double fallbackAmount, int max) {
        if (SETTINGS == null) return false;
        try {
            double smoothness = SETTINGS.smoothness().getFloat(null);
            double amount = SETTINGS.amount().getDouble(null);
            if (!Double.isFinite(smoothness) || smoothness <= 0 || smoothness >= 1
                    || !Double.isFinite(amount) || amount < 0) {
                cancel();
                return false;
            }
            if (!active || displayed != current) {
                target = position = displayed = current;
                previousFrame = System.nanoTime();
            }
            retention = smoothness;
            target = clamp(target - wheel * (amount == 0 ? fallbackAmount : amount), max);
            active = true;
            return true;
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            cancel();
            return false;
        }
    }

    double advance(double current, int max, long now) {
        if (!active || displayed != current) {
            cancel();
            return current;
        }
        target = clamp(target, max);
        double ticks = Math.min(4, Math.max(0, (now - previousFrame) / 50_000_000.0));
        previousFrame = now;
        position = target + (position - target) * Math.pow(retention, ticks);
        if (Math.abs(position - target) < 0.5) {
            cancel();
            return target;
        }
        displayed = clamp(Math.round(position), max);
        return displayed;
    }

    void cancel() {
        active = false;
    }

    private static double clamp(double value, int max) {
        return Math.max(0, Math.min(max, value));
    }
}
