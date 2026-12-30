package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.ColourGates;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The palette list rules of {@link SpeciesReloadListener}: a palette that a layer lists two times
 * loads one time with one warning, and an empty list or a weight of 0 fails the file.
 */
class PaletteListTest {
    private static final Identifier COW_FILE = Constants.modLoc("cow");

    /** The palettes a and b of the rule's example, without their weights. */
    private static final String A = "{\"hue\": 30, \"saturation\": 20, \"lightness\": [30, 40]";

    private static final String B = "{\"hue\": 30, \"saturation\": 20, \"lightness\": [40, 50]";

    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aRepeatedPaletteKeepsItsFirstEntryWithOneWarning() {
        SpeciesData loaded =
                load(cow(A + ", \"weight\": 10}", B + ", \"weight\": 5}", A + ", \"weight\": 20}"));

        List<Palette> palettes = loaded.look().palettes().getFirst().palettes();
        assertEquals(List.of(10, 5), palettes.stream().map(Palette::weight).toList());
        assertEquals(30, palettes.get(0).lightness().minInclusive());
        assertEquals(40, palettes.get(1).lightness().minInclusive());
        assertEquals(List.of(), errors);
        assertEquals(1, warnings.size(), warnings.toString());
        String warning = warnings.getFirst();
        assertTrue(warning.contains(COW_FILE.toString()) && warning.contains("belly"), warning);
    }

    /** The example of the rule, with equal weights: [a 10, b 5, a 10] loads as [a 10, b 5]. */
    @Test
    void theListA10B5A10LoadsAsA10B5() {
        String a = A + ", \"weight\": 10}";
        String b = B + ", \"weight\": 5}";

        SpeciesData loaded = load(cow(a, b, a));

        SpeciesData expected = load(cow(a, b));
        assertEquals(expected.look().palettes(), loaded.look().palettes());
        assertEquals(1, warnings.size(), warnings.toString());
    }

    /** One warning for each layer, however many of its palettes repeat. */
    @Test
    void eachLayerWithARepeatGetsItsOwnWarning() {
        JsonObject cow = cow(A + "}", A + "}", B + "}", A + "}", B + "}");
        JsonObject base = layer("base", A.replace("30, 40", "10, 20") + "}");
        base.getAsJsonArray("palettes").add(base.getAsJsonArray("palettes").get(0).deepCopy());
        cow.getAsJsonObject("look").getAsJsonArray("palettes").add(base);

        load(cow);

        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("belly"), warnings.toString());
        assertTrue(warnings.get(1).contains("base"), warnings.toString());
    }

    @Test
    void anEmptyListFailsTheFile() {
        assertLeftOut(cow(), "field=look.palettes[0] value=belly");
    }

    @Test
    void aWeightOfZeroFailsTheFile() {
        assertLeftOut(
                cow(A + ", \"weight\": 10}", B + ", \"weight\": 0}"),
                "field=look.palettes[0].palettes[1].weight value=0");
        assertLeftOut(
                cow(A + ", \"weight\": 10}", A + ", \"weight\": 0}"),
                "field=look.palettes[0].palettes[1].weight value=0");
        assertLeftOut(cow(A + ", \"weight\": -1}"), "-1");
    }

    @Test
    void theShippedFilesLoadWithNoWarning() {
        Map<Identifier, JsonElement> files = shippedFiles();

        Map<EntityType<?>, SpeciesData> loaded = decodeShipped(files);

        assertEquals(files.size(), loaded.size(), errors.toString());
        assertEquals(List.of(), errors);
        assertEquals(List.of(), warnings);
    }

    /** The control of {@link #theSixFilesLoadWithNoWarning}: one repeat gives one warning. */
    @Test
    void aShippedFileWithARepeatGetsAWarning() {
        Map<Identifier, JsonElement> files = shippedFiles();
        Identifier triceratops = Constants.modLoc("triceratops");
        JsonObject json = files.get(triceratops).getAsJsonObject().deepCopy();
        JsonArray palettes =
                json.getAsJsonObject("look")
                        .getAsJsonArray("palettes")
                        .get(0)
                        .getAsJsonObject()
                        .getAsJsonArray("palettes");
        palettes.add(palettes.get(0).deepCopy());
        files.put(triceratops, json);

        assertEquals(files.size(), decodeShipped(files).size(), errors.toString());

        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.getFirst().contains(triceratops.toString()), warnings.getFirst());
    }

    private static Map<Identifier, JsonElement> shippedFiles() {
        Map<Identifier, JsonElement> files = new HashMap<>();
        for (String species : shippedTypes().keySet()) {
            Identifier fileId = Constants.modLoc(species);
            files.put(fileId, SpeciesReloadListener.builtInFile(fileId).orElseThrow());
        }
        return files;
    }

    /**
     * The shipped files, each with a vanilla type: the unit tests have no dinosaur types. A method,
     * because the types exist only after {@link #bootstrap}.
     */
    private static Map<String, EntityType<?>> shippedTypes() {
        return Map.of(
                "tyrannosaurus_rex", EntityTypes.COW,
                "velociraptor", EntityTypes.PIG,
                "dilophosaurus", EntityTypes.SHEEP,
                "gallimimus", EntityTypes.CHICKEN,
                "triceratops", EntityTypes.WOLF,
                "brachiosaurus", EntityTypes.CAT,
                "parasaurolophus", EntityTypes.GOAT);
    }

    private Map<EntityType<?>, SpeciesData> decodeShipped(Map<Identifier, JsonElement> files) {
        return SpeciesReloadListener.decodeAll(
                files,
                _ -> Optional.empty(),
                type -> Optional.ofNullable(shippedTypes().get(type.getPath())),
                ColourGates.DEFAULTS,
                errors::add,
                warnings::add);
    }

    @Test
    void aSpeciesFileIsCheckedWithTheGivenColourValues() {
        decode(twoShades(), ColourGates.DEFAULTS);
        assertEquals(List.of(), errors);

        decode(twoShades(), new ColourGates(0.5, 30, 4, 10, 16, 0.6));

        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.getFirst().contains("value=belly"), errors.getFirst());
    }

    /** A cow file with the layers belly and base, each of one colour: about 7 apart. */
    private static JsonObject twoShades() {
        JsonObject cow = cow(A.replace("[30, 40]", "37") + "}");
        cow.getAsJsonObject("look")
                .getAsJsonArray("palettes")
                .add(layer("base", A.replace("[30, 40]", "30") + "}"));
        return cow;
    }

    private SpeciesData load(JsonObject cow) {
        Map<EntityType<?>, SpeciesData> loaded = decode(cow, ColourGates.DEFAULTS);
        assertEquals(List.of(), errors);
        return loaded.get(EntityTypes.COW);
    }

    /** The file does not load, and its one line has {@code problem}. */
    private void assertLeftOut(JsonObject cow, String problem) {
        errors.clear();
        assertEquals(Map.of(), decode(cow, ColourGates.DEFAULTS));
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.getFirst().contains(problem), errors.getFirst());
        assertEquals(List.of(), warnings, "no warning for a file that does not load");
    }

    private Map<EntityType<?>, SpeciesData> decode(JsonObject cow, ColourGates colours) {
        return SpeciesReloadListener.decodeAll(
                Map.of(COW_FILE, cow),
                _ -> Optional.empty(),
                BuiltInRegistries.ENTITY_TYPE::getOptional,
                colours,
                errors::add,
                warnings::add);
    }

    /** A cow file whose one colour layer, belly, lists the palettes. */
    private static JsonObject cow(String... palettes) {
        JsonObject json =
                SpeciesData.CODEC
                        .encodeStart(JsonOps.INSTANCE, SpeciesData.FALLBACK)
                        .getOrThrow()
                        .getAsJsonObject();
        json.addProperty("entity_type", "minecraft:cow");
        JsonArray layers = new JsonArray();
        layers.add(layer("belly", palettes));
        JsonObject look = new JsonObject();
        look.add("palettes", layers);
        json.add("look", look);
        return json;
    }

    private static JsonObject layer(String name, String... palettes) {
        return JsonParser.parseString(
                        "{\"layer\": \""
                                + name
                                + "\", \"median\": {\"saturation\": 20, \"lightness\": 40},"
                                + " \"palettes\": ["
                                + String.join(", ", palettes)
                                + "]}")
                .getAsJsonObject();
    }
}
