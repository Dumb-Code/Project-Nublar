package net.dumbcode.projectnublar.client.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTint;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.bake.LookPart;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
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
 * <p>While its skin is not ready, an animal wears the skin that it had before; else its look with
 * no colours; else the whole skin set of its body with no colours; and only before the first of
 * these is baked the base layer file alone.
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
                    SkinReload::loads);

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
                animal.displayTintStep());
        return lookOf(animal.drawnSkin(), ASKING, GAME);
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
        BakeCache.Room screen = state.screenRoom();
        Identifier texture =
                baker.skinOf(
                        state,
                        own,
                        screen == null ? look.own().room() : screen,
                        look.own().sources());
        // The Edit preview can answer with the last picture while the new one bakes.
        state.waitsFor(texture != null && own.equals(state.key()) ? null : own);
        if (texture == null && !state.isStandIn()) {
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
        return look.baseFile();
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

    /**
     * Returns the rows of a skin set from the bottom to the top: in list order, but a row that
     * names another one lies directly under it. A row under one that is not in the list keeps its
     * place.
     */
    static List<SpeciesLayers.Layer> inDrawingOrder(List<SpeciesLayers.Layer> rows) {
        List<SpeciesLayers.Layer> drawn = new ArrayList<>(rows.size());
        for (SpeciesLayers.Layer row : rows) {
            if (rowNamed(rows, row.below()) == null) {
                addWithRowsUnder(row, rows, drawn);
            }
        }
        return drawn;
    }

    private static void addWithRowsUnder(
            SpeciesLayers.Layer row,
            List<SpeciesLayers.Layer> rows,
            List<SpeciesLayers.Layer> drawn) {
        for (SpeciesLayers.Layer other : rows) {
            if (row.name().equals(other.below())) {
                addWithRowsUnder(other, rows, drawn);
            }
        }
        drawn.add(row);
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

    /** Returns the same layers with no colour. The first one, the base, is laid once. */
    private static List<BakeLayer> withNoColours(List<BakeLayer> layers) {
        List<BakeLayer> bare = new ArrayList<>(layers.size());
        for (BakeLayer layer : layers) {
            // A layer that has a colour is no detail layer.
            boolean isBare = layer.packedColour() == LayerTint.NONE;
            int passes = bare.isEmpty() ? 1 : passes(false, LayerTint.NONE);
            bare.add(isBare ? layer : painted(layer.texture(), passes));
        }
        return bare;
    }

    private static BakeLayer painted(Identifier texture, int passes) {
        return new BakeLayer(texture, LayerTint.NONE, passes, BakeLayer.NO_MOVE);
    }

    /** The texels of each layer of a key, with its recolour. A layer that cannot be read is out. */
    private static List<LayerCompositor.Source> sourcesOf(BakeKey key, LayerSources texels) {
        List<LayerCompositor.Source> sources = new ArrayList<>(key.layers().size());
        for (BakeLayer layer : key.layers()) {
            SparseLayer painted = texels.get(layer.texture());
            if (painted != null) {
                LayerCompositor.Half whole =
                        new LayerCompositor.Half(
                                painted,
                                PigmentTint.plain(layer.packedColour()),
                                layer.passes(),
                                null);
                sources.add(new LayerCompositor.Source(whole, null, null));
            }
        }
        return sources;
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
     * @param loads gives another object after each change of the files or the texels
     */
    record Source(
            Function<Identifier, LookRows.Fitted> rows,
            Files files,
            LayerSources texels,
            Supplier<Object> loads) {}

    /** The values of one animal that its look is made from. The renderer fills one object again. */
    static final class Animal {
        private static final int STAMPS = 9;

        private final @Nullable Object[] stamps = new Object[STAMPS];
        private Identifier species;
        private DinoData genome;
        private UUID id;
        private SkinSet set;
        private Identifier speciesModel;
        private @Nullable SpeciesProjection projection;
        private int carcassStep;

        /**
         * Takes the values of an animal.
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
            return this;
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
            List<BakeLayer> layers =
                    picks == null ? wholeSet(hasYellowTips) : picked(picks, hasYellowTips);

            BakeKey own = keyOf(layers);
            BakeKey bare = keyOf(withNoColours(layers));
            BakeKey bareSet = keyOf(withNoColours(wholeSet(false)));
            boolean isWholeSet = bare.equals(bareSet);
            DrawnSkin.Request bareRequest =
                    request(
                            bare,
                            isWholeSet ? BakeCache.Room.WHOLE_SET : BakeCache.Room.UNCOLOURED);

            List<DrawnSkin.Request> standIns = new ArrayList<>(2);
            DrawnSkin.Request ownRequest = bareRequest;
            if (!own.equals(bare)) {
                ownRequest =
                        request(
                                own,
                                genome.coloursEdited()
                                        ? BakeCache.Room.PRIORITY
                                        : BakeCache.Room.PLAIN);
                standIns.add(bareRequest);
            }
            if (!isWholeSet) {
                standIns.add(request(bareSet, BakeCache.Room.WHOLE_SET));
            }
            return new DrawnSkin.Look(ownRequest, standIns, layers.getFirst().texture());
        }

        private Identifier drawnModel() {
            return this.model == null ? this.animal.speciesModel : this.model;
        }

        private BakeKey keyOf(List<BakeLayer> layers) {
            return BakeKey.of(drawnModel(), layers, LookPart.PLAIN, this.animal.carcassStep);
        }

        private DrawnSkin.Request request(BakeKey key, BakeCache.Room room) {
            LayerSources texels = this.source.texels();
            return new DrawnSkin.Request(key, room, () -> sourcesOf(key, texels));
        }

        /** The layers of the whole skin set, from the bottom to the top. */
        private List<BakeLayer> wholeSet(boolean hasYellowTips) {
            List<BakeLayer> layers = new ArrayList<>();
            layers.add(base(this.set));
            for (SpeciesLayers.Layer row : inDrawingOrder(ownRows(this.set))) {
                if (row.kind() == SpeciesLayers.Kind.DETAIL) {
                    addDetail(layers, row, hasYellowTips);
                } else if (row.kind() != SpeciesLayers.Kind.BASE) {
                    // A base row lies on the base with the same colour, so it changes no texel.
                    addColourLayer(layers, new VariantLayer(this.set.id(), row.name()), this.set);
                }
            }
            return layers;
        }

        /** The layers of a look with layer picks: exactly these, in the saved order. */
        private List<BakeLayer> picked(LayerPicks picks, boolean hasYellowTips) {
            List<BakeLayer> layers = new ArrayList<>();
            layers.add(base(baseSetOf(picks)));
            for (VariantLayer entry : picks.order()) {
                SkinSet from = wornFor(SkinSets.resolve(this.sets, entry.variant()));
                if (hasFile(from, entry.layer())) {
                    addColourLayer(layers, entry, from);
                }
            }
            for (SpeciesLayers.Layer row : inDrawingOrder(ownRows(this.set))) {
                if (row.kind() == SpeciesLayers.Kind.DETAIL) {
                    addDetail(layers, row, hasYellowTips);
                }
            }
            return layers;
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
         * Whether a picked layer can be drawn. A layer of the other sex cannot: a female can
         * inherit the quills of the males. For a layer that no artist fitted to the model of the
         * animal the log gets a line.
         */
        private boolean hasFile(SkinSet from, String layer) {
            if (rowNamed(this.rows.rows(from, this.model, this.sex), layer) != null) {
                // A missing file of such a row is in the log since the check of the files.
                return fileOf(from, layer) != null;
            }
            if (rowNamed(ownRows(from), layer) != null) {
                reportNoFile(from, layer);
            }
            return false;
        }

        private void reportNoFile(SkinSet from, String layer) {
            String set = from.id().isEmpty() ? "base" : from.id();
            RenderNotices.once(
                    RenderNotices.Reason.MISSING_LAYER,
                    "%s, %s set, layer %s for %s"
                            .formatted(this.animal.species, set, layer, drawnModel()));
        }

        private BakeLayer base(SkinSet of) {
            VariantLayer saved = new VariantLayer(of.id(), BaseSpecies.BASE_LAYER);
            return new BakeLayer(
                    fileOf(of, BaseSpecies.BASE_LAYER),
                    packedColourOf(saved, of),
                    1,
                    BakeLayer.NO_MOVE);
        }

        private void addColourLayer(List<BakeLayer> layers, VariantLayer saved, SkinSet of) {
            int packed = packedColourOf(saved, of);
            layers.add(
                    new BakeLayer(
                            fileOf(of, saved.layer()),
                            packed,
                            passes(false, packed),
                            BakeLayer.NO_MOVE));
        }

        /**
         * Adds a detail layer of the drawn model in the colour of the artist. The closed eyes are
         * no part of the skin. Of the horns an animal has one set in one colour, and the yellow
         * tips lie on them.
         */
        private void addDetail(
                List<BakeLayer> layers, SpeciesLayers.Layer row, boolean hasYellowTips) {
            String name = row.name();
            if (EYELIDS.equals(name)) {
                return;
            }
            if (!isHornRow(name)) {
                addPainted(layers, name);
                return;
            }
            DinoData genome = this.animal.genome;
            String hornSet = HornLook.SETS.get(HornLook.set(genome, this.animal.id) - 1);
            String colour = HORN_COLOURS.get(HornLook.colour(genome, this.animal.id));
            if (name.equals(hornSet + colour)) {
                addPainted(layers, name);
                if (hasYellowTips) {
                    addPainted(layers, hornSet + YELLOW_TIPS);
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

        private void addPainted(List<BakeLayer> layers, String name) {
            Identifier file = fileOf(this.set, name);
            if (file != null) {
                layers.add(painted(file, passes(true, LayerTint.NONE)));
            }
        }

        /**
         * The colour of a layer as the recolour reads it: the one of the player, else the one that
         * the hatch rolled, else none.
         *
         * @param saved the layer as the genome names it
         * @param of the set whose file is drawn: its median is the one that the colour moves from
         */
        private int packedColourOf(VariantLayer saved, SkinSet of) {
            Map<VariantLayer, LayerColour> rolled = this.animal.genome.variation().layerColours();
            LayerColour colour =
                    this.animal
                            .genome
                            .layerColours()
                            .getOrDefault(saved, rolled.getOrDefault(saved, LayerColour.UNSET));
            SpeciesProjection projection = this.animal.projection;
            Palette.Median median =
                    projection == null
                            ? null
                            : projection.medianOf(
                                    new VariantLayer(of.id(), saved.layer()), this.sex);
            boolean isBase = BaseSpecies.BASE_LAYER.equals(saved.layer());
            return LayerTint.pack(colour, median, isBase);
        }
    }
}
