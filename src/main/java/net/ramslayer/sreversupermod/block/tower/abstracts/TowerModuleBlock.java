package net.ramslayer.sreversupermod.block.tower.abstracts;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.ramslayer.sreversupermod.block.tower.TowerSegmentBlock;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;


public abstract class TowerModuleBlock extends TowerBlock {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    private final ModuleDefinition definition;
    private final Map<Direction, VoxelShape> shapes;

    public TowerModuleBlock(Settings settings, ModuleDefinition definition, double[][] shape) {
        super(settings);
        this.definition = definition;
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
        this.shapes = rotateShape(shape);
    }

    protected static Map<Direction, VoxelShape> rotateShape(double[][] shape) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        double[][] boxes = new double[shape.length][];
        for (int i = 0; i < shape.length; i++) {
            boxes[i] = shape[i].clone();
        }
        Direction direction = Direction.NORTH;
        for (int i = 0; i < 4; i++) {
            VoxelShape voxelShape = VoxelShapes.empty();
            for (double[] box : boxes) {
                voxelShape = VoxelShapes.union(voxelShape, Block.createCuboidShape(box[0], box[1], box[2], box[3], box[4], box[5]));
                // Rotate 90 degrees clockwise for the next direction: (x, z) -> (16 - z, x)
                double[] rotated = {16 - box[5], box[1], box[0], 16 - box[2], box[4], box[3]};
                System.arraycopy(rotated, 0, box, 0, 6);
            }
            shapes.put(direction, voxelShape);
            direction = direction.rotateYClockwise();
        }
        return shapes;
    }

    protected VoxelShape getShape(BlockState state) {
        return shapes.get(state.get(FACING));
    }

    public boolean isMainPart(BlockState state) {
        return true;
    }

    public abstract int getMaxPerTower();

    public int countInTower(BlockView world, BlockPos basePos) {
        int count = 0;
        BlockPos.Mutable current = basePos.mutableCopy();
        while (world.getBlockState(current.move(Direction.UP)).getBlock() instanceof TowerSegmentBlock) {
            for (Direction direction : Direction.Type.HORIZONTAL) {
                BlockState state = world.getBlockState(current.offset(direction));
                if (state.isOf(this) && isMainPart(state)) {
                    count++;
                }
            }
        }
        return count;
    }

    public ModuleDefinition getDefinition() {
        return definition;
    }

    public Identifier getId() {
        return Registries.BLOCK.getId(this);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction side = ctx.getSide();
        Direction facing = side.getAxis().isHorizontal() ? side : ctx.getHorizontalPlayerFacing().getOpposite();
        BlockPos base = findBase(ctx.getWorld(), ctx.getBlockPos());
        if (!canEdit(ctx.getWorld(), base, ctx.getPlayer())) {
            sendNotOwnerMessage(ctx.getWorld(), ctx.getPlayer());
            return null;
        }
        if (base != null && countInTower(ctx.getWorld(), base) >= getMaxPerTower()) {
            sendLimitMessage(ctx, this, getMaxPerTower());
            return null;
        }
        return getDefaultState().with(FACING, facing);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getShape(state);
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        boolean nextToSegment = false;
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(pos.offset(direction)).getBlock() instanceof TowerSegmentBlock) {
                nextToSegment = true;
                break;
            }
        }
        if (!nextToSegment) {
            return false;
        }
        return isOverhangFree(getShape(state), world, pos);
    }

    protected static boolean isOverhangFree(VoxelShape shape, WorldView world, BlockPos pos) {
        for (BlockPos neighbor : BlockPos.iterate(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
            if (neighbor.equals(pos)) {
                continue;
            }
            Box space = new Box(neighbor);
            boolean overlaps = shape.getBoundingBoxes().stream().anyMatch(part -> part.offset(pos).intersects(space));
            if (overlaps && !world.getBlockState(neighbor).isReplaceable()) {
                return false;
            }
        }
        return true;
    }

    public static boolean isInsideModule(BlockView world, BlockPos pos) {
        Box space = new Box(pos);
        for (BlockPos mutable : BlockPos.iterate(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
            BlockPos neighbor = mutable.toImmutable();
            if (neighbor.equals(pos)) {
                continue;
            }
            BlockState state = world.getBlockState(neighbor);
            if (state.getBlock() instanceof TowerModuleBlock
                    && state.getOutlineShape(world, neighbor).getBoundingBoxes().stream().anyMatch(part -> part.offset(neighbor).intersects(space))) {
                return true;
            }
        }
        return false;
    }


    @Nullable
    @Override
    public BlockPos findBase(BlockView world, BlockPos pos) {
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos neighbor = pos.offset(direction);
            if (world.getBlockState(neighbor).getBlock() instanceof TowerSegmentBlock segment) {
                BlockPos base = segment.findBase(world, neighbor);
                if (base != null) {
                    return base;
                }
            }
        }
        return null;
    }
}
