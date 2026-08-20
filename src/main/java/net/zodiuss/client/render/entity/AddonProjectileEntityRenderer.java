package net.zodiuss.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.item.ItemType;
import net.zodiuss.client.render.item.AddonClientItemModels;
import net.zodiuss.entity.AddonProjectileEntity;
import net.zodiuss.item.AddonItems;

@Environment(EnvType.CLIENT)
public class AddonProjectileEntityRenderer extends EntityRenderer<AddonProjectileEntity, AddonProjectileEntityRenderState> {
    private final ItemModelResolver itemModelResolver;

    public AddonProjectileEntityRenderer(Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    protected int getBlockLightLevel(AddonProjectileEntity entity, BlockPos blockPos) {
        return 15;
    }

    @Override
    public void submit(
            AddonProjectileEntityRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        if (state.renderItemModel && !state.item.isEmpty()) {
            submitItemModel(state, poseStack, submitNodeCollector);
        } else {
            submitTextureQuad(state, poseStack, submitNodeCollector, camera);
        }

        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    @Override
    public AddonProjectileEntityRenderState createRenderState() {
        return new AddonProjectileEntityRenderState();
    }

    @Override
    public void extractRenderState(AddonProjectileEntity entity, AddonProjectileEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.texture = entity.getTexture();
        state.renderItemModel = false;
        state.item.clear();

        String sourceItemId = entity.sourceItemId();
        if (sourceItemId == null
                || AddonRegistry.getItemDefinition(sourceItemId).map(definition -> definition.type() != ItemType.PROJECTILE).orElse(true)
                || !AddonClientItemModels.hasCustomModel(sourceItemId)) {
            return;
        }

        Item item = AddonItems.getItem(sourceItemId).orElse(null);
        if (item == null) {
            return;
        }

        ItemStack stack = new ItemStack(item);
        this.itemModelResolver.updateForNonLiving(state.item, stack, ItemDisplayContext.GROUND, entity);
        state.renderItemModel = !state.item.isEmpty();
    }

    private static void submitItemModel(
            AddonProjectileEntityRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        poseStack.pushPose();
        AABB boundingBox = state.item.getModelBoundingBox();
        float offsetY = -((float) boundingBox.minY) + 0.0625F;
        poseStack.translate(0.0F, offsetY, 0.0F);
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotation(state.ageInTicks * 0.15F));
        state.item.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }

    private static void submitTextureQuad(
            AddonProjectileEntityRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        Identifier texture = toTextureLocation(state.texture);
        RenderType renderType = RenderTypes.entityCutout(texture);

        poseStack.pushPose();
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(camera.orientation);
        submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> buildQuad(state, pose, buffer, -1));
        if (state.outlineColor != 0 && renderType.outline().isPresent()) {
            submitNodeCollector.submitCustomGeometry(
                    poseStack,
                    renderType.outline().get(),
                    (pose, buffer) -> buildQuad(state, pose, buffer, state.outlineColor)
            );
        }
        poseStack.popPose();
    }

    private static Identifier toTextureLocation(Identifier texture) {
        return Identifier.fromNamespaceAndPath(texture.getNamespace(), "textures/" + texture.getPath() + ".png");
    }

    private static void buildQuad(AddonProjectileEntityRenderState state, Pose pose, VertexConsumer buffer, int color) {
        vertex(buffer, pose, state.lightCoords, 0.0F, 0, 0, 1, color);
        vertex(buffer, pose, state.lightCoords, 1.0F, 0, 1, 1, color);
        vertex(buffer, pose, state.lightCoords, 1.0F, 1, 1, 0, color);
        vertex(buffer, pose, state.lightCoords, 0.0F, 1, 0, 0, color);
    }

    private static void vertex(
            VertexConsumer builder,
            Pose pose,
            int lightCoords,
            float x,
            int y,
            int u,
            int v,
            int color
    ) {
        builder.addVertex(pose, x - 0.5F, y - 0.25F, 0.0F)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(lightCoords)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
