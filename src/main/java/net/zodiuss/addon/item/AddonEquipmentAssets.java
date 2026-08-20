package net.zodiuss.addon.item;

import net.zodiuss.Additions;

public final class AddonEquipmentAssets {
    private AddonEquipmentAssets() {
    }

    public static String generateEquipmentJson(String equipmentId) {
        String textureReference = Additions.MOD_ID + ":" + equipmentId;
        return """
                {
                  "layers": {
                    "humanoid": [
                      {
                        "texture": "%s"
                      }
                    ],
                    "humanoid_leggings": [
                      {
                        "texture": "%s"
                      }
                    ]
                  }
                }
                """.formatted(textureReference, textureReference);
    }

    public static String equipmentResourcePath(String equipmentId) {
        return "assets/" + Additions.MOD_ID + "/equipment/" + equipmentId + ".json";
    }
}
