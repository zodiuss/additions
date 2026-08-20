package net.zodiuss.addon.recipe;

import net.zodiuss.Additions;

import java.util.Map;
import java.util.stream.Collectors;

public final class AddonRecipes {
    private AddonRecipes() {
    }

    public static String toResourcePath(String identifier) {
        return "data/" + Additions.MOD_ID + "/recipe/" + identifier + ".json";
    }

    public static String toVanillaJson(AdditionsRecipeDefinition recipe) {
        String pattern = recipe.pattern().stream()
                .map(line -> "    \"" + escape(line) + "\"")
                .collect(Collectors.joining(",\n"));

        StringBuilder key = new StringBuilder();
        boolean first = true;
        for (Map.Entry<Character, String> entry : recipe.palette().entrySet()) {
            if (!isUsed(recipe, entry.getKey())) {
                continue;
            }

            if (!first) {
                key.append(",\n");
            }
            first = false;
            key.append("    \"").append(entry.getKey()).append("\": \"").append(escape(entry.getValue())).append('"');
        }

        String result;
        if (recipe.resultCount() == 1) {
            result = "\"" + escape(recipe.resultId()) + "\"";
        } else {
            result = """
                    {
                        "id": "%s",
                        "count": %d
                      }""".formatted(escape(recipe.resultId()), recipe.resultCount());
        }

        return """
                {
                  "type": "minecraft:crafting_shaped",
                  "category": "%s",
                  "key": {
                %s
                  },
                  "pattern": [
                %s
                  ],
                  "result": %s
                }
                """.formatted(escape(recipe.category()), key, pattern, result);
    }

    private static boolean isUsed(AdditionsRecipeDefinition recipe, char symbol) {
        for (String line : recipe.pattern()) {
            if (line.indexOf(symbol) >= 0) {
                return true;
            }
        }

        return false;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
