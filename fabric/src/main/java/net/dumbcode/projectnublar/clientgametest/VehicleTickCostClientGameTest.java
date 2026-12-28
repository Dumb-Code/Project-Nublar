package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDeck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the vehicles of F1.15 cost in a tick of the server. Each part measures one feature: 200
 * ticks in which every vehicle uses it, and 200 ticks before that in which none of them does.
 * {@link ServerPace} says what the numbers mean; the limit of a feature is on the difference of the
 * two medians.
 *
 * <p>The test only logs the times. It fails when a vehicle does not do what the part measures.
 *
 * <ul>
 *   <li><b>twentyJeepsReelOnTheirCables</b> (V5): each Jeep has a driver, and its hook is on a
 *       block 15 blocks ahead of its winch. At most 0.5 ms more than parked (a guess).
 *   <li><b>tenTrucksCarryFortyCows</b> (V19): each truck drives in a circle, with four cows on its
 *       deck. Before that the same cows stand on the ground inside the circles. At most 0.5 ms more
 *       than with no load (a guess).
 * </ul>
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class VehicleTickCostClientGameTest implements FabricClientGameTest {
    private static final int TIMED_TICKS = 200;

    /** Java compiles the code in these ticks; they do not count. */
    private static final int WARM_UP_TICKS = 200;

    /** The cars have the speed of the cable after so many ticks. */
    private static final int START_TICKS = 20;

    private static final int JEEPS = 20;
    private static final int COLUMNS = 10;
    private static final int COLUMN_STEP = 5;
    private static final int ROW_STEP = 24;

    /** From the middle of the block of a Jeep to its block: 15 blocks from the winch. */
    private static final int BLOCK_AHEAD = 18;

    /** So slow, in blocks per second, that no Jeep comes to its hook while the ticks count. */
    private static final double SLOW_CABLE = 1.0;

    private static final int TRUCKS = 10;
    private static final int COWS_ON_A_TRUCK = 4;
    private static final int TRUCK_COLUMNS = 4;

    /** Two circles of trucks do not meet: with full lock the nose goes round within 14.2 blocks. */
    private static final int CIRCLE_STEP = 30;

    /** The middle of the circle that a truck which looks to higher z drives to its left. */
    private static final double CIRCLE_EAST = 9.5;

    private static final double CIRCLE_NORTH = 6.9;

    /** The slowest top speed that the config takes, in blocks per second. */
    private static final double SLOW_TRUCK = 5.0;

    private static final double DECK = 1.94;

    private static final double LEAST_WAY = 8.0;
    private static final int GROUND = VehicleScene.GROUND_Y;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.part("tenTrucksCarryFortyCows", () -> tenTrucksCarryFortyCows(scene));
            scene.stand(new Vec3(-6, GROUND, 0), new Vec3(0, GROUND, 0));
            scene.floor(Blocks.STONE, -8, -8, COLUMNS * COLUMN_STEP + 8, 2 * ROW_STEP + 8);
            scene.part("twentyJeepsReelOnTheirCables", () -> twentyJeepsReelOnTheirCables(scene));
            scene.report();
        }
    }

    private static void tenTrucksCarryFortyCows(VehicleScene scene) {
        // Between four circles, from where he sees every truck and none drives over him.
        double middle = 1.5 * CIRCLE_STEP;
        scene.stand(new Vec3(middle, GROUND, middle), new Vec3(0, GROUND, 0));
        scene.floor(Blocks.STONE, -16, -16, TRUCK_COLUMNS * CIRCLE_STEP, 3 * CIRCLE_STEP);
        List<UUID> trucks = new ArrayList<>();
        List<VehicleGuest> drivers = new ArrayList<>();
        List<UUID> cows = new ArrayList<>();
        double speed = setDecimal(scene, VehicleKind.TRUCK, "top_speed", SLOW_TRUCK);
        try {
            for (int i = 0; i < TRUCKS; i++) {
                Vec3 circle =
                        new Vec3(
                                i % TRUCK_COLUMNS * CIRCLE_STEP,
                                GROUND,
                                i / TRUCK_COLUMNS * CIRCLE_STEP);
                Vec3 start = circle.add(-CIRCLE_EAST, 0, CIRCLE_NORTH);
                trucks.add(scene.place(VehicleKind.TRUCK, start, 0, 1));
                drivers.add(scene.guest("Trucker" + i, circle));
                scene.seat(trucks.get(i), 0, drivers.get(i));
                scene.guestKeys(trucks.get(i), CarInput.GAS | CarInput.LEFT);
                scene.change(level -> cows.addAll(fourCows(level, circle)));
            }
            scene.context.waitTicks(WARM_UP_TICKS);
            time(scene, "10 trucks drive with no load, 40 cows stand on the ground");

            scene.change(level -> {
                for (int i = 0; i < cows.size(); i++) {
                    VehicleEntity truck =
                            VehicleScene.vehicle(level, trucks.get(i / COWS_ON_A_TRUCK));
                    putOnTheDeck(level.getEntity(cows.get(i)), truck, i % COWS_ON_A_TRUCK);
                }
            });
            scene.context.waitTicks(START_TICKS);
            time(scene, "10 trucks carry 40 cows");
            checkThatAllRide(scene, cows, trucks);
        } finally {
            setDecimal(scene, VehicleKind.TRUCK, "top_speed", speed);
            scene.change(level -> {
                for (UUID id : cows) {
                    Entity cow = level.getEntity(id);
                    if (cow != null) {
                        cow.discard();
                    }
                }
            });
            trucks.forEach(scene::discard);
            drivers.forEach(scene::sendHome);
        }
    }

    private static void checkThatAllRide(VehicleScene scene, List<UUID> cows, List<UUID> trucks) {
        for (int i = 0; i < cows.size(); i++) {
            UUID cow = cows.get(i);
            boolean rides =
                    scene.onServer(
                            trucks.get(i / COWS_ON_A_TRUCK),
                            truck ->
                                    truck.car().speed > SLOW_TRUCK / 2
                                            && VehicleDeck.standsOn(
                                                    truck.level().getEntity(cow), truck));
            scene.check(rides, "Cow " + i + " does not ride on a truck that drives");
        }
    }

    /** Puts four cows with no will of their own around a place. Server thread only. */
    private static List<UUID> fourCows(ServerLevel level, Vec3 middle) {
        List<UUID> cows = new ArrayList<>();
        for (int i = 0; i < COWS_ON_A_TRUCK; i++) {
            Mob cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
            cow.snapTo(middle.x + 1.5 * i - 2.0, middle.y, middle.z, 0, 0);
            cow.removeFreeWill();
            level.addFreshEntity(cow);
            cows.add(cow.getUUID());
        }
        return cows;
    }

    /** Puts a cow onto its place in the row from the cab to the tail. Server thread only. */
    private static void putOnTheDeck(Entity cow, VehicleEntity truck, int index) {
        double forward = -3.5 - 1.7 * index;
        float yaw = truck.getYRot();
        cow.setPos(
                truck.getX() + VehicleSpec.offsetX(forward, 0, yaw),
                truck.getY() + DECK,
                truck.getZ() + VehicleSpec.offsetZ(forward, 0, yaw));
    }

    private static void twentyJeepsReelOnTheirCables(VehicleScene scene) {
        List<UUID> jeeps = new ArrayList<>();
        List<VehicleGuest> drivers = new ArrayList<>();
        for (int i = 0; i < JEEPS; i++) {
            Vec3 place =
                    new Vec3(i % COLUMNS * COLUMN_STEP + 0.5, GROUND, i / COLUMNS * ROW_STEP + 0.5);
            jeeps.add(scene.place(VehicleKind.JEEP, place, 0, 1));
            drivers.add(scene.guest("Driver" + i, place.add(2, 0, 0)));
            scene.seat(jeeps.get(i), 0, drivers.get(i));
        }
        double speed = setCableSpeed(scene, SLOW_CABLE);
        try {
            scene.context.waitTicks(WARM_UP_TICKS);
            time(scene, "20 Jeeps stand with their drivers");

            scene.change(level -> {
                for (int i = 0; i < JEEPS; i++) {
                    hook(VehicleScene.vehicle(level, jeeps.get(i)), drivers.get(i));
                }
            });
            jeeps.forEach(id -> scene.guestKeys(id, CarInput.GAS));
            scene.context.waitTicks(START_TICKS);
            List<Double> before = southOf(scene, jeeps);
            time(scene, "20 Jeeps reel on their cables");
            List<Double> after = southOf(scene, jeeps);
            for (int i = 0; i < JEEPS; i++) {
                boolean pulls =
                        scene.onServer(jeeps.get(i), jeep -> jeep.flag(VehicleEntity.WINCH_PULL));
                double way = after.get(i) - before.get(i);
                scene.check(pulls, "The cable of Jeep " + i + " does not pull");
                scene.check(way > LEAST_WAY, "Jeep " + i + " came only " + way + " blocks");
            }
        } finally {
            setCableSpeed(scene, speed);
            jeeps.forEach(scene::discard);
            drivers.forEach(scene::sendHome);
        }
    }

    /** Lets the vehicles run for the counted ticks and writes what the server took for them. */
    private static void time(VehicleScene scene, String what) {
        scene.context.runOnClient(_ -> ServerPace.restart());
        scene.context.waitTicks(TIMED_TICKS);
        String times = scene.context.computeOnClient(_ -> ServerPace.text());
        Constants.LOG.info("Vehicle tick cost, {}: {}", what, times);
    }

    /** A driver gets out, puts the hook of his Jeep on a block and gets in. Server thread only. */
    private static void hook(VehicleEntity jeep, VehicleGuest driver) {
        BlockPos block = jeep.blockPosition().south(BLOCK_AHEAD);
        driver.level().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
        driver.stopRiding();
        VehicleScene.hookByHand(jeep, driver, block);
        jeep.setRider(0, driver);
    }

    private static List<Double> southOf(VehicleScene scene, List<UUID> jeeps) {
        return jeeps.stream().map(id -> scene.onServer(id, Entity::getZ)).toList();
    }

    /** Sets how fast the winch of a Jeep pulls, and returns the speed before. */
    private static double setCableSpeed(VehicleScene scene, double blocksPerSecond) {
        return setDecimal(scene, VehicleKind.JEEP, "winch_speed", blocksPerSecond);
    }

    /**
     * Sets a decimal number in the section of a vehicle, and returns the one before.
     *
     * @param key the name of the value in that section
     */
    @SuppressWarnings("unchecked")
    private static double setDecimal(
            VehicleScene scene, VehicleKind kind, String key, double value) {
        ModConfigSpec.ConfigValue<Double> number =
                NublarConfig.SERVER_SPEC
                        .getValues()
                        .get("vehicles." + VehicleRun.word(kind) + "." + key);
        return scene.world
                .getServer()
                .computeOnServer(_ -> {
                    double before = number.get();
                    number.set(value);
                    kind.dropHandlingCache();
                    return before;
                });
    }
}
