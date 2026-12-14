package net.ramslayer.sreversupermod.mixin;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.text.Text;
import net.ramslayer.sreversupermod.power.Dyslexia;
import net.ramslayer.sreversupermod.power.RedstoneSnifferAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilScreenHandler.class)
public class AnvilDyslexiaMixin {

    @Inject(method = "onTakeOutput", at = @At("HEAD"))
    private void scrambleName(PlayerEntity player, ItemStack stack, CallbackInfo ci) {
        Text name = stack.get(DataComponentTypes.CUSTOM_NAME);
        RedstoneSnifferAdvancements.grant(player, "use_anvil");
        if (name != null && !player.getWorld().isClient() && Dyslexia.hasPower(player)) {
            stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(Dyslexia.scramble(name.getString())));
        }
    }
}