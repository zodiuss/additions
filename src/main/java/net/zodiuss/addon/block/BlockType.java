package net.zodiuss.addon.block;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.Locale;

public enum BlockType {
    GENERIC,
    PILLAR,
    HORIZONTAL_FACING,
    CRAFTING_TABLE,
    FURNACE,
    STAIRS,
    SLAB,
    FENCE,
    CARPET;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static BlockType parse(JsonObject json) throws IOException {
        if (!json.has("type")) {
            return GENERIC;
        }

        if (!json.get("type").isJsonPrimitive()) {
            throw new IOException("Block definition field 'type' must be a string");
        }

        String value = json.get("type").getAsString().trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "generic" -> GENERIC;
            case "pillar" -> PILLAR;
            case "horizontal_facing" -> HORIZONTAL_FACING;
            case "crafting_table" -> CRAFTING_TABLE;
            case "furnace" -> FURNACE;
            case "stairs" -> STAIRS;
            case "slab" -> SLAB;
            case "fence" -> FENCE;
            case "carpet" -> CARPET;
            default -> throw new IOException("Unknown block type '" + value + "'");
        };
    }

    public boolean usesMultipartBlockstate() {
        return this == FENCE;
    }

    public boolean usesAxisBlockstate() {
        return this == PILLAR;
    }

    public boolean usesFacingBlockstate() {
        return this == HORIZONTAL_FACING || this == FURNACE;
    }
}
