package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

/**
 * The GameTests of the four colours of a vehicle and of a dye that a rider uses from his seat
 * (F4.3). A rider here has a real packet listener, and his click is the packet that a client sends
 * when nothing under the crosshair has taken it.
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

        // He clicks the middle of the Jeep from the side, so he aims at its door.
        Player player = playerBeside(helper);
        hold(player, Items.DYE.pick(DyeColor.RED), 1);
        click(player, jeep);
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

    public static void theSeatsPartComesOffAndGoesOnAgainWithItsColour(GameTestHelper helper) {
        VehicleEntity jeep = jeepOfASave(helper, Map.of("seat_dye_color", "lime"));
        Player player = playerBeside(helper);

        // The save names no parts, so the doors are on, and they come off before the seats.
        VehicleBuildGameTests.takeOff(player, jeep);
        VehicleBuildGameTests.takeOff(player, jeep);
        helper.assertTrue(jeep.hasPart(JEEP_SEATS), "the seats came off before a door");
        VehicleBuildGameTests.takeOff(player, jeep);
        helper.assertFalse(jeep.hasPart(JEEP_SEATS), "the seats are still on");
        assertColours(helper, jeep, "null, null, null, lime");

        hold(player, VehicleInit.SEATS.get(), 1);
        click(player, jeep);
        helper.assertTrue(jeep.hasPart(JEEP_SEATS), "the seats are not on again");
        assertColours(helper, jeep, "null, null, null, lime");
        helper.succeed();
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

    // ---- Checks ----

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
