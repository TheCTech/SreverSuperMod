package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributeModifier.Operation;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.advancement.OriginAdvancements;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Speedrunner categories: every vanilla advancement in a tab gives a small buff, finishing the whole tab gives a big one.
// Counts are recomputed once a second; attribute buffs are persistent modifiers that scale with the count.
public class AdvancementCategories {
    public static final Identifier POWER = SreverSuperMod.id("speedrunner/all_advancements");

    // Hunger drain reduction per Husbandry advancement
    public static final float EXHAUSTION_PER_ADVANCEMENT = 0.015f;

    public enum Category {
        // Each category: tab folder, number shown per advancement on the advancement screen,
        // then the small buff (given once per advancement),
        // then the full-tab buff. A null attribute means that buff is handled in code instead.

        // +2% mining speed per advancement, +1 block reach for the full tab
        MINECRAFT("story", 2,
                EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.02, Operation.ADD_MULTIPLIED_BASE,
                EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE, 1.0, Operation.ADD_VALUE),

        // +0.25 armor per advancement, fire immunity for the full tab (see register())
        NETHER("nether", 0.25,
                EntityAttributes.GENERIC_ARMOR, 0.25, Operation.ADD_VALUE,
                null, 0, null),

        // +half a heart per advancement, no fall damage for the full tab
        THE_END("end", 0.5,
                EntityAttributes.GENERIC_MAX_HEALTH, 1.0, Operation.ADD_VALUE,
                EntityAttributes.GENERIC_FALL_DAMAGE_MULTIPLIER, -1.0, Operation.ADD_MULTIPLIED_TOTAL),

        // +0.5% movement speed per advancement, step up full blocks for the full tab
        ADVENTURE("adventure", 0.5,
                EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.005, Operation.ADD_MULTIPLIED_BASE,
                EntityAttributes.GENERIC_STEP_HEIGHT, 0.5, Operation.ADD_VALUE),

        // Slower hunger per advancement (see HusbandryExhaustionMixin), +2 hearts for the full tab
        HUSBANDRY("husbandry", 1.5,
                null, 0, null,
                EntityAttributes.GENERIC_MAX_HEALTH, 4.0, Operation.ADD_VALUE);

        final String folder;
        final double shownStep;
        final RegistryEntry<EntityAttribute> smallAttribute, fullAttribute;
        final double smallAmount, fullAmount;
        final Operation smallOperation, fullOperation;
        final Identifier smallId, fullId;

        Category(String folder, double shownStep,
                 RegistryEntry<EntityAttribute> smallAttribute, double smallAmount, Operation smallOperation,
                 RegistryEntry<EntityAttribute> fullAttribute, double fullAmount, Operation fullOperation) {
            String power = "speedrunner/category_" + name().toLowerCase(Locale.ROOT); // modifier id prefix
            this.folder = folder + "/";
            this.shownStep = shownStep;
            this.smallAttribute = smallAttribute;
            this.smallAmount = smallAmount;
            this.smallOperation = smallOperation;
            this.fullAttribute = fullAttribute;
            this.fullAmount = fullAmount;
            this.fullOperation = fullOperation;
            this.smallId = SreverSuperMod.id(power + "/per_advancement");
            this.fullId = SreverSuperMod.id(power + "/full_category");
        }

        // Lang keys: advancements.sreversupermod.speedrunner.<category>.small (takes the amount) and .full
        public String langKey(String suffix) {
            return "advancements.sreversupermod.speedrunner." + name().toLowerCase(Locale.ROOT) + "." + suffix;
        }

        public double shownStep() {
            return shownStep;
        }

        // Which category a vanilla advancement belongs to, or null
        public static Category of(Identifier advancement) {
            if (!advancement.getNamespace().equals("minecraft")) return null;
            for (Category category : values()) {
                if (advancement.getPath().startsWith(category.folder)) return category;
            }
            return null;
        }
    }

    // player -> completed advancements per category (index = ordinal), and whether the whole tab is done
    private static final Map<UUID, int[]> DONE = new HashMap<>();
    private static final Map<UUID, boolean[]> FULL = new HashMap<>();
    // Players whose advancements were last sent with everything revealed
    private static final Set<UUID> REVEALED = new HashSet<>();
    // Tab root advancements granted just to make their tab show up, revoked on the next update
    private static final Map<UUID, List<AdvancementEntry>> PENDING_REVOKE = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 == 0) update(server);
        });

        // Full Nether tab: immune to fire and lava
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
            !(source.isIn(DamageTypeTags.IS_FIRE) && hasFull(entity, Category.NETHER)));
    }

    public static boolean hasFull(Entity entity, Category category) {
        boolean[] full = FULL.get(entity.getUuid());
        return full != null && full[category.ordinal()] && isSpeedrunner(entity);
    }

    // Multiplier for exhaustion (hunger drain), used by the Husbandry mixin
    public static float exhaustionMultiplier(PlayerEntity player) {
        int[] done = DONE.get(player.getUuid());
        if (done == null || !isSpeedrunner(player)) return 1.0f;
        return Math.max(0.0f, 1.0f - EXHAUSTION_PER_ADVANCEMENT * done[Category.HUSBANDRY.ordinal()]);
    }

    private static void update(MinecraftServer server) {
        Category[] categories = Category.values();
        DONE.keySet().retainAll(server.getPlayerManager().getPlayerList().stream().map(Entity::getUuid).toList());
        FULL.keySet().retainAll(DONE.keySet());
        REVEALED.retainAll(DONE.keySet());
        PENDING_REVOKE.keySet().retainAll(DONE.keySet());

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            revokePendingRoots(player);
            int[] done = new int[categories.length];
            int[] total = new int[categories.length];
            for (AdvancementEntry entry : server.getAdvancementLoader().getAdvancements()) {
                Category category = Category.of(entry.id());
                if (category == null) continue;
                total[category.ordinal()]++;
                if (player.getAdvancementTracker().getProgress(entry).isDone()) done[category.ordinal()]++;
            }

            // Speedrunners get every advancement sent to them (see AdvancementVisibilityMixin).
            // When that changes, resend the player's advancements so the screen updates.
            boolean speedrunner = isSpeedrunner(player);
            if (speedrunner != REVEALED.contains(player.getUuid())) {
                if (speedrunner) REVEALED.add(player.getUuid());
                else REVEALED.remove(player.getUuid());
                player.getAdvancementTracker().reload(server.getAdvancementLoader());
                if (speedrunner) grantMissingRoots(server, player);
            }

            boolean[] full = new boolean[categories.length];
            for (Category category : categories) {
                int i = category.ordinal();
                boolean has = isSpeedrunner(player);
                full[i] = total[i] > 0 && done[i] == total[i];
                setModifier(player, category.smallAttribute, category.smallId, has ? category.smallAmount * done[i] : 0, category.smallOperation);
                setModifier(player, category.fullAttribute, category.fullId, has && full[i] ? category.fullAmount : 0, category.fullOperation);
            }
            DONE.put(player.getUuid(), done);
            FULL.put(player.getUuid(), full);
            if (speedrunner) originAdvancements(player, full);

            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }

    // Origin tree: one whole vanilla tab, then all of them
    private static void originAdvancements(ServerPlayerEntity player, boolean[] full) {
        boolean any = false, all = true;
        for (boolean tab : full) {
            any |= tab;
            all &= tab;
        }
        if (any) OriginAdvancements.grant(player, "speedrunner/category_complete");
        if (all) OriginAdvancements.grant(player, "speedrunner/all_categories");
    }

    // Vanilla never sends a tab you have no progress in. Granting its root advancement (no toast or chat message)
    // makes the tab show up; it is revoked again on the next update, and the tab stays visible.
    private static void grantMissingRoots(MinecraftServer server, ServerPlayerEntity player) {
        List<AdvancementEntry> granted = new ArrayList<>();
        for (Category category : Category.values()) {
            AdvancementEntry root = server.getAdvancementLoader().get(Identifier.ofVanilla(category.folder + "root"));
            if (root == null || player.getAdvancementTracker().getProgress(root).isDone()) continue;
            for (String criterion : root.value().criteria().keySet()) player.getAdvancementTracker().grantCriterion(root, criterion);
            granted.add(root);
        }
        if (!granted.isEmpty()) PENDING_REVOKE.put(player.getUuid(), granted);
    }

    private static void revokePendingRoots(ServerPlayerEntity player) {
        List<AdvancementEntry> granted = PENDING_REVOKE.remove(player.getUuid());
        if (granted == null) return;
        for (AdvancementEntry root : granted) {
            for (String criterion : root.value().criteria().keySet()) player.getAdvancementTracker().revokeCriterion(root, criterion);
        }
    }

    // Keeps one modifier per id at the given amount; 0 removes it
    private static void setModifier(PlayerEntity player, RegistryEntry<EntityAttribute> attribute, Identifier id, double amount, Operation operation) {
        if (attribute == null) return;
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);
        if (instance == null) return;
        EntityAttributeModifier current = instance.getModifier(id);
        if (current != null && current.value() == amount) return;
        if (current != null) instance.removeModifier(id);
        if (amount != 0) instance.addPersistentModifier(new EntityAttributeModifier(id, amount, operation));
    }

    // Modifier ids set in code here, so StaleModifierCleanup leaves them alone
    public static Set<Identifier> modifierIds() {
        Set<Identifier> ids = new HashSet<>();
        for (Category category : Category.values()) {
            ids.add(category.smallId);
            ids.add(category.fullId);
        }
        return ids;
    }

    public static boolean isSpeedrunner(Entity entity) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
