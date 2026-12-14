package net.ramslayer.sreversupermod.power.fifaplayer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.datafixers.util.Pair;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.RegistryEntryPredicateArgumentType;
import net.minecraft.command.argument.RegistryPredicateArgumentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.Structure;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// Geography Master: a weaker /locate that only tells the distance, never the coordinates or direction
public class GeographyMaster {
    public static final Identifier POWER = SreverSuperMod.id("fifa_player/geography_master");
    public static final String COMMAND = "geolocate";

    private static final int STRUCTURE_RADIUS = 100; // chunks, same as vanilla
    private static final int BIOME_RADIUS = 6400; // blocks, same as vanilla
    private static final int COOLDOWN_TICKS = 60 * 20;

    private static final SimpleCommandExceptionType NO_POWER =
            new SimpleCommandExceptionType(Text.translatable("message.sreversupermod.fifa_player.geolocate.no_power"));
    private static final DynamicCommandExceptionType COOLDOWN = new DynamicCommandExceptionType(
            seconds -> Text.translatable("message.sreversupermod.fifa_player.geolocate.cooldown", seconds));
    private static final DynamicCommandExceptionType NOT_FOUND = new DynamicCommandExceptionType(
            name -> Text.translatable("message.sreversupermod.fifa_player.geolocate.not_found", name));
    private static final DynamicCommandExceptionType STRUCTURE_INVALID = new DynamicCommandExceptionType(
            id -> Text.stringifiedTranslatable("commands.locate.structure.invalid", id));

    private static final Map<UUID, Long> LAST_USE = new HashMap<>();
    // players whose command tree currently shows /geolocate
    private static final Set<UUID> SHOWN = new HashSet<>();

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                registerCommand(dispatcher, registryAccess));

        // The command only shows up for players with the power. Origins is picked after joining,
        // so resend the command tree whenever that changes.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                boolean has = hasPower(player);
                if (has != SHOWN.contains(player.getUuid())) {
                    if (has) {
                        SHOWN.add(player.getUuid());
                    } else {
                        SHOWN.remove(player.getUuid());
                    }
                    server.getPlayerManager().sendCommandTree(player);
                }
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            SHOWN.remove(handler.player.getUuid());
            LAST_USE.remove(handler.player.getUuid());
        });
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    private static void registerCommand(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess registryAccess) {
        dispatcher.register(CommandManager.literal(COMMAND)
                .requires(source -> source.getPlayer() != null && hasPower(source.getPlayer()))
                .then(CommandManager.literal("structure")
                        .then(CommandManager.argument("structure", RegistryPredicateArgumentType.registryPredicate(RegistryKeys.STRUCTURE))
                                .executes(context -> locateStructure(context.getSource(),
                                        RegistryPredicateArgumentType.getPredicate(context, "structure", RegistryKeys.STRUCTURE, STRUCTURE_INVALID)))))
                .then(CommandManager.literal("biome")
                        .then(CommandManager.argument("biome", RegistryEntryPredicateArgumentType.registryEntryPredicate(registryAccess, RegistryKeys.BIOME))
                                .executes(context -> locateBiome(context.getSource(),
                                        RegistryEntryPredicateArgumentType.getRegistryEntryPredicate(context, "biome", RegistryKeys.BIOME))))));
    }

    private static ServerPlayerEntity checkPlayer(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (!hasPower(player)) {
            throw NO_POWER.create();
        }
        long now = source.getServer().getTicks();
        Long last = LAST_USE.get(player.getUuid());
        if (last != null && now - last < COOLDOWN_TICKS) {
            throw COOLDOWN.create(MathHelper.ceil((COOLDOWN_TICKS - (now - last)) / 20.0));
        }
        return player;
    }

    private static int locateStructure(ServerCommandSource source, RegistryPredicateArgumentType.RegistryPredicate<Structure> predicate) throws CommandSyntaxException {
        ServerPlayerEntity player = checkPlayer(source);
        ServerWorld world = source.getWorld();
        Registry<Structure> registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        Optional<? extends RegistryEntryList<Structure>> list = predicate.getKey().map(
                key -> registry.getEntry((RegistryKey<Structure>) key).map(RegistryEntryList::of),
                registry::getEntryList);
        RegistryEntryList<Structure> structures = list.orElseThrow(() -> STRUCTURE_INVALID.create(predicate.asString()));

        BlockPos origin = BlockPos.ofFloored(source.getPosition());
        LAST_USE.put(player.getUuid(), (long) source.getServer().getTicks());
        Pair<BlockPos, RegistryEntry<Structure>> result = world.getChunkManager().getChunkGenerator()
                .locateStructure(world, structures, origin, STRUCTURE_RADIUS, false);
        if (result == null) {
            throw NOT_FOUND.create(predicate.asString());
        }
        return sendDistance(source, origin, result.getFirst(), Text.literal(result.getSecond().getIdAsString()));
    }

    private static int locateBiome(ServerCommandSource source, RegistryEntryPredicateArgumentType.EntryPredicate<Biome> predicate) throws CommandSyntaxException {
        ServerPlayerEntity player = checkPlayer(source);
        BlockPos origin = BlockPos.ofFloored(source.getPosition());
        LAST_USE.put(player.getUuid(), (long) source.getServer().getTicks());
        Pair<BlockPos, RegistryEntry<Biome>> result = source.getWorld().locateBiome(predicate, origin, BIOME_RADIUS, 32, 64);
        if (result == null) {
            throw NOT_FOUND.create(predicate.asString());
        }
        Text name = result.getSecond().getKey()
                .map(key -> (Text) Text.translatable(Util.createTranslationKey("biome", key.getValue())))
                .orElse(Text.literal(predicate.asString()));
        return sendDistance(source, origin, result.getFirst(), name);
    }

    private static int sendDistance(ServerCommandSource source, BlockPos from, BlockPos to, Text name) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        int distance = MathHelper.floor(MathHelper.sqrt(dx * dx + dz * dz));
        source.sendFeedback(() -> Text.translatable("message.sreversupermod.fifa_player.geolocate.found", name, distance), false);
        return distance;
    }
}
