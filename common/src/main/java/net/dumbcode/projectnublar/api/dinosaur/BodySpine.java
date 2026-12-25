package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;

/**
 * How far the body of a species reaches from its origin, and where its trunk is: the {@code
 * body.spine} object of a species file. In game it decides whether a large animal has room to turn,
 * and how far the animals of a herd stay apart in a line.
 *
 * <p>All values are for an adult of the species' base height, in blocks. A reader multiplies them
 * by the size ratio of the animal ({@code BodyMass.sizeRatio}). The reaches are measured from the
 * origin along the heading: nose and chest ahead, hip and tail behind. {@link SpeciesValidation}
 * checks the ranges.
 *
 * <p>Immutable.
 *
 * @param noseReach {@code nose_reach}: from the origin to the tip of the nose
 * @param chestReach {@code chest_reach}: from the origin to the front of the trunk
 * @param hipReach {@code hip_reach}: from the origin to the back of the trunk
 * @param tailReach {@code tail_reach}: from the origin to the tip of the tail
 * @param halfWidth {@code half_width}: half the width of the torso and the legs
 * @param front the first box of {@code trunk}
 * @param rear the second box of {@code trunk}
 */
public record BodySpine(
        double noseReach,
        double chestReach,
        double hipReach,
        double tailReach,
        double halfWidth,
        TrunkBox front,
        TrunkBox rear) {
    /** The boxes of a trunk: the front one, then the rear one. */
    private static final int TRUNK_BOXES = 2;

    /** The keys of the {@code spine} object, for {@link SpeciesData#NESTED_CODECS}. */
    static final MapCodec<BodySpine> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Codec.DOUBLE
                                            .fieldOf("nose_reach")
                                            .forGetter(BodySpine::noseReach),
                                    Codec.DOUBLE
                                            .fieldOf("chest_reach")
                                            .forGetter(BodySpine::chestReach),
                                    Codec.DOUBLE
                                            .fieldOf("hip_reach")
                                            .forGetter(BodySpine::hipReach),
                                    Codec.DOUBLE
                                            .fieldOf("tail_reach")
                                            .forGetter(BodySpine::tailReach),
                                    Codec.DOUBLE
                                            .fieldOf("half_width")
                                            .forGetter(BodySpine::halfWidth),
                                    TrunkBox.CODEC
                                            .listOf(TRUNK_BOXES, TRUNK_BOXES)
                                            .fieldOf("trunk")
                                            .forGetter(BodySpine::trunk))
                            .apply(instance, BodySpine::fromFile));

    /** The {@code spine} object. */
    public static final Codec<BodySpine> CODEC = MAP_CODEC.codec();

    /** Checks both boxes. */
    public BodySpine {
        Objects.requireNonNull(front, "front");
        Objects.requireNonNull(rear, "rear");
    }

    private static BodySpine fromFile(
            double noseReach,
            double chestReach,
            double hipReach,
            double tailReach,
            double halfWidth,
            List<TrunkBox> trunk) {
        return new BodySpine(
                noseReach,
                chestReach,
                hipReach,
                tailReach,
                halfWidth,
                trunk.getFirst(),
                trunk.getLast());
    }

    /**
     * Returns the spine of a species whose file has none. Both trunk boxes are one square of the
     * box width round the origin, from the feet to the top of the box, and every reach is 0.
     *
     * @param width the width of the adult's box, in blocks
     * @param height the height of the adult's box, in blocks
     */
    public static BodySpine ofBox(double width, double height) {
        TrunkBox trunk = new TrunkBox(0, width, 0, height);
        return new BodySpine(0, 0, 0, 0, width / 2, trunk, trunk);
    }

    /** Returns both trunk boxes, the front one first, as the file lists them. */
    List<TrunkBox> trunk() {
        return List.of(front, rear);
    }

    /** Returns the width that the trunk needs for a full turn round the origin, in blocks. */
    public double clearWidth() {
        return 2 * Math.max(front.farthestEdge(), rear.farthestEdge());
    }

    /** Returns the length of the trunk from the chest to the hip, in blocks. */
    public double trunkLength() {
        return chestReach + hipReach;
    }

    /**
     * Returns the distance between two origins at which the chest of this animal is just behind the
     * tail tip of the animal ahead, in blocks. Both animals are adults of their base height.
     *
     * @param ahead the spine of the animal ahead
     */
    public double chestRulePitch(BodySpine ahead) {
        return ahead.tailReach + chestReach;
    }

    /**
     * One box of the trunk: a square seen from above, so it stays a square when the body turns.
     *
     * @param ahead {@code ahead}: from the origin to the centre of the box along the heading;
     *     negative behind the origin
     * @param side {@code side}: the side of the square
     * @param bottom {@code bottom}: the bottom of the box, up from the feet
     * @param top {@code top}: the top of the box, up from the feet
     */
    public record TrunkBox(double ahead, double side, double bottom, double top) {
        /** The keys of one {@code trunk} entry, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<TrunkBox> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Codec.DOUBLE.fieldOf("ahead").forGetter(TrunkBox::ahead),
                                        Codec.DOUBLE.fieldOf("side").forGetter(TrunkBox::side),
                                        Codec.DOUBLE.fieldOf("bottom").forGetter(TrunkBox::bottom),
                                        Codec.DOUBLE.fieldOf("top").forGetter(TrunkBox::top))
                                .apply(instance, TrunkBox::new));

        /** One entry of the {@code trunk} list. */
        public static final Codec<TrunkBox> CODEC = MAP_CODEC.codec();

        /** Returns the distance from the origin to the edge of the box that is farthest from it. */
        private double farthestEdge() {
            return Math.abs(ahead) + side / 2;
        }
    }
}
