package net.zodiuss.addon.item;

import com.google.gson.JsonObject;
import net.minecraft.world.item.equipment.ArmorType;

import java.io.IOException;
import java.util.Locale;

public enum ArmorPieceType {
    HELMET(ArmorType.HELMET),
    CHESTPLATE(ArmorType.CHESTPLATE),
    LEGGINGS(ArmorType.LEGGINGS),
    BOOTS(ArmorType.BOOTS);

    private final ArmorType vanillaType;

    ArmorPieceType(ArmorType vanillaType) {
        this.vanillaType = vanillaType;
    }

    public ArmorType vanillaType() {
        return this.vanillaType;
    }

    public static ArmorPieceType parse(JsonObject json) throws IOException {
        if (!json.has("armor_type")) {
            throw new IOException("Armor item definition is missing required field 'armor_type'");
        }

        if (!json.get("armor_type").isJsonPrimitive()) {
            throw new IOException("Item definition field 'armor_type' must be a string");
        }

        return switch (json.get("armor_type").getAsString().trim().toLowerCase(Locale.ROOT)) {
            case "helmet" -> HELMET;
            case "chestplate" -> CHESTPLATE;
            case "leggings" -> LEGGINGS;
            case "boots" -> BOOTS;
            default -> throw new IOException(
                    "Item definition field 'armor_type' must be 'helmet', 'chestplate', 'leggings', or 'boots'"
            );
        };
    }
}
