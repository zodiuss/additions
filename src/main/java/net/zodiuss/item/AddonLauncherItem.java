package net.zodiuss.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.action.ActionDispatcher;
import net.zodiuss.addon.item.ProjectileDefinition;
import net.zodiuss.entity.AddonProjectileEntity;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

public class AddonLauncherItem extends ProjectileWeaponItem {
    private static final int DEFAULT_RANGE = 15;
    private final ProjectileDefinition projectile;
    private final String itemIdentifier;

    public AddonLauncherItem(Properties properties, ProjectileDefinition projectile, String itemIdentifier) {
        super(properties);
        this.projectile = projectile;
        this.itemIdentifier = itemIdentifier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        if (!(entity instanceof Player player)) {
            return false;
        }

        int timeHeld = this.getUseDuration(stack, entity) - remainingTime;
        float power = getPowerForTime(timeHeld, this.projectile.drawTime());
        if (power < 0.1F) {
            return false;
        }

        if (level instanceof ServerLevel serverLevel) {
            shootProjectiles(serverLevel, player, player.getUsedItemHand(), stack, power);
        }

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS,
                1.0F,
                1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F
        );
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }

    private void shootProjectiles(ServerLevel level, Player player, InteractionHand hand, ItemStack weapon, float power) {
        AddonRegistry.getItemDefinition(this.itemIdentifier)
                .ifPresent(definition -> ActionDispatcher.dispatchProjectileShoot((ServerPlayer) player, definition));

        int count = this.projectile.amount();
        if (count == 0) {
            weapon.hurtAndBreak(1, player, hand.asEquipmentSlot());
            return;
        }

        float velocity = power * this.projectile.speed();
        float spread = this.projectile.spread();
        float halfSpread = spread / 2.0F;
        float maxAngle = EnchantmentHelper.processProjectileSpread(level, weapon, player, halfSpread);
        float angleStep = count == 1 ? 0.0F : maxAngle * 2.0F / (count - 1);
        float angleOffset = (count - 1) % 2 * angleStep / 2.0F;
        float direction = 1.0F;
        float uncertainty = 1.0F + spread * 0.1F;

        for (int index = 0; index < count; index++) {
            float angle = angleOffset + direction * ((index + 1) / 2) * angleStep;
            direction = -direction;
            final int projectileIndex = index;
            final float projectileAngle = angle;

            AddonProjectileEntity projectileEntity = new AddonProjectileEntity(
                    level,
                    player,
                    this.projectile.texture(),
                    this.projectile.drag(),
                    this.projectile.damage(),
                    this.itemIdentifier
            );
            Projectile.spawnProjectile(
                    projectileEntity,
                    level,
                    ItemStack.EMPTY,
                    entity -> this.shootProjectile(player, entity, projectileIndex, velocity, uncertainty, projectileAngle, null)
            );

            weapon.hurtAndBreak(1, player, hand.asEquipmentSlot());
            if (weapon.isEmpty()) {
                break;
            }
        }
    }

    @Override
    protected void shootProjectile(
            LivingEntity shooter,
            Projectile projectileEntity,
            int index,
            float power,
            float uncertainty,
            float angle,
            @Nullable LivingEntity targetOverride
    ) {
        projectileEntity.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot() + angle, 0.0F, power, uncertainty);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> true;
    }

    @Override
    public int getDefaultProjectileRange() {
        return DEFAULT_RANGE;
    }

    public ProjectileDefinition projectile() {
        return this.projectile;
    }

    public int getDrawDuration(ItemStack stack) {
        return this.projectile.drawTime();
    }

    private static float getPowerForTime(int timeHeld, int drawTime) {
        if (timeHeld >= drawTime) {
            return 1.0F;
        }

        float charge = timeHeld / (float) drawTime;
        return (charge * charge + charge * 2.0F) / 3.0F;
    }
}
