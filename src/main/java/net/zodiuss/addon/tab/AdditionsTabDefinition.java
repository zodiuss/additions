package net.zodiuss.addon.tab;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.item.CreativeModeTab;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public record AdditionsTabDefinition(
        String name,
        String identifier,
        JsonElement icon,
        List<JsonElement> items,
        CreativeModeTab.Row row,
        Integer column
) {
    public static AdditionsTabDefinition parse(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            String name = requireString(json, "name");
            String identifier = requireString(json, "identifier");
            JsonElement icon = requireElement(json, "icon");
            List<JsonElement> items = parseItems(json);
            CreativeModeTab.Row row = parseRow(json);
            Integer column = parseOptionalColumn(json);
            return new AdditionsTabDefinition(name, identifier, icon, items, row, column);
        }
    }

    public String translationKey() {
        return "itemGroup.additions." + identifier;
    }

    private static List<JsonElement> parseItems(JsonObject json) throws IOException {
        if (!json.has("items")) {
            throw new IOException("Tab definition is missing required field 'items'");
        }

        if (!json.get("items").isJsonArray()) {
            throw new IOException("Tab definition field 'items' must be an array");
        }

        JsonArray array = json.getAsJsonArray("items");
        if (array.isEmpty()) {
            throw new IOException("Tab definition field 'items' must not be empty");
        }

        List<JsonElement> items = new ArrayList<>();
        for (JsonElement element : array) {
            items.add(element);
        }

        return List.copyOf(items);
    }

    private static CreativeModeTab.Row parseRow(JsonObject json) throws IOException {
        if (!json.has("row")) {
            return CreativeModeTab.Row.BOTTOM;
        }

        if (!json.get("row").isJsonPrimitive()) {
            throw new IOException("Tab definition field 'row' must be a string");
        }

        return switch (json.get("row").getAsString().trim().toLowerCase()) {
            case "top" -> CreativeModeTab.Row.TOP;
            case "bottom" -> CreativeModeTab.Row.BOTTOM;
            default -> throw new IOException("Tab definition field 'row' must be 'top' or 'bottom'");
        };
    }

    private static Integer parseOptionalColumn(JsonObject json) throws IOException {
        if (!json.has("column")) {
            return null;
        }

        if (!json.get("column").isJsonPrimitive() || !json.get("column").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Tab definition field 'column' must be a number");
        }

        int column = json.get("column").getAsInt();
        if (column < 0) {
            throw new IOException("Tab definition field 'column' must not be negative");
        }

        return column;
    }

    private static JsonElement requireElement(JsonObject json, String key) throws IOException {
        if (!json.has(key)) {
            throw new IOException("Tab definition is missing required field '" + key + "'");
        }

        return json.get(key);
    }

    private static String requireString(JsonObject json, String key) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) {
            throw new IOException("Tab definition is missing required string field '" + key + "'");
        }

        String value = json.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Tab definition field '" + key + "' must not be empty");
        }

        return value;
    }
}
