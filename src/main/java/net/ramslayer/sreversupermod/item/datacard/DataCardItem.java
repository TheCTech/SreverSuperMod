package net.ramslayer.sreversupermod.item.datacard;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.entity.hologrammob.HologramMobs;
import net.ramslayer.sreversupermod.item.ModDataComponents;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A blank card in the off hand records the first mob its holder kills, and is done after enough kills of that mob
 * (depends on its HologramTier). Crafting a card on its own erases it (recipe data_card_erase).
 * A done card goes into a Cartridge Module, so the tower's Projector Module can project that mob.
 */
public class DataCardItem extends Item {
    public DataCardItem(Settings settings) {
        super(settings);
    }

    public static void register() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (killer instanceof ServerPlayerEntity player && !(killed instanceof PlayerEntity) && !HologramMobs.isHologram(killed)) {
                recordKill(player, killed);
            }
        });
    }

    @Nullable
    public static DataCard getCard(ItemStack stack) {
        return stack.get(ModDataComponents.DATA_CARD);
    }

    // The mob a finished card holds, null for a blank or unfinished one
    @Nullable
    public static EntityType<?> getRecordedMob(ItemStack stack) {
        DataCard card = getCard(stack);
        return stack.getItem() instanceof DataCardItem && card != null && card.isComplete() ? card.type() : null;
    }

    // Counts toward a card already recording this mob, otherwise starts a blank one on it
    private static void recordKill(ServerPlayerEntity player, LivingEntity killed) {
        if (!(killed instanceof MobEntity) || HologramTier.of(killed.getType()) == null) {
            return;
        }
        // Only the card in the off hand records
        PlayerInventory inventory = player.getInventory();
        ItemStack target = player.getOffHandStack();
        if (!(target.getItem() instanceof DataCardItem)) {
            return;
        }
        DataCard current = getCard(target);
        if (current != null && (current.isComplete() || current.type() != killed.getType())) {
            return;
        }
        DataCard old = getCard(target);
        DataCard card = new DataCard(Registries.ENTITY_TYPE.getId(killed.getType()), old == null ? 1 : old.kills() + 1);
        if (target.getCount() > 1) {
            // Shouldn't happen (cards don't stack), but split one off so the rest stay blank
            ItemStack one = target.split(1);
            one.set(ModDataComponents.DATA_CARD, card);
            if (!inventory.insertStack(one)) {
                player.dropItem(one, false);
            }
        } else {
            target.set(ModDataComponents.DATA_CARD, card);
        }
        if (card.isComplete()) {
            player.sendMessage(Text.translatable("message.sreversupermod.data_card.complete", killed.getType().getName()), true);
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.7F, 1.6F);
        } else {
            player.sendMessage(Text.translatable("message.sreversupermod.data_card.progress", killed.getType().getName(),
                    card.kills(), card.killsNeeded()), true);
        }
    }

    @Override
    public Text getName(ItemStack stack) {
        EntityType<?> mob = getRecordedMob(stack);
        return mob != null ? Text.translatable("item.sreversupermod.data_card.recorded", mob.getName()) : super.getName(stack);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getRecordedMob(stack) != null || super.hasGlint(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        DataCard card = getCard(stack);
        HologramTier tier = card == null ? null : card.tier();
        if (card == null || tier == null) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.blank").formatted(Formatting.GRAY));
            return;
        }
        tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.tier", tier.getName()).formatted(Formatting.GRAY));
        boolean complete = card.isComplete();
        if (!complete) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.progress", card.type().getName(),
                    card.kills(), card.killsNeeded()).formatted(Formatting.GRAY));
            tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.offhand").formatted(Formatting.DARK_GRAY));
        }
        // The stats show from the first kill on, so you know what you're recording
        // Shown without the 2s gap (58s reads as 60s), the holograms really go 2s early to make room for the next wave
        int life = tier.getStability();
        tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.wave_size", tier.getWaveSize()).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.cooldown",
                TowerPower.formatNumber(tier.getCooldown() / 20.0)).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.stability",
                TowerPower.formatNumber(life / 20.0)).formatted(Formatting.GRAY));
        if (tier == HologramTier.BOSS) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.boss").formatted(Formatting.LIGHT_PURPLE));
            tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.boss_limit").formatted(Formatting.LIGHT_PURPLE));
        }
        if (complete) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.data_card.complete").formatted(Formatting.DARK_GRAY));
        }
    }
}
