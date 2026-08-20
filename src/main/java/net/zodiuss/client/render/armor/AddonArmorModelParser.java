package net.zodiuss.client.render.armor;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Quadrant;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.zodiuss.Additions;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class AddonArmorModelParser {
    private static final Set<String> METADATA_FIELDS = Set.of(
            "texture_size",
            "texture",
            "format_version",
            "credit",
            "meta",
            "name",
            "ambientocclusion",
            "display",
            "textures",
            "resolution",
            "elements",
            "groups",
            "outliner",
            "space"
    );

    private AddonArmorModelParser() {
    }

    static AddonArmorModelDefinition parse(Reader reader) throws IOException {
        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
        if (json.has("elements")) {
            return parseBlockbench(json);
        }

        return parseSimple(json);
    }

    private static AddonArmorModelDefinition parseSimple(JsonObject json) throws IOException {
        int[] textureSize = readTextureSize(json);
        Optional<Identifier> texture = readTexture(json);

        Map<AddonArmorPart, AddonArmorPartDefinition> parts = new EnumMap<>(AddonArmorPart.class);
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (isMetadataField(entry.getKey())) {
                continue;
            }

            Optional<AddonArmorPart> part = AddonArmorPart.fromId(entry.getKey());
            if (part.isEmpty()) {
                throw new IOException("Unknown armor model part '" + entry.getKey() + "'");
            }

            if (!entry.getValue().isJsonObject()) {
                throw new IOException("Armor model part '" + entry.getKey() + "' must be an object");
            }

            parts.put(part.get(), parsePart(entry.getValue().getAsJsonObject()));
        }

        if (parts.isEmpty()) {
            throw new IOException("Armor model must define at least one part");
        }

        return new AddonArmorModelDefinition(textureSize[0], textureSize[1], texture, parts);
    }

    private static AddonArmorModelDefinition parseBlockbench(JsonObject json) throws IOException {
        int[] textureSize = readTextureSize(json);
        Optional<Identifier> texture = readTexture(json);

        boolean convertAxes = !json.has("space") || !"minecraft".equalsIgnoreCase(json.get("space").getAsString());

        JsonArray elements = requireArray(json, "elements");
        Map<Integer, AddonArmorCubeDefinition> elementCubes = new HashMap<>();
        for (int index = 0; index < elements.size(); index++) {
            if (!elements.get(index).isJsonObject()) {
                throw new IOException("Blockbench element at index " + index + " must be an object");
            }

            elementCubes.put(index, parseCube(elements.get(index).getAsJsonObject()));
        }

        Map<AddonArmorPart, List<AddonArmorCubeDefinition>> partCubes = new EnumMap<>(AddonArmorPart.class);
        if (json.has("outliner")) {
            collectOutlinerCubes(json.get("outliner"), elementCubes, partCubes, convertAxes);
        } else if (json.has("groups")) {
            collectGroupCubes(json.getAsJsonArray("groups"), elementCubes, partCubes, convertAxes);
        } else {
            Additions.LOGGER.warn("Blockbench armor model has no groups/outliner; assigning all elements to body");
            partCubes.put(AddonArmorPart.BODY, convertCubesForPart(elementCubes.values(), AddonArmorPart.BODY, convertAxes));
        }

        if (partCubes.isEmpty()) {
            throw new IOException("Blockbench armor model did not map any elements to armor parts");
        }

        Map<AddonArmorPart, AddonArmorPartDefinition> parts = new EnumMap<>(AddonArmorPart.class);
        for (Map.Entry<AddonArmorPart, List<AddonArmorCubeDefinition>> entry : partCubes.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                parts.put(entry.getKey(), new AddonArmorPartDefinition(entry.getValue()));
            }
        }

        if (parts.isEmpty()) {
            throw new IOException("Blockbench armor model did not define any cubes for armor parts");
        }

        return new AddonArmorModelDefinition(textureSize[0], textureSize[1], texture, parts);
    }

    private static void collectGroupCubes(
            JsonArray groups,
            Map<Integer, AddonArmorCubeDefinition> elementCubes,
            Map<AddonArmorPart, List<AddonArmorCubeDefinition>> partCubes,
            boolean convertAxes
    ) throws IOException {
        for (JsonElement groupElement : groups) {
            if (!groupElement.isJsonObject()) {
                continue;
            }

            collectGroupNode(groupElement.getAsJsonObject(), elementCubes, partCubes, convertAxes);
        }
    }

    private static void collectGroupNode(
            JsonObject group,
            Map<Integer, AddonArmorCubeDefinition> elementCubes,
            Map<AddonArmorPart, List<AddonArmorCubeDefinition>> partCubes,
            boolean convertAxes
    ) throws IOException {
        Optional<AddonArmorPart> part = group.has("name")
                ? mapGroupName(group.get("name").getAsString())
                : Optional.empty();

        if (group.has("name") && part.isEmpty()) {
            Additions.LOGGER.warn(
                    "Unknown Blockbench armor group '{}'; rename it to a vanilla part like head, body, left_arm, right_arm, left_leg, or right_leg",
                    group.get("name").getAsString()
            );
        }

        if (group.has("children")) {
            collectChildren(group.get("children"), part, elementCubes, partCubes, convertAxes);
        }
    }

    private static void collectOutlinerCubes(
            JsonElement outliner,
            Map<Integer, AddonArmorCubeDefinition> elementCubes,
            Map<AddonArmorPart, List<AddonArmorCubeDefinition>> partCubes,
            boolean convertAxes
    ) throws IOException {
        if (outliner.isJsonArray()) {
            collectChildren(outliner.getAsJsonArray(), Optional.empty(), elementCubes, partCubes, convertAxes);
            return;
        }

        if (outliner.isJsonObject()) {
            collectGroupNode(outliner.getAsJsonObject(), elementCubes, partCubes, convertAxes);
        }
    }

    private static void collectChildren(
            JsonElement children,
            Optional<AddonArmorPart> part,
            Map<Integer, AddonArmorCubeDefinition> elementCubes,
            Map<AddonArmorPart, List<AddonArmorCubeDefinition>> partCubes,
            boolean convertAxes
    ) throws IOException {
        if (!children.isJsonArray()) {
            return;
        }

        for (JsonElement child : children.getAsJsonArray()) {
            if (child.isJsonPrimitive() && child.getAsJsonPrimitive().isNumber()) {
                if (part.isEmpty()) {
                    continue;
                }

                int index = child.getAsInt();
                AddonArmorCubeDefinition cube = elementCubes.get(index);
                if (cube == null) {
                    throw new IOException("Blockbench group references unknown element index " + index);
                }

                partCubes.computeIfAbsent(part.get(), ignored -> new ArrayList<>())
                        .add(convertCubeForPart(cube, part.get(), convertAxes));
                continue;
            }

            if (child.isJsonObject()) {
                collectGroupNode(child.getAsJsonObject(), elementCubes, partCubes, convertAxes);
            }
        }
    }

    private static List<AddonArmorCubeDefinition> convertCubesForPart(
            Iterable<AddonArmorCubeDefinition> cubes,
            AddonArmorPart part,
            boolean convertAxes
    ) {
        List<AddonArmorCubeDefinition> converted = new ArrayList<>();
        for (AddonArmorCubeDefinition cube : cubes) {
            converted.add(convertCubeForPart(cube, part, convertAxes));
        }

        return converted;
    }

    private static AddonArmorCubeDefinition convertCubeForPart(
            AddonArmorCubeDefinition cube,
            AddonArmorPart part,
            boolean convertAxes
    ) {
        if (!convertAxes) {
            return cube;
        }

        if (cube.usesPerFaceUv()) {
            return cube.withBlockbenchYOffset(part.blockbenchYOffset());
        }

        return convertBlockbenchAxes(cube, part.blockbenchYOffset());
    }

    private static Optional<AddonArmorPart> mapGroupName(String rawName) {
        String normalized = rawName.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        return switch (normalized) {
            case "torso", "chest" -> Optional.of(AddonArmorPart.BODY);
            case "leftarm", "arm_left" -> Optional.of(AddonArmorPart.LEFT_ARM);
            case "rightarm", "arm_right" -> Optional.of(AddonArmorPart.RIGHT_ARM);
            case "leftleg", "leg_left" -> Optional.of(AddonArmorPart.LEFT_LEG);
            case "rightleg", "leg_right" -> Optional.of(AddonArmorPart.RIGHT_LEG);
            default -> AddonArmorPart.fromId(normalized);
        };
    }

    private static int[] readTextureSize(JsonObject json) throws IOException {
        if (json.has("texture_size")) {
            JsonArray textureSize = requireArray(json, "texture_size", 2);
            return new int[] {textureSize.get(0).getAsInt(), textureSize.get(1).getAsInt()};
        }

        if (json.has("resolution") && json.get("resolution").isJsonObject()) {
            JsonObject resolution = json.getAsJsonObject("resolution");
            int width = resolution.has("width") ? resolution.get("width").getAsInt() : 64;
            int height = resolution.has("height") ? resolution.get("height").getAsInt() : 64;
            return new int[] {width, height};
        }

        return new int[] {64, 64};
    }

    private static Optional<Identifier> readTexture(JsonObject json) throws IOException {
        if (json.has("texture")) {
            return Optional.of(Identifier.parse(requireString(json, "texture")));
        }

        if (!json.has("textures")) {
            return Optional.empty();
        }

        JsonElement textures = json.get("textures");
        if (textures.isJsonPrimitive()) {
            return Optional.of(Identifier.parse(textures.getAsString()));
        }

        if (textures.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : textures.getAsJsonObject().entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    return Optional.of(Identifier.parse(entry.getValue().getAsString()));
                }
            }
        }

        if (textures.isJsonArray()) {
            for (JsonElement texture : textures.getAsJsonArray()) {
                if (!texture.isJsonObject()) {
                    continue;
                }

                JsonObject textureObject = texture.getAsJsonObject();
                if (textureObject.has("name") && textureObject.get("name").getAsString().equals("particle")) {
                    continue;
                }

                if (textureObject.has("path")) {
                    return Optional.of(Identifier.parse(textureObject.get("path").getAsString()));
                }
            }
        }

        return Optional.empty();
    }

    private static boolean isMetadataField(String fieldName) {
        return METADATA_FIELDS.contains(fieldName);
    }

    private static AddonArmorPartDefinition parsePart(JsonObject json) throws IOException {
        if (!json.has("cubes")) {
            throw new IOException("Armor model part is missing required field 'cubes'");
        }

        if (!json.get("cubes").isJsonArray()) {
            throw new IOException("Armor model field 'cubes' must be an array");
        }

        JsonArray cubes = json.getAsJsonArray("cubes");
        if (cubes.isEmpty()) {
            throw new IOException("Armor model field 'cubes' must not be empty");
        }

        List<AddonArmorCubeDefinition> parsedCubes = new ArrayList<>();
        for (JsonElement cubeElement : cubes) {
            if (!cubeElement.isJsonObject()) {
                throw new IOException("Armor model cube entries must be objects");
            }

            parsedCubes.add(parseCube(cubeElement.getAsJsonObject()));
        }

        return new AddonArmorPartDefinition(parsedCubes);
    }

    private static AddonArmorCubeDefinition parseCube(JsonObject json) throws IOException {
        float originX;
        float originY;
        float originZ;
        float sizeX;
        float sizeY;
        float sizeZ;

        if (json.has("from") && json.has("to")) {
            JsonArray from = requireArray(json, "from", 3);
            JsonArray to = requireArray(json, "to", 3);
            float fromX = from.get(0).getAsFloat();
            float fromY = from.get(1).getAsFloat();
            float fromZ = from.get(2).getAsFloat();
            float toX = to.get(0).getAsFloat();
            float toY = to.get(1).getAsFloat();
            float toZ = to.get(2).getAsFloat();
            originX = Math.min(fromX, toX);
            originY = Math.min(fromY, toY);
            originZ = Math.min(fromZ, toZ);
            sizeX = Math.abs(toX - fromX);
            sizeY = Math.abs(toY - fromY);
            sizeZ = Math.abs(toZ - fromZ);
        } else if (json.has("origin") && json.has("size")) {
            JsonArray origin = requireArray(json, "origin", 3);
            JsonArray size = requireArray(json, "size", 3);
            originX = origin.get(0).getAsFloat();
            originY = origin.get(1).getAsFloat();
            originZ = origin.get(2).getAsFloat();
            sizeX = size.get(0).getAsFloat();
            sizeY = size.get(1).getAsFloat();
            sizeZ = size.get(2).getAsFloat();
        } else {
            throw new IOException("Armor model cube must define either 'from'/'to' or 'origin'/'size'");
        }

        Map<Direction, AddonArmorFaceDefinition> faces = parseFaces(json);
        int[] uv = readCubeUv(json);
        boolean mirror = json.has("mirror") && json.get("mirror").getAsBoolean();
        float[] rotation = parseCubeRotation(json, originX + sizeX / 2.0F, originY + sizeY / 2.0F, originZ + sizeZ / 2.0F);

        if (sizeX <= 0.0F || sizeY <= 0.0F || sizeZ <= 0.0F) {
            throw new IOException("Armor model cube size must be positive");
        }

        float maxX = originX + sizeX;
        float maxY = originY + sizeY;
        float maxZ = originZ + sizeZ;
        if (!faces.isEmpty()) {
            return AddonArmorCubeDefinition.perFace(
                    originX, originY, originZ, maxX, maxY, maxZ, faces, mirror, 0.0F,
                    rotation[0], rotation[1], rotation[2], rotation[3], rotation[4], rotation[5]
            );
        }

        return AddonArmorCubeDefinition.boxUv(originX, originY, originZ, maxX, maxY, maxZ, uv[0], uv[1], mirror);
    }

    private static float[] parseCubeRotation(JsonObject json, float defaultOriginX, float defaultOriginY, float defaultOriginZ) throws IOException {
        if (!json.has("rotation")) {
            return new float[] {defaultOriginX, defaultOriginY, defaultOriginZ, 0.0F, 0.0F, 0.0F};
        }
        if (!json.get("rotation").isJsonObject()) {
            throw new IOException("Armor model cube rotation must be an object");
        }

        JsonObject rotation = json.getAsJsonObject("rotation");
        float rotationX = optionalRotationValue(rotation, "x");
        float rotationY = optionalRotationValue(rotation, "y");
        float rotationZ = optionalRotationValue(rotation, "z");
        float originX = defaultOriginX;
        float originY = defaultOriginY;
        float originZ = defaultOriginZ;
        if (rotation.has("origin")) {
            JsonArray origin = requireArray(rotation, "origin", 3);
            originX = origin.get(0).getAsFloat();
            originY = origin.get(1).getAsFloat();
            originZ = origin.get(2).getAsFloat();
        }
        return new float[] {originX, originY, originZ, rotationX, rotationY, rotationZ};
    }

    private static float optionalRotationValue(JsonObject rotation, String axis) throws IOException {
        if (!rotation.has(axis)) {
            return 0.0F;
        }
        JsonElement value = rotation.get(axis);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IOException("Armor model cube rotation field '" + axis + "' must be a number");
        }
        return value.getAsFloat();
    }

    private static Map<Direction, AddonArmorFaceDefinition> parseFaces(JsonObject json) throws IOException {
        if (!json.has("faces") || !json.get("faces").isJsonObject()) {
            return Map.of();
        }

        Map<Direction, AddonArmorFaceDefinition> faces = new EnumMap<>(Direction.class);
        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("faces").entrySet()) {
            Direction direction = Direction.byName(entry.getKey());
            if (direction == null) {
                throw new IOException("Unknown cube face direction '" + entry.getKey() + "'");
            }

            if (!entry.getValue().isJsonObject()) {
                throw new IOException("Cube face '" + entry.getKey() + "' must be an object");
            }

            JsonObject faceObject = entry.getValue().getAsJsonObject();
            if (!faceObject.has("uv") || !faceObject.get("uv").isJsonArray()) {
                continue;
            }

            JsonArray uv = faceObject.getAsJsonArray("uv");
            if (uv.size() != 4) {
                throw new IOException("Cube face '" + entry.getKey() + "' must contain exactly 4 uv values");
            }

            int rotation = faceObject.has("rotation") ? GsonHelper.getAsInt(faceObject, "rotation", 0) : 0;
            faces.put(
                    direction,
                    new AddonArmorFaceDefinition(
                            GsonHelper.convertToFloat(uv.get(0), "minU"),
                            GsonHelper.convertToFloat(uv.get(1), "minV"),
                            GsonHelper.convertToFloat(uv.get(2), "maxU"),
                            GsonHelper.convertToFloat(uv.get(3), "maxV"),
                            Quadrant.parseJson(rotation)
                    )
            );
        }

        return faces;
    }

    /**
     * Blockbench's viewport is Y-up with Z toward the camera, while Minecraft humanoid
     * models use Y-down with +Z as the entity front. Flipping Y and Z aligns orientation;
     * each bone then gets a small Y anchor offset to match vanilla part space.
     */
    private static AddonArmorCubeDefinition convertBlockbenchAxes(AddonArmorCubeDefinition cube, float yOffset) {
        float originX = cube.minX();
        float originY = cube.minY();
        float originZ = cube.minZ();
        float maxX = cube.maxX();
        float maxY = cube.maxY();
        float maxZ = cube.maxZ();

        float minTransformedX = Float.POSITIVE_INFINITY;
        float minTransformedY = Float.POSITIVE_INFINITY;
        float minTransformedZ = Float.POSITIVE_INFINITY;
        float maxTransformedX = Float.NEGATIVE_INFINITY;
        float maxTransformedY = Float.NEGATIVE_INFINITY;
        float maxTransformedZ = Float.NEGATIVE_INFINITY;

        for (float x : new float[] {originX, maxX}) {
            for (float y : new float[] {originY, maxY}) {
                for (float z : new float[] {originZ, maxZ}) {
                    float transformedX = x;
                    float transformedY = -y + yOffset;
                    float transformedZ = -z;
                    minTransformedX = Math.min(minTransformedX, transformedX);
                    minTransformedY = Math.min(minTransformedY, transformedY);
                    minTransformedZ = Math.min(minTransformedZ, transformedZ);
                    maxTransformedX = Math.max(maxTransformedX, transformedX);
                    maxTransformedY = Math.max(maxTransformedY, transformedY);
                    maxTransformedZ = Math.max(maxTransformedZ, transformedZ);
                }
            }
        }

        return AddonArmorCubeDefinition.boxUv(
                minTransformedX,
                minTransformedY,
                minTransformedZ,
                maxTransformedX,
                maxTransformedY,
                maxTransformedZ,
                cube.boxUvX(),
                cube.boxUvY(),
                cube.mirror()
        );
    }

    private static int[] readCubeUv(JsonObject json) {
        if (json.has("uv")) {
            JsonElement uvElement = json.get("uv");
            if (uvElement.isJsonArray() && uvElement.getAsJsonArray().size() >= 2) {
                JsonArray uv = uvElement.getAsJsonArray();
                return new int[] {uv.get(0).getAsInt(), uv.get(1).getAsInt()};
            }
        }

        if (json.has("faces") && json.get("faces").isJsonObject()) {
            JsonObject faces = json.getAsJsonObject("faces");
            for (String faceName : new String[] {"north", "up", "south", "east", "west", "down"}) {
                if (!faces.has(faceName) || !faces.get(faceName).isJsonObject()) {
                    continue;
                }

                JsonObject face = faces.getAsJsonObject(faceName);
                if (!face.has("uv") || !face.get("uv").isJsonArray()) {
                    continue;
                }

                JsonArray uv = face.getAsJsonArray("uv");
                if (uv.size() < 4) {
                    continue;
                }

                int uvX = Math.min(uv.get(0).getAsInt(), uv.get(2).getAsInt());
                int uvY = Math.min(uv.get(1).getAsInt(), uv.get(3).getAsInt());
                return new int[] {uvX, uvY};
            }
        }

        return new int[] {0, 0};
    }

    static String itemIdFromModelPath(String modelPath) {
        String prefix = "models/armor/";
        if (!modelPath.startsWith(prefix)) {
            return "";
        }

        String remainder = modelPath.substring(prefix.length());
        if (remainder.endsWith(".json")) {
            remainder = remainder.substring(0, remainder.length() - ".json".length());
        }

        return remainder;
    }

    static Identifier modelIdForItem(String itemId) {
        return Identifier.fromNamespaceAndPath(Additions.MOD_ID, "models/armor/" + itemId + ".json");
    }

    private static String requireString(JsonObject json, String field) throws IOException {
        if (!json.has(field)) {
            throw new IOException("Armor model is missing required field '" + field + "'");
        }

        if (!json.get(field).isJsonPrimitive()) {
            throw new IOException("Armor model field '" + field + "' must be a string");
        }

        String value = json.get(field).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Armor model field '" + field + "' must not be empty");
        }

        return value;
    }

    private static JsonArray requireArray(JsonObject json, String field) throws IOException {
        if (!json.has(field)) {
            throw new IOException("Armor model is missing required field '" + field + "'");
        }

        if (!json.get(field).isJsonArray()) {
            throw new IOException("Armor model field '" + field + "' must be an array");
        }

        return json.getAsJsonArray(field);
    }

    private static JsonArray requireArray(JsonObject json, String field, int expectedLength) throws IOException {
        JsonArray array = requireArray(json, field);
        if (array.size() != expectedLength) {
            throw new IOException(
                    "Armor model field '%s' must contain exactly %d values".formatted(field, expectedLength)
            );
        }

        return array;
    }
}
