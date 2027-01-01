package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.HerdYoung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of animals that live on their own (F2.2): each species has a whole day with no mate, a
 * hunter hunts for itself, and only a young follows another animal. Run a test with {@code /test
 * run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>Each test sets the clock to the morning and has an environment of its own, which puts it back.
 * {@link YoungFollowGameTests} has the other tests of the young.
 */
public final class LoneAnimalGameTests {
    private static final int FLOOR_Y = WalkScenes.FLOOR_Y;

    private static final int DAY_TICKS = 24_000;

    /** The starting food and water: under 75 percent an animal looks for them. */
    private static final float HALF_PERCENT = 50;

    /** An animal walks at least this far in its day: the way to its food (a guess). */
    private static final double LEAST_WALK_BLOCKS = 9;

    /** The pens stand in three columns: from one wall to the next, in blocks. */
    private static final int PEN_STEP_X = 37;

    /** The large species have two pens in a column, and the small ones three. */
    private static final int LONG_PEN = 55;

    private static final int SHORT_PEN = 37;

    private static final int WALL_TOP = FLOOR_Y + 11;

    private static final List<Species> SPECIES =
            List.of(
                    new Species(EntityInit.TYRANNOSAURUS_REX, Items.BEEF, 0, 0, LONG_PEN),
                    new Species(EntityInit.TRICERATOPS, Items.WHEAT, 0, 1, LONG_PEN),
                    new Species(EntityInit.BRACHIOSAURUS, Items.WHEAT, 1, 0, LONG_PEN),
                    new Species(EntityInit.PARASAUROLOPHUS, Items.WHEAT, 1, 1, LONG_PEN),
                    new Species(EntityInit.VELOCIRAPTOR, Items.BEEF, 2, 0, SHORT_PEN),
                    new Species(EntityInit.DILOPHOSAURUS, Items.BEEF, 2, 1, SHORT_PEN),
                    new Species(EntityInit.GALLIMIMUS, Items.WHEAT, 2, 2, SHORT_PEN));

    /** Ticks for 12 blocks at the step of {@link BabyGameTests#stepEast}. */
    private static final int TWELVE_BLOCKS_TICKS = 240;

    /** The ticks in which a young goes the last blocks to an adult that stands. */
    private static final int ARRIVE_TICKS = 100;

    /** A hunter wants food, and it is far from starving. */
    private static final float HUNGRY_SHARE = 0.5F;

    private static final float FED_SHARE = 1;

    /** Two looks of the entity sensor. */
    private static final int HUNT_TICKS = 40;

    /** The effect level at which no bite kills the prey. */
    private static final int PREY_RESISTANCE = 4;

    /**
     * A species, what it eats in {@link #eachSpeciesLivesADayAlone} and its pen there.
     *
     * @param column the column of the pen, from the west
     * @param row the row of the pen in its column, from the north
     * @param length from the north wall of the pen to its south wall, in blocks
     */
    private record Species(
            Supplier<? extends EntityType<? extends Dinosaur>> type,
            Item food,
            int column,
            int row,
            int length) {
        /** The north west corner of the walls. */
        private BlockPos corner() {
            return new BlockPos(this.column * PEN_STEP_X, FLOOR_Y, this.row * this.length);
        }
    }

    private LoneAnimalGameTests() {
        throw new AssertionError("No LoneAnimalGameTests instances");
    }

    /**
     * A whole day of each species, from one morning to the next. It begins hungry and thirsty, 9
     * blocks from its food and its water, and later its sleep comes. Walls of stone, higher than
     * the eyes of a Brachiosaurus, stand between the seven, so none of them sees another animal.
     *
     * <p>The lids of the feeders are open. A hungry meat eater whose feeder is shut looks for prey
     * instead, and with none in its pen it would eat only when it comes by the feeder by chance.
     */
    public static void eachSpeciesLivesADayAlone(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(DrinkGameTests.MORNING);
        buildPens(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper);
        List<Day> days = new ArrayList<>();
        for (Species species : SPECIES) {
            BlockPos corner = species.corner();
            int x = corner.getX() + 1;
            int middleZ = corner.getZ() + species.length / 2 + 1;
            blocks.openFeeder(new BlockPos(x + 18, FLOOR_Y, middleZ - 5), species.food);
            blocks.water(x + 18, middleZ + 5);
            CompoundTag needs = DrinkGameTests.savedNeeds(HALF_PERCENT);
            needs.putFloat(MealGameTests.HUNGER_BAR_KEY, HALF_PERCENT);
            BlockPos place = new BlockPos(x + 10, FLOOR_Y, middleZ);
            Dinosaur animal = WalkScenes.loadDinosaur(helper, species.type.get(), needs, place);
            MoveMetrics.noStandingTurn(helper, animal);
            days.add(new Day(helper, animal));
        }
        blocks.startSequence()
                .thenExecuteFor(DAY_TICKS, () -> days.forEach(Day::watch))
                .thenExecute(() -> days.forEach(Day::assertDidEverything))
                .thenExecute(() -> days.forEach(day -> day.animal.discard()))
                .thenSucceed();
    }

    /** Seven pens, each 36 blocks wide and 54 or 36 long. Two beside each other share a wall. */
    private static void buildPens(GameTestHelper helper) {
        for (Species species : SPECIES) {
            BlockPos northWest = species.corner();
            BlockPos southEast = northWest.offset(PEN_STEP_X, 0, species.length);
            BlockPos upToEast = new BlockPos(PEN_STEP_X, WALL_TOP - FLOOR_Y, 0);
            BlockPos upToSouth = new BlockPos(0, WALL_TOP - FLOOR_Y, species.length);
            fillStone(helper, northWest, northWest.offset(upToEast));
            fillStone(helper, northWest, northWest.offset(upToSouth));
            fillStone(helper, southEast.west(PEN_STEP_X), southEast.above(upToEast.getY()));
            fillStone(helper, southEast.north(species.length), southEast.above(upToEast.getY()));
        }
    }

    private static void fillStone(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
    }

    /** What one animal has done in its day. */
    private static final class Day {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private Vec3 last;
        private float hunger;
        private float thirst;

        private double walkedBlocks;
        private boolean hasEaten;
        private boolean hasDrunk;
        private boolean hasRested;
        private boolean hasGotUp;

        Day(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            this.animal = animal;
            this.last = animal.position();
        }

        /** One tick. A meal or a drink counts when it fills the bar. */
        void watch() {
            this.helper.assertTrue(this.animal.isAlive(), this.animal + " died");
            boolean isDown = Rest.isDown(this.animal);
            Vec3 place = this.animal.position();
            this.walkedBlocks += isDown ? 0 : place.subtract(this.last).horizontalDistance();
            this.last = place;

            float hungerNow = DinoNeedsUtils.getCurrentHunger(this.animal);
            float thirstNow = DinoNeedsUtils.getCurrentThirst(this.animal);
            this.hasEaten |= this.animal.isEating() && hungerNow > this.hunger;
            this.hasDrunk |= this.animal.isDrinking() && thirstNow > this.thirst;
            this.hunger = hungerNow;
            this.thirst = thirstNow;

            this.hasRested |= this.animal.isResting();
            this.hasGotUp |= this.hasRested && !isDown;
        }

        void assertDidEverything() {
            this.helper.assertTrue(
                    this.walkedBlocks >= LEAST_WALK_BLOCKS
                            && this.hasEaten
                            && this.hasDrunk
                            && this.hasRested
                            && this.hasGotUp,
                    "%s walked %.1f blocks, ate %s, drank %s, rested %s, got up %s"
                            .formatted(
                                    this.animal,
                                    this.walkedBlocks,
                                    this.hasEaten,
                                    this.hasDrunk,
                                    this.hasRested,
                                    this.hasGotUp));
        }
    }

    /** It strolls by itself after its first pause. A walk that the test sets is nobody's. */
    public static void theStockStrollOwnsItsWalkTargetWithTheKindStroll(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur animal =
                BabyGameTests.awake(
                        helper, EntityInit.GALLIMIMUS.get(), 1, BabyGameTests.at(12.5, 12.5));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET),
                                "it does not stroll"))
                .thenExecute(() -> {
                    WalkTarget stroll = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
                    Owner stroller = animal.ledger().ownerOf(Slot.WALK, stroll);
                    helper.assertTrue(
                            stroller != null
                                    && stroller.kind() == Kind.STROLL
                                    && stroller.home().equals(Activity.IDLE),
                            "its walk is not that of a stroll");
                    WalkTarget other = new WalkTarget(stroll.getTarget(), 1, 1);
                    BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, other);
                    helper.assertTrue(
                            animal.ledger().ownerOf(Slot.WALK, other) == null,
                            "the stroll owns the walk of the test");
                })
                .thenSucceed();
    }

    /** The adult is no parent of it. It walks 12 blocks, and the young stops beside it. */
    public static void aYoungStillFollowsAnAdult(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur adult = BabyGameTests.still(helper, type, 1, BabyGameTests.at(8.5, 12.5));
        Dinosaur young = BabyGameTests.walker(helper, type, 0.3, BabyGameTests.at(4.5, 12.5));
        MoveMetrics.noStandingTurn(helper, young);
        double startX = young.getX();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(TWELVE_BLOCKS_TICKS, () -> BabyGameTests.stepEast(adult))
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            BabyGameTests.assertDistance(helper, young, adult, 2, 5);
                            BabyGameTests.assertWalked(helper, young, startX, 10);
                            assertAdult(helper, young, adult);
                        })
                .thenSucceed();
    }

    /**
     * It has no mate. It picks its prey, goes 12 blocks to it and bites it.
     *
     * <p>No {@link ChunkLoadWatch}: a hunter that sees no prey picks a random place up to 40 blocks
     * away, and vanilla's pick reads a block there, also in land that is not loaded.
     */
    public static void aLoneHunterStillHunts(GameTestHelper helper) {
        Dinosaur hunter = PreyGameTests.spawnRaptor(helper, new BlockPos(5, FLOOR_Y, 12));
        Mob cow = PreyGameTests.spawnPrey(helper, EntityTypes.COW, new BlockPos(17, FLOOR_Y, 12));
        // Not more health: a hunter leaves prey alone that is stronger than it is.
        cow.addEffect(
                new MobEffectInstance(
                        MobEffects.RESISTANCE,
                        MobEffectInstance.INFINITE_DURATION,
                        PREY_RESISTANCE));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> PreyGameTests.setHunger(hunter, HUNGRY_SHARE))
                .thenWaitUntil(() -> PreyGameTests.assertHunts(helper, hunter, cow))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                cow.getLastHurtByMob() == hunter,
                                "it has not bitten its prey, it is at "
                                        + LandPathGameTests.relative(helper, hunter)))
                .thenSucceed();
    }

    /**
     * One mate is hungry too, and a wall hides the prey from it. The other one sees the prey and is
     * fed. The hunt of the first one gives neither of them a target.
     */
    public static void aHungryRaptorNoLongerSharesItsTarget(GameTestHelper helper) {
        BlockPos place = new BlockPos(14, FLOOR_Y, 12);
        Dinosaur hunter = PreyGameTests.spawnRaptor(helper, place);
        Dinosaur hidden = spawnMate(helper, place.north(5));
        Dinosaur fed = spawnMate(helper, place.south(5));
        BlockPos wall = place.offset(-2, 0, -5);
        BlockPos.betweenClosed(wall.north(2), wall.south(2).above(3))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        Mob cow = PreyGameTests.spawnPrey(helper, EntityTypes.COW, place.west(10));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            PreyGameTests.stand(hidden, HUNGRY_SHARE);
                            PreyGameTests.stand(fed, FED_SHARE);
                            PreyGameTests.stand(hunter, HUNGRY_SHARE);
                            helper.assertTrue(hidden.canTarget(cow), "it may not hunt the cow");
                            helper.assertFalse(hidden.hasLineOfSight(cow), "the wall hides no cow");
                            helper.assertTrue(
                                    fed.canTarget(cow) && fed.hasLineOfSight(cow),
                                    "the fed one could not hunt the cow");
                        })
                .thenWaitUntil(() -> PreyGameTests.assertHunts(helper, hunter, cow))
                .thenExecuteFor(
                        HUNT_TICKS,
                        () -> {
                            PreyGameTests.assertHunts(helper, hunter, cow);
                            PreyGameTests.assertHuntsNothing(helper, hidden);
                            PreyGameTests.assertHuntsNothing(helper, fed);
                        })
                .thenSucceed();
    }

    /** An adult Velociraptor with its AI beside the first one. */
    private static Dinosaur spawnMate(GameTestHelper helper, BlockPos place) {
        Dinosaur mate = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), place, 1);
        mate.setNoAi(false);
        MoveMetrics.noStandingTurn(helper, mate);
        return mate;
    }

    /**
     * The adult that a young follows goes to the Nether, and later the young does. Each comes back
     * at once: a bond that the trip did not end would still be there. The young has no AI at the
     * trips, so it takes no adult in between.
     */
    public static void theBondOfAYoungEndsWhenOneOfTheTwoChangesDimension(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur young = BabyGameTests.walker(helper, type, 0.4, BabyGameTests.at(8.5, 12.5));
        MoveMetrics.noStandingTurn(helper, young);
        ResourceKey<Level> here = helper.getLevel().dimension();
        Dinosaur[] adult = {BabyGameTests.still(helper, type, 1, BabyGameTests.at(13.5, 12.5))};
        helper.startSequence()
                .thenWaitUntil(() -> assertAdult(helper, young, adult[0]))
                .thenExecute(() -> {
                    young.setNoAi(true);
                    adult[0] = goTo(helper, goTo(helper, adult[0], Level.NETHER), here);
                    assertAdult(helper, young, null);
                    young.setNoAi(false);
                })
                .thenWaitUntil(() -> assertAdult(helper, young, adult[0]))
                .thenExecute(() -> {
                    young.setNoAi(true);
                    Dinosaur away = goTo(helper, young, Level.NETHER);
                    assertAdult(helper, away, null);
                    assertAdult(helper, goTo(helper, away, here), null);
                })
                .thenSucceed();
    }

    /** Takes an animal to the same place in a dimension, as a portal does. */
    private static Dinosaur goTo(
            GameTestHelper helper, Dinosaur animal, ResourceKey<Level> dimension) {
        ServerLevel level = helper.getLevel().getServer().getLevel(dimension);
        helper.assertTrue(level != null, "the server has no " + dimension.identifier());
        Entity arrived =
                animal.teleport(
                        new TeleportTransition(
                                level,
                                animal.position(),
                                Vec3.ZERO,
                                animal.getYRot(),
                                animal.getXRot(),
                                TeleportTransition.DO_NOTHING));
        helper.assertTrue(arrived instanceof Dinosaur, "it did not arrive");
        return (Dinosaur) arrived;
    }

    /**
     * Fails when a young does not follow this adult.
     *
     * @param expected the adult, or null for none
     */
    static void assertAdult(GameTestHelper helper, Dinosaur young, @Nullable Dinosaur expected) {
        Dinosaur adult = HerdYoung.adultOf(young);
        helper.assertTrue(
                adult == expected, "the adult of the young is " + adult + ", not " + expected);
    }
}
