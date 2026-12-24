package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.invoke.MethodHandles;
import java.util.Map;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

/**
 * F1.5 P7. Reopening Edit and changing the wheel's brightness keep the texture count stable.
 *
 * <p>This test records texture counts and takes no screenshots.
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
                int before = context.computeOnClient(client -> textures(client).size());
                require(before > 0, "The texture manager was empty with the colour window open");
                for (int pass = 1; pass <= REOPENS; pass++) {
                    test.scene.close();
                    EditColourTryClientGameTest.openColour(test);
                    changeBrightness(test, pass, before);
                }
            }
        }
    }

    private static void changeBrightness(Playtest test, int pass, int before) {
        var strip = test.box("BrightnessStrip");
        int step = strip.height() / (REOPENS + 1);
        int place = strip.height() * pass / (REOPENS + 1);
        // The animal's own colour can have the brightness of a step: then half a step beside it.
        double start = test.scene.context.computeOnClient(client -> brightness(client));
        boolean isTaken =
                Math.abs(1.0 - (double) place / strip.height() - start) <= BRIGHTNESS_TOLERANCE;
        int offset = isTaken ? place - step / 2 : place;
        double expected = 1.0 - (double) offset / strip.height();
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
        int after = textures(client).size();
        require(before == after, "Textures after " + action + ": " + after + " vs " + before);
    }

    /**
     * Returns the live map of every registered texture. 26.2 has no public way to it, and {@link
     * TextureManager#getTexture} registers a name that it does not know. Client thread only.
     */
    @SuppressWarnings("unchecked") // The type of the field.
    static Map<Identifier, AbstractTexture> textures(Minecraft client) {
        try {
            var lookup =
                    MethodHandles.privateLookupIn(TextureManager.class, MethodHandles.lookup());
            var textures = lookup.findVarHandle(TextureManager.class, "byPath", Map.class);
            return (Map<Identifier, AbstractTexture>) textures.get(client.getTextureManager());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot read TextureManager.byPath", exception);
        }
    }
}
