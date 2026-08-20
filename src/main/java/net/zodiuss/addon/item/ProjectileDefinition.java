package net.zodiuss.addon.item;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.action.ProjectileActionsDefinition;

import java.io.IOException;
import java.util.Set;

public record ProjectileDefinition(
        Identifier texture,
        int amount,
        float speed,
        float drag,
        float damage,
        float spread,
        int drawTime,
        ProjectileActionsDefinition actions
) {
    public static final float DEFAULT_SPEED = 3.0F;
    public static final float DEFAULT_DRAG = 0.99F;
    public static final float DEFAULT_DAMAGE = 3.0F;
    public static final float DEFAULT_SPREAD = 0.0F;
    public static final int DEFAULT_DRAW_TIME = 20;
    public static final float DEFAULT_THROW_SPEED = 1.5F;

    public static ProjectileDefinition parse(JsonObject json, ItemType type, String itemIdentifier, Set<String> availableActions) throws IOException {
        if (!json.has("projectile")) {
            throw new IOException(type.id() + " item definition is missing required field 'projectile'");
        }

        if (!json.get("projectile").isJsonObject()) {
            throw new IOException("Item definition field 'projectile' must be an object");
        }

        JsonObject projectile = json.getAsJsonObject("projectile");
        return switch (type) {
            case LAUNCHER -> parseLauncher(projectile, availableActions);
            case PROJECTILE -> parseThrowable(projectile, itemIdentifier, availableActions);
            default -> throw new IOException("Item definition field 'projectile' is only supported for launcher and projectile items");
        };
    }

    private static ProjectileDefinition parseLauncher(JsonObject projectile, Set<String> availableActions) throws IOException {
        int amount = parseAmount(projectile);
        Identifier texture = parseTexture(projectile, amount);
        float speed = parseSpeed(projectile);
        float drag = parseDrag(projectile);
        float damage = parseDamage(projectile);
        float spread = parseSpread(projectile);
        int drawTime = parseDrawTime(projectile);
        ProjectileActionsDefinition actions = ProjectileActionsDefinition.parse(projectile, availableActions);
        return new ProjectileDefinition(texture, amount, speed, drag, damage, spread, drawTime, actions);
    }

    private static ProjectileDefinition parseThrowable(JsonObject projectile, String itemIdentifier, Set<String> availableActions) throws IOException {
        if (projectile.has("item")) {
            throw new IOException(
                    "Item definition field 'projectile.item' is no longer supported; projectile items use their own item texture"
            );
        }

        Identifier texture = projectile.has("texture")
                ? parseTexture(requireString(projectile, "texture"))
                : defaultItemTexture(itemIdentifier);
        float speed = parseThrowSpeed(projectile);
        float drag = parseDrag(projectile);
        float damage = parseDamage(projectile);
        float spread = parseSpread(projectile);
        ProjectileActionsDefinition actions = ProjectileActionsDefinition.parse(projectile, availableActions);
        return new ProjectileDefinition(texture, 1, speed, drag, damage, spread, DEFAULT_DRAW_TIME, actions);
    }

    public static Identifier defaultItemTexture(String itemIdentifier) {
        return Identifier.fromNamespaceAndPath(Additions.MOD_ID, "item/" + itemIdentifier);
    }

    private static float parseThrowSpeed(JsonObject projectile) throws IOException {
        if (!projectile.has("speed")) {
            return DEFAULT_THROW_SPEED;
        }

        return parsePositiveFloat(projectile, "speed");
    }

    private static Identifier parseTexture(JsonObject projectile, int amount) throws IOException {
        if (!projectile.has("texture")) {
            if (amount > 0) {
                throw new IOException("Launcher item definition is missing required field 'projectile.texture'");
            }

            return Identifier.fromNamespaceAndPath(Additions.MOD_ID, "projectiles/missing");
        }

        return parseTexture(requireString(projectile, "texture"));
    }

    private static Identifier parseTexture(String value) throws IOException {
        String normalized = value.trim().replace('\\', '/');
        if (normalized.isEmpty()) {
            throw new IOException("Item definition field 'projectile.texture' must not be empty");
        }

        if (normalized.startsWith("assets/additions/textures/")) {
            normalized = normalized.substring("assets/additions/textures/".length());
        }

        if (normalized.endsWith(".png")) {
            normalized = normalized.substring(0, normalized.length() - ".png".length());
        }

        if (normalized.isEmpty() || !normalized.matches("[a-z0-9_./-]+")) {
            throw new IOException(
                    "Item definition field 'projectile.texture' must be a path under assets/additions/textures/ (for example projectiles/bomb.png)"
            );
        }

        return Identifier.fromNamespaceAndPath(Additions.MOD_ID, normalized);
    }

    private static int parseAmount(JsonObject projectile) throws IOException {
        if (!projectile.has("amount")) {
            return 1;
        }

        if (!projectile.get("amount").isJsonPrimitive() || !projectile.get("amount").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'projectile.amount' must be a non-negative integer");
        }

        int amount = projectile.get("amount").getAsInt();
        if (amount < 0) {
            throw new IOException("Item definition field 'projectile.amount' must not be negative");
        }

        return amount;
    }

    private static float parseSpeed(JsonObject projectile) throws IOException {
        if (!projectile.has("speed")) {
            return DEFAULT_SPEED;
        }

        return parsePositiveFloat(projectile, "speed");
    }

    private static float parseDrag(JsonObject projectile) throws IOException {
        if (!projectile.has("drag")) {
            return DEFAULT_DRAG;
        }

        if (!projectile.get("drag").isJsonPrimitive() || !projectile.get("drag").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'projectile.drag' must be a number between 0 and 1");
        }

        float drag = projectile.get("drag").getAsFloat();
        if (drag < 0.0F || drag > 1.0F) {
            throw new IOException("Item definition field 'projectile.drag' must be between 0 and 1");
        }

        return drag;
    }

    private static float parseDamage(JsonObject projectile) throws IOException {
        if (!projectile.has("damage")) {
            return DEFAULT_DAMAGE;
        }

        if (!projectile.get("damage").isJsonPrimitive() || !projectile.get("damage").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'projectile.damage' must be a number");
        }

        float damage = projectile.get("damage").getAsFloat();
        if (damage < 0.0F) {
            throw new IOException("Item definition field 'projectile.damage' must not be negative");
        }

        return damage;
    }

    private static float parseSpread(JsonObject projectile) throws IOException {
        if (!projectile.has("spread")) {
            return DEFAULT_SPREAD;
        }

        if (!projectile.get("spread").isJsonPrimitive() || !projectile.get("spread").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'projectile.spread' must be a number");
        }

        float spread = projectile.get("spread").getAsFloat();
        if (spread < 0.0F) {
            throw new IOException("Item definition field 'projectile.spread' must not be negative");
        }

        return spread;
    }

    private static int parseDrawTime(JsonObject projectile) throws IOException {
        if (!projectile.has("draw_time")) {
            return DEFAULT_DRAW_TIME;
        }

        if (!projectile.get("draw_time").isJsonPrimitive() || !projectile.get("draw_time").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'projectile.draw_time' must be a positive integer");
        }

        int drawTime = projectile.get("draw_time").getAsInt();
        if (drawTime < 1) {
            throw new IOException("Item definition field 'projectile.draw_time' must be at least 1 tick");
        }

        return drawTime;
    }

    private static float parsePositiveFloat(JsonObject json, String key) throws IOException {
        if (!json.get(key).isJsonPrimitive() || !json.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item definition field 'projectile." + key + "' must be a number greater than 0");
        }

        float value = json.get(key).getAsFloat();
        if (value <= 0.0F) {
            throw new IOException("Item definition field 'projectile." + key + "' must be greater than 0");
        }

        return value;
    }

    private static String requireString(JsonObject json, String key) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) {
            throw new IOException("Item definition is missing required string field 'projectile." + key + "'");
        }

        String value = json.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Item definition field 'projectile." + key + "' must not be empty");
        }

        return value;
    }
}
