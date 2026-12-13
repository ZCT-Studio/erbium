// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats.muonium;

import net.minecraft.client.KeyMapping;

public final class MuoniumSearch {
    private MuoniumSearch() {}

    private static final java.util.Map<java.util.function.Supplier<?>, Object> ACTIONS =
        java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    public static void reset() { ACTIONS.clear(); }

    public static void register(Object action, java.util.function.Supplier<?> supplier) {
        ACTIONS.put(supplier, action);
    }

    private static KeyMapping mapping(Object action) {
        String field = switch (action.toString()) {
            case "OPEN_PLAYER" -> "keyOpenMusic";
            case "PREVIOUS" -> "keyPreviousTrack";
            case "NEXT" -> "keyNextTrack";
            case "VOLUME_UP" -> "keyVolumeUp";
            case "VOLUME_DOWN" -> "keyVolumeDown";
            case "TOGGLE_PAUSE" -> "keyTogglePause";
            case "QUICK_SEARCH" -> "keyQuickSearch";
            case "AMBIENT_NOW" -> "keyAmbientNow";
            case "SPEAKER_PLACE" -> "keySpeakerPlace";
            default -> "";
        };
        try {
            return (KeyMapping) Class.forName("com.muoniumplayer.MuoniumPlayerClient").getField(field).get(null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static Object nativeKey(java.util.function.Supplier<?> supplier) {
        Object action = ACTIONS.get(supplier);
        var client = io.github.zct_studio.erbium.client.ClientErbium.existing();
        KeyMapping mapping = action == null ? null : mapping(action);
        if (mapping != null && client != null && client.isCustomVanilla(mapping)) return null;
        return supplier.get();
    }

    public static boolean managed(KeyMapping mapping) {
        synchronized (ACTIONS) {
            return ACTIONS.values().stream().anyMatch(action -> mapping == mapping(action));
        }
    }

    public static boolean global(KeyMapping mapping) {
        return managed(mapping) && !isSearch(mapping)
            && !mapping.getName().equals("key.muonium.ambient_now")
            && !mapping.getName().equals("key.muonium.speaker_place");
    }

    public static void activate(KeyMapping mapping) {
        try {
            Object action;
            synchronized (ACTIONS) {
                action = ACTIONS.values().stream().filter(value -> mapping == mapping(value)).findFirst().orElse(null);
            }
            if (action == null) { if (isSearch(mapping)) toggle(); return; }
            Class<?> dispatch = Class.forName("com.muoniumplayer.core.input.MusicKeybindDispatch");
            var run = dispatch.getDeclaredMethod("run", action.getClass(), boolean.class);
            run.setAccessible(true);
            run.invoke(null, action, false);
        } catch (ReflectiveOperationException failure) {
            System.getLogger("Erbium").log(System.Logger.Level.WARNING, "Could not dispatch Muonium binding", failure);
        }
    }


    public static boolean isSearch(KeyMapping mapping) {
        return mapping != null && "key.muonium.quick_search".equals(mapping.getName());
    }

    public static void toggle() {
        try {
            Class.forName("com.muoniumplayer.core.screens.ncm.IslandSearchOverlay")
                .getMethod("toggle").invoke(null);
        } catch (ReflectiveOperationException | LinkageError failure) {
            System.getLogger("Erbium").log(System.Logger.Level.WARNING,
                "Could not activate MuoniumPlayer search", failure);
        }
    }
}
