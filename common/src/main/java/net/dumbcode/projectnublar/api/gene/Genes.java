package net.dumbcode.projectnublar.api.gene;

import com.mojang.serialization.Codec;
import net.dumbcode.projectnublar.ProjectNublar;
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

    public record Gene(String name, double requirement) {

        public Gene(String name) {
            this(name, 1);
        }

        public Component getTooltip(Double value) {

            return Component.literal(ProjectNublar.checkReplace(name())).append(Component.literal(": ")).append(Component.literal(String.valueOf(value.intValue())).withStyle(value > 0 ? ChatFormatting.GREEN : ChatFormatting.RED).append(Component.literal("%")));
        }

        public Component getTooltip() {
            return Component.literal(ProjectNublar.checkReplace(name()));
        }


        @Override
        public boolean equals(Object obj) {
            if (obj instanceof Gene gene) {
                return gene.name().equals(name());
            }
            return false;
        }
    }
}
