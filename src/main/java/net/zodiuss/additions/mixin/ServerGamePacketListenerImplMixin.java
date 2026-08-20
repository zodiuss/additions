package net.zodiuss.additions.mixin;

import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.zodiuss.addon.action.ActionTriggerHandler;
import net.zodiuss.item.AddonActionItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(
            method = "handleUseItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;isWithinBlockInteractionRange(Lnet/minecraft/core/BlockPos;D)Z",
                    shift = At.Shift.BEFORE
            ),
            cancellable = true
    )
    private void additions$actionItemUseOn(ServerboundUseItemOnPacket packet, CallbackInfo callbackInfo) {
        InteractionHand hand = packet.getHand();
        ItemStack stack = this.player.getItemInHand(hand);
        if (!(stack.getItem() instanceof AddonActionItem)) {
            return;
        }

        BlockHitResult hitResult = packet.getHitResult();
        ActionTriggerHandler.handleRightClick(this.player, hand, stack, hitResult);
        callbackInfo.cancel();
    }
}
