package net.dumbcode.projectnublar.client.renderer.bake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.client.renderer.mask.PatchKind;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** Two animals share a skin exactly when every value that changes a pixel is equal. */
class BakeKeyTest {
    private static final Identifier MODEL = id("velociraptor");
    private static final BakeLayer BASE = layer("base", 0xFF102030);
    private static final BakeLayer STRIPES = layer("stripes", 0xFF405060);

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    private static BakeLayer layer(String name, int colour) {
        return new BakeLayer(id("textures/entity/" + name + ".png"), colour, 2, BakeLayer.NO_MOVE);
    }

    private static BakeKey key(BakeLayer... layers) {
        return BakeKey.of(MODEL, List.of(layers), LookPart.PLAIN, 0);
    }

    private static BakeKey key(LookPart look) {
        return BakeKey.of(MODEL, List.of(BASE, STRIPES), look, 0);
    }

    private static LookPart pigment(double strength, LookPart.Patch patch) {
        return new LookPart(
                1,
                new LookPart.TableEntry(id("velociraptor"), "sorna", true),
                false,
                new LookPart.HalfPart(
                        List.of("albino"), LookPart.strengthStep(strength), patch, null),
                null);
    }

    private static LookPart chimera(int secondColour, int passes, LookPart.Split split) {
        return new LookPart(
                1,
                null,
                false,
                LookPart.HalfPart.NONE,
                new LookPart.SecondPart(
                        LookPart.HalfPart.NONE,
                        List.of(
                                new LookPart.SecondLayer(0xFF102030, 2),
                                new LookPart.SecondLayer(secondColour, passes)),
                        split,
                        0x8EDBEE,
                        true));
    }

    @Test
    void equalFilesColoursOrderAndModelGiveOneKey() {
        BakeKey first = key(layer("base", 0xFF102030), layer("stripes", 0xFF405060));
        BakeKey second =
                BakeKey.of(
                        id("velociraptor"),
                        new ArrayList<>(List.of(BASE, STRIPES)),
                        new LookPart(
                                1,
                                null,
                                false,
                                new LookPart.HalfPart(new ArrayList<>(), 0, null, null),
                                null),
                        0);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void aChangedFileColourOrderOrModelGivesAnotherKey() {
        BakeKey key = key(BASE, STRIPES);

        assertNotEquals(key, key(BASE, layer("spots", 0xFF405060)));
        assertNotEquals(key, key(BASE, layer("stripes", 0xFF405061)));
        assertNotEquals(key, key(STRIPES, BASE));
        assertNotEquals(key, key(BASE));
        assertNotEquals(
                key, key(BASE, new BakeLayer(STRIPES.texture(), 0xFF405060, 1, BakeLayer.NO_MOVE)));
        assertNotEquals(
                key,
                BakeKey.of(id("velociraptor_sorna"), List.of(BASE, STRIPES), LookPart.PLAIN, 0));
        assertNotEquals(key, BakeKey.of(MODEL, List.of(BASE, STRIPES), LookPart.PLAIN, 1));
    }

    /** The key takes four values, and none of them is the size or the age of an animal. */
    @Test
    void growthIsNotInTheKey() {
        Set<String> parts =
                Arrays.stream(BakeKey.class.getDeclaredMethods())
                        .filter(method -> Modifier.isPublic(method.getModifiers()))
                        .filter(method -> !Modifier.isStatic(method.getModifiers()))
                        .map(Method::getName)
                        .collect(Collectors.toSet());

        assertEquals(
                Set.of("model", "layers", "look", "carcassStep", "equals", "hashCode", "toString"),
                parts);
    }

    @Test
    void theKeyKeepsItsValueWhenTheSourceListChanges() {
        List<BakeLayer> layers = new ArrayList<>(List.of(BASE, STRIPES));
        List<String> conditions = new ArrayList<>(List.of("albino"));
        LookPart look =
                new LookPart(
                        1, null, false, new LookPart.HalfPart(conditions, 20, null, null), null);
        BakeKey key = BakeKey.of(MODEL, layers, look, 0);
        int hash = key.hashCode();

        layers.set(1, layer("stripes", 0xFF000000));
        conditions.add("piebald");

        assertEquals(List.of(BASE, STRIPES), key.layers());
        assertEquals(List.of("albino"), key.look().main().conditions());
        assertEquals(hash, key.hashCode());
    }

    @Test
    void equalFilesWithAnotherChromaFactorGiveAnotherKey() {
        LookPart fainter = new LookPart(0.65, null, false, LookPart.HalfPart.NONE, null);

        assertNotEquals(key(LookPart.PLAIN), key(fainter));
    }

    @Test
    void twoPlainLookPartsAreEqual() {
        assertEquals(
                LookPart.PLAIN,
                new LookPart(
                        1, null, false, new LookPart.HalfPart(List.of(), 0, null, null), null));
    }

    @Test
    void oneDetailFileThatMovesToTwoColoursGivesTwoKeys() {
        Identifier eyes = id("textures/entity/eyes.png");
        BakeLayer amber = new BakeLayer(eyes, 0xFFFFFFFF, 1, 0xFFFFB93C);
        BakeLayer green = new BakeLayer(eyes, 0xFFFFFFFF, 1, 0xFFC8F03C);
        BakeLayer black = new BakeLayer(eyes, 0xFFFFFFFF, 1, 0xFF000000);
        BakeLayer own = new BakeLayer(eyes, 0xFFFFFFFF, 1, BakeLayer.NO_MOVE);

        assertNotEquals(key(BASE, amber), key(BASE, green));
        assertNotEquals(key(BASE, own), key(BASE, black));
    }

    @Test
    void twoStrengthsInsideOneStepGiveOneKeyAndOneStrengthForTheTint() {
        assertEquals(24, LookPart.strengthStep(0.745));
        assertEquals(24, LookPart.strengthStep(0.755));
        assertEquals(25, LookPart.strengthStep(0.77));
        assertEquals(0, LookPart.strengthStep(0));
        assertEquals(32, LookPart.strengthStep(1));

        assertEquals(key(pigment(0.745, null)), key(pigment(0.755, null)));
        assertNotEquals(key(pigment(0.745, null)), key(pigment(0.77, null)));
        assertEquals(0.75, LookPart.strengthOf(24), 1e-9);
        assertEquals(1, LookPart.strengthOf(32), 1e-9);
    }

    @Test
    void anotherPatchSeedPatternOrSpreadStepGivesAnotherKey() {
        LookPart.Patch patch =
                new LookPart.Patch(PatchKind.MOTTLED, 7, 50, 0.5, LookPart.Patch.FULL);
        BakeKey key = key(pigment(0.8, patch));

        assertNotEquals(key, key(pigment(0.8, null)));
        assertNotEquals(
                key, key(pigment(0.8, new LookPart.Patch(PatchKind.MOTTLED, 8, 50, 0.5, -1))));
        assertNotEquals(
                key, key(pigment(0.8, new LookPart.Patch(PatchKind.SPLASHES, 7, 50, 0.5, -1))));
        assertNotEquals(
                key, key(pigment(0.8, new LookPart.Patch(PatchKind.MOTTLED, 7, 50, 0.5, 3))));
    }

    @Test
    void twoChimerasWithAnotherSecondColourHaveTwoKeys() {
        LookPart.Split split = new LookPart.Split(PatchKind.SPLIT_LENGTH, 0, 0);
        BakeKey key = key(chimera(0xFF405060, 2, split));

        assertEquals(key, key(chimera(0xFF405060, 2, split)));
        assertNotEquals(key, key(chimera(0xFF405061, 2, split)));
        assertNotEquals(key, key(chimera(0xFF405060, 1, split)));
        assertNotEquals(
                key,
                key(chimera(0xFF405060, 2, new LookPart.Split(PatchKind.SPLIT_SLANTED, 0, 30))));
    }
}
