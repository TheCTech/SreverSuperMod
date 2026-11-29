package net.ramslayer.sreversupermod.item.tinfoil;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.item.ModItems;

import java.util.List;

// Aluminium Foil put on the head turns into a Tin Foil Hat, and a hat anywhere but a head crumples and is gone.
// While worn it stops tower effects, taking 1 damage each time
public class TinFoilHat {
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(TinFoilHat::tick);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            foldOnHead(player);
            crumpleOffHead(player);
        }
    }

    private static void foldOnHead(ServerPlayerEntity player) {
        ItemStack head = player.getEquippedStack(EquipmentSlot.HEAD);
        if (!head.isOf(ModItems.ALUMINIUM_FOIL)) {
            return;
        }
        // Right click equips the whole stack, only one roll becomes the hat
        ItemStack rest = head.copyWithCount(head.getCount() - 1);
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.TIN_FOIL_HAT));
        if (!rest.isEmpty()) {
            player.getInventory().offerOrDrop(rest);
        }
        player.getWorld().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.ITEM_BUNDLE_INSERT, SoundCategory.PLAYERS, 1.0f, 0.6f);
    }

    private static void crumpleOffHead(ServerPlayerEntity player) {
        PlayerInventory inventory = player.getInventory();
        boolean crumpled = false;
        for (List<ItemStack> list : List.of(inventory.main, inventory.offHand)) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).isOf(ModItems.TIN_FOIL_HAT)) {
                    list.set(i, ItemStack.EMPTY);
                    crumpled = true;
                }
            }
        }
        ScreenHandler handler = player.currentScreenHandler;
        if (handler.getCursorStack().isOf(ModItems.TIN_FOIL_HAT)) {
            handler.setCursorStack(ItemStack.EMPTY);
            crumpled = true;
        }
        if (crumpled) {
            inventory.markDirty();
            handler.sendContentUpdates();
            crumple((ServerWorld) player.getWorld(), player.getPos().add(0, player.getHeight() * 0.6, 0));
        }
    }

    // Crumple sound and foil bits, for a hat that left its head
    public static void crumple(ServerWorld world, Vec3d pos) {
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 0.8f, 1.3f);
        world.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(ModItems.ALUMINIUM_FOIL)),
                pos.x, pos.y, pos.z, 12, 0.2, 0.2, 0.2, 0.05);
    }

    // Called by tower powers right before they affect an entity. A hat on its head takes 1 damage and the effect is cancelled
    public static boolean deflect(LivingEntity entity) {
        ItemStack head = entity.getEquippedStack(EquipmentSlot.HEAD);
        if (!head.isOf(ModItems.TIN_FOIL_HAT) || !(entity.getWorld() instanceof ServerWorld world)) {
            return false;
        }
        head.damage(1, entity, EquipmentSlot.HEAD);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getEyeY() + 0.4, entity.getZ(), 6, 0.25, 0.15, 0.25, 0.05);
        world.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.BLOCK_CHAIN_HIT, SoundCategory.PLAYERS, 0.8f, 1.6f);
        return true;
    }
}
