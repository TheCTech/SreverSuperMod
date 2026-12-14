package net.ramslayer.sreversupermod.block.tower.power.utils;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

// Which entities a tower power affects. Entries are mob ids (minecraft:zombie), entity type tags (#minecraft:undead)
// or names of players and named mobs (@Steve), * is everything, owner is the tower's owner, attacker is anything that recently
// hit the tower or its owner (see TowerAttackers), and a ! in front turns any of them into an exception (!@Steve, !owner)
// An entity has to match a plain entry and no exception, so an empty list (or one with only exceptions) targets nothing
public record TowerTargetFilter(List<String> entries) {
    public static final String ALL = "*";
    public static final String OWNER = "owner";
    public static final String ATTACKER = "attacker";

    // The tower the filter is checked for, owner and attacker need it (they match nothing without one)
    public interface Context {
        boolean isTowerOwner(Entity entity);

        boolean isTowerAttacker(Entity entity);
    }
    public static final int MAX_ENTRIES = 16;
    public static final TowerTargetFilter EMPTY = new TowerTargetFilter(List.of());
    public static final PacketCodec<ByteBuf, TowerTargetFilter> PACKET_CODEC = PacketCodecs.STRING.collect(PacketCodecs.<ByteBuf, String>toList())
            .xmap(TowerTargetFilter::new, TowerTargetFilter::entries);

    public TowerTargetFilter {
        entries = List.copyOf(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    // The setting that has to be unlocked to use the entry without its !, null for * which is always allowed
    @Nullable
    public static Identifier requiredSetting(String entry) {
        String target = entry.startsWith("!") ? entry.substring(1) : entry;
        if (target.equals(ALL) || target.equals(OWNER) || target.equals(ATTACKER)) {
            return null;
        }
        if (target.startsWith("@")) {
            return TowerSettings.NAME_TARGETING;
        }
        return target.startsWith("#") ? TowerSettings.TAG_TARGETING : TowerSettings.ENTITY_TARGETING;
    }

    // Whether the modules on the tower allow this entry
    public static boolean isAllowed(String entry, Predicate<Identifier> unlocked) {
        Identifier setting = requiredSetting(entry);
        return (setting == null || unlocked.test(setting)) && (!entry.startsWith("!") || unlocked.test(TowerSettings.NEGATION));
    }

    // Entries of the power's default list are always allowed, whatever modules the tower has
    public static boolean isAllowed(String entry, Predicate<Identifier> unlocked, TowerTargetFilter defaults) {
        return defaults.entries().contains(entry) || isAllowed(entry, unlocked);
    }

    public boolean isAllowed(Predicate<Identifier> unlocked, TowerTargetFilter defaults) {
        return entries.stream().allMatch(entry -> isAllowed(entry, unlocked, defaults));
    }

    // The list without the entries the modules on the tower don't allow
    public TowerTargetFilter onlyAllowed(Predicate<Identifier> unlocked, TowerTargetFilter defaults) {
        return isAllowed(unlocked, defaults) ? this
                : new TowerTargetFilter(entries.stream().filter(entry -> isAllowed(entry, unlocked, defaults)).toList());
    }

    // Towers only ever target living entities, and never armor stands, whatever the list says
    public static boolean canTarget(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof ArmorStandEntity);
    }

    public boolean test(Entity entity) {
        return test(entity, null);
    }

    public boolean test(Entity entity, @Nullable Context context) {
        if (!canTarget(entity)) {
            return false;
        }
        boolean targeted = false;
        for (String entry : entries) {
            if (entry.startsWith("!")) {
                if (matches(entry.substring(1), entity, context)) {
                    return false;
                }
            } else {
                targeted |= matches(entry, entity, context);
            }
        }
        return targeted;
    }

    private static boolean matches(String entry, Entity entity, @Nullable Context context) {
        if (entry.equals(ALL)) {
            return true;
        }
        if (entry.equals(OWNER)) {
            return context != null && context.isTowerOwner(entity);
        }
        if (entry.equals(ATTACKER)) {
            return context != null && context.isTowerAttacker(entity);
        }
        if (entry.startsWith("@")) {
            String name = entry.substring(1);
            if (entity instanceof PlayerEntity player) {
                return player.getGameProfile().getName().equalsIgnoreCase(name);
            }
            return entity.hasCustomName() && entity.getCustomName().getString().equalsIgnoreCase(name);
        }
        if (entry.startsWith("#")) {
            Identifier tag = Identifier.tryParse(entry.substring(1));
            return tag != null && entity.getType().isIn(TagKey.of(RegistryKeys.ENTITY_TYPE, tag));
        }
        // Holograms count as players, so minecraft:player (and !minecraft:player) covers them too
        if (entity.getType() == ModEntities.HOLOGRAM && entry.equals(PLAYER_ID)) {
            return true;
        }
        return Registries.ENTITY_TYPE.getId(entity.getType()).toString().equals(entry);
    }

    public static final String PLAYER_ID = Registries.ENTITY_TYPE.getId(EntityType.PLAYER).toString();

    // Turns what the player typed into a full entry, null if it is not a known mob, tag or a name
    @Nullable
    public static String normalize(String input) {
        String text = input.trim();
        boolean not = text.startsWith("!");
        if (not) {
            text = text.substring(1);
        }
        String entry = normalizeTarget(text);
        // !* would just turn the power off
        if (entry == null) {
            return null;
        }
        return (not ? "!" : "") + entry;
    }

    @Nullable
    private static String normalizeTarget(String text) {
        if (text.equals(ALL)) {
            return ALL;
        }
        String word = text.toLowerCase(Locale.ROOT);
        if (word.equals(OWNER) || word.equals(ATTACKER)) {
            return word;
        }
        // Any name works, named mobs can have spaces and symbols too
        if (text.startsWith("@")) {
            return text.length() > 1 ? "@" + text.substring(1).trim() : null;
        }
        text = text.toLowerCase(Locale.ROOT);
        boolean tag = text.startsWith("#");
        if (tag) {
            text = text.substring(1);
        }
        if (text.isEmpty()) {
            return null;
        }
        Identifier id = Identifier.tryParse(text);
        if (id == null) {
            return null;
        }
        if (tag) {
            return Registries.ENTITY_TYPE.getEntryList(TagKey.of(RegistryKeys.ENTITY_TYPE, id)).isPresent() ? "#" + id : null;
        }
        return Registries.ENTITY_TYPE.containsId(id) && isTargetableType(Registries.ENTITY_TYPE.get(id)) ? id.toString() : null;
    }

    // Living entities have default attributes, armor stands do too but are never targeted
    private static boolean isTargetableType(EntityType<?> type) {
        return type != EntityType.ARMOR_STAND && DefaultAttributeRegistry.hasDefinitionFor(type);
    }

    // For the edit screen's error: a real mob id that can't be targeted (not living, or an armor stand)
    public static boolean isUntargetableMob(String input) {
        EntityType<?> type = mobType(input);
        return type != null && !isTargetableType(type);
    }

    // Whether a mob id entry (with or without !) names one of these types, used for a power's always excluded mobs
    public static boolean namesAny(String entry, Set<EntityType<?>> types) {
        EntityType<?> type = mobType(entry);
        return type != null && types.contains(type);
    }

    public boolean namesAny(Set<EntityType<?>> types) {
        return entries.stream().anyMatch(entry -> namesAny(entry, types));
    }

    @Nullable
    private static EntityType<?> mobType(String input) {
        String text = input.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("!")) {
            text = text.substring(1);
        }
        Identifier id = text.startsWith("@") || text.startsWith("#") ? null : Identifier.tryParse(text);
        return id != null && Registries.ENTITY_TYPE.containsId(id) ? Registries.ENTITY_TYPE.get(id) : null;
    }

    // zombie <-> !zombie
    public static String opposite(String entry) {
        return entry.startsWith("!") ? entry.substring(1) : "!" + entry;
    }

    // Checks filters sent by clients
    public boolean isValid() {
        if (entries.size() > MAX_ENTRIES) {
            return false;
        }
        for (String entry : entries) {
            if (!entry.equals(normalize(entry)) || entries.contains(opposite(entry))) {
                return false;
            }
        }
        return entries.stream().distinct().count() == entries.size();
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (String entry : entries) {
            list.add(NbtString.of(entry));
        }
        nbt.put("entries", list);
        return nbt;
    }

    public static TowerTargetFilter fromNbt(NbtCompound nbt) {
        List<String> entries = new ArrayList<>();
        NbtList list = nbt.getList("entries", NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) {
            entries.add(list.getString(i));
        }
        return new TowerTargetFilter(entries);
    }
}
