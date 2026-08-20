package net.zodiuss.addon.action.runtime;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class ActionAnchor {
    private static final double RAYCAST_REACH = 192.0;

    private ActionAnchor() {
    }

    public static Optional<BlockPos> resolveOptional(JsonObject action, ActionContext context) {
        if (!action.has("pos") && !action.has("anchor")) {
            return Optional.of(context.defaultPos());
        }

        String anchor = action.has("pos")
                ? action.get("pos").getAsString().trim()
                : action.get("anchor").getAsString().trim();

        return switch (normalize(anchor)) {
            case "player", "#ppos" -> Optional.of(context.player().blockPosition());
            case "clicked" -> Optional.ofNullable(context.clickedBlock()).or(() -> Optional.of(context.defaultPos()));
            case "target", "hit" -> context.hitTarget() != null
                    ? Optional.of(context.hitTarget().blockPosition())
                    : Optional.of(context.defaultPos());
            case "raycast" -> raycastLookedAtBlock(context);
            case "block" -> Optional.of(context.defaultPos());
            default -> Optional.of(context.defaultPos());
        };
    }

    public static Optional<Entity> resolveEntity(JsonObject action, ActionContext context) {
        String target = ActionTargets.normalize(ActionTargets.readTarget(action));

        return switch (target) {
            case "player", "#ppos" -> Optional.of(context.player());
            case "target", "hit" -> Optional.ofNullable(context.hitTarget()).or(() -> Optional.of(context.player()));
            default -> {
                if (NEARBY_PLAYERS.matcher(target).matches() || NEARBY_ENTITIES.matcher(target).matches()) {
                    yield Optional.empty();
                }

                yield Optional.of(context.player());
            }
        };
    }

    private static final Pattern NEARBY_PLAYERS = Pattern.compile("^#nearbyplayers\\((.*)\\)$");
    private static final Pattern NEARBY_ENTITIES = Pattern.compile("^#nearbyentities\\((.*)\\)$");

    private static Optional<BlockPos> raycastLookedAtBlock(ActionContext context) {
        ServerPlayer player = context.player();
        ServerLevel level = context.level();
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getViewVector(1.0F).scale(RAYCAST_REACH));
        BlockHitResult hit = level.clip(new ClipContext(
                start,
                end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                player
        ));

        if (hit.getType() != HitResult.Type.BLOCK) {
            return Optional.empty();
        }

        return Optional.of(hit.getBlockPos());
    }

    private static String normalize(String anchor) {
        return anchor.trim().toLowerCase(Locale.ROOT);
    }
}
