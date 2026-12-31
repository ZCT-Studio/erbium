// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.core;

import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.buildlogic.Json5;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class KeyContextRules {
    private record Rule(String glob, Pattern pattern, KeyContext context, BindingConflict.Policy policy) {
        int specificity() { return glob.replace("*", "").length(); }
    }

    private static final Comparator<Rule> PRIORITY = Comparator
        .comparing((Rule rule) -> rule.glob().contains("*"))
        .thenComparing(Comparator.comparingInt(Rule::specificity).reversed())
        .thenComparing(Rule::glob);

    private volatile List<Rule> rules = List.of();

    public synchronized void add(Map<String, KeyContext> declarations) {
        add(declarations, Map.of());
    }

    public synchronized void add(Map<String, KeyContext> declarations, Map<String, BindingConflict.Policy> policies) {
        Map<String, Rule> updated = new LinkedHashMap<>();
        for (Rule rule : rules) updated.put(rule.glob(), rule);
        declarations.forEach((glob, context) -> {
            if (glob.isBlank() || glob.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Invalid key context pattern: " + glob);
            updated.put(glob, new Rule(glob, pattern(glob), java.util.Objects.requireNonNull(context),
                policies.getOrDefault(glob, BindingConflict.Policy.DEFAULT)));
        });
        rules = updated.values().stream().sorted(PRIORITY).toList();
    }

    private static Pattern pattern(String glob) {
        return Pattern.compile(String.join(".*", java.util.Arrays.stream(glob.split("\\*", -1)).map(Pattern::quote).toList()));
    }

    public static boolean matches(String glob, String key) { return pattern(glob).matcher(key).matches(); }

    public BindingConflict.Policy policy(String key) {
        for (Rule rule : rules) if (rule.pattern().matcher(key).matches()) return rule.policy();
        return null;
    }

    public static Map<String, BindingConflict.Policy> readPolicies(Map<String, Object> entries) {
        Map<String, BindingConflict.Policy> policies = new LinkedHashMap<>();
        entries.forEach((key, value) -> {
            if (!(value instanceof Map<?, ?> object)) return;
            var ignore = object.get("ignoreConflict");
            var combine = object.get("combineWith");
            if (ignore != null && !(ignore instanceof Boolean))
                throw new IllegalArgumentException("Expected boolean ignoreConflict for " + key);
            if (combine != null && (!(combine instanceof List<?> items) || items.isEmpty()
                    || !items.stream().allMatch(item -> item instanceof String ref && !ref.isBlank())))
                throw new IllegalArgumentException("Expected binding patterns in combineWith for " + key);
            var patterns = combine instanceof List<?> items ? items.stream().map(String.class::cast).toList() : List.<String>of();
            policies.put(key, new BindingConflict.Policy(Boolean.TRUE.equals(ignore), patterns));
        });
        return policies;
    }

    public synchronized void remove(java.util.Set<String> patterns) {
        rules = rules.stream().filter(rule -> !patterns.contains(rule.glob())).toList();
    }

    public KeyContext find(String key) {
        for (Rule rule : rules) if (rule.pattern().matcher(key).matches()) return rule.context();
        return null;
    }

    public static Map<String, KeyContext> read(String json) {
        return readEntries(Json5.parseObject(json, true));
    }

    public static Map<String, KeyContext> readEntries(Map<String, Object> entries) {
        Map<String, KeyContext> contexts = new LinkedHashMap<>();
        entries.forEach((key, value) -> {
            if (value instanceof Map<?, ?> object) value = object.get("context");
            if (value instanceof String area) {
                contexts.put(key, KeyContext.valueOf(area));
            } else if (value instanceof List<?> areas && areas.stream().allMatch(String.class::isInstance)) {
                contexts.put(key, KeyContext.of(areas.stream().map(String.class::cast).toArray(String[]::new)));
            } else {
                throw new IllegalArgumentException("Invalid context for " + key);
            }
        });
        return contexts;
    }

    public static boolean conflicts(KeyContext first, KeyContext second, boolean conservative) {
        if (first.equals(KeyContext.UNKNOWN) || second.equals(KeyContext.UNKNOWN)) return !conservative;
        if (first.equals(KeyContext.UNIVERSAL) || second.equals(KeyContext.UNIVERSAL)) return true;
        for (String a : first.areas()) {
            for (String b : second.areas()) {
                if (a.equals(b) || covers(a, b) || covers(b, a)) return true;
            }
        }
        return false;
    }

    private static boolean covers(String broad, String area) {
        return (broad.equals("GUI") && area.startsWith("gui:"))
            || (broad.equals("IN_GAME") && area.startsWith("in_game:"))
            || (broad.contains(":") && area.startsWith(broad + "/"));
    }
}
