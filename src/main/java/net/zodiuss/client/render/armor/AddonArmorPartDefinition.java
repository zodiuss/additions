package net.zodiuss.client.render.armor;

import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.List;

record AddonArmorPartDefinition(List<AddonArmorCubeDefinition> cubes) {
    static AddonArmorPartDefinition empty() {
        return new AddonArmorPartDefinition(List.of());
    }

    List<ModelPart.Cube> bakeCubes(int textureWidth, int textureHeight) {
        List<ModelPart.Cube> baked = new ArrayList<>(cubes.size());
        for (AddonArmorCubeDefinition cube : cubes) {
            baked.add(AddonArmorCubeBaker.bake(cube, textureWidth, textureHeight));
        }

        return baked;
    }
}
