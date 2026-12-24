package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.NodeSupport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.PathProbe;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The dinosaurs' node evaluator: vanilla walking paths with these changes.
 * <ul>
 *   <li>Electric fences and wire are {@link PathType#FENCE} (impassable) unless every need of the
 *       animal is at zero, when they are open and the animal walks up to break them. The exemption covers
 *       a node whose own footprint (the columns vanilla types, floor(hitbox width + 1) square) holds the
 *       fence; a species whose clearance box is wider than that footprint still gets the box test on the
 *       cells beside it.</li>
 *   <li>A node a herd member's clearance box does not fit at is {@link PathType#BLOCKED}
 *       ({@link PathProbe#fitsAt}). Vanilla sizes the body check in whole blocks (3 high for a 2.6
 *       hitbox) and takes a trapdoor or carpet as passable without a collision test, so it routes a
 *       Gallimimus through gaps 2.6-3.0 high that its 3.0 box forbids; the herd guard then stops the body
 *       there and the journey stalls (playtest 1 fix P6). The probe is made once per path computation
 *       ({@link #prepare}: group, box and cache lookups) and dropped in {@link #done}; the box test runs
 *       only on nodes vanilla accepted, reads blocks through the path's own region (no chunk loads), and
 *       vanilla caches the result per node for the path. The start node is used whatever its type
 *       (vanilla), so a body already in a tight spot can still path out to a node that fits.</li>
 *   <li>Cliff edges, for every dinosaur wider than one block (fix P12c, {@link NodeSupport}): a node
 *       whose centre has no ground under it (for a Gallimimus: ground under only 1 of its 4 columns) is
 *       {@link PathType#BLOCKED}; a rim node (ground under the centre, a drop of more than one step
 *       beside it) is {@link PathType#DAMAGING_IN_NEIGHBOR} (malus 8; {@code DANGER_OTHER} before the 26.1
 *       rename), so routes keep one block in from a rim where they can and do not cut corners along it.
 *       Planned drops onto solid ground stay allowed (lead decision): up to {@link BodyFit#MAX_DROP} blocks for
 *       a calm animal, up to {@link BodyFit#MAX_HUNT_DROP} for one with an attack target. Before P12c a 2-wide
 *       body's node counted as walkable with ground under any one column, so paths ran on rims and round pit
 *       corners, and turns and corner cutting dropped the body.</li>
 *   <li>The step rule (row B23a, {@link #findAcceptedNode}): the search plans only the rises that the body steps
 *       ({@link StepRule}), and no step onto a fence or a block with a gap. A step of more than one block needs room
 *       over the place that the body leaves ({@link #hasRoomToRise}). For a body that steps so high, a node that hangs
 *       over the edge of such a step ({@link #isOverStep}) is a rim, not a cliff.</li>
 *   <li>The places whose footprint holds an open door are noted for the navigation (row B52b,
 *       {@link #holdsOpenDoor}).</li>
 *   <li>Water (BD-15, BD-34, {@link WaterNodes}): water in which the animal wades is ground with a price of its own,
 *       {@link PathType#BREACH}, which vanilla gives to no walking animal. Vanilla's own rules see such water as air
 *       ({@link WaterNodes#view}), so they find the floor below it, and a shore beside it is plain ground. Deeper water is
 *       closed for a walk. There the animal swims, from one swim node ({@link PathType#WATER}) to the next. The
 *       fence rule above holds for the swim nodes too.</li>
 *   <li>The prices of water and fire are those of the animal ({@link PathCosts}).</li>
 *   <li>Two-block jump (D754, {@link JumpEdge}): for an animal that jumps, a side with no place to walk to can have a
 *       jump: up a ledge, or onto or over a fence with no power. The whole flight is tested here, and again at the
 *       launch. No animal that jumps gets a place on top of a post or a wire with power.</li>
 * </ul>
 * <p>
 * How vanilla 26.2 calls the two overrides ({@code WalkNodeEvaluator}): every node type comes from
 * {@code getCachedPathType}, which keeps {@link #getPathTypeOfMob} results per position for one path
 * computation and clears them in {@link #done}. {@code getPathTypeOfMob} types every block of the body
 * ({@code getPathTypeWithinMobBB}) through {@link #getPathType}, so a fence anywhere in the body reaches the
 * one-block check, and {@code fenceOpened} is set before the node's type is stored. {@link PathfindingContext}
 * caches only vanilla's block-state type ({@code getPathTypeFromState}, the server level's shared
 * {@code PathTypeCache}); {@link PathfindingContext#getBlockState} is not cached, so the fence test runs on
 * every call and one animal's open fence never enters a cache another animal reads.
 */
public class FenceAwareNodeEvaluator extends WalkNodeEvaluator {

    /** Two heights this close are equal. In blocks. */
    private static final double EPSILON = 1.0E-4;
    /** The highest step that the rim rules ({@link NodeSupport}) know, in blocks. */
    private static final double RIM_STEP = 1.0;
    /** So far above the body vanilla looks for room before a rise. In blocks. */
    private static final double VANILLA_ROOM_ABOVE = 1.0;
    /** The rows in which the next swim node can lie, from the one before (row B54b). The first that fits is taken. */
    private static final int[] SWIM_ROWS = {0, 1, -1, 2, -2};
    /** The bits of the four sides in {@link #walkSides}. */
    private static final int ALL_SIDES = 0b1111;

    /**
     * The three electric blocks. The search tests each block that the body covers at each place, and a lookup in
     * the registry for each test was a third of its time.
     */
    private final Block wire = BlockInit.ELECTRIC_FENCE.get();
    private final Block lowPost = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
    private final Block highPost = BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get();

    /** The herd member's box test for the path being computed; {@code null} when the guard does not run for it. */
    private @Nullable PathProbe probe;
    /** The dinosaur's rim rules for the path being computed; {@code null} for a mob that is not a dinosaur or is one column wide. */
    private @Nullable NodeSupport edges;
    /** Set while a node's blocks are typed when a fence in them was opened for a desperate animal. */
    private boolean fenceOpened;
    /** The highest rise that the body steps on this path, in blocks. */
    private double step;
    /** Where the feet of the body stand at the node whose neighbours are searched. */
    private double fromFeet;
    /** How many calls of {@link #findAcceptedNode} run: vanilla calls it again for each cell of a rise. */
    private int searchDepth;
    /** Scratch position of the step rule. */
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
    /** The heights of {@link #feetAt} by place, for one search: the search asks for a place up to 9 times. */
    private final Long2DoubleMap feetHeights = new Long2DoubleOpenHashMap();
    /** The places of the last search whose footprint holds an open door. */
    private final LongSet openDoorNodes = new LongOpenHashSet();
    /** The water of the search. */
    private final WaterNodes water = new WaterNodes(this::isFenceOrWire);
    /** The part of the swim price that counts in the next search: 1, or less for a second try. */
    private float swimShare = 1;
    /** The node whose neighbours are searched. */
    private @Nullable Node from;
    /**
     * The swim nodes of the search by place. Vanilla's map holds the nodes of a walk, and its search for ground writes
     * "blocked" on the node in the water: that must not be the swim node of the same place.
     */
    private final Long2ObjectMap<Node> swimNodes = new Long2ObjectOpenHashMap<>();
    /** The neighbours of a swim node to the four sides, by the number of the direction. */
    private final Node[] swimSides = new Node[Direction.Plane.HORIZONTAL.length()];
    /** The body of the search when it jumps, or null. */
    private @Nullable JumpEdge.Jumper jumper;
    /** The sides of the node in {@link #from} to which the body walks, one bit for each number of a direction. */
    private int walkSides;
    /** Whether the body has room to rise at the node in {@link #from}, and no honey under it. */
    private boolean canRise;
    /** The jumps that the last search looked at and that the body can make. */
    private final Set<JumpLink> jumps = new HashSet<>();
    /** The places from which this animal makes no jump, because a jump failed there. */
    private final LongSet refusedTakeOffs = new LongOpenHashSet();
    /** Game time from which the refused places count no more. */
    private long refusedUntil;

    /** The two places of a jump, as numbers. */
    private record JumpLink(long takeOff, long landing) {
        static JumpLink of(Node takeOff, Node landing) {
            return new JumpLink(takeOff.asBlockPos().asLong(), landing.asBlockPos().asLong());
        }
    }

    @Override
    public void prepare(PathNavigationRegion region, Mob mob) {
        super.prepare(region, mob);
        this.openDoorNodes.clear();
        this.feetHeights.clear();
        this.swimNodes.clear();
        this.jumps.clear();
        this.jumper = null;
        if (mob instanceof Dinosaur dinosaur) {
            this.prepareFor(region, dinosaur);
        }
        this.fenceOpened = false;
        this.step = mob.maxUpStep();
    }

    private void prepareFor(PathNavigationRegion region, Dinosaur dinosaur) {
        Predicate<BlockState> readAsAir = ThinCover.readAsAir(dinosaur);
        this.probe = BodyFit.pathProbe(dinosaur, readAsAir);
        this.edges = BodyFit.nodeSupport(dinosaur);
        PathCosts.of(dinosaur).applyTo(dinosaur, this.swimShare);
        this.water.begin(region, dinosaur, readAsAir, this.opensFences());
        this.currentContext = this.water.view(region, dinosaur);
        this.jumper = JumpEdge.Jumper.of(dinosaur);
        if (dinosaur.level().getGameTime() >= this.refusedUntil) {
            this.refusedTakeOffs.clear();
        }
    }

    @Override
    public void done() {
        this.probe = null;
        this.edges = null;
        this.jumper = null;
        this.from = null;
        this.feetHeights.clear();
        this.swimNodes.clear();
        this.water.clear();
        super.done();
    }

    /**
     * Sets how much of the swim price counts in the next searches.
     *
     * @param share 1 for the whole price, or a part of it for a second try
     */
    void setSwimShare(float share) {
        this.swimShare = share;
    }

    /**
     * The node check: vanilla's whole-body typing, then the cliff-edge rules (fix P12c), then the clearance
     * box. A node whose fence was opened keeps its vanilla type, so the walk up to the fence stays as it was;
     * a node vanilla refused is not read again. A place with only swim water under the body is closed for a walk.
     * One beside such water keeps its ground and costs what a shore costs.
     */
    @Override
    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
        this.fenceOpened = false;
        if (this.isOverSwimWaterOnly(context, x, y, z)) {
            return PathType.BLOCKED;
        }
        PathType type = super.getPathTypeOfMob(context, x, y, z, mob);
        if (type == PathType.WATER) {
            type = PathType.WATER_BORDER;
        }
        if (this.fenceOpened || mob.getPathfindingMalus(type) < 0F) {
            return type;
        }
        if (this.water.hasWater() && this.water.isUnderRoof(x, y, z)) {
            return PathType.BLOCKED;
        }
        if (this.jumper != null && this.isOnFenceWithPower(context.level(), x, y, z)) {
            return PathType.BLOCKED;
        }
        if (this.edges != null) {
            type = this.edges.typeAt(context.level(), x, y, z, type);
            if (mob.getPathfindingMalus(type) < 0F) {
                if (!this.isOverStep(context.level(), x, y, z)) {
                    return type;
                }
                type = PathType.DAMAGING_IN_NEIGHBOR;
            }
        }
        if (this.probe != null && !this.probe.fitsAt(context.level(), x, y, z)) {
            return PathType.BLOCKED;
        }
        return type;
    }

    /**
     * The one-block check. Vanilla's mob-aware check calls it for every block the mob's body covers,
     * so a large dinosaur only plans steps its whole body fits through, and a fence anywhere in that
     * space blocks the step.
     */
    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        if (this.isFenceOrWire(context.getBlockState(new BlockPos(x, y, z)))) {
            if (this.opensFences()) {
                this.fenceOpened = true;
                return PathType.OPEN;
            }
            return PathType.FENCE;
        }
        PathType type = super.getPathType(context, x, y, z);
        if (type == PathType.WATER_BORDER) {
            type = besideNeighbours(context, x, y, z);
        }
        if (type == PathType.WATER && this.water.isSwimWaterClosed()) {
            return PathType.BLOCKED;
        }
        boolean isGround = type == PathType.WALKABLE && this.water.hasWater();
        return isGround && this.water.isWater(x, y, z) ? PathType.BREACH : type;
    }

    /**
     * The type of ground by the blocks beside it: vanilla's {@code checkNeighbourBlocks}, once more. NeoForge asks the
     * real fluid in that method, past {@link WaterNodes#view}, and so each place in or beside shallow water is a shore
     * of deep water there. Here only the view counts, on both loaders.
     */
    private static PathType besideNeighbours(PathfindingContext context, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    PathType type = dx == 0 && dz == 0
                            ? PathType.OPEN : besideNeighbour(context.getPathTypeFromState(x + dx, y + dy, z + dz));
                    if (type != PathType.OPEN) {
                        return type;
                    }
                }
            }
        }
        return PathType.WALKABLE;
    }

    /** What ground beside a block of a type is, or {@code OPEN} when the block does not change it. */
    private static PathType besideNeighbour(PathType neighbour) {
        return switch (neighbour) {
            case DAMAGING -> PathType.DAMAGING_IN_NEIGHBOR;
            case FIRE, LAVA -> PathType.FIRE_IN_NEIGHBOR;
            case WATER -> PathType.WATER_BORDER;
            case DAMAGE_CAUTIOUS -> PathType.DAMAGE_CAUTIOUS;
            default -> PathType.OPEN;
        };
    }

    /**
     * Vanilla's types of the blocks that the body covers. Notes the place when one of them is an open door. Swim water
     * carries no body that walks, so without ground beside it the body goes on down as in air.
     */
    @Override
    public Set<PathType> getPathTypeWithinMobBB(PathfindingContext context, int x, int y, int z) {
        Set<PathType> types = super.getPathTypeWithinMobBB(context, x, y, z);
        if (types.contains(PathType.DOOR_OPEN)) {
            this.openDoorNodes.add(BlockPos.asLong(x, y, z));
        }
        if (types.contains(PathType.WATER) && !this.hasGround(context, x, y, z)) {
            types.remove(PathType.WATER);
        }
        return types;
    }

    private boolean isOverSwimWaterOnly(PathfindingContext context, int x, int y, int z) {
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                if (context.getPathTypeFromState(x + dx, y, z + dz) != PathType.WATER) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether one column of the footprint has ground at the height of a node. */
    private boolean hasGround(PathfindingContext context, int x, int y, int z) {
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                PathType type = this.getPathType(context, x + dx, y, z + dz);
                if (type != PathType.OPEN && type != PathType.WATER) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether the body is in water at a node of this search, wading or swimming: such a step pays the bank toll. */
    boolean isWet(Node node) {
        return this.water.isWet(node.x, node.y, node.z);
    }

    /**
     * An animal that swims starts at the surface over its feet. It takes the first place where it fits, in vanilla's
     * order: at the block of its middle, then at the four corners of its box.
     */
    @Override
    public Node getStart() {
        BlockPos middle = this.mob.blockPosition();
        return this.water.isSwimWater(middle.getX(), middle.getY(), middle.getZ())
                ? this.swimStart(middle) : super.getStart();
    }

    private Node swimStart(BlockPos middle) {
        int row = this.water.topRow(middle.getX(), middle.getY(), middle.getZ());
        AABB box = this.mob.getBoundingBox();
        int[] xs = {middle.getX(), Mth.floor(box.minX), Mth.floor(box.minX), Mth.floor(box.maxX), Mth.floor(box.maxX)};
        int[] zs = {middle.getZ(), Mth.floor(box.minZ), Mth.floor(box.maxZ), Mth.floor(box.minZ), Mth.floor(box.maxZ)};
        for (int i = 0; i < xs.length; i++) {
            if (this.water.canSwimAt(xs[i], row, zs[i])) {
                return this.swimNodeAt(xs[i], row, zs[i]);
            }
        }
        return this.swimNodeAt(middle.getX(), row, middle.getZ());
    }

    private Node swimNodeAt(int x, int y, int z) {
        long place = BlockPos.asLong(x, y, z);
        Node node = this.swimNodes.get(place);
        if (node == null) {
            node = new Node(x, y, z);
            node.type = PathType.WATER;
            node.costMalus = this.mob.getPathfindingMalus(PathType.WATER);
            this.swimNodes.put(place, node);
        }
        return node;
    }

    /** Whether the footprint at a node of the last search holds an open door. Reads no block. */
    boolean holdsOpenDoor(Node node) {
        return this.openDoorNodes.contains(BlockPos.asLong(node.x, node.y, node.z));
    }

    @Override
    public int getNeighbors(Node[] neighbors, Node node) {
        this.from = node;
        if (node.type == PathType.WATER) {
            // A swimmer climbs out from the top of the water block, not from its feet.
            this.fromFeet = node.y + 1.0;
            return this.swimNeighbors(neighbors, node);
        }
        this.fromFeet = this.feetAt(node.x, node.y, node.z);
        this.walkSides = 0;
        int count = super.getNeighbors(neighbors, node);
        return this.jumper == null || !this.canRise || this.walkSides == ALL_SIDES
                ? count : this.addJumps(neighbors, count, node);
    }

    // Jumps.

    /**
     * Adds the jumps to the sides where the body cannot walk. There is none from water, where the flight would end as
     * it begins, and none from a place where a jump failed a short time ago.
     */
    private int addJumps(Node[] neighbors, int count, Node node) {
        BlockPos takeOff = node.asBlockPos();
        if (this.refusedTakeOffs.contains(takeOff.asLong()) || (this.water.hasWater() && this.isWet(node))) {
            return count;
        }
        int all = count;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if ((this.walkSides & bitOf(side)) == 0) {
                all = this.addJumpsTo(side, takeOff, neighbors, all, node);
            }
        }
        return all;
    }

    private int addJumpsTo(Direction side, BlockPos takeOff, Node[] neighbors, int count, Node node) {
        BlockGetter level = this.currentContext.level();
        int all = count;
        for (JumpEdge edge : JumpEdge.findTargets(
                level, FenceJump.IN_WORLD, this.jumper, takeOff, this.fromFeet, side)) {
            Node landing = this.landingNode(edge.landing());
            if (landing != null && this.isNeighborValid(landing, node) && isShorterWay(node, landing)
                    && JumpEdge.isWayFree(level, FenceJump.IN_WORLD,
                            edge.plan(this.jumper, this.jumper.boxAt(takeOff, this.fromFeet)))) {
                neighbors[all++] = landing;
                this.jumps.add(JumpLink.of(node, landing));
            }
        }
        return all;
    }

    /**
     * Whether the search would take a jump. When it already knows a way to the landing that costs no more, it drops the
     * jump, so the flight needs no test.
     */
    private static boolean isShorterWay(Node takeOff, Node landing) {
        return !landing.inOpenSet() || takeOff.g + takeOff.distanceTo(landing) + landing.costMalus < landing.g;
    }

    /**
     * The node of a landing with its type and price, as vanilla makes one for a walk, or null for a place where the
     * body cannot be. An open doorway is no landing: the body needs the line of the door to walk on.
     */
    private @Nullable Node landingNode(BlockPos pos) {
        PathType type = this.getCachedPathType(pos.getX(), pos.getY(), pos.getZ());
        float price = this.mob.getPathfindingMalus(type);
        if (type == PathType.OPEN || price < 0F || this.openDoorNodes.contains(pos.asLong())) {
            return null;
        }
        Node node = this.getNode(pos);
        node.type = type;
        node.costMalus = Math.max(node.costMalus, price);
        return node;
    }

    private static int bitOf(Direction side) {
        return 1 << side.get2DDataValue();
    }

    /** Whether the last search found a jump from one node to the other. */
    boolean isJump(Node from, Node to) {
        return !this.jumps.isEmpty() && this.jumps.contains(JumpLink.of(from, to));
    }

    /**
     * Makes the next searches leave out each jump from a place.
     *
     * @param takeOff the node of the place
     * @param until   the game time from which jumps from there count again
     */
    void refuseJumpsFrom(BlockPos takeOff, long until) {
        this.refusedTakeOffs.add(takeOff.asLong());
        this.refusedUntil = until;
    }

    /** Whether a post or a wire with power is right under the body at a node. */
    private boolean isOnFenceWithPower(BlockGetter level, int x, int y, int z) {
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                if (this.isFenceOrWire(level.getBlockState(this.cell.set(x + dx, y - 1, z + dz)))
                        && FenceJump.IN_WORLD.isPowered(level, this.cell)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Water.

    /**
     * The neighbours of a swim node, by vanilla's rule: the four sides, and a corner between two sides that are free.
     * Vanilla's own method types the whole body twice for each node, which a swim node does not need.
     */
    private int swimNeighbors(Node[] neighbors, Node node) {
        int count = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Node next = this.besideSwimNode(node.x + side.getStepX(), node.z + side.getStepZ(), side);
            this.swimSides[side.get2DDataValue()] = next;
            if (this.isNeighborValid(next, node)) {
                neighbors[count++] = next;
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Direction other = side.getClockWise();
            Node first = this.swimSides[side.get2DDataValue()];
            if (this.isDiagonalValid(node, first, this.swimSides[other.get2DDataValue()])) {
                Node corner = this.besideSwimNode(node.x + side.getStepX() + other.getStepX(),
                        node.z + side.getStepZ() + other.getStepZ(), side);
                if (this.isDiagonalValid(corner)) {
                    neighbors[count++] = corner;
                }
            }
        }
        return count;
    }

    /**
     * The place that a swimmer reaches in a column: a swim node, else ground. The search for ground starts at the
     * height of the swimmer's feet, for water in which it wades, and goes up to one step above the water.
     */
    private @Nullable Node besideSwimNode(int x, int z, Direction side) {
        // A small body can be whole in the cell of a wire. It leaves that tight spot on its own side.
        if (!this.water.canSwimAt(this.from.x, this.from.y, this.from.z)
                && this.water.isFenceBefore(x, this.from.y, z)) {
            return null;
        }
        double feet = this.water.swimFeet(this.from.x, this.from.y, this.from.z);
        Node swim = this.nextSwimNode(this.from.y, feet, x, z);
        if (swim != null) {
            return swim;
        }
        int lowest = Mth.ceil(feet - EPSILON);
        int highest = this.from.y + 1 + StepRule.riseCells(this.step);
        return this.nextGround(x, lowest, z, highest - lowest, this.fromFeet, side, PathType.WATER);
    }

    /** The first swim node in a column that the body gets to, or null. A body in a tight spot may leave it. */
    private @Nullable Node nextSwimNode(int row, double fromFeet, int x, int z) {
        if (this.water.isSwimWaterClosed()) {
            return null;
        }
        boolean isTight = this.from.type == PathType.WATER
                && !this.water.canSwimAt(this.from.x, this.from.y, this.from.z);
        for (int up : SWIM_ROWS) {
            if (this.water.canSwimAt(x, row + up, z)
                    && (isTight || this.water.isWayFree(this.from.x, fromFeet, this.from.z, x, row + up, z))) {
                return this.swimNodeAt(x, row + up, z);
            }
        }
        return null;
    }

    /**
     * The step rule (row B23a). Vanilla tries the whole blocks of the step height as rise cells. Here the search
     * tries them rounded up, so it finds a bank of 2.5 blocks for a step of 2.5, and then refuses a node that lies
     * higher than the body steps. A budget of 0 stays 0: vanilla gives it under a low roof and on honey. The calls
     * that vanilla makes inside this one count the cells of one rise down, so they keep their budget. They end at
     * the first cell in which the feet stand too high: they stand no lower in the cells above it, and typing the
     * whole body in each of those costs the most in a search.
     */
    @Override
    protected @Nullable Node findAcceptedNode(int x, int y, int z, int jumpSize, double nodeHeight,
                                              Direction travelDirection, PathType blockPathTypeCurrent) {
        if (this.searchDepth > 0) {
            return StepRule.allowed(this.feetAt(x, y, z) - this.fromFeet, this.step)
                    ? super.findAcceptedNode(x, y, z, jumpSize, nodeHeight, travelDirection, blockPathTypeCurrent)
                    : null;
        }
        Node next = this.nextWalkNode(x, y, z, jumpSize, nodeHeight, travelDirection, blockPathTypeCurrent);
        if (this.jumper != null) {
            this.canRise = jumpSize > 0;
            boolean isSide = x - this.from.x == travelDirection.getStepX()
                    && z - this.from.z == travelDirection.getStepZ();
            if (isSide && next != null && next.costMalus >= 0F) {
                this.walkSides |= bitOf(travelDirection);
            }
        }
        return next;
    }

    /** The place that a body on the ground reaches in a column: ground, else a swim node. */
    private @Nullable Node nextWalkNode(int x, int y, int z, int jumpSize, double nodeHeight,
                                        Direction travelDirection, PathType blockPathTypeCurrent) {
        int riseCells = jumpSize > 0 ? StepRule.riseCells(this.step) : jumpSize;
        Node ground = this.nextGround(x, y, z, riseCells, nodeHeight, travelDirection, blockPathTypeCurrent);
        if (!this.water.hasWater() || (ground != null && ground.costMalus >= 0F)) {
            return ground;
        }
        // From the ground into deep water. A body that wades swims off at the surface over it, not at its feet.
        int surface = this.water.surfaceRow(this.from.x, this.from.y, this.from.z);
        int row = surface == WaterNodes.NO_ROW ? this.from.y : surface;
        Node swim = this.nextSwimNode(row, this.fromFeet, x, z);
        return swim == null ? ground : swim;
    }

    /** Vanilla's search for the ground in a column, with the step rule on what it finds. */
    private @Nullable Node nextGround(int x, int y, int z, int riseCells, double nodeHeight,
                                      Direction travelDirection, PathType blockPathTypeCurrent) {
        Node node;
        this.searchDepth++;
        try {
            node = super.findAcceptedNode(x, y, z, riseCells, nodeHeight, travelDirection, blockPathTypeCurrent);
        } finally {
            this.searchDepth--;
        }
        return node == null || node.y < y || this.canStepTo(node) ? node : null;
    }

    /** Whether the body can go from the node whose neighbours are searched to this one, which is not lower. */
    private boolean canStepTo(Node node) {
        double feet = this.feetAt(node.x, node.y, node.z);
        double rise = feet - this.fromFeet;
        return rise <= EPSILON || (StepRule.allowed(rise, this.step) && this.isStepFree(node, feet)
                && !this.isStepOntoFence(node) && this.hasRoomToRise(rise));
    }

    /**
     * Whether the body has room to go up by a step at the place that it leaves: the game lifts the whole body before
     * it moves it to the side. Vanilla looks one block above that place, so a step of one block needs no other look.
     */
    private boolean hasRoomToRise(double rise) {
        if (rise <= VANILLA_ROOM_ABOVE + EPSILON) {
            return true;
        }
        double half = this.mob.getBbWidth() / 2.0;
        double middleX = this.from.x + this.entityWidth / 2.0;
        double middleZ = this.from.z + this.entityDepth / 2.0;
        double head = this.fromFeet + this.mob.getBbHeight();
        AABB above = new AABB(middleX - half, head, middleZ - half, middleX + half, head + rise, middleZ + half);
        return this.currentContext.level().noCollision(this.mob, above.deflate(EPSILON));
    }

    /**
     * Whether a step up goes onto a fence that stands one block lower than the feet, so that half a block of it is in
     * the way (D387). An animal that jumps goes onto a fence, or over it, by a jump only. A full block on such a fence
     * hides it, and the step goes onto that block.
     */
    private boolean isStepOntoFence(Node node) {
        BlockGetter level = this.currentContext.level();
        int row = Mth.floor(this.fromFeet + EPSILON) - 1;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                this.cell.set(node.x + dx, row, node.z + dz);
                if (JumpEdge.topOf(level, this.cell) > this.fromFeet + EPSILON && isFenceLike(level, this.cell)
                        && !level.getBlockState(this.cell.move(Direction.UP))
                                .isCollisionShapeFullBlock(level, this.cell)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether no block between the old and the new height of the feet stops a step up (D387): a fence, a wall, a
     * gate, an electric post or a wire, a shape taller than one block, or a shape with a gap.
     */
    private boolean isStepFree(Node node, double feet) {
        BlockGetter level = this.currentContext.level();
        for (int y = Mth.floor(this.fromFeet + EPSILON); y < Mth.ceil(feet - EPSILON); y++) {
            for (int dx = 0; dx < this.entityWidth; dx++) {
                for (int dz = 0; dz < this.entityDepth; dz++) {
                    if (stopsStep(level, this.cell.set(node.x + dx, y, node.z + dz))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean stopsStep(BlockGetter level, BlockPos pos) {
        if (isFenceLike(level, pos)) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isCollisionShapeFullBlock(level, pos)) {
            return false;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        return !shape.isEmpty() && (shape.max(Direction.Axis.Y) > 1.0 + EPSILON || hasGap(shape));
    }

    /** Whether there is free space between two parts of a shape that face each other, as between table legs. */
    private static boolean hasGap(VoxelShape shape) {
        List<AABB> parts = shape.toAabbs();
        for (AABB low : parts) {
            for (AABB high : parts) {
                for (Direction.Axis axis : Direction.Axis.VALUES) {
                    // For two parts that face each other the intersection is the space between them.
                    if (areApart(low, high, axis)
                            && Shapes.joinIsNotEmpty(Shapes.create(low.intersect(high)), shape, BooleanOp.ONLY_FIRST)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Whether two parts of a shape are apart on one axis and overlap on the two others. */
    private static boolean areApart(AABB low, AABB high, Direction.Axis axis) {
        for (Direction.Axis other : Direction.Axis.VALUES) {
            if (other != axis && (low.max(other) <= high.min(other) || high.max(other) <= low.min(other))) {
                return false;
            }
        }
        return low.max(axis) < high.min(axis);
    }

    /**
     * The height at which the feet stand at a node: the highest floor under the footprint. Vanilla's floor level is
     * the top of the block under the first column. A carpet and thin snow lie in the cell of the node itself, so
     * they count here too.
     */
    private double feetAt(int x, int y, int z) {
        long place = BlockPos.asLong(x, y, z);
        double known = this.feetHeights.getOrDefault(place, Double.NaN);
        if (!Double.isNaN(known)) {
            return known;
        }

        double feet = Double.NEGATIVE_INFINITY;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                double layer = this.layerTop(this.cell.set(x + dx, y, z + dz), dx, dz);
                feet = Math.max(feet, layer > 0 ? y + layer : this.getFloorLevel(this.cell));
            }
        }
        this.feetHeights.put(place, feet);
        return feet;
    }

    /**
     * The top of what lies under the body in one cell of the node's own row, 0 for nothing. A door panel and an
     * opened fence are beside or in front of the body, not under it. A lily pad that the body breaks is nothing.
     */
    private double layerTop(BlockPos cell, int dx, int dz) {
        BlockGetter level = this.currentContext.level();
        BlockState state = level.getBlockState(cell);
        if (state.isAir() || state.getBlock() instanceof DoorBlock) {
            return 0;
        }
        VoxelShape shape = state.getCollisionShape(level, cell);
        if (shape.isEmpty() || isFenceLike(level, cell) || this.water.isBrokenCover(cell)) {
            return 0;
        }
        double half = this.mob.getBbWidth() / 2.0;
        double middleX = this.entityWidth / 2.0 - dx;
        double middleZ = this.entityDepth / 2.0 - dz;
        double top = 0;
        for (AABB part : shape.toAabbs()) {
            boolean isUnderBody = part.maxX > middleX - half && part.minX < middleX + half
                    && part.maxZ > middleZ - half && part.minZ < middleZ + half;
            if (isUnderBody) {
                top = Math.max(top, part.maxY);
            }
        }
        return top;
    }

    /**
     * Whether the body hangs over the edge of a step that it can take: under each column of the footprint lies
     * ground at most one step of this body below its feet. The rim rules ({@link NodeSupport}) know steps
     * of one block only. Without this a 3-wide body finds no way up a higher bank, because its middle is still over
     * the low ground when its front stands on the bank.
     */
    private boolean isOverStep(BlockGetter level, int x, int y, int z) {
        if (this.step <= RIM_STEP) {
            return false;
        }
        double lowest = this.feetAt(x, y, z) - this.step;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                if (!isStepBelow(level, this.cell.set(x + dx, y, z + dz), lowest)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the first collision shape from a cell down has its top at {@code lowest} or higher. */
    private static boolean isStepBelow(BlockGetter level, BlockPos.MutableBlockPos cell, double lowest) {
        while (cell.getY() + 1 >= lowest - EPSILON) {
            VoxelShape shape = level.getBlockState(cell).getCollisionShape(level, cell);
            if (!shape.isEmpty()) {
                return cell.getY() + shape.max(Direction.Axis.Y) >= lowest - EPSILON;
            }
            cell.move(Direction.DOWN);
        }
        return false;
    }

    /**
     * Returns whether a block is a fence, a wall, a fence gate (open or closed), an electric fence post or a wire.
     *
     * @param level the blocks to read
     * @param pos   the place of the block
     */
    public static boolean isFenceLike(BlockGetter level, BlockPos pos) {
        return BodyFit.isFenceLike(level, pos);
    }

    /** Whether the animal is desperate: it goes at a fence as if nothing stood there. */
    private boolean opensFences() {
        return this.mob instanceof Dinosaur dinosaur && DinoNeedsUtils.allNeedsAtZero(dinosaur);
    }

    private boolean isFenceOrWire(BlockState state) {
        return state.is(this.lowPost) || state.is(this.highPost) || state.is(this.wire);
    }
}
