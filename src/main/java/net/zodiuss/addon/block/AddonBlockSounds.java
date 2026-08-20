package net.zodiuss.addon.block;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class AddonBlockSounds {
    private static final float DEFAULT_VOLUME = 1.0F;
    private static final float DEFAULT_PITCH = 1.0F;
    private static final Map<String, SoundType> PRESETS = loadPresets();
    private static final Map<BlockSoundDefinition.Custom, SoundType> CUSTOM_CACHE = new HashMap<>();

    private AddonBlockSounds() {
    }

    public static SoundType resolve(BlockSoundDefinition sound) {
        if (sound == null) {
            return SoundType.STONE;
        }

        if (sound instanceof BlockSoundDefinition.Preset preset) {
            return resolvePreset(preset.name());
        }

        return CUSTOM_CACHE.computeIfAbsent((BlockSoundDefinition.Custom) sound, AddonBlockSounds::buildCustom);
    }

    private static SoundType resolvePreset(String name) {
        SoundType soundType = PRESETS.get(normalizePresetName(name));
        if (soundType == null) {
            throw new IllegalStateException("Unknown block sound preset '" + name + "'");
        }

        return soundType;
    }

    private static SoundType buildCustom(BlockSoundDefinition.Custom custom) {
        try {
            return new SoundType(
                    custom.volume(),
                    custom.pitch(),
                    resolveSoundEvent(custom.breakSound(), "break"),
                    resolveSoundEvent(custom.stepSound(), "step"),
                    resolveSoundEvent(custom.placeSound(), "place"),
                    resolveSoundEvent(custom.hitSound(), "hit"),
                    resolveSoundEvent(custom.fallSound(), "fall")
            );
        } catch (IOException exception) {
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    private static SoundEvent resolveSoundEvent(String soundId, String fieldName) throws IOException {
        Identifier identifier = parseSoundId(soundId);
        SoundEvent soundEvent = BuiltInRegistries.SOUND_EVENT.getValue(identifier);
        if (soundEvent == null) {
            throw new IOException("Unknown sound event '" + soundId + "' for sound." + fieldName);
        }

        return soundEvent;
    }

    private static Identifier parseSoundId(String soundId) throws IOException {
        Identifier identifier = Identifier.tryParse(soundId);
        if (identifier == null) {
            throw new IOException("Sound event '" + soundId + "' is not a valid identifier");
        }

        return identifier;
    }

    private static String normalizePresetName(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    private static Map<String, SoundType> loadPresets() {
        Map<String, SoundType> presets = new HashMap<>();

        for (Field field : SoundType.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || field.getType() != SoundType.class) {
                continue;
            }

            try {
                SoundType soundType = (SoundType) field.get(null);
                if (soundType != null) {
                    presets.put(field.getName().toLowerCase(Locale.ROOT), soundType);
                }
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Failed to read SoundType preset: " + field.getName(), exception);
            }
        }

        return Map.copyOf(presets);
    }

    static BlockSoundDefinition parse(com.google.gson.JsonElement element) throws IOException {
        if (element.isJsonPrimitive()) {
            String name = element.getAsString().trim();
            if (name.isEmpty()) {
                throw new IOException("Block definition field 'sound' must not be empty");
            }

            if (!PRESETS.containsKey(normalizePresetName(name))) {
                throw new IOException("Unknown block sound preset '" + name + "'");
            }

            return new BlockSoundDefinition.Preset(name);
        }

        if (!element.isJsonObject()) {
            throw new IOException("Block definition field 'sound' must be a string or object");
        }

        com.google.gson.JsonObject object = element.getAsJsonObject();
        float volume = parseOptionalFloat(object, "volume", DEFAULT_VOLUME);
        float pitch = parseOptionalFloat(object, "pitch", DEFAULT_PITCH);

        return new BlockSoundDefinition.Custom(
                volume,
                pitch,
                requireSoundField(object, "break"),
                requireSoundField(object, "step"),
                requireSoundField(object, "place"),
                requireSoundField(object, "hit"),
                requireSoundField(object, "fall")
        );
    }

    private static float parseOptionalFloat(com.google.gson.JsonObject json, String key, float defaultValue) throws IOException {
        if (!json.has(key)) {
            return defaultValue;
        }

        if (!json.get(key).isJsonPrimitive() || !json.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IOException("Block definition field 'sound." + key + "' must be a number");
        }

        return json.get(key).getAsFloat();
    }

    private static String requireSoundField(com.google.gson.JsonObject json, String key) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) {
            throw new IOException("Block definition field 'sound." + key + "' is required and must be a string");
        }

        String value = json.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("Block definition field 'sound." + key + "' must not be empty");
        }

        return value;
    }
}
