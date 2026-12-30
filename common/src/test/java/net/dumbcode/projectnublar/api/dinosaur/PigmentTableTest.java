package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Bend;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Curve;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Darkest;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Gamut;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Hue;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Layer;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Lightest;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Lightness;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Nearest;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Paint;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Part;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Skin;
import org.junit.jupiter.api.Test;

/** The file format of the pigment looks: every key, the round trip, and the limits. */
class PigmentTableTest {
    private static final String TABLE =
            """
            {
              "skins": [
                {
                  "set": "sorna",
                  "sex": "male",
                  "layers": {
                    "base": {"role": "base", "middle": [0.5, 0.01, 0.04]},
                    "eyes": {
                      "role": "eyes",
                      "middle": [0.75, 0.02, 0.14],
                      "parts": [
                        {"role": "pupil", "middle": [0, 0, 0], "darkest": 8},
                        {"role": "highlight", "middle": [1, 0, 0], "lightest": 250},
                        {"role": "red", "middle": [0.6, 0.1, 0], "hue": [10, 62]},
                        {"role": "dim", "middle": [0.3, 0, 0], "lightness": [0.2, 0.4]},
                        {"role": "black", "middle": [0.2, 0, 0], "nearest": true}
                      ]
                    }
                  },
                  "looks": {
                    "albino": {"base": [1.2, 0.01, 0.01]},
                    "vitiligo": {"eyes": [0.7, 0.1, 0.1]}
                  },
                  "abundant_layers": ["stripes"],
                  "no_patch": ["eyes"],
                  "gamut": "chroma",
                  "curves": {"albino": {"white": [0.18, 0.152]}},
                  "straight": ["eyes"]
                }
              ]
            }
            """;

    private static Optional<PigmentTable> read(String json) {
        JsonElement element = JsonParser.parseString(json);
        return PigmentTable.CODEC.parse(JsonOps.INSTANCE, element).result();
    }

    private static String table(String skins) {
        return "{\"skins\": [" + skins + "]}";
    }

    private static String skin(String set, String layers, String more) {
        return "{\"set\": \""
                + set
                + "\", \"sex\": \"male\", \"gamut\": \"chroma\", \"layers\": {"
                + layers
                + "}"
                + more
                + "}";
    }

    private static boolean readsLayers(String layers) {
        return read(table(skin("", layers, ""))).isPresent();
    }

    /** Reads a skin with more keys after its layers. */
    private static boolean readsKeys(String more) {
        return read(table(skin("", "", ", " + more))).isPresent();
    }

    /** Reads a layer whose parts are these. */
    private static boolean readsParts(String parts) {
        return readsLayers(
                "\"base\": {\"role\": \"r\", \"middle\": [0,0,0], \"parts\": [" + parts + "]}");
    }

    private static String part(String test) {
        return "{\"role\": \"p\", \"middle\": [0,0,0]" + test + "}";
    }

    private static String repeated(int count, String text) {
        return IntStream.range(0, count)
                .mapToObj(index -> text.replace("%", String.valueOf(index)))
                .collect(Collectors.joining(","));
    }

    @Test
    void everyKeyOfTheFileIsRead() {
        PigmentTable table = read(TABLE).orElseThrow();

        Skin skin = table.skin("sorna", Gender.MALE).orElseThrow();
        assertEquals(
                new Layer(new Paint("base", new OkLab(0.5, 0.01, 0.04)), List.of()),
                skin.layers().get("base"));
        Layer eyes = skin.layers().get("eyes");
        assertEquals(
                List.of("eyes", "pupil", "highlight", "red", "dim", "black"),
                eyes.paints().stream().map(Paint::role).toList());
        assertEquals(
                List.of(
                        new Darkest(8),
                        new Lightest(250),
                        new Hue(10, 62),
                        new Lightness(0.2, 0.4),
                        new Nearest()),
                eyes.parts().stream().map(Part::test).toList());
        assertEquals(new OkLab(1.2, 0.01, 0.01), skin.colourOf("albino", "base"));
        assertEquals(new OkLab(0.7, 0.1, 0.1), skin.colourOf(PigmentTable.VITILIGO, "eyes"));
        assertNull(skin.colourOf("albino", "eyes"));
        assertNull(skin.colourOf("ino", "base"));
        assertEquals(List.of("stripes"), skin.abundantLayers());
        assertEquals(List.of("eyes"), skin.noPatch());
        assertEquals(Gamut.CHROMA, skin.limits().gamut());
        assertEquals(
                new Curve(Optional.of(new Bend(0.18, 0.152)), Optional.empty()),
                skin.limits().curveOf("albino", "base"));
        assertEquals(Curve.NONE, skin.limits().curveOf("albino", "eyes"));
        assertTrue(table.skin("sorna", Gender.FEMALE).isEmpty());
        assertTrue(table.skin("", Gender.MALE).isEmpty());
    }

    /** The skins of the art manifest, {@code docs/art/f2.4-art-manifest.md}: 30 with both sexes. */
    @Test
    void theShippedTablesHaveEverySkin() throws IOException {
        Map<String, List<String>> setsOfSpecies =
                Map.of(
                        "tyrannosaurus_rex", List.of(""),
                        "gallimimus", List.of("", "jw"),
                        "brachiosaurus", List.of("", "sorna"),
                        "triceratops", List.of("", "sorna"),
                        "velociraptor", List.of("", "sorna"),
                        "dilophosaurus", List.of("", "jptg"),
                        "parasaurolophus", List.of("", "jp3", "jw", "tlw"));

        for (var entry : setsOfSpecies.entrySet()) {
            Path file =
                    RepositoryFiles.resolve(
                            Path.of(
                                    "common/src/main/resources/assets/projectnublar/pigment",
                                    entry.getKey() + ".json"));
            JsonElement json = JsonParser.parseString(Files.readString(file));
            PigmentTable table = PigmentTable.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();

            assertEquals(entry.getValue().size() * 2, table.skins().size(), entry.getKey());
            for (String set : entry.getValue()) {
                for (Gender sex : Gender.values()) {
                    Skin skin = table.skin(set, sex).orElseThrow();
                    assertTrue(skin.layers().containsKey("base"), entry.getKey() + set + sex);
                    assertEquals(15, skin.looks().size(), entry.getKey() + set + sex);
                }
            }
        }
    }

    @Test
    void theCodecRoundTrips() {
        PigmentTable table = read(TABLE).orElseThrow();

        JsonElement written = PigmentTable.CODEC.encodeStart(JsonOps.INSTANCE, table).getOrThrow();
        assertEquals(table, PigmentTable.CODEC.parse(JsonOps.INSTANCE, written).getOrThrow());
    }

    @Test
    void aPartWithNoTestOrTwoFailsTheFile() {
        assertTrue(readsParts(part(", \"darkest\": 8")));
        assertTrue(readsParts(part(", \"nearest\": true")));
        assertFalse(readsParts(part("")));
        assertFalse(readsParts(part(", \"nearest\": false")));
        assertFalse(readsParts(part(", \"darkest\": 8, \"nearest\": true")));
        assertFalse(readsParts(part(", \"hue\": [0, 90], \"lightness\": [0, 1]")));
    }

    @Test
    void theEntriesHaveALimit() {
        assertTrue(read(table(repeated(64, skin("s%", "", "")))).isPresent());
        assertTrue(read(table(repeated(65, skin("s%", "", "")))).isEmpty());
        String layer = "\"l%\": {\"role\": \"r\", \"middle\": [0,0,0]}";
        assertTrue(readsLayers(repeated(64, layer)));
        assertFalse(readsLayers(repeated(65, layer)));
        String part = part(", \"darkest\": 8");
        assertTrue(readsParts(repeated(32, part)));
        assertFalse(readsParts(repeated(33, part)));
        for (String list : List.of("abundant_layers", "no_patch")) {
            assertTrue(readsKeys("\"" + list + "\": [" + repeated(64, "\"l%\"") + "]"));
            assertFalse(readsKeys("\"" + list + "\": [" + repeated(65, "\"l%\"") + "]"));
        }
        assertTrue(readsKeys("\"straight\": [" + repeated(512, "\"r%\"") + "]"));
        assertFalse(readsKeys("\"straight\": [" + repeated(513, "\"r%\"") + "]"));
    }

    @Test
    void aSkinHasAtMostFiveHundredAndTwelveRoles() {
        String half = "{" + repeated(256, "\"r%\": [0,0,0]") + "}";
        String otherHalf = "{" + repeated(256, "\"s%\": [0,0,0]") + "}";
        String looks = "\"looks\": {\"albino\": " + half + ", \"ino\": " + otherHalf + "}";

        assertTrue(readsKeys(looks));
        assertTrue(
                read(table(
                                skin(
                                        "",
                                        "\"base\": {\"role\": \"r0\", \"middle\": [0,0,0]}",
                                        ", " + looks)))
                        .isPresent());
        assertTrue(
                read(table(
                                skin(
                                        "",
                                        "\"base\": {\"role\": \"new\", \"middle\": [0,0,0]}",
                                        ", " + looks)))
                        .isEmpty());
    }

    @Test
    void aTextIsAtMostSixtyFourCharacters() {
        String longest = "a".repeat(64);
        String paint = "{\"role\": \"%\", \"middle\": [0,0,0]}";

        assertTrue(readsLayers("\"" + longest + "\": " + paint.replace("%", longest)));
        assertFalse(readsLayers("\"" + longest + "a\": " + paint.replace("%", "r")));
        assertFalse(readsLayers("\"base\": " + paint.replace("%", longest + "a")));
        assertFalse(readsLayers("\"base\": " + paint.replace("%", "")));
        assertTrue(read(table(skin(longest, "", ""))).isPresent());
        assertTrue(read(table(skin(longest + "a", "", ""))).isEmpty());
    }

    @Test
    void aNumberOutsideItsRangeFailsTheRead() {
        for (String middle : List.of("[1.1, 0, 0]", "[0.5, 0.6, 0]", "[0.5, 0]")) {
            assertFalse(
                    readsLayers("\"base\": {\"role\": \"r\", \"middle\": " + middle + "}"), middle);
        }
        assertTrue(readsKeys("\"looks\": {\"albino\": {\"r\": [2, 0, 0]}}"));
        assertFalse(readsKeys("\"looks\": {\"albino\": {\"r\": [2.1, 0, 0]}}"));
        assertFalse(readsParts(part(", \"darkest\": 256")));
        assertFalse(readsParts(part(", \"lightest\": -1")));
        assertFalse(readsParts(part(", \"hue\": [0, 361]")));
        assertFalse(readsParts(part(", \"hue\": [90, 90]")));
        assertFalse(readsParts(part(", \"hue\": [350, 62]")));
        assertFalse(readsParts(part(", \"lightness\": [0.5, 0.4]")));
        assertTrue(readsKeys("\"curves\": {\"ino\": {\"black\": [0.3, 0.08]}}"));
        assertFalse(readsKeys("\"curves\": {\"ino\": {\"black\": [1.1, 0.08]}}"));
        assertFalse(readsKeys("\"curves\": {\"ino\": {\"black\": [0.3, 0]}}"));
    }

    @Test
    void aLookOfNoConditionAndAnUnknownGamutFailTheRead() {
        assertFalse(readsKeys("\"looks\": {\"albinism\": {}}"));
        assertFalse(readsKeys("\"looks\": {\"normal\": {}}"));
        assertFalse(readsKeys("\"curves\": {\"albinism\": {}}"));
        String skin = skin("", "", "");
        assertTrue(read(table(skin)).isPresent());
        assertTrue(read(table(skin.replace("chroma", "clip"))).isEmpty());
        assertTrue(read(table(skin.replace("\"gamut\": \"chroma\", ", ""))).isEmpty());
    }

    @Test
    void aSkinNamedTwiceFailsTheRead() {
        String skin = skin("", "", "");

        assertTrue(read(table(skin + "," + skin.replace("male", "female"))).isPresent());
        assertTrue(read(table(skin + "," + skin)).isEmpty());
    }
}
