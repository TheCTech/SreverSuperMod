package net.ramslayer.sreversupermod.event;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

// A player killed by another player has a chance to drop their head
public class PlayerHeadDrops {
    private static final float DROP_CHANCE = 0.1f;

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity victim
                    && source.getAttacker() instanceof PlayerEntity killer
                    && killer != victim
                    && victim.getRandom().nextFloat() < DROP_CHANCE) {
                ItemStack head = new ItemStack(Items.PLAYER_HEAD);
                head.set(DataComponentTypes.PROFILE, new ProfileComponent(victim.getGameProfile()));
                victim.dropStack(head);
            }
        });
    }
}
