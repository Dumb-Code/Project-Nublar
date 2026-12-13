package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.sliders;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.world.entity.EntityTypes;

import org.lwjgl.glfw.GLFW;

import java.util.List;

/** F1.5 P3. Picking Wolf updates every Basic view projection before mouse release. */
public final class EditDonorPickClientGameTest implements FabricClientGameTest {
    private static final int TURTLE_SHARE = 10;
    private static final int WOLF_SHARE = 10;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                var base = EntityInit.BRACHIOSAURUS.get();
                test.place(
                        Playtest.sample(
                                Playtest.driveWith(EntityTypes.TURTLE, EntityTypes.WOLF),
                                base,
                                0.85),
                        Playtest.genome(base, EntityTypes.TURTLE, TURTLE_SHARE));
                test.openEdit();
                test.check(frame -> {
                    require(
                            frame.count("mix_part") == 6 && !frame.hasText("Tamability"),
                            "Wolf effects or mix part already present before its pick");
                    checkRisk(frame, "1%");
                });
                test.addDonor(2);
                test.check(frame ->
                        require(
                                frame.hasText("Pick a donor")
                                        && frame.hasText("Turtle")
                                        && frame.hasText("In mix")
                                        && frame.hasText("Wolf")
                                        && frame.hasSprite("glow_panel"),
                                "Picker must offer Wolf and dim Turtle as already in the mix"));
                test.capture("f15_p3_picker");
                pickWolf(test);
            }
        }
    }

    private static void pickWolf(Playtest test) {
        var input = test.context.getInput();
        test.pointAtPickerRow(1);
        input.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        try {
            // Extract the first frame from the live candidate with the mouse still held.
            test.check(EditDonorPickClientGameTest::checkPickedFrame);
            require(
                    test.serverGenome().donorSharePercent() == TURTLE_SHARE,
                    "A held pick reached the server before release");
        } finally {
            input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        test.syncGenome(genome ->
                Double.valueOf(WOLF_SHARE)
                        .equals(
                                genome.getEntityPercentages()
                                        .get(new DinoData.EntityInfo(EntityTypes.WOLF, null))));
        test.check(
                frame -> require(frame.hasText("Wolf added as a donor"), "Missing donor message"));
        test.capture("f15_p3_wolf_added");
    }

    private static void checkPickedFrame(Playtest.Frame frame) {
        require(
                frame.hasText("Wolf")
                        && !frame.hasText("Pick a donor")
                        && frame.count("panel_raised") == 0,
                "Wolf row and picker close must be visible before release");
        require(
                sliders(frame.client()).stream()
                        .map(ShareSlider::value)
                        .toList()
                        .equals(List.of(80, TURTLE_SHARE, WOLF_SHARE)),
                "The Wolf slider and base share must update before release");
        checkMix(frame);
        checkWolfEffect(frame);
        checkRisk(frame, "4%");
    }

    private static void checkWolfEffect(Playtest.Frame frame) {
        var panel = widget(frame, "EffectPanel");
        int middle = panel.getX() + panel.getWidth() / 2;
        var lines = frame.texts();
        var effect =
                lines.stream()
                        .filter(line -> line.value().equals("Tamability"))
                        .findFirst()
                        .orElseThrow(() ->
                                new IllegalStateException("Wolf's Tamability row is missing"));
        require(
                lines.stream()
                        .anyMatch(line ->
                                line.value().equals("+20%")
                                        && line.y() == effect.y()
                                        && (line.x() < middle) == (effect.x() < middle)),
                "Wolf's +20% Tamability was absent in the frame of the pick");
    }

    private static void checkMix(Playtest.Frame frame) {
        List<BlitRenderState> slices =
                GuiProbe.blits(
                        frame.client(), frame.state(), Constants.modLoc("sequencer/edit/mix_part"));
        require(slices.size() == 9, "Expected three colour slices for each of three mix parts");
        List<Integer> starts =
                slices.stream().map(BlitRenderState::x0).distinct().sorted().toList();
        require(starts.size() == 3, "Expected three separate parts in the mix bar");
        int first = starts.getFirst();
        require(
                Math.abs(starts.get(1) - first - 70) <= 1
                        && Math.abs(starts.get(2) - first - 78) <= 1,
                "Mix parts did not move to 80/10/10 before mouse release: " + starts);
    }

    private static void checkRisk(Playtest.Frame frame, String expected) {
        var risk = widget(frame, "RiskStrip");
        require(
                risk.getMessage().getString().startsWith("Hatch risk " + expected + ","),
                "The risk widget's model did not change to " + expected);
        require(
                frame.texts().stream()
                        .anyMatch(line ->
                                line.x() == risk.getX() + 88 && line.value().equals(expected)),
                "Hatch risk must be " + expected + " in the live candidate");
    }

    private static AbstractWidget widget(Playtest.Frame frame, String name) {
        return Playtest.widgets(frame.client(), AbstractWidget.class).stream()
                .filter(widget -> widget.getClass().getSimpleName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing widget: " + name));
    }
}
