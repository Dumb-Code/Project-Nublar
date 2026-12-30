package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.model.SkinFiles;
import net.dumbcode.projectnublar.clientgametest.LookStudio.Distinct;
import net.dumbcode.projectnublar.clientgametest.LookStudio.Portrait;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The steps of {@link LooksClientGameTest} on the skin sets of the species files, and on the looks
 * that mix two sets. GameTest thread only.
 */
final class LookSets {
    private static final double HEIGHT_TOLERANCE = 0.02;
    private static final double TRICERATOPS_BLOCKS = 2.99;
    private static final double TYRANNOSAURUS_BLOCKS = 4.0;

    private static final String SORNA = "sorna";
    private static final String JPTG = "jptg";
    private static final String CREST = "crest";
    private static final String QUILLS = "quills";

    /** Every set of the species files, in their order. One that did not load would be missing. */
    private static final Map<Body, List<String>> SETS =
            Map.of(
                    Body.TYRANNOSAURUS, List.of(SkinSets.BASE),
                    Body.VELOCIRAPTOR, List.of(SkinSets.BASE, SORNA),
                    Body.DILOPHOSAURUS, List.of(SkinSets.BASE, JPTG),
                    Body.GALLIMIMUS, List.of(SkinSets.BASE, "jw"),
                    Body.TRICERATOPS, List.of(SkinSets.BASE, SORNA),
                    Body.BRACHIOSAURUS, List.of(SkinSets.BASE, SORNA),
                    Body.PARASAUROLOPHUS, List.of(SkinSets.BASE, "tlw", "jp3", "jw"));

    /** The male of the JPTG set has 65 % of the colour strength of the female. */
    private static final double PALE = 0.8;

    private static final int SHEET_COLUMNS = 2;
    private static final int RAPTOR_COLUMNS = 2;

    /** The first of so many seeds gives a young with layers of both parents. */
    private static final int MOST_SEEDS = 200;

    private static final int LYING_FRAMES = 1200;
    private static final int LYING_STILL_FRAMES = 100;
    private static final double LYING_SHARE = 0.75;

    private final LookStudio studio;
    private final StillAnimalScene scene;

    LookSets(LookStudio studio) {
        this.studio = studio;
        this.scene = studio.scene;
    }

    /** Two of one species with another sex and other colours. */
    void twoTyrannosaurusDiffer() {
        Distinct skins = this.studio.new Distinct();
        Map<Gender, Integer> colours = Map.of(Gender.FEMALE, 0xC04030, Gender.MALE, 0x3060C0);
        for (Gender sex : Gender.values()) {
            LayerColour base = LayerColour.of(colours.get(sex));
            DinoData genome =
                    HerdCostCases.genome(
                            Body.TYRANNOSAURUS, sex, Map.of(BaseSpecies.BASE_LAYER, base));
            UUID id = this.studio.show(Body.TYRANNOSAURUS, genome);
            skins.add("the " + nameOf(sex) + " Tyrannosaurus", this.studio.portrait(id, "it"));
            this.scene.discard(id);
        }
    }

    // The sets.

    /** One animal of each set and sex: its layers, its height, and a sheet of all. */
    void eachSetDrawsItsOwnFiles() {
        Distinct skins = this.studio.new Distinct();
        List<BufferedImage> tiles = new ArrayList<>();
        Map<Body, List<String>> seen = new EnumMap<>(Body.class);
        for (Body body : Body.values()) {
            seen.put(body, sets(body).stream().map(SkinSet::id).toList());
            for (SkinSet set : sets(body)) {
                Map<Gender, Portrait> pair = new EnumMap<>(Gender.class);
                for (Gender sex : List.of(Gender.FEMALE, Gender.MALE)) {
                    String name = nameOf(body, set, sex);
                    DinoData genome = genomeOf(body, set, sex);
                    UUID id = this.studio.show(body, genome);
                    Portrait portrait = this.studio.portrait(id, name);
                    checkFiles(portrait, id, body, set, sex, genome, name);
                    skins.add(name, portrait);
                    pair.put(sex, portrait);
                    checkHeight(id, body, set, genome, name);
                    tiles.add(this.studio.picture(id, portrait, "f24_tile_" + name));
                    if (body == Body.TRICERATOPS && sex == Gender.MALE && set.id().isEmpty()) {
                        photographTheMark(id, portrait);
                    }
                    this.scene.discard(id);
                }
                if (set.id().equals(JPTG)) {
                    checkPaleMale(pair);
                    int last = tiles.size();
                    this.studio.sheet("f24_looks_jptg", 2, tiles.subList(last - 2, last));
                }
            }
        }
        Constants.LOG.info("Playtest: the sets {}, {} skins", seen, skins.size());
        this.scene.check(
                seen.equals(SETS), "The species have the sets " + seen + ", and not " + SETS);
        this.studio.sheet("f24_looks_sets", SHEET_COLUMNS, tiles);
    }

    private List<SkinSet> sets(Body body) {
        return this.studio.context.computeOnClient(
                _ -> SkinSets.of(SpeciesRegistry.projections().get(body.type()).skins()));
    }

    /** A Triceratops of the male sex has yellow tips on its horns. */
    private static DinoData genomeOf(Body body, SkinSet set, Gender sex) {
        DinoData genome = TestSpecies.ofSet(HerdCostCases.genome(body, sex, Map.of()), set.id());
        LookChoices look = genome.lookChoices();
        return genome.withLookChoices(
                new LookChoices(
                        look.phenotype(),
                        look.hornSet(),
                        look.hornColour(),
                        Optional.of(hasTips(body, sex)),
                        look.specialGenes()));
    }

    private static boolean hasTips(Body body, Gender sex) {
        return body == Body.TRICERATOPS && sex == Gender.MALE;
    }

    private void checkFiles(
            Portrait portrait,
            UUID id,
            Body body,
            SkinSet set,
            Gender sex,
            DinoData genome,
            String name) {
        Set<Identifier> expected =
                this.studio.context.computeOnClient(_ -> expectedFiles(id, body, set, sex, genome));
        List<Identifier> drawn = portrait.files();
        this.scene.check(
                drawn.size() == expected.size() && expected.equals(Set.copyOf(drawn)),
                "The skin of " + name + " has the layers " + drawn + ", not " + expected);
    }

    /**
     * The base and each row of the set but the closed eyes; one horn row and maybe its tips, or one
     * crest row.
     */
    private static Set<Identifier> expectedFiles(
            UUID id, Body body, SkinSet set, Gender sex, DinoData genome) {
        Identifier species = EntityType.getKey(body.type());
        String horns =
                "horn"
                        + HornLook.set(genome, id)
                        + SkinWatch.HORN_COLOURS.get(HornLook.colour(genome, id));
        String tips = "horn" + HornLook.set(genome, id) + "_yellow";
        SkinFiles.Resolved files = SkinFiles.of(species, set.id(), sex);
        Set<Identifier> expected = new HashSet<>();
        expected.add(files.file(BaseSpecies.BASE_LAYER, files.model()));
        for (SpeciesLayers.Layer row : SpeciesLayers.of(species, set.id(), sex)) {
            String name = row.name();
            boolean isDrawn =
                    name.startsWith("horn")
                            ? name.equals(horns) || name.equals(tips) && hasTips(body, sex)
                            : CrestLook.isRow(name)
                                    ? CrestLook.isRowOf(name, CrestLook.shape(genome, id))
                                    : !name.equals("eyelids");
            if (isDrawn) {
                Identifier file = files.file(name, files.model());
                require(file != null, set + " has no file of its row " + name);
                expected.add(file);
            }
        }
        return expected;
    }

    private void checkHeight(UUID id, Body body, SkinSet set, DinoData genome, String name) {
        double expected =
                switch (body) {
                    case TRICERATOPS -> TRICERATOPS_BLOCKS;
                    case TYRANNOSAURUS -> TYRANNOSAURUS_BLOCKS;
                    default -> Double.NaN;
                };
        if (!set.id().isEmpty() || Double.isNaN(expected)) {
            return;
        }
        double height = heightOf(id, body, genome);
        Constants.LOG.info("Playtest: {} is drawn {} blocks high", name, height);
        this.scene.check(
                Math.abs(height / expected - 1) <= HEIGHT_TOLERANCE,
                name + " is " + height + " blocks tall, not " + expected);
    }

    /**
     * Returns the height that the model of an animal has in its rest pose: the highest corner of an
     * animal that plays no clip, times how much larger this one is drawn.
     */
    double heightOf(UUID id, Body body, DinoData genome) {
        DrawnAnimal drawn = GameDraws.ofAnimal(this.studio.context, id, 1).getFirst();
        return this.studio.context.computeOnClient(client -> {
            DrawnAnimal still =
                    DrawnAnimal.of(client, StillAnimalScene.display(client, body, genome), 0);
            return still.top() * drawn.sizeAgainst(still);
        });
    }

    /** Three blocks beside the tail of the animal: their top is the height of its species. */
    private void photographTheMark(UUID id, Portrait portrait) {
        BlockPos foot = BlockPos.containing(LookStudio.SPOT.add(5, 0, 0));
        mark(foot, true);
        this.studio.aim(portrait.drawn().box(LookStudio.SPOT).minmax(new AABB(foot.above(2))));
        this.studio.awaitSkin(id);
        this.studio.take("f24_looks_triceratops_mark");
        mark(foot, false);
    }

    private void mark(BlockPos foot, boolean isThere) {
        this.scene.change(level -> {
            for (int up = 0; up < 3; up++) {
                level.setBlockAndUpdate(
                        foot.above(up),
                        (isThere ? up % 2 == 0 ? Blocks.STONE : Blocks.QUARTZ_BLOCK : Blocks.AIR)
                                .defaultBlockState());
            }
        });
        this.scene.eggs.world.getConnection().waitForClientboundPackets();
        this.scene.eggs.world.getConnection().waitForChunksRender();
    }

    private void checkPaleMale(Map<Gender, Portrait> pair) {
        double female = chroma(pair.get(Gender.FEMALE).texels());
        double male = chroma(pair.get(Gender.MALE).texels());
        Constants.LOG.info("Playtest: JPTG chroma: female {}, male {}", female, male);
        this.scene.check(
                male > 0 && male < PALE * female,
                "The JPTG male has a colour strength of " + male + ", the female " + female);
    }

    /** The mean distance between the strongest and the weakest channel of the painted texels. */
    private static double chroma(int[] texels) {
        long sum = 0;
        int count = 0;
        for (int texel : texels) {
            if (ARGB.alpha(texel) > 0) {
                int red = ARGB.red(texel);
                int green = ARGB.green(texel);
                int blue = ARGB.blue(texel);
                sum += Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
                count++;
            }
        }
        return (double) sum / count;
    }

    private static String nameOf(Body body, SkinSet set, Gender sex) {
        return "%s_%s_%s"
                .formatted(
                        body.name().toLowerCase(Locale.ROOT),
                        set.id().isEmpty() ? "base" : set.id(),
                        nameOf(sex));
    }

    private static String nameOf(Gender sex) {
        return sex.getSerializedName();
    }

    // The mixed looks.

    /** Both bodies, each with its own or the other crest, with and without quills. */
    void eightMaleRaptorsHaveOneCrest() {
        Body body = Body.VELOCIRAPTOR;
        Identifier species = EntityType.getKey(body.type());
        List<SkinSet> sets = sets(body);
        LookRows.Fitted rows = new SpeciesLayers.OfSpecies(species);
        SkinSet nublar = SkinSets.resolve(sets, SkinSets.BASE);
        SkinSet sorna = SkinSets.resolve(sets, SORNA);
        VariantLayer quills = new VariantLayer(SORNA, QUILLS);
        Distinct skins = this.studio.new Distinct();
        List<BufferedImage> tiles = new ArrayList<>();
        for (SkinSet own : List.of(nublar, sorna)) {
            SkinSet other = own == nublar ? sorna : nublar;
            // The layer of the other crest names the bones of the crest that the body has.
            List<String> ownCrest = crestRow(rows, other, own).hides();
            List<String> otherCrest = otherCrestBones(own, ownCrest);
            for (boolean hasOtherCrest : new boolean[] {false, true}) {
                for (boolean hasQuills : new boolean[] {false, true}) {
                    List<VariantLayer> order =
                            new ArrayList<>(
                                    LookRows.defaultOrder(rows, sets, own.id(), Gender.MALE));
                    order.remove(quills);
                    if (hasQuills) {
                        order.add(quills);
                    }
                    if (hasOtherCrest) {
                        order.add(new VariantLayer(other.id(), CREST));
                    }
                    String name =
                            "raptor_%s_%s_crest_%s"
                                    .formatted(
                                            own.id().isEmpty() ? "nublar" : own.id(),
                                            hasOtherCrest ? "other" : "own",
                                            hasQuills ? QUILLS : "bare");
                    DinoData genome =
                            TestSpecies.ofSet(
                                    HerdCostCases.genome(body, Gender.MALE, Map.of()),
                                    own.id(),
                                    new LayerPicks(
                                            Map.of(BaseSpecies.BASE_LAYER, own.id()), order));
                    UUID id = this.studio.show(body, genome);
                    Portrait portrait = this.studio.portrait(id, name);
                    skins.add(name, portrait);
                    checkCrest(portrait, ownCrest, !hasOtherCrest, name);
                    checkCrest(portrait, otherCrest, hasOtherCrest, name);
                    checkQuills(portrait, hasQuills, name);
                    tiles.add(this.studio.picture(id, portrait, "f24_tile_" + name));
                    this.scene.discard(id);
                }
            }
        }
        this.studio.sheet("f24_looks_raptors", RAPTOR_COLUMNS, tiles);
    }

    private static SpeciesLayers.Layer crestRow(LookRows.Fitted rows, SkinSet of, SkinSet body) {
        Identifier model = body.model().map(SkinModel::files).orElse(null);
        return rows.rows(of, model, Gender.MALE).stream()
                .filter(row -> row.name().equals(CREST))
                .findFirst()
                .orElseThrow();
    }

    /** The bones of the model that start as a crest does and are not of the body's own one. */
    private List<String> otherCrestBones(SkinSet body, List<String> own) {
        Identifier model =
                body.model()
                        .map(SkinModel::files)
                        .orElse(EntityType.getKey(Body.VELOCIRAPTOR.type()));
        List<String> other =
                this.studio.context.computeOnClient(_ ->
                        ModelBones.of(model).names().stream()
                                .filter(bone -> bone.startsWith(CREST) && !own.contains(bone))
                                .toList());
        require(!own.isEmpty() && !other.isEmpty(), "The model has not two crests: " + model);
        return other;
    }

    private void checkCrest(Portrait portrait, List<String> bones, boolean isDrawn, String name) {
        int painted = this.studio.context.computeOnClient(_ -> portrait.painted(bones));
        this.scene.check(
                painted > 0 == isDrawn,
                name + " has " + painted + " drawn texels on the crest " + bones);
    }

    private void checkQuills(Portrait portrait, boolean isDrawn, String name) {
        long rows =
                portrait.files().stream()
                        .filter(file -> file.getPath().endsWith("/" + QUILLS + ".png"))
                        .count();
        int painted =
                this.studio.context.computeOnClient(_ -> {
                    List<String> bones =
                            ModelBones.of(portrait.model()).names().stream()
                                    .filter(bone -> bone.startsWith(QUILLS))
                                    .toList();
                    return portrait.painted(bones);
                });
        this.scene.check(
                rows == (isDrawn ? 1 : 0) && painted > 0 == isDrawn,
                name + " has " + rows + " quill layers and " + painted + " drawn quill texels");
    }

    /** A young of a Nublar and a Sorna Brachiosaurus with layers of both. */
    void aBredYoungMixesItsParents() {
        Body body = Body.BRACHIOSAURUS;
        Identifier species = EntityType.getKey(body.type());
        DinoData genome =
                this.scene.eggs.onServer(_ -> {
                    DinoData mother = HerdCostCases.genome(body, Gender.FEMALE, Map.of());
                    DinoData father =
                            TestSpecies.ofSet(
                                    HerdCostCases.genome(body, Gender.MALE, Map.of()), SORNA);
                    for (int seed = 0; seed < MOST_SEEDS; seed++) {
                        DinoData young =
                                CloneRoll.bredYoung(
                                        mother,
                                        father,
                                        SpeciesRegistry.get(body.type()),
                                        new UUID(0xF24, seed),
                                        RandomSource.create(seed));
                        if (hasLayersOfBoth(young)) {
                            return young;
                        }
                    }
                    throw new IllegalStateException("No young has layers of both parents");
                });
        Phenotype look = genome.lookChoices().phenotype();
        LayerPicks picks = look.layers().orElseThrow();
        Gender sex = genome.gender();
        SkinSet worn = SkinSets.resolve(sets(body), look.variant().orElse(SkinSets.BASE));

        // The renderer hides the crest of the other sex, so this is not every cube of the model.
        DinoData normal = TestSpecies.ofSet(HerdCostCases.genome(body, sex, Map.of()), worn.id());
        UUID other = this.studio.show(body, normal);
        int corners = this.studio.portrait(other, "a normal Brachiosaurus").drawn().vertices(0);
        this.scene.discard(other);

        UUID id = this.studio.show(body, genome);
        Portrait portrait = this.studio.portrait(id, "the bred young");
        Identifier ownModel = worn.model().map(SkinModel::files).orElse(null);
        this.scene.check(
                portrait.model().equals(ownModel == null ? species : ownModel),
                "The bred young of the set '" + worn.id() + "' has the model " + portrait.model());
        this.scene.check(
                portrait.drawn().vertices(0) == corners,
                "The bred young draws "
                        + portrait.drawn().vertices(0)
                        + " vertices, and a normal one of its set "
                        + corners);

        List<Identifier> expected =
                this.studio.context.computeOnClient(
                        _ -> pickedFiles(species, sex, picks, worn, ownModel));
        List<Identifier> drawn = portrait.files();
        this.scene.check(
                drawn.size() > expected.size()
                        && drawn.subList(0, expected.size()).equals(expected),
                "The bred young draws " + drawn + ", and its picks are " + expected);
        this.studio.picture(id, portrait, "f24_looks_bred_young");
        this.scene.discard(id);
    }

    private static boolean hasLayersOfBoth(DinoData young) {
        List<VariantLayer> order =
                young.lookChoices().phenotype().layers().map(LayerPicks::order).orElse(List.of());
        return order.stream().anyMatch(layer -> layer.variant().equals(SORNA))
                && order.stream().anyMatch(layer -> layer.variant().equals(SkinSets.BASE));
    }

    /** The file of the base and of each picked layer that the sex has, in the picked order. */
    private static List<Identifier> pickedFiles(
            Identifier species,
            Gender sex,
            LayerPicks picks,
            SkinSet worn,
            @Nullable Identifier model) {
        List<Identifier> files = new ArrayList<>();
        String base = picks.fixedLayers().getOrDefault(BaseSpecies.BASE_LAYER, worn.id());
        files.add(SkinFiles.of(species, base, sex).file(BaseSpecies.BASE_LAYER, model));
        for (VariantLayer layer : picks.order()) {
            Optional.ofNullable(
                            SkinFiles.of(species, layer.variant(), sex).file(layer.layer(), model))
                    .ifPresent(files::add);
        }
        return files;
    }

    /** The Sorna models have no clip of a resting animal that moves: it lies still. */
    void aRestingSornaRaptorStaysDown() {
        Body body = Body.VELOCIRAPTOR;
        DinoData genome =
                TestSpecies.ofSet(HerdCostCases.genome(body, Gender.MALE, Map.of()), SORNA);
        UUID id = this.studio.show(body, genome);
        Portrait standing = this.studio.portrait(id, "a standing Sorna raptor");
        double top = standing.drawn().top();
        this.scene.change(
                id, animal -> animal.getEntityData().set(Dinosaur.IS_RESTING_STATE, true));
        GameDraws.until(
                this.studio.context,
                id,
                LYING_FRAMES,
                "a Sorna raptor that lies down",
                drawn -> drawn.top() < LYING_SHARE * top);
        PresentedFrames.pass(this.studio.context, LYING_STILL_FRAMES);
        double lying =
                GameDraws.ofAnimal(this.studio.context, id, LYING_STILL_FRAMES).stream()
                        .mapToDouble(DrawnAnimal::top)
                        .max()
                        .orElseThrow();
        this.scene.check(
                lying < LYING_SHARE * top,
                "A resting Sorna raptor is " + lying + " blocks high, and standing " + top);
        this.studio.take("f24_looks_resting_sorna");
        boolean isResting =
                this.studio.context.computeOnClient(
                        client -> EggScene.dinosaur(client.level, id).isResting());
        require(isResting, "The raptor got up before its picture");
        this.scene.discard(id);
    }
}
