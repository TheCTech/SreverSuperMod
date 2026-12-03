package net.ramslayer.sreversupermod.mixin;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SmithingScreenHandler;
import net.ramslayer.sreversupermod.item.infusion.InfusionItem;
import net.ramslayer.sreversupermod.item.infusion.Infusions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Smithing a higher tier infusion over a lower one gives the lower tier infusion back
@Mixin(SmithingScreenHandler.class)
public class InfusionSmithingRefundMixin {
    // slots: 0 template, 1 base, 2 addition, 3 output
    @Inject(method = "onTakeOutput", at = @At("HEAD"))
    private void refundReplacedTier(PlayerEntity player, ItemStack output, CallbackInfo ci) {
        ScreenHandler handler = (ScreenHandler) (Object) this;
        ItemStack base = handler.getSlot(1).getStack();
        if (player.getWorld().isClient || !(handler.getSlot(2).getStack().getItem() instanceof InfusionItem infusion)) {
            return;
        }
        for (RegistryEntry<Enchantment> entry : EnchantmentHelper.getEnchantments(base).getEnchantments()) {
            if (entry.matchesKey(infusion.getEnchantment())) {
                int oldTier = EnchantmentHelper.getLevel(entry, base);
                if (oldTier > 0) {
                    player.getInventory().offerOrDrop(Infusions.infusionStack(entry, oldTier));
                }
                return;
            }
        }
    }
}
