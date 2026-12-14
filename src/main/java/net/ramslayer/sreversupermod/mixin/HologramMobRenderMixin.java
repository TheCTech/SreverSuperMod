package net.ramslayer.sreversupermod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Draws holographic mobs a little see-through and a little blue. Only the body, not armor or held items.
@Mixin(LivingEntityRenderer.class)
public abstract class HologramMobRenderMixin {
    // ARGB: about 40% opaque, red and green toned down so it leans blue
    @Unique
    private static final int HOLOGRAM_MOB_COLOR = 0x66A0C8FF;

    // A layer that can draw see-through, with the same texture
    @ModifyExpressionValue(
            method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/LivingEntityRenderer;getRenderLayer(Lnet/minecraft/entity/LivingEntity;ZZZ)Lnet/minecraft/client/render/RenderLayer;"))
    @SuppressWarnings({"unchecked", "rawtypes"})
    private RenderLayer sreversupermod$hologramLayer(RenderLayer original, @Local(argsOnly = true) LivingEntity entity) {
        if (original == null || !HologramMobs.looksLikeHologram(entity)) {
            return original;
        }
        return RenderLayer.getEntityTranslucent(((LivingEntityRenderer) (Object) this).getTexture(entity));
    }

    // The tint, unless it's already drawn faint (invisible but on your team)
    @ModifyArg(
            method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/model/EntityModel;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V"),
            index = 4)
    private int sreversupermod$hologramColor(int color, @Local(argsOnly = true) LivingEntity entity) {
        return color == -1 && HologramMobs.looksLikeHologram(entity) ? HOLOGRAM_MOB_COLOR : color;
    }
}
