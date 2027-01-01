package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior.Status;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import org.junit.jupiter.api.Test;

/** Checks when a delayed act happens on a brain that does not run in every tick. */
class DelayedOnceTest {
    /** The game time of the first start. */
    private static final long START = 1_000;

    private static final int DELAY = 20;

    /** Longer than each delay, with some to spare. */
    private static final int WATCH_TICKS = 100;

    private static final int[] STRIDES = {2, 3, 7, 20};

    @Test
    void aBrainOnEvery2nd3rd7thAnd20thTickActsExactlyOnce() {
        for (int stride : STRIDES) {
            CountedAct act = new CountedAct(DELAY);
            act.startAt(START);
            for (int tick = stride; tick <= WATCH_TICKS; tick += stride) {
                act.brainTickAt(START + tick);
                int expected = tick < DELAY ? 0 : 1;
                assertEquals(expected, act.acts, "stride " + stride + ", tick " + tick);
            }
            assertEquals(Status.STOPPED, act.getStatus(), "stride " + stride);
        }
    }

    /** The first of them is the tick of the start, as in a brain. */
    @Test
    void aBrainOn101TicksInARowActsExactlyOnce() {
        CountedAct act = new CountedAct(DELAY);
        act.startAt(START);
        for (int tick = 0; tick <= WATCH_TICKS; tick++) {
            act.brainTickAt(START + tick);
            assertEquals(tick < DELAY ? 0 : 1, act.acts, "tick " + tick);
        }
    }

    @Test
    void aStopBeforeTheTimeActsNever() {
        for (int stride : STRIDES) {
            CountedAct cut = new CountedAct(DELAY);
            CountedAct whole = new CountedAct(DELAY);
            cut.startAt(START);
            whole.startAt(START);
            for (int tick = stride; tick <= WATCH_TICKS; tick += stride) {
                if (tick >= DELAY && cut.getStatus() == Status.RUNNING) {
                    cut.doStop(null, null, START + DELAY - 1);
                }
                cut.brainTickAt(START + tick);
                whole.brainTickAt(START + tick);
            }
            assertEquals(0, cut.acts, "a cut act, stride " + stride);
            assertEquals(1, whole.acts, "the act that nothing cuts, stride " + stride);
        }
    }

    @Test
    void aSecondStartActsAgainOnce() {
        CountedAct act = new CountedAct(DELAY);
        for (int run = 1; run <= 2; run++) {
            long start = START + run * 2L * WATCH_TICKS;
            act.startAt(start);
            assertEquals(run - 1, act.acts, "at start " + run);
            for (int tick = 7; tick <= WATCH_TICKS; tick += 7) {
                act.brainTickAt(start + tick);
            }
            assertEquals(run, act.acts, "after run " + run);
        }
    }

    @Test
    void aDelayOfZeroActsOnceAndNotAgainInTheFirstTick() {
        CountedAct act = new CountedAct(0);
        act.startAt(START);
        act.brainTickAt(START);
        assertEquals(1, act.acts);
        act.brainTickAt(START + 1);
        assertEquals(1, act.acts);
    }

    /** Counts its acts. It needs no animal: the test gives the time. */
    private static final class CountedAct extends DelayedOnce<LivingEntity> {
        private int acts;

        CountedAct(int delayTicks) {
            super(delayTicks);
        }

        void startAt(long gameTime) {
            assertTrue(this.tryStart(null, null, gameTime), "it does not start");
        }

        /** One tick of a brain, which ticks only what runs. */
        void brainTickAt(long gameTime) {
            if (this.getStatus() == Status.RUNNING) {
                this.tickOrStop(null, null, gameTime);
            }
        }

        @Override
        protected void actOnce(LivingEntity entity) {
            this.acts++;
        }

        @Override
        public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
            return Set.of();
        }

        @Override
        public boolean hasRequiredMemories(LivingEntity entity) {
            return true;
        }
    }
}
