package net.ramslayer.sreversupermod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHoeClient;

public class SreverSuperModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PotatoHoeClient.register();

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.TOWER_SEGMENT, RenderLayer.getCutout());
    }
}
