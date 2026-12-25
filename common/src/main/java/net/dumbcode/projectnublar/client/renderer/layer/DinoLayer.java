package net.dumbcode.projectnublar.client.renderer.layer;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * One texture layer of the base skin set of a species for one sex, as the client lists it. The skin of an animal is laid
 * from its genome ({@code SkinLooks}), not from these.
 */
public class DinoLayer {
    private final String layerName;
    private final int basicLayer;
    /**
     * The layer this one is drawn directly below, or {@code null} to draw it at its place in the list. A layer's
     * place in the list picks its colour, so a layer whose art lies under an earlier layer moves with this, not by
     * its place.
     */
    private @Nullable String drawnBelow;

    public DinoLayer(String layerName, int basicLayer) {
        this.layerName = layerName;
        this.basicLayer = basicLayer;
    }

    /**
     * Draws this layer directly below the layer named {@code layerName} of the same list, as the art stacks them.
     * The layer keeps its place in the list, and with it its colour. Call it once, while the layer is built.
     */
    public DinoLayer below(String layerName) {
        this.drawnBelow = layerName;
        return this;
    }

    /**
     * Returns the draw rank of each layer of {@code layers}, by its place in the list: rank 0 is drawn first, at
     * the bottom. Layers are drawn in list order, except that a layer set {@link #below} another is drawn directly
     * below it; layers set below the same layer keep their list order.
     *
     * @throws IllegalArgumentException if a layer is set below a name that is not in the list, or below a layer
     *                                  that is itself set below another
     */
    public static int[] drawOrder(List<DinoLayer> layers) {
        List<DinoLayer> sequence = new ArrayList<>(layers.size());
        for (DinoLayer layer : layers) {
            if (layer.drawnBelow == null) {
                sequence.add(layer);
            }
        }
        for (DinoLayer layer : layers) {
            if (layer.drawnBelow != null) {
                sequence.add(indexOfTarget(sequence, layer), layer);
            }
        }
        int[] ranks = new int[layers.size()];
        for (int i = 0; i < ranks.length; i++) {
            ranks[i] = sequence.indexOf(layers.get(i));
        }
        return ranks;
    }

    /** Returns where the layer that {@code layer} is drawn below stands in {@code sequence}. */
    private static int indexOfTarget(List<DinoLayer> sequence, DinoLayer layer) {
        for (int i = 0; i < sequence.size(); i++) {
            DinoLayer target = sequence.get(i);
            if (target.drawnBelow == null && target.layerName.equals(layer.drawnBelow)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Layer " + layer.layerName + " is drawn below " + layer.drawnBelow
                + ", which is not a layer of the list drawn at its own place");
    }

    public int getBasicLayer() {
        return basicLayer;
    }

    public String getLayerName() {
        return layerName;
    }

}
