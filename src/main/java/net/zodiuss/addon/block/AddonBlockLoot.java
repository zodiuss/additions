package net.zodiuss.addon.block;

import net.zodiuss.Additions;

public final class AddonBlockLoot {
    private AddonBlockLoot() {
    }

    public static String toResourcePath(String blockIdentifier) {
        return "data/" + Additions.MOD_ID + "/loot_table/blocks/" + blockIdentifier + ".json";
    }

    public static String toVanillaJson(String blockIdentifier, BlockLootDefinition loot) {
        if (loot.entries().isEmpty()) {
            return """
                    {
                      "type": "minecraft:block",
                      "pools": []
                    }
                    """;
        }

        StringBuilder pools = new StringBuilder();
        for (int index = 0; index < loot.entries().size(); index++) {
            if (index > 0) {
                pools.append(",\n");
            }
            pools.append(poolJson(blockIdentifier, loot.entries().get(index)));
        }

        return """
                {
                  "type": "minecraft:block",
                  "pools": [
                %s
                  ]
                }
                """.formatted(pools);
    }

    private static String poolJson(String blockIdentifier, BlockLootDefinition.BlockLootEntry entry) {
        String itemId = entry.resolvedItemId(blockIdentifier);
        StringBuilder entryBody = new StringBuilder();
        entryBody.append("          \"type\": \"minecraft:item\",\n");
        entryBody.append("          \"name\": \"").append(escape(itemId)).append('"');

        if (entry.minCount() != 1 || entry.maxCount() != 1) {
            entryBody.append(",\n          \"functions\": [\n");
            entryBody.append("            {\n");
            entryBody.append("              \"function\": \"minecraft:set_count\",\n");
            if (entry.minCount() == entry.maxCount()) {
                entryBody.append("              \"count\": ").append(entry.minCount()).append('\n');
            } else {
                entryBody.append("              \"count\": {\n");
                entryBody.append("                \"type\": \"minecraft:uniform\",\n");
                entryBody.append("                \"min\": ").append(entry.minCount()).append(",\n");
                entryBody.append("                \"max\": ").append(entry.maxCount()).append('\n');
                entryBody.append("              }\n");
            }
            entryBody.append("            }\n");
            entryBody.append("          ]");
        }

        StringBuilder conditions = new StringBuilder();
        conditions.append("        {\n");
        conditions.append("          \"condition\": \"minecraft:survives_explosion\"\n");
        conditions.append("        }");
        if (entry.chance() < 1.0F) {
            conditions.append(",\n");
            conditions.append("        {\n");
            conditions.append("          \"condition\": \"minecraft:random_chance\",\n");
            conditions.append("          \"chance\": ").append(entry.chance()).append('\n');
            conditions.append("        }");
        }

        return """
                    {
                      "rolls": 1.0,
                      "bonus_rolls": 0.0,
                      "entries": [
                        {
                %s
                        }
                      ],
                      "conditions": [
                %s
                      ]
                    }""".formatted(entryBody, conditions);
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
