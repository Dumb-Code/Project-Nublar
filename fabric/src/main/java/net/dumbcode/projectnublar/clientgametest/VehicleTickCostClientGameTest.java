package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the vehicles of F1.15 cost in a tick of the server. Each part measures one feature: 200
 * ticks in which every vehicle uses it, and 200 ticks before that in which the same vehicles stand.
 * {@link ServerPace} says what the numbers mean; the limit of a feature is on the difference of the
 * two medians.
 *
 * <p>The test only logs the times. It fails when a vehicle does not do what the part measures.
 *
 * <ul>
 *   <li><b>twentyJeepsReelOnTheirCables</b> (V5): each Jeep has a driver, and its hook is on a
 *       block 15 blocks ahead of its winch. At most 0.5 ms more than parked (a guess).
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

    private static final double LEAST_WAY = 8.0;
    private static final double NOSE = 2.8;
    private static final int GROUND = VehicleScene.GROUND_Y;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.stand(new Vec3(-6, GROUND, 0), new Vec3(0, GROUND, 0));
            scene.floor(Blocks.STONE, -8, -8, COLUMNS * COLUMN_STEP + 8, 2 * ROW_STEP + 8);
            scene.part("twentyJeepsReelOnTheirCables", () -> twentyJeepsReelOnTheirCables(scene));
            scene.report();
        }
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
                    hookByHand(VehicleScene.vehicle(level, jeeps.get(i)), drivers.get(i));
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

    /**
     * A driver gets out, puts the hook of his Jeep on a block with two clicks, as a player does it,
     * and gets in again. Server thread only.
     */
    private static void hookByHand(VehicleEntity jeep, VehicleGuest driver) {
        ServerLevel level = driver.level();
        driver.stopRiding();
        driver.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Entity front = jeep.section(0);
        Vec3 bumper = jeep.position().add(0, VehicleSpec.JEEP.winchPoint().up(), NOSE);
        driver.interactOn(front, InteractionHand.MAIN_HAND, bumper.subtract(front.position()));

        BlockPos block = jeep.blockPosition().south(BLOCK_AHEAD);
        level.setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
        driver.setPos(block.getX() + 0.5, block.getY(), block.getZ() - 1.5);
        BlockHitResult hit =
                new BlockHitResult(Vec3.atCenterOf(block), Direction.NORTH, block, false);
        driver.gameMode.useItemOn(driver, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        if (!VehicleWinch.isHooked(jeep)) {
            throw new IllegalStateException("No hook on the block at " + block);
        }
        jeep.setRider(0, driver);
    }

    private static List<Double> southOf(VehicleScene scene, List<UUID> jeeps) {
        return jeeps.stream().map(id -> scene.onServer(id, Entity::getZ)).toList();
    }

    /** Sets how fast the winch of a Jeep pulls, and returns the speed before. */
    @SuppressWarnings("unchecked")
    private static double setCableSpeed(VehicleScene scene, double blocksPerSecond) {
        ModConfigSpec.ConfigValue<Double> speed =
                NublarConfig.SERVER_SPEC.getValues().get("vehicles.jeep.winch_speed");
        return scene.world
                .getServer()
                .computeOnServer(_ -> {
                    double before = speed.get();
                    speed.set(blocksPerSecond);
                    VehicleKind.JEEP.dropHandlingCache();
                    return before;
                });
    }
}
