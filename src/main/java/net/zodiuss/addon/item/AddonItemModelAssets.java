package net.zodiuss.addon.item;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.zodiuss.Additions;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class AddonItemModelAssets {
    private AddonItemModelAssets() {
    }

    public static byte[] normalizeIfNeeded(String resourcePath, byte[] contents) {
        if (!isItemModelPath(resourcePath) || !looksLikeJson(contents)) {
            return contents;
        }

        try {
            JsonElement parsed = JsonParser.parseString(new String(contents, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                return contents;
            }

            JsonObject model = parsed.getAsJsonObject();
            String identifier = itemIdentifier(resourcePath);
            if (!normalizeModelReferences(model, identifier) && !stripBlockbenchMetadata(model)) {
                return contents;
            }

            return model.toString().getBytes(StandardCharsets.UTF_8);
        } catch (RuntimeException ignored) {
            return contents;
        }
    }

    private static boolean isItemModelPath(String resourcePath) {
        return resourcePath.startsWith("assets/" + Additions.MOD_ID + "/models/item/")
                && resourcePath.endsWith(".json");
    }

    private static boolean looksLikeJson(byte[] contents) {
        for (byte value : contents) {
            if (value == '{') {
                return true;
            }

            if (!Character.isWhitespace(value)) {
                return false;
            }
        }

        return false;
    }

    private static boolean normalizeModelReferences(JsonObject model, String identifier) {
        boolean changed = normalizeParent(model);
        if (!model.has("textures")) {
            // Blockbench geometry frequently omits a textures object and relies on
            // a generated texture. Keep that convention deterministic for addons.
            JsonObject textures = new JsonObject();
            String fallbackTexture = Additions.MOD_ID + ":item/" + identifier;
            textures.addProperty("layer0", fallbackTexture);
            textures.addProperty("0", fallbackTexture);
            textures.addProperty("particle", fallbackTexture);
            model.add("textures", textures);
            return true;
        }

        if (!model.get("textures").isJsonObject()) {
            return changed;
        }

        JsonObject textures = model.getAsJsonObject("textures");
        for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
            if (!entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString()) {
                continue;
            }

            String normalized = normalizeTextureReference(entry.getValue().getAsString());
            if (!normalized.equals(entry.getValue().getAsString())) {
                textures.addProperty(entry.getKey(), normalized);
                changed = true;
            }
        }

        return changed;
    }

    private static boolean normalizeParent(JsonObject model) {
        if (!model.has("parent") || !model.get("parent").isJsonPrimitive()) {
            return false;
        }

        String parent = model.get("parent").getAsString().trim();
        String normalized = parent
                .replace("lootplusplus:block/", Additions.MOD_ID + ":block/")
                .replace("lootplusplus:item/", Additions.MOD_ID + ":item/");
        if (normalized.equals(parent)) {
            return false;
        }

        model.addProperty("parent", normalized);
        return true;
    }

    private static String itemIdentifier(String resourcePath) {
        String prefix = "assets/" + Additions.MOD_ID + "/models/item/";
        return resourcePath.substring(prefix.length(), resourcePath.length() - ".json".length());
    }

    private static boolean stripBlockbenchMetadata(JsonObject model) {
        boolean changed = false;
        for (String key : new String[] {"format_version", "credit", "groups", "outliner", "resolution"}) {
            if (model.has(key)) {
                model.remove(key);
                changed = true;
            }
        }

        return changed;
    }

    static String normalizeTextureReference(String raw) {
        String value = raw.trim().replace('\\', '/');
        if (value.isEmpty()) {
            return value;
        }

        if (value.endsWith(".png") || value.endsWith(".PNG")) {
            value = value.substring(0, value.length() - 4);
        }

        while (value.startsWith("./")) {
            value = value.substring(2);
        }

        if (value.startsWith("assets/" + Additions.MOD_ID + "/textures/")) {
            value = value.substring(("assets/" + Additions.MOD_ID + "/textures/").length());
        } else if (value.startsWith("textures/")) {
            value = value.substring("textures/".length());
        }

        if (value.startsWith(Additions.MOD_ID + ":")) {
            return value;
        }

        if (value.startsWith("lootplusplus:blocks/")) {
            return Additions.MOD_ID + ":block/" + value.substring("lootplusplus:blocks/".length());
        }

        if (value.startsWith("lootplusplus:items/")) {
            return Additions.MOD_ID + ":item/" + value.substring("lootplusplus:items/".length());
        }

        if (value.contains(":")) {
            return value;
        }

        if (value.startsWith("item/") || value.startsWith("block/") || value.startsWith("entity/") || value.startsWith("particle/")) {
            return Additions.MOD_ID + ":" + value;
        }

        return Additions.MOD_ID + ":item/" + value;
    }

    public static boolean isCustomModel(byte[] contents) {
        if (!looksLikeJson(contents)) {
            return false;
        }

        try {
            JsonElement parsed = JsonParser.parseString(new String(contents, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                return false;
            }

            JsonObject model = parsed.getAsJsonObject();
            return model.has("elements") && model.get("elements").isJsonArray() && !model.getAsJsonArray("elements").isEmpty();
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
