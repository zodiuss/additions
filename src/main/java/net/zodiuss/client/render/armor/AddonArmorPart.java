package net.zodiuss.client.render.armor;

import net.minecraft.client.model.geom.PartPose;

import java.util.Locale;
import java.util.Optional;

enum AddonArmorPart {
    HEAD("head", PartPose.offset(0.0F, 0.0F, 0.0F)),
    HAT("hat", PartPose.ZERO, HEAD),
    BODY("body", PartPose.offset(0.0F, 0.0F, 0.0F), 12.0F),
    RIGHT_ARM("right_arm", PartPose.offset(-5.0F, 2.0F, 0.0F), 10.0F),
    LEFT_ARM("left_arm", PartPose.offset(5.0F, 2.0F, 0.0F), 10.0F),
    RIGHT_LEG("right_leg", PartPose.offset(-1.9F, 12.0F, 0.0F), 12.0F),
    LEFT_LEG("left_leg", PartPose.offset(1.9F, 12.0F, 0.0F), 12.0F);

    private final String id;
    private final PartPose pose;
    private final AddonArmorPart parent;
    private final float blockbenchYOffset;

    AddonArmorPart(String id, PartPose pose) {
        this(id, pose, null, 0.0F);
    }

    AddonArmorPart(String id, PartPose pose, float blockbenchYOffset) {
        this(id, pose, null, blockbenchYOffset);
    }

    AddonArmorPart(String id, PartPose pose, AddonArmorPart parent) {
        this(id, pose, parent, 0.0F);
    }

    AddonArmorPart(String id, PartPose pose, AddonArmorPart parent, float blockbenchYOffset) {
        this.id = id;
        this.pose = pose;
        this.parent = parent;
        this.blockbenchYOffset = blockbenchYOffset;
    }

    String id() {
        return id;
    }

    PartPose pose() {
        return pose;
    }

    float blockbenchYOffset() {
        return blockbenchYOffset;
    }

    Optional<AddonArmorPart> parent() {
        return Optional.ofNullable(parent);
    }

    static Optional<AddonArmorPart> fromId(String rawId) {
        String normalized = rawId.trim().toLowerCase(Locale.ROOT);
        for (AddonArmorPart part : values()) {
            if (part.id.equals(normalized)) {
                return Optional.of(part);
            }
        }

        return Optional.empty();
    }

}
