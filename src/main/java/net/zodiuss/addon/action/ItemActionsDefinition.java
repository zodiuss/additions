package net.zodiuss.addon.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.zodiuss.addon.item.ItemType;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

public record ItemActionsDefinition(Map<ActionTrigger, String> bindings) {
    public static final ItemActionsDefinition EMPTY = new ItemActionsDefinition(Map.of());

    public static ItemActionsDefinition parse(JsonObject json, ItemType type, Set<String> availableActions) throws IOException {
        if (!json.has("actions")) {
            return EMPTY;
        }

        if (!json.get("actions").isJsonObject()) {
            throw new IOException("Item definition field 'actions' must be an object");
        }

        JsonObject actions = json.getAsJsonObject("actions");
        Map<ActionTrigger, String> bindings = new EnumMap<>(ActionTrigger.class);

        for (Map.Entry<String, JsonElement> entry : actions.entrySet()) {
            ActionTrigger trigger;
            try {
                trigger = ActionTrigger.parse(entry.getKey());
            } catch (IllegalArgumentException exception) {
                throw new IOException("Item definition field 'actions." + entry.getKey() + "' is not a supported trigger");
            }

            if (!entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString()) {
                throw new IOException("Item definition field 'actions." + entry.getKey() + "' must be a string");
            }

            String actionName = entry.getValue().getAsString().trim();
            if (actionName.isEmpty()) {
                throw new IOException("Item definition field 'actions." + entry.getKey() + "' must not be empty");
            }

            if (!actionName.matches("[a-z0-9_]+")) {
                throw new IOException(
                        "Item definition action '" + actionName + "' must use lowercase letters, numbers, and underscores"
                );
            }

            if (!availableActions.contains(actionName)) {
                throw new IOException(
                        "Item definition references unknown action '" + actionName
                                + "'; make sure additions/actions/" + actionName + ".json exists and is valid"
                );
            }

            if (trigger == ActionTrigger.EQUIPPED && type != ItemType.ARMOR) {
                throw new IOException("Item definition field 'actions.equipped' is only supported for armor items");
            }

            if (trigger == ActionTrigger.EAT && type != ItemType.FOOD) {
                throw new IOException("Item definition field 'actions.eat' is only supported for food items");
            }

            if (bindings.put(trigger, actionName) != null) {
                throw new IOException("Item definition field 'actions." + entry.getKey() + "' is defined more than once");
            }
        }

        return bindings.isEmpty() ? EMPTY : new ItemActionsDefinition(Map.copyOf(bindings));
    }

    public String actionName(ActionTrigger trigger) {
        return this.bindings.get(trigger);
    }

    public boolean has(ActionTrigger trigger) {
        return this.bindings.containsKey(trigger);
    }
}
