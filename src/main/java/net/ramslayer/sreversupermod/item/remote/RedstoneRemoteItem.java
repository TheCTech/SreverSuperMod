package net.ramslayer.sreversupermod.item.remote;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.redstone.WirelessBlock;
import net.ramslayer.sreversupermod.block.redstone.WirelessChannels;
import net.ramslayer.sreversupermod.item.ModDataComponents;

import java.util.List;

// Sneak-use on a Wireless Transmitter or Receiver to tune to its channel, then use anywhere to
// turn that channel on for 1 second. Works from any distance and dimension.
public class RedstoneRemoteItem extends Item {
    private static final int PULSE_TICKS = 20;
    private static final int COOLDOWN_TICKS = 64 * 20;

    public RedstoneRemoteItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        World world = context.getWorld();
        if (player == null || !player.isSneaking() || !(world.getBlockState(context.getBlockPos()).getBlock() instanceof WirelessBlock)) {
            // Not tuning: fall through to use() so clicking a block still presses the button
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            int channel = WirelessBlock.getChannel(world, context.getBlockPos());
            context.getStack().set(ModDataComponents.REMOTE_CHANNEL, channel);
            player.sendMessage(Text.translatable("message.sreversupermod.redstone_remote.tuned",
                    WirelessChannels.format(channel)), true);
        }
        world.playSound(player, context.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 0.6F, 1.6F);
        return ActionResult.success(world.isClient);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        Integer channel = stack.get(ModDataComponents.REMOTE_CHANNEL);
        if (channel == null) {
            if (!world.isClient) {
                player.sendMessage(Text.translatable("message.sreversupermod.redstone_remote.not_tuned"), true);
            }
            return TypedActionResult.fail(stack);
        }
        player.getItemCooldownManager().set(this, COOLDOWN_TICKS);
        world.playSound(player, player.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.4F, 1.4F);
        if (world instanceof ServerWorld serverWorld) {
            WirelessChannels.get(serverWorld.getServer()).pulse(channel, PULSE_TICKS,
                    new WirelessChannels.PulseSource(player.getUuid(), GlobalPos.create(world.getRegistryKey(), player.getBlockPos())));
            player.sendMessage(Text.translatable("message.sreversupermod.redstone_remote.pulse",
                    WirelessChannels.format(channel)), true);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        Integer channel = stack.get(ModDataComponents.REMOTE_CHANNEL);
        if (channel == null) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.redstone_remote.not_tuned").formatted(Formatting.GRAY));
        } else {
            tooltip.add(Text.translatable("tooltip.sreversupermod.redstone_remote.channel",
                    WirelessChannels.format(channel)).formatted(Formatting.GRAY));
        }
    }
}
