package net.zodiuss.addon.item;

import net.zodiuss.Additions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class AdditionsItemDefinitions {
    private static final String ITEMS_DIRECTORY = "additions/items";

    private AdditionsItemDefinitions() {
    }

    public static List<AdditionsItemDefinition> load(Path addonRoot, Set<String> availableActions) throws IOException {
        Path itemsDirectory = addonRoot.resolve(ITEMS_DIRECTORY);
        if (!Files.isDirectory(itemsDirectory)) {
            return List.of();
        }

        List<AdditionsItemDefinition> items = new ArrayList<>();
        Set<String> seenIdentifiers = new HashSet<>();

        try (Stream<Path> files = Files.list(itemsDirectory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList()) {
                try {
                    AdditionsItemDefinition item = AdditionsItemDefinition.parse(file, availableActions);
                    if (!item.identifier().matches("[a-z0-9_]+")) {
                        throw new IOException(
                                "Item identifier '" + item.identifier() + "' must use lowercase letters, numbers, and underscores"
                        );
                    }

                    if (!seenIdentifiers.add(item.identifier())) {
                        throw new IOException("Duplicate item identifier '" + item.identifier() + "' in " + itemsDirectory);
                    }

                    items.add(item);
                } catch (IOException exception) {
                    Additions.LOGGER.warn("Failed to load item definition '{}'", file.getFileName(), exception);
                } catch (RuntimeException exception) {
                    Additions.LOGGER.warn("Failed to load item definition '{}'", file.getFileName(), exception);
                }
            }
        }

        return items;
    }
}
