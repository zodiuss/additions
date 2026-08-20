package net.zodiuss.addon.action.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.zodiuss.Additions;
import net.zodiuss.addon.action.structure.AddonStructurePlacer;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ActionExecutor {
    private ActionExecutor() {
    }

    private static final Pattern RANDOM_PATTERN = Pattern.compile("#(?:random|rand)\\(\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\)");
    private static final RandomEnchantment[] RANDOM_ENCHANTMENTS = {
            new RandomEnchantment("minecraft:aqua_affinity", 1),
            new RandomEnchantment("minecraft:bane_of_arthropods", 5),
            new RandomEnchantment("minecraft:binding_curse", 1),
            new RandomEnchantment("minecraft:blast_protection", 4),
            new RandomEnchantment("minecraft:breach", 4),
            new RandomEnchantment("minecraft:channeling", 1),
            new RandomEnchantment("minecraft:density", 5),
            new RandomEnchantment("minecraft:depth_strider", 3),
            new RandomEnchantment("minecraft:efficiency", 5),
            new RandomEnchantment("minecraft:feather_falling", 4),
            new RandomEnchantment("minecraft:fire_aspect", 2),
            new RandomEnchantment("minecraft:fire_protection", 4),
            new RandomEnchantment("minecraft:flame", 1),
            new RandomEnchantment("minecraft:fortune", 3),
            new RandomEnchantment("minecraft:frost_walker", 2),
            new RandomEnchantment("minecraft:impaling", 5),
            new RandomEnchantment("minecraft:infinity", 1),
            new RandomEnchantment("minecraft:knockback", 2),
            new RandomEnchantment("minecraft:looting", 3),
            new RandomEnchantment("minecraft:loyalty", 3),
            new RandomEnchantment("minecraft:luck_of_the_sea", 3),
            new RandomEnchantment("minecraft:lure", 3),
            new RandomEnchantment("minecraft:mending", 1),
            new RandomEnchantment("minecraft:multishot", 1),
            new RandomEnchantment("minecraft:piercing", 4),
            new RandomEnchantment("minecraft:power", 5),
            new RandomEnchantment("minecraft:projectile_protection", 4),
            new RandomEnchantment("minecraft:protection", 4),
            new RandomEnchantment("minecraft:punch", 2),
            new RandomEnchantment("minecraft:quick_charge", 3),
            new RandomEnchantment("minecraft:respiration", 3),
            new RandomEnchantment("minecraft:riptide", 3),
            new RandomEnchantment("minecraft:sharpness", 5),
            new RandomEnchantment("minecraft:silk_touch", 1),
            new RandomEnchantment("minecraft:smite", 5),
            new RandomEnchantment("minecraft:soul_speed", 3),
            new RandomEnchantment("minecraft:sweeping_edge", 3),
            new RandomEnchantment("minecraft:swift_sneak", 3),
            new RandomEnchantment("minecraft:thorns", 3),
            new RandomEnchantment("minecraft:unbreaking", 3),
            new RandomEnchantment("minecraft:vanishing_curse", 1),
            new RandomEnchantment("minecraft:wind_burst", 3)
    };

    public static void execute(JsonElement root, ActionContext context) {
        try {
            executeElement(root, context);
        } catch (RuntimeException exception) {
            logFailure("execute action", context, exception);
        }
    }

    private static void executeElement(JsonElement element, ActionContext context) {
        if (element == null || element.isJsonNull()) {
            return;
        }

        if (element.isJsonArray()) {
            JsonArray children = element.getAsJsonArray();
            for (int i = 0; i < children.size(); i++) {
                executeElement(children.get(i), context.child("[" + i + "]"));
            }
            return;
        }

        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("Action must be an object or array");
        }

        JsonObject action = element.getAsJsonObject();

        if (action.has("delay")) {
            int delay = Math.max(0, getInt(action, "delay", 0, context));
            if (delay > 0) {
                scheduleDelayed(context, delay, () -> executeActionObject(action, context));
                return;
            }
        }

        executeActionObject(action, context);
    }

    private static void executeActionObject(JsonObject action, ActionContext context) {
        if (action.has("command")) {
            runAction("command", context.child(".command"), () -> runCommand(action, context));
        }
        if (action.has("item")) {
            runAction("item", context.child(".item"), () -> dropItem(action.getAsJsonObject("item"), context.child(".item")));
        }
        if (action.has("block")) {
            runAction("block", context.child(".block"), () -> setBlock(action.getAsJsonObject("block"), context.child(".block")));
        }
        if (action.has("entity")) {
            runAction("entity", context.child(".entity"), () -> summonEntity(action.getAsJsonObject("entity"), context.child(".entity")));
        }
        if (action.has("repeat")) {
            runAction("repeat", context.child(".repeat"), () -> repeat(action.getAsJsonObject("repeat"), context.child(".repeat")));
        }
        if (action.has("random")) {
            runAction("random", context.child(".random"), () -> random(action.getAsJsonObject("random"), context.child(".random")));
        }
        if (action.has("fill")) {
            runAction("fill", context.child(".fill"), () -> fill(action.getAsJsonObject("fill"), context.child(".fill")));
        }
        if (action.has("explosion")) {
            runAction("explosion", context.child(".explosion"), () -> explosion(action.getAsJsonObject("explosion"), context.child(".explosion")));
        }
        if (action.has("sound")) {
            runAction("sound", context.child(".sound"), () -> sound(action.getAsJsonObject("sound"), context.child(".sound")));
        }
        if (action.has("particle")) {
            runAction("particle", context.child(".particle"), () -> particle(action.getAsJsonObject("particle"), context.child(".particle")));
        }
        if (action.has("structure")) {
            runAction("structure", context.child(".structure"), () -> structure(action.getAsJsonObject("structure"), context.child(".structure")));
        }
        if (action.has("effect")) {
            runAction("effect", context.child(".effect"), () -> applyEffect(action.getAsJsonObject("effect"), context.child(".effect")));
        }
        if (action.has("impulse")) {
            runAction("impulse", context.child(".impulse"), () -> applyImpulse(action.getAsJsonObject("impulse"), context.child(".impulse")));
        }
    }

    private static void scheduleDelayed(ActionContext context, int ticks, Runnable runnable) {
        long executeAt = context.level().getGameTime() + ticks;
        ActionScheduler.schedule(context.level(), executeAt, () -> {
            try {
                runnable.run();
            } catch (RuntimeException exception) {
                logFailure("delayed action", context, exception);
            }
        });
    }

    private static void runAction(String action, ActionContext context, Runnable runnable) {
        try {
            runnable.run();
        } catch (RuntimeException exception) {
            logFailure(action, context, exception);
        }
    }

    private static void runCommand(JsonObject action, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(action, context);
        if (origin.isEmpty()) {
            return;
        }

        String command = evaluateString(action.get("command"), context);
        runAtBlock(command, context, origin.get());
    }

    private static void dropItem(JsonObject item, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(item, context);
        if (origin.isEmpty()) {
            return;
        }
        String id = resolveItemId(getString(item, "type", getString(item, "id", "minecraft:air", context.random()), context.random()), context);
        int amount = Math.max(1, getInt(item, "amount", 1, context));
        String pos = relativePos(item, context);
        String components = item.has("components")
                ? toItemComponents(evaluateString(item.get("components"), context.random()), context)
                : "";
        String nbt = item.has("nbt")
                ? "," + rawCommandValue(item.get("nbt"), context).replaceFirst("^\\{", "").replaceFirst("}$", "")
                : "";
        if (!nbt.isEmpty()) {
            int remaining = amount;
            int maxStackSize = maxStackSize(id);
            while (remaining > 0) {
                int stackSize = Math.min(remaining, maxStackSize);
                runAtBlock("summon minecraft:item " + pos + " {Item:{id:\"" + id + components + "\",count:" + stackSize + nbt + "},Motion:" + randomItemMotion(context) + "}", context, origin.get());
                remaining -= stackSize;
            }
            return;
        }

        spawnParsedItem(id + components, amount, item, context);
    }

    private static void setBlock(JsonObject block, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(block, context);
        if (origin.isEmpty()) {
            return;
        }
        String id = getString(block, "type", getString(block, "id", "minecraft:air", context.random()), context.random());
        String state = block.has("state") ? evaluateString(block.get("state"), context) : "";
        String nbt = block.has("nbt") ? rawCommandValue(block.get("nbt"), context) : "";
        String mode = getString(block, "mode", "replace", context.random());
        String command = String.format(Locale.ROOT, "setblock %s %s%s%s %s", relativePos(block, context), id, state, nbt, mode);
        runAtBlock(command, context, origin.get());

        if (block.has("lootTable")) {
            runAtBlock("loot replace block " + relativePos(block, context) + " container.0 loot " + evaluateString(block.get("lootTable"), context), context, origin.get());
        }
    }


    private static int[] resolvePosOffset(JsonObject object, ActionContext context) {
        if (object.has("posOffset")) {
            String offset = evaluateString(object.get("posOffset"), context);
            if (offset.startsWith("#circleOffset(") && offset.endsWith(")")) {
                double[] vec = randomCircleOffset(offset, context.random());
                return toBlockOffset(vec[0], vec[1], vec[2]);
            }
            if (offset.startsWith("#pOffset(") && offset.endsWith(")")) {
                int[] rotated = parsePlayerOffset(offset, context.player());
                return new int[] {rotated[0], 0, rotated[1]};
            }

            double[] vec = parseLegacyVec3(offset, context);
            return toBlockOffset(vec[0], vec[1], vec[2]);
        }

        return new int[] {
                (int) Math.round(getDouble(object, "x", 0.0, context)),
                (int) Math.round(getDouble(object, "y", 0.0, context)),
                (int) Math.round(getDouble(object, "z", 0.0, context))
        };
    }

    private static int[] toBlockOffset(double x, double y, double z) {
        return new int[] {(int) Math.round(x), (int) Math.round(y), (int) Math.round(z)};
    }

    private static void spawnParsedItem(String itemString, int amount, JsonObject item, ActionContext context) {
        try {
            Optional<BlockPos> origin = actionOrigin(item, context);
            if (origin.isEmpty()) {
                return;
            }

            int[] offset = resolvePosOffset(item, context);
            double x = origin.get().getX() + 0.5 + offset[0] + getDouble(item, "x", 0.0, context);
            double y = origin.get().getY() + 0.5 + offset[1] + getDouble(item, "y", 0.0, context);
            double z = origin.get().getZ() + 0.5 + offset[2] + getDouble(item, "z", 0.0, context);
            ItemStack baseStack = new ItemParser(context.level().registryAccess()).parse(new StringReader(itemString)).createItemStack(1);
            int remaining = amount;
            while (remaining > 0) {
                int stackSize = Math.min(remaining, baseStack.getMaxStackSize());
                ItemStack stack = baseStack.copyWithCount(stackSize);
                double[] motion = randomItemMotionValues(context);
                ItemEntity entity = new ItemEntity(context.level(), x, y, z, stack, motion[0], motion[1], motion[2]);
                context.level().addFreshEntity(entity);
                remaining -= stackSize;
            }
        } catch (CommandSyntaxException | RuntimeException exception) {
            logFailure("parse item '" + itemString + "'", context, exception instanceof RuntimeException runtimeException ? runtimeException : new IllegalArgumentException(exception));
        }
    }

    private static int maxStackSize(String itemId) {
        return switch (itemId) {
            case "minecraft:saddle",
                 "minecraft:music_disc_11",
                 "minecraft:music_disc_13",
                 "minecraft:music_disc_blocks",
                 "minecraft:music_disc_chirp",
                 "minecraft:music_disc_far",
                 "minecraft:music_disc_mall",
                 "minecraft:music_disc_mellohi",
                 "minecraft:music_disc_stal",
                 "minecraft:music_disc_strad",
                 "minecraft:music_disc_wait",
                 "minecraft:music_disc_ward",
                 "minecraft:enchanted_book",
                 "minecraft:potion",
                 "minecraft:splash_potion" -> 1;
            default -> 64;
        };
    }

    private static void summonEntity(JsonObject entity, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(entity, context);
        if (origin.isEmpty()) {
            return;
        }

        String type = namespaced(resolveTemplate(getString(entity, "type", "minecraft:pig", context.random()), context));
        int amount = Math.max(0, getInt(entity, "amount", 1, context));

        for (int i = 0; i < amount; i++) {
            ActionContext entityContext = context.child("#" + i);
            String pos = relativePos(entity, entityContext);
            String nbt = entity.has("nbt") ? " " + rawEntityNbt(type, entity.get("nbt"), entityContext) : "";
            if (type.equals("minecraft:falling_block") && nbt.contains("BlockState") && !nbt.contains("Time:")) {
                nbt = nbt.substring(0, nbt.length() - 1) + ",Time:1}";
            }
            runAtBlock("summon " + type + " " + pos + nbt, entityContext, origin.get());
        }
    }

    private static void fill(JsonObject fill, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(fill, context);
        if (origin.isEmpty()) {
            return;
        }
        String id = getString(fill, "type", getString(fill, "id", "minecraft:air", context.random()), context.random());
        int xSize = Math.max(1, getInt(fill, "xSize", 1, context));
        int ySize = Math.max(1, getInt(fill, "ySize", 1, context));
        int zSize = Math.max(1, getInt(fill, "zSize", 1, context));

        int[] offset = resolvePosOffset(fill, context);
        double baseX = getDouble(fill, "x", 0.0, context);
        double baseY = getDouble(fill, "y", 0.0, context);
        double baseZ = getDouble(fill, "z", 0.0, context);
        String from = formatRelative(offset[0] + baseX) + " "
                + formatRelative(offset[1] + baseY) + " "
                + formatRelative(offset[2] + baseZ);
        String to = formatRelative(offset[0] + baseX + xSize - 1) + " "
                + formatRelative(offset[1] + baseY + ySize - 1) + " "
                + formatRelative(offset[2] + baseZ + zSize - 1);
        runAtBlock("fill " + from + " " + to + " " + id + " replace", context, origin.get());
    }


    private static void explosion(JsonObject explosion, ActionContext context) {
        ServerLevel level = context.level();
        Optional<Vec3> position = resolveActionPosition(explosion, context);
        if (position.isEmpty()) {
            return;
        }
        int fuse = Math.max(0, getInt(explosion, "fuse", 0, context));
        float power = parseExplosionPower(explosion, context);

        if (!level.getGameRules().get(GameRules.TNT_EXPLODES)) {
            return;
        }

        if (fuse == 0) {
            runExplosion(level, context, position.get(), power);
            return;
        }

        if (Math.abs(power - 4.0F) < 0.001F) {
            Vec3 explosionPosition = position.get();
            PrimedTnt tnt = new PrimedTnt(level, explosionPosition.x(), explosionPosition.y(), explosionPosition.z(), context.player());
            tnt.setFuse(fuse);
            level.addFreshEntity(tnt);
            return;
        }

        Vec3 explosionPosition = position.get();
        scheduleDelayed(context, fuse, () -> runExplosion(level, context, explosionPosition, power));
    }

    private static float parseExplosionPower(JsonObject explosion, ActionContext context) {
        String key = explosion.has("size") ? "size" : "power";
        float power = (float) getDouble(explosion, key, 4.0, context);
        if (power <= 0.0F) {
            throw new IllegalArgumentException("explosion " + key + " must be greater than 0");
        }

        return power;
    }

    private static void runExplosion(ServerLevel level, ActionContext context, Vec3 position, float power) {
        level.explode(
                context.player(),
                Explosion.getDefaultDamageSource(level, context.player()),
                null,
                position.x(),
                position.y(),
                position.z(),
                power,
                false,
                Level.ExplosionInteraction.TNT
        );
    }

    private static void applyEffect(JsonObject effect, ActionContext context) {
        if (!effect.has("id") && !effect.has("type")) {
            throw new IllegalArgumentException("effect requires id");
        }

        String id = namespaced(resolveTemplate(
                getString(effect, "id", getString(effect, "type", "", context.random()), context.random()),
                context
        ));
        MobEffect mobEffect = BuiltInRegistries.MOB_EFFECT.getOptional(Identifier.parse(id))
                .orElseThrow(() -> new IllegalArgumentException("Unknown effect '" + id + "'"));
        int duration = Math.max(0, getInt(effect, "duration", 100, context));
        int amplifier = Math.max(0, getInt(effect, "amplifier", 0, context));
        boolean particles = !effect.has("particles") || effect.get("particles").getAsBoolean();
        var effectHolder = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(mobEffect);

        for (Entity target : ActionTargets.resolveEntities(effect, context, expression -> evaluateTargetRadiusExpression(expression, context))) {
            if (target instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(effectHolder, duration, amplifier, false, particles, true));
            }
        }
    }

    private static void applyImpulse(JsonObject impulse, ActionContext context) {
        Vec3 velocity = resolveImpulseVector(impulse, context);
        for (Entity target : ActionTargets.resolveEntities(impulse, context, expression -> evaluateTargetRadiusExpression(expression, context))) {
            target.setDeltaMovement(target.getDeltaMovement().add(velocity));
            target.hurtMarked = true;
        }
    }

    static double evaluateTargetRadiusExpression(String expression, ActionContext context) {
        if (expression.isEmpty()) {
            return 0.0;
        }

        return evaluateNumberOrFallback(new JsonPrimitive(expression), 0.0, context.child(".target"));
    }

    private static Vec3 resolveImpulseVector(JsonObject impulse, ActionContext context) {
        if (impulse.has("vector")) {
            JsonElement vector = impulse.get("vector");
            if (vector.isJsonArray()) {
                JsonArray parts = vector.getAsJsonArray();
                return new Vec3(
                        parts.size() > 0 ? evaluateNumberOrFallback(parts.get(0), 0.0, context.child(".vector[0]")) : 0.0,
                        parts.size() > 1 ? evaluateNumberOrFallback(parts.get(1), 0.0, context.child(".vector[1]")) : 0.0,
                        parts.size() > 2 ? evaluateNumberOrFallback(parts.get(2), 0.0, context.child(".vector[2]")) : 0.0
                );
            }

            double[] components = parseLegacyVec3(evaluateString(vector, context), context);
            return new Vec3(components[0], components[1], components[2]);
        }

        return new Vec3(
                getDouble(impulse, "x", 0.0, context),
                getDouble(impulse, "y", 0.0, context),
                getDouble(impulse, "z", 0.0, context)
        );
    }

    private static void sound(JsonObject sound, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(sound, context);
        if (origin.isEmpty()) {
            return;
        }

        String id = getString(sound, "type", getString(sound, "id", "minecraft:block.note_block.pling", context.random()), context.random());
        runAtBlock("playsound " + id + " master @a " + relativePos(sound, context), context, origin.get());
    }

    private static void particle(JsonObject particle, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(particle, context);
        if (origin.isEmpty()) {
            return;
        }

        String id = getString(particle, "type", getString(particle, "id", "minecraft:happy_villager", context.random()), context.random());
        int amount = Math.max(1, getInt(particle, "amount", getInt(particle, "particleAmount", 1, context), context));
        runAtBlock("particle " + id + " " + relativePos(particle, context) + " 0 0 0 0 " + amount, context, origin.get());
    }

    private static void structure(JsonObject structure, ActionContext context) {
        JsonObject placement = structure.deepCopy();
        if (placement.has("rotation")) {
            placement.addProperty("rotation", evaluateString(placement.get("rotation"), context));
        }

        AddonStructurePlacer.place(placement, context);
    }

    private static void repeat(JsonObject repeat, ActionContext context) {
        if (!repeat.has("drops")) {
            return;
        }

        JsonElement drops = repeat.get("drops");
        if (drops == null || drops.isJsonNull()) {
            return;
        }

        int amount = Math.max(0, getInt(repeat, "amount", 1, context));
        for (int i = 0; i < amount; i++) {
            executeElement(drops, context.withRepeatIndex(i).child("[" + i + "]").child(".drops"));
        }
    }

    private static void random(JsonObject random, ActionContext context) {
        JsonArray drops = random.getAsJsonArray("drops");
        if (drops == null || drops.isEmpty()) {
            return;
        }

        int amount = random.has("amount") ? Math.min(drops.size(), Math.max(0, getInt(random, "amount", 1, context))) : 1;
        List<Integer> remaining = new ArrayList<>();
        for (int i = 0; i < drops.size(); i++) {
            remaining.add(i);
        }

        for (int i = 0; i < amount; i++) {
            int remainingIndex = context.random().nextInt(remaining.size());
            int dropIndex = remaining.remove(remainingIndex);
            executeElement(drops.get(dropIndex), context.child(".drops[" + dropIndex + "]"));
        }
    }


    private static void runAtBlock(String command, ActionContext context) {
        runAtBlock(command, context, context.defaultPos());
    }

    private static void runAtBlock(String command, ActionContext context, BlockPos origin) {
        String dimension = context.level().dimension().identifier().toString();
        String fullCommand = String.format(Locale.ROOT, "execute in %s positioned %d %d %d run %s", dimension, origin.getX(), origin.getY(), origin.getZ(), command);

        try {
            context.level().getServer().getCommands().performPrefixedCommand(commandSource(context), fullCommand);
        } catch (RuntimeException exception) {
            logFailure("run command '" + fullCommand + "'", context, exception);
        }
    }

    private static void logFailure(String action, ActionContext context, RuntimeException exception) {
        Additions.LOGGER.warn(
                "Action {} failed to {} at {} in {} blockPos={} jsonPath={}: {}",
                context.actionId(),
                action,
                context.defaultPos(),
                context.level().dimension().identifier(),
                context.defaultPos(),
                context.path(),
                exception.getMessage(),
                exception
        );
    }

    private static Optional<BlockPos> actionOrigin(JsonObject action, ActionContext context) {
        return ActionAnchor.resolveOptional(action, context);
    }

    private static Optional<Vec3> resolveActionPosition(JsonObject action, ActionContext context) {
        Optional<BlockPos> origin = actionOrigin(action, context);
        if (origin.isEmpty()) {
            return Optional.empty();
        }

        int[] offset = resolvePosOffset(action, context);
        return Optional.of(new Vec3(
                origin.get().getX() + 0.5 + offset[0] + getDouble(action, "x", 0.0, context),
                origin.get().getY() + 0.5 + offset[1] + getDouble(action, "y", 0.0, context),
                origin.get().getZ() + 0.5 + offset[2] + getDouble(action, "z", 0.0, context)
        ));
    }

    private static CommandSourceStack commandSource(ActionContext context) {
        ServerPlayer serverPlayer = context.player() instanceof ServerPlayer player ? player : null;
        return new CommandSourceStack(
                CommandSource.NULL,
                Vec3.atCenterOf(context.defaultPos()),
                Vec2.ZERO,
                context.level(),
                context.level().getServer().operatorUserPermissions(),
                "Additions",
                Component.literal("Additions"),
                context.level().getServer(),
                serverPlayer
        );
    }

    private static String relativePos(JsonObject object, RandomSource random) {
        if (object.has("posOffset")) {
            String offset = evaluateString(object.get("posOffset"), random);
            if (offset.startsWith("#circleOffset(") && offset.endsWith(")")) {
                double[] vec = randomCircleOffset(offset, random);
                return formatRelative(vec[0]) + " " + formatRelative(vec[1]) + " " + formatRelative(vec[2]);
            }
        }
        double x = getDouble(object, "x", 0.0, random);
        double y = getDouble(object, "y", 0.0, random);
        double z = getDouble(object, "z", 0.0, random);
        return formatRelative(x) + " " + formatRelative(y) + " " + formatRelative(z);
    }

    private static String relativePos(JsonObject object, ActionContext context) {
        int[] offset = resolvePosOffset(object, context);
        if (!object.has("posOffset")) {
            return formatRelative(offset[0]) + " " + formatRelative(offset[1]) + " " + formatRelative(offset[2]);
        }

        return formatRelative(offset[0] + getDouble(object, "x", 0.0, context)) + " "
                + formatRelative(offset[1] + getDouble(object, "y", 0.0, context)) + " "
                + formatRelative(offset[2] + getDouble(object, "z", 0.0, context));
    }

    private static int[] parsePlayerOffset(String offset, @Nullable Player player) {
        String body = offset.substring("#pOffset(".length(), offset.length() - 1);
        List<String> parts = splitTopLevel(body, ',');
        int localX = parts.isEmpty() ? 0 : (int) Math.round(Double.parseDouble(parts.get(0).trim()));
        int localZ = parts.size() > 1 ? (int) Math.round(Double.parseDouble(parts.get(1).trim())) : 0;
        return rotatePlayerOffset(localX, localZ, playerDirection(player));
    }

    private static int playerDirection(@Nullable Player player) {
        if (player == null) {
            return 0;
        }

        int rotation = (int) Math.round((player.getYRot() + 180.0) / 90.0) % 4;
        return rotation < 0 ? rotation + 4 : rotation;
    }

    private static String leverFacing(@Nullable Player player) {
        String[] facings = {"south", "west", "north", "east"};
        return facings[playerDirection(player)];
    }

    private static int[] rotatePlayerOffset(int x, int z, int rotation) {
        int modRotation = Math.floorMod(rotation, 4);
        double posX = x;
        double posZ = z;

        for (int index = 0; index < modRotation; index++) {
            double oldX = posX;
            posX = posZ;
            posZ = -oldX;
        }

        return new int[] {(int) Math.round(posX), (int) Math.round(posZ)};
    }

    private static String rawCommandValue(JsonElement element, ActionContext context) {
        return legacyNbtBody(evaluateString(element, context.random()), context);
    }

    private static String rawEntityNbt(String entityType, JsonElement element, ActionContext context) {
        String raw = evaluateString(element, context.random());
        return legacyNbtBody(raw, context);
    }

    private static String toItemComponents(String rawComponents, ActionContext context) {
        rawComponents = rawComponents.trim();
        if (rawComponents.isEmpty() || rawComponents.equals("{}")) {
            return "";
        }
        if (rawComponents.startsWith("[") && rawComponents.endsWith("]")) {
            return rawComponents;
        }

        if (rawComponents.startsWith("{") && rawComponents.endsWith("}")) {
            rawComponents = rawComponents.substring(1, rawComponents.length() - 1);
        }
        if (rawComponents.startsWith("(") && rawComponents.endsWith(")")) {
            rawComponents = rawComponents.substring(1, rawComponents.length() - 1);
        }

        List<String> components = new ArrayList<>();
        Map<String, String> props = parseLegacyProps(rawComponents);

        if (props.containsKey("custom_name")) {
            components.add("minecraft:custom_name=" + textComponent(props.get("custom_name"), context));
        }
        if (props.containsKey("item_name")) {
            components.add("minecraft:item_name=" + textComponent(props.get("item_name"), context));
        }
        if (props.containsKey("enchantments")) {
            components.add("minecraft:enchantments=" + enchantmentComponent(props.get("enchantments"), context));
        }
        if (props.containsKey("stored_enchantments")) {
            components.add("minecraft:stored_enchantments=" + enchantmentComponent(props.get("stored_enchantments"), context));
        }
        if (props.containsKey("potion_contents")) {
            components.add("minecraft:potion_contents=" + potionContentsComponent(props.get("potion_contents"), context));
        }

        if (components.isEmpty()) {
            Additions.LOGGER.warn("Action {} has unsupported item components '{}' at {}; dropping components", context.actionId(), rawComponents, context.path());
            return "";
        }

        return "[" + String.join(",", components) + "]";
    }

    private static String textComponent(String rawText, ActionContext context) {
        Map<String, String> props = parseLegacyProps(stripParens(rawText));
        String text = unquote(props.getOrDefault("text", rawText));
        if (ActionMessages.usesFormattedText(text)) {
            return ActionMessages.toJsonString(text, context.level().registryAccess());
        }

        StringBuilder json = new StringBuilder("{\"text\":\"").append(text.replace("\"", "\\\"")).append("\"");

        if (props.containsKey("color")) {
            json.append(",\"color\":\"").append(unquote(props.get("color"))).append("\"");
        }
        if (props.containsKey("bold")) {
            json.append(",\"bold\":").append(props.get("bold"));
        }
        if (props.containsKey("italic")) {
            json.append(",\"italic\":").append(props.get("italic"));
        }

        return json.append('}').toString();
    }

    private static String enchantmentComponent(String rawEnchantments, ActionContext context) {
        rawEnchantments = rawEnchantments.trim();
        if (rawEnchantments.startsWith("#")) {
            return switch (rawEnchantments) {
                case "#randEnchantment" -> randomEnchantmentComponent(context);
                case "#luckyBowEnchantments" -> "{\"minecraft:power\":5,\"minecraft:punch\":2,\"minecraft:flame\":1,\"minecraft:infinity\":1}";
                case "#luckyCrossbowEnchantments" -> "{\"minecraft:quick_charge\":3,\"minecraft:multishot\":1,\"minecraft:unbreaking\":3}";
                case "#luckyTridentEnchantments" -> "{\"minecraft:loyalty\":3,\"minecraft:impaling\":5,\"minecraft:unbreaking\":3}";
                case "#luckySwordEnchantments" -> "{\"minecraft:sharpness\":5,\"minecraft:looting\":3,\"minecraft:unbreaking\":3}";
                case "#luckyToolEnchantments", "#luckyAxeEnchantments" -> "{\"minecraft:efficiency\":5,\"minecraft:fortune\":3,\"minecraft:unbreaking\":3}";
                case "#luckyFishingRodEnchantments" -> "{\"minecraft:luck_of_the_sea\":3,\"minecraft:lure\":3,\"minecraft:unbreaking\":3}";
                case "#luckyHelmetEnchantments", "#luckyChestplateEnchantments", "#luckyLeggingsEnchantments", "#luckyBootsEnchantments" -> "{\"minecraft:protection\":4,\"minecraft:unbreaking\":3}";
                default -> {
                    Additions.LOGGER.warn("Action {} uses unsupported enchantment template '{}' at {}; using empty enchantments", context.actionId(), rawEnchantments, context.path());
                    yield "{}";
                }
            };
        }

        return rawCommandValue(new JsonPrimitive(rawEnchantments), context);
    }

    private static String randomEnchantmentComponent(ActionContext context) {
        RandomEnchantment enchantment = RANDOM_ENCHANTMENTS[context.random().nextInt(RANDOM_ENCHANTMENTS.length)];
        int level = 1 + context.random().nextInt(enchantment.maxLevel());

        return "{\"" + enchantment.id() + "\":" + level + "}";
    }

    private static String stripParens(String value) {
        value = value.trim();
        if (value.startsWith("(") && value.endsWith(")")) {
            return value.substring(1, value.length() - 1);
        }

        return value;
    }

    private static Map<String, String> parseLegacyProps(String legacyDrop) {
        Map<String, String> props = new HashMap<>();
        for (String prop : splitTopLevel(legacyDrop, ',')) {
            int equalsIndex = prop.indexOf('=');
            if (equalsIndex > 0) {
                props.put(prop.substring(0, equalsIndex).trim(), prop.substring(equalsIndex + 1).trim());
            }
        }

        return props;
    }

    private static List<String> splitTopLevel(String value, char delimiter) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        boolean quoted = false;
        int start = 0;

        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' && (i == 0 || value.charAt(i - 1) != '\\')) {
                quoted = !quoted;
            } else if (!quoted && (c == '(' || c == '[' || c == '{')) {
                depth++;
            } else if (!quoted && (c == ')' || c == ']' || c == '}')) {
                depth--;
            } else if (!quoted && depth == 0 && c == delimiter) {
                parts.add(value.substring(start, i).trim());
                start = i + 1;
            }
        }

        parts.add(value.substring(start).trim());
        parts.removeIf(String::isEmpty);
        return parts;
    }

    private static double[] parseLegacyVec3(String value, ActionContext context) {
        value = value.trim();
        if (value.startsWith("#circleOffset(") && value.endsWith(")")) {
            return randomCircleOffset(value, context);
        }
        if (value.startsWith("#pLookVector")) {
            return parseLookVectorExpression(value, context);
        }
        if (value.startsWith("[") && value.endsWith("]")) {
            return parseBracketVec3(value.substring(1, value.length() - 1), context);
        }
        if (value.startsWith("(") && value.endsWith(")")) {
            value = value.substring(1, value.length() - 1);
        }
        List<String> parts = splitTopLevel(value, ',');
        return new double[] {
                parts.size() > 0 ? parseLegacyNumber(parts.get(0), context) : 0.0,
                parts.size() > 1 ? parseLegacyNumber(parts.get(1), context) : 0.0,
                parts.size() > 2 ? parseLegacyNumber(parts.get(2), context) : 0.0
        };
    }

    private static double[] parseBracketVec3(String body, ActionContext context) {
        List<String> parts = splitTopLevel(body, ',');
        return new double[] {
                parseVecComponent(parts, 0, context),
                parseVecComponent(parts, 1, context),
                parseVecComponent(parts, 2, context)
        };
    }

    private static double parseVecComponent(List<String> parts, int index, ActionContext context) {
        if (index >= parts.size()) {
            return 0.0;
        }

        String part = parts.get(index).trim();
        if (part.endsWith("d") || part.endsWith("f")) {
            part = part.substring(0, part.length() - 1).trim();
        }
        return parseLegacyNumber(part, context);
    }

    private static int[] parseLegacyVec3i(String value, ActionContext context) {
        double[] vec = parseLegacyVec3(value, context);
        return new int[] {(int) Math.round(vec[0]), (int) Math.round(vec[1]), (int) Math.round(vec[2])};
    }

    private static double parseLegacyNumber(String value, ActionContext context) {
        return evaluateArithmeticExpression(replaceLegacyTemplates(value, context).trim());
    }

    private static double evaluateArithmeticExpression(String expression) {
        if (expression.isEmpty()) {
            return 0.0;
        }

        return new ArithmeticParser(expression).parse();
    }

    private static String replaceCalc(String value, ActionContext context) {
        int start = value.indexOf("#calc(");
        while (start >= 0) {
            int open = start + "#calc(".length() - 1;
            int close = findMatchingParen(value, open);
            if (close < 0) {
                break;
            }

            String body = value.substring(open + 1, close);
            if (body.contains("#calc(")) {
                start = value.indexOf("#calc(", start + 1);
                continue;
            }

            String resolved = applyTemplatesForCalc(body, context);
            String replacement = evaluateCalcBody(resolved, body, context);
            value = value.substring(0, start) + replacement + value.substring(close + 1);
            start = value.indexOf("#calc(");
        }

        return value;
    }

    private static String evaluateCalcBody(String resolved, String originalBody, ActionContext context) {
        if (resolved.contains("[") || resolved.contains("#pLookVector")) {
            try {
                return formatMotionVector(new VectorArithmeticParser(resolved, context).parse());
            } catch (VectorParseException exception) {
                throw new IllegalArgumentException("Invalid vector #calc(): " + originalBody, exception);
            }
        }

        return formatNumber(evaluateArithmeticExpression(resolved));
    }

    private static String applyTemplatesForCalc(String value, ActionContext context) {
        value = replaceRandom(value, context.random());
        if (context.repeatIndex() >= 0) {
            value = value.replace("#index", Integer.toString(context.repeatIndex()));
        }
        return value.trim();
    }

    private static double[] randomCircleOffset(String value, ActionContext context) {
        return randomCircleOffset(value, context.random());
    }

    private static double[] randomCircleOffset(String value, RandomSource random) {
        String body = value.substring("#circleOffset(".length(), value.length() - 1);
        List<String> parts = splitTopLevel(body, ',');
        double minRadius = 0.0;
        double maxRadius = parts.isEmpty() ? 0.0 : Double.parseDouble(replaceRandom(parts.get(0), random));

        if (parts.size() > 1) {
            minRadius = maxRadius;
            maxRadius = Double.parseDouble(replaceRandom(parts.get(1), random));
        }

        double radius = minRadius + random.nextDouble() * (maxRadius - minRadius);
        double angle = random.nextDouble() * Math.PI * 2.0;
        return new double[] {Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius};
    }

    private static String replaceFireworksRocket(String value, RandomSource random) {
        String marker = "#randFireworksRocket";
        if (!value.contains(marker)) {
            return value;
        }

        String[] shapes = {"small_ball", "large_ball", "star", "creeper", "burst"};
        String shape = shapes[random.nextInt(shapes.length)];
        int colors = random.nextInt(0x1000000);
        boolean trail = random.nextBoolean();
        boolean twinkle = random.nextBoolean();
        int flight = 1 + random.nextInt(2);
        String replacement = "{fireworks:{explosions:[{shape:\"" + shape + "\",colors:[" + colors + "],has_trail:" + trail + "b,has_twinkle:" + twinkle + "b}],flight_duration:" + flight + "b}}";

        return value.replace(marker, replacement);
    }

    private static String replaceLegacyTemplates(String value, ActionContext context) {
        value = replaceRandom(value, context.random());
        value = replaceRandomList(value, context);
        if (context.repeatIndex() >= 0) {
            value = value.replace("#index", Integer.toString(context.repeatIndex()));
        }
        value = replaceCalc(value, context);
        value = replaceLookVector(value, context);
        value = replaceLaunchMotion(value, context);
        value = replaceFireworksRocket(value, context.random());
        value = replacePotionEffectTemplates(value, context);
        value = value.replace("#bPosX", Integer.toString(context.defaultPos().getX()));
        value = value.replace("#bPosY", Integer.toString(context.defaultPos().getY()));
        value = value.replace("#bPosZ", Integer.toString(context.defaultPos().getZ()));
        if (context.player() != null) {
            value = value.replace("#pName", context.player().getName().getString());
            value = value.replace("#pUUID", context.player().getUUID().toString());
            value = value.replace("#pYaw+180f", formatNumber(context.player().getYRot() + 180.0) + "f");
            value = value.replace("#pYaw", formatNumber(context.player().getYRot()) + "f");
            value = value.replace("#pPitch", formatNumber(context.player().getXRot()) + "f");
            value = value.replace("#pSignRotation", Integer.toString(playerSignRotation(context.player())));
            value = value.replace("#pLeverFacing", leverFacing(context.player()));
        }
        return value;
    }

    private static int playerSignRotation(Player player) {
        return Math.floorMod((int) Math.round((player.getYRot() + 180.0) / 22.5), 16);
    }

    private static String replaceLookVector(String value, ActionContext context) {
        String marker = "#pLookVector";
        int start = value.indexOf(marker);
        while (start >= 0) {
            int end = start + marker.length();
            double scale = 1.0;

            if (end < value.length() && value.charAt(end) == '*') {
                ParsedScalar scalar = parseLookVectorScalar(value, end + 1, context);
                scale = scalar.value();
                end = scalar.endIndex();
            }

            double[] vec = scaleLookVector(playerLookVector(context.player()), scale);
            String replacement = formatMotionVector(vec);
            value = value.substring(0, start) + replacement + value.substring(end);
            start = value.indexOf(marker, start + replacement.length());
        }

        return value;
    }

    private static double[] parseLookVectorExpression(String expression, ActionContext context) {
        String value = expression.trim();
        if (!value.startsWith("#pLookVector")) {
            throw new IllegalArgumentException("Expected #pLookVector expression, got '" + expression + "'");
        }

        double scale = 1.0;
        int end = "#pLookVector".length();
        if (value.length() > end && value.charAt(end) == '*') {
            ParsedScalar scalar = parseLookVectorScalar(value, end + 1, context);
            scale = scalar.value();
        }

        return scaleLookVector(playerLookVector(context.player()), scale);
    }

    private static ParsedScalar parseLookVectorScalar(String value, int start, ActionContext context) {
        while (start < value.length() && Character.isWhitespace(value.charAt(start))) {
            start++;
        }

        if (start >= value.length()) {
            return new ParsedScalar(1.0, start);
        }

        if (value.startsWith("#calc(", start)) {
            int open = start + "#calc(".length() - 1;
            int close = findMatchingParen(value, open);
            if (close < 0) {
                throw new IllegalArgumentException("Unclosed #calc() in look vector scalar");
            }

            String body = value.substring(open + 1, close);
            double result = evaluateArithmeticExpression(applyTemplatesForCalc(body, context));
            return new ParsedScalar(result, close + 1);
        }

        int end = start;
        if (value.charAt(end) == '-' || value.charAt(end) == '+') {
            end++;
        }

        boolean sawDigit = false;
        while (end < value.length()) {
            char character = value.charAt(end);
            if ((character >= '0' && character <= '9') || character == '.') {
                sawDigit = true;
                end++;
                continue;
            }
            break;
        }

        if (!sawDigit) {
            throw new IllegalArgumentException("Expected scalar after #pLookVector*, got '" + value.substring(start) + "'");
        }

        return new ParsedScalar(Double.parseDouble(value.substring(start, end)), end);
    }

    private static double[] playerLookVector(@Nullable Player player) {
        if (player == null) {
            return new double[] {0.0, 0.0, 1.0};
        }

        Vec3 view = player.getViewVector(1.0f);
        double length = view.length();
        if (length < 1.0e-9) {
            return new double[] {0.0, 0.0, 1.0};
        }

        return new double[] {view.x / length, view.y / length, view.z / length};
    }

    private static double[] scaleLookVector(double[] vector, double scale) {
        return new double[] {vector[0] * scale, vector[1] * scale, vector[2] * scale};
    }

    private static String formatMotionVector(double[] vector) {
        return "[" + formatNumber(vector[0]) + "d," + formatNumber(vector[1]) + "d," + formatNumber(vector[2]) + "d]";
    }

    private record ParsedScalar(double value, int endIndex) {
    }

    private static String replaceLaunchMotion(String value, ActionContext context) {
        String marker = "#randLaunchMotion";
        int start = value.indexOf(marker);
        while (start >= 0) {
            int end = start + marker.length();
            double power = 0.7;
            double upwardBoost = 0.6;

            if (end < value.length() && value.charAt(end) == '(') {
                int close = value.indexOf(')', end);
                if (close > end) {
                    List<String> args = splitTopLevel(value.substring(end + 1, close), ',');
                    if (!args.isEmpty()) {
                        power = Double.parseDouble(replaceRandom(args.get(0), context.random()));
                    }
                    if (args.size() > 1) {
                        upwardBoost = Double.parseDouble(replaceRandom(args.get(1), context.random())) / 20.0;
                    }
                    end = close + 1;
                }
            }

            String replacement = randomLaunchMotion(context, power, upwardBoost);
            value = value.substring(0, start) + replacement + value.substring(end);
            start = value.indexOf(marker, start + replacement.length());
        }

        return value;
    }

    private static String randomLaunchMotion(ActionContext context, double power, double upwardBoost) {
        RandomSource random = context.random();
        double x;
        double y;
        double z;
        double length;

        do {
            x = random.nextDouble() * 2.0 - 1.0;
            z = random.nextDouble() * 2.0 - 1.0;
            y = random.nextDouble();
            length = Math.sqrt(x * x + y * y + z * z);
        } while (length < 1e-6);

        x /= length;
        y /= length;
        z /= length;

        double magnitude = power * random.nextDouble() * (1.0 + upwardBoost);
        x *= magnitude;
        y *= magnitude;
        z *= magnitude;

        return "[" + formatNumber(x) + "d," + formatNumber(y) + "d," + formatNumber(z) + "d]";
    }

    private static String legacyNbt(String key, String value, ActionContext context) {
        return key + ":" + legacyNbtBody(value, context);
    }

    private static String legacyNbtBody(String value, ActionContext context) {
        value = replaceLegacyTemplates(value, context).trim();
        if (value.startsWith("{") && value.endsWith("}")) {
            return convertJsonCustomNames(value, context);
        }
        if (value.startsWith("(") && value.endsWith(")")) {
            value = value.substring(1, value.length() - 1);
        }
        value = convertLegacyComponents(value, context);
        value = convertLegacyCustomName(value, context);
        value = convertLegacyBlockStateNames(value);
        value = convertLegacyResourceFields(value);
        return "{" + toSnbt(value) + "}";
    }

    private static String randomItemMotion(ActionContext context) {
        double[] motion = randomItemMotionValues(context);
        return "[" + formatNumber(motion[0]) + "d," + formatNumber(motion[1]) + "d," + formatNumber(motion[2]) + "d]";
    }

    private static double[] randomItemMotionValues(ActionContext context) {
        double x = (context.random().nextDouble() - context.random().nextDouble()) * 0.1;
        double y = context.random().nextDouble() * 0.05 + 0.2;
        double z = (context.random().nextDouble() - context.random().nextDouble()) * 0.1;
        return new double[] {x, y, z};
    }

    private static String namespaced(String id) {
        if (id == null || id.isBlank()) {
            return "minecraft:air";
        }
        if (id.startsWith("#randList(") && id.endsWith(")")) {
            String body = id.substring("#randList(".length(), id.length() - 1);
            List<String> values = splitTopLevel(body, ',');
            return namespaced(values.get(new java.util.Random().nextInt(values.size())));
        }
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static String resolveItemId(String id, ActionContext context) {
        id = resolveTemplate(id, context);
        if (id.equals("#randSpawnEgg")) {
            String[] eggs = {
                    "minecraft:zombie_spawn_egg",
                    "minecraft:skeleton_spawn_egg",
                    "minecraft:creeper_spawn_egg",
                    "minecraft:spider_spawn_egg",
                    "minecraft:cow_spawn_egg",
                    "minecraft:pig_spawn_egg",
                    "minecraft:sheep_spawn_egg",
                    "minecraft:chicken_spawn_egg",
                    "minecraft:villager_spawn_egg",
                    "minecraft:slime_spawn_egg"
            };
            return eggs[context.random().nextInt(eggs.length)];
        }
        if (id.equals("#randColor_wool")) {
            return "minecraft:" + randomColor(context) + "_wool";
        }
        if (id.equals("#randColor_terracotta")) {
            return "minecraft:" + randomColor(context) + "_terracotta";
        }
        if (id.equals("#randColor_dye")) {
            return "minecraft:" + randomColor(context) + "_dye";
        }

        return namespaced(id);
    }

    private static String randomColor(ActionContext context) {
        String[] colors = {
                "white",
                "orange",
                "magenta",
                "light_blue",
                "yellow",
                "lime",
                "pink",
                "gray",
                "light_gray",
                "cyan",
                "purple",
                "blue",
                "brown",
                "green",
                "red",
                "black"
        };
        return colors[context.random().nextInt(colors.length)];
    }

    private static String resolveTemplate(String value, ActionContext context) {
        return replaceRandomList(value, context);
    }

    private static String replaceRandomList(String value, ActionContext context) {
        String marker = "#randList(";
        int start = value.indexOf(marker);
        while (start >= 0) {
            int bodyStart = start + marker.length();
            int depth = 1;
            int end = bodyStart;
            while (end < value.length() && depth > 0) {
                char c = value.charAt(end);
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                }
                end++;
            }
            if (depth != 0) {
                return value;
            }

            String body = value.substring(bodyStart, end - 1);
            List<String> values = splitTopLevel(body, ',');
            String replacement = values.isEmpty() ? "" : unquote(values.get(context.random().nextInt(values.size())).trim());
            value = value.substring(0, start) + replacement + value.substring(end);
            start = value.indexOf(marker, start + replacement.length());
        }

        return value;
    }

    private static String convertLegacyCustomName(String value, ActionContext context) {
        Matcher matcher = Pattern.compile("CustomName=\\((text=[^)]*)\\)").matcher(value);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            matcher.appendReplacement(result, Matcher.quoteReplacement("CustomName=" + textComponent("(" + matcher.group(1) + ")", context)));
        }

        matcher.appendTail(result);
        return result.toString();
    }

    private static String convertJsonCustomNames(String value, ActionContext context) {
        value = convertJsonCustomNameField(value, "CustomName", context);
        value = convertJsonCustomNameField(value, "\"minecraft:custom_name\"", context);
        return value;
    }

    private static String convertJsonCustomNameField(String value, String fieldName, ActionContext context) {
        String marker = fieldName + ":";
        int searchFrom = 0;

        while (true) {
            int start = value.indexOf(marker, searchFrom);
            if (start < 0) {
                return value;
            }

            int jsonStart = start + marker.length();
            if (jsonStart >= value.length()) {
                return value;
            }

            char first = value.charAt(jsonStart);
            if (first == '{') {
                int close = findMatchingBrace(value, jsonStart);
                if (close < 0) {
                    return value;
                }

                String jsonObject = value.substring(jsonStart, close + 1);
                String converted = convertTextComponentJson(jsonObject, context);
                if (!converted.equals(jsonObject)) {
                    value = value.substring(0, jsonStart) + converted + value.substring(close + 1);
                }

                searchFrom = jsonStart + converted.length();
                continue;
            }

            searchFrom = start + marker.length();
        }
    }

    private static String convertTextComponentJson(String jsonObject, ActionContext context) {
        Matcher matcher = Pattern.compile("\"text\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
                .matcher(jsonObject);
        if (!matcher.find()) {
            return jsonObject;
        }

        String text = unescapeJsonString(matcher.group(1));
        if (!ActionMessages.usesFormattedText(text)) {
            return jsonObject;
        }

        return ActionMessages.toJsonString(text, context.level().registryAccess());
    }

    private static String unescapeJsonString(String value) {
        return value
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    private static int findMatchingBrace(String value, int openIndex) {
        int depth = 0;
        boolean quoted = false;

        for (int index = openIndex; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current == '"' && (index == 0 || value.charAt(index - 1) != '\\')) {
                quoted = !quoted;
            } else if (!quoted && current == '{') {
                depth++;
            } else if (!quoted && current == '}') {
                depth--;
                if (depth == 0) {
                    return index;
                }
            }
        }

        return -1;
    }

    private static String convertLegacyComponents(String value, ActionContext context) {
        String marker = "components=(";
        int start = value.indexOf(marker);
        while (start >= 0) {
            int open = start + "components=".length();
            int close = findMatchingParen(value, open);
            if (close < 0) {
                return value;
            }

            String body = value.substring(open + 1, close);
            String replacement = "components=(" + legacyComponentsBody(body, context) + ")";
            value = value.substring(0, start) + replacement + value.substring(close + 1);
            start = value.indexOf(marker, start + replacement.length());
        }

        return value;
    }

    private static String legacyComponentsBody(String body, ActionContext context) {
        Map<String, String> props = parseLegacyProps(body);
        List<String> components = new ArrayList<>();

        String name = props.getOrDefault("custom_name", props.get("display"));
        if (name != null) {
            components.add("\"minecraft:custom_name\"=" + textComponent(name, context));
        }
        if (props.containsKey("item_name")) {
            components.add("\"minecraft:item_name\"=" + textComponent(props.get("item_name"), context));
        }
        if (props.containsKey("enchantments")) {
            components.add("\"minecraft:enchantments\"=" + enchantmentComponent(props.get("enchantments"), context));
        }
        if (props.containsKey("stored_enchantments")) {
            components.add("\"minecraft:stored_enchantments\"=" + enchantmentComponent(props.get("stored_enchantments"), context));
        }
        if (props.containsKey("potion_contents")) {
            components.add("\"minecraft:potion_contents\"=" + potionContentsComponent(props.get("potion_contents"), context));
        }

        return String.join(",", components);
    }

    private static String potionContentsComponent(String rawPotionContents, ActionContext context) {
        String value = replacePotionEffectTemplates(replaceLegacyTemplates(stripParens(rawPotionContents), context), context);
        value = namespacePotionIds(value);
        return "{" + toSnbt(value) + "}";
    }

    private static String replacePotionEffectTemplates(String value, ActionContext context) {
        if (value.contains("#randPotion")) {
            String[] potions = {
                    "minecraft:fire_resistance",
                    "minecraft:harming",
                    "minecraft:healing",
                    "minecraft:invisibility",
                    "minecraft:leaping",
                    "minecraft:night_vision",
                    "minecraft:poison",
                    "minecraft:regeneration",
                    "minecraft:slow_falling",
                    "minecraft:slowness",
                    "minecraft:strength",
                    "minecraft:swiftness",
                    "minecraft:water_breathing",
                    "minecraft:weakness"
            };
            value = value.replace("#randPotion", "\"" + potions[context.random().nextInt(potions.length)] + "\"");
        }

        if (value.contains("#luckyPotionEffects")) {
            value = value.replace("#luckyPotionEffects", randomPotionEffects(true, context.random()));
        }

        if (value.contains("#unluckyPotionEffects")) {
            value = value.replace("#unluckyPotionEffects", randomPotionEffects(false, context.random()));
        }

        return value;
    }

    private static final String[] POSITIVE_POTION_EFFECTS = {
            "minecraft:speed",
            "minecraft:haste",
            "minecraft:strength",
            "minecraft:instant_health",
            "minecraft:jump_boost",
            "minecraft:regeneration",
            "minecraft:resistance",
            "minecraft:fire_resistance",
            "minecraft:water_breathing",
            "minecraft:invisibility",
            "minecraft:night_vision",
            "minecraft:absorption",
            "minecraft:saturation",
            "minecraft:glowing"
    };

    private static final String[] NEGATIVE_POTION_EFFECTS = {
            "minecraft:slowness",
            "minecraft:instant_damage",
            "minecraft:blindness",
            "minecraft:hunger",
            "minecraft:weakness",
            "minecraft:poison",
            "minecraft:wither",
            "minecraft:unluck"
    };

    private static String randomPotionEffects(boolean positive, RandomSource random) {
        String[] pool = positive ? POSITIVE_POTION_EFFECTS : NEGATIVE_POTION_EFFECTS;
        int count = positive ? 7 + random.nextInt(4) : 5 + random.nextInt(3);
        List<Integer> remaining = new ArrayList<>();
        for (int index = 0; index < pool.length; index++) {
            remaining.add(index);
        }

        StringBuilder effects = new StringBuilder("[");
        int chosen = 0;

        while (chosen < count && !remaining.isEmpty()) {
            int pick = random.nextInt(remaining.size());
            String effectId = pool[remaining.remove(pick)];

            if (chosen > 0) {
                effects.append(',');
            }
            effects.append(randomPotionEffectInstance(effectId, random));
            chosen++;
        }

        effects.append(']');
        return effects.toString();
    }

    private static String randomPotionEffectInstance(String effectId, RandomSource random) {
        int amplifier = random.nextInt(4);
        boolean instant = effectId.contains("instant");
        int duration = 0;

        if (!instant) {
            int minDuration = 3200;
            int maxDuration = 9600;
            duration = minDuration + random.nextInt(maxDuration - minDuration + 1);
        }

        return "{id:\"" + effectId + "\",amplifier:" + amplifier + "b,duration:" + duration + ",ambient:0b,show_particles:1b,show_icon:1b}";
    }

    private static String namespacePotionIds(String value) {
        Matcher matcher = Pattern.compile("(?<![A-Za-z0-9_])potion=(?:\"([a-z0-9_./:-]+)\"|([a-z0-9_./:-]+))").matcher(value);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String id = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            if (!id.contains(":")) {
                id = "minecraft:" + id;
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement("potion=\"" + id + "\""));
        }

        matcher.appendTail(result);
        return result.toString();
    }

    private static String convertLegacyResourceFields(String value) {
        value = replaceResourceField(value, "id");
        value = replaceResourceField(value, "Name");
        value = replaceResourceField(value, "profession");
        value = replaceResourceField(value, "type");
        return value;
    }

    private static String replaceResourceField(String value, String field) {
        Matcher matcher = Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(field) + "=([a-z0-9_./:-]+)").matcher(value);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String id = matcher.group(1);
            if (!id.contains(":")) {
                id = "minecraft:" + id;
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(field + "=\"" + id + "\""));
        }

        matcher.appendTail(result);
        return result.toString();
    }

    private static String convertLegacyBlockStateNames(String value) {
        Matcher matcher = Pattern.compile("BlockState=\\(Name=([a-z0-9_:.\\-/]+)\\)").matcher(value);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String id = matcher.group(1);
            if (!id.contains(":")) {
                id = "minecraft:" + id;
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement("BlockState=(Name=\"" + id + "\")"));
        }

        matcher.appendTail(result);
        return result.toString();
    }

    private static String toSnbt(String value) {
        StringBuilder builder = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' && (i == 0 || value.charAt(i - 1) != '\\')) {
                quoted = !quoted;
                builder.append(c);
            } else if (!quoted && c == '=') {
                builder.append(':');
            } else if (!quoted && c == '(') {
                builder.append('{');
            } else if (!quoted && c == ')') {
                builder.append('}');
            } else {
                builder.append(c);
            }
        }

        return builder.toString();
    }

    private static int findMatchingParen(String value, int openIndex) {
        int depth = 0;
        boolean quoted = false;

        for (int i = openIndex; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' && (i == 0 || value.charAt(i - 1) != '\\')) {
                quoted = !quoted;
            } else if (!quoted && c == '(') {
                depth++;
            } else if (!quoted && c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }

        return -1;
    }

    private static String unquote(String value) {
        if (value != null && value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static String formatRelative(double value) {
        if (value == 0.0) {
            return "~";
        }

        return "~" + formatNumber(value);
    }

    private static int getInt(JsonObject object, String key, int fallback, RandomSource random) {
        return object.has(key) ? (int) Math.round(evaluateNumber(object.get(key), random)) : fallback;
    }

    private static int getInt(JsonObject object, String key, int fallback, ActionContext context) {
        if (!object.has(key)) {
            return fallback;
        }

        return (int) Math.round(evaluateNumberOrFallback(object.get(key), fallback, context.child("." + key)));
    }

    private static double getDouble(JsonObject object, String key, double fallback, RandomSource random) {
        return object.has(key) ? evaluateNumber(object.get(key), random) : fallback;
    }

    private static double getDouble(JsonObject object, String key, double fallback, ActionContext context) {
        if (!object.has(key)) {
            return fallback;
        }

        return evaluateNumberOrFallback(object.get(key), fallback, context.child("." + key));
    }

    private static String getString(JsonObject object, String key, String fallback, RandomSource random) {
        return object.has(key) ? evaluateString(object.get(key), random) : fallback;
    }

    private static double evaluateNumber(JsonElement element, RandomSource random) {
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsDouble();
        }

        String value = evaluateString(element, random).trim();
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Expected number or #random(x, y), got '" + value + "'", exception);
        }
    }

    private static double evaluateNumberOrFallback(JsonElement element, double fallback, ActionContext context) {
        if (element == null || element.isJsonNull()) {
            return fallback;
        }

        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsDouble();
        }

        String value = evaluateString(element, context).trim();
        if (value.isEmpty()) {
            Additions.LOGGER.warn("Action {} had empty number at {}; using fallback {}", context.actionId(), context.path(), fallback);
            return fallback;
        }

        try {
            return evaluateArithmeticExpression(value);
        } catch (NumberFormatException exception) {
            Additions.LOGGER.warn("Action {} had invalid number '{}' at {}; using fallback {}", context.actionId(), value, context.path(), fallback);
            return fallback;
        }
    }

    private static String evaluateString(JsonElement element, ActionContext context) {
        return replaceLegacyTemplates(replaceRandom(element.getAsString(), context.random()), context);
    }

    private static String evaluateString(JsonElement element, RandomSource random) {
        return replaceRandom(element.getAsString(), random);
    }

    private static String replaceRandom(String value, RandomSource random) {
        Matcher matcher = RANDOM_PATTERN.matcher(value);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            double min = Double.parseDouble(matcher.group(1));
            double max = Double.parseDouble(matcher.group(2));
            double rolled = min + random.nextDouble() * (max - min);
            matcher.appendReplacement(result, Matcher.quoteReplacement(formatNumber(rolled)));
        }

        matcher.appendTail(result);
        return result.toString();
    }

    private static String formatNumber(double value) {
        if (value == Math.rint(value)) {
            return Long.toString(Math.round(value));
        }

        return Double.toString(value);
    }

    private static double parseCalcScalar(String expression, ActionContext context) {
        String resolved = applyTemplatesForCalc(expression, context);
        resolved = replaceCalc(resolved, context);
        if (resolved.isEmpty()) {
            return 0.0;
        }

        return evaluateArithmeticExpression(resolved);
    }

    private static final class VectorParseException extends IllegalArgumentException {
        private VectorParseException(String message) {
            super(message);
        }
    }

    private static final class VectorArithmeticParser {
        private final String input;
        private final ActionContext context;
        private int index;

        private VectorArithmeticParser(String input, ActionContext context) {
            this.input = input;
            this.context = context;
            this.index = 0;
        }

        private double[] parse() {
            double[] value = parseExpression();
            skipWhitespace();
            if (index < input.length()) {
                throw new VectorParseException("Unexpected trailing input at index " + index);
            }

            return value;
        }

        private double[] parseExpression() {
            double[] value = parseTerm();
            while (index < input.length()) {
                skipWhitespace();
                if (index >= input.length()) {
                    break;
                }

                char operator = input.charAt(index);
                if (operator == '+') {
                    index++;
                    value = add(value, parseTerm());
                } else if (operator == '-') {
                    index++;
                    value = subtract(value, parseTerm());
                } else {
                    break;
                }
            }

            return value;
        }

        private double[] parseTerm() {
            double[] value = parseUnary();
            while (true) {
                skipWhitespace();
                if (index >= input.length() || input.charAt(index) != '*') {
                    break;
                }

                index++;
                double scale = parseScalarToken();
                value = scaleLookVector(value, scale);
            }

            return value;
        }

        private double[] parseUnary() {
            skipWhitespace();
            if (index < input.length() && input.charAt(index) == '-') {
                index++;
                return negate(parseUnary());
            }

            if (index < input.length() && input.charAt(index) == '+') {
                index++;
                return parseUnary();
            }

            return parsePrimary();
        }

        private double[] parsePrimary() {
            skipWhitespace();
            if (index < input.length() && input.charAt(index) == '[') {
                return parseVectorLiteral();
            }

            if (input.startsWith("#pLookVector", index)) {
                return parseLookVector();
            }

            throw new VectorParseException("Expected vector literal or #pLookVector at index " + index);
        }

        private double[] parseVectorLiteral() {
            expect('[');
            double x = parseScalarComponent();
            expect(',');
            double y = parseScalarComponent();
            expect(',');
            double z = parseScalarComponent();
            expect(']');
            return new double[] {x, y, z};
        }

        private double[] parseLookVector() {
            index += "#pLookVector".length();
            double scale = 1.0;
            skipWhitespace();
            if (index < input.length() && input.charAt(index) == '*') {
                index++;
                scale = parseScalarToken();
            }

            return scaleLookVector(playerLookVector(context.player()), scale);
        }

        private double parseScalarComponent() {
            skipWhitespace();
            int start = index;
            int depth = 0;
            while (index < input.length()) {
                char character = input.charAt(index);
                if (character == '[') {
                    depth++;
                } else if (character == ']' && depth == 0) {
                    // The closing bracket belongs to the surrounding vector
                    // literal, not to its final scalar component.
                    break;
                } else if (character == ']') {
                    depth--;
                } else if (character == ',' && depth == 0) {
                    break;
                }

                index++;
            }

            return parseCalcScalar(input.substring(start, index).trim(), context);
        }

        private double parseScalarToken() {
            skipWhitespace();
            int start = index;
            int bracketDepth = 0;
            while (index < input.length()) {
                char character = input.charAt(index);
                if (character == '[') {
                    bracketDepth++;
                } else if (character == ']') {
                    bracketDepth--;
                } else if (bracketDepth == 0 && (character == '+' || character == '-')) {
                    break;
                }

                index++;
            }

            return parseCalcScalar(input.substring(start, index).trim(), context);
        }

        private void expect(char expected) {
            skipWhitespace();
            if (index >= input.length() || input.charAt(index) != expected) {
                throw new VectorParseException("Expected '" + expected + "' at index " + index);
            }

            index++;
        }

        private void skipWhitespace() {
            while (index < input.length() && Character.isWhitespace(input.charAt(index))) {
                index++;
            }
        }

        private static double[] add(double[] left, double[] right) {
            return new double[] {left[0] + right[0], left[1] + right[1], left[2] + right[2]};
        }

        private static double[] subtract(double[] left, double[] right) {
            return new double[] {left[0] - right[0], left[1] - right[1], left[2] - right[2]};
        }

        private static double[] negate(double[] vector) {
            return new double[] {-vector[0], -vector[1], -vector[2]};
        }
    }

    private static final class ArithmeticParser {
        private final String input;
        private int index;

        private ArithmeticParser(String input) {
            this.input = input.replaceAll("\\s+", "");
            this.index = 0;
        }

        private double parse() {
            double value = parseExpression();
            if (index < input.length()) {
                throw new NumberFormatException("Unexpected trailing input at index " + index);
            }
            return value;
        }

        private double parseExpression() {
            double value = parseTerm();
            while (index < input.length()) {
                char operator = input.charAt(index);
                if (operator == '+') {
                    index++;
                    value += parseTerm();
                } else if (operator == '-') {
                    index++;
                    value -= parseTerm();
                } else {
                    break;
                }
            }
            return value;
        }

        private double parseTerm() {
            double value = parseUnary();
            while (index < input.length()) {
                char operator = input.charAt(index);
                if (operator == '*') {
                    index++;
                    value *= parseUnary();
                } else if (operator == '/') {
                    index++;
                    value /= parseUnary();
                } else {
                    break;
                }
            }
            return value;
        }

        private double parseUnary() {
            if (index < input.length() && input.charAt(index) == '-') {
                index++;
                return -parseUnary();
            }
            if (index < input.length() && input.charAt(index) == '+') {
                index++;
                return parseUnary();
            }
            return parsePrimary();
        }

        private double parsePrimary() {
            if (index < input.length() && input.charAt(index) == '(') {
                index++;
                double value = parseExpression();
                if (index >= input.length() || input.charAt(index) != ')') {
                    throw new NumberFormatException("Missing closing parenthesis");
                }
                index++;
                return value;
            }

            int start = index;
            while (index < input.length()) {
                char character = input.charAt(index);
                if ((character >= '0' && character <= '9') || character == '.') {
                    index++;
                    continue;
                }
                break;
            }

            if (start == index) {
                throw new NumberFormatException("Expected number at index " + index);
            }

            return Double.parseDouble(input.substring(start, index));
        }
    }

    private record RandomEnchantment(String id, int maxLevel) {
    }
}
