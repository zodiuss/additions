package net.zodiuss.addon.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record AdditionsRecipeDefinition(
        String identifier,
        Map<Character, String> palette,
        List<String> pattern,
        String resultId,
        int resultCount,
        String category
) {
    public static AdditionsRecipeDefinition parse(Path file) throws IOException {
        String fileName = file.getFileName().toString();
        String identifier = fileName.substring(0, fileName.length() - ".json".length());
        if (identifier.isEmpty() || !identifier.matches("[a-z0-9_]+")) {
            throw new IOException("Recipe file name '" + fileName + "' must use lowercase letters, numbers, and underscores");
        }

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            Map<Character, String> palette = parsePalette(json);
            List<String> pattern = parseRecipeGrid(json, palette);
            RecipeResult result = parseResult(json);
            String category = parseCategory(json);
            return new AdditionsRecipeDefinition(identifier, palette, pattern, result.id(), result.count(), category);
        }
    }

    private static Map<Character, String> parsePalette(JsonObject json) throws IOException {
        if (!json.has("palette") || !json.get("palette").isJsonObject()) {
            throw new IOException("Recipe definition is missing required object field 'palette'");
        }

        Map<Character, String> palette = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("palette").entrySet()) {
            String key = entry.getKey().trim();
            if (key.length() != 1 || key.charAt(0) == ' ') {
                throw new IOException("Recipe palette key '" + entry.getKey() + "' must be a single non-space character");
            }

            if (!entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString()) {
                throw new IOException("Recipe palette entry '" + key + "' must be an item identifier string");
            }

            String itemId = normalizeItemId(entry.getValue().getAsString());
            if (palette.put(key.charAt(0), itemId) != null) {
                throw new IOException("Recipe palette key '" + key + "' is defined more than once");
            }
        }

        if (palette.isEmpty()) {
            throw new IOException("Recipe definition field 'palette' must not be empty");
        }

        return Map.copyOf(palette);
    }

    private static List<String> parseRecipeGrid(JsonObject json, Map<Character, String> palette) throws IOException {
        if (!json.has("recipe") || !json.get("recipe").isJsonArray()) {
            throw new IOException("Recipe definition is missing required array field 'recipe'");
        }

        JsonArray array = json.getAsJsonArray("recipe");
        if (array.size() != 9) {
            throw new IOException("Recipe definition field 'recipe' must contain exactly 9 entries for a 3x3 grid");
        }

        char[][] grid = new char[3][3];
        for (int index = 0; index < 9; index++) {
            JsonElement element = array.get(index);
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                throw new IOException("Recipe grid entries must be strings");
            }

            String cell = element.getAsString().trim();
            char symbol;
            if (cell.isEmpty()) {
                symbol = ' ';
            } else if (cell.length() == 1) {
                symbol = cell.charAt(0);
                if (symbol != ' ' && !palette.containsKey(symbol)) {
                    throw new IOException("Recipe grid references unknown palette key '" + symbol + "'");
                }
            } else {
                throw new IOException("Recipe grid entries must be empty or a single palette character");
            }

            grid[index / 3][index % 3] = symbol;
        }

        return shrinkPattern(grid);
    }

    private static List<String> shrinkPattern(char[][] grid) throws IOException {
        int minRow = 3;
        int maxRow = -1;
        int minCol = 3;
        int maxCol = -1;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (grid[row][col] == ' ') {
                    continue;
                }

                minRow = Math.min(minRow, row);
                maxRow = Math.max(maxRow, row);
                minCol = Math.min(minCol, col);
                maxCol = Math.max(maxCol, col);
            }
        }

        if (maxRow < 0) {
            throw new IOException("Recipe definition field 'recipe' must contain at least one ingredient");
        }

        List<String> pattern = new ArrayList<>();
        for (int row = minRow; row <= maxRow; row++) {
            StringBuilder line = new StringBuilder();
            for (int col = minCol; col <= maxCol; col++) {
                line.append(grid[row][col]);
            }
            pattern.add(line.toString());
        }

        return List.copyOf(pattern);
    }

    private static RecipeResult parseResult(JsonObject json) throws IOException {
        if (!json.has("result")) {
            throw new IOException("Recipe definition is missing required field 'result'");
        }

        JsonElement result = json.get("result");
        if (result.isJsonPrimitive() && result.getAsJsonPrimitive().isString()) {
            return new RecipeResult(normalizeItemId(result.getAsString()), 1);
        }

        if (!result.isJsonObject()) {
            throw new IOException("Recipe definition field 'result' must be an item identifier or object");
        }

        JsonObject object = result.getAsJsonObject();
        String id;
        if (object.has("id")) {
            id = requireObjectString(object, "id");
        } else if (object.has("item")) {
            id = requireObjectString(object, "item");
        } else {
            throw new IOException("Recipe result object must include 'id' or 'item'");
        }

        int count = 1;
        if (object.has("count")) {
            if (!object.get("count").isJsonPrimitive() || !object.get("count").getAsJsonPrimitive().isNumber()) {
                throw new IOException("Recipe result field 'count' must be a number between 1 and 99");
            }

            count = object.get("count").getAsInt();
            if (count < 1 || count > 99) {
                throw new IOException("Recipe result field 'count' must be between 1 and 99");
            }
        }

        return new RecipeResult(normalizeItemId(id), count);
    }

    private static String parseCategory(JsonObject json) throws IOException {
        if (!json.has("category")) {
            return "misc";
        }

        if (!json.get("category").isJsonPrimitive()) {
            throw new IOException("Recipe definition field 'category' must be a string");
        }

        String category = json.get("category").getAsString().trim().toLowerCase(Locale.ROOT);
        return switch (category) {
            case "building", "equipment", "redstone", "misc" -> category;
            default -> throw new IOException("Recipe definition field 'category' must be building, equipment, redstone, or misc");
        };
    }

    public static String normalizeItemId(String raw) throws IOException {
        String value = raw.trim();
        if (value.isEmpty()) {
            throw new IOException("Item identifier must not be empty");
        }

        if (!value.contains(":")) {
            value = "minecraft:" + value;
        }

        if (Identifier.tryParse(value) == null) {
            throw new IOException("Item identifier '" + raw + "' is not valid");
        }

        return value;
    }

    private static String requireObjectString(JsonObject object, String key) throws IOException {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IOException("Recipe result field '" + key + "' must be a string");
        }

        String value = object.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Recipe result field '" + key + "' must not be empty");
        }

        return value;
    }

    private record RecipeResult(String id, int count) {
    }
}
