package net.zodiuss.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.zodiuss.block.custom.AddonCraftingTableBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.zodiuss.addon.block.AdditionsBlockDefinition;
import net.zodiuss.block.custom.AddonFurnaceBlock;
import net.zodiuss.block.custom.AddonDirectionalBlock;
import net.zodiuss.block.custom.AddonHitboxBlock;
import net.zodiuss.block.custom.AddonHorizontalFacingBlock;

public final class AddonBlockFactory {
    private AddonBlockFactory() {
    }

    public static Block create(
            AdditionsBlockDefinition definition,
            BlockBehaviour.Properties properties,
            BlockState stairBaseState
    ) {
        return switch (definition.type()) {
            case GENERIC -> definition.directional()
                    ? new AddonDirectionalBlock(properties, definition.hitbox())
                    : definition.hitbox() == null ? new Block(properties) : new AddonHitboxBlock(properties, definition.hitbox());
            case CRAFTING_TABLE -> new AddonCraftingTableBlock(properties);
            case PILLAR -> new RotatedPillarBlock(properties);
            case HORIZONTAL_FACING -> new AddonHorizontalFacingBlock(properties);
            case FURNACE -> new AddonFurnaceBlock(properties);
            case STAIRS -> new StairBlock(requireStairBaseState(stairBaseState), adjustStairProperties(properties));
            case SLAB -> new SlabBlock(adjustSlabProperties(properties));
            case FENCE -> new FenceBlock(properties);
            case CARPET -> new CarpetBlock(properties);
        };
    }

    private static BlockState requireStairBaseState(BlockState stairBaseState) {
        if (stairBaseState == null) {
            throw new IllegalStateException("Stair blocks require a registered base block state");
        }

        return stairBaseState;
    }

    private static BlockBehaviour.Properties adjustSlabProperties(BlockBehaviour.Properties properties) {
        return properties.noOcclusion();
    }

    private static BlockBehaviour.Properties adjustStairProperties(BlockBehaviour.Properties properties) {
        return properties.noOcclusion();
    }
}
