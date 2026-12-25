package glassslabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;

/** One flat rectangle of a glass block's surface, used to find out where its connected texture runs on. */
public final class GlassSurface {
    private static final float EPSILON = 0.01F;
    private static final ThreadLocal<GlassSurface> CURRENT = ThreadLocal.withInitial(GlassSurface::new);

    private Direction face;
    /** Position along the face's axis, and extent on each axis, in half blocks (0 to 2). */
    private int plane;
    private final float[] min = new float[3];
    private final float[] max = new float[3];

    private GlassSurface() {}

    /** The surface of the quad that Continuity is working on in this thread. */
    public static GlassSurface current(Direction face) {
        GlassSurface surface = CURRENT.get();
        return surface.face == face ? surface : wholeSide(face);
    }

    public static GlassSurface wholeSide(Direction face) {
        GlassSurface surface = new GlassSurface();
        surface.start(face);
        for (int axis = 0; axis < 3; axis++) {
            surface.min[axis] = 0;
            surface.max[axis] = 2;
        }
        surface.plane = positive(face) ? 2 : 0;
        return surface;
    }

    /** Starts describing the current quad. Follow with one {@link #addCorner} per vertex. */
    public static GlassSurface begin(Direction face) {
        GlassSurface surface = CURRENT.get();
        surface.start(face);
        return surface;
    }

    private void start(Direction face) {
        this.face = face;
        for (int axis = 0; axis < 3; axis++) {
            min[axis] = 2;
            max[axis] = 0;
        }
    }

    public void addCorner(float x, float y, float z) {
        add(0, x * 2);
        add(1, y * 2);
        add(2, z * 2);
        plane = Math.round(min[face.getAxis().ordinal()]);
    }

    private void add(int axis, float value) {
        min[axis] = Math.min(min[axis], value);
        max[axis] = Math.max(max[axis], value);
    }

    private static boolean positive(Direction face) {
        return face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    /**
     * True if the same glass surface runs on past the edge (or, with two offsets, the corner) of this rectangle
     * in the direction (dx, dy, dz). An edge in the middle of the block is checked against the block itself.
     */
    public boolean runsOn(BlockAndTintGetter view, BlockPos pos, Block glass, int dx, int dy, int dz) {
        int[] step = {dx, dy, dz};
        int normal = face.getAxis().ordinal();
        int behind = positive(face) ? plane - 1 : plane;
        int front = positive(face) ? plane : plane - 1;
        boolean frontInBlock = front == 0 || front == 1;
        // An offset along the face is Continuity's innerSeams check: is the surface covered from the front?
        boolean coverCheck = step[normal] != 0;
        if (coverCheck && frontInBlock) return false;

        int a = normal == 0 ? 1 : 0;
        int b = normal == 2 ? 1 : 2;
        int[] cell = new int[3];
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = first(a, step[a]); i <= last(a, step[a]); i++) {
            for (int j = first(b, step[b]); j <= last(b, step[b]); j++) {
                cell[a] = i;
                cell[b] = j;
                cell[normal] = coverCheck ? front : behind;
                if (!filled(view, pos, glass, cell, cursor)) return false;
                if (!coverCheck && frontInBlock) {
                    cell[normal] = front;
                    if (filled(view, pos, glass, cell, cursor)) return false;
                }
            }
        }
        return true;
    }

    private int first(int axis, int step) {
        if (step < 0) return Mth.ceil(min[axis] - EPSILON) - 1;
        return Mth.floor((step > 0 ? max[axis] : min[axis]) + EPSILON);
    }

    private int last(int axis, int step) {
        return step != 0 ? first(axis, step) : Mth.ceil(max[axis] - EPSILON) - 1;
    }

    /** Cells are counted in half blocks from this block's corner, so -1 and 2 lie in the blocks next to it. */
    private static boolean filled(BlockAndTintGetter view, BlockPos pos, Block glass, int[] cell, BlockPos.MutableBlockPos cursor) {
        var state = view.getBlockState(cursor.setWithOffset(pos, cell[0] >> 1, cell[1] >> 1, cell[2] >> 1));
        return GlassPiece.glassOf(state) == glass
                && GlassPiece.shapeOf(state).fills(cell[0] & 1, cell[1] & 1, cell[2] & 1);
    }
}
