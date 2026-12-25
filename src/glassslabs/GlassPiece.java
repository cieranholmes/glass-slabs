package glassslabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared behaviour of glass slabs, stairs and steps.
 *
 * <p>Deliberately not vanilla SlabBlock or StairBlock classes: Clutter No More and Vertical Slab Compat
 * generate their own vertical slabs and steps for every one of those, without connected textures.
 */
public abstract class GlassPiece extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** The full glass block this piece is cut from. */
    public final Block glass;
    private final boolean tinted;

    protected GlassPiece(Block glass, Properties properties) {
        super(properties);
        this.glass = glass;
        this.tinted = glass instanceof TintedGlassBlock;
    }

    public abstract GlassShape glassShape(BlockState state);

    public static Block glassOf(BlockState state) {
        return state.getBlock() instanceof GlassPiece piece ? piece.glass : state.getBlock();
    }

    public static GlassShape shapeOf(BlockState state) {
        return state.getBlock() instanceof GlassPiece piece ? piece.glassShape(state) : GlassShape.FULL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    /** How far into the block the click is, from 0 at the near side to 1 at the far side, looking along a direction. */
    protected static double clickDepth(BlockPlaceContext context, Direction along) {
        Vec3 click = context.getClickLocation().subtract(Vec3.atLowerCornerOf(context.getClickedPos()));
        double value = click.get(along.getAxis());
        return along.getAxisDirection() == Direction.AxisDirection.POSITIVE ? value : 1.0 - value;
    }

    // --- Rendering ---

    /** Connected-texture mods see this block as the full glass block, so every pack's glass rules apply. */
    @Override
    public BlockState getAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side,
                                    BlockState queryState, BlockPos queryPos) {
        return glass.defaultBlockState();
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return glassOf(adjacent) == glass && glassShape(state).hiddenBy(shapeOf(adjacent), side);
    }

    /** Lets a piece hide the face of a full glass block next to it. */
    @Override
    public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighbor, Direction side) {
        return glassOf(neighbor) == glass && shapeOf(neighbor).hiddenBy(glassShape(state), side.getOpposite());
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean shouldDisplayFluidOverlay(BlockState state, BlockAndTintGetter level, BlockPos pos, FluidState fluid) {
        return true;
    }

    // --- Light ---

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return !tinted && state.getFluidState().isEmpty();
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return tinted ? level.getMaxLightLevel() : super.getLightBlock(state, level, pos);
    }

    @Override
    public Integer getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beacon) {
        return glass instanceof BeaconBeamBlock beam ? beam.getColor().getTextureDiffuseColor() : null;
    }

    // --- Shape and water ---

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return glassShape(state).voxels;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return glassShape(state) != GlassShape.FULL && SimpleWaterloggedBlock.super.placeLiquid(level, pos, state, fluid);
    }

    @Override
    public boolean canPlaceLiquid(Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return glassShape(state) != GlassShape.FULL && SimpleWaterloggedBlock.super.canPlaceLiquid(player, level, pos, state, fluid);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, side, neighbor, level, pos, neighborPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.WATER && state.getValue(WATERLOGGED);
    }
}
