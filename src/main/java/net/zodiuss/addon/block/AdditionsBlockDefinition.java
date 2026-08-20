package net.zodiuss.addon.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.Identifier;
import net.zodiuss.addon.item.AddonItemComponents;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record AdditionsBlockDefinition(
        String name,
        String identifier,
        float hardness,
        float blastResistance,
        boolean noOcclusion,
        boolean directional,
        BlockHitboxDefinition hitbox,
        Optional<DataComponentPatch> components,
        List<String> tags,
        BlockType type,
        float cookSpeed,
        BlockSoundDefinition sound,
        BlockLootDefinition loot
) {
    private static final float DEFAULT_HARDNESS = 1.5F;
    private static final float DEFAULT_COOK_SPEED = 1.0F;

    public static AdditionsBlockDefinition parse(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            String name = requireString(json, "name");
            String identifier = requireString(json, "identifier");
            float hardness = parseHardness(json);
            float blastResistance = parseBlastResistance(json, hardness);
            boolean noOcclusion = parseNoOcclusion(json);
            List<String> tags = parseTags(json);
            BlockType type = BlockType.parse(json);
            boolean directional = parseDirectional(json, type);
            BlockHitboxDefinition hitbox = BlockHitboxDefinition.parse(json, type);
            Optional<DataComponentPatch> components = parseComponents(json);
            float cookSpeed = parseCookSpeed(json, type);
            BlockSoundDefinition sound = parseSound(json);
            BlockLootDefinition loot = BlockLootDefinition.parse(json);
            return new AdditionsBlockDefinition(name, identifier, hardness, blastResistance, noOcclusion, directional, hitbox, components, tags, type, cookSpeed, sound, loot);
        }
    }

    public boolean requiresCorrectToolForDrops() {
        for (String tag : tags) {
            Identifier tagId = Identifier.tryParse(tag);
            if (tagId == null) {
                continue;
            }

            String path = tagId.getPath();
            if (path.startsWith("needs_") && path.endsWith("_tool")) {
                return true;
            }
        }

        return false;
    }

    private static float parseHardness(JsonObject json) throws IOException {
        if (!json.has("hardness")) {
            return DEFAULT_HARDNESS;
        }

        if (!json.get("hardness").isJsonPrimitive() || !json.get("hardness").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Block definition field 'hardness' must be a number");
        }

        float hardness = json.get("hardness").getAsFloat();
        if (hardness < 0.0F) {
            throw new IOException("Block definition field 'hardness' must not be negative");
        }

        return hardness;
    }

    private static float parseBlastResistance(JsonObject json, float hardness) throws IOException {
        if (!json.has("blast_resistance")) {
            // Preserve Minecraft's standard strength(hardness) behavior.
            return hardness;
        }

        if (!json.get("blast_resistance").isJsonPrimitive() || !json.get("blast_resistance").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Block definition field 'blast_resistance' must be a number");
        }

        float blastResistance = json.get("blast_resistance").getAsFloat();
        if (blastResistance < 0.0F) {
            throw new IOException("Block definition field 'blast_resistance' must not be negative");
        }

        return blastResistance;
    }

    private static boolean parseNoOcclusion(JsonObject json) throws IOException {
        if (!json.has("no_occlusion")) {
            return false;
        }

        if (!json.get("no_occlusion").isJsonPrimitive() || !json.get("no_occlusion").getAsJsonPrimitive().isBoolean()) {
            throw new IOException("Block definition field 'no_occlusion' must be true or false");
        }

        return json.get("no_occlusion").getAsBoolean();
    }

    private static boolean parseDirectional(JsonObject json, BlockType type) throws IOException {
        if (!json.has("directional")) {
            return false;
        }
        if (type != BlockType.GENERIC) {
            throw new IOException("Block definition field 'directional' is only supported for generic blocks");
        }
        if (!json.get("directional").isJsonPrimitive() || !json.get("directional").getAsJsonPrimitive().isBoolean()) {
            throw new IOException("Block definition field 'directional' must be true or false");
        }

        return json.get("directional").getAsBoolean();
    }

    private static Optional<DataComponentPatch> parseComponents(JsonObject json) throws IOException {
        try {
            return AddonItemComponents.parseOptional(json.get("components"));
        } catch (IOException exception) {
            throw new IOException(exception.getMessage().replace("Item definition", "Block definition"), exception);
        }
    }

    private static float parseCookSpeed(JsonObject json, BlockType type) throws IOException {
        if (!json.has("cook_speed")) {
            return DEFAULT_COOK_SPEED;
        }

        if (type != BlockType.FURNACE) {
            throw new IOException("Block definition field 'cook_speed' is only supported for furnace blocks");
        }

        if (!json.get("cook_speed").isJsonPrimitive() || !json.get("cook_speed").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Block definition field 'cook_speed' must be a number");
        }

        float cookSpeed = json.get("cook_speed").getAsFloat();
        if (cookSpeed <= 0.0F) {
            throw new IOException("Block definition field 'cook_speed' must be greater than 0");
        }

        return cookSpeed;
    }

    private static BlockSoundDefinition parseSound(JsonObject json) throws IOException {
        if (!json.has("sound")) {
            return null;
        }

        return AddonBlockSounds.parse(json.get("sound"));
    }

    private static List<String> parseTags(JsonObject json) throws IOException {
        if (!json.has("tags")) {
            return List.of();
        }

        if (!json.get("tags").isJsonArray()) {
            throw new IOException("Block definition field 'tags' must be an array");
        }

        List<String> tags = new ArrayList<>();
        JsonArray array = json.getAsJsonArray("tags");
        for (JsonElement element : array) {
            if (!element.isJsonPrimitive()) {
                throw new IOException("Block definition field 'tags' must contain strings");
            }

            String value = element.getAsString().trim();
            if (value.isEmpty()) {
                throw new IOException("Block definition field 'tags' must not contain empty strings");
            }

            if (Identifier.tryParse(value) == null) {
                throw new IOException("Block definition tag '" + value + "' is not a valid identifier");
            }

            tags.add(value);
        }

        return List.copyOf(tags);
    }

    private static String requireString(JsonObject json, String key) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) {
            throw new IOException("Block definition is missing required string field '" + key + "'");
        }

        String value = json.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Block definition field '" + key + "' must not be empty");
        }

        return value;
    }
}
