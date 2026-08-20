package net.zodiuss.addon;

import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class AddonAssets {
    private AddonAssets() {
    }

    public static Map<String, Path> collectPackAssets(AdditionsAddon addon) throws IOException {
        Path assetsRoot = addon.root().resolve("assets");
        if (!Files.isDirectory(assetsRoot)) {
            return Map.of();
        }

        Map<String, Path> assets = new LinkedHashMap<>();
        try (Stream<Path> files = Files.walk(assetsRoot)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                String relative = assetsRoot.relativize(file).toString().replace('\\', '/');
                if (!relative.startsWith(Additions.MOD_ID + "/")) {
                    continue;
                }

                assets.put("assets/" + relative, file);
            }
        }

        return assets;
    }

    public static Optional<Identifier> resolveBlockModelId(Map<String, ?> assets, String blockId) {
        return resolveModelId(assets, "assets/" + Additions.MOD_ID + "/models/block/", blockId);
    }

    public static Optional<Identifier> resolveItemModelId(Map<String, ?> assets, String blockId) {
        return resolveModelId(assets, "assets/" + Additions.MOD_ID + "/models/item/", blockId);
    }

    public static Optional<Identifier> resolveModelId(Map<String, ?> assets, String prefix, String modelName) {
        return resolveModelIdInternal(assets, prefix, modelName);
    }

    private static Optional<Identifier> resolveModelIdInternal(Map<String, ?> assets, String prefix, String modelName) {
        String resourcePath = prefix + modelName + ".json";
        if (!assets.containsKey(resourcePath)) {
            return Optional.empty();
        }

        return Optional.of(modelIdFromFolder(prefix, modelName));
    }

    private static Identifier modelIdFromFolder(String assetPrefix, String modelName) {
        String folder = assetPrefix.substring(("assets/" + Additions.MOD_ID + "/models/").length(), assetPrefix.length() - 1);
        return Identifier.fromNamespaceAndPath(Additions.MOD_ID, folder + "/" + modelName);
    }

    public static boolean hasResource(Map<String, ?> assets, String resourcePath) {
        return assets.containsKey(resourcePath);
    }
}
