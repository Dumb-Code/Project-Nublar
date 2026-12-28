package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.Codec;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.CalfDistance;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdNeeds;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the companion of a young animal (F2.2, D736): which one it picks, and that the two
 * walk and lie side by side. Run a test with {@code /test run projectnublar:<name>}, where the name
 * is the method name in lower case.
 *
 * <p>The set-up is that of {@link BabyGameTests}: each test has an environment of its own, which
 * puts the day time back, and a mother has no AI, because the test moves her.
 */
public final class CompanionGameTests {
    /** The ticks between two picks, the default of {@code companion.pick_interval_ticks}. */
    private static final int PICK_TICKS = 200;

    /** The most entries of a pick, the default of {@code companion.pick_candidates}. */
    private static final int PICK_ENTRIES = 8;

    /** A few checks of the link, which come once per second. */
    private static final int CHECKS_TICKS = 60;

    /** The time after dusk at which a day-active animal sleeps: its window is 16,000 to 24,000. */
    private static final int NIGHT = 17_000;

    /** A day time outside of that window. */
    private static final int MORNING = 1_000;

    /** The step of the mother: slower than the walk of a Triceratops hatchling. */
    private static final double MOTHER_STEP = 0.035;

    /** The ticks in which the calves come from single file to one line behind the mother. */
    private static final int LINE_UP_TICKS = 200;

    /** The ticks on the way in which the places are measured: 14 blocks of the mother. */
    private static final int MEASURE_TICKS = 400;

    /** The walk to the rest place takes at most 200 ticks, and an animal sits 69 ticks first. */
    private static final int LIE_DOWN_TICKS = 300;

    /** The mother goes 28 blocks, after the 100 ticks at most in which the companion lies down. */
    private static final int LONG_WALK_TICKS = 900;

    private CompanionGameTests() {
        throw new AssertionError("No CompanionGameTests instances");
    }

    // The pick.

    /** The one of 0.30 is nearer in age to the one of 0.12, which stands farther away. */
    public static void
            threeYoungGallimimusAreLinkedWithin400TicksTheClosestInAgeFirstAndTheLinksSurviveAReload(
                    GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        List<Dinosaur> young = new ArrayList<>();
        young.add(youngAt(helper, type, 0.10, 10.5, 12.5));
        young.add(youngAt(helper, type, 0.12, 4.5, 12.5));
        young.add(youngAt(helper, type, 0.30, 12.5, 15.5));
        young.forEach(CompanionGameTests::wake);
        List<UUID> ids = young.stream().map(Dinosaur::getUUID).toList();
        List<UUID> expected = List.of(ids.get(1), ids.get(0), ids.get(1));
        helper.startSequence()
                .thenWaitUntil(() ->
                        young.forEach(animal ->
                                helper.assertTrue(
                                        animal.companion().id() != null,
                                        animal + " has no companion")))
                .thenExecute(() -> {
                    helper.assertTrue(
                            helper.getTick() <= 2 * PICK_TICKS, "tick " + helper.getTick());
                    assertCompanions(helper, young, expected, "after the pick");
                    reload(helper, type, young);
                    assertCompanions(helper, young, expected, "after the load");
                })
                .thenExecuteAfter(
                        CHECKS_TICKS,
                        () -> {
                            assertCompanions(helper, young, expected, "some checks later");
                            for (Dinosaur animal : young) {
                                helper.assertTrue(
                                        animal.saveContainer()
                                                .get("companion_apart_since", Codec.LONG)
                                                .isEmpty(),
                                        animal + " does not find its companion");
                            }
                        })
                .thenSucceed();
    }

    private static void assertCompanions(
            GameTestHelper helper, List<Dinosaur> young, List<UUID> expected, String when) {
        for (int i = 0; i < young.size(); i++) {
            helper.assertValueEqual(
                    young.get(i).companion().id(),
                    expected.get(i),
                    "the companion of young " + i + " " + when);
        }
    }

    /** Saves all of them, takes them out of the world and loads them at their places. */
    private static void reload(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, List<Dinosaur> young) {
        List<CompoundTag> saves = young.stream().map(animal -> saveWithId(helper, animal)).toList();
        List<BlockPos> places =
                young.stream()
                        .map(animal -> BlockPos.containing(helper.relativeVec(animal.position())))
                        .toList();
        young.forEach(Dinosaur::discard);
        for (int i = 0; i < saves.size(); i++) {
            young.set(i, HerdGameTests.loadDinosaur(helper, type, saves.get(i), places.get(i)));
        }
    }

    /** The save of an animal that comes back as the same one, as from its chunk. */
    private static CompoundTag saveWithId(GameTestHelper helper, Dinosaur animal) {
        CompoundTag saved = GrowthGameTests.save(helper, animal);
        saved.store(Entity.TAG_UUID, UUIDUtil.CODEC, animal.getUUID());
        return saved;
    }

    /**
     * Nine pigs come before the other young in the memory of its senses. The first pick reads eight
     * entries and finds no young; the second one, 200 ticks later, reads the last two.
     */
    public static void aPickReadsAtMostEightEntries(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur young = youngAt(helper, type, 0.2, 12.5, 12.5);
        Dinosaur other = youngAt(helper, type, 0.2, 17.5, 12.5);
        List<LivingEntity> near = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            near.add(
                    helper.spawnWithNoFreeWill(
                            EntityTypes.PIG, new BlockPos(11 + i % 3, 1, 10 + i / 3)));
        }
        near.add(other);
        CountingList counted = new CountingList(near);
        BrainUtil.setMemory(young, MemoryModuleType.NEAREST_LIVING_ENTITIES, counted);

        long now = helper.getLevel().getGameTime();
        tickCompanion(young, now, PICK_TICKS);
        helper.assertValueEqual(counted.reads, PICK_ENTRIES, "the entries that one pick read");
        helper.assertTrue(young.companion().id() == null, "it found the tenth animal at once");

        tickCompanion(young, now + PICK_TICKS, PICK_TICKS);
        helper.assertValueEqual(counted.reads, 10, "the entries that two picks read");
        helper.assertValueEqual(young.companion().id(), other.getUUID(), "its companion");
        helper.succeed();
    }

    /**
     * The first pick reads eight of nine entries: seven pigs and a young that is much older. Then
     * the senses see one pig less, so each entry has another place. The second pick still reads the
     * ninth one, the closest in age.
     */
    public static void aPickGoesOnWithItsListWhenTheMemoryChanges(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur young = youngAt(helper, type, 0.1, 12.5, 12.5);
        Dinosaur older = youngAt(helper, type, 0.4, 16.5, 12.5);
        Dinosaur closest = youngAt(helper, type, 0.1, 17.5, 12.5);
        List<LivingEntity> near = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            near.add(
                    helper.spawnWithNoFreeWill(
                            EntityTypes.PIG, new BlockPos(11 + i % 3, 1, 10 + i / 3)));
        }
        near.add(older);
        near.add(closest);
        BrainUtil.setMemory(young, MemoryModuleType.NEAREST_LIVING_ENTITIES, List.copyOf(near));
        long now = helper.getLevel().getGameTime();
        tickCompanion(young, now, PICK_TICKS);
        helper.assertTrue(young.companion().id() == null, "it took one before it saw all");

        near.removeFirst().discard();
        BrainUtil.setMemory(young, MemoryModuleType.NEAREST_LIVING_ENTITIES, List.copyOf(near));
        tickCompanion(young, now + PICK_TICKS, PICK_TICKS);

        helper.assertValueEqual(young.companion().id(), closest.getUUID(), "its companion");
        helper.succeed();
    }

    /** The next one of the list walks away between two picks. The one behind it still counts. */
    public static void aPickGoesOnPastOneThatHasWalkedAway(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur young = youngAt(helper, type, 0.1, 12.5, 12.5);
        List<LivingEntity> near = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            near.add(
                    helper.spawnWithNoFreeWill(
                            EntityTypes.PIG, new BlockPos(11 + i % 3, 1, 10 + i / 3)));
        }
        LivingEntity walker = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(16, 1, 12));
        near.add(walker);
        Dinosaur closest = youngAt(helper, type, 0.1, 17.5, 12.5);
        near.add(closest);
        BrainUtil.setMemory(young, MemoryModuleType.NEAREST_LIVING_ENTITIES, near);
        long now = helper.getLevel().getGameTime();
        tickCompanion(young, now, PICK_TICKS);
        helper.assertTrue(young.companion().id() == null, "it took one before it saw all");

        walker.setPos(walker.position().add(20, 0, 0));
        tickCompanion(young, now + PICK_TICKS, PICK_TICKS);

        helper.assertValueEqual(young.companion().id(), closest.getUUID(), "its companion");
        helper.succeed();
    }

    /** The memory of the animals near, which counts how many of them a pick looks at. */
    private static final class CountingList extends AbstractList<LivingEntity> {
        private final List<LivingEntity> entities;
        private int reads;

        private CountingList(List<LivingEntity> entities) {
            this.entities = entities;
        }

        @Override
        public LivingEntity get(int index) {
            this.reads++;
            return this.entities.get(index);
        }

        @Override
        public int size() {
            return this.entities.size();
        }
    }

    /**
     * The companion of a young dies. The young picks the other one, and when that one grows past
     * half, it has none.
     */
    public static void aYoungWhoseCompanionDiesOrGrowsUpLosesItAndPicksAnotherOne(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur young = youngAt(helper, type, 0.2, 12.5, 12.5);
        Dinosaur first = youngAt(helper, type, 0.2, 16.5, 12.5);
        Dinosaur second = youngAt(helper, type, 0.4, 14.5, 12.5);
        link(helper, young, List.of(second, first));
        helper.assertValueEqual(young.companion().id(), first.getUUID(), "the first companion");

        first.hurtServer(
                helper.getLevel(), helper.getLevel().damageSources().genericKill(), 1_000F);
        helper.assertTrue(first.isDeadOrDying(), "the companion is alive");
        long now = helper.getLevel().getGameTime() + 2 * PICK_TICKS;
        tickCompanion(young, now, 20);
        helper.assertFalse(
                first.getUUID().equals(young.companion().id()), "its companion is a dead animal");
        tickCompanion(young, now + 20, PICK_TICKS);
        helper.assertValueEqual(young.companion().id(), second.getUUID(), "the second companion");

        second.setGrowthFraction(0.6);
        tickCompanion(young, now + 20 + PICK_TICKS, 2 * PICK_TICKS);
        helper.assertTrue(young.companion().id() == null, "its companion is past half grown");
        helper.succeed();
    }

    // The walk side by side.

    /**
     * Two calves stand behind their mother in single file. She walks off, and the rear one comes up
     * to the side of the front one, so they walk in one line behind her.
     */
    public static void twoTriceratopsCalvesOfOneMotherWalkAtHerSideSideBySide(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur mother =
                BabyGameTests.parentAt(
                        helper, EntityInit.TRICERATOPS.get(), BabyGameTests.at(9.5, 12.5));
        Dinosaur front = calfAt(helper, mother, 0.30, 5.5, 12.5);
        Dinosaur rear = calfAt(helper, mother, 0.32, 1.5, 12.5);
        link(helper, front, List.of(rear));
        link(helper, rear, List.of(front));
        List<Dinosaur> calves = List.of(front, rear);
        double startX = front.getX();
        int[] abreast = new int[1];
        wake(front);
        wake(rear);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(LINE_UP_TICKS, () -> step(mother))
                .thenExecuteFor(
                        MEASURE_TICKS,
                        () -> {
                            step(mother);
                            assertBesideMother(helper, calves, mother);
                            abreast[0] += isAbreast(front, rear) ? 1 : 0;
                        })
                .thenExecute(() -> {
                    BabyGameTests.assertWalked(helper, front, startX, 14);
                    BabyGameTests.assertWalked(helper, rear, startX, 14);
                    helper.assertTrue(
                            abreast[0] >= 0.8 * MEASURE_TICKS,
                            "side by side in only " + abreast[0] + " of " + MEASURE_TICKS);
                })
                .thenSucceed();
    }

    /**
     * Two calves have the same companion: each takes a side of its own. The last one starts 9.5
     * blocks behind the mother: a young goes to a side only within 10 blocks of its adult.
     */
    public static void twoYoungOfOneCompanionWalkOnBothItsSides(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur mother =
                BabyGameTests.parentAt(
                        helper, EntityInit.TRICERATOPS.get(), BabyGameTests.at(11.5, 12.5));
        Dinosaur middle = calfAt(helper, mother, 0.3, 8, 12.5);
        Dinosaur first = calfAt(helper, mother, 0.31, 5, 12.5);
        Dinosaur second = calfAt(helper, mother, 0.32, 2, 12.5);
        link(helper, middle, List.of(first));
        link(helper, first, List.of(middle));
        link(helper, second, List.of(middle));
        List<Dinosaur> calves = List.of(middle, first, second);
        int[] inOneLine = new int[1];
        String[] places = new String[1];
        calves.forEach(CompanionGameTests::wake);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(LINE_UP_TICKS, () -> step(mother))
                .thenExecuteFor(
                        MEASURE_TICKS,
                        () -> {
                            step(mother);
                            assertBesideMother(helper, calves, mother);
                            boolean areOnBothSides =
                                    (first.getZ() - middle.getZ()) * (second.getZ() - middle.getZ())
                                            < 0;
                            if (areOnBothSides
                                    && isAbreast(middle, first)
                                    && isAbreast(middle, second)) {
                                inOneLine[0]++;
                            } else {
                                places[0] =
                                        "tick "
                                                + helper.getTick()
                                                + ": first "
                                                + first.position().subtract(middle.position())
                                                + ", second "
                                                + second.position().subtract(middle.position());
                            }
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                inOneLine[0] >= 0.8 * MEASURE_TICKS,
                                "three in a line in only "
                                        + inOneLine[0]
                                        + " of "
                                        + MEASURE_TICKS
                                        + ", the last time not at "
                                        + places[0]))
                .thenSucceed();
    }

    /**
     * The companion faces east and stands 3.8 blocks south of the mother: it starts to walk at 4.
     * The calf comes from the south-west and goes to the north side, between the two.
     */
    public static void aCalfWalksToTheSideThatIsNearerToItsMother(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur mother =
                BabyGameTests.parentAt(
                        helper, EntityInit.TRICERATOPS.get(), BabyGameTests.at(14.5, 8.7));
        Dinosaur companion = calfAt(helper, mother, 0.30, 14.5, 12.5);
        Dinosaur calf = calfAt(helper, mother, 0.32, 9.5, 15.5);
        link(helper, companion, List.of(calf));
        link(helper, calf, List.of(companion));
        wake(companion);
        wake(calf);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double north = companion.getZ() - calf.getZ();
                    double east = calf.getX() - companion.getX();
                    helper.assertTrue(
                            north >= 1.15 && north <= 3.25 && Math.abs(east) <= 1.25,
                            "the calf is " + north + " north and " + east + " east");
                })
                .thenSucceed();
    }

    /**
     * By day the companion is tired and lies down. The mother walks on, and the calf goes with her.
     */
    public static void aCalfLeavesACompanionThatLiesDownAndStaysWithItsMother(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur mother =
                BabyGameTests.parentAt(
                        helper, EntityInit.TRICERATOPS.get(), BabyGameTests.at(9.5, 12.5));
        Dinosaur companion = calfAt(helper, mother, 0.30, 5.5, 12.5);
        Dinosaur calf = calfAt(helper, mother, 0.32, 1.5, 12.5);
        link(helper, companion, List.of(calf));
        link(helper, calf, List.of(companion));
        wake(companion);
        wake(calf);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertIsBeside(helper, calf, companion))
                .thenExecuteFor(
                        LONG_WALK_TICKS,
                        () -> {
                            DinoNeedsUtils.setCurrentStamina(companion, 1F);
                            BrainUtil.setMemory(
                                    companion, MemoryModuleTypeInit.IS_TIRED.get(), true);
                            if (companion.isResting()) {
                                step(mother);
                            }
                        })
                .thenExecuteAfter(
                        LINE_UP_TICKS,
                        () -> {
                            helper.assertTrue(
                                    companion.distanceTo(mother) > 20,
                                    "the mother is still near the companion");
                            BabyGameTests.assertDistance(helper, calf, mother, 1, 8);
                        })
                .thenSucceed();
    }

    /**
     * The companion of a calf follows another mother, which walks away. The calf stays with its own
     * mother, who stands.
     */
    public static void aCalfDoesNotGoAlongWithTheCompanionOfAnotherMother(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur mother = BabyGameTests.parentAt(helper, type, BabyGameTests.at(9.5, 7.5));
        Dinosaur calf = calfAt(helper, mother, 0.30, 5.5, 7.5);
        Dinosaur otherMother = BabyGameTests.parentAt(helper, type, BabyGameTests.at(9.5, 16.5));
        Dinosaur companion = calfAt(helper, otherMother, 0.30, 5.5, 13.5);
        link(helper, calf, List.of(companion));
        double startX = companion.getX();
        wake(calf);
        wake(companion);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        LINE_UP_TICKS + MEASURE_TICKS,
                        () -> {
                            step(otherMother);
                            helper.assertTrue(
                                    calf.distanceTo(mother) <= 6,
                                    "the calf is "
                                            + calf.distanceTo(mother)
                                            + " blocks from its mother");
                        })
                .thenExecute(() -> BabyGameTests.assertWalked(helper, companion, startX, 14))
                .thenSucceed();
    }

    /**
     * A calf walks beside its companion. The chunk of the companion unloads and loads again, so it
     * is another object. The calf keeps the link, but it is at no side until it chooses one: only
     * then it makes sure that the companion does not walk beside the calf itself.
     */
    public static void aCompanionThatLoadsAgainIsAtNoOldSide(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur mother = BabyGameTests.parentAt(helper, type, BabyGameTests.at(12.5, 12.5));
        Dinosaur companion = calfAt(helper, mother, 0.30, 8.5, 12.5);
        Dinosaur calf = calfAt(helper, mother, 0.32, 4.5, 12.5);
        link(helper, companion, List.of(calf));
        link(helper, calf, List.of(companion));
        wake(companion);
        wake(calf);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertIsBeside(helper, calf, companion))
                .thenExecute(() -> {
                    calf.setNoAi(true);
                    CompoundTag saved = saveWithId(helper, companion);
                    companion.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                    Dinosaur loaded =
                            HerdGameTests.loadDinosaur(helper, type, saved, new BlockPos(8, 1, 12));

                    tickCompanion(calf, helper.getLevel().getGameTime(), CHECKS_TICKS);

                    helper.assertValueEqual(
                            calf.companion().id(), loaded.getUUID(), "the companion of the calf");
                    helper.assertTrue(
                            calf.companion().besideOf() == null, "it kept the side of before");
                })
                .thenSucceed();
    }

    private static void assertIsBeside(GameTestHelper helper, Dinosaur calf, Dinosaur companion) {
        helper.assertTrue(calf.companion().besideOf() == companion, "the calf is not at its side");
    }

    /** The mother walks to the east, so two calves in one line have about the same x. */
    private static boolean isAbreast(Dinosaur one, Dinosaur other) {
        double beside = Math.abs(one.getZ() - other.getZ());
        return Math.abs(one.getX() - other.getX()) <= 1.25 && beside >= 1.15 && beside <= 3.25;
    }

    private static void assertBesideMother(
            GameTestHelper helper, List<Dinosaur> calves, Dinosaur mother) {
        for (Dinosaur calf : calves) {
            double distance = calf.distanceTo(mother);
            helper.assertTrue(
                    distance <= 10, calf + " is " + distance + " blocks behind its mother");
            helper.assertFalse(
                    calf.bodyBoxInWorld().intersects(mother.bodyBoxInWorld()),
                    calf + " stands in its mother");
        }
    }

    private static void step(Dinosaur mother) {
        mother.setPos(mother.position().add(MOTHER_STEP, 0, 0));
    }

    // The rest side by side.

    /**
     * Two calves stand 7 blocks apart when their sleep window begins, and their mother 8 blocks
     * away. One lies down at once, because the other one comes to its side. Neither walks to the
     * mother or strolls instead.
     */
    public static void atNightTheyLieSideBySide(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur mother =
                BabyGameTests.parentAt(
                        helper, EntityInit.TRICERATOPS.get(), BabyGameTests.at(12.5, 20.5));
        Dinosaur one = calfAt(helper, mother, 0.30, 9, 12.5);
        Dinosaur other = calfAt(helper, mother, 0.32, 16, 12.5);
        link(helper, one, List.of(other));
        link(helper, other, List.of(one));
        List<Dinosaur> calves = List.of(one, other);
        List<Vec3> starts = calves.stream().map(Dinosaur::position).toList();
        // Strolls are allowed: a stroll must not take the place of the walk to the companion.
        calves.forEach(calf -> {
            BrainUtil.clearMemory(calf, MemoryModuleTypeInit.BRAIN_OVERRIDE.get());
            calf.setNoAi(false);
        });
        helper.setTime(NIGHT);
        ChunkLoadWatch.guard(helper);
        // Before the first tick on the ground no animal can lie down, so they may still follow
        // then.
        Set<Dinosaur> sleepy = new HashSet<>();
        helper.onEachTick(() -> {
            for (Dinosaur calf : calves) {
                if (calf.companion().walksToRest() || calf.isSitting()) {
                    sleepy.add(calf);
                }
                if (sleepy.contains(calf)) {
                    BabyGameTests.assertDoesNotFollow(helper, calf, mother);
                }
            }
        });
        helper.startSequence()
                .thenWaitUntil(() ->
                        calves.forEach(
                                calf -> helper.assertTrue(calf.isResting(), calf + " is awake")))
                .thenExecute(() -> {
                    helper.assertTrue(
                            helper.getTick() <= LIE_DOWN_TICKS, "tick " + helper.getTick());
                    assertLieTogether(helper, one, other);
                    double least =
                            Math.min(
                                    one.position().distanceTo(starts.getFirst()),
                                    other.position().distanceTo(starts.getLast()));
                    helper.assertTrue(least <= 1, "both walked, the one less far " + least);
                })
                .thenSucceed();
    }

    /**
     * The first calf is on its way to the side of the other one, which is still awake. That one
     * goes 6 blocks away and then gets sleepy too: they still lie side by side.
     */
    public static void theCalfThatRestsSecondGoesToThePlaceOfTheFirstOne(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur mother =
                BabyGameTests.parentAt(
                        helper, EntityInit.TRICERATOPS.get(), BabyGameTests.at(12.5, 20.5));
        Dinosaur first = calfAt(helper, mother, 0.30, 8, 12.5);
        Dinosaur second = calfAt(helper, mother, 0.32, 14, 12.5);
        link(helper, first, List.of(second));
        link(helper, second, List.of(first));
        helper.setTime(NIGHT);
        wake(first);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(first.companion().walksToRest(), "it does not walk"))
                .thenIdle(20)
                .thenExecute(() -> {
                    second.setPos(second.position().add(3, 0, -5));
                    wake(second);
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(first.isResting(), "the first one is awake");
                    helper.assertTrue(second.isResting(), "the second one is awake");
                })
                .thenExecute(() -> assertLieTogether(helper, first, second))
                .thenSucceed();
    }

    /** The level distance of two calves that lie side by side. */
    private static void assertLieTogether(GameTestHelper helper, Dinosaur one, Dinosaur other) {
        double apart = one.position().subtract(other.position()).horizontalDistance();
        helper.assertTrue(apart >= 1.15 && apart <= 3, "they lie " + apart + " blocks apart");
    }

    /** A calf on its way to its companion gets an empty thirst bar: it may go to water at once. */
    public static void anEmptyBarEndsTheWalkToTheRest(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur calf = youngAt(helper, type, 0.3, 9, 12.5);
        Dinosaur companion = youngAt(helper, type, 0.3, 16, 12.5);
        link(helper, calf, List.of(companion));
        DinoNeedsUtils.setCurrentThirst(calf, DinoNeedsUtils.getMaxThirst(calf) / 2);
        DinoNeedsUtils.setCurrentHunger(calf, DinoNeedsUtils.getMaxHunger(calf) / 2);
        helper.assertFalse(calf.companion().isReadyToRest(), "it lies down far from it");
        helper.assertTrue(calf.companion().walksToRest(), "it does not walk to its companion");

        DinoNeedsUtils.setCurrentThirst(calf, 0F);

        helper.assertFalse(calf.companion().walksToRest(), "it walks on with an empty bar");
        helper.succeed();
    }

    /**
     * A thirsty calf stands beside water when its sleep window begins, and its companion 7 blocks
     * away. It goes to its companion first, and it does not drink on the way.
     */
    public static void aThirstyCalfGoesToItsCompanionBeforeItDrinks(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        BlockPos water = new BlockPos(7, BabyGameTests.FLOOR_Y - 1, 12);
        helper.setBlock(water, Blocks.WATER);
        Dinosaur calf = youngAt(helper, type, 0.3, 9, 12.5);
        Dinosaur companion = youngAt(helper, type, 0.3, 16, 12.5);
        link(helper, calf, List.of(companion));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> {
                            helper.setTime(NIGHT);
                            DinoNeedsUtils.setCurrentThirst(
                                    calf, DinoNeedsUtils.getMaxThirst(calf) / 2);
                            BrainUtil.setMemory(calf, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
                            BrainUtil.setMemory(
                                    calf,
                                    MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                                    helper.absolutePos(water));
                            // It has not moved yet, and nobody lies down in the air.
                            calf.setOnGround(true);
                            wake(calf);
                            helper.onEachTick(() ->
                                    helper.assertFalse(
                                            calf.isDrinking() && !calf.isResting(),
                                            "it drinks first"));
                        })
                .thenWaitUntil(() -> helper.assertTrue(calf.isResting(), "it is awake"))
                .thenExecute(() -> assertLieTogether(helper, calf, companion))
                .thenSucceed();
    }

    /**
     * The players sleep while a calf is on its way to its companion. In the morning it lies down no
     * more, so it has no way to a rest either.
     */
    public static void theWalkToTheRestEndsWithTheNight(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur calf = youngAt(helper, type, 0.3, 5, 12.5);
        Dinosaur companion = youngAt(helper, type, 0.3, 17, 12.5);
        link(helper, calf, List.of(companion));
        helper.setTime(NIGHT);
        wake(calf);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(calf.companion().walksToRest(), "it does not walk"))
                .thenExecute(() -> helper.setTime(MORNING))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertFalse(calf.companion().walksToRest(), "it still goes");
                            helper.assertFalse(
                                    BrainUtil.hasMemory(calf, MemoryModuleType.WALK_TARGET),
                                    "it has a goal");
                        })
                .thenSucceed();
    }

    /**
     * A calf stands on a block of stone 3 high, right beside its companion on the floor. That is
     * not side by side: it goes down to the other side first.
     */
    public static void aCalfOnAnotherFloorIsNotBesideItsCompanion(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        for (BlockPos pos : BlockPos.betweenClosed(14, 1, 11, 16, 3, 13)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        Dinosaur calf = youngAt(helper, type, 0.3, 9, 12.5);
        Dinosaur companion = youngAt(helper, type, 0.3, 12.5, 12.5);
        double gap = CalfDistance.beside(companion.spacingWidth(), calf.spacingWidth(), true);
        Vec3 bed = helper.absoluteVec(BabyGameTests.at(12.5, 12.5));
        companion.snapTo(bed.x, bed.y, bed.z, 0F, 0F);
        calf.setPos(helper.absoluteVec(BabyGameTests.at(12.5 + gap, 12.5).add(0, 3, 0)));
        link(helper, calf, List.of(companion));

        helper.assertFalse(calf.companion().isReadyToRest(), "it lies down on the stone");
        WalkTarget walk = BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET);
        helper.assertValueEqual(
                walk.getTarget().currentBlockPosition().getY(),
                companion.getBlockY(),
                "the height of its place");
        helper.succeed();
    }

    /**
     * The walk to the rest ends as soon as the young is in the block of its place, here 0.85 blocks
     * from the place itself. It lies down there, and in the morning it strolls again: a walk target
     * that nobody ends would keep it where it is.
     */
    public static void aYoungThatSleptInTheBlockOfItsPlaceWalksAgainInTheMorning(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur young = youngAt(helper, type, 0.3, 9, 12.5);
        Dinosaur companion = youngAt(helper, type, 0.3, 16, 12.5);
        // It looks to the south, so its west side is the place, at x 13.9.
        double gap = CalfDistance.beside(companion.spacingWidth(), young.spacingWidth(), true);
        Vec3 bed = helper.absoluteVec(BabyGameTests.at(13.9 + gap, 12.5));
        companion.snapTo(bed.x, bed.y, bed.z, 0F, 0F);
        BrainUtil.setMemory(companion, MemoryModuleTypeInit.IS_RESTING.get(), true);
        link(helper, young, List.of(companion));

        helper.assertFalse(young.companion().isReadyToRest(), "it lies down far from it");
        WalkTarget walk = BrainUtil.getMemory(young, MemoryModuleType.WALK_TARGET);
        BlockPos goal = walk.getTarget().currentBlockPosition();
        young.setPos(helper.absoluteVec(BabyGameTests.at(13.05, 12.5)));
        double away = walk.getTarget().currentPosition().distanceTo(young.position());
        helper.assertTrue(
                young.blockPosition().equals(goal) && away > 0.8,
                "the scene is wrong: its place is " + away + " blocks away, in " + goal);
        Vec3 start = young.position();
        helper.setTime(NIGHT);
        young.setNoAi(false);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(young.isResting(), "it is awake"))
                .thenExecute(() -> {
                    WalkTarget left = BrainUtil.getMemory(young, MemoryModuleType.WALK_TARGET);
                    helper.assertTrue(
                            left == null || !left.getTarget().currentBlockPosition().equals(goal),
                            "it sleeps with the walk target of its way to the rest");
                    helper.setTime(MORNING);
                    DinoNeedsUtils.setCurrentStamina(young, DinoNeedsUtils.getMaxStamina(young));
                })
                .thenWaitUntil(
                        () -> helper.assertFalse(HerdNeeds.isDown(young), "it does not get up"))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                young.position().distanceTo(start) > 1.5,
                                "it stands still after its sleep"))
                .thenSucceed();
    }

    // The set-up.

    /** A young of no family with no AI yet. */
    private static Dinosaur youngAt(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double growth,
            double x,
            double z) {
        return BabyGameTests.still(helper, type, growth, BabyGameTests.at(x, z));
    }

    /** A calf of a mother with no AI yet, which faces her. */
    private static Dinosaur calfAt(
            GameTestHelper helper, Dinosaur mother, double growth, double x, double z) {
        Dinosaur calf = BabyGameTests.calfOf(helper, mother, growth, BabyGameTests.at(x, z));
        calf.setNoAi(true);
        calf.snapTo(calf.getX(), calf.getY(), calf.getZ(), -90F, 0F);
        calf.setYBodyRot(-90F);
        calf.setYHeadRot(-90F);
        return calf;
    }

    /** It goes nowhere on its own. */
    private static void wake(Dinosaur young) {
        BabyGameTests.stopStrolls(young);
        young.setNoAi(false);
    }

    /**
     * Lets a young with no AI pick its companion now, as its own ticks would do it.
     *
     * @param near the animals in the memory of its senses, the nearest first
     */
    private static void link(GameTestHelper helper, Dinosaur young, List<LivingEntity> near) {
        BrainUtil.setMemory(young, MemoryModuleType.NEAREST_LIVING_ENTITIES, near);
        tickCompanion(young, helper.getLevel().getGameTime(), PICK_TICKS);
        helper.assertTrue(young.companion().id() != null, young + " has no companion");
    }

    /** Makes the ticks from a game time on; in the first {@link #PICK_TICKS} one pick is due. */
    private static void tickCompanion(Dinosaur young, long gameTime, int ticks) {
        for (int i = 0; i < ticks; i++) {
            young.companion().tick(gameTime + i);
        }
    }
}
