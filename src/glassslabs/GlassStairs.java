package glassslabs;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;

/** Glass stairs. Placement and corners follow vanilla StairBlock. */
public final class GlassStairs extends GlassPiece {
    public static final DirectionProperty FACING = StairBlock.FACING;
    public static final EnumProperty<Half> HALF = StairBlock.HALF;
    public static final EnumProperty<StairsShape> SHAPE = StairBlock.SHAPE;

    public GlassStairs(Block glass, Properties properties) {
        super(glass, properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, Half.BOTTOM)
                .setValue(SHAPE, StairsShape.STRAIGHT).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<GlassStairs> codec() {
        return simpleCodec(properties -> new GlassStairs(glass, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, HALF, SHAPE);
    }

    @Override
    public GlassShape glassShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        GlassShape back = GlassShape.half(facing);
        GlassShape left = GlassShape.half(facing.getCounterClockWise());
        GlassShape right = GlassShape.half(facing.getClockWise());
        GlassShape step = switch (state.getValue(SHAPE)) {
            case STRAIGHT -> back;
            case INNER_LEFT -> back.or(left);
            case INNER_RIGHT -> back.or(right);
            case OUTER_LEFT -> back.and(left);
            case OUTER_RIGHT -> back.and(right);
        };
        return step.or(GlassShape.half(state.getValue(HALF) == Half.BOTTOM ? Direction.DOWN : Direction.UP));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        boolean top = side == Direction.DOWN
                || side != Direction.UP && context.getClickLocation().y - pos.getY() > 0.5;
        BlockState state = defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(HALF, top ? Half.TOP : Half.BOTTOM)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
        return state.setValue(SHAPE, cornerShape(state, context.getLevel(), pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        state = super.updateShape(state, side, neighbor, level, pos, neighborPos);
        return side.getAxis().isHorizontal() ? state.setValue(SHAPE, cornerShape(state, level, pos)) : state;
    }

    private static StairsShape cornerShape(BlockState state, BlockGetter level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        Direction behind = crossingStairs(state, level.getBlockState(pos.relative(facing)));
        if (behind != null && !continuesStairs(state, level, pos, behind.getOpposite())) {
            return behind == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        Direction front = crossingStairs(state, level.getBlockState(pos.relative(facing.getOpposite())));
        if (front != null && !continuesStairs(state, level, pos, front)) {
            return front == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }
        return StairsShape.STRAIGHT;
    }

    /** The way {@code other} faces if it is a stair at right angles to {@code state} in the same half, or null. */
    private static Direction crossingStairs(BlockState state, BlockState other) {
        if (!isStairs(other) || other.getValue(HALF) != state.getValue(HALF)) return null;
        Direction facing = other.getValue(FACING);
        return facing.getAxis() != state.getValue(FACING).getAxis() ? facing : null;
    }

    private static boolean continuesStairs(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        BlockState other = level.getBlockState(pos.relative(side));
        return isStairs(other) && other.getValue(FACING) == state.getValue(FACING) && other.getValue(HALF) == state.getValue(HALF);
    }

    private static boolean isStairs(BlockState state) {
        return state.getBlock() instanceof GlassStairs || StairBlock.isStairs(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(SHAPE, switch (state.getValue(SHAPE)) {
            case STRAIGHT -> StairsShape.STRAIGHT;
            case INNER_LEFT -> StairsShape.INNER_RIGHT;
            case INNER_RIGHT -> StairsShape.INNER_LEFT;
            case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
            case OUTER_RIGHT -> StairsShape.OUTER_LEFT;
        });
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
