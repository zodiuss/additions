package net.zodiuss.creative;

import com.google.gson.JsonElement;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.zodiuss.Additions;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.AdditionsAddon;
import net.zodiuss.addon.item.AddonItemStacks;
import net.zodiuss.addon.tab.AdditionsTabDefinition;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class AddonCreativeTabs {
    private static final Map<CreativeModeTab.Row, Integer> NEXT_AUTO_COLUMN = new EnumMap<>(CreativeModeTab.Row.class);

    private AddonCreativeTabs() {
    }

    public static void register() {
        NEXT_AUTO_COLUMN.clear();
        NEXT_AUTO_COLUMN.put(CreativeModeTab.Row.TOP, 0);
        NEXT_AUTO_COLUMN.put(CreativeModeTab.Row.BOTTOM, 0);

        for (AdditionsAddon addon : AddonRegistry.getAddons()) {
            for (AdditionsTabDefinition tab : addon.tabs()) {
                registerTab(addon, tab);
            }
        }
    }

    private static void registerTab(AdditionsAddon addon, AdditionsTabDefinition tab) {
        List<JsonElement> displayItems = tab.items();
        JsonElement icon = tab.icon();
        int column = tab.column() != null ? tab.column() : allocateColumn(tab.row());
        ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(
                Registries.CREATIVE_MODE_TAB,
                Additions.id(tab.identifier())
        );

        CreativeModeTab creativeTab = CreativeModeTab.builder(tab.row(), column)
                .title(Component.translatable(tab.translationKey()))
                .icon(() -> parseIcon(icon, tab.identifier() + " icon"))
                .displayItems((parameters, output) -> {
                    for (JsonElement element : displayItems) {
                        parseTabItem(element, tab.identifier()).ifPresent(output::accept);
                    }
                })
                .build();

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tabKey.identifier(), creativeTab);

        Additions.LOGGER.info(
                "Registered creative tab '{}' as {} from addon {}",
                tab.name(),
                tabKey.identifier(),
                addon.config().identifier()
        );
    }

    private static ItemStack parseIcon(JsonElement element, String context) {
        return parseTabItem(element, context).orElse(Items.BARRIER.getDefaultInstance());
    }

    private static Optional<ItemStack> parseTabItem(JsonElement element, String context) {
        Optional<ItemStack> stack = AddonItemStacks.tryParse(element);
        if (stack.isEmpty()) {
            Additions.LOGGER.warn("Skipping unknown item entry in {}: {}", context, element);
        }

        return stack;
    }

    private static int allocateColumn(CreativeModeTab.Row row) {
        int column = NEXT_AUTO_COLUMN.get(row);
        NEXT_AUTO_COLUMN.put(row, column + 1);
        return column;
    }
}
