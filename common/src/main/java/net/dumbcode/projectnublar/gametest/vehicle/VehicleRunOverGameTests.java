package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.adult;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.assertNear;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.assertSetBacks;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.isInside;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.jeep;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.noAi;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.putBeside;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.truck;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleContactGameTests.walk;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleRiderGameTests.assertHealth;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.VehicleContacts;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The GameTests of what a moving vehicle does to a creature that it meets (F4.3): a slow one pushes
 * it out of the lane, a fast one hurts it once and shoves it. The long arena is 64 blocks from west
 * to east; the road there is stone, the ground with no loss of speed.
 *
 * <p>After a hit Minecraft lets no equal damage through for 10 ticks, which would hide a second hit
 * of the same contact. So a test that counts hits ends that time in each tick.
 */
public final class VehicleRunOverGameTests {
    private static final int FLOOR = 1;
    private static final int TRACK_LENGTH = 64;
    private static final double LANE = 12.5;
    private static final double NORTH_LANE = 6.5;
    private static final double SOUTH_LANE = 17.5;

    private static final float SOUTH = 0.0F;
    private static final float EAST = -90.0F;

    private static final double JEEP_NOSE = 2.80;
    private static final double JEEP_TAIL = 3.09;
    private static final double JEEP_HALF_WIDTH = 1.47;
    private static final double TRUCK_TAIL = 10.04;

    private static final double EXACT = 1.0E-4;
    private static final double NEAR = 0.05;

    /** The server needs a tick in which the driver rides, before vanilla takes his moves. */
    private static final int START_TICKS = 2;

    /** Health enough for more than one hit. */
    private static final double STRONG_HEALTH = 200.0;

    /** 4 + 16 times half of the way from half to full speed; a rolling car loses 0.15 per tick. */
    private static final double HIT_DAMAGE = 11.83;

    /** The speed of the tests with a hit: three quarters of the Jeep's top speed. */
    private static final double HIT_SPEED = 21.0;

    private static final double PUSH_SPEED = 8.0;

    /** Half of the truck's top speed, and what it loses in a tick with no gas. */
    private static final double SLOWEST_TRUCK_HIT = 10.3;

    private VehicleRunOverGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Hits ----

    /** The Jeep comes at top speed. It stands at the animal, which does not move at all. */
    public static void anAdultTriceratopsStopsAJeepAndAFastJeepHurtsItOnce(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 6.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        jeep.car().speed = 28.0;
        Dinosaur animal = adult(helper, EntityInit.TRICERATOPS.get(), 26.5, LANE);
        Vec3 start = animal.position();
        Hits hits = new Hits(helper, animal);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hits.count > 0, "it is not hit yet"))
                .thenExecuteAfter(
                        60,
                        () -> {
                            // Its armour of 14 takes 16 % of the 20.
                            hits.assertTotal(1, 16.8);
                            assertNear(
                                    helper,
                                    animal.getBoundingBox().minX - jeep.getX(),
                                    JEEP_NOSE,
                                    NEAR,
                                    "the way from the Jeep to the animal");
                            double moved = animal.position().distanceTo(start);
                            helper.assertTrue(moved < EXACT, "the animal moved " + moved);
                        })
                .thenSucceed();
    }

    /** The cow stands 0.3 block to the right of the middle, so it goes to the right. */
    public static void aSlowJeepPushesACowAsideWithNoDamage(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 8.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        keepSpeed(helper, jeep, PUSH_SPEED);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(15.5, FLOOR, LANE + 0.3));
        Vec3 start = cow.position();
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                jeep.getX() - JEEP_TAIL > cow.getX() + 1.0,
                                "the Jeep did not pass the cow yet"))
                .thenExecute(() -> {
                    helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "its health");
                    Vec3 way = cow.position().subtract(start);
                    helper.assertTrue(way.x > 3.0, "the Jeep took it along by " + way);
                    double aside = cow.getZ() - cow.getBbWidth() / 2.0 - jeep.getZ();
                    helper.assertTrue(
                            aside > JEEP_HALF_WIDTH, "it is " + aside + " aside of the lane");
                })
                .thenSucceed();
    }

    /**
     * The server cannot move a player: it tells his client the speed. So the player stands still
     * here, the Jeep passes over him, and only the packets show the push.
     */
    public static void aPlayerInTheWayOfASlowJeepIsPushedAlongAndAside(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 8.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.Connected walker =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(15, FLOOR, 12));
        walker.player().setPos(helper.absoluteVec(new Vec3(15.5, FLOOR, LANE - 0.3)));
        keepSpeed(helper, jeep, PUSH_SPEED);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                jeep.getX() - JEEP_TAIL > walker.player().getX() + 1.0,
                                "the Jeep did not pass him yet"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            walker.player().getHealth(),
                            walker.player().getMaxHealth(),
                            "his health");
                    boolean pushed =
                            pushesOf(walker).stream()
                                    .anyMatch(push -> push.x > 0.35 && push.z < -0.09);
                    helper.assertTrue(pushed, "his client heard of no push ahead and to the left");
                })
                .thenSucceed();
    }

    /** The whole Jeep passes over the cow. A second pass is a second contact. */
    public static void aFastJeepHurtsACowOncePerContact(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 6.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        keepSpeed(helper, jeep, HIT_SPEED);
        Mob cow = strongCow(helper, 16.5, LANE, 0.0);
        Hits hits = new Hits(helper, cow);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hits.count > 0, "it is not hit yet"))
                .thenExecuteAfter(
                        25,
                        () -> {
                            hits.assertTotal(1, HIT_DAMAGE);
                            helper.assertTrue(
                                    jeep.getX() - JEEP_TAIL > cow.getX(), "the Jeep did not pass");
                            jeep.snapTo(cow.getX() - 9.0, jeep.getY(), jeep.getZ());
                        })
                .thenExecuteAfter(25, () -> hits.assertTotal(2, 2.0 * HIT_DAMAGE))
                .thenSucceed();
    }

    /** All four moves of 1.4 blocks come in one server tick. Three of them meet the cow. */
    public static void fourLatePacketsAcrossACowHitItOnce(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 5.5, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Mob cow = strongCow(helper, 10.5, LANE, 0.0);
        Vec3 start = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            driver.rollAt(28.0);
                            int count = 0;
                            float health = cow.getHealth();
                            for (int move = 0; move < 4; move++) {
                                driver.honestTicks(CarInput.GAS, 1);
                                count += cow.getHealth() < health ? 1 : 0;
                                health = cow.getHealth();
                                cow.invulnerableTime = 0;
                            }
                            assertNear(helper, jeep.getX() - start.x, 5.6, NEAR, "the way");
                            helper.assertValueEqual(count, 1, "the hits");
                            assertNear(helper, STRONG_HEALTH - health, 20.0, 0.1, "the damage");
                        })
                .thenSucceed();
    }

    /** The other Jeep makes a move that the server takes, and there the cow is hit. */
    public static void aCowOnTheWayOfARefusedMoveIsNotHit(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity refused = jeep(helper, 5.5, NORTH_LANE, EAST);
        VehicleEntity taken = jeep(helper, 5.5, SOUTH_LANE, EAST);
        VehicleTestRig.Connected cheat = VehicleTestRig.connectedDriver(helper, refused);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, taken);
        Mob spared = strongCow(helper, 11.5, NORTH_LANE, 0.0);
        Mob hit = strongCow(helper, 11.5, SOUTH_LANE, 0.0);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            sendEast(cheat, refused, 40.0);
                            sendEast(driver, taken, 6.0);
                            assertSetBacks(helper, cheat, 1);
                            assertSetBacks(helper, driver, 0);
                            helper.assertValueEqual(
                                    spared.getHealth(), (float) STRONG_HEALTH, "its health");
                            helper.assertValueEqual(
                                    spared.getDeltaMovement().x, 0.0, "its speed to the east");
                            helper.assertTrue(
                                    hit.getHealth() < STRONG_HEALTH, "no move hits a cow");
                        })
                .thenSucceed();
    }

    /** One shove for each: 0.35 of the way of a cow that nothing holds. */
    public static void aTargetWithResistancePointSixFiveMovesAboutAThirdAsFar(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        keepSpeed(helper, jeep(helper, 6.5, NORTH_LANE, EAST), HIT_SPEED);
        keepSpeed(helper, jeep(helper, 6.5, SOUTH_LANE, EAST), HIT_SPEED);
        Mob light = strongCow(helper, 14.5, NORTH_LANE, 0.0);
        Mob heavy = strongCow(helper, 14.5, SOUTH_LANE, 0.65);
        double lightStart = light.getX();
        double heavyStart = heavy.getX();
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            double way = light.getX() - lightStart;
                            helper.assertTrue(way > 1.5, "the light cow went " + way);
                            double share = (heavy.getX() - heavyStart) / way;
                            assertNear(helper, share, 0.35, 0.04, "the share of the heavy cow");
                        })
                .thenSucceed();
    }

    public static void aCowRunOverByADriverGivesExperienceAndHisKill(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 6.5, LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(16.5, FLOOR, LANE));
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(28.0))
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    helper.assertTrue(cow.isDeadOrDying(), "the cow lives");
                })
                .thenExecute(() -> {
                    int kills =
                            driver.player()
                                    .getStats()
                                    .getValue(Stats.ENTITY_KILLED.get(EntityTypes.COW));
                    helper.assertValueEqual(kills, 1, "the cows that he has killed");
                    assertHitBy(helper, cow, jeep, driver.player());
                    helper.assertTrue(
                            experienceNear(cow) || driver.player().totalExperience > 0,
                            "the cow gave no experience");
                })
                .thenSucceed();
    }

    /** A normal reverse is a third of the top speed and hurts nobody. */
    public static void aCowHitAtASetReverseSpeedAboveTheThresholdTakesOneHit(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 40.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        keepSpeed(helper, jeep, -HIT_SPEED);
        Hits hits = new Hits(helper, strongCow(helper, 30.5, LANE, 0.0));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hits.count > 0, "it is not hit yet"))
                .thenExecuteAfter(15, () -> hits.assertTotal(1, HIT_DAMAGE))
                .thenSucceed();
    }

    /** It comes down on the cow and stands over it, and the cow walks out of it. */
    public static void aJeepThatFallsOntoACowAtNoRoadSpeedDoesNotHurtIt(GameTestHelper helper) {
        Mob cow = noAi(helper, EntityTypes.COW);
        cow.setPos(helper.absoluteVec(new Vec3(LANE, FLOOR, LANE)));
        VehicleEntity jeep =
                VehicleTestRig.builtAt(
                        helper,
                        VehicleKind.JEEP,
                        helper.absoluteVec(new Vec3(LANE, FLOOR + 4.0, LANE)),
                        SOUTH);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(jeep.getY() - cow.getY() < 0.01, "it does not stand yet"))
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertValueEqual(
                                    cow.getHealth(), cow.getMaxHealth(), "the health of the cow");
                            helper.assertTrue(isInside(jeep, cow), "the cow is not under it");
                            for (int step = 0; step < 20; step++) {
                                walk(cow, SOUTH, 0.0, 0.2);
                            }
                            helper.assertFalse(isInside(jeep, cow), "the Jeep holds the cow");
                        })
                .thenSucceed();
    }

    public static void aRollingJeepWithNobodyInItGivesNoKill(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 6.5, LANE, EAST);
        keepSpeed(helper, jeep, HIT_SPEED);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(16.5, FLOOR, LANE));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cow.isDeadOrDying(), "the cow lives"))
                .thenExecute(() -> {
                    assertHitBy(helper, cow, jeep, null);
                    helper.assertTrue(cow.getLastHurtByPlayer() == null, "a player has hit it");
                    helper.assertFalse(experienceNear(cow), "the cow gave experience");
                })
                .thenSucceed();
    }

    // ---- Panic ----

    /** It lives through the one hit, and vanilla's own panic makes it run. */
    public static void aCowThatSurvivesAFastHitPanics(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 6.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        keepSpeed(helper, jeep, HIT_SPEED);
        Cow cow = nervousCow(helper, 16.5, LANE);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0);
        cow.setHealth(40.0F);
        Hits hits = new Hits(helper, cow);
        long[] hitAt = new long[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hits.count > 0, "it is not hit yet"))
                .thenExecute(() -> hitAt[0] = helper.getTick())
                .thenWaitUntil(() -> helper.assertTrue(cow.isPanicking(), "the cow stays calm"))
                .thenExecute(() -> {
                    long after = helper.getTick() - hitAt[0];
                    helper.assertTrue(after <= 20, "it panics only after " + after + " ticks");
                    helper.assertTrue(cow.isAlive(), "the cow died");
                    hits.assertTotal(1, HIT_DAMAGE);
                })
                .thenSucceed();
    }

    public static void aCowThatASlowJeepPushesDoesNotPanic(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 8.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        keepSpeed(helper, jeep, PUSH_SPEED);
        Cow cow = nervousCow(helper, 15.5, LANE + 0.3);
        double start = cow.getX();
        helper.startSequence()
                .thenExecuteFor(
                        80, () -> helper.assertFalse(cow.isPanicking(), "the push scares it"))
                .thenExecute(() -> {
                    double way = cow.getX() - start;
                    helper.assertTrue(way > 3.0, "the Jeep pushed it by " + way);
                    helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "its health");
                })
                .thenSucceed();
    }

    /** A cow that stays where it is until something scares it. */
    private static Cow nervousCow(GameTestHelper helper, double x, double z) {
        Cow cow = helper.spawn(EntityTypes.COW, new Vec3(x, FLOOR, z));
        cow.removeAllGoals(goal -> !(goal instanceof PanicGoal));
        return cow;
    }

    // ---- The deck and the sides ----

    /** The back of the cab is less than 0.3 block behind it, which is near enough for a hit. */
    public static void aCowOnTheDeckIsNotHitByItsOwnTruck(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity truck = truck(helper, 14.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, truck);
        Mob cow = strongCow(helper, 14.5, LANE, 0.0);
        putBeside(truck, cow, -2.32 - cow.getBbWidth() / 2.0 - 0.1, 0.0, 1.94);
        keepSpeed(helper, truck, 16.0);
        Hits hits = new Hits(helper, cow);
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            helper.assertTrue(
                                    truck.getX() - helper.absoluteVec(Vec3.ZERO).x > 30.0,
                                    "the truck does not drive");
                            helper.assertValueEqual(hits.count, 0, "the hits");
                        })
                .thenSucceed();
    }

    /**
     * The Jeep drives past at a slant. The first cow is 0.2 block from its left side, the second
     * one 0.6 block from its right side. A hit reaches 0.3 to 0.4 block at every yaw.
     */
    public static void aFastJeepAtASlantHitsOnlyWhoIsNearItsVisibleSide(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 6.5, 5.5, -45.0F);
        Mob near = strongCow(helper, 2.5, 20.5, 0.0);
        Mob far = strongCow(helper, 5.5, 20.5, 0.0);
        // A box reaches to a side at this slant by half of its diagonal.
        double halfCow = near.getBbWidth() / Math.sqrt(2.0);
        double halfJeep = jeep.spec().bodyWidth() / 2.0;
        putBeside(jeep, near, 8.0, halfJeep + 0.2 + halfCow, 0.0);
        putBeside(jeep, far, 8.0, -(halfJeep + 0.6 + halfCow), 0.0);
        Vec3 farStart = far.position();
        keepSpeed(helper, jeep, HIT_SPEED);
        Hits hits = new Hits(helper, near);
        double startX = jeep.getX();
        helper.startSequence()
                .thenExecuteAfter(
                        14,
                        () -> {
                            double way = (jeep.getX() - startX) * Math.sqrt(2.0);
                            helper.assertTrue(way > 8.0 + JEEP_TAIL, "the Jeep went " + way);
                            hits.assertTotal(1, HIT_DAMAGE);
                            helper.assertValueEqual(
                                    far.getHealth(),
                                    (float) STRONG_HEALTH,
                                    "health of the far one");
                            double moved = far.position().distanceTo(farStart);
                            helper.assertTrue(moved < EXACT, "the far cow moved " + moved);
                        })
                .thenSucceed();
    }

    // ---- Players ----

    /** The step of the Jeep is 1.04 blocks, and his client hears of it once. */
    public static void aFastJeepHurtsAPlayerOnceAndThrowsHim(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep = jeep(helper, 6.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.Connected walker = walkerAt(helper, 16.5, LANE);
        keepSpeed(helper, jeep, HIT_SPEED);
        Hits hits = new Hits(helper, walker.player());
        helper.startSequence()
                .thenExecuteAfter(
                        25,
                        () -> {
                            assertPassed(helper, jeep, walker);
                            hits.assertTotal(1, HIT_DAMAGE);
                            List<Vec3> throwsOfHim = pushesOf(walker);
                            helper.assertValueEqual(throwsOfHim.size(), 1, "the throws");
                            assertNear(helper, throwsOfHim.getFirst().x, 1.04, NEAR, "the throw");
                        })
                .thenSucceed();
    }

    /**
     * One Jeep has a driver and the other one rolls: its driver has got out just before the hit.
     * With PvP off neither may do anything to a player, but the cow is hit. The environment of this
     * test switches PvP off, and on again after it, also when it fails.
     */
    public static void withPvpOffNoJeepHurtsOrThrowsAPlayer(GameTestHelper helper) {
        helper.assertFalse(helper.getLevel().isPvpAllowed(), "PvP is on in this environment");
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity driven = jeep(helper, 6.5, NORTH_LANE, EAST);
        VehicleEntity rolling = jeep(helper, 6.5, SOUTH_LANE, EAST);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, driven);
        List<VehicleTestRig.Connected> walkers =
                List.of(walkerAt(helper, 16.5, NORTH_LANE), walkerAt(helper, 16.5, SOUTH_LANE));
        Mob cow = strongCow(helper, 20.5, SOUTH_LANE, 0.0);
        keepSpeed(helper, rolling, HIT_SPEED);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(HIT_SPEED))
                .thenExecuteFor(25, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    assertPassed(helper, driven, walkers.get(0));
                    assertPassed(helper, rolling, walkers.get(1));
                    for (VehicleTestRig.Connected walker : walkers) {
                        helper.assertValueEqual(walker.player().getHealth(), 20.0F, "his health");
                        helper.assertValueEqual(pushesOf(walker), List.of(), "the throws");
                    }
                    helper.assertTrue(cow.getHealth() < STRONG_HEALTH, "the cow is not hit");
                })
                .thenSucceed();
    }

    /**
     * The owner of the server has switched the damage off. The Jeep still throws whom it may hurt:
     * the stranger, but not the player in creative mode and not the driver's team mate. All of it
     * happens in one tick, so no other test sees the config and the team.
     */
    public static void withNoDamageInTheConfigAJeepThrowsOnlyWhomItMayHurt(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, 8.5, LANE, EAST);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.Connected stranger = walkerAt(helper, 4.5, 4.5);
        VehicleTestRig.Connected creative = walkerAt(helper, 6.5, 4.5);
        VehicleTestRig.Connected mate = walkerAt(helper, 8.5, 4.5);
        creative.player().setGameMode(GameType.CREATIVE);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            meetWithNoDamage(helper, jeep, driver, stranger, creative, mate);
                            List<Vec3> throwsOfHim = pushesOf(stranger);
                            helper.assertValueEqual(throwsOfHim.size(), 1, "the throws");
                            assertNear(helper, throwsOfHim.getFirst().x, 1.0, NEAR, "the throw");
                            assertHealth(helper, stranger.player(), 20.0F);
                            helper.assertValueEqual(
                                    pushesOf(creative), List.of(), "the throws in creative mode");
                            helper.assertValueEqual(
                                    pushesOf(mate), List.of(), "the throws of the team mate");
                        })
                .thenSucceed();
    }

    /** The players of the rig have one name, so the mate gets his team after the other two. */
    private static void meetWithNoDamage(
            GameTestHelper helper,
            VehicleEntity jeep,
            Player driver,
            VehicleTestRig.Connected stranger,
            VehicleTestRig.Connected creative,
            VehicleTestRig.Connected mate) {
        ModConfigSpec.ConfigValue<Double> least =
                SlowVehiclesEnvironment.decimal(VehicleKind.JEEP, "hurt_damage_min");
        ModConfigSpec.ConfigValue<Double> most =
                SlowVehiclesEnvironment.decimal(VehicleKind.JEEP, "hurt_damage_max");
        double leastBefore = least.get();
        double mostBefore = most.get();
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        PlayerTeam friends = scoreboard.addPlayerTeam("vehicle_friends");
        friends.setAllowFriendlyFire(false);
        try {
            least.set(0.0);
            most.set(0.0);
            VehicleKind.JEEP.dropHandlingCache();
            hitAtTheNose(jeep, stranger);
            hitAtTheNose(jeep, creative);
            scoreboard.addPlayerToTeam(driver.getScoreboardName(), friends);
            scoreboard.addPlayerToTeam(mate.player().getScoreboardName(), friends);
            hitAtTheNose(jeep, mate);
        } finally {
            scoreboard.removePlayerTeam(friends);
            least.set(leastBefore);
            most.set(mostBefore);
            VehicleKind.JEEP.dropHandlingCache();
        }
    }

    /** Puts a player into the nose of a Jeep that has just come one block to the east. */
    private static void hitAtTheNose(VehicleEntity jeep, VehicleTestRig.Connected player) {
        player.player().setPos(jeep.getX() + JEEP_NOSE - 0.2, jeep.getY(), jeep.getZ());
        player.sent().clear();
        VehicleContacts.moved(
                jeep, jeep.position().subtract(1.0, 0.0, 0.0), jeep.getYRot(), HIT_SPEED);
    }

    /** Vanilla's explosions leave a flying creative player alone too. */
    public static void aCreativePlayerIsNotThrownAndAFlyingOneIsNotEvenPushed(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity slow = jeep(helper, 6.5, NORTH_LANE, EAST);
        VehicleEntity fast = jeep(helper, 6.5, SOUTH_LANE, EAST);
        keepSpeed(helper, slow, PUSH_SPEED);
        keepSpeed(helper, fast, HIT_SPEED);
        VehicleTestRig.Connected flying = walkerAt(helper, 11.5, NORTH_LANE);
        VehicleTestRig.Connected onFoot = walkerAt(helper, 16.5, SOUTH_LANE);
        for (VehicleTestRig.Connected player : List.of(flying, onFoot)) {
            player.player().setGameMode(GameType.CREATIVE);
        }
        flying.player().getAbilities().flying = true;
        helper.startSequence()
                .thenExecuteAfter(
                        25,
                        () -> {
                            assertPassed(helper, slow, flying);
                            assertPassed(helper, fast, onFoot);
                            helper.assertValueEqual(pushesOf(flying), List.of(), "the pushes");
                            helper.assertValueEqual(pushesOf(onFoot), List.of(), "the throws");
                        })
                .thenSucceed();
    }

    /**
     * He gets out and stands 0.2 block from the side of the truck. After the second in which it
     * spares him its tail is still beside him, at a speed that hurts. At that moment another player
     * comes to the same place on the other side: the tail hits him.
     */
    public static void aPassengerWhoGetsOutIsNotHitByTheTailOfTheTruck(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity truck = truck(helper, 14.5, LANE, EAST);
        VehicleTestRig.mockDriver(helper, truck);
        Player passenger = walkerAt(helper, 14.5, LANE).player();
        Player other = walkerAt(helper, 4.5, 4.5).player();
        double beside = truck.spec().bodyWidth() / 2.0 + 0.2 + passenger.getBbWidth() / 2.0;
        truck.setRider(1, passenger);
        keepSpeed(helper, truck, SLOWEST_TRUCK_HIT);
        double[] outAt = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            passenger.stopRiding();
                            putBeside(truck, passenger, 0.0, -beside, 0.0);
                            outAt[0] = truck.getX();
                        })
                .thenExecuteAfter(
                        19, () -> putBeside(truck, other, outAt[0] - truck.getX(), beside, 0.0))
                .thenExecuteAfter(
                        16,
                        () -> {
                            double way = truck.getX() - outAt[0];
                            helper.assertTrue(way > TRUCK_TAIL + 5.0, "it drove " + way);
                            helper.assertTrue(other.getHealth() < 20.0F, "the tail hits nobody");
                            helper.assertValueEqual(passenger.getHealth(), 20.0F, "his health");
                        })
                .thenSucceed();
    }

    /** A survival player on foot. The server does not move him, so a vehicle passes over him. */
    private static VehicleTestRig.Connected walkerAt(GameTestHelper helper, double x, double z) {
        VehicleTestRig.Connected walker =
                VehicleTestRig.connectedPlayer(helper, BlockPos.containing(x, FLOOR, z));
        walker.player().setPos(helper.absoluteVec(new Vec3(x, FLOOR, z)));
        return walker;
    }

    /** Returns every speed that the server told the client of a player for himself. */
    private static List<Vec3> pushesOf(VehicleTestRig.Connected walker) {
        List<Vec3> pushes = new ArrayList<>();
        for (Packet<?> packet : walker.sent()) {
            if (packet instanceof ClientboundSetEntityMotionPacket motion
                    && motion.id() == walker.player().getId()) {
                pushes.add(motion.movement());
            }
        }
        return pushes;
    }

    private static void assertPassed(
            GameTestHelper helper, VehicleEntity jeep, VehicleTestRig.Connected walker) {
        helper.assertTrue(
                jeep.getX() - JEEP_TAIL > walker.player().getX() + 0.5,
                "the Jeep did not pass him yet");
    }

    // ---- What a client knows ----

    /** With this value the driver's own client knows which animal is a wall. */
    public static void aChangedKnockbackResistanceOfATrackedAnimalReachesTheClient(
            GameTestHelper helper) {
        VehicleTestRig.Connected player =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(12, FLOOR, 12));
        Mob cow = strongCow(helper, 15.5, LANE, 0.0);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            player.sent().clear();
                            cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                player.sent().stream()
                                        .anyMatch(packet -> tellsResistance(packet, cow, 0.5)),
                                "his client does not know the new value"))
                .thenSucceed();
    }

    private static boolean tellsResistance(Packet<?> packet, Entity animal, double value) {
        return packet instanceof ClientboundUpdateAttributesPacket update
                && update.getEntityId() == animal.getId()
                && update.getValues().stream()
                        .anyMatch(entry ->
                                entry.attribute().equals(Attributes.KNOCKBACK_RESISTANCE)
                                        && entry.base() == value);
    }

    // ---- Helpers ----

    /** Counts how often a creature loses health, and how much. */
    private static final class Hits {
        private final GameTestHelper helper;
        private final LivingEntity target;
        private float health;
        private int count;
        private double damage;

        private Hits(GameTestHelper helper, LivingEntity target) {
            this.helper = helper;
            this.target = target;
            health = target.getHealth();
            helper.onEachTick(this::watch);
        }

        private void watch() {
            if (target.getHealth() < health) {
                count++;
                damage += health - target.getHealth();
            }
            health = target.getHealth();
            target.invulnerableTime = 0;
        }

        private void assertTotal(int hits, double total) {
            helper.assertValueEqual(count, hits, "the hits");
            assertNear(helper, damage, total, 0.05 * hits, "the damage of all hits");
        }
    }

    /** Gives a car that the server runs the same speed in each tick. */
    private static void keepSpeed(GameTestHelper helper, VehicleEntity vehicle, double speed) {
        vehicle.car().speed = speed;
        helper.onEachTick(() -> vehicle.car().speed = speed);
    }

    /** Sends one move of a vehicle to the server, as a client may do. */
    private static void sendEast(
            VehicleTestRig.Connected driver, VehicleEntity vehicle, double way) {
        driver.move(
                vehicle.getX() + way,
                vehicle.getY(),
                vehicle.getZ(),
                vehicle.getYRot(),
                0.0F,
                true);
    }

    /** A cow with no will of its own that lives through some hits. */
    private static Mob strongCow(GameTestHelper helper, double x, double z, double resistance) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(x, FLOOR, z));
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STRONG_HEALTH);
        cow.setHealth((float) STRONG_HEALTH);
        cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(resistance);
        return cow;
    }

    private static boolean experienceNear(Entity entity) {
        AABB around = entity.getBoundingBox().inflate(4.0);
        return !entity.level().getEntitiesOfClass(ExperienceOrb.class, around).isEmpty();
    }

    private static void assertHitBy(
            GameTestHelper helper, LivingEntity target, VehicleEntity vehicle, Player driver) {
        DamageSource source = target.getLastDamageSource();
        helper.assertTrue(source != null, "nothing has hurt it");
        helper.assertTrue(source.getDirectEntity() == vehicle, "not the vehicle has hit it");
        helper.assertTrue(source.getEntity() == driver, "the hit is of " + source.getEntity());
    }
}
