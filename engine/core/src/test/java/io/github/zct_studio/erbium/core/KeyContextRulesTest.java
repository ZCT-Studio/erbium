// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import static io.github.zct_studio.erbium.api.KeyContext.*;
import static org.junit.jupiter.api.Assertions.*;

import io.github.zct_studio.erbium.api.KeyContext;
import java.util.Map;
import org.junit.jupiter.api.Test;

class KeyContextRulesTest {
    @Test void conservativeAndPermissiveConflictMatrices() {
        var contexts = new KeyContext[] { UNIVERSAL, GUI, IN_GAME, UNKNOWN };
        boolean[][] conservative = {
            { true, true, true, false },
            { true, true, false, false },
            { true, false, true, false },
            { false, false, false, false }
        };
        for (int i = 0; i < contexts.length; i++) {
            for (int j = 0; j < contexts.length; j++) {
                String pair = contexts[i] + " / " + contexts[j];
                assertEquals(conservative[i][j], KeyContextRules.conflicts(contexts[i], contexts[j], true), pair);
                assertEquals(conservative[i][j] || i == 3 || j == 3,
                    KeyContextRules.conflicts(contexts[i], contexts[j], false), pair);
            }
        }
    }

    @Test void exactAndSpecificPatternsOverrideBroadDefaults() {
        var rules = new KeyContextRules();
        rules.add(Map.of("key.demo.*", GUI, "key.demo.overlay.*", IN_GAME, "key.demo.overlay.open", UNIVERSAL));
        assertEquals(GUI, rules.find("key.demo."));
        assertEquals(GUI, rules.find("key.demo.show"));
        assertEquals(IN_GAME, rules.find("key.demo.overlay.close"));
        assertEquals(UNIVERSAL, rules.find("key.demo.overlay.open"));
        assertNull(rules.find("keyXdemoXshow"));
        rules.add(Map.of("key.demo.overlay.open", UNKNOWN));
        assertEquals(UNKNOWN, rules.find("key.demo.overlay.open"));
    }

    @Test void anExactJsonRuleOverridesAJeiWildcardRegardlessOfLoadOrder() {
        var fallback = KeyContextRules.read("""
            {"key.jei.*": "GUI"}
            """);
        var exception = KeyContextRules.read("""
            {"key.jei.example": "IN_GAME"}
            """);
        for (boolean wildcardFirst : new boolean[] { true, false }) {
            var rules = new KeyContextRules();
            rules.add(wildcardFirst ? fallback : exception);
            rules.add(wildcardFirst ? exception : fallback);
            assertEquals(IN_GAME, rules.find("key.jei.example"));
            assertEquals(GUI, rules.find("key.jei.example_extra"));
        }
    }

    @Test void namedAreasAndMultipleAreasOverlapOnlyWhereDeclared() {
        var map = KeyContextRules.read("""
            {
              "key.example": ["gui:jei/hover", "in_game:example/flight"],
              "key.jei.hover": "gui:jei/hover",
              "key.jei.search": "gui:jei/focused_search"
            }
            """);
        var example = map.get("key.example");
        assertTrue(KeyContextRules.conflicts(example, map.get("key.jei.hover"), true));
        assertFalse(KeyContextRules.conflicts(example, map.get("key.jei.search"), true));
        assertTrue(KeyContextRules.conflicts(example, GUI, true));
        assertTrue(KeyContextRules.conflicts(example, IN_GAME, true));
        assertFalse(KeyContextRules.conflicts(GUI, KeyContext.of("in_game:example/flight"), true));
        assertThrows(IllegalArgumentException.class, () -> KeyContext.of("UNKNOWN", "gui:jei/hover"));
    }

    @Test void acceptsJsonAndTheAnnotatedDumpFormat() {
        assertEquals(Map.of("key.jump", IN_GAME), KeyContextRules.read("{\"key.jump\":\"IN_GAME\"}"));
        assertEquals(Map.of("key.inventory", GUI, "key.example.*", UNKNOWN), KeyContextRules.read("""
            {
              "key.inventory": "GUI", // 物品栏 | Inventory
              'key.example.*': 'UNKNOWN', // 测试 | Example
            }
            """));
        assertThrows(IllegalArgumentException.class, () -> KeyContextRules.read("{\"key.jump\":\"INVALID\"}"));
    }
}
