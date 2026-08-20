package net.zodiuss.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.action.ActionDispatcher;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.item.ItemType;
import net.zodiuss.addon.item.ProjectileDefinition;
import org.jspecify.annotations.Nullable;

public class AddonProjectileEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<String> DATA_TEXTURE = SynchedEntityData.defineId(
            AddonProjectileEntity.class,
            EntityDataSerializers.STRING
    );
    private static final EntityDataAccessor<String> DATA_SOURCE_ITEM_ID = SynchedEntityData.defineId(
            AddonProjectileEntity.class,
            EntityDataSerializers.STRING
    );

    private float airDrag = ProjectileDefinition.DEFAULT_DRAG;
    private float damage = ProjectileDefinition.DEFAULT_DAMAGE;

    public AddonProjectileEntity(EntityType<? extends AddonProjectileEntity> type, Level level) {
        super(type, level);
    }

    public AddonProjectileEntity(Level level, LivingEntity owner, Identifier texture, float drag, float damage, String sourceItemId) {
        super(ModEntityTypes.ADDON_PROJECTILE, owner.getX(), owner.getEyeY() - 0.1F, owner.getZ(), level);
        this.setOwner(owner);
        this.setTexture(texture);
        this.airDrag = drag;
        this.damage = damage;
        this.setSourceItemId(sourceItemId);
    }

    public void setSourceItemId(String sourceItemId) {
        this.entityData.set(DATA_SOURCE_ITEM_ID, sourceItemId == null ? "" : sourceItemId);
    }

    public void setTexture(Identifier texture) {
        this.entityData.set(DATA_TEXTURE, texture.toString());
    }

    public Identifier getTexture() {
        String value = this.entityData.get(DATA_TEXTURE);
        if (value.isEmpty()) {
            return Additions.id("projectiles/missing");
        }

        return Identifier.parse(value);
    }

    @Override
    protected void defineSynchedData(Builder entityData) {
        entityData.define(DATA_TEXTURE, "");
        entityData.define(DATA_SOURCE_ITEM_ID, "");
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("Texture", this.entityData.get(DATA_TEXTURE));
        output.putFloat("Drag", this.airDrag);
        output.putFloat("Damage", this.damage);
        output.putString("SourceItemId", this.entityData.get(DATA_SOURCE_ITEM_ID));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(DATA_TEXTURE, input.getStringOr("Texture", ""));
        this.airDrag = input.getFloatOr("Drag", ProjectileDefinition.DEFAULT_DRAG);
        this.damage = input.getFloatOr("Damage", ProjectileDefinition.DEFAULT_DAMAGE);
        this.entityData.set(DATA_SOURCE_ITEM_ID, input.getStringOr("SourceItemId", ""));
    }

    @Override
    protected float getAirDrag() {
        return this.airDrag;
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!this.level().isClientSide() && this.damage > 0.0F) {
            hitResult.getEntity().hurt(this.damageSources().thrown(this, this.getOwner()), this.damage);
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide()) {
            dispatchHitActions(hitResult);
            this.discard();
        }
    }

    private void dispatchHitActions(HitResult hitResult) {
        if (this.getSourceItemId().isEmpty()) {
            return;
        }

        Entity owner = this.getOwner();
        if (!(owner instanceof ServerPlayer player)) {
            return;
        }

        AdditionsItemDefinition definition = AddonRegistry.getItemDefinition(this.getSourceItemId()).orElse(null);
        if (definition == null || definition.projectile() == null) {
            return;
        }

        if (definition.type() != ItemType.LAUNCHER && definition.type() != ItemType.PROJECTILE) {
            return;
        }

        switch (hitResult.getType()) {
            case ENTITY -> {
                EntityHitResult entityHit = (EntityHitResult) hitResult;
                BlockPos impactPos = BlockPos.containing(entityHit.getLocation());
                ActionDispatcher.dispatchProjectileHit(player, definition, impactPos, null, entityHit.getEntity());
            }
            case BLOCK -> {
                BlockHitResult blockHit = (BlockHitResult) hitResult;
                BlockPos impactPos = BlockPos.containing(blockHit.getLocation());
                ActionDispatcher.dispatchProjectileHit(player, definition, impactPos, blockHit.getBlockPos(), null);
            }
            default -> {
            }
        }
    }

    public String getSourceItemId() {
        return this.entityData.get(DATA_SOURCE_ITEM_ID);
    }

    @Nullable
    public String sourceItemId() {
        String value = getSourceItemId();
        return value.isEmpty() ? null : value;
    }
}
