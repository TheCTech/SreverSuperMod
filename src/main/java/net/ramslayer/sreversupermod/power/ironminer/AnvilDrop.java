package net.ramslayer.sreversupermod.power.ironminer;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.entity.hologram.HologramEntity;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Iron Minor, Anvil Drop: while he holds an anvil, an orb (particles only he can see) floats above every other
// player and hologram, exactly where the anvil would spawn: up to 6 blocks above their head, lower under a ceiling. With fewer
// than 3 clear blocks there is no orb, so a drop always does some damage. Right-clicking an orb uses up the anvil
// and drops it from there.
// The orb is hit-tested on both sides: the client returns SUCCESS so the anvil isn't placed, the server drops it.
public class AnvilDrop {
    public static final Identifier POWER = SreverSuperMod.id("iron_miner/anvil_drop");
    private static final double RANGE = 32;
    private static final double ORB_RADIUS = 0.6;
    private static final int DROP_HEIGHT = 6;
    private static final int MIN_DROP = 3;
    private static final int COOLDOWN = 60 * 20;
    private static final DustParticleEffect ORB = new DustParticleEffect(new Vector3f(0.72f, 0.74f, 0.78f), 1.2f);

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            return tryDrop(player, world, hand) ? TypedActionResult.success(stack, world.isClient()) : TypedActionResult.pass(stack);
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> tryDrop(player, world, hand) ? ActionResult.SUCCESS : ActionResult.PASS);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 4 != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.isSpectator() || !isAnvil(player.getMainHandStack()) || !hasPower(player)) {
                    continue;
                }
                ServerWorld world = player.getServerWorld();
                for (LivingEntity target : targets(player, world)) {
                    BlockPos drop = isTarget(player, target) ? dropPos(world, target) : null;
                    if (drop != null) {
                        Vec3d orb = drop.toCenterPos();
                        world.spawnParticles(player, ORB, true, orb.x, orb.y, orb.z, 4, 0.15, 0.15, 0.15, 0);
                    }
                }
            }
        });
    }

    private static boolean tryDrop(PlayerEntity player, World world, Hand hand) {
        if (hand != Hand.MAIN_HAND || player.isSpectator() || !isAnvil(player.getMainHandStack()) || !hasPower(player)) {
            return false;
        }
        Optional<BlockPos> drop = findTarget(player, world);
        if (drop.isEmpty()) {
            return false;
        }
        if (world instanceof ServerWorld serverWorld && !player.getItemCooldownManager().isCoolingDown(player.getMainHandStack().getItem())) {
            drop(player, serverWorld, drop.get());
        }
        return true;
    }

    private static void drop(PlayerEntity player, ServerWorld world, BlockPos pos) {
        ItemStack stack = player.getMainHandStack();
        BlockState anvil = ((BlockItem) stack.getItem()).getBlock().getDefaultState();
        FallingBlockEntity falling = FallingBlockEntity.spawnFromBlock(world, pos, anvil);
        falling.setHurtEntities(2.0f, 40);
        falling.addCommandTag(IronMinerAdvancements.ANVIL_TAG + player.getUuidAsString());
        world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.6f, 0.6f);
        player.getItemCooldownManager().set(stack.getItem(), COOLDOWN);
        stack.decrementUnlessCreative(1, player);
    }

    // where the anvil spawns above a player or hologram: the highest clear block up to 6 above their head, null without 3 clear
    private static BlockPos dropPos(World world, LivingEntity target) {
        int x = MathHelper.floor(target.getX());
        int z = MathHelper.floor(target.getZ());
        int headY = MathHelper.ceil(target.getBoundingBox().maxY);
        int clear = 0;
        while (clear < DROP_HEIGHT && world.getBlockState(new BlockPos(x, headY + clear, z)).isAir()) {
            clear++;
        }
        return clear < MIN_DROP ? null : new BlockPos(x, headY + clear - 1, z);
    }

    // the drop spot of the orb the player is looking at, nearest first
    private static Optional<BlockPos> findTarget(PlayerEntity player, World world) {
        Vec3d eye = player.getEyePos();
        Vec3d end = eye.add(player.getRotationVec(1.0f).multiply(RANGE));
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity target : targets(player, world)) {
            BlockPos drop = isTarget(player, target) ? dropPos(world, target) : null;
            if (drop == null) {
                continue;
            }
            Vec3d orb = drop.toCenterPos();
            Optional<Vec3d> hit = new Box(orb, orb).expand(ORB_RADIUS).raycast(eye, end);
            if (hit.isPresent() && hit.get().squaredDistanceTo(eye) < bestDist) {
                bestDist = hit.get().squaredDistanceTo(eye);
                best = drop;
            }
        }
        return Optional.ofNullable(best);
    }

    // every player and hologram in the world that could have an orb, holograms count as players
    private static List<LivingEntity> targets(PlayerEntity player, World world) {
        List<LivingEntity> targets = new ArrayList<>(world.getPlayers());
        targets.addAll(world.getEntitiesByClass(HologramEntity.class, player.getBoundingBox().expand(RANGE), Entity::isAlive));
        return targets;
    }

    private static boolean isTarget(PlayerEntity player, LivingEntity target) {
        return target != player && target.isAlive() && !target.isSpectator() && target.squaredDistanceTo(player) <= RANGE * RANGE;
    }

    private static boolean isAnvil(ItemStack stack) {
        return stack.isIn(ItemTags.ANVIL) && stack.getItem() instanceof BlockItem;
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
