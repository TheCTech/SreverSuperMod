package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.antenas.TopAntennaBlock;
import net.ramslayer.sreversupermod.power.TowerAccess;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

public abstract class TowerBlock extends Block {
    // Set by the client, true when the player looking at the tooltip is a Conspiracy Theorist
    private static BooleanSupplier viewerHasAccess = () -> false;
    // Set by the client, true when the player looking at the tooltip can craft antennas but not use them (Redstone Sniffer)
    private static BooleanSupplier viewerCraftsAntennas = () -> false;
    // How hard the owner's own tower counts as while dismantling it, 1.5 is stone
    private static final float DISMANTLE_HARDNESS = 1.5f;
    // Server tick of each player's last tower hit, so area tools (hammers) only count one block per break
    private static final Map<UUID, Integer> LAST_TOWER_HIT_TICK = new HashMap<>();

    public TowerBlock(Settings settings) {
        super(settings);
    }

    public static void setViewerHasAccess(BooleanSupplier check) {
        viewerHasAccess = check;
    }

    public static void setViewerCraftsAntennas(BooleanSupplier check) {
        viewerCraftsAntennas = check;
    }


    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(state.getBlock() instanceof TowerBlock tower)) {
                return true;
            }
            if (player.isCreative()) {
                world.playSound(null, pos, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 1f, 1f);
                return true;
            }
            // The owner takes their own tower apart quickly, from the top down
            if (tower.canDismantle(world, pos, state, player)) {
                // Fallback for pickaxes that can't harvest the block normally, any pickaxe should give the block back
                if (state.getBlock() instanceof TowerModuleBlock module && !module.isMainPart(state)) {
                    // Other parts of tall modules drop nothing themselves, the module still comes back
                    Block.dropStack(world, pos, new ItemStack(state.getBlock()));
                } else if (!player.canHarvest(state) && world instanceof ServerWorld serverWorld) {
                    Block.dropStacks(state, serverWorld, pos, blockEntity, player, player.getMainHandStack());
                }
                return true;
            }
            // Survival hits never remove the block, they damage the whole tower instead (any pickaxe)
            BlockPos basePos = tower.findBase(world, pos);
            // Leftover blocks with no base (e.g. the base was removed) just break normally
            if (basePos == null) {
                return true;
            }
            if (player.getMainHandStack().isIn(ItemTags.PICKAXES) && player.canHarvest(state)
                    && world instanceof ServerWorld serverWorld && basePos != null
                    && world.getBlockEntity(basePos) instanceof TowerBaseBlockEntity base) {
                // A hammer breaks its extra blocks in the same tick: only the first tower block counts, the rest stay
                int tick = serverWorld.getServer().getTicks();
                Integer lastTick = LAST_TOWER_HIT_TICK.put(player.getUuid(), tick);
                if (lastTick != null && lastTick == tick) {
                    return false;
                }
                base.damage(serverWorld, player, pos);
            } else {
                world.playSound(null, pos, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 1f, 1f);
            }
            return false;
        });
        // The health bar shows up as soon as someone starts punching the tower
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer
                    && !player.isCreative() && !player.isSpectator()
                    && world.getBlockState(pos).getBlock() instanceof TowerBlock tower) {
                BlockPos basePos = tower.findBase(world, pos);
                if (basePos != null && world.getBlockEntity(basePos) instanceof TowerBaseBlockEntity base) {
                    base.trackAttacker(serverWorld, serverPlayer);
                }
            }
            return ActionResult.PASS;
        });
        // Creative
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (state.getBlock() instanceof TowerBlock tower) {
                requestScan(world, tower.findBase(world, pos));
            }
        });
    }


    @Nullable
    public abstract BlockPos findBase(BlockView world, BlockPos pos);

    // True when the player is a Conspiracy Theorist who owns this tower and nothing sits on top of this block
    public boolean canDismantle(BlockView world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!TowerAccess.hasPower(player) || !player.getMainHandStack().isIn(ItemTags.PICKAXES)) {
            return false;
        }
        BlockPos basePos = findBase(world, pos);
        if (basePos == null) {
            return true;
        }
        if (!(world.getBlockEntity(basePos) instanceof TowerBaseBlockEntity base)
                || !player.getUuid().equals(base.getOwner())) {
            return false;
        }
        return isExposed(world, pos, state);
    }

    // Modules and antennas can always come off
    protected boolean isExposed(BlockView world, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    protected float calcBlockBreakingDelta(BlockState state, PlayerEntity player, BlockView world, BlockPos pos) {
        if (canDismantle(world, pos, state, player)) {
            // Same formula as vanilla, so better pickaxes, Efficiency and Haste make it faster
            return player.getBlockBreakingSpeed(state) / DISMANTLE_HARDNESS / 30f;
        }
        return super.calcBlockBreakingDelta(state, player, world, pos);
    }

    protected void addStatTooltip(List<Text> lines) {
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType options) {
        List<Text> lines = new ArrayList<>();
        addStatTooltip(lines);
        // A Redstone Sniffer looking at an antenna: everything is crossed out, it's only a crafting ingredient to him
        if ((this instanceof AntennaBlock || this instanceof TopAntennaBlock) && !viewerHasAccess.getAsBoolean() && viewerCraftsAntennas.getAsBoolean()) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.tower.conspiracy_only").formatted(Formatting.DARK_GRAY, Formatting.STRIKETHROUGH));
            for (Text line : lines) {
                tooltip.add(line.copy().formatted(Formatting.DARK_GRAY, Formatting.STRIKETHROUGH));
            }
            tooltip.add(Text.translatable("tooltip.sreversupermod.tower.crafting_ingredient").formatted(Formatting.GREEN));
            return;
        }
        if (!viewerHasAccess.getAsBoolean()) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.tower.conspiracy_only").formatted(Formatting.RED));
        }
        for (Text line : lines) {
            tooltip.add(line.copy().formatted(Formatting.GRAY));
        }
    }


    // Only the owner (or creative) can open a tower or build onto it, towers without an owner can't be edited
    public static boolean canEdit(BlockView world, @Nullable BlockPos basePos, @Nullable PlayerEntity player) {
        if (player == null || player.isCreative() || basePos == null) {
            return true;
        }
        return world.getBlockEntity(basePos) instanceof TowerBaseBlockEntity base && player.getUuid().equals(base.getOwner());
    }

    public static void sendNotOwnerMessage(World world, @Nullable PlayerEntity player) {
        if (player != null && !world.isClient) {
            player.sendMessage(Text.translatable("message.sreversupermod.tower.not_owner"), true);
        }
    }

    protected static void sendLimitMessage(ItemPlacementContext ctx, Block block, int max) {
        PlayerEntity player = ctx.getPlayer();
        if (player != null && !ctx.getWorld().isClient) {
            player.sendMessage(Text.translatable("message.sreversupermod.tower.part_limit", max, block.getName()), true);
        }
    }


    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient && !state.isOf(oldState.getBlock())) {
            requestScan(world, findBase(world, pos));
        }
    }

    private static void requestScan(World world, @Nullable BlockPos basePos) {
        if (basePos != null && world.getBlockEntity(basePos) instanceof TowerBaseBlockEntity base) {
            base.requestScan();
        }
    }
}
