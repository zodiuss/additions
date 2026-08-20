package net.zodiuss.additions.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.zodiuss.addon.action.ActionTriggerHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void additions$handleActionTriggers(CallbackInfo callbackInfo) {
        ActionTriggerHandler.handleTick((ServerPlayer) (Object) this);
    }
}
