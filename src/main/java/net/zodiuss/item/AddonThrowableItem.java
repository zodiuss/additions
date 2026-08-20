package net.zodiuss.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.zodiuss.addon.item.ProjectileDefinition;
import net.zodiuss.entity.AddonProjectileEntity;

public class AddonThrowableItem extends Item {
    private final ProjectileDefinition projectile;
    private final String itemIdentifier;

    public AddonThrowableItem(Properties properties, ProjectileDefinition projectile, String itemIdentifier) {
        super(properties);
        this.projectile = projectile;
        this.itemIdentifier = itemIdentifier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        AddonProjectileEntity projectileEntity = new AddonProjectileEntity(
                serverLevel,
                player,
                this.projectile.texture(),
                this.projectile.drag(),
                this.projectile.damage(),
                this.itemIdentifier
        );
        Projectile.spawnProjectile(
                projectileEntity,
                serverLevel,
                ItemStack.EMPTY,
                entity -> entity.shootFromRotation(
                        player,
                        player.getXRot(),
                        player.getYRot(),
                        0.0F,
                        this.projectile.speed(),
                        this.projectile.spread()
                )
        );

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.SNOWBALL_THROW,
                SoundSource.PLAYERS,
                0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F)
        );
        player.awardStat(Stats.ITEM_USED.get(this));

        if (player instanceof ServerPlayer serverPlayer && !serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return InteractionResult.SUCCESS;
    }
}
