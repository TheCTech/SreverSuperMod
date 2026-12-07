package net.ramslayer.sreversupermod.item.hologram;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.ramslayer.sreversupermod.entity.ModEntities;
import net.ramslayer.sreversupermod.entity.hologram.HologramEntity;

import java.util.List;

// Projects a hologram: on the clicked block's face, or where they stand when used in the air
public class HologramItem extends Item {
    public HologramItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null) {
            return ActionResult.PASS;
        }
        BlockPos pos = context.getBlockPos().offset(context.getSide());
        return project(context.getWorld(), player, context.getStack(), Vec3d.ofBottomCenter(pos), player.getYaw() + 180.0F)
                ? ActionResult.success(context.getWorld().isClient)
                : ActionResult.FAIL;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        return project(world, player, stack, player.getPos(), player.getYaw())
                ? TypedActionResult.success(stack, world.isClient)
                : TypedActionResult.fail(stack);
    }

    private static boolean project(World world, PlayerEntity player, ItemStack stack, Vec3d pos, float yaw) {
        if (!world.getBlockCollisions(null, ModEntities.HOLOGRAM.getDimensions().getBoxAt(pos)).iterator().hasNext()) {
            if (world instanceof ServerWorld serverWorld) {
                HologramEntity hologram = ModEntities.HOLOGRAM.create(serverWorld);
                if (hologram == null) {
                    return false;
                }
                hologram.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
                hologram.face(yaw);
                serverWorld.spawnEntity(hologram);
                serverWorld.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.8F, 1.6F);
                hologram.emitGameEvent(GameEvent.ENTITY_PLACE, player);
            }
            stack.decrementUnlessCreative(1, player);
            return true;
        }
        return false;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.sreversupermod.hologram").formatted(Formatting.GRAY));
    }
}
