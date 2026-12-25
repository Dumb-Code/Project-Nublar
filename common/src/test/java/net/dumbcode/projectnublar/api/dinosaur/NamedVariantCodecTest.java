package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * {@link NamedVariant} in a species file and in the Edit tab's view (D800, F1.5b Task 23): an entry
 * with a fault fails the file, the view carries at most 16 variants and 16 named variants, and the
 * animal gets each gene value cut to the range of the gene sliders. {@link SpeciesValidationTest}
 * has the faults that need the rest of the file: the skin, an id that comes twice and no gene.
 */
class NamedVariantCodecTest {
    private static final int RANGE = 30;
    private static final String ALL_SEVEN =
            """
            {"id": "blue", "skin": "plain", "genes": {"aggression": 40, "intelligence": 25.5,
             "social": -100, "tamability": 100, "nocturnal": 0, "stress_tolerance": -45,
             "agility": 10}}\
            """;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void blueWithAllSevenGenesLoads() {
        JsonObject file = withNamed(ALL_SEVEN);

        SpeciesData data = SpeciesDataCodecTest.parse(file).getOrThrow();

        NamedVariant blue = data.look().namedVariants().getFirst();
        assertEquals("blue", blue.id());
        assertEquals("plain", blue.skin());
        assertEquals(NamedVariant.GENES.size(), blue.genes().size());
        assertEquals(25.5, blue.genes().get(gene("intelligence")));
        assertEquals(-100, blue.genes().get(gene("social")));
        assertEquals(List.of(), SpeciesValidation.unknownKeys(file));
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(data));
        assertEquals(
                data, SpeciesDataCodecTest.parse(SpeciesDataCodecTest.toJson(data)).getOrThrow());
    }

    @Test
    void withNoSkinItHasTheOwnSet() {
        JsonObject file = withNamed("{\"id\": \"blue\", \"genes\": {\"agility\": 10}}");

        SpeciesData.Look look = SpeciesDataCodecTest.parse(file).getOrThrow().look();

        assertEquals(VariantLayer.OWN_SET, look.namedVariants().getFirst().skin());
    }

    /** The own set is the absent key; a present skin names a variant, and null is no name. */
    @Test
    void anEmptyOrNullSkinFailsTheFile() {
        assertFails(
                "skin",
                withNamed("{\"id\": \"blue\", \"skin\": \"\", \"genes\": {\"agility\": 10}}"));
        assertFails(
                "skin",
                withNamed("{\"id\": \"blue\", \"skin\": null, \"genes\": {\"agility\": 10}}"));
        assertTrue(
                SpeciesDataCodecTest.parse(
                                withNamed("{\"id\": \"blue\", \"genes\": {\"agility\": 10}}"))
                        .isSuccess());
    }

    @Test
    void aFileWithNoNamedVariantWritesNoKey() {
        JsonObject look =
                SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full()).getAsJsonObject("look");

        assertFalse(look.has("named_variants"));
        assertEquals(List.of(), SpeciesDataCodecTest.full().look().namedVariants());
    }

    @Test
    void aGeneOutsideTheListFailsTheFile() {
        // A number gene, a name that the mod merged into social, and no gene at all.
        for (String gene : List.of("health", "herd_size", "agilty")) {
            assertFails(gene, blueWith("{\"" + gene + "\": 10}"));
        }
    }

    @Test
    void aValueOutsideAHundredFailsTheFile() {
        for (String value : List.of("101", "-100.5", "1e400")) {
            assertFails("aggression", blueWith("{\"aggression\": " + value + "}"));
        }
    }

    @Test
    void aValueThatIsNotANumberFailsTheFile() {
        assertFails("forty", blueWith("{\"aggression\": \"forty\"}"));
    }

    @Test
    void anIdOutsideThePatternFailsTheFile() {
        for (String id : List.of("", "Blue", "blue-2", "x".repeat(33))) {
            assertFails(id, withNamed("{\"id\": \"" + id + "\", \"genes\": {\"agility\": 10}}"));
        }
        String longest = "x".repeat(32);
        assertTrue(
                SpeciesDataCodecTest.parse(
                                withNamed(
                                        "{\"id\": \""
                                                + longest
                                                + "\", \"genes\": {\"agility\": 10}}"))
                        .isSuccess());
    }

    @Test
    void anEntryWithNoGenesKeyFailsTheFile() {
        assertFails("genes", withNamed("{\"id\": \"blue\"}"));
    }

    @Test
    void seventeenNamedVariantsFailTheFile() {
        assertTrue(SpeciesDataCodecTest.parse(withNamed(named(16))).isSuccess());
        assertFails("16", withNamed(named(17)));
    }

    @Test
    void seventeenVariantsFailTheFile() {
        assertTrue(SpeciesDataCodecTest.parse(withVariants(variants(16))).isSuccess());
        assertFails("16", withVariants(variants(17)));
    }

    @Test
    void aVariantTextOf65CharactersFailsTheFile() {
        for (String key : List.of("id", "biome_group", "texture_set")) {
            JsonArray variants = variants(1);
            variants.get(0).getAsJsonObject().addProperty(key, "x".repeat(64));
            assertTrue(SpeciesDataCodecTest.parse(withVariants(variants)).isSuccess(), key);

            variants.get(0).getAsJsonObject().addProperty(key, "x".repeat(65));
            assertFails("64", withVariants(variants));
        }
    }

    @Test
    void theAnimalGetsTheValueCutToTheSliderRange() {
        NamedVariant blue =
                blue(
                        Map.of(
                                gene("aggression"), 40.0,
                                gene("stress_tolerance"), -45.0,
                                gene("agility"), 10.0));

        assertEquals(30, blue.applied(gene("aggression"), RANGE));
        assertEquals(-30, blue.applied(gene("stress_tolerance"), RANGE));
        assertEquals(10, blue.applied(gene("agility"), RANGE));
        assertEquals(0, blue.applied(gene("social"), RANGE), "a gene that it does not set");
        assertEquals(
                blue(
                        Map.of(
                                gene("aggression"), 30.0,
                                gene("stress_tolerance"), -30.0,
                                gene("agility"), 10.0)),
                blue.appliedAt(RANGE));
    }

    @Test
    void aVariantMadeInCodeIsCheckedAsTheFileIs() {
        Map<Genes.Gene, Double> genes = Map.of(gene("agility"), 10.0);
        assertRefused(() -> new NamedVariant("Blue", VariantLayer.OWN_SET, genes));
        assertRefused(() -> new NamedVariant("blue", "x".repeat(65), genes));
        assertRefused(() -> blue(Map.of(gene("health"), 10.0)));
        assertRefused(() -> blue(Map.of(gene("agility"), 101.0)));
        assertRefused(() -> blue(Map.of(gene("agility"), Double.NaN)));
    }

    /**
     * The view holds named variants and no list of the skin sets, which come with the species sync:
     * its bytes are those of its other parts.
     */
    @Test
    void theEditPayloadRoundTripsWithNoVariantList() {
        Map<Genes.Gene, Double> genes = Map.of(gene("agility"), 10.0);
        NamedVariant named = new NamedVariant("blue", "sorna", genes);
        EditViewPayload view =
                new EditViewPayload(
                        7, 1, HiddenColours.NONE, Optional.empty(), Map.of(), List.of(named));
        RegistryFriendlyByteBuf expected = viewUpToTheNamedVariants();
        expected.writeVarInt(1);
        expected.writeUtf("blue");
        expected.writeUtf("sorna");
        expected.writeVarInt(1);
        expected.writeUtf("agility");
        expected.writeDouble(10);
        // The count of the views of other dinosaurs.
        expected.writeVarInt(0);
        RegistryFriendlyByteBuf buf = newBuffer();

        EditViewPayload.STREAM_CODEC.encode(buf, view);

        assertEquals(expected, buf);
        assertEquals(view, EditViewPayload.STREAM_CODEC.decode(buf));
        assertFalse(buf.isReadable());
    }

    @Test
    void theViewRoundTripsItsNamedVariants() {
        SpeciesData data = SpeciesDataCodecTest.parse(withNamed(ALL_SEVEN)).getOrThrow();
        EditViewPayload view =
                new EditViewPayload(
                        7,
                        3,
                        HiddenColours.NONE,
                        Optional.empty(),
                        Map.of(),
                        data.look().namedVariants());
        RegistryFriendlyByteBuf buf = newBuffer();

        EditViewPayload.STREAM_CODEC.encode(buf, view);

        assertEquals(view, EditViewPayload.STREAM_CODEC.decode(buf));
        assertFalse(buf.isReadable());
        assertEquals("blue", view.namedVariants().getFirst().id());
    }

    /** The bytes end after the count: only a count that is checked first gives this exception. */
    @Test
    void aViewOfSeventeenNamedVariantsFailsTheDecode() {
        RegistryFriendlyByteBuf namedVariants = viewUpToTheNamedVariants();
        namedVariants.writeVarInt(NamedVariant.MAX_PER_SPECIES + 1);

        assertDecodeFails(namedVariants);
        assertEquals(16, NamedVariant.MAX_PER_SPECIES);
    }

    @Test
    void aViewWithATextOf65CharactersFailsTheDecode() {
        RegistryFriendlyByteBuf id = viewUpToTheNamedVariants();
        id.writeVarInt(1);
        id.writeUtf("x".repeat(65));
        assertDecodeFails(id);

        RegistryFriendlyByteBuf skin = viewUpToTheNamedVariants();
        skin.writeVarInt(1);
        skin.writeUtf("blue");
        skin.writeUtf("x".repeat(65));
        assertDecodeFails(skin);
    }

    @Test
    void aViewWithAGeneOutsideTheListOrEightGenesFailsTheDecode() {
        RegistryFriendlyByteBuf unknownGene = viewUpToTheGenes();
        unknownGene.writeVarInt(1);
        unknownGene.writeUtf("health");
        unknownGene.writeDouble(10);
        assertDecodeFails(unknownGene);

        RegistryFriendlyByteBuf tooMany = viewUpToTheGenes();
        tooMany.writeVarInt(NamedVariant.GENES.size() + 1);
        assertDecodeFails(tooMany);
    }

    private static void assertFails(String named, JsonObject file) {
        var error = SpeciesDataCodecTest.parse(file).error();
        assertTrue(error.isPresent(), () -> "a fault loads: " + named);
        String message = error.orElseThrow().message();
        assertTrue(message.contains(named), message);
    }

    private static void assertRefused(Executable maker) {
        assertThrows(IllegalArgumentException.class, maker);
    }

    private static void assertDecodeFails(RegistryFriendlyByteBuf buf) {
        assertThrows(DecoderException.class, () -> EditViewPayload.STREAM_CODEC.decode(buf));
    }

    private static Genes.Gene gene(String name) {
        return Genes.byName(name);
    }

    private static NamedVariant blue(Map<Genes.Gene, Double> genes) {
        return new NamedVariant("blue", VariantLayer.OWN_SET, genes);
    }

    private static JsonObject blueWith(String genes) {
        return withNamed("{\"id\": \"blue\", \"genes\": " + genes + "}");
    }

    /** A whole species file, which lists the variant {@code plain}, with these named variants. */
    private static JsonObject withNamed(String... entries) {
        JsonArray list = new JsonArray();
        for (String entry : entries) {
            list.add(JsonParser.parseString(entry));
        }
        return withLookKey("named_variants", list);
    }

    private static JsonObject withVariants(JsonArray variants) {
        return withLookKey("variants", variants);
    }

    private static JsonObject withLookKey(String key, JsonElement value) {
        JsonObject file = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        file.getAsJsonObject("look").add(key, value);
        return file;
    }

    private static String[] named(int count) {
        List<String> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add("{\"id\": \"v" + i + "\", \"genes\": {\"agility\": 10}}");
        }
        return entries.toArray(String[]::new);
    }

    private static JsonArray variants(int count) {
        JsonArray variants = new JsonArray();
        for (int i = 0; i < count; i++) {
            JsonObject variant = new JsonObject();
            variant.addProperty("id", "v" + i);
            variant.addProperty("biome_group", "forest");
            variant.addProperty("texture_set", "set_" + i);
            variants.add(variant);
        }
        return variants;
    }

    /** The bytes of a view with no hidden colour, close pair or link, up to its named variants. */
    private static RegistryFriendlyByteBuf viewUpToTheNamedVariants() {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(7);
        buf.writeVarInt(1);
        buf.writeVarInt(0);
        buf.writeBoolean(false);
        buf.writeVarInt(0);
        return buf;
    }

    /** The bytes of a view with one named variant, up to its genes. */
    private static RegistryFriendlyByteBuf viewUpToTheGenes() {
        RegistryFriendlyByteBuf buf = viewUpToTheNamedVariants();
        buf.writeVarInt(1);
        buf.writeUtf("blue");
        buf.writeUtf(VariantLayer.OWN_SET);
        return buf;
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
