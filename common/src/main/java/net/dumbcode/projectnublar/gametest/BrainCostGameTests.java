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
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.EatFromMeatFeeder;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The cost scenes of F2.3: 20, 50 and 100 adults of one species live for {@value #INTERVAL_TICKS}
 * ticks in one paddock of 64 x 64 blocks of grass with a fence round it, a pond and a feeder with
 * meat. Each test writes one line that starts with {@value #LOG_PREFIX}: the server time of the
 * ticks, and the decision work and the searches of the animals ({@link BrainCount}).
 *
 * <p>A test judges no time. It fails when the scene did not measure what its name says ({@link
 * Run#proveScene}). Its line is written before that, and it names each proof that failed. For each
 * animal that did not do what the scene asks, one more line starts with {@value #LEFT_PREFIX}.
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
    private static final String LEFT_PREFIX = "[brain cost left]";
    private static final int INTERVAL_TICKS = 2_400;

    private static final double NANOS_PER_MILLISECOND = 1.0E6;
    private static final double NANOS_PER_MICROSECOND = 1.0E3;
    private static final double SLOW_TICK_NANOS = 50 * NANOS_PER_MILLISECOND;

    private static final int FLOOR_Y = WalkScenes.FLOOR_Y;

    /** The free ground of the paddock: 64 blocks in the middle of the field. */
    private static final int FIRST = 24;

    private static final int LAST = 87;

    private static final int MIDDLE = 56;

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

    /** Another animal is close to one that is left when it is so near, in blocks. */
    private static final double CLOSE_BLOCKS = 3;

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

    /** Where an animal begins, and the yaw with which it looks at what it wants. */
    private record Place(Vec3 feet, float yaw) {
        /** Returns the place of an animal that looks at a goal. */
        static Place facing(Vec3 feet, Vec3 goal) {
            double yaw = Math.toDegrees(Math.atan2(feet.x - goal.x, goal.z - feet.z));
            return new Place(feet, (float) yaw);
        }
    }

    /**
     * Where the pond, the feeder and the animals are. The pond is one block deep.
     *
     * <p>The cost of F2.3 is compared between two runs of these scenes, so nothing here may change
     * between them.
     */
    private enum Paddock {
        /**
         * Six rows of animals that look to the middle, where the two goals are. In a row they stand
         * 3.6 blocks apart, and the rows 8.25, so a Triceratops has room to walk off and to turn.
         */
        WIDE(new Ground(55, 55, 57, 57), new Ground(56, 50, 56, 50)) {
            @Override
            List<Place> places(int count) {
                List<Vec3> all = new ArrayList<>();
                for (double z : new double[] {29, 37.25, 45.5, 66.5, 74.75, 83}) {
                    for (int i = 0; i < 17; i++) {
                        all.add(new Vec3(27 + i * 3.625, FLOOR_Y, z));
                    }
                }
                return spread(all, count, 5).stream()
                        .map(feet -> Place.facing(feet, new Vec3(feet.x, FLOOR_Y, MIDDLE)))
                        .toList();
            }
        },
        /**
         * Each animal begins 12 to 18 blocks from the pond and from the feeder, on the other side
         * of the feeder. It goes straight to the shore before it. Most drink 8 rows or more beside
         * the feeder, so the two crowds do not block each other.
         */
        BOTH_GOALS(new Ground(45, 32, 47, 79), new Ground(53, 55, 53, 55)) {
            @Override
            List<Place> places(int count) {
                List<Vec3> all = new ArrayList<>();
                for (double z = 33; z < LAST; z += 0.85) {
                    for (double x = 60.5; x < LAST; x += 1.25) {
                        Vec3 feet = new Vec3(x, FLOOR_Y, z);
                        if (isInRing(this.pond, feet) && isInRing(this.feeder, feet)) {
                            all.add(feet);
                        }
                    }
                }
                return spread(all, count, 82).stream().map(this::facingThePond).toList();
            }
        },
        /**
         * Each animal begins 13 or 17.5 blocks from a pond that is as long as the paddock, half of
         * them on each side. As many as have room beside each other are in the near rows, so each
         * of these has a place at the shore straight before it.
         */
        LONG_POND(new Ground(FIRST, 53, LAST, 58), new Ground(56, 28, 56, 28)) {
            @Override
            List<Place> places(int count) {
                int side = count / 2;
                int near = Math.min(side, 31);
                List<Vec3> all = new ArrayList<>();
                addRow(all, this.pond.fromZ + 0.5 - 13, near);
                addRow(all, this.pond.fromZ + 0.5 - 17.5, side - near);
                addRow(all, this.pond.toZ + 0.5 + 13, near);
                addRow(all, this.pond.toZ + 0.5 + 17.5, side - near);
                return all.stream().map(this::facingThePond).toList();
            }
        };

        /** From the feet to the middle of the nearest block of a goal. */
        private static final double RING_FROM = 12;

        private static final double RING_TO = 18;

        final Ground pond;
        final Ground feeder;

        Paddock(Ground pond, Ground feeder) {
            this.pond = pond;
            this.feeder = feeder;
        }

        /** Returns the places of so many animals, an even number; each place once. */
        abstract List<Place> places(int count);

        Place facingThePond(Vec3 feet) {
            return Place.facing(feet, this.pond.nearest(feet, feet.y));
        }

        private static boolean isInRing(Ground goal, Vec3 place) {
            double blocks = goal.blocksTo(place);
            return blocks >= RING_FROM && blocks <= RING_TO;
        }

        /**
         * Picks some of the places, so that a small crowd is spread over the same ground as a large
         * one.
         *
         * @param step how many places lie from one pick to the next; it shares no factor with the
         *     number of the places, so no place comes twice
         */
        private static List<Vec3> spread(List<Vec3> all, int count, int step) {
            List<Vec3> picked = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                picked.add(all.get(i * step % all.size()));
            }
            return picked;
        }

        /** Adds so many places at even gaps, from one side of the paddock to the other. */
        private static void addRow(List<Vec3> places, double z, int count) {
            double gap = (double) (LAST + 1 - FIRST) / count;
            for (int i = 0; i < count; i++) {
                places.add(new Vec3(FIRST + (i + 0.5) * gap, FLOOR_Y, z));
            }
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

        /** Returns how far the middle of its nearest block is, on the level. */
        double blocksTo(Vec3 place) {
            Vec3 middle = this.nearest(place, place.y);
            return Math.hypot(place.x - middle.x, place.z - middle.z);
        }

        /** Returns the middle of its nearest block, at a height. */
        Vec3 nearest(Vec3 place, double y) {
            return new Vec3(
                    Mth.clamp(place.x, this.fromX + 0.5, this.toX + 0.5),
                    y,
                    Mth.clamp(place.z, this.fromZ + 0.5, this.toZ + 0.5));
        }
    }

    // One run.

    /** One animal, and what it did in the interval. */
    private static final class Subject {
        private final Dinosaur animal;
        private final Vec3 start;
        private double walkedBlocks;
        private int idleTicks;
        private float hunger;
        private float thirst;
        private int meals;
        private int drinks;

        // For the line of an animal that is left.

        private boolean isWalking;
        private int walks;
        private int walkTicks;
        private int order;
        private int triesLeft = OrderProgress.TRIES;
        private boolean hasNoWay;
        private int orders;
        private int triesUsed;
        private int noWays;
        private int waterTicks;
        private int feederTicks;
        private int huntTicks;

        Subject(Dinosaur animal, Vec3 start) {
            this.animal = animal;
            this.start = start;
        }

        /** Takes the bars from which the next meal and the next drink count. */
        void noteBars() {
            this.hunger = DinoNeedsUtils.getCurrentHunger(this.animal);
            this.thirst = DinoNeedsUtils.getCurrentThirst(this.animal);
        }

        void tick() {
            if (this.animal.getEntityData().get(Dinosaur.ACTIVITY) == DinoActivity.IDLE.id()) {
                this.idleTicks++;
            }
            this.noteWalk();
            this.noteOrder();
            this.waterTicks += this.knows(MemoryModuleTypeInit.HAS_FOUND_WATER.get()) ? 1 : 0;
            this.feederTicks += this.knows(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get()) ? 1 : 0;
            this.huntTicks += this.knows(MemoryModuleTypeInit.HUNTING.get()) ? 1 : 0;
            // Only food and water raise a bar.
            float lastHunger = this.hunger;
            float lastThirst = this.thirst;
            this.noteBars();
            this.meals += this.hunger > lastHunger ? 1 : 0;
            this.drinks += this.thirst > lastThirst ? 1 : 0;
        }

        private void noteWalk() {
            boolean walksNow = !this.animal.getNavigation().isDone();
            if (walksNow) {
                this.walkTicks++;
                this.walks += this.isWalking ? 0 : 1;
                this.walkedBlocks +=
                        this.animal
                                .position()
                                .subtract(this.animal.oldPosition())
                                .horizontalDistance();
            }
            this.isWalking = walksNow;
        }

        /** Counts the orders of its walks, the tries that they used and those with no way. */
        private void noteOrder() {
            OrderProgress progress = this.animal.orderProgress();
            if (progress.order() == 0) {
                // It had no order yet, so it has no tries either.
                return;
            }
            boolean isNew = progress.order() != this.order;
            if (isNew) {
                this.orders++;
                this.order = progress.order();
                this.triesLeft = OrderProgress.TRIES;
            }
            this.triesUsed += Math.max(0, this.triesLeft - progress.triesLeft());
            this.triesLeft = progress.triesLeft();
            boolean isNoWay = progress.answer() == Answer.NO_WAY;
            this.noWays += isNoWay && (isNew || !this.hasNoWay) ? 1 : 0;
            this.hasNoWay = isNoWay;
        }

        boolean hasWalked() {
            return this.walkedBlocks >= WALKED_BLOCKS;
        }

        boolean hasDrunk() {
            return this.drinks > 0;
        }

        boolean hasEaten() {
            return this.meals > 0;
        }

        boolean knows(MemoryModuleType<?> memory) {
            return BrainUtil.hasMemory(this.animal, memory);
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
            List<Place> places = this.scene.paddock.places(this.count);
            this.helper.assertTrue(
                    places.stream().distinct().count() == this.count,
                    "not " + this.count + " different places: " + places);
            for (Place place : places) {
                Dinosaur animal =
                        WalkScenes.hatch(this.helper, this.scene.species.get(), place.feet);
                WalkScenes.face(animal, place.yaw);
                animal.setStartingNeeds(
                        (float) (DinoNeedsUtils.getMaxHunger(animal) * this.scene.hungerShare),
                        (float) (DinoNeedsUtils.getMaxThirst(animal) * this.scene.thirstShare),
                        DinoNeedsUtils.getCurrentStamina(animal));
                this.subjects.add(new Subject(animal, place.feet));
            }
        }

        private void tick() {
            int now = this.ticks++ - LandPathGameTests.STAND_TICKS;
            if (now > INTERVAL_TICKS) {
                // A failed test ticks once more, and an error in that tick would hide its failure.
                return;
            }
            Work work = BrainCount.takeWork();
            this.stockFeeder();
            if (now == 0) {
                this.livingAtStart = this.living();
                this.subjects.forEach(Subject::noteBars);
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
            this.reportLeft();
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
            return this.countOf(Subject::hasWalked);
        }

        private long drinkers() {
            return this.countOf(Subject::hasDrunk);
        }

        private long eaters() {
            return this.countOf(Subject::hasEaten);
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

        // The animals that are left.

        /** Writes a line for each animal that did not do what the scene asks of it. */
        private void reportLeft() {
            for (int i = 0; i < this.subjects.size(); i++) {
                Subject subject = this.subjects.get(i);
                if (!this.didItsPart(subject)) {
                    String line =
                            String.join(
                                    ",",
                                    json("\"run\":\"%s\"", this.label),
                                    json("\"scene\":\"%s\"", this.scene.id),
                                    json("\"animals\":%d,\"animal\":%d", this.count, i),
                                    this.placeOf(subject),
                                    this.goalsOf(subject),
                                    needsOf(subject),
                                    this.walkOf(subject),
                                    pastOf(subject));
                    Constants.LOG.info("{} {}", LEFT_PREFIX, "{" + line + "}");
                }
            }
        }

        private boolean didItsPart(Subject subject) {
            return switch (this.scene) {
                case CALM_GALLIMIMUS, CALM_TRICERATOPS -> subject.hasWalked();
                case HUNGRY_THIRSTY_VELOCIRAPTORS -> subject.hasDrunk() && subject.hasEaten();
                case NIGHT_TYRANNOSAURUS -> subject.animal.isResting();
                case SEARCHING_TRICERATOPS -> subject.hasDrunk();
            };
        }

        /** Where it began and where it is, on the scale of the field, and who stands near it. */
        private String placeOf(Subject subject) {
            Dinosaur animal = subject.animal;
            Vec3 here = this.helper.relativeVec(animal.position());
            double nearest = Double.MAX_VALUE;
            int close = 0;
            for (Subject other : this.subjects) {
                double blocks = other.animal.position().distanceTo(animal.position());
                if (other != subject) {
                    nearest = Math.min(nearest, blocks);
                    close += blocks < CLOSE_BLOCKS ? 1 : 0;
                }
            }
            return json(
                    "\"species\":\"%s\",\"start\":[%.2f,%.2f],\"place\":[%.2f,%.2f],"
                            + "\"body_yaw\":%.0f,\"nearest_animal\":%.2f,\"animals_within_3\":%d",
                    EntityType.getKey(animal.getType()).getPath(),
                    subject.start.x,
                    subject.start.z,
                    here.x,
                    here.z,
                    Mth.wrapDegrees(animal.yBodyRot),
                    nearest,
                    close);
        }

        /**
         * How far its two goals are. A drink needs the feet within 2.24 blocks of the middle of its
         * water, at most 40 degrees off the facing of the body. A meal needs the side of the body
         * within 2 blocks of the middle of the feeder, and half a block more for each further block
         * column of the body.
         */
        private String goalsOf(Subject subject) {
            Dinosaur animal = subject.animal;
            Vec3 here = this.helper.relativeVec(animal.position());
            Vec3 water =
                    this.helper.absoluteVec(this.scene.paddock.pond.nearest(here, FLOOR_Y - 0.5));
            Vec3 way = water.subtract(animal.position());
            double yawToWater = Math.toDegrees(Math.atan2(-way.x, way.z));
            BlockPos feeder = this.helper.absolutePos(this.feederPos());
            Vec3 food = Vec3.atCenterOf(feeder);
            long now = this.helper.getLevel().getGameTime();
            return json(
                    "\"feet_to_water\":%.2f,\"body_to_water\":%.2f,\"degrees_off_water\":%.0f,"
                            + "\"body_to_feeder\":%.2f,\"can_eat_here\":%b,"
                            + "\"failed_water_blocks\":%d,\"is_feeder_failed\":%b",
                    way.length(),
                    Math.sqrt(animal.bodyBoxInWorld().distanceToSqr(water)),
                    Math.abs(Mth.wrapDegrees(yawToWater - animal.yBodyRot)),
                    Math.sqrt(animal.bodyBoxInWorld().distanceToSqr(food)),
                    EatFromMeatFeeder.inReach(animal, feeder),
                    this.failedWaterBlocks(animal, now),
                    animal.failedGoals().isFailedFeeder(feeder, now));
        }

        private int failedWaterBlocks(Dinosaur animal, long now) {
            Ground pond = this.scene.paddock.pond;
            int failed = 0;
            for (BlockPos pos :
                    BlockPos.betweenClosed(pond.first(FLOOR_Y - 1), pond.last(FLOOR_Y - 1))) {
                BlockPos water = this.helper.absolutePos(pos);
                failed += animal.failedGoals().isFailedWater(water, now) ? 1 : 0;
            }
            return failed;
        }

        private static String needsOf(Subject subject) {
            Dinosaur animal = subject.animal;
            return json(
                    "\"thirst\":%.2f,\"hunger\":%.2f,\"stamina\":%.2f,\"activity\":%d,"
                            + "\"is_thirsty\":%b,\"is_hungry\":%b,\"is_hunting\":%b,"
                            + "\"is_drinking\":%b,\"is_eating\":%b,\"is_resting\":%b,"
                            + "\"knows_water\":%b,\"knows_feeder\":%b",
                    subject.thirst / DinoNeedsUtils.getMaxThirst(animal),
                    subject.hunger / DinoNeedsUtils.getMaxHunger(animal),
                    DinoNeedsUtils.getCurrentStamina(animal) / DinoNeedsUtils.getMaxStamina(animal),
                    animal.getEntityData().get(Dinosaur.ACTIVITY),
                    subject.knows(MemoryModuleTypeInit.IS_THIRSTY.get()),
                    subject.knows(MemoryModuleTypeInit.IS_HUNGRY.get()),
                    subject.knows(MemoryModuleTypeInit.HUNTING.get()),
                    subject.knows(MemoryModuleTypeInit.IS_DRINKING.get()),
                    subject.knows(MemoryModuleTypeInit.IS_EATING.get()),
                    animal.isResting(),
                    subject.knows(MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                    subject.knows(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get()));
        }

        /** Its walk now: the target, the path and the order. */
        private String walkOf(Subject subject) {
            Dinosaur animal = subject.animal;
            WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
            BlockPos goal =
                    walk == null
                            ? null
                            : this.helper.relativePos(walk.getTarget().currentBlockPosition());
            SearchControl search = SearchControl.of(animal);
            return json(
                    "\"walk_target\":%s,\"has_path\":%b,\"is_need_walk\":%b,"
                            + "\"last_search\":\"%s\",\"cannot_reach\":%b,\"order\":\"%s\","
                            + "\"tries_left\":%d,\"stuck_rung\":\"%s\"",
                    goal == null ? "null" : json("[%d,%d]", goal.getX(), goal.getZ()),
                    !animal.getNavigation().isDone(),
                    NeedWalkNavigation.isOnNeedWalk(animal),
                    search == null ? "" : search.lastResult(),
                    subject.knows(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE),
                    animal.orderProgress().answer(),
                    animal.orderProgress().triesLeft(),
                    animal.ownMoveControl().stuckRung());
        }

        /** What it did in the whole interval. */
        private static String pastOf(Subject subject) {
            return json(
                    "\"thirst_rises\":%d,\"hunger_rises\":%d,\"walks\":%d,\"walk_ticks\":%d,"
                            + "\"walked_blocks\":%.1f,\"orders\":%d,\"tries_used\":%d,"
                            + "\"orders_with_no_way\":%d,\"ticks_knows_water\":%d,"
                            + "\"ticks_knows_feeder\":%d,\"ticks_hunting\":%d",
                    subject.drinks,
                    subject.meals,
                    subject.walks,
                    subject.walkTicks,
                    subject.walkedBlocks,
                    subject.orders,
                    subject.triesUsed,
                    subject.noWays,
                    subject.waterTicks,
                    subject.feederTicks,
                    subject.huntTicks);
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
