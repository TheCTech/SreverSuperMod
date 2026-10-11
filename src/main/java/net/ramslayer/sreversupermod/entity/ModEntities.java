package net.ramslayer.sreversupermod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.ramslayer.sreversupermod.SreverSuperMod;

public class ModEntities {
    public static final EntityType<PotatoProjectileEntity> POTATO_PROJECTILE = Registry.register(Registries.ENTITY_TYPE,
            SreverSuperMod.id("potato_projectile"),
            EntityType.Builder.<PotatoProjectileEntity>create(PotatoProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.25f, 0.25f)
                    .maxTrackingRange(4)
                    .trackingTickInterval(10)
                    .build("potato_projectile"));

    public static void registerModEntities() {
        SreverSuperMod.LOGGER.info("Registering entities");
    }
}