package net.ramslayer.sreversupermod.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.ramslayer.sreversupermod.power.SpeedrunTimerClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Draws the paused speedrun timer right after a screen's background (blur), so it sits under the menu's buttons and text
@Mixin(Screen.class)
public class ScreenBackgroundMixin {
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("TAIL"))
    private void drawPausedTimer(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        SpeedrunTimerClient.renderUnderPauseMenu(context);
    }
}
