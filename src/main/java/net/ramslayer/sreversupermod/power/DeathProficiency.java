package net.ramslayer.sreversupermod.power;

import net.minecraft.stat.Stats;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameRules;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.ArrayList;
import java.util.List;

// Ancient Philosopher: on death, keep a random 20% of inventory stacks and 50% of experience
public class DeathProficiency {
    public static final Identifier POWER = SreverSuperMod.id("ancient_philosopher/death_proficiency_keep_on_death");

    private static final float ITEM_KEEP_FRACTION = 0.2f;
    private static final float XP_KEEP_FRACTION = 0.5f;

    public record KeptStack(int slot, ItemStack stack) {
        public static final Codec<KeptStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("slot").forGetter(KeptStack::slot),
                ItemStack.CODEC.fieldOf("stack").forGetter(KeptStack::stack)
        ).apply(instance, KeptStack::new));
    }

    // Persistent, so the kept items survive a player logging out on the death screen
    public static final AttachmentType<List<KeptStack>> KEPT_ITEMS = AttachmentRegistry.createPersistent(
            SreverSuperMod.id("death_proficiency_kept_items"), KeptStack.CODEC.listOf());

    public static void register() {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) {
                return;
            }
            restoreItems(oldPlayer, newPlayer);
            // Even with the Totems: earned by dying at all
            if (hasPower(oldPlayer)) {
                OriginAdvancements.grant(newPlayer, "ancient_philosopher/even_with_totems");
                int deaths = newPlayer.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.DEATHS));
                if (deaths >= 10) {
                    OriginAdvancements.grant(newPlayer, "ancient_philosopher/deaths_10");
                }
                if (deaths >= 50) {
                    OriginAdvancements.grant(newPlayer, "ancient_philosopher/deaths_50");
                }
                if (deaths >= 100) {
                    OriginAdvancements.grant(newPlayer, "ancient_philosopher/deaths_100");
                }
            }
            if (hasPower(oldPlayer) && !oldPlayer.getWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) {
                long kept = (long) Math.floor(totalExperience(oldPlayer) * XP_KEEP_FRACTION);
                newPlayer.addExperience((int) Math.min(kept, Integer.MAX_VALUE));
            }
        });
    }

    // Called from PlayerEntity#dropInventory right before the inventory is dropped (after curse of vanishing)
    public static void keepItems(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity) || !hasPower(player)) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.size(); i++) {
            if (!inventory.getStack(i).isEmpty()) {
                slots.add(i);
            }
        }
        if (slots.isEmpty()) {
            return;
        }

        Random random = player.getRandom();
        // 20% of the stacks, with the fraction rounded up or down by chance (so 3 stacks = 60% chance to keep one)
        float exact = slots.size() * ITEM_KEEP_FRACTION;
        int keepCount = (int) exact;
        if (random.nextFloat() < exact - keepCount) {
            keepCount++;
        }
        if (keepCount == 0) {
            return;
        }

        List<KeptStack> kept = new ArrayList<>();
        for (int i = 0; i < keepCount; i++) {
            int pick = i + random.nextInt(slots.size() - i);
            int slot = slots.get(pick);
            slots.set(pick, slots.get(i));
            kept.add(new KeptStack(slot, inventory.removeStack(slot)));
        }

        List<KeptStack> previous = player.getAttached(KEPT_ITEMS);
        if (previous != null) {
            kept.addAll(previous);
        }
        player.setAttached(KEPT_ITEMS, kept);
    }

    private static void restoreItems(ServerPlayerEntity oldPlayer, ServerPlayerEntity newPlayer) {
        List<KeptStack> kept = oldPlayer.removeAttached(KEPT_ITEMS);
        if (kept == null) {
            return;
        }
        PlayerInventory inventory = newPlayer.getInventory();
        for (KeptStack entry : kept) {
            ItemStack stack = entry.stack().copy();
            if (entry.slot() >= 0 && entry.slot() < inventory.size() && inventory.getStack(entry.slot()).isEmpty()) {
                inventory.setStack(entry.slot(), stack);
            } else {
                inventory.offerOrDrop(stack);
            }
        }
    }

    // Total experience points the player currently holds (level + progress bar)
    private static long totalExperience(PlayerEntity player) {
        long level = player.experienceLevel;
        long points;
        if (level <= 16) {
            points = level * level + 6 * level;
        } else if (level <= 31) {
            points = (long) (2.5 * level * level - 40.5 * level + 360);
        } else {
            points = (long) (4.5 * level * level - 162.5 * level + 2220);
        }
        return points + Math.round(player.experienceProgress * player.getNextLevelExperience());
    }

    public static final String TOTEM_TAG = "sreversupermod_philosopher_totem";

    // Totems crafted with this power only save someone who has the power too
    public static boolean canUseTotem(LivingEntity entity, ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null || !data.contains(TOTEM_TAG)) {
            return true;
        }
        return entity instanceof PlayerEntity player && hasPower(player);
    }

    private static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
