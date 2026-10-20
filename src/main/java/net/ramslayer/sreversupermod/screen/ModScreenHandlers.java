package net.ramslayer.sreversupermod.screen;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.gui.TowerBaseScreenHandler;

public class ModScreenHandlers {

    public static final ScreenHandlerType<TowerBaseScreenHandler> TOWER_BASE = Registry.register(Registries.SCREEN_HANDLER,
            SreverSuperMod.id("tower_base"), new ExtendedScreenHandlerType<>(TowerBaseScreenHandler::new, TowerBaseScreenHandler.Data.PACKET_CODEC));

    public static void registerModScreenHandlers() {
        SreverSuperMod.LOGGER.info("Registering screen handlers");
    }
}
