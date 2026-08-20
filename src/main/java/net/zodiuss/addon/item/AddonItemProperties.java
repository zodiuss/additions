package net.zodiuss.addon.item;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.item.component.Tool.Rule;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.zodiuss.Additions;

import java.util.List;

public final class AddonItemProperties {
    private static final float PLAYER_BASE_ATTACK_DAMAGE = 1.0F;
    private static final float PLAYER_BASE_ATTACK_SPEED = 4.0F;
    private static final int DEFAULT_ARMOR_DURABILITY_MULTIPLIER = 15;
    private static final int DEFAULT_ARMOR_ENCHANTABILITY = 10;

    private AddonItemProperties() {
    }

    public static Item.Properties applyShiny(Item.Properties properties, AdditionsItemDefinition definition) {
        if (!definition.shiny()) {
            return properties;
        }

        return properties.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    public static Item.Properties applyCooldown(Item.Properties properties, AdditionsItemDefinition definition) {
        if (definition.cooldown() == null) {
            return properties;
        }

        return properties.component(DataComponents.USE_COOLDOWN, new UseCooldown(definition.cooldown()));
    }

    public static Item.Properties applyComponents(Item.Properties properties, AdditionsItemDefinition definition) {
        if (definition.components().isEmpty()) {
            return properties;
        }

        if (definition.type() == ItemType.GENERIC || definition.type() == ItemType.LAUNCHER || definition.type() == ItemType.PROJECTILE || definition.type() == ItemType.FOOD) {
            properties = properties.attributes(AddonItemComponents.mergeAttributeModifiers(
                    ItemAttributeModifiers.EMPTY,
                    definition.components()
            ));
        }

        return AddonItemComponents.apply(properties, definition.components().get());
    }

    public static Item.Properties createFood(AdditionsItemDefinition definition, ResourceKey<Item> itemKey) {
        Item.Properties properties = new Item.Properties()
                .setId(itemKey)
                .stacksTo(definition.stackSize())
                .food(definition.food().toFoodProperties());

        if (definition.maxDurability() != null) {
            properties.durability(definition.maxDurability());
        }

        return properties;
    }

    public static Item.Properties createArmor(AdditionsItemDefinition definition, ResourceKey<Item> itemKey) {
        ArmorDefinition armor = definition.armor();
        ArmorType armorType = armor.armorType().vanillaType();
        int durability = definition.maxDurability() != null
                ? definition.maxDurability()
                : armorType.getDurability(DEFAULT_ARMOR_DURABILITY_MULTIPLIER);
        ResourceKey<EquipmentAsset> equipmentAsset = ResourceKey.create(
                EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(Additions.MOD_ID, armor.equipment())
        );

        return new Item.Properties()
                .setId(itemKey)
                .stacksTo(1)
                .durability(durability)
                .enchantable(DEFAULT_ARMOR_ENCHANTABILITY)
                .attributes(AddonItemComponents.mergeAttributeModifiers(
                        createArmorAttributes(armor, armorType),
                        definition.components()
                ))
                .component(
                        DataComponents.EQUIPPABLE,
                        Equippable.builder(armorType.getSlot())
                                .setEquipSound(SoundEvents.ARMOR_EQUIP_GENERIC)
                                .setAsset(equipmentAsset)
                                .build()
                );
    }

    private static ItemAttributeModifiers createArmorAttributes(ArmorDefinition armor, ArmorType armorType) {
        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(armorType.getSlot());
        Identifier modifierId = Identifier.withDefaultNamespace("armor." + armorType.getName());
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder()
                .add(
                        Attributes.ARMOR,
                        new AttributeModifier(modifierId, armor.armor(), Operation.ADD_VALUE),
                        slotGroup
                )
                .add(
                        Attributes.ARMOR_TOUGHNESS,
                        new AttributeModifier(modifierId, armor.toughness(), Operation.ADD_VALUE),
                        slotGroup
                );

        if (armor.knockbackResistance() > 0.0F) {
            modifiers.add(
                    Attributes.KNOCKBACK_RESISTANCE,
                    new AttributeModifier(modifierId, armor.knockbackResistance(), Operation.ADD_VALUE),
                    slotGroup
            );
        }

        return modifiers.build();
    }

    public static Item.Properties createTool(AdditionsItemDefinition definition, ResourceKey<Item> itemKey) {
        if (definition.type() == ItemType.SPEAR) {
            return createSpear(definition, itemKey);
        }

        ToolMaterial tier = definition.tier();
        Item.Properties properties = new Item.Properties().setId(itemKey);

        applyTierCommon(properties, tier, definition.maxDurability());
        applyToolComponent(properties, definition);
        applyExactCombatAttributes(properties, definition, definition.attackDamage(), definition.attackSpeed());
        applyWeaponComponent(properties, definition.type());

        return properties;
    }

    public static Item.Properties createSpear(AdditionsItemDefinition definition, ResourceKey<Item> itemKey) {
        ToolMaterial tier = definition.tier();
        Item.Properties properties = new Item.Properties().setId(itemKey);
        float[] kinetic = spearKineticParameters(tier);

        properties.spear(
                tier,
                kinetic[0],
                kinetic[1],
                kinetic[2],
                kinetic[3],
                kinetic[4],
                kinetic[5],
                kinetic[6],
                kinetic[7],
                kinetic[8]
        );

        if (definition.maxDurability() != null) {
            properties.durability(definition.maxDurability());
        }

        applyExactCombatAttributes(properties, definition, definition.attackDamage(), definition.attackSpeed());
        return properties;
    }

    private static float[] spearKineticParameters(ToolMaterial tier) {
        if (tier == ToolMaterial.WOOD) {
            return new float[] {0.65F, 0.7F, 0.75F, 5.0F, 14.0F, 10.0F, 5.1F, 15.0F, 4.6F};
        }
        if (tier == ToolMaterial.STONE) {
            return new float[] {0.75F, 0.82F, 0.7F, 4.5F, 13.0F, 9.0F, 5.1F, 13.75F, 4.6F};
        }
        if (tier == ToolMaterial.COPPER) {
            return new float[] {0.85F, 0.82F, 0.65F, 4.0F, 12.0F, 8.25F, 5.1F, 12.5F, 4.6F};
        }
        if (tier == ToolMaterial.IRON) {
            return new float[] {0.95F, 0.95F, 0.6F, 2.5F, 11.0F, 6.75F, 5.1F, 11.25F, 4.6F};
        }
        if (tier == ToolMaterial.GOLD) {
            return new float[] {0.95F, 0.7F, 0.7F, 3.5F, 13.0F, 8.5F, 5.1F, 13.75F, 4.6F};
        }
        if (tier == ToolMaterial.DIAMOND) {
            return new float[] {1.05F, 1.075F, 0.5F, 3.0F, 10.0F, 6.5F, 5.1F, 10.0F, 4.6F};
        }
        if (tier == ToolMaterial.NETHERITE) {
            return new float[] {1.15F, 1.2F, 0.4F, 2.5F, 9.0F, 5.5F, 5.1F, 8.75F, 4.6F};
        }

        return new float[] {0.95F, 0.95F, 0.6F, 2.5F, 11.0F, 6.75F, 5.1F, 11.25F, 4.6F};
    }

    private static void applyTierCommon(Item.Properties properties, ToolMaterial tier, Integer maxDurability) {
        int durability = maxDurability != null ? maxDurability : tier.durability();
        properties.durability(durability)
                .repairable(tier.repairItems())
                .enchantable(tier.enchantmentValue());
    }

    private static void applyToolComponent(Item.Properties properties, AdditionsItemDefinition definition) {
        ToolMaterial tier = definition.tier();
        ItemType type = definition.type();
        float miningEfficiency = definition.miningEfficiency() != null ? definition.miningEfficiency() : tier.speed();
        HolderGetter<Block> blocks = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);

        Tool tool = switch (type) {
            case SWORD -> new Tool(
                    List.of(
                            Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
                            Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
                            Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)
                    ),
                    1.0F,
                    2,
                    false
            );
            case MULTITOOL -> createMultitool(blocks, tier, miningEfficiency);
            case PICKAXE -> createMiningTool(blocks, tier, BlockTags.MINEABLE_WITH_PICKAXE, miningEfficiency);
            case AXE -> createMiningTool(blocks, tier, BlockTags.MINEABLE_WITH_AXE, miningEfficiency);
            case SHOVEL -> createMiningTool(blocks, tier, BlockTags.MINEABLE_WITH_SHOVEL, miningEfficiency);
            case HOE -> createMiningTool(blocks, tier, BlockTags.MINEABLE_WITH_HOE, miningEfficiency);
            case SPEAR -> throw new IllegalArgumentException("Spear items do not use tool properties");
            case GENERIC, PROJECTILE, FOOD, LAUNCHER -> throw new IllegalArgumentException("Item type does not use tool properties");
            case ARMOR -> throw new IllegalArgumentException("Armor items do not use tool properties");
        };

        properties.component(DataComponents.TOOL, tool);
    }

    private static Tool createMiningTool(
            HolderGetter<Block> blocks,
            ToolMaterial tier,
            net.minecraft.tags.TagKey<Block> mineableTag,
            float miningEfficiency
    ) {
        return new Tool(
                List.of(
                        Rule.deniesDrops(blocks.getOrThrow(tier.incorrectBlocksForDrops())),
                        Rule.minesAndDrops(blocks.getOrThrow(mineableTag), miningEfficiency)
                ),
                1.0F,
                1,
                true
        );
    }

    private static Tool createMultitool(HolderGetter<Block> blocks, ToolMaterial tier, float miningEfficiency) {
        return new Tool(
                List.of(
                        Rule.deniesDrops(blocks.getOrThrow(tier.incorrectBlocksForDrops())),
                        Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), miningEfficiency),
                        Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_AXE), miningEfficiency),
                        Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL), miningEfficiency),
                        Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_HOE), miningEfficiency)
                ),
                1.0F,
                1,
                true
        );
    }

    private static void applyExactCombatAttributes(
            Item.Properties properties,
            AdditionsItemDefinition definition,
            float attackDamage,
            float attackSpeed
    ) {
        ItemAttributeModifiers base = ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(
                                Item.BASE_ATTACK_DAMAGE_ID,
                                attackDamage - PLAYER_BASE_ATTACK_DAMAGE,
                                Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(
                                Item.BASE_ATTACK_SPEED_ID,
                                attackSpeed - PLAYER_BASE_ATTACK_SPEED,
                                Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
        properties.attributes(AddonItemComponents.mergeAttributeModifiers(base, definition.components()));
    }

    private static void applyWeaponComponent(Item.Properties properties, ItemType type) {
        Weapon weapon = switch (type) {
            case AXE, MULTITOOL -> new Weapon(2, 5.0F);
            case SWORD -> new Weapon(1);
            case PICKAXE, SHOVEL, HOE -> new Weapon(2, 0.0F);
            case SPEAR -> throw new IllegalArgumentException("Spear items do not use weapon properties");
            case GENERIC, PROJECTILE, ARMOR, FOOD, LAUNCHER -> throw new IllegalArgumentException("Item type does not use weapon properties");
        };

        properties.component(DataComponents.WEAPON, weapon);
    }
}
