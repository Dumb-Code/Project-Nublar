package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * What makes a baked skin: two animals with equal keys share one skin. The key holds each value
 * that can change a pixel, in the rounded form that the bake reads, and nothing else: no growth, no
 * animal and no frame.
 *
 * <p>Immutable. The hash is made once, because an animal looks its key up in every frame.
 */
public final class BakeKey {
    private final Identifier model;
    private final List<BakeLayer> layers;
    private final LookPart look;
    private final int carcassStep;
    private final int hash;

    private BakeKey(Identifier model, List<BakeLayer> layers, LookPart look, int carcassStep) {
        this.model = Objects.requireNonNull(model, "model");
        this.layers = List.copyOf(layers);
        this.look = Objects.requireNonNull(look, "look");
        this.carcassStep = carcassStep;
        this.hash = Objects.hash(this.model, this.layers, this.look, this.carcassStep);
    }

    /**
     * Returns the key of a look.
     *
     * @param model the model that the animal draws
     * @param layers the layers in the order in which they are laid, the base first; copied
     * @param look what a pigment look or a chroma factor changes, or {@link LookPart#PLAIN}
     * @param carcassStep how far a carcass has decayed; 0 for a live animal
     * @return the key
     */
    public static BakeKey of(
            Identifier model, List<BakeLayer> layers, LookPart look, int carcassStep) {
        return new BakeKey(model, layers, look, carcassStep);
    }

    /** Returns the model that the animal draws. */
    public Identifier model() {
        return this.model;
    }

    /** Returns the layers in the order in which they are laid; unmodifiable. */
    public List<BakeLayer> layers() {
        return this.layers;
    }

    /** Returns what a pigment look or a chroma factor changes. */
    public LookPart look() {
        return this.look;
    }

    /** Returns how far a carcass has decayed; 0 for a live animal. */
    public int carcassStep() {
        return this.carcassStep;
    }

    @Override
    public boolean equals(Object other) {
        return this == other
                || other instanceof BakeKey key
                        && this.hash == key.hash
                        && this.carcassStep == key.carcassStep
                        && this.model.equals(key.model)
                        && this.layers.equals(key.layers)
                        && this.look.equals(key.look);
    }

    @Override
    public int hashCode() {
        return this.hash;
    }

    @Override
    public String toString() {
        return "BakeKey["
                + this.model
                + ", "
                + this.layers
                + ", "
                + this.look
                + ", carcass step "
                + this.carcassStep
                + "]";
    }
}
