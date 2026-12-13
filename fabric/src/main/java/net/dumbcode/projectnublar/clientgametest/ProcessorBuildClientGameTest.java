package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;

/**
 * F1.3 P1. A survival player builds the Fossil Processor from its four parts with the right mouse
 * button: base, body, lid, tanks.
 *
 * <p>Code checks: each use adds exactly its own part on the server and on the client and takes one
 * item from the hand; a lid used on the base alone changes nothing, stays in the hand and shows the
 * message "Add the Fossil Processor Body first"; the machine counts as finished only after the
 * fourth part.
 *
 * <p>Every picture shows daytime, a grey stone floor and no text box on the machine. The first five
 * pictures have the same camera, in front of the machine and a little to one side. A finished
 * machine with no power is dark, so the test fills the machine's energy buffer before the last two
 * pictures. The tanks, which only the last two pictures show, are the small upright cylinders at
 * the outer left and right of the machine's foot. The wide console at the front left with the blue
 * top is no tank: it is a part of the base and shows in every picture from the front.
 *
 * <ul>
 *   <li>{@code f13_p01_step1_base.png}: only a low, light grey block about three quarters of a
 *       block high, with a dark grey square on its top, two raised consoles at its front (the left
 *       one with a blue top, the right one with a black top) and thin grey rails along its left and
 *       right sides. Nothing stands on it: no tall drum, no dark cap and no tank on the rails.
 *   <li>{@code f13_p01_lid_refused.png}: the same low base and nothing more. Above the hotbar the
 *       text reads "Add the Fossil Processor Body first". The dark grey lid item is still in the
 *       hotbar's first slot, and the hand holds it up: its top shows at the bottom right, and the
 *       edge of the screen cuts the rest, as with every held block.
 *   <li>{@code f13_p01_step2_body.png}: the base, with its blue-topped console at the front left,
 *       and a tall, light grey drum on it. The front of the drum has a blue screen with a beige
 *       fossil, a smaller blue readout with green bars, two upright green gauges and a yellow and
 *       black hazard stripe near the top. The drum has no wide dark cap on top, and no tank stands
 *       on the rails at the outer left and right.
 *   <li>{@code f13_p01_step3_lid.png}: the same machine with a wide, flat, dark grey cap on top of
 *       the drum, which sticks out over it on all sides. The blue-topped console of the base is
 *       still at the front left, and the rails still have no tank.
 *   <li>{@code f13_p01_step4_tanks.png}: the same machine in the same bright colours, with two
 *       small upright cylinders, the tanks: one at the outer left and one at the outer right of the
 *       foot, each at the front end of its rail.
 *   <li>{@code f13_p01_back.png}: the finished machine from behind, from a corner. The drum, the
 *       cap and the base are closed: no face is missing, and the world does not show through the
 *       model. Low on the back are two square ports, one with a red frame and one with a blue
 *       frame.
 * </ul>
 */
public final class ProcessorBuildClientGameTest implements FabricClientGameTest {
    private static final String BODY_FIRST = "Add the Fossil Processor Body first";
    private static final int ALL_PARTS = 0b1111;
    private static final int HAND_RAISE_TICKS = 6;
    private static final int MESSAGE_TIMEOUT_TICKS = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            try (Restore _ = scene.hideReadouts()) {
                scene.command("gamemode survival @p");
                context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL);
                addPart(scene, ProcessorMachine.BASE, 0b0001, "f13_p01_step1_base");
                refuseLid(scene);
                addPart(scene, ProcessorMachine.BODY, 0b0011, "f13_p01_step2_body");
                addPart(scene, ProcessorMachine.LID, 0b0111, "f13_p01_step3_lid");
                addPart(scene, ProcessorMachine.TANKS, ALL_PARTS, "f13_p01_step4_tanks");
                scene.scene.view(1.6, -60, 5.4, 4.0, -58.7, 1.0);
                requireParts(scene, ALL_PARTS);
                requirePowered(scene);
                scene.captureMachine("f13_p01_back");
            }
        }
    }

    /** Uses one part with the mouse, checks the new parts and takes the picture. */
    private static void addPart(ProcessorScene scene, int part, int expectedMask, String picture) {
        usePart(scene, part);
        requireParts(scene, expectedMask);
        scene.world
                .getServer()
                .runOnServer(server ->
                        require(
                                scene.world
                                        .getConnection()
                                        .getServerPlayer()
                                        .getMainHandItem()
                                        .isEmpty(),
                                "Placing part " + part + " did not take it from the hand"));
        frontView(scene);
        if (expectedMask == ALL_PARTS) {
            scene.powerUp(MASTER);
            requirePowered(scene);
        }
        scene.captureMachine(picture);
    }

    private static void requirePowered(ProcessorScene scene) {
        scene.context.runOnClient(client -> {
            ProcessorBlockEntity machine = ProcessorScene.machine(client.level, MASTER);
            require(
                    machine.isPowered() && !machine.isDark(),
                    "The finished machine has no power in the picture");
        });
    }

    private static void refuseLid(ProcessorScene scene) {
        usePart(scene, ProcessorMachine.LID);
        requireParts(scene, 0b0001);
        scene.world
                .getServer()
                .runOnServer(server ->
                        require(
                                ItemStack.matches(
                                        scene.world
                                                .getConnection()
                                                .getServerPlayer()
                                                .getMainHandItem(),
                                        partStack(ProcessorMachine.LID)),
                                "The refused lid left the hand"));
        frontView(scene);
        // The hand comes up again after the use, at 0.4 of its height per tick at most.
        scene.context.waitFor(client -> client.player.getItemSwapScale(1.0F) >= 1.0F);
        scene.context.waitTicks(HAND_RAISE_TICKS);
        scene.context.runOnClient(
                client -> require(showsBodyFirst(client), "No message names the missing body"));
        scene.captureMachine("f13_p01_lid_refused");
        scene.scene.machines.hold(ItemStack.EMPTY);
        scene.context.waitFor(client -> !showsBodyFirst(client), MESSAGE_TIMEOUT_TICKS);
    }

    /** Right-clicks with the part: the base on the floor, every other part on the machine. */
    private static void usePart(ProcessorScene scene, int part) {
        scene.scene.machines.hold(partStack(part));
        if (part == ProcessorMachine.BASE) {
            scene.scene.machines.click(MASTER.below(), Direction.UP);
        } else {
            scene.scene.machines.click(MASTER, Direction.NORTH);
        }
    }

    private static ItemStack partStack(int part) {
        return new ItemStack(BlockInit.PROCESSOR_MACHINE.partItems().get(part).get());
    }

    private static void frontView(ProcessorScene scene) {
        scene.scene.view(5.3, -60, -3.4, 4.0, -58.7, 1.0);
    }

    private static void requireParts(ProcessorScene scene, int mask) {
        scene.world.getServer().runOnServer(server -> checkParts(server.overworld(), MASTER, mask));
        Fixture.waitForMachine(
                scene.context, MASTER, BlockInit.PROCESSOR_MACHINE.block().get(), mask);
        scene.context.runOnClient(client -> checkParts(client.level, MASTER, mask));
    }

    private static void checkParts(BlockGetter level, BlockPos master, int mask) {
        ProcessorBlockEntity machine = ProcessorScene.machine(level, master);
        require(
                machine.partsMask() == mask && machine.isAssembled() == (mask == ALL_PARTS),
                "Expected the parts "
                        + Integer.toBinaryString(mask)
                        + ", found "
                        + Integer.toBinaryString(machine.partsMask()));
    }

    private static boolean showsBodyFirst(Minecraft client) {
        GuiRenderState hud = new GuiRenderState();
        client.gui.hud.extractRenderState(
                new GuiGraphicsExtractor(client, hud, 0, 0), client.getDeltaTracker());
        return GuiProbe.text(hud).stream().anyMatch(text -> text.value().equals(BODY_FIRST));
    }
}
