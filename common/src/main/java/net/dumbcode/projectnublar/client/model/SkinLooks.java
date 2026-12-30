package net.dumbcode.projectnublar.client.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EyeSide;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll;
import net.dumbcode.projectnublar.client.model.LookSources.Row;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.bake.LookPart;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.PatchKind;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What each dinosaur draws: the layers that its genome says, in one finished skin. An animal of a
 * whole skin set wears the layers of that set in the order of the artist. An animal with layer
 * picks wears exactly the layers that the player or its parents gave it, in the saved order, each
 * from its own set.
 *
 * <p>An animal that shows a pigment condition, such as an albino, wears the same layers in the
 * colours of that look, with its own white patches when it is piebald ({@link LookSources}). It
 * always gets a skin of its own, also in a crowd. While it rests, its closed eyes are in its skin.
 *
 * <p>So does an animal with vitiligo, whose white spreads in {@link PigmentLook#VITILIGO_STEPS}
 * steps, each with a new skin, and a chimera: a second half of its body wears the same layers in
 * other colours, with other conditions, and one eye has another colour.
 *
 * <p>While its skin is not ready, an animal wears the skin that it had before; else its look with
 * no colours; else the whole skin set of its body with no colours; and only before the first of
 * these is baked the base layer file alone. When the cache is full, the skin that it had before can
 * have to give way to another look ({@link BakeCache}). The animal then goes on with the next one
 * of this list, but never with the layer file.
 *
 * <p>The list of the layers is made when a value of the animal changes, and the animal keeps it
 * ({@link DrawnSkin}), so a frame of an unchanged animal makes nothing. Render thread only.
 */
public final class SkinLooks {
    private static final Source GAME =
            new Source(
                    SpeciesLayers.OfSpecies::new,
                    SkinFiles::of,
                    SkinBaker.get().sources(),
                    SkinReload::loads,
                    PigmentTables::of,
                    ModelSurfaces::of);

    /** The animal that asks now. An object for each animal in each frame would be garbage. */
    private static final Animal ASKING = new Animal();

    private SkinLooks() {
        throw new AssertionError("No SkinLooks instances");
    }

    /**
     * Returns the texture that an animal draws in this frame, and asks for its skin when it is not
     * ready.
     *
     * @param animal an animal of the world or of a screen
     * @param frame the number of this frame
     * @return a finished skin, or the base layer file before the first one is ready
     */
    public static Identifier skinOf(Dinosaur animal, long frame) {
        return textureOf(animal.drawnSkin(), lookOf(animal), SkinBaker.get(), frame);
    }

    /**
     * Returns the base layer file of the skin set that an animal wears: what it draws while the
     * layers are switched off to measure their cost.
     */
    public static Identifier baseFileOf(Dinosaur animal) {
        return lookOf(animal).baseFile();
    }

    /**
     * Returns the model that the files of an animal are painted for: {@link Dinosaur#drawnModel}.
     * When a resource pack broke a skin set that has a model of its own, it is the model of the
     * species, because the animal wears the base set then.
     */
    public static Identifier modelOf(Dinosaur animal) {
        return lookOf(animal).model();
    }

    private static DrawnSkin.Look lookOf(Dinosaur animal) {
        ASKING.set(
                        EntityType.getKey(animal.getType()),
                        animal.getDinoData(),
                        animal.getUUID(),
                        animal.skinSet(),
                        animal.modelOfSpecies(),
                        Dinosaur.speciesProjection(animal.getType()),
                        animal.displayTintStep())
                .rests(animal.isResting())
                .vitiligoStep(vitiligoStepOf(animal));
        return lookOf(animal.drawnSkin(), ASKING, GAME);
    }

    /** How far the vitiligo of an animal has spread, by the clock that the server has too. */
    private static int vitiligoStepOf(Dinosaur animal) {
        PigmentLook look = animal.getDinoData().variation().pigmentLook();
        return look.vitiligoStep(GrowthClock.now(animal.level()));
    }

    /**
     * Returns the look of an animal: the one that it keeps while no value of it changed, else a new
     * one.
     */
    static DrawnSkin.Look lookOf(DrawnSkin state, Animal animal, Source source) {
        @Nullable Object[] stamps = animal.stamps(source.loads().get());
        DrawnSkin.Look kept = state.lookOf(stamps);
        if (kept != null) {
            return kept;
        }
        DrawnSkin.Look look = new Body(animal, source).look();
        state.keep(look, stamps);
        return look;
    }

    /** Returns the best texture that is ready for a look, and asks for the better ones. */
    static Identifier textureOf(DrawnSkin state, DrawnSkin.Look look, SkinBaker baker, long frame) {
        Identifier texture = state.textureOf(frame);
        if (texture == null) {
            texture = readyTextureOf(state, look, baker);
            state.drewIn(texture, frame);
        }
        return texture;
    }

    private static Identifier readyTextureOf(
            DrawnSkin state, DrawnSkin.Look look, SkinBaker baker) {
        BakeKey own = look.own().key();
        Identifier texture =
                baker.skinOf(state, own, roomOf(state, look.own()), look.own().sources());
        // The Edit preview can answer with the last picture while the new one bakes.
        state.waitsFor(texture != null && own.equals(state.key()) ? null : own);
        boolean givesWay = texture == null && baker.givesWay(state);
        if (texture == null && !givesWay && !state.isStandIn()) {
            texture = baker.skinBefore(state, own.model());
        }
        if (texture != null) {
            state.drawsStandIn(false);
            return texture;
        }
        for (int i = 0; i < look.standIns().size(); i++) {
            DrawnSkin.Request standIn = look.standIns().get(i);
            texture = baker.skinOf(state, standIn.key(), standIn.room(), standIn.sources());
            if (texture != null) {
                state.drawsStandIn(true);
                return texture;
            }
        }
        // No stand-in is ready yet: better the old skin for some frames more than the bare file.
        texture = givesWay ? baker.skinBefore(state, own.model()) : null;
        return texture == null ? look.baseFile() : texture;
    }

    /**
     * Returns the room of the own skin of an animal. A screen has a room for its animal, but a
     * whole skin set stays in its own one, where it always gets a place and may be ready already.
     * Only the Edit preview takes it out of there: its one slot gets each look in the same frame.
     */
    private static BakeCache.Room roomOf(DrawnSkin state, DrawnSkin.Request own) {
        BakeCache.Room screen = state.screenRoom();
        boolean staysInItsRoom =
                own.room() == BakeCache.Room.WHOLE_SET && screen != BakeCache.Room.PREVIEW;
        return screen == null || staysInItsRoom ? own.room() : screen;
    }

    /**
     * Returns how often a layer is laid over the ones below it. A solid colour layer is laid two
     * times, also one with no colour, so its half clear texels cover more. A layer whose colour is
     * see-through is laid once: a second time would cover more than its opacity says (D920). A
     * detail layer is laid once.
     *
     * @param isDetail whether the layer keeps the colour of the artist
     * @param packedColour the colour of the layer, or {@link LayerTint#NONE}
     */
    static int passes(boolean isDetail, int packedColour) {
        return !isDetail && LayerTint.isSolid(packedColour) ? 2 : 1;
    }

    private static SpeciesLayers.@Nullable Layer rowNamed(
            List<SpeciesLayers.Layer> rows, @Nullable String name) {
        for (SpeciesLayers.Layer row : rows) {
            if (row.name().equals(name)) {
                return row;
            }
        }
        return null;
    }

    /**
     * Returns the same layers with no colour. The first one, the base, is laid once. A detail keeps
     * the colour that it takes from another skin set.
     */
    private static List<Row> withNoColours(List<Row> rows) {
        List<Row> bare = new ArrayList<>(rows.size());
        for (Row row : rows) {
            // A layer that has a colour is no detail layer.
            BakeLayer layer = row.layer();
            boolean isBare = layer.packedColour() == LayerTint.NONE;
            int passes = bare.isEmpty() ? 1 : passes(false, LayerTint.NONE);
            bare.add(isBare ? row : row.with(painted(layer.texture(), passes)));
        }
        return bare;
    }

    private static BakeLayer painted(Identifier texture, int passes) {
        return new BakeLayer(texture, LayerTint.NONE, passes, BakeLayer.NO_MOVE);
    }

    /** Finds the checked files of a skin set. */
    @FunctionalInterface
    interface Files {
        /** Returns the files, as {@link SkinFiles#of}. */
        SkinFiles.Resolved of(Identifier species, String setId, Gender sex);
    }

    /**
     * Where a look finds its layers: the loaded game, or what a test gives.
     *
     * @param rows the layers that each skin set of a species has for a model
     * @param files the checked files
     * @param texels the painted texels of the files
     * @param loads gives another object after each change of the files, the texels or the tables
     * @param tables the pigment table of each species, or null for a species with none
     * @param surfaces the cube faces of the models
     */
    record Source(
            Function<Identifier, LookRows.Fitted> rows,
            Files files,
            LayerSources texels,
            Supplier<Object> loads,
            Function<Identifier, @Nullable PigmentTable> tables,
            LookSources.Surfaces surfaces) {
        /** Creates a source in which no species has a pigment table. */
        Source(
                Function<Identifier, LookRows.Fitted> rows,
                Files files,
                LayerSources texels,
                Supplier<Object> loads) {
            this(rows, files, texels, loads, _ -> null, ModelSurfaces::of);
        }
    }

    /** The values of one animal that its look is made from. The renderer fills one object again. */
    static final class Animal {
        private static final int STAMPS = 12;

        private final @Nullable Object[] stamps = new Object[STAMPS];
        private Identifier species;
        private DinoData genome;
        private UUID id;
        private SkinSet set;
        private Identifier speciesModel;
        private @Nullable SpeciesProjection projection;
        private int carcassStep;
        private boolean rests;
        private int vitiligoStep;

        /**
         * Takes the values of an animal that is awake and whose vitiligo has not spread yet.
         *
         * @param species the species' entity type id
         * @param genome its genome
         * @param id its UUID, which gives the horns of a genome with none
         * @param set the skin set of its genome
         * @param speciesModel the model of its species for its sex
         * @param projection what the server sent of the species, or null before that
         * @param carcassStep how far a carcass has decayed; 0 for a live animal
         * @return this object
         */
        Animal set(
                Identifier species,
                DinoData genome,
                UUID id,
                SkinSet set,
                Identifier speciesModel,
                @Nullable SpeciesProjection projection,
                int carcassStep) {
            this.species = species;
            this.genome = genome;
            this.id = id;
            this.set = set;
            this.speciesModel = speciesModel;
            this.projection = projection;
            this.carcassStep = carcassStep;
            this.rests = false;
            this.vitiligoStep = 0;
            return this;
        }

        /**
         * Takes whether the animal rests: its eyes are closed then. Call it after {@link #set}.
         *
         * @return this object
         */
        Animal rests(boolean rests) {
            this.rests = rests;
            return this;
        }

        /**
         * Takes how far the vitiligo of the animal has spread now. Call it after {@link #set}.
         *
         * @param step a step of {@link PigmentLook#vitiligoStep}
         * @return this object
         */
        Animal vitiligoStep(int step) {
            this.vitiligoStep = step;
            return this;
        }

        /**
         * Whether the animal shows a pigment condition, such as albino, on its body or on the
         * second half of a chimera. A carrier does not.
         */
        private boolean showsCondition() {
            return VitiligoRoll.showsCondition(this.genome);
        }

        /**
         * Whether the colours of the animal come from the pigment table of its species. At step 0 a
         * vitiligo does not show yet: the eyes change with the first flecks.
         */
        private boolean hasPigmentLook() {
            return showsCondition() || this.vitiligoStep > 0;
        }

        /**
         * Whether the skin darkens every layer of its carcass. A living animal with no condition
         * has the key of any other one, also with a vitiligo that does not show yet.
         */
        private boolean darkensInSkin() {
            return showsCondition()
                    || this.carcassStep > 0 && CarcassEntity.darkensInSkin(this.genome);
        }

        private PigmentLook rolled() {
            return this.genome.variation().pigmentLook();
        }

        /** Whether the skin has closed eyes. Those of a normal animal are a pass of their own. */
        private boolean hasClosedEyes() {
            return this.rests && showsCondition();
        }

        /** The values that change the look. The species and its model for a sex never change. */
        private @Nullable Object[] stamps(Object loads) {
            this.stamps[0] = this.genome.layerColours();
            this.stamps[1] = this.genome.variation();
            this.stamps[2] = this.genome.lookChoices();
            // Not in the variation for a genome that has the old gender gene.
            this.stamps[3] = this.genome.gender();
            this.stamps[4] = this.set;
            this.stamps[5] = this.projection;
            this.stamps[6] = this.id;
            // Java keeps one object for each small number.
            this.stamps[7] = this.carcassStep;
            this.stamps[8] = loads;
            this.stamps[9] = this.genome.pigment();
            this.stamps[10] = hasClosedEyes();
            this.stamps[11] = this.vitiligoStep;
            return this.stamps;
        }
    }

    /** The body of one animal, for as long as its look is made. */
    private static final class Body {
        private static final String EYELIDS = "eyelids";
        private static final String YELLOW_TIPS = "_yellow";

        /** The end of the name of a horn row, by the place of the colour in the horn list. */
        private static final List<String> HORN_COLOURS = List.of("", "_grey", "_black");

        private final Animal animal;
        private final Source source;
        private final Gender sex;

        /** The layers of each skin set of the species. */
        private final LookRows.Fitted rows;

        /** The skin sets of the species, the base set first. */
        private final List<SkinSet> sets;

        /** The skin set that the animal wears: the base set when its own is broken. */
        private final SkinSet set;

        /** The model of that set; null for the model of the species. */
        private final @Nullable Identifier model;

        /** The pigment looks of the species, or null when it has none. */
        private final @Nullable PigmentTable table;

        private Body(Animal animal, Source source) {
            this.animal = animal;
            this.source = source;
            this.sex = animal.genome.gender();
            this.rows = source.rows().apply(animal.species);
            this.sets =
                    animal.projection == null
                            ? List.of(animal.set)
                            : SkinSets.of(animal.projection.skins());
            this.set = wornFor(animal.set);
            this.model = modelOf(this.set);
            this.table = source.tables().apply(animal.species);
        }

        private static @Nullable Identifier modelOf(SkinSet set) {
            return set.model().map(SkinModel::files).orElse(null);
        }

        /** The set whose files stand in for a set: the base set for a broken one. */
        private SkinSet wornFor(SkinSet wanted) {
            SkinFiles.Resolved files = filesOf(wanted);
            SkinSet base = this.sets.getFirst();
            boolean isWhole =
                    files != filesOf(base) && Objects.equals(files.model(), modelOf(wanted));
            return isWhole ? wanted : base;
        }

        private SkinFiles.Resolved filesOf(SkinSet of) {
            return this.source.files().of(this.animal.species, of.id(), this.sex);
        }

        /** The file of a layer of a set for the model that the animal draws, or null. */
        private @Nullable Identifier fileOf(SkinSet of, String layer) {
            return filesOf(of).file(layer, this.model);
        }

        DrawnSkin.Look look() {
            DinoData genome = this.animal.genome;
            LayerPicks picks = genome.lookChoices().phenotype().layers().orElse(null);
            boolean hasYellowTips = HornLook.yellowTips(genome);
            List<Row> layers =
                    picks == null ? wholeSet(hasYellowTips) : picked(picks, hasYellowTips);

            LookSources own = ownSkin(layers, picks);
            LookSources bare = bareSkin(layers);
            LookSources bareSet = bareSkin(wholeSet(false));
            boolean isWholeSet = bare.key().equals(bareSet.key());
            DrawnSkin.Request bareRequest =
                    request(
                            bare,
                            isWholeSet ? BakeCache.Room.WHOLE_SET : BakeCache.Room.UNCOLOURED);

            List<DrawnSkin.Request> standIns = new ArrayList<>(2);
            DrawnSkin.Request ownRequest = bareRequest;
            if (!own.key().equals(bare.key())) {
                boolean goesFirst = genome.coloursEdited() || CarcassEntity.darkensInSkin(genome);
                ownRequest =
                        request(own, goesFirst ? BakeCache.Room.PRIORITY : BakeCache.Room.PLAIN);
                standIns.add(bareRequest);
            }
            if (!isWholeSet) {
                standIns.add(request(bareSet, BakeCache.Room.WHOLE_SET));
            }
            return new DrawnSkin.Look(ownRequest, standIns, layers.getFirst().layer().texture());
        }

        private static DrawnSkin.Request request(LookSources skin, BakeCache.Room room) {
            return new DrawnSkin.Request(skin.key(), room, skin);
        }

        private LookSources skin(List<Row> layers, LookPart look) {
            List<BakeLayer> parts = layers.stream().map(Row::layer).toList();
            BakeKey key = BakeKey.of(drawnModel(), parts, look, this.animal.carcassStep);
            return new LookSources(key, layers, this.source.texels(), this.source.surfaces());
        }

        private Identifier drawnModel() {
            return this.model == null ? this.animal.speciesModel : this.model;
        }

        /** The skin of a look with no colours and no pigment look. */
        private LookSources bareSkin(List<Row> layers) {
            return skin(
                    withNoColours(layers),
                    new LookPart(
                            chromaFactor(),
                            tableEntry(layers),
                            false,
                            LookPart.HalfPart.NONE,
                            null));
        }

        /** The skin of the animal itself, with its colours and its pigment look. */
        private LookSources ownSkin(List<Row> layers, @Nullable LayerPicks picks) {
            List<Row> own = new ArrayList<>(layers);
            boolean hasClosedEyes =
                    this.animal.hasClosedEyes() && addPainted(own, EYELIDS, detailSetsOf(picks));
            if (this.animal.hasPigmentLook()) {
                own.replaceAll(Body::inColoursOfItsEntry);
            }
            PigmentLook rolled = this.animal.rolled();
            return skin(
                    own,
                    new LookPart(
                            chromaFactor(),
                            tableEntry(own),
                            hasClosedEyes,
                            pigmentLook(own, this.animal.genome.pigment(), rolled.main()),
                            rolled.chimera().map(of -> secondHalf(own, of)).orElse(null),
                            this.animal.darkensInSkin()));
        }

        /** The same row with the table entry of its colours in the key, if it has one. */
        private static Row inColoursOfItsEntry(Row row) {
            BakeLayer layer = row.layer();
            if (row.skin() == null || row.isMoved()) {
                return row;
            }
            return row.with(
                    new BakeLayer(
                            layer.texture(),
                            layer.packedColour(),
                            layer.passes(),
                            layer.movesTo(),
                            row.skin().set()));
        }

        /** How strong the colours of the animal are: a male can be paler than a female. */
        private double chromaFactor() {
            return this.sex == Gender.MALE
                    ? this.set.maleColourStrength()
                    : SkinSet.FULL_COLOUR_STRENGTH;
        }

        /** The entry of the skin that the animal wears, when a recolour of a row reads it. */
        private LookPart.@Nullable TableEntry tableEntry(List<Row> layers) {
            PigmentTable.Skin worn = skinOf(this.set);
            boolean isRead =
                    layers.stream()
                            .anyMatch(row -> row.isMoved() || row.layer().coloursOf() != null);
            return worn == null || !isRead
                    ? null
                    : new LookPart.TableEntry(
                            this.animal.species, worn.set(), this.sex == Gender.MALE);
        }

        /** The second half of a chimera, with the colour of each layer on it. */
        private LookPart.SecondPart secondHalf(List<Row> layers, PigmentLook.Chimera chimera) {
            PatchKind kind =
                    switch (chimera.split()) {
                        case NOSE_TO_TAIL -> PatchKind.SPLIT_LENGTH;
                        case ACROSS -> PatchKind.SPLIT_ACROSS;
                        case SLANTED -> PatchKind.SPLIT_SLANTED;
                        case PATCHWORK -> PatchKind.PATCHWORK;
                    };
            double angle = kind == PatchKind.SPLIT_SLANTED ? chimera.angleDegrees() : 0;
            return new LookPart.SecondPart(
                    pigmentLook(layers, chimera.genes(), chimera.look()),
                    layers.stream().map(Row::second).toList(),
                    new LookPart.Split(kind, chimera.look().patchSeed(), angle),
                    chimera.eyeColour(),
                    chimera.eye() == EyeSide.LEFT);
        }

        /**
         * The pigment look of the body, or of one half of a chimera, as the key has it. The
         * conditions are always in it. A value that changes no texel is left out, so two albinos of
         * one strength share a skin.
         */
        private LookPart.HalfPart pigmentLook(
                List<Row> layers, PigmentGenes genes, PigmentLook.HalfLook rolled) {
            List<PigmentCondition> shown = genes.shown();
            LookPart.Patch spread = vitiligo(layers);
            if (shown.isEmpty() && spread == null) {
                return LookPart.HalfPart.NONE;
            }
            boolean hasEntry = layers.stream().anyMatch(row -> row.skin() != null);
            LookPart.Growth growth = null;
            if (shown.contains(PigmentCondition.ABUNDANT)
                    && rolled.abundantGrowth() > 0
                    && layers.stream().anyMatch(Row::isAbundant)) {
                growth = new LookPart.Growth(rolled.abundantGrowth(), rolled.patchSeed());
            }
            LookPart.Patch patch = spread;
            if (shown.contains(PigmentCondition.PIEBALD)
                    && layers.stream().anyMatch(Row::takesPatches)) {
                patch = rolled.piebald().map(of -> patchOf(of, rolled.patchSeed())).orElse(null);
            }
            return new LookPart.HalfPart(
                    shown.stream().map(PigmentCondition::getSerializedName).toList(),
                    hasEntry ? LookPart.strengthStep(rolled.strength()) : 0,
                    patch,
                    growth);
        }

        /**
         * The white flecks of a vitiligo at the step of now, or null for none. No animal has them
         * beside a condition. One seed places them on the whole body, also on that of a chimera.
         */
        private LookPart.@Nullable Patch vitiligo(List<Row> layers) {
            PigmentLook.Vitiligo vitiligo = this.animal.rolled().vitiligo().orElse(null);
            if (vitiligo == null
                    || this.animal.vitiligoStep == 0
                    || vitiligo.seeds() == 0
                    || layers.stream().noneMatch(Row::takesPatches)) {
                return null;
            }
            PatchKind kind =
                    switch (vitiligo.pattern()) {
                        case FROSTING -> PatchKind.FROSTING;
                        case FACE_FIRST -> PatchKind.FACE_FIRST;
                    };
            return new LookPart.Patch(
                    kind,
                    this.animal.rolled().main().patchSeed(),
                    vitiligo.seeds(),
                    vitiligo.coverage(),
                    this.animal.vitiligoStep);
        }

        /** The white patches of a piebald animal, or null for a saved look that draws none. */
        private static LookPart.@Nullable Patch patchOf(PigmentLook.Piebald piebald, long seed) {
            if (piebald.seeds() == 0 || piebald.coverage() == 0) {
                return null;
            }
            PatchKind kind =
                    switch (piebald.pattern()) {
                        case EXTREMITIES -> PatchKind.EXTREMITIES;
                        case SPLASHES -> PatchKind.SPLASHES;
                        case ROUNDED_SPOTS -> PatchKind.ROUNDED_SPOTS;
                        case MOTTLED -> PatchKind.MOTTLED;
                    };
            return new LookPart.Patch(
                    kind, seed, piebald.seeds(), piebald.coverage(), LookPart.Patch.FULL);
        }

        /**
         * The pigment table entry of a skin set for the sex of the animal, or null for none. With
         * none a rare animal draws as a normal one, so the log gets a line.
         */
        private PigmentTable.@Nullable Skin skinOf(SkinSet of) {
            PigmentTable.Skin skin =
                    this.table == null ? null : this.table.skin(of.id(), this.sex).orElse(null);
            if (skin == null && this.animal.hasPigmentLook()) {
                Identifier species = this.animal.species;
                RenderNotices.once(
                        RenderNotices.Reason.MISSING_PIGMENT_TABLE,
                        this.table == null
                                ? species.toString()
                                : "%s, %s set, %s"
                                        .formatted(
                                                species, nameOf(of), this.sex.getSerializedName()));
            }
            return skin;
        }

        private static String nameOf(SkinSet set) {
            return set.id().isEmpty() ? "base" : set.id();
        }

        /** The layers of the whole skin set, from the bottom to the top. */
        private List<Row> wholeSet(boolean hasYellowTips) {
            List<Row> layers = new ArrayList<>();
            layers.add(base(this.set));
            for (SpeciesLayers.Layer row : LookRows.inDrawingOrder(ownRows(this.set))) {
                if (row.kind() == SpeciesLayers.Kind.DETAIL) {
                    addDetail(layers, row, Map.of(), hasYellowTips);
                } else if (row.kind() != SpeciesLayers.Kind.BASE) {
                    // A base row lies on the base with the same colour, so it changes no texel.
                    VariantLayer saved = new VariantLayer(this.set.id(), row.name());
                    layers.add(colourLayer(saved, this.set, row));
                }
            }
            return layers;
        }

        /** The layers of a look with layer picks: exactly these, in the saved order. */
        private List<Row> picked(LayerPicks picks, boolean hasYellowTips) {
            List<Row> layers = new ArrayList<>();
            layers.add(base(baseSetOf(picks)));
            for (VariantLayer entry : picks.order()) {
                SkinSet from = wornFor(SkinSets.resolve(this.sets, entry.variant()));
                SpeciesLayers.Layer row = drawableRow(from, entry.layer());
                if (row != null) {
                    layers.add(colourLayer(entry, from, row));
                }
            }
            for (SpeciesLayers.Layer row : LookRows.inDrawingOrder(ownRows(this.set))) {
                if (row.kind() == SpeciesLayers.Kind.DETAIL) {
                    addDetail(layers, row, detailSetsOf(picks), hasYellowTips);
                }
            }
            return layers;
        }

        /** The id of the skin set that each detail layer has its colour from, by layer name. */
        private static Map<String, String> detailSetsOf(@Nullable LayerPicks picks) {
            return picks == null ? Map.of() : picks.fixedLayers();
        }

        /** The set whose base a look has. A base with no file for the drawn model cannot be it. */
        private SkinSet baseSetOf(LayerPicks picks) {
            String picked = picks.fixedLayers().getOrDefault(BaseSpecies.BASE_LAYER, this.set.id());
            SkinSet from = wornFor(SkinSets.resolve(this.sets, picked));
            if (fileOf(from, BaseSpecies.BASE_LAYER) == null) {
                reportNoFile(from, BaseSpecies.BASE_LAYER);
                return this.set;
            }
            return from;
        }

        private List<SpeciesLayers.Layer> ownRows(SkinSet of) {
            return this.rows.rows(of, modelOf(of), this.sex);
        }

        /**
         * The row of a picked layer, or null when it cannot be drawn. A layer of the other sex
         * cannot: a female can inherit the quills of the males. For a layer that no artist fitted
         * to the model of the animal the log gets a line.
         */
        private SpeciesLayers.@Nullable Layer drawableRow(SkinSet from, String layer) {
            SpeciesLayers.Layer row = rowNamed(this.rows.rows(from, this.model, this.sex), layer);
            if (row != null) {
                // A missing file of such a row is in the log since the check of the files.
                return fileOf(from, layer) == null ? null : row;
            }
            if (rowNamed(ownRows(from), layer) != null) {
                reportNoFile(from, layer);
            }
            return null;
        }

        private void reportNoFile(SkinSet from, String layer) {
            RenderNotices.once(
                    RenderNotices.Reason.MISSING_LAYER,
                    "%s, %s set, layer %s for %s"
                            .formatted(this.animal.species, nameOf(from), layer, drawnModel()));
        }

        private Row base(SkinSet of) {
            VariantLayer saved = new VariantLayer(of.id(), BaseSpecies.BASE_LAYER);
            // Nothing lies under it, so one pass covers all.
            return colourLayer(saved, of, _ -> 1, List.of());
        }

        private Row colourLayer(VariantLayer saved, SkinSet of, SpeciesLayers.Layer row) {
            return colourLayer(saved, of, colour -> passes(false, colour), row.hides());
        }

        private Row colourLayer(
                VariantLayer saved, SkinSet of, IntUnaryOperator passes, List<String> hides) {
            int colour = packed(savedColourOf(saved), saved.layer(), of);
            PigmentLook.Chimera chimera = this.animal.rolled().chimera().orElse(null);
            int onSecond =
                    chimera == null
                            ? colour
                            : packed(
                                    chimera.colours().getOrDefault(saved, LayerColour.UNSET),
                                    saved.layer(),
                                    of);
            BakeLayer layer =
                    new BakeLayer(
                            fileOf(of, saved.layer()),
                            colour,
                            passes.applyAsInt(colour),
                            BakeLayer.NO_MOVE);
            return new Row(
                    layer,
                    saved.layer(),
                    false,
                    skinOf(of),
                    null,
                    hides,
                    new LookPart.SecondLayer(onSecond, passes.applyAsInt(onSecond)));
        }

        /**
         * Adds a detail layer of the drawn model in the colour of the artist. The closed eyes are
         * not among them: only a rare animal that rests has them in its skin. Of the horns an
         * animal has one set in one colour, and the yellow tips lie on them; of the crests of a
         * Parasaurolophus it has one.
         */
        private void addDetail(
                List<Row> layers,
                SpeciesLayers.Layer row,
                Map<String, String> detailSets,
                boolean hasYellowTips) {
            String name = row.name();
            if (EYELIDS.equals(name)) {
                return;
            }
            DinoData genome = this.animal.genome;
            if (CrestLook.isRow(name)
                    && !CrestLook.isRowOf(name, CrestLook.shape(genome, this.animal.id))) {
                return;
            }
            if (!isHornRow(name)) {
                addPainted(layers, name, detailSets);
                return;
            }
            String hornSet = HornLook.SETS.get(HornLook.set(genome, this.animal.id) - 1);
            String colour = HORN_COLOURS.get(HornLook.colour(genome, this.animal.id));
            if (name.equals(hornSet + colour)) {
                addPainted(layers, name, detailSets);
                if (hasYellowTips) {
                    addPainted(layers, hornSet + YELLOW_TIPS, detailSets);
                }
            }
        }

        private static boolean isHornRow(String name) {
            for (String hornSet : HornLook.SETS) {
                if (name.equals(hornSet) || name.startsWith(hornSet + "_")) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Adds a layer that keeps the colour of the artist, or the one that the same layer has in
         * another skin set.
         *
         * @param detailSets the id of the set of its colour, by layer name
         * @return whether the skin set of the animal has a file of the layer
         */
        private boolean addPainted(List<Row> layers, String name, Map<String, String> detailSets) {
            Identifier file = fileOf(this.set, name);
            if (file == null) {
                return false;
            }
            String picked = detailSets.getOrDefault(name, this.set.id());
            SkinSet named = wornFor(SkinSets.resolve(this.sets, picked));
            int movesTo = middleOf(named, name, file);
            BakeLayer layer = painted(file, passes(true, LayerTint.NONE));
            PigmentTable.Skin skin = skinOf(this.set);
            if (movesTo == BakeLayer.NO_MOVE) {
                layers.add(detail(layer, name, skin, null));
                return true;
            }
            PigmentTable.Skin colours = skin == null ? null : skinOf(named);
            BakeLayer moved =
                    new BakeLayer(
                            file,
                            LayerTint.NONE,
                            layer.passes(),
                            movesTo,
                            colours == null ? null : colours.set());
            layers.add(detail(moved, name, skin, colours));
            return true;
        }

        /** A detail has the colour of the artist on both halves of a chimera. */
        private static Row detail(
                BakeLayer layer,
                String name,
                PigmentTable.@Nullable Skin skin,
                PigmentTable.@Nullable Skin named) {
            LookPart.SecondLayer second =
                    new LookPart.SecondLayer(layer.packedColour(), layer.passes());
            return new Row(layer, name, true, skin, named, List.of(), second);
        }

        /**
         * The middle colour that a detail has in another skin set. None when that set has no such
         * file, or the same one, or before the file is read: the look is made again after that.
         */
        private int middleOf(SkinSet named, String layer, Identifier drawn) {
            Identifier file = filesOf(named).file(layer, modelOf(named));
            SparseLayer painted =
                    file == null || file.equals(drawn) ? null : this.source.texels().get(file);
            return painted == null ? BakeLayer.NO_MOVE : LookSources.middleOf(painted);
        }

        /** The colour of a layer: the one of the player, else that of the hatch, else none. */
        private LayerColour savedColourOf(VariantLayer saved) {
            Map<VariantLayer, LayerColour> rolled = this.animal.genome.variation().layerColours();
            return this.animal
                    .genome
                    .layerColours()
                    .getOrDefault(saved, rolled.getOrDefault(saved, LayerColour.UNSET));
        }

        /**
         * A saved colour as the recolour reads it.
         *
         * @param colour the colour, or {@link LayerColour#UNSET}
         * @param layer the name of the layer
         * @param of the set whose file is drawn: its median is the one that the colour moves from
         */
        private int packed(LayerColour colour, String layer, SkinSet of) {
            SpeciesProjection projection = this.animal.projection;
            Palette.Median median =
                    projection == null
                            ? null
                            : projection.medianOf(new VariantLayer(of.id(), layer), this.sex);
            boolean isBase = BaseSpecies.BASE_LAYER.equals(layer);
            return LayerTint.pack(colour, median, isBase);
        }
    }
}
