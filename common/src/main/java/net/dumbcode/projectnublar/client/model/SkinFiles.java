package net.dumbcode.projectnublar.client.model;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.BrokenSkinSets;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The texture files of every skin set, checked once. A set that lacks a file would draw an animal
 * with holes, so its animals wear the base set of their species, and the log names the file. So do
 * the animals of a set with a model of its own when the model or its clips are not there ({@link
 * OfSpecies#drawable}). A base set that lacks a file draws the files of the mod.
 *
 * <p>A base file that is there and cannot be used counts as a missing one, because every other
 * layer lies on it: {@link SkinReload} finds it when the files are read, and checks again. Any
 * other layer that cannot be used is only left out.
 *
 * <p>A layer of the base set is {@code textures/entity/<species>/<male|female>/<layer>.png}. One of
 * another set lies in the folder of the set in front of the sex folder, a layer painted for another
 * model of the species in {@code on_<model>} after that, and a layer that both sexes share in
 * {@code shared} in place of the sex folder.
 *
 * <p>{@link SkinReload} checks the files when the resource packs load and when the server sends the
 * species. {@link #of} only reads the answers, so a frame looks for no file.
 */
public final class SkinFiles {
    private static final String FOLDER = "textures/entity/";
    private static final String SHARED = "shared";

    /** The checked files of each species that the server sent, by its id. */
    private static volatile Map<Identifier, OfSpecies> checked = Map.of();

    /** The base files of each species that the server did not send. Nothing checked them. */
    private static final Map<Identifier, OfSpecies> unchecked = new ConcurrentHashMap<>();

    private SkinFiles() {
        throw new AssertionError("No SkinFiles instances");
    }

    /**
     * Returns the files of one skin. It makes no object and looks for no file.
     *
     * @param species the species' entity type id
     * @param setId the id of the skin set; an unknown id gives the base set
     * @param sex the sex
     * @return the files; those of the base set for a set that lacks one. For a species that the
     *     server did not send, the files of the base set with no check
     */
    public static Resolved of(Identifier species, String setId, Gender sex) {
        OfSpecies files = checked.get(species);
        if (files == null) {
            files = unchecked.computeIfAbsent(species, SkinFiles::withNoCheck);
        }
        return files.of(setId, sex);
    }

    /**
     * Puts the checked files of every species in place of those before, and tells the animals which
     * sets they cannot draw.
     */
    static void install(Map<Identifier, OfSpecies> files) {
        checked = Map.copyOf(files);
        Map<Identifier, Map<Gender, Set<String>>> broken = new HashMap<>();
        files.forEach((species, sets) -> broken.put(species, sets.brokenModels()));
        BrokenSkinSets.replace(broken);
    }

    /** Returns the checked files of every species that the server sent, by its id. */
    static Map<Identifier, OfSpecies> installed() {
        return checked;
    }

    /** Returns whether a texture is a layer file of a species. */
    static boolean isOf(Identifier species, Identifier texture) {
        return texture.getNamespace().equals(species.getNamespace())
                && texture.getPath().startsWith(folderOf(species));
    }

    /**
     * Checks the files of a species: one look for each file.
     *
     * @param species what the server sent of the species
     * @param exists looks for a file in the loaded resource packs
     */
    static OfSpecies check(SpeciesProjection species, Predicate<Identifier> exists) {
        return check(
                species.entityType(),
                SkinSets.of(species.skins()),
                new SpeciesLayers.OfSpecies(species.entityType()),
                exists);
    }

    private static OfSpecies withNoCheck(Identifier species) {
        // Of a projection with no more than a name, the base set alone is known.
        SkinData skins = new SpeciesProjection(species, 1, "").skins();
        return check(species, SkinSets.of(skins), new SpeciesLayers.OfSpecies(species), _ -> true);
    }

    /**
     * Checks the files of a species.
     *
     * @param species the species' entity type id
     * @param sets its skin sets, the base set first
     * @param rows the layers that each set has for a model
     * @param exists looks for a file; false also for a base file that cannot be used
     */
    static OfSpecies check(
            Identifier species,
            List<SkinSet> sets,
            LookRows.Fitted rows,
            Predicate<Identifier> exists) {
        Set<@Nullable Identifier> models = new LinkedHashSet<>();
        sets.forEach(set -> models.add(modelOf(set)));
        Check check = new Check(species, models, rows, exists);
        Map<Gender, Resolved> baseSet = Map.of();
        Map<String, Map<Gender, Resolved>> files = new HashMap<>();
        for (SkinSet set : sets) {
            Map<Gender, Resolved> bySex = new HashMap<>();
            Map<Gender, List<Identifier>> missing = new EnumMap<>(Gender.class);
            for (Gender sex : Gender.values()) {
                Map<String, Identifier> own = check.ownFiles(set, sex);
                List<Identifier> gone = own.values().stream().filter(exists.negate()).toList();
                if (!gone.isEmpty()) {
                    missing.put(sex, gone);
                }
                bySex.put(sex, check.resolve(set, sex, own, !gone.isEmpty(), baseSet.get(sex)));
            }
            if (!missing.isEmpty()) {
                reportBroken(check.describe(set, missing));
            }
            files.put(set.id(), Map.copyOf(bySex));
            if (baseSet.isEmpty()) {
                baseSet = bySex;
            }
        }
        return new OfSpecies(files);
    }

    /** Logs once that a set cannot be used, until the resource packs load again. */
    static void reportBroken(String line) {
        RenderNotices.once(RenderNotices.Reason.BROKEN_SKIN_SET, line);
    }

    private static String nameOf(String setId) {
        return (setId.isEmpty() ? "base" : setId) + " set";
    }

    private static @Nullable Identifier modelOf(SkinSet set) {
        return set.model().map(SkinModel::files).orElse(null);
    }

    private static String folderOf(Identifier species) {
        return FOLDER + species.getPath() + "/";
    }

    /**
     * The files of one species, by the id of the skin set and the sex. Immutable.
     *
     * @param sets the files of each set; the base set is one of them
     */
    record OfSpecies(Map<String, Map<Gender, Resolved>> sets) {
        OfSpecies {
            sets = Map.copyOf(sets);
        }

        private Resolved of(String setId, Gender sex) {
            Map<Gender, Resolved> bySex = this.sets.get(setId);
            return (bySex == null ? this.sets.get(SkinSets.BASE) : bySex).get(sex);
        }

        /**
         * Returns the files that the animals of the species can draw: these, but the ones of the
         * base set for a set whose own model GeckoLib does not have. Without it GeckoLib would draw
         * a cube and log an error for each animal in each frame.
         *
         * @param species the species id, for the log
         * @param missingOf gives the files of a model that GeckoLib could not load: the model and
         *     its clips; empty for a whole one
         * @param broken takes one line for each set that cannot be drawn
         * @return this object when every model is there
         */
        OfSpecies drawable(
                Identifier species,
                Function<Identifier, List<Identifier>> missingOf,
                Consumer<String> broken) {
            Map<Gender, Resolved> baseSet = this.sets.get(SkinSets.BASE);
            Map<String, Map<Gender, Resolved>> drawable = new HashMap<>(this.sets);
            for (Map.Entry<String, Map<Gender, Resolved>> set : this.sets.entrySet()) {
                Identifier model = ownModelOf(set.getValue());
                List<Identifier> missing = model == null ? List.of() : missingOf.apply(model);
                if (missing.isEmpty()) {
                    continue;
                }
                broken.accept(
                        "%s, %s: cannot load %s"
                                .formatted(species, nameOf(set.getKey()), joined(missing)));
                Map<Gender, Resolved> standIns = new HashMap<>(set.getValue());
                standIns.replaceAll((sex, files) ->
                        files.model() == null ? files : baseSet.get(sex).inPlaceOf(model));
                drawable.put(set.getKey(), Map.copyOf(standIns));
            }
            return drawable.equals(this.sets) ? this : new OfSpecies(drawable);
        }

        /** The model of a set, or null for the one of the species. A broken sex has none. */
        private static @Nullable Identifier ownModelOf(Map<Gender, Resolved> bySex) {
            for (Resolved files : bySex.values()) {
                if (files.model() != null) {
                    return files.model();
                }
            }
            return null;
        }

        private static String joined(List<Identifier> files) {
            return String.join(" and ", files.stream().map(Identifier::toString).toList());
        }

        /** The ids of the sets with a model of their own whose animals wear the base set. */
        private Map<Gender, Set<String>> brokenModels() {
            Map<Gender, Set<String>> broken = new EnumMap<>(Gender.class);
            this.sets.forEach((id, bySex) ->
                    bySex.forEach((sex, files) -> {
                        if (files.replacesModel) {
                            broken.computeIfAbsent(sex, _ -> new HashSet<>()).add(id);
                        }
                    }));
            return broken;
        }

        /** Returns the base files of every set, also those that are fitted to another model. */
        Set<Identifier> bases() {
            Set<Identifier> bases = new HashSet<>();
            for (Map<Gender, Resolved> bySex : this.sets.values()) {
                for (Resolved files : bySex.values()) {
                    files.byModel.values().stream()
                            .map(byLayer -> byLayer.get(BaseSpecies.BASE_LAYER))
                            .filter(Objects::nonNull)
                            .forEach(bases::add);
                }
            }
            return bases;
        }

        /** Returns what the bake must read to draw every animal of the species. */
        Collection<LayerSources.Skin> skins() {
            Set<LayerSources.Skin> skins = new LinkedHashSet<>();
            for (Map<Gender, Resolved> bySex : this.sets.values()) {
                bySex.values().forEach(files -> skins.add(files.skin()));
            }
            return skins;
        }
    }

    /** The files of one skin set and sex, each checked. Immutable. */
    public static final class Resolved {
        /** The files by the model that they are painted for, then by layer. */
        private final Map<@Nullable Identifier, Map<String, Identifier>> byModel;

        private final @Nullable Identifier model;
        private final boolean ofMod;

        /** Whether these are the base files for a set that has a model of its own. */
        private final boolean replacesModel;

        private Resolved(
                Map<@Nullable Identifier, Map<String, Identifier>> byModel,
                @Nullable Identifier model,
                boolean ofMod,
                boolean replacesModel) {
            this.byModel = byModel;
            this.model = model;
            this.ofMod = ofMod;
            this.replacesModel = replacesModel;
        }

        /**
         * Returns the file of a layer.
         *
         * @param layer the layer name, {@code base} for the base
         * @param model the model that the animal draws; null for the model of its species
         * @return the file, or null when the set has none of this layer for that model
         */
        public @Nullable Identifier file(String layer, @Nullable Identifier model) {
            Map<String, Identifier> files = this.byModel.get(model);
            return files == null ? null : files.get(layer);
        }

        /**
         * Returns the model that the set is painted for, or null for the model of the species. A
         * set that lacks a file wears the base set, so it answers null and not its own model.
         */
        public @Nullable Identifier model() {
            return this.model;
        }

        /** These files for a broken set, which still answers for its own model. */
        private Resolved inPlaceOf(@Nullable Identifier brokenModel) {
            if (Objects.equals(brokenModel, this.model)) {
                return this;
            }
            Map<@Nullable Identifier, Map<String, Identifier>> files = new HashMap<>(this.byModel);
            files.put(brokenModel, this.byModel.get(this.model));
            return new Resolved(files, this.model, this.ofMod, true);
        }

        private LayerSources.Skin skin() {
            Set<Identifier> files = new LinkedHashSet<>();
            this.byModel.values().forEach(byLayer -> files.addAll(byLayer.values()));
            return new LayerSources.Skin(
                    this.byModel.get(this.model).get(BaseSpecies.BASE_LAYER), files, this.ofMod);
        }
    }

    /**
     * The check of one species.
     *
     * @param species the species id
     * @param models the model of each skin set; null for the model of the species
     * @param rows the layers that each set has for a model
     * @param exists looks for a file
     */
    private record Check(
            Identifier species,
            Set<@Nullable Identifier> models,
            LookRows.Fitted rows,
            Predicate<Identifier> exists) {
        /** The file of each layer of a set for its own model, also one that does not exist. */
        private Map<String, Identifier> ownFiles(SkinSet set, Gender sex) {
            Map<String, Identifier> own = new LinkedHashMap<>();
            String folder = folderOf(this.species) + inFolder(set.textureSet());
            own.put(
                    BaseSpecies.BASE_LAYER,
                    file(folder, sex.getSerializedName(), BaseSpecies.BASE_LAYER));
            for (SpeciesLayers.Layer row : this.rows.rows(set, modelOf(set), sex)) {
                own.put(row.name(), file(folder, row, sex));
            }
            return own;
        }

        /**
         * Returns the files that an animal of a set and sex draws.
         *
         * @param own the files of the set for its own model
         * @param isBroken whether one of them is missing
         * @param baseSet the files of the base set, or null when {@code set} is the base set
         */
        private Resolved resolve(
                SkinSet set,
                Gender sex,
                Map<String, Identifier> own,
                boolean isBroken,
                @Nullable Resolved baseSet) {
            Identifier model = modelOf(set);
            if (isBroken && baseSet != null) {
                return baseSet.inPlaceOf(model);
            }
            Map<@Nullable Identifier, Map<String, Identifier>> byModel = new HashMap<>();
            for (Identifier other : this.models) {
                byModel.put(other, Objects.equals(other, model) ? own : fitted(set, sex, other));
            }
            return new Resolved(byModel, model, isBroken, false);
        }

        /** The layers of a set that are painted for the model of another one. */
        private Map<String, Identifier> fitted(
                SkinSet set, Gender sex, @Nullable Identifier model) {
            Map<String, Identifier> files = new HashMap<>();
            String modelName = (model == null ? this.species : model).getPath();
            String folder =
                    folderOf(this.species) + inFolder(set.textureSet()) + "on_" + modelName + "/";
            for (SpeciesLayers.Layer row : this.rows.rows(set, model, sex)) {
                Identifier file = file(folder, row, sex);
                if (this.exists.test(file)) {
                    files.put(row.name(), file);
                } else {
                    RenderNotices.once(RenderNotices.Reason.MISSING_LAYER, file.toString());
                }
            }
            return files;
        }

        private Identifier file(String folder, SpeciesLayers.Layer row, Gender sex) {
            String sexFolder = row.sharedByGenders() ? SHARED : sex.getSerializedName();
            return file(folder, sexFolder, row.name());
        }

        private Identifier file(String folder, String sexFolder, String layer) {
            return this.species.withPath(folder + sexFolder + "/" + layer + ".png");
        }

        private static String inFolder(String name) {
            return name.isEmpty() ? "" : name + "/";
        }

        /** One line for a set, also when both sexes lack files. */
        private String describe(SkinSet set, Map<Gender, List<Identifier>> missing) {
            Set<Identifier> files = new LinkedHashSet<>();
            missing.values().forEach(files::addAll);
            Gender only = missing.size() == 1 ? missing.keySet().iterator().next() : null;
            return "%s, %s%s: no usable file %s%s"
                    .formatted(
                            this.species,
                            nameOf(set.id()),
                            only == null ? "" : ", " + only.getSerializedName(),
                            files.iterator().next(),
                            files.size() == 1 ? "" : " and " + (files.size() - 1) + " more");
        }
    }
}
