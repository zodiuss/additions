package net.zodiuss.addon.block;

import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonAssets;

import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

public final class AddonBlockModels {
    private AddonBlockModels() {
    }

    public static BlockModelContext resolve(AdditionsBlockDefinition block, Map<String, byte[]> assets, BiConsumer<String, String> generatedWriter) {
        String blockId = block.identifier();
        Optional<Identifier> customModel = AddonAssets.resolveBlockModelId(assets, blockId);
        if (customModel.isPresent() && block.type() == BlockType.GENERIC) {
            String reference = reference(customModel.get());
            return BlockModelContext.of(reference);
        }

        return switch (block.type()) {
            case GENERIC, CRAFTING_TABLE, HORIZONTAL_FACING -> createCubeModel(blockId, assets, generatedWriter);
            case FURNACE -> createFurnaceModels(blockId, assets, generatedWriter);
            case PILLAR -> createPillarModels(blockId, assets, generatedWriter);
            case CARPET -> createCarpetModel(blockId, assets, generatedWriter);
            case SLAB -> createSlabModels(blockId, assets, generatedWriter);
            case STAIRS -> createStairModels(blockId, assets, generatedWriter);
            case FENCE -> createFenceModels(blockId, assets, generatedWriter);
        };
    }

    private static BlockModelContext createCubeModel(
            String blockId,
            Map<String, byte[]> assets,
            BiConsumer<String, String> generatedWriter
    ) {
        Identifier modelId = resolveOrGenerate(
                assets,
                blockId,
                generatedWriter,
                modelPath(blockId),
                cubeAllModel(blockId, assets)
        );
        String reference = reference(modelId);
        return BlockModelContext.of(reference);
    }

    private static BlockModelContext createFurnaceModels(
            String blockId,
            Map<String, byte[]> assets,
            BiConsumer<String, String> generatedWriter
    ) {
        Identifier modelId = resolveOrGenerate(
                assets,
                blockId,
                generatedWriter,
                modelPath(blockId),
                cubeAllModel(blockId, assets)
        );
        String blockReference = reference(modelId);
        String litReference = blockReference;

        String litModelName = blockId + "_on";
        if (hasLitTexture(blockId, assets) || AddonAssets.resolveModelId(
                assets,
                "assets/" + Additions.MOD_ID + "/models/block/",
                litModelName
        ).isPresent()) {
            String litTexture = hasLitTexture(blockId, assets) ? texture(litModelName, assets) : texture(blockId, assets);
            Identifier litModelId = resolveOrGenerate(
                    assets,
                    litModelName,
                    generatedWriter,
                    modelPath(litModelName),
                    cubeAllTextureModel(litTexture)
            );
            litReference = reference(litModelId);
        }

        return context(blockReference, blockReference, blockReference, blockReference, blockReference, blockReference, blockReference, blockReference, litReference);
    }

    private static BlockModelContext createPillarModels(
            String blockId,
            Map<String, byte[]> assets,
            BiConsumer<String, String> generatedWriter
    ) {
        String sideTexture = texture(blockId, assets);
        String endTexture = hasTopTexture(blockId, assets) ? texture(blockId + "_top", assets) : sideTexture;

        Identifier modelId = resolveOrGenerate(
                assets,
                blockId,
                generatedWriter,
                modelPath(blockId),
                pillarModel(endTexture, sideTexture)
        );
        Identifier horizontalModelId = resolveOrGenerate(
                assets,
                blockId + "_horizontal",
                generatedWriter,
                modelPath(blockId + "_horizontal"),
                pillarHorizontalModel(endTexture, sideTexture)
        );

        return context(
                reference(modelId),
                reference(horizontalModelId),
                reference(modelId),
                reference(modelId),
                reference(modelId),
                reference(modelId),
                reference(modelId),
                reference(modelId),
                reference(modelId)
        );
    }

    private static BlockModelContext createCarpetModel(
            String blockId,
            Map<String, byte[]> assets,
            BiConsumer<String, String> generatedWriter
    ) {
        Identifier modelId = resolveOrGenerate(
                assets,
                blockId,
                generatedWriter,
                modelPath(blockId),
                carpetModel(texture(blockId, assets))
        );
        return BlockModelContext.of(reference(modelId));
    }

    private static BlockModelContext createSlabModels(
            String blockId,
            Map<String, byte[]> assets,
            BiConsumer<String, String> generatedWriter
    ) {
        String texture = texture(blockId, assets);
        Identifier bottomModelId = resolveOrGenerate(
                assets,
                blockId,
                generatedWriter,
                modelPath(blockId),
                slabModel(texture)
        );
        Identifier topModelId = resolveOrGenerate(
                assets,
                blockId + "_top",
                generatedWriter,
                modelPath(blockId + "_top"),
                slabTopModel(texture)
        );
        Identifier fullModelId = resolveOrGenerate(
                assets,
                blockId + "_double",
                generatedWriter,
                modelPath(blockId + "_double"),
                cubeAllModel(blockId, assets)
        );

        String bottomReference = reference(bottomModelId);
        return context(
                bottomReference,
                bottomReference,
                bottomReference,
                bottomReference,
                bottomReference,
                bottomReference,
                reference(topModelId),
                reference(fullModelId),
                bottomReference
        );
    }

    private static BlockModelContext createStairModels(
            String blockId,
            Map<String, byte[]> assets,
            BiConsumer<String, String> generatedWriter
    ) {
        String texture = texture(blockId, assets);
        Identifier straightModelId = resolveOrGenerate(
                assets,
                blockId,
                generatedWriter,
                modelPath(blockId),
                stairModel(texture)
        );
        Identifier innerModelId = resolveOrGenerate(
                assets,
                blockId + "_inner",
                generatedWriter,
                modelPath(blockId + "_inner"),
                stairInnerModel(texture)
        );
        Identifier outerModelId = resolveOrGenerate(
                assets,
                blockId + "_outer",
                generatedWriter,
                modelPath(blockId + "_outer"),
                stairOuterModel(texture)
        );

        String straightReference = reference(straightModelId);
        return context(
                straightReference,
                straightReference,
                reference(innerModelId),
                reference(outerModelId),
                straightReference,
                straightReference,
                straightReference,
                straightReference,
                straightReference
        );
    }

    private static BlockModelContext createFenceModels(
            String blockId,
            Map<String, byte[]> assets,
            BiConsumer<String, String> generatedWriter
    ) {
        String texture = texture(blockId, assets);
        Identifier postModelId = resolveOrGenerate(
                assets,
                blockId + "_post",
                generatedWriter,
                modelPath(blockId + "_post"),
                fencePostModel(texture)
        );
        Identifier sideModelId = resolveOrGenerate(
                assets,
                blockId + "_side",
                generatedWriter,
                modelPath(blockId + "_side"),
                fenceSideModel(texture)
        );
        Identifier inventoryModelId = resolveOrGenerate(
                assets,
                blockId + "_inventory",
                generatedWriter,
                modelPath(blockId + "_inventory"),
                fenceInventoryModel(texture)
        );

        String inventoryReference = reference(inventoryModelId);
        return context(
                inventoryReference,
                inventoryReference,
                inventoryReference,
                inventoryReference,
                reference(postModelId),
                reference(sideModelId),
                inventoryReference,
                inventoryReference,
                inventoryReference
        );
    }

    private static BlockModelContext context(
            String blockModel,
            String horizontalModel,
            String innerModel,
            String outerModel,
            String postModel,
            String sideModel,
            String topModel,
            String fullModel,
            String litModel
    ) {
        return new BlockModelContext(
                blockModel,
                horizontalModel,
                innerModel,
                outerModel,
                postModel,
                sideModel,
                topModel,
                fullModel,
                litModel
        );
    }

    private static Identifier resolveOrGenerate(
            Map<String, byte[]> assets,
            String modelName,
            BiConsumer<String, String> generatedWriter,
            String resourcePath,
            String defaultModelJson
    ) {
        Optional<Identifier> existing = AddonAssets.resolveModelId(
                assets,
                "assets/" + Additions.MOD_ID + "/models/block/",
                modelName
        );
        if (existing.isPresent()) {
            return existing.get();
        }

        if (!AddonAssets.hasResource(assets, resourcePath)) {
            generatedWriter.accept(resourcePath, defaultModelJson);
        }

        return Identifier.fromNamespaceAndPath(Additions.MOD_ID, "block/" + modelName);
    }

    private static String modelPath(String modelName) {
        return "assets/" + Additions.MOD_ID + "/models/block/" + modelName + ".json";
    }

    private static String texture(String blockId, Map<String, byte[]> assets) {
        return Additions.MOD_ID + ":block/" + resolveTextureId(blockId, assets);
    }

    private static String resolveTextureId(String blockId, Map<String, byte[]> assets) {
        if (hasTexture(blockId, assets)) {
            return blockId;
        }

        String baseId = stripVariantSuffix(blockId);
        if (!baseId.equals(blockId) && hasTexture(baseId, assets)) {
            return baseId;
        }

        return blockId;
    }

    private static boolean hasTexture(String blockId, Map<String, byte[]> assets) {
        return AddonAssets.hasResource(assets, textureResourcePath(blockId));
    }

    private static String textureResourcePath(String blockId) {
        return "assets/" + Additions.MOD_ID + "/textures/block/" + blockId + ".png";
    }

    private static String stripVariantSuffix(String blockId) {
        String[] suffixes = {
                "_crafting_table",
                "_furnace",
                "_facing",
                "_stairs",
                "_pillar",
                "_fence",
                "_carpet",
                "_slab"
        };

        for (String suffix : suffixes) {
            if (blockId.endsWith(suffix)) {
                return blockId.substring(0, blockId.length() - suffix.length());
            }
        }

        return blockId;
    }

    private static boolean hasTopTexture(String blockId, Map<String, byte[]> assets) {
        return AddonAssets.hasResource(assets, "assets/" + Additions.MOD_ID + "/textures/block/" + blockId + "_top.png");
    }

    private static boolean hasLitTexture(String blockId, Map<String, byte[]> assets) {
        return AddonAssets.hasResource(assets, "assets/" + Additions.MOD_ID + "/textures/block/" + blockId + "_on.png");
    }

    private static String reference(Identifier modelId) {
        return modelId.getNamespace() + ":" + modelId.getPath();
    }

    private static String cubeAllModel(String blockId, Map<String, byte[]> assets) {
        return cubeAllTextureModel(texture(blockId, assets));
    }

    private static String cubeAllTextureModel(String textureReference) {
        return """
                {
                  "parent": "minecraft:block/cube_all",
                  "textures": {
                    "all": "%s"
                  }
                }
                """.formatted(textureReference);
    }

    private static String pillarModel(String endTexture, String sideTexture) {
        return """
                {
                  "parent": "minecraft:block/cube_column",
                  "textures": {
                    "end": "%s",
                    "side": "%s"
                  }
                }
                """.formatted(endTexture, sideTexture);
    }

    private static String pillarHorizontalModel(String endTexture, String sideTexture) {
        return """
                {
                  "parent": "minecraft:block/cube_column_horizontal",
                  "textures": {
                    "end": "%s",
                    "side": "%s"
                  }
                }
                """.formatted(endTexture, sideTexture);
    }

    private static String carpetModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/carpet",
                  "textures": {
                    "wool": "%s"
                  }
                }
                """.formatted(texture);
    }

    private static String slabModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/slab",
                  "textures": {
                    "bottom": "%s",
                    "side": "%s",
                    "top": "%s"
                  }
                }
                """.formatted(texture, texture, texture);
    }

    private static String slabTopModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/slab_top",
                  "textures": {
                    "bottom": "%s",
                    "side": "%s",
                    "top": "%s"
                  }
                }
                """.formatted(texture, texture, texture);
    }

    private static String stairModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/stairs",
                  "textures": {
                    "bottom": "%s",
                    "side": "%s",
                    "top": "%s"
                  }
                }
                """.formatted(texture, texture, texture);
    }

    private static String stairInnerModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/inner_stairs",
                  "textures": {
                    "bottom": "%s",
                    "side": "%s",
                    "top": "%s"
                  }
                }
                """.formatted(texture, texture, texture);
    }

    private static String stairOuterModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/outer_stairs",
                  "textures": {
                    "bottom": "%s",
                    "side": "%s",
                    "top": "%s"
                  }
                }
                """.formatted(texture, texture, texture);
    }

    private static String fencePostModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/fence_post",
                  "textures": {
                    "texture": "%s"
                  }
                }
                """.formatted(texture);
    }

    private static String fenceSideModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/fence_side",
                  "textures": {
                    "texture": "%s"
                  }
                }
                """.formatted(texture);
    }

    private static String fenceInventoryModel(String texture) {
        return """
                {
                  "parent": "minecraft:block/fence_inventory",
                  "textures": {
                    "texture": "%s"
                  }
                }
                """.formatted(texture);
    }
}
