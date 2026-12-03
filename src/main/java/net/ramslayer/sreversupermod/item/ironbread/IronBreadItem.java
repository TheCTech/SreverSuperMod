package net.ramslayer.sreversupermod.item.ironbread;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.item.infusion.Infusions;

// Better bread. Secret: anyone without the origin or Forged Focus dies when they finish eating it.
public class IronBreadItem extends Item {
    public static final RegistryKey<DamageType> IRON_BREAD = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, SreverSuperMod.id("iron_bread"));

    public IronBreadItem(Settings settings) {
        super(settings);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        ItemStack result = super.finishUsing(stack, world, user);
        if (!world.isClient() && user instanceof PlayerEntity player && !player.isCreative() && !Infusions.isWorthy(player)) {
            DamageSource source = new DamageSource(world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(IRON_BREAD));
            player.damage(source, Float.MAX_VALUE);
        }
        return result;
    }
}
