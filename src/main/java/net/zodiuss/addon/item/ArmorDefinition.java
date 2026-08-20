package net.zodiuss.addon.item;

import com.google.gson.JsonObject;

import java.io.IOException;

public record ArmorDefinition(
        ArmorPieceType armorType,
        String equipment,
        int armor,
        float toughness,
        float knockbackResistance
) {
    public static ArmorDefinition parse(JsonObject json) throws IOException {
        ArmorPieceType armorType = ArmorPieceType.parse(json);
        String equipment = requireString(json, "equipment");
        validateIdentifier(equipment, "equipment");
        int armor = parseRequiredInt(json, "armor");
        float toughness = parseRequiredFloat(json, "toughness");
        float knockbackResistance = parseKnockbackResistance(json);
        return new ArmorDefinition(armorType, equipment, armor, toughness, knockbackResistance);
    }

    private static float parseKnockbackResistance(JsonObject json) throws IOException {
        if (!json.has("knockback_resistance")) {
            return 0.0F;
        }

        if (!json.get("knockback_resistance").isJsonPrimitive() || !json.get("knockback_resistance").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'knockback_resistance' must be a number");
        }

        float knockbackResistance = json.get("knockback_resistance").getAsFloat();
        if (knockbackResistance < 0.0F) {
            throw new IOException("Item definition field 'knockback_resistance' must not be negative");
        }

        return knockbackResistance;
    }

    private static int parseRequiredInt(JsonObject json, String key) throws IOException {
        if (!json.has(key)) {
            throw new IOException("Armor item definition is missing required field '" + key + "'");
        }

        if (!json.get(key).isJsonPrimitive() || !json.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field '" + key + "' must be a number");
        }

        int value = json.get(key).getAsInt();
        if (value < 0) {
            throw new IOException("Item definition field '" + key + "' must not be negative");
        }

        return value;
    }

    private static float parseRequiredFloat(JsonObject json, String key) throws IOException {
        if (!json.has(key)) {
            throw new IOException("Armor item definition is missing required field '" + key + "'");
        }

        if (!json.get(key).isJsonPrimitive() || !json.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field '" + key + "' must be a number");
        }

        float value = json.get(key).getAsFloat();
        if (value < 0.0F) {
            throw new IOException("Item definition field '" + key + "' must not be negative");
        }

        return value;
    }

    private static void validateIdentifier(String value, String field) throws IOException {
        if (!value.matches("[a-z0-9_]+")) {
            throw new IOException("Item definition field '" + field + "' must use lowercase letters, numbers, and underscores");
        }
    }

    private static String requireString(JsonObject json, String key) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) {
            throw new IOException("Armor item definition is missing required string field '" + key + "'");
        }

        String value = json.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Item definition field '" + key + "' must not be empty");
        }

        return value;
    }
}
