package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.entity.dinosaur.BodyPush;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the push by weight (F2.1): a small body no longer moves a grown Triceratops, two
 * equal bodies part as in vanilla, an egg pushes nobody back and a boat keeps vanilla's contact
 * rules. Run a test with {@code /test run projectnublar:<name>}, where the name is the method name
 * in lower case.
 *
 * <p>The animals have no AI, so nothing steers them. Vanilla then skips their {@code travel} too: a
 * test that measures a distance calls it once per tick for each body that may move.
 */
public final class PushGameTests {
    /** First walkable layer of the arena. */
    private static final int FLOOR_Y = 1;

    private static final BlockPos MIDDLE = new BlockPos(12, FLOOR_Y, 12);

    /** Vanilla's push of one contact at a distance of 1 block, in blocks per tick. */
    private static final double VANILLA_PUSH = 0.05;

    private static final double TOLERANCE = 1.0E-4;

    /** The way between the middles of two overlapped animals, in blocks. */
    private static final double OVERLAP_BLOCKS = 0.3;

    private static final int WATCH_TICKS = 100;

    private static final double TRICERATOPS_WIDTH = 1.45;
    private static final double COW_WIDTH = 0.9;

    /** The back fences of the two chicken rings. */
    private static final BlockPos TRICERATOPS_RING = new BlockPos(8, FLOOR_Y, 7);

    private static final BlockPos COW_RING = new BlockPos(8, FLOOR_Y, 16);

    /** Blocks from the back fence of a ring to its front fence. */
    private static final int RING_LENGTH = 4;

    /** The inner face of the back fence, from the west side of its block. */
    private static final double FENCE_FACE = 0.625;

    /** The gap between the back fence and the animal in the ring: half a chicken. */
    private static final double RING_GAP = 0.2;

    /** Ticks for the hatchling to leave the first adult. */
    private static final int HATCHLING_TICKS = 40;

    private static final double BOAT_WIDTH = 1.375;
    private static final double BOAT_SPEED = 0.4;

    /** The gap between a boat and its animal at the start: less than one tick's way. */
    private static final double BOAT_GAP = 0.1;

    private PushGameTests() {
        throw new AssertionError("No PushGameTests instances");
    }

    /** 11 kg against 6,940 kg; the body that does not move asks for no packet either. */
    public static void onePushGivesAChicken0Point05AndTheTriceratopsNothing(GameTestHelper helper) {
        Dinosaur triceratops = adult(helper, EntityInit.TRICERATOPS.get(), 0);
        Mob chicken = noAi(helper, EntityTypes.CHICKEN, at(helper, 1));
        triceratops.needsSync = false;
        chicken.needsSync = false;

        BodyPush.pushApart(triceratops, chicken);

        assertSpeed(helper, chicken, VANILLA_PUSH, "the chicken");
        helper.assertValueEqual(
                triceratops.getDeltaMovement(), Vec3.ZERO, "the speed of the Triceratops");
        helper.assertTrue(chicken.needsSync, "the push of the chicken is not sent at once");
        helper.assertFalse(triceratops.needsSync, "a push of nothing asked for a packet");
        helper.succeed();
    }

    /** Two equal bodies take vanilla's whole push, which is smaller below 1 block. */
    public static void onePushGivesTwoOverlappedGallimimusVanillasValue(GameTestHelper helper) {
        Dinosaur west = adult(helper, EntityInit.GALLIMIMUS.get(), 0);
        Dinosaur east = adult(helper, EntityInit.GALLIMIMUS.get(), OVERLAP_BLOCKS);

        BodyPush.pushApart(west, east);

        assertSpeed(helper, west, -0.0274, "the west Gallimimus");
        assertSpeed(helper, east, 0.0274, "the east Gallimimus");
        helper.succeed();
    }

    /** 70.2 kg against 425 kg: a share of 0.28 for the Velociraptor. */
    public static void aZombieMovesAnAdultVelociraptorLessThanAThirdAsFarAsItIsMoved(
            GameTestHelper helper) {
        Dinosaur velociraptor = adult(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        Mob zombie = noAi(helper, EntityTypes.ZOMBIE, at(helper, 1));

        BodyPush.pushApart(velociraptor, zombie);

        assertSpeed(helper, velociraptor, -0.0142, "the Velociraptor");
        assertSpeed(helper, zombie, VANILLA_PUSH, "the zombie");
        double way = velociraptor.getDeltaMovement().length();
        double zombieWay = zombie.getDeltaMovement().length();
        helper.assertTrue(
                way < zombieWay / 3, "the Velociraptor got " + way + ", the zombie " + zombieWay);
        helper.succeed();
    }

    /**
     * Ten chickens stand in a ring of fences and overlap the near side of a Triceratops. The same
     * ring around a cow shows that vanilla's push moves an animal there.
     */
    public static void tenChickensAgainstAnAdultTriceratopsMoveItLessThan0Point05BlocksIn100Ticks(
            GameTestHelper helper) {
        Dinosaur triceratops = adult(helper, EntityInit.TRICERATOPS.get(), 0);
        List<Mob> chickens = ringOfChickens(helper, TRICERATOPS_RING, triceratops);
        Mob cow = noAi(helper, EntityTypes.COW, at(helper, 0));
        List<Mob> cowChickens = ringOfChickens(helper, COW_RING, cow);
        Vec3 start = triceratops.position();
        Vec3 cowStart = cow.position();
        double[] cowWay = new double[1];

        for (int tick = 1; tick <= WATCH_TICKS; tick++) {
            helper.runAfterDelay(
                    tick,
                    () -> {
                        travel(List.of(triceratops, cow));
                        travel(chickens);
                        travel(cowChickens);
                        double way = triceratops.position().distanceTo(start);
                        helper.assertTrue(way < 0.05, "ten chickens moved it " + way);
                        helper.assertTrue(
                                chickens.stream().anyMatch(chicken -> touch(chicken, triceratops)),
                                "no chicken touches the Triceratops");
                        cowWay[0] = Math.max(cowWay[0], cow.position().distanceTo(cowStart));
                    });
        }
        helper.runAfterDelay(
                WATCH_TICKS + 1,
                () -> {
                    helper.assertTrue(
                            cowWay[0] > 0.5, "ten chickens moved a cow only " + cowWay[0]);
                    helper.succeed();
                });
    }

    /** Herd mates of one weight still part by themselves. */
    public static void twoAdultGallimimusThatOverlapPart(GameTestHelper helper) {
        Dinosaur west = adult(helper, EntityInit.GALLIMIMUS.get(), 0);
        Dinosaur east = adult(helper, EntityInit.GALLIMIMUS.get(), OVERLAP_BLOCKS);
        helper.assertTrue(touch(west, east), "the two do not overlap at the start");
        for (int tick = 1; tick <= WATCH_TICKS; tick++) {
            helper.runAfterDelay(tick, () -> travel(List.of(west, east)));
        }
        helper.runAfterDelay(
                WATCH_TICKS + 1,
                () -> {
                    helper.assertFalse(touch(west, east), "the two still overlap");
                    helper.succeed();
                });
    }

    /** 3.6 kg between two bodies of 6,940 kg, which stand 0.05 blocks apart. */
    public static void aHatchlingAmongAdultsMovesAndDoesNotMoveThem(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur west = adult(helper, type, -0.75);
        Dinosaur east = adult(helper, type, 0.75);
        Dinosaur hatchling = GrowthGameTests.spawn(helper, type, MIDDLE, 0);
        hatchling.setPos(at(helper, -0.5).add(0, 0, 0.2));
        helper.assertFalse(touch(west, east), "the adults touch each other");
        helper.assertTrue(touch(hatchling, west), "the hatchling does not touch an adult");
        Vec3 start = hatchling.position();
        Vec3 westStart = west.position();
        Vec3 eastStart = east.position();

        for (int tick = 1; tick <= HATCHLING_TICKS; tick++) {
            helper.runAfterDelay(tick, () -> travel(List.of(west, east, hatchling)));
        }
        helper.runAfterDelay(
                HATCHLING_TICKS + 1,
                () -> {
                    double way = hatchling.position().distanceTo(start);
                    helper.assertTrue(way > 0.3, "the hatchling moved only " + way);
                    assertStood(helper, west, westStart, "the west adult");
                    assertStood(helper, east, eastStart, "the east adult");
                    helper.succeed();
                });
    }

    /** The shell holds a hatchling until the climb ends; then the same push moves it. */
    public static void aHatchlingInItsEggIsNotPushed(GameTestHelper helper) {
        Dinosaur hatchling = EggTestSupport.hatchEgg(helper, velociraptorEgg());
        Dinosaur adult = adult(helper, EntityInit.GALLIMIMUS.get(), 0);
        helper.assertTrue(hatchling.eggClimbPose(0) != null, "the hatchling is out of its egg");
        helper.assertValueEqual(
                speedFromPush(hatchling, adult), Vec3.ZERO, "the push of a hatchling in its egg");

        helper.runAfterDelay(
                EggOpening.OPEN_TICKS + 1,
                () -> {
                    helper.assertTrue(hatchling.eggClimbPose(0) == null, "the climb did not end");
                    GrowthGameTests.assertNear(
                            helper,
                            speedFromPush(hatchling, adult).x,
                            -VANILLA_PUSH,
                            TOLERANCE,
                            "the push of the hatchling after the climb");
                    helper.succeed();
                });
    }

    /**
     * An egg is no living body: any animal pushes it, whatever it weighs, and gets nothing back. An
     * animal that stands gives it vanilla's push.
     */
    public static void aPlacedEggIsStillPushed(GameTestHelper helper) {
        PlacedEggEntity egg =
                EggTestSupport.sureEgg(EggTestSupport.useEgg(helper, velociraptorEgg()));
        Dinosaur triceratops = adult(helper, EntityInit.TRICERATOPS.get(), 0);
        triceratops.setPos(egg.position().add(-1, 0, 0));
        egg.push(triceratops);
        assertSpeed(helper, egg, VANILLA_PUSH, "the egg");
        assertSpeed(helper, triceratops, 0, "the Triceratops");

        // Now the contact of the animal's own tick alone.
        egg.setDeltaMovement(Vec3.ZERO);
        triceratops.setDeltaMovement(Vec3.ZERO);
        triceratops.setPos(egg.position().add(-0.5, 0, 0));
        Vec3 start = egg.position();
        helper.assertTrue(touch(triceratops, egg), "the Triceratops does not touch the egg");
        helper.runAfterDelay(
                5,
                () -> {
                    helper.assertTrue(egg.isAlive(), "the egg broke");
                    double way = egg.getX() - start.x;
                    helper.assertTrue(way > 0.01, "the egg moved only " + way);
                    helper.succeed();
                });
    }

    /**
     * A boat reads no weight. The cow is as wide as the Triceratops: at its own width it would take
     * a seat in the boat, and its middle would be nearer.
     */
    public static void aBoatThatHitsATriceratopsIsStoppedAsByACow(GameTestHelper helper) {
        Dinosaur triceratops = adult(helper, EntityInit.TRICERATOPS.get(), 0);
        triceratops.setPos(at(helper, 0).add(0, 0, -4));
        Mob cow = noAi(helper, EntityTypes.COW, at(helper, 0).add(0, 0, 4));
        cow.getAttribute(Attributes.SCALE).setBaseValue(TRICERATOPS_WIDTH / COW_WIDTH);
        cow.refreshDimensions();
        GrowthGameTests.assertNear(
                helper, cow.getBbWidth(), triceratops.getBbWidth(), 0.01, "the width of the cow");
        Entity boat = boatBefore(helper, triceratops);
        Entity cowBoat = boatBefore(helper, cow);

        // The speed of each boat at the end of the tick in which its animal threw it back.
        double[] speeds = new double[2];
        helper.onEachTick(() -> {
            speeds[0] = speedAfterContact(boat, speeds[0]);
            speeds[1] = speedAfterContact(cowBoat, speeds[1]);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(speeds[0] < 0, "the Triceratops did not stop the boat");
            helper.assertTrue(speeds[1] < 0, "the cow did not stop the boat");
            GrowthGameTests.assertNear(
                    helper,
                    speeds[0] / speeds[1],
                    1,
                    0.1,
                    "the speed of the boat against that of the cow's boat");
        });
    }

    private static double speedAfterContact(Entity boat, double known) {
        return known < 0 ? known : Math.min(0, boat.getDeltaMovement().x);
    }

    /** A boat that moves east and reaches the animal in its first tick. */
    private static Entity boatBefore(GameTestHelper helper, Mob animal) {
        Entity boat = helper.spawn(EntityTypes.OAK_BOAT, MIDDLE);
        double way = (animal.getBbWidth() + BOAT_WIDTH) / 2 + BOAT_GAP;
        boat.setPos(animal.position().add(-way, 0, 0));
        boat.setDeltaMovement(BOAT_SPEED, 0, 0);
        return boat;
    }

    /**
     * Builds a ring of fences, 1 block wide inside, puts the animal in it a small gap from the back
     * fence, and fills that end with ten chickens that all overlap the animal.
     */
    private static List<Mob> ringOfChickens(GameTestHelper helper, BlockPos back, Mob animal) {
        for (int x = 0; x <= RING_LENGTH; x++) {
            helper.setBlock(back.offset(x, 0, -1), Blocks.OAK_FENCE);
            helper.setBlock(back.offset(x, 0, 1), Blocks.OAK_FENCE);
        }
        helper.setBlock(back, Blocks.OAK_FENCE);
        helper.setBlock(back.offset(RING_LENGTH, 0, 0), Blocks.OAK_FENCE);

        Vec3 face =
                helper.absoluteVec(
                        new Vec3(back.getX() + FENCE_FACE, back.getY(), back.getZ() + 0.5));
        animal.setPos(face.add(RING_GAP + animal.getBbWidth() / 2, 0, 0));
        List<Mob> chickens = new ArrayList<>(10);
        for (int column = 0; column < 2; column++) {
            for (int row = -2; row <= 2; row++) {
                Vec3 at = face.add(RING_GAP + 0.02 + 0.18 * column, 0, 0.3 * row);
                Mob chicken = noAi(helper, EntityTypes.CHICKEN, at);
                helper.assertTrue(touch(chicken, animal), "a chicken does not touch " + animal);
                chickens.add(chicken);
            }
        }
        return chickens;
    }

    /** The speed that one push gives the hatchling when the adult stands 1 block east of it. */
    private static Vec3 speedFromPush(Dinosaur hatchling, Dinosaur adult) {
        adult.setPos(hatchling.position().add(1, 0, 0));
        Vec3 before = hatchling.getDeltaMovement();
        BodyPush.pushApart(adult, hatchling);
        return hatchling.getDeltaMovement().subtract(before);
    }

    private static ItemStack velociraptorEgg() {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()).saveTo(stack);
        return stack;
    }

    /** An adult with no AI, this far east of the middle of the arena, in blocks. */
    private static Dinosaur adult(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double east) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, MIDDLE, 1);
        animal.setPos(at(helper, east));
        return animal;
    }

    private static <T extends Mob> T noAi(GameTestHelper helper, EntityType<T> type, Vec3 at) {
        T animal = helper.spawn(type, MIDDLE);
        animal.setNoAi(true);
        animal.setPos(at);
        return animal;
    }

    private static Vec3 at(GameTestHelper helper, double east) {
        return helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)).add(east, 0, 0);
    }

    /** Moves each body by its speed: vanilla does not, for a body with no AI. */
    private static void travel(List<? extends LivingEntity> bodies) {
        for (LivingEntity body : bodies) {
            body.travel(Vec3.ZERO);
        }
    }

    private static boolean touch(Entity first, Entity second) {
        return first.getBoundingBox().intersects(second.getBoundingBox());
    }

    private static void assertSpeed(
            GameTestHelper helper, Entity body, double expected, String who) {
        Vec3 speed = body.getDeltaMovement();
        GrowthGameTests.assertNear(helper, speed.x, expected, TOLERANCE, "the speed of " + who);
        GrowthGameTests.assertNear(helper, speed.z, 0, TOLERANCE, "the side speed of " + who);
    }

    private static void assertStood(GameTestHelper helper, Entity body, Vec3 start, String who) {
        double way = body.position().distanceTo(start);
        helper.assertTrue(way < TOLERANCE, who + " moved " + way);
    }
}
