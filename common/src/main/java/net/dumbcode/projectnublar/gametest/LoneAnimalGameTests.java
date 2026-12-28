package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdYoung;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of animals that live on their own (F2.2): a hunter hunts for itself, and only a young
 * follows another animal. Run a test with {@code /test run projectnublar:<name>}, where the name is
 * the method name in lower case.
 *
 * <p>Each test sets the clock to the morning and has an environment of its own, which puts it back.
 * {@link YoungFollowGameTests} has the other tests of the young.
 */
public final class LoneAnimalGameTests {
    private static final int FLOOR_Y = WalkScenes.FLOOR_Y;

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

    private LoneAnimalGameTests() {
        throw new AssertionError("No LoneAnimalGameTests instances");
    }

    /** The adult is no parent of it. It walks 12 blocks, and the young stops beside it. */
    public static void aYoungStillFollowsAnAdult(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur adult = BabyGameTests.still(helper, type, 1, BabyGameTests.at(8.5, 12.5));
        Dinosaur young = BabyGameTests.walker(helper, type, 0.3, BabyGameTests.at(4.5, 12.5));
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
