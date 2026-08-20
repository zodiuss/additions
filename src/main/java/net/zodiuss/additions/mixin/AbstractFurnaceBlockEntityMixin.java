package net.zodiuss.additions.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.zodiuss.block.entity.AddonFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
    @Inject(
            method = "getTotalCookTime(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;)I",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void additions$applyCookSpeed(
            ServerLevel level,
            AbstractFurnaceBlockEntity furnace,
            CallbackInfoReturnable<Integer> callback
    ) {
        callback.setReturnValue(AddonFurnaceBlockEntity.scaleCookTime(furnace, callback.getReturnValue()));
    }

    @Redirect(
            method = "serverTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/crafting/AbstractCookingRecipe;cookingTime()I"
            )
    )
    private static int additions$applyCookSpeedAfterSmelt(
            AbstractCookingRecipe recipe,
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            AbstractFurnaceBlockEntity furnace
    ) {
        return AddonFurnaceBlockEntity.scaleCookTime(furnace, recipe.cookingTime());
    }
}
