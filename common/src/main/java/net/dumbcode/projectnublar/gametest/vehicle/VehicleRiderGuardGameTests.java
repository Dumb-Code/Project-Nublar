package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleRiderGameTests.assertClearOf;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleRiderGameTests.assertDot;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleRiderGameTests.assertHealth;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleRiderGameTests.assertStandsAt;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of what a rider must not lose (F4.3): his seat to players who have left the game,
 * his place under a closed roof to a spear, and his way out in a portal. {@link
 * VehicleRiderGameTests} has the other rules of the riders.
 */
public final class VehicleRiderGuardGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final BlockPos BESIDE = new BlockPos(4, 1, 4);
    private static final float FULL_HEALTH = 20.0F;

    private VehicleRiderGuardGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Fifteen drivers leave the game at the wheel, and the sixteenth one drives. The save file has
     * room for sixteen players. Without his entry the passenger could sit at the wheel after a trip
     * through a portal.
     */
    public static void aPassengerKeepsHisSavedSeatWhenFifteenDriversHaveLeftTheGame(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player passenger = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(1, passenger);
        for (int i = 0; i < 15; i++) {
            VehicleTestGuest gone = VehicleTestGuest.join(helper, beside(helper));
            jeep.setRider(0, gone);
            VehicleTestGuest.leave(helper, gone);
        }
        Player driver = VehicleTestRig.mockDriver(helper, jeep);

        CompoundTag seats = VehicleRiderGameTests.save(helper, jeep).getCompoundOrEmpty("Seats");
        helper.assertValueEqual(seats.size(), 16, "players with a saved seat");
        helper.assertValueEqual(
                seats.getIntOr(passenger.getUUID().toString(), -1), 1, "the passenger's seat");
        helper.assertValueEqual(
                seats.getIntOr(driver.getUUID().toString(), -1), 0, "the driver's seat");
        helper.succeed();
    }

    /** A charge with a spear hurts, pushes and throws a rider off. The same stab does it here. */
    public static void aSpearDoesNotThrowARiderOutThroughAClosedRoof(GameTestHelper helper) {
        VehicleEntity softTop =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 14), 0.0F);
        softTop.setVariation(2);
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 14), 0.0F);
        VehicleEntity open =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(19, 1, 14), 0.0F);
        open.setVariation(3);
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, BESIDE);
        Player enemy = helper.makeMockPlayer(GameType.SURVIVAL);
        for (LivingEntity attacker : List.of(zombie, enemy)) {
            attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SPEAR));
            for (VehicleEntity closed : List.of(softTop, truck)) {
                Player rider = VehicleTestRig.mockDriver(helper, closed);
                Vec3 motion = rider.getDeltaMovement();
                helper.assertFalse(stab(attacker, rider), "the stab counts as a hit");
                helper.assertTrue(closed.driver() == rider, "he is not at the wheel any more");
                assertHealth(helper, rider, FULL_HEALTH);
                helper.assertValueEqual(rider.getDeltaMovement(), motion, "his motion");
                rider.stopRiding();
            }
            Player rider = VehicleTestRig.mockDriver(helper, open);
            helper.assertTrue(stab(attacker, rider), "the stab misses in the open Jeep");
            helper.assertFalse(rider.isPassenger(), "he still sits in the open Jeep");
            helper.assertTrue(rider.getHealth() < FULL_HEALTH, "the spear hurts nobody");
        }
        helper.succeed();
    }

    private static boolean stab(LivingEntity attacker, LivingEntity target) {
        return attacker.stabAttack(EquipmentSlot.MAINHAND, target, 3.0F, true, true, true);
    }

    /**
     * Vanilla asks no vehicle in a portal for a place. The portal is there for one moment only, so
     * the Jeep never goes through it.
     */
    public static void inAPortalEachRiderGetsOutBesideTheJeep(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Player passenger = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(1, passenger);
        VehicleTestGuest leaves = VehicleTestGuest.join(helper, beside(helper));
        jeep.setRider(2, leaves);
        fillGate(helper, Blocks.NETHER_PORTAL);
        try {
            helper.assertTrue(
                    helper.getLevel().getBlockState(jeep.blockPosition()).is(Blocks.NETHER_PORTAL),
                    "the Jeep is in no portal");
            driver.stopRiding();
            passenger.stopRiding();
            VehicleTestGuest.leave(helper, leaves);
        } finally {
            fillGate(helper, Blocks.AIR);
        }
        assertStandsAt(helper, driver, jeep, 1.985, 0.0, -0.43);
        assertStandsAt(helper, passenger, jeep, -1.985, 0.0, -0.43);
        assertClearOf(helper, leaves, jeep, "the player who has left the game");
        helper.succeed();
    }

    /** With no word to the blocks beside it, so the portal needs no frame. */
    private static void fillGate(GameTestHelper helper, Block block) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.west(3), MIDDLE.east(3).above(2))) {
            level.setBlock(
                    helper.absolutePos(pos),
                    block.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /**
     * Far from every player a vehicle does not tick. So the dot goes in the moment in which its
     * owner leaves the level, before the Jeep has its next tick.
     */
    public static void theDotGoesAtOnceWhenItsOwnerGoesToAnotherLevel(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestGuest owner = VehicleTestGuest.join(helper, beside(helper));
        jeep.setRider(0, owner);
        owner.stopRiding();
        ServerLevel here = helper.getLevel();
        ServerLevel end = here.getServer().getLevel(Level.END);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertDot(helper, owner.sent(), jeep, true);
                            Vec3 place = owner.position();
                            goTo(owner, end, place.add(0.0, 200.0, 0.0));
                            helper.assertTrue(owner.level() == end, "he is not in the End");
                            assertDot(helper, owner.sent(), jeep, false);
                            goTo(owner, here, place);
                        })
                .thenExecuteAfter(3, () -> assertDot(helper, owner.sent(), jeep, true))
                .thenSucceed();
    }

    private static void goTo(VehicleTestGuest player, ServerLevel level, Vec3 place) {
        player.teleportTo(level, place.x, place.y, place.z, Set.of(), 0.0F, 0.0F, false);
    }

    private static Vec3 beside(GameTestHelper helper) {
        return helper.absoluteVec(Vec3.atBottomCenterOf(BESIDE));
    }
}
