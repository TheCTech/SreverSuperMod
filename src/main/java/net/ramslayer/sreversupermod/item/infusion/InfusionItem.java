package net.ramslayer.sreversupermod.item.infusion;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

// One tier of an infusion, e.g. Iron Fortune VII Infusion. Smithing it onto an iron tool sets the enchant to this tier.
public class InfusionItem extends Item {
    private final RegistryKey<Enchantment> enchantment;
    private final int tier;

    public InfusionItem(RegistryKey<Enchantment> enchantment, int tier, Settings settings) {
        super(settings);
        this.enchantment = enchantment;
        this.tier = tier;
    }

    public RegistryKey<Enchantment> getEnchantment() {
        return enchantment;
    }

    public int getTier() {
        return tier;
    }

    @Override
    public Text getName(ItemStack stack) {
        return Text.translatable("item.sreversupermod.infusion",
                Text.translatable(Util.createTranslationKey("enchantment", enchantment.getValue())),
                Text.translatable("enchantment.level." + tier));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }
}
