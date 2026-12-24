package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * F4.3, scene 1: a player builds a Jeep and a truck part by part with real clicks, changes the roof
 * and dyes them. All pictures are taken at noon on flat grey stone, with no HUD and no hands. What
 * a correct picture shows:
 *
 * <p>The Jeep. In pictures 01, 03, 06 to 11 the camera stands before the left front corner of the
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
 *       the right rear place.
 *   <li>{@code f43_build_05_beside_the_page}: a Jeep with seats and three wheels, and a see-through
 *       wheel front left. Compare it with {@code
 *       docs/mockups/f4.3/vehicles/shots/building-seats-A.png}: the same side, the same parts. The
 *       tyres stand on the stone and fill their wheel arches with no more than a small gap; the
 *       page draws the body 0.15 block higher, which is allowed.
 *   <li>{@code f43_build_06_finished}: the finished Jeep with a grey roll bar, four wheels on the
 *       stone and teal seats. The steering wheel is on the Jeep's left side, which is the near one.
 *   <li>{@code f43_build_07_soft_top}: the same Jeep with a closed canvas roof and closed sides.
 *   <li>{@code f43_build_08_open}: the same Jeep with no roof and no roll bar over the seats.
 *   <li>{@code f43_build_09_four_colours}: the roll bar again. The sand coloured body is light
 *       blue, the red stripes are yellow, the lettering 21 on the side and JP21 on the hood is
 *       magenta (pink-purple), the seats are lime green. The painted shading still shows. Tyres,
 *       lamps, glass and the round badge have their own colours.
 *   <li>{@code f43_build_10_number_washed}: as 09, but the lettering has its first colour again.
 *   <li>{@code f43_build_11_jeep_shadow}: the Jeep from the side, from low down. A soft dark round
 *       shadow lies on the stone under it, darkest in the middle.
 * </ul>
 *
 * <p>The truck. The camera stands before its left front corner.
 *
 * <ul>
 *   <li>{@code f43_build_12_chassis}: a long chassis with no cab, no deck and no wheel, its lowest
 *       part on the stone.
 *   <li>{@code f43_build_13_ghost_cab}: seen from the left side, a see-through cab with doors at
 *       the front end of the chassis, which has six wheels.
 *   <li>{@code f43_build_14_ghost_deck}: a solid cab, and behind it a see-through flat deck.
 *   <li>{@code f43_build_15_truck}: the finished blue-grey truck: cab, deck, six wheels on the
 *       stone, the exhaust stack behind the cab, no see-through part.
 *   <li>{@code f43_build_16_truck_dyed}: the painted cab and deck are orange with darker patches of
 *       camouflage. Tyres, glass, lamps and the frame keep their colours.
 *   <li>{@code f43_build_17_truck_seat_red}: from the driver's seat, turned to the right and down:
 *       the passenger's seat is red.
 *   <li>{@code f43_build_18_door_left}: the truck from ahead. The door on its left side, at the
 *       right of the picture, stands open and points outward. The other door is shut. The
 *       driver is the player who looks, so the game does not draw him.
 *   <li>{@code f43_build_19_door_right}: the same with the other door: it is open, at the left of
 *       the picture, and the first one is shut.
 *   <li>{@code f43_build_20_only_the_deck}: from beside the end of the deck, looking away from the
 *       cab. The rear part of the deck fills one side of the picture: the truck does not vanish
 *       when its cab is outside the picture.
 *   <li>{@code f43_build_21_truck_shadow}: the cab from the side, from low down, with a soft dark
 *       round shadow on the stone under it.
 * </ul>
 *
 * <p>The code checks the parts, the roof and the paint after each click, that every part is drawn
 * only while it is on, the see-through part before each click, the colours, the shadows, the place
 * of a new body, and that a Jeep that comes into view from far away is solid.
 */
public final class VehicleBuildClientGameTest implements FabricClientGameTest {
    private static final int AIM_LIMIT_TICKS = 20;
    private static final int FIELD_OF_VIEW = 50;
    private static final int DOOR_LIMIT_TICKS = 40;

    /** The drawn model and the ground differ by no more than this many blocks. */
    private static final double GROUND_TOLERANCE = 0.08;

    /** The render type of a see-through part, and of nothing else on a vehicle by day. */
    private static final String GHOST = "RenderType[entity_translucent:";

    /** See-through parts have 34 % opacity. */
    private static final int GHOST_ALPHA = 87;

    /** The dyes of the four zones: light blue 3, yellow 4, magenta 2, lime 5; each id + 1. */
    private static final int BODY_PAINT = 4;

    private static final int STRIPES_PAINT = 5 << 5;
    private static final int NUMBER_PAINT = 3 << 10;
    private static final int SEATS_PAINT = 6 << 15;

    /** The camouflage of the truck in orange, 1, and its seats in red, 14; each id + 1. */
    private static final int TRUCK_PAINT = 2;

    private static final int TRUCK_SEATS_PAINT = 15 << 15;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = scene.fieldOfView(FIELD_OF_VIEW)) {
            scene.input.stand(new Vec3(8.5, VehicleScene.GROUND_Y, 8.5), new Vec3(9, -60, 12));
            scene.floor(Blocks.STONE, -32, -32, 95, 63);
            scene.settle();
            scene.input.select(0);

            Workshop jeep =
                    Workshop.place(
                            scene,
                            VehicleKind.JEEP,
                            new ItemStack(VehicleInit.JEEP_BODY.get()),
                            new Vec3(8.5, VehicleScene.GROUND_Y, 8.5),
                            -50);
            buildJeep(jeep);
            changeRoof(jeep);
            dyeJeep(jeep);
            jeep.checkShadow("f43_build_11_jeep_shadow", 0);
            comeFromFarAway(jeep);

            Workshop truck =
                    Workshop.place(
                            scene,
                            VehicleKind.TRUCK,
                            new ItemStack(VehicleInit.TRUCK_CHASSIS.get()),
                            new Vec3(58.5, VehicleScene.GROUND_Y, 8.5),
                            25);
            buildTruck(truck);
            dyeTruck(truck);
            openDoors(truck);
            lookAtTheDeckOnly(truck);
            truck.checkShadow("f43_build_21_truck_shadow", 0);
            scene.report();
        }
    }

    // ---- The Jeep ----

    private static void buildJeep(Workshop jeep) {
        VehicleScene scene = jeep.scene;
        double restingTop = jeep.top();
        jeep.checkOnGround("the Jeep body with no wheel");
        jeep.pictureFromFront("f43_build_01_jeep_body");

        // The order of the wheels: front left, rear left, front right, rear right.
        jeep.addWheel(0, 0.6, Shot.besideWheel("f43_build_02_ghost_front_left", 1.69, 1));
        double rise = jeep.top() - restingTop;
        scene.check(
                Math.abs(rise - 0.5) < GROUND_TOLERANCE,
                "The first wheel lifts the Jeep body by " + rise + " blocks, not by 0.5");
        jeep.pictureFromFront("f43_build_03_first_wheel");
        jeep.addWheel(3, 0.6, Shot.besideWheel("f43_build_04_ghost_rear_right", -1.69, -1));
        // At the foot of the missing wheel, where the solid body ends once all wheels are on.
        jeep.addWheel(2, 0.1, null);
        jeep.addWheel(1, 0.6, null);
        besideThePage(scene);

        jeep.add(VehicleInit.SEATS.get(), new VehicleSpec.Point(-0.4, 1.4, 1.2), 6, null);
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
                            for (int bit : new int[] {2, 3, 4, 5}) {
                                made.addPart(bit);
                            }
                            level.addFreshEntity(made);
                            made.ensureSections();
                            return made.getUUID();
                        });
        scene.await(id);
        // From where the page looks, the body is out of a player's reach.
        scene.input.command("attribute @p minecraft:entity_interaction_range base set 16");
        Workshop shown = new Workshop(scene, id);
        shown.hold(new ItemStack(VehicleInit.WHEEL.get()));
        scene.hover(scene.point(id, 3.4, 4.6, 4.7), scene.point(id, 0, 0, 0.9));
        shown.awaitAim();
        scene.context.waitTicks(2);
        shown.checkGhost(shown.drawn(), "the front left wheel of the page's picture", 1.69, 1.08);
        scene.picture("f43_build_05_beside_the_page");
        shown.hold(ItemStack.EMPTY);
        scene.input.command("attribute @p minecraft:entity_interaction_range base reset");
        scene.discard(id);
    }

    private static void changeRoof(Workshop jeep) {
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
        scene.check(jeep.parts() == 0b11_1111, "The Wrench changed the parts: " + jeep.parts());
    }

    private static void dyeJeep(Workshop jeep) {
        VehicleScene scene = jeep.scene;
        jeep.checkPaint(0, "with no dye");
        scene.check(
                jeep.drawn().corners("_dye_") == 0, "A Jeep with no dye draws a pass for a dye");

        jeep.dyeSide(Items.DYE.pick(DyeColor.LIGHT_BLUE));
        jeep.checkPaint(BODY_PAINT, "after a dye on the rear mudguard");

        scene.context.getInput().holdKey(options -> options.keyShift);
        try {
            scene.context.waitTicks(3);
            jeep.dyeSide(Items.DYE.pick(DyeColor.YELLOW));
        } finally {
            scene.context.getInput().releaseKey(options -> options.keyShift);
        }
        scene.context.waitTicks(3);
        jeep.checkPaint(BODY_PAINT | STRIPES_PAINT, "after sneak and a dye");

        // The middle of the 21 on the left side.
        VehicleSpec.Point number = new VehicleSpec.Point(0.7555, 1.05, 1.3325);
        jeep.click(new ItemStack(Items.DYE.pick(DyeColor.MAGENTA)), number, 3.4);
        jeep.checkPaint(
                BODY_PAINT | STRIPES_PAINT | NUMBER_PAINT, "after a click aimed at the 21");

        // Over the door, at the backrest of the driver.
        jeep.click(
                new ItemStack(Items.DYE.pick(DyeColor.LIME)), new VehicleSpec.Point(-0.85, 0.92, 1.70), 2.6);
        jeep.checkPaint(
                BODY_PAINT | STRIPES_PAINT | NUMBER_PAINT | SEATS_PAINT,
                "after a click over the door at the seat");
        DrawnVehicle dyed = jeep.drawn();
        jeep.checkColour(dyed, "jeep_roll_bar_dye_body.png", 0xFF3AB3DA);
        jeep.checkColour(dyed, "jeep_roll_bar_dye_stripes.png", 0xFFFED83D);
        jeep.checkColour(dyed, "jeep_roll_bar_dye_number.png", 0xFFC74EBD);
        jeep.checkColour(dyed, "jeep_roll_bar_dye_seats.png", 0xFF80C71F);
        jeep.pictureFromFront("f43_build_09_four_colours");

        jeep.click(new ItemStack(Items.WET_SPONGE), number, 3.4);
        jeep.checkPaint(
                BODY_PAINT | STRIPES_PAINT | SEATS_PAINT, "after a wet sponge on the number");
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
    private static void comeFromFarAway(Workshop jeep) {
        VehicleScene scene = jeep.scene;
        jeep.hold(ItemStack.EMPTY);
        Vec3 start = scene.point(jeep.id, 0, 4, 0);
        Vec3 far = start.add(-400, 0, 0);
        scene.input.stand(far, far.add(0, 0, 5));
        scene.until(
                "the client forgets the Jeep",
                200,
                client -> client.level.getEntity(jeep.id) == null);

        scene.input.stand(start, start.add(0, 0, 5));
        scene.settle();
        scene.await(jeep.id);
        scene.input.stand(start, scene.point(jeep.id, 0, 0, 1.6));
        double before = jeep.playerLeft();
        scene.context.getInput().holdKey(options -> options.keyUp);
        try {
            scene.context.waitTicks(40);
        } finally {
            scene.context.getInput().releaseKey(options -> options.keyUp);
        }
        double after = jeep.playerLeft();
        scene.check(
                before - after > 1, "He walked only " + (before - after) + " blocks to the Jeep");
        // The nearest solid piece ends 0.97 to 1.86 blocks from the middle, by the yaw.
        scene.check(
                after > 1 && !jeep.touchesPlayer(-0.01),
                "A Jeep that came into view is not solid: he stands " + after + " from its middle");
    }

    // ---- The truck ----

    private static void buildTruck(Workshop truck) {
        VehicleScene scene = truck.scene;
        truck.checkOnGround("the truck chassis with no wheel");
        truck.pictureFromFront("f43_build_12_chassis");
        for (int wheel : new int[] {0, 5, 1, 3, 2, 4}) {
            truck.addWheel(wheel, 0.6, null);
        }
        truck.checkOnGround("the truck on six wheels");

        VehicleSpec.Point besideCab = new VehicleSpec.Point(0.3, 1.6, 1.2);
        Shot cabShot =
                new Shot("f43_build_13_ghost_cab", new VehicleSpec.Point(6.0, 7.0, 4.2));
        Pass cab = truck.add(VehicleInit.TRUCK_CAB.get(), besideCab, 7, cabShot);
        scene.check(
                mean(cab, 0) > -1.2 && mean(cab, 2) > 1.5,
                "The see-through cab is not over the front end of the chassis");
        VehicleSpec.Point besideDeck = new VehicleSpec.Point(-4.2, 1.6, 1.4);
        Shot deckShot =
                new Shot("f43_build_14_ghost_deck", new VehicleSpec.Point(1.0, 9.5, 5.5));
        Pass deck = truck.add(VehicleInit.TRUCK_DECK.get(), besideDeck, 8, deckShot);
        scene.check(
                mean(deck, 0) < -4 && mean(deck, 2) > 1.2,
                "The see-through deck is not behind the cab");
        truck.add(VehicleInit.SEATS.get(), besideCab, 9, null);
        truck.checkFinished();
        truck.pictureFromFront("f43_build_15_truck");
    }

    private static void dyeTruck(Workshop truck) {
        VehicleScene scene = truck.scene;
        truck.checkPaint(0, "with no dye");
        truck.click(new ItemStack(Items.DYE.pick(DyeColor.ORANGE)), new VehicleSpec.Point(0.3, 1.6, 1.8), 3.8);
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
        truck.checkPaint(
                TRUCK_PAINT | TRUCK_SEATS_PAINT, "after a dye in the hand of the driver");
        truck.checkColour(truck.drawn(), "truck_fmtv_dye_seats.png", 0xFFB02E26);
        truck.hold(ItemStack.EMPTY);
        scene.turnView(yaw + 75, 35);
        scene.context.waitTicks(3);
        scene.picture("f43_build_17_truck_seat_red");
        scene.getOut();
    }

    /** The driver's door is the left one, the passenger's the right one. */
    private static void openDoors(Workshop truck) {
        VehicleScene scene = truck.scene;
        scene.context.waitTicks(30);
        double[] shut = truck.sides();
        Vec3 eye = scene.point(truck.id, 7.5, 0, 2.6);
        Vec3 target = scene.point(truck.id, 0, 0, 1.9);

        truck.hold(ItemStack.EMPTY);
        truck.click(ItemStack.EMPTY, new VehicleSpec.Point(0.3, 1.6, 1.8), 3.8);
        scene.until(
                "the player sits behind the wheel",
                AIM_LIMIT_TICKS,
                client -> client.player.isPassenger());
        scene.watch(eye, target);
        truck.awaitDoors(shut, true, false);
        scene.picture("f43_build_18_door_left");
        truck.awaitDoors(shut, false, false);

        VehicleGuest guest = scene.guest("Passenger", scene.point(truck.id, 0, -6, 0));
        scene.change(level -> guest.interactOn(
                VehicleScene.vehicle(level, truck.id).section(1),
                InteractionHand.MAIN_HAND,
                Vec3.ZERO));
        scene.until(
                "the guest sits on the right seat",
                AIM_LIMIT_TICKS,
                client -> VehicleScene.vehicle(client.level, truck.id).rider(1) != null);
        truck.awaitDoors(shut, false, true);
        scene.picture("f43_build_19_door_right");
        truck.awaitDoors(shut, false, false);
        scene.ownView(CameraType.FIRST_PERSON);
        scene.getOut();
        scene.change(level -> guest.stopRiding());
    }

    private static void lookAtTheDeckOnly(Workshop truck) {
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
                    for (var state :
                            client.gameRenderer
                                    .gameRenderState()
                                    .levelRenderState
                                    .entityRenderStates) {
                        if (state.entityType == car.getType()) {
                            return true;
                        }
                    }
                    return false;
                });
        scene.check(isDrawn, "The truck vanishes when only its deck is in the picture");
        scene.picture("f43_build_20_only_the_deck");
    }

    /** Returns the mean of the corners of a pass: 0 = ahead, 1 = left, 2 = up. */
    private static double mean(Pass pass, int axis) {
        double sum = 0;
        for (int corner = 0; corner < pass.size(); corner++) {
            sum +=
                    switch (axis) {
                        case 0 -> pass.forward(corner);
                        case 1 -> pass.left(corner);
                        default -> pass.up(corner);
                    };
        }
        return sum / pass.size();
    }

    /**
     * A picture that the player takes with his own eyes.
     *
     * @param name the name of the picture
     * @param eye where his eyes are, from the vehicle
     */
    private record Shot(String name, VehicleSpec.Point eye) {
        /** Makes a picture of a wheel from its own side, 1 for the left one and -1 for the right. */
        static Shot besideWheel(String name, double forward, int side) {
            return new Shot(
                    name, new VehicleSpec.Point(forward + Math.signum(forward), 5.6 * side, 2.6));
        }
    }

    /** One vehicle in work, and the player beside it. */
    private static final class Workshop {
        private final VehicleScene scene;
        private final UUID id;
        private final VehicleSpec spec;

        Workshop(VehicleScene scene, UUID id) {
            this.scene = scene;
            this.id = id;
            this.spec = scene.onClient(id, VehicleEntity::spec);
        }

        /**
         * Puts a new body down with a real click on the ground 2.5 blocks ahead, and checks where
         * it stands.
         */
        static Workshop place(
                VehicleScene scene, VehicleKind kind, ItemStack body, Vec3 feet, float yaw) {
            Vec3 ahead = Vec3.directionFromRotation(0, yaw);
            Vec3 click = feet.add(ahead.scale(2.5));
            scene.ownView(CameraType.FIRST_PERSON);
            scene.input.put(Map.of(0, body));
            scene.input.aim(feet, click, hit -> hit.getDirection() == Direction.UP);
            Vec3 aimed =
                    scene.context.computeOnClient(
                            client -> ((BlockHitResult) client.hitResult).getLocation());
            scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            scene.input.sync();

            UUID id =
                    scene.world
                            .getServer()
                            .computeOnServer(server -> {
                                List<Entity> found = new ArrayList<>();
                                for (Entity entity : server.overworld().getAllEntities()) {
                                    if (entity.getType() == kind.entityType()) {
                                        found.add(entity);
                                    }
                                }
                                require(
                                        found.size() == 1,
                                        "The click made " + found.size() + " of " + kind);
                                return found.getFirst().getUUID();
                            });
            scene.await(id);
            Workshop made = new Workshop(scene, id);
            made.checkPlace(aimed, ahead, yaw);
            return made;
        }

        private void checkPlace(Vec3 click, Vec3 ahead, float playerYaw) {
            boolean looksAway = scene.onClient(id, car -> car.kind() == VehicleKind.JEEP);
            double nearEnd = looksAway ? 3.09 : 1.63;
            Vec3 wanted = click.add(ahead.scale(nearEnd));
            Vec3 place = scene.onServer(id, Entity::position);
            scene.check(
                    place.distanceTo(wanted) < 0.05,
                    "The new body stands at " + place + ", not at " + wanted);
            float yaw = scene.onServer(id, Entity::getYRot);
            float wantedYaw = looksAway ? playerYaw : playerYaw + 180;
            scene.check(
                    Mth.degreesDifferenceAbs(yaw, wantedYaw) < 1,
                    "The new body has the yaw " + yaw + ", not " + wantedYaw);
            scene.check(parts() == 1, "A new body has the parts " + parts());
            scene.check(!touchesPlayer(0), "The player stands in the new body");
        }

        /** Returns whether a solid piece meets the player's box, made larger by this much. */
        boolean touchesPlayer(double larger) {
            return scene.onClient(id, car -> {
                Player player = Minecraft.getInstance().player;
                AABB box = player.getBoundingBox().inflate(larger);
                int pieces = car.spec().sections().size();
                for (int index = 0; index < pieces; index++) {
                    VehicleSectionEntity piece = car.section(index);
                    require(piece != null, "The client lacks piece " + index);
                    if (piece.getBoundingBox().intersects(box)) {
                        return true;
                    }
                }
                return false;
            });
        }

        /** Returns how far to the left of the vehicle's middle the player stands. */
        double playerLeft() {
            return scene.onClient(id, car -> {
                Vec3 way =
                        Minecraft.getInstance()
                                .player
                                .position()
                                .subtract(car.position());
                return VehicleSpec.leftOf(way.x, way.z, car.getYRot());
            });
        }

        // ---- What it has ----

        /** Returns the parts, after a check that both sides have the same. */
        int parts() {
            int server = scene.onServer(id, VehicleEntity::parts);
            int client = scene.onClient(id, VehicleEntity::parts);
            require(server == client, "The server has the parts " + server + ", not " + client);
            return server;
        }

        void checkFinished() {
            scene.check(
                    parts() == (1 << spec.partCount()) - 1
                            && scene.onClient(id, VehicleEntity::isComplete),
                    "The finished vehicle has the parts " + parts());
            checkOnGround("the finished vehicle");
        }

        void checkPaint(int wanted, String when) {
            int server = scene.onServer(id, VehicleEntity::paint);
            int client = scene.onClient(id, VehicleEntity::paint);
            scene.check(
                    server == wanted && client == wanted,
                    "The paint "
                            + when
                            + " is "
                            + server
                            + " on the server and "
                            + client
                            + " on the client, not "
                            + wanted);
        }

        void checkRoof(int variation, String texture) {
            int server = scene.onServer(id, VehicleEntity::variation);
            int client = scene.onClient(id, VehicleEntity::variation);
            String drawn = drawn().model().type().toString();
            scene.check(
                    server == variation && client == variation && drawn.contains(texture),
                    "Roof " + server + ", " + client + " in place of " + variation + ": " + drawn);
        }

        // ---- What is drawn ----

        DrawnVehicle drawn() {
            return scene.drawn(id);
        }

        double top() {
            Pass model = drawn().model();
            double top = Double.NEGATIVE_INFINITY;
            for (int corner = 0; corner < model.size(); corner++) {
                top = Math.max(top, model.up(corner));
            }
            return top;
        }

        void checkOnGround(String what) {
            double lowest = lowest(drawn().model());
            scene.check(
                    Math.abs(lowest) < GROUND_TOLERANCE,
                    "The lowest corner of " + what + " is " + lowest + " blocks above the ground");
        }

        private static double lowest(Pass pass) {
            double lowest = Double.POSITIVE_INFINITY;
            for (int corner = 0; corner < pass.size(); corner++) {
                lowest = Math.min(lowest, pass.up(corner));
            }
            return lowest;
        }

        /** Returns how far the drawn model reaches to the left and to the right. */
        double[] sides() {
            Pass model = drawn().model();
            double[] sides = {0, 0};
            for (int corner = 0; corner < model.size(); corner++) {
                sides[0] = Math.max(sides[0], model.left(corner));
                sides[1] = Math.max(sides[1], -model.left(corner));
            }
            return sides;
        }

        /**
         * Waits until exactly these doors stand open. A door takes 4 ticks to open, stays open for
         * 17 and closes in 4.
         *
         * @param shut how far the model reaches with shut doors, from {@link #sides}
         */
        void awaitDoors(double[] shut, boolean left, boolean right) {
            double[] now = sides();
            for (int tick = 0; tick < DOOR_LIMIT_TICKS && !doorsAre(shut, now, left, right); ) {
                scene.context.waitTick();
                now = sides();
                tick++;
            }
            scene.check(
                    doorsAre(shut, now, left, right),
                    "The doors stand out by "
                            + (now[0] - shut[0])
                            + " on the left and "
                            + (now[1] - shut[1])
                            + " on the right; open must be: left "
                            + left
                            + ", right "
                            + right);
        }

        private static boolean doorsAre(
                double[] shut, double[] now, boolean left, boolean right) {
            return doorIs(now[0] - shut[0], left) && doorIs(now[1] - shut[1], right);
        }

        /** An open door stands out by more than half a block; a shut one is flush. */
        private static boolean doorIs(double outward, boolean open) {
            return open ? outward > 0.6 : Math.abs(outward) < 0.05;
        }

        void checkColour(DrawnVehicle drawn, String mask, int argb) {
            List<Pass> passes = drawn.passes(mask);
            scene.check(
                    passes.size() == 1
                            && passes.getFirst().size() > 0
                            && passes.getFirst().colour(0) == argb,
                    mask + " is drawn " + passes.size() + " times, not once in " + hex(argb));
        }

        private static String hex(int argb) {
            return Integer.toHexString(argb);
        }

        // ---- What the player does ----

        void hold(ItemStack stack) {
            scene.input.put(Map.of(0, stack));
        }

        /** Stands beside the vehicle at the height of the ground and aims at a point of it. */
        private void aim(VehicleSpec.Point target, double standLeft) {
            scene.ownView(CameraType.FIRST_PERSON);
            scene.input.stand(
                    scene.point(id, target.forward(), standLeft, 0), at(target));
            awaitAim();
        }

        /** Waits until the crosshair is on the solid body. */
        void awaitAim() {
            scene.until("the crosshair is on the vehicle", AIM_LIMIT_TICKS, client ->
                    client.hitResult instanceof EntityHitResult hit
                            && hit.getEntity() instanceof VehicleSectionEntity piece
                            && piece.parent() == VehicleScene.vehicle(client.level, id));
        }

        /** Uses an item on a point of the vehicle with the real mouse button. */
        void click(ItemStack stack, VehicleSpec.Point target, double standLeft) {
            hold(stack);
            aim(target, standLeft);
            press();
        }

        private void press() {
            scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            scene.input.sync();
        }

        /** Dyes the rear mudguard, where there is neither the number nor a seat behind it. */
        void dyeSide(Item dye) {
            click(new ItemStack(dye), new VehicleSpec.Point(-1.7, 1.05, 0.95), 3.4);
        }

        void clickWrench() {
            click(
                    new ItemStack(VehicleInit.WRENCH.get()),
                    new VehicleSpec.Point(-1.0, 1.05, 1.0),
                    3.4);
        }

        void addWheel(int wheel, double aimUp, @Nullable Shot shot) {
            double forward = spec.wheelForward()[wheel];
            double left = spec.wheelLeft()[wheel];
            VehicleSpec.Point target =
                    new VehicleSpec.Point(forward, left + Math.signum(left) * 0.2, aimUp);
            Pass ghost = add(VehicleInit.WHEEL.get(), target, 1 + wheel, shot);
            scene.check(
                    Math.abs(mean(ghost, 0) - forward) < 0.1
                            && Math.abs(mean(ghost, 1) - left) < 0.25,
                    "The see-through wheel "
                            + wheel
                            + " stands at "
                            + mean(ghost, 0)
                            + " ahead and "
                            + mean(ghost, 1)
                            + " left");
            scene.check(
                    Math.abs(lowest(ghost)) < GROUND_TOLERANCE,
                    "The see-through wheel stands " + lowest(ghost) + " above the ground");
        }

        /**
         * Puts a part on: it shows see-through first and is drawn solid after the click.
         *
         * @param item the part
         * @param target where he aims, on the side where he stands
         * @param bit the bit that the click must add to the parts
         * @param shot a picture of the see-through part, or null
         * @return the see-through part
         */
        Pass add(Item item, VehicleSpec.Point target, int bit, @Nullable Shot shot) {
            int partsBefore = parts();
            double standLeft = Math.signum(target.left()) * 3.9;
            hold(ItemStack.EMPTY);
            aim(target, standLeft);
            scene.context.waitTicks(2);
            DrawnVehicle before = drawn();
            scene.check(before.corners(GHOST) == 0, "A part shows with an empty hand");

            hold(new ItemStack(item));
            scene.context.waitTicks(1);
            DrawnVehicle offered = drawn();
            Pass ghost = checkGhost(offered, item + " for bit " + bit);
            if (shot != null) {
                take(shot, target);
                aim(target, standLeft);
            }
            press();
            scene.check(
                    parts() == (partsBefore | 1 << bit),
                    item + " made the parts " + parts() + " of " + partsBefore + ", bit " + bit);

            hold(ItemStack.EMPTY);
            scene.context.waitTicks(2);
            DrawnVehicle after = drawn();
            scene.check(after.corners(GHOST) == 0, "A part still shows after the click");
            int added = after.model().size() - before.model().size();
            scene.check(
                    added == ghost.size() && before.model().size() == offered.model().size(),
                    item
                            + " added "
                            + added
                            + " corners to the model; the see-through part has "
                            + ghost.size());
            return ghost;
        }

        /** A see-through part shows only while he aims, so he looks from there with a long reach. */
        private void take(Shot shot, VehicleSpec.Point target) {
            scene.input.command("attribute @p minecraft:entity_interaction_range base set 16");
            scene.hover(at(shot.eye()), at(target));
            awaitAim();
            scene.context.waitTicks(2);
            checkGhost(drawn(), shot.name());
            scene.picture(shot.name());
            scene.input.command("attribute @p minecraft:entity_interaction_range base reset");
        }

        private Vec3 at(VehicleSpec.Point point) {
            return scene.point(id, point.forward(), point.left(), point.up());
        }

        /** Requires one see-through part and returns it. */
        private Pass checkGhost(DrawnVehicle drawn, String what) {
            List<Pass> ghosts = drawn.passes(GHOST);
            require(
                    ghosts.size() == 1 && ghosts.getFirst().size() > 0,
                    ghosts.size() + " see-through parts for " + what);
            Pass ghost = ghosts.getFirst();
            scene.check(
                    ARGB.alpha(ghost.colour(0)) == GHOST_ALPHA,
                    what + " shows with the opacity " + ARGB.alpha(ghost.colour(0)));
            return ghost;
        }

        /** As {@link #checkGhost(DrawnVehicle, String)}, with the place of its middle. */
        void checkGhost(DrawnVehicle drawn, String what, double forward, double left) {
            Pass ghost = checkGhost(drawn, what);
            scene.check(
                    Math.abs(mean(ghost, 0) - forward) < 0.1
                            && Math.abs(mean(ghost, 1) - left) < 0.25,
                    what + " shows at " + mean(ghost, 0) + ", " + mean(ghost, 1));
        }

        // ---- The pictures ----

        void pictureFromFront(String name) {
            hold(ItemStack.EMPTY);
            boolean isJeep = spec.partCount() == 6;
            scene.watch(
                    isJeep
                            ? scene.point(id, 4.4, 4.4, 3.4)
                            : scene.point(id, 7.4, 8.4, 5.2),
                    isJeep ? scene.point(id, 0, 0, 0.9) : scene.point(id, -3.6, 0, 1.3));
            scene.context.waitTicks(3);
            scene.picture(name);
            scene.ownView(CameraType.FIRST_PERSON);
        }

        /**
         * Looks under the vehicle from the side: the game lays its round shadow on the stone, and
         * the same moment with the option "Entity Shadows" off has none.
         */
        void checkShadow(String name, double forward) {
            scene.watch(scene.point(id, forward, 6.5, 0.9), scene.point(id, forward, 0, 0.6));
            scene.context.waitTicks(3);
            int[][] seen = new int[2][];
            int[] pieces = new int[2];
            List<CompletableFuture<Void>> open = new ArrayList<>();
            scene.context.runOnClient(client -> {
                VehicleEntity car = VehicleScene.vehicle(client.level, id);
                var option = client.options.entityShadows();
                boolean before = option.get();
                for (int with = 1; with >= 0; with--) {
                    int slot = with;
                    option.set(with == 1);
                    open.add(
                            VehicleScene.shoot(
                                    client, 1, image -> seen[slot] = image.getPixels()));
                    pieces[slot] = DrawnVehicle.of(client, car, 1).shadowPieces();
                }
                option.set(before);
            });
            scene.finish(open);
            scene.picture(name);
            scene.ownView(CameraType.FIRST_PERSON);

            int darker = 0;
            for (int i = 0; i < seen[0].length; i++) {
                if (ARGB.green(seen[0][i]) - ARGB.green(seen[1][i]) >= 4) {
                    darker++;
                }
            }
            scene.check(
                    pieces[1] > 0 && pieces[0] == 0,
                    name + ": " + pieces[1] + " pieces of shadow, and " + pieces[0] + " with none");
            scene.check(darker >= 300, name + ": the shadow darkens " + darker + " pixels");
        }
    }
}
