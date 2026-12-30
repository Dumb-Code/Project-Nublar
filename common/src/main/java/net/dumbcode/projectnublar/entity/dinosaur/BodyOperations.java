package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Objects;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BodyMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The move operations of one animal ({@link MoveOperation}): who owns the body, and the motion of
 * the tick. It also starts the kick that takes a swimmer on a path onto a ledge. A part of {@link
 * DinoMoveControl}, which keeps the order of the tick. The server thread only.
 */
final class BodyOperations {
    /** Ticks from a kick onto a ledge that was not possible to the next try (start value). */
    private static final int KICK_WAIT_TICKS = 10;

    private final Dinosaur dinosaur;
    private final DinoMoveControl control;

    /** The operation that owns the body ({@link #request}). */
    private MoveOperation moveOperation = MoveOperation.NONE;

    /** The move of the running operation, {@code null} with none. */
    private @Nullable BodyMove bodyMove;

    /** What the operation chose in this control tick, until {@link #takeOperationMotion}. */
    private @Nullable Vec3 operationMotion;

    /** The search for a way out of the water, with the ledges that did not work. */
    private final LedgeSearch ledgeSearch;

    /** Game time from which the next kick onto a ledge may be tried. */
    private long nextKickTime;

    BodyOperations(Dinosaur dinosaur, DinoMoveControl control) {
        this.dinosaur = dinosaur;
        this.control = control;
        this.ledgeSearch = new LedgeSearch(dinosaur);
    }

    /**
     * Asks for the body for some ticks (row B20b). While the operation runs, only its move moves
     * the body. A refused ask changes nothing: the caller takes its own way on.
     *
     * @param operation the operation, not {@code NONE}
     * @param move the move that starts; not used when the same operation runs already
     * @return {@code true} if the operation runs now. {@code false} if another one runs, or if it
     *     is not open to this animal: any operation for a passenger, the jump for an animal that
     *     does not jump ({@link JumpRules#riseBlocks(Dinosaur)}), the climb-out for one that does
     *     not swim
     */
    boolean request(MoveOperation operation, BodyMove move) {
        if (!isOpen(operation)) {
            return false;
        }
        if (this.moveOperation == MoveOperation.NONE) {
            this.bodyMove = Objects.requireNonNull(move, "move");
            this.moveOperation = operation;
        }
        return this.moveOperation == operation;
    }

    private boolean isOpen(MoveOperation operation) {
        if (this.dinosaur.isPassenger()) {
            return false;
        }
        return switch (operation) {
            case NONE -> false;
            case CLIMB_OUT -> this.control.swims();
            case JUMP -> JumpRules.riseBlocks(this.dinosaur) > 0;
        };
    }

    /** Ends an operation, if it is the one that runs. */
    void end(MoveOperation operation) {
        if (this.moveOperation == operation) {
            this.moveOperation = MoveOperation.NONE;
            this.bodyMove = null;
            this.operationMotion = null;
        }
    }

    /** Returns the operation that owns the body, {@code NONE} for none. */
    MoveOperation moveOperation() {
        return this.moveOperation;
    }

    /**
     * Asks the running operation for its motion of this control tick; no motion ends the operation.
     *
     * @return {@code true} if an operation ran, so this tick makes no other move
     */
    boolean chooseOperationMotion() {
        if (this.bodyMove == null) {
            return false;
        }
        this.operationMotion = this.bodyMove.motion(this.dinosaur);
        if (this.operationMotion == null) {
            end(this.moveOperation);
        }
        return true;
    }

    /**
     * Returns the motion that the running operation chose in this tick's control tick, {@code null}
     * for none, and forgets it: one motion moves the body once. {@code Dinosaur.travel} calls it.
     */
    @Nullable
    Vec3 takeOperationMotion() {
        Vec3 motion = this.operationMotion;
        this.operationMotion = null;
        return motion;
    }

    /**
     * Lets the running operation look at the body after {@code Dinosaur.travel} moved it, and ends
     * the operation if it is done.
     */
    void afterOperationMove() {
        if (this.bodyMove != null && !this.bodyMove.afterMove(this.dinosaur)) {
            end(this.moveOperation);
        }
    }

    /** Looks for the nearest dry ledge ({@link LedgeSwimmer#findPathToLedge}). */
    @Nullable
    Path findPathToLedge() {
        return this.ledgeSearch.findPath();
    }

    /**
     * Takes a swimmer whose path goes on over a ledge out of the water: vanilla steps up only from
     * the ground. It also takes it onto a shelf under water that is higher than its step. It starts
     * the kick when the ledge is in reach; a kick that is not possible is tried again after {@link
     * #KICK_WAIT_TICKS}. The path stays, and the walk goes on on the ledge.
     */
    void climbOnPath() {
        Path path = this.dinosaur.getNavigation().getPath();
        long now = this.dinosaur.level().getGameTime();
        if (path == null || path.isDone() || !this.control.swims() || now < this.nextKickTime) {
            return;
        }
        // It climbs straight on only: nothing turns it in the kick.
        Vec3 heading = Vec3.directionFromRotation(0, this.dinosaur.getYRot());
        Vec3 way = this.control.pose().speed() < 0 ? heading.reverse() : heading;
        BlockPos ledge = LedgeSearch.findLedgeAt(this.dinosaur, path, path.getNextNodeIndex());
        // The way of a wide body goes over the bank beside the places of its path. In a small pool
        // it has no room to come onto their line, so it climbs from its stand too.
        boolean isAtBank =
                (this.dinosaur.horizontalCollision || this.control.pose().speed() == 0)
                        && LedgeSearch.leadsOntoLedge(this.dinosaur, path);
        BlockPos ahead =
                ledge != null || isAtBank ? LedgeSearch.findLedgeToward(this.dinosaur, way) : null;
        if (ahead != null) {
            this.nextKickTime = now + KICK_WAIT_TICKS;
            Vec3 onItsWay = this.dinosaur.position().add(way);
            boolean hasStarted = ClimbOut.tryKick(this.dinosaur, ahead, onItsWay);
            // One that only stands before the bank has not tried its way out yet.
            if (hasStarted || ledge != null || this.dinosaur.horizontalCollision) {
                this.ledgeSearch.noteKick(path, hasStarted);
            }
        }
    }
}
