package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The files that the renderer takes for each bulb and each dye, and the colours of the glass. */
final class IncubatorLooksTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final String PREFIX = "projectnublar:textures/block/incubator_";
    private static final List<String> LAMPS = List.of("base", "warm", "warmer", "hot");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachLampTierHasItsGlowMask() {
        for (int tier = 0; tier < LAMPS.size(); tier++) {
            String file = PREFIX + "glow_" + LAMPS.get(tier) + ".png";
            assertEquals(file, IncubatorLooks.glowMask(tier, null).toString());
            assertEquals(file, IncubatorLooks.glowMask(tier, DyeColor.CYAN).toString());
        }
    }

    @Test
    void aLightBlueBodyTakesTheRoyalBlueFiles() {
        for (int tier = 0; tier < LAMPS.size(); tier++) {
            assertEquals(
                    PREFIX + "glow_" + LAMPS.get(tier) + "_royal_blue.png",
                    IncubatorLooks.glowMask(tier, DyeColor.LIGHT_BLUE).toString());
        }
        List<Identifier> lit = IncubatorLooks.overlays(DyeColor.LIGHT_BLUE, false);
        assertEquals(1, lit.size());
        assertEquals(PREFIX + "shade_royal_blue.png", lit.getFirst().toString());
        assertSame(lit, IncubatorLooks.overlays(DyeColor.LIGHT_BLUE, false));
    }

    @Test
    void theDarkListNamesTheDarkFile() {
        List<Identifier> dark = IncubatorLooks.overlays(DyeColor.LIGHT_BLUE, true);
        assertEquals(1, dark.size());
        assertEquals(PREFIX + "shade_royal_blue_dark.png", dark.getFirst().toString());
        assertSame(dark, IncubatorLooks.overlays(DyeColor.LIGHT_BLUE, true));
    }

    @Test
    void everyOtherDyeTakesNoOverlay() {
        assertTrue(IncubatorLooks.overlays(null, false).isEmpty());
        assertTrue(IncubatorLooks.overlays(null, true).isEmpty());
        for (DyeColor dye : DyeColor.VALUES) {
            if (dye != DyeColor.LIGHT_BLUE) {
                assertTrue(IncubatorLooks.overlays(dye, false).isEmpty(), dye.getName());
                assertTrue(IncubatorLooks.overlays(dye, true).isEmpty(), dye.getName());
            }
        }
    }

    /** All 17 files, as the renderer hands them to the framework. */
    @Test
    void everyNamedFileExists() {
        // The files need none of the client's services.
        var renderer =
                new IncubatorRenderer(
                        new BlockEntityRendererProvider.Context(
                                null, null, null, null, null, null, null, null));
        assertEquals(PREFIX + "opaque.png", IncubatorRenderer.LOOK.texture().toString());
        assertEquals(PREFIX + "dark.png", IncubatorRenderer.LOOK.darkTexture().toString());
        assertEquals(PREFIX + "glow_base.png", IncubatorRenderer.LOOK.glowMask().toString());
        assertEquals(PREFIX + "dye_mask.png", IncubatorRenderer.DYE_MASK.toString());
        assertEquals(PREFIX + "lights_off.png", renderer.lightsOffTexture().toString());
        assertEquals(PREFIX + "glass.png", renderer.seeThroughTexture().toString());
        assertEquals(PREFIX + "glass_mask.png", renderer.glassMask().toString());
        assertEquals(PREFIX + "glass_glint.png", renderer.glintTexture().toString());

        Set<Identifier> files =
                new TreeSet<>(
                        List.of(
                                IncubatorRenderer.LOOK.texture(),
                                IncubatorRenderer.LOOK.darkTexture(),
                                IncubatorRenderer.DYE_MASK,
                                renderer.lightsOffTexture(),
                                renderer.seeThroughTexture(),
                                renderer.glassMask(),
                                renderer.glintTexture()));
        for (int tier = 0; tier < LAMPS.size(); tier++) {
            files.add(IncubatorLooks.glowMask(tier, null));
            files.add(IncubatorLooks.glowMask(tier, DyeColor.LIGHT_BLUE));
        }
        files.addAll(IncubatorLooks.overlays(DyeColor.LIGHT_BLUE, false));
        files.addAll(IncubatorLooks.overlays(DyeColor.LIGHT_BLUE, true));
        assertEquals(17, files.size());
        for (Identifier file : files) {
            assertTrue(Files.isRegularFile(ASSETS.resolve(file.getPath())), file.toString());
        }
    }

    @Test
    void aGlintIsNeverDarkerThanItsGlassForThe16Dyes() {
        for (DyeColor dye : DyeColor.VALUES) {
            int glass = IncubatorLooks.glassColour(dye);
            int glint = IncubatorLooks.glintColour(dye);
            for (int shift : new int[] {0, 8, 16}) {
                int tint = glass >> shift & 255;
                int highlight = glint >> shift & 255;
                double overWhite = 255 - (255 - tint) * (glass >>> 24) / 255.0;
                assertTrue(highlight >= overWhite, dye + " at channel " + shift);
            }
        }
    }

    @Test
    void theDyedGlassTakesItsTwoColours() {
        // Red is #B02E26 and white is #F9FFFE.
        assertEquals(0x73B02E26, IncubatorLooks.glassColour(DyeColor.RED));
        assertEquals(0x73F9FFFE, IncubatorLooks.glassColour(DyeColor.WHITE));
        assertEquals(0x69FAF2F2, IncubatorLooks.glintColour(DyeColor.RED));
        assertEquals(0x69FFFFFF, IncubatorLooks.glintColour(DyeColor.WHITE));
    }

    @Test
    void theGlassWithNoDyeTakesNoColour() {
        assertEquals(0, IncubatorLooks.glassColour(null));
        assertEquals(0, IncubatorLooks.glintColour(null));
    }
}
