package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.ChimeraSplit;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EyeSide;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.PatchRanges;
import net.dumbcode.projectnublar.api.dinosaur.PiebaldPattern;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoPattern;
import net.dumbcode.projectnublar.client.model.ModelSurfaces;
import net.dumbcode.projectnublar.client.renderer.bake.LookPart;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.mask.EyeshineMask;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.dumbcode.projectnublar.clientgametest.LookStudio.Distinct;
import net.dumbcode.projectnublar.clientgametest.LookStudio.Portrait;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The steps of {@link LooksClientGameTest} on the pigment looks. Every look has the full strength,
 * as the approved sheets have, and patches of a fixed seed. GameTest thread only.
 */
final class LookPigments {
    private static final String NORMAL = "unchanged";
    private static final String VITILIGO = "vitiligo";
    private static final String CHIMERA = "chimera";

    /** The looks in the places of the approved sheet of the male Tyrannosaurus, then two more. */
    private static final List<String> TYRANNOSAURUS_ORDER =
            List.of(
                    NORMAL,
                    "albino",
                    "amelanistic",
                    "leucistic",
                    "piebald",
                    "hypomelanistic",
                    "isabelline",
                    "ino",
                    VITILIGO,
                    "melanistic",
                    "erythristic",
                    "xanthic",
                    "axanthic",
                    "anerythristic",
                    "cyan",
                    "abundant",
                    CHIMERA);

    /** The looks in the places of the approved sheet of the Gallimimus, after its title. */
    private static final List<String> GALLIMIMUS_ORDER =
            List.of(
                    NORMAL,
                    "albino",
                    "amelanistic",
                    "leucistic",
                    "piebald",
                    "hypomelanistic",
                    "isabelline",
                    "ino",
                    VITILIGO,
                    "melanistic",
                    "abundant",
                    "erythristic",
                    "xanthic",
                    "axanthic",
                    "anerythristic",
                    "cyan",
                    CHIMERA);

    private static final int COLUMNS = 3;
    private static final int PATTERN_COLUMNS = 4;

    private static final long PATCH_SEED = 20_261_224;
    private static final double ABUNDANT_GROWTH = 0.8;

    /** So slow that no step passes while the test runs. */
    private static final int SPREAD_TICKS = 16_000_000;

    private static final int EYE_COLOUR = 0x40A0FF;

    /** The head of the male Tyrannosaurus, for the pictures of the patches near by. */
    private static final Set<String> HEAD =
            Set.of("head", "head2", "snout1", "snout3", "jawLower1", "crest1L", "crest1R");

    private final LookStudio studio;
    private final StillAnimalScene scene;

    LookPigments(LookStudio studio) {
        this.studio = studio;
        this.scene = studio.scene;
    }

    /**
     * The 14 conditions, a vitiligo and a chimera, on two species, each beside its approved sheet.
     */
    void eachConditionHasItsOwnSkin() {
        List<@Nullable BufferedImage> tyrannosaurus =
                sheetOf(Body.TYRANNOSAURUS, TYRANNOSAURUS_ORDER);
        BufferedImage sheet =
                this.studio.sheet("f24_looks_pigment_tyrannosaurus", COLUMNS, tyrannosaurus);
        this.studio.besideMockUp(
                "f24_looks_pigment_tyrannosaurus_beside", "pigment/rex-male.png", sheet);

        List<@Nullable BufferedImage> gallimimus = new ArrayList<>();
        // The approved sheet has its title in the first place.
        gallimimus.add(null);
        gallimimus.addAll(sheetOf(Body.GALLIMIMUS, GALLIMIMUS_ORDER));
        sheet = this.studio.sheet("f24_looks_pigment_gallimimus", COLUMNS, gallimimus);
        this.studio.besideMockUp(
                "f24_looks_pigment_gallimimus_beside", "pigment/galli-jp_male.png", sheet);
    }

    private List<@Nullable BufferedImage> sheetOf(Body body, List<String> order) {
        require(
                order.size() == PigmentCondition.values().length + 2,
                "The sheet has not each condition once");
        Distinct skins = this.studio.new Distinct();
        List<@Nullable BufferedImage> tiles = new ArrayList<>();
        for (String look : order) {
            String name = body.name().toLowerCase(Locale.ROOT) + "_" + look;
            UUID id = this.studio.show(body, genome(body, look));
            Portrait portrait = this.studio.portrait(id, name);
            skins.add(name, portrait);
            checkCondition(portrait, look, name);
            tiles.add(this.studio.picture(id, portrait, "f24_tile_" + name));
            this.scene.discard(id);
        }
        Constants.LOG.info("Playtest: {} pigment looks of a {}", skins.size(), body);
        return tiles;
    }

    /** The skin names the condition that the genome shows, and no other. */
    private void checkCondition(Portrait portrait, String look, String name) {
        boolean isCondition =
                Arrays.stream(PigmentCondition.values())
                        .anyMatch(of -> of != PigmentCondition.NORMAL && isNamed(of, look));
        List<String> shown = portrait.key().look().main().conditions();
        this.scene.check(
                shown.equals(isCondition ? List.of(look) : List.of()),
                name + " shows the conditions " + shown);
    }

    private static boolean isNamed(PigmentCondition condition, String look) {
        return condition.getSerializedName().equals(look);
    }

    private DinoData genome(Body body, String look) {
        DinoData normal = HerdCostCases.genome(body, Gender.MALE, Map.of());
        return switch (look) {
            case NORMAL -> normal;
            case VITILIGO ->
                    with(normal, vitiligo(VitiligoPattern.FROSTING, PigmentLook.VITILIGO_STEPS));
            case CHIMERA -> with(normal, chimera(body, EyeSide.RIGHT));
            default -> {
                PigmentCondition condition =
                        Arrays.stream(PigmentCondition.values())
                                .filter(of -> isNamed(of, look))
                                .findFirst()
                                .orElseThrow();
                yield with(normal, conditionLook(PiebaldPattern.EXTREMITIES))
                        .withPigment(
                                PigmentGenes.NORMAL.with(condition.gene(), condition, condition));
            }
        };
    }

    /** Returns the same genome with another rolled look. */
    private static DinoData with(DinoData genome, PigmentLook look) {
        CloneVariation rolled = genome.variation();
        return genome.withVariation(
                new CloneVariation(
                        rolled.statFactors(),
                        rolled.sizeFactor(),
                        rolled.gender(),
                        rolled.riskBehaviour(),
                        rolled.randomGenePercents(),
                        rolled.layerColours(),
                        rolled.horns(),
                        rolled.yellowTips(),
                        rolled.coloursEdited(),
                        look));
    }

    /** What the hatch rolls for every animal; only the shown conditions read it. */
    private static PigmentLook conditionLook(PiebaldPattern pattern) {
        PatchRanges ranges = pattern.ranges();
        var piebald =
                new Piebald(
                        pattern,
                        (ranges.minSeeds() + ranges.maxSeeds()) / 2,
                        (ranges.minCoverage() + ranges.maxCoverage()) / 2);
        return new PigmentLook(
                new HalfLook(1, PATCH_SEED, Optional.of(piebald), ABUNDANT_GROWTH),
                Optional.empty(),
                Optional.empty());
    }

    /** A vitiligo that is in the middle of a step now, or past its last one. */
    private PigmentLook vitiligo(VitiligoPattern pattern, int step) {
        long now = this.scene.eggs.onServer(GrowthClock::now);
        PatchRanges ranges = pattern.ranges();
        double passed = (step + 0.5) / PigmentLook.VITILIGO_STEPS;
        var vitiligo =
                new Vitiligo(
                        pattern,
                        now - Math.round(passed * SPREAD_TICKS),
                        (ranges.minSeeds() + ranges.maxSeeds()) / 2,
                        ranges.maxCoverage(),
                        SPREAD_TICKS,
                        1);
        return new PigmentLook(
                new HalfLook(1, PATCH_SEED, Optional.empty(), 0),
                Optional.of(vitiligo),
                Optional.empty());
    }

    /** A chimera in patches, as on the approved sheet: the second half is orange and blue. */
    private static PigmentLook chimera(Body body, EyeSide eye) {
        Map<VariantLayer, LayerColour> colours = new LinkedHashMap<>();
        for (String layer : HerdCostCases.colourLayers(body, Gender.MALE)) {
            float hue = colours.size() % 2 == 0 ? 0.07F : 0.58F;
            colours.put(
                    VariantLayer.ownSet(layer),
                    LayerColour.of(Mth.hsvToRgb(hue, 0.8F, 0.85F) & LayerColour.MAX_RGB));
        }
        return new PigmentLook(
                HalfLook.NONE,
                Optional.empty(),
                Optional.of(
                        new Chimera(
                                colours,
                                PigmentGenes.NORMAL,
                                new HalfLook(1, PATCH_SEED, Optional.empty(), 0),
                                ChimeraSplit.PATCHWORK,
                                0,
                                EYE_COLOUR,
                                eye)));
    }

    /** Each piebald and each vitiligo pattern on a male Tyrannosaurus, from the side and near. */
    void eachPatternHasItsOwnSkin() {
        Body body = Body.TYRANNOSAURUS;
        DinoData normal = HerdCostCases.genome(body, Gender.MALE, Map.of());
        Map<String, DinoData> looks = new LinkedHashMap<>();
        looks.put(NORMAL, normal);
        for (PiebaldPattern pattern : PiebaldPattern.values()) {
            looks.put(
                    pattern.getSerializedName(),
                    with(normal, conditionLook(pattern))
                            .withPigment(
                                    PigmentGenes.NORMAL.with(
                                            PigmentCondition.PIEBALD.gene(),
                                            PigmentCondition.PIEBALD,
                                            PigmentCondition.PIEBALD)));
        }
        Map<String, Integer> steps = new LinkedHashMap<>();
        for (int step : new int[] {4, PigmentLook.VITILIGO_STEPS}) {
            String name = "frosting_" + step;
            looks.put(name, with(normal, vitiligo(VitiligoPattern.FROSTING, step)));
            steps.put(name, step);
        }
        String faceFirst = VitiligoPattern.FACE_FIRST.getSerializedName();
        looks.put(
                faceFirst,
                with(normal, vitiligo(VitiligoPattern.FACE_FIRST, PigmentLook.VITILIGO_STEPS)));
        steps.put(faceFirst, PigmentLook.VITILIGO_STEPS);
        require(looks.size() == 2 * PATTERN_COLUMNS, "The sheet has " + looks.size() + " places");

        Distinct skins = this.studio.new Distinct();
        List<BufferedImage> whole = new ArrayList<>();
        List<BufferedImage> near = new ArrayList<>();
        looks.forEach((name, genome) -> {
            UUID id = this.studio.show(body, genome);
            Portrait portrait = this.studio.portrait(id, name);
            skins.add(name, portrait);
            LookPart.Patch patch = portrait.key().look().main().patch();
            boolean isRight =
                    name.equals(NORMAL)
                            ? patch == null
                            : patch != null
                                    && patch.step()
                                            == steps.getOrDefault(name, LookPart.Patch.FULL);
            this.scene.check(isRight, name + " has the patches " + patch);
            whole.add(this.studio.picture(id, portrait, "f24_tile_pattern_" + name));
            near.add(this.studio.picture(id, portrait, HEAD, "f24_tile_head_" + name));
            this.scene.discard(id);
        });
        List<BufferedImage> tiles = new ArrayList<>();
        for (int row = 0; row < 2; row++) {
            tiles.addAll(whole.subList(row * PATTERN_COLUMNS, (row + 1) * PATTERN_COLUMNS));
            tiles.addAll(near.subList(row * PATTERN_COLUMNS, (row + 1) * PATTERN_COLUMNS));
        }
        this.studio.sheet("f24_looks_patterns", PATTERN_COLUMNS, List.copyOf(tiles));
    }

    /** One eye of a chimera has the colour of the second half, the other one that of the first. */
    void oneEyeOfAChimeraHasAnotherColour() {
        Body body = Body.TYRANNOSAURUS;
        DinoData normal = HerdCostCases.genome(body, Gender.MALE, Map.of());
        UUID id = this.studio.show(body, normal);
        Portrait plain = this.studio.portrait(id, "a normal Tyrannosaurus");
        EyeshineMask eyes = eyes(plain);
        this.scene.discard(id);
        for (EyeSide side : EyeSide.values()) {
            String name = "a chimera with another " + side + " eye";
            id = this.studio.show(body, with(normal, chimera(body, side)));
            Portrait chimera = this.studio.portrait(id, name);
            LookPart.SecondPart second = chimera.key().look().second();
            this.scene.check(
                    second != null
                            && second.eyeColour() == EYE_COLOUR
                            && second.leftEye() == (side == EyeSide.LEFT),
                    name + " has the second half " + second);
            int left = changedTexels(plain, chimera, eyes, true);
            int right = changedTexels(plain, chimera, eyes, false);
            this.scene.check(
                    left > 0 == (side == EyeSide.LEFT) && right > 0 == (side == EyeSide.RIGHT),
                    "Of " + name + " changed " + left + " texels left and " + right + " right");
            this.scene.discard(id);
        }
    }

    /** The place of each eye on the skin, from the eyes layer and the faces of the model. */
    private EyeshineMask eyes(Portrait portrait) {
        Identifier file =
                portrait.files().stream()
                        .filter(of -> of.getPath().endsWith("/eyes.png"))
                        .findFirst()
                        .orElseThrow();
        return this.studio.context.computeOnClient(_ -> {
            SparseLayer layer = SkinBaker.get().sources().get(file);
            require(layer != null, "The client did not read " + file);
            return EyeshineMask.eyeshine(layer, ModelSurfaces.of(portrait.model()), 0, 0);
        });
    }

    private static int changedTexels(
            Portrait plain, Portrait other, EyeshineMask eyes, boolean isLeft) {
        var side = eyes.eyeTexels(isLeft);
        int changed = 0;
        int all = 0;
        for (int texel = 0; texel < plain.texels().length; texel++) {
            if (side.contains(texel)) {
                all++;
                changed += plain.texels()[texel] == other.texels()[texel] ? 0 : 1;
            }
        }
        require(all > 0, "The model shows no eye on one side");
        return changed;
    }

    /** One copy of a gene shows nothing: the very same skin as with none. */
    void aCarrierLooksNormal() {
        for (Body body : List.of(Body.TYRANNOSAURUS, Body.GALLIMIMUS)) {
            DinoData normal =
                    with(
                            HerdCostCases.genome(body, Gender.MALE, Map.of()),
                            conditionLook(PiebaldPattern.EXTREMITIES));
            PigmentGenes genes = PigmentGenes.NORMAL;
            for (PigmentCondition condition : PigmentCondition.values()) {
                if (condition != PigmentCondition.NORMAL) {
                    // The last condition of each gene stays: a carrier of four at once.
                    genes = genes.with(condition.gene(), condition, PigmentCondition.NORMAL);
                }
            }
            UUID first = this.studio.show(body, normal);
            Portrait plain = this.studio.portrait(first, "a normal " + body);
            this.scene.discard(first);
            UUID second = this.studio.show(body, normal.withPigment(genes));
            Portrait carrier = this.studio.portrait(second, "a carrier " + body);
            this.scene.discard(second);
            this.scene.check(
                    plain.key().equals(carrier.key())
                            && Arrays.equals(plain.texels(), carrier.texels()),
                    "A " + body + " that carries conditions has a skin of its own");
        }
    }
}
