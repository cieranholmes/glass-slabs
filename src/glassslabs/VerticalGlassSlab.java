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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** Upright glass slab on one side of the block, or double. Placement follows Clutter No More's vertical slabs. */
public final class VerticalGlassSlab extends GlassPiece {
    /** The side of the block that the slab sits against. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty DOUBLE = doubleProperty();

    public VerticalGlassSlab(Block glass, Properties properties) {
        super(glass, properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(DOUBLE, false).setValue(WATERLOGGED, false));
    }

    /**
     * Block states look properties up by identity, and Clutter No More uses its own "double" property
     * to decide that the second half of a slab is free and drops once. Sharing it keeps glass the same.
     */
    private static BooleanProperty doubleProperty() {
        if (ModList.get() != null && ModList.get().isLoaded("clutternomore")) {
            try {
                return (BooleanProperty) Class.forName("dev.tazer.clutternomore.block.VerticalSlabBlock")
                        .getField("DOUBLE").get(null);
            } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
                GlassSlabs.LOGGER.warn("Clutter No More's double slab property was not found; doubled vertical glass slabs will cost two items", e);
            }
        }
        return BooleanProperty.create("double");
    }

    @Override
    protected MapCodec<VerticalGlassSlab> codec() {
        return simpleCodec(properties -> new VerticalGlassSlab(glass, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, DOUBLE);
    }

    @Override
    public GlassShape glassShape(BlockState state) {
        return state.getValue(DOUBLE) ? GlassShape.FULL : GlassShape.half(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState current = context.getLevel().getBlockState(pos);
        if (current.is(this)) return current.setValue(DOUBLE, true).setValue(WATERLOGGED, false);

        Direction look = context.getHorizontalDirection();
        return defaultBlockState()
                .setValue(FACING, depth(context, look) < 0.5 ? look.getOpposite() : look)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (state.getValue(DOUBLE) || !context.getItemInHand().is(asItem())) return false;
        return !context.replacingClickedOnBlock() || depth(context, state.getValue(FACING)) <= 0.5;
    }

    /** How far into the block the click is, from 0 at the near side to 1 at the far side, looking along a direction. */
    private static double depth(BlockPlaceContext context, Direction along) {
        Vec3 click = context.getClickLocation().subtract(Vec3.atLowerCornerOf(context.getClickedPos()));
        double value = click.get(along.getAxis());
        return along.getAxisDirection() == Direction.AxisDirection.POSITIVE ? value : 1.0 - value;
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
