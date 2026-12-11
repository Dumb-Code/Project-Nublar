package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.generator;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.client.screen.GeneratorScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;

import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Basic Generator screen, to compare with the approved T2b steel concept (D512).
 *
 * <p>{@code f111_p04_generator_on}: steel housing with intake slats and pipe, coal in its slot, a
 * partly lit bolt at peak pulse, a partly filled green energy bar, the load and stored-energy
 * readout and the On switch. {@code f111_p04_generator_off}: the screen remains open; the bolt is
 * grey with a slash, and its state chip and switch say "Off".
 *
 * <p>The title reads "Basic Generator" in both pictures.
 *
 * <p>Golden templates: each picture compares the screen from the switch and load row down, the
 * title, the bolt and the state chip. The stored-energy number, the fuel time and the energy bar
 * change with the run's timing and are left out.
 */
public final class GeneratorScreenClientGameTest implements FabricClientGameTest {
    private static final BlockPos GENERATOR = Fixture.MASTER;
    private static final BlockPos LOAD = GENERATOR.east();
    // The peak frame starts 20 ticks into the bolt's 40-tick cycle.
    private static final int BOLT_PULSE_PERIOD_TICKS = 40;
    private static final int BOLT_PULSE_PEAK_TICK = 20;
    private static final int BOLT_PULSE_PEAK_FRAME = 4;
    private static final Region LOWER_SCREEN = new Region(250, 166, 352, 242);
    private static final List<Part> SCREEN_PARTS =
            List.of(
                    new Part("title", new Region(256, 76, 206, 30)),
                    new Part("bolt", new Region(256, 106, 104, 58)),
                    new Part("state", new Region(470, 78, 126, 22)));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            scene.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
            scene.place(LOAD, PowerTestInit.CONSUMER.get());
            int supply = NublarConfig.basicOutputFePerTick();
            int demand = supply / 2;
            require(demand > 0, "The meter preview requires nonzero generator output");
            world.getServer()
                    .runOnServer(server ->
                            StarterLabClientGameTest.consumer(server.overworld(), LOAD)
                                    .setRatedDrawFePerTick(demand));
            scene.machines.use(GENERATOR, Direction.NORTH);
            context.waitForScreen(GeneratorScreen.class);
            scene.fuel(GENERATOR, 2);
            waitForReadout(scene, demand, supply);
            captureFrozenReadout(scene, demand, supply);
            switchOff(scene);
        }
    }

    private static void waitForReadout(Scene scene, int demand, int supply) {
        scene.context.waitFor(client -> {
            if (!(client.gui.screen() instanceof GeneratorScreen screen)) {
                return false;
            }
            var menu = screen.getMenu();
            return menu.value(GeneratorMenu.BURNING) == 1
                    && menu.value(GeneratorMenu.LOAD_DEMAND) == demand
                    && menu.value(GeneratorMenu.LOAD_SUPPLY) == supply;
        });
    }

    private static void captureFrozenReadout(Scene scene, int demand, int supply) {
        var server = scene.world.getServer();
        server.runCommand("tick freeze");
        try {
            scene.world.getConnection().waitForClientboundPackets();
            scene.context.waitFor(client -> client.level.tickRateManager().isFrozen());
            long gameTime = scene.context.computeOnClient(client -> client.level.getGameTime());
            long pulseTime =
                    gameTime
                            - Math.floorMod(gameTime, BOLT_PULSE_PERIOD_TICKS)
                            + BOLT_PULSE_PEAK_TICK;
            try {
                scene.context.runOnClient(client -> {
                    client.level.setTimeFromServer(pulseTime);
                    requireOnReadout(client, demand, supply);
                });
                scene.machines.pointAtGui(2, 2);
                ClientGameTestScreenshots.captureAndCompare(
                        scene.context, "f111_p04_generator_on", LOWER_SCREEN, SCREEN_PARTS);
                scene.context.runOnClient(client ->
                        require(
                                client.level.getGameTime() == pulseTime,
                                "The pulse clock advanced during capture"));
            } finally {
                scene.context.runOnClient(client -> client.level.setTimeFromServer(gameTime));
            }
        } finally {
            server.runCommand("tick unfreeze");
        }
    }

    private static void requireOnReadout(Minecraft client, int demand, int supply) {
        generator(client.level, GENERATOR);
        GeneratorMenu menu = screen(client).getMenu();
        int stored = menu.value(GeneratorMenu.STORED_ENERGY);
        int capacity = menu.value(GeneratorMenu.CAPACITY);
        int burnLeft = menu.value(GeneratorMenu.BURN_TICKS_LEFT);
        require(
                capacity == NublarConfig.basicBufferFe()
                        && stored > 0
                        && stored < capacity
                        && burnLeft > 0
                        && burnLeft <= menu.value(GeneratorMenu.LIT_ITEM_BURN_TICKS)
                        && menu.getSlot(0).getItem().is(Items.COAL),
                "Expected partial FE, a lit fuel item and queued coal");
        require(
                menu.value(GeneratorMenu.SWITCHED_ON) == 1
                        && menu.value(GeneratorMenu.TRIPPED) == 0
                        && menu.value(GeneratorMenu.BURNING) == 1
                        && menu.value(GeneratorMenu.LOAD_DEMAND) == demand
                        && menu.value(GeneratorMenu.LOAD_SUPPLY) == supply
                        && GeneratorMenu.pulseFrame(client.level.getGameTime())
                                == BOLT_PULSE_PEAK_FRAME,
                "The On readout has the wrong state, load, or pulse frame");
    }

    private static void switchOff(Scene scene) {
        var point =
                scene.context.computeOnClient(client -> {
                    AbstractButton button =
                            screen(client).children().stream()
                                    .filter(AbstractButton.class::isInstance)
                                    .map(AbstractButton.class::cast)
                                    .findFirst()
                                    .orElseThrow(() ->
                                            new IllegalStateException("Missing switch button"));
                    return new SwitchPoint(
                            button.getX() + button.getWidth() / 2,
                            button.getY() + button.getHeight() / 2);
                });
        scene.machines.pointAtGui(point.x(), point.y());
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        scene.machines.sync();
        scene.context.waitFor(client ->
                client.gui.screen() instanceof GeneratorScreen screen
                        && screen.getMenu().value(GeneratorMenu.SWITCHED_ON) == 0
                        && screen.getMenu().value(GeneratorMenu.BURNING) == 0);
        scene.world
                .getServer()
                .runOnServer(server ->
                        require(
                                !generator(server.overworld(), GENERATOR).isSwitchedOn(),
                                "The screen switch did not turn the server generator off"));
        scene.machines.pointAtGui(2, 2);
        scene.context.runOnClient(client -> {
            generator(client.level, GENERATOR);
            GeneratorMenu menu = screen(client).getMenu();
            require(
                    menu.value(GeneratorMenu.SWITCHED_ON) == 0
                            && menu.value(GeneratorMenu.BURNING) == 0
                            && menu.value(GeneratorMenu.BURN_TICKS_LEFT) > 0
                            && menu.getSlot(0).getItem().is(Items.COAL),
                    "The Off screen lost the paused fuel or is still on");
        });
        ClientGameTestScreenshots.captureAndCompare(
                scene.context, "f111_p04_generator_off", LOWER_SCREEN, SCREEN_PARTS);
    }

    private static GeneratorScreen screen(Minecraft client) {
        require(client.gui.screen() instanceof GeneratorScreen, "Expected the Generator screen");
        return (GeneratorScreen) client.gui.screen();
    }

    private record SwitchPoint(int x, int y) {}
}
