// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.buildlogic.Json5;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

record ProfileIcon(String type, States<Frame> pixels, List<Glyph> text) {
    enum State { NORMAL, HOVERED, PRESSED }

    record States<T>(T normal, T hovered, T pressed) {
        T get(State state) {
            return switch (state) {
                case NORMAL -> normal;
                case HOVERED -> hovered != null ? hovered : pressed != null ? pressed : normal;
                case PRESSED -> hovered == null ? normal : pressed != null ? pressed : hovered;
            };
        }
    }

    record Frame(List<String> rows, Map<Character, Integer> palette) {
        int width() { return rows.get(0).length(); }
        int color(char pixel, int theme) { return pixel == 'X' ? theme : palette.get(pixel); }
    }

    record Glyph(String text, States<Integer> colors) {}

    static final ProfileIcon DEFAULT = new ProfileIcon("default", null, List.of());

    static ProfileIcon parse(String json) {
        if (json.length() > 65_536) throw new IllegalArgumentException("Profile icon is too large");
        var root = Json5.parseObject(json, true);
        return switch (string(root.get("type"), "type")) {
            case "default" -> DEFAULT;
            case "empty" -> new ProfileIcon("empty", null, List.of());
            case "pixel" -> new ProfileIcon("pixel",
                new States<>(frame(root.get("normal")), optionalFrame(root.get("hovered")), optionalFrame(root.get("pressed"))), List.of());
            case "text" -> new ProfileIcon("text", null, glyphs(root));
            default -> throw new IllegalArgumentException("Unknown profile icon type");
        };
    }

    private static Frame optionalFrame(Object value) { return value == null ? null : frame(value); }

    private static Frame frame(Object value) {
        Map<?, ?> frame = object(value, "pixel state");
        Map<Character, Integer> palette = new LinkedHashMap<>();
        if (frame.get("palette") != null) {
            object(frame.get("palette"), "palette").forEach((key, rgb) -> {
                String symbol = string(key, "palette key");
                if (symbol.length() != 1 || symbol.equals(".") || symbol.equals("X")) {
                    throw new IllegalArgumentException("Invalid pixel palette symbol: " + symbol);
                }
                palette.put(symbol.charAt(0), color(rgb));
            });
        }
        if (!(frame.get("pixels") instanceof List<?> raw) || raw.isEmpty() || raw.size() > 64) {
            throw new IllegalArgumentException("Pixel icons require 1–64 rows");
        }
        var rows = raw.stream().map(row -> string(row, "pixel row")).toList();
        int width = rows.get(0).length();
        if (width == 0 || width > 64) throw new IllegalArgumentException("Pixel icons require 1–64 columns");
        for (String row : rows) {
            if (row.length() != width) throw new IllegalArgumentException("Pixel rows must have equal widths");
            for (char pixel : row.toCharArray()) {
                if (pixel != '.' && pixel != 'X' && !palette.containsKey(pixel)) {
                    throw new IllegalArgumentException("Undefined pixel palette symbol: " + pixel);
                }
            }
        }
        return new Frame(rows, Map.copyOf(palette));
    }

    private static List<Glyph> glyphs(Map<?, ?> root) {
        var defaults = colors(root.get("colors"), new States<>(null, null, null));
        Object raw = root.get("text");
        var glyphs = new ArrayList<Glyph>();
        if (raw instanceof String text) {
            text.codePoints().forEach(point -> glyphs.add(new Glyph(Character.toString(point), defaults)));
        } else if (raw instanceof List<?> units) {
            for (Object unit : units) {
                var entry = unit instanceof String ? Map.of("char", unit) : object(unit, "text glyph");
                String text = string(entry.get("char"), "char");
                if (text.codePointCount(0, text.length()) != 1) throw new IllegalArgumentException("Each text glyph requires one character");
                glyphs.add(new Glyph(text, colors(entry, defaults)));
            }
        } else throw new IllegalArgumentException("Text icon requires text");
        if (glyphs.isEmpty() || glyphs.size() > 24 || glyphs.stream().anyMatch(g -> g.text().codePoints().anyMatch(Character::isISOControl))) {
            throw new IllegalArgumentException("Text icons require 1–24 printable characters");
        }
        return List.copyOf(glyphs);
    }

    private static States<Integer> colors(Object value, States<Integer> fallback) {
        if (value == null) return fallback;
        var fields = object(value, "colors");
        return new States<>(fields.containsKey("normal") ? Integer.valueOf(color(fields.get("normal"))) : fallback.normal(),
            fields.containsKey("hovered") ? Integer.valueOf(color(fields.get("hovered"))) : fallback.hovered(),
            fields.containsKey("pressed") ? Integer.valueOf(color(fields.get("pressed"))) : fallback.pressed());
    }

    private static int color(Object value) {
        String rgb = string(value, "color");
        if (!rgb.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Expected a #RRGGBB color");
        return 0xff000000 | Integer.parseInt(rgb.substring(1), 16);
    }

    private static Map<?, ?> object(Object value, String field) {
        if (value instanceof Map<?, ?> map) return map;
        throw new IllegalArgumentException("Expected object: " + field);
    }

    private static String string(Object value, String field) {
        if (value instanceof String string) return string;
        throw new IllegalArgumentException("Expected text: " + field);
    }
}
