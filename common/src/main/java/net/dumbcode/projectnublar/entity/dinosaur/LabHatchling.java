package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Map;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The home of an animal that hatched from a placed egg (F2.1): it has no parent, so while it is
 * young and no adult of its species is near, it is <em>alone</em> ({@link Dinosaur#isAlone}). An
 * alone animal stays within {@value #HOME_BLOCKS} blocks of the place where it hatched, and looks
 * for food and water only there. One that something took out walks home; with no way there it tries
 * again after a while ({@link WayBack}).
 *
 * <p>The place, a block with its dimension, is in the animal's save ({@link NublarSaveContainer}),
 * and goes when the animal is more than half grown. After the hatch and after a load the animal
 * counts as alone until a check finds an adult. In another dimension the animal has no home: it is
 * not alone there, and the place stays in its save.
 *
 * <p>Cost: a growth pass of any animal has up to 3 map look-ups more. A young lab hatchling has one
 * entity query per {@value #CHECK_TICKS} ticks, so 100 of them have 2.5 per tick on average; all
 * 100 fall in one tick only when their ids are equal modulo {@value #CHECK_TICKS}. An alone one has
 * two compares of distances per tick in which it walks, and one for each feeder, water block or
 * food that its searches find. Each tick of any animal has one map look-up ({@link #noteWayHome}).
 *
 * <p>Game-thread only.
 */
public final class LabHatchling {
    /** The saved key of the place where the animal hatched. */
    private static final String HATCH_POS_KEY = "hatch_pos";

    /** How far an alone animal goes from its hatch place, as level distance (start value). */
    private static final int HOME_BLOCKS = 8;

    /**
     * The part of the {@link #HOME_BLOCKS} to which an alone animal does not walk: a body that
     * turns at the edge swings out a little (start value).
     */
    private static final double TURN_RESERVE_BLOCKS = 0.1;

    private static final double WALK_LIMIT_BLOCKS = HOME_BLOCKS - TURN_RESERVE_BLOCKS;

    /** From the middle of a feeder to the block beside it, where the animal stands to eat. */
    private static final int FEEDER_SIDE_BLOCKS = 1;

    /** How far from its body, along each axis, an adult ends that it is alone (start value). */
    private static final int ADULT_BLOCKS = 16;

    /** The ticks between two looks for an adult; a multiple of {@link GrowthCurve#PASS_TICKS}. */
    private static final int CHECK_TICKS = 40;

    private static final float WALK_SPEED = 1F;

    /**
     * The hatch place of each loaded lab hatchling, so that a walking one does not decode its save
     * in each tick. The save holds the real value. The keys are weak: an entry goes with its
     * animal.
     */
    private static final Map<Dinosaur, GlobalPos> HOMES = new WeakHashMap<>();

    /** The walk home of each lab hatchling that was outside its home. The keys are weak too. */
    private static final Map<Dinosaur, WayBack> WAYS_HOME = new WeakHashMap<>();

    private LabHatchling() {
        throw new AssertionError("No LabHatchling instances");
    }

    /**
     * Server: makes the place of an animal that hatches from a placed egg its home. The animal is
     * alone from now on. Call it when the animal stands at its place.
     *
     * @param baby the hatchling
     */
    public static void onHatch(Dinosaur baby) {
        GlobalPos home = GlobalPos.of(baby.level().dimension(), baby.blockPosition());
        baby.saveContainer().put(HATCH_POS_KEY, GlobalPos.CODEC, home);
        baby.setAlone(true);
    }

    /**
     * Server: looks whether a lab hatchling is still alone, and ends its bond to the hatch place
     * when it is no longer young. Does nothing for any other animal, and nothing for an animal that
     * is not in the world yet.
     *
     * @param animal the animal, at the end of its growth pass
     */
    public static void tick(Dinosaur animal) {
        // A growth pass also runs before the animal is in the world: it has no tick then.
        if (!(animal.level() instanceof ServerLevel level) || animal.tickCount == 0) {
            return;
        }
        GlobalPos home = HOMES.get(animal);
        boolean isFirstPass = home == null;
        if (isFirstPass) {
            home = animal.saveContainer().get(HATCH_POS_KEY, GlobalPos.CODEC).orElse(null);
            if (home == null) {
                return;
            }
            HOMES.put(animal, home);
        }

        if (!animal.isYoung()) {
            leaveHome(animal);
            return;
        }
        if (!home.dimension().equals(level.dimension())) {
            animal.setAlone(false);
            return;
        }
        if (isFirstPass) {
            // It keeps its adult until a check finds no adult.
            animal.setAlone(true);
        }
        // This pass runs before the AI step, and the last way home can have ended after that of the
        // tick before.
        noteWayHome(level, animal);
        if ((animal.tickCount + animal.getId()) % CHECK_TICKS == 0) {
            lookForAdult(level, animal, home);
        }
    }

    /**
     * Server: reads whether the last way home of a lab hatchling ended with "no way". Call it in
     * each tick before the brain, which can begin another walk: that one takes the answer away.
     */
    static void noteWayHome(ServerLevel level, Dinosaur animal) {
        WayBack wayHome = WAYS_HOME.get(animal);
        if (wayHome != null) {
            wayHome.note(animal, level.getGameTime());
        }
    }

    /**
     * Whether an animal must not walk to a point now: it is alone, the point is outside its home,
     * and the point is not nearer to the hatch place than the animal is. An animal that something
     * pushed out is not blocked while its walk ends inside its home: it gets home, or to food or
     * water there, also when the way first leads away.
     *
     * <p>Ask only for a move that the control makes in this tick: it keeps the point of its last
     * walk, and that old point must not stop a new path before the path's first step.
     *
     * @param animal the animal
     * @param x the x of the point that the move control wants in this tick
     * @param z the z of that point
     * @return whether the move must not happen
     */
    public static boolean blocksMove(Dinosaur animal, double x, double z) {
        if (mayGoTo(animal, x, z)) {
            return false;
        }
        double now = distanceSqr(HOMES.get(animal), animal.getX(), animal.getZ());
        boolean isOutside = now > HOME_BLOCKS * HOME_BLOCKS;
        return distanceSqr(HOMES.get(animal), x, z) >= now
                && !(isOutside && isWalkingInside(animal));
    }

    /**
     * Whether a place is one that this animal may choose as a goal: every place for an animal that
     * is not alone, and only a place inside its home for one that is. Each search for food or water
     * asks it, so that an alone animal finds what is inside its home and not what is nearer
     * outside.
     *
     * @param animal the animal
     * @param x the x of the middle of the place
     * @param z the z of the middle of the place
     * @return whether the animal may go there
     */
    public static boolean mayGoTo(Dinosaur animal, double x, double z) {
        if (!animal.isAlone()) {
            return true;
        }
        GlobalPos home = HOMES.get(animal);
        return home == null || distanceSqr(home, x, z) <= WALK_LIMIT_BLOCKS * WALK_LIMIT_BLOCKS;
    }

    /**
     * Whether the walk of an alone animal ends inside its home, or beside a feeder at the edge of
     * it: the side where the animal eats can lie one block farther out than the feeder.
     */
    private static boolean isWalkingInside(Dinosaur animal) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        if (walk == null) {
            return false;
        }
        BlockPos goal = walk.getTarget().currentBlockPosition();
        double limit = HOME_BLOCKS + FEEDER_SIDE_BLOCKS;
        return distanceSqr(HOMES.get(animal), goal.getX() + 0.5, goal.getZ() + 0.5)
                <= limit * limit;
    }

    private static void lookForAdult(ServerLevel level, Dinosaur animal, GlobalPos home) {
        boolean hasAdult =
                level.hasEntities(
                        EntityTypeTest.forClass(Dinosaur.class),
                        animal.bodyBoxInWorld().inflate(ADULT_BLOCKS),
                        other -> isAdultOfSpecies(other, animal));
        if (hasAdult) {
            animal.setAlone(false);
            return;
        }
        animal.setAlone(true);
        HerdYoung.forget(animal);
        if (distanceSqr(home, animal.getX(), animal.getZ()) > HOME_BLOCKS * HOME_BLOCKS
                && !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
            WayBack wayHome = WAYS_HOME.computeIfAbsent(animal, key -> new WayBack());
            if (!wayHome.isWaiting(level.getGameTime())) {
                wayHome.walk(animal, new WalkTarget(home.pos(), WALK_SPEED, 0));
            }
        }
    }

    private static boolean isAdultOfSpecies(Dinosaur other, Dinosaur animal) {
        return other.getType() == animal.getType() && other.isAlive() && other.isAdult();
    }

    private static void leaveHome(Dinosaur animal) {
        animal.saveContainer().put(HATCH_POS_KEY, GlobalPos.CODEC, null);
        HOMES.remove(animal);
        WAYS_HOME.remove(animal);
        animal.setAlone(false);
    }

    /** The level distance, squared, from the middle of the hatch block. */
    private static double distanceSqr(GlobalPos home, double x, double z) {
        return Mth.lengthSquared(x - (home.pos().getX() + 0.5), z - (home.pos().getZ() + 0.5));
    }
}
