package net.zodiuss.client.render.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.item.AddonItemModelAssets;

import java.io.IOException;
import java.io.InputStream;

@Environment(EnvType.CLIENT)
public final class AddonClientItemModels {
    private AddonClientItemModels() {
    }

    public static boolean hasCustomModel(String identifier) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return false;
        }

        Identifier resourceId = Identifier.fromNamespaceAndPath(Additions.MOD_ID, "models/item/" + identifier + ".json");
        return minecraft.getResourceManager()
                .getResource(resourceId)
                .map(resource -> {
                    try (InputStream input = resource.open()) {
                        return AddonItemModelAssets.isCustomModel(input.readAllBytes());
                    } catch (IOException exception) {
                        return false;
                    }
                })
                .orElse(false);
    }
}
