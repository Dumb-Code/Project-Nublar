package net.dumbcode.projectnublar.client.model;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The texture files of every skin set, checked once. A set that lacks a file would draw an animal
 * with holes, so its animals wear the base set of their species, and the log names the file.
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

    /** Puts the checked files of every species in place of those before. */
    static void install(Map<Identifier, OfSpecies> files) {
        checked = Map.copyOf(files);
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
     * @param exists looks for a file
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
            for (Gender sex : Gender.values()) {
                bySex.put(sex, check.resolve(set, sex, baseSet.get(sex)));
            }
            files.put(set.id(), Map.copyOf(bySex));
            if (baseSet.isEmpty()) {
                baseSet = bySex;
            }
        }
        return new OfSpecies(files);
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

        private Resolved(
                Map<@Nullable Identifier, Map<String, Identifier>> byModel,
                @Nullable Identifier model,
                boolean ofMod) {
            this.byModel = byModel;
            this.model = model;
            this.ofMod = ofMod;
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
            return new Resolved(files, this.model, this.ofMod);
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
        /**
         * Checks one skin.
         *
         * @param baseSet the files of the base set, or null when {@code set} is the base set
         */
        private Resolved resolve(SkinSet set, Gender sex, @Nullable Resolved baseSet) {
            Identifier model = modelOf(set);
            Map<String, Identifier> own = new LinkedHashMap<>();
            String folder = folderOf(this.species) + inFolder(set.textureSet());
            own.put(
                    BaseSpecies.BASE_LAYER,
                    file(folder, sex.getSerializedName(), BaseSpecies.BASE_LAYER));
            for (SpeciesLayers.Layer row : this.rows.rows(set, model, sex)) {
                own.put(row.name(), file(folder, row, sex));
            }
            List<Identifier> missing = own.values().stream().filter(this.exists.negate()).toList();
            if (!missing.isEmpty()) {
                RenderNotices.once(
                        RenderNotices.Reason.BROKEN_SKIN_SET, describe(set, sex, missing));
                if (baseSet != null) {
                    return baseSet.inPlaceOf(model);
                }
            }
            Map<@Nullable Identifier, Map<String, Identifier>> byModel = new HashMap<>();
            for (Identifier other : this.models) {
                byModel.put(other, Objects.equals(other, model) ? own : fitted(set, sex, other));
            }
            return new Resolved(byModel, model, !missing.isEmpty());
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

        private String describe(SkinSet set, Gender sex, List<Identifier> missing) {
            String others = missing.size() == 1 ? "" : " and " + (missing.size() - 1) + " more";
            return "%s, %s set, %s: no file %s%s"
                    .formatted(
                            this.species,
                            set.id().isEmpty() ? "base" : set.id(),
                            sex.getSerializedName(),
                            missing.getFirst(),
                            others);
        }
    }
}
