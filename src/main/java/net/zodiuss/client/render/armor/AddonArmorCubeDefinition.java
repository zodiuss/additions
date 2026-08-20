package net.zodiuss.client.render.armor;

import net.minecraft.core.Direction;

import java.util.Map;

record AddonArmorCubeDefinition(
        float minX,
        float minY,
        float minZ,
        float maxX,
        float maxY,
        float maxZ,
        Map<Direction, AddonArmorFaceDefinition> faces,
        int boxUvX,
        int boxUvY,
        boolean mirror,
        boolean blockbenchSpace,
        float blockbenchYOffset,
        float rotationOriginX,
        float rotationOriginY,
        float rotationOriginZ,
        float rotationX,
        float rotationY,
        float rotationZ
) {
    float originX() {
        return minX;
    }

    float originY() {
        return minY;
    }

    float originZ() {
        return minZ;
    }

    float sizeX() {
        return maxX - minX;
    }

    float sizeY() {
        return maxY - minY;
    }

    float sizeZ() {
        return maxZ - minZ;
    }

    boolean usesPerFaceUv() {
        return !faces.isEmpty();
    }

    static AddonArmorCubeDefinition boxUv(
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            int boxUvX,
            int boxUvY,
            boolean mirror
    ) {
        return new AddonArmorCubeDefinition(
                minX,
                minY,
                minZ,
                maxX,
                maxY,
                maxZ,
                Map.of(),
                boxUvX,
                boxUvY,
                mirror,
                false,
                0.0F,
                0.0F,
                0.0F,
                0.0F,
                0.0F,
                0.0F,
                0.0F
        );
    }

    static AddonArmorCubeDefinition perFace(
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            Map<Direction, AddonArmorFaceDefinition> faces,
            boolean mirror,
            float blockbenchYOffset,
            float rotationOriginX,
            float rotationOriginY,
            float rotationOriginZ,
            float rotationX,
            float rotationY,
            float rotationZ
    ) {
        return new AddonArmorCubeDefinition(
                minX,
                minY,
                minZ,
                maxX,
                maxY,
                maxZ,
                faces,
                0,
                0,
                mirror,
                true,
                blockbenchYOffset,
                rotationOriginX,
                rotationOriginY,
                rotationOriginZ,
                rotationX,
                rotationY,
                rotationZ
        );
    }

    AddonArmorCubeDefinition withBlockbenchYOffset(float blockbenchYOffset) {
        return new AddonArmorCubeDefinition(
                minX,
                minY,
                minZ,
                maxX,
                maxY,
                maxZ,
                faces,
                boxUvX,
                boxUvY,
                mirror,
                blockbenchSpace,
                blockbenchYOffset,
                rotationOriginX,
                rotationOriginY,
                rotationOriginZ,
                rotationX,
                rotationY,
                rotationZ
        );
    }

    boolean hasRotation() {
        return rotationX != 0.0F || rotationY != 0.0F || rotationZ != 0.0F;
    }
}
