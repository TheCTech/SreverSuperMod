package net.ramslayer.sreversupermod.mixin;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;
import net.ramslayer.sreversupermod.power.DeathProficiency;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Workers' Insurance: granted for crafting an Ancient Philosopher totem, not for just having one (the starting totem doesn't count)
@Mixin(Item.class)
public class PhilosopherTotemCraftMixin {
    @Inject(method = "onCraftByPlayer", at = @At("HEAD"))
    private void sreversupermod$craftTotemAdvancement(ItemStack stack, World world, PlayerEntity player, CallbackInfo ci) {
        if (player instanceof ServerPlayerEntity serverPlayer && stack.isOf(Items.TOTEM_OF_UNDYING)
                && stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).contains(DeathProficiency.TOTEM_TAG)) {
            OriginAdvancements.grant(serverPlayer, "ancient_philosopher/craft_totem");
        }
    }
}
