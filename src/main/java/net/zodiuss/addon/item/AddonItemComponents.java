package net.zodiuss.addon.item;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.io.IOException;
import java.util.Optional;

public final class AddonItemComponents {
    private static final RegistryOps<JsonElement> REGISTRY_OPS = RegistryOps.create(
            JsonOps.INSTANCE,
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
    );

    private AddonItemComponents() {
    }

    public static Optional<DataComponentPatch> parseOptional(JsonElement element) throws IOException {
        if (element == null || element.isJsonNull()) {
            return Optional.empty();
        }

        if (!element.isJsonObject()) {
            throw new IOException("Item definition field 'components' must be an object");
        }

        JsonObject object = element.getAsJsonObject();
        if (object.isEmpty()) {
            return Optional.empty();
        }

        DataComponentPatch patch = DataComponentPatch.CODEC.parse(REGISTRY_OPS, object)
                .getOrThrow(message -> new IOException("Item definition field 'components' is invalid: " + message));
        if (patch.isEmpty()) {
            return Optional.empty();
        }

        DataComponentPatch.SplitResult split = patch.split();
        if (!split.removed().isEmpty()) {
            throw new IOException(
                    "Item definition field 'components' cannot remove components with '!'; only set components are supported"
            );
        }

        return Optional.of(patch);
    }

    public static Item.Properties apply(Item.Properties properties, DataComponentPatch patch) {
        DataComponentPatch.SplitResult split = patch.split();
        for (TypedDataComponent<?> component : split.added()) {
            if (component.type() == DataComponents.ATTRIBUTE_MODIFIERS) {
                // Attribute modifiers are merged with armor/tool defaults in AddonItemProperties.
                continue;
            }

            properties = setComponent(properties, component);
        }

        return properties;
    }

    public static ItemAttributeModifiers mergeAttributeModifiers(
            ItemAttributeModifiers base,
            Optional<DataComponentPatch> components
    ) {
        Optional<ItemAttributeModifiers> extra = attributeModifiers(components);
        if (extra.isEmpty() || extra.get().modifiers().isEmpty()) {
            return base;
        }

        ItemAttributeModifiers merged = base;
        for (ItemAttributeModifiers.Entry entry : extra.get().modifiers()) {
            merged = merged.withModifierAdded(entry.attribute(), entry.modifier(), entry.slot());
        }

        return merged;
    }

    public static Optional<ItemAttributeModifiers> attributeModifiers(Optional<DataComponentPatch> components) {
        if (components.isEmpty()) {
            return Optional.empty();
        }

        ItemAttributeModifiers modifiers = components.get().split().added().get(DataComponents.ATTRIBUTE_MODIFIERS);
        return Optional.ofNullable(modifiers);
    }

    private static <T> Item.Properties setComponent(Item.Properties properties, TypedDataComponent<T> component) {
        return properties.component(component.type(), component.value());
    }
}
