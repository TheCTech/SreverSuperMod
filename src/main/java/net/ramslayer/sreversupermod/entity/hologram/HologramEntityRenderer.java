package net.ramslayer.sreversupermod.entity.hologram;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

// Draws the hologram as a Steve, tinted cyan and half see-through
public class HologramEntityRenderer extends LivingEntityRenderer<HologramEntity, PlayerEntityModel<HologramEntity>> {
    // ARGB: half transparent, cyan
    private static final int HOLOGRAM_COLOR = 0x8055FFFF;

    public static void register() {
        EntityRendererRegistry.register(ModEntities.HOLOGRAM, HologramEntityRenderer::new);
    }

    public HologramEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new HologramModel(context.getPart(EntityModelLayers.PLAYER)), 0.3F);
    }

    @Override
    public Identifier getTexture(HologramEntity entity) {
        return DefaultSkinHelper.getTexture();
    }

    @Nullable
    @Override
    protected RenderLayer getRenderLayer(HologramEntity entity, boolean showBody, boolean translucent, boolean showOutline) {
        if (!showBody && !translucent) {
            return showOutline ? RenderLayer.getOutline(this.getTexture(entity)) : null;
        }
        return RenderLayer.getEntityTranslucent(this.getTexture(entity));
    }

    @Override
    protected void scale(HologramEntity entity, MatrixStack matrices, float amount) {
        // Same as PlayerEntityRenderer
        matrices.scale(0.9375F, 0.9375F, 0.9375F);
    }

    // The player model, always drawn in the hologram color
    private static class HologramModel extends PlayerEntityModel<HologramEntity> {
        HologramModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
            super.render(matrices, vertices, light, overlay, HOLOGRAM_COLOR);
        }
    }
}
