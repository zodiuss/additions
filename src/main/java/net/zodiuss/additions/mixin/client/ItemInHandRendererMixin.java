package net.zodiuss.additions.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.zodiuss.item.AddonLauncherItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @ModifyConstant(
            method = "submitArmWithItem",
            constant = @Constant(floatValue = 20.0F),
            require = 1
    )
    private float additions$projectileDrawDuration(
            float original,
            AbstractClientPlayer player,
            float tickProgress,
            float pitch,
            InteractionHand hand,
            float swingProgress,
            ItemStack stack,
            float equipProgress,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int light
    ) {
        if (stack.getItem() instanceof AddonLauncherItem launcherItem) {
            return launcherItem.getDrawDuration(stack);
        }

        return original;
    }

    @Redirect(
            method = "evaluateWhichHandsToRender",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z")
    )
    private static boolean additions$evaluateHandsBowLike(ItemStack stack, Object item) {
        if (item == Items.BOW) {
            return isBowLike(stack);
        }

        return stack.is((Item) item);
    }

    @Redirect(
            method = "selectionUsingItemWhileHoldingBowLike",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z")
    )
    private static boolean additions$selectionBowLike(ItemStack stack, Object item) {
        if (item == Items.BOW) {
            return isBowLike(stack);
        }

        return stack.is((Item) item);
    }

    private static boolean isBowLike(ItemStack stack) {
        return stack.is(Items.BOW) || stack.getItem() instanceof AddonLauncherItem;
    }
}
