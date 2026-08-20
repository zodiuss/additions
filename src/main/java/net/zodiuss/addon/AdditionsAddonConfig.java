package net.zodiuss.addon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public record AdditionsAddonConfig(String name, String identifier) {
    private static final String CONFIG_FILE = "additions.config.json";

    public static AdditionsAddonConfig parse(Path addonRoot) throws IOException {
        Path configPath = addonRoot.resolve(CONFIG_FILE);
        if (!Files.isRegularFile(configPath)) {
            throw new IOException("Missing " + CONFIG_FILE + " in " + addonRoot);
        }

        try (BufferedReader reader = Files.newBufferedReader(configPath)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            String name = requireString(json, "name");
            String identifier = requireString(json, "identifier");
            return new AdditionsAddonConfig(name, identifier);
        }
    }

    private static String requireString(JsonObject json, String key) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) {
            throw new IOException("additions.config.json is missing required string field '" + key + "'");
        }

        String value = json.get(key).getAsString().trim();
        if (value.isEmpty()) {
            throw new IOException("additions.config.json field '" + key + "' must not be empty");
        }

        return value;
    }
}
