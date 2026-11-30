package net.ramslayer.sreversupermod;

import net.fabricmc.api.ModInitializer;

import net.minecraft.util.Identifier;

import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.block.tower.gui.TowerTargetFilterPayload;
import net.ramslayer.sreversupermod.block.tower.power.glow.GlowColorPayload;
import net.ramslayer.sreversupermod.effect.ModEffects;
import net.ramslayer.sreversupermod.power.BombDevour;
import net.ramslayer.sreversupermod.power.BombLanding;
import net.ramslayer.sreversupermod.entity.ModEntities;
import net.ramslayer.sreversupermod.item.ModItemGroups;
import net.ramslayer.sreversupermod.event.PlayerHeadDrops;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.item.powercore.PowerCoreHum;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHarvest;
import net.ramslayer.sreversupermod.power.AdvancementCategories;
import net.ramslayer.sreversupermod.power.BuildingRecipeBadges;
import net.ramslayer.sreversupermod.power.Dyslexia;
import net.ramslayer.sreversupermod.power.FakeDiamonds;
import net.ramslayer.sreversupermod.power.HumanJukebox;
import net.ramslayer.sreversupermod.power.Paranoia;
import net.ramslayer.sreversupermod.power.TowerAccess;
import net.ramslayer.sreversupermod.power.RedArmorRestriction;
import net.ramslayer.sreversupermod.power.RoutineBreak;
import net.ramslayer.sreversupermod.power.StaleModifierCleanup;
import net.ramslayer.sreversupermod.screen.ModScreenHandlers;
import net.ramslayer.sreversupermod.sound.ModSounds;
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
        ModBlockEntities.registerModBlockEntities();
        ModEntities.registerModEntities();
        ModSounds.registerModSounds();
        ModEffects.registerModEffects();
        ModScreenHandlers.registerModScreenHandlers();
        TowerTargetFilterPayload.register();
        GlowColorPayload.register();

        PotatoHarvest.register();
        RedArmorRestriction.register();
        BuildingRecipeBadges.register();
        RoutineBreak.register();
        Dyslexia.register();
        Paranoia.register();
        FakeDiamonds.register();
        TowerAccess.register();
        TinFoilHat.register();
        PowerCoreHum.register();
        PlayerHeadDrops.register();
        HumanJukebox.register();
        AdvancementCategories.register();
        BombLanding.register();
        BombDevour.register();
        StaleModifierCleanup.register();
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
