package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.generator;
import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.hasLight;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;

import org.lwjgl.glfw.GLFW;

/**
 * The empty-hand sneak-use switch on a Basic Generator at night.
 *
 * <p>{@code f111_p12_burning}: the lit generator lights the ground with smoke rising above it.
 * {@code f111_p12_off}: the same generator is dark, the smoke has cleared and its hover box says
 * "Off" with the paused fuel time. {@code f111_p12_restarted}: the generator lights the ground and
 * makes smoke again.
 *
 * <p>This test compares no golden template. It runs after {@link ConduitLookClientGameTest}, which
 * reports the template mismatches of the F1.11 tests; a template compare added here would only be
 * logged. Report the mismatches from the last entrypoint that compares.
 */
public final class GeneratorSwitchClientGameTest implements FabricClientGameTest {
    private static final BlockPos GENERATOR = Fixture.MASTER;
    private static final int OFF_OBSERVATION_TICKS = 60;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            scene.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
            scene.command("time set midnight");
            scene.aim(GENERATOR);
            scene.fuel(GENERATOR, 1);
            captureBurning(scene, 0, "f111_p12_burning");

            sneakUse(scene);
            context.waitFor(client -> hasLight(client, GENERATOR, 0));
            Paused paused = readPause(scene);
            context.waitTicks(OFF_OBSERVATION_TICKS);
            require(
                    readPause(scene).equals(paused),
                    "The switched-off generator burned fuel or sent smoke");
            captureDark(scene);

            sneakUse(scene);
            captureBurning(scene, paused.puffs(), "f111_p12_restarted");
            world.getServer()
                    .runOnServer(server ->
                            require(
                                    generator(server.overworld(), GENERATOR).burnTicksLeft()
                                            < paused.burnTicks(),
                                    "The restarted generator did not consume its paused fuel"));
        }
    }

    private static void sneakUse(Scene scene) {
        ClientGameTestContext context = scene.context;
        context.getInput().holdKey(options -> options.keyShift);
        try {
            context.waitFor(client ->
                    client.player.isShiftKeyDown()
                            && GeneratorLookClientGameTest.targets(client, GENERATOR));
            context.runOnClient(client -> {
                require(
                        client.player.getMainHandItem().isEmpty()
                                && client.player.getOffhandItem().isEmpty()
                                && client.gui.screen() == null,
                        "Sneak-use requires the world screen and empty hands");
            });
            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            scene.machines.sync();
        } finally {
            context.getInput().releaseKey(options -> options.keyShift);
            scene.machines.sync();
        }
    }

    private static Paused readPause(Scene scene) {
        return scene.world
                .getServer()
                .computeOnServer(server -> {
                    var level = server.overworld();
                    var generator = generator(level, GENERATOR);
                    require(
                            !generator.isSwitchedOn()
                                    && generator.burnTicksLeft() > 0
                                    && generator.smokePuffsSent() > 0
                                    && !level.getBlockState(GENERATOR).getValue(GeneratorBlock.LIT),
                            "The generator did not switch off with a partially burned coal");
                    return new Paused(generator.burnTicksLeft(), generator.smokePuffsSent());
                });
    }

    private static void captureDark(Scene scene) {
        scene.context.waitFor(
                client -> GeneratorHoverClientGameTest.hudText(client).contains("Off"));
        scene.context.runOnClient(client -> {
            require(
                    hasLight(client, GENERATOR, 0)
                            && !generator(client.level, GENERATOR).isSwitchedOn(),
                    "The switched-off client generator still emits light");
            GeneratorHoverClientGameTest.requireHover(client, GENERATOR, "Off");
        });
        scene.capture("f111_p12_off");
    }

    private static void captureBurning(Scene scene, int previousPuffs, String name) {
        var server = scene.world.getServer();
        scene.context.waitFor(client -> hasLight(client, GENERATOR, GeneratorBlock.LIT_LIGHT));
        int puffs =
                server.computeOnServer(s -> generator(s.overworld(), GENERATOR).smokePuffsSent());
        server.waitFor(s ->
                s.overworld().getBlockEntity(GENERATOR) instanceof GeneratorBlockEntity generator
                        && generator.smokePuffsSent() > Math.max(puffs, previousPuffs));
        scene.world.getConnection().waitForClientboundPackets();
        server.runOnServer(s -> {
            var generator = generator(s.overworld(), GENERATOR);
            require(
                    generator.isSwitchedOn() && generator.burnTicksLeft() > 0,
                    "The generator must be burning before " + name);
        });
        scene.context.runOnClient(client -> {
            require(
                    hasLight(client, GENERATOR, GeneratorBlock.LIT_LIGHT)
                            && GeneratorLookClientGameTest.targets(client, GENERATOR),
                    "The camera must show the lit generator before " + name);
            GeneratorLookClientGameTest.requireInView(client, GENERATOR);
        });
        scene.capture(name);
    }

    private record Paused(int burnTicks, int puffs) {}
}
