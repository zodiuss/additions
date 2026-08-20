package net.zodiuss;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.zodiuss.client.render.armor.AddonArmorModels;
import net.zodiuss.client.render.entity.AddonProjectileEntityRenderer;
import net.zodiuss.entity.ModEntityTypes;

@Environment(EnvType.CLIENT)
public class AdditionsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRenderers.register(ModEntityTypes.ADDON_PROJECTILE, AddonProjectileEntityRenderer::new);
        AddonArmorModels.register();
    }
}
