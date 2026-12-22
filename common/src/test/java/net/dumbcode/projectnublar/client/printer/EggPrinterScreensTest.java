package net.dumbcode.projectnublar.client.printer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the pixels on both walls before the renderer applies the face lighting. */
final class EggPrinterScreensTest {
    private final EggPrinterScreens screens = new EggPrinterScreens(new ScreenState());
    private final RunClock running = new RunClock(0, 0, 100, true);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private void print(long tick, @Nullable DyeColor dye) {
        screens.sample(true, EggShow.PRINTING, running, dye, tick, 0);
        assertTrue(screens.paints());
    }

    @Test
    void theMetersShowTheProgressInFourCells() {
        checkMeters(0, 0, null, 0x248A2C);
        checkMeters(1, 1, null, 0x248A2C);
        checkMeters(25, 1, null, 0x248A2C);
        checkMeters(26, 2, null, 0x248A2C);
        checkMeters(100, 4, null, 0x248A2C);
    }

    @Test
    void onAGreenBodyEachOfTheFourCellsLightsInTheBrightGreen() throws IOException {
        int green = rgb(read("_shade_bright_green"), 61, 63);
        for (int cells = 1; cells <= 4; cells++) {
            checkMeters(25 * cells, cells, DyeColor.GREEN, green);
        }
    }

    private void checkMeters(long tick, int cells, @Nullable DyeColor dye, int lit) {
        print(tick, dye);
        for (int cell = 0; cell < 4; cell++) {
            int expected = cell < cells ? lit : 0x23262C;
            assertEquals(expected, screens.left.pixel(61, 63 - cell), "left " + cell);
            assertEquals(expected, screens.left.pixel(63, 63 - cell), "right " + cell);
        }
    }

    @Test
    void theRedScreenMovesOneRowEveryTenTicks() throws IOException {
        var texture = read("");
        for (int tick : List.of(0, 9, 10, 20, 30, 40)) {
            print(tick, null);
            for (int row = 0; row < 4; row++) {
                int source = 55 + (row + tick / 10) % 4;
                for (int u = 61; u <= 63; u++) {
                    assertEquals(rgb(texture, u, source), screens.left.pixel(u, 55 + row));
                }
            }
        }
    }

    @Test
    void theBlueScreenMovesOneColumnEveryTenTicks() throws IOException {
        var texture = read("");
        for (int tick : List.of(0, 9, 10, 20, 30, 40, 50)) {
            print(tick, null);
            for (int column = 0; column < 5; column++) {
                int source = 60 + (column + tick / 10) % 5;
                for (int v = 35; v <= 37; v++) {
                    assertEquals(rgb(texture, source, v), screens.right.pixel(60 + column, v));
                }
            }
        }
    }

    @Test
    void onlyOneLampIsUnlitAtATimeWhileItPrints() throws IOException {
        var lit = read("");
        var off = read("_lights_off");
        for (int tick = 0; tick <= 60; tick++) {
            print(tick, null);
            for (int lamp = 0; lamp < 6; lamp++) {
                int u = lamp % 2 == 0 ? 61 : 63;
                int v = 39 + 2 * (lamp / 2);
                var image = lamp == tick / 10 % 6 ? off : lit;
                assertEquals(rgb(image, u, v), screens.right.pixel(u, v), "tick " + tick);
            }
        }
    }

    @Test
    void nothingIsPaintedAtIdleAndWithNoPower() {
        print(10, null);
        screens.sample(true, EggShow.GHOST, RunClock.STOPPED, null, 11, 0);
        assertFalse(screens.paints());
        screens.sample(true, EggShow.PRINTING, new RunClock(11, 10, 100, false), null, 12, 0);
        assertFalse(screens.paints());
        print(13, null);
        screens.sample(false, EggShow.PRINTING, running, null, 14, 0);
        assertFalse(screens.paints());
    }

    @Test
    void aRunningClockBesideAWaitingOrABrokenEggPaintsNothing() {
        print(0, null);
        screens.sample(true, EggShow.READY, running, null, 0, 0);
        assertFalse(screens.paints());
        print(0, null);
        screens.sample(true, EggShow.NONE, running, null, 0, 0);
        assertFalse(screens.paints());
    }

    @Test
    void twoTimesInOnePrintGiveTwoPictures() {
        // The world crosses a step even though this print is only three ticks old.
        var clock = new RunClock(37, 0, 100, true);
        screens.sample(true, EggShow.PRINTING, clock, null, 39, 0);
        int red = screens.left.pixel(61, 55);
        int blue = screens.right.pixel(61, 35);
        screens.sample(true, EggShow.PRINTING, clock, null, 40, 0);
        assertNotEquals(red, screens.left.pixel(61, 55));
        assertNotEquals(blue, screens.right.pixel(61, 35));
    }

    @Test
    void theRectanglesAreThePixelsOfThePlan() {
        print(10, null);
        assertEquals(new Box(61, 55, 3, 9), screens.left.box);
        assertEquals(new Box(60, 35, 5, 9), screens.right.box);
        for (int v = 55; v <= 63; v++) {
            for (int u = 61; u <= 63; u++) {
                boolean moving = v <= 58 || v >= 60 && u != 62;
                assertEquals(moving, screens.left.pixel(u, v) != 0, u + "," + v);
            }
        }
        for (int v = 35; v <= 43; v++) {
            for (int u = 60; u <= 64; u++) {
                boolean moving = v <= 37 || (v % 2 == 1 && u % 2 == 1);
                assertEquals(moving, screens.right.pixel(u, v) != 0, u + "," + v);
            }
        }
    }

    @Test
    void eachColourIsItsPixelOfTheTexture() throws IOException {
        var texture = read("");
        checkMeters(0, 0, null, rgb(texture, 61, 63));
        assertEquals(rgb(texture, 61, 61), screens.left.pixel(61, 60));
        checkMeters(100, 4, null, rgb(texture, 61, 63));
        checkPictures(null, texture, read("_lights_off"));
    }

    @Test
    void aShadedGroupTakesTheColoursOfItsShadeFile() throws IOException {
        checkShade(DyeColor.RED, "light_orange");
        checkShade(DyeColor.YELLOW, "dark_amber");
        checkShade(DyeColor.GREEN, "bright_green");
        checkShade(DyeColor.LIGHT_BLUE, "royal_blue");
        checkShade(DyeColor.CYAN, "royal_blue");
    }

    private void checkShade(DyeColor dye, String name) throws IOException {
        String suffix = "_shade_" + name;
        checkPictures(dye, read(suffix), read(suffix + "_dark"));
    }

    private void checkPictures(@Nullable DyeColor dye, BufferedImage lit, BufferedImage dark)
            throws IOException {
        var base = read("");
        var off = read("_lights_off");
        print(0, dye);
        for (int v = 55; v <= 58; v++) {
            for (int u = 61; u <= 63; u++) {
                assertEquals(over(base, lit, u, v), screens.left.pixel(u, v));
            }
        }
        for (int v = 35; v <= 37; v++) {
            for (int u = 60; u <= 64; u++) {
                assertEquals(over(base, lit, u, v), screens.right.pixel(u, v));
            }
        }
        for (int lamp = 0; lamp < 6; lamp++) {
            int u = 61 + 2 * (lamp % 2);
            int v = 39 + 2 * (lamp / 2);
            print(10 * lamp, dye);
            assertEquals(over(off, dark, u, v), screens.right.pixel(u, v));
            print(10 * lamp + 10, dye);
            assertEquals(over(base, lit, u, v), screens.right.pixel(u, v));
        }
        checkMeters(50, 2, dye, over(base, lit, 61, 63));
    }

    private static int over(BufferedImage base, BufferedImage shade, int u, int v) {
        return rgb(shade.getRGB(u, v) >>> 24 == 0 ? base : shade, u, v);
    }

    private static int rgb(BufferedImage image, int u, int v) {
        return image.getRGB(u, v) & 0xFFFFFF;
    }

    private static BufferedImage read(String suffix) throws IOException {
        return ImageIO.read(
                EggPrinterLooksTest.ASSETS
                        .resolve("textures/block/egg_printer" + suffix + ".png")
                        .toFile());
    }
}
