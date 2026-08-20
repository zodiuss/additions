package net.zodiuss.client.render.armor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class AddonArmorModelBaker {
    private AddonArmorModelBaker() {
    }

    static HumanoidModel<HumanoidRenderState> bake(AddonArmorModelDefinition definition) {
        int textureWidth = definition.textureWidth();
        int textureHeight = definition.textureHeight();

        List<ModelPart.Cube> headCubes = definition.parts()
                .getOrDefault(AddonArmorPart.HEAD, AddonArmorPartDefinition.empty())
                .bakeCubes(textureWidth, textureHeight);
        ModelPart hat = bakePart(
                definition.parts().getOrDefault(AddonArmorPart.HAT, AddonArmorPartDefinition.empty()),
                AddonArmorPart.HAT.pose(),
                textureWidth,
                textureHeight
        );
        ModelPart head = createPart(headCubes, Map.of(AddonArmorPart.HAT.id(), hat), AddonArmorPart.HEAD.pose());

        Map<String, ModelPart> children = new LinkedHashMap<>();
        children.put(AddonArmorPart.HEAD.id(), head);
        children.put(
                AddonArmorPart.BODY.id(),
                bakePart(
                        definition.parts().getOrDefault(AddonArmorPart.BODY, AddonArmorPartDefinition.empty()),
                        AddonArmorPart.BODY.pose(),
                        textureWidth,
                        textureHeight
                )
        );
        children.put(
                AddonArmorPart.RIGHT_ARM.id(),
                bakePart(
                        definition.parts().getOrDefault(AddonArmorPart.RIGHT_ARM, AddonArmorPartDefinition.empty()),
                        AddonArmorPart.RIGHT_ARM.pose(),
                        textureWidth,
                        textureHeight
                )
        );
        children.put(
                AddonArmorPart.LEFT_ARM.id(),
                bakePart(
                        definition.parts().getOrDefault(AddonArmorPart.LEFT_ARM, AddonArmorPartDefinition.empty()),
                        AddonArmorPart.LEFT_ARM.pose(),
                        textureWidth,
                        textureHeight
                )
        );
        children.put(
                AddonArmorPart.RIGHT_LEG.id(),
                bakePart(
                        definition.parts().getOrDefault(AddonArmorPart.RIGHT_LEG, AddonArmorPartDefinition.empty()),
                        AddonArmorPart.RIGHT_LEG.pose(),
                        textureWidth,
                        textureHeight
                )
        );
        children.put(
                AddonArmorPart.LEFT_LEG.id(),
                bakePart(
                        definition.parts().getOrDefault(AddonArmorPart.LEFT_LEG, AddonArmorPartDefinition.empty()),
                        AddonArmorPart.LEFT_LEG.pose(),
                        textureWidth,
                        textureHeight
                )
        );

        return new HumanoidModel<>(new ModelPart(List.of(), children));
    }

    private static ModelPart bakePart(
            AddonArmorPartDefinition definition,
            PartPose pose,
            int textureWidth,
            int textureHeight
    ) {
        return createPart(definition.bakeCubes(textureWidth, textureHeight), Map.of(), pose);
    }

    private static ModelPart createPart(List<ModelPart.Cube> cubes, Map<String, ModelPart> children, PartPose pose) {
        ModelPart part = new ModelPart(cubes, children);
        part.setInitialPose(pose);
        part.loadPose(pose);
        return part;
    }
}
