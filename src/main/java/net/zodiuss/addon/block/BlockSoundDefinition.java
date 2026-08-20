package net.zodiuss.addon.block;

public sealed interface BlockSoundDefinition permits BlockSoundDefinition.Preset, BlockSoundDefinition.Custom {
    record Preset(String name) implements BlockSoundDefinition {
    }

    record Custom(
            float volume,
            float pitch,
            String breakSound,
            String stepSound,
            String placeSound,
            String hitSound,
            String fallSound
    ) implements BlockSoundDefinition {
    }
}
