package glassslabs;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluids;

/** Quarter block along one side: half a slab. States and placement follow Clutter No More's steps. */
public final class GlassStep extends GlassPiece {
    /** The side of the block that the step sits against. For a double step, the side of its upper half. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Double is an upper and a lower step on opposite sides, so it does not fill the block. */
    public static final EnumProperty<SlabType> TYPE = BlockStateProperties.SLAB_TYPE;

    public GlassStep(Block glass, Properties properties) {
        super(glass, properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(TYPE, SlabType.BOTTOM).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<GlassStep> codec() {
        return simpleCodec(properties -> new GlassStep(glass, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, TYPE);
    }

    @Override
    public GlassShape glassShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        GlassShape upper = GlassShape.half(Direction.UP).and(GlassShape.half(facing));
        return switch (state.getValue(TYPE)) {
            case BOTTOM -> GlassShape.half(Direction.DOWN).and(GlassShape.half(facing));
            case TOP -> upper;
            case DOUBLE -> upper.or(GlassShape.half(Direction.DOWN).and(GlassShape.half(facing.getOpposite())));
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState current = context.getLevel().getBlockState(pos);
        if (current.is(this)) {
            // The step that is already there stays where it is.
            Direction facing = current.getValue(FACING);
            return current.setValue(TYPE, SlabType.DOUBLE)
                    .setValue(FACING, current.getValue(TYPE) == SlabType.BOTTOM ? facing.getOpposite() : facing);
        }

        Direction look = context.getHorizontalDirection();
        return defaultBlockState()
                .setValue(TYPE, context.getClickLocation().y - pos.getY() > 0.5 ? SlabType.TOP : SlabType.BOTTOM)
                .setValue(FACING, clickDepth(context, look) < 0.5 ? look.getOpposite() : look)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        SlabType type = state.getValue(TYPE);
        if (type == SlabType.DOUBLE || !context.getItemInHand().is(asItem())) return false;
        if (!context.replacingClickedOnBlock()) return true;

        Direction side = context.getClickedFace();
        return side == (type == SlabType.BOTTOM ? Direction.UP : Direction.DOWN)
                || side == state.getValue(FACING).getOpposite();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
