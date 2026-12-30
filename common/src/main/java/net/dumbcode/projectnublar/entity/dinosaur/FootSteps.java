package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs;
import net.minecraft.SharedConstants;
import org.jetbrains.annotations.Nullable;

/**
 * The steps of one animal on the server (F2.2, rule 6): each foot that lands makes one sound, and
 * the clients hear where the step is. The step goes on only by the way that the animal walks by
 * itself ({@link DinoMoveControl#ownMove}), so no push, jump, fall, swim or teleport moves it.
 *
 * <p>The clients work the step out by themselves from the way of the body ({@link GaitMix.Phase}).
 * They get the state of this one ({@link Dinosaur#STEP_STATE}) only when they cannot know it: when
 * a walk begins, ends or turns round, after a push or a teleport, and when a player begins to see
 * the animal.
 */
final class FootSteps {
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

    private final Dinosaur animal;
    private final GaitNumbers numbers = new GaitNumbers();
    private final GaitMix.Phase phase = new GaitMix.Phase();

    /** The landing phase of each leg, in the order of {@link WalkLegs.Leg}. */
    private final double[] landsAt;

    /** What the clients know: whether the animal walks, and whether backward. */
    private boolean toldWalk;

    private boolean toldBack;

    /** The ticks until the clients hear the state again, 0 for no reason to. */
    private int ticksToTell;

    FootSteps(Dinosaur animal) {
        this.animal = animal;
        this.landsAt = landingPhases(animal.walkLegs());
    }

    private static double[] landingPhases(@Nullable WalkLegs legs) {
        if (legs == null) {
            return new double[0];
        }
        double[] phases = new double[legs.steps().size()];
        legs.steps().forEach((leg, step) -> phases[leg.ordinal()] = step.lands());
        return phases;
    }

    /** Once per server tick, after the animal moved. */
    void tick() {
        double way = this.ownWay();
        this.phase.tick(
                way,
                Math.abs(way) * SharedConstants.TICKS_PER_SECOND,
                this.numbers.of(this.animal));
        if (this.animal.hasLegsOutOfStep()) {
            this.phase.dropPoint();
        }
        for (int leg = 0; leg < this.landsAt.length; leg++) {
            for (int foot = this.phase.landings(leg, this.landsAt[leg]); foot > 0; foot--) {
                // The block whose step sound vanilla plays.
                this.animal.playFootfall(
                        this.animal.level().getBlockState(this.animal.getOnPosLegacy()));
            }
        }
        this.tellClients(way);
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
        if (isWalk != this.toldWalk || isWalk && (isDue || isBack != this.toldBack)) {
            this.animal.getEntityData().set(Dinosaur.STEP_STATE, this.phase.state());
            this.toldWalk = isWalk;
            this.toldBack = isBack;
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
