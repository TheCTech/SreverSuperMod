package net.ramslayer.sreversupermod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.RenderLayer;
import net.ramslayer.sreversupermod.block.ModBlocks;
import net.ramslayer.sreversupermod.block.redstone.EmissiveModelsClient;
import net.ramslayer.sreversupermod.block.redstone.ItemUserScreen;
import net.ramslayer.sreversupermod.block.redstone.WirelessScreen;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerBlock;
import net.ramslayer.sreversupermod.block.tower.client.GroundingBeamsClient;
import net.ramslayer.sreversupermod.block.tower.client.TopAntennaBlockEntityRenderer;
import net.ramslayer.sreversupermod.block.tower.gui.TowerBaseScreen;
import net.ramslayer.sreversupermod.block.tower.power.glow.GlowColorsClient;
import net.ramslayer.sreversupermod.entity.hologram.HologramEntityRenderer;
import net.ramslayer.sreversupermod.event.WardenEchoShardsClient;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHoeClient;
import net.ramslayer.sreversupermod.power.BombDevourClient;
import net.ramslayer.sreversupermod.power.BombLandingClient;
import net.ramslayer.sreversupermod.power.HumanJukeboxClient;
import net.ramslayer.sreversupermod.power.SpeedrunTimerClient;
import net.ramslayer.sreversupermod.power.OriginItemTooltipsClient;
import net.ramslayer.sreversupermod.power.TowerAccess;
import net.ramslayer.sreversupermod.power.fifaplayer.BigFeetClient;
import net.ramslayer.sreversupermod.screen.ModScreenHandlers;

public class SreverSuperModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PotatoHoeClient.register();
        OriginItemTooltipsClient.register();
        WardenEchoShardsClient.register();
        HologramEntityRenderer.register();

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.TOWER_SEGMENT, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.FEEDBACK_COMPARATOR, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.REDSTONE_TIMER, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PULSE_EXTENDER, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PULSE_COUNTER, RenderLayer.getCutout());

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHUNK_LOADER, RenderLayer.getCutout());
        EmissiveModelsClient.register();
        TopAntennaBlockEntityRenderer.register();

        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> tintIndex == 0 ? 0xFF808080 : -1, ModItems.POTION_BLEND);

        HandledScreens.register(ModScreenHandlers.TOWER_BASE, TowerBaseScreen::new);
        HandledScreens.register(ModScreenHandlers.WIRELESS, WirelessScreen::new);
        HandledScreens.register(ModScreenHandlers.ITEM_USER, ItemUserScreen::new);
        GlowColorsClient.register();
        GroundingBeamsClient.register();
        HumanJukeboxClient.register();
        SpeedrunTimerClient.register();
        BombLandingClient.register();
        BombDevourClient.register();
        BigFeetClient.register();

        TowerBlock.setViewerHasAccess(() -> {
            var player = MinecraftClient.getInstance().player;
            return player != null && TowerAccess.hasPower(player);
        });
        TowerBlock.setViewerCraftsAntennas(() -> {
            var player = MinecraftClient.getInstance().player;
            return player != null && TowerAccess.craftsAntennas(player);
        });
    }
}
