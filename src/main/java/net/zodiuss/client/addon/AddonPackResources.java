package net.zodiuss.client.addon;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonAssets;
import net.zodiuss.addon.AdditionsAddon;
import net.zodiuss.addon.block.AddonBlockLoot;
import net.zodiuss.addon.block.AddonBlockModels;
import net.zodiuss.addon.block.AddonBlockStates;
import net.zodiuss.addon.block.AddonBlockTags;
import net.zodiuss.addon.block.AdditionsBlockDefinition;
import net.zodiuss.addon.block.BlockModelContext;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.item.AddonEquipmentAssets;
import net.zodiuss.addon.item.AddonItemModelAssets;
import net.zodiuss.addon.item.AddonItemModels;
import net.zodiuss.addon.item.AddonItemTags;
import net.zodiuss.addon.item.ItemGrip;
import net.zodiuss.addon.item.ItemType;
import net.zodiuss.addon.recipe.AdditionsRecipeDefinition;
import net.zodiuss.addon.recipe.AddonRecipes;
import net.zodiuss.addon.tab.AdditionsTabDefinition;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class AddonPackResources extends AbstractPackResources {
    private final AdditionsAddon addon;
    private final PathPackResources delegate;
    private final Map<String, byte[]> generatedResources = new HashMap<>();

    public AddonPackResources(PackLocationInfo location, AdditionsAddon addon) {
        super(location);
        this.addon = addon;
        this.delegate = new PathPackResources(location, addon.root());
        buildGeneratedResources();
    }

    private void buildGeneratedResources() {
        try {
            embedPackAssets();
        } catch (IOException exception) {
            Additions.LOGGER.warn("Failed to embed addon assets for {}", addon.config().identifier(), exception);
        }

        StringBuilder langEntries = new StringBuilder();
        langEntries.append("{\n");

        boolean firstLangEntry = true;
        for (AdditionsBlockDefinition block : addon.blocks()) {
            String blockId = block.identifier();
            String displayName = block.name();
            BlockModelContext models = AddonBlockModels.resolve(block, generatedResources, this::putGenerated);
            Identifier itemModelId = resolveItemModelId(blockId, Identifier.parse(models.blockModel()));
            String itemModelReference = itemModelId.getNamespace() + ":" + itemModelId.getPath();

            String blockstatePath = "assets/" + Additions.MOD_ID + "/blockstates/" + blockId + ".json";
            if (!AddonAssets.hasResource(generatedResources, blockstatePath)) {
                putGenerated(blockstatePath, AddonBlockStates.generate(block, models));
            }

            String itemPath = "assets/" + Additions.MOD_ID + "/items/" + blockId + ".json";
            if (!AddonAssets.hasResource(generatedResources, itemPath)) {
                putGenerated(itemPath, itemDefinitionJson(itemModelReference));
            }

            appendLangEntry(langEntries, firstLangEntry, blockLangEntries(blockId, displayName));
            firstLangEntry = false;
        }

        for (AdditionsItemDefinition item : addon.items()) {
            String itemId = item.identifier();
            String modelPath = "assets/" + Additions.MOD_ID + "/models/item/" + itemId + ".json";
            if (!AddonAssets.hasResource(generatedResources, modelPath)) {
                putGenerated(modelPath, AddonItemModels.generateModel(item));
            }

            if (item.grip() == ItemGrip.BOW) {
                String textureReference = AddonItemModels.textureReference(itemId);
                boolean customModel = AddonItemModelAssets.isCustomModel(generatedResources.get(modelPath));
                for (int stage = 0; stage < 3; stage++) {
                    String pullingModelPath = "assets/" + Additions.MOD_ID + "/models/item/" + itemId + "_pulling_" + stage + ".json";
                    if (AddonAssets.hasResource(generatedResources, pullingModelPath)) {
                        continue;
                    }

                    if (customModel) {
                        putGenerated(pullingModelPath, AddonItemModels.generateCustomBowPullingModel(itemId));
                    } else {
                        putGenerated(pullingModelPath, AddonItemModels.generateBowPullingModel(stage, textureReference));
                    }
                }
            }

            String itemPath = "assets/" + Additions.MOD_ID + "/items/" + itemId + ".json";
            if (!AddonAssets.hasResource(generatedResources, itemPath)) {
                if (item.grip() == ItemGrip.BOW) {
                    putGenerated(itemPath, AddonItemModels.generateBowItemDefinition(itemId, AddonItemModels.resolveDrawTime(item)));
                } else {
                    String itemModelReference = Additions.MOD_ID + ":item/" + itemId;
                    putGenerated(itemPath, itemDefinitionJson(itemModelReference));
                }
            }

            appendLangEntry(langEntries, firstLangEntry, itemLangEntry(itemId, item.name()));
            firstLangEntry = false;
        }

        for (AdditionsTabDefinition tab : addon.tabs()) {
            appendLangEntry(langEntries, firstLangEntry, tabLangEntry(tab));
            firstLangEntry = false;
        }

        if (!addon.blocks().isEmpty() || !addon.items().isEmpty() || !addon.tabs().isEmpty()) {
            langEntries.append("\n}");
            String langPath = "assets/" + Additions.MOD_ID + "/lang/en_us.json";
            if (!AddonAssets.hasResource(generatedResources, langPath)) {
                putGenerated(langPath, langEntries.toString());
            }
        }

        generateBlockTags();
        generateItemTags();
        generateEquipmentAssets();
        generateRecipes();
        generateBlockLootTables();
    }

    private void generateRecipes() {
        for (AdditionsRecipeDefinition recipe : addon.recipes()) {
            String resourcePath = AddonRecipes.toResourcePath(recipe.identifier());
            if (AddonAssets.hasResource(generatedResources, resourcePath)) {
                continue;
            }

            putGenerated(resourcePath, AddonRecipes.toVanillaJson(recipe));
        }
    }

    private void generateBlockLootTables() {
        for (AdditionsBlockDefinition block : addon.blocks()) {
            String resourcePath = AddonBlockLoot.toResourcePath(block.identifier());
            if (AddonAssets.hasResource(generatedResources, resourcePath)) {
                continue;
            }

            putGenerated(resourcePath, AddonBlockLoot.toVanillaJson(block.identifier(), block.loot()));
        }
    }

    private void generateEquipmentAssets() {
        Set<String> equipmentIds = new HashSet<>();
        for (AdditionsItemDefinition item : addon.items()) {
            if (item.type() == ItemType.ARMOR && item.armor() != null) {
                equipmentIds.add(item.armor().equipment());
            }
        }

        for (String equipmentId : equipmentIds) {
            String equipmentPath = AddonEquipmentAssets.equipmentResourcePath(equipmentId);
            if (!AddonAssets.hasResource(generatedResources, equipmentPath)) {
                putGenerated(equipmentPath, AddonEquipmentAssets.generateEquipmentJson(equipmentId));
            }
        }
    }

    private static void appendLangEntry(StringBuilder langEntries, boolean firstLangEntry, String entry) {
        if (!firstLangEntry) {
            langEntries.append(",\n");
        }
        langEntries.append(entry);
    }

    private static String blockLangEntries(String blockId, String displayName) {
        return """
                      "block.%s.%s": "%s",
                      "item.%s.%s": "%s"
                    """.formatted(
                Additions.MOD_ID, blockId, escapeJson(displayName),
                Additions.MOD_ID, blockId, escapeJson(displayName)
        );
    }

    private static String itemLangEntry(String itemId, String displayName) {
        return """
                      "item.%s.%s": "%s"
                    """.formatted(Additions.MOD_ID, itemId, escapeJson(displayName));
    }

    private static String tabLangEntry(AdditionsTabDefinition tab) {
        return """
                      "%s": "%s"
                    """.formatted(tab.translationKey(), escapeJson(tab.name()));
    }

    private static String itemDefinitionJson(String itemModelReference) {
        return """
                {
                  "model": {
                    "type": "minecraft:model",
                    "model": "%s"
                  }
                }
                """.formatted(itemModelReference);
    }

    private void generateItemTags() {
        for (Map.Entry<Identifier, List<Identifier>> entry : AddonItemTags.collectItemTags(addon).entrySet()) {
            String resourcePath = AddonItemTags.toResourcePath(entry.getKey());
            if (AddonAssets.hasResource(generatedResources, resourcePath)) {
                continue;
            }

            putGenerated(resourcePath, AddonItemTags.toTagJson(entry.getValue()));
        }
    }

    private void generateBlockTags() {
        for (Map.Entry<Identifier, List<Identifier>> entry : AddonBlockTags.collectBlockTags(addon).entrySet()) {
            String resourcePath = AddonBlockTags.toResourcePath(entry.getKey());
            if (AddonAssets.hasResource(generatedResources, resourcePath)) {
                continue;
            }

            putGenerated(resourcePath, AddonBlockTags.toTagJson(entry.getValue()));
        }
    }

    private void embedPackAssets() throws IOException {
        for (Map.Entry<String, Path> entry : AddonAssets.collectPackAssets(addon).entrySet()) {
            putGeneratedFile(entry.getKey(), entry.getValue());
        }
    }

    private Identifier resolveItemModelId(String blockId, Identifier blockModelId) {
        return AddonAssets.resolveItemModelId(generatedResources, blockId).orElse(blockModelId);
    }

    private void putGeneratedFile(String resourcePath, Path sourcePath) throws IOException {
        byte[] contents = Files.readAllBytes(sourcePath);
        generatedResources.put(resourcePath, AddonItemModelAssets.normalizeIfNeeded(resourcePath, contents));
    }

    private void putGenerated(String path, String contents) {
        generatedResources.put(path, contents.getBytes(StandardCharsets.UTF_8));
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... pathSegments) {
        return delegate.getRootResource(pathSegments);
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType packType, Identifier location) {
        byte[] generated = getGeneratedResource(packType, location);
        if (generated != null) {
            byte[] resourceBytes = generated;
            return () -> new ByteArrayInputStream(resourceBytes);
        }

        return delegate.getResource(packType, location);
    }

    private byte[] getGeneratedResource(PackType packType, Identifier location) {
        if (packType == PackType.CLIENT_RESOURCES && Additions.MOD_ID.equals(location.getNamespace())) {
            return resolveGeneratedClientResource(location);
        }

        if (packType == PackType.SERVER_DATA) {
            String resourcePath = toDataResourcePath(location);
            return generatedResources.get(resourcePath);
        }

        return null;
    }

    private byte[] resolveGeneratedClientResource(Identifier location) {
        String basePath = "assets/" + location.getNamespace() + "/" + location.getPath();
        if (hasKnownExtension(location.getPath())) {
            return generatedResources.get(basePath);
        }

        byte[] generated = generatedResources.get(basePath);
        if (generated != null) {
            return generated;
        }

        generated = generatedResources.get(basePath + ".json");
        if (generated != null) {
            return generated;
        }

        return generatedResources.get(basePath + ".png");
    }

    private static String toDataResourcePath(Identifier location) {
        String path = location.getPath();
        if (!path.endsWith(".json")) {
            path += ".json";
        }

        return "data/" + location.getNamespace() + "/" + path;
    }

    private static boolean hasKnownExtension(String path) {
        return path.endsWith(".json") || path.endsWith(".png") || path.endsWith(".mcmeta");
    }

    @Override
    public void listResources(PackType packType, String namespace, String path, ResourceOutput resourceOutput) {
        delegate.listResources(packType, namespace, path, resourceOutput);

        if (packType == PackType.CLIENT_RESOURCES && Additions.MOD_ID.equals(namespace)) {
            listGeneratedResources("assets/" + namespace + "/" + path, namespace, path, resourceOutput);
            return;
        }

        if (packType == PackType.SERVER_DATA) {
            listGeneratedResources("data/" + namespace + "/" + path, namespace, path, resourceOutput);
        }
    }

    private void listGeneratedResources(String prefix, String namespace, String path, ResourceOutput resourceOutput) {
        String directoryPrefix = prefix.endsWith("/") ? prefix : prefix + "/";

        for (Map.Entry<String, byte[]> entry : generatedResources.entrySet()) {
            String resourceKey = entry.getKey();
            if (!resourceKey.startsWith(directoryPrefix)) {
                continue;
            }

            String remainder = resourceKey.substring(directoryPrefix.length());
            if (remainder.isEmpty() || remainder.contains("/.")) {
                continue;
            }

            resourceOutput.accept(
                    Identifier.fromNamespaceAndPath(namespace, path + "/" + remainder),
                    () -> new ByteArrayInputStream(entry.getValue())
            );
        }
    }

    @Override
    public Set<String> getNamespaces(PackType packType) {
        Set<String> namespaces = new HashSet<>(delegate.getNamespaces(packType));
        if (packType == PackType.CLIENT_RESOURCES) {
            namespaces.add(Additions.MOD_ID);
        }

        if (packType == PackType.SERVER_DATA) {
            for (String resourcePath : generatedResources.keySet()) {
                if (!resourcePath.startsWith("data/")) {
                    continue;
                }

                String remainder = resourcePath.substring("data/".length());
                int separator = remainder.indexOf('/');
                if (separator > 0) {
                    namespaces.add(remainder.substring(0, separator));
                }
            }
        }

        return namespaces;
    }

    @Override
    public void close() {
        delegate.close();
    }
}
