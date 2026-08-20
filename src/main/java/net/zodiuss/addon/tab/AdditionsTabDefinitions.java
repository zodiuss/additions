package net.zodiuss.addon.tab;

import net.zodiuss.Additions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class AdditionsTabDefinitions {
    private static final String TABS_DIRECTORY = "additions/tabs";

    private AdditionsTabDefinitions() {
    }

    public static List<AdditionsTabDefinition> load(Path addonRoot) throws IOException {
        Path tabsDirectory = addonRoot.resolve(TABS_DIRECTORY);
        if (!Files.isDirectory(tabsDirectory)) {
            return List.of();
        }

        List<AdditionsTabDefinition> tabs = new ArrayList<>();
        Set<String> seenIdentifiers = new HashSet<>();

        try (Stream<Path> files = Files.list(tabsDirectory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList()) {
                try {
                    AdditionsTabDefinition tab = AdditionsTabDefinition.parse(file);
                    if (!tab.identifier().matches("[a-z0-9_]+")) {
                        throw new IOException(
                                "Tab identifier '" + tab.identifier() + "' must use lowercase letters, numbers, and underscores"
                        );
                    }

                    if (!seenIdentifiers.add(tab.identifier())) {
                        throw new IOException("Duplicate tab identifier '" + tab.identifier() + "' in " + tabsDirectory);
                    }

                    tabs.add(tab);
                } catch (IOException exception) {
                    Additions.LOGGER.warn("Failed to load tab definition '{}'", file.getFileName(), exception);
                } catch (RuntimeException exception) {
                    Additions.LOGGER.warn("Failed to load tab definition '{}'", file.getFileName(), exception);
                }
            }
        }

        return tabs;
    }
}
