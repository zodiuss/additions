package net.zodiuss.addon.block;

import net.zodiuss.Additions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class AdditionsBlockDefinitions {
    private static final String BLOCKS_DIRECTORY = "additions/blocks";

    private AdditionsBlockDefinitions() {
    }

    public static List<AdditionsBlockDefinition> load(Path addonRoot) throws IOException {
        Path blocksDirectory = addonRoot.resolve(BLOCKS_DIRECTORY);
        if (!Files.isDirectory(blocksDirectory)) {
            return List.of();
        }

        List<AdditionsBlockDefinition> blocks = new ArrayList<>();
        Set<String> seenIdentifiers = new HashSet<>();

        try (Stream<Path> files = Files.list(blocksDirectory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList()) {
                try {
                    AdditionsBlockDefinition block = AdditionsBlockDefinition.parse(file);
                    if (!block.identifier().matches("[a-z0-9_]+")) {
                        throw new IOException(
                                "Block identifier '" + block.identifier() + "' must use lowercase letters, numbers, and underscores"
                        );
                    }

                    if (!seenIdentifiers.add(block.identifier())) {
                        throw new IOException("Duplicate block identifier '" + block.identifier() + "' in " + blocksDirectory);
                    }

                    blocks.add(block);
                } catch (IOException exception) {
                    Additions.LOGGER.warn("Failed to load block definition '{}'", file.getFileName(), exception);
                } catch (RuntimeException exception) {
                    Additions.LOGGER.warn("Failed to load block definition '{}'", file.getFileName(), exception);
                }
            }
        }

        return blocks;
    }
}
