package net.zodiuss.addon.item;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.Locale;

public enum ItemType {
    GENERIC,
    PICKAXE,
    AXE,
    SHOVEL,
    HOE,
    SWORD,
    SPEAR,
    MULTITOOL,
    LAUNCHER,
    PROJECTILE,
    ARMOR,
    FOOD;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isTool() {
        return this != GENERIC && this != LAUNCHER && this != PROJECTILE && this != ARMOR && this != FOOD;
    }

    public boolean isMiningTool() {
        return this == PICKAXE || this == AXE || this == SHOVEL || this == HOE || this == MULTITOOL;
    }

    public float defaultAttackDamage() {
        return switch (this) {
            case SWORD -> 6.0F;
            case SPEAR -> 6.0F;
            case PICKAXE -> 4.0F;
            case AXE, MULTITOOL -> 9.0F;
            case SHOVEL -> 4.5F;
            case HOE -> 3.0F;
            case GENERIC, LAUNCHER, PROJECTILE, ARMOR, FOOD -> 0.0F;
        };
    }

    public float defaultAttackSpeed() {
        return switch (this) {
            case SWORD -> 1.6F;
            case SPEAR -> 1.4F;
            case PICKAXE -> 1.2F;
            case AXE, MULTITOOL -> 0.8F;
            case SHOVEL -> 1.0F;
            case HOE -> 1.0F;
            case GENERIC, LAUNCHER, PROJECTILE, ARMOR, FOOD -> 4.0F;
        };
    }

    public static ItemType parse(JsonObject json) throws IOException {
        if (!json.has("type")) {
            return GENERIC;
        }

        if (!json.get("type").isJsonPrimitive()) {
            throw new IOException("Item definition field 'type' must be a string");
        }

        String value = json.get("type").getAsString().trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "generic" -> GENERIC;
            case "pickaxe" -> PICKAXE;
            case "axe" -> AXE;
            case "shovel" -> SHOVEL;
            case "hoe" -> HOE;
            case "sword" -> SWORD;
            case "spear" -> SPEAR;
            case "multitool" -> MULTITOOL;
            case "launcher" -> LAUNCHER;
            case "projectile" -> PROJECTILE;
            case "armor" -> ARMOR;
            case "food" -> FOOD;
            default -> throw new IOException("Unknown item type '" + value + "'");
        };
    }
}
