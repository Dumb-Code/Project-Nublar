package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * A world whose ticks stand still until {@link #close}, and run only when the test asks. A picture
 * takes one or two ticks of the game, so in a world that runs, frames with a picture between them
 * are not one tick apart. Here they are. GameTest thread only.
 */
final class StoppedWorld implements AutoCloseable {
    private static final int TIMEOUT_TICKS = 100;

    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;

    /** Stops the ticks and waits until the client's game time is the server's. */
    StoppedWorld(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        world.getServer().runCommand("tick freeze");
        context.waitFor(client -> client.level.tickRateManager().isFrozen());
        awaitClock();
    }

    /** Runs ticks and waits until the client has the time of the last one. */
    void step(int ticks) {
        var server = this.world.getServer();
        long target = server.computeOnServer(s -> s.overworld().getGameTime()) + ticks;
        server.runCommand("tick step " + ticks);
        server.waitFor(s -> s.overworld().getGameTime() >= target, ticks + TIMEOUT_TICKS);
        this.world.getConnection().waitForClientboundPackets();
        awaitClock();
    }

    /** Runs ticks and waits until the client's animal has lived through each of them. */
    void step(int ticks, UUID animal) {
        int target = age(animal) + ticks;
        step(ticks);
        // The client runs its own ticks after the packet that asks for them.
        this.context.waitFor(client -> client.level.getEntity(animal).tickCount >= target);
        require(age(animal) == target, "The client's animal is " + age(animal) + " ticks old");
    }

    private int age(UUID animal) {
        return this.context.computeOnClient(client -> {
            require(client.level.getEntity(animal) instanceof Dinosaur, "No animal " + animal);
            return client.level.getEntity(animal).tickCount;
        });
    }

    private void awaitClock() {
        long now =
                this.world
                        .getServer()
                        .computeOnServer(server -> {
                            server.forceGameTimeSynchronization();
                            return server.overworld().getGameTime();
                        });
        this.context.waitFor(client -> client.level.getGameTime() == now);
    }

    @Override
    public void close() {
        this.world.getServer().runCommand("tick unfreeze");
        this.context.waitFor(client -> !client.level.tickRateManager().isFrozen());
    }
}
