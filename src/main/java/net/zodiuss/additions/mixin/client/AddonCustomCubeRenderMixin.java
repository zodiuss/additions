package net.zodiuss.additions.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.zodiuss.client.render.armor.AddonCustomCube;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders Additions' arbitrary per-face UV cubes directly.
 *
 * <p>Sodium precomputes a standard cuboid when {@link ModelPart.Cube} is
 * constructed. Additions has to supply its per-face polygons after that
 * construction, so Sodium's cached cuboid otherwise contains the empty
 * placeholder geometry. Handling only marked cubes here preserves Sodium's
 * fast path for every normal Minecraft cube.</p>
 */
@Mixin(value = ModelPart.Cube.class, priority = 2000)
public abstract class AddonCustomCubeRenderMixin implements AddonCustomCube {
    @Unique
    private ModelPart.Polygon[] additions$customPolygons;

    @Override
    public void additions$setCustomPolygons(ModelPart.Polygon[] polygons) {
        this.additions$customPolygons = polygons;
    }

    @Override
    public ModelPart.Polygon[] additions$getCustomPolygons() {
        return this.additions$customPolygons;
    }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void additions$renderCustomPolygons(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int lightCoords,
            int overlayCoords,
            int color,
            CallbackInfo ci
    ) {
        if (this.additions$customPolygons == null) {
            return;
        }

        Matrix4f poseMatrix = pose.pose();
        Vector3f transformed = new Vector3f();
        for (ModelPart.Polygon polygon : this.additions$customPolygons) {
            Vector3f normal = pose.transformNormal(polygon.normal(), transformed);
            float normalX = normal.x();
            float normalY = normal.y();
            float normalZ = normal.z();

            for (ModelPart.Vertex vertex : polygon.vertices()) {
                Vector3f position = poseMatrix.transformPosition(
                        vertex.worldX(), vertex.worldY(), vertex.worldZ(), transformed
                );
                consumer.addVertex(
                        position.x(), position.y(), position.z(), color,
                        vertex.u(), vertex.v(), overlayCoords, lightCoords,
                        normalX, normalY, normalZ
                );
            }
        }

        ci.cancel();
    }
}
