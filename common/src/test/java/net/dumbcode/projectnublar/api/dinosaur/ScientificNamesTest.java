package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Tests which name an animal has by its look (D1241). */
class ScientificNamesTest {
    /** The horns that these ids give: horn2 turns up, and horn1 is curved. */
    private static final UUID STRAIGHT = new UUID(0, 1);

    private static final UUID CURVED = new UUID(0, 0);

    private static final Identifier TRICERATOPS = EntityInit.TRICERATOPS.getId();

    private static final String TEXTURES = "/assets/projectnublar/textures/entity/triceratops/";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theSornaRaptorAndBrachiosaurusHaveNamesOfTheirOwn() {
        for (Identifier species :
                List.of(EntityInit.VELOCIRAPTOR.getId(), EntityInit.BRACHIOSAURUS.getId())) {
            assertNull(look(species, SkinSets.BASE, STRAIGHT));
            assertEquals("sorna", look(species, "sorna", STRAIGHT));
        }
        assertNull(look(EntityInit.GALLIMIMUS.getId(), "sorna", STRAIGHT));
    }

    @Test
    void onlyTheCurvedHornsMakeAProrsus() {
        assertNull(look(TRICERATOPS, SkinSets.BASE, STRAIGHT));
        assertEquals("prorsus", look(TRICERATOPS, SkinSets.BASE, CURVED));
        assertEquals("prorsus", look(TRICERATOPS, "sorna", CURVED));
        for (String set : HornLook.SETS) {
            String expected = List.of("horn1", "horn3").contains(set) ? "prorsus" : null;
            DinoData picked = genome(SkinSets.BASE, Optional.of(set));
            assertEquals(expected, ScientificNames.lookOf(TRICERATOPS, picked, CURVED), set);
            assertEquals(expected, ScientificNames.lookOf(TRICERATOPS, picked, null), set);
        }
    }

    /**
     * The numbers of the textures are not those of the model's horns. The model's horns 1 and 2 are
     * the curved ones, so each texture of a curved set paints one of these two and no other.
     */
    @Test
    void theTexturesOfTheCurvedSetsPaintTheCurvedHornsOfTheModel() throws IOException {
        // A texel in the middle of the lower part of each horn of the model, on 256 texels.
        int[][] lowerParts = {{32, 32}, {32, 19}, {66, 19}, {65, 34}};
        for (String set : HornLook.SETS) {
            BufferedImage texture;
            try (InputStream file =
                    ScientificNamesTest.class.getResourceAsStream(
                            TEXTURES + "female/" + set + ".png")) {
                texture = ImageIO.read(Objects.requireNonNull(file, set));
            }
            int scale = texture.getWidth() / 256;
            for (int horn = 1; horn <= lowerParts.length; horn++) {
                int[] texel = lowerParts[horn - 1];
                int alpha = texture.getRGB(texel[0] * scale, texel[1] * scale) >>> 24;
                if (alpha > 0) {
                    assertEquals(
                            horn <= 2, HornLook.CURVED.contains(set), set + " paints horn " + horn);
                }
            }
        }
    }

    /** The type is the Parasaurolophus walkeri; a pick wins over the crest of the fossils. */
    @Test
    void aParasaurolophusHasTheNameOfItsCrest() {
        Identifier species = EntityInit.PARASAUROLOPHUS.getId();
        DinoData unknown = genome(SkinSets.BASE, Optional.empty());
        assertNull(ScientificNames.lookOf(species, unknown, null));
        assertNull(ScientificNames.lookOf(species, unknown.withCrest("walkeri"), null));
        assertEquals(
                "tubicen", ScientificNames.lookOf(species, unknown.withCrest("tubicen"), null));
        DinoData picked = genome(SkinSets.BASE, Optional.of("cyrtocristatus"));
        assertEquals(
                "cyrtocristatus",
                ScientificNames.lookOf(species, picked.withCrest("tubicen"), STRAIGHT));

        String ofItsId = CrestLook.shape(unknown, STRAIGHT);
        assertEquals(
                ofItsId.equals("walkeri") ? null : ofItsId,
                ScientificNames.lookOf(species, unknown, STRAIGHT));
    }

    /** The hatch decides the horns, so an egg with no pick has the name of the species. */
    @Test
    void anEggWithNoHornPickIsATriceratops() {
        assertNull(look(TRICERATOPS, SkinSets.BASE, null));
    }

    private static @Nullable String look(
            Identifier species, String variant, @Nullable UUID animal) {
        return ScientificNames.lookOf(species, genome(variant, Optional.empty()), animal);
    }

    private static DinoData genome(String variant, Optional<String> hornSet) {
        Phenotype look =
                new Phenotype(
                        Optional.of(variant),
                        Optional.empty(),
                        Optional.empty(),
                        Map.of(),
                        Optional.empty());
        return new DinoData()
                .withLookChoices(new LookChoices(look, hornSet, Optional.empty(), List.of()));
    }
}
