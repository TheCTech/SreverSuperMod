package net.ramslayer.sreversupermod.entity.hologram;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Arm;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A see-through player (plain Steve, not anyone in particular) that stands still for 15 minutes.
 * Hostile mobs target it like a player (HologramTracker adds the goals), and mob spawning and
 * despawning treat it like a player (the Hologram*Mixins). It has half a heart, so any hit kills it.
 * It isn't saved: if the world closes, it's gone.
 */
public class HologramEntity extends LivingEntity {
    public static final int LIFETIME_TICKS = 15 * 60 * 20;

    private final DefaultedList<ItemStack> armor = DefaultedList.ofSize(4, ItemStack.EMPTY);

    // The chunk its ticket is on (server side), null while it has none
    @Nullable
    ChunkPos ticketChunk;

    public HologramEntity(EntityType<? extends HologramEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createHologramAttributes() {
        return LivingEntity.createLivingAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 1.0);
    }

    // Turns its head and body to face the given way
    public void face(float yaw) {
        this.setYaw(yaw);
        this.setHeadYaw(yaw);
        this.setBodyYaw(yaw);
        this.prevYaw = yaw;
        this.prevHeadYaw = yaw;
        this.prevBodyYaw = yaw;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld() instanceof ServerWorld world) {
            if (this.age >= LIFETIME_TICKS) {
                world.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getBodyY(0.5), this.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.NEUTRAL, 0.8F, 1.5F);
                this.discard();
                return;
            }
            HologramTracker.updateTicket(world, this);
        } else if (this.random.nextInt(8) == 0) {
            this.getWorld().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getParticleX(0.5), this.getRandomBodyY(), this.getParticleZ(0.5), 0.0, 0.0, 0.0);
        }
    }

    // Not saved, so a world reload can't leave one behind without its chunk ticket
    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    protected int getXpToDrop() {
        return 0;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLOCK_GLASS_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLOCK_GLASS_BREAK;
    }

    @Override
    public Iterable<ItemStack> getArmorItems() {
        return this.armor;
    }

    @Override
    public ItemStack getEquippedStack(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void equipStack(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public Arm getMainArm() {
        return Arm.RIGHT;
    }
}
