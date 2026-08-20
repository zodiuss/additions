package net.zodiuss.addon.block;

import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.AdditionsAddon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AddonBlockTags {
    private AddonBlockTags() {
    }

    public static Map<Identifier, List<Identifier>> collectBlockTags(AdditionsAddon addon) {
        Map<Identifier, List<Identifier>> tags = new LinkedHashMap<>();

        for (AdditionsBlockDefinition block : addon.blocks()) {
            Identifier blockId = Identifier.fromNamespaceAndPath(Additions.MOD_ID, block.identifier());
            for (String tag : implicitTags(block)) {
                tags.computeIfAbsent(Identifier.parse(tag), ignored -> new ArrayList<>()).add(blockId);
            }
        }

        return tags;
    }

    private static List<String> implicitTags(AdditionsBlockDefinition block) {
        List<String> tags = new ArrayList<>(block.tags());
        if (block.type() == BlockType.FENCE && !tags.contains("minecraft:fences")) {
            tags.add("minecraft:fences");
        }

        return tags;
    }

    public static String toResourcePath(Identifier tagId) {
        return "data/" + tagId.getNamespace() + "/tags/block/" + tagId.getPath() + ".json";
    }

    public static String toTagJson(List<Identifier> blockIds) {
        StringBuilder values = new StringBuilder();
        for (int index = 0; index < blockIds.size(); index++) {
            if (index > 0) {
                values.append(",\n");
            }
            values.append("    \"").append(blockIds.get(index)).append('"');
        }

        return """
                {
                  "values": [
                %s
                  ]
                }
                """.formatted(values);
    }
}
