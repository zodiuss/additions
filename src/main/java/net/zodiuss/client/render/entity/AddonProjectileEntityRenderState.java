package net.zodiuss.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class AddonProjectileEntityRenderState extends EntityRenderState {
    public Identifier texture = Identifier.withDefaultNamespace("textures/item/barrier.png");
    public final ItemStackRenderState item = new ItemStackRenderState();
    public boolean renderItemModel;
}
