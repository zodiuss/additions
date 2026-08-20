package net.zodiuss.client.render.armor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.Item;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.AdditionsAddon;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.item.ItemType;
import net.zodiuss.item.AddonItems;

import java.nio.file.Files;

@Environment(EnvType.CLIENT)
public final class AddonArmorModels {
    private AddonArmorModels() {
    }

    public static void register() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
                .registerReloadListener(AddonArmorModelRegistry.getInstance());

        // Renderers must be registered before entity renderers are created;
        // the reload listener runs too late for Fabric to pick them up.
        for (AdditionsAddon addon : AddonRegistry.getAddons()) {
            for (AdditionsItemDefinition definition : addon.items()) {
                if (definition.type() != ItemType.ARMOR) {
                    continue;
                }

                String itemId = definition.identifier();
                boolean hasModel = Files.isRegularFile(
                        addon.root().resolve("assets/" + Additions.MOD_ID + "/models/armor/" + itemId + ".json")
                );
                if (!hasModel) {
                    continue;
                }

                Item item = AddonItems.getItem(itemId).orElse(null);
                if (item == null) {
                    continue;
                }

                ArmorRenderer.register(new AddonArmorItemRenderer(itemId), item);
                Additions.LOGGER.info("Registered custom armor renderer for item '{}'", itemId);
            }
        }
    }
}
