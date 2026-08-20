package net.zodiuss.item;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonContentPersistence;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.AdditionsAddon;
import net.zodiuss.addon.action.ActionTrigger;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.item.AddonItemProperties;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class AddonItems {
    private static final Map<String, Item> ITEMS_BY_ID = new LinkedHashMap<>();

    private AddonItems() {
    }

    public static void register(AddonContentPersistence persistence) {
        Additions.LOGGER.info("Registering additions addon items");

        Set<String> currentItems = new HashSet<>();
        for (AdditionsAddon addon : AddonRegistry.getAddons()) {
            for (AdditionsItemDefinition definition : addon.items()) {
                currentItems.add(definition.identifier());
                registerItem(addon, definition);
                persistence.markItem(definition.identifier());
            }
        }

        for (String identifier : persistence.knownItems()) {
            String normalized = Additions.normalizePath(identifier);
            if (!currentItems.contains(normalized) && !currentItems.contains(identifier)) {
                registerRemovedItem(normalized);
                persistence.markItem(normalized);
            } else if (!normalized.equals(identifier)) {
                // migrate legacy namespaced entry to bare form
                persistence.markItem(normalized);
            }
        }
    }

    private static void registerItem(AdditionsAddon addon, AdditionsItemDefinition definition) {
        String identifier = definition.identifier();
        Identifier itemId = Identifier.fromNamespaceAndPath(Additions.MOD_ID, identifier);
        if (ITEMS_BY_ID.containsKey(identifier) || BuiltInRegistries.ITEM.containsKey(itemId)) {
            Additions.LOGGER.warn(
                    "Skipping already registered item '{}' from addon {}",
                    identifier,
                    addon.config().identifier()
            );
            return;
        }

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, itemId);
        Item.Properties properties = createProperties(definition, itemKey);

        Item item = switch (definition.type()) {
            case LAUNCHER -> new AddonLauncherItem(properties, definition.projectile(), definition.identifier());
            case PROJECTILE -> new AddonThrowableItem(properties, definition.projectile(), definition.identifier());
            case HOE, AXE, SHOVEL -> new AddonSpecialToolItem(properties, definition.type());
            case FOOD -> definition.actions().has(ActionTrigger.EAT)
                    ? new AddonFoodItem(properties)
                    : new Item(properties);
            default -> definition.actions().has(ActionTrigger.RIGHT_CLICK)
                    ? new AddonActionItem(properties)
                    : new Item(properties);
        };
        Registry.register(BuiltInRegistries.ITEM, itemId, item);
        ITEMS_BY_ID.put(identifier, item);
        AddonRegistry.bindItem(definition, item);

        Additions.LOGGER.info(
                "Registered additions item '{}' as {} from addon {} (type={})",
                definition.name(),
                itemId,
                addon.config().identifier(),
                definition.type().id()
        );
    }

    public static void ensureRegistered(String identifier, AddonContentPersistence persistence) {
        String normalized = Additions.normalizePath(identifier);
        registerRemovedItem(normalized);
        persistence.markItem(normalized);
    }

    private static void registerRemovedItem(String identifier) {
        String normalized = Additions.normalizePath(identifier);
        Identifier itemId = Additions.id(normalized);
        if (BuiltInRegistries.ITEM.containsKey(itemId)) {
            return;
        }

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, itemId);
        Item item = new Item(new Item.Properties().setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, itemId, item);
        ITEMS_BY_ID.put(normalized, item);
        Additions.LOGGER.warn("Registered removed additions item '{}' as placeholder", normalized);
    }

    private static Item.Properties createProperties(AdditionsItemDefinition definition, ResourceKey<Item> itemKey) {
        Item.Properties properties = switch (definition.type()) {
            case GENERIC -> applyOptionalDurability(baseProperties(itemKey).stacksTo(definition.stackSize()), definition.maxDurability());
            case PICKAXE, AXE, SHOVEL, HOE, SWORD, SPEAR, MULTITOOL -> AddonItemProperties.createTool(definition, itemKey);
            case LAUNCHER -> applyOptionalDurability(
                    baseProperties(itemKey).stacksTo(definition.stackSize()).enchantable(1),
                    definition.maxDurability() != null ? definition.maxDurability() : 384
            );
            case PROJECTILE -> applyOptionalDurability(
                    baseProperties(itemKey).stacksTo(definition.stackSize()),
                    definition.maxDurability()
            );
            case ARMOR -> AddonItemProperties.createArmor(definition, itemKey);
            case FOOD -> AddonItemProperties.createFood(definition, itemKey);
        };

        properties = AddonItemProperties.applyShiny(properties, definition);
        properties = AddonItemProperties.applyCooldown(properties, definition);
        return AddonItemProperties.applyComponents(properties, definition);
    }

    private static Item.Properties baseProperties(ResourceKey<Item> itemKey) {
        return new Item.Properties().setId(itemKey);
    }

    private static Item.Properties applyOptionalDurability(Item.Properties properties, Integer maxDurability) {
        if (maxDurability == null) {
            return properties;
        }

        return properties.durability(maxDurability);
    }

    public static Optional<Item> getItem(String identifier) {
        return Optional.ofNullable(ITEMS_BY_ID.get(identifier));
    }

    public static List<Item> getItems() {
        return Collections.unmodifiableList(new ArrayList<>(ITEMS_BY_ID.values()));
    }
}
