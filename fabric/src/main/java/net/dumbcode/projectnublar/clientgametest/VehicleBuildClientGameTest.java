package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.VehicleWorkshop.Shot;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F4.3, scene 1: a player builds a Jeep and a truck part by part with real clicks, changes the roof
 * and dyes them. Then he carries the hook of a winch. All pictures are taken at noon on flat grey
 * stone, and only those of the hook have a HUD. What a correct picture shows. A see-through part is
 * orange, brighter where its texture is bright, and half see-through, as the lead's pick "strong"
 * in {@code docs/mockups/f1.15/ghosts-and-arms/shots/}:
 *
 * <p>The Jeep. In pictures 01, 03, 06 to 10 the camera stands before the left front corner of the
 * Jeep, a little above it.
 *
 * <ul>
 *   <li>{@code f43_build_01_jeep_body}: a red and sand coloured Jeep body with no wheel and no
 *       seats. It rests low, its underside on the stone: no gap below it, and not sunk in.
 *   <li>{@code f43_build_02_ghost_front_left}: seen from the left side, the same body, and at its
 *       left front wheel place one see-through wheel that stands on the stone. No other wheel.
 *   <li>{@code f43_build_03_first_wheel}: one solid wheel, front left. The body now stands about
 *       half a block higher than in 01, at driving height. No see-through part.
 *   <li>{@code f43_build_04_ghost_rear_right}: seen from the right side, one see-through wheel at
 *       the right rear place. The steering wheel is on the Jeep's left side, away from the camera.
 *   <li>{@code f43_build_05_beside_the_page}: a Jeep with seats, a solid wheel at the rear left and
 *       a see-through wheel at the front left; the body hides the two right wheels. The solid tyre
 *       stands on the stone and fills its wheel arch with no more than a small gap. Compare it with
 *       {@code docs/mockups/f4.3/vehicles/shots/building-seats-A.png}: the same side, seats and
 *       see-through wheel. The page has no wheel at the rear left, and it draws the body 0.15 block
 *       higher; both are allowed.
 *   <li>{@code f115_build_jeep_ghost_seats}: seen from the left side and above, a Jeep with four
 *       solid wheels and no doors. The cushions and the backrests are see-through and orange.
 *   <li>{@code f115_build_jeep_no_doors}: the Jeep of 06, but both door openings are open: no door
 *       panel on either side. Both mirrors stay, each with its arm on the body beside the
 *       windscreen. The teal seats show through the left opening.
 *   <li>{@code f115_build_jeep_ghost_door}: seen from the left side, one see-through door in the
 *       left opening, flush with the side of the body. The mirrors are solid. The right side has no
 *       door and no see-through part.
 *   <li>{@code f43_build_06_finished}: the finished Jeep with two doors and two mirrors, a grey
 *       roll bar in front, a brown hoop behind and teal seats. The two left wheels stand on the
 *       stone; the body hides the others.
 *   <li>{@code f43_build_07_soft_top}: the same Jeep with a closed canvas roof and closed sides,
 *       which have clear windows.
 *   <li>{@code f43_build_08_open}: the same Jeep with no roof, no roll bar and no hoop.
 *   <li>{@code f43_build_09_four_colours}: the grey roll bar and the brown hoop again. The sand
 *       coloured body is light blue, the red stripes are yellow, the lettering 21 on the side and
 *       JP21 on the hood is magenta (pink-purple), the seats are lime green. The painted shading
 *       still shows. Tyres, lamps, glass and the round badge have their own colours. With {@code
 *       _soft_top} and {@code _open} at the end: the same colours on the other two roofs, with the
 *       lettering 13 and JP13, and 10 and JP10. The lime seats show through the windows of the soft
 *       top. Known, and no fault, in all three and in 10: a small sand coloured patch stays on the
 *       door under the mirror arm, at pixel (715, 312), because the artist's mask for the dye has a
 *       hole there.
 *   <li>{@code f43_build_10_number_washed}: as 09, but the lettering has its first colour again.
 *   <li>{@code f43_build_11_jeep_shadow}: the Jeep from the side, from low down. The game's own
 *       round shadow lies on the stone under it: one even dark tone with a clear edge.
 * </ul>
 *
 * <p>The truck. The camera stands before its left front corner.
 *
 * <ul>
 *   <li>{@code f43_build_12_chassis}: a long chassis with no cab, no deck and no wheel, its lowest
 *       part on the stone.
 *   <li>{@code f115_build_truck_blocked_cab}: seen from the left side, planks lie 3 blocks above
 *       the stone over the front end of the chassis. The see-through cab under them is red and
 *       reaches up into the planks.
 *   <li>{@code f43_build_13_ghost_cab}: seen from the left side, a see-through cab with no doors at
 *       the front end of the chassis. The three left wheels of the chassis are solid.
 *   <li>{@code f43_build_14_ghost_deck}: a solid cab, and behind it a see-through flat deck.
 *   <li>{@code f115_build_truck_no_doors}: the truck of 15, but both door openings of the cab are
 *       open: no door panel, no side window and no mirror on either side.
 *   <li>{@code f115_build_truck_ghost_door}: seen from the left side, one see-through door with its
 *       window frame and mirror in the left opening of the cab.
 *   <li>{@code f43_build_15_truck}: the finished blue-grey truck: cab with two doors, deck, the
 *       three left wheels on the stone, the exhaust stack behind the cab, no see-through part. The
 *       body hides the right wheels.
 *   <li>{@code f43_build_16_truck_dyed}: as in {@code dye-truck.png} beside the page's picture: the
 *       cab and the deck are orange with darker patches of camouflage, and so are the cross beam
 *       under the deck, the bracket at the rear and the box behind the cab. Tyres, axles, glass,
 *       lamps, the bumper and the boxes at the sides keep their colours.
 *   <li>{@code f43_build_17_truck_seat_red}: from the driver's seat, turned to the right and down:
 *       the passenger's seat is red. The driver's own arm, which holds the steering wheel, can
 *       reach into the lower left corner.
 *   <li>{@code f43_build_18_door_left}: the truck from ahead. The door on its left side, at the
 *       right of the picture, stands open and points outward. The other door is shut. The driver is
 *       the player who looks, so the game does not draw him.
 *   <li>{@code f43_build_19_door_right}: the same with the other door: it is open, at the left of
 *       the picture, and the first one is shut.
 *   <li>{@code f43_build_20_only_the_deck}: from beside the end of the deck, looking away from the
 *       cab. The rear part of the deck fills one side of the picture: the truck does not vanish
 *       when its cab is outside the picture.
 *   <li>{@code f43_build_21_truck_shadow}: the cab from the side, from low down, with shut doors;
 *       its roof is above the edge of the picture. The game's own round shadow lies on the stone
 *       under it: one even dark tone with a clear edge.
 * </ul>
 *
 * <p>{@link VehicleDyeSheet} has the pictures of the dyes of the wheels, the soft top and the
 * doors.
 *
 * <p>The hook in the hand (F1.15 V8). The HUD is at GUI scale 2. The line stands in the middle, a
 * little under the crosshair, with a dark shadow, and nothing else is on the screen but the game's
 * own HUD.
 *
 * <ul>
 *   <li>{@code f115_hook_carried_first_person}: a finished Jeep looks at the camera. A thin grey
 *       cable goes from the middle of its bumper to the lower right corner, beside the player's
 *       hand. White line: "Hook: 9 of 24 blocks".
 *   <li>{@code f115_hook_carried_third_person}: the player from behind, with the Jeep ahead of him
 *       and to the left. The cable goes from the bumper to his right hand, and not to his feet or
 *       his head. The same kind of line, with no key.
 *   <li>{@code f115_hook_line_near}: a log fills the middle. White line: "Hook: 7 of 24 blocks.
 *       [Right Button] attach".
 *   <li>{@code f115_hook_line_far}: the same with a log at the end of the cable. Red line: "Too
 *       far: 26 of 24 blocks".
 *   <li>{@code f115_hook_narrow_near}: as the near one, in a window 320 GUI pixels wide: the line
 *       is still one line and ends well before both edges.
 *   <li>{@code f115_hook_narrow_vehicle}: the tail of a truck in the same window, with the longest
 *       line: "Hook: 7 of 24 blocks. [Right Button] hook this vehicle". It is one line too, and it
 *       is not cut.
 * </ul>
 *
 * <p>The code checks the parts, the roof and the paint after each click, that every part is drawn
 * only while it is on, the see-through part before each click, the colours, the shadows, the place
 * of a new body, that a Jeep that comes into view from far away is solid, and the words of each
 * line for the hook, also those on the bumper from which it comes.
 */
public final class VehicleBuildClientGameTest implements FabricClientGameTest {
    private static final int FIELD_OF_VIEW = 50;

    /** The dyes of four zones: light blue 3, yellow 4, magenta 2, lime 5; each id + 1. */
    private static final int BODY_PAINT = 4;

    private static final int STRIPES_PAINT = 5 * 17;
    private static final int NUMBER_PAINT = 3 * 17 * 17;
    private static final int SEATS_PAINT = 6 * 17 * 17 * 17;

    /** The camouflage of the truck in orange, 1, and its seats in red, 14; each id + 1. */
    private static final int TRUCK_PAINT = 2;

    private static final int TRUCK_SEATS_PAINT = 15 * 17 * 17 * 17;

    /** The Jeep whose hook he carries; it looks to the east, away from the other vehicles. */
    private static final Vec3 HOOK_JEEP = new Vec3(24, VehicleScene.GROUND_Y, 40.5);

    private static final int HOOK_GUI_SCALE = 2;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = scene.fieldOfView(FIELD_OF_VIEW)) {
            scene.stand(
                    new Vec3(8.5, VehicleScene.GROUND_Y, 8.5),
                    new Vec3(9, VehicleScene.GROUND_Y, 12));
            scene.floor(Blocks.STONE, -32, -32, 95, 63);
            scene.settle();
            scene.input.select(0);

            scene.part("the Jeep", () -> jeep(scene));
            scene.part("the truck", () -> truck(scene));
            scene.part("the sheet of the dyes", () -> VehicleDyeSheet.take(scene));
            scene.part("the hook in the hand", () -> hookInTheHand(scene));
            scene.report();
        }
    }

    private static void jeep(VehicleScene scene) {
        VehicleWorkshop jeep =
                VehicleWorkshop.place(
                        scene,
                        VehicleKind.JEEP,
                        new ItemStack(VehicleInit.JEEP_BODY.get()),
                        new Vec3(8.5, VehicleScene.GROUND_Y, 8.5),
                        -50);
        buildJeep(jeep);
        scene.part("the page's picture", () -> besideThePage(scene));
        scene.part("the roofs", () -> changeRoof(jeep));
        scene.part("the dyes of the Jeep", () -> dyeJeep(jeep));
        scene.part("the shadow", () -> jeep.checkShadow("f43_build_11_jeep_shadow"));
        scene.part(
                "a Jeep from far away",
                () -> {
                    try (Restore _ = scene.normalEntityDistance()) {
                        comeFromFarAway(jeep);
                    }
                });
    }

    private static void truck(VehicleScene scene) {
        VehicleWorkshop truck =
                VehicleWorkshop.place(
                        scene,
                        VehicleKind.TRUCK,
                        new ItemStack(VehicleInit.TRUCK_CHASSIS.get()),
                        new Vec3(58.5, VehicleScene.GROUND_Y, 8.5),
                        25);
        buildTruck(truck);
        scene.part("the dyes of the truck", () -> dyeTruck(truck));
        scene.part("the doors", () -> openDoors(truck));
        scene.part("the deck alone", () -> lookAtTheDeckOnly(truck));
        scene.part("the shadow", () -> truck.checkShadow("f43_build_21_truck_shadow"));
    }

    // ---- The Jeep ----

    private static void buildJeep(VehicleWorkshop jeep) {
        VehicleScene scene = jeep.scene;
        double restingTop = jeep.top();
        jeep.checkOnGround("the Jeep body with no wheel");
        jeep.pictureFromFront("f43_build_01_jeep_body");

        // The order of the wheels: front left, rear left, front right, rear right.
        jeep.addWheel(0, 0.6, Shot.besideWheel("f43_build_02_ghost_front_left", 1.69, 1));
        double rise = jeep.top() - restingTop;
        scene.check(
                Math.abs(rise - 0.5) < VehicleWorkshop.GROUND_TOLERANCE,
                "The first wheel lifts the Jeep body by " + rise + " blocks, not by 0.5");
        jeep.pictureFromFront("f43_build_03_first_wheel");
        jeep.addWheel(3, 0.6, Shot.besideWheel("f43_build_04_ghost_rear_right", -1.69, -1));
        // At the foot of the missing wheel, where the solid body ends once all wheels are on.
        jeep.addWheel(2, 0.1, null);
        jeep.addWheel(1, 0.6, null);

        Shot seatsShot =
                new Shot("f115_build_jeep_ghost_seats", new VehicleSpec.Point(0.6, 4.2, 3.4));
        jeep.add(VehicleInit.SEATS.get(), new VehicleSpec.Point(-0.4, 1.4, 1.2), 5, seatsShot);
        jeep.pictureFromFront("f115_build_jeep_no_doors");
        VehicleSpec.Point door = new VehicleSpec.Point(-0.3, 1.1, 1.2);
        Shot doorShot =
                new Shot("f115_build_jeep_ghost_door", new VehicleSpec.Point(0.6, 4.6, 2.4));
        jeep.addDoor(VehicleInit.JEEP_DOOR.get(), true, door, doorShot);
        jeep.addDoor(VehicleInit.JEEP_DOOR.get(), false, door, null);
        jeep.checkFinished();
        jeep.pictureFromFront("f43_build_06_finished");
    }

    /** The state of the page's picture, which a player cannot build: seats with a wheel missing. */
    private static void besideThePage(VehicleScene scene) {
        UUID id =
                scene.world
                        .getServer()
                        .computeOnServer(server -> {
                            ServerLevel level = server.overworld();
                            VehicleEntity made =
                                    VehicleKind.JEEP
                                            .entityType()
                                            .create(level, EntitySpawnReason.COMMAND);
                            made.snapTo(-14, VehicleScene.GROUND_Y, 14, 0, 0);
                            for (int bit : new int[] {2, 3, 4, 5, 6, 7}) {
                                made.addPart(bit);
                            }
                            level.addFreshEntity(made);
                            made.ensureSections();
                            return made.getUUID();
                        });
        scene.await(id);
        // From where the page looks, the body is out of a player's reach.
        VehicleWorkshop.longReach(scene, true);
        VehicleWorkshop shown = new VehicleWorkshop(scene, id);
        shown.hold(new ItemStack(VehicleInit.WHEEL.get()));
        scene.hover(scene.point(id, 3.4, 4.6, 4.7), scene.point(id, 0, 0, 0.9));
        shown.awaitAim();
        scene.context.waitTicks(2);
        shown.checkGhost(shown.drawn(), "the front left wheel of the page's picture", 1.69, 1.08);
        scene.picture("f43_build_05_beside_the_page");
        shown.hold(ItemStack.EMPTY);
        VehicleWorkshop.longReach(scene, false);
        scene.discard(id);
    }

    private static void changeRoof(VehicleWorkshop jeep) {
        VehicleScene scene = jeep.scene;
        jeep.checkRoof(1, "jeep_roll_bar.png");
        jeep.clickWrench();
        jeep.checkRoof(2, "jeep_soft_top.png");
        jeep.pictureFromFront("f43_build_07_soft_top");
        jeep.clickWrench();
        jeep.checkRoof(3, "jeep_open.png");
        jeep.pictureFromFront("f43_build_08_open");
        jeep.clickWrench();
        jeep.checkRoof(1, "jeep_roll_bar.png");
        scene.check(
                jeep.parts() == VehicleSpec.JEEP.allParts(),
                "The Wrench changed the parts: " + jeep.parts());
    }

    private static void dyeJeep(VehicleWorkshop jeep) {
        VehicleScene scene = jeep.scene;
        jeep.checkPaint(0, "with no dye");
        scene.check(
                jeep.drawn().corners("_dye_") == 0, "A Jeep with no dye draws a pass for a dye");

        jeep.dyeSide(Items.DYE.pick(DyeColor.LIGHT_BLUE));
        jeep.checkPaint(BODY_PAINT, "after a dye on the side behind the rear wheel");

        scene.context.getInput().holdKey(options -> options.keyShift);
        try {
            scene.context.waitTicks(3);
            jeep.dyeSide(Items.DYE.pick(DyeColor.YELLOW));
        } finally {
            scene.context.getInput().releaseKey(options -> options.keyShift);
        }
        scene.context.waitTicks(3);
        jeep.checkPaint(BODY_PAINT + STRIPES_PAINT, "after sneak and a dye");

        // The middle of the 21 on the left side.
        VehicleSpec.Point number = new VehicleSpec.Point(0.7555, 1.05, 1.3325);
        jeep.click(new ItemStack(Items.DYE.pick(DyeColor.MAGENTA)), number, 3.4);
        jeep.checkPaint(BODY_PAINT + STRIPES_PAINT + NUMBER_PAINT, "after a click aimed at the 21");

        // Over the door, at the backrest of the driver.
        jeep.click(
                new ItemStack(Items.DYE.pick(DyeColor.LIME)),
                new VehicleSpec.Point(-0.85, 0.92, 1.70),
                2.6);
        jeep.checkPaint(
                BODY_PAINT + STRIPES_PAINT + NUMBER_PAINT + SEATS_PAINT,
                "after a click over the door at the seat");
        DrawnVehicle dyed = jeep.drawn();
        jeep.checkColour(dyed, "jeep_roll_bar_dye_body.png", 0xFF3AB3DA);
        jeep.checkColour(dyed, "jeep_roll_bar_dye_stripes.png", 0xFFFED83D);
        jeep.checkColour(dyed, "jeep_roll_bar_dye_number.png", 0xFFC74EBD);
        jeep.checkColour(dyed, "jeep_roll_bar_dye_seats.png", 0xFF80C71F);
        jeep.pictureFromFront("f43_build_09_four_colours");
        jeep.clickWrench();
        jeep.checkRoof(2, "jeep_soft_top.png");
        jeep.pictureFromFront("f43_build_09_four_colours_soft_top");
        jeep.clickWrench();
        jeep.checkRoof(3, "jeep_open.png");
        jeep.pictureFromFront("f43_build_09_four_colours_open");
        jeep.clickWrench();
        jeep.checkRoof(1, "jeep_roll_bar.png");

        jeep.click(new ItemStack(Items.WET_SPONGE), number, 3.4);
        jeep.checkPaint(
                BODY_PAINT + STRIPES_PAINT + SEATS_PAINT, "after a wet sponge on the number");
        DrawnVehicle washed = jeep.drawn();
        scene.check(
                washed.corners("_dye_number") == 0 && washed.corners("_dye_seats") > 0,
                "The sponge on the number did not take the colour of the number only");
        jeep.pictureFromFront("f43_build_10_number_washed");
    }

    /**
     * Goes so far away that the client forgets the Jeep, comes back, and walks against its side
     * with the real key: he stops at it.
     */
    private static void comeFromFarAway(VehicleWorkshop jeep) {
        VehicleScene scene = jeep.scene;
        jeep.hold(ItemStack.EMPTY);
        // Clear of the place where the Jeep stands in the meantime.
        Vec3 near = scene.point(jeep.id, 0, 10, 0);
        Vec3 far = near.add(-400, 0, 0);
        scene.stand(far, far.add(0, 0, 5));
        scene.until(
                "the client forgets the Jeep",
                200,
                client -> client.level.getEntity(jeep.id) == null);
        // It moves while nobody sees it: the client has to find each solid piece anew.
        scene.change(level -> {
            VehicleEntity car = VehicleScene.vehicle(level, jeep.id);
            car.snapTo(car.getX() + 4, car.getY(), car.getZ(), car.getYRot() + 20, 0);
            car.placeSections();
        });

        scene.stand(near, near.add(0, 0, 5));
        scene.settle();
        scene.await(jeep.id);
        scene.stand(scene.point(jeep.id, 0, 4, 0), scene.point(jeep.id, 0, 0, 1.6));
        double before = jeep.playerLeft();
        // A server that knows a solid piece that the client lacks throws him back again and again,
        // so the last tick alone can be a good one.
        int ticksInside = 0;
        scene.context.getInput().holdKey(options -> options.keyUp);
        try {
            for (int tick = 0; tick < 40; tick++) {
                scene.context.waitTick();
                if (jeep.touchesPlayer(-0.01)) {
                    ticksInside++;
                }
            }
        } finally {
            scene.context.getInput().releaseKey(options -> options.keyUp);
        }
        double after = jeep.playerLeft();
        scene.check(
                before - after > 1, "He walked only " + (before - after) + " blocks to the Jeep");
        // The nearest solid piece ends 0.97 to 1.86 blocks from the middle, by the yaw.
        scene.check(
                after > 1 && ticksInside == 0,
                "A Jeep that came into view is not solid: he was in it for "
                        + ticksInside
                        + " ticks and stands "
                        + after
                        + " from its middle");
    }

    // ---- The truck ----

    private static void buildTruck(VehicleWorkshop truck) {
        VehicleScene scene = truck.scene;
        truck.checkOnGround("the truck chassis with no wheel");
        truck.pictureFromFront("f43_build_12_chassis");
        for (int wheel : new int[] {0, 5, 1, 3, 2, 4}) {
            truck.addWheel(wheel, 0.6, null);
        }
        truck.checkOnGround("the truck on six wheels");

        VehicleSpec.Point besideCab = new VehicleSpec.Point(0.3, 1.6, 1.2);
        lowCeiling(truck, Blocks.OAK_PLANKS.defaultBlockState());
        truck.refuse(
                VehicleInit.TRUCK_CAB.get(),
                besideCab,
                new Shot("f115_build_truck_blocked_cab", new VehicleSpec.Point(5.0, 7.0, 2.2)));
        lowCeiling(truck, Blocks.AIR.defaultBlockState());
        Shot cabShot = new Shot("f43_build_13_ghost_cab", new VehicleSpec.Point(6.0, 7.0, 4.2));
        Pass cab = truck.add(VehicleInit.TRUCK_CAB.get(), besideCab, 7, cabShot);
        scene.check(
                Math.abs(VehicleWorkshop.mean(cab, 0) - 0.6) < 0.3
                        && VehicleWorkshop.mean(cab, 2) > 1.5,
                "The see-through cab is not over the front end of the chassis, but at "
                        + VehicleWorkshop.mean(cab, 0));
        // Its middle is at -5.9, but half of its corners are those of the board at its front end.
        VehicleSpec.Point besideDeck = new VehicleSpec.Point(-4.2, 1.6, 1.4);
        Shot deckShot = new Shot("f43_build_14_ghost_deck", new VehicleSpec.Point(1.0, 9.5, 5.5));
        Pass deck = truck.add(VehicleInit.TRUCK_DECK.get(), besideDeck, 8, deckShot);
        scene.check(
                Math.abs(VehicleWorkshop.mean(deck, 0) + 3.9) < 0.2
                        && VehicleWorkshop.mean(deck, 2) > 1.2,
                "The see-through deck is not behind the cab, but at "
                        + VehicleWorkshop.mean(deck, 0));
        truck.add(VehicleInit.SEATS.get(), besideCab, 9, null);
        truck.pictureFromFront("f115_build_truck_no_doors");
        VehicleSpec.Point door = new VehicleSpec.Point(0.3, 1.6, 2.6);
        Shot doorShot =
                new Shot("f115_build_truck_ghost_door", new VehicleSpec.Point(1.6, 6.4, 3.2));
        truck.addDoor(VehicleInit.TRUCK_DOOR.get(), true, door, doorShot);
        truck.addDoor(VehicleInit.TRUCK_DOOR.get(), false, door, null);
        truck.checkFinished();
        truck.pictureFromFront("f43_build_15_truck");
    }

    /** Fills 5 x 5 blocks over the place of the cab, 3 blocks above the ground. A cab is higher. */
    private static void lowCeiling(VehicleWorkshop truck, BlockState block) {
        BlockPos middle = BlockPos.containing(truck.scene.point(truck.id, 0, 0, 3));
        truck.scene.box(
                block,
                middle.getX() - 2,
                middle.getY(),
                middle.getZ() - 2,
                middle.getX() + 2,
                middle.getY(),
                middle.getZ() + 2);
        truck.scene.settle();
    }

    private static void dyeTruck(VehicleWorkshop truck) {
        VehicleScene scene = truck.scene;
        truck.checkPaint(0, "with no dye");
        // Behind the door, which takes a colour of its own.
        truck.click(
                new ItemStack(Items.DYE.pick(DyeColor.ORANGE)),
                new VehicleSpec.Point(-0.6, 1.6, 1.8),
                3.8);
        truck.checkPaint(TRUCK_PAINT, "after a dye on the cab");
        truck.checkColour(truck.drawn(), "truck_fmtv_dye_body.png", 0xFFF9801D);
        truck.pictureFromFront("f43_build_16_truck_dyed");

        scene.ownView(CameraType.FIRST_PERSON);
        scene.seat(truck.id, 0);
        truck.hold(new ItemStack(Items.DYE.pick(DyeColor.RED)));
        float yaw = scene.onClient(truck.id, VehicleEntity::getYRot);
        scene.turnView(yaw, 0);
        scene.context.waitTicks(3);
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        scene.input.sync();
        truck.checkPaint(TRUCK_PAINT + TRUCK_SEATS_PAINT, "after a dye in the hand of the driver");
        truck.checkColour(truck.drawn(), "truck_fmtv_dye_seats.png", 0xFFB02E26);
        truck.hold(ItemStack.EMPTY);
        scene.turnView(yaw + 75, 35);
        scene.context.waitTicks(3);
        scene.picture("f43_build_17_truck_seat_red");
        scene.getOut();
    }

    /** The driver's door is the left one, the passenger's the right one. */
    private static void openDoors(VehicleWorkshop truck) {
        VehicleScene scene = truck.scene;
        scene.context.waitTicks(30);
        double[] shut = truck.sides();
        Vec3 eye = scene.point(truck.id, 7.5, 0, 2.6);
        Vec3 target = scene.point(truck.id, 0, 0, 1.9);

        truck.hold(ItemStack.EMPTY);
        truck.click(ItemStack.EMPTY, new VehicleSpec.Point(0.3, 1.6, 1.8), 3.8);
        scene.until(
                "the player sits behind the wheel",
                VehicleWorkshop.AIM_LIMIT_TICKS,
                client -> client.player.isPassenger());
        scene.watch(eye, target);
        truck.awaitDoors(shut, true, false);
        scene.picture("f43_build_18_door_left");
        truck.awaitDoors(shut, false, false);

        VehicleGuest guest = scene.guest("Passenger", scene.point(truck.id, 0, -6, 0));
        scene.change(level ->
                guest.interactOn(
                        VehicleScene.vehicle(level, truck.id).section(1),
                        InteractionHand.MAIN_HAND,
                        Vec3.ZERO));
        scene.until(
                "the guest sits on the right seat",
                VehicleWorkshop.AIM_LIMIT_TICKS,
                client -> VehicleScene.vehicle(client.level, truck.id).rider(1) != null);
        truck.awaitDoors(shut, false, true);
        scene.picture("f43_build_19_door_right");
        truck.awaitDoors(shut, false, false);
        scene.ownView(CameraType.FIRST_PERSON);
        scene.getOut();
        scene.sendHome(guest);
        // Both doors move once more. At first they are still behind the edge of the mirrors.
        scene.context.waitTicks(5);
        truck.awaitDoors(shut, false, false);
    }

    private static void lookAtTheDeckOnly(VehicleWorkshop truck) {
        VehicleScene scene = truck.scene;
        scene.watch(scene.point(truck.id, -7.5, 2.8, 2.9), scene.point(truck.id, -11, 1.2, 1.9));
        scene.context.waitTicks(3);
        boolean isDrawn =
                scene.context.computeOnClient(client -> {
                    VehicleEntity car = VehicleScene.vehicle(client.level, truck.id);
                    var camera = client.gameRenderer.mainCamera();
                    require(
                            !camera.getCullFrustum().isVisible(car.getBoundingBox()),
                            "The picture of the deck shows the cab too");
                    Vec3 eye = camera.position();
                    return client.getEntityRenderDispatcher()
                            .shouldRender(car, camera.getCullFrustum(), eye.x, eye.y, eye.z);
                });
        scene.check(isDrawn, "The truck vanishes when only its deck is in the picture");
        scene.picture("f43_build_20_only_the_deck");
    }

    // ---- The hook in the hand ----

    /** Carries the hook of a Jeep that looks to the east, past two logs and a truck. */
    private static void hookInTheHand(VehicleScene scene) {
        int ground = VehicleScene.GROUND_Y;
        int scale = scene.context.computeOnClient(client -> client.options.guiScale().get());
        scene.context.runOnClient(client -> client.options.guiScale().set(HOOK_GUI_SCALE));
        scene.context
                .getInput()
                .resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        UUID id = scene.place(VehicleKind.JEEP, HOOK_JEEP, VehicleRun.EAST, 1);
        try (Restore _ = scene.withHud()) {
            VehicleWorkshop jeep = new VehicleWorkshop(scene, id);
            VehicleSpec.Point bumper = new VehicleSpec.Point(2.8, 0.6, 0.9);
            jeep.click(ItemStack.EMPTY, bumper, 3.0);
            scene.until(
                    "he has the hook",
                    VehicleWorkshop.AIM_LIMIT_TICKS,
                    client ->
                            VehicleScene.vehicle(client.level, id).winchHolderId()
                                    == client.player.getId());
            requireLine(scene, "\\[Right Button] put the hook back");
            pictureOfTheCable(scene);

            BlockPos near = new BlockPos(33, ground + 1, 42);
            BlockPos far = new BlockPos(52, ground + 1, 42);
            for (BlockPos log : new BlockPos[] {near, far}) {
                int x = log.getX();
                int z = log.getZ();
                scene.box(Blocks.OAK_LOG.defaultBlockState(), x, ground, z, x, ground + 1, z);
            }
            aimAtLog(scene, far);
            requireLine(scene, "Too far: 26 of 24 blocks");
            scene.context.takeScreenshot("f115_hook_line_far");
            aimAtLog(scene, near);
            requireLine(scene, "Hook: 7 of 24 blocks\\. \\[Right Button] attach");
            scene.context.takeScreenshot("f115_hook_line_near");

            scene.context.getInput().resizeWindow(640, 480);
            scene.context.waitTicks(3);
            requireLine(scene, "Hook: 7 of 24 blocks\\. \\[Right Button] attach");
            scene.context.takeScreenshot("f115_hook_narrow_near");
            pictureOfTheTruck(scene);
        } finally {
            scene.context.runOnClient(client -> client.options.guiScale().set(scale));
            scene.context
                    .getInput()
                    .resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
            scene.discard(id);
        }
    }

    private static void pictureOfTheCable(VehicleScene scene) {
        // Too far from the Jeep to aim at it.
        Vec3 ahead = HOOK_JEEP.add(11, 0, 0);
        scene.stand(ahead, HOOK_JEEP.add(2.8, 0.8, 0));
        scene.context.waitTicks(3);
        requireLine(scene, "Hook: 9 of 24 blocks");
        scene.context.takeScreenshot("f115_hook_carried_first_person");

        scene.stand(HOOK_JEEP.add(8, 0, 5), HOOK_JEEP.add(7, 1.2, 0));
        scene.ownView(CameraType.THIRD_PERSON_BACK);
        scene.context.waitTicks(3);
        requireLine(scene, "Hook: \\d+ of 24 blocks");
        scene.context.takeScreenshot("f115_hook_carried_third_person");
        scene.ownView(CameraType.FIRST_PERSON);
    }

    private static void pictureOfTheTruck(VehicleScene scene) {
        UUID id = scene.place(VehicleKind.TRUCK, HOOK_JEEP.add(20, 0, 0), VehicleRun.EAST, 1);
        try {
            Vec3 tail = scene.point(id, VehicleSpec.TRUCK.tail(), 0, 1.2);
            scene.stand(tail.add(-2, -1.2, 0), tail);
            new VehicleWorkshop(scene, id).awaitAim();
            requireLine(scene, "Hook: \\d+ of 24 blocks\\. \\[Right Button] hook this vehicle");
            scene.context.takeScreenshot("f115_hook_narrow_vehicle");
        } finally {
            scene.discard(id);
        }
    }

    /** Stands before the west side of a log and aims at the middle of it. */
    private static void aimAtLog(VehicleScene scene, BlockPos log) {
        Vec3 side = PlayerInput.faceCentre(log, Direction.WEST);
        scene.stand(side.add(-2.5, -1.5, 0), side);
        scene.until(
                "the crosshair is on the log",
                VehicleWorkshop.AIM_LIMIT_TICKS,
                client ->
                        client.hitResult instanceof BlockHitResult hit
                                && hit.getBlockPos().equals(log));
    }

    /** Checks that one text of the HUD is the line for the hook. */
    private static void requireLine(VehicleScene scene, String pattern) {
        scene.context.runOnClient(client -> {
            List<String> texts =
                    VehicleRun.hudText(client).stream().map(GuiProbe.DrawnText::value).toList();
            scene.check(
                    texts.stream().anyMatch(text -> text.matches(pattern)),
                    "No line \"" + pattern + "\" on the screen, but " + texts);
        });
    }
}
