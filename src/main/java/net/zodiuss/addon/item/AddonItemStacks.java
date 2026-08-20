package net.zodiuss.addon.item;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.zodiuss.Additions;

import java.io.IOException;
import java.util.Optional;

public final class AddonItemStacks {
    private static final RegistryOps<JsonElement> REGISTRY_OPS = RegistryOps.create(
            JsonOps.INSTANCE,
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
    );

    private AddonItemStacks() {
    }

    public static ItemStack parse(JsonElement element) throws IOException {
        return tryParse(element).orElseThrow(() -> new IOException("Unknown or invalid item stack"));
    }

    public static Optional<ItemStack> tryParse(JsonElement element) {
        try {
            if (element.isJsonPrimitive()) {
                return Optional.of(createStack(element.getAsString(), 1, null, null));
            }

            if (!element.isJsonObject()) {
                return Optional.empty();
            }

            JsonObject object = element.getAsJsonObject();
            String type = requireString(object, "type");
            int count = parseCount(object);
            JsonElement nbt = object.has("nbt") ? object.get("nbt") : null;
            JsonElement components = object.has("components") ? object.get("components") : null;
            return Optional.of(createStack(type, count, nbt, components));
        } catch (IOException exception) {
            return Optional.empty();
        }
    }

    private static ItemStack createStack(String type, int count, JsonElement nbt, JsonElement components) throws IOException {
        Identifier itemId = resolveItemId(type);
        Item item = BuiltInRegistries.ITEM.getOptional(itemId)
                .orElseThrow(() -> new IOException("Unknown item '" + type + "'"));

        if (nbt == null && components == null) {
            return new ItemStack(item, count);
        }

        JsonObject stackJson = new JsonObject();
        stackJson.addProperty("id", itemId.toString());
        stackJson.addProperty("count", count);

        JsonObject componentsJson = new JsonObject();
        if (components != null) {
            if (!components.isJsonObject()) {
                throw new IOException("Item stack field 'components' must be an object");
            }

            components.getAsJsonObject().asMap().forEach(componentsJson::add);
        }

        if (nbt != null) {
            componentsJson.add("minecraft:custom_data", toCustomDataJson(nbt));
        }

        if (!componentsJson.isEmpty()) {
            stackJson.add("components", componentsJson);
        }

        return ItemStack.CODEC.parse(REGISTRY_OPS, stackJson)
                .getOrThrow(message -> new IOException("Invalid item stack for '" + type + "': " + message));
    }

    private static JsonElement toCustomDataJson(JsonElement nbt) throws IOException {
        if (nbt.isJsonObject()) {
            return nbt;
        }

        if (nbt.isJsonPrimitive() && nbt.getAsJsonPrimitive().isString()) {
            try {
                return CompoundTag.CODEC.encodeStart(JsonOps.INSTANCE, TagParser.parseCompoundFully(nbt.getAsString()))
                        .getOrThrow(message -> new IOException("Invalid item stack nbt: " + message));
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
                throw new IOException("Invalid item stack nbt: " + exception.getMessage(), exception);
            }
        }

        throw new IOException("Item stack field 'nbt' must be an object or SNBT string");
    }

    private static Identifier resolveItemId(String raw) throws IOException {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new IOException("Item type must not be empty");
        }

        if (!trimmed.contains(":")) {
            Identifier additionsId = Identifier.fromNamespaceAndPath(Additions.MOD_ID, trimmed);
            if (BuiltInRegistries.ITEM.containsKey(additionsId)) {
                return additionsId;
            }
        }

        Identifier identifier = Identifier.tryParse(trimmed);
        if (identifier == null) {
            throw new IOException("Item type '" + raw + "' is not a valid identifier");
        }

        return identifier;
    }

    private static int parseCount(JsonObject object) throws IOException {
        if (!object.has("count")) {
            return 1;
        }

        if (!object.get("count").isJsonPrimitive() || !object.get("count").getAsJsonPrimitive().isNumber()) {
            throw new IOException("Item stack field 'count' must be a number between 1 and 99");
        }

        int count = object.get("count").getAsInt();
        if (count < 1 || count > 99) {
            throw new IOException("Item stack field 'count' must be between 1 and 99");
        }

        return count;
    }

    private static String requireString(JsonObject object, String key) throws IOException {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IOException("Item stack is missing required string field '" + key + "'");
        }

        String value = object.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Item stack field '" + key + "' must not be empty");
        }

        return value;
    }
}
