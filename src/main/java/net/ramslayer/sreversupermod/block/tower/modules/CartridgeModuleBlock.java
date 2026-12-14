package net.ramslayer.sreversupermod.block.tower.modules;

import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.block.tower.abstracts.FunctionModuleBlock;
import net.ramslayer.sreversupermod.block.tower.abstracts.ModuleDefinition;
import net.ramslayer.sreversupermod.item.datacard.DataCardItem;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

// Holds one finished Data Card, the tower's Projector Module (any tier) projects the mobs of all its cartridges
public class CartridgeModuleBlock extends FunctionModuleBlock implements BlockEntityProvider {
    private static final double[][] SHAPE = {
            {5, 4, 15, 11, 12, 16},  // plug
            {4, 3, 12, 12, 13, 15},  // body
            {5, 9, 11, 11, 11, 12},  // top screen
            {5, 5, 11, 11, 7, 12}    // bottom screen
    };

    public CartridgeModuleBlock(Settings settings) {
        super(settings, ModuleDefinition.EMPTY, SHAPE);
    }

    @Override
    public int getMaxPerTower() {
        return 4;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CartridgeModuleBlockEntity(pos, state);
    }

    // Puts a finished card in
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DataCardItem)) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(world.getBlockEntity(pos) instanceof CartridgeModuleBlockEntity cartridge)) {
            return ItemActionResult.FAIL;
        }
        if (world.isClient) {
            return ItemActionResult.SUCCESS;
        }
        if (!canEdit(world, findBase(world, pos), player)) {
            sendNotOwnerMessage(world, player);
            return ItemActionResult.SUCCESS;
        }
        EntityType<?> mob = DataCardItem.getRecordedMob(stack);
        if (mob == null) {
            player.sendMessage(Text.translatable("message.sreversupermod.cartridge.unfinished"), true);
            return ItemActionResult.SUCCESS;
        }
        if (!cartridge.getCard().isEmpty()) {
            player.sendMessage(Text.translatable("message.sreversupermod.cartridge.full"), true);
            return ItemActionResult.SUCCESS;
        }
        cartridge.setCard(stack.splitUnlessCreative(1, player));
        world.playSound(null, pos, SoundEvents.ITEM_BUNDLE_INSERT, SoundCategory.BLOCKS, 0.8F, 1.0F);
        player.sendMessage(Text.translatable("message.sreversupermod.cartridge.inserted", mob.getName()), true);
        return ItemActionResult.SUCCESS;
    }

    // Empty hand: takes the card out, or says what's in it
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CartridgeModuleBlockEntity cartridge)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!canEdit(world, findBase(world, pos), player)) {
            sendNotOwnerMessage(world, player);
            return ActionResult.SUCCESS;
        }
        ItemStack card = cartridge.getCard();
        if (card.isEmpty()) {
            player.sendMessage(Text.translatable("message.sreversupermod.cartridge.empty"), true);
            return ActionResult.SUCCESS;
        }
        cartridge.setCard(ItemStack.EMPTY);
        if (!player.getInventory().insertStack(card)) {
            player.dropItem(card, false);
        }
        world.playSound(null, pos, SoundEvents.ITEM_BUNDLE_REMOVE_ONE, SoundCategory.BLOCKS, 0.8F, 1.0F);
        return ActionResult.SUCCESS;
    }

    // The card drops when the cartridge goes
    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof CartridgeModuleBlockEntity cartridge
                && !cartridge.getCard().isEmpty()) {
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), cartridge.getCard());
            cartridge.setCard(ItemStack.EMPTY);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType options) {
        super.appendTooltip(stack, context, tooltip, options);
        tooltip.add(Text.translatable("tooltip.sreversupermod.cartridge.use").formatted(Formatting.GRAY));
    }
}
