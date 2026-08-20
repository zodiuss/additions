package net.zodiuss.addon.action.runtime;

import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ActionTargets {
    private static final Pattern NEARBY_PLAYERS = Pattern.compile("^#nearbyplayers\\((.*)\\)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern NEARBY_ENTITIES = Pattern.compile("^#nearbyentities\\((.*)\\)$", Pattern.CASE_INSENSITIVE);

    private ActionTargets() {
    }

    public static List<Entity> resolveEntities(
            JsonObject action,
            ActionContext context,
            ToDoubleFunction<String> radiusEvaluator
    ) {
        String target = readTarget(action);
        Matcher nearbyPlayers = NEARBY_PLAYERS.matcher(target);
        if (nearbyPlayers.matches()) {
            return nearbyPlayers(context, radiusEvaluator.applyAsDouble(nearbyPlayers.group(1).trim()));
        }

        Matcher nearbyEntities = NEARBY_ENTITIES.matcher(target);
        if (nearbyEntities.matches()) {
            return nearbyEntities(context, radiusEvaluator.applyAsDouble(nearbyEntities.group(1).trim()));
        }

        Optional<Entity> single = ActionAnchor.resolveEntity(action, context);
        return single.map(List::of).orElse(List.of());
    }

    static String readTarget(JsonObject action) {
        if (action.has("target")) {
            return action.get("target").getAsString().trim();
        }

        if (action.has("anchor")) {
            return action.get("anchor").getAsString().trim();
        }

        return "player";
    }

    private static List<Entity> nearbyPlayers(ActionContext context, double radius) {
        ServerPlayer runner = context.player();
        ServerLevel level = context.level();
        double radiusSq = radiusValue(radius);
        AABB area = runner.getBoundingBox().inflate(radius);
        return List.copyOf(level.getEntitiesOfClass(
                ServerPlayer.class,
                area,
                player -> player != runner && player.distanceToSqr(runner) <= radiusSq
        ));
    }

    private static List<Entity> nearbyEntities(ActionContext context, double radius) {
        ServerPlayer runner = context.player();
        ServerLevel level = context.level();
        double radiusSq = radiusValue(radius);
        AABB area = runner.getBoundingBox().inflate(radius);
        return List.copyOf(level.getEntities(
                runner,
                area,
                entity -> entity.distanceToSqr(runner) <= radiusSq
        ));
    }

    private static double radiusValue(double radius) {
        double clamped = Math.max(0.0, radius);
        return clamped * clamped;
    }

    static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
