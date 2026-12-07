package net.ramslayer.sreversupermod.block.redstone;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

// Shared base of the Wireless Transmitter and Receiver: a 4-digit channel, set in a screen opened by using the block
public abstract class WirelessBlock extends Block implements BlockEntityProvider {
    public static final BooleanProperty POWERED = Properties.POWERED;

    protected WirelessBlock(Settings settings) {
        super(settings);
        setDefaultState(stateManager.getDefaultState().with(POWERED, false));
    }

    public static int getChannel(World world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof WirelessBlockEntity wireless ? wireless.getChannel() : 0;
    }

    // Called on the server after the channel changed
    protected void onChannelChanged(ServerWorld world, BlockPos pos, BlockState state) {
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new WirelessBlockEntity(pos, state);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getAbilities().allowModifyWorld) {
            return ActionResult.PASS;
        }
        if (!world.isClient && world.getBlockEntity(pos) instanceof WirelessBlockEntity wireless) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, p) ->
                    new WirelessScreenHandler(syncId, inventory, wireless.properties, ScreenHandlerContext.create(world, pos)),
                    getName()));
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }
}
