package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Each shipped skin bakes into the texels that the drawing layer by layer gave: the base, then each
 * layer of the species' list in its place, a solid colour layer two times and any other one once.
 * The test lays these passes itself, from the shipped files, with the blending of the frame buffer.
 *
 * <p>The colours are those of the reference pictures: every colour layer has one, one layer is half
 * clear and one has a tint strength of 0.
 */
class BakeParityTest {
    private static final Map<String, List<Animal>> ANIMALS = animals();

    /** The layer that shows only on an animal that rests. */
    private static final String EYELIDS = "eyelids";

    /** The lowest alpha that a pass draws. */
    private static final int MIN_ALPHA = 26;

    private static final int OPAQUE = 255;

    /** The animal of the comparison. A Parasaurolophus with no pick has its crest from it. */
    private static final UUID ANIMAL = new UUID(1, 2);

    /** The rounding of a channel may differ by one level. */
    private static final int TOLERANCE = 1;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void forgetTheFiles() {
        SkinFiles.install(Map.of());
    }

    /**
     * An animal of the reference pictures.
     *
     * @param sex its sex
     * @param colours the colour of each colour layer
     * @param passes how many passes the recorded animal drew, or 0 where the files change with the
     *     skin sets
     */
    private record Animal(Gender sex, Map<String, LayerColour> colours, int passes) {}

    /** The horns of a Triceratops: their picks, and the layer that paints them. */
    private record Horns(String set, String colour, String layer) {}

    @Test
    void theTyrannosaurusBakesAsItsLayersDrew() throws IOException {
        checkBothSexes("tyrannosaurus_rex");
    }

    @Test
    void theVelociraptorBakesAsItsLayersDrew() throws IOException {
        checkBothSexes("velociraptor");
    }

    @Test
    void theDilophosaurusBakesAsItsLayersDrew() throws IOException {
        checkBothSexes("dilophosaurus");
    }

    @Test
    void theGallimimusBakesAsItsLayersDrew() throws IOException {
        checkBothSexes("gallimimus");
    }

    @Test
    void theBrachiosaurusBakesAsItsLayersDrew() throws IOException {
        checkBothSexes("brachiosaurus");
    }

    @Test
    void theParasaurolophusBakesAsItsLayersDrewWithOneOfItsCrests() throws IOException {
        checkBothSexes("parasaurolophus");
    }

    @Test
    void theTriceratopsBakesAsItsLayersDrewWithEachOfItsTwelveHornLooks() throws IOException {
        List<Horns> looks = new ArrayList<>();
        for (int set = 1; set <= 4; set++) {
            looks.add(new Horns("horn" + set, "brown", "horn" + set));
            looks.add(new Horns("horn" + set, "grey", "horn" + set + "_grey"));
            looks.add(new Horns("horn" + set, "black", "horn" + set + "_black"));
        }
        for (Animal animal : ANIMALS.get("triceratops")) {
            check("triceratops", animal, looks);
        }
    }

    private static void checkBothSexes(String species) throws IOException {
        for (Animal animal : ANIMALS.get(species)) {
            check(species, animal, List.of());
        }
    }

    /** Checks one skin in its fixed colours and with no colours, with each of some horn looks. */
    private static void check(String species, Animal animal, List<Horns> hornLooks)
            throws IOException {
        SpeciesProjection projection = projection(species);
        Map<Identifier, SparseLayer> files = new HashMap<>();
        Layered coloured = new Layered(animal.colours(), projection, animal.sex());
        Layered painted = new Layered(Map.of(), projection, animal.sex());

        // The horns are the last layers of the list, so one body serves every horn look.
        Map<String, Texture> horns = new LinkedHashMap<>();
        lay(read(species, animal.sex(), "base", files), true, coloured, painted);
        for (DinoLayer layer : inDrawingOrder(species, animal.sex())) {
            String name = layer.getLayerName();
            if (name.equals(EYELIDS) || isAnotherCrest(name)) {
                continue;
            }
            Texture texture = read(species, animal.sex(), name, files);
            if (name.startsWith("horn")) {
                horns.put(name, texture);
                continue;
            }
            assertTrue(horns.isEmpty(), name + " lies over the horns");
            lay(texture, false, coloured, painted);
        }

        SkinLooks.Source source = source(species, projection, files);
        for (Layered body : List.of(coloured, painted)) {
            if (hornLooks.isEmpty()) {
                compare(species, projection, source, body, null, files);
            }
            for (Horns look : hornLooks) {
                Layered whole = new Layered(body);
                whole.lay(horns.get(look.layer()), false);
                compare(species, projection, source, whole, look, files);
            }
        }
        if (animal.passes() > 0) {
            int hornPasses = hornLooks.isEmpty() ? 0 : 1;
            assertEquals(animal.passes(), coloured.passes + hornPasses, species + " passes");
        }
    }

    private static boolean isAnotherCrest(String layer) {
        return CrestLook.isRow(layer)
                && !CrestLook.isRowOf(layer, CrestLook.shape(new DinoData(), ANIMAL));
    }

    private static void lay(Texture texture, boolean isBasePass, Layered... drawings) {
        for (Layered drawing : drawings) {
            drawing.lay(texture, isBasePass);
        }
    }

    /** The layers of the base set, each at its place or under the layer that it names. */
    private static List<DinoLayer> inDrawingOrder(String species, Gender sex) {
        List<DinoLayer> layers = new ArrayList<>();
        for (SpeciesLayers.Layer row : SpeciesLayers.of(id(species), SkinSets.BASE, sex)) {
            DinoLayer layer = new DinoLayer(row.name(), row.colourIndex());
            layers.add(row.below() == null ? layer : layer.below(row.below()));
        }
        int[] ranks = DinoLayer.drawOrder(layers);
        DinoLayer[] drawn = new DinoLayer[ranks.length];
        for (int i = 0; i < ranks.length; i++) {
            drawn[ranks[i]] = layers.get(i);
        }
        return List.of(drawn);
    }

    private static void compare(
            String species,
            SpeciesProjection projection,
            SkinLooks.Source source,
            Layered drawing,
            @Nullable Horns horns,
            Map<Identifier, SparseLayer> files) {
        String what =
                "%s %s, %s, %s"
                        .formatted(
                                species,
                                drawing.sex.getSerializedName(),
                                drawing.colours.isEmpty() ? "no colours" : "fixed colours",
                                horns);
        SkinLooks.Animal animal =
                new SkinLooks.Animal()
                        .set(
                                id(species),
                                genome(drawing, horns),
                                ANIMAL,
                                SkinSets.of(projection.skins()).getFirst(),
                                id(species),
                                projection,
                                0);
        DrawnSkin.Look look = SkinLooks.lookOf(new DrawnSkin(), animal, source);
        for (BakeLayer layer : look.own().key().layers()) {
            assertTrue(files.containsKey(layer.texture()), what + " has " + layer.texture());
        }
        int[] baked = new int[drawing.argb.length];
        LayerCompositor.composite(baked, look.own().sources().get());

        int differing = 0;
        int first = -1;
        int drawn = 0;
        for (int texel = 0; texel < baked.length; texel++) {
            int expected = drawing.shown(texel);
            drawn += expected == 0 ? 0 : 1;
            if (!isClose(expected, baked[texel])) {
                differing++;
                first = first < 0 ? texel : first;
            }
        }
        assertTrue(drawn > 0, what + " draws nothing");
        if (differing > 0) {
            assertEquals(
                    Integer.toHexString(drawing.shown(first)),
                    Integer.toHexString(baked[first]),
                    what + ": " + differing + " texels differ, the first is " + first);
        }
    }

    private static boolean isClose(int expected, int actual) {
        return ARGB.alpha(expected) == ARGB.alpha(actual)
                && Math.abs(ARGB.red(expected) - ARGB.red(actual)) <= TOLERANCE
                && Math.abs(ARGB.green(expected) - ARGB.green(actual)) <= TOLERANCE
                && Math.abs(ARGB.blue(expected) - ARGB.blue(actual)) <= TOLERANCE;
    }

    private static DinoData genome(Layered drawing, @Nullable Horns horns) {
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        drawing.colours.forEach((name, colour) -> colours.put(VariantLayer.ownSet(name), colour));
        CloneVariation variation =
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.of(drawing.sex),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of());
        DinoData genome = new DinoData().withVariation(variation).withLayerColours(colours);
        return horns == null
                ? genome
                : genome.withLookChoices(
                        new LookChoices(
                                Phenotype.NONE,
                                Optional.of(horns.set()),
                                Optional.of(horns.colour()),
                                List.of()));
    }

    /** A drawing layer by layer into a frame buffer with 8 bits per channel. */
    private static final class Layered {
        private final Map<String, LayerColour> colours;
        private final SpeciesProjection projection;
        private final Gender sex;
        private int[] argb = {};
        private int passes;

        private Layered(
                Map<String, LayerColour> colours, SpeciesProjection projection, Gender sex) {
            this.colours = colours;
            this.projection = projection;
            this.sex = sex;
        }

        private Layered(Layered other) {
            this(other.colours, other.projection, other.sex);
            this.argb = other.argb.clone();
            this.passes = other.passes;
        }

        /**
         * Draws the passes of one layer. The base pass is solid and is drawn once; a layer draws
         * two times, but once when it is a detail layer or its colour is see-through.
         */
        private void lay(Texture texture, boolean isBasePass) {
            if (isBasePass) {
                this.argb = new int[texture.argb().length];
            }
            LayerColour colour = this.colours.get(texture.layer());
            boolean isSeeThrough = colour != null && colour.opacityPercent() < 100;
            int count = isBasePass || texture.isDetail() || isSeeThrough ? 1 : 2;
            this.passes += count;
            int packed =
                    colour == null
                            ? LayerTint.NONE
                            : LayerTint.pack(
                                    colour,
                                    this.projection.medianOf(
                                            VariantLayer.ownSet(texture.layer()), this.sex),
                                    texture.layer().equals("base"));
            for (int texel = 0; texel < this.argb.length; texel++) {
                int painted = texture.argb()[texel];
                if (ARGB.alpha(painted) < MIN_ALPHA) {
                    continue;
                }
                int drawn = colour == null ? painted : LayerTint.apply(painted, packed);
                if (isBasePass) {
                    this.argb[texel] = ARGB.opaque(drawn);
                    continue;
                }
                for (int pass = 0; pass < count; pass++) {
                    this.argb[texel] = over(drawn, this.argb[texel]);
                }
            }
        }

        /** What the finished skin shows of a texel: nothing, or a solid colour. */
        private int shown(int texel) {
            int colour = this.argb[texel];
            return ARGB.alpha(colour) < MIN_ALPHA ? 0 : ARGB.opaque(colour);
        }

        private static int over(int colour, int below) {
            double alpha = ARGB.alpha(colour) / (double) OPAQUE;
            double alphaBelow = ARGB.alpha(below) / (double) OPAQUE * (1 - alpha);
            double sum = alpha + alphaBelow;
            if (sum == 0) {
                return below;
            }
            return ARGB.color(
                    (int) Math.round(sum * OPAQUE),
                    mixed(ARGB.red(colour), alpha, ARGB.red(below), alphaBelow),
                    mixed(ARGB.green(colour), alpha, ARGB.green(below), alphaBelow),
                    mixed(ARGB.blue(colour), alpha, ARGB.blue(below), alphaBelow));
        }

        private static int mixed(int channel, double alpha, int below, double alphaBelow) {
            return (int) Math.round((channel * alpha + below * alphaBelow) / (alpha + alphaBelow));
        }
    }

    // The shipped files.

    /**
     * One layer file.
     *
     * @param layer the layer name
     * @param isDetail whether the layer keeps the colour of the artist
     * @param argb the texels, row by row
     */
    private record Texture(String layer, boolean isDetail, int[] argb) {}

    /** Reads a layer file of the base set, of the sex or of both sexes, and notes its texels. */
    private static Texture read(
            String species, Gender sex, String layer, Map<Identifier, SparseLayer> files)
            throws IOException {
        String folder = "textures/entity/" + species + "/";
        String file = folder + sex.getSerializedName() + "/" + layer + ".png";
        if (!exists(id(file))) {
            file = folder + "shared/" + layer + ".png";
        }
        try (InputStream stream = open(id(file))) {
            assertNotNull(stream, file + " is not on the test class path");
            BufferedImage image = ImageIO.read(stream);
            int width = image.getWidth();
            int height = image.getHeight();
            int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
            files.put(id(file), SparseLayer.of(argb, width, height));
            boolean isDetail =
                    SpeciesLayers.isDetail(id(species), VariantLayer.OWN_SET, sex, layer);
            return new Texture(layer, isDetail, argb);
        }
    }

    private static @Nullable InputStream open(Identifier file) {
        return BakeParityTest.class.getResourceAsStream(
                "/assets/" + file.getNamespace() + "/" + file.getPath());
    }

    private static boolean exists(Identifier file) {
        return BakeParityTest.class.getResource(
                        "/assets/" + file.getNamespace() + "/" + file.getPath())
                != null;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    private static SkinLooks.Source source(
            String species, SpeciesProjection projection, Map<Identifier, SparseLayer> files) {
        SkinFiles.install(Map.of(id(species), SkinFiles.check(projection, BakeParityTest::exists)));
        LayerSources texels = new BakerRig().baker.sources();
        Identifier base =
                files.keySet().stream()
                        .filter(file -> file.getPath().endsWith("/base.png"))
                        .findFirst()
                        .orElseThrow();
        texels.replace(
                LayerSources.decode(
                                List.of(new LayerSources.Skin(base, files.keySet(), false)),
                                (file, _) -> files.get(file),
                                Runnable::run)
                        .join());
        return new SkinLooks.Source(
                SpeciesLayers.OfSpecies::new, SkinFiles::of, texels, () -> species);
    }

    /** What a server sends of a shipped species. */
    private static SpeciesProjection projection(String species) throws IOException {
        String path = "/data/projectnublar/species/" + species + ".json";
        try (InputStream stream = BakeParityTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the test class path");
            var reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            SpeciesData data =
                    SpeciesData.CODEC
                            .parse(JsonOps.INSTANCE, GsonHelper.parse(reader))
                            .getOrThrow();
            List<SpeciesProjection.LayerMedian> medians =
                    data.look().palettes().stream()
                            .map(layer ->
                                    new SpeciesProjection.LayerMedian(
                                            layer.key(),
                                            layer.sex().orElse(null),
                                            layer.median().orElse(null)))
                            .toList();
            return new SpeciesProjection(
                    id(species),
                    1,
                    "cretaceous",
                    medians,
                    Optional.empty(),
                    0,
                    1,
                    1,
                    1,
                    1,
                    1,
                    SkinData.of(data));
        }
    }

    // The colours of the reference pictures.

    private static Map<String, List<Animal>> animals() {
        return Map.of(
                "tyrannosaurus_rex", tyrannosaurus(),
                "velociraptor", velociraptor(),
                "dilophosaurus", dilophosaurus(),
                "gallimimus", gallimimus(),
                "triceratops", triceratops(),
                "brachiosaurus", brachiosaurus(),
                "parasaurolophus", parasaurolophus());
    }

    private static List<Animal> tyrannosaurus() {
        return List.of(
                new Animal(
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xB5502A),
                                "belly", solid(0xE8D9A8),
                                "back", halfClear(0x2F7D32),
                                "pattern", untinted(0xD81B60)),
                        13),
                new Animal(
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x8E44AD),
                                "belly", solid(0xF0E0C0),
                                "back", halfClear(0x2E7D32),
                                "pattern", untinted(0xD81B60),
                                "feet", solid(0xE67E22),
                                "yellow", solid(0xF4C430)),
                        0));
    }

    private static List<Animal> velociraptor() {
        return List.of(
                new Animal(
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xE07A1F),
                                "belly", solid(0xF3E3B3),
                                "back", halfClear(0x7B1FA2),
                                "stripes", solid(0x1B5E20),
                                "head", solid(0x3E2723),
                                "feet", untinted(0xC62828)),
                        16),
                new Animal(
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x3C9A45),
                                "belly", solid(0xE6D690),
                                "yellow", halfClear(0xC2185B),
                                "stripes", solid(0x5D2E0C),
                                "head", solid(0x212121),
                                "feet", untinted(0xC62828)),
                        16));
    }

    private static List<Animal> dilophosaurus() {
        return List.of(
                new Animal(
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0x7E57C2),
                                "back", halfClear(0xD32F2F),
                                "belly", solid(0xFFE0B2),
                                "pattern", solid(0x33691E),
                                "red", solid(0xFF7043),
                                "whiteoutline", untinted(0x00796B)),
                        19),
                new Animal(
                        Gender.MALE,
                        Map.of(
                                "base", solid(0xEF8E19),
                                "back", halfClear(0x388E3C),
                                "belly", solid(0xFFF3C4),
                                "pattern", solid(0x4E342E),
                                "red", solid(0xAD1457)),
                        15));
    }

    private static List<Animal> gallimimus() {
        return List.of(
                new Animal(
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xD98295),
                                "body-darkness", halfClear(0x6A1B4D),
                                "peach", solid(0xFFAB91),
                                "tail-darkness", solid(0x8D3B2F),
                                "brown", solid(0x9E5A2B),
                                "body-stripes", solid(0x2E7D32),
                                "belly", solid(0xFFF0D0),
                                "tail-stripes", untinted(0x6A1B9A)),
                        18),
                new Animal(
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x558B2F),
                                "speckle", halfClear(0xBF360C),
                                "green", solid(0x9CCC3C),
                                "belly", solid(0xF5E6A8),
                                "tail", solid(0x7B3F00),
                                "pattern", solid(0xC9A227),
                                "body-stripes", untinted(0xAD1457)),
                        16));
    }

    private static List<Animal> triceratops() {
        return List.of(
                new Animal(
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0x8A8B2E),
                                "belly", halfClear(0xF2C14E),
                                "osteoderms", untinted(0x9C27B0)),
                        9),
                new Animal(
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x9B2D1F),
                                "midtone", solid(0xC75B39),
                                "darkercolor", halfClear(0x4A148C),
                                "pattern", solid(0xE0A030),
                                "head", solid(0x5E7D2A),
                                "brown", solid(0x6D4323),
                                "spots", solid(0xF1E3B0),
                                "eyesockets", untinted(0xD81B60)),
                        0));
    }

    private static List<Animal> brachiosaurus() {
        return List.of(
                new Animal(
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xFFD800),
                                "back", halfClear(0xC62828),
                                "belly", solid(0xFFE14D)),
                        8),
                new Animal(
                        Gender.MALE,
                        Map.of(
                                "base", solid(0xFFD800),
                                "back", halfClear(0x2E7D32),
                                "belly", solid(0xFFE14D),
                                "blue", untinted(0xD84315)),
                        10));
    }

    private static List<Animal> parasaurolophus() {
        return List.of(
                new Animal(
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0x00897B),
                                "greenback", halfClear(0xC62828),
                                "purpleback", solid(0x5E35B1),
                                "red", halfClear(0x00ACC1),
                                "yellow", halfClear(0x7CB342),
                                "stripes", solid(0x263238),
                                "feet", solid(0xFFB300),
                                "belly", untinted(0xD81B60)),
                        17),
                new Animal(
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x3949AB),
                                "greenback", halfClear(0xF57C00),
                                "blackback", solid(0x6D4C41),
                                "stripes", solid(0xFDD835),
                                "belly", untinted(0xD81B60)),
                        13));
    }

    private static LayerColour solid(int rgb) {
        return LayerColour.of(rgb);
    }

    private static LayerColour halfClear(int rgb) {
        return new LayerColour(rgb, 100, 50, 100);
    }

    private static LayerColour untinted(int rgb) {
        return new LayerColour(rgb, 100, 100, 0);
    }
}
