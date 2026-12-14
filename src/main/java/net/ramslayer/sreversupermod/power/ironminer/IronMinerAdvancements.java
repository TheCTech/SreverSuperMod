package net.ramslayer.sreversupermod.power.ironminer;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.StatFormatter;
import net.minecraft.stat.Stats;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;
import net.ramslayer.sreversupermod.effect.ModEffects;

import java.util.UUID;

// Iron Minor advancements that need code: iron ore milestones, lightning, Anvil Drop kills, dying while Overburdened.
// The rest are plain advancement JSON in data/sreversupermod/advancement/origins/iron_miner/
public class IronMinerAdvancements {
    // Iron ores (iron + deepslate iron) actually mined, Silk Touch doesn't count. Kept as a custom stat so it's saved
    // with the player's other stats. One advancement per milestone: iron_miner/mined_<count>, the last is 10% of the
    // world's 2,707,031 iron ores
    public static final Identifier IRON_ORES_MINED = SreverSuperMod.id("iron_ores_mined");
    public static final int[] MINED_MILESTONES = {1, 1000, 27070, 270703};

    // Command tag on anvils dropped with Anvil Drop, followed by the dropper's UUID
    public static final String ANVIL_TAG = "sreversupermod_anvil_drop:";

    public static void register() {
        Registry.register(Registries.CUSTOM_STAT, IRON_ORES_MINED, IRON_ORES_MINED);
        Stats.CUSTOM.getOrCreateStat(IRON_ORES_MINED, StatFormatter.DEFAULT);

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity serverPlayer) || !state.isOf(Blocks.IRON_ORE) && !state.isOf(Blocks.DEEPSLATE_IRON_ORE)
                    || serverPlayer.isCreative() || !BadBack.hasPower(serverPlayer) || hasSilkTouch(serverPlayer)) {
                return;
            }
            serverPlayer.incrementStat(IRON_ORES_MINED);
            int mined = serverPlayer.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(IRON_ORES_MINED));
            for (int milestone : MINED_MILESTONES) {
                if (mined >= milestone) {
                    OriginAdvancements.grant(serverPlayer, "iron_miner/mined_" + milestone);
                }
            }
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
            if (entity instanceof ServerPlayerEntity player && source.isIn(DamageTypeTags.IS_LIGHTNING) && LightningRod.hasPower(player)) {
                OriginAdvancements.grant(player, "iron_miner/struck_by_lightning");
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayerEntity victim)) {
                return;
            }
            if (BadBack.hasPower(victim) && victim.hasStatusEffect(ModEffects.OVERBURDENED)) {
                OriginAdvancements.grant(victim, "iron_miner/overburdened_death");
            }
            if (source.isOf(DamageTypes.FALLING_ANVIL) && source.getSource() instanceof FallingBlockEntity anvil) {
                ServerPlayerEntity dropper = dropper(anvil);
                if (dropper != null && dropper != victim) {
                    OriginAdvancements.grant(dropper, "iron_miner/anvil_kill");
                }
            }
        });
    }

    private static boolean hasSilkTouch(ServerPlayerEntity player) {
        var silkTouch = player.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.SILK_TOUCH);
        return silkTouch.isPresent() && EnchantmentHelper.getLevel(silkTouch.get(), player.getMainHandStack()) > 0;
    }

    private static ServerPlayerEntity dropper(Entity anvil) {
        for (String tag : anvil.getCommandTags()) {
            if (tag.startsWith(ANVIL_TAG) && anvil.getServer() != null) {
                try {
                    return anvil.getServer().getPlayerManager().getPlayer(UUID.fromString(tag.substring(ANVIL_TAG.length())));
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
