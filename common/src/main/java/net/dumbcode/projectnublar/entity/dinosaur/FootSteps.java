package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.minecraft.SharedConstants;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The steps of one animal on the server (F2.2, rule 6): each foot that lands makes one sound, and
 * the clients hear where the step is. The step goes on only by the way that the animal walks by
 * itself ({@link DinoMoveControl#ownMove}), so no push, jump, fall, swim or teleport moves it.
 *
 * <p>The clients work the step out by themselves from the way of the body ({@link GaitMix.Phase}).
 * They get the state of this one ({@link Dinosaur#STEP_STATE}) only when they cannot know it: when
 * a walk begins, ends or turns round, after a push or a teleport, and when a player begins to see
 * the animal.
 *
 * <p>A species that walks on four legs and on two ({@link GaitNumbers#hasTwoGaits}) has another way
 * per step and other feet that land on each. So the server decides how it goes, and the clients
 * hear it with the step.
 */
final class FootSteps {
    /**
     * The mod's logger, by its name: a read of {@code Constants.LOG} would close a new package
     * cycle.
     */
    private static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

    /**
     * A body that goes farther or less far than its own way by this much in a tick is pushed, in
     * blocks: vanilla takes less for no motion.
     */
    private static final double LEAST_PUSH = 0.003;

    /**
     * A push is over after this many ticks with none (a guess). In a crowd one follows the other,
     * and the clients hear of the last one.
     */
    private static final int TICKS_AFTER_PUSH = 3;

    /** The chance of a calm walk on two legs (D1238, start value for the playtest). */
    private static final double UPRIGHT_WALK_CHANCE = 0.25;

    /** How much room over its movement box it needs for one, as a share of its height. */
    private static final double ROOM_ABOVE = 0.41;

    /**
     * An animal with two gaits runs from this speed modifier on, against that of its fastest
     * stroll: the margin that a run had before F2.2.
     */
    private static final double RUN_MARGIN = 1.05;

    /**
     * The limit as a share of the run speed (a guess), for an animal whose fastest stroll is as
     * fast as its run: no speed lies between them, and the animal still runs on two legs.
     */
    private static final double EQUAL_RUN_SHARE = 0.97;

    /** The models with {@link #warnOfMissingShifts}, one line in the log for each. */
    private static final Set<String> WARNED_MODELS = ConcurrentHashMap.newKeySet();

    private final Dinosaur animal;
    private final GaitNumbers numbers = new GaitNumbers();
    private final GaitMix.Phase phase = new GaitMix.Phase();

    /** Whether an animal with two gaits goes on two legs in its last walk, the one of now too. */
    private boolean isOnTwoLegs;

    /** Whether its next calm walk is on two legs, where there is room. */
    private boolean isNextOnTwoLegs;

    /** What the clients know: whether the animal walks, and whether backward. */
    private boolean toldWalk;

    private boolean toldBack;

    private boolean toldTwoLegs;

    /** The ticks until the clients hear the state again, 0 for no reason to. */
    private int ticksToTell;

    FootSteps(Dinosaur animal) {
        this.animal = animal;
    }

    /** Once per server tick, after the animal moved. */
    void tick() {
        double way = this.ownWay();
        boolean walked = this.phase.isWalking();
        this.chooseLegs(way, walked);
        GaitMix.Numbers gait = this.numbers.of(this.animal, this.isOnTwoLegs);
        this.phase.tick(way, Math.abs(way) * SharedConstants.TICKS_PER_SECOND, gait);
        if (walked && !this.phase.isWalking() && this.numbers.hasTwoGaits(this.animal)) {
            this.isNextOnTwoLegs = this.animal.getRandom().nextDouble() < UPRIGHT_WALK_CHANCE;
        }
        // From two legs it comes down on four when it stops, and stands in no step then.
        if (this.isOnTwoLegs || this.animal.hasLegsOutOfStep()) {
            this.phase.dropPoint();
        }
        double[] landsAt = this.numbers.landings(this.animal, this.isOnTwoLegs);
        if (landsAt.length > gait.legShifts().length) {
            this.warnOfMissingShifts();
        }
        for (int leg = 0; leg < landsAt.length; leg++) {
            for (int foot = this.phase.landings(leg, landsAt[leg]); foot > 0; foot--) {
                // The block whose step sound vanilla plays.
                this.animal.playFootfall(
                        this.animal.level().getBlockState(this.animal.getOnPosLegacy()));
            }
        }
        this.tellClients(way);
    }

    /**
     * The species file gives two leg shifts to a model that walks on four legs. The check of the
     * file does not know the legs of the model. The front legs step with a shift of 0.
     */
    private void warnOfMissingShifts() {
        String model = this.animal.drawnModel().getPath();
        if (WARNED_MODELS.add(model)) {
            LOG.warn(
                    "The model {} walks on four legs, but the leg_shifts of its gait in the species"
                            + " file of {} have no front_left and no front_right. Both count as 0.",
                    model,
                    EntityType.getKey(this.animal.getType()));
        }
    }

    /**
     * Decides on how many legs an animal with two gaits goes (D1238): it runs on two, and a walk
     * that comes out of a run stays on two. It backs on four. Any other walk is on two by chance,
     * and only where there is room for it.
     *
     * @param way the own way of this tick, in blocks
     * @param walked whether it walked in the last tick
     */
    private void chooseLegs(double way, boolean walked) {
        if (way == 0 || !this.numbers.hasTwoGaits(this.animal)) {
            return;
        }
        if (way < 0) {
            this.isOnTwoLegs = false;
        } else if (way > this.leastRunBlocksPerTick()) {
            this.isOnTwoLegs = true;
        } else if (!walked) {
            this.isOnTwoLegs = this.isNextOnTwoLegs && this.hasRoomOnTwoLegs();
        }
    }

    private double leastRunBlocksPerTick() {
        return leastRunBlocksPerTick(
                this.animal.fastestStrollModifier(),
                this.animal.runModifier(),
                this.animal.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /**
     * Returns the speed above which an animal with two gaits runs, in blocks per tick: that of its
     * fastest stroll with {@link #RUN_MARGIN}, but no more than the middle between that stroll and
     * its run. So it is always below the run, and above each stroll that is slower than the run.
     *
     * @param strollModifier the speed modifier of its fastest stroll
     * @param runModifier the speed modifier of its run
     * @param attribute its movement speed attribute
     */
    static double leastRunBlocksPerTick(
            double strollModifier, double runModifier, double attribute) {
        double run = GroundSpeed.groundSpeed(runModifier, attribute);
        if (strollModifier >= runModifier) {
            return EQUAL_RUN_SHARE * run;
        }
        double middle = (GroundSpeed.groundSpeed(strollModifier, attribute) + run) / 2;
        return Math.min(GroundSpeed.groundSpeed(RUN_MARGIN * strollModifier, attribute), middle);
    }

    /** Whether nothing is over the animal that its head would go into on two legs. */
    private boolean hasRoomOnTwoLegs() {
        AABB box = this.animal.getBoundingBox();
        double above = ROOM_ABOVE * box.getYsize();
        return this.animal.level().noCollision(this.animal, box.expandTowards(0, above, 0));
    }

    /** The clients hear the state again in the next tick, when the animal walks then. */
    void tellAgain() {
        this.ticksToTell = 1;
    }

    /** An animal that is dead or has no AI has no control tick, so its last way is an old one. */
    private double ownWay() {
        boolean walks =
                !this.animal.isDeadOrDying()
                        && !this.animal.isNoAi()
                        && this.animal.waterMode() != Mode.SWIM;
        return walks ? this.animal.ownMoveControl().ownMove() : 0;
    }

    private void tellClients(double way) {
        boolean isWalk = this.phase.isWalking();
        boolean isBack = way == 0 ? this.toldBack : way < 0;
        boolean isDue = this.ticksToTell > 0 && --this.ticksToTell == 0;
        boolean isOther = isBack != this.toldBack || this.isOnTwoLegs != this.toldTwoLegs;
        if (isWalk != this.toldWalk || isWalk && (isDue || isOther)) {
            int legs = this.isOnTwoLegs ? GaitMix.ON_TWO_LEGS : 0;
            this.animal.getEntityData().set(Dinosaur.STEP_STATE, this.phase.state() | legs);
            this.toldWalk = isWalk;
            this.toldBack = isBack;
            this.toldTwoLegs = this.isOnTwoLegs;
            this.ticksToTell = 0;
        }
        if (this.isPushed(way)) {
            this.ticksToTell = TICKS_AFTER_PUSH;
        }
    }

    /** Whether the body went another way along its heading than its own, as a client sees it. */
    private boolean isPushed(double way) {
        double facing = Math.toRadians(this.animal.yBodyRot);
        double x = this.animal.getX() - this.animal.xo;
        double z = this.animal.getZ() - this.animal.zo;
        double ahead = z * Math.cos(facing) - x * Math.sin(facing);
        return Math.abs(ahead - way) >= LEAST_PUSH;
    }
}
