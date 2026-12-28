package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.END_OF_TICK;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Scene 5, part 1 (F4.3): the riders of a vehicle. Who stands on the truck's deck is in {@link
 * VehicleDeckClientGameTest}.
 *
 * <p>In code: four players sit in the Jeep and two in the truck; no arm goes out through a door,
 * the two rear riders do not have their arms in each other, and no head goes through the closed
 * soft top, which the roof key opens and closes. On each seat of the Jeep the inventory key opens
 * the player's own inventory, in the cab of the truck the goods. The list of the keys shows a horn
 * key that was changed to N, goes away while the vehicle drives and comes back when it stands; a
 * passenger reads only the keys that work for him. The winch key takes the hook off a log. On foot
 * he takes the hook from the bumper with a click and puts it on a chest with a second one: the
 * chest stays shut, and the hook is where he has clicked. A third click takes it off again. He
 * holds the button down for a second each time, and that is one click. So he puts the hook on a
 * truck and takes it off too. After he got out, the player has one dot on his locator bar, and his
 * outside view is as far away as before the ride. A Jeep with two riders goes through a portal:
 * both sit in it on the other side. A player who has left the game at the wheel sits there again
 * after he has opened his world. Both times the driver drives on at once, and no flight, landing,
 * dust or spark shows from the first tick on, also while the ground is still on its way to the
 * client.
 *
 * <p>Three files are sheets of cells with a white gap between them, the others single pictures.
 * Where a vehicle is near enough and the ground is bright enough to see its shadow, it is one round
 * one, with no second, smaller one in it. Known from the model of the Jeep, and no fault of a
 * picture: its far aerial is a thin line that is broken, and single pixels of what is inside show
 * along the edges of the closed canvas.
 *
 * <ul>
 *   <li>{@code f43_riders_jeep}: six cells with four players in a parked Jeep. Two sit in front and
 *       two side by side behind them. All sit on their seats: nobody floats or is sunk into a
 *       cushion, no arm goes through a door or the side of the car, and the two rear players do not
 *       grow into each other. Above, a Jeep with roll bars from ahead, from the side and from
 *       behind. All four sit in the game's own pose for a rider, the driver too: from outside his
 *       hands need not be on the steering wheel. Below, a Jeep with a canvas roof: left open after
 *       the key (its driver's seat is empty, because the game does not draw the tested player in
 *       this view), middle and right closed, from the side and from behind: no head and no hair
 *       comes out through the canvas.
 *   <li>{@code f43_riders_truck}: two players in the cab of the truck, seen through the windshield,
 *       side by side.
 *   <li>{@code f43_riders_keys}: two whole pictures of a parked Jeep. Left, the driver: at the
 *       right a list of eight lines, one of them "Horn [N]", well above the speed disc. Right, a
 *       passenger: a list of five lines with no handbrake, no horn and no winch, and no speed disc.
 *       No line is cut by the edge.
 *   <li>{@code f43_riders_narrow_list}: the driver's list in a small window, just after getting in.
 *       It stands in the left half of the window. The game's own line "Press ... to Dismount"
 *       stands below the list and does not touch it. Later ({@code f43_riders_narrow_list_later})
 *       that line is gone and the list stands at the same place.
 *   <li>{@code f43_riders_inventory}: two cells, the inventory of a driver, left on flat ground and
 *       right on a slope. In the small dark window sits his figure. It is in the frame in both,
 *       upright and as large in one as in the other.
 *   <li>{@code f43_riders_winch}: a thin grey cable goes in a straight line from the middle of the
 *       Jeep's front bumper to a log that stands ahead of it.
 *   <li>{@code f115_hook_on_chest} (F1.15 V5a): a parked Jeep and a shut chest ahead of it and to
 *       its side, seen from the side. The grey cable goes in a straight line from the middle of the
 *       front bumper to the middle of that side of the chest that looks at the player. No screen is
 *       open.
 *   <li>{@code f115_hook_on_truck} (F1.15 V5b): a parked Jeep behind a truck, both looking to the
 *       right, seen from the side. The grey cable goes in a straight line from the middle of the
 *       Jeep's front bumper to the middle of the truck's tail, close under its deck.
 *   <li>{@code f43_riders_dot}: the player stands beside the parked Jeep with the HUD. On the bar
 *       above the hotbar is one dot, in the middle, where the Jeep is. The line "Press ... to
 *       Dismount" may still fade after he got out: that is no fault.
 *   <li>{@code f43_riders_nether}: in the Nether, from outside: the Jeep has come out of a portal
 *       and stands or rolls slowly, with the player at its wheel and another player beside him. No
 *       spark flies, and no dust lies at its wheels.
 * </ul>
 */
public final class VehicleRidersClientGameTest implements FabricClientGameTest {
    /** The inside of a door or of the side of the body, from the middle of the Jeep. */
    private static final double DOOR_LINE = 1.05;

    /** The underside of the closed canvas is at 2.653. */
    private static final double CANVAS = 2.65;

    /** The breath of a player moves his arms; one breath takes about 70 ticks. */
    private static final int BREATH_TICKS = 72;

    private static final int DRIVER_LINES = 8;
    private static final int PASSENGER_LINES = 5;

    /** The list comes back after 10 still ticks, and a changed key shows after 20. */
    private static final int LIST_TICKS = 25;

    private static final int SCREEN_LIMIT_TICKS = 20;

    private static final int HELD_TICKS = 20;

    private static final int LOADING_TICKS = 600;

    /** A vehicle that falls to its ground is down after some ticks, and its dust comes then. */
    private static final int ARRIVAL_TICKS = 30;

    private static final int PORTAL_X = 40;
    private static final int NETHER_Y = 70;

    /** The way from the overworld to the Nether is 8 times shorter there. */
    private static final int NETHER_X = PORTAL_X / 8;

    /** The Nether of a new world is made while the vehicle waits. */
    private static final int TRIP_LIMIT_TICKS = 400;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        // The HUD takes its layout from the real size of the window.
        context.getInput().resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        Saved saved = leaveTheGameAtTheWheel(context);
        ArrivalWatch login = new ArrivalWatch(context, Level.OVERWORLD, saved.jeep);
        try (TestSingleplayerContext world = saved.world.open();
                VehicleScene scene = new VehicleScene(context, world)) {
            part(scene, "a login at the wheel", () -> aLoginIsNoLanding(scene, saved.jeep, login));
            List<VehicleGuest> guests = new ArrayList<>();
            JudgeSheet jeep =
                    new JudgeSheet(
                            "f43_riders_jeep",
                            3,
                            List.of("front", "side", "back", "open", "top_side", "top_back"));
            // No HUD in these parts.
            try (Restore _ = VehicleRun.smallWindow(context)) {
                for (int i = 1; i <= 4; i++) {
                    guests.add(VehicleRun.guest(scene, "Rider" + i, onField(-10, 10 + i)));
                }
                part(scene, "four in the jeep", () -> fourSitInTheJeep(scene, guests, jeep));
                part(
                        scene,
                        "four under the soft top",
                        () -> fourSitUnderTheSoftTop(scene, guests, jeep));
                scene.part("the sheet of the jeep", () -> jeep.save(scene));
                part(scene, "two in the truck", () -> twoSitInTheTruck(scene, guests));
            }
            guests.subList(1, 4).forEach(scene::sendHome);

            part(scene, "the inventory key", () -> theInventoryKeyOpensTheRightScreen(scene));
            part(scene, "the figure on a slope", () -> theFigureStaysInItsFrame(scene));
            part(scene, "the list of the keys", () -> theListShowsTheKeysOfTheRider(scene));
            part(scene, "the list in a small window", () -> theListFitsASmallWindow(scene));
            part(scene, "the winch", () -> theWinchHooksALog(scene));
            part(scene, "the hook in the hand", () -> theHookGoesByHandOnAChest(scene));
            part(scene, "the hook on a truck", () -> theHookGoesByHandOnATruck(scene));
            part(scene, "the portal", () -> twoRidersGoThroughAPortal(scene, guests.getFirst()));
            // Another player would have a dot too.
            scene.sendHome(guests.getFirst());
            part(scene, "the dot", () -> gettingOutLeavesOneDot(scene));
            scene.report();
        } finally {
            context.getInput().resizeWindow(854, 480);
        }
    }

    // ---- A login ----

    /** A saved world whose player sits at the wheel of a Jeep. */
    private record Saved(TestWorldSave world, UUID jeep) {}

    private static Saved leaveTheGameAtTheWheel(ClientGameTestContext context) {
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.floor(Blocks.STONE, -24, -24, 80, 24);
            return new Saved(world.getWorldSave(), parked(scene, VehicleKind.JEEP, 0, 0));
        }
    }

    private static void aLoginIsNoLanding(VehicleScene scene, UUID jeep, ArrivalWatch login) {
        scene.until(
                "the player sits in his jeep after the login",
                100,
                client -> {
                    Entity vehicle = client.player.getVehicle();
                    return vehicle != null && vehicle.getUUID().equals(jeep);
                });
        scene.hold(VehicleKeys.GAS);
        try (VehicleRun run = new VehicleRun(scene, jeep, "a jeep after a login")) {
            drivesOnWithNoLanding(run, login);
        } finally {
            scene.releaseAll();
        }
    }

    /**
     * With the gas held, the driver drives on as soon as the loading screen is gone, and nothing
     * looks like a landing.
     */
    private static void drivesOnWithNoLanding(VehicleRun run, ArrivalWatch arrival) {
        // Slow, or it leaves the room in the Nether.
        run.atMost(4);
        Vec3 start = run.scene.onClient(run.id, VehicleEntity::position);
        run.ticks(
                1,
                now ->
                        run.check(
                                now.car().seatOf(now.client().player) == 0,
                                "the player is not at the wheel"));
        // The game shows its loading screen until the land is there. A car takes no gas under one.
        run.until("the land is loaded", LOADING_TICKS, now -> now.client().gui.screen() == null);
        run.until("the driver drives on", 20, now -> now.car().position().distanceTo(start) > 1);
        run.scene.release(VehicleKeys.GAS);
        run.ticks(ARRIVAL_TICKS, now -> {});
        arrival.end(run, ARRIVAL_TICKS);
    }

    // ---- How they sit ----

    private static UUID full(
            VehicleScene scene, VehicleKind kind, int variation, List<VehicleGuest> guests) {
        UUID id = VehicleRun.placed(scene, kind, onField(0, 0), EAST, variation);
        for (int seat = 0; seat < kind.spec().seats().size(); seat++) {
            scene.seat(id, seat, guests.get(seat));
            lookAhead(scene, guests.get(seat));
        }
        scene.stand(onField(8, 14), onField(0, 0));
        scene.settle();
        return id;
    }

    private static void lookAhead(VehicleScene scene, VehicleGuest guest) {
        scene.change(level -> {
            guest.setYRot(EAST);
            guest.setYHeadRot(EAST);
            guest.setXRot(0);
        });
    }

    private static void fourSitInTheJeep(
            VehicleScene scene, List<VehicleGuest> guests, JudgeSheet sheet) {
        UUID id = full(scene, VehicleKind.JEEP, 1, guests);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep with four players")) {
            run.ticks(BREATH_TICKS, now -> requireArmsInside(run, now));
            run.ticks(
                    1,
                    now -> {
                        requireOnTheirSeats(run, now);
                        look(run, now, sheet.cell("front"), 5.5, 1.5, 3);
                        look(run, now, sheet.cell("side"), 0, 5.5, 2.4);
                        look(run, now, sheet.cell("back"), -6, 1.5, 3);
                    });
        }
    }

    private static void look(
            VehicleRun run,
            VehicleRun.Moment now,
            Consumer<NativeImage> cell,
            double forward,
            double left,
            double up) {
        run.pictureFrom(
                now.client(),
                cell,
                VehicleRun.beside(now.car(), forward, left, up),
                VehicleRun.beside(now.car(), -0.8, 0, 1.6));
    }

    private static List<DrawnFigure> figures(VehicleRun.Moment now) {
        return now.car().getPassengers().stream()
                .sorted((a, b) -> now.car().seatOf(a) - now.car().seatOf(b))
                .map(rider -> DrawnFigure.of(now.client(), (Player) rider, now.car(), END_OF_TICK))
                .toList();
    }

    /** No sleeve: it lies a hair outside the arm, and not every skin has one. */
    private static final Predicate<String> ARM = name -> name.endsWith("_arm");

    private static void requireArmsInside(VehicleRun run, VehicleRun.Moment now) {
        List<DrawnFigure> riders = figures(now);
        require(riders.size() == 4, "Only " + riders.size() + " players sit in the jeep");
        for (int seat = 0; seat < riders.size(); seat++) {
            double outward = riders.get(seat).most(ARM, corner -> Math.abs(corner.left()));
            run.check(
                    outward <= DOOR_LINE,
                    now.tick(),
                    "an arm on seat " + seat + " reaches " + outward + " from the middle");
        }
        double left = riders.get(2).least(ARM, VehicleSpec.Point::left);
        double right = riders.get(3).most(ARM, VehicleSpec.Point::left);
        run.check(
                left >= right,
                now.tick(),
                "the arms of the rear riders are " + (right - left) + " in each other");
    }

    private static void requireOnTheirSeats(VehicleRun run, VehicleRun.Moment now) {
        List<DrawnFigure> riders = figures(now);
        VehicleSpec spec = now.car().spec();
        for (int seat = 0; seat < riders.size(); seat++) {
            VehicleSpec.Point place = spec.seats().get(seat);
            DrawnFigure rider = riders.get(seat);
            double low = rider.least(name -> name.equals("body"), VehicleSpec.Point::up);
            double middle =
                    (rider.least(name -> name.equals("body"), VehicleSpec.Point::left)
                                    + rider.most(
                                            name -> name.equals("body"), VehicleSpec.Point::left))
                            / 2;
            run.check(
                    Math.abs(low - spec.seatUp(seat, now.car().variation())) < 0.2
                            && Math.abs(middle - place.left()) < 0.05,
                    "the body on seat "
                            + seat
                            + " ends at "
                            + low
                            + " and is "
                            + middle
                            + " to the left; its seat is "
                            + place);
        }
    }

    private static boolean isClosed(VehicleEntity car) {
        return car.spec().closedRoof(car.variation(), car.parts());
    }

    private static void fourSitUnderTheSoftTop(
            VehicleScene scene, List<VehicleGuest> guests, JudgeSheet sheet) {
        int soft = 2;
        // The tested player presses the key at the wheel, so one guest stays outside.
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, soft);
        scene.seat(id, 0);
        for (int seat = 1; seat <= 3; seat++) {
            scene.seat(id, seat, guests.get(seat - 1));
        }
        scene.settle();
        pressRoofKey(scene, id, false);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep whose top is open")) {
            run.ticks(5, now -> {});
            run.ticks(1, now -> look(run, now, sheet.cell("open"), 0, 6, 3.5));
        }
        pressRoofKey(scene, id, true);

        scene.getOut();
        scene.seat(id, 0, guests.get(3));
        guests.forEach(guest -> lookAhead(scene, guest));
        scene.stand(onField(8, 14), onField(0, 0));
        scene.settle();
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep with a closed soft top")) {
            run.ticks(
                    1,
                    now -> {
                        requireHeadsUnderTheCanvas(run, now);
                        requireOnTheirSeats(run, now);
                        look(run, now, sheet.cell("top_side"), 0, 6, 3);
                        look(run, now, sheet.cell("top_back"), -6, 2, 3.5);
                    });
        }
    }

    private static void pressRoofKey(VehicleScene scene, UUID id, boolean closed) {
        scene.context.getInput().pressKey(VehicleKeys.ROOF);
        scene.until(
                "the roof key sets the roof to closed = " + closed,
                20,
                client -> isClosed(VehicleScene.vehicle(client.level, id)) == closed);
    }

    private static void requireHeadsUnderTheCanvas(VehicleRun run, VehicleRun.Moment now) {
        List<DrawnFigure> riders = figures(now);
        require(riders.size() == 4, "Only " + riders.size() + " sit under the soft top");
        for (int seat = 0; seat < riders.size(); seat++) {
            // The hair is a layer round the head, and it was what came through the canvas.
            double top =
                    riders.get(seat).most(name -> name.startsWith("head"), VehicleSpec.Point::up);
            run.check(
                    top <= CANVAS,
                    "the head on seat "
                            + seat
                            + " goes up to "
                            + top
                            + ", the canvas is at "
                            + CANVAS);
        }
    }

    private static void twoSitInTheTruck(VehicleScene scene, List<VehicleGuest> guests) {
        UUID id = full(scene, VehicleKind.TRUCK, 1, guests);
        try (VehicleRun run = new VehicleRun(scene, id, "a truck with two players")) {
            run.ticks(
                    1,
                    now -> {
                        run.check(
                                now.car().getPassengers().size() == 2,
                                "in its cab sit " + now.car().getPassengers().size());
                        run.pictureFrom(
                                now.client(),
                                "f43_riders_truck",
                                VehicleRun.beside(now.car(), 5.5, 1, 3.4),
                                VehicleRun.beside(now.car(), 0, 0, 2.7));
                    });
        }
    }

    // ---- The inventory ----

    private static void theInventoryKeyOpensTheRightScreen(VehicleScene scene) {
        scene.gameMode(GameType.SURVIVAL);
        try {
            for (VehicleKind kind : VehicleKind.values()) {
                boolean isTruck = kind == VehicleKind.TRUCK;
                for (int seat = 0; seat < kind.spec().seats().size(); seat++) {
                    UUID id = VehicleRun.placed(scene, kind, onField(0, 0), EAST, 1);
                    scene.seat(id, seat);
                    scene.context.getInput().pressKey(options -> options.keyInventory);
                    String name = VehicleRun.word(kind) + ", seat " + seat;
                    scene.until(
                            name + ": the inventory key opens a screen",
                            SCREEN_LIMIT_TICKS,
                            client -> client.gui.screen() instanceof AbstractContainerScreen<?>);
                    scene.context.runOnClient(client -> {
                        boolean isOwn = client.gui.screen() instanceof InventoryScreen;
                        scene.check(
                                isOwn != isTruck,
                                name + ": the inventory key opens " + client.gui.screen());
                        int slots = client.player.containerMenu.slots.size();
                        scene.check(
                                !isTruck || slots == 27 + 36,
                                name + ": the goods have " + slots + " slots with his own");
                    });
                    scene.input.closeScreen();
                    scene.check(
                            scene.onClient(id, car -> car.getPassengers().size()) == 1,
                            name + ": he lost his seat");
                    VehicleRun.leave(scene, id);
                }
            }
        } finally {
            scene.gameMode(GameType.CREATIVE);
        }
    }

    private static void theFigureStaysInItsFrame(VehicleScene scene) {
        Ramp.SLABS.build(scene, 20, 8, 40, -5, 5);
        JudgeSheet sheet =
                new JudgeSheet("f43_riders_inventory", 2, List.of("flat", "slope"), 640, 600);
        scene.gameMode(GameType.SURVIVAL);
        try (Restore _ = scene.withHud()) {
            for (boolean isSlope : new boolean[] {false, true}) {
                // Its nose is over a higher step than its middle.
                Vec3 at = isSlope ? onField(28, 0).add(0, 6, 0) : onField(0, 0);
                UUID id = parked(scene, VehicleKind.JEEP, 1, at, EAST);
                // With no key held it stands, also on a slope.
                scene.context.waitTicks(20);
                double pitch =
                        scene.context.computeOnClient(client ->
                                VehicleProbe.stance(
                                                VehicleScene.vehicle(client.level, id), END_OF_TICK)
                                        .groundPitch());
                scene.check(
                        isSlope ? pitch > 20 : Math.abs(pitch) < 1,
                        "The Jeep of the inventory stands at " + pitch + " degrees");
                scene.input.openInventory();
                scene.input.parkMouse();
                var picture =
                        scene.context.computeOnClient(client ->
                                VehicleRun.shoot(
                                        client,
                                        END_OF_TICK,
                                        sheet.cell(isSlope ? "slope" : "flat")));
                scene.finish(List.of(picture));
                scene.input.closeScreen();
                VehicleRun.leave(scene, id);
            }
            sheet.save(scene);
        } finally {
            scene.gameMode(GameType.CREATIVE);
            Ramp.clear(scene, 20, 40, -5, 5, 8);
        }
    }

    // ---- The list of the keys ----

    /** Returns the lines of the list: an action and its key in square brackets. */
    private static List<String> list(Minecraft client) {
        return VehicleRun.hudText(client).stream()
                .map(GuiProbe.DrawnText::value)
                .filter(text -> text.matches(".+ \\[.+]"))
                .toList();
    }

    private static void theListShowsTheKeysOfTheRider(VehicleScene scene) {
        VehicleRun.bind(scene, VehicleKeys.HORN, GLFW.GLFW_KEY_N);
        JudgeSheet sheet = JudgeSheet.whole("f43_riders_keys", 2, List.of("driver", "passenger"));
        try (Restore _ = scene.withHud()) {
            UUID id = parked(scene, VehicleKind.JEEP, 0, 0);
            try (VehicleRun run = new VehicleRun(scene, id, "the driver's list of keys")) {
                run.ticks(LIST_TICKS, now -> {});
                run.ticks(
                        1,
                        now -> {
                            List<String> lines = list(now.client());
                            run.check(
                                    lines.size() == DRIVER_LINES && lines.contains("Horn [N]"),
                                    "with the horn on N it shows " + lines);
                            run.picture(now.client(), sheet.cell("driver"), END_OF_TICK);
                        });
                scene.hold(VehicleKeys.GAS);
                run.atMost(5);
                run.ticks(6, now -> {});
                run.ticks(
                        15,
                        now ->
                                run.check(
                                        list(now.client()).isEmpty(),
                                        now.tick(),
                                        "while he drives it shows " + list(now.client())));
            }
            stop(scene, id, "a jeep whose driver reads the list");
            try (VehicleRun run = new VehicleRun(scene, id, "the list after a stop")) {
                int ticks =
                        run.until(
                                "the list is back",
                                LIST_TICKS,
                                now -> list(now.client()).size() == DRIVER_LINES);
                run.check(ticks >= 3, "it is back at once, after " + ticks + " ticks");
            }
            scene.context.getInput().pressKey(VehicleKeys.SEAT);
            scene.until(
                    "he sits on seat 1",
                    10,
                    client -> VehicleScene.vehicle(client.level, id).seatOf(client.player) == 1);
            requirePassengerList(scene, id, sheet);
            sheet.save(scene);
        } finally {
            VehicleRun.bind(scene, VehicleKeys.HORN, GLFW.GLFW_KEY_H);
        }
    }

    private static void requirePassengerList(VehicleScene scene, UUID id, JudgeSheet sheet) {
        try (VehicleRun run = new VehicleRun(scene, id, "a passenger's list of keys")) {
            run.ticks(2, now -> {});
            run.ticks(
                    1,
                    now -> {
                        List<String> lines = list(now.client());
                        boolean hasOther =
                                lines.stream()
                                        .anyMatch(line ->
                                                line.startsWith("Horn")
                                                        || line.startsWith("Winch")
                                                        || line.startsWith("Handbrake"));
                        run.check(
                                lines.size() == PASSENGER_LINES && !hasOther, "it shows " + lines);
                        run.picture(now.client(), sheet.cell("passenger"), END_OF_TICK);
                    });
            // The next free seats are 2, 3 and the driver's.
            for (int press = 0; press < 3; press++) {
                scene.context.getInput().pressKey(VehicleKeys.SEAT);
                run.ticks(5, now -> {});
            }
            run.ticks(
                    1,
                    now -> {
                        run.check(
                                now.car().seatOf(now.client().player) == 0,
                                "the seat key did not bring him back to the wheel");
                        run.check(
                                list(now.client()).size() == DRIVER_LINES,
                                "at the wheel he reads " + list(now.client()));
                    });
        }
    }

    private static void theListFitsASmallWindow(VehicleScene scene) {
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 1);
        scene.stand(onField(0, 4), onField(0, 0));
        scene.context.getInput().resizeWindow(640, 480);
        int scale = scene.context.computeOnClient(client -> client.options.guiScale().get());
        scene.context.runOnClient(client -> client.options.guiScale().set(2));
        try (Restore _ = scene.withHud()) {
            scene.seat(id, 0);
            scene.turnView(EAST, 8);
            scene.context.waitTicks(5);
            // At the real size of the window: the HUD must not be laid out for another one.
            scene.context.takeScreenshot("f43_riders_narrow_list");
            scene.context.waitTicks(80);
            scene.context.runOnClient(client ->
                    scene.check(
                            list(client).size() == DRIVER_LINES,
                            "In a small window the list is " + list(client)));
            scene.context.takeScreenshot("f43_riders_narrow_list_later");
        } finally {
            scene.context.runOnClient(client -> client.options.guiScale().set(scale));
            scene.context
                    .getInput()
                    .resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        }
    }

    // ---- The winch and the dot ----

    private static void theWinchHooksALog(VehicleScene scene) {
        BlockPos log = new BlockPos(11, VehicleScene.GROUND_Y + 1, 0);
        BlockState wood = Blocks.OAK_LOG.defaultBlockState();
        scene.box(wood, log.getX(), log.getY() - 1, 0, log.getX(), log.getY() + 2, 0);
        UUID id = parked(scene, VehicleKind.JEEP, 0, 0);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep with a winch")) {
            Vec3 post = Vec3.atCenterOf(log);
            run.ticks(
                    3,
                    now ->
                            run.check(
                                    nearestCorner(now, post) > 5,
                                    now.tick(),
                                    "a cable shows before the hook is on"));
            scene.hookByHand(id, log);
            run.until("the cable is on the log", 20, now -> log.equals(now.car().winchBlock()));
            run.ticks(3, now -> {});
            run.ticks(
                    1,
                    now -> {
                        Vec3 hook = Vec3.atCenterOf(now.car().winchBlock());
                        double off = nearestCorner(now, hook);
                        run.check(off < 1, "the drawn cable ends " + off + " blocks from the log");
                        run.pictureFrom(
                                now.client(),
                                "f43_riders_winch",
                                VehicleRun.beside(now.car(), 6.5, -7, 2.5),
                                VehicleRun.beside(now.car(), 6, 0, 0.8));
                    });
            scene.context.getInput().pressKey(VehicleKeys.WINCH);
            run.until("the key lets it go", 20, now -> now.car().winchBlock() == null);
        } finally {
            Ramp.clear(scene, log.getX(), log.getX(), 0, 0, 3);
        }
    }

    /**
     * Clicks with the mouse, as in play: one on the bumper, then two on the front of a chest, and
     * the hook is off. A fourth click opens the chest, so nothing else had kept it shut.
     */
    private static void theHookGoesByHandOnAChest(VehicleScene scene) {
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 1);
        BlockPos chest = new BlockPos(9, VehicleScene.GROUND_Y, 3);
        setBlock(
                scene,
                chest,
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        try {
            takeTheHook(scene, id);

            Vec3 front = PlayerInput.faceCentre(chest, Direction.SOUTH).subtract(0, 0.1, 0);
            aimAtTheChest(scene, chest, front);
            Vec3 aimed = scene.context.computeOnClient(client -> client.hitResult.getLocation());
            holdUse(scene);
            scene.context.runOnClient(client -> {
                Vec3 hook = VehicleWinch.hook(VehicleScene.vehicle(client.level, id));
                scene.check(
                        hook != null && hook.closerThan(aimed, 0.01),
                        "he has clicked at " + aimed + ", and the hook is at " + hook);
                scene.check(client.gui.screen() == null, "the chest has opened");
            });
            scene.stand(
                    new Vec3(5.5, VehicleScene.GROUND_Y + 1, 9.5),
                    new Vec3(6, VehicleScene.GROUND_Y + 0.5, 1.5));
            scene.picture("f115_hook_on_chest");

            aimAtTheChest(scene, chest, front);
            holdUse(scene);
            scene.context.runOnClient(client -> {
                requireOnBumper(scene, client, id);
                scene.check(client.gui.screen() == null, "the chest has opened with the hook");
            });
            scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            scene.context.waitForScreen(AbstractContainerScreen.class);
            scene.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            scene.context.waitForScreen(null);
        } finally {
            scene.discard(id);
            setBlock(scene, chest, Blocks.AIR.defaultBlockState());
        }
    }

    /** The truck stands ahead of the Jeep. He clicks its tail twice: on it, and off again. */
    private static void theHookGoesByHandOnATruck(VehicleScene scene) {
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 1);
        UUID truck = VehicleRun.placed(scene, VehicleKind.TRUCK, onField(20, 0), EAST, 1);
        try {
            takeTheHook(scene, id);
            Vec3 tail = scene.point(truck, VehicleSpec.TRUCK.tail(), 0, 1.2);
            aimAtVehicle(scene, truck, tail.add(-2, -1.2, 0), tail);
            holdUse(scene);
            scene.context.runOnClient(client -> {
                VehicleEntity jeep = VehicleScene.vehicle(client.level, id);
                VehicleEntity held = VehicleScene.vehicle(client.level, truck);
                scene.check(
                        jeep.winchEntityId() == held.getId(),
                        "after a click on the tail of the truck the hook is not on it");
            });
            scene.stand(tail.add(-3.5, -0.2, 8), tail.add(-3, -0.4, 0));
            scene.picture("f115_hook_on_truck");

            aimAtVehicle(scene, truck, tail.add(-2, -1.2, 0), tail);
            holdUse(scene);
            scene.context.runOnClient(client -> requireOnBumper(scene, client, id));
        } finally {
            scene.discard(id);
            scene.discard(truck);
        }
    }

    private static void takeTheHook(VehicleScene scene, UUID jeep) {
        scene.input.put(Map.of(0, ItemStack.EMPTY));
        Vec3 bumper = scene.point(jeep, 2.8, 0, 0.9);
        aimAtVehicle(scene, jeep, bumper.add(2.2, -0.9, 0), bumper);
        holdUse(scene);
        scene.context.runOnClient(client ->
                scene.check(
                        VehicleScene.vehicle(client.level, jeep).winchHolderId()
                                == client.player.getId(),
                        "after a click on the bumper he does not have the hook"));
    }

    private static void requireOnBumper(VehicleScene scene, Minecraft client, UUID jeep) {
        scene.check(
                VehicleWinch.isOnBumper(VehicleScene.vehicle(client.level, jeep)),
                "after a second click the hook is not back on the bumper");
    }

    private static void aimAtVehicle(VehicleScene scene, UUID id, Vec3 feet, Vec3 target) {
        scene.stand(feet, target);
        scene.until(
                "the crosshair is on the vehicle",
                VehicleWorkshop.AIM_LIMIT_TICKS,
                client ->
                        client.hitResult instanceof EntityHitResult hit
                                && hit.getEntity() instanceof VehicleSectionEntity section
                                && section.parent() == VehicleScene.vehicle(client.level, id));
    }

    private static void aimAtTheChest(VehicleScene scene, BlockPos chest, Vec3 front) {
        scene.stand(front.add(0, -0.4, 2.0), front);
        scene.until(
                "the crosshair is on the chest",
                VehicleWorkshop.AIM_LIMIT_TICKS,
                client ->
                        client.hitResult instanceof BlockHitResult hit
                                && hit.getBlockPos().equals(chest));
    }

    /** Holds the use button down for a second. The game would click again every 4 ticks. */
    private static void holdUse(VehicleScene scene) {
        scene.context.getInput().holdMouseFor(GLFW.GLFW_MOUSE_BUTTON_RIGHT, HELD_TICKS);
        scene.input.sync();
    }

    private static void setBlock(VehicleScene scene, BlockPos at, BlockState state) {
        scene.box(state, at.getX(), at.getY(), at.getZ(), at.getX(), at.getY(), at.getZ());
    }

    /** Returns how near anything that the game draws of the vehicle comes to a place. */
    private static double nearestCorner(VehicleRun.Moment now, Vec3 place) {
        Vec3 way = place.subtract(VehicleRun.beside(now.car(), 0, 0, 0));
        double nearest = Double.POSITIVE_INFINITY;
        for (DrawnVehicle.Pass pass :
                DrawnVehicle.of(now.client(), now.car(), END_OF_TICK).passes()) {
            for (int corner = 0; corner < pass.size(); corner++) {
                nearest = Math.min(nearest, pass.place(corner).distanceTo(way));
            }
        }
        return nearest;
    }

    private static void gettingOutLeavesOneDot(VehicleScene scene) {
        double before = outsideDistance(scene);
        UUID id = parked(scene, VehicleKind.JEEP, 0, 0);
        scene.check(dots(scene).isEmpty(), "At the wheel he has dots: " + dots(scene));
        scene.context.waitTicks(5);
        scene.getOut();
        scene.until(
                "the dot of the jeep comes",
                20,
                client -> client.player.connection.getWaypointManager().hasWaypoints());
        scene.context.waitTicks(10);
        List<String> dots = dots(scene);
        scene.check(
                dots.size() == 1 && dots.getFirst().contains(id.toString()),
                "After getting out he has the dots " + dots + ", not one for " + id);
        double after = outsideDistance(scene);
        scene.check(
                Math.abs(after - before) < 0.05,
                "On foot his outside view was " + before + " away, and after the ride " + after);
        scene.stand(onField(-8, 0), onField(0, 0).add(0, 1, 0));
        try (Restore _ = scene.withHud()) {
            scene.context.waitTicks(5);
            scene.picture("f43_riders_dot");
        }
        // The next ride takes the dot away.
        scene.seat(id, 0);
        scene.context.waitTicks(5);
        scene.check(dots(scene).isEmpty(), "Back at the wheel he has dots: " + dots(scene));
    }

    private static List<String> dots(VehicleScene scene) {
        return scene.context.computeOnClient(client -> {
            List<String> dots = new ArrayList<>();
            client.player
                    .connection
                    .getWaypointManager()
                    .forEachWaypoint(client.player, dot -> dots.add(dot.id().toString()));
            return dots;
        });
    }

    /** Returns how far the outside view of a player on foot is from his eyes, on open ground. */
    private static double outsideDistance(VehicleScene scene) {
        scene.stand(onField(-14, -14), onField(-8, -14).add(0, 1.6, 0));
        scene.ownView(CameraType.THIRD_PERSON_BACK);
        scene.context.waitTicks(20);
        double distance =
                scene.context.computeOnClient(client ->
                        VehicleRun.view(client, END_OF_TICK)
                                .place()
                                .distanceTo(client.player.getEyePosition()));
        scene.ownView(CameraType.FIRST_PERSON);
        return distance;
    }

    // ---- The portal ----

    private static void twoRidersGoThroughAPortal(VehicleScene scene, VehicleGuest guest) {
        scene.world
                .getServer()
                .runOnServer(server -> {
                    ServerLevel nether = server.getLevel(Level.NETHER);
                    require(nether != null, "The world has no Nether");
                    // A room with a portal, so that the way out does not hang on the caves of this
                    // seed.
                    room(nether, NETHER_X, NETHER_Y);
                    portal(nether, NETHER_X, NETHER_Y);
                    portal(server.overworld(), PORTAL_X, VehicleScene.GROUND_Y);
                });
        UUID id = parked(scene, VehicleKind.JEEP, PORTAL_X - 16, 0);
        scene.seat(id, 1, guest);
        ArrivalWatch arrival = new ArrivalWatch(scene.context, Level.NETHER, id);
        scene.hold(VehicleKeys.GAS);
        scene.until(
                "the jeep takes the player to the Nether",
                TRIP_LIMIT_TICKS,
                client ->
                        client.level != null
                                && client.level.dimension() == Level.NETHER
                                && client.level.getEntity(id) instanceof VehicleEntity
                                && client.player.getVehicle() != null);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep that came through a portal")) {
            run.ticks(
                    1,
                    now -> {
                        List<Integer> seats =
                                now.car().getPassengers().stream().map(now.car()::seatOf).toList();
                        run.check(
                                seats.size() == 2 && seats.contains(0) && seats.contains(1),
                                "on the other side the taken seats are " + seats);
                    });
            // The gas key is still down.
            drivesOnWithNoLanding(run, arrival);
            // The game draws no vehicle before the ground round it.
            scene.settle();
            run.ticks(
                    1,
                    now -> {
                        run.pictureOutside(
                                now.client(), "f43_riders_nether", now.car().getYRot() + 30, 20);
                        run.check(
                                now.client()
                                        .levelRenderer
                                        .isSectionCompiledAndVisible(now.car().blockPosition()),
                                "the picture of the Nether has no jeep in it");
                    });
        } finally {
            scene.releaseAll();
            scene.travel(Level.OVERWORLD, onField(0, 10), onField(0, 0));
        }
    }

    private static void room(ServerLevel level, int x, int y) {
        for (BlockPos pos : BlockPos.betweenClosed(x - 20, y - 1, -20, x + 20, y + 7, 20)) {
            boolean isFloor = pos.getY() == y - 1;
            set(level, pos, isFloor ? Blocks.SMOOTH_STONE : Blocks.AIR);
        }
    }

    /** Builds a portal across the road that is wide enough for a vehicle. */
    private static void portal(ServerLevel level, int x, int y) {
        for (BlockPos pos : BlockPos.betweenClosed(x, y - 1, -3, x, y + 5, 3)) {
            boolean isFrame =
                    Math.abs(pos.getZ()) == 3 || pos.getY() == y - 1 || pos.getY() == y + 5;
            if (isFrame) {
                set(level, pos, Blocks.OBSIDIAN);
            }
        }
        BlockState inside =
                Blocks.NETHER_PORTAL
                        .defaultBlockState()
                        .setValue(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (BlockPos pos : BlockPos.betweenClosed(x, y, -2, x, y + 4, 2)) {
            level.setBlock(pos, inside, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(
                pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
