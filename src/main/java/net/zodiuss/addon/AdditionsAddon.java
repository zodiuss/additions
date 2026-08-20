package net.zodiuss.addon;

import net.minecraft.resources.Identifier;
import net.zodiuss.Additions;
import net.zodiuss.addon.action.AdditionsActionDefinition;
import net.zodiuss.addon.block.AdditionsBlockDefinition;
import net.zodiuss.addon.item.AdditionsItemDefinition;
import net.zodiuss.addon.recipe.AdditionsRecipeDefinition;
import net.zodiuss.addon.tab.AdditionsTabDefinition;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.Path;
import java.util.List;

public final class AdditionsAddon implements AutoCloseable {
    private final String sourceName;
    private final Path root;
    private final FileSystem zipFileSystem;
    private final AdditionsAddonConfig config;
    private final List<AdditionsBlockDefinition> blocks;
    private final List<AdditionsActionDefinition> actions;
    private final List<AdditionsItemDefinition> items;
    private final List<AdditionsTabDefinition> tabs;
    private final List<AdditionsRecipeDefinition> recipes;

    public AdditionsAddon(
            String sourceName,
            Path root,
            FileSystem zipFileSystem,
            AdditionsAddonConfig config,
            List<AdditionsBlockDefinition> blocks,
            List<AdditionsActionDefinition> actions,
            List<AdditionsItemDefinition> items,
            List<AdditionsTabDefinition> tabs,
            List<AdditionsRecipeDefinition> recipes
    ) {
        this.sourceName = sourceName;
        this.root = root;
        this.zipFileSystem = zipFileSystem;
        this.config = config;
        this.blocks = List.copyOf(blocks);
        this.actions = List.copyOf(actions);
        this.items = List.copyOf(items);
        this.tabs = List.copyOf(tabs);
        this.recipes = List.copyOf(recipes);
    }

    public String sourceName() {
        return sourceName;
    }

    public Path root() {
        return root;
    }

    public AdditionsAddonConfig config() {
        return config;
    }

    public List<AdditionsBlockDefinition> blocks() {
        return blocks;
    }

    public List<AdditionsItemDefinition> items() {
        return items;
    }

    public List<AdditionsActionDefinition> actions() {
        return actions;
    }

    public List<AdditionsTabDefinition> tabs() {
        return tabs;
    }

    public List<AdditionsRecipeDefinition> recipes() {
        return recipes;
    }

    public AdditionsAddon withContent(
            List<AdditionsBlockDefinition> blocks,
            List<AdditionsActionDefinition> actions,
            List<AdditionsItemDefinition> items,
            List<AdditionsTabDefinition> tabs,
            List<AdditionsRecipeDefinition> recipes
    ) {
        return new AdditionsAddon(sourceName, root, zipFileSystem, config, blocks, actions, items, tabs, recipes);
    }

    public Path blocksDirectory() {
        return root.resolve("additions/blocks");
    }

    public Path assetsDirectory() {
        return root.resolve("assets/additions");
    }

    public String packId() {
        return "additions_addon/" + config.identifier();
    }

    public Identifier blockId(String blockIdentifier) {
        return Identifier.fromNamespaceAndPath(Additions.MOD_ID, blockIdentifier);
    }

    @Override
    public void close() throws IOException {
        if (zipFileSystem != null) {
            zipFileSystem.close();
        }
    }
}
