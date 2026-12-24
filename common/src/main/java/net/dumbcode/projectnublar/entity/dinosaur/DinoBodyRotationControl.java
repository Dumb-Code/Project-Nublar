package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnEasing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import org.jspecify.annotations.Nullable;

/**
 * Eases the body toward the yaw that vanilla chooses on both sides (P12b). Normally the head stays
 * within {@link Mob#getMaxHeadYRot} of the eased body. After missed client ticks, the head keeps
 * the direction from the server while the body catches up. The server can leave that direction
 * unchanged until the animal walks again.
 */
public class DinoBodyRotationControl extends BodyRotationControl {

    /** The body has at most this many client ticks to catch up after a gap. */
    private static final int RECOVERY_TICKS = 20;

    private static @Nullable BiConsumer<Dinosaur, DinoBodyRotationControl> clientTickObserver;

    private final Dinosaur dinosaur;
    private final Turn turn;

    /** Controls the body and head of one dinosaur on its game thread. */
    public DinoBodyRotationControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
        this.turn = new Turn(dinosaur.tickCount);
    }

    @Override
    public void clientTick() {
        float before = this.dinosaur.yBodyRot;
        boolean client = this.dinosaur.level().isClientSide();
        if (client) {
            this.turn.readHead(this.dinosaur.yHeadRot, this.dinosaur.clientHeadTarget(),
                    this.dinosaur.clientHeadSteps());
        }
        this.turn.beginTick(this.dinosaur.tickCount, this.dinosaur.level().getGameTime(), client);
        super.clientTick();
        this.turn.finishTick(before, this.dinosaur.yBodyRot, this.dinosaur.yHeadRot,
                this.dinosaur.maxTurnDegrees(), this.dinosaur.getMaxHeadYRot());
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

        void finishTick(float before, float vanillaBody, float vanillaHead, double maxTurn,
                int headLimit) {
            float wanted = ticksLeft > 0 ? serverHead : vanillaBody;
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
