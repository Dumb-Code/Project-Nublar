package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.NewcomerLook;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnEasing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import org.jspecify.annotations.Nullable;

/**
 * Body yaw with easing (playtest 4 fix P12b, motion cause 3). Vanilla's body control copies the yaw into the
 * body yaw while the animal moves, so the drawn body followed every step of the yaw, and after a stop it
 * jumped to the yaw in one tick. This control lets vanilla choose the body yaw it wants (the yaw while
 * moving, toward the head while standing), then moves the body only part of the way there each tick
 * ({@link TurnEasing#bodyStep}, with the animal's own top turn on both sides). Vanilla clamps the head yaw to
 * {@link Mob#getMaxHeadYRot} of the body yaw it chose; the eased body lags that, so the head is clamped again
 * against the eased body (fix round 1), and the
 * drawn head never turns farther from the body than the limit. It runs on both sides, like vanilla's.
 * <p>
 * A turn on the spot (F2.2): vanilla takes the yaw into the body only while the body moves, so an animal that turned
 * where it stood was drawn in its old direction, and swung round when it walked off. From the first tick in which the
 * yaw turns, a standing body follows the yaw too, until it has caught up ({@link #followsYaw}, {@link #wantedYaw}). A
 * look turns the body with no change of the yaw, so that stays vanilla's.
 * <p>
 * A look at a newcomer of the herd (D732): an animal that may turn its body for it ({@link NewcomerLook#turnTo})
 * makes a turn on the spot to it, with stepping legs. Any other one that stands keeps its body where it is. The body
 * of an animal that is down never turns.
 * <p>
 * After missed client ticks (F1.14) the head keeps the direction from the server while the body catches up with it
 * ({@link Turn}), whatever the rules above say, also for an animal that lay down in that time: the client did not see
 * how it turned. The server can leave that direction unchanged until the animal walks again.
 */
public class DinoBodyRotationControl extends BodyRotationControl {

    /** A body this near to the yaw has caught up with it, in degrees. */
    private static final float CAUGHT_UP_DEGREES = 0.1F;

    /** The body has at most this many client ticks to catch up after a gap. */
    private static final int RECOVERY_TICKS = 20;

    private static @Nullable BiConsumer<Dinosaur, DinoBodyRotationControl> clientTickObserver;

    private final Dinosaur dinosaur;
    private final Turn turn;
    /** The body follows the yaw, also while it stands. */
    private boolean followsYaw;
    /** In the last tick the animal looked at a newcomer that did not turn its body. */
    private boolean heldBefore;

    /** Controls the body and head of one dinosaur on its game thread. */
    public DinoBodyRotationControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
        this.turn = new Turn(dinosaur.tickCount);
    }

    /** Returns whether an animal is down: it sits down, lies or gets up. Both sides. */
    public static boolean isDown(Dinosaur dinosaur) {
        return dinosaur.isSitting() || dinosaur.isResting() || dinosaur.isRising();
    }

    @Override
    public void clientTick() {
        // No client and no animal without AI looks at a newcomer.
        Dinosaur newcomer = this.dinosaur.isEffectiveAi() ? this.dinosaur.newcomerToLookAt() : null;
        boolean isHeld = newcomer != null && !NewcomerLook.turnTo(this.dinosaur, newcomer);
        // Vanilla's look control goes on for one tick after the look, and the body would follow the head.
        boolean isHeldByLook = isHeld || this.heldBefore;
        this.heldBefore = isHeld;
        float before = this.dinosaur.yBodyRot;
        boolean client = this.dinosaur.level().isClientSide();
        if (client) {
            this.turn.readHead(this.dinosaur.yHeadRot, this.dinosaur.clientHeadTarget(),
                    this.dinosaur.clientHeadSteps());
        }
        this.turn.beginTick(this.dinosaur.tickCount, this.dinosaur.level().getGameTime(), client);
        super.clientTick();
        float wanted = isDown(this.dinosaur) ? before : this.chooseYaw(before, isHeldByLook);
        this.turn.finishTick(before, wanted, this.dinosaur.yHeadRot, this.dinosaur.maxTurnDegrees(),
                this.dinosaur.getMaxHeadYRot());
        this.dinosaur.yBodyRot = this.turn.body;
        this.dinosaur.yHeadRot = this.turn.head;

        if (client && clientTickObserver != null) {
            clientTickObserver.accept(this.dinosaur, this);
        }
    }

    /**
     * Gives the client GameTest access to the control that {@link Mob} keeps private. Set and
     * clear the observer on the client thread. Pass {@code null} when the test ends.
     */
    public static void observeClientTicks(
            @Nullable BiConsumer<Dinosaur, DinoBodyRotationControl> observer) {
        clientTickObserver = observer;
    }

    /** Returns the last game time, or {@link Long#MIN_VALUE} before the first tick. */
    public long lastTickTime() {
        return this.turn.lastTickTime;
    }

    /** Returns how often this control started to recover from missed client ticks. */
    public int recoveriesStarted() {
        return this.turn.recoveriesStarted;
    }

    /**
     * The yaw that the body turns to, after vanilla has set the one that it wants.
     *
     * @param before       the yaw of the body before this tick
     * @param isHeldByLook the look of this tick does not turn a standing body
     */
    private float chooseYaw(float before, boolean isHeldByLook) {
        float vanilla = this.dinosaur.yBodyRot;
        float yaw = this.dinosaur.getYRot();
        this.followsYaw = followsYaw(this.followsYaw, Mth.degreesDifferenceAbs(this.dinosaur.yRotO, yaw),
                Mth.degreesDifferenceAbs(before, yaw));
        if (this.followsYaw) {
            return wantedYaw(before, vanilla, yaw, this.dinosaur.yRotO);
        }
        // Vanilla takes the yaw itself while the animal moves.
        return isHeldByLook && vanilla != yaw ? before : vanilla;
    }

    /**
     * Returns whether a body follows the yaw in this tick. It begins with a tick in which the yaw turns as in a step of
     * a turn ({@link Dinosaur#TURN_STEP_DEGREES}): a client gets the yaw of a standing animal rounded, and the
     * correction of that, 0.47 degrees per tick, is no turn.
     *
     * @param followed whether it followed in the last tick
     * @param yawTurn  how far the yaw turned in this tick, in degrees, 0 or more
     * @param gap      how far the body is from the yaw, in degrees, 0 or more
     */
    static boolean followsYaw(boolean followed, float yawTurn, float gap) {
        return yawTurn >= Dinosaur.TURN_STEP_DEGREES || followed && gap > CAUGHT_UP_DEGREES;
    }

    /**
     * Returns the yaw that a body which follows the yaw turns to. While the yaw comes nearer to a standing body, the
     * body waits for it: after a look the yaw of an animal lies behind its body, and a client sees it come back over
     * some ticks before the turn begins.
     *
     * @param body    the yaw of the body
     * @param vanilla the body yaw that vanilla wants: the yaw while the animal moves
     * @param yaw     the yaw
     * @param lastYaw the yaw one tick before
     */
    static float wantedYaw(float body, float vanilla, float yaw, float lastYaw) {
        boolean waits = vanilla != yaw
                && Mth.degreesDifferenceAbs(body, yaw) < Mth.degreesDifferenceAbs(body, lastYaw);
        return waits ? body : yaw;
    }

    /** The turn of one animal. Vanilla can change both angles before the turn ends. */
    static final class Turn {
        long lastTickTime = Long.MIN_VALUE;
        int recoveriesStarted;
        private int lastTickCount;
        private int ticksLeft;
        private float serverHead = Float.NaN;
        private boolean packetHeadKnown;
        float body;
        float head;

        Turn(int tickCount) {
            // Short ticks can start at spawn, before the first call to the control.
            lastTickCount = tickCount;
        }

        void readHead(float currentHead, float packetHead, int stepsLeft) {
            // Spawn sets the head directly and leaves the packet field at zero. A packet to
            // zero either has steps left or already brought the head to zero in a short tick.
            if (packetHeadKnown || stepsLeft > 0 || packetHead != 0
                    || Mth.wrapDegrees(currentHead) == 0) {
                serverHead = packetHead;
                packetHeadKnown = true;
            } else if (Float.isNaN(serverHead)) {
                serverHead = currentHead;
            }
        }

        void beginTick(int tickCount, long gameTime, boolean client) {
            // A time packet can change the level clock. Only the animal counts its short ticks.
            if (client && tickCount - lastTickCount > 1) {
                ticksLeft = RECOVERY_TICKS;
                recoveriesStarted++;
            }
            lastTickCount = tickCount;
            lastTickTime = gameTime;
        }

        void finishTick(float before, float wantedBody, float vanillaHead, double maxTurn,
                int headLimit) {
            float wanted = ticksLeft > 0 ? serverHead : wantedBody;
            body = before + TurnEasing.bodyStep(Mth.wrapDegrees(wanted - before), maxTurn);
            if (ticksLeft == 0) {
                head = Mth.rotateIfNecessary(vanillaHead, body, headLimit);
                return;
            }

            head = serverHead;
            ticksLeft--;
            if (Mth.degreesDifferenceAbs(body, serverHead) <= headLimit) {
                ticksLeft = 0;
            }
        }
    }
}
