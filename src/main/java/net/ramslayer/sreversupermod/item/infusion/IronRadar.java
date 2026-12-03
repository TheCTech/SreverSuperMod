package net.ramslayer.sreversupermod.item.infusion;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Iron Radar: while holding a pickaxe with it (and the infusion is active), the action bar shows the distance and
// direction to the nearest iron ore. Range 16 / 32 / 48 blocks and updates every 3 / 1.5 / 0.5 seconds by tier. Only loaded chunks are searched, and chunk
// sections without any iron ore in their palette are skipped, so the scan stays cheap.
public class IronRadar {
    private static final int INTERVAL = 10;
    // update interval in ticks per tier (index 0 = tier I), all multiples of INTERVAL
    private static final int[] TIER_INTERVAL = {60, 30, 10};
    private static final int RANGE_PER_TIER = 16;
    private static final int COLOR = 0x4FD8C8;
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int ticks = server.getTicks();
            if (ticks % INTERVAL != 0) {
                return;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                ItemStack tool = player.getMainHandStack();
                int tier = player.isSpectator() ? 0 : Infusions.level(tool, Infusions.IRON_RADAR);
                if (tier <= 0 || !Infusions.isActive(tool, player)
                        || ticks % TIER_INTERVAL[Math.min(tier, TIER_INTERVAL.length) - 1] != 0) {
                    continue;
                }
                int range = tier * RANGE_PER_TIER;
                BlockPos origin = player.getBlockPos();
                List<BlockPos> ores = findOres(player.getServerWorld(), origin, range);
                BlockPos nearest = ores.isEmpty() ? null : ores.get(0);
                player.sendMessage(describe(player, origin, nearest, range).styled(s -> s.withColor(COLOR)), true);
            }
        });
    }

    // every iron ore within range, nearest first
    private static List<BlockPos> findOres(ServerWorld world, BlockPos origin, int range) {
        List<BlockPos> found = new ArrayList<>();
        long maxDist = (long) range * range;
        int minY = Math.max(world.getBottomY(), origin.getY() - range);
        int maxY = Math.min(world.getTopY() - 1, origin.getY() + range);
        for (int cx = ChunkSectionPos.getSectionCoord(origin.getX() - range); cx <= ChunkSectionPos.getSectionCoord(origin.getX() + range); cx++) {
            for (int cz = ChunkSectionPos.getSectionCoord(origin.getZ() - range); cz <= ChunkSectionPos.getSectionCoord(origin.getZ() + range); cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (int sy = ChunkSectionPos.getSectionCoord(minY); sy <= ChunkSectionPos.getSectionCoord(maxY); sy++) {
                    ChunkSection section = chunk.getSection(chunk.sectionCoordToIndex(sy));
                    if (section.isEmpty() || !section.hasAny(IronRadar::isIronOre)) {
                        continue;
                    }
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                if (!isIronOre(section.getBlockState(x, y, z))) {
                                    continue;
                                }
                                BlockPos pos = new BlockPos((cx << 4) + x, (sy << 4) + y, (cz << 4) + z);
                                if (pos.getSquaredDistance(origin) <= maxDist) {
                                    found.add(pos);
                                }
                            }
                        }
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.getSquaredDistance(origin)));
        return found;
    }

    private static boolean isIronOre(BlockState state) {
        return state.isIn(BlockTags.IRON_ORES);
    }

    private static MutableText describe(ServerPlayerEntity player, BlockPos origin, BlockPos ore, int range) {
        String key = "message.sreversupermod.iron_miner.iron_radar.";
        if (ore == null) {
            return Text.translatable(key + "none", range);
        }
        int dx = ore.getX() - origin.getX();
        int dy = ore.getY() - origin.getY();
        int dz = ore.getZ() - origin.getZ();
        int distance = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));

        // yaw 0 faces +Z and grows clockwise, so the angle relative to where the player looks picks the arrow
        String arrow = "•";
        if (dx != 0 || dz != 0) {
            float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float relative = MathHelper.wrapDegrees(targetYaw - player.getYaw());
            arrow = ARROWS[Math.floorMod(Math.round(relative / 45f), 8)];
        }
        Text vertical = dy > 0 ? Text.translatable(key + "up", dy)
                : dy < 0 ? Text.translatable(key + "down", -dy)
                : Text.translatable(key + "level");
        return Text.translatable(key + "found", distance, arrow, vertical);
    }
}
