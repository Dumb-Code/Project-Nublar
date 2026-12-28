package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdLeading;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecords;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/** The herds, the obstacles and the checks of the GameTests of the journeys (F2.2). */
final class JourneyScenes {
    static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    static final int MIDDLE_ROW = LandPathGameTests.MIDDLE_ROW;

    /** The first row of an arena inside its walls. */
    static final int FIRST_ROW = 1;

    /** The middle of the field. */
    private static final double FIELD_MIDDLE = 56;

    static final float FULL = 100;

    /** The searches of one tick in the environments of the tests about refusals. */
    private static final int PLACES = 4;

    /** The last column of the river on the track, which goes from wall to wall. */
    static final int RIVER_LAST = 29;

    /** The farthest that a member moves between the look of the leader and that of a test. */
    static final double ONE_TICK_BLOCKS = 0.25;

    private JourneyScenes() {}

    /**
     * Says that the ground round the leader of a herd is open, with no fence. Call it before a
     * roaming journey. Vanilla closes each arena with barriers, so it would read as a pen or as not
     * known: there a journey stays inside and never jumps, and the tests of the jumps would be
     * green for the wrong reason. {@link RoomGameTests} has the pens.
     */
    static void openGround(Dinosaur leader) {
        RoomRecords.setForTest(leader, RoomRecord.Result.OPEN);
    }

    // The scenes.

    /** A herd of adults that the test keeps awake and fed, but for the bars that it sets itself. */
    static final class Scene {
        /**
         * A herd that is so far from its start has set off, in blocks. The followers of a small
         * herd stand up to 4 blocks from the middle at the start.
         */
        private static final double SET_OFF_BLOCKS = 12;

        /** The column of the arena in which a leader starts on the track. */
        static final int LEADER_X = 9;

        private final GameTestHelper helper;
        private final Vec3 middle;
        final List<Dinosaur> animalList = new ArrayList<>();
        private final List<Dinosaur> young = new ArrayList<>();

        /** What must hold on every tick now ({@link #always}). */
        private Runnable rule = () -> {};

        /** Hunger and thirst of the animals whose bars the test holds, in percent. */
        private final Map<Dinosaur, float[]> bars = new HashMap<>();

        private Scene(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int count,
                Vec3 middle) {
            LandPathGameTests.setMorning(helper);
            this.helper = helper;
            this.middle = middle;
            for (int i = 0; i < count; i++) {
                // The first one leads: it is the boldest. The others stand behind it in rows.
                double row = Math.ceil(i / 3.0);
                double side = i == 0 ? 0 : 3 * ((i - 1) % 3 - 1);
                Vec3 place = middle.add(-2.5 * row, 0, side);
                this.animalList.add(HerdGameTests.hatch(helper, type, place, i == 0 ? 1 : 0));
            }
            helper.onEachTick(() -> {
                // A test that fails runs one tick more. Then its last step can have taken the
                // animals away, and the check would hide the first message.
                if (!this.leader().isRemoved()) {
                    this.keepBars();
                    this.rule.run();
                }
            });
        }

        /** A herd at the west end of the track, in the middle row. */
        static Scene onTrack(
                GameTestHelper helper, EntityType<? extends Dinosaur> type, int count) {
            return onTrack(helper, type, count, LEADER_X);
        }

        static Scene onTrack(
                GameTestHelper helper, EntityType<? extends Dinosaur> type, int count, int x) {
            return new Scene(helper, type, count, new Vec3(x + 0.5, FLOOR_Y, MIDDLE_ROW + 0.5));
        }

        static Scene inField(
                GameTestHelper helper, EntityType<? extends Dinosaur> type, int count) {
            return inField(helper, type, count, FLOOR_Y);
        }

        static Scene inField(
                GameTestHelper helper, EntityType<? extends Dinosaur> type, int count, int y) {
            return new Scene(helper, type, count, new Vec3(FIELD_MIDDLE, y, FIELD_MIDDLE));
        }

        /** Makes the animals one herd, and fails until they are. */
        void join() {
            ServerLevel level = this.helper.getLevel();
            if (HerdScenes.herdOf(this.animalList) == null) {
                for (Dinosaur animal : this.animalList) {
                    if (!animal.hasGroup()) {
                        new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
                    }
                }
            }
            HerdScenes.assertOneHerd(this.helper, this.animalList);
            // The first tick of its leader gives a herd its area.
            this.helper.assertTrue(
                    Math.abs(this.group().centreX() - this.leader().getX()) < 20,
                    "the herd has no area yet");
            this.helper.assertTrue(
                    GroupManager.isLeader(this.animalList.getFirst()), "another one leads");
            openGround(this.leader());
        }

        DinoGroup group() {
            return GroupManager.groupOf(this.animalList.getFirst());
        }

        Dinosaur leader() {
            return this.animalList.getFirst();
        }

        List<Dinosaur> followers() {
            return this.animalList.subList(1, this.animalList.size());
        }

        Dinosaur follower(int index) {
            return this.animalList.get(index + 1);
        }

        Vec3 middle() {
            return this.middle;
        }

        BlockPos at(int x, int z) {
            return BlockPos.containing(this.middle).offset(x, 0, z);
        }

        SwimLake placeWater(int x, int z) {
            BlockPos place = this.at(x, z);
            return SwimLake.pit(
                    this.helper, place.getX(), place.getX(), place.getZ(), place.getZ(), 1);
        }

        Pig placePig(int x, int z) {
            return this.helper.spawnWithNoFreeWill(EntityTypes.PIG, this.at(x, z));
        }

        /** A young Gallimimus that no adult knows as its own: it takes the nearest that it sees. */
        Dinosaur addYoung(double fraction, double x, double z) {
            return this.addYoung(EntityInit.GALLIMIMUS.get(), fraction, x, z);
        }

        Dinosaur addYoung(
                EntityType<? extends Dinosaur> type, double fraction, double x, double z) {
            Dinosaur animal =
                    BabyGameTests.awake(this.helper, type, fraction, BabyGameTests.at(x, z));
            BabyGameTests.stopStrolls(animal);
            this.young.add(animal);
            return animal;
        }

        /** Puts the leader at a place before a journey begins. */
        void putLeaderAt(double x, double z) {
            this.leader().setPos(this.helper.absoluteVec(new Vec3(x, FLOOR_Y, z)));
        }

        /** Holds the hunger and the thirst of an animal at these shares, in percent. */
        void setBars(Dinosaur animal, float hunger, float thirst) {
            this.bars.put(animal, new float[] {hunger, thirst});
            this.fill(animal, hunger, thirst);
        }

        private void keepBars() {
            for (Dinosaur animal : this.animalList) {
                float[] held = this.bars.get(animal);
                if (held == null) {
                    this.fill(animal, FULL, FULL);
                    continue;
                }
                // A meal ends what the test holds, and so does a whole drink: it fills the bar.
                if (eats(animal)) {
                    held[0] = FULL;
                }
                if (thirst(animal) >= FULL) {
                    held[1] = FULL;
                }
                if (!eats(animal) && !drinks(animal)) {
                    this.fill(animal, held[0], held[1]);
                }
            }
            for (Dinosaur animal : this.young) {
                this.fill(animal, FULL, FULL);
            }
        }

        private void fill(Dinosaur animal, float hunger, float thirst) {
            DinoNeedsUtils.setCurrentHunger(
                    animal, hunger / FULL * DinoNeedsUtils.getMaxHunger(animal));
            DinoNeedsUtils.updateHungryFlag(animal);
            DinoNeedsUtils.setCurrentThirst(
                    animal, thirst / FULL * DinoNeedsUtils.getMaxThirst(animal));
            // As in play, the signal stands until the bar is full. Here it can also begin above the
            // line of 75 %.
            if (thirst < FULL) {
                BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
            } else {
                BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get());
            }
            DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
        }

        /**
         * Checks something on every tick from now on, in place of the check before. A check that
         * fails inside a wait of the test would only be tried again.
         */
        void always(Runnable check) {
            this.rule = check;
        }

        /** Checks each member on every tick from now on. */
        void watch(Consumer<Dinosaur> check) {
            this.helper.onEachTick(
                    () -> this.animalList.stream().filter(Dinosaur::isAlive).forEach(check));
        }

        /** A roaming journey along the track, in legs as in play: its goal has no height. */
        void roamEast() {
            this.roamTo(new Vec3(56.5, Double.NaN, MIDDLE_ROW + 0.5));
        }

        void roamTo(Vec3 goal) {
            Vec3 place = this.helper.absoluteVec(new Vec3(goal.x, 0, goal.z));
            this.helper.assertTrue(
                    LeaderJourney.beginRoam(this.leader(), new Vec3(place.x, goal.y, place.z)),
                    "no journey");
        }

        Phase phase() {
            return this.group().journeyPhase();
        }

        void assertPhase(Phase... expected) {
            Phase now = this.phase();
            this.helper.assertTrue(
                    List.of(expected).contains(now), "the phase of the journey is " + now);
        }

        void assertTravels() {
            this.helper.assertTrue(this.phase() != Phase.NONE, "the herd is on no journey");
        }

        void assertRoams() {
            String what = this.group().describe(this.leader().getUUID());
            this.helper.assertTrue(what.contains("journey ROAM"), "no roaming journey: " + what);
        }

        /** Fails until the leader of a roaming herd is on its way and a follower comes along. */
        void assertSetsOff() {
            this.assertRoams();
            this.assertPhase(Phase.WALKING, Phase.WAITING);
            double leader = this.blocksFromMiddle(this.leader());
            double follower = 0;
            for (Dinosaur animal : this.followers()) {
                follower = Math.max(follower, this.blocksFromMiddle(animal));
            }
            this.helper.assertTrue(
                    leader > SET_OFF_BLOCKS && follower > SET_OFF_BLOCKS / 2,
                    "the leader is " + leader + " blocks from its start, a follower " + follower);
        }

        private double blocksFromMiddle(Dinosaur animal) {
            Vec3 start = this.helper.absoluteVec(this.middle);
            return animal.position().subtract(start).horizontalDistance();
        }

        double blocksFromSlot(Dinosaur member) {
            return this.group().blocksFromSlot(member);
        }

        Entity[] animals() {
            List<Entity> all = new ArrayList<>(this.animalList);
            all.addAll(this.young);
            return all.toArray(Entity[]::new);
        }

        void end() {
            for (Entity animal : this.animals()) {
                animal.discard();
            }
        }
    }

    /** An adult Gallimimus with no herd, and its young. */
    static final class Family {
        private final GameTestHelper helper;
        final Dinosaur adult;
        final Dinosaur young;

        Family(GameTestHelper helper, double x, double z, double youngX, double youngZ) {
            this.helper = helper;
            this.adult =
                    BabyGameTests.parentAt(
                            helper, EntityInit.GALLIMIMUS.get(), BabyGameTests.at(x, z));
            this.adult.setAlone(true);
            this.adult.setNoAi(false);
            this.young =
                    BabyGameTests.calfOf(helper, this.adult, 0.3, BabyGameTests.at(youngX, youngZ));
            helper.onEachTick(() -> {
                DinoNeedsUtils.setCurrentStamina(
                        this.adult, DinoNeedsUtils.getMaxStamina(this.adult));
                DinoNeedsUtils.setCurrentStamina(
                        this.young, DinoNeedsUtils.getMaxStamina(this.young));
            });
        }

        /** Fails until the young has taken its parent: it follows it once it has seen it. */
        void assertTogether() {
            this.helper.assertTrue(this.young.tickCount > 45, "the young has not looked yet");
            this.helper.assertFalse(this.adult.hasGroup(), "the adult has a herd");
        }

        void end() {
            this.adult.discard();
            this.young.discard();
        }
    }

    /**
     * Other animals that stand in the line for a search before the leader comes. A level ticks
     * before its tests, so in one tick the crowd asks for the next one.
     */
    static final class Crowd {
        private final GameTestHelper helper;

        /** So many that the leader is refused in the tick of its first ask and then goes on. */
        private final int size;

        private final List<UUID> waiting = new ArrayList<>();

        /** Makes a crowd that holds the leader back for some ticks. */
        Crowd(GameTestHelper helper, int ticks) {
            this.helper = helper;
            this.size = (ticks + 1) * PLACES;
        }

        /** Those that come new stand behind the leader once it waits. */
        void askForNextTick() {
            while (this.waiting.size() < this.size) {
                this.waiting.add(UUID.randomUUID());
            }
            long next = this.helper.getLevel().getGameTime() + 1;
            this.waiting.removeIf(id -> SearchAdmission.admitAll(id, next, this.gate()));
        }

        void leave() {
            this.waiting.forEach(id -> SearchAdmission.withdraw(id, this.gate()));
            this.waiting.clear();
        }

        private SearchAdmission gate() {
            return SearchAdmission.of(this.helper.getLevel(), PLACES);
        }
    }

    /** Blocks on the floor of the arena. It puts back what was there at the end of the test. */
    static final class Obstacle {
        /** No drops and no neighbour updates: water beside a block that goes must not flow. */
        private static final int REMOVE_FLAGS =
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

        private final GameTestHelper helper;
        private final Map<BlockPos, BlockState> before = new HashMap<>();

        Obstacle(GameTestHelper helper) {
            this.helper = helper;
            helper.runBeforeTestEnd(this::remove);
        }

        /** With neighbour updates, so a fence joins the one beside it. */
        void set(BlockPos pos, Block block) {
            this.before.putIfAbsent(pos, this.helper.getBlockState(pos));
            this.helper.setBlock(pos, block);
        }

        void remove() {
            this.before.forEach((pos, state) ->
                    this.helper
                            .getLevel()
                            .setBlock(this.helper.absolutePos(pos), state, REMOVE_FLAGS));
            this.before.clear();
        }
    }

    /** A closed ring of oak fence on the floor. */
    static Obstacle fenceRing(GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        Obstacle fence = new Obstacle(helper);
        for (int x = firstX; x <= lastX; x++) {
            for (int z = firstZ; z <= lastZ; z++) {
                if (x == firstX || x == lastX || z == firstZ || z == lastZ) {
                    fence.set(new BlockPos(x, FLOOR_Y, z), Blocks.OAK_FENCE);
                }
            }
        }
        return fence;
    }

    /**
     * Gives the Gallimimus bands of a size, and herds of more than that. The environment of the
     * test puts the record back.
     */
    static void swapBands(GameTestHelper helper, int size) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        HerdScenes.swapCapacity(helper, type, 12);
        SpeciesData data = SpeciesRegistry.get(type);
        SpeciesData.Group group = data.group();
        SpeciesData.Group changed =
                new SpeciesData.Group(
                        group.groupSizeMin(),
                        group.groupSizeMax(),
                        group.dominanceWeights(),
                        Optional.of(size),
                        size,
                        group.bandGapBlocks(),
                        group.roamsFreely(),
                        group.pitchOpenBlocks(),
                        group.pitchTightBlocks());
        SpeciesData record =
                new SpeciesData(
                        data.entityType(),
                        data.clade(),
                        data.stats(),
                        changed,
                        data.breeding(),
                        data.growth(),
                        data.behaviour(),
                        data.diet(),
                        data.fossil(),
                        data.movement(),
                        data.look(),
                        data.carriedOver(),
                        data.body(),
                        data.mouth(),
                        data.bodyProfile());
        SpeciesRegistry.replace(HerdGameTests.withRecord(SpeciesRegistry.records(), type, record));
    }

    // What an animal does.

    static Vec3 place(GameTestHelper helper, Entity animal) {
        return helper.relativeVec(animal.position());
    }

    static float thirst(Dinosaur animal) {
        return FULL * DinoNeedsUtils.getCurrentThirst(animal) / DinoNeedsUtils.getMaxThirst(animal);
    }

    static boolean drinks(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    static boolean eats(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_EATING.get());
    }

    static boolean jumps(Dinosaur animal) {
        return animal.getMoveControl() instanceof HerdMoveControl control
                && control.moveOperation() == MoveOperation.JUMP;
    }

    static @Nullable WalkTarget walkOf(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
    }

    /** Moves an entity that something else pulls along. */
    static void drag(Entity entity) {
        entity.setPos(entity.position().add(0.1, 0, 0));
    }

    static List<Outcome> searchesOf(Dinosaur animal) {
        return SearchCount.searches().stream()
                .filter(search -> search.animal().equals(animal.getUUID()))
                .map(SearchCount.Search::outcome)
                .toList();
    }

    static int refusalsOf(Dinosaur animal) {
        return (int) searchesOf(animal).stream().filter(Outcome.REFUSED::equals).count();
    }

    // Checks.

    static void assertDoesNotDrink(GameTestHelper helper, Dinosaur animal) {
        helper.assertFalse(drinks(animal), "it drinks");
        WalkTarget walk = walkOf(animal);
        BlockPos water = BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        helper.assertFalse(
                walk != null && walk.getTarget().currentBlockPosition().equals(water),
                "it walks to the water");
    }

    static void assertDoesNotEat(GameTestHelper helper, Dinosaur animal) {
        helper.assertFalse(eats(animal), "it eats");
        WalkTarget walk = walkOf(animal);
        BlockPos feeder = BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        helper.assertFalse(
                walk != null
                        && feeder != null
                        && walk.getTarget().currentBlockPosition().distManhattan(feeder) == 1,
                "it walks to the feeder");
    }

    static void assertDoesNotWalkTo(GameTestHelper helper, Dinosaur animal, BlockPos place) {
        WalkTarget walk = walkOf(animal);
        helper.assertFalse(
                walk != null && walk.getTarget().currentBlockPosition().equals(place),
                "it walks to the water");
    }

    static void assertDoesNotJump(GameTestHelper helper, Dinosaur animal) {
        helper.assertFalse(jumps(animal), "it jumps at " + place(helper, animal));
    }

    static void assertDoesNotSwim(GameTestHelper helper, Dinosaur animal) {
        helper.assertFalse(animal.waterMode() == Mode.SWIM, "it swims at " + place(helper, animal));
    }

    static void assertIsEastOf(GameTestHelper helper, Entity entity, double x) {
        double now = place(helper, entity).x;
        helper.assertTrue(now > x, "it is only at x " + now);
    }

    /**
     * Nine Gallimimus in three bands close up to a column of five rows, each 2.8 blocks behind the
     * one before it. The leader waits where the last row is on land, and not much farther on.
     */
    static void assertHasRoomBehind(GameTestHelper helper, double leaderX) {
        double inland = leaderX - (RIVER_LAST + 1);
        helper.assertTrue(
                inland >= 14 && inland <= 20,
                "the leader waits " + inland + " blocks from the river");
    }

    static void assertIsAcross(GameTestHelper helper, Dinosaur animal) {
        double x = place(helper, animal).x;
        helper.assertTrue(
                x > RIVER_LAST && !animal.isInWater(),
                "it is not on the far bank: it is at x " + x);
    }

    /** Each new walk target of a leader on a journey is a leg: 24 blocks from where it stands. */
    static void assertWalksLegsOnly(GameTestHelper helper, Dinosaur leader, WalkTarget[] lastWalk) {
        WalkTarget walk = walkOf(leader);
        if (walk != null && walk != lastWalk[0]) {
            Vec3 way = walk.getTarget().currentPosition().subtract(leader.position());
            double length = way.horizontalDistance();
            helper.assertTrue(
                    length > 22 && length < 26, "it walks to a place " + length + " blocks away");
        }
        lastWalk[0] = walk;
    }

    static void assertEnd(GameTestHelper helper, Scene herd, String text, boolean isExpected) {
        String line = HerdLeading.lastJourneyEnd(herd.leader());
        helper.assertTrue(line.contains(text) == isExpected, "the log line is: " + line);
    }
}
