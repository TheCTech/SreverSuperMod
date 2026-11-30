package net.ramslayer.sreversupermod.mixin;

import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Vanilla only names effect levels up to X, this adds the roman numeral for XI and up (The Bomb's Appetite stacks that high)
@Mixin(AbstractInventoryScreen.class)
public class EffectLevelNameMixin {
    @Inject(method = "getStatusEffectDescription", at = @At("RETURN"), cancellable = true)
    private void highEffectLevels(StatusEffectInstance effect, CallbackInfoReturnable<Text> cir) {
        int level = effect.getAmplifier() + 1;
        if (level > 10) {
            cir.setReturnValue(cir.getReturnValue().copy().append(ScreenTexts.SPACE).append(sreversupermod$roman(level)));
        }
    }

    @Unique
    private static String sreversupermod$roman(int number) {
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] numerals = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                number -= values[i];
                result.append(numerals[i]);
            }
        }
        return result.toString();
    }
}
