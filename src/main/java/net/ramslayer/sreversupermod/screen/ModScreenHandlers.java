package net.ramslayer.sreversupermod.screen;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.redstone.ItemUserScreenHandler;
import net.ramslayer.sreversupermod.block.redstone.WirelessScreenHandler;
import net.ramslayer.sreversupermod.block.tower.gui.TowerBaseScreenHandler;
import net.minecraft.resource.featuretoggle.FeatureFlags;

public class ModScreenHandlers {

    public static final ScreenHandlerType<TowerBaseScreenHandler> TOWER_BASE = Registry.register(Registries.SCREEN_HANDLER,
            SreverSuperMod.id("tower_base"), new ExtendedScreenHandlerType<>(TowerBaseScreenHandler::new, TowerBaseScreenHandler.Data.PACKET_CODEC));
    public static final ScreenHandlerType<WirelessScreenHandler> WIRELESS = Registry.register(Registries.SCREEN_HANDLER,
            SreverSuperMod.id("wireless"), new ScreenHandlerType<>(WirelessScreenHandler::new, FeatureFlags.VANILLA_FEATURES));
    public static final ScreenHandlerType<ItemUserScreenHandler> ITEM_USER = Registry.register(Registries.SCREEN_HANDLER,
            SreverSuperMod.id("item_user"), new ScreenHandlerType<>(ItemUserScreenHandler::new, FeatureFlags.VANILLA_FEATURES));

    public static void registerModScreenHandlers() {
        SreverSuperMod.LOGGER.info("Registering screen handlers");
    }
}
