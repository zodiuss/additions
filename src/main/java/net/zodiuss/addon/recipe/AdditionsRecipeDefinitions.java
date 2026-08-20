package net.zodiuss.addon.recipe;

import net.zodiuss.Additions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class AdditionsRecipeDefinitions {
    private static final String RECIPES_DIRECTORY = "additions/recipes";

    private AdditionsRecipeDefinitions() {
    }

    public static List<AdditionsRecipeDefinition> load(Path addonRoot) throws IOException {
        Path recipesDirectory = addonRoot.resolve(RECIPES_DIRECTORY);
        if (!Files.isDirectory(recipesDirectory)) {
            return List.of();
        }

        List<AdditionsRecipeDefinition> recipes = new ArrayList<>();
        Set<String> seenNames = new HashSet<>();

        try (Stream<Path> files = Files.list(recipesDirectory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList()) {
                try {
                    AdditionsRecipeDefinition recipe = AdditionsRecipeDefinition.parse(file);
                    if (!seenNames.add(recipe.identifier())) {
                        throw new IOException("Duplicate recipe identifier '" + recipe.identifier() + "' in " + recipesDirectory);
                    }

                    recipes.add(recipe);
                } catch (IOException exception) {
                    Additions.LOGGER.warn("Failed to load recipe definition '{}'", file.getFileName(), exception);
                } catch (RuntimeException exception) {
                    Additions.LOGGER.warn("Failed to load recipe definition '{}'", file.getFileName(), exception);
                }
            }
        }

        return recipes;
    }
}
