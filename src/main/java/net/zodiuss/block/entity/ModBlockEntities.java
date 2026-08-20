package net.zodiuss.block.entity;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.zodiuss.Additions;

import java.util.List;
import java.util.Set;

public final class ModBlockEntities {
    public static BlockEntityType<AddonFurnaceBlockEntity> ADDON_FURNACE;

    private ModBlockEntities() {
    }

    public static void register(List<Block> furnaceBlocks) {
        if (furnaceBlocks.isEmpty()) {
            return;
        }

        ADDON_FURNACE = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Additions.id("addon_furnace"),
                new BlockEntityType<>(AddonFurnaceBlockEntity::new, Set.copyOf(furnaceBlocks))
        );

        Additions.LOGGER.info("Registered additions furnace block entity for {} block(s)", furnaceBlocks.size());
    }
}
