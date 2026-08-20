package net.zodiuss.addon.action.structure;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.NopProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.zodiuss.Additions;
import net.zodiuss.addon.action.runtime.ActionAnchor;
import net.zodiuss.addon.action.runtime.ActionContext;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AddonStructurePlacer {
    private static final Pattern PLAYER_DIRECTION_ROTATION = Pattern.compile("(?i)^#?pDirect\\s*([+-]\\s*\\d+)?$");

    private AddonStructurePlacer() {
    }

    public static void place(JsonObject structure, ActionContext context) {
        String structureId = stringValue(structure, "type");
        if (structureId.isEmpty()) {
            structureId = stringValue(structure, "id");
        }
        if (structureId.isEmpty()) {
            Additions.LOGGER.warn("Action {} has a structure action without an 'id' or 'type' at {}", context.actionId(), context.path());
            return;
        }
        String file = AddonStructureRegistry.normalizeFile(structureId);

        if (AddonStructureRegistry.find(file).isEmpty()) {
            Additions.LOGGER.warn("Action {} could not find structure file '{}' at {}", context.actionId(), file, context.path());
            return;
        }

        StructureTemplate template = AddonStructureRegistry.find(file).orElseThrow();
        Optional<BlockPos> anchorPos = ActionAnchor.resolveOptional(structure, context);
        if (anchorPos.isEmpty()) {
            return;
        }

        BlockPos worldCenter = anchorPos.get().offset(
                getInt(structure, "x", 0),
                getInt(structure, "y", 0),
                getInt(structure, "z", 0)
        );

        int rotation = resolveRotation(structure, context.player());
        BlockPos centerOffset = resolveCenterOffset(structure, template);
        String blockMode = structure.has("blockMode") ? structure.get("blockMode").getAsString() : "replace";

        if ("replace".equals(blockMode)) {
            clearStructureArea(context.level(), worldCenter, template.getSize(), centerOffset, rotation);
        }

        placeNbtStructure(context.level(), template, worldCenter, centerOffset, rotation, blockMode, context.random());

        if (structure.has("overlay")) {
            String overlayFile = AddonStructureRegistry.normalizeFile(structure.get("overlay").getAsString());
            AddonStructureRegistry.find(overlayFile).ifPresentOrElse(
                    overlay -> placeNbtStructure(context.level(), overlay, worldCenter, centerOffset, rotation, "overlay", context.random()),
                    () -> Additions.LOGGER.warn("Action {} could not find overlay structure '{}' for '{}'", context.actionId(), overlayFile, file)
            );
        }
    }

    private static String stringValue(JsonObject object, String key) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            return "";
        }
        return object.get(key).getAsString().trim();
    }

    private static void placeNbtStructure(
            net.minecraft.server.level.ServerLevel level,
            StructureTemplate template,
            BlockPos worldCenter,
            BlockPos centerOffset,
            int rotation,
            String blockMode,
            RandomSource random
    ) {
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(Rotation.values()[Math.floorMod(rotation, 4)])
                .setRotationPivot(centerOffset)
                .setIgnoreEntities(false)
                .addProcessor(new BlockModeProcessor(blockMode));

        BlockPos cornerPos = worldCenter.subtract(centerOffset);
        boolean placed = template.placeInWorld(level, cornerPos, cornerPos, settings, random, 3);
        if (!placed) {
            Additions.LOGGER.warn("Failed to place structure template at {}", cornerPos);
        }
    }

    private static void clearStructureArea(
            net.minecraft.server.level.ServerLevel level,
            BlockPos worldCenter,
            Vec3i size,
            BlockPos centerOffset,
            int rotation
    ) {
        BlockPos min = templateLocalToWorld(BlockPos.ZERO, centerOffset, worldCenter, rotation);
        BlockPos max = templateLocalToWorld(new BlockPos(size.getX() - 1, size.getY() - 1, size.getZ() - 1), centerOffset, worldCenter, rotation);

        int minX = Math.min(min.getX(), max.getX());
        int minY = Math.min(min.getY(), max.getY());
        int minZ = Math.min(min.getZ(), max.getZ());
        int maxX = Math.max(min.getX(), max.getX());
        int maxY = Math.max(min.getY(), max.getY());
        int maxZ = Math.max(min.getZ(), max.getZ());

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static BlockPos resolveCenterOffset(JsonObject structure, StructureTemplate template) {
        Vec3i size = template.getSize();
        int centerX = size.getX() / 2;
        int centerY = 0;
        int centerZ = size.getZ() / 2;

        if (structure.has("centerOffset")) {
            String[] parts = structure.get("centerOffset").getAsString().split(",");
            if (parts.length > 0) {
                centerX = (int) Math.floor(Double.parseDouble(parts[0].trim()));
            }
            if (parts.length > 1) {
                centerY = (int) Math.floor(Double.parseDouble(parts[1].trim()));
            }
            if (parts.length > 2) {
                centerZ = (int) Math.floor(Double.parseDouble(parts[2].trim()));
            }
        }

        if (structure.has("centerX")) {
            centerX = structure.get("centerX").getAsInt();
        }
        if (structure.has("centerY")) {
            centerY = structure.get("centerY").getAsInt();
        }
        if (structure.has("centerZ")) {
            centerZ = structure.get("centerZ").getAsInt();
        }

        return new BlockPos(centerX, centerY, centerZ);
    }

    private static int resolveRotation(JsonObject structure, @Nullable Player player) {
        if (!structure.has("rotation")) {
            return 0;
        }

        String rotationValue = structure.get("rotation").getAsString().trim();
        Matcher playerDirectionRotation = PLAYER_DIRECTION_ROTATION.matcher(rotationValue);
        if (playerDirectionRotation.matches()) {
            String adjustment = playerDirectionRotation.group(1);
            int quarterTurns = adjustment == null ? 0 : Integer.parseInt(adjustment.replaceAll("\\s", ""));
            return Math.floorMod(playerDirection(player) + quarterTurns, 4);
        }

        try {
            return Math.floorMod((int) Math.round(Double.parseDouble(rotationValue)), 4);
        } catch (NumberFormatException exception) {
            Additions.LOGGER.warn("Invalid structure rotation '{}'", rotationValue);
            return 0;
        }
    }

    private static int playerDirection(@Nullable Player player) {
        if (player == null) {
            return 0;
        }
        int rotation = (int) Math.round((player.getYRot() + 180.0) / 90.0) % 4;
        return rotation < 0 ? rotation + 4 : rotation;
    }

    private static BlockPos templateLocalToWorld(BlockPos localPos, BlockPos centerOffset, BlockPos worldCenter, int rotation) {
        double px = (worldCenter.getX() + localPos.getX()) - centerOffset.getX();
        double py = (worldCenter.getY() + localPos.getY()) - centerOffset.getY();
        double pz = (worldCenter.getZ() + localPos.getZ()) - centerOffset.getZ();

        double posX = px - worldCenter.getX();
        double posY = py - worldCenter.getY();
        double posZ = worldCenter.getZ() - pz;

        int modRotation = Math.floorMod(rotation, 4);
        for (int index = 0; index < modRotation; index++) {
            double oldX = posX;
            posX = posZ;
            posZ = -oldX;
        }

        return new BlockPos(
                (int) Math.floor(posX + worldCenter.getX()),
                (int) Math.floor(posY + worldCenter.getY()),
                (int) Math.floor(worldCenter.getZ() - posZ)
        );
    }

    private static @Nullable String withBlockMode(String mode, String blockId) {
        return switch (mode) {
            case "air" -> blockId.equals("minecraft:air") ? null : "minecraft:air";
            case "overlay" -> blockId.equals("minecraft:air") ? null : blockId;
            case "replace" -> blockId;
            default -> {
                Additions.LOGGER.warn("Invalid structure block mode '{}'", mode);
                yield null;
            }
        };
    }

    private static int getInt(JsonObject object, String key, int fallback) {
        if (!object.has(key)) {
            return fallback;
        }
        return object.get(key).getAsInt();
    }

    private static final class BlockModeProcessor implements StructureProcessor {
        private final String blockMode;

        private BlockModeProcessor(String blockMode) {
            this.blockMode = blockMode;
        }

        @Override
        public StructureTemplate.@Nullable StructureBlockInfo processBlock(
                LevelReader level,
                BlockPos targetPosition,
                BlockPos referencePos,
                BlockPos templateRelativePos,
                StructureTemplate.StructureBlockInfo processedBlockInfo,
                StructurePlaceSettings settings
        ) {
            Identifier blockId = BuiltInRegistries.BLOCK.getKey(processedBlockInfo.state().getBlock());
            String blockIdWithMode = withBlockMode(blockMode, blockId.toString());
            if (blockIdWithMode == null) {
                return new StructureTemplate.StructureBlockInfo(
                        processedBlockInfo.pos(),
                        level.getBlockState(processedBlockInfo.pos()),
                        processedBlockInfo.nbt()
                );
            }
            if (blockIdWithMode.equals(blockId.toString())) {
                return processedBlockInfo;
            }

            Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(blockIdWithMode));
            if (block == null) {
                return processedBlockInfo;
            }

            BlockState newState = block.defaultBlockState();
            if (newState == processedBlockInfo.state()) {
                return processedBlockInfo;
            }

            return new StructureTemplate.StructureBlockInfo(processedBlockInfo.pos(), newState, processedBlockInfo.nbt());
        }

        @Override
        public MapCodec<? extends StructureProcessor> codec() {
            return NopProcessor.MAP_CODEC;
        }
    }
}
