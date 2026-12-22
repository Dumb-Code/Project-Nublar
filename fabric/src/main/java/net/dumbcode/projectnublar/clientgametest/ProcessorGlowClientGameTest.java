package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * F1.3 P7. One Fossil Processor at midnight, from one fixed camera: idle with power, at work, and
 * with no power. No other light is near it.
 *
 * <p>Code checks: before each picture the client's synced flags (powered, at work, dark) are the
 * ones of the case; the camera has not moved and looks at the machine; the two pictures of the work
 * are half a pulse apart (the glow goes from 60 % to 100 % and back once in 2 seconds).
 *
 * <p>In every picture the machine stands at the same place and no part of it has moved: a tall drum
 * on a low base with a wide flat cap, a screen with a fossil and small tanks at both sides. The sky
 * and the ground are dark. The lit parts are the blue screen with the beige fossil, the blue
 * readout, the green bars of the two gauges and the blue of the tanks. The console at the front
 * left is casing, with its blue rim and the near-black glass inside: it never shines and is as dark
 * as the drum in every picture.
 *
 * <ul>
 *   <li>{@code f13_p07_idle_powered.png}: the lit parts shine in full blue and green, much brighter
 *       than the drum around them, which is as dark as the night.
 *   <li>{@code f13_p07_working_bright.png}: the same parts shine as in the idle picture. Nothing
 *       else differs.
 *   <li>{@code f13_p07_working_dim.png}: the same parts still shine, but a little weaker than in
 *       the bright picture.
 *   <li>{@code f13_p07_no_power.png}: the machine stopped its run for a lack of power. Nothing
 *       shines. The screen, the gauges and the tanks are nearly black. The housing is only a little
 *       darker than in the other pictures (D540). No smoke is left.
 *   <li>{@code f13_p07_idle_unpowered.png}: the idle machine with an empty buffer. It looks the
 *       same as in {@code f13_p07_no_power.png}: the housing uses the unpowered look and the
 *       screen, gauges and tanks stay off.
 *   <li>{@code f14b_p04_processor_slot_glow.png}: the empty filter slot has a small amber halo and
 *       the chip asks for a filter.
 * </ul>
 */
public final class ProcessorGlowClientGameTest implements FabricClientGameTest {
    /** The length of one pulse of the glow, 2 seconds. */
    private static final int PULSE_TICKS = 40;

    /** A quarter of the pulse, the full glow. The picture draws the end of the tick before it. */
    private static final int BRIGHT_TICK = 9;

    /** Three quarters of the pulse, the weakest glow. */
    private static final int DIM_TICK = 29;

    private static final int FAULT_TIMEOUT_TICKS = 80;

    /** The last puff starts 20 ticks after the loss and its smoke lasts at most 100 ticks. */
    private static final int SMOKE_TIMEOUT_TICKS = 200;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.command("time set midnight");
            world.getServer().waitFor(server -> server.overworld().isDarkOutside());
            scene.place(MASTER);
            try (Restore _ = scene.hideReadouts()) {
                scene.scene.view(5.3, -60, -3.4, 4.0, -58.7, 1.0);
                Vec3 camera =
                        context.computeOnClient(
                                client -> client.gameRenderer.mainCamera().position());
                showPowered(scene, camera);
                showUnpowered(scene, camera);
                showNextSlotGlow(scene);
            }
        }
    }

    private static void showNextSlotGlow(ProcessorScene scene) {
        scene.change(machine -> machine.setItem(SLOT_FILTER, ItemStack.EMPTY));
        try (Restore _ = scene.reducedMotion()) {
            scene.open(MASTER, Direction.NORTH);
            scene.checkFrame(frame -> {
                var filter = frame.menu().getSlot(SLOT_FILTER);
                require(
                        !filter.hasItem() && frame.chip().text().equals("Insert a filter"),
                        "The Processor must be waiting for a filter");
                frame.requireOnlyGlow("glow_slot_warn", filter.x, filter.y);
            });
            scene.captureAndCompare("f14b_p04_processor_slot_glow", new Region(281, 63, 110, 52));
        }
    }

    private static void showPowered(ProcessorScene scene, Vec3 camera) {
        scene.change(ProcessorScene::charge);
        capture(scene, camera, new Look(true, false, false), "f13_p07_idle_powered");

        scene.change(machine -> {
            machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
            machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(
                    SLOT_INPUT,
                    ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
            machine.getFluidTank().fill(0, Fluids.WATER, 1000, false);
        });
        captureWork(scene, camera, BRIGHT_TICK, "f13_p07_working_bright");
        captureWork(scene, camera, DIM_TICK, "f13_p07_working_dim");
    }

    private static void captureWork(
            ProcessorScene scene, Vec3 camera, int pulseTick, String picture) {
        // No generator stands in the picture, so the test feeds the machine.
        scene.change(ProcessorScene::charge);
        Look work = new Look(true, true, false);
        scene.context.waitFor(client -> work.equals(Look.of(client)));
        scene.world.getConnection().waitForChunksRender();
        // A full buffer lasts 50 ticks of work, longer than one pulse.
        scene.change(ProcessorScene::charge);
        scene.context.waitFor(
                client -> client.level.getGameTime() % PULSE_TICKS == pulseTick, 2 * PULSE_TICKS);
        // No wait from here to the picture, so it shows this moment of the pulse.
        scene.context.runOnClient(client -> {
            requireScene(client, camera, work);
            require(
                    client.level.getGameTime() % PULSE_TICKS == pulseTick,
                    "The pulse moved on before " + picture);
        });
        scene.capture(picture);
    }

    private static void showUnpowered(ProcessorScene scene, Vec3 camera) {
        scene.change(machine -> machine.getEnergyStorage().setEnergy(0));
        Look dark = new Look(false, false, true);
        scene.context.waitFor(client -> dark.equals(Look.of(client)), FAULT_TIMEOUT_TICKS);
        scene.context.waitFor(client -> ProcessorScene.particles(client) > 0);
        // Three puffs of the loss rise for some seconds.
        scene.context.waitTicks(PULSE_TICKS);
        scene.context.waitFor(client -> ProcessorScene.particles(client) == 0, SMOKE_TIMEOUT_TICKS);
        capture(scene, camera, dark, "f13_p07_no_power");

        scene.change(machine -> machine.setItem(SLOT_INPUT, ItemStack.EMPTY));
        capture(scene, camera, new Look(false, false, false), "f13_p07_idle_unpowered");
    }

    private static void capture(ProcessorScene scene, Vec3 camera, Look look, String picture) {
        scene.context.waitFor(client -> look.equals(Look.of(client)));
        scene.context.waitTick();
        scene.context.runOnClient(client -> requireScene(client, camera, look));
        scene.captureMachine(picture);
    }

    private static void requireScene(Minecraft client, Vec3 camera, Look look) {
        ProcessorScene.requireInView(client, MASTER);
        require(look.equals(Look.of(client)), "Expected " + look + ", found " + Look.of(client));
        require(
                client.gameRenderer.mainCamera().position().distanceTo(camera) < 0.01,
                "The camera moved between the pictures");
    }

    /**
     * The flags of the client's machine that choose its look.
     *
     * @param powered whether it has power
     * @param active whether it works
     * @param dark whether it stopped for a lack of power
     */
    private record Look(boolean powered, boolean active, boolean dark) {
        static @Nullable Look of(Minecraft client) {
            return client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity machine
                    ? new Look(machine.isPowered(), machine.isActive(), machine.isDark())
                    : null;
        }
    }
}
