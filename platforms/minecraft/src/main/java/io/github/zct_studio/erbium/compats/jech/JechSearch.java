// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats.jech;

import java.lang.reflect.Method;

public final class JechSearch {
    private static final System.Logger LOGGER = System.getLogger("Erbium");

    private static volatile boolean initialized;
    private static Method containsMethod;

    private JechSearch() {}

    public static boolean isPresent() {
        return method() != null;
    }

    public static boolean contains(String text, String query) {
        if (query == null || query.isEmpty()) return true;
        if (text == null) return false;
        if (text.contains(query)) return true;
        Method match = method();
        if (match == null) return false;
        try {
            return Boolean.TRUE.equals(match.invoke(null, text, query));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static Method method() {
        if (initialized) return containsMethod;
        synchronized (JechSearch.class) {
            if (initialized) return containsMethod;
            try {
                Class<?> matchClass = loadClass("me.towdium.jecharacters.utils.Match");
                Method resolved = optionalMethod(matchClass, "contains", CharSequence.class, CharSequence.class);
                if (resolved == null) resolved = optionalMethod(matchClass, "contains", String.class, CharSequence.class);
                if (resolved == null) resolved = optionalMethod(matchClass, "contains", String.class, String.class);
                containsMethod = resolved;
            } catch (ClassNotFoundException ignored) {
                containsMethod = null;
            } catch (RuntimeException e) {
                LOGGER.log(System.Logger.Level.WARNING, "Detected JECh but could not bind reflection bridge", e);
                containsMethod = null;
            }
            initialized = true;
            return containsMethod;
        }
    }

    private static Class<?> loadClass(String name) throws ClassNotFoundException {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException first) {
            ClassLoader context = Thread.currentThread().getContextClassLoader();
            if (context == null) throw first;
            try {
                return Class.forName(name, true, context);
            } catch (ClassNotFoundException ignored) {
                throw first;
            }
        }
    }

    private static Method optionalMethod(Class<?> owner, String name, Class<?>... params) {
        try {
            return owner.getMethod(name, params);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
