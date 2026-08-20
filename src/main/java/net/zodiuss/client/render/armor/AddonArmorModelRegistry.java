package net.zodiuss.client.render.armor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.zodiuss.Additions;
import net.zodiuss.addon.item.ItemType;
import net.zodiuss.addon.AddonRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Environment(EnvType.CLIENT)
public final class AddonArmorModelRegistry implements SimpleSynchronousResourceReloadListener {
    private static final AddonArmorModelRegistry INSTANCE = new AddonArmorModelRegistry();
    private static final Identifier RELOAD_ID = Identifier.fromNamespaceAndPath(Additions.MOD_ID, "armor_models");

    private final Map<String, AddonArmorModelDefinition> definitions = new HashMap<>();
    private final Map<String, HumanoidModel<HumanoidRenderState>> models = new HashMap<>();

    private AddonArmorModelRegistry() {
    }

    public static AddonArmorModelRegistry getInstance() {
        return INSTANCE;
    }

    public static HumanoidModel<HumanoidRenderState> getModel(String itemId) {
        return INSTANCE.models.get(itemId);
    }

    public static AddonArmorModelDefinition getDefinition(String itemId) {
        return INSTANCE.definitions.get(itemId);
    }

    @Override
    public Identifier getFabricId() {
        return RELOAD_ID;
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        definitions.clear();
        models.clear();

        Map<Identifier, Resource> resources = resourceManager.listResources(
                "models/armor",
                location -> Additions.MOD_ID.equals(location.getNamespace()) && location.getPath().endsWith(".json")
        );

        for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
            String itemId = AddonArmorModelParser.itemIdFromModelPath(entry.getKey().getPath());
            if (itemId.isEmpty()) {
                continue;
            }

            if (AddonRegistry.getItemDefinition(itemId)
                    .filter(definition -> definition.type() == ItemType.ARMOR)
                    .isEmpty()) {
                Additions.LOGGER.warn("Ignoring armor model '{}' because item '{}' is not a registered armor item", entry.getKey(), itemId);
                continue;
            }

            try (InputStreamReader reader = new InputStreamReader(entry.getValue().open(), StandardCharsets.UTF_8)) {
                AddonArmorModelDefinition definition = AddonArmorModelParser.parse(reader);
                definitions.put(itemId, definition);
                models.put(itemId, AddonArmorModelBaker.bake(definition));
                Additions.LOGGER.info("Loaded custom armor model for item '{}'", itemId);
            } catch (IOException exception) {
                Additions.LOGGER.warn("Failed to load armor model '{}'", entry.getKey(), exception);
            }
        }
    }

}
