package net.zodiuss.addon;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.zodiuss.addon.action.AdditionsActionDefinition;
import net.zodiuss.addon.action.structure.AddonStructureRegistry;
import net.zodiuss.addon.block.AdditionsBlockDefinition;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.recipe.AdditionsRecipeDefinition;
import net.zodiuss.addon.tab.AdditionsTabDefinition;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class AddonRegistry {
    private static final List<AdditionsAddon> ADDONS = new ArrayList<>();
    private static final Map<String, AdditionsAddon> ADDONS_BY_ID = new LinkedHashMap<>();
    private static final Map<String, AdditionsBlockDefinition> BLOCKS_BY_ID = new LinkedHashMap<>();
    private static final Map<String, AdditionsItemDefinition> ITEMS_BY_ID = new LinkedHashMap<>();
    private static final Map<String, AdditionsActionDefinition> ACTIONS_BY_ID = new LinkedHashMap<>();
    private static final Map<String, AdditionsAddon> BLOCK_OWNERS = new LinkedHashMap<>();
    private static final Map<String, AdditionsAddon> ITEM_OWNERS = new LinkedHashMap<>();
    private static final Map<String, AdditionsAddon> ACTION_OWNERS = new LinkedHashMap<>();
    private static final Map<Block, AdditionsBlockDefinition> BLOCKS_BY_BLOCK = new LinkedHashMap<>();
    private static final Map<Item, AdditionsItemDefinition> ITEMS_BY_ITEM = new LinkedHashMap<>();
    private static final Map<String, AdditionsTabDefinition> TABS_BY_ID = new LinkedHashMap<>();
    private static final Map<String, AdditionsAddon> TAB_OWNERS = new LinkedHashMap<>();
    private static final Map<String, AdditionsRecipeDefinition> RECIPES_BY_ID = new LinkedHashMap<>();
    private static final Map<String, AdditionsAddon> RECIPE_OWNERS = new LinkedHashMap<>();

    private AddonRegistry() {
    }

    public static void loadFromGameDirectory() {
        closeAddons();
        Path addonsDirectory = FabricLoader.getInstance().getGameDir().resolve(AddonLoader.ADDONS_DIRECTORY);
        List<AdditionsAddon> discovered = AddonLoader.discover(addonsDirectory);
        ADDONS.addAll(discovered);

        for (AdditionsAddon addon : discovered) {
            ADDONS_BY_ID.put(addon.config().identifier(), addon);
        }
    }

    static boolean isBlockOrItemIdentifierTaken(String identifier) {
        return BLOCKS_BY_ID.containsKey(identifier) || ITEMS_BY_ID.containsKey(identifier);
    }

    static boolean isActionIdentifierTaken(String identifier) {
        return ACTIONS_BY_ID.containsKey(identifier);
    }

    static boolean isTabIdentifierTaken(String identifier) {
        return TABS_BY_ID.containsKey(identifier);
    }

    static boolean isRecipeIdentifierTaken(String identifier) {
        return RECIPES_BY_ID.containsKey(identifier);
    }

    static boolean registerTabIdentifier(AdditionsTabDefinition tab, AdditionsAddon addon) {
        String tabIdentifier = tab.identifier();
        if (TABS_BY_ID.containsKey(tabIdentifier)) {
            return false;
        }

        TABS_BY_ID.put(tabIdentifier, tab);
        TAB_OWNERS.put(tabIdentifier, addon);
        return true;
    }

    static boolean registerBlockIdentifier(AdditionsBlockDefinition block, AdditionsAddon addon) {
        String blockIdentifier = block.identifier();
        if (isBlockOrItemIdentifierTaken(blockIdentifier)) {
            return false;
        }

        BLOCKS_BY_ID.put(blockIdentifier, block);
        BLOCK_OWNERS.put(blockIdentifier, addon);
        return true;
    }

    static boolean registerItemIdentifier(AdditionsItemDefinition item, AdditionsAddon addon) {
        String itemIdentifier = item.identifier();
        if (isBlockOrItemIdentifierTaken(itemIdentifier)) {
            return false;
        }

        ITEMS_BY_ID.put(itemIdentifier, item);
        ITEM_OWNERS.put(itemIdentifier, addon);
        return true;
    }

    static boolean registerActionIdentifier(AdditionsActionDefinition action, AdditionsAddon addon) {
        String actionIdentifier = action.name();
        if (isActionIdentifierTaken(actionIdentifier)) {
            return false;
        }

        ACTIONS_BY_ID.put(actionIdentifier, action);
        ACTION_OWNERS.put(actionIdentifier, addon);
        return true;
    }

    static boolean registerRecipeIdentifier(AdditionsRecipeDefinition recipe, AdditionsAddon addon) {
        String recipeIdentifier = recipe.identifier();
        if (isRecipeIdentifierTaken(recipeIdentifier)) {
            return false;
        }

        RECIPES_BY_ID.put(recipeIdentifier, recipe);
        RECIPE_OWNERS.put(recipeIdentifier, addon);
        return true;
    }

    public static void bindBlock(AdditionsBlockDefinition definition, Block block) {
        BLOCKS_BY_BLOCK.put(block, definition);
    }

    public static void bindItem(AdditionsItemDefinition definition, Item item) {
        ITEMS_BY_ITEM.put(item, definition);
    }

    public static List<AdditionsAddon> getAddons() {
        return Collections.unmodifiableList(ADDONS);
    }

    public static Optional<AdditionsAddon> getAddon(String identifier) {
        return Optional.ofNullable(ADDONS_BY_ID.get(identifier));
    }

    public static Optional<AdditionsBlockDefinition> getBlockDefinition(String identifier) {
        return Optional.ofNullable(BLOCKS_BY_ID.get(identifier));
    }

    public static Optional<AdditionsItemDefinition> getItemDefinition(String identifier) {
        return Optional.ofNullable(ITEMS_BY_ID.get(identifier));
    }

    public static Optional<AdditionsActionDefinition> getActionDefinition(String identifier) {
        return Optional.ofNullable(ACTIONS_BY_ID.get(identifier));
    }

    public static Optional<AdditionsAddon> getAddonForBlock(String blockIdentifier) {
        return Optional.ofNullable(BLOCK_OWNERS.get(blockIdentifier));
    }

    public static Optional<AdditionsAddon> getAddonForItem(String itemIdentifier) {
        return Optional.ofNullable(ITEM_OWNERS.get(itemIdentifier));
    }

    public static Optional<AdditionsAddon> getAddonForAction(String actionIdentifier) {
        return Optional.ofNullable(ACTION_OWNERS.get(actionIdentifier));
    }

    public static Optional<AdditionsBlockDefinition> getBlockDefinition(Block block) {
        return Optional.ofNullable(BLOCKS_BY_BLOCK.get(block));
    }

    public static Optional<AdditionsItemDefinition> getItemDefinition(Item item) {
        return Optional.ofNullable(ITEMS_BY_ITEM.get(item));
    }

    public static Optional<AdditionsTabDefinition> getTabDefinition(String identifier) {
        return Optional.ofNullable(TABS_BY_ID.get(identifier));
    }

    public static Optional<AdditionsAddon> getAddonForTab(String tabIdentifier) {
        return Optional.ofNullable(TAB_OWNERS.get(tabIdentifier));
    }

    private static void closeAddons() {
        for (AdditionsAddon addon : ADDONS) {
            try {
                addon.close();
            } catch (IOException exception) {
                net.zodiuss.Additions.LOGGER.warn("Failed to close additions addon '{}'", addon.config().identifier(), exception);
            }
        }

        ADDONS.clear();
        ADDONS_BY_ID.clear();
        BLOCKS_BY_ID.clear();
        ITEMS_BY_ID.clear();
        ACTIONS_BY_ID.clear();
        BLOCK_OWNERS.clear();
        ITEM_OWNERS.clear();
        ACTION_OWNERS.clear();
        BLOCKS_BY_BLOCK.clear();
        ITEMS_BY_ITEM.clear();
        TABS_BY_ID.clear();
        TAB_OWNERS.clear();
        RECIPES_BY_ID.clear();
        RECIPE_OWNERS.clear();
        AddonStructureRegistry.clear();
    }
}
