package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.clientgametest.HerdScene.Drawn;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * A herd of 12 Gallimimus goes through a corridor that is 2 blocks wide and 12 long (F2.2). All
 * pictures look down on the herd, which walks to the right.
 *
 * <ul>
 *   <li>{@code f22_corridor_before}: the leader in front, the others behind it in a wedge, at most
 *       3 side by side. The stone wall is on the right or not in the picture yet.
 *   <li>{@code f22_corridor_inside}: the animals between the walls walk one behind the other, and
 *       no body is in the stone.
 *   <li>{@code f22_corridor_after}: the wedge again, on the way behind the wall.
 *   <li>{@code f22_corridor_end}: the herd stands closed up behind its leader, and no two bodies
 *       are in each other.
 * </ul>
 */
public final class HerdCorridorClientGameTest implements FabricClientGameTest {
    private static final int HERD = 12;
    private static final int MOST_ABREAST = 3;
    private static final int FIRST_X = 90;
    private static final int LAST_X = 101;
    private static final int GOAL_X = 160;

    /**
     * The wedge stands when each follower is this near to its slot. A slot is about 4 blocks from
     * the next one, and a follower can walk 2.3 blocks beside its own for long.
     */
    private static final double WEDGE_BLOCKS = 2.5;

    private static final double END_BLOCKS = 1;

    /** In the tick in which the journey ends, a follower is at most this far from its slot. */
    private static final double OVER_BLOCKS = 1.5;

    /** A leader stops up to 3 blocks before its goal. */
    private static final double AT_GOAL_BLOCKS = 6;

    private static final int MOST_OVERLAP_TICKS = 20;

    /** The camera follows the herd in steps of so many blocks. */
    private static final double CAMERA_STEP = 30;

    /** The way of 146 blocks takes about 1,200 ticks at a walk; the file and the wait add to it. */
    private static final int LIMIT_TICKS = 3000;

    private final int[][] overlapTicks = new int[HERD][HERD];
    private double deepest;

    /** The first two bodies that were in each other for too long, or an empty text. */
    private String tooLong = "";

    private double cameraX;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(HerdCorridorClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            HerdScene herd = new HerdScene(scene, GOAL_X);
            try (Restore _ = scene.narrowView()) {
                walkThrough(herd);
            } finally {
                herd.endClientTicks();
            }
            scene.note(
                    "  the deepest overlap of two bodies was %.2f blocks".formatted(this.deepest));
            scene.saveNotes("f22_corridor_notes");
        }
    }

    private void walkThrough(HerdScene herd) {
        herd.buildWall(FIRST_X, LAST_X);
        herd.spawn(HERD, HERD, 0);
        herd.formHerd();
        follow(herd);
        herd.onEachClientTick(animals -> countOverlaps(herd, animals));
        herd.startJourney(GOAL_X);

        int ticks = 0;
        double nearest = Double.MAX_VALUE;
        // The wedge, before the leader comes to the wall.
        while (herd.farthestFromSlot() > WEDGE_BLOCKS || !isWedge(herd.drawn())) {
            ticks = step(herd, ticks);
            nearest = Math.min(nearest, herd.farthestFromSlot());
            require(
                    herd.drawn().getFirst().x() < FIRST_X,
                    "The herd had no wedge before the wall: a follower is "
                            + herd.farthestFromSlot()
                            + " blocks from its slot, and one was always "
                            + nearest
                            + " blocks from it; the places are "
                            + herd.drawn());
        }
        herd.capture("f22_corridor_before");

        // The file: the picture shows the middle of the herd in the corridor.
        int most = 0;
        boolean isTaken = false;
        while (last(herd.drawn()) < LAST_X + 1) {
            ticks = step(herd, ticks);
            List<Drawn> animals = herd.drawn();
            herd.requireOneFile(animals, FIRST_X, LAST_X + 1);
            int inside =
                    (int) animals.stream().filter(HerdCorridorClientGameTest::isInside).count();
            most = Math.max(most, inside);
            if (!isTaken && inside >= 3 && passed(animals) >= HERD / 3) {
                herd.capture("f22_corridor_inside");
                isTaken = true;
            }
        }
        require(isTaken, "Never more than " + most + " were in the corridor");

        // The wedge again.
        while (herd.farthestFromSlot() > WEDGE_BLOCKS || !isWedge(herd.drawn())) {
            ticks = step(herd, ticks);
            require(
                    herd.isOnItsWay(),
                    "The herd made no wedge behind the wall before its journey was over: "
                            + herd.drawn());
        }
        herd.capture("f22_corridor_after");

        // The end: the herd closes up, and then its journey is over.
        while (!isClosedUp(herd)) {
            ticks = step(herd, ticks);
        }
        while (phase(herd) != JourneyState.Phase.NONE) {
            ticks = step(herd, ticks);
        }
        double late = herd.farthestFromSlot();
        require(
                late <= OVER_BLOCKS,
                "At the end of the journey a follower is " + late + " blocks from its slot");
        double leaderX = herd.drawn().getFirst().x();
        require(
                Math.abs(leaderX - GOAL_X) < AT_GOAL_BLOCKS,
                "The journey ended before its goal, with the leader at x " + leaderX);
        herd.capture("f22_corridor_end");
        herd.scene.note(
                "  the way took %d ticks, %d were in the corridor at once".formatted(ticks, most));
    }

    /** One tick: the camera goes with the herd, and the bodies stay out of each other. */
    private int step(HerdScene herd, int ticks) {
        require(
                ticks < LIMIT_TICKS,
                "The herd is not through in time; a follower is "
                        + herd.farthestFromSlot()
                        + " blocks from its slot, the places are "
                        + herd.drawn());
        if (Math.abs(herd.drawn().getFirst().x() - this.cameraX) > CAMERA_STEP) {
            follow(herd);
        }
        herd.tick();
        String tooLong = herd.scene.context.computeOnClient(_ -> this.tooLong);
        require(tooLong.isEmpty(), tooLong);
        return ticks + 1;
    }

    /** Counts for each pair how long the drawn bodies are in each other. Client thread only. */
    private void countOverlaps(HerdScene herd, List<Drawn> animals) {
        for (int i = 0; i < HERD; i++) {
            for (int j = 0; j < i; j++) {
                double overlap = herd.overlap(animals.get(i), animals.get(j));
                this.deepest = Math.max(this.deepest, overlap);
                this.overlapTicks[i][j] = overlap > 0 ? this.overlapTicks[i][j] + 1 : 0;
                if (this.overlapTicks[i][j] > MOST_OVERLAP_TICKS && this.tooLong.isEmpty()) {
                    this.tooLong =
                            "Two bodies are in each other for %d ticks, by %.2f blocks: %s and %s"
                                    .formatted(
                                            this.overlapTicks[i][j],
                                            overlap,
                                            animals.get(i),
                                            animals.get(j));
                }
            }
        }
    }

    private void follow(HerdScene herd) {
        herd.lookDown();
        this.cameraX = herd.drawn().getFirst().x();
    }

    /** Whether the leader is in front and the others walk 2 or 3 abreast behind it. */
    private static boolean isWedge(List<Drawn> animals) {
        double front = animals.getFirst().x();
        int abreast = HerdScene.abreast(animals, -Double.MAX_VALUE, Double.MAX_VALUE);
        return abreast > 1
                && abreast <= MOST_ABREAST
                && animals.stream().skip(1).allMatch(animal -> animal.x() < front);
    }

    private static JourneyState.Phase phase(HerdScene herd) {
        return herd.onHerdServer(animals -> HerdScene.herdOf(animals).journeyPhase());
    }

    /** The leader is at the end of its way, and each follower is at its slot. */
    private static boolean isClosedUp(HerdScene herd) {
        JourneyState.Phase phase = phase(herd);
        require(phase != JourneyState.Phase.NONE, "The herd grazes and did not close up");
        return phase == JourneyState.Phase.SETTLING && herd.farthestFromSlot() <= END_BLOCKS;
    }

    private static double last(List<Drawn> animals) {
        return animals.stream().mapToDouble(Drawn::x).min().orElseThrow();
    }

    private static long passed(List<Drawn> animals) {
        return animals.stream().filter(animal -> animal.x() > LAST_X + 1).count();
    }

    private static boolean isInside(Drawn animal) {
        return animal.x() > FIRST_X
                && animal.x() < LAST_X + 1
                && Math.abs(animal.z() - HerdScene.MIDDLE) < 1;
    }
}
