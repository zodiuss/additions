package net.zodiuss;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import net.zodiuss.addon.action.runtime.ActionScheduler;
import net.zodiuss.addon.AddonContentPersistence;
import net.zodiuss.addon.AddonRegistry;
import net.zodiuss.addon.AddonTabContent;
import net.zodiuss.addon.AdditionsAddon;
import net.zodiuss.block.AddonBlocks;
import net.zodiuss.creative.AddonCreativeTabs;
import net.zodiuss.entity.ModEntityTypes;
import net.zodiuss.item.AddonItems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class Additions implements ModInitializer {
	public static final String MOD_ID = "additions";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Initializing Additions");

		ActionScheduler.register();
		AddonRegistry.loadFromGameDirectory();
		AddonContentPersistence persistence = AddonContentPersistence.load();
		ModEntityTypes.register();
		AddonBlocks.register(persistence);
		AddonItems.register(persistence);
		AddonTabContent.ensureRegistered(persistence);
		persistence.save();
		AddonCreativeTabs.register();
		logLoadedAddons();
	}

	private static void logLoadedAddons() {
		List<AdditionsAddon> addons = AddonRegistry.getAddons();
		if (addons.isEmpty()) {
			LOGGER.info("No additions addons loaded");
			return;
		}

		LOGGER.info("Loaded {} additions addon(s):", addons.size());
		for (AdditionsAddon addon : addons) {
			LOGGER.info(
					"  - {} ({}) from {} with {} block(s), {} item(s), {} recipe(s), and {} tab(s)",
					addon.config().name(),
					addon.config().identifier(),
					addon.sourceName(),
					addon.blocks().size(),
					addon.items().size(),
					addon.recipes().size(),
					addon.tabs().size()
			);
		}
	}

	public static Identifier id(String path) {
		String normalized = normalizePath(path);
		return Identifier.fromNamespaceAndPath(MOD_ID, normalized);
	}

	public static String normalizePath(String path) {
		if (path == null) {
			return "";
		}
		String trimmed = path.trim();
		if (trimmed.isEmpty()) {
			return trimmed;
		}
		// Persistence and tab entries historically stored "additions:xxx" or even
		// "additions:additions:xxx" after a double-prefix bug. Strip any namespace
		// prefix so callers can pass either bare or namespaced forms.
		int lastColon = trimmed.lastIndexOf(':');
		if (lastColon >= 0) {
			trimmed = trimmed.substring(lastColon + 1).trim();
		}
		return trimmed;
	}
}
