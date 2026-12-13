package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditToHatchClientGameTest.BASE_LAYER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * F1.5 P9. A roll lasts until the screen closes or Apply saves it. A drive preset loads as a try.
 *
 * <p>{@code f15_p9_colour_window} shows the raised window over the gene grid, the large wheel,
 * brightness strip and layer list, with the whole Brachiosaurus preview shifted right.
 *
 * <p>{@code f15_p9_preset_loaded} shows Preset 1 selected in the list, the red Base pick back on
 * the wheel, "Unapplied changes" beside Apply and the tinted preview fully visible on the right.
 */
public final class EditColourTryClientGameTest implements FabricClientGameTest {
    private static final String BADGE = "Unapplied changes";
    private static final String PRESET = "Preset 1";
    private static final int PRESET_ROW_HEIGHT = 11;
    private static final int RGB_ROUND_TRIP_TOLERANCE = 1;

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
                discardRoll(test);
                DinoData saved = saveBaseColour(test);
                DinoData rolled = applyRoll(test, saved);
                loadPreset(test, saved, rolled);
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
