package net.ramslayer.sreversupermod.power;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;
import net.ramslayer.sreversupermod.entity.ModEntities;

import java.util.Map;

// The Bomb's advancements (data/sreversupermod/advancement/origins/bomb/), all granted when she eats something with Devour
public class BombAdvancements {
    // Appetite level 100 (amplifier 99)
    public static final int APPETITE_GOAL_AMPLIFIER = 99;
    private static final Map<EntityType<?>, String> SPECIAL = Map.of(
            EntityType.ENDER_DRAGON, "dragon",
            EntityType.WARDEN, "warden",
            EntityType.WITHER, "wither",
            EntityType.ELDER_GUARDIAN, "elder_guardian",
            EntityType.PLAYER, "cannibalism",
            ModEntities.HOLOGRAM, "e_snack"
    );

    public static void onDevour(ServerPlayerEntity player, LivingEntity target, int appetiteAmplifier) {
        OriginAdvancements.grant(player, "bomb/nom_nom");
        // One criterion per entity type, named after its id ("minecraft:cow" -> "minecraft_cow")
        Identifier id = Registries.ENTITY_TYPE.getId(target.getType());
        OriginAdvancements.grantCriterion(player, "bomb/eat_everything", id.getNamespace() + "_" + id.getPath());
        String special = SPECIAL.get(target.getType());
        if (special != null) {
            OriginAdvancements.grant(player, "bomb/" + special);
        }
        if (appetiteAmplifier >= APPETITE_GOAL_AMPLIFIER) {
            OriginAdvancements.grant(player, "bomb/appetite_100");
        }
        if (appetiteAmplifier >= BombDevour.MAX_APPETITE_AMPLIFIER) {
            OriginAdvancements.grant(player, "bomb/appetite_max");
        }
    }
}
