package net.zodiuss.addon.action.structure;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.zodiuss.Additions;
import net.zodiuss.addon.AdditionsAddon;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class AddonStructureRegistry {
    private static final String STRUCTURES_FOLDER = "additions/structures";

    private static Map<String, StructureTemplate> templates = Map.of();

    private AddonStructureRegistry() {
    }

    public static void loadAddon(AdditionsAddon addon) {
        Path structuresDir = addon.root().resolve(STRUCTURES_FOLDER);
        if (!Files.isDirectory(structuresDir)) {
            return;
        }

        HolderGetter<Block> blockLookup = BuiltInRegistries.BLOCK;
        Map<String, StructureTemplate> loaded = new HashMap<>(templates);

        try (Stream<Path> entries = Files.walk(structuresDir)) {
            for (Path file : entries.filter(path -> Files.isRegularFile(path) && path.toString().endsWith(".nbt")).toList()) {
                String filename = structuresDir.relativize(file).toString().replace('\\', '/');
                try (InputStream stream = Files.newInputStream(file)) {
                    StructureTemplate template = new StructureTemplate();
                    template.load(blockLookup, NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap()));
                    loaded.put(filename, template);
                } catch (IOException exception) {
                    Additions.LOGGER.warn("Failed to load structure NBT {} from addon {}", file, addon.config().identifier(), exception);
                }
            }
        } catch (IOException exception) {
            Additions.LOGGER.warn("Failed to scan structures directory {} for addon {}", structuresDir, addon.config().identifier(), exception);
        }

        templates = Map.copyOf(loaded);
        Additions.LOGGER.info("Loaded {} structure template(s) after addon '{}'", templates.size(), addon.config().identifier());
    }

    public static void clear() {
        templates = Map.of();
    }

    public static boolean isEmpty() {
        return templates.isEmpty();
    }

    public static Optional<StructureTemplate> find(String file) {
        return Optional.ofNullable(templates.get(normalizeFile(file)));
    }

    public static String normalizeFile(String file) {
        file = file.trim();
        if (file.contains(":")) {
            file = file.substring(file.lastIndexOf(':') + 1);
        }
        if (!file.endsWith(".nbt")) {
            file = file + ".nbt";
        }
        return file;
    }
}
