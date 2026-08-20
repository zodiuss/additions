package net.zodiuss.addon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.zodiuss.Additions;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

public final class AddonContentPersistence {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "registered_content.json";

    private final Set<String> items = new TreeSet<>();
    private final Set<String> blocks = new TreeSet<>();

    private AddonContentPersistence() {
    }

    public static AddonContentPersistence load() {
        AddonContentPersistence persistence = new AddonContentPersistence();
        Path file = persistenceFile();

        if (!Files.isRegularFile(file)) {
            return persistence;
        }

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            persistence.items.addAll(readStringSet(json, "items"));
            persistence.blocks.addAll(readStringSet(json, "blocks"));
        } catch (IOException | RuntimeException exception) {
            Additions.LOGGER.warn("Failed to load additions content persistence from {}", file, exception);
        }

        return persistence;
    }

    public void save() {
        Path file = persistenceFile();

        try {
            Files.createDirectories(file.getParent());
            JsonObject json = new JsonObject();
            json.add("items", GSON.toJsonTree(items));
            json.add("blocks", GSON.toJsonTree(blocks));

            try (BufferedWriter writer = Files.newBufferedWriter(file)) {
                GSON.toJson(json, writer);
            }
        } catch (IOException exception) {
            Additions.LOGGER.warn("Failed to save additions content persistence to {}", file, exception);
        }
    }

    public Set<String> knownItems() {
        return Collections.unmodifiableSet(items);
    }

    public Set<String> knownBlocks() {
        return Collections.unmodifiableSet(blocks);
    }

    public void markItem(String identifier) {
        items.add(Additions.normalizePath(identifier));
    }

    public void markBlock(String identifier) {
        blocks.add(Additions.normalizePath(identifier));
    }

    private static Path persistenceFile() {
        return FabricLoader.getInstance().getConfigDir().resolve(Additions.MOD_ID).resolve(FILE_NAME);
    }

    private static Set<String> readStringSet(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonArray()) {
            return Set.of();
        }

        Set<String> values = new HashSet<>();
        json.getAsJsonArray(key).forEach(element -> {
            if (element.isJsonPrimitive()) {
                String value = element.getAsString().trim();
                if (!value.isEmpty()) {
                    values.add(Additions.normalizePath(value));
                }
            }
        });

        return values;
    }
}
