package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A genome keeps each layer colour under the name of its layer, never under the layer's place in
 * the layer table ({@link SpeciesLayers}) (F1.5b Task 14). So a later change of the table, which
 * reorders, adds or removes rows, moves no saved colour and loses none. Each test changes the table
 * by a test list, a changed copy of the male Tyrannosaurus list, and saves and loads the genome
 * while that list is the table.
 */
class DinoDataLayerNamesTest {
    private static final Identifier REX =
            Identifier.fromNamespaceAndPath("projectnublar", "tyrannosaurus_rex");
    private static final String YELLOW = "yellow";
    private static final VariantLayer YELLOW_KEY = VariantLayer.ownSet(YELLOW);
    private static final int FIRST_RGB = 0x203040;
    private static final int RGB_STEP = 0x0A0A0A;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aColourStaysOnItsNamedLayerWhenTheTableIsReordered() {
        List<SpeciesLayers.Layer> table = rexMale();
        Map<VariantLayer, LayerColour> colours = coloursOf(table);
        DinoData saved = decode(encode(new DinoData().withLayerColours(colours)));
        List<SpeciesLayers.Layer> reordered = new ArrayList<>(table);
        Collections.rotate(reordered, 1);
        for (SpeciesLayers.Layer layer : table) {
            assertNotEquals(
                    table.indexOf(layer),
                    reordered.indexOf(layer),
                    layer.name() + " keeps its place in the test list");
        }

        // The genome is saved again through the reordered table: each of its layers in turn.
        Map<VariantLayer, LayerColour> throughReordered = new HashMap<>();
        for (SpeciesLayers.Layer layer : reordered) {
            VariantLayer key = VariantLayer.ownSet(layer.name());
            LayerColour colour = saved.layerColour(key);
            if (!colour.isUnset()) {
                throughReordered.put(key, colour);
            }
        }
        DinoData resaved = decode(encode(saved.withLayerColours(throughReordered)));

        assertEquals(colours, resaved.layerColours());
        assertEquals(drawnThrough(saved, table), drawnThrough(resaved, table));
    }

    @Test
    void aColourOfARemovedLayerIsKeptAndComesBack() {
        List<SpeciesLayers.Layer> table = rexMale();
        Map<VariantLayer, LayerColour> colours = coloursOf(table);
        DinoData original = new DinoData().withLayerColours(colours);
        CompoundTag saved = encode(original);
        int yellowPlace = namesOf(table).indexOf(YELLOW);
        List<SpeciesLayers.Layer> withoutYellow = new ArrayList<>(table);
        SpeciesLayers.Layer yellow = withoutYellow.remove(yellowPlace);
        assertFalse(namesOf(withoutYellow).contains(YELLOW), "the test list still has the yellow");
        assertFalse(colours.get(YELLOW_KEY).isUnset(), "the yellow has a colour");

        // A save and a load while the table lacks the yellow: the saved name stays.
        DinoData loaded = decode(encode(decode(saved)));
        assertEquals(colours.get(YELLOW_KEY), loaded.layerColour(YELLOW_KEY));
        assertEquals(drawnThrough(original, withoutYellow), drawnThrough(loaded, withoutYellow));

        // The row comes back: the yellow draws its colour again.
        List<SpeciesLayers.Layer> back = new ArrayList<>(withoutYellow);
        back.add(yellowPlace, yellow);
        assertEquals(colours.get(YELLOW_KEY), loaded.colourOf(YELLOW));
        assertEquals(drawnThrough(original, table), drawnThrough(loaded, back));
    }

    private static List<SpeciesLayers.Layer> rexMale() {
        List<SpeciesLayers.Layer> table = SpeciesLayers.of(REX, VariantLayer.OWN_SET, Gender.MALE);
        assertTrue(namesOf(table).contains(YELLOW), "the male Tyrannosaurus has its yellow");
        return table;
    }

    /** A colour of its own for each layer of {@code table} that is not a detail layer. */
    private static Map<VariantLayer, LayerColour> coloursOf(List<SpeciesLayers.Layer> table) {
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        int rgb = FIRST_RGB;
        for (SpeciesLayers.Layer layer : table) {
            if (layer.kind() != SpeciesLayers.Kind.DETAIL) {
                colours.put(VariantLayer.ownSet(layer.name()), LayerColour.of(rgb));
                rgb += RGB_STEP;
            }
        }
        return Map.copyOf(colours);
    }

    /** The colour that each layer of {@code table} draws with, in the table's order. */
    private static Map<String, LayerColour> drawnThrough(
            DinoData genome, List<SpeciesLayers.Layer> table) {
        Map<String, LayerColour> drawn = new LinkedHashMap<>();
        for (SpeciesLayers.Layer layer : table) {
            drawn.put(layer.name(), genome.colourOf(layer.name()));
        }
        return drawn;
    }

    private static List<String> namesOf(List<SpeciesLayers.Layer> table) {
        return table.stream().map(SpeciesLayers.Layer::name).toList();
    }

    private static CompoundTag encode(DinoData data) {
        return (CompoundTag) DinoData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
    }

    private static DinoData decode(CompoundTag tag) {
        return DinoData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }
}
