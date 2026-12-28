package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The GameTests of a dye click from outside (D1183, D1190, F1.15 V17): the number, the stripes, the
 * seats, the doors, the wheels and the soft top take a dye of their own when the player aims at
 * them.
 *
 * <p>Each click goes the way of a real one: the player stands at a place and looks at a point, his
 * crosshair finds a section of the vehicle, and that section gets the click. Where it finds none,
 * his client sends the use of the item alone. A place is given in the frame of the vehicle:
 * forward, left and up, in blocks.
 */
public final class DyeAimGameTests {
    /** The Jeep stands at a slant, so each test also turns the look ray with it. */
    private static final float YAW = 30.0F;

    private static final int ROLL_BAR = 1;
    private static final int SOFT_TOP = 2;
    private static final int OPEN = 3;

    /** The middle of the number on the left side, the left door, and the lettering on the hood. */
    private static final Vec3 LEFT_NUMBER = new Vec3(0.76, 1.05, 1.33);

    private static final Vec3 LEFT_DOOR = new Vec3(-0.50, 1.05, 1.20);
    private static final Vec3 RIGHT_DOOR = new Vec3(-0.50, -1.05, 1.20);
    private static final Vec3 HOOD_NUMBER = new Vec3(1.56, 0.0, 1.70);

    /** The stripe paint under the number, the hub of a wheel, and the canvas over the rear seat. */
    private static final Vec3 LEFT_STRIPE = new Vec3(0.76, 1.05, 0.90);

    private static final Vec3 RIGHT_STRIPE = new Vec3(0.76, -1.05, 0.90);
    private static final Vec3 LEFT_WHEEL = new Vec3(1.69, 1.31, 0.70);
    private static final Vec3 LEFT_CANVAS = new Vec3(-1.80, 1.05, 2.0);

    /** The upper half of the driver's backrest, which stands over the door. */
    private static final Vec3 BACKREST = new Vec3(-0.85, 0.92, 1.75);

    /** Farther up on it, over the sections of the open Jeep, which end at 1.75. */
    private static final Vec3 TOP_OF_THE_BACKREST = new Vec3(-0.95, 0.92, 1.98);

    /** On the ground, two blocks to the left of the body. */
    private static final Vec3 BESIDE_THE_NUMBER = new Vec3(0.76, 3.05, 0.0);

    private static final Vec3 BESIDE_THE_DOOR = new Vec3(-0.85, 3.05, 0.0);
    private static final Vec3 BESIDE_THE_BACKREST = new Vec3(-0.95, 3.05, 0.0);
    private static final Vec3 BESIDE_THE_WHEEL = new Vec3(1.69, 3.05, 0.0);
    private static final Vec3 BESIDE_THE_CANVAS = new Vec3(-1.80, 2.6, 0.0);

    private DyeAimGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The number ----

    public static void aDyeAimedAtTheTwentyOneColoursOnlyTheNumber(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, ROLL_BAR);
        for (int variation = ROLL_BAR; variation <= OPEN; variation++) {
            change(jeep, variation);
            Player player = aim(helper, jeep, BESIDE_THE_NUMBER, LEFT_NUMBER);
            click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
            assertColours(helper, jeep, null, null, DyeColor.RED, null);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the dye was not used up");

            player = aim(helper, jeep, new Vec3(0.76, -3.05, 0.0), new Vec3(0.76, -1.05, 1.33));
            click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
            assertColours(helper, jeep, null, null, DyeColor.BLUE, null);
        }
        helper.succeed();
    }

    /** From the ground nobody sees the top of the hood: this player stands one block higher. */
    public static void aDyeAimedAtTheHoodNumberFromAboveColoursOnlyTheNumber(
            GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        Player player = aim(helper, jeep, new Vec3(1.56, 2.6, 1.0), HOOD_NUMBER);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.LIME));
        assertColours(helper, jeep, null, null, DyeColor.LIME, null);
        helper.succeed();
    }

    public static void aDyeOnTheRightSideNeverColoursTheNumberThroughTheCar(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        // He looks through the car at the number of the left side, and along the side at the hood.
        // The right door is before both.
        Player player = aim(helper, jeep, new Vec3(-1.8, -2.8, 0.0), LEFT_NUMBER);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertOnly(helper, jeep, VehiclePaint.Zone.DOORS, DyeColor.RED);
        player = aim(helper, jeep, new Vec3(-1.8, -2.8, 0.0), new Vec3(0.04, -1.05, 1.50));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertOnly(helper, jeep, VehiclePaint.Zone.DOORS, DyeColor.BLUE);
        helper.succeed();
    }

    public static void sneakAndADyeOnTheNumberStillColoursTheStripes(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        Player player = aim(helper, jeep, BESIDE_THE_NUMBER, LEFT_NUMBER);
        player.setShiftKeyDown(true);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertColours(helper, jeep, null, DyeColor.RED, null, null);
        helper.succeed();
    }

    /**
     * The front wheels stand one block higher than the rear ones, so the Jeep points up by 17
     * degrees. On a level Jeep the place of this click is the door.
     */
    public static void onAStepTheNumberIsFoundOnTheTiltedBody(GameTestHelper helper) {
        BlockPos.betweenClosed(9, 1, 13, 15, 1, 17)
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 2, 12), 0.0F);
        Player player = aim(helper, jeep, new Vec3(0.33, 3.05, -1.0), new Vec3(0.33, 1.05, 1.0));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertColours(helper, jeep, null, null, DyeColor.RED, null);
        helper.succeed();
    }

    // ---- The stripes, the doors, the wheels and the soft top ----

    /** From the left, from the right, and before the windscreen from a block beside the hood. */
    public static void aDyeOnTheStripeColoursTheStripesWithNoSneak(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, ROLL_BAR);
        for (int variation = ROLL_BAR; variation <= OPEN; variation++) {
            change(jeep, variation);
            Player player = aim(helper, jeep, BESIDE_THE_NUMBER, LEFT_STRIPE);
            click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
            assertOnly(helper, jeep, VehiclePaint.Zone.STRIPES, DyeColor.RED);

            player = aim(helper, jeep, new Vec3(0.76, -3.05, 0.0), RIGHT_STRIPE);
            click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
            assertOnly(helper, jeep, VehiclePaint.Zone.STRIPES, DyeColor.BLUE);

            player = aim(helper, jeep, new Vec3(0.7, 2.6, 1.0), new Vec3(0.7, 0.6, 1.786));
            click(helper, player, jeep, Items.DYE.pick(DyeColor.LIME));
            assertOnly(helper, jeep, VehiclePaint.Zone.STRIPES, DyeColor.LIME);
        }
        helper.succeed();
    }

    public static void aDyeOnTheDoorColoursTheDoors(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, ROLL_BAR);
        for (int variation = ROLL_BAR; variation <= OPEN; variation++) {
            change(jeep, variation);
            Player player = aim(helper, jeep, BESIDE_THE_DOOR, LEFT_DOOR);
            click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
            assertOnly(helper, jeep, VehiclePaint.Zone.DOORS, DyeColor.RED);

            player = aim(helper, jeep, new Vec3(-0.85, -3.05, 0.0), RIGHT_DOOR);
            click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
            assertOnly(helper, jeep, VehiclePaint.Zone.DOORS, DyeColor.BLUE);
        }
        helper.succeed();
    }

    /** On the hood beside the lettering, and on the side behind the door and its stripe. */
    public static void aDyeOnTheHoodOrTheTailColoursTheBody(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        Player player = aim(helper, jeep, new Vec3(1.56, 2.6, 1.0), new Vec3(1.56, 0.95, 1.70));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.LIME));
        assertOnly(helper, jeep, VehiclePaint.Zone.BODY, DyeColor.LIME);
        player = aim(helper, jeep, new Vec3(-2.45, 3.05, 0.0), new Vec3(-2.45, 1.03, 1.40));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertOnly(helper, jeep, VehiclePaint.Zone.BODY, DyeColor.BLUE);
        helper.succeed();
    }

    /** On the front left wheel and on the rear right one: all four share one colour. */
    public static void aDyeOnAWheelColoursTheWheels(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, ROLL_BAR);
        for (int variation = ROLL_BAR; variation <= OPEN; variation++) {
            change(jeep, variation);
            Player player = aim(helper, jeep, BESIDE_THE_WHEEL, LEFT_WHEEL);
            click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
            assertOnly(helper, jeep, VehiclePaint.Zone.WHEELS, DyeColor.RED);

            player = aim(helper, jeep, new Vec3(-1.69, -3.05, 0.0), new Vec3(-1.69, -1.31, 0.70));
            click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
            assertOnly(helper, jeep, VehiclePaint.Zone.WHEELS, DyeColor.BLUE);
        }
        helper.succeed();
    }

    /** On its side, and on the roof from two blocks higher. */
    public static void aDyeOnTheCanvasColoursTheSoftTop(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, SOFT_TOP);
        Player player = aim(helper, jeep, BESIDE_THE_CANVAS, LEFT_CANVAS);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertOnly(helper, jeep, VehiclePaint.Zone.SOFT_TOP, DyeColor.RED);

        player = aim(helper, jeep, new Vec3(-1.1, 2.6, 2.0), new Vec3(-1.1, 0.5, 2.65));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertOnly(helper, jeep, VehiclePaint.Zone.SOFT_TOP, DyeColor.BLUE);
        helper.succeed();
    }

    /** Wherever the click lands: on a door, a wheel, the canvas and the hood. */
    public static void sneakIsStillTheStripes(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, SOFT_TOP);
        List<Player> players =
                List.of(
                        aim(helper, jeep, BESIDE_THE_DOOR, LEFT_DOOR),
                        aim(helper, jeep, BESIDE_THE_WHEEL, LEFT_WHEEL),
                        aim(helper, jeep, BESIDE_THE_CANVAS, LEFT_CANVAS),
                        aim(helper, jeep, new Vec3(1.56, 2.6, 1.0), HOOD_NUMBER));
        for (Player player : players) {
            jeep.setPaint(0);
            player.setShiftKeyDown(true);
            click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
            assertOnly(helper, jeep, VehiclePaint.Zone.STRIPES, DyeColor.RED);
        }
        helper.succeed();
    }

    // ---- The seats ----

    /**
     * Also under the soft top and in the truck: through the opening he sees the seat, and with the
     * door on he sees the door.
     */
    public static void aDyeThroughTheOpeningOfADoorThatIsOffColoursTheSeats(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, ROLL_BAR);
        VehicleBuildGameTests.takeDoorsOff(jeep);
        for (int variation = ROLL_BAR; variation <= OPEN; variation++) {
            change(jeep, variation);
            jeep.setPaint(0);
            Player player =
                    aim(helper, jeep, new Vec3(-0.4, 3.05, 0.0), new Vec3(-0.5, 0.57, 1.05));
            click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
            assertOnly(helper, jeep, VehiclePaint.Zone.SEATS, DyeColor.RED);
        }
        jeep.discard();

        VehicleEntity truck =
                VehicleTestRig.built(
                        helper, VehicleKind.TRUCK, VehicleBuildGameTests.TRUCK_PLACE, 0.0F);
        Player player = aim(helper, truck, new Vec3(1.0, 2.6, 0.0), new Vec3(-0.4, 0.7, 2.7));
        click(helper, player, truck, Items.DYE.pick(DyeColor.BLUE));
        assertOnly(helper, truck, VehiclePaint.Zone.DOORS, DyeColor.BLUE);
        VehicleBuildGameTests.takeDoorsOff(truck);
        truck.setPaint(0);
        click(helper, player, truck, Items.DYE.pick(DyeColor.LIME));
        assertOnly(helper, truck, VehiclePaint.Zone.SEATS, DyeColor.LIME);
        helper.succeed();
    }

    public static void aDyeAimedOverTheDoorAtABackrestColoursOnlyTheSeats(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, ROLL_BAR);
        Player player = aim(helper, jeep, BESIDE_THE_DOOR, BACKREST);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertColours(helper, jeep, null, null, null, DyeColor.RED);

        change(jeep, OPEN);
        player = aim(helper, jeep, new Vec3(-0.85, -3.05, 0.0), new Vec3(-0.85, -0.92, 1.75));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertColours(helper, jeep, null, null, null, DyeColor.BLUE);
        helper.succeed();
    }

    public static void aDyeAtASoftTopJeepFromOutsideNeverColoursTheSeats(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, SOFT_TOP);
        Player player = aim(helper, jeep, BESIDE_THE_DOOR, BACKREST);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertOnly(helper, jeep, VehiclePaint.Zone.SOFT_TOP, DyeColor.RED);

        // Through the window over the door, from a block beside the hood.
        player = aim(helper, jeep, new Vec3(1.6, 2.6, 1.0), new Vec3(-0.85, 0.57, 2.0));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertOnly(helper, jeep, VehiclePaint.Zone.SOFT_TOP, DyeColor.BLUE);

        // Through the windscreen, from a block before the nose.
        jeep.setPaint(0);
        player = aim(helper, jeep, new Vec3(2.9, 0.3, 1.0), new Vec3(-0.65, 0.3, 2.0));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.LIME));
        assertOnly(helper, jeep, VehiclePaint.Zone.BODY, DyeColor.LIME);
        helper.succeed();
    }

    /**
     * No section is under his crosshair there, so his client sends no click on the Jeep. A block
     * hangs behind the backrest: the game would put the wet sponge on it.
     */
    public static void aDyeOrASpongeAtTheTopOfABackrestIsForTheSeats(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, ROLL_BAR);
        ServerPlayer player = lookingAtTheTopOfTheBackrest(helper, jeep);
        helper.assertTrue(underCrosshair(player) == null, "his crosshair finds a section");
        useItem(player, Items.DYE.pick(DyeColor.RED));
        assertColours(helper, jeep, null, null, null, DyeColor.RED);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the dye was not used up");

        change(jeep, OPEN);
        useItem(player, Items.DYE.pick(DyeColor.BLUE));
        assertColours(helper, jeep, null, null, null, DyeColor.BLUE);
        player.setShiftKeyDown(true);
        useItem(player, Items.DYE.pick(DyeColor.WHITE));
        player.setShiftKeyDown(false);
        assertColours(helper, jeep, null, DyeColor.WHITE, null, DyeColor.BLUE);

        // Twice as far from his eye as the backrest.
        Vec3 behind = inLevel(jeep, new Vec3(-0.95, -1.21, 2.34));
        BlockPos block = BlockPos.containing(behind);
        helper.getLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WET_SPONGE));
        InteractionResult onBlock =
                player.gameMode.useItemOn(
                        player,
                        helper.getLevel(),
                        player.getMainHandItem(),
                        InteractionHand.MAIN_HAND,
                        new BlockHitResult(behind, Direction.EAST, block, false));
        helper.assertFalse(onBlock.consumesAction(), "the click ends at the block");
        helper.assertTrue(player.getMainHandItem().is(Items.WET_SPONGE), "the sponge is placed");
        useItem(player, Items.WET_SPONGE);
        assertColours(helper, jeep, null, DyeColor.WHITE, null, null);
        helper.succeed();
    }

    /** The same reach and the same blocks count as for a click on a section. */
    public static void theTopOfABackrestIsNotReachedUnderTheSoftTopOrBehindABlock(
            GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, SOFT_TOP);
        ServerPlayer player = lookingAtTheTopOfTheBackrest(helper, jeep);
        Item dye = Items.DYE.pick(DyeColor.RED);
        useItem(player, dye);
        assertColours(helper, jeep, null, null, null, null);

        change(jeep, OPEN);
        BlockPos between = BlockPos.containing(inLevel(jeep, new Vec3(-0.95, 1.60, 1.865)));
        helper.getLevel().setBlockAndUpdate(between, Blocks.STONE.defaultBlockState());
        useItem(player, dye);
        assertColours(helper, jeep, null, null, null, null);
        helper.getLevel().setBlockAndUpdate(between, Blocks.AIR.defaultBlockState());

        // From here the backrest is 3.7 blocks away, and he reaches 3.
        player.setPos(inLevel(jeep, new Vec3(-0.95, 4.60, 0.0)));
        look(player, jeep, TOP_OF_THE_BACKREST);
        useItem(player, dye);
        assertColours(helper, jeep, null, null, null, null);

        player.setPos(inLevel(jeep, BESIDE_THE_BACKREST));
        look(player, jeep, TOP_OF_THE_BACKREST);
        useItem(player, dye);
        assertColours(helper, jeep, null, null, null, DyeColor.RED);
        helper.succeed();
    }

    /** At the cab under the door, at the deck and at the tail; and at each door. */
    public static void aDyeOnATruckColoursItsDoorsOrItsCamouflage(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(
                        helper, VehicleKind.TRUCK, VehicleBuildGameTests.TRUCK_PLACE, 0.0F);
        Vec3 besideTheCab = new Vec3(0.0, 3.9, 0.0);
        assertCamouflage(helper, truck, besideTheCab, new Vec3(0.4, 1.8, 1.4), DyeColor.BLUE);
        assertCamouflage(
                helper, truck, new Vec3(-5.0, -3.9, 0.0), new Vec3(-5.0, -1.8, 1.5), DyeColor.LIME);
        assertCamouflage(
                helper,
                truck,
                new Vec3(-11.8, 0.5, 0.0),
                new Vec3(-10.0, 0.5, 1.5),
                DyeColor.WHITE);

        truck.setPaint(0);
        Player player = aim(helper, truck, besideTheCab, new Vec3(0.0, 0.69, 2.3));
        click(helper, player, truck, Items.DYE.pick(DyeColor.RED));
        assertOnly(helper, truck, VehiclePaint.Zone.DOORS, DyeColor.RED);
        player = aim(helper, truck, new Vec3(0.3, -3.9, 0.0), new Vec3(0.4, -1.6, 2.4));
        click(helper, player, truck, Items.DYE.pick(DyeColor.BLUE));
        assertOnly(helper, truck, VehiclePaint.Zone.DOORS, DyeColor.BLUE);
        helper.succeed();
    }

    private static void assertCamouflage(
            GameTestHelper helper, VehicleEntity truck, Vec3 feet, Vec3 aimed, DyeColor colour) {
        Player player = aim(helper, truck, feet, aimed);
        click(helper, player, truck, Items.DYE.pick(colour));
        assertOnly(helper, truck, VehiclePaint.Zone.BODY, colour);
    }

    // ---- The turn that comes after the click ----

    /**
     * He turns and clicks in the same tick. His client sends the click first, so the server still
     * has the view of the tick before.
     */
    public static void aClickBeforeTheTurnReachesTheServerColoursWhatIsClicked(
            GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        Player player = aim(helper, jeep, BESIDE_THE_NUMBER, LEFT_NUMBER);
        EntityHitResult onTheNumber = underCrosshair(player);
        look(player, jeep, LEFT_DOOR);
        EntityHitResult onTheDoor = underCrosshair(player);

        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED), onTheNumber);
        assertColours(helper, jeep, null, null, DyeColor.RED, null);

        look(player, jeep, LEFT_NUMBER);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE), onTheDoor);
        int both = VehiclePaint.with(0, VehiclePaint.Zone.NUMBER, DyeColor.RED);
        both = VehiclePaint.with(both, VehiclePaint.Zone.DOORS, DyeColor.BLUE);
        helper.assertValueEqual(jeep.paint(), both, "the colours");
        click(helper, player, jeep, Items.WET_SPONGE, onTheDoor);
        assertColours(helper, jeep, null, null, DyeColor.RED, null);
        helper.succeed();
    }

    // ---- The sponge ----

    public static void aWetSpongeAimedAtTheNumberClearsOnlyTheNumber(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        jeep.setPaint(VehiclePaint.with(0, VehiclePaint.Zone.BODY, DyeColor.RED));
        Player player = aim(helper, jeep, BESIDE_THE_DOOR, LEFT_DOOR);
        player.setShiftKeyDown(true);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.WHITE));
        player.setShiftKeyDown(false);
        look(player, jeep, BACKREST);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.LIME));
        player = aim(helper, jeep, BESIDE_THE_NUMBER, LEFT_NUMBER);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertColours(helper, jeep, DyeColor.RED, DyeColor.WHITE, DyeColor.BLUE, DyeColor.LIME);

        click(helper, player, jeep, Items.WET_SPONGE);
        assertColours(helper, jeep, DyeColor.RED, DyeColor.WHITE, null, DyeColor.LIME);
        helper.assertTrue(player.getMainHandItem().is(Items.WET_SPONGE), "the sponge is gone");
        helper.succeed();
    }

    // ---- Helpers ----

    private static VehicleEntity jeep(GameTestHelper helper, int variation) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, VehicleBuildGameTests.MIDDLE, YAW);
        change(jeep, variation);
        return jeep;
    }

    private static void change(VehicleEntity jeep, int variation) {
        jeep.setVariation(variation);
        jeep.placeSections();
    }

    /**
     * A survival player with his feet at one place of the vehicle's frame, who looks at another.
     */
    static Player aim(GameTestHelper helper, VehicleEntity vehicle, Vec3 feet, Vec3 aimed) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(inLevel(vehicle, feet));
        look(player, vehicle, aimed);
        return player;
    }

    private static void look(Player player, VehicleEntity vehicle, Vec3 aimed) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, inLevel(vehicle, aimed));
    }

    private static Vec3 inLevel(VehicleEntity vehicle, Vec3 place) {
        float yaw = vehicle.getYRot();
        return vehicle.position()
                .add(
                        VehicleSpec.offsetX(place.x, place.y, yaw),
                        place.z,
                        VehicleSpec.offsetZ(place.x, place.y, yaw));
    }

    /** A survival player with a real packet listener, on the ground beside the driver's seat. */
    private static ServerPlayer lookingAtTheTopOfTheBackrest(
            GameTestHelper helper, VehicleEntity jeep) {
        ServerPlayer player =
                VehicleTestRig.connectedPlayer(
                                helper, BlockPos.containing(VehicleBuildGameTests.BESIDE))
                        .player();
        player.setPos(inLevel(jeep, BESIDE_THE_BACKREST));
        look(player, jeep, TOP_OF_THE_BACKREST);
        return player;
    }

    /** Uses one item on nothing, as his client tells it to the server. */
    private static void useItem(ServerPlayer player, Item item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        player.connection.handleUseItem(
                new ServerboundUseItemPacket(
                        InteractionHand.MAIN_HAND, 0, player.getYRot(), player.getXRot()));
    }

    /** Returns the entity that his crosshair meets within his reach, or null. */
    private static @Nullable EntityHitResult underCrosshair(Player player) {
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 way = player.getLookAngle().scale(reach);
        return ProjectileUtil.getEntityHitResult(
                player,
                eye,
                eye.add(way),
                player.getBoundingBox().expandTowards(way).inflate(1.0),
                EntitySelector.CAN_BE_PICKED,
                reach * reach);
    }

    /** Uses one item on what his crosshair meets within his reach, which must be the vehicle. */
    static void click(GameTestHelper helper, Player player, VehicleEntity vehicle, Item item) {
        click(helper, player, vehicle, item, underCrosshair(player));
    }

    /** Uses one item on what his crosshair met, wherever he looks now. */
    private static void click(
            GameTestHelper helper,
            Player player,
            VehicleEntity vehicle,
            Item item,
            @Nullable EntityHitResult hit) {
        if (hit == null) {
            throw helper.assertionException(
                    Component.literal("his crosshair does not reach the vehicle"));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        Vec3 onEntity = hit.getLocation().subtract(hit.getEntity().position());
        helper.assertTrue(
                player.interactOn(hit.getEntity(), InteractionHand.MAIN_HAND, onEntity)
                        .consumesAction(),
                "the click did nothing");
        helper.assertValueEqual(vehicle.seatOf(player), -1, "seat");
    }

    /** Fails for a vehicle that has not this one colour alone. */
    static void assertOnly(
            GameTestHelper helper, VehicleEntity vehicle, VehiclePaint.Zone zone, DyeColor colour) {
        for (VehiclePaint.Zone each : VehiclePaint.Zone.values()) {
            assertColour(helper, vehicle, each, each == zone ? colour : null);
        }
    }

    /** Fails for a vehicle with other colours, or with one on its wheels, soft top or doors. */
    private static void assertColours(
            GameTestHelper helper,
            VehicleEntity vehicle,
            @Nullable DyeColor body,
            @Nullable DyeColor stripes,
            @Nullable DyeColor number,
            @Nullable DyeColor seats) {
        assertColour(helper, vehicle, VehiclePaint.Zone.BODY, body);
        assertColour(helper, vehicle, VehiclePaint.Zone.STRIPES, stripes);
        assertColour(helper, vehicle, VehiclePaint.Zone.NUMBER, number);
        assertColour(helper, vehicle, VehiclePaint.Zone.SEATS, seats);
        assertColour(helper, vehicle, VehiclePaint.Zone.WHEELS, null);
        assertColour(helper, vehicle, VehiclePaint.Zone.SOFT_TOP, null);
        assertColour(helper, vehicle, VehiclePaint.Zone.DOORS, null);
    }

    private static void assertColour(
            GameTestHelper helper,
            VehicleEntity vehicle,
            VehiclePaint.Zone zone,
            @Nullable DyeColor expected) {
        DyeColor colour = VehiclePaint.colour(vehicle.paint(), zone);
        helper.assertTrue(colour == expected, zone + " is " + colour + ", not " + expected);
    }
}
