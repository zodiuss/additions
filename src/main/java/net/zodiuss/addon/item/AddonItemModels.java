package net.zodiuss.addon.item;

import net.zodiuss.Additions;

import java.util.Locale;

public final class AddonItemModels {
    private AddonItemModels() {
    }

    public static String generateModel(AdditionsItemDefinition item) {
        String textureReference = textureReference(item.identifier());
        if (item.grip() == ItemGrip.BOW) {
            return generateBowModel(textureReference);
        }

        return """
                {
                  "parent": "%s",
                  "textures": {
                    "layer0": "%s"
                  }
                }
                """.formatted(item.grip().modelParent(), textureReference);
    }

    public static String generateBowModel(String textureReference) {
        return """
                {
                  "parent": "minecraft:item/bow",
                  "textures": {
                    "layer0": "%s"
                  }
                }
                """.formatted(textureReference);
    }

    public static String generateBowItemDefinition(String identifier, int drawTime) {
        String modelPrefix = Additions.MOD_ID + ":item/" + identifier;
        String scale = formatDrawScale(drawTime);
        return """
                {
                  "model": {
                    "type": "minecraft:condition",
                    "property": "minecraft:using_item",
                    "on_false": {
                      "type": "minecraft:model",
                      "model": "%s"
                    },
                    "on_true": {
                      "type": "minecraft:range_dispatch",
                      "property": "minecraft:use_duration",
                      "scale": %s,
                      "fallback": {
                        "type": "minecraft:model",
                        "model": "%s_pulling_0"
                      },
                      "entries": [
                        {
                          "threshold": 0.65,
                          "model": {
                            "type": "minecraft:model",
                            "model": "%s_pulling_1"
                          }
                        },
                        {
                          "threshold": 0.9,
                          "model": {
                            "type": "minecraft:model",
                            "model": "%s_pulling_2"
                          }
                        }
                      ]
                    }
                  }
                }
                """.formatted(modelPrefix, scale, modelPrefix, modelPrefix, modelPrefix);
    }

    public static int resolveDrawTime(AdditionsItemDefinition item) {
        if (item.type() == ItemType.LAUNCHER && item.projectile() != null) {
            return item.projectile().drawTime();
        }

        return ProjectileDefinition.DEFAULT_DRAW_TIME;
    }

    private static String formatDrawScale(int drawTime) {
        return String.format(Locale.ROOT, "%.6f", 1.0F / drawTime);
    }

    public static String generateBowPullingModel(int stage, String textureReference) {
        return """
                {
                  "parent": "minecraft:item/bow_pulling_%d",
                  "textures": {
                    "layer0": "%s"
                  }
                }
                """.formatted(stage, textureReference);
    }

    public static String generateCustomBowPullingModel(String identifier) {
        return """
                {
                  "parent": "%s:item/%s"
                }
                """.formatted(Additions.MOD_ID, identifier);
    }

    public static String textureReference(String identifier) {
        return Additions.MOD_ID + ":item/" + identifier;
    }
}
