package net.ramslayer.sreversupermod.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.advancement.AdvancementTab;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.text.Text;
import net.ramslayer.sreversupermod.power.AdvancementCategoriesClient;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Speedrunner advancement screen: the open tab's progress and buffs under the window
@Mixin(AdvancementsScreen.class)
public abstract class SpeedrunnerAdvancementsScreenMixin extends Screen {
    @Shadow @Nullable private AdvancementTab selectedTab;

    protected SpeedrunnerAdvancementsScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void speedrunnerRefresh(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        AdvancementCategoriesClient.refresh();
    }

    @Inject(method = "drawWindow", at = @At("TAIL"))
    private void speedrunnerTabInfo(DrawContext context, int x, int y, CallbackInfo ci) {
        if (selectedTab != null) AdvancementCategoriesClient.drawTabInfo(context, textRenderer, selectedTab.getRoot(), x, y);
    }
}
