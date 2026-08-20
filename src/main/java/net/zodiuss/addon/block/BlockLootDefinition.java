package net.zodiuss.addon.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.recipe.AdditionsRecipeDefinition;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public record BlockLootDefinition(List<BlockLootEntry> entries) {
    public static final BlockLootDefinition SELF = new BlockLootDefinition(List.of(BlockLootEntry.self()));
    public static final BlockLootDefinition NONE = new BlockLootDefinition(List.of());

    public static BlockLootDefinition parse(JsonObject json) throws IOException {
        if (!json.has("loot")) {
            return SELF;
        }

        JsonElement loot = json.get("loot");
        if (loot.isJsonPrimitive() && loot.getAsJsonPrimitive().isString()) {
            String value = loot.getAsString().trim().toLowerCase(java.util.Locale.ROOT);
            return switch (value) {
                case "self" -> SELF;
                case "none", "empty" -> NONE;
                default -> new BlockLootDefinition(List.of(BlockLootEntry.item(AdditionsRecipeDefinition.normalizeItemId(loot.getAsString()), 1, 1, 1.0F)));
            };
        }

        if (loot.isJsonPrimitive() && loot.getAsJsonPrimitive().isBoolean()) {
            return loot.getAsBoolean() ? SELF : NONE;
        }

        if (!loot.isJsonArray()) {
            throw new IOException("Block definition field 'loot' must be 'self', 'none', an item id, or an array");
        }

        JsonArray array = loot.getAsJsonArray();
        if (array.isEmpty()) {
            return NONE;
        }

        List<BlockLootEntry> entries = new ArrayList<>();
        for (JsonElement element : array) {
            entries.add(parseEntry(element));
        }

        return new BlockLootDefinition(List.copyOf(entries));
    }

    private static BlockLootEntry parseEntry(JsonElement element) throws IOException {
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String value = element.getAsString().trim();
            if (value.equalsIgnoreCase("self")) {
                return BlockLootEntry.self();
            }

            return BlockLootEntry.item(AdditionsRecipeDefinition.normalizeItemId(value), 1, 1, 1.0F);
        }

        if (!element.isJsonObject()) {
            throw new IOException("Block loot entries must be strings or objects");
        }

        JsonObject object = element.getAsJsonObject();
        String item;
        if (object.has("item")) {
            item = requireString(object, "item");
        } else if (object.has("id")) {
            item = requireString(object, "id");
        } else {
            throw new IOException("Block loot entry must include 'item' or 'id'");
        }

        if (item.equalsIgnoreCase("self")) {
            CountRange count = parseCount(object);
            float chance = parseChance(object);
            return new BlockLootEntry(true, null, count.min(), count.max(), chance);
        }

        CountRange count = parseCount(object);
        float chance = parseChance(object);
        return BlockLootEntry.item(AdditionsRecipeDefinition.normalizeItemId(item), count.min(), count.max(), chance);
    }

    private static CountRange parseCount(JsonObject object) throws IOException {
        if (!object.has("count")) {
            return new CountRange(1, 1);
        }

        JsonElement count = object.get("count");
        if (count.isJsonPrimitive() && count.getAsJsonPrimitive().isNumber()) {
            int value = count.getAsInt();
            if (value < 1) {
                throw new IOException("Block loot count must be at least 1");
            }

            return new CountRange(value, value);
        }

        if (!count.isJsonObject()) {
            throw new IOException("Block loot count must be a number or {min, max} object");
        }

        JsonObject range = count.getAsJsonObject();
        int min = requirePositiveInt(range, "min");
        int max = requirePositiveInt(range, "max");
        if (max < min) {
            throw new IOException("Block loot count max must be greater than or equal to min");
        }

        return new CountRange(min, max);
    }

    private static float parseChance(JsonObject object) throws IOException {
        if (!object.has("chance")) {
            return 1.0F;
        }

        if (!object.get("chance").isJsonPrimitive() || !object.get("chance").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Block loot chance must be a number between 0 and 1");
        }

        float chance = object.get("chance").getAsFloat();
        if (chance <= 0.0F || chance > 1.0F) {
            throw new IOException("Block loot chance must be greater than 0 and at most 1");
        }

        return chance;
    }

    private static int requirePositiveInt(JsonObject object, String key) throws IOException {
        if (!object.has(key) || !object.get(key).isJsonPrimitive() || !object.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IOException("Block loot count field '" + key + "' must be a positive integer");
        }

        int value = object.get(key).getAsInt();
        if (value < 1) {
            throw new IOException("Block loot count field '" + key + "' must be at least 1");
        }

        return value;
    }

    private static String requireString(JsonObject object, String key) throws IOException {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IOException("Block loot field '" + key + "' must be a string");
        }

        String value = object.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Block loot field '" + key + "' must not be empty");
        }

        return value;
    }

    public record BlockLootEntry(boolean selfDrop, String itemId, int minCount, int maxCount, float chance) {
        public static BlockLootEntry self() {
            return new BlockLootEntry(true, null, 1, 1, 1.0F);
        }

        public static BlockLootEntry item(String itemId, int minCount, int maxCount, float chance) {
            return new BlockLootEntry(false, itemId, minCount, maxCount, chance);
        }

        public String resolvedItemId(String blockIdentifier) {
            return selfDrop ? Identifier.fromNamespaceAndPath(Additions.MOD_ID, blockIdentifier).toString() : itemId;
        }
    }

    private record CountRange(int min, int max) {
    }
}
