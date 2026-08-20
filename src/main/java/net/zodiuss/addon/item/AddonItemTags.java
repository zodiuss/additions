package net.zodiuss.addon.item;

import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.AdditionsAddon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AddonItemTags {
    private AddonItemTags() {
    }

    public static Map<Identifier, List<Identifier>> collectItemTags(AdditionsAddon addon) {
        Map<Identifier, List<Identifier>> tags = new LinkedHashMap<>();

        for (AdditionsItemDefinition item : addon.items()) {
            Identifier itemId = Identifier.fromNamespaceAndPath(Additions.MOD_ID, item.identifier());
            for (String tag : implicitTags(item)) {
                tags.computeIfAbsent(Identifier.parse(tag), ignored -> new ArrayList<>()).add(itemId);
            }
        }

        return tags;
    }

    private static List<String> implicitTags(AdditionsItemDefinition item) {
        List<String> tags = new ArrayList<>(item.tags());

        switch (item.type()) {
            case PICKAXE -> addImplicitTag(tags, "minecraft:pickaxes");
            case AXE -> addImplicitTag(tags, "minecraft:axes");
            case SHOVEL -> addImplicitTag(tags, "minecraft:shovels");
            case HOE -> addImplicitTag(tags, "minecraft:hoes");
            case SWORD -> addImplicitTag(tags, "minecraft:swords");
            case SPEAR -> addImplicitTag(tags, "minecraft:spears");
            case MULTITOOL -> {
                addImplicitTag(tags, "minecraft:pickaxes");
                addImplicitTag(tags, "minecraft:axes");
                addImplicitTag(tags, "minecraft:shovels");
                addImplicitTag(tags, "minecraft:hoes");
            }
            case ARMOR -> addImplicitTag(tags, armorSlotTag(item));
            case FOOD -> addImplicitTag(tags, "minecraft:foods");
            case GENERIC, LAUNCHER, PROJECTILE -> {
            }
        }

        String enchantableTag = switch (item.type()) {
            case PICKAXE, AXE, SHOVEL, HOE, MULTITOOL -> "minecraft:enchantable/mining";
            case SWORD -> "minecraft:enchantable/weapon";
            case SPEAR -> "minecraft:enchantable/sharp_weapon";
            case LAUNCHER -> "minecraft:enchantable/bow";
            case ARMOR -> "minecraft:enchantable/armor";
            case GENERIC, PROJECTILE, FOOD -> null;
        };

        if (enchantableTag != null) {
            addImplicitTag(tags, enchantableTag);
        }

        return tags;
    }

    private static void addImplicitTag(List<String> tags, String tag) {
        if (tag != null && !tags.contains(tag)) {
            tags.add(tag);
        }
    }

    private static String armorSlotTag(AdditionsItemDefinition item) {
        if (item.armor() == null) {
            return null;
        }

        return switch (item.armor().armorType()) {
            case HELMET -> "minecraft:head_armor";
            case CHESTPLATE -> "minecraft:chest_armor";
            case LEGGINGS -> "minecraft:leg_armor";
            case BOOTS -> "minecraft:foot_armor";
        };
    }

    public static String toResourcePath(Identifier tagId) {
        return "data/" + tagId.getNamespace() + "/tags/item/" + tagId.getPath() + ".json";
    }

    public static String toTagJson(List<Identifier> itemIds) {
        StringBuilder values = new StringBuilder();
        for (int index = 0; index < itemIds.size(); index++) {
            if (index > 0) {
                values.append(",\n");
            }
            values.append("    \"").append(itemIds.get(index)).append('"');
        }

        return """
                {
                  "values": [
                %s
                  ]
                }
                """.formatted(values);
    }
}
