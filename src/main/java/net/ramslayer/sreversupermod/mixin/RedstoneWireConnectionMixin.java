package net.ramslayer.sreversupermod.mixin;

import net.minecraft.block.AbstractRedstoneGateBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.util.math.Direction;
import net.ramslayer.sreversupermod.block.ModBlocks;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Redstone dust only points into the timer, pulse extender and pulse counter from the front and back,
// like a repeater, and never points into the feedback comparator. It points into the chunk loader from
// every side, since a signal turns it off.
@Mixin(RedstoneWireBlock.class)
public abstract class RedstoneWireConnectionMixin {
    @Inject(method = "connectsTo(Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/Direction;)Z", at = @At("HEAD"), cancellable = true)
    private static void sreversupermod$gateConnections(BlockState state, @Nullable Direction dir, CallbackInfoReturnable<Boolean> cir) {
        if (state.isOf(ModBlocks.CHUNK_LOADER)) {
            cir.setReturnValue(dir != null);
        } else if (state.isOf(ModBlocks.FEEDBACK_COMPARATOR)) {
            cir.setReturnValue(false);
        } else if (state.isOf(ModBlocks.REDSTONE_TIMER) || state.isOf(ModBlocks.PULSE_EXTENDER) || state.isOf(ModBlocks.PULSE_COUNTER)) {
            Direction facing = state.get(AbstractRedstoneGateBlock.FACING);
            cir.setReturnValue(facing == dir || facing.getOpposite() == dir);
        }
    }
}
