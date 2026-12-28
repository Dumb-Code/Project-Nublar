package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.NO_ROOM;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.allDropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.assertDropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.assertHeld;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.assertLastText;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.click;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.connected;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.fill;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.hold;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.look;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.player;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.reload;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.takeOff;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.theOnlyVehicle;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.useAhead;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.vehicles;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The GameTests of the four finished vehicles of the creative tab (F1.15 V18). */
public final class VehicleCreativeGameTests {
    /** The player stands here and looks to the south, so there is room for the truck. */
    private static final Vec3 BEFORE_THE_PLACE = new Vec3(12.5, 1.0, 5.5);

    private VehicleCreativeGameTests() {
        throw new AssertionError("No instances");
    }

    /** What one item of the creative tab places. */
    private record Finished(Item item, VehicleKind kind, int variation) {}

    private static List<Finished> finished() {
        return List.of(
                new Finished(VehicleInit.JEEP_ROLL_BAR.get(), VehicleKind.JEEP, 1),
                new Finished(VehicleInit.JEEP_SOFT_TOP.get(), VehicleKind.JEEP, 2),
                new Finished(VehicleInit.JEEP_OPEN.get(), VehicleKind.JEEP, 3),
                new Finished(VehicleInit.FMTV_TRUCK.get(), VehicleKind.TRUCK, 1));
    }

    /** One click sits the player behind the wheel; pick block gives the same item back. */
    public static void eachFinishedItemPlacesACompleteVehicleOfItsVariation(GameTestHelper helper) {
        for (Finished row : finished()) {
            Player player = player(helper, BEFORE_THE_PLACE);
            VehicleEntity vehicle = place(helper, player, row.item());
            helper.assertValueEqual(vehicle.kind(), row.kind(), "kind of " + row);
            helper.assertValueEqual(vehicle.variation(), row.variation(), "variation of " + row);
            helper.assertValueEqual(vehicle.parts(), vehicle.spec().allParts(), "parts of " + row);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the item stayed in the hand");
            helper.assertTrue(
                    vehicle.getPickResult().is(row.item()),
                    "pick block gives " + vehicle.getPickResult() + " for " + row);

            helper.assertTrue(
                    click(player, vehicle, 0.0, 0.0).consumesAction(), "the click did nothing");
            helper.assertTrue(vehicle.driver() == player, "he does not drive " + row);
            player.stopRiding();
            vehicle.removeLastPart();
            vehicle.removeLastPart();
            vehicle.removeLastPart();
            helper.assertTrue(
                    vehicle.getPickResult().is(row.kind().bodyItem()),
                    "pick block gives " + vehicle.getPickResult() + " for one with no seats");
            vehicle.discard();
        }
        helper.succeed();
    }

    /** Two blocks of air are enough for the open Jeep, not for the soft top, which is 2.66 high. */
    public static void theSoftTopJeepDoesNotPlaceUnderACeilingThatTheOpenJeepFits(
            GameTestHelper helper) {
        fill(helper, new BlockPos(9, 3, 4), new BlockPos(15, 3, 16), Blocks.STONE);
        VehicleTestRig.Connected player = connected(helper);
        player.player().setPos(helper.absoluteVec(BEFORE_THE_PLACE));
        look(player.player(), 0.0F, 45.0F);
        Item softTop = VehicleInit.JEEP_SOFT_TOP.get();
        hold(player.player(), softTop, 1);
        helper.assertFalse(
                useAhead(player.player()).consumesAction(), "the soft top went into the ceiling");
        helper.assertValueEqual(vehicles(helper).size(), 0, "vehicles under the ceiling");
        assertHeld(helper, player.player(), softTop, 1);
        assertLastText(helper, player, Component.translatable(NO_ROOM));

        VehicleEntity open = place(helper, player.player(), VehicleInit.JEEP_OPEN.get());
        helper.assertValueEqual(open.variation(), 3, "variation");
        helper.succeed();
    }

    /** The same parts come off in the same order, too. */
    public static void aFinishedVehicleSurvivesAReload(GameTestHelper helper) {
        for (Finished row : finished()) {
            Player player = player(helper, BEFORE_THE_PLACE);
            VehicleEntity placed = place(helper, player, row.item());
            VehicleEntity loaded = reload(helper, placed);
            helper.assertValueEqual(loaded.parts(), placed.parts(), "parts of " + row);
            helper.assertValueEqual(loaded.lastPart(), placed.lastPart(), "last part of " + row);
            helper.assertValueEqual(loaded.variation(), row.variation(), "variation of " + row);
            placed.discard();
        }
        helper.succeed();
    }

    /** The finished item never comes back. */
    public static void theWrenchTakesAFinishedVehicleApartIntoItsParts(GameTestHelper helper) {
        Player player = player(helper, BEFORE_THE_PLACE);
        VehicleEntity jeep = place(helper, player, VehicleInit.JEEP_SOFT_TOP.get());
        int parts = jeep.spec().partCount();
        for (int part = 0; part < parts; part++) {
            helper.assertFalse(jeep.isRemoved(), "the Jeep is gone after part " + part);
            takeOff(player, jeep);
        }
        helper.assertTrue(jeep.isRemoved(), "the body is still there");
        assertDropped(helper, VehicleInit.JEEP_DOOR.get(), 2);
        assertDropped(helper, VehicleInit.SEATS.get(), 1);
        assertDropped(helper, VehicleInit.WHEEL.get(), 4);
        assertDropped(helper, VehicleInit.JEEP_BODY.get(), 1);
        helper.assertValueEqual(allDropped(helper), parts, "items on the ground");
        helper.succeed();
    }

    /** The player uses one item of a finished vehicle on the ground ahead of him. */
    private static VehicleEntity place(GameTestHelper helper, Player player, Item item) {
        look(player, 0.0F, 45.0F);
        hold(player, item, 1);
        helper.assertTrue(useAhead(player).consumesAction(), item + " was not placed");
        return theOnlyVehicle(helper);
    }
}
