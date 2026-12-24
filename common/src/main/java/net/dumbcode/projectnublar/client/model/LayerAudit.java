package net.dumbcode.projectnublar.client.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.mask.CoverageAudit;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * A check for the people who paint the skins: it writes into the log how many texels of each layer
 * file lie on no face of the model, so that nobody ever sees them. It runs after the resource packs
 * load, and only with {@code -Dprojectnublar.coverageAudit=true}. Render thread only.
 */
final class LayerAudit {
    /** The system property that switches the check on. */
    static final String PROPERTY = "projectnublar.coverageAudit";

    private LayerAudit() {
        throw new AssertionError("No LayerAudit instances");
    }

    /** Logs one line for each layer file when the check is on. */
    static void logIfOn(
            Collection<SpeciesProjection> species,
            LayerSources texels,
            SkinReload.LayerFiles packs,
            LookSources.Surfaces surfaces) {
        if (Boolean.getBoolean(PROPERTY)) {
            for (SpeciesProjection one : species) {
                linesOf(one, texels, packs, surfaces)
                        .forEach(line -> Constants.LOG.info("Coverage audit: {}", line));
            }
        }
    }

    /** Returns one line for each layer file of a species that is read, in the order of the rows. */
    static List<String> linesOf(
            SpeciesProjection species,
            LayerSources texels,
            SkinReload.LayerFiles packs,
            LookSources.Surfaces surfaces) {
        Identifier id = species.entityType();
        LookRows.Fitted rows = new SpeciesLayers.OfSpecies(id);
        List<SkinSet> sets = SkinSets.of(species.skins());
        Set<@Nullable Identifier> models = new LinkedHashSet<>();
        sets.forEach(set -> models.add(modelOf(set)));

        List<String> lines = new ArrayList<>();
        for (SkinSet set : sets) {
            for (Gender sex : Gender.values()) {
                SkinFiles.Resolved files = SkinFiles.of(id, set.id(), sex);
                for (Identifier model : models) {
                    Identifier drawn = model == null ? modelOfSpecies(id, sex, packs) : model;
                    Set<String> names = new LinkedHashSet<>(List.of(BaseSpecies.BASE_LAYER));
                    rows.rows(set, model, sex).forEach(row -> names.add(row.name()));
                    for (String name : names) {
                        Identifier file = files.file(name, model);
                        SparseLayer layer = file == null ? null : texels.get(file);
                        if (layer != null) {
                            int stray =
                                    CoverageAudit.strayTexels(
                                            surfaces.of(drawn, layer.width()), layer);
                            lines.add(
                                    "%s on %s: %d of %d texels on no face"
                                            .formatted(file, drawn, stray, layer.size()));
                        }
                    }
                }
            }
        }
        return lines;
    }

    private static @Nullable Identifier modelOf(SkinSet set) {
        return set.model().map(SkinModel::files).orElse(null);
    }

    /** The model of a species for a sex: a sex with a model of its own has it in the file name. */
    private static Identifier modelOfSpecies(
            Identifier species, Gender sex, SkinReload.LayerFiles packs) {
        Identifier ofSex = species.withSuffix("_" + sex.getSerializedName());
        return packs.exists(ofSex.withPath("geckolib/models/entity/%s.geo.json"::formatted))
                ? ofSex
                : species;
    }
}
