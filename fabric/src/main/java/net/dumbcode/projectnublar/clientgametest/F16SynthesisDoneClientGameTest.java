package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.item.ItemStack;

/**
 * F1.6 scene P4: the end of a run, seen on the open Synthesis tab in the 351 px frame with reduced
 * motion. The Sequencer has the dev chip (a run of 10 ticks), a drive with a whole Tyrannosaurus
 * genome and the Edit choice of a Tyrannosaurus; the player clicks Begin and waits.
 *
 * <p>Code checks: the server's output slot holds one dinosaur-embryo syringe with the Tyrannosaurus
 * genome and the bird syringe is used up; the page's output slot shows it; the slot has the green
 * glow of a result and nothing else glows; the chip says "Done"; the message "Embryo syringe ready"
 * shows, and its frame and text end above the Upgrades box.
 *
 * <p>{@code f16_p4_done}: in the output slot right of the arrow, the Embryo Syringe with a pale
 * yellow fill and the Tyrannosaurus icon of the DNA test tube at its bottom left ({@code
 * docs/mockups/2026-12-17-dino-embryo-syringe-icons-approved.png}, row 2); a green glow around that
 * slot; the input slot left of the arrow empty with its faint syringe hint; the message "Embryo
 * syringe ready" in its frame over the lower part of the embryo, clear of the outlined Upgrades box
 * at the bottom left; the chip at the top left with a green tick and "Done"; Begin dim.
 */
public final class F16SynthesisDoneClientGameTest implements FabricClientGameTest {
    private static final String READY = "Embryo syringe ready";
    private static final int RUN_TIMEOUT_TICKS = 100;
    private static final int UPGRADES_TOP = 155;
    private static final int OUTPUT_WELL_X = 93;
    private static final int WELL_TOP = 168;
    private static final int WELL_SIZE = 18;
    private static final int GLOW_ROOM = 8;
    private static final int TEXT_HEIGHT = 9;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            SynthesisScene scene = new SynthesisScene(context, world);
            try (Restore motion = scene.scene.reducedMotion();
                    Restore window = scene.scene.window(SynthesisScene.WIDE_WINDOW)) {
                scene.place(machine ->
                        machine.setItem(
                                SequencerMachine.SLOT_CHIP,
                                new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get())));
                scene.openSynthesis();
                scene.waitForReason(SynthesisBlock.NONE);
                scene.pressBegin();
                scene.park();
                world.getServer()
                        .waitFor(
                                server ->
                                        !((SequencerBlockEntity)
                                                        server.overworld()
                                                                .getBlockEntity(Fixture.MASTER))
                                                .getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)
                                                .isEmpty(),
                                RUN_TIMEOUT_TICKS);
                scene.checkServer(F16SynthesisDoneClientGameTest::checkResult);
                context.waitFor(
                        client -> {
                            SequencerScreen screen = SynthesisScene.screen(client);
                            return screen.getMenu().synthesisOutputDisplaySlot.hasItem()
                                    && GuiProbe.text(SynthesisScene.frame(client)).stream()
                                            .anyMatch(line -> line.value().equals(READY));
                        },
                        RUN_TIMEOUT_TICKS);
                context.runOnClient(F16SynthesisDoneClientGameTest::checkScreen);
                scene.capture("f16_p4_done");
            }
        }
    }

    /** One dinosaur-embryo syringe with the Tyrannosaurus genome; the bird syringe is used. */
    private static void checkResult(SequencerBlockEntity machine) {
        ItemStack result = machine.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
        DinoData genome = DinoData.fromStack(result);
        require(
                result.is(ItemInit.SYRINGE.get())
                        && result.getCount() == 1
                        && DNADataItem.isDinoEmbryo(result)
                        && genome != null
                        && genome.getBaseDino() == EntityInit.TYRANNOSAURUS_REX.get(),
                "The run did not give one Tyrannosaurus embryo syringe: " + result);
        require(
                machine.getItem(SequencerMachine.SLOT_EMBRYO_INPUT).isEmpty()
                        && !machine.isSynthesizing(),
                "The bird syringe was not used, or the switch stayed on");
    }

    private static void checkScreen(Minecraft client) {
        SequencerScreen screen = SynthesisScene.screen(client);
        ItemStack shown = screen.getMenu().synthesisOutputDisplaySlot.getItem();
        require(DNADataItem.isDinoEmbryo(shown), "The output slot shows " + shown);
        GuiRenderState state = SynthesisScene.frame(client);
        List<DrawnText> texts = GuiProbe.text(state);
        require(
                texts.stream().anyMatch(line -> line.value().equals("Done")),
                "The chip does not say Done");

        ScreenRectangle well =
                new ScreenRectangle(
                        SynthesisScene.stripLeft(screen) + OUTPUT_WELL_X,
                        screen.topPos() + WELL_TOP,
                        WELL_SIZE,
                        WELL_SIZE);
        List<BlitRenderState> glow = SynthesisScene.sprites(client, state, "glow_well_done");
        require(!glow.isEmpty(), "The output slot does not glow");
        for (BlitRenderState piece : glow) {
            require(
                    SynthesisScene.inside(
                            SynthesisScene.boundsOf(piece), SynthesisScene.grow(well, GLOW_ROOM)),
                    "A result glow lies outside the output slot: " + piece.bounds());
        }
        require(
                SynthesisScene.sprites(client, state, "glow_well").isEmpty()
                        && SynthesisScene.sprites(client, state, "glow_begin").isEmpty(),
                "Something other than the output slot glows");

        int upgradesTop = screen.topPos() + UPGRADES_TOP;
        DrawnText message =
                texts.stream()
                        .filter(line -> line.value().equals(READY))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("No " + READY));
        require(
                message.y() + TEXT_HEIGHT <= upgradesTop,
                "The message text reaches the Upgrades box at y " + message.y());
        List<BlitRenderState> frame =
                GuiProbe.blits(client, state, Constants.modLoc("sequencer/message_frame"));
        require(!frame.isEmpty(), "The message has no frame");
        for (BlitRenderState piece : frame) {
            require(
                    SynthesisScene.boundsOf(piece).bottom() <= upgradesTop,
                    "The message frame touches the Upgrades box: " + piece.bounds());
        }
    }
}
