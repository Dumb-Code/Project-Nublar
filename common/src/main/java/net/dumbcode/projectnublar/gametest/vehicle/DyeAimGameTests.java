package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The GameTests of a dye click from outside (D1183, D1190): the number and the seats of a Jeep take
 * a dye of their own when the player aims at them.
 *
 * <p>Each click goes the way of a real one: the player stands at a place and looks at a point, his
 * crosshair finds a section of the vehicle, and that section gets the click. A place is given in
 * the frame of the vehicle: forward, left and up, in blocks.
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
    private static final Vec3 HOOD_NUMBER = new Vec3(1.56, 0.0, 1.70);

    /** The upper half of the driver's backrest, which stands over the door. */
    private static final Vec3 BACKREST = new Vec3(-0.85, 0.92, 1.75);

    /** On the ground, two blocks to the left of the body. */
    private static final Vec3 BESIDE_THE_NUMBER = new Vec3(0.76, 3.05, 0.0);

    private static final Vec3 BESIDE_THE_DOOR = new Vec3(-0.85, 3.05, 0.0);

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

    public static void aDyeOnTheDoorStillColoursTheBody(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        Player player = aim(helper, jeep, BESIDE_THE_DOOR, LEFT_DOOR);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertColours(helper, jeep, DyeColor.RED, null, null, null);

        // Under the number, and on the hood beside the lettering.
        player = aim(helper, jeep, BESIDE_THE_NUMBER, new Vec3(0.76, 1.05, 0.85));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertColours(helper, jeep, DyeColor.BLUE, null, null, null);
        player = aim(helper, jeep, new Vec3(1.56, 2.6, 1.0), new Vec3(1.56, 0.95, 1.70));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.LIME));
        assertColours(helper, jeep, DyeColor.LIME, null, null, null);
        helper.succeed();
    }

    public static void aDyeOnTheRightSideNeverColoursTheNumberThroughTheCar(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        // He looks through the car at the number of the left side, and along the side at the hood.
        Player player = aim(helper, jeep, new Vec3(-1.8, -2.8, 0.0), LEFT_NUMBER);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
        assertColours(helper, jeep, DyeColor.RED, null, null, null);
        player = aim(helper, jeep, new Vec3(-1.8, -2.8, 0.0), new Vec3(0.04, -1.05, 1.50));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertColours(helper, jeep, DyeColor.BLUE, null, null, null);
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

    // ---- The seats ----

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
        assertColours(helper, jeep, DyeColor.RED, null, null, null);

        // Through the windscreen, from a block beside the hood.
        player = aim(helper, jeep, new Vec3(1.6, 2.6, 1.0), new Vec3(-0.85, 0.57, 2.0));
        click(helper, player, jeep, Items.DYE.pick(DyeColor.BLUE));
        assertColours(helper, jeep, DyeColor.BLUE, null, null, null);
        helper.succeed();
    }

    /** At a seat through its side window, at the door, at the deck and at the tail. */
    public static void aDyeOnATruckFromOutsideColoursItsCamouflageWhereverItIsAimed(
            GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(
                        helper, VehicleKind.TRUCK, VehicleBuildGameTests.TRUCK_PLACE, 0.0F);
        Vec3 besideTheCab = new Vec3(0.0, 3.9, 0.0);
        assertCamouflage(helper, truck, besideTheCab, new Vec3(0.0, 0.69, 2.3), DyeColor.RED);
        assertCamouflage(helper, truck, besideTheCab, new Vec3(0.4, 1.8, 1.4), DyeColor.BLUE);
        assertCamouflage(
                helper, truck, new Vec3(-5.0, -3.9, 0.0), new Vec3(-5.0, -1.8, 1.5), DyeColor.LIME);
        assertCamouflage(
                helper,
                truck,
                new Vec3(-11.8, 0.5, 0.0),
                new Vec3(-10.0, 0.5, 1.5),
                DyeColor.WHITE);
        helper.succeed();
    }

    private static void assertCamouflage(
            GameTestHelper helper, VehicleEntity truck, Vec3 feet, Vec3 aimed, DyeColor colour) {
        Player player = aim(helper, truck, feet, aimed);
        click(helper, player, truck, Items.DYE.pick(colour));
        assertColours(helper, truck, colour, null, null, null);
    }

    // ---- The sponge ----

    public static void aWetSpongeAimedAtTheNumberClearsOnlyTheNumber(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, OPEN);
        Player player = aim(helper, jeep, BESIDE_THE_DOOR, LEFT_DOOR);
        click(helper, player, jeep, Items.DYE.pick(DyeColor.RED));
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
    private static Player aim(GameTestHelper helper, VehicleEntity vehicle, Vec3 feet, Vec3 aimed) {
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

    /** Uses one item on what his crosshair meets within his reach, which must be the vehicle. */
    private static void click(
            GameTestHelper helper, Player player, VehicleEntity vehicle, Item item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 way = player.getLookAngle().scale(reach);
        EntityHitResult hit =
                ProjectileUtil.getEntityHitResult(
                        player,
                        eye,
                        eye.add(way),
                        player.getBoundingBox().expandTowards(way).inflate(1.0),
                        EntitySelector.CAN_BE_PICKED,
                        reach * reach);
        if (hit == null) {
            throw helper.assertionException(
                    Component.literal("his crosshair does not reach the vehicle"));
        }
        Vec3 onEntity = hit.getLocation().subtract(hit.getEntity().position());
        helper.assertTrue(
                player.interactOn(hit.getEntity(), InteractionHand.MAIN_HAND, onEntity)
                        .consumesAction(),
                "the click did nothing");
        helper.assertValueEqual(vehicle.seatOf(player), -1, "seat");
    }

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
