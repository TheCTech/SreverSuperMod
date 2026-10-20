package net.ramslayer.sreversupermod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.RenderLayer;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.block.tower.gui.TowerBaseScreen;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHoeClient;
import net.ramslayer.sreversupermod.screen.ModScreenHandlers;

public class SreverSuperModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PotatoHoeClient.register();

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.TOWER_SEGMENT, RenderLayer.getCutout());

        HandledScreens.register(ModScreenHandlers.TOWER_BASE, TowerBaseScreen::new);
    }
}
