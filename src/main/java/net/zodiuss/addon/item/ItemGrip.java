package net.zodiuss.addon.item;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.Locale;

public enum ItemGrip {
    GENERATED("minecraft:item/generated"),
    HANDHELD("minecraft:item/handheld"),
    BOW("minecraft:item/bow");

    private final String modelParent;

    ItemGrip(String modelParent) {
        this.modelParent = modelParent;
    }

    public String modelParent() {
        return modelParent;
    }

    public static ItemGrip defaultFor(ItemType type) {
        return switch (type) {
            case LAUNCHER -> BOW;
            case PROJECTILE -> GENERATED;
            case GENERIC, ARMOR, FOOD -> GENERATED;
            default -> HANDHELD;
        };
    }

    public static ItemGrip parse(JsonObject json, ItemType type) throws IOException {
        if (!json.has("grip")) {
            return defaultFor(type);
        }

        if (!json.get("grip").isJsonPrimitive()) {
            throw new IOException("Item definition field 'grip' must be a string");
        }

        return switch (json.get("grip").getAsString().trim().toLowerCase(Locale.ROOT)) {
            case "generated" -> GENERATED;
            case "handheld" -> HANDHELD;
            case "bow" -> BOW;
            default -> throw new IOException("Item definition field 'grip' must be 'generated', 'handheld', or 'bow'");
        };
    }
}
