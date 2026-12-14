package net.ramslayer.sreversupermod.block.tower.client;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.block.tower.antenas.TopAntennaBlockEntity;

// Draws the spinning dish of the top antenna. The block's own model (collar and mast) is static;
// the head model (pivot and dish) is drawn here, 24 px above the block, turning around the mast.
public class TopAntennaBlockEntityRenderer implements BlockEntityRenderer<TopAntennaBlockEntity> {
    private static final Identifier HEAD = Identifier.of(SreverSuperMod.MOD_ID, "block/antenna_top_head");
    // 1 degree per tick: one full turn every 18 seconds.
    private static final float DEGREES_PER_TICK = 1.0f;
    private static final float HEAD_OFFSET = 24 / 16f;

    private final BlockRenderManager blockRenderManager;

    public TopAntennaBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
        this.blockRenderManager = ctx.getRenderManager();
    }

    public static void register() {
        ModelLoadingPlugin.register(plugin -> plugin.addModels(HEAD));
        BlockEntityRendererFactories.register(ModBlockEntities.ANTENNA_TOP, TopAntennaBlockEntityRenderer::new);
    }

    @Override
    public void render(TopAntennaBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        if (entity.getWorld() == null) {
            return;
        }
        BakedModel head = MinecraftClient.getInstance().getBakedModelManager().getModel(HEAD);
        float angle = ((entity.getWorld().getTime() % 360) + tickDelta) * DEGREES_PER_TICK;

        matrices.push();
        matrices.translate(0.5, HEAD_OFFSET, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-angle));
        matrices.translate(-0.5, 0, -0.5);
        blockRenderManager.getModelRenderer().render(matrices.peek(),
                vertexConsumers.getBuffer(TexturedRenderLayers.getEntityCutout()),
                entity.getCachedState(), head, 1f, 1f, 1f, light, overlay);
        matrices.pop();
    }

    @Override
    public boolean rendersOutsideBoundingBox(TopAntennaBlockEntity entity) {
        return true;
    }
}
