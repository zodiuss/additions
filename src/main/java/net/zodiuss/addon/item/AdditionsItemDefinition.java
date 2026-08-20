package net.zodiuss.addon.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ToolMaterial;
import net.zodiuss.addon.action.ItemActionsDefinition;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public record AdditionsItemDefinition(
        String name,
        String identifier,
        ItemType type,
        ItemGrip grip,
        ToolMaterial tier,
        float attackDamage,
        float attackSpeed,
        Float miningEfficiency,
        int stackSize,
        List<String> tags,
        Integer maxDurability,
        Float cooldown,
        ProjectileDefinition projectile,
        ArmorDefinition armor,
        FoodDefinition food,
        ItemActionsDefinition actions,
        boolean shiny,
        Optional<DataComponentPatch> components
) {
    private static final int DEFAULT_STACK_SIZE = 64;

    public static AdditionsItemDefinition parse(Path file, Set<String> availableActions) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            String name = requireString(json, "name");
            String identifier = requireString(json, "identifier");
            ItemType type = ItemType.parse(json);
            ItemGrip grip = ItemGrip.parse(json, type);
            rejectRemovedField(json, "texture");
            ToolMaterial tier = parseTier(json, type);
            float attackDamage = parseAttackDamage(json, type);
            float attackSpeed = parseAttackSpeed(json, type);
            Float miningEfficiency = parseMiningEfficiency(json, type);
            int stackSize = parseStackSize(json, type);
            List<String> tags = parseTags(json);
            Integer maxDurability = parseMaxDurability(json);
            Float cooldown = parseCooldown(json);
            ProjectileDefinition projectile = parseProjectile(json, type, identifier, availableActions);
            ArmorDefinition armor = parseArmor(json, type);
            FoodDefinition food = parseFood(json, type);
            ItemActionsDefinition actions = ItemActionsDefinition.parse(json, type, availableActions);
            boolean shiny = parseShiny(json);
            Optional<DataComponentPatch> components = parseComponents(json);
            rejectArmorOnlyFields(json, type);
            rejectFoodOnlyFields(json, type);
            return new AdditionsItemDefinition(
                    name, identifier, type, grip, tier, attackDamage, attackSpeed, miningEfficiency, stackSize, tags, maxDurability, cooldown, projectile, armor, food, actions, shiny, components
            );
        }
    }

    private static void rejectRemovedField(JsonObject json, String key) throws IOException {
        if (json.has(key)) {
            throw new IOException(
                    "Item definition field '" + key + "' is no longer supported; use assets/additions/textures/item/{identifier}.png instead"
            );
        }
    }

    private static ToolMaterial parseTier(JsonObject json, ItemType type) throws IOException {
        if (!type.isTool()) {
            if (json.has("tier")) {
                throw new IOException("Item definition field 'tier' is only supported for tool items");
            }

            return null;
        }

        if (!json.has("tier")) {
            throw new IOException("Tool item definition is missing required field 'tier'");
        }

        if (!json.get("tier").isJsonPrimitive()) {
            throw new IOException("Item definition field 'tier' must be a string");
        }

        return switch (json.get("tier").getAsString().trim().toLowerCase(Locale.ROOT)) {
            case "wood", "wooden" -> ToolMaterial.WOOD;
            case "stone" -> ToolMaterial.STONE;
            case "copper" -> ToolMaterial.COPPER;
            case "iron" -> ToolMaterial.IRON;
            case "gold", "golden" -> ToolMaterial.GOLD;
            case "diamond" -> ToolMaterial.DIAMOND;
            case "netherite" -> ToolMaterial.NETHERITE;
            default -> throw new IOException("Item definition field 'tier' must be a supported tool material");
        };
    }

    private static int parseStackSize(JsonObject json, ItemType type) throws IOException {
        if (!json.has("stack_size")) {
            return type.isTool() || type == ItemType.LAUNCHER || type == ItemType.ARMOR ? 1
                    : type == ItemType.PROJECTILE ? 16
                    : DEFAULT_STACK_SIZE;
        }

        if (!json.get("stack_size").isJsonPrimitive() || !json.get("stack_size").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'stack_size' must be a number between 1 and 64");
        }

        int stackSize = json.get("stack_size").getAsInt();
        if (stackSize < 1 || stackSize > 64) {
            throw new IOException("Item definition field 'stack_size' must be between 1 and 64");
        }

        if (type.isTool() && stackSize != 1) {
            throw new IOException("Tool items must have a stack size of 1");
        }

        if (type == ItemType.LAUNCHER && stackSize != 1) {
            throw new IOException("Launcher items must have a stack size of 1");
        }

        if (type == ItemType.ARMOR && stackSize != 1) {
            throw new IOException("Armor items must have a stack size of 1");
        }

        return stackSize;
    }

    private static Integer parseMaxDurability(JsonObject json) throws IOException {
        if (!json.has("max_durability")) {
            return null;
        }

        if (!json.get("max_durability").isJsonPrimitive() || !json.get("max_durability").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'max_durability' must be a positive integer");
        }

        int maxDurability = json.get("max_durability").getAsInt();
        if (maxDurability < 1) {
            throw new IOException("Item definition field 'max_durability' must be at least 1");
        }

        return maxDurability;
    }

    private static Float parseCooldown(JsonObject json) throws IOException {
        if (!json.has("cooldown")) {
            return null;
        }

        if (!json.get("cooldown").isJsonPrimitive() || !json.get("cooldown").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'cooldown' must be a non-negative number of seconds");
        }

        float cooldown = json.get("cooldown").getAsFloat();
        if (cooldown < 0.0F) {
            throw new IOException("Item definition field 'cooldown' must not be negative");
        }

        return cooldown;
    }

    private static ProjectileDefinition parseProjectile(JsonObject json, ItemType type, String identifier, Set<String> availableActions) throws IOException {
        if (type == ItemType.LAUNCHER || type == ItemType.PROJECTILE) {
            return ProjectileDefinition.parse(json, type, identifier, availableActions);
        }

        if (json.has("projectile")) {
            throw new IOException("Item definition field 'projectile' is only supported for launcher and projectile items");
        }

        return null;
    }

    private static ArmorDefinition parseArmor(JsonObject json, ItemType type) throws IOException {
        if (type == ItemType.ARMOR) {
            return ArmorDefinition.parse(json);
        }

        return null;
    }

    private static FoodDefinition parseFood(JsonObject json, ItemType type) throws IOException {
        if (type == ItemType.FOOD) {
            return FoodDefinition.parse(json);
        }

        return null;
    }

    private static void rejectFoodOnlyFields(JsonObject json, ItemType type) throws IOException {
        if (type == ItemType.FOOD) {
            return;
        }

        if (json.has("nutrition")) {
            throw new IOException("Item definition field 'nutrition' is only supported for food items");
        }

        if (json.has("saturation")) {
            throw new IOException("Item definition field 'saturation' is only supported for food items");
        }

        if (json.has("always_edible")) {
            throw new IOException("Item definition field 'always_edible' is only supported for food items");
        }
    }

    private static void rejectArmorOnlyFields(JsonObject json, ItemType type) throws IOException {
        if (type == ItemType.ARMOR) {
            return;
        }

        if (json.has("armor_type")) {
            throw new IOException("Item definition field 'armor_type' is only supported for armor items");
        }

        if (json.has("equipment")) {
            throw new IOException("Item definition field 'equipment' is only supported for armor items");
        }

        if (json.has("armor")) {
            throw new IOException("Item definition field 'armor' is only supported for armor items");
        }

        if (json.has("toughness")) {
            throw new IOException("Item definition field 'toughness' is only supported for armor items");
        }

        if (json.has("knockback_resistance")) {
            throw new IOException("Item definition field 'knockback_resistance' is only supported for armor items");
        }
    }

    private static float parseAttackDamage(JsonObject json, ItemType type) throws IOException {
        if (!json.has("attack_damage")) {
            return type.defaultAttackDamage();
        }

        if (!type.isTool()) {
            throw new IOException("Item definition field 'attack_damage' is only supported for tool items");
        }

        return parseFloatField(json, "attack_damage");
    }

    private static float parseAttackSpeed(JsonObject json, ItemType type) throws IOException {
        if (!json.has("attack_speed")) {
            return type.defaultAttackSpeed();
        }

        if (!type.isTool()) {
            throw new IOException("Item definition field 'attack_speed' is only supported for tool items");
        }

        return parseFloatField(json, "attack_speed");
    }

    private static Float parseMiningEfficiency(JsonObject json, ItemType type) throws IOException {
        if (!json.has("mining_efficiency")) {
            return null;
        }

        if (!type.isMiningTool()) {
            throw new IOException("Item definition field 'mining_efficiency' is only supported for pickaxe, axe, shovel, hoe, and multitool items");
        }

        if (!json.get("mining_efficiency").isJsonPrimitive() || !json.get("mining_efficiency").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'mining_efficiency' must be a number");
        }

        float miningEfficiency = json.get("mining_efficiency").getAsFloat();
        if (miningEfficiency <= 0.0F) {
            throw new IOException("Item definition field 'mining_efficiency' must be greater than 0");
        }

        return miningEfficiency;
    }

    private static float parseFloatField(JsonObject json, String key) throws IOException {
        if (!json.get(key).isJsonPrimitive() || !json.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field '" + key + "' must be a number");
        }

        float value = json.get(key).getAsFloat();
        if (key.equals("attack_speed") && value <= 0.0F) {
            throw new IOException("Item definition field 'attack_speed' must be greater than 0");
        }

        if (key.equals("attack_damage") && value < 0.0F) {
            throw new IOException("Item definition field 'attack_damage' must not be negative");
        }

        return value;
    }

    private static boolean parseShiny(JsonObject json) throws IOException {
        if (!json.has("shiny")) {
            return false;
        }

        if (!json.get("shiny").isJsonPrimitive() || !json.get("shiny").getAsJsonPrimitive().isBoolean()) {
            throw new IOException("Item definition field 'shiny' must be a boolean");
        }

        return json.get("shiny").getAsBoolean();
    }

    private static Optional<DataComponentPatch> parseComponents(JsonObject json) throws IOException {
        if (json.has("nbt")) {
            throw new IOException(
                    "Item definition field 'nbt' is no longer supported; use 'components' with vanilla item components instead"
            );
        }

        if (!json.has("components")) {
            return Optional.empty();
        }

        return AddonItemComponents.parseOptional(json.get("components"));
    }

    private static List<String> parseTags(JsonObject json) throws IOException {
        if (!json.has("tags")) {
            return List.of();
        }

        if (!json.get("tags").isJsonArray()) {
            throw new IOException("Item definition field 'tags' must be an array");
        }

        List<String> tags = new ArrayList<>();
        JsonArray array = json.getAsJsonArray("tags");
        for (JsonElement element : array) {
            if (!element.isJsonPrimitive()) {
                throw new IOException("Item definition field 'tags' must contain strings");
            }

            String value = element.getAsString().trim();
            if (value.isEmpty()) {
                throw new IOException("Item definition field 'tags' must not contain empty strings");
            }

            if (Identifier.tryParse(value) == null) {
                throw new IOException("Item definition tag '" + value + "' is not a valid identifier");
            }

            tags.add(value);
        }

        return List.copyOf(tags);
    }

    private static String requireString(JsonObject json, String key) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) {
            throw new IOException("Item definition is missing required string field '" + key + "'");
        }

        String value = json.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Item definition field '" + key + "' must not be empty");
        }

        return value;
    }
}
