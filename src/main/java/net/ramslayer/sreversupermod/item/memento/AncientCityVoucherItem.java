package net.ramslayer.sreversupermod.item.memento;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.List;

// Use to consume it: counts as having visited the ancient city for every location criterion
public class AncientCityVoucherItem extends Item {

    public AncientCityVoucherItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(stack);
        }
        VisitCredit.grantStructure((ServerPlayerEntity) user, StructureKeys.ANCIENT_CITY);
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        user.sendMessage(Text.translatable("message.sreversupermod.ancient_city_voucher.used"), true);
        stack.decrementUnlessCreative(1, user);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.sreversupermod.ancient_city_voucher").formatted(Formatting.GRAY));
    }
}
