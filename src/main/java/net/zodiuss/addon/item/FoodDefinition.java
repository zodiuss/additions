package net.zodiuss.addon.item;

import com.google.gson.JsonObject;
import net.minecraft.world.food.FoodProperties;

import java.io.IOException;

public record FoodDefinition(int nutrition, float saturationModifier, boolean alwaysEdible) {
    public static FoodDefinition parse(JsonObject json) throws IOException {
        int nutrition = parseRequiredInt(json, "nutrition");
        float saturation = parseRequiredFloat(json, "saturation");
        boolean alwaysEdible = parseAlwaysEdible(json);
        return new FoodDefinition(nutrition, saturation, alwaysEdible);
    }

    public FoodProperties toFoodProperties() {
        FoodProperties.Builder builder = new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturationModifier);
        if (alwaysEdible) {
            builder.alwaysEdible();
        }

        return builder.build();
    }

    private static boolean parseAlwaysEdible(JsonObject json) throws IOException {
        if (!json.has("always_edible")) {
            return false;
        }

        if (!json.get("always_edible").isJsonPrimitive() || !json.get("always_edible").getAsJsonPrimitive().isBoolean()) {
            throw new IOException("Item definition field 'always_edible' must be a boolean");
        }

        return json.get("always_edible").getAsBoolean();
    }

    private static int parseRequiredInt(JsonObject json, String key) throws IOException {
        if (!json.has(key)) {
            throw new IOException("Food item definition is missing required field '" + key + "'");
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
            throw new IOException("Food item definition is missing required field '" + key + "'");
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
}
