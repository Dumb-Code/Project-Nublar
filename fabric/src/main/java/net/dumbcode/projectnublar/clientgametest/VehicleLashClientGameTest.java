package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.END_OF_TICK;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;

import com.geckolib.constant.dataticket.DataTicket;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.client.vehicle.RiderPose;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A Jeep that is fixed on the flatbed of the truck (F1.15 V21), as the client draws it.
 *
 * <p>In code: another player drives the truck, with the Jeep and its driver on the deck, from the
 * road up a slope of 1 in 2. In each tick the four wheels of the Jeep are drawn within {@value
 * #ON_DECK_WITHIN} block of the drawn deck. On the slope the drawn pitch of the Jeep and of its
 * driver is that of the truck within {@value #PITCH_WITHIN} degree. Then the player himself sits in
 * a fixed Jeep: nothing happens until he presses the brake key, and then he drives off over the
 * tail.
 *
 * <p>One file, {@code f115_lashed_jeep}, is a sheet of four cells.
 *
 * <ul>
 *   <li>Top left, on the road: the Jeep stands on the deck of the truck with all its wheels, and a
 *       player sits at its wheel.
 *   <li>Top right, on the slope: the truck, the Jeep and its driver lean back by the same angle. No
 *       wheel of the Jeep is in the deck or in the air over it.
 *   <li>Bottom left: the same from near. The driver sits on his seat, not in it and not over it.
 *   <li>Bottom right: the Jeep has driven off. It stands level on the road behind the truck, and
 *       the deck is empty.
 * </ul>
 */
public final class VehicleLashClientGameTest implements FabricClientGameTest {
    private static final int GROUND = VehicleScene.GROUND_Y;

    /** Where the Jeep stands on the truck: ahead of the truck's place, and above it. */
    private static final double FORWARD = -6;

    private static final double DECK = 1.94;

    /** The Jeep is fixed after a second, and the client knows it a little later. */
    private static final int LASH_LIMIT_TICKS = 80;

    /** The drawn Jeep comes into the tilt of the deck in ten ticks. */
    private static final int SETTLE_TICKS = 30;

    private static final double ON_DECK_WITHIN = 0.1;
    private static final double PITCH_WITHIN = 1;

    /** The slope has 26.6 degrees; the drawn truck is on it with all its wheels. */
    private static final double LEAST_PITCH = 20;

    private static final int RAMP_HEIGHT = 9;
    private static final int RAMP_END = 26;
    private static final double SLOW = 5;

    /** With its place here the whole truck is on the slope, which begins at x 0. */
    private static final double ON_THE_SLOPE = 12.5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = VehicleRun.smallWindow(context)) {
            scene.floor(Blocks.STONE, -40, -24, 60, 24);
            JudgeSheet sheet =
                    JudgeSheet.whole(
                            "f115_lashed_jeep", 2, List.of("road", "slope", "near", "off"));
            part(scene, "up a slope", () -> aSlope(scene, sheet));
            part(scene, "he drives off", () -> heDrivesOff(scene, sheet));
            scene.part("the sheet", () -> sheet.save(scene));
            scene.report();
        }
    }

    private static void aSlope(VehicleScene scene, JudgeSheet sheet) {
        Ramp.SLABS.build(scene, 0, RAMP_HEIGHT, RAMP_END, -5, 5);
        VehicleGuest trucker = VehicleRun.guest(scene, "Trucker", onField(-30, 20));
        VehicleGuest driver = VehicleRun.guest(scene, "Driver", onField(-30, 18));
        UUID truck = VehicleRun.placed(scene, VehicleKind.TRUCK, onField(-14, 0), EAST, 1);
        UUID jeep = onTheDeck(scene, truck);
        scene.seat(truck, 0, trucker);
        scene.seat(jeep, 0, driver);
        awaitLashing(scene, truck, jeep);
        scene.context.waitTicks(SETTLE_TICKS);
        DrawnVehicle levelTruck = scene.drawn(truck);
        DrawnVehicle levelJeep = scene.drawn(jeep);
        try (VehicleRun run = new VehicleRun(scene, truck, "a truck with a Jeep on its deck")) {
            run.ticks(
                    1,
                    now ->
                            run.pictureFrom(
                                    now.client(),
                                    sheet.cell("road"),
                                    VehicleRun.beside(now.car(), -4, -13, 4),
                                    VehicleRun.beside(now.car(), -4, 0, 1.5)));
            scene.guestKeys(truck, CarInput.GAS);
            run.atMost(SLOW);
            run.until(
                    "the whole truck is on the slope",
                    300,
                    now -> {
                        checkWheels(run, now, jeep);
                        return now.car().getX() > ON_THE_SLOPE;
                    });
            scene.guestKeys(truck, CarInput.HANDBRAKE);
            run.ticks(SETTLE_TICKS, now -> checkWheels(run, now, jeep));
            run.ticks(
                    1,
                    now -> {
                        checkPitch(run, now, jeep, levelTruck, levelJeep);
                        photographTheSlope(run, now, jeep, sheet);
                    });
        } finally {
            Ramp.clear(scene, 0, RAMP_END, -5, 5, RAMP_HEIGHT);
        }
    }

    /** Puts a Jeep on the deck of a truck; it looks the same way. */
    private static UUID onTheDeck(VehicleScene scene, UUID truck) {
        Vec3 place = scene.point(truck, FORWARD, 0, DECK);
        return scene.place(VehicleKind.JEEP, place, EAST, 1);
    }

    private static void awaitLashing(VehicleScene scene, UUID truck, UUID jeep) {
        scene.until(
                "the Jeep is fixed on the truck",
                LASH_LIMIT_TICKS,
                client ->
                        VehicleScene.vehicle(client.level, jeep).carriedById()
                                == VehicleScene.vehicle(client.level, truck).getId());
    }

    /** Checks that each wheel of the Jeep is drawn on the drawn deck. */
    private static void checkWheels(VehicleRun run, VehicleRun.Moment now, UUID id) {
        VehicleEntity jeep = VehicleScene.vehicle(now.client().level, id);
        VehicleSpec spec = jeep.spec();
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            VehicleSpec.Point onDeck =
                    new VehicleSpec.Point(
                            FORWARD + spec.wheelForward()[wheel], spec.wheelLeft()[wheel], DECK);
            double off =
                    VehicleRun.contact(jeep, wheel, END_OF_TICK)
                            .distanceTo(VehicleRun.drawn(now.car(), onDeck, END_OF_TICK));
            run.check(
                    off < ON_DECK_WITHIN,
                    now.tick(),
                    "wheel " + wheel + " is drawn " + off + " blocks off the deck");
        }
    }

    private static void checkPitch(
            VehicleRun run,
            VehicleRun.Moment now,
            UUID id,
            DrawnVehicle levelTruck,
            DrawnVehicle levelJeep) {
        VehicleEntity jeep = VehicleScene.vehicle(now.client().level, id);
        double truckPitch =
                DrawnVehicle.of(now.client(), now.car(), END_OF_TICK).tilt(levelTruck).pitch();
        double jeepPitch = DrawnVehicle.of(now.client(), jeep, END_OF_TICK).tilt(levelJeep).pitch();
        double driverPitch = pitchOfRider(now.client(), jeep.rider(0));
        run.check(truckPitch > LEAST_PITCH, "on the slope the truck has only " + truckPitch);
        run.check(
                Math.abs(jeepPitch - truckPitch) < PITCH_WITHIN,
                "the Jeep has a pitch of " + jeepPitch + " and the truck " + truckPitch);
        run.check(
                Math.abs(driverPitch - truckPitch) < PITCH_WITHIN,
                "its driver has a pitch of " + driverPitch + " and the truck " + truckPitch);
    }

    /** Returns the pitch with which the game draws a player on a seat; above 0 he leans back. */
    private static double pitchOfRider(Minecraft client, Entity rider) {
        var state = client.getEntityRenderDispatcher().extractEntity(rider, END_OF_TICK);
        var ticket = (DataTicket<?>) VehicleProbe.field(RiderPose.class, "TURN", null);
        Quaternionf turn = (Quaternionf) state.getGeckolibData(ticket);
        if (turn == null) {
            throw new IllegalStateException("The game draws no rider on a seat");
        }
        return Math.toDegrees(Math.asin(turn.transform(new Vector3f(0, 0, -1)).y));
    }

    private static void photographTheSlope(
            VehicleRun run, VehicleRun.Moment now, UUID id, JudgeSheet sheet) {
        Vec3 middle = VehicleRun.drawn(now.car(), new VehicleSpec.Point(-4, 0, 1.5), END_OF_TICK);
        run.pictureFrom(now.client(), sheet.cell("slope"), middle.add(0, 2, 14), middle);
        VehicleEntity jeep = VehicleScene.vehicle(now.client().level, id);
        Vec3 driver = VehicleRun.drawn(jeep, jeep.spec().seats().getFirst(), END_OF_TICK);
        run.pictureFrom(now.client(), sheet.cell("near"), driver.add(2.5, 1.5, -5), driver);
    }

    /** The brake key drives in reverse: the cab is ahead of him. */
    private static void heDrivesOff(VehicleScene scene, JudgeSheet sheet) {
        UUID truck = VehicleRun.placed(scene, VehicleKind.TRUCK, onField(10, 0), EAST, 1);
        UUID jeep = onTheDeck(scene, truck);
        scene.seat(jeep, 0);
        scene.turnView(EAST, 8);
        awaitLashing(scene, truck, jeep);
        try (VehicleRun run = new VehicleRun(scene, jeep, "a Jeep that drives off the truck")) {
            run.ticks(
                    20,
                    now ->
                            run.check(
                                    VehicleLashing.isLashed(now.car()),
                                    now.tick(),
                                    "it is free with no key pressed"));
            scene.hold(VehicleKeys.BRAKE);
            run.until("the key frees it", 20, now -> !VehicleLashing.isLashed(now.car()));
            run.until("it is off the truck", 200, now -> now.car().getY() < GROUND + 0.01);
            scene.release(VehicleKeys.BRAKE);
            scene.hold(VehicleKeys.HANDBRAKE);
            run.ticks(SETTLE_TICKS, now -> {});
            run.ticks(1, now -> run.pictureOutside(now.client(), sheet.cell("off"), EAST + 50, 20));
        }
        VehicleRun.leave(scene, jeep);
    }
}
