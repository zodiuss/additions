package net.zodiuss.block.entity;

import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.block.AdditionsBlockDefinition;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class AddonFurnaceBlockEntity extends AbstractFurnaceBlockEntity {
    public AddonFurnaceBlockEntity(BlockPos worldPosition, BlockState blockState) {
        super(ModBlockEntities.ADDON_FURNACE, worldPosition, blockState, RecipeType.SMELTING);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, net.minecraft.world.entity.player.Inventory inventory) {
        return new FurnaceMenu(containerId, inventory, this, this.dataAccess);
    }

    public float getCookSpeed() {
        return AddonRegistry.getBlockDefinition(getBlockState().getBlock())
                .map(AdditionsBlockDefinition::cookSpeed)
                .orElse(1.0F);
    }

    public static int scaleCookTime(AbstractFurnaceBlockEntity furnace, int baseCookTime) {
        if (!(furnace instanceof AddonFurnaceBlockEntity addonFurnace)) {
            return baseCookTime;
        }

        float cookSpeed = addonFurnace.getCookSpeed();
        if (cookSpeed == 1.0F) {
            return baseCookTime;
        }

        return Math.max(1, Math.round(baseCookTime / cookSpeed));
    }
}
