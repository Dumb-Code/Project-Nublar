package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.api.ParkedVehicles;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.BodyRoom;
import net.dumbcode.projectnublar.entity.dinosaur.CornerCost;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Hazard;
import net.dumbcode.projectnublar.entity.dinosaur.HazardPatch;
import net.dumbcode.projectnublar.entity.dinosaur.NodeSupport;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.PathProbe;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Target;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The dinosaurs' node evaluator: vanilla walking paths with these changes.
 * <ul>
 *   <li>Electric fences and wire are {@link PathType#FENCE} (impassable) for every animal. The search never reads
 *       its needs: hunger opens no fence. An animal that can clear one gets a jump (below).</li>
 *   <li>A node at which the movement box of the animal does not fit is {@link PathType#BLOCKED}
 *       ({@link PathProbe#fitsAt}), for every dinosaur, with a herd or alone, at the real size of the box. The
 *       same holds for one with no head room over it ({@link PathProbe#height}), as under a low roof.
 *       Vanilla looks at the types of whole blocks and takes a trapdoor or a carpet as passable without a
 *       collision test, so it routes an animal through gaps lower than its body, and the body then stops
 *       there (playtest 1 fix P6). The probe is made once per path computation
 *       ({@link #prepare}: box and cache lookups) and dropped in {@link #done}; the box test runs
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
 *   <li>A block that the animal goes through, such as leaves, reads as air in each test ({@link BlockFilter}), so
 *       a leaf wall is a way and a canopy is no floor.</li>
 *   <li>Two-block jump (D754, {@link JumpEdge}): for an animal that jumps, a side with no place to walk to can have a
 *       jump: up a ledge, over a fence with power or without, or onto one without. The whole flight is tested here,
 *       and again at the launch. No animal that jumps gets a place on top of a post or a wire with power.</li>
 *   <li>Start (D387, {@link #getStart}): the search of a wide animal starts at the place that its body covers.
 *       Vanilla starts at the block of its middle, up to a block beside it, where the body can lie in a wall.</li>
 *   <li>Goal ({@link #getTargetNodeAt}): it is its own place, also when it shares its node number with the start.</li>
 *   <li>Hazards ({@link Hazard}, {@link #findHarm}): no place at which the body touches a block that hurts it, by the
 *       test that the walk asks too ({@link BlockReads#entersHarm}). An animal that stands in a cactus patch, in
 *       powder snow, in fire or in lava walks out of that patch (D387, {@link #openHazards}), and into no other.</li>
 *   <li>Closed ways (F2.2, {@link ClosedWays}): no way through a corner that failed in this order, from the side where
 *       it failed.</li>
 *   <li>The price of a step (F2.2, {@link Steps}): a corner with no room for the neck or the tail
 *       ({@link CornerCost}), and a cell that the path avoids.</li>
 *   <li>Parked vehicles ({@link ParkedVehicles}): the top of one is floor, and no place at which the body is in one.
 *       A second search may lead through the ones that the animal pushes away ({@link #setShoving}).</li>
 *   <li>Each block and each column of blocks is asked once in a search ({@link SearchCache}).</li>
 * </ul>
 * <p>
 * How vanilla 26.2 calls the two overrides ({@code WalkNodeEvaluator}): every node type comes from
 * {@code getCachedPathType}, which keeps {@link #getPathTypeOfMob} results per position for one path
 * computation and clears them in {@link #done}. {@code getPathTypeOfMob} types every block of the body
 * ({@code getPathTypeWithinMobBB}) through {@link #getPathType}, so a fence anywhere in the body reaches the
 * one-block check. {@link PathfindingContext} caches only vanilla's block-state type
 * ({@code getPathTypeFromState}, the server level's shared {@code PathTypeCache}).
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
    private static final Predicate<BlockState> NO_BLOCK = state -> false;
    /** The bits of the four sides in {@link #walkSides}. */
    private static final int ALL_SIDES = 0b1111;
    /** So many rows under a node can hold a block that the body touches there. */
    private static final int HARM_ROWS = 3;
    /**
     * The price of a place in a hazard that an animal walks out of. A place beside it costs 8, so the way out goes
     * between two cacti and not over them.
     */
    private static final float ESCAPE_PRICE = 16;
    /** The price of a way over the cell that a search avoids, or beside it. */
    private static final float AVOIDED_PRICE = 16;
    /** The price of each step on the ground of another body, in blocks of way: the animal leaves it soon (a guess). */
    private static final float TAKEN_PRICE = 8;
    /** The price of a jump onto another body, for the same reason: beside it there is mostly another landing (a guess). */
    private static final float TAKEN_LANDING_PRICE = 32;

    /**
     * The three electric blocks. The search tests each block that the body covers at each place, and a lookup in
     * the registry for each test was a third of its time.
     */
    private final Block wire = BlockInit.ELECTRIC_FENCE.get();
    private final Block lowPost = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
    private final Block highPost = BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get();

    /** The dinosaur's box test for the path being computed; {@code null} for a mob that is not a dinosaur. */
    private @Nullable PathProbe probe;
    /** The dinosaur's rim rules for the path being computed; {@code null} for a mob that is not a dinosaur or is one column wide. */
    private @Nullable NodeSupport edges;
    /** What blocks are for the body on the path being computed. */
    private BlockFilter filter = BlockFilter.VANILLA;
    /** The blocks that count as air when they lie on water, for the path being computed. */
    private Predicate<BlockState> readAsAir = NO_BLOCK;
    /** The highest rise that the body steps on this path, in blocks. */
    private double step;
    /** Where the feet of the body stand at the node whose neighbours are searched. */
    private double fromFeet;
    /** How many calls of {@link #findAcceptedNode} run: vanilla calls it again for each cell of a rise. */
    private int searchDepth;
    /** Scratch position of the step rule. */
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
    /** Scratch position of the readers of the cache. */
    private final BlockPos.MutableBlockPos readCell = new BlockPos.MutableBlockPos();
    /** The parked vehicles of this search. */
    private ParkedVehicles vehicles = ParkedVehicles.NONE;
    private boolean isShoving;
    private boolean metOneThatGivesWay;
    /** What the search knows of its blocks; {@code null} while no search runs. */
    private @Nullable SearchCache cache;
    /** The columns of the search for the rim rules. */
    private final NodeSupport.Columns columns = this::isGrounded;
    /** The tops of blocks for the box test. */
    private final PathProbe.Tops tops = new CachedTops();
    /** What a step of the search costs besides its length. */
    private final Steps steps = new Steps();
    /** The ways that failed in the order of the animal. */
    private final ClosedWays closedWays = new ClosedWays();
    /** The hazards that this search opened, with the prices that they had before. */
    private final Map<PathType, Float> openedHazards = new EnumMap<>(PathType.class);
    /** The opened hazard that the body touches at the node whose type is asked, or null. */
    private @Nullable PathType touchedHazard;
    /** The hazards in which the body stands at the start of this search; {@code null} for none. */
    private @Nullable HazardPatch patch;
    /** The nodes of this search at which the body touches that patch. */
    private final LongSet patchNodes = new LongOpenHashSet();
    /** The highest rise that the next search may jump, in blocks. */
    private double jumpLimit = Double.POSITIVE_INFINITY;
    /** The highest rise that the next search may step up, in blocks. */
    private double stepLimit = Double.POSITIVE_INFINITY;
    /** The highest rise that this search steps up: the step of the body, or the limit when that is lower. */
    private double stepUp;
    /** Whether the next search may lead through water in which the animal swims. */
    private boolean swimAllowed = true;
    /** Whether the next search is for the low pose of the animal. */
    private boolean isDucked;
    /** The cell that the next search goes round, or null for none. */
    private @Nullable BlockPos avoided;
    /** The ground of other bodies. */
    private List<TakenWay> taken = List.of();
    /** At how many nodes the search looked for neighbours. */
    private int visitedNodes;
    /** Whether the last search came to a swim node, so that it had the limit of the path finder. */
    private boolean cameToWater;
    /** How many nodes the next searches look at while they come to no swim node. */
    private int landNodes = Integer.MAX_VALUE;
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
    /** Whether the animal of the search jumps at all, also when this search plans no jump. */
    private boolean isJumper;
    /** The sides of the node in {@link #from} to which the body walks, one bit for each number of a direction. */
    private int walkSides;
    /** Whether the body has room to rise at the node in {@link #from}, and no honey under it. */
    private boolean canRise;
    /** The jumps that the last search looked at and that the body can make. */
    private final Set<JumpLink> jumps = new HashSet<>();
    /**
     * The places from which this animal makes no jump, because one failed there, each with the game time from which it
     * counts no more.
     */
    private final Long2LongMap refusedTakeOffs = new Long2LongOpenHashMap();

    /** The two places of a jump, as numbers. */
    private record JumpLink(long takeOff, long landing) {
        static JumpLink of(Node takeOff, Node landing) {
            return new JumpLink(takeOff.asBlockPos().asLong(), landing.asBlockPos().asLong());
        }
    }

    @Override
    public void prepare(PathNavigationRegion region, Mob mob) {
        super.prepare(region, mob);
        // Vanilla takes a body of exactly 1, 2 or 3 blocks for one block more.
        this.entityWidth = BlockReads.cells(mob.getBbWidth());
        this.entityDepth = this.entityWidth;
        float height = this.isDucked && mob instanceof Dinosaur ducker ? LowPose.height(ducker) : mob.getBbHeight();
        this.entityHeight = BlockReads.cells(height);
        this.vehicles = ParkedVehicles.forDinosaur(mob, height, this.isShoving);
        this.cache = SearchCache.ofThread();
        CollisionGetter blocks = this.cache.begin(region);
        this.currentContext = new PathfindingContext(blocks, mob);
        this.openDoorNodes.clear();
        this.swimNodes.clear();
        this.jumps.clear();
        this.jumper = null;
        this.isJumper = false;
        this.visitedNodes = 0;
        if (mob instanceof Dinosaur dinosaur) {
            this.prepareFor(blocks, dinosaur);
        }
        this.step = mob.maxUpStep();
        this.stepUp = Math.min(this.step, this.stepLimit);
    }

    private void prepareFor(CollisionGetter blocks, Dinosaur dinosaur) {
        this.filter = dinosaur.blockFilter();
        this.readAsAir = ThinCover.readAsAir(dinosaur);
        double headRoom = this.isDucked ? LowPose.height(dinosaur)
                : BodyRoom.headRoom(dinosaur, dinosaur.getX(), dinosaur.getY(), dinosaur.getZ());
        this.probe = BodyFit.pathProbe(dinosaur, this.readAsAir, headRoom);
        this.edges = BodyFit.nodeSupport(dinosaur);
        PathCosts.of(dinosaur).applyTo(dinosaur, this.swimShare);
        this.water.begin(blocks, dinosaur, this.readAsAir, !this.swimAllowed);
        this.currentContext = this.water.view(blocks, dinosaur);
        JumpEdge.Jumper body = JumpEdge.Jumper.of(dinosaur);
        this.isJumper = body != null;
        this.jumper = body == null ? null : this.limited(body);
        this.openHazards(dinosaur);
        this.closedWays.begin(
                dinosaur.orderProgress(), OrderProgress.headingOf(Math.toRadians(dinosaur.getYRot())));
        long now = dinosaur.level().getGameTime();
        this.refusedTakeOffs.values().removeIf(until -> now >= until);
    }

    /** The body of a search whose jumps have a limit, or null when that is no higher than a step. */
    private @Nullable JumpEdge.Jumper limited(JumpEdge.Jumper body) {
        if (body.riseLimit() <= this.jumpLimit) {
            return body;
        }
        return this.jumpLimit > body.step() ? body.withRiseLimit(this.jumpLimit) : null;
    }

    /**
     * Opens each hazard in which the body stands now for this search: cactus, berry bush, powder snow, fire and lava
     * (D387). Vanilla closes them for an animal, so one that fell into a patch of them had no way out. Only the patch
     * in which it stands is a way ({@link #findHarm}). The box test still decides where the body fits.
     */
    private void openHazards(Dinosaur dinosaur) {
        HazardPatch here = BlockReads.harmAt(this.currentContext.level(), dinosaur.getBoundingBox(), this.filter);
        if (here.isEmpty()) {
            return;
        }
        this.patch = here;
        for (Hazard kind : here.kinds()) {
            PathType type = typeOf(kind);
            if (type != null && !this.openedHazards.containsKey(type)) {
                float price = dinosaur.getPathfindingMalus(type);
                this.openedHazards.put(type, price);
                dinosaur.setPathfindingMalus(type, Math.max(ESCAPE_PRICE, price));
            }
        }
    }

    /** The type that vanilla's search has for a hazard that hurts, or null for a hazard that does not. */
    private static @Nullable PathType typeOf(Hazard kind) {
        return switch (kind) {
            case FIRE -> PathType.FIRE;
            case LAVA -> PathType.LAVA;
            case CACTUS, BERRY_BUSH -> PathType.DAMAGING;
            case POWDER_SNOW -> PathType.POWDER_SNOW;
            case FENCE, HONEY, RAIL, WATER, FLUID -> null;
        };
    }

    @Override
    public void done() {
        if (SearchCount.isOn()) {
            SearchCount.noteWork(this.cache.blockReads(), this.visitedNodes);
        }
        this.openedHazards.forEach(this.mob::setPathfindingMalus);
        this.openedHazards.clear();
        this.patch = null;
        this.patchNodes.clear();
        this.cache.end();
        this.cache = null;
        this.metOneThatGivesWay = this.vehicles.metOneThatGivesWay();
        this.vehicles = ParkedVehicles.NONE;
        this.probe = null;
        this.edges = null;
        this.jumper = null;
        this.from = null;
        this.filter = BlockFilter.VANILLA;
        this.readAsAir = NO_BLOCK;
        this.cameToWater = !this.swimNodes.isEmpty();
        this.swimNodes.clear();
        this.water.clear();
        this.closedWays.end();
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
     * Sets the limits of the next searches.
     *
     * @param jumpRise    the highest rise that a path may jump, in blocks; infinity for no limit
     * @param stepRise    the highest rise that a path may step up, in blocks; infinity for no limit
     * @param swimAllowed whether a path may lead through water in which the animal swims
     */
    void setLimits(double jumpRise, double stepRise, boolean swimAllowed) {
        this.jumpLimit = jumpRise;
        this.stepLimit = stepRise;
        this.swimAllowed = swimAllowed;
    }

    /** Sets whether the next searches are for the low pose ({@link LowPose}) of an animal that ducks. */
    void setDucked(boolean isDucked) {
        this.isDucked = isDucked;
    }

    /** Returns whether the last search was for the low pose. */
    boolean isDucked() {
        return this.isDucked;
    }

    /**
     * Sets how many nodes the next searches look at on land. A search that comes to a swim node goes on to the number
     * of the path finder.
     */
    void setLandNodes(int count) {
        this.landNodes = count;
    }

    /** Returns at how many nodes the last search looked for neighbours. */
    int visitedNodes() {
        return this.visitedNodes;
    }

    /** Returns whether the last search came to water in which the animal swims ({@link #setLandNodes}). */
    boolean cameToWater() {
        return this.cameToWater;
    }

    /** Sets whether the next searches may lead through the vehicles that the animal can push away (D1161). */
    void setShoving(boolean isShoving) {
        this.isShoving = isShoving;
    }

    /** Returns whether such a vehicle has closed a place of the last search. */
    boolean metOneThatGivesWay() {
        return this.metOneThatGivesWay;
    }

    /** Sets the cell that the next searches go round when there is another way; null for none. */
    void setAvoided(@Nullable BlockPos cell) {
        this.avoided = cell;
    }

    /** Sets the ground of other bodies, which the next searches leave when there is another way. */
    void setTaken(List<TakenWay> grounds) {
        this.taken = grounds;
    }

    /** Returns what the steps of a search cost besides their length, for the path finder. */
    TollPathFinder.StepPrices stepPrices() {
        return this.steps;
    }

    /** What a step costs in the score of the search and not in the length of the path. */
    private final class Steps implements TollPathFinder.StepPrices {
        private final TollPathFinder.Charges charges = new TollPathFinder.Charges();

        @Override
        public void charge(Node from, Node to) {
            this.charges.put(to, priceOf(from, to));
        }

        /** Vanilla calls {@link #done} only when a search ends as planned. */
        @Override
        public void endSearch() {
            this.charges.takeBack();
            if (mob != null) {
                done();
            }
        }
    }

    private float priceOf(Node from, Node to) {
        float corner = this.mob instanceof Dinosaur dinosaur
                ? CornerCost.stepCost(dinosaur, this.currentContext.level(), from.cameFrom, from, to) : 0;
        float price = corner;
        if (this.isTaken(to)) {
            price += this.isJump(from, to) ? TAKEN_LANDING_PRICE : TAKEN_PRICE;
        }
        return this.avoided != null && entersAvoided(from, to, this.avoided) ? price + AVOIDED_PRICE : price;
    }

    private boolean isTaken(Node node) {
        for (TakenWay ground : this.taken) {
            if (ground.holds(this.middle(node.x), node.y, this.middle(node.z))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a step begins a crossing of the avoided cells: a cell and the 8 round it. The way through them pays once,
     * or the price would close the only gap in a fence. An animal that is held beside the cell stands in them already,
     * so its first step pays when it stays in them.
     */
    static boolean entersAvoided(Node from, Node to, BlockPos cell) {
        return isAtOrBeside(to, cell) && (from.cameFrom == null || !isAtOrBeside(from, cell));
    }

    /** Whether a node is a cell or one of the 8 round it, on a slope also one block higher or lower. */
    private static boolean isAtOrBeside(Node node, BlockPos cell) {
        return Math.abs(node.x - cell.getX()) <= 1 && Math.abs(node.y - cell.getY()) <= 1
                && Math.abs(node.z - cell.getZ()) <= 1;
    }

    // The blocks of a search. The cache keeps the answer of each reader below.

    /** The tops of blocks that the box test asks for. */
    private final class CachedTops implements PathProbe.Tops {
        @Override
        public double ofBlock(int x, int y, int z) {
            return cache.blockTops.at(x, y, z,
                    (bx, by, bz) -> probe.readTop(currentContext.level(), bx, by, bz));
        }

        @Override
        public double ofColumn(int x, int y, int z) {
            return cache.columnTops.at(x, y, z, (bx, by, bz) -> probe.readColumnTop(this, bx, by, bz));
        }
    }

    private boolean isGrounded(int x, int y, int z) {
        return this.cache.grounded.at(x, y, z,
                (bx, by, bz) -> this.vehicles.isGround(bx, by, bz)
                        || this.edges.isGrounded(this.currentContext.level(), bx, by, bz));
    }

    private double readFloor(int x, int y, int z) {
        return BlockReads.groundTop(this.currentContext.level(), this.readCell.set(x, y, z), this.filter);
    }

    private boolean readStepStopper(int x, int y, int z) {
        return BlockReads.stopsStep(this.currentContext.level(), this.readCell.set(x, y, z), this.filter);
    }

    /** The top of a fence with no full block on it; -infinity for each other block. */
    private double readOpenFence(int x, int y, int z) {
        BlockGetter level = this.currentContext.level();
        double top = JumpEdge.topOf(level, this.readCell.set(x, y, z), this.filter);
        boolean isOpen = !Double.isNaN(top) && isFenceLike(level, this.readCell)
                && !this.isFullBlock(level, this.readCell.move(Direction.UP));
        return isOpen ? top : Double.NEGATIVE_INFINITY;
    }

    /** The types of one column of the body: vanilla's own rule, for a body of one column. */
    private Set<PathType> readColumnTypes(int x, int y, int z) {
        int width = this.entityWidth;
        int depth = this.entityDepth;
        this.entityWidth = 1;
        this.entityDepth = 1;
        try {
            return super.getPathTypeWithinMobBB(this.currentContext, x, y, z);
        } finally {
            this.entityWidth = width;
            this.entityDepth = depth;
        }
    }

    /**
     * The node check: vanilla's whole-body typing, then the cliff-edge rules (fix P12c), then the clearance
     * box. A node vanilla refused is not read again. A place with only swim water under the body is closed for a
     * walk. One beside such water keeps its ground and costs what a shore costs.
     */
    @Override
    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
        this.touchedHazard = null;
        if (this.isOverSwimWaterOnly(context, x, y, z)) {
            return PathType.BLOCKED;
        }
        PathType type = this.vehicles.typeAt(this.middle(x), y, this.middle(z),
                super.getPathTypeOfMob(context, x, y, z, mob));
        if (type == PathType.WATER) {
            type = PathType.WATER_BORDER;
        }
        if (this.touchedHazard != null && mob.getPathfindingMalus(type) >= 0F) {
            // For a wide body vanilla lowers the price of a place that is a hazard only in part.
            type = this.touchedHazard;
        }
        if (mob.getPathfindingMalus(type) < 0F) {
            return type;
        }
        if (this.water.hasWater() && this.water.isUnderRoof(x, y, z)) {
            return PathType.BLOCKED;
        }
        if (this.isJumper && this.isOnFenceWithPower(context.level(), x, y, z)) {
            return PathType.BLOCKED;
        }
        if (this.edges != null) {
            type = this.edges.typeAt(this.columns, x, y, z, type);
            if (mob.getPathfindingMalus(type) < 0F) {
                if (!this.isOverStep(x, y, z)) {
                    return type;
                }
                type = PathType.DAMAGING_IN_NEIGHBOR;
            }
        }
        if (this.probe != null && this.findHarm(context, x, y, z)) {
            return PathType.BLOCKED;
        }
        return this.probe == null || this.hasRoomAt(this.probe, context.level(), x, y, z)
                || (this.water.hasWater() && this.probe.fitsUnderDeck(
                        context.level(), x, y, z, (bx, bz) -> !isSwimWater(context, bx, y, bz)))
                ? type : PathType.BLOCKED;
    }

    /** Where the middle of the body is at a node, on one axis. */
    private double middle(int node) {
        return ProbeGrid.nodeCentre(node, this.mob.getBbWidth());
    }

    /** Whether a column holds water in which the animal swims, at the feet of a node or in the row under them. */
    private static boolean isSwimWater(PathfindingContext context, int x, int y, int z) {
        return context.getPathTypeFromState(x, y, z) == PathType.WATER
                || context.getPathTypeFromState(x, y - 1, z) == PathType.WATER;
    }

    /**
     * Whether the body would come to a block that hurts it at a node, other than the patch in which it stands now: the
     * test of the walk ({@link BlockReads#entersHarm}). Vanilla's types alone say less: they take the top of powder
     * snow for ground, and see no lava two rows below a wide body that hangs over an edge. Notes a node in the patch.
     */
    private boolean findHarm(PathfindingContext context, int x, int y, int z) {
        if (this.touchedHazard == null && !this.isHarmBelow(context, x, y, z)) {
            return false;
        }
        double half = this.mob.getBbWidth() / 2.0;
        double middleX = ProbeGrid.nodeCentre(x, this.mob.getBbWidth());
        double middleZ = ProbeGrid.nodeCentre(z, this.mob.getBbWidth());
        double feet = this.feetAt(x, y, z);
        AABB body = new AABB(middleX - half, feet, middleZ - half,
                middleX + half, feet + this.mob.getBbHeight(), middleZ + half);
        HazardPatch at = BlockReads.harmAt(context.level(), body, this.filter);
        if (at.isEmpty()) {
            return false;
        }
        if (this.patch == null || BlockReads.entersHarm(context.level(), this.patch, body, this.filter)) {
            return true;
        }
        this.patchNodes.add(BlockPos.asLong(x, y, z));
        return false;
    }

    /** Whether a block that hurts can lie at the feet of a body at a node: the first block under one of its columns. */
    private boolean isHarmBelow(PathfindingContext context, int x, int y, int z) {
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                PathType type = PathType.OPEN;
                for (int row = y - 1; row >= y - HARM_ROWS && type != PathType.BLOCKED; row--) {
                    type = context.getPathTypeFromState(x + dx, row, z + dz);
                    if (isHarm(type)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Whether a block of a type hurts, by vanilla's types ({@link #typeOf}). */
    private static boolean isHarm(PathType type) {
        return type == PathType.FIRE || type == PathType.LAVA || type == PathType.DAMAGING
                || type == PathType.POWDER_SNOW;
    }

    /**
     * Whether a step leads into the patch in which the body stood at the start, from a place outside it. The body has
     * left it there, and the walk takes it for a new one.
     */
    private boolean isBackIntoPatch(Node from, Node to) {
        return this.patchNodes.contains(to.asBlockPos().asLong()) && from.cameFrom != null
                && !this.patchNodes.contains(from.asBlockPos().asLong());
    }

    @Override
    protected boolean isNeighborValid(@Nullable Node neighbor, Node node) {
        return super.isNeighborValid(this.closedWays.arriving(node, neighbor), node)
                && this.closedWays.isOpen(node, neighbor)
                && (this.patch == null || !this.isBackIntoPatch(node, neighbor));
    }

    @Override
    protected boolean isDiagonalValid(@Nullable Node corner) {
        return super.isDiagonalValid(this.closedWays.arriving(this.from, corner))
                && this.closedWays.isOpen(this.from, corner)
                && (this.patch == null || !this.isBackIntoPatch(this.from, corner));
    }

    private boolean hasRoomAt(PathProbe body, BlockGetter level, int x, int y, int z) {
        boolean fits = body.fitsAt(level, this.tops, x, y, z);
        if (SearchCount.isComparing()) {
            this.cache.compare("the room of the body", x, y, z, () -> fits == body.fitsAt(level, x, y, z));
        }
        return fits;
    }

    /**
     * The one-block check. Vanilla's mob-aware check calls it for every block the mob's body covers,
     * so a large dinosaur only plans steps its whole body fits through, and a fence anywhere in that
     * space blocks the step.
     */
    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        return this.isOfSearch(context)
                ? this.cache.blockTypes.at(x, y, z, this::readBlockType)
                : this.readPathType(context, x, y, z);
    }

    /** Whether a question belongs to the search that runs. Vanilla also asks for a type outside a search. */
    private boolean isOfSearch(PathfindingContext context) {
        return this.cache != null && context == this.currentContext;
    }

    private PathType readBlockType(int x, int y, int z) {
        return this.readPathType(this.currentContext, x, y, z);
    }

    private PathType readPathType(PathfindingContext context, int x, int y, int z) {
        if (this.isFenceOrWire(context.getBlockState(new BlockPos(x, y, z)))) {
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
        Set<PathType> types = this.isOfSearch(context)
                ? this.typesOfColumns(x, y, z) : super.getPathTypeWithinMobBB(context, x, y, z);
        for (PathType hazard : this.openedHazards.keySet()) {
            if (types.contains(hazard)) {
                this.touchedHazard = hazard;
            }
        }
        if (types.contains(PathType.DOOR_OPEN)) {
            this.openDoorNodes.add(BlockPos.asLong(x, y, z));
        }
        if (types.contains(PathType.WATER) && !this.hasGround(context, x, y, z)) {
            types.remove(PathType.WATER);
        }
        return types;
    }

    /** The types of all blocks that the body covers. Two nodes side by side share most columns of a wide body. */
    private Set<PathType> typesOfColumns(int x, int y, int z) {
        Set<PathType> types = EnumSet.noneOf(PathType.class);
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                types.addAll(this.cache.columnTypes.at(x + dx, y, z + dz, this::readColumnTypes));
            }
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
     * The start of a search. The search of a wide animal starts at the place that its body covers, or, when the body
     * does not fit there, at the nearest place round it ({@link #startCell}); else at vanilla's start.
     *
     * <p>An animal that swims starts at the surface over its feet, at the first place where it fits, in vanilla's order:
     * at the block of its middle, then at the four corners of its box.
     */
    @Override
    public Node getStart() {
        BlockPos middle = this.mob.blockPosition();
        if (this.water.isSwimWater(middle.getX(), middle.getY(), middle.getZ())) {
            return this.swimStart(middle);
        }
        Node vanilla = super.getStart();
        BlockPos start = this.wideStart(vanilla.y, this::canStartAt);
        return start == null ? vanilla : this.getStartNode(start);
    }

    /**
     * Returns the place of a goal. Vanilla looks the goal up among the nodes of the search. It keeps them by {@link
     * Node#createHash}, and far places share that number: 128 blocks to the east or west where z is negative, 128
     * blocks to the north or south where x is negative, and 256 blocks to the north or south everywhere. For such a
     * goal it found the start. The search ended there as if it had reached the goal, and a herd leader gave up its
     * journey 128 blocks before the end. The nodes of one search lie too near to each other for that.
     */
    @Override
    protected Target getTargetNodeAt(double x, double y, double z) {
        return new Target(Mth.floor(x), Mth.floor(y), Mth.floor(z));
    }

    /** The start of a wide animal in a row, or null for a narrow one and for one that fits nowhere. */
    private @Nullable BlockPos wideStart(int row, Predicate<BlockPos> canStart) {
        return this.entityWidth > 1
                ? startCell(this.mob.getX(), this.mob.getZ(), row, this.entityWidth, canStart) : null;
    }

    /**
     * Returns where the search of a wide body starts: the node whose block columns are the ones under the body. When
     * the body cannot start there, it is the nearest of the 8 nodes round it, or null when it can start at none.
     *
     * @param x        the middle of the body
     * @param z        the middle of the body
     * @param row      the height of the node
     * @param columns  the block columns under the body on each axis, as the path search counts them
     * @param canStart whether the body fits at a node
     */
    static @Nullable BlockPos startCell(double x, double z, int row, int columns, Predicate<BlockPos> canStart) {
        // The body stands in the middle of the columns of its node, and the node is their lowest corner.
        double cornerX = x - columns / 2.0;
        double cornerZ = z - columns / 2.0;
        BlockPos covered = new BlockPos(Mth.floor(cornerX + 0.5), row, Mth.floor(cornerZ + 0.5));
        if (canStart.test(covered)) {
            return covered;
        }
        BlockPos nearest = null;
        double least = Double.POSITIVE_INFINITY;
        for (BlockPos cell : BlockPos.betweenClosed(covered.offset(-1, 0, -1), covered.offset(1, 0, 1))) {
            double way = Mth.square(cell.getX() - cornerX) + Mth.square(cell.getZ() - cornerZ);
            if (way < least && !cell.equals(covered) && canStart.test(cell)) {
                nearest = cell.immutable();
                least = way;
            }
        }
        return nearest;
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
        this.steps.charges.takeBack();
        // Vanilla also ends a search before the last node of its number.
        if (this.swimNodes.isEmpty() && this.visitedNodes >= this.landNodes - 1) {
            return 0;
        }
        this.visitedNodes++;
        this.from = node;
        int count = this.findNeighbors(neighbors, node);
        this.closedWays.putArrivals(neighbors, count, node);
        return count;
    }

    private int findNeighbors(Node[] neighbors, Node node) {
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
        if (this.refusedTakeOffs.containsKey(takeOff.asLong()) || (this.water.hasWater() && this.isWet(node))) {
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
            if (landing != null && this.isNeighborValid(landing, node)
                    && isShorterWay(node, this.closedWays.arriving(node, landing))
                    && JumpEdge.isWayFree(level, FenceJump.IN_WORLD,
                            edge.plan(this.jumper, this.jumper.boxAt(takeOff, this.fromFeet)), this.filter)) {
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

    /** Returns whether a path comes to a node by a jump, whose flight the search has tested. */
    public static boolean isJumpLanding(Node node) {
        return node instanceof JumpEdge.Landing;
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
        this.refusedTakeOffs.put(takeOff.asLong(), until);
    }

    /**
     * Whether the body may go to the corner between two sides: vanilla's rule, but not round a corner on top of a
     * fence. The top of a wire is thin, so on the straight way over the corner the body has nothing under it: an
     * animal on the fence of a pen fell back inside and had to jump out again.
     */
    @Override
    protected boolean isDiagonalValid(Node node, @Nullable Node first, @Nullable Node second) {
        return super.isDiagonalValid(node, first, second)
                && ((first.y >= node.y && second.y >= node.y) || !this.isOnFence(node));
    }

    /** Whether a body that walks stands on top of a fence at a node: a high one below it, or a low one at its feet. */
    private boolean isOnFence(Node node) {
        if (node.type == PathType.WATER) {
            return false;
        }
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                if (this.isFenceAt(node.x + dx, node.y - 1, node.z + dz)
                        || this.isFenceAt(node.x + dx, node.y, node.z + dz)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isFenceAt(int x, int y, int z) {
        return this.cache.fences.at(x, y, z, (bx, by, bz) ->
                FenceJump.IN_WORLD.isFence(this.currentContext.level(), this.readCell.set(bx, by, bz)));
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
        int highest = this.from.y + 1 + StepRule.riseCells(this.stepUp);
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
            if (this.water.canSwimAt(x, row + up, z) && !this.isVehicleAtSwim(x, row + up, z)
                    && (isTight || this.water.isWayFree(this.from.x, fromFeet, this.from.z, x, row + up, z))) {
                return this.swimNodeAt(x, row + up, z);
            }
        }
        return null;
    }

    private boolean isVehicleAtSwim(int x, int row, int z) {
        return this.vehicles.closesSwim(this.middle(x), this.water.swimFeet(x, row, z), this.middle(z));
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
            return StepRule.allowed(this.feetAt(x, y, z) - this.fromFeet, this.stepUp)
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
        int riseCells = jumpSize > 0 ? StepRule.riseCells(this.stepUp) : jumpSize;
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
        return rise <= EPSILON || (StepRule.allowed(rise, this.stepUp) && this.isStepFree(node, feet)
                && !this.isStepOntoFence(node) && this.hasRoomToRise(rise)
                && !this.vehicles.refusesStepOnto(this.middle(node.x), node.y, this.middle(node.z), feet));
    }

    /**
     * Whether the body has room to go up by a step at the place that it leaves: the game lifts the whole body before
     * it moves it to the side. Vanilla looks one block above that place, so a step of one block needs no other look.
     */
    private boolean hasRoomToRise(double rise) {
        if (rise <= VANILLA_ROOM_ABOVE + EPSILON) {
            return true;
        }
        return this.cache.hasRoom(
                this.from.asBlockPos().asLong(), this.fromFeet, rise, () -> this.readRoomToRise(rise));
    }

    private boolean readRoomToRise(double rise) {
        double half = this.mob.getBbWidth() / 2.0;
        double middleX = ProbeGrid.nodeCentre(this.from.x, this.mob.getBbWidth());
        double middleZ = ProbeGrid.nodeCentre(this.from.z, this.mob.getBbWidth());
        double headRoom = this.probe == null ? this.mob.getBbHeight() : this.probe.height();
        double box = Math.min(this.mob.getBbHeight(), headRoom);
        double head = BodyRoom.topOver(this.fromFeet, box, headRoom);
        double lifted = BodyRoom.topOver(this.fromFeet + rise, box, headRoom);
        AABB above = new AABB(middleX - half, head, middleZ - half, middleX + half, lifted, middleZ + half);
        return BlockReads.isFreeFor(
                this.currentContext.level(), this.mob, above.deflate(EPSILON), this.readAsAir, this.filter);
    }

    /**
     * Whether a step up goes onto a fence that stands one block lower than the feet, so that half a block of it is in
     * the way (D387). An animal that jumps goes onto a fence, or over it, by a jump only. A full block on such a fence
     * hides it, and the step goes onto that block.
     */
    private boolean isStepOntoFence(Node node) {
        int row = Mth.floor(this.fromFeet + EPSILON) - 1;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                double top = this.cache.openFences.at(node.x + dx, row, node.z + dz, this::readOpenFence);
                if (top > this.fromFeet + EPSILON) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isFullBlock(BlockGetter level, BlockPos pos) {
        return BlockReads.isFullBlock(level, pos, level.getBlockState(pos), this.filter);
    }

    /**
     * Whether no block between the old and the new height of the feet stops a step up (D387):
     * {@link BlockReads#stopsStep}.
     */
    private boolean isStepFree(Node node, double feet) {
        for (int y = Mth.floor(this.fromFeet + EPSILON); y < Mth.ceil(feet - EPSILON); y++) {
            for (int dx = 0; dx < this.entityWidth; dx++) {
                for (int dz = 0; dz < this.entityDepth; dz++) {
                    if (this.cache.stepStoppers.at(node.x + dx, y, node.z + dz, this::readStepStopper)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * The height at which the feet stand at a node: the highest floor under the footprint. Vanilla's floor level is
     * the top of the block under the first column. A carpet and thin snow lie in the cell of the node itself, so
     * they count here too.
     */
    private double feetAt(int x, int y, int z) {
        return this.cache.feet.at(x, y, z, this::readFeet);
    }

    private double readFeet(int x, int y, int z) {
        double feet = Double.NEGATIVE_INFINITY;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                double layer = this.cache.layers.at(x + dx, y, z + dz, this::readLayer)
                        ? this.layerTop(this.cell.set(x + dx, y, z + dz), dx, dz) : 0;
                feet = Math.max(feet,
                        layer > 0 ? y + layer : this.blockFloor(this.cell.set(x + dx, y, z + dz)));
            }
        }
        double onVehicle = this.vehicles.floorAt(this.middle(x), y, this.middle(z));
        return Double.isNaN(onVehicle) ? feet : Math.max(feet, onVehicle);
    }

    /** Vanilla's floor of a node, also on a vehicle. */
    @Override
    protected double getFloorLevel(BlockPos pos) {
        double onVehicle = this.vehicles.floorAt(this.middle(pos.getX()), pos.getY(), this.middle(pos.getZ()));
        return Double.isNaN(onVehicle) ? this.blockFloor(pos) : Math.max(this.blockFloor(pos), onVehicle);
    }

    /**
     * Vanilla's floor of a place, the top of the block below it, but a block that the animal goes through is no
     * floor. Vanilla's method takes the shape of the block with no question about the animal.
     */
    private double blockFloor(BlockPos pos) {
        BlockGetter level = this.currentContext.level();
        if ((this.canFloat() || this.isAmphibious()) && level.getFluidState(pos).is(FluidTags.WATER)) {
            return super.getFloorLevel(pos);
        }
        int row = pos.getY() - 1;
        double top = this.floorAt(pos.getX(), row, pos.getZ());
        return Double.isNaN(top) ? row : top;
    }

    /** The ground in one cell, or NaN. */
    private double floorAt(int x, int y, int z) {
        return this.cache.floors.at(x, y, z, this::readFloor);
    }

    /**
     * Whether something lies in a cell that can carry the body. A door panel and a fence are beside or in front of
     * the body, not under it. A lily pad that the body breaks and leaves that it goes through are nothing.
     */
    private boolean readLayer(int x, int y, int z) {
        BlockGetter level = this.currentContext.level();
        BlockPos pos = this.readCell.set(x, y, z);
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !(state.getBlock() instanceof DoorBlock)
                && !BlockReads.shape(level, pos, state, this.filter).isEmpty()
                && !isFenceLike(level, pos) && !this.water.isBrokenCover(pos);
    }

    /**
     * The top of what lies under the body in one cell of the node's own row, 0 for nothing. Only for a cell in which
     * something lies ({@link #readLayer}).
     */
    private double layerTop(BlockPos cell, int dx, int dz) {
        BlockGetter level = this.currentContext.level();
        VoxelShape shape = BlockReads.shape(level, cell, level.getBlockState(cell), this.filter);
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
    private boolean isOverStep(int x, int y, int z) {
        if (this.step <= RIM_STEP) {
            return false;
        }
        double lowest = this.feetAt(x, y, z) - this.step;
        for (int dx = 0; dx < this.entityWidth; dx++) {
            for (int dz = 0; dz < this.entityDepth; dz++) {
                if (!this.isStepBelow(x + dx, y, z + dz, lowest)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the first collision shape from a cell down has its top at {@code lowest} or higher. */
    private boolean isStepBelow(int x, int y, int z, double lowest) {
        for (int row = y; row + 1 >= lowest - EPSILON; row--) {
            double top = this.floorAt(x, row, z);
            if (!Double.isNaN(top)) {
                return top >= lowest - EPSILON;
            }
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

    private boolean isFenceOrWire(BlockState state) {
        return state.is(this.lowPost) || state.is(this.highPost) || state.is(this.wire);
    }
}
