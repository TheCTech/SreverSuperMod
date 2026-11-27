package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class TowerBlock extends Block {
    public TowerBlock(Settings settings) {
        super(settings);
    }


    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(state.getBlock() instanceof TowerBlock)) {
                return true;
            }
            world.playSound(null, pos, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 1f, 1f);
            return player.isCreative();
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

    protected void addStatTooltip(List<Text> lines) {
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType options) {
        tooltip.add(Text.translatable("tooltip.sreversupermod.tower.conspiracy_only").formatted(Formatting.RED));
        List<Text> lines = new ArrayList<>();
        addStatTooltip(lines);
        for (Text line : lines) {
            tooltip.add(line.copy().formatted(Formatting.GRAY));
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
