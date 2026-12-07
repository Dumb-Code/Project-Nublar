package net.dumbcode.projectnublar.clientgametest;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonAlgorithm;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonAlgorithm.RawImage;
import net.fabricmc.loader.api.FabricLoader;

/**
 * The golden pictures of the F1.3 screens. A template has the name of its picture. It is the
 * smallest rectangle of the approved picture that holds all compared parts, with black around them.
 *
 * <p>Each part is compared on its own, in the saved picture itself. Fabric's {@code
 * assertScreenshotEquals} takes a new picture for each region, some ticks later, so it cannot check
 * the frame of a click or a message near its end.
 */
final class ScreenTemplate {
    /**
     * The mean squared difference that a part may have. The same screen gives the same pixels in
     * each run, so this leaves room only for a rounding of the colours. Fabric's default of 0.005
     * takes a changed digit on the chip for the same picture.
     */
    private static final TestScreenshotComparisonAlgorithm SAME_PIXELS =
            TestScreenshotComparisonAlgorithm.meanSquaredDifference(0.00005F);

    /** The parts of every picture of the Processor screen. The energy bar is not one of them. */
    static final List<ScreenPart> PROCESSOR =
            List.of(
                    new ScreenPart("panel", 1, 1, 173, 218),
                    new ScreenPart("chip", 53, 3, 118, 11),
                    new ScreenPart("filter", 17, 14, 56, 26),
                    new ScreenPart("bucket", 17, 35, 56, 26),
                    new ScreenPart("gauge", 20, 59, 18, 48),
                    new ScreenPart("fossil", 75, 14, 58, 26),
                    new ScreenPart("arrow", 79, 37, 17, 25),
                    new ScreenPart("tube", 121, 35, 50, 37),
                    new ScreenPart("grid", 54, 61, 68, 65),
                    new ScreenPart("upgrades", 133, 84, 22, 42));

    /** The event message over the bottom edge of the slate panel. */
    static final ScreenPart MESSAGE = new ScreenPart("message", 2, 125, 172, 17);

    static final ScreenPart NO_INPUT_TAB = new ScreenPart("warning", 176, 22, 52, 16);
    static final ScreenPart NO_POWER_TAB = new ScreenPart("warning", 176, 22, 57, 16);
    static final ScreenPart WRONG_FILTER_TAB = new ScreenPart("warning", 176, 22, 72, 16);

    /** The parts of every picture of the crafting table. */
    static final List<ScreenPart> CRAFTING =
            List.of(
                    new ScreenPart("panel", 1, 1, 173, 164),
                    new ScreenPart("recipe", 29, 16, 54, 54),
                    new ScreenPart("result", 119, 30, 26, 26));

    private ScreenTemplate() {
        throw new AssertionError("No instances");
    }

    /**
     * Compares the parts of a saved picture with its template. Each different part is logged and
     * kept for {@link ClientGameTestScreenshots#reportMismatches}, so that the test goes on and
     * saves its other pictures.
     */
    static void compare(
            ClientGameTestContext context, String name, Path picture, List<Part> parts) {
        Region frame = frame(parts);
        try (NativeImage taken = read(picture);
                NativeImage template = read(templatePath(name))) {
            if (template.getWidth() != frame.width() || template.getHeight() != frame.height()) {
                throw new IllegalStateException(
                        "The template of " + name + " does not have the size of " + frame);
            }
            for (Part part : parts) {
                Pixels expected = Pixels.of(template, part.region(), frame.x(), frame.y());
                Pixels found = Pixels.of(taken, part.region(), 0, 0);
                if (SAME_PIXELS.findColor(found, expected) == null) {
                    ClientGameTestScreenshots.recordMismatch(
                            context,
                            name + " (" + part.suffix() + ")",
                            new AssertionError(
                                    "The part " + part + " of " + picture + " is different"));
                }
            }
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot compare " + name, failure);
        }
    }

    private static Path templatePath(String name) {
        // A missing template must fail: the picture under test must never become its own template.
        return FabricLoader.getInstance()
                .getModContainer(Constants.MODID)
                .flatMap(mod -> mod.findPath("templates/" + name + ".png"))
                .orElseThrow(() -> new IllegalStateException("Missing the template of " + name));
    }

    private static NativeImage read(Path file) throws IOException {
        try (InputStream stream = Files.newInputStream(file)) {
            return NativeImage.read(stream);
        }
    }

    /** Returns the smallest rectangle that holds all parts. */
    private static Region frame(List<Part> parts) {
        List<Region> regions = parts.stream().map(Part::region).toList();
        int left = regions.stream().mapToInt(Region::x).min().orElseThrow();
        int top = regions.stream().mapToInt(Region::y).min().orElseThrow();
        int right = regions.stream().mapToInt(part -> part.x() + part.width()).max().orElseThrow();
        int bottom =
                regions.stream().mapToInt(part -> part.y() + part.height()).max().orElseThrow();
        return new Region(left, top, right - left, bottom - top);
    }

    /**
     * A part of a screen that its template fixes.
     *
     * @param name the name of the part in a failure
     * @param x the left edge in GUI pixels from the panel's corner
     * @param y the top edge in GUI pixels from the panel's corner
     * @param width the width in GUI pixels
     * @param height the height in GUI pixels
     */
    record ScreenPart(String name, int x, int y, int width, int height) {
        /** Returns the part in window pixels, for a panel corner in GUI pixels and a GUI scale. */
        Part inWindow(ProcessorScene.Point corner, int scale) {
            return new Part(
                    this.name,
                    new Region(
                            (corner.x() + this.x) * scale,
                            (corner.y() + this.y) * scale,
                            this.width * scale,
                            this.height * scale));
        }
    }

    /** The colours of one part of an image, in the form that Fabric's algorithm reads. */
    private record Pixels(int width, int height, int[] data) implements RawImage<int[]> {
        static Pixels of(NativeImage image, Region region, int originX, int originY) {
            int[] data = new int[region.width() * region.height()];
            for (int y = 0; y < region.height(); y++) {
                for (int x = 0; x < region.width(); x++) {
                    data[y * region.width() + x] =
                            image.getPixel(region.x() - originX + x, region.y() - originY + y);
                }
            }
            return new Pixels(region.width(), region.height(), data);
        }
    }
}
