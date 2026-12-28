package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The GameTests of how far down the sections of a vehicle reach (F4.3): to the ground while a wheel
 * is missing, so that a player can look at the place of the wheel, and up to the open floor after
 * that. Also the name that a section and a body part of an animal show (F1.15).
 */
public final class VehicleSectionGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    /** The truck's place: its tail is 10 blocks to the north of it. */
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);

    /** How far the player stands from the side of the body. */
    private static final double AWAY = 2.0;

    /** A look near the ground at the foot of a wheel. */
    private static final double LOW = 0.2;

    private VehicleSectionGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- A look at the place of a wheel ----

    public static void aLookAtARearWheelPlaceOfATruckPutsTheWheelThere(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        assertWheelGoesWhereHeLooks(helper, truck, -7.82, 1.37, 0.66, 0b1001);
        helper.succeed();
    }

    public static void aLookAtAMiddleWheelPlaceOfATruckPutsTheWheelThere(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        assertWheelGoesWhereHeLooks(helper, truck, -6.00, -1.37, 0.66, 0b10_0001);
        helper.succeed();
    }

    public static void aLookAtAWheelPlaceOfAJeepPutsTheWheelThere(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 90.0F);
        assertWheelGoesWhereHeLooks(helper, jeep, -1.69, -1.08, 0.55, 0b1_0001);
        helper.succeed();
    }

    /**
     * Takes every part off but the body. Then a player beside the vehicle puts one wheel on with a
     * look at the foot, at the hub and at the upper part of its place.
     */
    private static void assertWheelGoesWhereHeLooks(
            GameTestHelper helper,
            VehicleEntity vehicle,
            double forward,
            double left,
            double radius,
            int expectedParts) {
        while (vehicle.lastPart() != VehicleSpec.BODY) {
            vehicle.removeLastPart();
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double side = Math.copySign(vehicle.spec().bodyWidth() / 2.0 + AWAY, left);
        player.setPos(onVehicle(vehicle, forward, side, 0.0));
        for (double up : new double[] {LOW, radius, 1.8 * radius}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VehicleInit.WHEEL.get()));
            player.lookAt(EntityAnchorArgument.Anchor.EYES, onVehicle(vehicle, forward, left, up));
            EntityHitResult hit = underCrosshair(player);
            helper.assertTrue(hit != null, "a look " + up + " blocks up goes past the vehicle");
            Entity clicked = hit.getEntity();
            player.interactOn(
                    clicked,
                    InteractionHand.MAIN_HAND,
                    hit.getLocation().subtract(clicked.position()));
            helper.assertValueEqual(
                    Integer.toBinaryString(vehicle.parts()),
                    Integer.toBinaryString(expectedParts),
                    "the parts after a look " + up + " blocks up");
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the wheel stayed in the hand");
            vehicle.removeLastPart();
        }
    }

    /**
     * Returns the entity that a player's crosshair picks, or null for a block or nothing. It does
     * what {@code LocalPlayer.pick} does, which only a client has.
     */
    private static @Nullable EntityHitResult underCrosshair(Player player) {
        double reach = Math.max(player.blockInteractionRange(), player.entityInteractionRange());
        Vec3 eye = player.getEyePosition();
        Vec3 end = player.pick(reach, 1.0F, false).getLocation();
        EntityHitResult hit =
                ProjectileUtil.getEntityHitResult(
                        player,
                        eye,
                        end,
                        player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0),
                        EntitySelector.CAN_BE_PICKED,
                        end.distanceToSqr(eye));
        return hit != null && hit.getLocation().closerThan(eye, player.entityInteractionRange())
                ? hit
                : null;
    }

    // ---- The size of the sections ----

    /** Every check comes in the same tick as the change of the parts. */
    public static void theSectionsReachTheGroundWhileAWheelIsMissing(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 12), 0.0F);
        assertBottoms(helper, jeep, 0.5, 0.5);
        VehicleBuildGameTests.takeDoorsOff(jeep);
        jeep.removeLastPart();
        assertBottoms(helper, jeep, 0.5, 0.5);
        jeep.removeLastPart();
        helper.assertFalse(jeep.hasPart(4), "the last wheel is still on");
        assertBottoms(helper, jeep, 0.0, 0.0);
        jeep.addPart(4);
        assertBottoms(helper, jeep, 0.5, 0.5);

        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(17, 1, 14), 0.0F);
        assertBottoms(helper, truck, 0.4, 0.9);
        for (int part = 11; part >= 7; part--) {
            truck.removeLastPart();
        }
        assertBottoms(helper, truck, 0.4, 0.9);
        truck.removeLastPart();
        helper.assertFalse(truck.hasPart(6), "the last wheel is still on");
        assertBottoms(helper, truck, 0.0, 0.0);
        truck.completeParts();
        assertBottoms(helper, truck, 0.4, 0.9);
        helper.succeed();
    }

    /**
     * The chicken stands under the deck, between the front and the middle wheels. How it walks
     * there belongs to the test of who is solid to whom.
     */
    public static void aChickenHasRoomUnderAFinishedTruckAndNotWithAWheelMissing(
            GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        Entity chicken = helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, TRUCK_PLACE.north(4));
        helper.assertValueEqual(touching(truck, chicken), 0, "sections in the chicken");
        for (int part = 11; part >= 6; part--) {
            truck.removeLastPart();
        }
        helper.assertTrue(touching(truck, chicken) > 0, "the chicken still has room");
        truck.completeParts();
        helper.assertValueEqual(touching(truck, chicken), 0, "sections in it with every wheel on");
        helper.succeed();
    }

    // ---- The name ----

    /**
     * What a look-at tool shows for the box in front of the player: the name of the vehicle or the
     * animal, a name tag's text included. A part with no owner has the plain name of its type.
     */
    public static void aPartHasTheNameOfItsOwner(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 5), 0.0F);
        VehicleSectionEntity section = jeep.section(0);
        helper.assertValueEqual(section.getName(), jeep.getType().getDescription(), "plain Jeep");
        Component jeepName = Component.literal("Unit 12");
        jeep.setCustomName(jeepName);
        helper.assertValueEqual(section.getName(), jeepName, "section of the named Jeep");

        Dinosaur animal =
                VehicleContactGameTests.adult(helper, EntityInit.BRACHIOSAURUS.get(), 16.5, 16.5);
        Component animalName = Component.literal("Brachy");
        animal.setCustomName(animalName);
        for (Entity orphan :
                List.of(
                        new VehicleSectionEntity(VehicleInit.SECTION.get(), helper.getLevel()),
                        new DinosaurPart(EntityInit.DINOSAUR_PART.get(), helper.getLevel()))) {
            helper.assertValueEqual(
                    orphan.getName(), orphan.getType().getDescription(), "part with no owner");
        }
        // The animal makes its parts at the end of its first tick.
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertNamedParts(helper, animal, animalName))
                .thenSucceed();
    }

    private static void assertNamedParts(GameTestHelper helper, Dinosaur animal, Component name) {
        List<DinosaurPart> parts =
                helper.getLevel()
                        .getEntitiesOfClass(
                                DinosaurPart.class,
                                animal.bodyBoxInWorld(),
                                part -> part.getParent() == animal);
        helper.assertFalse(parts.isEmpty(), "the Brachiosaurus has no part");
        for (DinosaurPart part : parts) {
            helper.assertValueEqual(part.getName(), name, "part of the named Brachiosaurus");
        }
    }

    // ---- Helpers ----

    /** Returns the place in the level of a point on a vehicle. */
    private static Vec3 onVehicle(VehicleEntity vehicle, double forward, double left, double up) {
        float yaw = vehicle.getYRot();
        return vehicle.position()
                .add(
                        VehicleSpec.offsetX(forward, left, yaw),
                        up,
                        VehicleSpec.offsetZ(forward, left, yaw));
    }

    /**
     * Checks how far above the ground the sections begin: the first four, which are the cab of a
     * truck, and the others. The tops do not move with the wheels.
     */
    private static void assertBottoms(
            GameTestHelper helper, VehicleEntity vehicle, double front, double others) {
        double lastTop = vehicle.kind() == VehicleKind.TRUCK ? 1.94 : 1.75;
        int count = vehicle.spec().sections().size();
        for (int index = 0; index < count; index++) {
            double bottom = vehicle.section(index).getBoundingBox().minY - vehicle.getY();
            double expected = index < 4 ? front : others;
            helper.assertTrue(
                    Math.abs(bottom - expected) < 1.0E-3,
                    "section " + index + " begins " + bottom + " up, not " + expected);
        }
        double top = vehicle.section(count - 1).getBoundingBox().maxY - vehicle.getY();
        helper.assertTrue(Math.abs(top - lastTop) < 1.0E-3, "the last section ends " + top + " up");
    }

    private static int touching(VehicleEntity vehicle, Entity other) {
        int touching = 0;
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            if (vehicle.section(index).getBoundingBox().intersects(other.getBoundingBox())) {
                touching++;
            }
        }
        return touching;
    }
}
