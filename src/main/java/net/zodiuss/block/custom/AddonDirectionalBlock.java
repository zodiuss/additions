package net.zodiuss.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zodiuss.addon.block.BlockHitboxDefinition;

/** A generic Additions block that rotates horizontally to face the placing player. */
public final class AddonDirectionalBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<AddonDirectionalBlock> CODEC = simpleCodec(AddonDirectionalBlock::new);
    private final VoxelShape hitbox;

    public AddonDirectionalBlock(BlockBehaviour.Properties properties) {
        this(properties, null);
    }

    public AddonDirectionalBlock(BlockBehaviour.Properties properties, BlockHitboxDefinition definition) {
        super(properties);
        this.hitbox = definition == null ? null : Block.box(
                definition.offsetX(), definition.offsetY(), definition.offsetZ(),
                definition.offsetX() + definition.sizeX(), definition.offsetY() + definition.sizeY(), definition.offsetZ() + definition.sizeZ()
        );
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return hitbox == null ? super.getShape(state, level, pos, context) : hitbox;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return hitbox == null ? super.getCollisionShape(state, level, pos, context) : hitbox;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return hitbox == null ? super.getOcclusionShape(state) : hitbox;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return hitbox == null ? super.getInteractionShape(state, level, pos) : hitbox;
    }

    @Override
    protected MapCodec<? extends AddonDirectionalBlock> codec() {
        return CODEC;
    }
}
