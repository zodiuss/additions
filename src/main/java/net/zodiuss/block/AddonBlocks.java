package net.zodiuss.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonContentPersistence;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.AdditionsAddon;
import net.zodiuss.addon.block.AdditionsBlockDefinition;
import net.zodiuss.addon.block.AddonBlockSounds;
import net.zodiuss.addon.block.BlockType;
import net.zodiuss.addon.item.AddonItemComponents;
import net.zodiuss.block.entity.ModBlockEntities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class AddonBlocks {
    private static final Map<String, Block> BLOCKS_BY_ID = new LinkedHashMap<>();
    private static final List<Block> FURNACE_BLOCKS = new ArrayList<>();

    private AddonBlocks() {
    }

    public static void register(AddonContentPersistence persistence) {
        Additions.LOGGER.info("Registering additions addon blocks");

        Set<String> currentBlocks = new HashSet<>();
        for (AdditionsAddon addon : AddonRegistry.getAddons()) {
            for (AdditionsBlockDefinition definition : addon.blocks()) {
                currentBlocks.add(definition.identifier());
                registerBlock(addon, definition);
                persistence.markBlock(definition.identifier());
            }
        }

        for (String identifier : persistence.knownBlocks()) {
            String normalized = Additions.normalizePath(identifier);
            if (!currentBlocks.contains(normalized) && !currentBlocks.contains(identifier)) {
                registerRemovedBlock(normalized);
                persistence.markBlock(normalized);
            } else if (!normalized.equals(identifier)) {
                persistence.markBlock(normalized);
            }
        }

        ModBlockEntities.register(FURNACE_BLOCKS);
    }

    private static void registerBlock(AdditionsAddon addon, AdditionsBlockDefinition definition) {
        String identifier = definition.identifier();
        Identifier blockId = Identifier.fromNamespaceAndPath(Additions.MOD_ID, identifier);
        if (BLOCKS_BY_ID.containsKey(identifier) || BuiltInRegistries.BLOCK.containsKey(blockId)) {
            Additions.LOGGER.warn(
                    "Skipping already registered block '{}' from addon {}",
                    identifier,
                    addon.config().identifier()
            );
            return;
        }

        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, blockId))
                .strength(definition.hardness(), definition.blastResistance())
                .sound(AddonBlockSounds.resolve(definition.sound()));

        if (definition.requiresCorrectToolForDrops()) {
            properties = properties.requiresCorrectToolForDrops();
        }
        if (definition.noOcclusion()) {
            properties = properties.noOcclusion();
        }

        Block block = AddonBlockFactory.create(
                definition,
                properties,
                definition.type() == BlockType.STAIRS ? resolveStairBaseState(definition) : null
        );

        Registry.register(BuiltInRegistries.BLOCK, blockId, block);
        Item.Properties itemProperties = new Item.Properties()
                .useBlockDescriptionPrefix()
                .setId(ResourceKey.create(Registries.ITEM, blockId));
        if (definition.components().isPresent()) {
            itemProperties = AddonItemComponents.apply(itemProperties, definition.components().get());
        }
        Registry.register(
                BuiltInRegistries.ITEM,
                blockId,
                new BlockItem(block, itemProperties)
        );

        BLOCKS_BY_ID.put(identifier, block);
        AddonRegistry.bindBlock(definition, block);

        if (definition.type() == BlockType.FURNACE) {
            FURNACE_BLOCKS.add(block);
        }

        Additions.LOGGER.info(
                "Registered additions block '{}' as {} from addon {} (type={})",
                definition.name(),
                blockId,
                addon.config().identifier(),
                definition.type().id()
        );
    }

    private static void registerRemovedBlock(String identifier) {
        String normalized = Additions.normalizePath(identifier);
        Identifier blockId = Additions.id(normalized);
        if (BuiltInRegistries.BLOCK.containsKey(blockId)) {
            return;
        }

        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, blockId))
                .strength(1.5F);

        Block block = new Block(properties);
        Registry.register(BuiltInRegistries.BLOCK, blockId, block);
        Registry.register(
                BuiltInRegistries.ITEM,
                blockId,
                new BlockItem(block, new Item.Properties()
                        .useBlockDescriptionPrefix()
                        .setId(ResourceKey.create(Registries.ITEM, blockId)))
        );

        BLOCKS_BY_ID.put(normalized, block);
        Additions.LOGGER.warn("Registered removed additions block '{}' as placeholder", normalized);
    }

    private static BlockState resolveStairBaseState(AdditionsBlockDefinition definition) {
        String identifier = definition.identifier();
        if (identifier.endsWith("_stairs")) {
            String baseIdentifier = identifier.substring(0, identifier.length() - "_stairs".length());
            Block base = BLOCKS_BY_ID.get(baseIdentifier);
            if (base != null) {
                return base.defaultBlockState();
            }
        }

        return Blocks.STONE.defaultBlockState();
    }

    public static Optional<Block> getBlock(String identifier) {
        return Optional.ofNullable(BLOCKS_BY_ID.get(identifier));
    }

    public static List<Block> getBlocks() {
        return Collections.unmodifiableList(new ArrayList<>(BLOCKS_BY_ID.values()));
    }
}
