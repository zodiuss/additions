package net.zodiuss.block.custom;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.block.Block;

public class AddonCraftingTableMenu extends CraftingMenu {
    private final ContainerLevelAccess menuAccess;
    private final Block block;

    public AddonCraftingTableMenu(int containerId, Inventory inventory, ContainerLevelAccess access, Block block) {
        super(containerId, inventory, access);
        this.menuAccess = access;
        this.block = block;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(menuAccess, player, block);
    }
}
