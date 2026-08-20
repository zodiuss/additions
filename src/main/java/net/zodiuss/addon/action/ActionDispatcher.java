package net.zodiuss.addon.action;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.action.runtime.ActionContext;
import net.zodiuss.addon.action.runtime.ActionExecutor;
import net.zodiuss.addon.action.runtime.ActionTriggerContext;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.item.ProjectileDefinition;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public final class ActionDispatcher {
    private ActionDispatcher() {
    }

    public static void dispatch(
            ServerPlayer player,
            ItemStack stack,
            AdditionsItemDefinition definition,
            ActionTrigger trigger,
            ActionTriggerContext triggerContext
    ) {
        if (stack.isEmpty()) {
            return;
        }

        String actionName = definition.actions().actionName(trigger);
        if (actionName == null) {
            return;
        }

        executeNamedAction(
                player,
                actionName,
                definition.identifier(),
                player.blockPosition(),
                triggerContext
        );
    }

    public static void dispatchProjectileShoot(ServerPlayer player, AdditionsItemDefinition definition) {
        ProjectileDefinition projectile = definition.projectile();
        if (projectile == null) {
            return;
        }

        ProjectileActionsDefinition actions = projectile.actions();
        if (!actions.has(ProjectileActionTrigger.SHOOT)) {
            return;
        }

        executeNamedAction(
                player,
                actions.actionName(ProjectileActionTrigger.SHOOT),
                definition.identifier(),
                player.blockPosition(),
                ActionTriggerContext.EMPTY
        );
    }

    public static void dispatchProjectileHit(
            ServerPlayer player,
            AdditionsItemDefinition definition,
            BlockPos impactPos,
            @Nullable BlockPos blockPos,
            @Nullable Entity hitEntity
    ) {
        ProjectileDefinition projectile = definition.projectile();
        if (projectile == null) {
            return;
        }

        ProjectileActionsDefinition actions = projectile.actions();
        if (actions.has(ProjectileActionTrigger.HIT)) {
            executeNamedAction(
                    player,
                    actions.actionName(ProjectileActionTrigger.HIT),
                    definition.identifier(),
                    impactPos,
                    new ActionTriggerContext(null, hitEntity)
            );
        }

        if (blockPos != null && actions.has(ProjectileActionTrigger.BLOCK_HIT)) {
            executeNamedAction(
                    player,
                    actions.actionName(ProjectileActionTrigger.BLOCK_HIT),
                    definition.identifier(),
                    blockPos,
                    new ActionTriggerContext(blockPos, null)
            );
        }

        if (hitEntity != null && actions.has(ProjectileActionTrigger.ENTITY_HIT)) {
            executeNamedAction(
                    player,
                    actions.actionName(ProjectileActionTrigger.ENTITY_HIT),
                    definition.identifier(),
                    impactPos,
                    new ActionTriggerContext(null, hitEntity)
            );
        }
    }

    private static void executeNamedAction(
            ServerPlayer player,
            String actionName,
            String itemIdentifier,
            BlockPos defaultPos,
            ActionTriggerContext triggerContext
    ) {
        Optional<AdditionsActionDefinition> action = AddonRegistry.getActionDefinition(actionName);
        if (action.isEmpty()) {
            Additions.LOGGER.warn("Missing action definition '{}' for item '{}'", actionName, itemIdentifier);
            return;
        }

        AdditionsActionDefinition resolved = action.get();
        ServerLevel level = (ServerLevel) player.level();
        ActionContext context = new ActionContext(
                Identifier.fromNamespaceAndPath(Additions.MOD_ID, resolved.name()),
                level,
                defaultPos,
                triggerContext.clickedBlock(),
                triggerContext.hitTarget(),
                player,
                level.getRandom(),
                "$",
                ActionContext.NO_REPEAT_INDEX
        );

        ActionExecutor.execute(resolved.root(), context);
    }
}
