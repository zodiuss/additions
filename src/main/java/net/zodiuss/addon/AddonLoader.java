package net.zodiuss.addon;

import net.zodiuss.Additions;
import net.zodiuss.addon.action.AdditionsActionDefinition;
import net.zodiuss.addon.action.AdditionsActionDefinitions;
import net.zodiuss.addon.block.AdditionsBlockDefinition;
import net.zodiuss.addon.block.AdditionsBlockDefinitions;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.item.AdditionsItemDefinitions;
import net.zodiuss.addon.action.structure.AddonStructureRegistry;
import net.zodiuss.addon.recipe.AdditionsRecipeDefinition;
import net.zodiuss.addon.recipe.AdditionsRecipeDefinitions;
import net.zodiuss.addon.tab.AdditionsTabDefinition;
import net.zodiuss.addon.tab.AdditionsTabDefinitions;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class AddonLoader {
    public static final String ADDONS_DIRECTORY = "addons";
    private static final String CONFIG_FILE = "additions.config.json";

    private AddonLoader() {
    }

    public static List<AdditionsAddon> discover(Path addonsDirectory) {
        List<AdditionsAddon> addons = new ArrayList<>();
        if (!Files.isDirectory(addonsDirectory)) {
            return addons;
        }

        Map<String, Path> folderAddons = new HashMap<>();
        try (Stream<Path> entries = Files.list(addonsDirectory)) {
            for (Path entry : entries.toList()) {
                String fileName = entry.getFileName().toString();
                if (Files.isDirectory(entry)) {
                    loadFolderAddon(entry, fileName, addons, folderAddons);
                } else if (fileName.endsWith(".zip")) {
                    loadZipAddon(entry, fileName, addons, folderAddons);
                }
            }
        } catch (IOException exception) {
            Additions.LOGGER.warn("Failed to scan addons directory {}", addonsDirectory, exception);
        }

        return addons;
    }

    private static void loadFolderAddon(Path entry, String sourceName, List<AdditionsAddon> addons, Map<String, Path> folderAddons) {
        Path configPath = entry.resolve(CONFIG_FILE);
        if (!Files.isRegularFile(configPath)) {
            return;
        }

        try {
            AdditionsAddonConfig config = AdditionsAddonConfig.parse(entry);
            List<AdditionsActionDefinition> actions = AdditionsActionDefinitions.load(entry);
            Set<String> actionNames = toActionNames(actions);
            List<AdditionsBlockDefinition> blocks = AdditionsBlockDefinitions.load(entry);
            List<AdditionsItemDefinition> items = AdditionsItemDefinitions.load(entry, actionNames);
            List<AdditionsTabDefinition> tabs = AdditionsTabDefinitions.load(entry);
            List<AdditionsRecipeDefinition> recipes = AdditionsRecipeDefinitions.load(entry);
            registerAddon(new AdditionsAddon(sourceName, entry, null, config, blocks, actions, items, tabs, recipes), addons, folderAddons);
        } catch (IOException exception) {
            Additions.LOGGER.warn("Failed to load additions addon folder '{}'", sourceName, exception);
        } catch (RuntimeException exception) {
            Additions.LOGGER.warn("Failed to load additions addon folder '{}'", sourceName, exception);
        }
    }

    private static void loadZipAddon(Path zipPath, String sourceName, List<AdditionsAddon> addons, Map<String, Path> folderAddons) {
        try {
            FileSystem zipFileSystem = FileSystems.newFileSystem(zipPath, Map.of());
            Path root = zipFileSystem.getPath("/");
            if (!Files.isRegularFile(root.resolve(CONFIG_FILE))) {
                zipFileSystem.close();
                return;
            }

            AdditionsAddonConfig config = AdditionsAddonConfig.parse(root);
            List<AdditionsActionDefinition> actions = AdditionsActionDefinitions.load(root);
            Set<String> actionNames = toActionNames(actions);
            List<AdditionsBlockDefinition> blocks = AdditionsBlockDefinitions.load(root);
            List<AdditionsItemDefinition> items = AdditionsItemDefinitions.load(root, actionNames);
            List<AdditionsTabDefinition> tabs = AdditionsTabDefinitions.load(root);
            List<AdditionsRecipeDefinition> recipes = AdditionsRecipeDefinitions.load(root);
            registerAddon(new AdditionsAddon(sourceName, root, zipFileSystem, config, blocks, actions, items, tabs, recipes), addons, folderAddons);
        } catch (IOException exception) {
            Additions.LOGGER.warn("Failed to load additions addon archive '{}'", sourceName, exception);
        } catch (RuntimeException exception) {
            Additions.LOGGER.warn("Failed to load additions addon archive '{}'", sourceName, exception);
        }
    }

    private static void registerAddon(AdditionsAddon addon, List<AdditionsAddon> addons, Map<String, Path> folderAddons) throws IOException {
        String identifier = addon.config().identifier();
        if (!identifier.matches("[a-z0-9_]+")) {
            throw new IOException("Addon identifier '" + identifier + "' must use lowercase letters, numbers, and underscores");
        }

        if (folderAddons.containsKey(identifier)) {
            throw new IOException("Duplicate additions addon identifier '" + identifier + "' from " + addon.sourceName());
        }

        List<AdditionsBlockDefinition> acceptedBlocks = new ArrayList<>();
        for (AdditionsBlockDefinition block : addon.blocks()) {
            if (AddonRegistry.isBlockOrItemIdentifierTaken(block.identifier())) {
                Additions.LOGGER.warn(
                        "Ignoring duplicate block '{}' from addon {} (already registered by another addon)",
                        block.identifier(),
                        addon.sourceName()
                );
                continue;
            }

            acceptedBlocks.add(block);
        }

        List<AdditionsItemDefinition> acceptedItems = new ArrayList<>();
        for (AdditionsItemDefinition item : addon.items()) {
            if (AddonRegistry.isBlockOrItemIdentifierTaken(item.identifier())) {
                Additions.LOGGER.warn(
                        "Ignoring duplicate item '{}' from addon {} (already registered by another addon)",
                        item.identifier(),
                        addon.sourceName()
                );
                continue;
            }

            acceptedItems.add(item);
        }

        List<AdditionsActionDefinition> acceptedActions = new ArrayList<>();
        for (AdditionsActionDefinition action : addon.actions()) {
            if (AddonRegistry.isActionIdentifierTaken(action.name())) {
                Additions.LOGGER.warn(
                        "Ignoring duplicate action '{}' from addon {} (already registered by another addon)",
                        action.name(),
                        addon.sourceName()
                );
                continue;
            }

            acceptedActions.add(action);
        }

        List<AdditionsTabDefinition> acceptedTabs = new ArrayList<>();
        for (AdditionsTabDefinition tab : addon.tabs()) {
            if (AddonRegistry.isTabIdentifierTaken(tab.identifier())) {
                Additions.LOGGER.warn(
                        "Ignoring duplicate tab '{}' from addon {} (already registered by another addon)",
                        tab.identifier(),
                        addon.sourceName()
                );
                continue;
            }

            acceptedTabs.add(tab);
        }

        List<AdditionsRecipeDefinition> acceptedRecipes = new ArrayList<>();
        for (AdditionsRecipeDefinition recipe : addon.recipes()) {
            if (AddonRegistry.isRecipeIdentifierTaken(recipe.identifier())) {
                Additions.LOGGER.warn(
                        "Ignoring duplicate recipe '{}' from addon {} (already registered by another addon)",
                        recipe.identifier(),
                        addon.sourceName()
                );
                continue;
            }

            acceptedRecipes.add(recipe);
        }

        AdditionsAddon acceptedAddon = addon.withContent(acceptedBlocks, acceptedActions, acceptedItems, acceptedTabs, acceptedRecipes);
        for (AdditionsBlockDefinition block : acceptedBlocks) {
            AddonRegistry.registerBlockIdentifier(block, acceptedAddon);
        }
        for (AdditionsItemDefinition item : acceptedItems) {
            AddonRegistry.registerItemIdentifier(item, acceptedAddon);
        }
        for (AdditionsActionDefinition action : acceptedActions) {
            AddonRegistry.registerActionIdentifier(action, acceptedAddon);
        }
        for (AdditionsTabDefinition tab : acceptedTabs) {
            AddonRegistry.registerTabIdentifier(tab, acceptedAddon);
        }
        for (AdditionsRecipeDefinition recipe : acceptedRecipes) {
            AddonRegistry.registerRecipeIdentifier(recipe, acceptedAddon);
        }

        folderAddons.put(identifier, acceptedAddon.root());
        AddonStructureRegistry.loadAddon(acceptedAddon);
        addons.add(acceptedAddon);
    }

    private static Set<String> toActionNames(List<AdditionsActionDefinition> actions) {
        Set<String> actionNames = new HashSet<>();
        for (AdditionsActionDefinition action : actions) {
            actionNames.add(action.name());
        }

        return actionNames;
    }
}
