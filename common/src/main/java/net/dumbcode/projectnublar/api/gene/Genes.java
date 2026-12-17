package net.dumbcode.projectnublar.api.gene;

import com.mojang.serialization.Codec;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class Genes {
    public static Codec<Gene> CODEC = Codec.STRING.xmap(Genes::byName, Gene::name);

    public static Gene byName(String name) {
        for (Gene gene : GeneInit.getList()) {
            if (gene.name().equals(name)) {
                return gene;
            }
        }
        return null;
    }

    /**
     * A gene: its id, the part of the animal that it changes and the kind of value that it holds.
     * Two genes are equal when their names are equal. Immutable.
     *
     * @param name the gene id in the mod's namespace, such as {@code speed}; frozen once registered
     * @param group the part of the animal that the gene changes
     * @param kind the kind of value that the gene holds
     */
    public record Gene(String name, GeneGroup group, GeneKind kind) {
        private static final String NAME_KEY = "gene." + Constants.MODID + ".";
        private static final String STRENGTH = "strength";
        private static final String DEFENSE = "defense";

        /**
         * Checks that no component is null.
         *
         * @throws NullPointerException if a component is null
         */
        public Gene {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(kind, "kind");
        }

        /**
         * Returns true for the attack and defense genes, strength and defense: an edit of either
         * needs more DNA of the base dinosaur than other edits.
         */
        public boolean attackOrDefense() {
            return STRENGTH.equals(this.name) || DEFENSE.equals(this.name);
        }

        /**
         * Returns the gene's tooltip line, "Speed: 30%": the percent rounded to a whole number as
         * the Edit tab's effect panel rounds it ({@code Math.round}), green above 0, else red.
         *
         * @param value the gene's percent delta
         * @return the line
         */
        public Component getTooltip(double value) {
            long whole = Math.round(value);
            return Component.translatable(NAME_KEY + name())
                    .append(Component.literal(": "))
                    .append(Component.literal(String.valueOf(whole))
                            .withStyle(whole > 0 ? ChatFormatting.GREEN : ChatFormatting.RED)
                            .append(Component.literal("%")));
        }

        /** Returns the gene's short name, as the gene views show it. */
        public Component getTooltip() {
            return Component.translatable(NAME_KEY + name());
        }


        @Override
        public boolean equals(Object obj) {
            if (obj instanceof Gene gene) {
                return gene.name().equals(name());
            }
            return false;
        }

        /** Returns the hash code of the name, as {@link #equals} compares the names only. */
        @Override
        public int hashCode() {
            return this.name.hashCode();
        }
    }
}
