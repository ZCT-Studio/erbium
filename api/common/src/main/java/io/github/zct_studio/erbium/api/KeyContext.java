// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.api;

import java.util.Arrays;
import java.util.List;

public record KeyContext(List<String> areas) {
    public static final KeyContext UNIVERSAL = of("UNIVERSAL");
    public static final KeyContext GUI = of("GUI");
    public static final KeyContext IN_GAME = of("IN_GAME");
    public static final KeyContext UNKNOWN = of("UNKNOWN");

    public KeyContext {
        areas = areas.stream().distinct().sorted().toList();
        if (areas.isEmpty() || areas.stream().anyMatch(area ->
                !area.matches("UNIVERSAL|GUI|IN_GAME|UNKNOWN|(?:gui|in_game):[a-z0-9_.-]+/[a-z0-9_./-]+")))
            throw new IllegalArgumentException("Invalid key context: " + areas);
        if (areas.size() > 1 && (areas.contains("UNKNOWN") || areas.contains("UNIVERSAL")))
            throw new IllegalArgumentException("UNKNOWN and UNIVERSAL must be declared on their own");
    }

    public static KeyContext of(String... areas) { return new KeyContext(Arrays.asList(areas)); }

    public static KeyContext valueOf(String area) {
        return switch (area) {
            case "UNIVERSAL" -> UNIVERSAL;
            case "GUI" -> GUI;
            case "IN_GAME" -> IN_GAME;
            case "UNKNOWN" -> UNKNOWN;
            default -> of(area);
        };
    }
}
