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
    private final Turn turn = new Turn();

    /** Controls the body and head of one dinosaur on its game thread. */
    public DinoBodyRotationControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
    }

    @Override
    public void clientTick() {
        float before = this.dinosaur.yBodyRot;
        boolean client = this.dinosaur.level().isClientSide();
        this.turn.beginTick(this.dinosaur.level().getGameTime(), client, this.dinosaur.yHeadRot,
                client ? this.dinosaur.clientHeadTarget() : Float.NaN);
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

    /** The turn of one animal. Vanilla can change both angles between the two calls. */
    static final class Turn {
        long lastTickTime = Long.MIN_VALUE;
        int recoveriesStarted;
        private int ticksLeft;
        private float serverHead;
        float body;
        float head;

        void beginTick(long gameTime, boolean client, float currentHead, float packetHead) {
            if (client) {
                // Keep the target even if the ordinary clamp moves the head on the last step.
                if (!Float.isNaN(packetHead)) {
                    serverHead = packetHead;
                } else if (lastTickTime == Long.MIN_VALUE) {
                    serverHead = currentHead;
                }
                if (lastTickTime != Long.MIN_VALUE && gameTime - lastTickTime > 1) {
                    ticksLeft = RECOVERY_TICKS;
                    recoveriesStarted++;
                }
            }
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
