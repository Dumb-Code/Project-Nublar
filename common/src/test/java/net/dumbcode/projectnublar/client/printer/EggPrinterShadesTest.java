package net.dumbcode.projectnublar.client.printer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class EggPrinterShadesTest {
    private static final String PREFIX = "projectnublar:textures/block/egg_printer_";
    private final Map<DyeColor, String> shades =
            Map.of(
                    DyeColor.RED, "light_orange",
                    DyeColor.YELLOW, "dark_amber",
                    DyeColor.GREEN, "bright_green",
                    DyeColor.LIGHT_BLUE, "royal_blue",
                    DyeColor.CYAN, "royal_blue");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachOfTheSixteenDyesHasItsOverlays() {
        for (DyeColor dye : DyeColor.VALUES) {
            checkOverlay(dye, false, ".png");
        }
    }

    @Test
    void noBodyColourGivesNoOverlay() {
        assertTrue(EggPrinterShades.overlays(null, false).isEmpty());
        assertTrue(EggPrinterShades.overlays(null, true).isEmpty());
        assertEquals(PREFIX + "glow.png", EggPrinterShades.glowMask(null).toString());
    }

    @Test
    void theDarkListNamesTheDarkFiles() {
        for (DyeColor dye : DyeColor.VALUES) {
            checkOverlay(dye, true, "_dark.png");
        }
    }

    private void checkOverlay(DyeColor dye, boolean dark, String suffix) {
        String shade = shades.get(dye);
        List<Identifier> overlays = EggPrinterShades.overlays(dye, dark);
        assertSame(overlays, EggPrinterShades.overlays(dye, dark));
        if (shade == null) {
            assertTrue(overlays.isEmpty(), dye.toString());
        } else {
            assertEquals(1, overlays.size());
            assertEquals(PREFIX + "shade_" + shade + suffix, overlays.getFirst().toString());
        }
    }

    @Test
    void eachDyeHasTheGlowMaskOfItsShade() {
        for (DyeColor dye : DyeColor.VALUES) {
            String shade = shades.get(dye);
            String suffix = shade == null ? "" : "_" + shade;
            assertEquals(
                    PREFIX + "glow" + suffix + ".png",
                    EggPrinterShades.glowMask(dye).toString(),
                    dye.toString());
        }
    }

    @Test
    void everyNamedFileExists() {
        for (DyeColor dye : DyeColor.VALUES) {
            for (Identifier file : EggPrinterShades.overlays(dye, false)) {
                EggPrinterLooksTest.assertFileExists(file);
            }
            for (Identifier file : EggPrinterShades.overlays(dye, true)) {
                EggPrinterLooksTest.assertFileExists(file);
            }
            EggPrinterLooksTest.assertFileExists(EggPrinterShades.glowMask(dye));
        }
    }
}
