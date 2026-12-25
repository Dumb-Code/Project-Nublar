package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

/**
 * F1.7 P3. The Egg Printer in its dyes. The scene gives each colour through the printer's save data
 * ({@link EggPrinterScene#load}); the server GameTests click with the dyes themselves.
 *
 * <p>What to look for. In each {@code f17_p03_sheet_...} the approved sheet is on the left, and the
 * game's pictures are on the right in the same places under the same names:
 *
 * <ul>
 *   <li>{@code sheet_body_power}: the shell has each colour, the lid's frame and the lights keep
 *       theirs. The approved printers hold an egg; the game's idle ones show the ghost egg.
 *   <li>{@code sheet_body_no_power}: the same printers dark, with grey lights.
 *   <li>{@code sheet_glass}: the glass of the shut lid has each colour, over a full egg. The egg's
 *       stamp shows through each glass.
 *   <li>{@code f17_p03_large_unlit}: the gray and the black printer with no power, large, from the
 *       front. Their dark lamps come close to the shell; the lead decides whether they are plain
 *       enough.
 *   <li>{@code f17_p03_lights_<dye>_idle} and {@code _printing}: red, yellow, green, light blue and
 *       cyan. The light that would vanish in the shell has its other shade: light orange, dark
 *       amber, bright green and royal blue (two times).
 *   <li>{@code f17_p03_dyed_pair_front} and {@code _above}: an orange printer with blue glass, idle
 *       on the left and at rest after a stopped print on the right. The renderer draws both. The
 *       colours are the same and the glass is equally solid.
 *   <li>{@code f17_p03_dyed_screen}: that printer with its screen open: the lid is up over the
 *       ghost egg.
 *   <li>{@code f17_p03_dyed_egg_printing} and {@code _waiting}: the printed egg behind the blue
 *       glass, then under the open lid with its own colours.
 *   <li>{@code f17_p03_green_fade}: a green printer in the middle of a power loss. The meters and
 *       the green lamp are half lit in bright green, with no spot of the ordinary green.
 *   <li>{@code f17_p03_port_<dye>}: the back; the copper port and its dark frame look the same on
 *       every dye.
 * </ul>
 *
 * <p>Code checks, besides the pair of {@link EggPrinterScene#comparePair}: the shade of a light on
 * the five dyes, idle and at work; the green of the fade; the port's two colours on every dye.
 */
public final class EggPrinterDyesClientGameTest implements FabricClientGameTest {
    private static final String BODY_SHEET = "2026-12-08-dyes-egg-printer.png";
    private static final String GLASS_SHEET = "2026-12-08-dyes-egg-printer-glass.png";
    private static final MachineDye ORANGE_AND_BLUE =
            new MachineDye(DyeColor.ORANGE, DyeColor.BLUE);

    /** A full egg, and enough of the print left for a picture. */
    private static final int NEAR_END_TICKS = EggPrinterScene.PRINT_TICKS * 99 / 100;

    private static final int PRINTING_TICKS = EggPrinterScene.PRINT_TICKS * 2 / 5;

    /** The lamps blink one after the other, each for 10 ticks; the first one is never read here. */
    private static final int LAMP_ROUND_TICKS = 60;

    private static final int IN_FIRST_LAMP = 5;

    /** The game's shade of a north face, and none, as on a glowing face. */
    private static final double[] FACE_SHADES = {0.8, 1};

    private static final int PORT_TOLERANCE = 10;
    private static final int POWER_LOSS_TIMEOUT_TICKS = 40;
    private static final double MOST_FADE_LIGHT = 0.65;
    private static final double LEAST_FADE_LIGHT = 0.25;

    /**
     * The least part of the bright green's green over red. The bright green has 0.8 of it on a
     * shaded face; the ordinary green has 0.67 at most, on a face with no shade.
     */
    private static final double SHADE_GREEN = 0.72;

    /** A lit texel of a meter, and the green lamp. */
    private static final Vec3 METER = EggPrinterScene.leftWall(61, 63);

    private static final Vec3 GREEN_LAMP = EggPrinterScene.rightWall(61, 41);

    /** Green over red of the bright green: of the meter's texel and of the lamp's. */
    private static final int METER_GREEN = 0xFF - 0x44;

    private static final int LAMP_GREEN = 0xFF - 0x3B;

    /** A light of each of the five dyes, with the painted colour and the one of its shade file. */
    private static final List<ShadedLight> SHADED_LIGHTS =
            List.of(
                    new ShadedLight(
                            DyeColor.RED, EggPrinterScene.leftWall(62, 57), 0xA82929, 0xFF8C51),
                    new ShadedLight(
                            DyeColor.YELLOW, EggPrinterScene.rightWall(63, 41), 0xCC921B, 0xB03809),
                    new ShadedLight(DyeColor.GREEN, METER, 0x248A2C, 0x44FF56),
                    new ShadedLight(
                            DyeColor.LIGHT_BLUE,
                            EggPrinterScene.rightWall(62, 36),
                            0x44A5C3,
                            0x104BA1),
                    new ShadedLight(
                            DyeColor.CYAN, EggPrinterScene.rightWall(62, 36), 0x44A5C3, 0x104BA1));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            try (Restore _ = scene.studio(EggPrinterScene.SHEET_WINDOW)) {
                scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.SHEET);
                showBodies(scene, true);
                showBodies(scene, false);
                showGlass(scene);
                scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.FRONT);
                showLargeUnlit(scene);
                SHADED_LIGHTS.forEach(light -> showShade(scene, light));
                showFade(scene);
                showPorts(scene);
                scene.comparePair("f17_p03_dyed", ORANGE_AND_BLUE);
                showDyedEgg(scene);
            }
        }
    }

    private static MachineDye body(DyeColor colour) {
        return new MachineDye(colour, null);
    }

    private static void showBodies(EggPrinterScene scene, boolean powered) {
        String look = powered ? "power" : "no_power";
        List<Path> pictures = new ArrayList<>();
        for (DyeColor colour : PictureSheet.DYE_ORDER) {
            scene.loadIdle(powered, body(colour));
            pictures.add(
                    scene.picture("f17_p03_body_" + PictureSheet.dyeName(colour) + "_" + look));
        }
        PictureSheet.dyes(BODY_SHEET, "f17_p03_sheet_body_" + look, pictures);
    }

    private static void showGlass(EggPrinterScene scene) {
        List<Path> pictures = new ArrayList<>();
        for (DyeColor colour : PictureSheet.DYE_ORDER) {
            scene.loadPrint(
                    EntityInit.GALLIMIMUS.get(), NEAR_END_TICKS, new MachineDye(null, colour));
            pictures.add(scene.picture("f17_p03_glass_" + PictureSheet.dyeName(colour)));
        }
        PictureSheet.dyes(GLASS_SHEET, "f17_p03_sheet_glass", pictures);
    }

    private static void showLargeUnlit(EggPrinterScene scene) {
        scene.loadIdle(false, body(DyeColor.GRAY));
        Path gray = scene.picture("f17_p03_front_gray_no_power");
        scene.loadIdle(false, body(DyeColor.BLACK));
        Path black = scene.picture("f17_p03_front_black_no_power");
        PictureSheet.beside(gray, "f17_p03_large_unlit", Pictures.read(gray), Pictures.read(black));
    }

    /** Requires the other shade of a light, idle and while it glows in a print. */
    private static void showShade(EggPrinterScene scene, ShadedLight light) {
        String name = "f17_p03_lights_" + light.dye().getName();
        scene.loadIdle(true, body(light.dye()));
        requireShade(scene, light, scene.picture(name + "_idle"));

        scene.loadPrint(EntityInit.GALLIMIMUS.get(), PRINTING_TICKS, body(light.dye()));
        try (Restore _ = scene.frames.freeze()) {
            long shown =
                    Math.ceilDiv(scene.frames.gameTime(), LAMP_ROUND_TICKS) * LAMP_ROUND_TICKS
                            + IN_FIRST_LAMP;
            requireShade(scene, light, scene.pictureAt(name + "_printing", shown));
        }
    }

    private static void requireShade(EggPrinterScene scene, ShadedLight light, Path picture) {
        int found = scene.colourAt(Pictures.read(picture), light.place());
        int toShade = distance(found, light.shade());
        int toPainted = distance(found, light.painted());
        EggPrinterScene.checkGuessedLimit(
                toShade < toPainted,
                String.format(
                        Locale.ROOT,
                        "%s: the light is %06x, %d from its shade and %d from the painted colour",
                        picture,
                        found,
                        toShade,
                        toPainted));
    }

    /** Returns the least distance of a pixel from a colour in one of the {@link #FACE_SHADES}. */
    private static int distance(int pixel, int colour) {
        int least = Integer.MAX_VALUE;
        for (double shade : FACE_SHADES) {
            int red = (int) (((colour >> 16) & 0xFF) * shade);
            int green = (int) (((colour >> 8) & 0xFF) * shade);
            int blue = (int) ((colour & 0xFF) * shade);
            least = Math.min(least, Difference.distance(pixel, red << 16 | green << 8 | blue));
        }
        return least;
    }

    private static void showFade(EggPrinterScene scene) {
        scene.loadIdle(true, body(DyeColor.GREEN));
        try (Restore _ = scene.frames.freeze()) {
            scene.change(printer -> printer.getEnergyStorage().setEnergy(0));
            scene.frames.stepUntil(
                    machine -> !machine.isPowered(), POWER_LOSS_TIMEOUT_TICKS, "The power loss");
            long flip =
                    scene.world
                            .getServer()
                            .computeOnServer(server ->
                                    EggPrinterScene.printer(server.overworld())
                                            .powerFlipGameTime());
            scene.frames.awaitFlip(false, flip);
            int age = 0;
            double light;
            do {
                age++;
                require(age < ScreenTimes.TURN_OFF, "The housing never fades");
                light = housingLight(scene, flip, age);
            } while (light > MOST_FADE_LIGHT);
            require(light >= LEAST_FADE_LIGHT, "The housing went dark in one step, to " + light);
            BufferedImage picture =
                    Pictures.read(scene.pictureAt("f17_p03_green_fade", flip + age));
            requireBrightGreen(scene, picture, METER, METER_GREEN * light);
            requireBrightGreen(scene, picture, GREEN_LAMP, LAMP_GREEN * light);
        }
        // A dyed printer never goes to the block model, also with no power.
        scene.await(printer -> !printer.isPowered() && EggPrinterScene.animated(printer));
    }

    private static double housingLight(EggPrinterScene scene, long flip, int age) {
        return scene.frames.frame(
                ScreenFrames.frameTime(flip, age),
                (machine, screens) -> (double) screens.housingLight());
    }

    private static void requireBrightGreen(
            EggPrinterScene scene, BufferedImage picture, Vec3 place, double fullGreen) {
        int found = scene.colourAt(picture, place);
        int green = ((found >> 8) & 0xFF) - ((found >> 16) & 0xFF);
        EggPrinterScene.checkGuessedLimit(
                green >= SHADE_GREEN * fullGreen,
                String.format(
                        Locale.ROOT,
                        "The fading light at %s is %06x, green over red by %d, at least %.0f",
                        place,
                        found,
                        green,
                        SHADE_GREEN * fullGreen));
    }

    /** Requires the port's copper and its frame to look on every dye as on the undyed printer. */
    private static void showPorts(EggPrinterScene scene) {
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.BACK);
        int copper = 0;
        int frame = 0;
        for (DyeColor colour : PictureSheet.DYE_ORDER) {
            scene.loadIdle(true, body(colour));
            Path file = scene.picture("f17_p03_port_" + PictureSheet.dyeName(colour));
            BufferedImage picture = Pictures.read(file);
            int copperHere = scene.colourAt(picture, EggPrinterScene.PORT_COPPER);
            int frameHere = scene.colourAt(picture, EggPrinterScene.PORT_FRAME);
            if (colour == null) {
                copper = copperHere;
                frame = frameHere;
            }
            EggPrinterScene.checkGuessedLimit(
                    Difference.distance(copper, copperHere) <= PORT_TOLERANCE
                            && Difference.distance(frame, frameHere) <= PORT_TOLERANCE,
                    String.format(
                            Locale.ROOT,
                            "%s: the port is %06x in %06x, undyed %06x in %06x, at most %d apart",
                            file,
                            copperHere,
                            frameHere,
                            copper,
                            frame,
                            PORT_TOLERANCE));
        }
    }

    private static void showDyedEgg(EggPrinterScene scene) {
        scene.loadIdle(true, ORANGE_AND_BLUE);
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.SHEET);
        try (Restore _ = scene.openBehindWorld()) {
            scene.awaitOpenLid();
            scene.picture("f17_p03_dyed_screen");
        }
        scene.loadPrint(EntityInit.GALLIMIMUS.get(), NEAR_END_TICKS, ORANGE_AND_BLUE);
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.SHEET);
        scene.picture("f17_p03_dyed_egg_printing");
        scene.loadEgg(EntityInit.GALLIMIMUS.get(), ORANGE_AND_BLUE);
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.SHEET);
        scene.picture("f17_p03_dyed_egg_waiting");
    }

    /**
     * A light that would vanish in the shell of a dye.
     *
     * @param dye the shell's colour
     * @param place the middle of one of the light's texels
     * @param painted the texel's colour on every other shell, as {@code 0xRRGGBB}
     * @param shade the texel's colour on this shell, as {@code 0xRRGGBB}
     */
    private record ShadedLight(DyeColor dye, Vec3 place, int painted, int shade) {}
}
