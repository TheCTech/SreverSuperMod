package net.ramslayer.sreversupermod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHoeLevels;

public class PotatoProjectileEntity extends ThrownItemEntity {
    public PotatoProjectileEntity(EntityType<? extends PotatoProjectileEntity> entityType, World world) {
        super(entityType, world);
    }

    public PotatoProjectileEntity(World world, LivingEntity owner) {
        super(ModEntities.POTATO_PROJECTILE, owner, world);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.POTATO;
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        entityHitResult.getEntity().damage(getDamageSources().thrown(this, getOwner()), PotatoHoeLevels.SPUD_DAMAGE);
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if (!getWorld().isClient()) {
            getWorld().sendEntityStatus(this, (byte) 3);
            discard();
        }
    }
}