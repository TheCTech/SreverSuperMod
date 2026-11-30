package net.ramslayer.sreversupermod.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.ramslayer.sreversupermod.power.BombPowers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The Bomb, Big Stomach: draws the 40 point hunger bar as 2 rows, and moves the air bubbles above them
@Mixin(InGameHud.class)
public class BombFoodHudMixin {
    @Shadow @Final private static Identifier FOOD_EMPTY_HUNGER_TEXTURE;
    @Shadow @Final private static Identifier FOOD_HALF_HUNGER_TEXTURE;
    @Shadow @Final private static Identifier FOOD_FULL_HUNGER_TEXTURE;
    @Shadow @Final private static Identifier FOOD_EMPTY_TEXTURE;
    @Shadow @Final private static Identifier FOOD_HALF_TEXTURE;
    @Shadow @Final private static Identifier FOOD_FULL_TEXTURE;
    @Shadow @Final private Random random;
    @Shadow private int ticks;

    @Unique
    private boolean sreversupermod$drewSecondFoodRow = false;

    @Inject(method = "renderStatusBars", at = @At("HEAD"))
    private void bombResetFoodRow(DrawContext context, CallbackInfo ci) {
        sreversupermod$drewSecondFoodRow = false;
    }

    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void bombRenderFood(DrawContext context, PlayerEntity player, int top, int right, CallbackInfo ci) {
        HungerManager hungerManager = player.getHungerManager();
        if (((BombPowers.MaxFoodHolder) hungerManager).sreversupermod$getMaxFood() <= BombPowers.VANILLA_MAX_FOOD) {
            return;
        }
        ci.cancel();
        sreversupermod$drewSecondFoodRow = true;

        int food = hungerManager.getFoodLevel();
        boolean hunger = player.hasStatusEffect(StatusEffects.HUNGER);
        Identifier empty = hunger ? FOOD_EMPTY_HUNGER_TEXTURE : FOOD_EMPTY_TEXTURE;
        Identifier half = hunger ? FOOD_HALF_HUNGER_TEXTURE : FOOD_HALF_TEXTURE;
        Identifier full = hunger ? FOOD_FULL_HUNGER_TEXTURE : FOOD_FULL_TEXTURE;

        RenderSystem.enableBlend();
        for (int row = 0; row < 2; row++) {
            int rowFood = food - row * BombPowers.VANILLA_MAX_FOOD;
            int rowTop = top - row * 10;
            for (int j = 0; j < 10; j++) {
                int y = rowTop;
                if (hungerManager.getSaturationLevel() <= 0.0F && ticks % (food * 3 + 1) == 0) {
                    y += random.nextInt(3) - 1;
                }
                int x = right - j * 8 - 9;
                context.drawGuiTexture(empty, x, y, 9, 9);
                if (j * 2 + 1 < rowFood) {
                    context.drawGuiTexture(full, x, y, 9, 9);
                }
                if (j * 2 + 1 == rowFood) {
                    context.drawGuiTexture(half, x, y, 9, 9);
                }
            }
        }
        RenderSystem.disableBlend();
    }

    // Only the air bubbles are drawn directly in renderStatusBars
    @ModifyArg(method = "renderStatusBars", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"), index = 2)
    private int bombMoveAirBubbles(int y) {
        return sreversupermod$drewSecondFoodRow ? y - 10 : y;
    }
}
