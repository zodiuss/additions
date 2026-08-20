package net.zodiuss.addon.action.runtime;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryOps;
import net.zodiuss.Additions;

public final class ActionMessages {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private ActionMessages() {
    }

    public static Component parse(String message, RegistryAccess registryAccess) {
        try {
            net.kyori.adventure.text.Component adventure = MINI_MESSAGE.deserialize(message);
            return fromAdventure(adventure, registryAccess);
        } catch (RuntimeException exception) {
            Additions.LOGGER.warn("Failed to parse action message '{}'; using plain text", message, exception);
            return Component.literal(message);
        }
    }

    public static String toJsonString(String message, RegistryAccess registryAccess) {
        return ComponentSerialization.CODEC
                .encodeStart(RegistryOps.create(JsonOps.INSTANCE, registryAccess), parse(message, registryAccess))
                .getOrThrow(error -> new IllegalStateException("Invalid message component: " + error))
                .toString();
    }

    public static boolean usesFormattedText(String message) {
        return message.contains("<");
    }

    private static Component fromAdventure(net.kyori.adventure.text.Component adventure, RegistryAccess registryAccess) {
        var json = JsonParser.parseString(GsonComponentSerializer.gson().serialize(adventure));
        return ComponentSerialization.CODEC
                .parse(RegistryOps.create(JsonOps.INSTANCE, registryAccess), json)
                .getOrThrow(error -> new IllegalStateException("Invalid message component: " + error));
    }
}
