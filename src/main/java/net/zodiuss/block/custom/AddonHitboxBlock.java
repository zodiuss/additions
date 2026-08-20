package net.zodiuss.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zodiuss.addon.block.BlockHitboxDefinition;

/** A generic Additions block with one configurable, axis-aligned voxel shape. */
public final class AddonHitboxBlock extends Block {
    private final VoxelShape hitbox;

    public AddonHitboxBlock(BlockBehaviour.Properties properties, BlockHitboxDefinition definition) {
        super(properties);
        this.hitbox = Block.box(
                definition.offsetX(),
                definition.offsetY(),
                definition.offsetZ(),
                definition.offsetX() + definition.sizeX(),
                definition.offsetY() + definition.sizeY(),
                definition.offsetZ() + definition.sizeZ()
        );
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return hitbox;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return hitbox;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return hitbox;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return hitbox;
    }
}
