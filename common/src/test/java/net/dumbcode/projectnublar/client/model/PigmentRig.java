package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.OkLab;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PiebaldPattern;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGene;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers.Kind;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin.Look;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * Two species with their skin sets, files, model and pigment tables, and the genomes of their rare
 * animals. Each expected colour of a test comes from the reference tool, {@code
 * tools/pigment/step.py}.
 */
final class PigmentRig {
    static final Identifier RAPTOR = id("velociraptor");
    static final Identifier SORNA_MODEL = id("velociraptor_sorna");
    static final Identifier TRICERATOPS = id("triceratops");
    static final UUID ANIMAL = new UUID(4, 6);

    static final SkinSet BASE = set("", null, 1);
    static final SkinSet JW = set("jw", null, 0.65);
    static final SkinSet GREEN = set("green", null, 1);
    static final SkinSet SORNA = set("sorna", SORNA_MODEL, 1);
    static final List<SkinSet> SETS = List.of(BASE, JW, GREEN, SORNA);

    /** The side of a skin of the test, in texels; each texel is a block of the patches. */
    static final int SIDE = 16;

    // Where the layers have paint. The base paints every texel.
    static final int BASE_ROW = 0;
    static final int BACK_ROW = 1;
    static final int BELLY_ROW = 9;
    static final int EYES_ROW = 4;
    static final int HORNS_ROW = 6;
    static final int FRILLS_ROW = 7;
    static final int CREST_ROW = 13;

    /** The columns of the eyes row: a pupil, a highlight and an iris. */
    static final int PUPIL = 0;

    static final int HIGHLIGHT = 1;
    static final int IRIS = 2;
    static final int EYE_WIDTH = 6;

    /** The bones of the crest have the texels from here on, down and to the right. */
    static final int CREST_LEFT = 8;

    static final int CREST_TOP = 12;

    // The paint of the files.
    static final int BROWN = 0x7A5C33;
    static final int LIGHTER_BROWN = 0x8A6C43;
    static final int DARK = 0x4A3A28;
    static final int SAND = 0xB09A70;
    static final int AMBER = 0xDEA430;
    static final int LEAF = 0x8FB040;
    static final int SKY = 0x5090C0;
    static final int LID = 0x5A4630;
    static final int HORN = 0x605040;
    static final int TIP = 0xC8A020;
    static final int CREST = 0xA03828;
    static final int FRILL = 0xA82820;

    // The colours of the looks.
    static final int ALBINO_SKIN = 0xD8C0B8;
    static final int ALBINO_BACK = 0xC8B0A8;
    static final int ALBINO_BELLY = 0xE0E0E0;
    static final int ALBINO_JW_BELLY = 0xF0D8C8;
    static final int ALBINO_IRIS = 0xE05070;
    static final int ALBINO_JW_IRIS = 0xC03050;
    static final int ALBINO_PUPIL = 0x55142B;
    static final int ALBINO_LID = 0xD8B0A8;
    static final int ALBINO_HORN = 0xD0C8C0;
    static final int ALBINO_TIP = 0xF0E0A0;
    static final int ALBINO_FRILL = 0xF0C8C0;
    static final int PALE_SKIN = 0xA0B098;
    static final int WHITE_SKIN = 0xF4F4F0;
    static final int VITILIGO_IRIS = 0xB08040;

    /** The baker with its frames and its other thread. */
    final BakerRig bakes = new BakerRig();

    Predicate<Identifier> exists = _ -> true;
    @Nullable PigmentTable raptorTable = raptorTable();

    /** Whether the JW set and the green one have a frill, as two sets of the Dilophosaurus have. */
    boolean hasFrills;

    /** The side of the eyes files; another one than {@link #SIDE} does not fit the skin. */
    int eyesSide = SIDE;

    // The species of the test.

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    static SkinSet set(String id, @Nullable Identifier model, double maleStrength) {
        return new SkinSet(
                id,
                id,
                List.of(),
                Optional.ofNullable(model).map(files -> new SkinModel(files, 1, 1, 1)),
                new SkinNumbers(1, 0, 0, 1, 1),
                maleStrength);
    }

    static SpeciesLayers.Layer row(String name, Kind kind, String... hides) {
        int colour = kind == Kind.DETAIL ? SpeciesLayers.FIXED : 1;
        return new SpeciesLayers.Layer(name, kind, colour, null, false, null, List.of(hides));
    }

    /**
     * Each set has a back, a belly, eyes and eyelids on its own model; the green one has no
     * eyelids. The Sorna set has a crest for the model of the species, and it hides the crest of
     * the body.
     */
    static List<SpeciesLayers.Layer> raptorRows(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        if (Objects.equals(set.model().map(SkinModel::files).orElse(null), model)) {
            List<SpeciesLayers.Layer> rows =
                    new ArrayList<>(
                            List.of(
                                    row("back", Kind.PATTERN),
                                    row("belly", Kind.BELLY),
                                    row("eyes", Kind.DETAIL)));
            if (set != GREEN) {
                rows.add(row("eyelids", Kind.DETAIL));
            }
            return rows;
        }
        return set == SORNA && model == null
                ? List.of(row("crest", Kind.PATTERN, "crest1", "crest2"))
                : List.of();
    }

    private List<SpeciesLayers.Layer> rowsWithFrills(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        List<SpeciesLayers.Layer> rows = new ArrayList<>(raptorRows(set, model, sex));
        if (this.hasFrills && model == null && (set == JW || set == GREEN)) {
            rows.add(row("frills", Kind.DETAIL));
        }
        return rows;
    }

    static List<SpeciesLayers.Layer> triceratopsRows() {
        return List.of(
                row("eyes", Kind.DETAIL),
                row("horn2_grey", Kind.DETAIL),
                row("horn2_yellow", Kind.DETAIL));
    }

    static SpeciesProjection projection(Identifier species) {
        List<SkinSet> sets = species.equals(RAPTOR) ? SETS : List.of(BASE);
        return new SpeciesProjection(
                species,
                2,
                "cretaceous",
                List.of(
                        new SpeciesProjection.LayerMedian(
                                layer("", "back"), null, new Palette.Median(30, 22))),
                Optional.empty(),
                0,
                1,
                1,
                1,
                1,
                1,
                new SkinData(sets.stream().map(SkinData.Entry::new).toList(), Optional.empty()));
    }

    // The files of the test.

    SparseLayer painted(Identifier file) {
        String path = file.getPath();
        String name = path.substring(path.lastIndexOf('/') + 1, path.length() - ".png".length());
        boolean isJw = path.contains("/jw/");
        int side = name.equals("eyes") ? this.eyesSide : SIDE;
        int[] argb = new int[side * side];
        switch (name) {
            case "base" -> {
                Arrays.fill(argb, ARGB.opaque(BROWN));
                argb[at(BASE_ROW, 1)] = ARGB.opaque(LIGHTER_BROWN);
            }
            case "back" -> fill(argb, BACK_ROW, 0, SIDE, DARK);
            case "belly" -> fill(argb, BELLY_ROW, 0, SIDE, SAND);
            case "eyes" -> {
                fill(argb, EYES_ROW, 0, EYE_WIDTH, isJw ? LEAF : ofGreenOr(path, AMBER));
                argb[at(EYES_ROW, PUPIL)] = ARGB.opaque(0);
                argb[at(EYES_ROW, HIGHLIGHT)] = ARGB.opaque(0xFFFFFF);
            }
            case "eyelids" -> fill(argb, EYES_ROW, 0, EYE_WIDTH, LID);
            case "crest" -> fill(argb, CREST_ROW, CREST_LEFT, CREST_LEFT + 4, CREST);
            case "frills" -> fill(argb, FRILLS_ROW, 0, SIDE, isJw ? FRILL : LEAF);
            case "horn2_grey" -> fill(argb, HORNS_ROW, 0, SIDE, HORN);
            case "horn2_yellow" -> fill(argb, HORNS_ROW, 0, 4, TIP);
            default -> throw new IllegalArgumentException(path);
        }
        return SparseLayer.of(argb, side, side);
    }

    static int ofGreenOr(String path, int other) {
        return path.contains("/green/") ? SKY : other;
    }

    static void fill(int[] argb, int row, int from, int to, int rgb) {
        Arrays.fill(argb, at(row, from), at(row, to), ARGB.opaque(rgb));
    }

    static int at(int row, int column) {
        return row * SIDE + column;
    }

    /**
     * One side of a body from the top of the skin down to the crest, its tail beside the crest, and
     * the crest itself in two bones.
     */
    static ModelSurface surface(Identifier model, int skinSize) {
        assertEquals(RAPTOR, model);
        assertEquals(SIDE, skinSize);
        return SURFACE;
    }

    static final ModelSurface SURFACE =
            ModelSurface.of(
                    List.of(
                            side("body", 0, 0, SIDE, CREST_TOP),
                            side("tail1", 0, CREST_TOP, CREST_LEFT, SIDE),
                            side("crest1", CREST_LEFT, CREST_TOP, CREST_LEFT + 4, SIDE),
                            side("crest2", CREST_LEFT + 4, CREST_TOP, SIDE, SIDE)),
                    Map.of("tail1", "body", "crest1", "body", "crest2", "crest1"),
                    SIDE,
                    1);

    static ModelSurface.Face side(String bone, int u0, int v0, int u1, int v1) {
        float[] corners = {
            -2, SIDE - v0, u0,
            -2, SIDE - v0, u1,
            -2, SIDE - v1, u1,
            -2, SIDE - v1, u0
        };
        return new ModelSurface.Face(bone, corners, u0, v0, u1, v1);
    }

    // The pigment tables of the test.

    static PigmentTable.Layer paint(String role, int rgb, PigmentTable.Part... parts) {
        return new PigmentTable.Layer(
                new PigmentTable.Paint(role, OkLab.of(ARGB.opaque(rgb))), List.of(parts));
    }

    static PigmentTable.Layer eyes(int iris) {
        var pupil = new PigmentTable.Paint("pupil", OkLab.of(ARGB.opaque(0)));
        var highlight = new PigmentTable.Paint("highlight", OkLab.of(0xFFFFFFFF));
        return paint(
                "eyes",
                iris,
                new PigmentTable.Part(pupil, new PigmentTable.Darkest(8)),
                new PigmentTable.Part(highlight, new PigmentTable.Lightest(250)));
    }

    static Map<String, OkLab> look(Map<String, Integer> colours) {
        Map<String, OkLab> look = new HashMap<>();
        colours.forEach((role, rgb) -> look.put(role, OkLab.of(ARGB.opaque(rgb))));
        return look;
    }

    static PigmentTable.Skin entry(String set, Gender sex, int belly, int eyes, int iris) {
        return new PigmentTable.Skin(
                set,
                sex,
                Map.of(
                        "base", paint("base", BROWN),
                        "back", paint("back", DARK),
                        "belly", paint("belly", SAND),
                        "crest", paint("crest", CREST),
                        "frills", paint("frills", set.equals("green") ? LEAF : FRILL),
                        "eyes", eyes(eyes),
                        "eyelids", paint("eyelids", LID),
                        "horn2_grey", paint("horns", HORN),
                        "horn2_yellow", paint("horn_tips", TIP)),
                Map.of(
                        "albino",
                                look(
                                        Map.of(
                                                "base", ALBINO_SKIN,
                                                "back", ALBINO_BACK,
                                                "belly", belly,
                                                "eyes", iris,
                                                "pupil", ALBINO_PUPIL,
                                                "eyelids", ALBINO_LID,
                                                "frills", ALBINO_FRILL,
                                                "horns", ALBINO_HORN,
                                                "horn_tips", ALBINO_TIP)),
                        "hypomelanistic", look(Map.of("base", PALE_SKIN)),
                        "leucistic", look(Map.of("base", WHITE_SKIN)),
                        "vitiligo", look(Map.of("eyes", VITILIGO_IRIS))),
                List.of("back"),
                List.of("eyes"),
                new PigmentTable.Limits(PigmentTable.Gamut.CHROMA, Map.of(), List.of()));
    }

    /** The entries of three sets for both sexes; the crest and the Sorna set have no albino. */
    static PigmentTable raptorTable() {
        List<PigmentTable.Skin> entries = new ArrayList<>();
        for (Gender sex : Gender.values()) {
            entries.add(entry("", sex, ALBINO_BELLY, AMBER, ALBINO_IRIS));
            entries.add(entry("jw", sex, ALBINO_JW_BELLY, LEAF, ALBINO_JW_IRIS));
            entries.add(entry("green", sex, ALBINO_BELLY, SKY, ALBINO_IRIS));
            entries.add(entry("sorna", sex, ALBINO_BELLY, AMBER, ALBINO_IRIS));
        }
        return new PigmentTable(entries);
    }

    @Nullable
    PigmentTable tableOf(Identifier species) {
        return this.raptorTable == null || species.equals(RAPTOR)
                ? this.raptorTable
                : new PigmentTable(
                        List.of(entry("", Gender.MALE, ALBINO_BELLY, AMBER, ALBINO_IRIS)));
    }

    SkinLooks.Source source() {
        Map<Identifier, SkinFiles.OfSpecies> files = new HashMap<>();
        for (Identifier species : List.of(RAPTOR, TRICERATOPS)) {
            files.put(
                    species,
                    SkinFiles.check(
                            species,
                            SkinSets.of(projection(species).skins()),
                            (set, model, sex) ->
                                    species.equals(RAPTOR)
                                            ? rowsWithFrills(set, model, sex)
                                            : triceratopsRows(),
                            this.exists));
        }
        SkinFiles.install(files);
        List<LayerSources.Skin> skins =
                files.values().stream().flatMap(of -> of.skins().stream()).toList();
        LayerSources texels = this.bakes.baker.sources();
        texels.replace(
                LayerSources.decode(skins, (file, _) -> painted(file), Runnable::run).join());
        Object loads = new Object();
        return new SkinLooks.Source(
                species ->
                        species.equals(RAPTOR)
                                ? this::rowsWithFrills
                                : (_, _, _) -> triceratopsRows(),
                SkinFiles::of,
                texels,
                () -> loads,
                this::tableOf,
                PigmentRig::surface);
    }

    // The genomes of the test.

    static DinoData animal(Gender sex, String variant) {
        return withPicks(sex, variant, null);
    }

    static DinoData withPicks(Gender sex, String variant, @Nullable LayerPicks picks) {
        Phenotype look =
                new Phenotype(Optional.of(variant), Optional.empty(), Optional.ofNullable(picks));
        DinoData genome =
                new DinoData()
                        .withLookChoices(
                                new LookChoices(
                                        look, Optional.empty(), Optional.empty(), List.of()));
        return rolled(genome, sex, PigmentLook.NONE, false);
    }

    static DinoData rolled(DinoData genome, Gender sex, PigmentLook look, boolean yellowTips) {
        return genome.withVariation(
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.of(sex),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of(),
                        Optional.of(new CloneVariation.RolledHorns("horn2", "grey")),
                        yellowTips,
                        false,
                        look));
    }

    static DinoData showing(
            DinoData genome, PigmentCondition condition, double strength, long seed) {
        return showing(genome, condition, new HalfLook(strength, seed, Optional.empty(), 0));
    }

    static DinoData showing(DinoData genome, PigmentCondition condition, HalfLook half) {
        PigmentLook look = new PigmentLook(half, Optional.empty(), Optional.empty());
        return rolled(genome, genome.gender(), look, genome.variation().yellowTips())
                .withPigment(genome.pigment().with(geneOf(condition), condition, condition));
    }

    static PigmentGene geneOf(PigmentCondition condition) {
        return Objects.requireNonNull(condition.gene());
    }

    /** An albino of the full strength. */
    static DinoData albino(DinoData genome) {
        return showing(genome, PigmentCondition.ALBINO, 1, 5);
    }

    static DinoData piebald(DinoData genome, long seed, int seeds, double coverage) {
        Piebald patches = new Piebald(PiebaldPattern.MOTTLED, seeds, coverage);
        return showing(
                genome, PigmentCondition.PIEBALD, new HalfLook(1, seed, Optional.of(patches), 0));
    }

    static LayerPicks eyesOf(String set) {
        return new LayerPicks(Map.of("eyes", set), List.of(layer("", "back"), layer("", "belly")));
    }

    static VariantLayer layer(String set, String name) {
        return new VariantLayer(set, name);
    }

    // The looks of the test.

    static SkinLooks.Animal of(Identifier species, DinoData genome, int step) {
        SpeciesProjection projection = projection(species);
        SkinSet set =
                SkinSets.resolve(
                        SkinSets.of(projection.skins()),
                        genome.lookChoices().phenotype().modelVariant());
        return new SkinLooks.Animal().set(species, genome, ANIMAL, set, species, projection, step);
    }

    Look lookOf(SkinLooks.Animal animal) {
        return SkinLooks.lookOf(new DrawnSkin(), animal, source());
    }

    Look lookOf(DinoData genome) {
        return lookOf(of(RAPTOR, genome, 0));
    }

    BakeKey keyOf(DinoData genome) {
        return lookOf(genome).own().key();
    }

    /** The finished skin of a request, as RGB; -1 for a clear texel. */
    static int[] baked(DrawnSkin.Request request) {
        int[] texels = new int[SIDE * SIDE];
        LayerCompositor.composite(texels, request.sources().get());
        return Arrays.stream(texels)
                .map(argb -> ARGB.alpha(argb) == 0 ? -1 : argb & LayerColour.MAX_RGB)
                .toArray();
    }

    int[] baked(DinoData genome) {
        return baked(lookOf(genome).own());
    }

    static void assertColour(int expected, int actual, String what) {
        int off = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            off = Math.max(off, Math.abs((expected >> shift & 0xFF) - (actual >> shift & 0xFF)));
        }
        assertTrue(
                actual >= 0 && off <= 1,
                () -> "%s: %06X in place of %06X".formatted(what, actual, expected));
    }

    static List<String> files(BakeKey key) {
        return key.layers().stream()
                .map(layer -> layer.texture().getPath())
                .map(path -> path.replaceFirst("textures/entity/[a-z]+/", ""))
                .map(path -> path.replace(".png", ""))
                .toList();
    }
}
