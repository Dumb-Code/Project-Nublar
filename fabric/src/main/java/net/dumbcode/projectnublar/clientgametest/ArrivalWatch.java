package net.dumbcode.projectnublar.clientgametest;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Counts what looks like a landing of the player's own vehicle, from the first tick in which his
 * client has it in a dimension. A client gets its vehicle before the ground under it, and a vehicle
 * that waits for its ground neither flies nor lands. The game calls this itself in every tick,
 * because no step of a test can look while a world opens. Client thread, but for the constructor
 * and {@link #end}.
 */
final class ArrivalWatch {
    /** The dust of a landing begins at the wheels; fires of the Nether smoke too, but far away. */
    private static final double DUST_BLOCKS = 6;

    private final ClientGameTestContext context;
    private final ResourceKey<Level> dimension;
    private final UUID vehicle;

    /** The game keeps every listener, so this one only stops to count. */
    private boolean isOver;

    private int ticks;
    private int flying;
    private int landings;
    private int sparks;
    private int dust;

    /**
     * Starts to count in the next tick.
     *
     * @param dimension where the vehicle arrives
     * @param vehicle the vehicle, which the client need not have yet
     */
    ArrivalWatch(ClientGameTestContext context, ResourceKey<Level> dimension, UUID vehicle) {
        this.context = context;
        this.dimension = dimension;
        this.vehicle = vehicle;
        context.runOnClient(client -> ClientTickEvents.END_CLIENT_TICK.register(this::look));
    }

    private void look(Minecraft client) {
        if (this.isOver
                || client.level == null
                || client.level.dimension() != this.dimension
                || !(client.level.getEntity(this.vehicle) instanceof VehicleEntity car)) {
            return;
        }
        this.ticks++;
        this.flying += car.car().airTicks > 0 ? 1 : 0;
        // The sound follows the speed of the landing, and dust and sparks follow its kind.
        boolean landed =
                car.car().landingSpeed > 0
                        || VehicleDrive.landing(car) != VehicleStatePayload.NO_LANDING;
        this.landings += landed ? 1 : 0;
        this.sparks += DrawnPuff.born(client, DrawnPuff.SPARK).size();
        List<SingleQuadParticle> exhaust =
                DrawnPuff.fromExhaust(new VehicleRun.Moment(client, car, this.ticks));
        for (SingleQuadParticle puff : DrawnPuff.born(client, DrawnPuff.SMOKE)) {
            DrawnPuff drawn = DrawnPuff.at(client, puff, VehicleRun.END_OF_TICK);
            boolean isNear = drawn != null && drawn.place().closerThan(car.position(), DUST_BLOCKS);
            this.dust += isNear && !exhaust.contains(puff) ? 1 : 0;
        }
    }

    /** Stops to count and requires that nothing looked like a landing. GameTest thread. */
    void end(VehicleRun run, int leastTicks) {
        String seen =
                this.context.computeOnClient(client -> {
                    this.isOver = true;
                    return this.flying
                            + " ticks in the air, "
                            + this.landings
                            + " landings, "
                            + this.sparks
                            + " sparks and "
                            + this.dust
                            + " puffs of dust in "
                            + this.ticks
                            + " ticks";
                });
        run.check(this.ticks >= leastTicks, "the arrival was seen for too short: " + seen);
        run.check(
                this.flying + this.landings + this.sparks + this.dust == 0,
                "it lands where it only arrives: " + seen);
    }
}
