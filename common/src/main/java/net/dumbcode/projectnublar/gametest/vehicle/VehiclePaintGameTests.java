package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The GameTests of the colours of a vehicle, of a dye that a rider uses from his seat (F4.3) and of
 * the colours that the parts keep on their items (F1.15 V15, V17). A rider here has a real packet
 * listener, and his click is the packet that a client sends when nothing under the crosshair has
 * taken it.
 */
public final class VehiclePaintGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    /** A block of the floor beside the Jeep in the middle, clear of its body. */
    private static final BlockPos ROAD = new BlockPos(15, 0, 12);

    /** Two places in one arena: the tail of the truck is 10 blocks to the north of its place. */
    private static final BlockPos JEEP_BESIDE_TRUCK = new BlockPos(5, 1, 12);

    private static final BlockPos TRUCK_BESIDE_JEEP = new BlockPos(17, 1, 14);

    /** The part bit of the seats of a Jeep. */
    private static final int JEEP_SEATS = 5;

    /** The variation of the Jeep whose roof is canvas. */
    private static final int SOFT_TOP = 2;

    /** What the body item of {@link #paintedJeep} carries beside the body and the stripes. */
    private static final int PAINT_OF_THE_BODY =
            VehiclePaint.with(
                    VehiclePaint.with(0, VehiclePaint.Zone.NUMBER, DyeColor.WHITE),
                    VehiclePaint.Zone.SOFT_TOP,
                    DyeColor.PURPLE);

    /** Bread takes 32 ticks to eat. */
    private static final int EATEN_TICKS = 40;

    private VehiclePaintGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- From the seat ----

    /** In the Jeep it is a passenger with nobody at the wheel, in the truck the driver. */
    public static void aRiderWhoUsesADyeFromHisSeatColoursTheSeatsOfAJeepAndOfATruck(
            GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, JEEP_BESIDE_TRUCK, 0.0F);
        VehicleTestRig.Connected passenger =
                VehicleTestRig.connectedPlayer(helper, JEEP_BESIDE_TRUCK);
        jeep.setRider(1, passenger.player());
        helper.assertValueEqual(jeep.seatOf(passenger.player()), 1, "seat");
        hold(passenger.player(), Items.DYE.pick(DyeColor.RED), 1);
        useItem(passenger);
        assertColours(helper, jeep, "null, null, null, red");

        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_BESIDE_JEEP, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        hold(driver.player(), Items.DYE.pick(DyeColor.BLUE), 1);
        useItem(driver);
        assertColours(helper, truck, "null, null, null, blue");
        assertColours(helper, jeep, "null, null, null, red");
        helper.succeed();
    }

    public static void aRidersDyeCostsOneDyeAndTheSameDyeAgainCostsNothing(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        hold(driver.player(), Items.DYE.pick(DyeColor.RED), 3);

        useItem(driver);
        assertColours(helper, jeep, "null, null, null, red");
        assertHeld(helper, driver.player(), Items.DYE.pick(DyeColor.RED), 2);

        useItem(driver);
        assertColours(helper, jeep, "null, null, null, red");
        assertHeld(helper, driver.player(), Items.DYE.pick(DyeColor.RED), 2);
        helper.succeed();
    }

    public static void aRiderWhoUsesBreadFromHisSeatStillEatsIt(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        ServerPlayer player = driver.player();
        player.getFoodData().setFoodLevel(10);
        hold(player, Items.BREAD, 2);

        useItem(driver);
        helper.assertTrue(player.isUsingItem(), "he does not eat");
        helper.runAfterDelay(
                EATEN_TICKS,
                () -> {
                    assertHeld(helper, player, Items.BREAD, 1);
                    helper.assertTrue(
                            player.getFoodData().getFoodLevel() >= 15,
                            "his food is " + player.getFoodData().getFoodLevel());
                    helper.assertValueEqual(jeep.seatOf(player), 0, "seat");
                    assertColours(helper, jeep, "null, null, null, null");
                    helper.succeed();
                });
    }

    public static void aRidersWetSpongeClearsOnlyTheSeats(GameTestHelper helper) {
        VehicleEntity jeep =
                jeepOfASave(
                        helper,
                        Map.of(
                                "dye_color", "red",
                                "glass_dye_color", "white",
                                "number_dye_color", "blue",
                                "seat_dye_color", "lime"));
        assertColours(helper, jeep, "red, white, blue, lime");
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        hold(driver.player(), Items.WET_SPONGE, 1);

        useItem(driver);
        assertColours(helper, jeep, "red, white, blue, null");
        assertHeld(helper, driver.player(), Items.WET_SPONGE, 1);
        helper.succeed();
    }

    /**
     * A wet sponge is a block: without a rule of its own the game would put it on the road. The
     * second click is a button that he holds too long: the seats have no colour any more.
     */
    public static void aRidersWetSpongeOnTheRoadClearsTheSeatsAndIsNotPlaced(
            GameTestHelper helper) {
        VehicleEntity jeep =
                jeepOfASave(helper, Map.of("number_dye_color", "blue", "seat_dye_color", "lime"));
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        hold(driver.player(), Items.WET_SPONGE, 1);

        for (int click = 1; click <= 2; click++) {
            rightClick(helper, driver, ROAD);
            assertColours(helper, jeep, "null, null, blue, null");
            assertHeld(helper, driver.player(), Items.WET_SPONGE, 1);
            helper.assertBlockPresent(Blocks.AIR, ROAD.above());
        }
        helper.succeed();
    }

    /** The block has its turn first, so the seats keep their colour. */
    public static void aRiderWithAWetSpongeStillPullsALever(GameTestHelper helper) {
        VehicleEntity jeep = jeepOfASave(helper, Map.of("seat_dye_color", "lime"));
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        BlockPos lever = ROAD.above();
        helper.setBlock(
                lever,
                Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
        hold(driver.player(), Items.WET_SPONGE, 1);

        rightClick(helper, driver, lever);
        helper.assertBlockProperty(lever, LeverBlock.POWERED, true);
        assertColours(helper, jeep, "null, null, null, lime");
        assertHeld(helper, driver.player(), Items.WET_SPONGE, 1);
        helper.succeed();
    }

    /** The road takes no dye, so the seats do. A dry sponge is a block like every other one. */
    public static void aRidersDyeOnTheRoadColoursTheSeatsAndHisDrySpongeIsPlaced(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);

        hold(driver.player(), Items.DYE.pick(DyeColor.RED), 2);
        rightClick(helper, driver, ROAD);
        assertColours(helper, jeep, "null, null, null, red");
        assertHeld(helper, driver.player(), Items.DYE.pick(DyeColor.RED), 1);

        hold(driver.player(), Items.SPONGE, 2);
        rightClick(helper, driver, ROAD);
        helper.assertBlockPresent(Blocks.SPONGE, ROAD.above());
        assertHeld(helper, driver.player(), Items.SPONGE, 1);
        assertColours(helper, jeep, "null, null, null, red");
        helper.succeed();
    }

    public static void aRiderWhoMayNotBuildCannotDyeTheSeats(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        driver.player().setGameMode(GameType.ADVENTURE);
        hold(driver.player(), Items.DYE.pick(DyeColor.RED), 1);

        useItem(driver);
        assertColours(helper, jeep, "null, null, null, null");
        assertHeld(helper, driver.player(), Items.DYE.pick(DyeColor.RED), 1);
        helper.succeed();
    }

    // ---- The colours beside each other ----

    public static void aBodyDyeAfterANumberColourKeepsTheNumberColour(GameTestHelper helper) {
        VehicleEntity jeep = jeepOfASave(helper, Map.of("number_dye_color", "blue"));
        assertColours(helper, jeep, "null, null, blue, null");

        Player player = playerBeside(helper);
        hold(player, Items.DYE.pick(DyeColor.RED), 1);
        VehicleBuildGameTests.click(player, jeep, VehicleBuildGameTests.BODY_PAINT, 0.0);
        assertColours(helper, jeep, "red, null, blue, null");

        // The two colours that go in together leave the other two alone as well.
        jeep.setDye(jeep.dye().with(MachineDye.Zone.GLASS, DyeColor.WHITE));
        assertColours(helper, jeep, "red, white, blue, null");
        helper.succeed();
    }

    public static void fourColoursHoldTogetherThroughAReload(GameTestHelper helper) {
        VehicleEntity jeep = jeepOfASave(helper, Map.of("number_dye_color", "blue"));
        jeep.setDye(new MachineDye(DyeColor.RED, DyeColor.WHITE));
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        hold(driver.player(), Items.DYE.pick(DyeColor.LIME), 1);
        useItem(driver);
        assertColours(helper, jeep, "red, white, blue, lime");

        CompoundTag saved = VehicleRiderGameTests.save(helper, jeep);
        helper.assertValueEqual(saved.getStringOr("dye_color", ""), "red", "body");
        helper.assertValueEqual(saved.getStringOr("glass_dye_color", ""), "white", "stripes");
        helper.assertValueEqual(saved.getStringOr("number_dye_color", ""), "blue", "number");
        helper.assertValueEqual(saved.getStringOr("seat_dye_color", ""), "lime", "seats");
        jeep.discard();
        assertColours(
                helper,
                VehicleRiderGameTests.load(helper, VehicleKind.JEEP, saved),
                "red, white, blue, lime");
        helper.succeed();
    }

    /** A save from before the number and the seats took a dye has only the first two keys. */
    public static void aSaveWithTwoColoursLoadsWithNoNumberAndNoSeatColour(GameTestHelper helper) {
        VehicleEntity jeep =
                jeepOfASave(helper, Map.of("dye_color", "red", "glass_dye_color", "white"));
        assertColours(helper, jeep, "red, white, null, null");

        CompoundTag saved = VehicleRiderGameTests.save(helper, jeep);
        helper.assertFalse(saved.contains("number_dye_color"), "a number colour is saved");
        helper.assertFalse(saved.contains("seat_dye_color"), "a seat colour is saved");
        helper.succeed();
    }

    /** The colour goes with the item, so plain seats bring none. */
    public static void theSeatsPartComesOffAndGoesOnAgainWithItsColour(GameTestHelper helper) {
        VehicleEntity jeep = jeepOfASave(helper, Map.of("seat_dye_color", "lime"));
        Player player = playerBeside(helper);

        // The save names no parts, so the doors are on, and they come off before the seats.
        VehicleBuildGameTests.takeOff(player, jeep);
        VehicleBuildGameTests.takeOff(player, jeep);
        helper.assertTrue(jeep.hasPart(JEEP_SEATS), "the seats came off before a door");
        VehicleBuildGameTests.takeOff(player, jeep);
        helper.assertFalse(jeep.hasPart(JEEP_SEATS), "the seats are still on");
        assertColours(helper, jeep, "null, null, null, null");

        ItemStack seats = theDropped(helper, VehicleInit.SEATS.get());
        assertItem(helper, seats, DyeColor.LIME, null, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, seats);
        click(player, jeep);
        helper.assertTrue(jeep.hasPart(JEEP_SEATS), "the seats are not on again");
        assertColours(helper, jeep, "null, null, null, lime");

        VehicleBuildGameTests.takeOff(player, jeep);
        hold(player, VehicleInit.SEATS.get(), 1);
        click(player, jeep);
        helper.assertTrue(jeep.hasPart(JEEP_SEATS), "the plain seats are not on");
        assertColours(helper, jeep, "null, null, null, null");
        helper.succeed();
    }

    // ---- The colours on the items of the parts ----

    public static void aPaintedJeepTakenApartByTheWrenchKeepsEachColourOnItsItem(
            GameTestHelper helper) {
        VehicleEntity jeep = paintedJeep(helper);
        takeAllOff(playerBeside(helper), jeep);
        helper.assertTrue(jeep.isRemoved(), "the Jeep still stands");
        assertJeepItems(helper);
        helper.succeed();
    }

    public static void theSameAfterFiveHits(GameTestHelper helper) {
        VehicleEntity jeep = paintedJeep(helper);
        Player player = playerBeside(helper);
        VehicleHitGameTests.hits(helper.startSequence(), 5, () -> player.attack(jeep))
                .thenExecute(() -> {
                    helper.assertTrue(jeep.isRemoved(), "five hits did not break it");
                    assertJeepItems(helper);
                })
                .thenSucceed();
    }

    /** The wheels are new ones: they carry no colour. */
    public static void thePartsBuiltAgainGiveTheSameFourColours(GameTestHelper helper) {
        Player player = playerBeside(helper);
        takeAllOff(player, paintedJeep(helper));
        ItemStack body = theDropped(helper, VehicleInit.JEEP_BODY.get());
        ItemStack seats = theDropped(helper, VehicleInit.SEATS.get());

        player.setPos(helper.absoluteVec(new Vec3(12.5, 1.0, 7.5)));
        VehicleBuildGameTests.look(player, 0.0F, 45.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, body);
        helper.assertTrue(
                VehicleBuildGameTests.useAhead(player).consumesAction(), "the body was not placed");
        VehicleEntity jeep = VehicleBuildGameTests.theOnlyVehicle(helper);
        assertColours(helper, jeep, "red, blue, white, null");

        hold(player, VehicleInit.WHEEL.get(), 4);
        for (int wheel = 0; wheel < 4; wheel++) {
            click(player, jeep);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, seats);
        click(player, jeep);
        helper.assertTrue(jeep.isComplete(), "the Jeep is not complete");
        assertColours(helper, jeep, "red, blue, white, green");
        DyeColor softTop = VehiclePaint.colour(jeep.paint(), VehiclePaint.Zone.SOFT_TOP);
        helper.assertTrue(softTop == DyeColor.PURPLE, "the soft top is " + softTop);
        helper.succeed();
    }

    /** The seats zone has a colour with no seats on, as a command can leave it. */
    public static void plainSeatsOnAVehicleClearTheSeatColour(GameTestHelper helper) {
        VehicleEntity jeep = paintedJeep(helper);
        VehicleBuildGameTests.takeDoorsOff(jeep);
        jeep.removeLastPart();
        helper.assertFalse(jeep.hasPart(JEEP_SEATS), "the seats are still on");
        assertColours(helper, jeep, "red, blue, white, green");

        Player player = playerBeside(helper);
        hold(player, VehicleInit.SEATS.get(), 1);
        click(player, jeep);
        helper.assertTrue(jeep.hasPart(JEEP_SEATS), "the seats are not on");
        assertColours(helper, jeep, "red, blue, white, null");
        helper.succeed();
    }

    /** The wheels come off a painted Jeep. */
    public static void twoPlainWheelsStillStack(GameTestHelper helper) {
        VehicleEntity jeep = paintedJeep(helper);
        VehicleBuildGameTests.takeDoorsOff(jeep);
        jeep.removeLastPart();
        Player player = playerBeside(helper);
        VehicleBuildGameTests.takeOff(player, jeep);
        VehicleBuildGameTests.takeOff(player, jeep);

        List<ItemEntity> wheels = VehicleBuildGameTests.items(helper);
        helper.assertValueEqual(wheels.size(), 2, "wheels on the ground");
        ItemStack first = wheels.getFirst().getItem();
        helper.assertTrue(
                ItemStack.isSameItemSameComponents(first, wheels.getLast().getItem())
                        && ItemStack.isSameItemSameComponents(
                                first, new ItemStack(VehicleInit.WHEEL.get())),
                "two wheels do not stack: " + first.getComponentsPatch());
        helper.succeed();
    }

    /** The camouflage has one colour, and it goes with the chassis: cab and deck are plain. */
    public static void aPaintedTruckKeepsItsColourOnTheChassis(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(
                        helper, VehicleKind.TRUCK, VehicleBuildGameTests.TRUCK_PLACE, 0.0F);
        truck.setDye(new MachineDye(DyeColor.BLUE, null));
        takeAllOff(playerBeside(helper), truck);
        helper.assertTrue(truck.isRemoved(), "the truck still stands");
        ItemStack chassis = theDropped(helper, VehicleInit.TRUCK_CHASSIS.get());
        assertItem(helper, chassis, DyeColor.BLUE, null, 0);
        for (Item plain :
                List.of(
                        VehicleInit.TRUCK_CAB.get(),
                        VehicleInit.TRUCK_DECK.get(),
                        VehicleInit.SEATS.get())) {
            assertItem(helper, theDropped(helper, plain), null, null, 0);
        }
        helper.succeed();
    }

    public static void aCustomNameStaysOnTheBodyItem(GameTestHelper helper) {
        VehicleEntity jeep = paintedJeep(helper);
        Component name = Component.literal("Betty");
        jeep.setCustomName(name);
        takeAllOff(playerBeside(helper), jeep);
        ItemStack body = theDropped(helper, VehicleInit.JEEP_BODY.get());
        helper.assertValueEqual(body.get(DataComponents.CUSTOM_NAME), name, "the name");
        assertItem(helper, body, DyeColor.RED, DyeColor.BLUE, PAINT_OF_THE_BODY);
        helper.succeed();
    }

    // ---- The wheels, the soft top and the doors ----

    /** Every place takes a dye of its own by a click. A place that a model lacks never does. */
    public static void everyZoneOfTheTableShowsTogetherAndSurvivesAReload(GameTestHelper helper) {
        for (int variation = 1; variation <= VehicleSpec.JEEP.variationCount(); variation++) {
            VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
            jeep.setVariation(variation);
            jeep.placeSections();
            int paint = dye(helper, jeep, new Vec3(1.56, 2.6, 1.0), new Vec3(1.56, 0.95, 1.70), 0);
            paint = dye(helper, jeep, new Vec3(0.76, 3.05, 0.0), new Vec3(0.76, 1.05, 0.9), paint);
            paint = dye(helper, jeep, new Vec3(0.76, 3.05, 0.0), new Vec3(0.76, 1.05, 1.33), paint);
            paint = dye(helper, jeep, new Vec3(1.69, 3.05, 0.0), new Vec3(1.69, 1.31, 0.7), paint);
            paint = dye(helper, jeep, new Vec3(-0.85, 3.05, 0.0), new Vec3(-0.5, 1.05, 1.2), paint);
            // Over the door: the backrest, or the canvas before it.
            Vec3 over = new Vec3(-0.85, 0.92, 1.75);
            paint = dye(helper, jeep, new Vec3(-0.85, 3.05, 0.0), over, paint);
            if (variation == SOFT_TOP) {
                paint = VehiclePaint.with(paint, VehiclePaint.Zone.SEATS, DyeColor.LIME);
                jeep.setPaint(paint);
            }
            assertZones(helper, jeep, variation == SOFT_TOP ? 7 : 6);
            assertReload(helper, jeep);
        }

        VehicleEntity truck =
                VehicleTestRig.built(
                        helper, VehicleKind.TRUCK, VehicleBuildGameTests.TRUCK_PLACE, 0.0F);
        int paint = dye(helper, truck, new Vec3(0.0, 3.9, 0.0), new Vec3(0.4, 1.8, 1.4), 0);
        paint = dye(helper, truck, new Vec3(0.3, 3.9, 0.0), new Vec3(0.4, 1.6, 2.4), paint);
        truck.setPaint(VehiclePaint.with(paint, VehiclePaint.Zone.SEATS, DyeColor.LIME));
        assertZones(helper, truck, 3);
        assertReload(helper, truck);
        helper.succeed();
    }

    /** Uses the next dye on a place, and checks that it has given one more zone its colour. */
    private static int dye(
            GameTestHelper helper, VehicleEntity vehicle, Vec3 feet, Vec3 aimed, int before) {
        DyeColor next = DyeColor.byId(coloured(before) + 1);
        Player player = DyeAimGameTests.aim(helper, vehicle, feet, aimed);
        DyeAimGameTests.click(helper, player, vehicle, Items.DYE.pick(next));
        int after = vehicle.paint();
        helper.assertValueEqual(
                coloured(after), coloured(before) + 1, "coloured zones after " + aimed);
        return after;
    }

    private static int coloured(int paint) {
        int coloured = 0;
        for (VehiclePaint.Zone zone : VehiclePaint.Zone.values()) {
            coloured += VehiclePaint.colour(paint, zone) == null ? 0 : 1;
        }
        return coloured;
    }

    private static void assertZones(GameTestHelper helper, VehicleEntity vehicle, int expected) {
        helper.assertValueEqual(
                coloured(vehicle.paint()),
                expected,
                "coloured zones of " + vehicle.kind() + " " + vehicle.variation());
    }

    /** Saves a vehicle, takes it away and loads it: it must have the same colours. */
    private static void assertReload(GameTestHelper helper, VehicleEntity vehicle) {
        CompoundTag saved = VehicleRiderGameTests.save(helper, vehicle);
        vehicle.discard();
        VehicleEntity loaded = VehicleRiderGameTests.load(helper, vehicle.kind(), saved);
        helper.assertValueEqual(loaded.paint(), vehicle.paint(), "the colours after a reload");
        loaded.discard();
    }

    public static void aDyeOnATruckWheelColoursTheBody(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(
                        helper, VehicleKind.TRUCK, VehicleBuildGameTests.TRUCK_PLACE, 0.0F);
        Player player =
                DyeAimGameTests.aim(
                        helper, truck, new Vec3(-0.5, 3.5, 0.0), new Vec3(-0.5, 1.65, 0.9));
        DyeAimGameTests.click(helper, player, truck, Items.DYE.pick(DyeColor.RED));
        DyeAimGameTests.assertOnly(helper, truck, VehiclePaint.Zone.BODY, DyeColor.RED);
        helper.succeed();
    }

    public static void aWetSpongeOnAWheelClearsTheWheelsOnly(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        int paint = 0;
        for (VehiclePaint.Zone zone : VehiclePaint.Zone.values()) {
            paint = VehiclePaint.with(paint, zone, DyeColor.RED);
        }
        jeep.setPaint(paint);
        Player player =
                DyeAimGameTests.aim(
                        helper, jeep, new Vec3(1.69, 3.05, 0.0), new Vec3(1.69, 1.31, 0.7));
        DyeAimGameTests.click(helper, player, jeep, Items.WET_SPONGE);
        int others = VehiclePaint.with(paint, VehiclePaint.Zone.WHEELS, null);
        helper.assertValueEqual(jeep.paint(), others, "the colours");
        assertHeld(helper, player, Items.WET_SPONGE, 1);
        helper.succeed();
    }

    /** All four carry the colour, and the last one takes it off the Jeep. */
    public static void aRedWheelTakenOffIsARedWheelItem(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        jeep.setPaint(VehiclePaint.with(0, VehiclePaint.Zone.WHEELS, DyeColor.RED));
        VehicleBuildGameTests.takeDoorsOff(jeep);
        jeep.removeLastPart();
        Player player = playerBeside(helper);
        for (int wheel = 3; wheel >= 0; wheel--) {
            DyeAimGameTests.assertOnly(helper, jeep, VehiclePaint.Zone.WHEELS, DyeColor.RED);
            VehicleBuildGameTests.takeOff(player, jeep);
        }
        helper.assertValueEqual(jeep.paint(), 0, "the colours with no wheel on");
        VehicleBuildGameTests.assertDropped(helper, VehicleInit.WHEEL.get(), 4);
        for (ItemEntity wheel : VehicleBuildGameTests.items(helper)) {
            assertItem(helper, wheel.getItem(), DyeColor.RED, null, 0);
        }
        helper.succeed();
    }

    /** The first wheel and the first door set the colour; a later one takes it on. */
    public static void aLaterWheelOrDoorTakesTheColourOfTheFirstOne(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        while (jeep.lastPart() != VehicleSpec.BODY) {
            jeep.removeLastPart();
        }
        Player player = playerBeside(helper);
        for (DyeColor colour : new DyeColor[] {DyeColor.RED, DyeColor.BLUE, null, DyeColor.LIME}) {
            putOn(player, jeep, VehicleInit.WHEEL.get(), colour);
            DyeAimGameTests.assertOnly(helper, jeep, VehiclePaint.Zone.WHEELS, DyeColor.RED);
        }
        putOn(player, jeep, VehicleInit.SEATS.get(), null);
        jeep.setPaint(0);
        putOn(player, jeep, VehicleInit.JEEP_DOOR.get(), DyeColor.BLUE);
        DyeAimGameTests.assertOnly(helper, jeep, VehiclePaint.Zone.DOORS, DyeColor.BLUE);
        putOn(player, jeep, VehicleInit.JEEP_DOOR.get(), DyeColor.LIME);
        helper.assertTrue(
                jeep.parts() == jeep.spec().allParts(), "a part is missing: " + jeep.parts());
        DyeAimGameTests.assertOnly(helper, jeep, VehiclePaint.Zone.DOORS, DyeColor.BLUE);
        helper.succeed();
    }

    /** Puts a part on with a colour of its own, or a plain one. */
    private static void putOn(
            Player player, VehicleEntity vehicle, Item part, @Nullable DyeColor colour) {
        ItemStack stack = new ItemStack(part);
        stack.set(DataComponentInit.BODY_DYE.get(), colour);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        click(player, vehicle);
    }

    // ---- Players and vehicles ----

    /** A survival player with no client, who stands 6 blocks beside a Jeep in the middle. */
    private static Player playerBeside(GameTestHelper helper) {
        return VehicleBuildGameTests.player(helper, VehicleBuildGameTests.BESIDE);
    }

    private static void hold(Player player, Item item, int count) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, count));
    }

    /** Uses the item in his hand on nothing, as his client tells it to the server. */
    private static void useItem(VehicleTestRig.Connected rider) {
        ServerPlayer player = rider.player();
        player.connection.handleUseItem(
                new ServerboundUseItemPacket(
                        InteractionHand.MAIN_HAND, 0, player.getYRot(), player.getXRot()));
    }

    /**
     * Uses the item in his hand on the top of a block, in the order of vanilla's {@code
     * Minecraft.startUseItem}: first on the block, and on nothing only when that click has done
     * nothing.
     */
    private static void rightClick(
            GameTestHelper helper, VehicleTestRig.Connected rider, BlockPos relative) {
        ServerPlayer player = rider.player();
        BlockPos block = helper.absolutePos(relative);
        InteractionResult onBlock =
                player.gameMode.useItemOn(
                        player,
                        player.level(),
                        player.getMainHandItem(),
                        InteractionHand.MAIN_HAND,
                        new BlockHitResult(
                                Vec3.upFromBottomCenterOf(block, 1.0), Direction.UP, block, false));
        if (!(onBlock instanceof InteractionResult.Success)
                && !(onBlock instanceof InteractionResult.Fail)) {
            useItem(rider);
        }
    }

    /** Clicks the middle of a vehicle from outside, one block above the ground. */
    private static void click(Player player, VehicleEntity vehicle) {
        player.interactOn(vehicle, InteractionHand.MAIN_HAND, new Vec3(0.0, 1.0, 0.0));
    }

    /**
     * Puts a finished Jeep into the middle that comes out of a save with these colours.
     *
     * @param helper the test
     * @param colours the name of a dye for each save key; a key that is not here is not in the save
     */
    private static VehicleEntity jeepOfASave(GameTestHelper helper, Map<String, String> colours) {
        VehicleEntity plain = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        CompoundTag saved = VehicleRiderGameTests.save(helper, plain);
        plain.discard();
        colours.forEach(saved::putString);
        return VehicleRiderGameTests.load(helper, VehicleKind.JEEP, saved);
    }

    /**
     * A finished Jeep with a red body, blue stripes, a white number, green seats and a purple soft
     * top. Another roof is on, and it keeps that colour.
     */
    private static VehicleEntity paintedJeep(GameTestHelper helper) {
        return jeepOfASave(
                helper,
                Map.of(
                        "dye_color", "red",
                        "glass_dye_color", "blue",
                        "number_dye_color", "white",
                        "seat_dye_color", "green",
                        "soft_top_dye_color", "purple"));
    }

    /** Takes every part off with the Wrench, the body last. */
    private static void takeAllOff(Player player, VehicleEntity vehicle) {
        for (int part = 0; part < vehicle.spec().partCount(); part++) {
            VehicleBuildGameTests.takeOff(player, vehicle);
        }
    }

    /** Returns a copy of the first stack of an item on the ground. */
    private static ItemStack theDropped(GameTestHelper helper, Item item) {
        for (ItemEntity entity : VehicleBuildGameTests.items(helper)) {
            if (entity.getItem().is(item)) {
                return entity.getItem().copy();
            }
        }
        throw helper.assertionException("no " + item + " on the ground");
    }

    // ---- Checks ----

    /** Checks the items of {@link #paintedJeep}: each colour on its own part, the others plain. */
    private static void assertJeepItems(GameTestHelper helper) {
        ItemStack body = theDropped(helper, VehicleInit.JEEP_BODY.get());
        assertItem(helper, body, DyeColor.RED, DyeColor.BLUE, PAINT_OF_THE_BODY);
        assertItem(helper, theDropped(helper, VehicleInit.SEATS.get()), DyeColor.GREEN, null, 0);
        assertItem(helper, theDropped(helper, VehicleInit.WHEEL.get()), null, null, 0);
        assertItem(helper, theDropped(helper, VehicleInit.JEEP_DOOR.get()), null, null, 0);
        VehicleBuildGameTests.assertDropped(helper, VehicleInit.WHEEL.get(), 4);
        helper.assertValueEqual(
                VehicleBuildGameTests.allDropped(helper),
                VehicleSpec.JEEP.partCount(),
                "items on the ground");
    }

    /**
     * Checks the colours that a part carries.
     *
     * @param shown the colour that the item shows, or null for none
     * @param stripes the colour of the stripes, or null
     * @param others the colours of the number and the soft top in one number, or 0
     */
    private static void assertItem(
            GameTestHelper helper,
            ItemStack stack,
            @Nullable DyeColor shown,
            @Nullable DyeColor stripes,
            int others) {
        ItemStack expected = new ItemStack(stack.getItem());
        expected.set(DataComponentInit.BODY_DYE.get(), shown);
        expected.set(DataComponentInit.GLASS_DYE.get(), stripes);
        if (others != 0) {
            expected.set(DataComponentInit.VEHICLE_PAINT.get(), others);
        }
        expected.set(DataComponents.CUSTOM_NAME, stack.get(DataComponents.CUSTOM_NAME));
        helper.assertTrue(
                ItemStack.isSameItemSameComponents(stack, expected),
                stack
                        + " has "
                        + stack.getComponentsPatch()
                        + ", not "
                        + expected.getComponentsPatch());
    }

    /**
     * Fails for a vehicle with other colours.
     *
     * @param helper the test
     * @param vehicle the vehicle
     * @param expected the dyes of the body, the stripes, the number and the seats; null = none
     */
    private static void assertColours(
            GameTestHelper helper, VehicleEntity vehicle, String expected) {
        int paint = vehicle.paint();
        String colours =
                VehiclePaint.colour(paint, VehiclePaint.Zone.BODY)
                        + ", "
                        + VehiclePaint.colour(paint, VehiclePaint.Zone.STRIPES)
                        + ", "
                        + VehiclePaint.colour(paint, VehiclePaint.Zone.NUMBER)
                        + ", "
                        + VehiclePaint.colour(paint, VehiclePaint.Zone.SEATS);
        helper.assertValueEqual(colours, expected, "body, stripes, number, seats");
        helper.assertValueEqual(
                vehicle.dye(),
                new MachineDye(
                        VehiclePaint.colour(paint, VehiclePaint.Zone.BODY),
                        VehiclePaint.colour(paint, VehiclePaint.Zone.STRIPES)),
                "the dye of the body and the stripes");
    }

    private static void assertHeld(GameTestHelper helper, Player player, Item item, int count) {
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(
                held.is(item) && held.getCount() == count,
                "he holds " + held + ", not " + count + " " + item);
    }
}
