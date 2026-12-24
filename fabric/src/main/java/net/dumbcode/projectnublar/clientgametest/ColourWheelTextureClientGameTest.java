package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;

/**
 * F1.5 P7. Reopening Edit and changing the wheel's brightness keep the texture count stable.
 *
 * <p>This test records texture counts and takes no screenshots. It logs the brightness that the
 * strip shows at each reopening: the closed screen's try is gone, so it is the same each time.
 */
public final class ColourWheelTextureClientGameTest implements FabricClientGameTest {
    private static final int REOPENS = 10;
    private static final double BRIGHTNESS_TOLERANCE = 0.02;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                EditColourTryClientGameTest.rig(test);
                // Warm the preview and the shipped sprites before measuring like-for-like frames.
                EditColourTryClientGameTest.openColour(test);
                int before =
                        context.computeOnClient(ColourWheelTextureClientGameTest::textureCount);
                require(before > 0, "The texture manager was empty with the colour window open");
                double start =
                        context.computeOnClient(ColourWheelTextureClientGameTest::brightness);
                Constants.LOG.info("Colour wheel: the strip starts at brightness {}", start);
                List<Integer> offsets = offsets(test.box("BrightnessStrip").height(), start);
                for (int pass = 1; pass <= REOPENS; pass++) {
                    test.scene.close();
                    EditColourTryClientGameTest.openColour(test);
                    checkStart(test, pass, start);
                    changeBrightness(test, pass, offsets.get(pass - 1), before);
                }
            }
        }
    }

    /**
     * Returns the click heights from the top of the strip, one for each reopening. The layer's own
     * colour gives the start brightness, so a step that would not move the strip is left out: the
     * steps are further apart than the tolerance on both sides, so one spare step is enough.
     */
    private static List<Integer> offsets(int height, double start) {
        List<Integer> offsets =
                IntStream.rangeClosed(1, REOPENS + 1)
                        .map(step -> height * step / (REOPENS + 2))
                        .filter(offset ->
                                Math.abs(brightnessAt(offset, height) - start)
                                        > BRIGHTNESS_TOLERANCE)
                        .limit(REOPENS)
                        .boxed()
                        .toList();
        require(
                offsets.size() == REOPENS,
                "Only " + offsets.size() + " steps change the brightness " + start);
        return offsets;
    }

    private static double brightnessAt(int offset, int height) {
        return 1.0 - (double) offset / height;
    }

    /** Fails when a reopened window does not start as the first one: a closed try survived. */
    private static void checkStart(Playtest test, int pass, double start) {
        double shown = test.context.computeOnClient(ColourWheelTextureClientGameTest::brightness);
        Constants.LOG.info("Colour wheel: reopen {} shows brightness {}", pass, shown);
        require(
                shown == start,
                "Reopen " + pass + " starts at brightness " + shown + ", the first at " + start);
    }

    private static void changeBrightness(Playtest test, int pass, int offset, int before) {
        var strip = test.box("BrightnessStrip");
        double expected = brightnessAt(offset, strip.height());
        test.check(frame -> {
            checkCount(frame.client(), before, "reopen " + pass);
            require(!frame.hasText("Unapplied changes"), "A previous brightness try survived");
            require(
                    Math.abs(brightness(frame.client()) - expected) > BRIGHTNESS_TOLERANCE,
                    "Brightness already at target on reopen " + pass);
        });
        test.click(strip.left() + strip.width() / 2, strip.top() + offset);
        test.check(frame -> {
            double actual = brightness(frame.client());
            require(
                    Math.abs(actual - expected) < BRIGHTNESS_TOLERANCE,
                    "Brightness on reopen " + pass + " was " + actual + ", expected " + expected);
            require(
                    frame.hasText("Unapplied changes") && frame.count("colour_wheel_shade") == 1,
                    "The wheel did not show the brightness try on reopen " + pass);
            checkCount(frame.client(), before, "brightness change " + pass);
        });
    }

    private static double brightness(Minecraft client) {
        return Playtest.widgets(client, BrightnessStrip.class).getFirst().brightness();
    }

    private static void checkCount(Minecraft client, int before, String action) {
        int after = textureCount(client);
        require(before == after, "Textures after " + action + ": " + after + " vs " + before);
    }

    // 26.2 exposes no texture count. Read the live map only on the client thread in this test.
    private static int textureCount(Minecraft client) {
        try {
            var lookup =
                    MethodHandles.privateLookupIn(TextureManager.class, MethodHandles.lookup());
            var textures = lookup.findVarHandle(TextureManager.class, "byPath", Map.class);
            return ((Map<?, ?>) textures.get(client.getTextureManager())).size();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot count TextureManager.byPath", exception);
        }
    }
}
