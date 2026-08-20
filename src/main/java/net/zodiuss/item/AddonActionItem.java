package net.zodiuss.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.zodiuss.addon.action.ActionTriggerHandler;

public class AddonActionItem extends Item {
    public AddonActionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ItemStack stack = player.getItemInHand(hand);
            if (!isOnCooldown(serverPlayer, stack)) {
                ActionTriggerHandler.handleRightClick(serverPlayer, hand, stack, null);
                applyCooldown(serverPlayer, stack);
            }
        }

        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().isClientSide()) {
            Player player = context.getPlayer();
            if (player instanceof ServerPlayer serverPlayer) {
                ItemStack stack = context.getItemInHand();
                if (isOnCooldown(serverPlayer, stack)) {
                    return InteractionResult.CONSUME;
                }

                BlockHitResult hitResult = new BlockHitResult(
                        context.getClickLocation(),
                        context.getClickedFace(),
                        context.getClickedPos(),
                        context.isInside()
                );
                ActionTriggerHandler.handleRightClick(
                        serverPlayer,
                        context.getHand(),
                        context.getItemInHand(),
                        hitResult
                );
                applyCooldown(serverPlayer, stack);
            }
        }

        return InteractionResult.CONSUME;
    }

    private static boolean isOnCooldown(ServerPlayer player, ItemStack stack) {
        return player.getCooldowns().isOnCooldown(stack);
    }

    private static void applyCooldown(ServerPlayer player, ItemStack stack) {
        UseCooldown cooldown = stack.get(net.minecraft.core.component.DataComponents.USE_COOLDOWN);
        if (cooldown != null && cooldown.seconds() > 0.0F) {
            player.getCooldowns().addCooldown(stack, Math.max(1, (int) Math.ceil(cooldown.seconds() * 20.0F)));
        }
    }
}
