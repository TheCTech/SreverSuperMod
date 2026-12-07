package net.ramslayer.sreversupermod.block.redstone;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.Set;
import java.util.function.Supplier;

// Makes the faces of some models glow (full brightness, no shading). A face glows when it has
// "tintindex": 0 in the model JSON, which is what Blockbench's "Tint" checkbox on a face sets.
// Only the models listed below are checked; nothing tints them, so the tint index is only a marker.
public final class EmissiveModelsClient {
    private static final int EMISSIVE_TINT = 0;
    private static final Set<Identifier> MODELS = Set.of(
            Identifier.of(SreverSuperMod.MOD_ID, "block/chunk_loader"),
            Identifier.of(SreverSuperMod.MOD_ID, "block/chunk_loader_lever"),
            Identifier.of(SreverSuperMod.MOD_ID, "block/chunk_loader_off"),
            Identifier.of(SreverSuperMod.MOD_ID, "block/chunk_loader_off_lever"),
            Identifier.of(SreverSuperMod.MOD_ID, "item/chunk_loader"));

    private EmissiveModelsClient() {
    }

    public static void register() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            Identifier id = context.resourceId();
            if (model == null || id == null || !MODELS.contains(id)) {
                return model;
            }
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer == null) {
                return model;
            }
            RenderMaterial glow = renderer.materialFinder().emissive(true).disableDiffuse(true)
                    .ambientOcclusion(TriState.FALSE).find();
            return new EmissiveModel(model, glow);
        }));
    }

    private static class EmissiveModel extends ForwardingBakedModel {
        private final RenderMaterial glow;

        EmissiveModel(BakedModel wrapped, RenderMaterial glow) {
            this.wrapped = wrapped;
            this.glow = glow;
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitBlockQuads(BlockRenderView blockView, BlockState state, BlockPos pos, Supplier<Random> randomSupplier, RenderContext context) {
            context.pushTransform(this::makeGlow);
            super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
            context.popTransform();
        }

        @Override
        public void emitItemQuads(ItemStack stack, Supplier<Random> randomSupplier, RenderContext context) {
            context.pushTransform(this::makeGlow);
            super.emitItemQuads(stack, randomSupplier, context);
            context.popTransform();
        }

        private boolean makeGlow(net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView quad) {
            if (quad.colorIndex() == EMISSIVE_TINT) {
                quad.colorIndex(-1);
                quad.material(glow);
            }
            return true;
        }
    }
}
