// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.compats.muonium;

import java.lang.reflect.Method;

public final class MuoniumTitle {
    public static final String OPEN_BINDING = "key.muonium.open_music";
    private static final Method OPEN = findEntry();

    private MuoniumTitle() {}

    private static Method findEntry() {
        try {
            Class<?> onboarding = Class.forName("com.muoniumplayer.core.screens.onboarding.OnboardingManager",
                false, MuoniumTitle.class.getClassLoader());
            return onboarding.getMethod("openPlayerEntry");
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    public static boolean owns(Object screen) {
        return screen != null && screen.getClass().getName().startsWith("com.muoniumplayer.");
    }

    public static boolean available() {
        return OPEN != null;
    }

    public static void activate(String binding, boolean inWorld) {
        try {
            switch (binding) {
                case OPEN_BINDING -> OPEN.invoke(null);
                case "key.muonium.previous_track", "key.muonium.next_track" -> {
                    Class<?> music = Class.forName("com.muoniumplayer.core.ncm.music.CloudMusic");
                    if (Boolean.TRUE.equals(music.getMethod("hasPlaybackClock").invoke(null))
                        && music.getField("currentlyPlaying").get(null) != null) {
                        music.getMethod(binding.endsWith("previous_track") ? "prev" : "next").invoke(null);
                    }
                }
                case "key.muonium.volume_up", "key.muonium.volume_down" ->
                    Class.forName("com.muoniumplayer.core.ncm.music.CloudMusic").getMethod("adjustVolume", float.class)
                        .invoke(null, binding.endsWith("volume_up") ? .05f : -.05f);
                case "key.muonium.toggle_pause" -> call("com.muoniumplayer.core.MusicHotkeys", "togglePlayback");
                case "key.muonium.quick_search" -> call("com.muoniumplayer.core.screens.ncm.IslandSearchOverlay", "toggle");
                case "key.muonium.ambient_now" -> {
                    if (inWorld) call("com.muoniumplayer.core.MusicHotkeys", "triggerAmbientNow");
                }
                case "key.muonium.speaker_place" -> {
                    if (inWorld) call("com.muoniumplayer.compat.mc.SpeakerManager", "toggle");
                }
            }
        } catch (ReflectiveOperationException | LinkageError failure) {
            System.getLogger("Erbium").log(System.Logger.Level.WARNING,
                "Could not activate MuoniumPlayer shortcut " + binding, failure);
        }
    }

    private static void call(String owner, String method) throws ReflectiveOperationException {
        Class.forName(owner).getMethod(method).invoke(null);
    }
}
