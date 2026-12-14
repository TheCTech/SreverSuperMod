package net.ramslayer.sreversupermod.power;

import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

// Paranoia: sometimes when the player wakes up their bed is a different color; only they see it and it goes back later
public class FakeBed {
    private static final float CHANCE = 1f / 4f;
    private static final int DELAY_TICKS = 10;
    private static final int MIN_DURATION = 20 * 60;
    private static final int MAX_DURATION = 20 * 60 * 3;

    public static void register() {
        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (!(entity instanceof ServerPlayerEntity player) || !Paranoia.hasPower(player)
                    || player.getRandom().nextFloat() >= CHANCE) {
                return;
            }
            BlockPos head = sleepingPos.toImmutable();
            ServerWorld world = player.getServerWorld();
            // wait for the bed's own wake-up block update to go out first
            ParanoiaScheduler.schedule(player, DELAY_TICKS, p -> recolor(p, world, head));
        });
    }

    private static void recolor(ServerPlayerEntity player, ServerWorld world, BlockPos head) {
        if (player.getServerWorld() != world) {
            return;
        }
        BlockState headState = world.getBlockState(head);
        if (!(headState.getBlock() instanceof BedBlock bed)) {
            return;
        }
        BlockPos other = head.offset(BedBlock.getOppositePartDirection(headState));
        BlockState otherState = world.getBlockState(other);

        List<Block> beds = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            if (color != bed.getColor()) {
                beds.add(Registries.BLOCK.get(Identifier.ofVanilla(color.getName() + "_bed")));
            }
        }
        Block fake = beds.get(player.getRandom().nextInt(beds.size()));

        player.networkHandler.sendPacket(new BlockUpdateS2CPacket(head, fake.getStateWithProperties(headState)));
        if (otherState.getBlock() instanceof BedBlock) {
            player.networkHandler.sendPacket(new BlockUpdateS2CPacket(other, fake.getStateWithProperties(otherState)));
        }

        int duration = MIN_DURATION + player.getRandom().nextInt(MAX_DURATION - MIN_DURATION);
        ParanoiaScheduler.schedule(player, duration, p -> {
            if (p.getServerWorld() == world) {
                p.networkHandler.sendPacket(new BlockUpdateS2CPacket(world, head));
                p.networkHandler.sendPacket(new BlockUpdateS2CPacket(world, other));
            }
        });
    }
}
