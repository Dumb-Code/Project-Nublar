package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.util.StringRepresentable;

/**
 * What the leaves of a tree are for the body of a species: the {@code movement.leaves} object of a
 * species file. Immutable.
 *
 * @param mode {@code mode}: what the animal does at a leaf; {@link Mode#PASS} when the key is
 *     absent
 * @param breakFromGrowth {@code break_from_growth}: the growth, 0 to 1, from which an animal with
 *     {@link Mode#BREAK} breaks leaves; a smaller one passes them. 0 when the key is absent, so
 *     every age breaks them. The other modes do not read it
 */
public record LeafRule(Mode mode, double breakFromGrowth) {
    /** A file with no {@code leaves}: leaves never stop the animal, and they stay. */
    public static final LeafRule DEFAULT = new LeafRule(Mode.PASS, 0);

    /** The keys of the {@code leaves} object, for {@link SpeciesData#NESTED_CODECS}. */
    static final MapCodec<LeafRule> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Mode.CODEC
                                            .optionalFieldOf("mode", DEFAULT.mode)
                                            .forGetter(LeafRule::mode),
                                    Codec.DOUBLE
                                            .optionalFieldOf(
                                                    "break_from_growth", DEFAULT.breakFromGrowth)
                                            .forGetter(LeafRule::breakFromGrowth))
                            .apply(instance, LeafRule::new));

    /** The {@code leaves} object. */
    public static final Codec<LeafRule> CODEC = MAP_CODEC.codec();

    /** Checks the mode. */
    public LeafRule {
        Objects.requireNonNull(mode, "mode");
    }

    /** What an animal does at a leaf block. */
    public enum Mode implements StringRepresentable {
        /** It goes through the leaves, and they stay. */
        PASS("pass"),
        /**
         * It goes through the leaves, and from its {@link LeafRule#breakFromGrowth} on it breaks
         * those that its body touches while it runs or charges.
         */
        BREAK("break"),
        /** Leaves stop it, as any other block does. */
        SOLID("solid");

        /** The species file form: the lower-case name. */
        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}
