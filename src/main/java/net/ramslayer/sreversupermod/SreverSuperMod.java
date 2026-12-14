package net.ramslayer.sreversupermod;

import net.fabricmc.api.ModInitializer;

import net.minecraft.util.Identifier;

import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import net.ramslayer.sreversupermod.item.datacard.DataCardItem;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerAttackers;
import net.ramslayer.sreversupermod.power.ironminer.AnvilDrop;
import net.ramslayer.sreversupermod.power.ironminer.BadBack;
import net.ramslayer.sreversupermod.power.ironminer.LightningRod;
import net.ramslayer.sreversupermod.power.ironminer.IronMinerAdvancements;
import net.ramslayer.sreversupermod.power.AncientPhilosopherAdvancements;
import net.ramslayer.sreversupermod.power.ConspiracyTheoristAdvancements;
import net.ramslayer.sreversupermod.advancement.TowerAdvancements;
import net.ramslayer.sreversupermod.power.MarioAdvancements;
import net.ramslayer.sreversupermod.power.OriginAdvancementPayload;
import net.ramslayer.sreversupermod.power.fifaplayer.BigFeet;
import net.ramslayer.sreversupermod.power.fifaplayer.GeographyMaster;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.block.tower.gui.TowerTargetFilterPayload;
import net.ramslayer.sreversupermod.condition.ModConditionTypes;
import net.ramslayer.sreversupermod.action.ModActionTypes;
import net.ramslayer.sreversupermod.block.tower.power.glow.GlowColorPayload;
import net.ramslayer.sreversupermod.block.tower.power.grounding.Grounding;
import net.ramslayer.sreversupermod.block.tower.power.grounding.GroundingBeamPayload;
import net.ramslayer.sreversupermod.effect.ModEffects;
import net.ramslayer.sreversupermod.effect.ModPotions;
import net.ramslayer.sreversupermod.power.BombDevour;
import net.ramslayer.sreversupermod.power.BombLanding;
import net.ramslayer.sreversupermod.entity.ModEntities;
import net.ramslayer.sreversupermod.item.ModItemGroups;
import net.ramslayer.sreversupermod.event.PlayerHeadDrops;
import net.ramslayer.sreversupermod.event.WardenEchoShards;
import net.ramslayer.sreversupermod.item.ModDataComponents;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.item.infusion.Infusions;
import net.ramslayer.sreversupermod.item.powercore.PowerCoreHum;
import net.ramslayer.sreversupermod.item.tinfoil.TinFoilHat;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHarvest;
import net.ramslayer.sreversupermod.power.AdvancementCategories;
import net.ramslayer.sreversupermod.power.BuildingRecipeBadges;
import net.ramslayer.sreversupermod.power.DeathProficiency;
import net.ramslayer.sreversupermod.power.Dyslexia;
import net.ramslayer.sreversupermod.power.FakeBed;
import net.ramslayer.sreversupermod.power.FakeChat;
import net.ramslayer.sreversupermod.power.FakeDiamonds;
import net.ramslayer.sreversupermod.power.FakeFootsteps;
import net.ramslayer.sreversupermod.power.FakeFurnace;
import net.ramslayer.sreversupermod.power.KnownPlayers;
import net.ramslayer.sreversupermod.power.HumanJukebox;
import net.ramslayer.sreversupermod.power.Paranoia;
import net.ramslayer.sreversupermod.power.ParanoiaScheduler;
import net.ramslayer.sreversupermod.power.WastedTime;
import net.ramslayer.sreversupermod.power.SnifferAccess;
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

        ModDataComponents.registerModDataComponents();
        ModItems.registerModItems();
        Infusions.register();
        ModConditionTypes.register();
        ModActionTypes.register();
        ModBlocks.registerModBlocks();
        ModBlockEntities.registerModBlockEntities();
        ModEntities.registerModEntities();
        ModSounds.registerModSounds();
        ModEffects.registerModEffects();
        ModPotions.registerModPotions();
        ModScreenHandlers.registerModScreenHandlers();
        TowerTargetFilterPayload.register();
        GlowColorPayload.register();
        GroundingBeamPayload.register();
        Grounding.register();

        PotatoHarvest.register();
        RedArmorRestriction.register();
        DeathProficiency.register();
        BuildingRecipeBadges.register();
        RoutineBreak.register();
        Dyslexia.register();
        Paranoia.register();
        WastedTime.register();
        FakeDiamonds.register();
        ParanoiaScheduler.register();
        FakeFootsteps.register();
        KnownPlayers.register();
        FakeChat.register();
        FakeBed.register();
        FakeFurnace.register();
        TowerAccess.register();
        SnifferAccess.register();
        TinFoilHat.register();
        PowerCoreHum.register();
        PlayerHeadDrops.register();
        WardenEchoShards.register();
        HumanJukebox.register();
        AdvancementCategories.register();
        OriginAdvancementPayload.register();
        BombLanding.register();
        BombDevour.register();
        BadBack.register();
        AnvilDrop.register();
        LightningRod.register();
        IronMinerAdvancements.register();
        MarioAdvancements.register();
        AncientPhilosopherAdvancements.register();
        ConspiracyTheoristAdvancements.register();
        TowerAdvancements.register();
        GeographyMaster.register();
        BigFeet.register();
        StaleModifierCleanup.register();
        HologramMobs.register();
        DataCardItem.register();
        TowerAttackers.register();
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
