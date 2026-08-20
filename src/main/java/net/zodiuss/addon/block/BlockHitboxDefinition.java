package net.zodiuss.addon.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;

/** A generic block's collision, outline, and selection box in Minecraft model units (0-16). */
public record BlockHitboxDefinition(
        float offsetX,
        float offsetY,
        float offsetZ,
        float sizeX,
        float sizeY,
        float sizeZ
) {
    public static BlockHitboxDefinition parse(JsonObject json, BlockType type) throws IOException {
        if (!json.has("hitbox")) {
            return null;
        }

        if (type != BlockType.GENERIC) {
            throw new IOException("Block definition field 'hitbox' is only supported for generic blocks");
        }
        if (!json.get("hitbox").isJsonObject()) {
            throw new IOException("Block definition field 'hitbox' must be an object");
        }

        JsonObject hitbox = json.getAsJsonObject("hitbox");
        float[] offset = vector(hitbox, "offset");
        float[] size = vector(hitbox, "size");
        for (int index = 0; index < 3; index++) {
            if (offset[index] < 0.0F || size[index] <= 0.0F || offset[index] + size[index] > 16.0F) {
                throw new IOException("Block definition hitbox must stay within the 0-16 block bounds and have a positive size");
            }
        }

        return new BlockHitboxDefinition(offset[0], offset[1], offset[2], size[0], size[1], size[2]);
    }

    private static float[] vector(JsonObject hitbox, String key) throws IOException {
        if (!hitbox.has(key) || !hitbox.get(key).isJsonArray()) {
            throw new IOException("Block definition hitbox field '" + key + "' must be a three-number array");
        }

        JsonArray values = hitbox.getAsJsonArray(key);
        if (values.size() != 3) {
            throw new IOException("Block definition hitbox field '" + key + "' must contain exactly three numbers");
        }

        float[] vector = new float[3];
        for (int index = 0; index < 3; index++) {
            JsonElement value = values.get(index);
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
                throw new IOException("Block definition hitbox field '" + key + "' must contain only numbers");
            }
            vector[index] = value.getAsFloat();
            if (!Float.isFinite(vector[index])) {
                throw new IOException("Block definition hitbox field '" + key + "' must contain only finite numbers");
            }
        }
        return vector;
    }
}
