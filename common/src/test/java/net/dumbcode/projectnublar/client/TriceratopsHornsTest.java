package net.dumbcode.projectnublar.client;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerTextures;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Each Triceratops shows one of the four horn sets in one of the three horn colours: the picks of its genome, else
 * the ones of its UUID. The UUID is saved with the animal, so an animal with no pick keeps its horns after a save and
 * reload, and after an update of the mod. Every set and every colour can come up, so all of the horn art shows in a
 * herd.
 */
class TriceratopsHornsTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Random UUIDs, the same ones on every run. */
    private static Set<UUID> sampleUuids() {
        Random random = new Random(46);
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            ids.add(new UUID(random.nextLong(), random.nextLong()));
        }
        return ids;
    }

    /** The horns whose layer draws on an animal with no pick. */
    private static TriceratopsHorns shownOn(UUID animal) {
        return shownOn(LookChoices.NONE, animal);
    }

    /**
     * The horns whose layer draws on an animal: one of the twelve, never none or two. The numbers are the ones that
     * {@code Dinosaur.hornSet} and {@code hornColour} give the renderer.
     */
    private static TriceratopsHorns shownOn(LookChoices look, UUID animal) {
        DinoData genome = new DinoData().withLookChoices(look);
        int hornSet = HornLook.set(genome, animal);
        int hornColour = HornLook.colour(genome, animal);
        TriceratopsHorns shown = null;
        for (int set = 1; set <= TriceratopsHorns.SETS; set++) {
            for (int colour = 0; colour < TriceratopsHorns.COLOURS.size(); colour++) {
                TriceratopsHorns horns = new TriceratopsHorns(set, colour);
                if (horns.areOn(hornSet, hornColour)) {
                    assertNull(shown, animal + " shows two horn layers");
                    shown = horns;
                }
            }
        }
        assertNotNull(shown, animal + " shows no horn layer");
        return shown;
    }

    @Test
    void theSameUuidAlwaysGivesTheSameHorns() {
        for (UUID id : sampleUuids()) {
            // A reload reads the UUID back from the save as a new object.
            UUID reloaded = UUID.fromString(id.toString());
            assertEquals(shownOn(id), shownOn(reloaded), id.toString());
        }
        // Pinned picks: a changed formula would give every saved animal new horns. The last UUID has a negative hash.
        assertEquals(new TriceratopsHorns(1, 0), shownOn(UUID.fromString("00000000-0000-0000-0000-000000000000")));
        assertEquals(new TriceratopsHorns(4, 1), shownOn(UUID.fromString("00000000-0000-0000-0000-000000000007")));
        assertEquals(new TriceratopsHorns(3, 2), shownOn(UUID.fromString("00000000-0000-0000-0000-00000000000a")));
        assertEquals(new TriceratopsHorns(4, 0), shownOn(UUID.fromString("00000000-0000-0000-0000-0000ffffffff")));
    }

    @Test
    void everySetAndEveryColourIsReachable() {
        Set<TriceratopsHorns> expected = new HashSet<>();
        for (int set = 1; set <= 4; set++) {
            for (int colour = 0; colour < 3; colour++) {
                expected.add(new TriceratopsHorns(set, colour));
            }
        }
        Set<TriceratopsHorns> picked = new HashSet<>();
        for (UUID id : sampleUuids()) {
            picked.add(shownOn(id));
        }
        assertEquals(expected, picked);
    }

    /** Each entry of the two lists draws the texture that the art names so, whatever the UUID gives. */
    @Test
    void eachPickDrawsItsOwnTexture() {
        assertEquals(List.of("horn1", "horn2", "horn3", "horn4"), HornLook.SETS);
        assertEquals(List.of("brown", "grey", "black"), HornLook.COLOURS);
        UUID animal = UUID.fromString("00000000-0000-0000-0000-000000000000");
        for (String set : HornLook.SETS) {
            assertEquals(set, shownOn(picks(set, "brown"), animal).layerName());
            assertEquals(set + "_grey", shownOn(picks(set, "grey"), animal).layerName());
            assertEquals(set + "_black", shownOn(picks(set, "black"), animal).layerName());
        }
    }

    private static LookChoices picks(String set, String colour) {
        return new LookChoices(Phenotype.NONE, Optional.of(set), Optional.of(colour), List.of());
    }

    /** The horn layers of each set, its yellow tips too: a layer that both sexes share has one file. */
    @Test
    void everyPickHasItsTextureOfEachSetAndSexByThePathRules() throws IOException {
        Set<String> files = new HashSet<>();
        for (SkinSet skin : skinSets()) {
            for (Gender sex : Gender.values()) {
                for (int set = 1; set <= TriceratopsHorns.SETS; set++) {
                    for (int colour = 0; colour < TriceratopsHorns.COLOURS.size(); colour++) {
                        files.add(hornFile(skin, sex, new TriceratopsHorns(set, colour).layerName()));
                    }
                    files.add(hornFile(skin, sex, "horn" + set + "_yellow"));
                }
            }
        }
        // The base set: 12 of each sex and 4 yellow ones. The Sorna set: 12 and 4 for both sexes.
        assertEquals(28 + 16, files.size(), files.toString());
        assertTrue(files.contains("triceratops/male/horn2_grey.png"), files.toString());
        assertTrue(files.contains("triceratops/sorna/shared/horn2_grey.png"), files.toString());
    }

    private static String hornFile(SkinSet skin, Gender sex, String layer) {
        Identifier triceratops = Constants.modLoc("triceratops");
        assertTrue(
                SpeciesLayers.isDetail(triceratops, skin.id(), sex, layer),
                skin.id() + " " + sex + " has no layer " + layer);
        String file = LayerTextures.fileOf("triceratops", skin, null, sex, layer);
        assertNotNull(
                TriceratopsHornsTest.class.getResource("/assets/projectnublar/textures/entity/" + file),
                file + " is missing");
        return file;
    }

    /** The two sets of the Triceratops, as its file lists them. */
    private static List<SkinSet> skinSets() throws IOException {
        String path = "/data/projectnublar/species/triceratops.json";
        try (InputStream stream = TriceratopsHornsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            var reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return SkinSets.of(
                    SpeciesData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow());
        }
    }
}
