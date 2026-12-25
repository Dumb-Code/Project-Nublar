package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.dumbcode.projectnublar.clientgametest.HerdScene.Drawn;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * A herd of 36 Gallimimus walks as three bands of 12 on one route (F2.2). The Social edit of its
 * founder makes room for 36. All pictures look down on the herd, which walks to the right.
 *
 * <ul>
 *   <li>{@code f22_bands_open}: three wedges one behind the other, each with one animal in front,
 *       and about 12 blocks of clear grass between two of them: part B of {@code
 *       docs/mockups/2026-12-23-herd-bands-top-view.png}.
 *   <li>{@code f22_bands_gap}: a stone wall with a gap 2 blocks wide. The animals go through it one
 *       behind the other, and there is no large hole in the file.
 *   <li>{@code f22_bands_after}: behind the wall, the three wedges with clear grass between them
 *       again.
 * </ul>
 */
public final class HerdBandsClientGameTest implements FabricClientGameTest {
    private static final int HERD = 36;
    private static final int BANDS = 3;
    private static final int BAND_SIZE = 12;

    /** +200 % is the factor 3 for the 12 of the species record. */
    private static final double SOCIAL_EDIT = 200;

    private static final int WALL_FIRST = 130;
    private static final int WALL_LAST = 132;
    private static final int GOAL_X = 290;

    /** The free ground between two bands of the species record, and how far it may be off. */
    private static final double GAP_BLOCKS = 12;

    private static final double GAP_TOLERANCE = 3;

    /**
     * From the middle of the last animal of a band to that of the first one behind it: the gap, the
     * tail of the one and the chest of the other.
     */
    private static final double GAP_STEP = GAP_BLOCKS + 4.18;

    /** The last animal has walked so far when the first picture is taken. */
    private static final double BLOCKS_ON_THE_WAY = 10;

    /** The way of 276 blocks takes about 2,000 ticks at a walk; the file adds to it. */
    private static final int LIMIT_TICKS = 6000;

    private static final int LOOK_TICKS = 100;

    /** Two animals side by side are about 1.8 blocks apart, and three lanes about 3.6. */
    private static final double LEAST_WEDGE_WIDTH = 2.5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(HerdBandsClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            // The usual view angle: a herd of 90 blocks needs a camera that is not too far away.
            int fov = context.computeOnClient(client -> client.options.fov().get());
            try (Restore _ = scene.narrowView()) {
                scene.setView(fov, 0, true);
                HerdScene herd = new HerdScene(scene, GOAL_X);
                try {
                    walk(herd);
                } finally {
                    herd.endClientTicks();
                }
            }
            scene.saveNotes("f22_bands_notes");
        }
    }

    private static void walk(HerdScene herd) {
        herd.buildWall(WALL_FIRST, WALL_LAST);
        // Either of the first two can found the herd.
        herd.spawn(2, HERD, SOCIAL_EDIT);
        herd.formHerd();
        int room = herd.onHerdServer(animals -> founderRoom(animals.getFirst()));
        require(room == HERD, "The herd of the founder has room for " + room);
        herd.spawn(HERD - 2, HERD, 0);
        herd.formHerd();
        herd.lookDown();
        // By the place in the list. The client thread writes and reads it.
        boolean[] wasInGap = new boolean[HERD];
        herd.onEachClientTick(animals -> noteInGap(animals, wasInGap));
        herd.startJourney(GOAL_X);

        int ticks = 0;
        double lastStart = last(herd);
        // The last band waits at the start until its turn, and the first two already stand right
        // then.
        while (last(herd) < lastStart + BLOCKS_ON_THE_WAY || !standsInBands(herd)) {
            ticks = step(herd, ticks);
            require(herd.drawn().getFirst().x() < WALL_FIRST, "No three bands: " + gaps(herd));
        }
        noteBands(herd);
        herd.capture("f22_bands_open");

        boolean isTaken = false;
        double widestHole = 0;
        while (last(herd) < WALL_LAST + 1) {
            ticks = step(herd, ticks);
            List<Drawn> animals = herd.drawn();
            herd.requireOneFile(animals, WALL_FIRST, WALL_LAST + 1);
            widestHole = Math.max(widestHole, requireNoHole(animals));
            if (!isTaken && passed(animals) >= HERD / 2) {
                herd.capture("f22_bands_gap");
                isTaken = true;
            }
        }
        require(isTaken, "The herd did not come through the gap");
        int throughGap = herd.scene.context.computeOnClient(_ -> count(wasInGap));
        require(throughGap == HERD, "Only " + throughGap + " were seen between the walls");

        while (!standsInBands(herd)) {
            ticks = step(herd, ticks);
            require(
                    herd.isOnItsWay(),
                    "No three bands behind the wall before the journey was over: " + gaps(herd));
        }
        noteBands(herd);
        herd.capture("f22_bands_after");
        herd.scene.note(
                "  the way took "
                        + ticks
                        + " ticks, the widest hole was "
                        + widestHole
                        + " blocks");
    }

    private static void noteInGap(List<Drawn> animals, boolean[] wasInGap) {
        for (int i = 0; i < wasInGap.length; i++) {
            double x = animals.get(i).x();
            wasInGap[i] |= x > WALL_FIRST && x < WALL_LAST + 1;
        }
    }

    private static int count(boolean[] flags) {
        int count = 0;
        for (boolean flag : flags) {
            count += flag ? 1 : 0;
        }
        return count;
    }

    private static int founderRoom(Dinosaur founder) {
        return GenomeEffects.groupCapacity(
                founder.getSpeciesData().group().groupSizeMax(),
                founder.geneFactors().factor(GeneInit.SOCIAL.get()));
    }

    private static int step(HerdScene herd, int ticks) {
        require(ticks < LIMIT_TICKS, "The herd is not through in time: " + gaps(herd));
        if (ticks % LOOK_TICKS == 0) {
            herd.lookDown();
        }
        herd.tick();
        return ticks + 1;
    }

    /**
     * The bands close up before the wall: each hole is smaller than the clear grass between two
     * bands. An animal turns slowly at the gap, so the next one can fall 8 blocks behind.
     *
     * @return the widest hole at the wall now
     */
    private static double requireNoHole(List<Drawn> animals) {
        double widest = 0;
        List<Drawn> file = new ArrayList<>(animals);
        file.sort(Comparator.comparingDouble(Drawn::x).reversed());
        for (int i = 1; i < file.size(); i++) {
            Drawn ahead = file.get(i - 1);
            Drawn behind = file.get(i);
            boolean isAtTheWall = ahead.x() > WALL_FIRST && behind.x() < WALL_LAST + 1;
            if (isAtTheWall) {
                double hole = ahead.x() - behind.x();
                require(
                        hole < GAP_BLOCKS,
                        "A hole in the file at the gap, from " + behind + " to " + ahead);
                widest = Math.max(widest, hole);
            }
        }
        return widest;
    }

    /**
     * Whether the client shows three bands of 12 as far apart as the species record says, each at
     * most 3 abreast and with one animal in front of its wedge.
     */
    private static boolean standsInBands(HerdScene herd) {
        List<Double> gaps = gaps(herd);
        return gaps.size() == BANDS - 1
                && gaps.stream().allMatch(gap -> Math.abs(gap - GAP_STEP) < GAP_TOLERANCE)
                && bands(herd).stream().allMatch(HerdBandsClientGameTest::isWedge);
    }

    private static boolean isWedge(List<Drawn> band) {
        int abreast = HerdScene.abreast(band, -Double.MAX_VALUE, Double.MAX_VALUE);
        double north = band.stream().mapToDouble(Drawn::z).min().orElseThrow();
        double south = band.stream().mapToDouble(Drawn::z).max().orElseThrow();
        return band.size() == BAND_SIZE
                && south - north > LEAST_WEDGE_WIDTH
                && band.get(0).x() - band.get(1).x() > 1
                && abreast > 1
                && abreast <= 3;
    }

    private static void noteBands(HerdScene herd) {
        herd.scene.note("  the bands are " + gaps(herd) + " blocks apart");
    }

    /**
     * Returns how far the first animal of each later band is behind the last one of the band ahead.
     */
    private static List<Double> gaps(HerdScene herd) {
        List<List<Drawn>> bands = bands(herd);
        List<Double> gaps = new ArrayList<>();
        for (int band = 1; band < bands.size(); band++) {
            gaps.add(bands.get(band - 1).getLast().x() - bands.get(band).getFirst().x());
        }
        return gaps;
    }

    /** Returns the drawn animals of each band, the first one in front. */
    private static List<List<Drawn>> bands(HerdScene herd) {
        List<Integer> numbers =
                herd.onHerdServer(animals -> {
                    DinoGroup group = HerdScene.herdOf(animals);
                    return animals.stream().map(animal -> group.bandOf(animal.getUUID())).toList();
                });
        List<Drawn> animals = herd.drawn();
        List<List<Drawn>> bands = new ArrayList<>();
        for (int band = 0; numbers.contains(band); band++) {
            List<Drawn> members = new ArrayList<>();
            for (int i = 0; i < animals.size(); i++) {
                if (numbers.get(i) == band) {
                    members.add(animals.get(i));
                }
            }
            members.sort(Comparator.comparingDouble(Drawn::x).reversed());
            bands.add(members);
        }
        return bands;
    }

    private static double last(HerdScene herd) {
        return herd.drawn().stream().mapToDouble(Drawn::x).min().orElseThrow();
    }

    private static long passed(List<Drawn> animals) {
        return animals.stream().filter(animal -> animal.x() > WALL_LAST + 1).count();
    }
}
