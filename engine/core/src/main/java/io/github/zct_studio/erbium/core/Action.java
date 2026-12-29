// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.Shortcut;

public sealed interface Action {
    record Macro(Shortcut shortcut) implements Action {
        public Macro(String expression) { this(Shortcut.parse(expression)); }
    }

    record Command(String message) implements Action {
        public Command { validateMessage(message); }
    }

    record Chat(String message) implements Action {
        public Chat { validateMessage(message); }
    }

    record KeyState() implements Action {}

    static Action parse(String expression) {
        String value = expression.strip();
        if (value.startsWith("/")) return new Command(value.substring(1));
        if (value.startsWith("\\")) return new Chat(value.substring(1));
        return new Macro(value);
    }

    private static void validateMessage(String value) {
        if (value.isBlank() || value.length() > 256 || value.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Enter 1–256 characters on one line");
    }
}
