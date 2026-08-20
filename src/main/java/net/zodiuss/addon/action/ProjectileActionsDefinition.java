package net.zodiuss.addon.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

public record ProjectileActionsDefinition(Map<ProjectileActionTrigger, String> bindings) {
    public static final ProjectileActionsDefinition EMPTY = new ProjectileActionsDefinition(Map.of());

    public static ProjectileActionsDefinition parse(JsonObject projectile, Set<String> availableActions) throws IOException {
        if (!projectile.has("actions")) {
            return EMPTY;
        }

        if (!projectile.get("actions").isJsonObject()) {
            throw new IOException("Item definition field 'projectile.actions' must be an object");
        }

        JsonObject actions = projectile.getAsJsonObject("actions");
        Map<ProjectileActionTrigger, String> bindings = new EnumMap<>(ProjectileActionTrigger.class);

        for (Map.Entry<String, JsonElement> entry : actions.entrySet()) {
            ProjectileActionTrigger trigger;
            try {
                trigger = ProjectileActionTrigger.parse(entry.getKey());
            } catch (IllegalArgumentException exception) {
                throw new IOException("Item definition field 'projectile.actions." + entry.getKey() + "' is not a supported trigger");
            }

            if (!entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString()) {
                throw new IOException("Item definition field 'projectile.actions." + entry.getKey() + "' must be a string");
            }

            String actionName = entry.getValue().getAsString().trim();
            if (actionName.isEmpty()) {
                throw new IOException("Item definition field 'projectile.actions." + entry.getKey() + "' must not be empty");
            }

            if (!actionName.matches("[a-z0-9_]+")) {
                throw new IOException(
                        "Item definition projectile action '" + actionName + "' must use lowercase letters, numbers, and underscores"
                );
            }

            if (!availableActions.contains(actionName)) {
                throw new IOException(
                        "Item definition references unknown action '" + actionName
                                + "'; make sure additions/actions/" + actionName + ".json exists and is valid"
                );
            }

            if (bindings.put(trigger, actionName) != null) {
                throw new IOException("Item definition field 'projectile.actions." + entry.getKey() + "' is defined more than once");
            }
        }

        return bindings.isEmpty() ? EMPTY : new ProjectileActionsDefinition(Map.copyOf(bindings));
    }

    public String actionName(ProjectileActionTrigger trigger) {
        return this.bindings.get(trigger);
    }

    public boolean has(ProjectileActionTrigger trigger) {
        return this.bindings.containsKey(trigger);
    }
}
