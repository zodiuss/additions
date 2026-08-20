package net.zodiuss.addon.action.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public record ActionTriggerContext(
        @Nullable BlockPos clickedBlock,
        @Nullable Entity hitTarget
) {
    public static final ActionTriggerContext EMPTY = new ActionTriggerContext(null, null);
}
