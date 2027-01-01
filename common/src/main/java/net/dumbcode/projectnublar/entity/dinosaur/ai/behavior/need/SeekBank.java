package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A tired swimmer goes to the nearest bank before anything else (F2.1, D755). This behaviour only
 * chooses the bank and holds the walk target on it. The walk is that of every walk target, and the
 * move control does the climb.
 *
 * <p>{@link ClimbOutOfWater} brings out an animal that has nothing else to do. This behaviour takes
 * its way over when it has one, and asks the same search for the nearest dry ledge ({@link
 * LedgeSwimmer#findPathToLedge}). Only with no ledge in reach it looks farther ({@link
 * SwimEffort#findBanks}). {@link ClimbOutOfWater} has the animal again when this behaviour gave up.
 *
 * <p>It ends when the animal is out of the deep water, when it hunts or fights, and when there is
 * no bank or the animal gets no nearer to it. In the last two cases the next search waits, so the
 * animal can go to its food or water.
 *
 * <p>Cost: a search is at most 9 path searches and 8 x ceil(radius / 2) block columns, and at most
 * {@value #MAX_SEARCHES_PER_TICK} of them begin in one tick on the whole server. After a path that
 * failed, and after a path search that was refused, the search goes on in the next tick ({@link
 * #search}).
 *
 * @param <E> the animal
 */
public class SeekBank<E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** The ticks between two looks at one animal, spread over the animals by their entity id. */
    private static final int CHECK_TICKS = 20;

    /** Three times what 100 tired swimmers need. Five took up to 55 ms of one tick. */
    private static final int MAX_SEARCHES_PER_TICK = 2;

    /** The most path searches for places that are no ledge in reach. */
    private static final int MAX_BANK_PATHS = 3;

    /**
     * One path search sees some 13 blocks of open water. A path that ends this far away, in blocks,
     * ended for that and not at a wall, so its goal is still a good one.
     */
    private static final double PART_WAY_BLOCKS = 12;

    /** A place this near to one with no way to it has none either, in blocks (start value). */
    private static final int SAME_BANK_BLOCKS = 4;

    /** An animal that is less than a block farther after this time does not get to its bank. */
    private static final int STUCK_TICKS = 200;

    private static final double STUCK_BLOCKS = 1;

    /** The longest run, also for a swimmer that something pushes to and fro (start value). */
    private static final int RUN_TICKS = 2_400;

    /** The tick of the last search on this server, and how many searches began in it. */
    private static long searchTick;

    private static int searchesInTick;

    private final Owner owner;

    /**
     * The places with no way to them. Empty again when the animal got out, or when all have none.
     */
    private final Set<BlockPos> closedBanks = new HashSet<>();

    /** The way to the bank, {@code null} for none. */
    private @Nullable Path way;

    /** Whether the animal went on the way already. */
    private boolean isWayUsed;

    /**
     * Whether the search goes on in the next tick. Until it ends the animal keeps the walk target
     * that it has.
     */
    private boolean isSearching;

    /**
     * The banks that the search still looks at; {@code null} while it looks for a ledge, or while
     * no search goes on.
     */
    private @Nullable Set<BlockPos> openBanks;

    /** When it searched last. A behaviour starts and ticks for the first time in one game tick. */
    private long searchTime;

    /** How many paths to these banks it asked for. */
    private int bankPaths;

    /** The last walk target that this behaviour set, {@code null} before the first. */
    private @Nullable WalkTarget walk;

    private long nextWalkTime;

    /** Where the animal was when this behaviour last looked whether it gets on. */
    private Vec3 lastPlace = Vec3.ZERO;

    private long lastPlaceTime;

    /**
     * Creates the behaviour of one animal.
     *
     * @param owner whose the walk to the bank is
     */
    public SeekBank(Owner owner) {
        this.owner = owner;
        this.runFor(RUN_TICKS);
        this.cooldownFor(animal -> stillNeedsBank(animal) ? SwimEffort.bankRetryTicks() : 0);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return Set.of();
    }

    /** The search counts last: when it may begin, it begins. */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        boolean isCheckTick = (level.getGameTime() + animal.getId()) % CHECK_TICKS == 0;
        return isCheckTick && SwimEffort.needsBank(animal) && countSearch(animal);
    }

    @Override
    protected void start(E animal) {
        this.owner.begin();
        animal.setWaterTired(true);
        animal.setSeeksBank(true);
        long now = animal.level().getGameTime();
        this.notePlace(animal, now);
        this.way = wayOfClimbOut(animal);
        this.isWayUsed = false;
        if (this.way == null) {
            this.search(animal);
        }
        if (this.way != null) {
            this.endOldWalk(animal, now);
        }
    }

    /** The walk of before ends in this tick. The next one begins after it. */
    private void endOldWalk(E animal, long now) {
        BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        this.nextWalkTime = now + 1;
    }

    @Override
    protected boolean shouldKeepRunning(E animal) {
        return (this.way != null || this.isSearching) && stillNeedsBank(animal);
    }

    /** A walk ends after some blocks of water. The animal then looks again, from where it is. */
    @Override
    protected void tick(E animal) {
        long now = animal.level().getGameTime();
        if (this.isStuck(animal, now)) {
            if (this.way != null) {
                this.closedBanks.add(this.way.getTarget());
                animal.ownMoveControl().endOrderWithNoWay();
            }
            this.endSearch();
            this.way = null;
            return;
        }
        // While it climbs out it needs no walk: when the walk ends in these ticks, a search from
        // the air finds no way, and the animal gives up.
        if (animal.isClimbingOut()) {
            return;
        }
        if (this.isSearching) {
            if (now == this.searchTime) {
                return;
            }
            this.search(animal);
            if (this.way != null) {
                this.endOldWalk(animal, now);
            }
            return;
        }
        // An animal does not walk while it drinks.
        if (now < this.nextWalkTime || animal.isDrinking() || this.holdsWalk(animal)) {
            return;
        }
        this.nextWalkTime = now + CHECK_TICKS;
        if (this.isWayUsed) {
            if (!countSearch(animal)) {
                return;
            }
            this.search(animal);
        }
        if (this.way != null) {
            this.isWayUsed = true;
            float speed = animal.paceModifier(Dinosaur.STROLL);
            this.walk = new WalkTarget(this.way.getTarget(), speed, 0);
            animal.getNavigation().moveTo(this.way, speed);
            animal.setWalk(this.owner, this.walk);
        }
    }

    /** Out of the water the walk goes on, so that the animal does not stop on the edge. */
    @Override
    protected void stop(E animal) {
        if (!SwimEffort.swims(animal)) {
            this.closedBanks.clear();
        } else {
            animal.endWalk(this.owner);
        }
        animal.setSeeksBank(false);
        this.endSearch();
        this.way = null;
        this.walk = null;
    }

    private static boolean stillNeedsBank(Dinosaur animal) {
        return SwimEffort.swims(animal) && !SwimEffort.isBusy(animal);
    }

    // The search.

    /** Counts a search that begins now, or returns {@code false} when this tick has no more. */
    private static boolean countSearch(Dinosaur animal) {
        long now = animal.level().getGameTime();
        if (now != searchTick) {
            searchTick = now;
            searchesInTick = 0;
        }
        if (searchesInTick >= MAX_SEARCHES_PER_TICK) {
            return false;
        }
        searchesInTick++;
        return true;
    }

    /**
     * The way on which {@link ClimbOutOfWater} is now, {@code null} for none: its walk is the only
     * one with no walk target. A new search would take the ledge of a way that just began for one
     * that did not work.
     */
    private static @Nullable Path wayOfClimbOut(Dinosaur animal) {
        PathNavigation navigation = animal.getNavigation();
        return navigation.isInProgress()
                        && !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)
                ? navigation.getPath()
                : null;
    }

    /**
     * Looks for a way: first to the nearest dry ledge, then to one of the banks round the animal.
     * When a path search is refused, the search goes on in the next tick where it stopped. No bank
     * counts as closed for that.
     */
    private void search(E animal) {
        this.searchTime = animal.level().getGameTime();
        this.isSearching = false;
        this.isWayUsed = false;
        this.way = null;
        if (this.openBanks == null) {
            this.way = this.findWayToLedge(animal);
            if (this.way != null || this.isSearching) {
                return;
            }
            this.openBanks = this.findOpenBanks(animal);
            this.bankPaths = 0;
        }
        this.way = this.findWayToFarBank(animal);
        if (!this.isSearching) {
            this.openBanks = null;
        }
    }

    private void endSearch() {
        this.isSearching = false;
        this.openBanks = null;
    }

    private @Nullable Path findWayToLedge(E animal) {
        if (!(animal.getMoveControl() instanceof LedgeSwimmer swimmer)) {
            return null;
        }
        Path way = swimmer.findPathToLedge();
        this.isSearching = way == null && SearchControl.isRefused(animal);
        return way;
    }

    private Set<BlockPos> findOpenBanks(E animal) {
        Set<BlockPos> banks = new HashSet<>(SwimEffort.findBanks(animal));
        if (this.walk != null) {
            // From another place the rays can miss a small bank.
            banks.add(this.walk.getTarget().currentBlockPosition());
        }
        banks.removeIf(this::isClosed);
        return banks;
    }

    /**
     * Looks for the shortest way to one of the open banks. A bank with no way to it is not tried
     * again before the animal got out of the water, or before all banks have no way.
     */
    private @Nullable Path findWayToFarBank(E animal) {
        Set<BlockPos> banks = this.openBanks;
        while (this.bankPaths < MAX_BANK_PATHS && !banks.isEmpty()) {
            Path path = animal.getNavigation().createPath(banks, 0);
            if (path == null && SearchControl.isRefused(animal)) {
                this.isSearching = true;
                return null;
            }
            this.bankPaths++;
            // The navigation can give back the path in use, which goes to another place.
            if (path == null || !banks.remove(path.getTarget())) {
                return null;
            }
            if (leadsOut(path) || endsFarFrom(animal, path)) {
                return path;
            }
            this.closedBanks.add(path.getTarget());
            banks.removeIf(this::isClosed);
        }
        if (banks.isEmpty()) {
            this.closedBanks.clear();
        }
        return null;
    }

    private boolean isClosed(BlockPos bank) {
        for (BlockPos closed : this.closedBanks) {
            if (closed.distChessboard(bank) <= SAME_BANK_BLOCKS) {
                return true;
            }
        }
        return false;
    }

    /** A wide body can reach its goal from a place where it still swims. */
    private static boolean leadsOut(Path path) {
        Node end = path.getEndNode();
        return path.canReach() && end != null && end.type != PathType.WATER;
    }

    private static boolean endsFarFrom(Dinosaur animal, Path path) {
        Node end = path.getEndNode();
        return end != null
                && Math.hypot(end.x - animal.getX(), end.z - animal.getZ()) >= PART_WAY_BLOCKS;
    }

    // The walk.

    private boolean holdsWalk(E animal) {
        return this.walk != null
                && BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) == this.walk;
    }

    private void notePlace(E animal, long now) {
        this.lastPlace = animal.position();
        this.lastPlaceTime = now;
    }

    /** Its time begins again at the end of a way back: from there it comes past the same places. */
    private boolean isStuck(E animal, long now) {
        if (animal.ownMoveControl().ownMove() < 0) {
            this.notePlace(animal, now);
            return false;
        }
        if (now - this.lastPlaceTime < STUCK_TICKS) {
            return false;
        }
        boolean isStuck =
                animal.position().subtract(this.lastPlace).horizontalDistance() < STUCK_BLOCKS;
        this.notePlace(animal, now);
        return isStuck;
    }
}
