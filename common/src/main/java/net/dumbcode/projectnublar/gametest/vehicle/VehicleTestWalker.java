package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleDeck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * A mock player on top of a vehicle who moves as a real client moves its own player: first or last
 * his own step with vanilla's pull and drag, and at the end of the tick the ride with {@link
 * VehicleDeck#carry}.
 */
final class VehicleTestWalker {
    /**
     * Who ticks first on his client. Normally he does. After a respawn he is the last one in the
     * level, so each vehicle has moved already when he makes his own step.
     */
    enum Order {
        BEFORE_THE_VEHICLE,
        AFTER_THE_VEHICLE
    }

    private static final double PULL = 0.08;
    private static final double DRAG = 0.98;
    private static final double JUMP = 0.42;

    /** A place is right within this, in blocks. */
    private static final double NEAR = 0.02;

    private final GameTestHelper helper;
    private final VehicleEntity vehicle;
    private final Order order;
    private final Player player;

    /** Vanilla gives each new player another view of up to 6 degrees. */
    private final float startYaw;

    private boolean isOn;
    private int tick;

    /** After so many ticks he jumps as often as he can; below 0 he never does. */
    private int ticksToHop = -1;

    private int jumps;
    private double highest;

    /**
     * Puts a player on a vehicle.
     *
     * @param point his place on it: blocks ahead, up and to the left
     */
    VehicleTestWalker(GameTestHelper helper, VehicleEntity vehicle, Order order, Vec3 point) {
        this.helper = helper;
        this.vehicle = vehicle;
        this.order = order;
        player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(VehicleDeckGameTests.on(vehicle, point));
        player.setOnGround(true);
        startYaw = player.getYRot();
        tick = vehicle.tickCount;
        highest = up();
    }

    Player player() {
        return player;
    }

    /** Returns whether the vehicle carried him in the last tick. */
    boolean isOn() {
        return isOn;
    }

    int jumps() {
        return jumps;
    }

    /** Returns by how many degrees his view has turned, from -180 to 180. */
    float turned() {
        return Mth.wrapDegrees(player.getYRot() - startYaw);
    }

    /** Returns how high his feet are above the ground of the vehicle. */
    double up() {
        return player.getY() - vehicle.getY();
    }

    /** Returns the highest {@link #up} that he had. */
    double highest() {
        return highest;
    }

    void jump() {
        helper.assertTrue(player.onGround(), "he has nothing to jump off from");
        player.setDeltaMovement(0.0, JUMP, 0.0);
        player.setOnGround(false);
        jumps++;
    }

    /** Lets him jump again and again, for the first time after so many ticks. */
    void hopAfter(int ticks) {
        ticksToHop = ticks;
    }

    /** Runs once per game tick, after a vehicle that the server runs has ticked. */
    void tick() {
        if (vehicle.tickCount == tick) {
            return;
        }
        tick = vehicle.tickCount;
        if (order == Order.AFTER_THE_VEHICLE) {
            step();
            ride();
        } else {
            // His own step before the next move of the vehicle: nothing moves in between.
            ride();
            step();
        }
    }

    /** Runs one tick of his client, in which a test moves the vehicle by hand. */
    void tick(Runnable move) {
        if (order == Order.AFTER_THE_VEHICLE) {
            move.run();
            step();
        } else {
            step();
            move.run();
        }
        ride();
    }

    private void step() {
        if (ticksToHop > 0) {
            ticksToHop--;
        } else if (ticksToHop == 0 && player.onGround()) {
            jump();
        }
        Vec3 own = player.getDeltaMovement();
        player.move(MoverType.SELF, own);
        double up = player.onGround() ? 0.0 : own.y;
        player.setDeltaMovement(0.0, (up - PULL) * DRAG, 0.0);
    }

    private void ride() {
        isOn = VehicleDeck.carry(player, vehicle, isOn);
        highest = Math.max(highest, up());
    }

    void assertStandsAt(double forward, double up, double left) {
        Vec3 expected = VehicleDeckGameTests.on(vehicle, new Vec3(forward, up, left));
        helper.assertTrue(
                player.position().closerThan(expected, NEAR),
                order + ": he is " + player.position().subtract(expected) + " off his place");
        helper.assertTrue(player.onGround(), order + ": he does not stand");
    }
}
