package net.zodiuss.addon.block;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class AddonBlockStates {
    private static final String STAIRS_TEMPLATE = loadTemplate("additions/templates/stairs_blockstate.json");
    private static final String FURNACE_TEMPLATE = loadTemplate("additions/templates/furnace_blockstate.json");

    private AddonBlockStates() {
    }

    public static String generate(AdditionsBlockDefinition block, BlockModelContext models) {
        BlockType type = block.type();
        return switch (type) {
            case GENERIC -> block.directional() ? horizontalFacing(models.blockModel()) : simple(models.blockModel());
            case CRAFTING_TABLE, CARPET -> simple(models.blockModel());
            case PILLAR -> pillar(models.blockModel(), models.horizontalModel());
            case HORIZONTAL_FACING -> horizontalFacing(models.blockModel());
            case FURNACE -> furnace(models.blockModel(), models.litModel());
            case SLAB -> slab(models.blockModel(), models.topModel(), models.fullModel());
            case STAIRS -> stairs(models.blockModel(), models.innerModel(), models.outerModel());
            case FENCE -> fence(models.postModel(), models.sideModel());
        };
    }

    public static String simple(String blockModelReference) {
        return """
                {
                  "variants": {
                    "": {
                      "model": "%s"
                    }
                  }
                }
                """.formatted(blockModelReference);
    }

    public static String horizontalFacing(String blockModelReference) {
        return """
                {
                  "variants": {
                    "facing=north": {
                      "model": "%s"
                    },
                    "facing=east": {
                      "model": "%s",
                      "y": 90
                    },
                    "facing=south": {
                      "model": "%s",
                      "y": 180
                    },
                    "facing=west": {
                      "model": "%s",
                      "y": 270
                    }
                  }
                }
                """.formatted(blockModelReference, blockModelReference, blockModelReference, blockModelReference);
    }

    public static String pillar(String blockModelReference, String horizontalModelReference) {
        return """
                {
                  "variants": {
                    "axis=x": {
                      "model": "%s",
                      "x": 90,
                      "y": 90
                    },
                    "axis=y": {
                      "model": "%s"
                    },
                    "axis=z": {
                      "model": "%s",
                      "x": 90
                    }
                  }
                }
                """.formatted(horizontalModelReference, blockModelReference, horizontalModelReference);
    }

    public static String slab(String bottomModelReference, String topModelReference, String fullModelReference) {
        return """
                {
                  "variants": {
                    "type=bottom": {
                      "model": "%s"
                    },
                    "type=double": {
                      "model": "%s"
                    },
                    "type=top": {
                      "model": "%s"
                    }
                  }
                }
                """.formatted(bottomModelReference, fullModelReference, topModelReference);
    }

    public static String furnace(String unlitModelReference, String litModelReference) {
        return FURNACE_TEMPLATE
                .replace("{{UNLIT}}", unlitModelReference)
                .replace("{{LIT}}", litModelReference);
    }

    public static String stairs(String straightModelReference, String innerModelReference, String outerModelReference) {
        return STAIRS_TEMPLATE
                .replace("{{STRAIGHT}}", straightModelReference)
                .replace("{{INNER}}", innerModelReference)
                .replace("{{OUTER}}", outerModelReference);
    }

    public static String fence(String postModelReference, String sideModelReference) {
        return """
                {
                  "multipart": [
                    {
                      "apply": {
                        "model": "%s"
                      }
                    },
                    {
                      "apply": {
                        "model": "%s",
                        "uvlock": true
                      },
                      "when": {
                        "north": "true"
                      }
                    },
                    {
                      "apply": {
                        "model": "%s",
                        "uvlock": true,
                        "y": 90
                      },
                      "when": {
                        "east": "true"
                      }
                    },
                    {
                      "apply": {
                        "model": "%s",
                        "uvlock": true,
                        "y": 180
                      },
                      "when": {
                        "south": "true"
                      }
                    },
                    {
                      "apply": {
                        "model": "%s",
                        "uvlock": true,
                        "y": 270
                      },
                      "when": {
                        "west": "true"
                      }
                    }
                  ]
                }
                """.formatted(postModelReference, sideModelReference, sideModelReference, sideModelReference, sideModelReference);
    }

    private static String loadTemplate(String path) {
        try (InputStream input = AddonBlockStates.class.getClassLoader().getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Missing blockstate template: " + path);
            }

            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load blockstate template: " + path, exception);
        }
    }
}
