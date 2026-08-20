package net.zodiuss.addon.action;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.action.runtime.ActionTriggerContext;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.item.ItemType;
import org.jspecify.annotations.Nullable;

public final class ActionTriggerHandler {
    private ActionTriggerHandler() {
    }

    public static void handleTick(ServerPlayer player) {
        handleHeld(player);
        handleInventory(player);
        handleEquipped(player);
    }

    public static void handleRightClick(ServerPlayer player, InteractionHand hand, ItemStack stack, @Nullable BlockHitResult hitResult) {
        BlockPos clickedBlock = hitResult != null ? hitResult.getBlockPos() : null;
        dispatchIfPresent(player, stack, ActionTrigger.RIGHT_CLICK, new ActionTriggerContext(clickedBlock, null));
    }

    public static void handleHit(ServerPlayer player, ItemStack stack, Entity target) {
        dispatchIfPresent(player, stack, ActionTrigger.HIT, new ActionTriggerContext(null, target));
    }

    public static void handleEat(ServerPlayer player, ItemStack stack) {
        dispatchIfPresent(player, stack, ActionTrigger.EAT, ActionTriggerContext.EMPTY);
    }

    private static void handleHeld(ServerPlayer player) {
        ActionTriggerContext context = ActionTriggerContext.EMPTY;
        dispatchIfPresent(player, player.getMainHandItem(), ActionTrigger.HELD, context);
        dispatchIfPresent(player, player.getOffhandItem(), ActionTrigger.HELD, context);
    }

    private static void handleInventory(ServerPlayer player) {
        ActionTriggerContext context = ActionTriggerContext.EMPTY;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            dispatchIfPresent(player, inventory.getItem(slot), ActionTrigger.INVENTORY, context);
        }
    }

    private static void handleEquipped(ServerPlayer player) {
        ActionTriggerContext context = ActionTriggerContext.EMPTY;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) {
                continue;
            }

            ItemStack stack = player.getItemBySlot(slot);
            AddonRegistry.getItemDefinition(stack.getItem())
                    .filter(definition -> definition.type() == ItemType.ARMOR && definition.actions().has(ActionTrigger.EQUIPPED))
                    .ifPresent(definition -> ActionDispatcher.dispatch(player, stack, definition, ActionTrigger.EQUIPPED, context));
        }
    }

    private static void dispatchIfPresent(
            ServerPlayer player,
            ItemStack stack,
            ActionTrigger trigger,
            ActionTriggerContext triggerContext
    ) {
        if (stack.isEmpty()) {
            return;
        }

        Item item = stack.getItem();
        AddonRegistry.getItemDefinition(item)
                .filter(definition -> definition.actions().has(trigger))
                .ifPresent(definition -> ActionDispatcher.dispatch(player, stack, definition, trigger, triggerContext));
    }
}
