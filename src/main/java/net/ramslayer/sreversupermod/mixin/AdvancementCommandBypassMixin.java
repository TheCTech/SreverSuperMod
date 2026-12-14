package net.ramslayer.sreversupermod.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;
import org.spongepowered.asm.mixin.Mixin;

// /advancement grant ignores the origin lock (OriginAdvancementLockMixin), so ops can give any player any branch advancement.
// Targets AdvancementCommand.Operation.GRANT (the enum's first anonymous class)
@Mixin(targets = "net.minecraft.server.command.AdvancementCommand$Operation$1")
public class AdvancementCommandBypassMixin {
    @WrapMethod(method = "processEach")
    private boolean bypassOriginLock(ServerPlayerEntity player, AdvancementEntry advancement, Operation<Boolean> original) {
        boolean previous = OriginAdvancements.commandBypass;
        OriginAdvancements.commandBypass = true;
        try {
            return original.call(player, advancement);
        } finally {
            OriginAdvancements.commandBypass = previous;
        }
    }

    @WrapMethod(method = "processEachCriterion")
    private boolean bypassOriginLockCriterion(ServerPlayerEntity player, AdvancementEntry advancement, String criterion,
                                              Operation<Boolean> original) {
        boolean previous = OriginAdvancements.commandBypass;
        OriginAdvancements.commandBypass = true;
        try {
            return original.call(player, advancement, criterion);
        } finally {
            OriginAdvancements.commandBypass = previous;
        }
    }
}
