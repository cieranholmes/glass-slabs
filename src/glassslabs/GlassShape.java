package glassslabs;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The space a piece of glass fills in its block, as a set of the block's eight half-size cells.
 * Cell (x, y, z), each 0 or 1, is bit x + 2y + 4z. gen_assets.py uses the same numbering for models.
 */
public final class GlassShape {
    private static final GlassShape[] ALL = new GlassShape[256];

    static {
        for (int cells = 0; cells < 256; cells++) ALL[cells] = new GlassShape(cells);
    }

    public static final GlassShape FULL = ALL[255];

    private final int cells;
    public final VoxelShape voxels;

    private GlassShape(int cells) {
        this.cells = cells;
        VoxelShape shape = Shapes.empty();
        for (int i = 0; i < 8; i++) {
            if ((cells & 1 << i) == 0) continue;
            double x = (i & 1) / 2.0, y = (i >> 1 & 1) / 2.0, z = (i >> 2) / 2.0;
            shape = Shapes.or(shape, Shapes.box(x, y, z, x + 0.5, y + 0.5, z + 0.5));
        }
        voxels = shape.optimize();
    }

    /** The half of the block on the given side. */
    public static GlassShape half(Direction side) {
        int half = 0;
        for (int i = 0; i < 8; i++) {
            if ((i >> side.getAxis().ordinal() & 1) == end(side)) half |= 1 << i;
        }
        return ALL[half];
    }

    public GlassShape and(GlassShape other) {
        return ALL[cells & other.cells];
    }

    public GlassShape or(GlassShape other) {
        return ALL[cells | other.cells];
    }

    public boolean fills(int x, int y, int z) {
        return (cells & 1 << x + 2 * y + 4 * z) != 0;
    }

    /** Cell coordinate, 0 or 1, at the given side of the block. */
    private static int end(Direction side) {
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
    }

    /** True if everything this shape shows at the block's {@code side} is covered by {@code other}, the next block there. */
    public boolean hiddenBy(GlassShape other, Direction side) {
        int axis = side.getAxis().ordinal();
        boolean any = false;
        for (int i = 0; i < 8; i++) {
            if ((i >> axis & 1) != end(side) || (cells & 1 << i) == 0) continue;
            if ((other.cells & 1 << (i ^ 1 << axis)) == 0) return false;
            any = true;
        }
        return any;
    }
}
