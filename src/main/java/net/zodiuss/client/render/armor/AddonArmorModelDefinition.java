package net.zodiuss.client.render.armor;

import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

record AddonArmorModelDefinition(
        int textureWidth,
        int textureHeight,
        Optional<Identifier> texture,
        Map<AddonArmorPart, AddonArmorPartDefinition> parts
) {
    static AddonArmorModelDefinition empty() {
        return new AddonArmorModelDefinition(64, 64, Optional.empty(), Map.of());
    }
}
