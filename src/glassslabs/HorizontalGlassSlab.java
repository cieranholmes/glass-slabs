package glassslabs;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluids;

/** Top, bottom or double glass slab. Placement follows vanilla SlabBlock. */
public final class HorizontalGlassSlab extends GlassPiece {
    public static final EnumProperty<SlabType> TYPE = SlabBlock.TYPE;

    public HorizontalGlassSlab(Block glass, Properties properties) {
        super(glass, properties);
        registerDefaultState(stateDefinition.any().setValue(TYPE, SlabType.BOTTOM).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<HorizontalGlassSlab> codec() {
        return simpleCodec(properties -> new HorizontalGlassSlab(glass, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TYPE);
    }

    @Override
    public GlassShape glassShape(BlockState state) {
        return switch (state.getValue(TYPE)) {
            case BOTTOM -> GlassShape.half(Direction.DOWN);
            case TOP -> GlassShape.half(Direction.UP);
            case DOUBLE -> GlassShape.FULL;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState current = context.getLevel().getBlockState(pos);
        if (current.is(this)) return current.setValue(TYPE, SlabType.DOUBLE).setValue(WATERLOGGED, false);

        Direction side = context.getClickedFace();
        boolean top = side == Direction.DOWN
                || side != Direction.UP && context.getClickLocation().y - pos.getY() > 0.5;
        return defaultBlockState()
                .setValue(TYPE, top ? SlabType.TOP : SlabType.BOTTOM)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        SlabType type = state.getValue(TYPE);
        if (type == SlabType.DOUBLE || !context.getItemInHand().is(asItem())) return false;
        if (!context.replacingClickedOnBlock()) return true;

        boolean upperHalf = context.getClickLocation().y - context.getClickedPos().getY() > 0.5;
        Direction side = context.getClickedFace();
        return type == SlabType.BOTTOM
                ? side == Direction.UP || upperHalf && side.getAxis().isHorizontal()
                : side == Direction.DOWN || !upperHalf && side.getAxis().isHorizontal();
    }
}
