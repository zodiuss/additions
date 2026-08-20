package net.zodiuss.addon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.tab.AdditionsTabDefinition;
import net.zodiuss.item.AddonItems;

public final class AddonTabContent {
    private AddonTabContent() {
    }

    public static void ensureRegistered(AddonContentPersistence persistence) {
        for (AdditionsAddon addon : AddonRegistry.getAddons()) {
            for (AdditionsTabDefinition tab : addon.tabs()) {
                ensureRegistered(tab.icon(), persistence, tab.identifier() + " icon");
                for (JsonElement element : tab.items()) {
                    ensureRegistered(element, persistence, tab.identifier());
                }
            }
        }
    }

    private static void ensureRegistered(JsonElement element, AddonContentPersistence persistence, String context) {
        String identifier = extractIdentifier(element);
        if (identifier == null) {
            return;
        }

        Identifier itemId = resolveItemId(identifier);
        if (itemId == null || BuiltInRegistries.ITEM.containsKey(itemId)) {
            return;
        }

        if (itemId.getNamespace().equals(Additions.MOD_ID)) {
            AddonItems.ensureRegistered(itemId.getPath(), persistence);
            Additions.LOGGER.warn(
                    "Registered placeholder additions item '{}' referenced by tab {}",
                    itemId.getPath(),
                    context
            );
        }
    }

    private static String extractIdentifier(JsonElement element) {
        if (element.isJsonPrimitive()) {
            return element.getAsString().trim();
        }

        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("type") && object.get("type").isJsonPrimitive()) {
                return object.get("type").getAsString().trim();
            }
        }

        return null;
    }

    private static Identifier resolveItemId(String raw) {
        if (raw.isEmpty()) {
            return null;
        }

        // Handle legacy double-prefix like "additions:additions:mixed_nuke"
        String sanitized = raw.trim();
        while (sanitized.contains("additions:additions:")) {
            sanitized = sanitized.replace("additions:additions:", "additions:");
        }
        // Also handle any remaining double colon in path like "additions:additions:mixed_nuke"
        // by normalizing to bare path then re-adding namespace.
        if (sanitized.contains(":") && sanitized.indexOf(':') != sanitized.lastIndexOf(':')) {
            String path = Additions.normalizePath(sanitized);
            sanitized = Additions.MOD_ID + ":" + path;
        }

        if (!sanitized.contains(":")) {
            return Additions.id(sanitized);
        }

        Identifier parsed = Identifier.tryParse(sanitized);
        if (parsed != null && parsed.getPath().contains(":")) {
            // Path still contains colon (e.g. "additions:mixed_nuke"), re-normalize
            String path = Additions.normalizePath(parsed.getPath());
            return Additions.id(path);
        }
        return parsed;
    }
}
