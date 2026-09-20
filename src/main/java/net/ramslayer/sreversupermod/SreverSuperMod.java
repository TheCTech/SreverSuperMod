package net.ramslayer.sreversupermod;

import net.fabricmc.api.ModInitializer;

import net.minecraft.util.Identifier;

import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.item.ModItemGroups;
import net.ramslayer.sreversupermod.item.ModItems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SreverSuperMod implements ModInitializer {
	public static final String MOD_ID = "sreversupermod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Loading...");

        ModItemGroups.registerItemGroups();

        ModItems.registerModItems();
        ModBlocks.registerModBlocks();
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
