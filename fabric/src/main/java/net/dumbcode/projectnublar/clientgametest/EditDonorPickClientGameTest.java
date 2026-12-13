package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.sliders;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityTypes;
import org.lwjgl.glfw.GLFW;

/**
 * F1.5 P3. Picking Wolf updates the Basic view before mouse release.
 *
 * <p>{@code f15_p3_picker} shows the amber glow around the donor picker, with Wolf available and
 * Turtle dimmed and marked "In mix".
 *
 * <p>{@code f15_p3_wolf_added} shows Wolf at 10%, the 80/10/10 DNA mix, the updated effects and
 * risk, and the "Wolf added as a donor" message.
 */
public final class EditDonorPickClientGameTest implements FabricClientGameTest {
    private static final int TURTLE_SHARE = 10;
    private static final int WOLF_SHARE = 10;
    private static final int PICKER_HALO = 12;
    private static final float SPRITE_U_TOLERANCE = 1.0e-5F;
    private static final Identifier PICKER_GLOW = Constants.modLoc("sequencer/glow_panel");
    private static final Identifier PICKER_PANEL = Constants.modLoc("sequencer/edit/panel_raised");
    private static final Identifier PICKER_SHADOW = Constants.modLoc("sequencer/edit/panel_shadow");
    private static final Identifier EFFECTS_PANEL = Constants.modLoc("sequencer/list_panel");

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
                            mixPartStarts(frame).size() == 2 && !frame.hasText("Tamability"),
                            "Wolf effects or mix part already present before its pick");
                    checkRisk(frame, "1%");
                });
                test.addDonor(2);
                test.check(EditDonorPickClientGameTest::checkOpenPicker);
                test.capture("f15_p3_picker");
                pickWolf(test);
            }
        }
    }

    private static void checkOpenPicker(Playtest.Frame frame) {
        require(
                frame.hasText("Pick a donor")
                        && frame.hasText("Turtle")
                        && frame.hasText("In mix")
                        && frame.hasText("Wolf"),
                "Picker must offer Wolf and dim Turtle as already in the mix");
        var contrast = MotionSettings.contrast();
        var panel = GuiProbe.blits(frame.client(), frame.state(), contrast.sprite(PICKER_PANEL));
        var glow = GuiProbe.blits(frame.client(), frame.state(), PICKER_GLOW);
        ScreenRectangle picker = blitBounds(panel, "picker panel");
        ScreenRectangle halo = blitBounds(glow, "picker glow");
        ScreenRectangle expected =
                new ScreenRectangle(
                        picker.left() - PICKER_HALO,
                        picker.top() - PICKER_HALO,
                        picker.width() + 2 * PICKER_HALO,
                        picker.height() + 2 * PICKER_HALO);
        require(halo.equals(expected), "Picker glow bounds " + halo + ", expected " + expected);

        // NextInputGlow's base plus half of its pulse, divided by the baked peak opacity.
        float tintAlpha = (float) ((0.3 + 0.35 * 0.5) / NextInputGlow.PEAK_OPACITY);
        int expectedAlpha = ARGB.as8BitChannel(tintAlpha);
        for (var piece : glow) {
            int actualAlpha = ARGB.alpha(piece.color());
            require(
                    actualAlpha == expectedAlpha,
                    "Picker glow alpha " + actualAlpha + ", expected " + expectedAlpha);
        }

        List<GuiElementRenderState> coveringPanels = new ArrayList<>(panel);
        coveringPanels.addAll(GuiProbe.blits(frame.client(), frame.state(), PICKER_SHADOW));
        coveringPanels.addAll(
                GuiProbe.blits(frame.client(), frame.state(), contrast.sprite(EFFECTS_PANEL)));
        checkGlowOrder(frame.state(), glow, picker, coveringPanels);
    }

    private static ScreenRectangle blitBounds(List<BlitRenderState> pieces, String name) {
        require(!pieces.isEmpty(), "Missing " + name + " blits");
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (var piece : pieces) {
            var box = piece.bounds();
            require(box != null, name + " has a fully clipped piece");
            left = Math.min(left, box.left());
            top = Math.min(top, box.top());
            right = Math.max(right, box.right());
            bottom = Math.max(bottom, box.bottom());
        }
        return new ScreenRectangle(left, top, right - left, bottom - top);
    }

    private static void checkGlowOrder(
            GuiRenderState state,
            List<BlitRenderState> glow,
            ScreenRectangle picker,
            List<GuiElementRenderState> panels) {
        List<GuiElementRenderState> layers = new ArrayList<>();
        // Minecraft assigns overlapping elements to separate layers before sorting within a layer.
        state.forEachElement(layers::add, GuiRenderState.TraverseRange.ALL);
        for (var piece : glow) {
            int glowIndex = layers.indexOf(piece);
            for (int index = glowIndex + 1; index < layers.size(); index++) {
                var later = layers.get(index);
                var box = later.bounds();
                if (box == null || !piece.bounds().overlaps(box)) {
                    continue;
                }
                // The preview panel uses fills. The picker's own row fills belong to its contents.
                boolean outsideFill =
                        later instanceof ColoredRectangleRenderState && !picker.encompasses(box);
                require(
                        !panels.contains(later) && !outsideFill,
                        "Picker glow at "
                                + piece.bounds()
                                + " is behind a panel at "
                                + box
                                + " (draw positions "
                                + glowIndex
                                + " and "
                                + index
                                + ")");
            }
        }
    }

    private static void pickWolf(Playtest test) {
        var input = test.context.getInput();
        var before = test.serverGenome();
        test.pointAtPickerRow(1);
        input.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        try {
            // Extract the first frame from the live candidate with the mouse still held.
            test.check(EditDonorPickClientGameTest::checkPickedFrame);
            test.fixture.sync();
            require(
                    before.equals(test.serverGenome()),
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
        List<Integer> starts = mixPartStarts(frame);
        require(starts.size() == 3, "Expected three separate parts in the mix bar");
        int first = starts.getFirst();
        require(
                Math.abs(starts.get(1) - first - 70) <= 1
                        && Math.abs(starts.get(2) - first - 78) <= 1,
                "Mix parts did not move to 80/10/10 before mouse release: " + starts);
    }

    private static List<Integer> mixPartStarts(Playtest.Frame frame) {
        var id = Constants.modLoc("sequencer/edit/mix_part");
        var atlas = frame.client().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        float leftU = atlas.getSprite(id).getU0();
        // Each part's three scissored colours share the same nine-slice left cap.
        return GuiProbe.blits(frame.client(), frame.state(), id).stream()
                .filter(blit ->
                        blit.x1() - blit.x0() == 1
                                && Math.abs(blit.u0() - leftU) <= SPRITE_U_TOLERANCE)
                .map(BlitRenderState::x0)
                .distinct()
                .sorted()
                .toList();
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
