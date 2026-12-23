package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_HEIGHT;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

final class LeafPatternTest {
    private static final int PIXELS = PANE_WIDTH * PANE_HEIGHT;
    private static final BlockPos PLACE = new BlockPos(120, 64, -35);

    private static LeafPattern at(BlockPos pos) {
        return LeafPattern.of(pos);
    }

    private static int plants(LeafPattern pattern, float share) {
        int plants = 0;
        for (int i = 0; i < PIXELS; i++) {
            if (pattern.colour(i % PANE_WIDTH, i / PANE_WIDTH, share) != 0) {
                plants++;
            }
        }
        return plants;
    }

    private static int different(LeafPattern one, LeafPattern other, float share) {
        int different = 0;
        for (int i = 0; i < PIXELS; i++) {
            int x = i % PANE_WIDTH;
            int y = i / PANE_WIDTH;
            if (one.colour(x, y, share) != other.colour(x, y, share)) {
                different++;
            }
        }
        return different;
    }

    @Test
    void anIncubatorKeepsItsPattern() {
        assertEquals(0, different(at(PLACE), at(PLACE), 0.65F));
    }

    @Test
    void neighboursHaveOtherPatterns() {
        for (BlockPos other : new BlockPos[] {PLACE.east(2), PLACE.south(2), PLACE.above()}) {
            int different = different(at(PLACE), at(other), 0.65F);
            assertTrue(different > PIXELS / 2, other + ": " + different);
        }
    }

    @Test
    void anEmptyBedIsBareAndAFullOneIsCovered() {
        for (int i = 0; i < 20; i++) {
            LeafPattern pattern = at(PLACE.east(i));
            assertEquals(0, plants(pattern, 0));
            int plants = plants(pattern, 1);
            assertTrue(plants > PIXELS * 0.95, i + ": " + plants);
        }
    }

    @Test
    void theBedGrowsWithEachUnitAndNoPlantGoes() {
        LeafPattern pattern = at(PLACE);
        for (int i = 0; i < PIXELS; i++) {
            int x = i % PANE_WIDTH;
            int y = i / PANE_WIDTH;
            boolean before = false;
            for (int units = 1; units <= 100; units++) {
                boolean now = pattern.colour(x, y, units / 100F) != 0;
                assertTrue(now || !before, x + ", " + y + " at " + units);
                before = now;
            }
        }
    }

    /** The seed of the approved picture; its baked pictures matched this formula pixel by pixel. */
    @Test
    void theApprovedPatternKeepsItsPlantsAndColours() {
        LeafPattern pattern = approved();
        int hash = 1;
        for (int i = 0; i < PIXELS; i++) {
            hash = 31 * hash + pattern.colour(i % PANE_WIDTH, i / PANE_WIDTH, 0.65F);
        }
        assertEquals(1_221_487_702, hash);
    }

    /** The outline of the bed and the notch for the plant controls stay free. */
    @Test
    void thePlantsLieOnTheBedOfTheScreenArtOnly() throws IOException {
        BufferedImage art =
                ImageIO.read(
                        LeafPatternTest.class.getResource(
                                "/assets/projectnublar/textures/gui/incubator.png"));
        LeafPattern pattern = approved();
        int plants = 0;
        for (int i = 0; i < PIXELS; i++) {
            int x = i % PANE_WIDTH;
            int y = i / PANE_WIDTH;
            if (PlantBed.holdsPlants(x, y, art.getRGB(176 + x, y))
                    && pattern.colour(x, y, 1) != 0) {
                plants++;
            }
        }
        assertEquals(15_486, plants, "plant pixels of the full approved bed");
    }

    private static LeafPattern approved() {
        return new LeafPattern(fract(4 / 41.7) * 10_000, fract(5 / 41.7) * 10_000);
    }

    private static double fract(double angle) {
        double value = Math.sin(angle) * 43758.5453;
        return value - Math.floor(value);
    }

    @Test
    void eachPlantPixelIsOpaque() {
        LeafPattern pattern = at(PLACE);
        for (int i = 0; i < PIXELS; i++) {
            int colour = pattern.colour(i % PANE_WIDTH, i / PANE_WIDTH, 1);
            assertTrue(colour == 0 || colour >>> 24 == 0xFF, "pixel " + i);
        }
    }
}
