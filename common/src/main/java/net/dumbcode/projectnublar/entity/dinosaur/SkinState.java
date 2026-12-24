package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.jetbrains.annotations.Nullable;

/**
 * The skin set that one animal wears, kept between two questions, so that a question in each tick
 * or frame makes no object. The answer holds while the species data is the same object and the
 * animal has the same variant id. The number of the data load does not count here: a test can give
 * a client other species data under the old number.
 *
 * <p>Game-thread only.
 */
final class SkinState {
    /** The species record or projection that the values below come from; null before the first. */
    private @Nullable Object source;

    private String variantId = SkinSets.BASE;
    private @Nullable SkinSet set;
    private double baseHeight;
    private @Nullable OwnModel ownModel;

    /**
     * Server: returns the skin set of the animal.
     *
     * @param species the species record of the animal
     * @param variantId the id in its genome; an id that the species does not list gives the base
     *     set
     */
    SkinSet onServer(SpeciesData species, String variantId) {
        SkinSet kept = this.keptFor(species, variantId);
        return kept != null ? kept : this.keep(species, variantId, SkinSets.of(species));
    }

    /**
     * Client: returns the skin set of the animal.
     *
     * @param projection what the server sent of its species. With null, before the first species
     *     sync, the animal has the base set of {@link SpeciesData#FALLBACK}
     * @param variantId the id in its genome, as in {@link #onServer}
     */
    SkinSet onClient(@Nullable SpeciesProjection projection, String variantId) {
        Object species = projection == null ? SpeciesData.FALLBACK : projection;
        SkinSet kept = this.keptFor(species, variantId);
        if (kept != null) {
            return kept;
        }
        List<SkinSet> sets =
                projection == null
                        ? SkinSets.of(SpeciesData.FALLBACK)
                        : SkinSets.of(projection.skins());
        return this.keep(species, variantId, sets);
    }

    private @Nullable SkinSet keptFor(Object species, String variantId) {
        return this.source == species && this.variantId.equals(variantId) ? this.set : null;
    }

    private SkinSet keep(Object species, String variantId, List<SkinSet> sets) {
        SkinSet worn = SkinSets.resolve(sets, variantId);
        this.source = species;
        this.variantId = variantId;
        this.set = worn;
        this.baseHeight = sets.getFirst().numbers().adultHeightBlocks();
        this.ownModel = worn.model().map(model -> OwnModel.of(model, this.baseHeight)).orElse(null);
        return worn;
    }

    /** Returns the base height of the species, in blocks: the height that its base set has. */
    double baseHeight() {
        return this.baseHeight;
    }

    /** Returns the model of the set; null when it draws on the model of the species. */
    @Nullable
    OwnModel ownModel() {
        return this.ownModel;
    }

    /**
     * A model of a skin set, as the animal draws it. Immutable.
     *
     * @param files the model file and the animation file
     * @param scaleOffset the scale at which the model is as high as the species' base height
     * @param height the height of the model at rest, in blocks at scale 1
     * @param bounds the space that the model needs at rest, in blocks at scale 1
     */
    record OwnModel(Identifier files, float scaleOffset, float height, EntityDimensions bounds) {
        private static OwnModel of(SkinModel model, double baseHeight) {
            return new OwnModel(
                    model.files(),
                    (float) (baseHeight / model.heightBlocks()),
                    (float) model.heightBlocks(),
                    EntityDimensions.scalable(
                            (float) model.boundsWidth(), (float) model.boundsHeight()));
        }
    }
}
