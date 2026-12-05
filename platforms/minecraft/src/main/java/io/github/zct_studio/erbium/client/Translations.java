// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class Translations {
    private static final JsonObject ENGLISH = read("en_us");
    private static final JsonObject CHINESE = read("zh_cn");

    static Component label(String key, Object... arguments) {
        String id = "erbium." + key;
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        JsonObject labels = language.equals("zh_cn") ? CHINESE : ENGLISH;
        String fallback = labels.has(id) ? labels.get(id).getAsString() : id;
        return Component.translatableWithFallback(id, fallback, arguments);
    }

    private static JsonObject read(String language) {
        try (var input = Translations.class.getResourceAsStream("/assets/erbium/lang/" + language + ".json")) {
            if (input == null) return new JsonObject();
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read Erbium translations for " + language, e);
        }
    }
}
