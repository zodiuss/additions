package net.zodiuss.addon.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.zodiuss.Additions;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class AdditionsActionDefinitions {
    private static final String ACTIONS_DIRECTORY = "additions/actions";

    private AdditionsActionDefinitions() {
    }

    public static List<AdditionsActionDefinition> load(Path addonRoot) throws IOException {
        Path actionsDirectory = addonRoot.resolve(ACTIONS_DIRECTORY);
        if (!Files.isDirectory(actionsDirectory)) {
            return List.of();
        }

        List<AdditionsActionDefinition> actions = new ArrayList<>();
        Set<String> seenNames = new HashSet<>();

        try (Stream<Path> files = Files.list(actionsDirectory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList()) {
                try {
                    AdditionsActionDefinition action = parse(file);
                    if (!action.name().matches("[a-z0-9_]+")) {
                        throw new IOException(
                                "Action identifier '" + action.name() + "' must use lowercase letters, numbers, and underscores"
                        );
                    }

                    if (!seenNames.add(action.name())) {
                        throw new IOException("Duplicate action identifier '" + action.name() + "' in " + actionsDirectory);
                    }

                    actions.add(action);
                } catch (IOException exception) {
                    Additions.LOGGER.warn("Failed to load action definition '{}'", file.getFileName(), exception);
                } catch (RuntimeException exception) {
                    Additions.LOGGER.warn("Failed to load action definition '{}'", file.getFileName(), exception);
                }
            }
        }

        return actions;
    }

    private static AdditionsActionDefinition parse(Path file) throws IOException {
        String fileName = file.getFileName().toString();
        String name = fileName.substring(0, fileName.length() - ".json".length());
        if (name.isEmpty()) {
            throw new IOException("Action definition file must have a name");
        }

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject() && !root.isJsonArray()) {
                throw new IOException("Action definition must be a JSON object or array");
            }

            return new AdditionsActionDefinition(name, root);
        }
    }
}
