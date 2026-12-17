package net.dumbcode.projectnublar.client;

import java.util.List;

/**
 * The art of one horn set in one horn colour. The model carries four horn sets on the same bases, and each horn
 * texture paints exactly one of them, so a Triceratops shows one set by drawing only that set's texture. The other
 * three sets stay unpainted and draw nothing, as on 1.20.1. The animal itself says which horns it has ({@code
 * Dinosaur.hornSet} and {@code hornColour}).
 *
 * @param set    the horn set as the art numbers it, 1 to 4: the texture {@code horn<set>} paints it. The art number
 *               is not the bone number in the model (Horn1 paints the bones of set 2); the texture picks the bones.
 * @param colour the horn colour, an index into {@link #COLOURS}
 */
record TriceratopsHorns(int set, int colour) {

    /** The number of horn sets in the model, and of horn textures in each colour. */
    static final int SETS = 4;
    /**
     * The art's horn colours, in the order of the Horn colour list ({@code HornLook.COLOURS}), as the texture name
     * suffix after {@code horn<set>}: Brown ({@code horn1.png}), Grey ({@code horn1_grey.png}) and Black
     * ({@code horn1_black.png}).
     */
    static final List<String> COLOURS = List.of("", "_grey", "_black");

    /**
     * Returns true when these are the horns of an animal that shows this horn set and horn colour. The renderer asks
     * each frame for each horn layer, so this compares two numbers and allocates nothing.
     */
    boolean areOn(int hornSet, int hornColour) {
        return set == hornSet && colour == hornColour;
    }

    /** The name of the colour layer that draws these horns: its texture is {@code <gender>/<name>.png}. */
    String layerName() {
        return "horn" + set + COLOURS.get(colour);
    }
}
