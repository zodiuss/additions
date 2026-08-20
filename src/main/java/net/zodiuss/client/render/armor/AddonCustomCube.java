package net.zodiuss.client.render.armor;

import net.minecraft.client.model.geom.ModelPart;

/**
 * Marks cubes whose faces use Blockbench's independent per-face UV mapping.
 *
 * <p>Those faces cannot be represented by Minecraft's normal box UV layout.
 * Keeping them separately also prevents render optimizers from treating the
 * placeholder cube created during baking as the final geometry.</p>
 */
public interface AddonCustomCube {
    void additions$setCustomPolygons(ModelPart.Polygon[] polygons);

    ModelPart.Polygon[] additions$getCustomPolygons();
}
