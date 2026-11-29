package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;

// Tower damage, the death message names the tower ("<owner>'s 5G Tower" or "Government Installation")
public class TowerDamageSource extends DamageSource {
    public static final RegistryKey<DamageType> TOWER = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, SreverSuperMod.id("tower"));

    private final Text towerName;

    public TowerDamageSource(ServerWorld world, TowerBaseBlockEntity base) {
        super(world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(TOWER));
        this.towerName = base.getDisplayName();
    }

    @Override
    public Text getDeathMessage(LivingEntity killed) {
        return Text.translatable("death.attack.sreversupermod.tower", killed.getDisplayName(), towerName);
    }
}
