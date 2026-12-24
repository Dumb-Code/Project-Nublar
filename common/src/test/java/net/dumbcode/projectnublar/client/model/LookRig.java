package net.dumbcode.projectnublar.client.model;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;

/**
 * The skins of animals of one species, for a test of another package that has no client: the
 * shipped layers of the Tyrannosaurus with the files, the frames and the graphics card of the test.
 * Only its base file has paint, in one brown, so the first texel of a skin has the colour of the
 * base.
 */
public final class LookRig {
    /** The species whose animals only fill the cache ({@link #worldAsksFor}). */
    private static final String HERD = "herd";

    private static final Identifier SPECIES =
            Identifier.fromNamespaceAndPath("projectnublar", "tyrannosaurus_rex");
    private static final UUID ANIMAL = new UUID(2, 1);
    private static final int BROWN = 0x996633;
    private static final Palette.Median BROWN_MEDIAN = new Palette.Median(50, 40);

    /** The baker of the test: its uploads, its frames and its cache. */
    public final BakerRig bakes = new BakerRig().withFilesOf(HERD);

    private final SpeciesProjection projection =
            new SpeciesProjection(
                    SPECIES,
                    4,
                    "cretaceous",
                    List.of(
                            new SpeciesProjection.LayerMedian(
                                    VariantLayer.ownSet("base"), null, BROWN_MEDIAN)));

    private final SkinLooks.Source source;

    /** Creates the rig and reads every layer file of the species. */
    public LookRig() {
        SkinFiles.OfSpecies files = SkinFiles.check(this.projection, _ -> true);
        LayerSources texels = this.bakes.baker.sources();
        texels.add(
                LayerSources.decode(files.skins(), (file, _) -> painted(file), Runnable::run)
                        .join());
        this.source =
                new SkinLooks.Source(
                        SpeciesLayers.OfSpecies::new, SkinFiles::of, texels, () -> SPECIES);
    }

    private static SparseLayer painted(Identifier file) {
        int side = BakerRig.SIDE;
        return file.getPath().endsWith("/base.png")
                ? BakerRig.painted(BROWN, side)
                : SparseLayer.of(new int[side * side], side, side);
    }

    /**
     * Returns the texture that an animal draws in this frame, and asks for its skin, as {@link
     * SkinLooks#skinOf} does for an animal of the game.
     *
     * @param state what the animal remembers of its drawing
     * @param genome the genome that it shows
     */
    public Identifier skinOf(DrawnSkin state, DinoData genome) {
        SkinSet base = SkinSets.of(this.projection.skins()).getFirst();
        SkinLooks.Animal animal =
                new SkinLooks.Animal()
                        .set(SPECIES, genome, ANIMAL, base, SPECIES, this.projection, 0);
        DrawnSkin.Look look = SkinLooks.lookOf(state, animal, this.source);
        return SkinLooks.textureOf(state, look, this.bakes.baker, FrameCount.now());
    }

    /** Edited animals of the world ask for their skins, one for each colour. */
    public void worldAsksFor(int firstColour, int count) {
        for (int colour = firstColour; colour < firstColour + count; colour++) {
            this.bakes.ask(BakerRig.key(HERD, colour), BakeCache.Room.PRIORITY);
        }
    }
}
