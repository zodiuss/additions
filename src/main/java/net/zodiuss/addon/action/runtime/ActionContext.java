package net.zodiuss.addon.action.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public record ActionContext(
        Identifier actionId,
        ServerLevel level,
        BlockPos defaultPos,
        @Nullable BlockPos clickedBlock,
        @Nullable Entity hitTarget,
        ServerPlayer player,
        RandomSource random,
        String path,
        int repeatIndex
) {
    public static final int NO_REPEAT_INDEX = -1;

    public ActionContext child(String suffix) {
        return new ActionContext(actionId, level, defaultPos, clickedBlock, hitTarget, player, random, path + suffix, repeatIndex);
    }

    public ActionContext withRepeatIndex(int index) {
        return new ActionContext(actionId, level, defaultPos, clickedBlock, hitTarget, player, random, path, index);
    }
}
