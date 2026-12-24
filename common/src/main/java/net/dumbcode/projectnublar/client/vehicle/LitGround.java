package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.LightPool;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * One picture of light on the ground: that of the headlights or that of the rear lamps. It knows
 * the tops of the blocks that the light can reach, how much of the light each one gets, and how the
 * picture lies on them.
 *
 * <p>{@link #step} finds the tops, once per client tick. They have fixed places in the world.
 * {@link #draw} lays the picture on them, once per frame.
 *
 * <p>Client thread only.
 */
final class LitGround {
    /** A share of light changes by at most this in a tick, so no top and no wall jumps. */
    private static final double MOST_CHANGE = 0.2;

    private static final double ROUNDING = 1.0E-9;

    /** In full daylight the light loses this share. */
    private static final double LOST_BY_DAY = 0.75;

    /** The sky light at which the light starts to lose, and the way to full daylight. */
    private static final double DARK_SKY = 4.0;

    private static final double SKY_RANGE = 11.0;

    /** A parked vehicle looks at the ground once in this many ticks. */
    private static final int PARKED_TICKS = 20;

    /** A place whose strength is not above this gets no light of its own. */
    private static final double LEAST = 0.02;

    /** A top this far off the plane and the level of the vehicle has no light, in blocks. */
    private static final double REACH = 5.0;

    /** Up to this far off it has all its light. */
    private static final double FULL_REACH = 1.0;

    /** The search goes on this far beyond the reach, so no top appears with light on it. */
    private static final double SEARCH_REACH = REACH + 2.0;

    /** What stands higher over the road than this is a wall and no step of it, in blocks. */
    private static final double LEDGE = 1.5;

    /** A top this far under the edge of a shade is still lit; at twice of it it is dark. */
    private static final double SHADE_EDGE = 0.5;

    /**
     * Two tops of neighbours that are this near belong to one ground, in blocks. The top of a wall
     * and the ground at its foot do not: the light of one never leaks onto the other.
     */
    private static final double SAME_GROUND = 1.05;

    /** Stands for the height of a wall whose top is out of reach. */
    private static final double TALL = 100.0;

    /** The pieces of one column that count. */
    private static final int MOST_PIECES = 3;

    /** At the largest number of quads the light fades out over this way, in blocks. */
    private static final double LIMIT_FADE = 3.0;

    /** What the search for a top answers when there is none. */
    private static final int NO_GROUND = Integer.MIN_VALUE;

    private static final int WALL = Integer.MAX_VALUE;

    /** A box of a shape is laid on a grid of this many parts of a block. */
    private static final int PARTS = 16;

    private static final int ALL_PARTS = (1 << PARTS) - 1;

    /** The boxes of the shapes that the lights have met. Shapes never change. */
    private static final Map<VoxelShape, double[]> BOXES = new IdentityHashMap<>();

    /** A few blocks make new shapes all the time, so the old ones go at this number. */
    private static final int MOST_SHAPES = 512;

    /** No corner is farther from the middle of its block than this. */
    private static final double HALF_DIAGONAL = 0.71;

    /** Distances are sorted by this many parts of a square block. */
    private static final double SORT_PARTS = 64.0;

    private final LightPool light;
    private final double lampForward;
    private final double lampUp;

    /** Which way the light goes: 1 ahead, −1 to the rear. */
    private final double direction;

    private final int mostQuads;
    private final GroundLight.Placement place = new GroundLight.Placement();
    private final GroundLight.Placement oldPlace = new GroundLight.Placement();
    private final Plane plane = new Plane();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final Vector3f corner = new Vector3f();

    private Columns columns;
    private Columns oldColumns;

    /** Per cell: whether the light needs this column. */
    private final boolean[] needed;

    /** The needed columns, from the lamps outward: the distance, then the cell. */
    private final int[] order;

    /** Per cell: the ground there, and the road on the way there without its pits and walls. */
    private final double[] lastGround;

    private final double[] roadHeight;

    /** Per quad and corner: its share of the light, now and one tick ago. */
    private final float[] cornerShare;

    private final float[] oldCornerShare;

    /** The mean shares at the four corners of one block. */
    private final double[] blend = new double[4];

    private final double[] oldBlend = new double[4];
    private boolean known;
    private boolean settled;
    private boolean wallSeen;
    private double length;
    private double oldLength;
    private double lampX;
    private double lampZ;

    private final Bounds bounds = new Bounds();

    /** The first column and row that can be needed. */
    private int firstX;

    private int firstZ;

    /** The most distant column that was read, when the limit has cut the others. */
    private double cut;

    // The column that is read now.
    private double lowest;
    private double highest;
    private int blockY;
    private boolean seen;
    private double day;

    /** Per row of a block: the parts that a higher block, or this one, hides from above. */
    private final int[] hidden = new int[PARTS];

    private final int[] filled = new int[PARTS];

    LitGround(
            LightPool light,
            VehicleSpec.Point lamps,
            double direction,
            int gridSize,
            int mostQuads) {
        this.light = light;
        this.lampForward = lamps.forward();
        this.lampUp = lamps.up();
        this.direction = direction;
        this.mostQuads = mostQuads;
        columns = new Columns(gridSize, mostQuads);
        oldColumns = new Columns(gridSize, mostQuads);
        int cells = gridSize * gridSize;
        needed = new boolean[cells];
        order = new int[cells];
        lastGround = new double[cells];
        roadHeight = new double[cells];
        cornerShare = new float[4 * mostQuads];
        oldCornerShare = new float[4 * mostQuads];
    }

    /** The part of the world in which the picture lies. */
    private static final class Bounds {
        private double west;
        private double east;
        private double north;
        private double south;

        private void clear() {
            west = Double.POSITIVE_INFINITY;
            east = Double.NEGATIVE_INFINITY;
            north = Double.POSITIVE_INFINITY;
            south = Double.NEGATIVE_INFINITY;
        }

        private void add(double x, double z) {
            west = Math.min(west, x);
            east = Math.max(east, x);
            north = Math.min(north, z);
            south = Math.max(south, z);
        }

        private double size() {
            return Math.max(east - west, south - north);
        }
    }

    /**
     * The ground plane of the tilted model, and the level ground that it would have with no tilt. A
     * truck turns about a point 4 blocks behind its seats, so its level lies anywhere from the
     * height of that point to that of the seats.
     */
    private static final class Plane {
        private static final double FOLLOW = 0.2;

        /** Two slopes this close are one: 0.03 blocks at the end of the light. */
        private static final double SAME_SLOPE = 0.001;

        private final Vector3f point = new Vector3f();

        /** The height of the plane at the vehicle's place. */
        private double middle;

        private double perForward;
        private double perLeft;
        private double lowLevel;
        private double highLevel;

        /**
         * Reads the plane. Its slopes follow those of the model by a fifth of the rest per tick: a
         * hill turns the light with the car, a kerb hardly moves it.
         *
         * @return whether the plane is another one than before
         */
        private boolean set(BodyMotion.Pose pose, double y, boolean known) {
            Matrix4f turn = pose.ground();
            double slopeForward = turn.m12() / turn.m11();
            double slopeLeft = turn.m10() / turn.m11();
            pose.moveWithGround(0.0, 0.0, 0.0, point);
            double newMiddle = y + point.y + slopeForward * point.z + slopeLeft * point.x;
            double newForward = known ? follow(perForward, slopeForward) : slopeForward;
            double newLeft = known ? follow(perLeft, slopeLeft) : slopeLeft;
            boolean changed = newMiddle != middle || newForward != perForward || newLeft != perLeft;
            middle = newMiddle;
            perForward = newForward;
            perLeft = newLeft;
            lowLevel = Math.min(middle, y + pose.height());
            highLevel = Math.max(middle, y + pose.height());
            return changed;
        }

        private static double follow(double slope, double goal) {
            double rest = goal - slope;
            return Math.abs(rest) < SAME_SLOPE ? goal : slope + rest * FOLLOW;
        }

        private double at(double forward, double left) {
            return middle + perForward * forward + perLeft * left;
        }

        /**
         * Returns how far a height is above or below all that the vehicle could stand on there: the
         * plane, the level and what lies between them. So the light stays on the road while a car
         * tips over the top of a climb.
         */
        private double off(double height, double forward, double left) {
            double flat = at(forward, left);
            double near = Math.clamp(height, Math.min(flat, lowLevel), Math.max(flat, highLevel));
            return Math.abs(height - near);
        }
    }

    /** Returns the way along the light of a place, in the numbers of {@link LightPool}. */
    private double along(double forward, double lightLength) {
        return direction * (forward - lampForward) / lightLength;
    }

    void step(GroundLight.Tick tick, GroundLight.Ground ground, double newLength) {
        oldLength = known ? length : newLength;
        length = newLength;
        boolean tilts = plane.set(tick.pose, tick.y, known);
        boolean looks =
                !known
                        || tilts
                        || tick.moves()
                        || length != oldLength
                        || Math.floorMod(tick.count, PARKED_TICKS) == 0;
        if (looks) {
            Columns last = oldColumns;
            oldColumns = columns;
            columns = last;
            columns.clear();
            place.set(tick.x, tick.y, tick.z, tick.yaw);
            oldPlace.set(tick.oldX, tick.oldY, tick.oldZ, tick.oldYaw);
            lampX = place.worldX(lampForward, 0.0);
            lampZ = place.worldZ(lampForward, 0.0);
            int found = findColumns();
            readColumns(ground, found);
            findShares();
            lightCorners();
        } else if (!settled) {
            System.arraycopy(columns.share, 0, columns.oldShare, 0, columns.quads);
            easeShares();
            lightCorners();
        }
        known = true;
    }

    // ---- Which columns ----

    /**
     * Finds every column whose middle has light at the place of this tick or of the one before, and
     * one ring around them, sorted from the lamps outward.
     *
     * @return how many there are
     */
    private int findColumns() {
        bounds.clear();
        cover(place);
        cover(oldPlace);
        // Somebody can set the vehicle to another place. No frame draws the way there.
        boolean both = bounds.size() < columns.mask - 3;
        if (!both) {
            bounds.clear();
            cover(place);
        }
        firstX = Mth.floor(bounds.west) - 1;
        firstZ = Mth.floor(bounds.north) - 1;
        int lastX = Mth.floor(bounds.east) + 1;
        int lastZ = Mth.floor(bounds.south) + 1;
        Arrays.fill(needed, false);
        for (int z = firstZ + 1; z < lastZ; z++) {
            for (int x = firstX + 1; x < lastX; x++) {
                if (isLit(place, x, z) || both && isLit(oldPlace, x, z)) {
                    need(x, z);
                }
            }
        }

        int found = 0;
        for (int z = firstZ; z <= lastZ; z++) {
            for (int x = firstX; x <= lastX; x++) {
                int cell = columns.cell(x, z);
                if (needed[cell]) {
                    int distance = (int) (square(wayToLamps(x, z)) * SORT_PARTS);
                    order[found] = distance << 2 * columns.shift | cell;
                    found++;
                }
            }
        }
        Arrays.sort(order, 0, found);
        return found;
    }

    /** Lets the bounds hold the whole picture at a place of the vehicle. */
    private void cover(GroundLight.Placement at) {
        double reach = direction * Math.max(length, oldLength);
        for (int i = 0; i < 4; i++) {
            double forward = lampForward + reach * ((i & 1) == 0 ? light.start() : light.end());
            double left = (i & 2) == 0 ? light.halfWidth() : -light.halfWidth();
            bounds.add(at.worldX(forward, left), at.worldZ(forward, left));
        }
    }

    private double wayToLamps(int x, int z) {
        return Math.sqrt(square(x + 0.5 - lampX) + square(z + 0.5 - lampZ));
    }

    private boolean isLit(GroundLight.Placement at, int x, int z) {
        double along = along(at.forwardOf(x + 0.5, z + 0.5), Math.max(length, oldLength));
        return light.strength(along, at.leftOf(x + 0.5, z + 0.5)) > LEAST;
    }

    private void need(int x, int z) {
        for (int nextZ = z - 1; nextZ <= z + 1; nextZ++) {
            for (int nextX = x - 1; nextX <= x + 1; nextX++) {
                needed[columns.cell(nextX, nextZ)] = true;
            }
        }
    }

    // ---- The tops of the columns ----

    private void readColumns(GroundLight.Ground ground, int found) {
        wallSeen = false;
        cut = Double.POSITIVE_INFINITY;
        int cells = (1 << 2 * columns.shift) - 1;
        for (int i = 0; i < found; i++) {
            int cell = order[i] & cells;
            int x = firstX + ((cell & columns.mask) - firstX & columns.mask);
            int z = firstZ + ((cell >> columns.shift) - firstZ & columns.mask);
            if (columns.quads + MOST_PIECES > mostQuads) {
                cut = wayToLamps(x, z);
                return;
            }
            readColumn(ground, x, z);
        }
    }

    /**
     * Finds the top of one column, seen along the road from the lamps: the search starts at the
     * height of the lamps over the ground of the column one block nearer to them. So a road under a
     * bridge or on a viaduct is always the same top, however the vehicle tilts on a kerb.
     */
    private void readColumn(GroundLight.Ground ground, int x, int z) {
        columns.put(x, z);
        int cell = columns.cell(x, z);
        int before = columnBefore(x, z);
        boolean first = before < 0;
        double near = first ? plane.at(lampForward, 0.0) : lastGround[before];
        double road = first ? near : roadHeight[before];
        lastGround[cell] = near;
        roadHeight[cell] = road;
        BlockGetter blocks = ground.blocks(x, z);
        if (blocks == null) {
            return;
        }

        double flat = plane.at(place.forwardOf(x + 0.5, z + 0.5), place.leftOf(x + 0.5, z + 0.5));
        lowest = Math.min(flat, plane.lowLevel) - SEARCH_REACH;
        highest = Math.max(flat, plane.highLevel) + SEARCH_REACH;
        holdLastTops(x, z);
        cursor.set(x, 0, z);
        int block = findTop(blocks, near);
        if (!first && near < road - LEDGE && !isNear(blocks, block, road)) {
            // The way there has left the road, as beside a viaduct that turns. It can be back.
            int other = findTop(blocks, road);
            if (isNear(blocks, other, road)) {
                block = other;
            }
        }
        if (block == NO_GROUND) {
            return;
        }
        if (block == WALL) {
            columns.stands[cell] = TALL;
            wallSeen = true;
            return;
        }
        double surface = addPieces(ground, blocks, cell, block);
        if (Double.isNaN(surface)) {
            return;
        }
        boolean ledge = Math.abs(surface - road) <= LEDGE;
        if (first || ledge) {
            roadHeight[cell] = surface;
        } else {
            columns.stands[cell] = surface - road;
            wallSeen |= surface - road > lampUp;
        }
        if (first || ledge || surface - near <= LEDGE) {
            lastGround[cell] = surface;
        }
    }

    /** A top that goes out of reach keeps its place until its light has faded out. */
    private void holdLastTops(int x, int z) {
        int cell = oldColumns.find(x, z);
        if (cell < 0) {
            return;
        }
        int first = oldColumns.first[cell];
        for (int quad = first; quad < first + oldColumns.count[cell]; quad++) {
            if (oldColumns.share[quad] > 0.0) {
                lowest = Math.min(lowest, oldColumns.top[quad] - 1.0);
                highest = Math.max(highest, oldColumns.top[quad]);
            }
        }
    }

    /**
     * Returns the cell of the column one block nearer to the lamps, or of the next one on that way
     * that was read. At the lamps there is none: −1.
     */
    private int columnBefore(int x, int z) {
        double wayX = lampX - (x + 0.5);
        double wayZ = lampZ - (z + 0.5);
        double way = Math.sqrt(square(wayX) + square(wayZ));
        for (double step = 1.0; step < way; step++) {
            int cell =
                    columns.find(
                            Mth.floor(x + 0.5 + wayX * step / way),
                            Mth.floor(z + 0.5 + wayZ * step / way));
            if (cell >= 0) {
                return cell;
            }
        }
        return -1;
    }

    /**
     * Returns the height of the cell of the first block with a top, or {@link #NO_GROUND} or {@link
     * #WALL}. From a free cell the search goes down, else up to the first free cell. A low roof
     * over a step down can stand in the first cell: then the one below it counts.
     */
    private int findTop(BlockGetter blocks, double ground) {
        int bottom = Mth.floor(lowest);
        int ceiling = Mth.floor(highest);
        int start = Math.clamp(Mth.floor(ground + lampUp), bottom, ceiling + 1);
        int y = start;
        boolean free = isFree(blocks, y);
        if (!free) {
            y--;
            free = isFree(blocks, y);
        }
        if (free) {
            do {
                y--;
            } while (y >= bottom && isFree(blocks, y));
            return y >= bottom ? y : NO_GROUND;
        }
        for (y = start; y < ceiling; y++) {
            if (isFree(blocks, y + 1)) {
                return y;
            }
        }
        return WALL;
    }

    /** Plants, water and air are free. A thin layer of snow stops nobody, but it is ground. */
    private boolean isFree(BlockGetter blocks, int y) {
        BlockState state = blocks.getBlockState(cursor.setY(y));
        return state.isAir()
                || state.getCollisionShape(blocks, cursor).isEmpty()
                        && !(state.getBlock() instanceof SnowLayerBlock);
    }

    private boolean isNear(BlockGetter blocks, int block, double height) {
        if (block == NO_GROUND || block == WALL) {
            return false;
        }
        VoxelShape shape = blocks.getBlockState(cursor.setY(block)).getShape(blocks, cursor);
        return Math.abs(block + shape.max(Direction.Axis.Y) - height) <= LEDGE;
    }

    /**
     * Adds the tops of a column that are seen from above. Where a block leaves a part of the column
     * open, as a fence does, the ground below it gets its own.
     *
     * @return the height of the ground, or NaN when no block closes the column
     */
    private double addPieces(GroundLight.Ground ground, BlockGetter blocks, int cell, int block) {
        Arrays.fill(hidden, 0);
        int bottom = Mth.floor(lowest);
        for (int y = block; y >= bottom; y--) {
            if (y < block && isFree(blocks, y)) {
                continue;
            }
            BlockState state = blocks.getBlockState(cursor.setY(y));
            VoxelShape shape = state.getShape(blocks, cursor);
            if (shape.isEmpty()) {
                continue;
            }
            if (addBlock(ground, cell, y, state, shape)) {
                return y + shape.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    /** Adds the tops of one block; returns whether it closes the column. */
    private boolean addBlock(
            GroundLight.Ground ground, int cell, int y, BlockState state, VoxelShape shape) {
        blockY = y;
        // The game draws nothing there, so its shadows leave such a block out too.
        seen = state.getRenderShape() != RenderShape.INVISIBLE;
        day = daylight(ground.skyLight(cursor.setY(y + 1)));
        int before = columns.quads;
        Arrays.fill(filled, 0);
        double[] boxes = boxesOf(shape);
        for (int i = 0; i < boxes.length; i += 6) {
            addBox(boxes[i], boxes[i + 2], boxes[i + 3], boxes[i + 4], boxes[i + 5]);
        }
        boolean closed = true;
        for (int row = 0; row < PARTS; row++) {
            hidden[row] |= filled[row];
            closed &= hidden[row] == ALL_PARTS;
        }
        int first = columns.first[cell];
        if (!closed && columns.quads > before && columns.quads - first == MOST_PIECES) {
            // The ground below matters more than the last arm of a fence.
            columns.quads--;
        }
        columns.count[cell] = columns.quads - first;
        return closed;
    }

    /** Returns the boxes of a shape: six numbers each. The game makes them anew each time. */
    private static double[] boxesOf(VoxelShape shape) {
        double[] boxes = BOXES.get(shape);
        if (boxes == null) {
            DoubleArrayList found = new DoubleArrayList();
            shape.forAllBoxes((x1, y1, z1, x2, y2, z2) ->
                    found.addElements(found.size(), new double[] {x1, y1, z1, x2, y2, z2}));
            boxes = found.toDoubleArray();
            if (BOXES.size() >= MOST_SHAPES) {
                BOXES.clear();
            }
            BOXES.put(shape, boxes);
        }
        return boxes;
    }

    /** Takes one box of the block that is read now, but for its bottom. */
    private void addBox(double x1, double z1, double x2, double y2, double z2) {
        int west = part(x1);
        int east = part(x2);
        int north = part(z1);
        int south = part(z2);
        int row = (1 << east) - (1 << west);
        boolean open = false;
        for (int i = north; i < south; i++) {
            open |= (hidden[i] & row) != row;
            filled[i] |= row;
        }
        int x = cursor.getX();
        int z = cursor.getZ();
        int first = columns.first[columns.cell(x, z)];
        if (!open || !seen || columns.quads - first >= MOST_PIECES) {
            return;
        }
        int quad = columns.quads;
        columns.quads++;
        columns.quadX[quad] = x;
        columns.quadZ[quad] = z;
        columns.west[quad] = (float) Math.clamp(x1, 0.0, 1.0);
        columns.east[quad] = (float) Math.clamp(x2, 0.0, 1.0);
        columns.north[quad] = (float) Math.clamp(z1, 0.0, 1.0);
        columns.south[quad] = (float) Math.clamp(z2, 0.0, 1.0);
        columns.top[quad] = blockY + y2;
        columns.wanted[quad] = day;
    }

    private static int part(double place) {
        return (int) Math.round(Math.clamp(place, 0.0, 1.0) * PARTS);
    }

    /** Returns what daylight leaves of the light. */
    private static double daylight(int skyLight) {
        return 1.0 - LOST_BY_DAY * Math.clamp((skyLight - DARK_SKY) / SKY_RANGE, 0.0, 1.0);
    }

    // ---- The share of light of each top ----

    private void findShares() {
        for (int quad = 0; quad < columns.quads; quad++) {
            int x = columns.quadX[quad];
            int z = columns.quadZ[quad];
            double wanted = columns.wanted[quad] * offRoad(columns.top[quad], x + 0.5, z + 0.5);
            if (wallSeen && wanted > 0.0) {
                wanted *= 1.0 - shade(quad, x, z);
            }
            if (cut < Double.POSITIVE_INFINITY) {
                wanted *= Math.clamp((cut - wayToLamps(x, z)) / LIMIT_FADE, 0.0, 1.0);
            }
            columns.wanted[quad] = wanted;
            columns.oldShare[quad] = lastShare(quad, x, z, wanted);
        }
        easeShares();
    }

    /** Returns what the height of a top leaves of its light. */
    private double offRoad(double top, double middleX, double middleZ) {
        double rise =
                plane.off(top, place.forwardOf(middleX, middleZ), place.leftOf(middleX, middleZ));
        return Math.clamp((REACH - rise) / (REACH - FULL_REACH), 0.0, 1.0);
    }

    /** Returns the share that a top had in the tick before; a new column starts as it is. */
    private double lastShare(int quad, int x, int z, double wanted) {
        if (oldColumns.find(x, z) < 0) {
            return wanted;
        }
        int last = oldColumns.nearest(x, z, columns.top[quad]);
        return last < 0 ? 0.0 : oldColumns.share[last];
    }

    /** Returns a share of light one tick later, on its way to another one. */
    static double ease(double share, double goal) {
        double rest = goal - share;
        boolean arrives = Math.abs(rest) <= MOST_CHANGE + ROUNDING;
        return arrives ? goal : share + Math.copySign(MOST_CHANGE, rest);
    }

    private void easeShares() {
        settled = true;
        for (int quad = 0; quad < columns.quads; quad++) {
            double last = columns.oldShare[quad];
            double next = ease(last, columns.wanted[quad]);
            columns.share[quad] = next;
            settled &= next == last;
        }
    }

    /**
     * Returns how dark a top is behind the walls between the lamps and it, 0 to 1. Only what stands
     * higher over the road than the lamps throws a shade: a line goes from the lamps over it, and
     * what lies well under that line gets no light. A block that leaves a part of its column open,
     * as a fence, lets the light through.
     */
    private double shade(int quad, int x, int z) {
        double wayX = lampX - (x + 0.5);
        double wayZ = lampZ - (z + 0.5);
        double way = Math.sqrt(square(wayX) + square(wayZ));
        if (way <= 1.0) {
            return 0.0;
        }
        int cell = columns.cell(x, z);
        int highestQuad = columns.first[cell] + columns.count[cell] - 1;
        double own = columns.stands[cell] + columns.top[quad] - columns.top[highestQuad];

        // The way from border to border of the columns, in blocks from the middle of this one.
        int stepX = wayX > 0.0 ? 1 : -1;
        int stepZ = wayZ > 0.0 ? 1 : -1;
        double perX = way / Math.abs(wayX);
        double perZ = way / Math.abs(wayZ);
        double nextX = 0.5 * perX;
        double nextZ = 0.5 * perZ;
        double dark = 0.0;
        while (Math.min(nextX, nextZ) < way) {
            double enters = Math.min(nextX, nextZ);
            if (nextX < nextZ) {
                x += stepX;
                nextX += perX;
            } else {
                z += stepZ;
                nextZ += perZ;
            }
            int between = columns.find(x, z);
            if (between >= 0 && columns.stands[between] > lampUp) {
                double leaves = Math.min(way, Math.min(nextX, nextZ));
                double distance = way - (enters + leaves) / 2.0;
                double line = lampUp + (columns.stands[between] - lampUp) * way / distance;
                double under = (line - own) / SHADE_EDGE;
                dark = Math.max(dark, Math.clamp(under - 1.0, 0.0, 1.0));
            }
        }
        return dark;
    }

    // ---- The corners ----

    /**
     * Gives each corner of a quad the mean share of the columns that meet there, so that a change
     * from one column to the next is a slope and no step. A top that is smaller than its block gets
     * what lies between the corners of the block.
     */
    private void lightCorners() {
        for (int quad = 0; quad < columns.quads; quad++) {
            for (int i = 0; i < 4; i++) {
                blendCorner(quad, i);
            }
            for (int i = 0; i < 4; i++) {
                float x = cornerX(quad, i);
                float z = cornerZ(quad, i);
                cornerShare[4 * quad + i] = between(blend, x, z);
                oldCornerShare[4 * quad + i] = between(oldBlend, x, z);
            }
        }
    }

    /** Finds the mean shares at one corner of the block of a quad: 1 is east, 2 is south. */
    private void blendCorner(int quad, int blockCorner) {
        double height = columns.top[quad];
        int east = columns.quadX[quad] + (blockCorner & 1);
        int south = columns.quadZ[quad] + (blockCorner >> 1);
        double sum = 0.0;
        double oldSum = 0.0;
        int joined = 0;
        for (int i = 0; i < 4; i++) {
            int near = columns.nearest(east - (i & 1), south - (i >> 1), height);
            if (near >= 0 && Math.abs(columns.top[near] - height) <= SAME_GROUND) {
                sum += columns.share[near];
                oldSum += columns.oldShare[near];
                joined++;
            }
        }
        blend[blockCorner] = sum / joined;
        oldBlend[blockCorner] = oldSum / joined;
    }

    private static float between(double[] corners, float x, float z) {
        return (float) Mth.lerp2(x, z, corners[0], corners[1], corners[2], corners[3]);
    }

    /** The corners of a quad go round to the left, seen from above: such a face is drawn. */
    private float cornerX(int quad, int corner) {
        return corner < 2 ? columns.west[quad] : columns.east[quad];
    }

    private float cornerZ(int quad, int corner) {
        return corner == 0 || corner == 3 ? columns.north[quad] : columns.south[quad];
    }

    // ---- The picture on the tops ----

    /**
     * Writes the quads.
     *
     * @param pose the drawn place of the vehicle, with the axes of the world
     * @param buffer takes the corners
     * @param drawn where the vehicle is drawn in this frame
     * @param alpha the strength of the whole light
     */
    void draw(Matrix4fc pose, VertexConsumer buffer, GroundLight.Placement drawn, double alpha) {
        double lightLength = Mth.lerp(drawn.partialTick, oldLength, length);
        for (int quad = 0; quad < columns.quads; quad++) {
            drawQuad(quad, pose, buffer, drawn, alpha, lightLength);
        }
    }

    private void drawQuad(
            int quad,
            Matrix4fc pose,
            VertexConsumer buffer,
            GroundLight.Placement drawn,
            double alpha,
            double lightLength) {
        if (!showsLight(quad, drawn, lightLength)) {
            return;
        }
        float up = (float) (columns.top[quad] - drawn.y);
        for (int i = 0; i < 4; i++) {
            double x = columns.quadX[quad] + (double) cornerX(quad, i);
            double z = columns.quadZ[quad] + (double) cornerZ(quad, i);
            float share =
                    Mth.lerp(
                            drawn.partialTick,
                            oldCornerShare[4 * quad + i],
                            cornerShare[4 * quad + i]);
            pose.transformPosition((float) (x - drawn.x), up, (float) (z - drawn.z), corner);
            buffer.addVertex(
                    corner.x,
                    corner.y,
                    corner.z,
                    ARGB.white((float) (alpha * share)),
                    (float) u(drawn.leftOf(x, z)),
                    (float) v(along(drawn.forwardOf(x, z), lightLength)),
                    OverlayTexture.NO_OVERLAY,
                    LightCoordsUtil.FULL_BRIGHT,
                    0.0F,
                    1.0F,
                    0.0F);
        }
    }

    /** The ring of columns around the light is mostly outside the picture, and a shade is dark. */
    private boolean showsLight(int quad, GroundLight.Placement drawn, double lightLength) {
        float brightest = 0.0F;
        for (int i = 4 * quad; i < 4 * quad + 4; i++) {
            brightest = Math.max(brightest, Math.max(oldCornerShare[i], cornerShare[i]));
        }
        if (brightest == 0.0F) {
            return false;
        }
        double x = columns.quadX[quad] + 0.5;
        double z = columns.quadZ[quad] + 0.5;
        double along = along(drawn.forwardOf(x, z), lightLength);
        double reach = HALF_DIAGONAL / lightLength;
        return Math.abs(drawn.leftOf(x, z)) < light.halfWidth() + HALF_DIAGONAL
                && along > light.start() - reach
                && along < light.end() + reach;
    }

    private double u(double left) {
        return (left + light.halfWidth()) / (2.0 * light.halfWidth());
    }

    private double v(double along) {
        return (along - light.start()) / (light.end() - light.start());
    }

    /** Returns the number of quads on the ground, for the tests. */
    int quads() {
        return columns.quads;
    }

    private static double square(double value) {
        return value * value;
    }

    /**
     * Block columns by their place, and the pieces of their tops that the player sees from above.
     * The grid is a torus: it is larger than the light, so no two columns share a cell.
     */
    private static final class Columns {
        /** Stands for a cell with no column; no block has this place. */
        private static final long NONE = Long.MIN_VALUE;

        private final int mask;
        private final int shift;
        private final long[] place;

        /** Per cell: its first quad and the number of its quads. */
        private final int[] first;

        private final int[] count;

        /** Per cell: how high the column stands over the road before it, in blocks. */
        private final double[] stands;

        private int quads;
        private final int[] quadX;
        private final int[] quadZ;

        /** Per quad: its sides inside its block, 0 to 1. */
        private final float[] west;

        private final float[] east;
        private final float[] north;
        private final float[] south;
        private final double[] top;

        /** Per quad: the share of light that it goes to, that it has, and that it had. */
        private final double[] wanted;

        private final double[] share;
        private final double[] oldShare;

        private Columns(int size, int mostQuads) {
            mask = size - 1;
            shift = Integer.numberOfTrailingZeros(size);
            int cells = size * size;
            place = new long[cells];
            first = new int[cells];
            count = new int[cells];
            stands = new double[cells];
            quadX = new int[mostQuads];
            quadZ = new int[mostQuads];
            west = new float[mostQuads];
            east = new float[mostQuads];
            north = new float[mostQuads];
            south = new float[mostQuads];
            top = new double[mostQuads];
            wanted = new double[mostQuads];
            share = new double[mostQuads];
            oldShare = new double[mostQuads];
            clear();
        }

        private void clear() {
            Arrays.fill(place, NONE);
            quads = 0;
        }

        private static long key(int x, int z) {
            return (long) x << 32 | z & 0xFFFFFFFFL;
        }

        private int cell(int x, int z) {
            return (z & mask) << shift | x & mask;
        }

        private void put(int x, int z) {
            int cell = cell(x, z);
            place[cell] = key(x, z);
            first[cell] = quads;
            count[cell] = 0;
            stands[cell] = 0.0;
        }

        /** Returns the cell of a column that was read, or −1. */
        private int find(int x, int z) {
            int cell = cell(x, z);
            return place[cell] == key(x, z) ? cell : -1;
        }

        /** Returns the quad of a column whose top is the nearest to a height, or −1. */
        private int nearest(int x, int z, double height) {
            int cell = find(x, z);
            int best = -1;
            if (cell >= 0) {
                for (int quad = first[cell]; quad < first[cell] + count[cell]; quad++) {
                    if (best < 0 || Math.abs(top[quad] - height) < Math.abs(top[best] - height)) {
                        best = quad;
                    }
                }
            }
            return best;
        }
    }
}
