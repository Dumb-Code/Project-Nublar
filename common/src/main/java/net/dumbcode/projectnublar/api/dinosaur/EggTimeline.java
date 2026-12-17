package net.dumbcode.projectnublar.api.dinosaur;

/** The placed egg's crack stage and rocking angle, measured in game ticks. Stateless. */
public final class EggTimeline {
    /** Number of equal stages before the hatch attempt. */
    public static final int STAGES = 3;

    private static final int FIRST_INTERVAL_TICKS = 80;
    private static final int ROCK_TICKS = 10;
    private static final int PERIOD_TICKS = 5;
    private static final float FIRST_AMPLITUDE = 4F;
    private static final float AMPLITUDE_STEP = 3F;

    private EggTimeline() {
        throw new AssertionError("No EggTimeline instances");
    }

    /** Returns stage zero before placement and holds the last stage through hatch retries. */
    public static int stage(long startGameTime, long hatchGameTime, long gameTime) {
        if (gameTime >= hatchGameTime) {
            return STAGES - 1;
        }
        long stageTicks = Math.max(1L, (hatchGameTime - startGameTime) / STAGES);
        long elapsed = Math.max(0L, gameTime - startGameTime);
        return (int) Math.min(STAGES - 1, elapsed / stageTicks);
    }

    /**
     * Returns the ticks between rocks, halving the interval at each crack.
     *
     * @throws IllegalArgumentException if the stage is outside 0 to 2
     */
    public static int rockIntervalTicks(int stage) {
        if (stage < 0 || stage >= STAGES) {
            throw new IllegalArgumentException("Unknown egg stage " + stage);
        }
        return FIRST_INTERVAL_TICKS >> stage;
    }

    /** Returns whether a rock starts on this tick, including the placement tick. */
    public static boolean rockStarts(long startGameTime, long hatchGameTime, long gameTime) {
        int interval = rockIntervalTicks(stage(startGameTime, hatchGameTime, gameTime));
        return gameTime >= startGameTime && (gameTime - startGameTime) % interval == 0;
    }

    /** Returns the damped angle in degrees at the given fraction of this tick. */
    public static float rockDegrees(
            long startGameTime, long hatchGameTime, long gameTime, float partialTick) {
        if (gameTime < startGameTime) {
            return 0F;
        }
        int stage = stage(startGameTime, hatchGameTime, gameTime);
        long sinceRock = (gameTime - startGameTime) % rockIntervalTicks(stage);
        float ticks = sinceRock + partialTick;
        if (ticks >= ROCK_TICKS) {
            return 0F;
        }

        // A stage boundary need not coincide with a rock. Only finish a rock that started.
        long start = gameTime - sinceRock;
        int startStage = stage(startGameTime, hatchGameTime, start);
        if (stage != startStage && !rockStarts(startGameTime, hatchGameTime, start)) {
            return 0F;
        }
        float amplitude = FIRST_AMPLITUDE + AMPLITUDE_STEP * startStage;
        return (float)
                (amplitude * Math.sin(Math.TAU * ticks / PERIOD_TICKS) * (1F - ticks / ROCK_TICKS));
    }
}
