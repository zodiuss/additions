package net.zodiuss.client.render.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.zodiuss.Additions;

@Environment(EnvType.CLIENT)
final class AddonArmorItemRenderer implements ArmorRenderer {
    private final String itemId;

    AddonArmorItemRenderer(String itemId) {
        this.itemId = itemId;
    }

    @Override
    public void render(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            ItemStack itemStack,
            HumanoidRenderState state,
            EquipmentSlot slot,
            int lightCoords,
            HumanoidModel<HumanoidRenderState> contextModel
    ) {
        HumanoidModel<HumanoidRenderState> model = AddonArmorModelRegistry.getModel(itemId);
        if (model == null) {
            return;
        }

        AddonArmorModelDefinition definition = AddonArmorModelRegistry.getDefinition(itemId);
        if (definition == null) {
            return;
        }

        Identifier texture = resolveTexture(slot, definition);
        int dyeColor = DyedItemColor.getOrDefault(itemStack, 0);
        int tintedColor = dyeColor != 0 ? dyeColor : -1;
        RenderType renderType = RenderTypes.armorCutoutNoCull(texture);
        ArmorRenderer.submitTransformCopyingModel(
                contextModel,
                state,
                model,
                state,
                false,
                submitNodeCollector,
                poseStack,
                renderType,
                lightCoords,
                OverlayTexture.NO_OVERLAY,
                tintedColor,
                null,
                state.outlineColor,
                null
        );

        if (itemStack.hasFoil()) {
            ArmorRenderer.submitTransformCopyingModel(
                    contextModel,
                    state,
                    model,
                    state,
                    false,
                    submitNodeCollector,
                    poseStack,
                    RenderTypes.armorEntityGlint(),
                    lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    tintedColor,
                    null,
                    state.outlineColor,
                    null
            );
        }
    }

    private Identifier resolveTexture(EquipmentSlot slot, AddonArmorModelDefinition definition) {
        if (definition.texture().isPresent()) {
            return equipmentTexture(definition.texture().get(), slot);
        }

        Identifier perItemTexture = Identifier.fromNamespaceAndPath(Additions.MOD_ID, itemId);
        return equipmentTexture(perItemTexture, slot);
    }

    private static Identifier equipmentTexture(Identifier equipmentId, EquipmentSlot slot) {
        EquipmentClientInfo.LayerType layerType = slot == EquipmentSlot.LEGS
                ? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS
                : EquipmentClientInfo.LayerType.HUMANOID;
        return equipmentId.withPath(path -> "textures/entity/equipment/" + layerType.getSerializedName() + "/" + path + ".png");
    }
}
