package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.BrainCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.BrainCount.Work;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The cost scenes of F2.3: 20, 50 and 100 adults of one species live for {@value #INTERVAL_TICKS}
 * ticks in one paddock of 64 x 64 blocks of grass with a fence round it, a pond and a feeder with
 * meat. Each test writes one line that starts with {@value #LOG_PREFIX}: the server time of the
 * ticks, and the decision work and the searches of the animals ({@link BrainCount}).
 *
 * <p>A test judges no time. It fails when the scene did not measure what its name says ({@link
 * Run#proveScene}). Its line is written before that, and it names each proof that failed.
 *
 * <p>The tests run only with the system property {@value #PROPERTY}; without it a test passes at
 * once. Its value, {@code before} or {@code after}, goes into each line, so the records of the two
 * runs can be told apart. Each test needs an open sky and an environment of its own that puts the
 * clock back and sets {@code ai.path_budget_per_tick} to 4. No other test may run beside it: the
 * count takes in every dinosaur of the server.
 */
public final class BrainCostGameTests {
    /** The time limit of each test here; public for {@code ModGameTestProvider}. */
    public static final int MAX_TICKS = 3_000;

    private static final String PROPERTY = "nublar.braincost";
    private static final List<String> RUNS = List.of("before", "after");
    private static final String LOG_PREFIX = "[brain cost]";
    private static final int INTERVAL_TICKS = 2_400;

    private static final double NANOS_PER_MILLISECOND = 1.0E6;
    private static final double NANOS_PER_MICROSECOND = 1.0E3;
    private static final double SLOW_TICK_NANOS = 50 * NANOS_PER_MILLISECOND;

    private static final int FLOOR_Y = WalkScenes.FLOOR_Y;

    /** The free ground of the paddock: 64 blocks in the middle of the field. */
    private static final int FIRST = 24;

    private static final int LAST = 87;

    /** The fence blocks on one another: higher than any animal jumps. */
    private static final int FENCE_BLOCKS = 5;

    /** In the morning no species sleeps, for longer than a test lasts. */
    private static final long MORNING = 1_000;

    /** In the sleep window of the Tyrannosaurus, 16,000 to 21,000, for the whole test. */
    private static final long NIGHT = 16_500;

    /** The feeder gets a new stack when its first one has fewer pieces. */
    private static final int FEWEST_PIECES = 32;

    private static final int FULL_STACK = 64;

    private static final double FULL = 1;
    private static final double HALF = 0.5;

    // What a scene must show.

    /** The share of the animals, or of their ticks, that must do what the scene names. */
    private static final double MOST = 0.9;

    /** An animal that went so far on its own walks has walked, in blocks. */
    private static final double WALKED_BLOCKS = 1;

    private static final double FEWEST_SCANS = 0.1;
    private static final double MOST_SCANS = 0.3;

    private BrainCostGameTests() {
        throw new AssertionError("No BrainCostGameTests instances");
    }

    /** 20 Gallimimus with full bars, by day. */
    public static void brainCostCalmGallimimus20(GameTestHelper helper) {
        run(helper, Scene.CALM_GALLIMIMUS, 20);
    }

    /** As {@link #brainCostCalmGallimimus20} with 50. */
    public static void brainCostCalmGallimimus50(GameTestHelper helper) {
        run(helper, Scene.CALM_GALLIMIMUS, 50);
    }

    /** As {@link #brainCostCalmGallimimus20} with 100. */
    public static void brainCostCalmGallimimus100(GameTestHelper helper) {
        run(helper, Scene.CALM_GALLIMIMUS, 100);
    }

    /** 20 Triceratops with full bars, by day. */
    public static void brainCostCalmTriceratops20(GameTestHelper helper) {
        run(helper, Scene.CALM_TRICERATOPS, 20);
    }

    /** As {@link #brainCostCalmTriceratops20} with 50. */
    public static void brainCostCalmTriceratops50(GameTestHelper helper) {
        run(helper, Scene.CALM_TRICERATOPS, 50);
    }

    /** As {@link #brainCostCalmTriceratops20} with 100. */
    public static void brainCostCalmTriceratops100(GameTestHelper helper) {
        run(helper, Scene.CALM_TRICERATOPS, 100);
    }

    /** 20 Velociraptors with half of their hunger and thirst, 12 to 18 blocks from both goals. */
    public static void brainCostHungryThirstyVelociraptors20(GameTestHelper helper) {
        run(helper, Scene.HUNGRY_THIRSTY_VELOCIRAPTORS, 20);
    }

    /** As {@link #brainCostHungryThirstyVelociraptors20} with 50. */
    public static void brainCostHungryThirstyVelociraptors50(GameTestHelper helper) {
        run(helper, Scene.HUNGRY_THIRSTY_VELOCIRAPTORS, 50);
    }

    /** As {@link #brainCostHungryThirstyVelociraptors20} with 100. */
    public static void brainCostHungryThirstyVelociraptors100(GameTestHelper helper) {
        run(helper, Scene.HUNGRY_THIRSTY_VELOCIRAPTORS, 100);
    }

    /** 20 Tyrannosaurus in their sleep window. */
    public static void brainCostNightTyrannosaurus20(GameTestHelper helper) {
        run(helper, Scene.NIGHT_TYRANNOSAURUS, 20);
    }

    /** As {@link #brainCostNightTyrannosaurus20} with 50. */
    public static void brainCostNightTyrannosaurus50(GameTestHelper helper) {
        run(helper, Scene.NIGHT_TYRANNOSAURUS, 50);
    }

    /** As {@link #brainCostNightTyrannosaurus20} with 100. */
    public static void brainCostNightTyrannosaurus100(GameTestHelper helper) {
        run(helper, Scene.NIGHT_TYRANNOSAURUS, 100);
    }

    /** 20 Triceratops with half of their thirst, 12 to 18 blocks from one long pond. */
    public static void brainCostSearchingTriceratops20(GameTestHelper helper) {
        run(helper, Scene.SEARCHING_TRICERATOPS, 20);
    }

    /** As {@link #brainCostSearchingTriceratops20} with 50. */
    public static void brainCostSearchingTriceratops50(GameTestHelper helper) {
        run(helper, Scene.SEARCHING_TRICERATOPS, 50);
    }

    /** As {@link #brainCostSearchingTriceratops20} with 100. */
    public static void brainCostSearchingTriceratops100(GameTestHelper helper) {
        run(helper, Scene.SEARCHING_TRICERATOPS, 100);
    }

    private static void run(GameTestHelper helper, Scene scene, int count) {
        String label = System.getProperty(PROPERTY, "");
        if (label.isEmpty()) {
            helper.succeed();
            return;
        }
        helper.assertTrue(
                RUNS.contains(label), PROPERTY + " is '" + label + "' and not one of " + RUNS);
        new Run(helper, label, scene, count).start();
    }

    // The scenes.

    private enum Scene {
        CALM_GALLIMIMUS("calmGallimimus", EntityInit.GALLIMIMUS, MORNING, FULL, FULL, Paddock.WIDE),
        CALM_TRICERATOPS(
                "calmTriceratops", EntityInit.TRICERATOPS, MORNING, FULL, FULL, Paddock.WIDE),
        HUNGRY_THIRSTY_VELOCIRAPTORS(
                "hungryThirstyVelociraptors",
                EntityInit.VELOCIRAPTOR,
                MORNING,
                HALF,
                HALF,
                Paddock.BOTH_GOALS),
        NIGHT_TYRANNOSAURUS(
                "nightTyrannosaurus",
                EntityInit.TYRANNOSAURUS_REX,
                NIGHT,
                FULL,
                FULL,
                Paddock.WIDE),
        SEARCHING_TRICERATOPS(
                "searchingTriceratops",
                EntityInit.TRICERATOPS,
                MORNING,
                FULL,
                HALF,
                Paddock.LONG_POND);

        private final String id;
        private final Supplier<? extends EntityType<? extends Dinosaur>> species;
        private final long clock;
        private final double hungerShare;
        private final double thirstShare;
        private final Paddock paddock;

        Scene(
                String id,
                Supplier<? extends EntityType<? extends Dinosaur>> species,
                long clock,
                double hungerShare,
                double thirstShare,
                Paddock paddock) {
            this.id = id;
            this.species = species;
            this.clock = clock;
            this.hungerShare = hungerShare;
            this.thirstShare = thirstShare;
            this.paddock = paddock;
        }
    }

    /** Where the pond, the feeder and the animals are. The pond is one block deep. */
    private enum Paddock {
        /** The animals stand on ten columns and ten rows, and the two goals between them. */
        WIDE(new Ground(55, 55, 57, 57), new Ground(56, 50, 56, 50), 37) {
            @Override
            List<Vec3> places() {
                return grid(FIRST + 5.5, 6, _ -> true);
            }
        },
        /** Each animal stands 12 to 18 blocks from the pond and from the feeder. */
        BOTH_GOALS(new Ground(53, 54, 58, 56), new Ground(55, 60, 55, 60), 99) {
            @Override
            List<Vec3> places() {
                return grid(
                        FIRST + 2,
                        1.25,
                        place -> isInRing(this.pond, place) && isInRing(this.feeder, place));
            }
        },
        /** Each animal stands 12 to 18 blocks from a long pond. */
        LONG_POND(new Ground(40, 55, 71, 56), new Ground(56, 60, 56, 60), 67) {
            @Override
            List<Vec3> places() {
                return grid(FIRST + 2, 2.5, place -> isInRing(this.pond, place));
            }
        };

        /** The ring of 12 to 18 blocks, less half a block for the size of the goal block. */
        private static final double RING_FROM = 12.5;

        private static final double RING_TO = 17.5;

        final Ground pond;
        final Ground feeder;

        /**
         * How many places lie from one animal to the next in {@link #places}, which begins again at
         * its end. It shares no factor with the number of the places, so no place comes twice. It
         * is picked so that 20 and 50 animals are spread over the whole ground, and so that few of
         * them stand in line one close behind the other.
         */
        final int step;

        Paddock(Ground pond, Ground feeder, int step) {
            this.pond = pond;
            this.feeder = feeder;
            this.step = step;
        }

        /** Returns the places for animals, row by row. */
        abstract List<Vec3> places();

        private static boolean isInRing(Ground goal, Vec3 place) {
            double blocks = goal.blocksTo(place);
            return blocks >= RING_FROM && blocks <= RING_TO;
        }

        private static List<Vec3> grid(double first, double step, Predicate<Vec3> isFree) {
            List<Vec3> places = new ArrayList<>();
            for (double z = first; z < LAST; z += step) {
                for (double x = first; x < LAST; x += step) {
                    Vec3 place = new Vec3(x, FLOOR_Y, z);
                    if (isFree.test(place)) {
                        places.add(place);
                    }
                }
            }
            return places;
        }
    }

    /** A rectangle of blocks, its first and its last column and row. */
    private record Ground(int fromX, int fromZ, int toX, int toZ) {
        BlockPos first(int y) {
            return new BlockPos(this.fromX, y, this.fromZ);
        }

        BlockPos last(int y) {
            return new BlockPos(this.toX, y, this.toZ);
        }

        /** Returns how far the middle of its nearest block is. */
        double blocksTo(Vec3 place) {
            double x = Mth.clamp(place.x, this.fromX + 0.5, this.toX + 0.5);
            double z = Mth.clamp(place.z, this.fromZ + 0.5, this.toZ + 0.5);
            return Math.hypot(place.x - x, place.z - z);
        }
    }

    // One run.

    /** One animal, and what it did in the interval. */
    private static final class Subject {
        private final Dinosaur animal;
        private double walkedBlocks;
        private int idleTicks;
        private float hunger;
        private float thirst;
        private boolean hasEaten;
        private boolean hasDrunk;

        Subject(Dinosaur animal) {
            this.animal = animal;
        }

        /** Takes the bars from which the first meal and the first drink count. */
        void begin() {
            this.hunger = DinoNeedsUtils.getCurrentHunger(this.animal);
            this.thirst = DinoNeedsUtils.getCurrentThirst(this.animal);
        }

        void tick() {
            if (this.animal.getEntityData().get(Dinosaur.ACTIVITY) == DinoActivity.IDLE.id()) {
                this.idleTicks++;
            }
            if (!this.animal.getNavigation().isDone()) {
                this.walkedBlocks +=
                        this.animal
                                .position()
                                .subtract(this.animal.oldPosition())
                                .horizontalDistance();
            }
            // Only food and water raise a bar.
            float lastHunger = this.hunger;
            float lastThirst = this.thirst;
            this.begin();
            this.hasEaten |= this.hunger > lastHunger;
            this.hasDrunk |= this.thirst > lastThirst;
        }
    }

    private static final class Run {
        private final GameTestHelper helper;
        private final String label;
        private final Scene scene;
        private final int count;
        private final PlacedBlocks blocks;
        private final List<Subject> subjects = new ArrayList<>();
        private final long[] tickNanos = new long[INTERVAL_TICKS];
        private final Work[] works = new Work[INTERVAL_TICKS];
        private final List<String> failures = new ArrayList<>();
        private int ticks;
        private long livingAtStart;

        Run(GameTestHelper helper, String label, Scene scene, int count) {
            this.helper = helper;
            this.label = label;
            this.scene = scene;
            this.count = count;
            this.blocks = new PlacedBlocks(helper);
        }

        void start() {
            WalkScenes.requireClockChangeAllowed(this.helper);
            WalkScenes.removeLeftoverDinosaurs(this.helper);
            this.helper.setTime(this.scene.clock);
            TestCleanup.atEnd(this.helper, this::clear);
            BrainCount.enable(true);
            TestCleanup.atEnd(this.helper, () -> BrainCount.enable(false));
            this.build();
            this.spawn();
            this.helper.onEachTick(this::tick);
        }

        private void clear() {
            this.subjects.forEach(subject -> subject.animal.discard());
            this.blocks.remove();
        }

        private void build() {
            int west = FIRST - 1;
            int east = LAST + 1;
            this.fence(west, west, east, west);
            this.fence(west, east, east, east);
            this.fence(west, west, west, east);
            this.fence(east, west, east, east);
            Ground pond = this.scene.paddock.pond;
            this.blocks.fill(pond.first(FLOOR_Y - 2), pond.last(FLOOR_Y - 2), Blocks.STONE);
            this.blocks.fill(pond.first(FLOOR_Y - 1), pond.last(FLOOR_Y - 1), Blocks.WATER);
            this.blocks.openFeeder(this.feederPos(), Items.COOKED_BEEF);
        }

        private void fence(int fromX, int fromZ, int toX, int toZ) {
            this.blocks.fill(
                    new BlockPos(fromX, FLOOR_Y, fromZ),
                    new BlockPos(toX, FLOOR_Y + FENCE_BLOCKS - 1, toZ),
                    Blocks.OAK_FENCE);
        }

        private BlockPos feederPos() {
            return this.scene.paddock.feeder.first(FLOOR_Y);
        }

        private void spawn() {
            List<Vec3> places = this.scene.paddock.places();
            this.helper.assertTrue(
                    places.size() >= this.count,
                    "only " + places.size() + " places for " + this.count + " animals");
            for (int i = 0; i < this.count; i++) {
                // A small crowd is spread over the same ground as a large one.
                Vec3 place = places.get(i * this.scene.paddock.step % places.size());
                Dinosaur animal = WalkScenes.hatch(this.helper, this.scene.species.get(), place);
                animal.setStartingNeeds(
                        (float) (DinoNeedsUtils.getMaxHunger(animal) * this.scene.hungerShare),
                        (float) (DinoNeedsUtils.getMaxThirst(animal) * this.scene.thirstShare),
                        DinoNeedsUtils.getCurrentStamina(animal));
                this.subjects.add(new Subject(animal));
            }
        }

        private void tick() {
            int now = this.ticks++ - LandPathGameTests.STAND_TICKS;
            Work work = BrainCount.takeWork();
            this.stockFeeder();
            if (now == 0) {
                this.livingAtStart = this.living();
                this.subjects.forEach(Subject::begin);
            }
            if (now <= 0) {
                return;
            }
            this.works[now - 1] = work;
            this.tickNanos[now - 1] = this.lastTickNanos();
            this.subjects.forEach(Subject::tick);
            if (now == INTERVAL_TICKS) {
                this.end();
            }
        }

        /** A crowd eats more than the feeder holds. */
        private void stockFeeder() {
            DinosaurFeederBlockEntity feeder =
                    this.helper.getBlockEntity(this.feederPos(), DinosaurFeederBlockEntity.class);
            if (feeder.getItem(0).getCount() < FEWEST_PIECES) {
                feeder.setItem(0, new ItemStack(Items.COOKED_BEEF, FULL_STACK));
            }
        }

        /** The time of the tick that runs now is not known yet, so this is that of the last one. */
        private long lastTickNanos() {
            MinecraftServer server = this.helper.getLevel().getServer();
            long[] times = server.getTickTimesNanos();
            return times[(server.getTickCount() - 1) % times.length];
        }

        private void end() {
            this.proveCount();
            this.proveScene();
            this.report();
            this.helper.assertTrue(
                    this.failures.isEmpty(),
                    this.scene.id + " with " + this.count + ": " + this.failures);
            this.helper.succeed();
        }

        // The proofs.

        /** The count took in these animals, all of them, in each tick, and nobody else. */
        private void proveCount() {
            this.prove(this.livingAtStart == this.count, "not every animal lived at the start");
            this.prove(this.living() == this.livingAtStart, "an animal died");
            this.prove(
                    Arrays.stream(this.works).allMatch(work -> work.brains() == this.count),
                    "a tick had another number of brain ticks than animals");
            this.prove(
                    this.sum(Work::brainNanos) > 0
                            && this.sum(Work::stepNanos) > 0
                            && this.sum(Work::tickNanos) > 0
                            && this.sum(Work::moveNanos) > 0,
                    "a span took no time");
            double scans = this.perAnimalTick(Work::scans);
            this.prove(
                    scans >= FEWEST_SCANS && scans <= MOST_SCANS,
                    "the sensor scans per animal and tick are out of range");
        }

        /** The animals did what the scene names. */
        private void proveScene() {
            switch (this.scene) {
                case CALM_GALLIMIMUS, CALM_TRICERATOPS -> {
                    this.prove(this.idleShare() >= MOST, "too few ticks in IDLE");
                    this.prove(this.walkers() == this.count, "an animal did not walk");
                }
                case HUNGRY_THIRSTY_VELOCIRAPTORS -> {
                    this.prove(this.drinkers() == this.count, "an animal did not drink");
                    this.prove(this.eaters() == this.count, "an animal did not eat");
                }
                case NIGHT_TYRANNOSAURUS ->
                        this.prove(
                                this.resting() >= MOST * this.count,
                                "too few animals rest at the end");
                case SEARCHING_TRICERATOPS ->
                        this.prove(this.drinkers() >= MOST * this.count, "too few animals drank");
            }
        }

        private void prove(boolean holds, String failure) {
            if (!holds) {
                this.failures.add(failure);
            }
        }

        private long living() {
            return this.countOf(subject -> subject.animal.isAlive());
        }

        private long walkers() {
            return this.countOf(subject -> subject.walkedBlocks >= WALKED_BLOCKS);
        }

        private long drinkers() {
            return this.countOf(subject -> subject.hasDrunk);
        }

        private long eaters() {
            return this.countOf(subject -> subject.hasEaten);
        }

        private long resting() {
            return this.countOf(subject -> subject.animal.isResting());
        }

        private long countOf(Predicate<Subject> test) {
            return this.subjects.stream().filter(test).count();
        }

        private double idleShare() {
            long idle = this.subjects.stream().mapToLong(subject -> subject.idleTicks).sum();
            return (double) idle / this.count / INTERVAL_TICKS;
        }

        // The record.

        private void report() {
            String row =
                    String.join(
                            ",",
                            json("\"run\":\"%s\"", this.label),
                            json("\"scene\":\"%s\"", this.scene.id),
                            json("\"animals\":%d", this.count),
                            json("\"ticks\":%d", INTERVAL_TICKS),
                            this.tickTimes(),
                            this.spans(),
                            this.perTick("cells", Work::cells),
                            this.perTick("sections", Work::sections),
                            this.perTick("scans", Work::scans),
                            this.perTick("item_queries", Work::itemQueries),
                            this.proofs());
            Constants.LOG.info("{} {}", LOG_PREFIX, "{" + row + "}");
        }

        private String tickTimes() {
            long[] sorted = Arrays.stream(this.tickNanos).sorted().toArray();
            return json(
                    "\"tick_ms_mean\":%.3f,\"tick_ms_median\":%.3f,\"tick_ms_p95\":%.3f,"
                            + "\"tick_ms_max\":%.3f,\"ticks_over_50_ms\":%d",
                    Arrays.stream(sorted).average().orElseThrow() / NANOS_PER_MILLISECOND,
                    milliseconds(sorted, 0.5),
                    milliseconds(sorted, 0.95),
                    milliseconds(sorted, 1),
                    Arrays.stream(sorted).filter(nanos -> nanos > SLOW_TICK_NANOS).count());
        }

        /** The four spans and their sum, in microseconds for one animal in one tick. */
        private String spans() {
            return json(
                    "\"us_per_animal_and_tick\":{\"brain\":%.3f,\"step\":%.3f,\"tick\":%.3f,"
                            + "\"move\":%.3f,\"decision_work\":%.3f}",
                    this.perAnimalTick(Work::brainNanos) / NANOS_PER_MICROSECOND,
                    this.perAnimalTick(Work::stepNanos) / NANOS_PER_MICROSECOND,
                    this.perAnimalTick(Work::tickNanos) / NANOS_PER_MICROSECOND,
                    this.perAnimalTick(Work::moveNanos) / NANOS_PER_MICROSECOND,
                    this.perAnimalTick(Work::decisionNanos) / NANOS_PER_MICROSECOND);
        }

        private String perTick(String name, ToLongFunction<Work> part) {
            return json(
                    "\"%s_per_tick\":{\"mean\":%.2f,\"max\":%d}",
                    name,
                    (double) this.sum(part) / INTERVAL_TICKS,
                    Arrays.stream(this.works).mapToLong(part).max().orElseThrow());
        }

        private String proofs() {
            return json(
                    "\"proof\":{\"living_at_start\":%d,\"living_at_end\":%d,\"idle_share\":%.3f,"
                            + "\"walked\":%d,\"drank\":%d,\"ate\":%d,\"rest_at_end\":%d,"
                            + "\"scans_per_animal_and_tick\":%.3f,\"failed\":[%s]}",
                    this.livingAtStart,
                    this.living(),
                    this.idleShare(),
                    this.walkers(),
                    this.drinkers(),
                    this.eaters(),
                    this.resting(),
                    this.perAnimalTick(Work::scans),
                    this.failures.isEmpty()
                            ? ""
                            : "\"" + String.join("\",\"", this.failures) + "\"");
        }

        private long sum(ToLongFunction<Work> part) {
            return Arrays.stream(this.works).mapToLong(part).sum();
        }

        private double perAnimalTick(ToLongFunction<Work> part) {
            return (double) this.sum(part) / this.count / INTERVAL_TICKS;
        }
    }

    private static String json(String format, Object... values) {
        return String.format(Locale.ROOT, format, values);
    }

    /** Returns the time under which a share of the sorted times lies. */
    private static double milliseconds(long[] sortedNanos, double share) {
        int index = Math.max(0, Mth.ceil(sortedNanos.length * share) - 1);
        return sortedNanos[index] / NANOS_PER_MILLISECOND;
    }
}
