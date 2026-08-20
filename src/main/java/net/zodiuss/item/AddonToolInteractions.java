package net.zodiuss.item;

import com.google.common.collect.BiMap;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.zodiuss.addon.item.ItemType;
import net.zodiuss.additions.mixin.AxeItemAccess;
import net.zodiuss.additions.mixin.HoeItemAccess;
import net.zodiuss.additions.mixin.ShovelItemAccess;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

final class AddonToolInteractions {
    private AddonToolInteractions() {
    }

    static InteractionResult useOn(ItemType type, UseOnContext context) {
        return switch (type) {
            case HOE -> useHoe(context);
            case AXE -> useAxe(context);
            case SHOVEL -> useShovel(context);
            default -> InteractionResult.PASS;
        };
    }

    private static InteractionResult useHoe(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Pair<Predicate<UseOnContext>, Consumer<UseOnContext>> action = HoeItemAccess.additions$getTillables()
                .get(level.getBlockState(pos).getBlock());
        if (action == null) {
            return InteractionResult.PASS;
        }

        if (!action.getFirst().test(context)) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        level.playSound(player, pos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!level.isClientSide()) {
            action.getSecond().accept(context);
            if (player != null) {
                context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static InteractionResult useShovel(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState clickedState = level.getBlockState(pos);
        if (context.getClickedFace() == Direction.DOWN) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        BlockState replacement = ShovelItemAccess.additions$getFlattenables().get(clickedState.getBlock());
        BlockState newState = null;

        if (replacement != null) {
            if (level.getBlockState(pos.above()).isAir()) {
                level.playSound(player, pos, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 1.0F, 1.0F);
                newState = replacement;
            }
        } else if (clickedState.getBlock() instanceof CampfireBlock
                && clickedState.getValue(CampfireBlock.LIT)) {
            if (!level.isClientSide()) {
                level.levelEvent(null, 1009, pos, 0);
            }

            CampfireBlock.dowse(player, level, pos, clickedState);
            newState = clickedState.setValue(CampfireBlock.LIT, false);
        }

        if (newState == null) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            level.setBlock(pos, newState, 11);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
            if (player != null) {
                context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static InteractionResult useAxe(UseOnContext context) {
        if (playerHasBlockingItemUseIntent(context)) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockState clickedState = level.getBlockState(pos);
        Optional<BlockState> newState = evaluateAxeBlockState(level, pos, player, clickedState);
        if (newState.isEmpty()) {
            return InteractionResult.PASS;
        }

        level.setBlock(pos, newState.get(), 11);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState.get()));
        if (player != null) {
            context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
        }

        return InteractionResult.SUCCESS;
    }

    private static boolean playerHasBlockingItemUseIntent(UseOnContext context) {
        Player player = context.getPlayer();
        return context.getHand() == InteractionHand.MAIN_HAND
                && player != null
                && player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS)
                && !player.isSecondaryUseActive();
    }

    private static Optional<BlockState> evaluateAxeBlockState(
            Level level,
            BlockPos pos,
            Player player,
            BlockState state
    ) {
        Optional<BlockState> stripped = getStripped(state);
        if (stripped.isPresent()) {
            level.playSound(player, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
            return stripped;
        }

        Optional<BlockState> scraped = WeatheringCopper.getPrevious(state);
        if (scraped.isPresent()) {
            spawnAxeSoundAndParticle(level, pos, player, state, SoundEvents.AXE_SCRAPE, 3005);
            return scraped;
        }

        BiMap<Block, Block> waxOffBlocks = HoneycombItem.WAX_OFF_BY_BLOCK.get();
        Optional<BlockState> waxed = Optional.ofNullable(waxOffBlocks.get(state.getBlock()))
                .map(block -> block.withPropertiesOf(state));
        if (waxed.isPresent()) {
            spawnAxeSoundAndParticle(level, pos, player, state, SoundEvents.AXE_WAX_OFF, 3004);
            return waxed;
        }

        return Optional.empty();
    }

    private static Optional<BlockState> getStripped(BlockState state) {
        Map<Block, Block> strippables = AxeItemAccess.additions$getStrippables();
        Block stripped = strippables.get(state.getBlock());
        if (stripped == null) {
            return Optional.empty();
        }

        BlockState strippedState = stripped.defaultBlockState();
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            strippedState = strippedState.setValue(
                    RotatedPillarBlock.AXIS,
                    state.getValue(RotatedPillarBlock.AXIS)
            );
        }

        return Optional.of(strippedState);
    }

    private static void spawnAxeSoundAndParticle(
            Level level,
            BlockPos pos,
            Player player,
            BlockState state,
            net.minecraft.sounds.SoundEvent sound,
            int particleId
    ) {
        level.playSound(player, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.levelEvent(player, particleId, pos, 0);
        if (state.getBlock() instanceof ChestBlock
                && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos connectedPos = ChestBlock.getConnectedBlockPos(pos, state);
            level.gameEvent(
                    GameEvent.BLOCK_CHANGE,
                    connectedPos,
                    GameEvent.Context.of(player, level.getBlockState(connectedPos))
            );
            level.levelEvent(player, particleId, connectedPos, 0);
        }
    }
}
