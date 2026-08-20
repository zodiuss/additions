package net.zodiuss.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.zodiuss.addon.item.ItemType;

public class AddonSpecialToolItem extends Item {
    private final ItemType type;

    public AddonSpecialToolItem(Properties properties, ItemType type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult result = AddonToolInteractions.useOn(type, context);
        if (result.consumesAction()) {
            return result;
        }

        return super.useOn(context);
    }
}
