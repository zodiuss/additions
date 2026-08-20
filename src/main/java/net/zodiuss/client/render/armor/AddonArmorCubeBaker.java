package net.zodiuss.client.render.armor;

import com.mojang.math.Quadrant;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

final class AddonArmorCubeBaker {
    private AddonArmorCubeBaker() {
    }

    static ModelPart.Cube bake(AddonArmorCubeDefinition cube, int textureWidth, int textureHeight) {
        if (cube.usesPerFaceUv()) {
            return bakePerFaceCube(cube, textureWidth, textureHeight);
        }

        return new ModelPart.Cube(
                cube.boxUvX(),
                cube.boxUvY(),
                cube.minX(),
                cube.minY(),
                cube.minZ(),
                cube.sizeX(),
                cube.sizeY(),
                cube.sizeZ(),
                0.0F,
                0.0F,
                0.0F,
                cube.mirror(),
                textureWidth,
                textureHeight,
                EnumSet.allOf(Direction.class)
        );
    }

    private static ModelPart.Cube bakePerFaceCube(AddonArmorCubeDefinition cube, int textureWidth, int textureHeight) {
        Vector3f from = new Vector3f(cube.minX(), cube.minY(), cube.minZ());
        Vector3f to = new Vector3f(cube.maxX(), cube.maxY(), cube.maxZ());
        List<ModelPart.Polygon> polygons = new ArrayList<>();

        for (Map.Entry<Direction, AddonArmorFaceDefinition> entry : cube.faces().entrySet()) {
            ModelPart.Polygon polygon = bakeFace(
                    entry.getKey(),
                    entry.getValue(),
                    from,
                    to,
                    cube,
                    cube.blockbenchSpace(),
                    cube.blockbenchYOffset(),
                    textureWidth,
                    textureHeight,
                    cube.mirror()
            );
            if (polygon != null) {
                polygons.add(polygon);
            }
        }

        ModelPart.Cube baked = new ModelPart.Cube(
                0,
                0,
                cube.minX(),
                cube.minY(),
                cube.minZ(),
                cube.sizeX(),
                cube.sizeY(),
                cube.sizeZ(),
                0.0F,
                0.0F,
                0.0F,
                false,
                textureWidth,
                textureHeight,
                EnumSet.noneOf(Direction.class)
        );
        ((AddonCustomCube) (Object) baked).additions$setCustomPolygons(polygons.toArray(ModelPart.Polygon[]::new));
        return baked;
    }

    private static ModelPart.Polygon bakeFace(
            Direction direction,
            AddonArmorFaceDefinition face,
            Vector3fc from,
            Vector3fc to,
            AddonArmorCubeDefinition cube,
            boolean blockbenchSpace,
            float blockbenchYOffset,
            int textureWidth,
            int textureHeight,
            boolean mirror
    ) {
        FaceInfo faceInfo = FaceInfo.fromFacing(direction);
        ModelPart.Vertex[] vertices = new ModelPart.Vertex[4];
        for (int index = 0; index < 4; index++) {
            Vector3f position = faceInfo.getVertexInfo(index).select(from, to);
            if (cube.hasRotation()) {
                position = rotateAroundBlockbenchOrigin(position, cube);
            }
            vertices[index] = transformVertex(position.x(), position.y(), position.z(), blockbenchSpace, blockbenchYOffset);
        }

        CuboidFace.UVs uvs = new CuboidFace.UVs(face.minU(), face.minV(), face.maxU(), face.maxV());
        float uScale = textureWidth / 16.0F;
        float vScale = textureHeight / 16.0F;
        float us = 0.0F / textureWidth;
        float vs = 0.0F / textureHeight;

        for (int index = 0; index < 4; index++) {
            int rotatedIndex = face.rotation().rotateVertexIndex(index);
            float u = uvs.getVertexU(rotatedIndex) * uScale / textureWidth - us;
            float v = uvs.getVertexV(rotatedIndex) * vScale / textureHeight + vs;
            vertices[index] = vertices[index].remap(u, v);
        }

        if (mirror) {
            swapVertices(vertices, 0, 3);
            swapVertices(vertices, 1, 2);
        }

        return new ModelPart.Polygon(vertices, computeNormal(vertices));
    }

    private static ModelPart.Vertex transformVertex(float x, float y, float z, boolean blockbenchSpace, float blockbenchYOffset) {
        if (blockbenchSpace) {
            return new ModelPart.Vertex(x, -y + blockbenchYOffset, -z, 0.0F, 0.0F);
        }

        return new ModelPart.Vertex(x, y, z, 0.0F, 0.0F);
    }

    private static Vector3f rotateAroundBlockbenchOrigin(Vector3f position, AddonArmorCubeDefinition cube) {
        return position.sub(cube.rotationOriginX(), cube.rotationOriginY(), cube.rotationOriginZ())
                .rotateX((float) Math.toRadians(cube.rotationX()))
                .rotateY((float) Math.toRadians(cube.rotationY()))
                .rotateZ((float) Math.toRadians(cube.rotationZ()))
                .add(cube.rotationOriginX(), cube.rotationOriginY(), cube.rotationOriginZ());
    }

    private static void swapVertices(ModelPart.Vertex[] vertices, int first, int second) {
        ModelPart.Vertex temporary = vertices[first];
        vertices[first] = vertices[second];
        vertices[second] = temporary;
    }

    private static Vector3fc computeNormal(ModelPart.Vertex[] vertices) {
        float edgeOneX = vertices[1].x() - vertices[0].x();
        float edgeOneY = vertices[1].y() - vertices[0].y();
        float edgeOneZ = vertices[1].z() - vertices[0].z();
        float edgeTwoX = vertices[2].x() - vertices[0].x();
        float edgeTwoY = vertices[2].y() - vertices[0].y();
        float edgeTwoZ = vertices[2].z() - vertices[0].z();
        Vector3f normal = new Vector3f(
                edgeOneY * edgeTwoZ - edgeOneZ * edgeTwoY,
                edgeOneZ * edgeTwoX - edgeOneX * edgeTwoZ,
                edgeOneX * edgeTwoY - edgeOneY * edgeTwoX
        );
        if (normal.lengthSquared() == 0.0F) {
            return Direction.UP.getUnitVec3f();
        }

        return normal.normalize();
    }
}
