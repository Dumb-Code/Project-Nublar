package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Charge;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Gear;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Message;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Winch;
import net.dumbcode.projectnublar.client.vehicle.GaugeLayout.Gauge;
import net.dumbcode.projectnublar.client.vehicle.GaugeLayout.Sprite;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The files of the driver's gauge. A missing GUI sprite draws the purple-black "missing" texture
 * without a crash, and a sheet of another size draws a wrong needle.
 */
class VehicleHudSpritesTest {
    private static final String FOLDER = "/assets/projectnublar/textures/gui/sprites/vehicle_hud";

    /** Every sprite that the gauge can draw, with the gauge that is the smallest one to do so. */
    private static final Map<Sprite, Gauge> SPRITES = new HashMap<>();

    @BeforeAll
    static void drawEveryState() {
        TestBootstrap.ensure();
        for (VehicleKind kind : VehicleKind.values()) {
            for (int guiWidth : new int[] {640, 320}) {
                GaugeLayout layout = new GaugeLayout(GaugeLayoutTest.font());
                layout.fit(kind, guiWidth, 360);
                Gauge gauge = Gauge.of(kind, guiWidth);
                for (boolean lights : new boolean[] {false, true}) {
                    for (Charge charge : Charge.values()) {
                        for (Winch winch : Winch.values()) {
                            draw(layout, gauge, lights, charge, winch);
                        }
                    }
                }
            }
        }
    }

    private static void draw(
            GaugeLayout layout, Gauge gauge, boolean lights, Charge charge, Winch winch) {
        Dashboard shown = new Dashboard();
        shown.lights = lights;
        shown.handbrake = true;
        shown.drift = charge;
        shown.winch = winch;
        shown.message = Message.STALL;
        for (Gear gear : new Gear[] {Gear.DRIVE, Gear.REVERSE}) {
            shown.gear = gear;
            // The letter pops by one pixel, by two and by none.
            for (long millis : new long[] {0, 40, 80, 1000}) {
                layout.show(shown, (gear == Gear.DRIVE ? 0 : 2000) + millis, 0, false);
                for (int i = 0; i < layout.size(); i++) {
                    Sprite sprite = layout.item(i).sprite;
                    if (sprite != null) {
                        SPRITES.merge(sprite, gauge, (a, b) -> a.width < b.width ? a : b);
                    }
                }
            }
        }
    }

    @Test
    void theGaugeDrawsEveryFileAndEverySpriteHasItsFile() throws IOException, URISyntaxException {
        TreeSet<String> drawn =
                SPRITES.keySet().stream()
                        .map(sprite -> sprite.id().getPath().replace("vehicle_hud/", "") + ".png")
                        .collect(Collectors.toCollection(TreeSet::new));
        TreeSet<String> files;
        try (Stream<Path> paths = Files.list(folder())) {
            files =
                    paths.map(path -> path.getFileName().toString())
                            .collect(Collectors.toCollection(TreeSet::new));
        }
        assertEquals(files, drawn);
    }

    @Test
    void everyFileHasTheSizeThatTheGaugeCountsOn() throws IOException, URISyntaxException {
        for (Sprite sprite : SPRITES.keySet()) {
            String name = sprite.id().getPath().replace("vehicle_hud/", "") + ".png";
            var image = ImageIO.read(new File(folder().toFile(), name));
            assertEquals(sprite.width(), image.getWidth(), name);
            assertEquals(sprite.height(), image.getHeight(), name);
        }
    }

    @Test
    void everySheetHasItsCountOfWholeFrames() {
        Map<String, Integer> sheets = new HashMap<>();
        for (Sprite sprite : SPRITES.keySet()) {
            if (sprite.frames() == 1) {
                continue;
            }
            assertEquals(0, sprite.width() % sprite.frameWidth(), sprite.toString());
            assertEquals(0, sprite.height() % sprite.frameHeight(), sprite.toString());
            int last = sprite.frames() - 1;
            assertTrue(sprite.frameY(last) + sprite.frameHeight() <= sprite.height());
            sheets.put(sprite.id().getPath().replace("vehicle_hud/", ""), sprite.frames());
        }
        assertEquals(
                Map.of(
                        "jeep_needle", 141,
                        "truck_needle", 101,
                        "jeep_narrow_needle", 141,
                        "truck_narrow_needle", 101,
                        "truck_rev_needle", 29,
                        "jeep_revs", 19),
                sheets);
    }

    @Test
    void noSpriteIsWiderThanItsGauge() {
        SPRITES.forEach((sprite, gauge) ->
                assertTrue(sprite.frameWidth() <= gauge.width, sprite + " on " + gauge));
    }

    private static Path folder() throws URISyntaxException {
        return Path.of(VehicleHudSpritesTest.class.getResource(FOLDER).toURI());
    }
}
