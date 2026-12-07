package net.ramslayer.sreversupermod.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.entity.hologram.HologramEntity;
import net.ramslayer.sreversupermod.entity.hologram.HologramTracker;

public class ModEntities {
    public static final EntityType<PotatoProjectileEntity> POTATO_PROJECTILE = Registry.register(Registries.ENTITY_TYPE,
            SreverSuperMod.id("potato_projectile"),
            EntityType.Builder.<PotatoProjectileEntity>create(PotatoProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.25f, 0.25f)
                    .maxTrackingRange(4)
                    .trackingTickInterval(10)
                    .build("potato_projectile"));

    // Player sized, tracked as far as a player is
    public static final EntityType<HologramEntity> HOLOGRAM = Registry.register(Registries.ENTITY_TYPE,
            SreverSuperMod.id("hologram"),
            EntityType.Builder.<HologramEntity>create(HologramEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6f, 1.8f)
                    .eyeHeight(1.62f)
                    .maxTrackingRange(32)
                    .trackingTickInterval(2)
                    .build("hologram"));

    public static void registerModEntities() {
        SreverSuperMod.LOGGER.info("Registering entities");
        FabricDefaultAttributeRegistry.register(HOLOGRAM, HologramEntity.createHologramAttributes());
        HologramTracker.register();
    }
}