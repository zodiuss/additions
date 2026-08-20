package net.zodiuss.entity;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.zodiuss.Additions;

public final class ModEntityTypes {
    public static final ResourceKey<EntityType<?>> ADDON_PROJECTILE_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE,
            Additions.id("addon_projectile")
    );

    public static EntityType<AddonProjectileEntity> ADDON_PROJECTILE;

    private ModEntityTypes() {
    }

    @SuppressWarnings("unchecked")
    public static void register() {
        ADDON_PROJECTILE = (EntityType<AddonProjectileEntity>) Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                ADDON_PROJECTILE_KEY,
                EntityType.Builder.<AddonProjectileEntity>of(AddonProjectileEntity::new, MobCategory.MISC)
                        .noLootTable()
                        .sized(0.25F, 0.25F)
                        .clientTrackingRange(4)
                        .updateInterval(10)
                        .build(ADDON_PROJECTILE_KEY)
        );

        Additions.LOGGER.info("Registered additions projectile entity");
    }
}
