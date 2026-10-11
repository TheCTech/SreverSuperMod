package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Sensory overload: using a different bed or crafting table than last time breaks the routine
public class RoutineBreak {
    public static final Identifier POWER = SreverSuperMod.id("shared/sensory_overload_routine");

    private static final Map<UUID, GlobalPos> LAST_CRAFTING_TABLE = new HashMap<>();

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer) || !hasPower(serverPlayer)) {
                return ActionResult.PASS;
            }

            BlockPos pos = hitResult.getBlockPos();
            BlockState state = world.getBlockState(pos);

            if (state.getBlock() instanceof BedBlock) {
                BlockPos bed = state.get(BedBlock.PART) == BedPart.HEAD ? pos : pos.offset(state.get(BedBlock.FACING));
                BlockPos spawn = serverPlayer.getSpawnPointPosition();
                if (spawn != null && (!spawn.equals(bed) || serverPlayer.getSpawnPointDimension() != world.getRegistryKey())) {
                    breakRoutine(serverPlayer, "message.sreversupermod.shared.routine_bed");
                }
            }

            if (state.isOf(Blocks.CRAFTING_TABLE)) {
                GlobalPos table = GlobalPos.create(world.getRegistryKey(), pos.toImmutable());
                GlobalPos last = LAST_CRAFTING_TABLE.put(serverPlayer.getUuid(), table);
                if (last != null && !last.equals(table)) {
                    breakRoutine(serverPlayer, "message.sreversupermod.shared.routine_crafting_table");
                }
            }

            return ActionResult.PASS;
        });
    }

    private static void breakRoutine(ServerPlayerEntity player, String messageKey) {
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 600, 0));
        player.sendMessage(Text.translatable(messageKey).formatted(Formatting.RED), true);
    }

    private static boolean hasPower(ServerPlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}