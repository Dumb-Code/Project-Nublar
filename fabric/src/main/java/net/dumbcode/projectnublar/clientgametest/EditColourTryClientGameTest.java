package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditToHatchClientGameTest.BASE_LAYER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * F1.5 P9. A roll lasts until the screen closes or Apply saves it. A drive preset loads as a try.
 *
 * <p>{@code f15_p9_colour_window} shows the raised window over the gene grid, the large wheel,
 * brightness strip and layer list, with the whole Brachiosaurus preview shifted right.
 *
 * <p>{@code f15_p9_preset_loaded} shows Preset 1 selected in the list, the red Base pick back on
 * the wheel, "Unapplied changes" beside Apply and the tinted preview fully visible on the right.
 *
 * <p>{@code f114_colour_handles_0} and {@code f114_colour_handles_100} show the three colour
 * sliders with their white handles at the left and at the right end: each handle stands between the
 * row of its own name and value and the row of the next one, and covers no part of a letter (P37).
 *
 * <p>{@code f114_colour_male_layer} shows the Tyrannosaurus with the gender on Random and the layer
 * "Feet" selected: the preview is the male, with his dark feet. {@code f114_colour_shared_layer}
 * shows the layer "Belly" selected: the preview is the female again (P54).
 */
public final class EditColourTryClientGameTest implements FabricClientGameTest {
    private static final String BADGE = "Unapplied changes";
    private static final String PRESET = "Preset 1";
    private static final int PRESET_ROW_HEIGHT = 11;
    private static final int RGB_ROUND_TRIP_TOLERANCE = 1;

    /** The width of a colour slider: no other share slider of the page has it. */
    private static final int COLOUR_SLIDER_WIDTH = 68;

    private static final int COLOUR_SLIDERS = 3;

    /** The right edge of a value text, from the left edge of its slider. */
    private static final int VALUE_RIGHT = 96;

    /** A line of text with its shadow. */
    private static final int TEXT_HEIGHT = 9;

    /** The place of a layer's name in its row, and the row's height. */
    private static final int LAYER_NAME_X = 12;

    private static final int LAYER_NAME_Y = 2;
    private static final int LAYER_ROW_HEIGHT = 11;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                rig(test);
                openColour(test);
                test.capture("f15_p9_colour_window");
                checkHandles(test);
                discardRoll(test);
                DinoData saved = saveBaseColour(test);
                DinoData rolled = applyRoll(test, saved);
                loadPreset(test, saved, rolled);
                checkShownSex(test);
            }
        }
    }

    static void rig(Playtest test) {
        var base = EntityInit.BRACHIOSAURUS.get();
        var drive = Playtest.sample(EditToHatchClientGameTest.colourDrive(), base, 1.0);
        test.place(drive.withHatch(base), Playtest.genome(base));
    }

    static void openColour(Playtest test) {
        test.openEdit();
        test.named("Advanced");
        test.gene(GeneInit.COLOR.get());
        test.check(frame ->
                require(
                        frame.hasText("Layers") && frame.count("colour_wheel") == 1,
                        "The colour window did not open"));
    }

    /** P37: with a slider at either end, no handle of the colour sliders touches a text. */
    private static void checkHandles(Playtest test) {
        // The base layer is always solid: its opacity slider does not move.
        selectLayer(test, "Belly");
        for (int percent : List.of(0, 100)) {
            for (int index = 0; index < COLOUR_SLIDERS; index++) {
                int slider = index;
                ScreenRectangle box =
                        test.context.computeOnClient(
                                client -> colourSliders(client).get(slider).getRectangle());
                int past = box.width() / 2 + 2;
                F14dSequencerClientGameTest.drag(
                        test,
                        GLFW.GLFW_MOUSE_BUTTON_LEFT,
                        box.left() + box.width() / 2,
                        box.top() + box.height() / 2,
                        percent == 0 ? -past : past);
            }
            test.check(frame -> requireClearHandles(frame, percent));
            test.capture("f114_colour_handles_" + percent);
        }
        // The next step starts with no try: the closed screen drops this one.
        test.scene.close();
        openColour(test);
    }

    private static List<ShareSlider> colourSliders(Minecraft client) {
        List<ShareSlider> sliders =
                EditGatesClientGameTest.sliders(client).stream()
                        .filter(slider -> slider.getWidth() == COLOUR_SLIDER_WIDTH)
                        .toList();
        require(
                sliders.size() == COLOUR_SLIDERS,
                "Expected " + COLOUR_SLIDERS + " colour sliders, found " + sliders.size());
        return sliders;
    }

    private static void requireClearHandles(Playtest.Frame frame, int percent) {
        List<ShareSlider> sliders = colourSliders(frame.client());
        int left = sliders.getFirst().getX();
        List<ScreenRectangle> texts =
                frame.texts().stream()
                        .map(text -> boxOf(frame.client(), text))
                        .filter(box -> box.left() == left || box.right() == left + VALUE_RIGHT)
                        .filter(box ->
                                box.bottom() > sliders.getFirst().getY() - TEXT_HEIGHT
                                        && box.top() <= sliders.getLast().getBottom() + TEXT_HEIGHT)
                        .toList();
        require(
                texts.size() >= 2 * COLOUR_SLIDERS,
                "Expected a name and a value for each colour slider, found " + texts);
        var handles =
                GuiProbe.blits(
                        frame.client(),
                        frame.state(),
                        Constants.modLoc("sequencer/edit/share_handle"));
        for (ShareSlider slider : sliders) {
            require(
                    slider.value() == percent,
                    "A colour slider stands at " + slider.value() + " %, not " + percent);
            var own =
                    handles.stream()
                            .map(blit -> blit.bounds())
                            .filter(box -> box != null && slider.getRectangle().overlaps(box))
                            .toList();
            require(own.size() == 1, "A colour slider draws " + own.size() + " handles");
            for (ScreenRectangle text : texts) {
                require(
                        !own.getFirst().overlaps(text),
                        "At "
                                + percent
                                + " % the handle at "
                                + own.getFirst()
                                + " touches the text at "
                                + text);
            }
        }
    }

    private static ScreenRectangle boxOf(Minecraft client, DrawnText text) {
        return new ScreenRectangle(
                text.x(), text.y(), client.font.width(text.value()), TEXT_HEIGHT);
    }

    /**
     * P54: with the gender on Random, a layer that only the male has shows the male, and a layer of
     * both sexes shows the female, as with no layer chosen. The genome keeps its Random.
     */
    private static void checkShownSex(Playtest test) {
        test.scene.close();
        var rex = EntityInit.TYRANNOSAURUS_REX.get();
        var drive = Playtest.sample(EditToHatchClientGameTest.colourDrive(), rex, 1.0);
        test.load(drive.withHatch(rex), Playtest.genome(rex));
        DinoData stored = test.serverGenome();
        require(stored.genderChoice() == GenderChoice.RANDOM, "Expected a Random gender");
        openColour(test);
        waitForSex(test, false, "the first layer");
        selectLayer(test, "Feet");
        waitForSex(test, true, "Feet");
        test.capture("f114_colour_male_layer");
        selectLayer(test, "Belly");
        waitForSex(test, false, "Belly");
        test.capture("f114_colour_shared_layer");
        selectLayer(test, "Yellow");
        waitForSex(test, true, "Yellow");
        test.escape();
        waitForSex(test, false, "the closed colour window");
        require(stored.equals(test.serverGenome()), "A click on a layer changed the genome");
    }

    /** Clicks the row of a layer in the colour window. Its list does not scroll. */
    private static void selectLayer(Playtest test, String layer) {
        ScreenRectangle list = test.box("LayerList");
        List<String> names =
                test.context.computeOnClient(client ->
                        Playtest.frame(client).texts().stream()
                                // A row draws its name from the row's own corner.
                                .filter(text ->
                                        text.x() == LAYER_NAME_X && text.y() == LAYER_NAME_Y)
                                .map(DrawnText::value)
                                .toList());
        int row = names.indexOf(layer);
        require(
                row >= 0 && names.size() * LAYER_ROW_HEIGHT <= list.height(),
                "The layer " + layer + " is not in view in " + names);
        test.click(
                list.left() + LAYER_NAME_X,
                list.top() + row * LAYER_ROW_HEIGHT + LAYER_ROW_HEIGHT / 2);
    }

    private static void waitForSex(Playtest test, boolean male, String layer) {
        try {
            test.context.waitFor(client -> showsMaleRex(client) == male);
        } catch (AssertionError timeout) {
            throw new IllegalStateException(
                    "With " + layer + " the preview is not the " + (male ? "male" : "female"),
                    timeout);
        }
    }

    private static boolean showsMaleRex(Minecraft client) {
        var animal =
                EditPreviewClientGameTest.preview(Playtest.frame(client)).entities().getFirst();
        var state = (LivingEntityRenderState) animal.renderState();
        require(
                state.entityType == EntityInit.TYRANNOSAURUS_REX.get(),
                "The preview shows " + state.entityType);
        return Boolean.TRUE.equals(state.getGeckolibData(DinosaurRenderer.MALE));
    }

    private static void discardRoll(Playtest test) {
        DinoData original = test.serverGenome();
        require(original.layerColours().isEmpty(), "Expected an uncoloured genome");
        roll(test, original);
        test.scene.close();
        require(original.equals(test.serverGenome()), "Closing saved an unapplied roll");
        test.openEdit();
        test.syncGenome(original::equals);
        test.check(frame -> require(!frame.hasText(BADGE), "The roll survived reopening Edit"));
        test.named("Advanced");
    }

    private static int roll(Playtest test, DinoData before) {
        test.check(frame -> require(!frame.hasText(BADGE), "A try already awaits Apply"));
        int previous = test.context.computeOnClient(EditColourTryClientGameTest::baseRgb);
        test.named("Random");
        test.context.waitFor(client -> Playtest.frame(client).hasText(BADGE));
        int rolled = test.context.computeOnClient(EditColourTryClientGameTest::baseRgb);
        require(rolled != previous, "Random left the Base colour unchanged at " + previous);
        require(before.equals(test.serverGenome()), "Random changed the genome before Apply");
        return rolled;
    }

    private static DinoData saveBaseColour(Playtest test) {
        EditToHatchClientGameTest.applyBaseColour(test);
        DinoData saved = test.serverGenome();
        test.gene(GeneInit.COLOR.get());
        var base = EntityInit.BRACHIOSAURUS.get();
        require(serverDrive(test).colourPresets(base).isEmpty(), "Apply created a preset");
        test.named("Save preset");
        test.context.waitFor(client -> Playtest.frame(client).hasText(PRESET));
        var presets = serverDrive(test).colourPresets(base);
        require(
                presets.equals(List.of(saved.layerColours())),
                "Expected just the applied Base colours on the drive, found " + presets);
        require(saved.equals(test.serverGenome()), "Save preset changed the genome");
        return saved;
    }

    private static DriveData serverDrive(Playtest test) {
        return test.world
                .getServer()
                .computeOnServer(server -> {
                    var machine = SequencerScreensClientGameTest.sequencer(server.overworld());
                    return DriveData.fromStack(machine.getItem(SequencerMachine.SLOT_STORAGE));
                });
    }

    private static DinoData applyRoll(Playtest test, DinoData saved) {
        int expectedRgb = roll(test, saved);
        test.named("Apply");
        test.syncGenome(genome -> {
            var colour = genome.layerColours().get(BASE_LAYER);
            return colour != null
                    && colour.equals(LayerColour.of(colour.rgb()))
                    && matchesRgb(colour.rgb(), expectedRgb);
        });
        DinoData rolled = test.serverGenome();
        require(!rolled.equals(saved), "Apply did not replace the saved Base colour");
        test.check(frame -> require(!frame.hasText(BADGE), "The applied roll still shows a try"));
        return rolled;
    }

    private static void loadPreset(Playtest test, DinoData saved, DinoData rolled) {
        var list = test.box("PresetList");
        test.click(list.left() + list.width() / 2, list.top() + PRESET_ROW_HEIGHT / 2);
        int expected = saved.layerColours().get(BASE_LAYER).rgb();
        test.check(frame -> {
            require(frame.hasText(PRESET) && frame.hasText(BADGE), "Preset 1 made no try");
            int actual = baseRgb(frame.client());
            require(
                    matchesRgb(actual, expected),
                    "Preset 1 showed " + actual + ", expected " + expected);
        });
        test.capture("f15_p9_preset_loaded");
        require(rolled.equals(test.serverGenome()), "Loading Preset 1 committed it before Apply");
        test.named("Apply");
        test.syncGenome(saved::equals);
        test.check(frame -> require(!frame.hasText(BADGE), "The applied preset still shows a try"));
    }

    // The Base layer stays selected. Recover its RGB from the live tools, independently of sync.
    private static int baseRgb(Minecraft client) {
        var wheel = Playtest.widgets(client, ColourWheel.class).getFirst();
        var strip = Playtest.widgets(client, BrightnessStrip.class).getFirst();
        float hue = (float) wheel.hue();
        float saturation = (float) wheel.saturation();
        return Mth.hsvToRgb(hue, saturation, (float) strip.brightness()) & LayerColour.MAX_RGB;
    }

    // The wheel's HSV comes from integer RGB. Minecraft's conversion truncates each channel.
    private static boolean matchesRgb(int actual, int expected) {
        return Math.abs(ARGB.red(actual) - ARGB.red(expected)) <= RGB_ROUND_TRIP_TOLERANCE
                && Math.abs(ARGB.green(actual) - ARGB.green(expected)) <= RGB_ROUND_TRIP_TOLERANCE
                && Math.abs(ARGB.blue(actual) - ARGB.blue(expected)) <= RGB_ROUND_TRIP_TOLERANCE;
    }
}
