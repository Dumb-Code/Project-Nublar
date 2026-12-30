package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.TruckEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleBuild;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of building a vehicle and taking it back: parts, Wrench and dye (F4.3). The hits
 * are in {@link VehicleHitGameTests} and the finished vehicles of the creative tab in {@link
 * VehicleCreativeGameTests}; both use the helpers below that are not private.
 *
 * <p>The part bits: 0 the body; Jeep 1 to 4 the wheels (front left, rear left, front right, rear
 * right), 5 the seats, 6 the left door, 7 the right one; truck 1 to 6 the wheels (front, middle and
 * rear left, then right), 7 the cab, 8 the deck, 9 the seats, 10 the left door, 11 the right one. A
 * finished vehicle of the rig has its doors, put on last.
 */
public final class VehicleBuildGameTests {
    static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    /** The truck's place: its tail is 10 blocks to the north of it. */
    static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);

    /** Beside each vehicle of these tests, clear of its body. */
    static final Vec3 BESIDE = new Vec3(18.5, 1.0, 12.5);

    /**
     * How far ahead a player at {@link #BESIDE} clicks on a Jeep in the {@link #MIDDLE} to meet its
     * body paint: his look goes to the side of the hood. In the middle of the Jeep it meets a door.
     */
    static final double BODY_PAINT = 2.4;

    private static final String PART_FIRST = "message.projectnublar.vehicle.part_first";
    static final String NO_ROOM = "message.projectnublar.vehicle.no_room";
    private static final String NO_PLACE = "message.projectnublar.vehicle.no_place";
    private static final String WRONG_DOOR = "message.projectnublar.vehicle.wrong_door";

    private VehicleBuildGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Building ----

    /** The player looks to the west, so the test also turns each clicked place with the Jeep. */
    public static void aJeepIsBuiltFromBodyFourWheelsAndSeats(GameTestHelper helper) {
        Player player = player(helper, new Vec3(15.5, 1.0, 12.5));
        look(player, 90.0F, 45.0F);
        hold(player, VehicleInit.JEEP_BODY.get(), 2);
        helper.assertTrue(useAhead(player).consumesAction(), "the body was not placed");

        VehicleEntity jeep = theOnlyVehicle(helper);
        helper.assertValueEqual(jeep.kind(), VehicleKind.JEEP, "kind");
        helper.assertValueEqual(jeep.getYRot(), 90.0F, "yaw");
        // His eye is 1.62 blocks up and he looks 45 degrees down, so he clicks at x 13.88. There
        // the tail is, 3.09 blocks behind the Jeep's place.
        assertNear(helper, jeep, helper.absoluteVec(new Vec3(10.79, 1.0, 12.5)), 0.01);
        assertParts(helper, jeep, 0b1);
        helper.assertValueEqual(jeep.variation(), 1, "variation");
        assertHeld(helper, player, VehicleInit.JEEP_BODY.get(), 1);

        hold(player, VehicleInit.WHEEL.get(), 5);
        assertPlaced(helper, player, jeep, -2.0, -1.4, 0b1_0001);
        assertPlaced(helper, player, jeep, 2.0, 1.4, 0b1_0011);
        assertPlaced(helper, player, jeep, 2.0, -1.4, 0b1_1011);
        assertPlaced(helper, player, jeep, -2.0, 1.4, 0b1_1111);
        assertHeld(helper, player, VehicleInit.WHEEL.get(), 1);
        helper.assertFalse(jeep.isComplete(), "the Jeep is complete with no seats");

        hold(player, VehicleInit.SEATS.get(), 1);
        assertPlaced(helper, player, jeep, 0.0, 0.0, 0b11_1111);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the seats stayed in the hand");
        helper.assertTrue(jeep.isComplete(), "the Jeep is not complete");
        helper.assertValueEqual(allDropped(helper), 0, "items on the ground");
        helper.succeed();
    }

    /** The Jeep looks the way that he looks, and its tail is near him. */
    public static void aPlacedJeepBodyStandsAheadOfThePlayerWithItsNoseAway(GameTestHelper helper) {
        Vec3 feet = new Vec3(12.5, 1.0, 7.5);
        Player player = player(helper, feet);
        hold(player, VehicleInit.JEEP_BODY.get(), 2);
        look(player, 0.0F, 45.0F);
        helper.assertTrue(useAhead(player).consumesAction(), "the body was not placed");

        // The click is at z 9.12, the tail begins there and the nose is 5.89 blocks farther.
        VehicleEntity jeep = theOnlyVehicle(helper);
        assertNear(helper, jeep, helper.absoluteVec(new Vec3(12.5, 1.0, 12.21)), 0.01);
        helper.assertValueEqual(jeep.getYRot(), 0.0F, "yaw");
        assertInNoSection(helper, player, jeep);
        jeep.discard();

        // A click at his own feet at the yaw at which a section comes nearest to him.
        look(player, -30.0F, 90.0F);
        helper.assertTrue(useAhead(player).consumesAction(), "no body with a click at his feet");
        jeep = theOnlyVehicle(helper);
        helper.assertValueEqual(jeep.getYRot(), -30.0F, "yaw after a click at his feet");
        // The tail is 1 block ahead, so the Jeep's place is 4.09 blocks ahead.
        assertNear(helper, jeep, helper.absoluteVec(new Vec3(14.545, 1.0, 11.042)), 0.01);
        assertInNoSection(helper, player, jeep);
        helper.succeed();
    }

    /**
     * The slab lies half a block higher than the ground on which he stands. What listens for a
     * placed entity hears it where he clicks, near him, and not at the Jeep's middle.
     */
    public static void aClickOnASlabSetsTheHeightAndTheGameEventStaysAtTheClick(
            GameTestHelper helper) {
        helper.setBlock(new BlockPos(12, 1, 8), Blocks.STONE_SLAB);
        Player player = player(helper, new Vec3(12.5, 1.0, 7.5));
        look(player, 0.0F, 45.0F);
        hold(player, VehicleInit.JEEP_BODY.get(), 1);
        // He looks from 1.12 blocks above the slab, so the click is 1.12 blocks ahead.
        Vec3 click = helper.absoluteVec(new Vec3(12.5, 1.5, 8.62));

        PlacedListener placed = new PlacedListener(BlockPos.containing(click));
        DynamicGameEventListener<PlacedListener> listener = new DynamicGameEventListener<>(placed);
        listener.add(helper.getLevel());
        try {
            helper.assertTrue(useAhead(player).consumesAction(), "the body was not placed");
        } finally {
            listener.remove(helper.getLevel());
        }

        Vec3 place = helper.absoluteVec(new Vec3(12.5, 1.5, 11.71));
        assertNear(helper, theOnlyVehicle(helper), place, 0.01);
        helper.assertValueEqual(placed.places.size(), 1, "game events of a placed entity");
        helper.assertTrue(
                placed.places.getFirst().closerThan(click, 0.01),
                "the game event is at " + placed.places + ", not at " + click);
        helper.succeed();
    }

    /**
     * The truck looks at him: its cab is near and its tail 11.67 blocks farther. He clicks at his
     * own feet, which is the nearest that a chassis can come to him.
     */
    public static void aPlacedTruckChassisStandsAheadOfThePlayerAndHeIsInNoSection(
            GameTestHelper helper) {
        // The yaw of the player, the yaw of the truck, and where the truck's place is from him: its
        // nose is 1 block ahead of him, so its place is 2.63 blocks ahead. At 29 degrees a section
        // comes nearest to him.
        double[][] cases = {
            {0.0, -180.0, 0.0, 2.63},
            {90.0, -90.0, -2.63, 0.0},
            {29.0, -151.0, -1.275, 2.300},
            {-135.0, 45.0, 1.860, -1.860},
        };
        for (double[] row : cases) {
            float yaw = (float) row[0];
            // Half of the 12.67 blocks behind the middle of the arena, so the truck has room.
            Vec3 feet =
                    new Vec3(
                            12.0 - VehicleSpec.offsetX(6.335, 0.0, yaw),
                            1.0,
                            12.0 - VehicleSpec.offsetZ(6.335, 0.0, yaw));
            Player player = player(helper, feet);
            look(player, yaw, 90.0F);
            hold(player, VehicleInit.TRUCK_CHASSIS.get(), 1);
            helper.assertTrue(
                    useAhead(player).consumesAction(), "the chassis was not placed at yaw " + yaw);

            VehicleEntity truck = theOnlyVehicle(helper);
            assertNear(helper, truck, helper.absoluteVec(feet.add(row[2], 0.0, row[3])), 0.01);
            helper.assertValueEqual(truck.getYRot(), (float) row[1], "yaw of the truck");
            assertInNoSection(helper, player, truck);
            truck.discard();
        }
        helper.succeed();
    }

    /** The seats need the cab only: they go on while three wheels are still missing. */
    public static void
            aTruckIsBuiltFromChassisSixWheelsCabDeckAndSeatsWithWheelsCabAndDeckInAnyOrder(
                    GameTestHelper helper) {
        Player player = player(helper, new Vec3(12.5, 1.0, 5.5));
        look(player, 0.0F, 45.0F);
        hold(player, VehicleInit.TRUCK_CHASSIS.get(), 1);
        helper.assertTrue(useAhead(player).consumesAction(), "the chassis was not placed");
        VehicleEntity truck = theOnlyVehicle(helper);
        helper.assertValueEqual(truck.kind(), VehicleKind.TRUCK, "kind");
        assertParts(helper, truck, 0b1);

        hold(player, VehicleInit.WHEEL.get(), 6);
        assertPlaced(helper, player, truck, -8.0, 1.8, 0b1001);
        ItemStack wheels = player.getMainHandItem();
        hold(player, VehicleInit.TRUCK_DECK.get(), 1);
        assertPlaced(helper, player, truck, -9.0, -1.8, 0b1_0000_1001);
        player.setItemInHand(InteractionHand.MAIN_HAND, wheels);
        assertPlaced(helper, player, truck, 0.0, 1.8, 0b1_0000_1011);
        assertPlaced(helper, player, truck, -5.8, -1.8, 0b1_0010_1011);
        hold(player, VehicleInit.TRUCK_CAB.get(), 1);
        assertPlaced(helper, player, truck, -9.0, 0.0, 0b1_1010_1011);
        hold(player, VehicleInit.SEATS.get(), 1);
        assertPlaced(helper, player, truck, -9.0, 0.0, 0b11_1010_1011);
        helper.assertFalse(truck.isComplete(), "the truck is complete with three wheels");

        player.setItemInHand(InteractionHand.MAIN_HAND, wheels);
        assertPlaced(helper, player, truck, -8.0, -1.8, 0b11_1110_1011);
        assertPlaced(helper, player, truck, -5.8, 1.8, 0b11_1110_1111);
        assertPlaced(helper, player, truck, 0.0, -1.8, 0b11_1111_1111);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a wheel stayed in the hand");
        helper.assertTrue(truck.isComplete(), "the truck is not complete");
        helper.succeed();
    }

    public static void truckSeatsBeforeTheCabDoNothingAndNameTheCab(GameTestHelper helper) {
        VehicleEntity truck = body(helper, VehicleKind.TRUCK, TRUCK_PLACE);
        for (int bit = 1; bit <= 6; bit++) {
            truck.addPart(bit);
        }
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.SEATS.get(), 1);
        assertRefused(helper, player.player(), truck, 0.0, 0.0);
        assertLastText(
                helper,
                player,
                Component.translatable(
                        PART_FIRST, Component.translatable("item.projectnublar.truck_cab")));

        truck.addPart(7);
        assertPlaced(helper, player.player(), truck, 0.0, 0.0, 0b10_1111_1111);
        helper.succeed();
    }

    /** Also on a finished Jeep: the click ends there, so the empty other hand does not get in. */
    public static void aCabOnAJeepDoesNothing(GameTestHelper helper) {
        VehicleTestRig.Connected player = connected(helper);
        VehicleEntity jeep = body(helper, VehicleKind.JEEP, MIDDLE);
        for (int round = 0; round < 2; round++) {
            for (Item item : List.of(VehicleInit.TRUCK_CAB.get(), VehicleInit.TRUCK_DECK.get())) {
                hold(player.player(), item, 1);
                assertRefused(helper, player.player(), jeep, 0.0, 0.0);
            }
            jeep.completeParts();
        }
        helper.assertTrue(texts(player).isEmpty(), "a text came: " + texts(player));
        helper.succeed();
    }

    /** It says that no wheel place is free, and names no other part, before and after the seats. */
    public static void aFifthWheelOnAJeepDoesNothingAndStaysInTheHand(GameTestHelper helper) {
        VehicleEntity jeep = body(helper, VehicleKind.JEEP, MIDDLE);
        for (int bit = 1; bit <= 4; bit++) {
            jeep.addPart(bit);
        }
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.WHEEL.get(), 1);
        assertRefused(helper, player.player(), jeep, 2.0, 1.4);
        assertLastText(helper, player, Component.translatable(NO_PLACE));

        jeep.addPart(5);
        assertRefused(helper, player.player(), jeep, 2.0, 1.4);
        assertLastText(helper, player, Component.translatable(NO_PLACE));
        helper.succeed();
    }

    public static void seatsBeforeTheWheelsDoNothing(GameTestHelper helper) {
        VehicleEntity jeep = body(helper, VehicleKind.JEEP, MIDDLE);
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.SEATS.get(), 1);
        for (int bit = 1; bit <= 4; bit++) {
            assertRefused(helper, player.player(), jeep, 0.0, 0.0);
            assertLastText(
                    helper,
                    player,
                    Component.translatable(
                            PART_FIRST,
                            Component.translatable("item.projectnublar.vehicle_wheel")));
            jeep.addPart(bit);
        }
        assertPlaced(helper, player.player(), jeep, 0.0, 0.0, 0b11_1111);
        helper.succeed();
    }

    /**
     * The player looks to the south: the click is at z 5.12, and the tail would be at z 16.79. The
     * wall stands from z 16 to 17, so only the last blocks of the truck meet it.
     */
    public static void aBodyDoesNotPlaceWhereAWallStandsAtTheTruckTail(GameTestHelper helper) {
        BlockPos wall = new BlockPos(12, 1, 16);
        helper.setBlock(wall, Blocks.STONE);
        VehicleTestRig.Connected player = connected(helper);
        player.player().setPos(helper.absoluteVec(new Vec3(12.5, 1.0, 3.5)));
        look(player.player(), 0.0F, 45.0F);
        hold(player.player(), VehicleInit.TRUCK_CHASSIS.get(), 2);

        helper.assertFalse(
                useAhead(player.player()).consumesAction(), "the chassis went into the wall");
        helper.assertValueEqual(vehicles(helper).size(), 0, "vehicles with the wall");
        assertHeld(helper, player.player(), VehicleInit.TRUCK_CHASSIS.get(), 2);
        assertLastText(helper, player, Component.translatable(NO_ROOM));

        helper.setBlock(wall, Blocks.AIR);
        helper.assertTrue(
                useAhead(player.player()).consumesAction(), "the wall was not the reason");
        assertParts(helper, theOnlyVehicle(helper), 0b1);
        assertHeld(helper, player.player(), VehicleInit.TRUCK_CHASSIS.get(), 1);
        helper.succeed();
    }

    /**
     * The beam is 2 blocks above the ground, the chassis 1.9 blocks high and the cab 3.81. The deck
     * makes the truck no higher, so it goes on there. The see-through cab asks {@code hasRoomFor}
     * too, for its red.
     */
    public static void aCabDoesNotGoOnUnderALowBeam(GameTestHelper helper) {
        VehicleEntity truck = body(helper, VehicleKind.TRUCK, TRUCK_PLACE);
        fill(helper, new BlockPos(9, 3, 14), new BlockPos(15, 3, 14), Blocks.OAK_PLANKS);
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.TRUCK_DECK.get(), 1);
        assertPlaced(helper, player.player(), truck, 0.0, 0.0, 0b1_0000_0001);
        hold(player.player(), VehicleInit.TRUCK_CAB.get(), 1);
        assertRefused(helper, player.player(), truck, 0.0, 0.0);
        assertLastText(helper, player, Component.translatable(NO_ROOM));
        int withCab = 0b1_1000_0001;
        helper.assertFalse(
                VehicleBuild.hasRoomFor(truck, truck.variation(), withCab), "room under the beam");

        fill(helper, new BlockPos(9, 3, 14), new BlockPos(15, 3, 14), Blocks.AIR);
        helper.assertTrue(
                VehicleBuild.hasRoomFor(truck, truck.variation(), withCab), "no room in the open");
        assertPlaced(helper, player.player(), truck, 0.0, 0.0, withCab);
        helper.succeed();
    }

    /** The Jeep looks to the west: its rear is in the east, and its left side in the south. */
    public static void aRearWheelClickedThroughASectionGoesOnAtTheRear(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 90.0F);
        takeApart(jeep);
        Player player = player(helper, BESIDE);
        hold(player, VehicleInit.WHEEL.get(), 1);
        // The clicked place is seen from the section, whose middle is 2.14 blocks east and 0.52
        // blocks south of the Jeep. So this one is 1.8 blocks east and 1.47 south of the Jeep.
        VehicleSectionEntity rearLeft = jeep.section(6);
        InteractionResult result =
                player.interactOn(rearLeft, InteractionHand.MAIN_HAND, new Vec3(-0.34, 0.5, 0.95));
        helper.assertTrue(result.consumesAction(), "the click did nothing");
        assertParts(helper, jeep, 0b101);
        helper.succeed();
    }

    /**
     * Only a changed client sends such a place: it clicks the front of a truck and names a place 8
     * blocks behind it, beside the rear wheels. The corner of a section is a place that a player
     * can click.
     */
    public static void aPlaceBesideTheClickedSectionPutsNoWheelOn(GameTestHelper helper) {
        VehicleEntity truck = body(helper, VehicleKind.TRUCK, TRUCK_PLACE);
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.WHEEL.get(), 2);
        player.sent().clear();
        for (Entity clicked : List.<Entity>of(truck.section(0), truck)) {
            InteractionResult far =
                    player.player()
                            .interactOn(
                                    clicked, InteractionHand.MAIN_HAND, new Vec3(0.0, 0.5, -8.0));
            helper.assertFalse(far.consumesAction(), "the click on " + clicked + " did something");
            assertParts(helper, truck, 0b1);
            assertHeld(helper, player.player(), VehicleInit.WHEEL.get(), 2);
        }
        helper.assertTrue(
                player.sent().stream().noneMatch(ClientboundSoundPacket.class::isInstance),
                "he hears a wheel go on");
        truck.discard();

        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 30.0F);
        takeApart(jeep);
        InteractionResult corner =
                player.player()
                        .interactOn(
                                jeep.section(0),
                                InteractionHand.MAIN_HAND,
                                new Vec3(0.95, 0.5, 0.95));
        helper.assertTrue(corner.consumesAction(), "the click on the corner did nothing");
        assertParts(helper, jeep, 0b11);
        assertHeld(helper, player.player(), VehicleInit.WHEEL.get(), 1);
        helper.succeed();
    }

    /** The parts, the Wrench and hits are all that a half-built vehicle takes. */
    public static void aHalfBuiltJeepTakesNoDyeAndNoRider(GameTestHelper helper) {
        VehicleEntity jeep = body(helper, VehicleKind.JEEP, MIDDLE);
        Player player = player(helper, BESIDE);
        hold(player, Items.DYE.pick(DyeColor.RED), 1);
        helper.assertFalse(click(player, jeep, 0.0, 0.0).consumesAction(), "the dye did something");
        helper.assertTrue(jeep.dye().isNone(), "the body has a colour");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertFalse(
                click(player, jeep, 0.0, 0.0).consumesAction(), "the hand did something");
        helper.assertValueEqual(jeep.seatOf(player), -1, "seat");
        helper.succeed();
    }

    // ---- Doors ----

    /** He gets in with a click, and the Jeep pulls away to the south. */
    public static void aJeepDrivesWithNoDoor(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        takeDoorsOff(jeep);
        assertParts(helper, jeep, 0b11_1111);
        Player player = player(helper, BESIDE);
        click(player, jeep, 0.0, 0.0);
        helper.assertValueEqual(jeep.seatOf(player), 0, "seat");

        double start = jeep.getZ();
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(jeep.getZ() > start + 1.0, "it does not drive"))
                .thenSucceed();
    }

    /** The Jeep looks to the west and the truck to the south; each right side goes first. */
    public static void aDoorGoesOnTheClickedSideAndTheSecondOnTheOther(GameTestHelper helper) {
        Player player = player(helper, BESIDE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 90.0F);
        takeDoorsOff(jeep);
        hold(player, VehicleInit.JEEP_DOOR.get(), 2);
        assertPlaced(helper, player, jeep, -0.3, -1.2, 0b1011_1111);
        // The right side has its door already, so this click means the left one.
        assertPlaced(helper, player, jeep, -0.3, -1.2, 0b1111_1111);
        jeep.discard();

        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        takeDoorsOff(truck);
        hold(player, VehicleInit.TRUCK_DOOR.get(), 2);
        assertPlaced(helper, player, truck, 0.3, -1.6, 0b1011_1111_1111);
        assertPlaced(helper, player, truck, 0.3, 1.6, 0b1111_1111_1111);
        helper.succeed();
    }

    public static void aThirdDoorSaysNoPlace(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.JEEP_DOOR.get(), 1);
        for (double left : new double[] {1.2, -1.2}) {
            assertRefused(helper, player.player(), jeep, -0.3, left);
            assertLastText(helper, player, Component.translatable(NO_PLACE));
        }
        helper.succeed();
    }

    public static void aTruckDoorBeforeTheCabNamesTheCab(GameTestHelper helper) {
        VehicleEntity truck = body(helper, VehicleKind.TRUCK, TRUCK_PLACE);
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.TRUCK_DOOR.get(), 1);
        assertRefused(helper, player.player(), truck, 0.3, 1.6);
        assertLastText(
                helper,
                player,
                Component.translatable(
                        PART_FIRST, Component.translatable("item.projectnublar.truck_cab")));

        truck.addPart(7);
        assertPlaced(helper, player.player(), truck, 0.3, 1.6, 0b100_1000_0001);
        helper.succeed();
    }

    /** The doors went on last, so they come off first; the part after them is the seats. */
    public static void theWrenchTakesADoorOffAndGivesItsOwnItem(GameTestHelper helper) {
        Player player = player(helper, BESIDE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        takeOff(player, jeep);
        assertParts(helper, jeep, 0b111_1111);
        assertDropped(helper, VehicleInit.JEEP_DOOR.get(), 1);
        takeOff(player, jeep);
        assertParts(helper, jeep, 0b11_1111);
        assertDropped(helper, VehicleInit.JEEP_DOOR.get(), 2);
        jeep.discard();

        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        takeOff(player, truck);
        takeOff(player, truck);
        assertParts(helper, truck, 0b11_1111_1111);
        assertDropped(helper, VehicleInit.TRUCK_DOOR.get(), 2);
        takeOff(player, truck);
        assertDropped(helper, VehicleInit.SEATS.get(), 1);
        helper.assertValueEqual(allDropped(helper), 5, "items in all");
        helper.succeed();
    }

    /** Nor does a truck door on a Jeep. The text says so, and he keeps the door. */
    public static void aJeepDoorOnATruckDoesNothing(GameTestHelper helper) {
        VehicleTestRig.Connected player = connected(helper);
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        takeDoorsOff(truck);
        hold(player.player(), VehicleInit.JEEP_DOOR.get(), 1);
        assertRefused(helper, player.player(), truck, 0.3, 1.6);
        assertLastText(helper, player, Component.translatable(WRONG_DOOR));
        truck.discard();

        VehicleEntity jeep = body(helper, VehicleKind.JEEP, MIDDLE);
        hold(player.player(), VehicleInit.TRUCK_DOOR.get(), 1);
        assertRefused(helper, player.player(), jeep, -0.3, 1.2);
        assertLastText(helper, player, Component.translatable(WRONG_DOOR));
        helper.succeed();
    }

    // ---- Wrench ----

    public static void threeWrenchClicksGoThroughTheVariationsAndBack(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Player player = player(helper, BESIDE);
        hold(player, VehicleInit.WRENCH.get(), 1);
        for (int variation : new int[] {2, 3, 1}) {
            click(player, jeep, 0.0, 0.0);
            helper.assertValueEqual(jeep.variation(), variation, "variation");
        }
        helper.assertValueEqual(jeep.seatOf(player), -1, "the seat of the player outside");
        helper.assertTrue(jeep.driver() == driver, "the driver got out");
        assertParts(helper, jeep, 0b1111_1111);
        helper.succeed();
    }

    public static void theVariationStaysAfterAReload(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        hold(player, VehicleInit.WRENCH.get(), 1);
        click(player, jeep, 0.0, 0.0);
        VehicleEntity loaded = reload(helper, jeep);
        helper.assertValueEqual(loaded.variation(), 2, "variation after the reload");
        click(player, loaded, 0.0, 0.0);
        helper.assertValueEqual(loaded.variation(), 3, "the variation after that");
        helper.succeed();
    }

    /** Two blocks of air are enough for the open Jeep, not for the soft top, which is 2.66 high. */
    public static void aSoftTopDoesNotCloseUnderACeilingOfTwoBlocks(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        BlockPos from = new BlockPos(9, 3, 8);
        BlockPos to = new BlockPos(15, 3, 16);
        fill(helper, from, to, Blocks.STONE);
        VehicleTestRig.Connected player = connected(helper);
        hold(player.player(), VehicleInit.WRENCH.get(), 1);
        click(player.player(), jeep, 0.0, 0.0);
        helper.assertValueEqual(jeep.variation(), 1, "variation under the ceiling");
        helper.assertValueEqual(jeep.seatOf(player.player()), -1, "seat");
        assertLastText(helper, player, Component.translatable(NO_ROOM));

        fill(helper, from, to, Blocks.AIR);
        click(player.player(), jeep, 0.0, 0.0);
        helper.assertValueEqual(jeep.variation(), 2, "variation with no ceiling");

        // A closed roof with blocks in it can still open.
        fill(helper, from, to, Blocks.STONE);
        click(player.player(), jeep, 0.0, 0.0);
        helper.assertValueEqual(jeep.variation(), 3, "variation after the roof opened");
        helper.succeed();
    }

    public static void theWrenchChangesNothingOnATruck(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        Player player = player(helper, BESIDE);
        hold(player, VehicleInit.WRENCH.get(), 1);
        helper.assertTrue(
                click(player, truck, 0.0, 0.0).consumesAction(),
                "the click goes on to the other hand, which gets in");
        helper.assertValueEqual(truck.variation(), 1, "variation");
        assertParts(helper, truck, 0b1111_1111_1111);
        helper.assertValueEqual(truck.seatOf(player), -1, "seat");
        helper.succeed();
    }

    public static void
            wheelsFittedInTheOrderFourOneThreeTwoComeOffInTheOrderTwoThreeOneFourAlsoAfterAReload(
                    GameTestHelper helper) {
        VehicleEntity jeep = body(helper, VehicleKind.JEEP, MIDDLE);
        Player player = player(helper, BESIDE);
        hold(player, VehicleInit.WHEEL.get(), 4);
        assertPlaced(helper, player, jeep, -2.0, -1.4, 0b1_0001);
        assertPlaced(helper, player, jeep, 2.0, 1.4, 0b1_0011);
        assertPlaced(helper, player, jeep, 2.0, -1.4, 0b1_1011);
        assertPlaced(helper, player, jeep, -2.0, 1.4, 0b1_1111);

        VehicleEntity loaded = reload(helper, jeep);
        for (VehicleEntity vehicle : List.of(jeep, loaded)) {
            for (int left : new int[] {0b1_1011, 0b1_0011, 0b1_0001, 0b1}) {
                takeOff(player, vehicle);
                assertParts(helper, vehicle, left);
            }
        }
        helper.assertValueEqual(
                dropped(helper, VehicleInit.WHEEL.get()), 8, "wheels of both on the ground");
        helper.succeed();
    }

    public static void theCabComesOffOnlyAfterTheSeatsAndTheGoodsDropBeforeTheDeck(
            GameTestHelper helper) {
        TruckEntity truck = loadedTruck(helper, TRUCK_PLACE);
        takeDoorsOff(truck);
        Player player = player(helper, BESIDE);

        takeOff(player, truck);
        assertParts(helper, truck, 0b1_1111_1111);
        helper.assertValueEqual(dropped(helper, VehicleInit.SEATS.get()), 1, "seats");
        helper.assertValueEqual(allDropped(helper), 1, "items after the seats came off");

        takeOff(player, truck);
        assertParts(helper, truck, 0b1111_1111);
        helper.assertTrue(truck.isEmpty(), "goods stayed in a truck with no deck");
        assertGoodsOnce(helper);
        helper.assertValueEqual(dropped(helper, VehicleInit.TRUCK_DECK.get()), 1, "decks");
        // The seats came off before.
        assertGoodsCameBefore(
                helper,
                VehicleInit.TRUCK_DECK.get(),
                VehicleInit.TRUCK_CHASSIS.get(),
                VehicleInit.WHEEL.get());

        takeOff(player, truck);
        assertParts(helper, truck, 0b111_1111);
        helper.assertValueEqual(dropped(helper, VehicleInit.TRUCK_CAB.get()), 1, "cabs");
        // 64 stone, 16 pearls, a sword, the seats, the deck and the cab.
        helper.assertValueEqual(allDropped(helper), 84, "items in all");
        for (ItemEntity item : items(helper)) {
            assertNear(helper, item, player.position(), 0.5);
        }
        helper.succeed();
    }

    public static void theWrenchTakesTheBodyOffLastWithItsNameAndTheVehicleIsGone(
            GameTestHelper helper) {
        Component name = Component.literal("Betty");
        Player player = player(helper, new Vec3(12.5, 1.0, 7.5));
        look(player, 0.0F, 45.0F);
        hold(player, VehicleInit.JEEP_BODY.get(), 1);
        player.getMainHandItem().set(DataComponents.CUSTOM_NAME, name);
        useAhead(player);
        VehicleEntity jeep = theOnlyVehicle(helper);

        takeOff(player, jeep);
        helper.assertTrue(jeep.isRemoved(), "the vehicle stands there with no body");
        helper.assertValueEqual(allDropped(helper), 1, "items on the ground");
        ItemStack body = items(helper).getFirst().getItem();
        helper.assertTrue(body.is(VehicleInit.JEEP_BODY.get()), "this came off: " + body);
        helper.assertValueEqual(body.get(DataComponents.CUSTOM_NAME), name, "the name");

        // A click that comes a moment too late gives nothing more.
        takeOff(player, jeep);
        helper.assertValueEqual(allDropped(helper), 1, "items after another click");
        helper.succeed();
    }

    public static void theWrenchTakesNothingOffAVehicleWithARiderAndSaysSo(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setRider(1, helper.makeMockPlayer(GameType.SURVIVAL));
        VehicleTestRig.Connected player = connected(helper);
        takeOff(player.player(), jeep);
        assertParts(helper, jeep, 0b1111_1111);
        helper.assertValueEqual(allDropped(helper), 0, "items on the ground");
        assertLastText(
                helper, player, Component.translatable("message.projectnublar.vehicle.not_empty"));
        helper.succeed();
    }

    /** The player takes it off himself, so the game rule for drops has no say. */
    public static void theWrenchGivesThePartAlsoWithEntityDropsOff(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        withEntityDrops(helper, false, () -> takeOff(player, jeep));
        assertParts(helper, jeep, 0b111_1111);
        assertDropped(helper, VehicleInit.JEEP_DOOR.get(), 1);
        helper.assertValueEqual(allDropped(helper), 1, "items in all");
        helper.succeed();
    }

    /** Nobody could take it out of a half-built vehicle, so it comes out with the first part. */
    public static void aDiscDropsOnceWithTheFirstPartThatComesOff(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        putDiscIn(helper, jeep);
        Player player = player(helper, BESIDE);
        takeOff(player, jeep);
        helper.assertTrue(jeep.disc().isEmpty(), "the disc is still in");
        helper.assertValueEqual(dropped(helper, Items.MUSIC_DISC_CAT), 1, "discs");
        takeOff(player, jeep);
        helper.assertValueEqual(dropped(helper, Items.MUSIC_DISC_CAT), 1, "discs after a part");
        helper.succeed();
    }

    // ---- Dye and riders ----

    public static void redDyeColoursTheBodyAndCostsOneDye(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        hold(player, Items.DYE.pick(DyeColor.RED), 3);
        click(player, jeep, BODY_PAINT, 0.0);
        helper.assertValueEqual(jeep.dye(), new MachineDye(DyeColor.RED, null), "dye");
        assertHeld(helper, player, Items.DYE.pick(DyeColor.RED), 2);
        helper.assertValueEqual(jeep.seatOf(player), -1, "seat");
        helper.succeed();
    }

    public static void theSameDyeAgainCostsNothing(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setDye(new MachineDye(DyeColor.RED, null));
        Player player = player(helper, BESIDE);
        hold(player, Items.DYE.pick(DyeColor.RED), 3);
        helper.assertTrue(
                click(player, jeep, BODY_PAINT, 0.0).consumesAction(),
                "the click goes on to the other hand, which gets in");
        helper.assertValueEqual(jeep.dye(), new MachineDye(DyeColor.RED, null), "dye");
        assertHeld(helper, player, Items.DYE.pick(DyeColor.RED), 3);
        helper.succeed();
    }

    public static void aBodyDyeAndAStripeDyeHoldTogetherThroughAReload(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        hold(player, Items.DYE.pick(DyeColor.RED), 1);
        click(player, jeep, BODY_PAINT, 0.0);
        hold(player, Items.DYE.pick(DyeColor.WHITE), 1);
        sneakClick(player, jeep);
        MachineDye both = new MachineDye(DyeColor.RED, DyeColor.WHITE);
        helper.assertValueEqual(jeep.dye(), both, "dye");
        helper.assertValueEqual(reload(helper, jeep).dye(), both, "dye after the reload");
        helper.succeed();
    }

    /** The truck has no stripes: a click with sneak colours its camouflage too. */
    public static void aDyeColoursTheCamouflageOfATruckAlsoWithSneak(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        Player player = player(helper, BESIDE);
        hold(player, Items.DYE.pick(DyeColor.BLUE), 1);
        click(player, truck, 0.0, 0.0);
        helper.assertValueEqual(truck.dye(), new MachineDye(DyeColor.BLUE, null), "dye");
        hold(player, Items.DYE.pick(DyeColor.LIME), 1);
        sneakClick(player, truck);
        helper.assertValueEqual(truck.dye(), new MachineDye(DyeColor.LIME, null), "sneak dye");
        helper.succeed();
    }

    public static void aWetSpongeClearsTheColourAndStaysWet(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setDye(new MachineDye(DyeColor.RED, DyeColor.WHITE));
        Player player = player(helper, BESIDE);
        hold(player, Items.WET_SPONGE, 1);
        click(player, jeep, BODY_PAINT, 0.0);
        helper.assertValueEqual(jeep.dye(), new MachineDye(null, DyeColor.WHITE), "dye");
        sneakClick(player, jeep);
        helper.assertTrue(jeep.dye().isNone(), "the stripes are still " + jeep.dye());
        assertHeld(helper, player, Items.WET_SPONGE, 1);
        helper.succeed();
    }

    public static void aPlayerWhoMayNotBuildCannotDyeAVehicle(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        GameType.ADVENTURE.updatePlayerAbilities(player.getAbilities());
        hold(player, Items.DYE.pick(DyeColor.RED), 1);
        click(player, jeep, BODY_PAINT, 0.0);
        helper.assertTrue(jeep.dye().isNone(), "the Jeep has a colour");
        assertHeld(helper, player, Items.DYE.pick(DyeColor.RED), 1);
        helper.succeed();
    }

    public static void aPlayerWithAStickInHisHandBoards(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        hold(player, Items.STICK, 1);
        helper.assertTrue(click(player, jeep, 0.0, 0.0).consumesAction(), "the click did nothing");
        helper.assertValueEqual(jeep.seatOf(player), 0, "seat");
        assertHeld(helper, player, Items.STICK, 1);
        helper.succeed();
    }

    // ---- Players and clicks ----

    /** A survival player with no client, who stands at a place inside the test's template. */
    static Player player(GameTestHelper helper, Vec3 at) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(at));
        return player;
    }

    /**
     * A survival player whose texts can be read. The test server starts every connected player in
     * creative mode, in which no part and no dye is ever used up.
     */
    static VehicleTestRig.Connected connected(GameTestHelper helper) {
        VehicleTestRig.Connected connected =
                VehicleTestRig.connectedPlayer(helper, BlockPos.containing(BESIDE));
        connected.player().setGameMode(GameType.SURVIVAL);
        helper.assertFalse(
                connected.player().hasInfiniteMaterials(), "the player uses no items up");
        return connected;
    }

    static void look(Player player, float yaw, float pitch) {
        player.setYRot(yaw);
        player.setXRot(pitch);
    }

    static void hold(Player player, Item item, int count) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, count));
    }

    /** Uses the item in his hand on the block that he looks at. */
    static InteractionResult useAhead(Player player) {
        return player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    /** Clicks a vehicle one block above the ground, at a place in the vehicle's own frame. */
    static InteractionResult click(
            Player player, VehicleEntity vehicle, double forward, double left) {
        float yaw = vehicle.getYRot();
        Vec3 place =
                vehicle.position()
                        .add(
                                VehicleSpec.offsetX(forward, left, yaw),
                                1.0,
                                VehicleSpec.offsetZ(forward, left, yaw));
        Entity clicked = boxAt(vehicle, place);
        return player.interactOn(
                clicked, InteractionHand.MAIN_HAND, place.subtract(clicked.position()));
    }

    /** Returns the small box of a vehicle, or the section that a place farther out lies in. */
    private static Entity boxAt(VehicleEntity vehicle, Vec3 place) {
        if (vehicle.getBoundingBox().contains(place)) {
            return vehicle;
        }
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            VehicleSectionEntity section = vehicle.section(index);
            if (section != null && section.getBoundingBox().contains(place)) {
                return section;
            }
        }
        throw new IllegalArgumentException("No box of " + vehicle + " is at " + place);
    }

    private static void sneakClick(Player player, VehicleEntity vehicle) {
        player.setShiftKeyDown(true);
        click(player, vehicle, 0.0, 0.0);
        player.setShiftKeyDown(false);
    }

    /** Takes the last part off with the Wrench. */
    static void takeOff(Player player, VehicleEntity vehicle) {
        hold(player, VehicleInit.WRENCH.get(), 1);
        sneakClick(player, vehicle);
    }

    // ---- Vehicles ----

    /** A placed body with nothing on it, which looks to the south. */
    private static VehicleEntity body(GameTestHelper helper, VehicleKind kind, BlockPos at) {
        VehicleEntity vehicle = VehicleTestRig.built(helper, kind, at, 0.0F);
        takeApart(vehicle);
        return vehicle;
    }

    private static void takeApart(VehicleEntity vehicle) {
        while (vehicle.lastPart() != VehicleSpec.BODY) {
            vehicle.removeLastPart();
        }
    }

    /** Takes both doors of a finished vehicle off, with no drop: they went on last. */
    static void takeDoorsOff(VehicleEntity vehicle) {
        vehicle.removeLastPart();
        vehicle.removeLastPart();
    }

    /** A finished truck with 64 stone, 16 ender pearls and a sword: 81 items. */
    static TruckEntity loadedTruck(GameTestHelper helper, BlockPos at) {
        TruckEntity truck = (TruckEntity) VehicleTestRig.built(helper, VehicleKind.TRUCK, at, 0.0F);
        truck.setItem(0, new ItemStack(Items.STONE, 64));
        truck.setItem(13, new ItemStack(Items.DIAMOND_SWORD));
        truck.setItem(26, new ItemStack(Items.ENDER_PEARL, 16));
        return truck;
    }

    static List<VehicleEntity> vehicles(GameTestHelper helper) {
        return helper.getLevel()
                .getEntitiesOfClass(VehicleEntity.class, helper.getBounds(), Entity::isAlive);
    }

    static VehicleEntity theOnlyVehicle(GameTestHelper helper) {
        List<VehicleEntity> found = vehicles(helper);
        helper.assertValueEqual(found.size(), 1, "vehicles in the test");
        return found.getFirst();
    }

    private static TagValueOutput save(GameTestHelper helper, VehicleEntity vehicle) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        vehicle.saveWithoutId(output);
        return output;
    }

    private static void load(GameTestHelper helper, VehicleEntity vehicle, TagValueOutput saved) {
        vehicle.load(
                TagValueInput.create(
                        ProblemReporter.DISCARDING,
                        helper.getLevel().registryAccess(),
                        saved.buildResult()));
    }

    /** Saves a vehicle and makes a new one of the save; the new one does not go into the level. */
    static VehicleEntity reload(GameTestHelper helper, VehicleEntity vehicle) {
        VehicleEntity loaded =
                vehicle.kind().entityType().create(helper.getLevel(), EntitySpawnReason.LOAD);
        load(helper, loaded, save(helper, vehicle));
        return loaded;
    }

    /** Puts a disc into the radio by way of the save: no click does it before the radio is in. */
    static void putDiscIn(GameTestHelper helper, VehicleEntity vehicle) {
        TagValueOutput saved = save(helper, vehicle);
        saved.store("Disc", ItemStack.CODEC, new ItemStack(Items.MUSIC_DISC_CAT));
        load(helper, vehicle, saved);
        helper.assertTrue(vehicle.disc().is(Items.MUSIC_DISC_CAT), "the disc is not in");
    }

    // ---- The world ----

    static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }

    /**
     * Does something with the game rule for entity drops on or off. The rule is back before any
     * other test goes on.
     */
    static void withEntityDrops(GameTestHelper helper, boolean on, Runnable action) {
        GameRules rules = helper.getLevel().getGameRules();
        boolean before = rules.get(GameRules.ENTITY_DROPS);
        rules.set(GameRules.ENTITY_DROPS, on, null);
        try {
            action.run();
        } finally {
            rules.set(GameRules.ENTITY_DROPS, before, null);
        }
    }

    /** Writes down where entities are placed near a block. */
    private static final class PlacedListener implements GameEventListener {
        private final PositionSource source;
        private final List<Vec3> places = new ArrayList<>();

        private PlacedListener(BlockPos near) {
            source = new BlockPositionSource(near);
        }

        @Override
        public PositionSource getListenerSource() {
            return source;
        }

        @Override
        public int getListenerRadius() {
            return 8;
        }

        @Override
        public boolean handleGameEvent(
                ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 at) {
            if (event != GameEvent.ENTITY_PLACE) {
                return false;
            }
            places.add(at);
            return true;
        }
    }

    // ---- Checks ----

    private static void assertParts(GameTestHelper helper, VehicleEntity vehicle, int expected) {
        helper.assertValueEqual(
                Integer.toBinaryString(vehicle.parts()), Integer.toBinaryString(expected), "parts");
    }

    static void assertHeld(GameTestHelper helper, Player player, Item item, int count) {
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(
                held.is(item) && held.getCount() == count,
                "in the hand is " + held + ", not " + count + " of " + item);
    }

    /** Clicks with the part in his hand, which must go on and cost one item. */
    private static void assertPlaced(
            GameTestHelper helper,
            Player player,
            VehicleEntity vehicle,
            double forward,
            double left,
            int partsAfter) {
        int before = player.getMainHandItem().getCount();
        helper.assertTrue(
                click(player, vehicle, forward, left).consumesAction(), "the click did nothing");
        assertParts(helper, vehicle, partsAfter);
        helper.assertValueEqual(
                player.getMainHandItem().getCount(), before - 1, "items left in the hand");
    }

    /**
     * Clicks with the part in his hand, which must change nothing. The click still ends there: else
     * the game goes on to the other hand, and that one gets in.
     */
    private static void assertRefused(
            GameTestHelper helper,
            Player player,
            VehicleEntity vehicle,
            double forward,
            double left) {
        int partsBefore = vehicle.parts();
        ItemStack held = player.getMainHandItem().copy();
        helper.assertTrue(
                click(player, vehicle, forward, left).consumesAction(),
                "the click goes on to the other hand");
        assertParts(helper, vehicle, partsBefore);
        assertHeld(helper, player, held.getItem(), held.getCount());
        helper.assertValueEqual(vehicle.seatOf(player), -1, "seat");
    }

    private static List<Component> texts(VehicleTestRig.Connected player) {
        return player.sent().stream()
                .filter(ClientboundSystemChatPacket.class::isInstance)
                .map(ClientboundSystemChatPacket.class::cast)
                .filter(ClientboundSystemChatPacket::overlay)
                .map(ClientboundSystemChatPacket::content)
                .toList();
    }

    /** Checks the last text above the hotbar, and forgets it. */
    static void assertLastText(
            GameTestHelper helper, VehicleTestRig.Connected player, Component expected) {
        List<Component> texts = texts(player);
        helper.assertTrue(
                !texts.isEmpty() && texts.getLast().equals(expected),
                "the texts are " + texts + ", not " + expected);
        player.sent().clear();
    }

    private static void assertNear(
            GameTestHelper helper, Entity entity, Vec3 expected, double tolerance) {
        helper.assertTrue(
                entity.position().closerThan(expected, tolerance),
                entity + " is at " + entity.position() + ", not at " + expected);
    }

    /** Checks that each section stands at least a tenth of a block away from an entity. */
    private static void assertInNoSection(
            GameTestHelper helper, Entity entity, VehicleEntity vehicle) {
        AABB room = entity.getBoundingBox().inflate(0.1);
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            helper.assertFalse(
                    vehicle.section(index).getBoundingBox().intersects(room),
                    "section " + index + " of the vehicle stands on " + entity);
        }
    }

    static List<ItemEntity> items(GameTestHelper helper) {
        return helper.getLevel()
                .getEntitiesOfClass(ItemEntity.class, helper.getBounds(), Entity::isAlive);
    }

    static int dropped(GameTestHelper helper, Item item) {
        int count = 0;
        for (ItemEntity entity : items(helper)) {
            count += entity.getItem().is(item) ? entity.getItem().getCount() : 0;
        }
        return count;
    }

    static int allDropped(GameTestHelper helper) {
        int count = 0;
        for (ItemEntity entity : items(helper)) {
            count += entity.getItem().getCount();
        }
        return count;
    }

    static void assertDropped(GameTestHelper helper, Item item, int expected) {
        helper.assertValueEqual(dropped(helper, item), expected, "dropped of " + item);
    }

    /** Checks the goods of {@link #loadedTruck}. */
    static void assertGoodsOnce(GameTestHelper helper) {
        assertDropped(helper, Items.STONE, 64);
        assertDropped(helper, Items.DIAMOND_SWORD, 1);
        assertDropped(helper, Items.ENDER_PEARL, 16);
    }

    /**
     * Checks that the goods of {@link #loadedTruck} came out before every part of some kinds. An
     * entity that is made later has a higher id.
     *
     * @param parts the kinds of parts that may only drop after the goods
     */
    static void assertGoodsCameBefore(GameTestHelper helper, Item... parts) {
        int lastGoods = Integer.MIN_VALUE;
        int firstPart = Integer.MAX_VALUE;
        for (ItemEntity entity : items(helper)) {
            ItemStack stack = entity.getItem();
            if (List.of(parts).contains(stack.getItem())) {
                firstPart = Math.min(firstPart, entity.getId());
            } else if (stack.is(Items.STONE)
                    || stack.is(Items.DIAMOND_SWORD)
                    || stack.is(Items.ENDER_PEARL)) {
                lastGoods = Math.max(lastGoods, entity.getId());
            }
        }
        helper.assertTrue(lastGoods < firstPart, "a part dropped before the goods");
    }
}
