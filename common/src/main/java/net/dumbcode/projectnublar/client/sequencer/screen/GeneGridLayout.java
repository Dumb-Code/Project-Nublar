package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.registry.GeneInit;
import org.jetbrains.annotations.Nullable;

/** The five four-row bands of drawEA. Registry order is fixed even for a locked or absent gene. */
final class GeneGridLayout {
    static final int COLUMNS = 4;
    static final int BAND = 4 * COLUMNS;
    static final List<Bar> BARS = bars();

    private GeneGridLayout() {
        throw new AssertionError("No instances");
    }

    private static List<Bar> bars() {
        List<Bar> bars = new ArrayList<>();
        for (GeneGroup group : GeneGroup.values()) {
            int end = bars.size() + BAND;
            for (Genes.Gene gene : GeneInit.getList()) {
                if (gene.group() == group) {
                    bars.add(new Bar(bars.size(), group, gene, null));
                }
            }
            if (group == GeneGroup.LOOK) {
                for (LookChoice look : LookChoice.values()) {
                    bars.add(new Bar(bars.size(), group, null, look));
                }
            }
            if (bars.size() > end) {
                throw new IllegalStateException("Too many bars in " + group);
            }
            while (bars.size() < end) {
                bars.add(new Bar(bars.size(), group, null, null));
            }
        }
        return List.copyOf(bars);
    }

    /** An empty place has neither a registry gene nor a look choice. */
    record Bar(int index, GeneGroup group, Genes.@Nullable Gene gene, @Nullable LookChoice look) {
        int x() {
            return 12 + index % COLUMNS * 21;
        }

        int y() {
            return 40 + index / COLUMNS * 6;
        }

        int colour() {
            return switch (group) {
                case CORE -> 0xFF5FA8F3;
                case NEEDS -> 0xFF4FD1C5;
                case BEHAVIOUR -> 0xFFF0B43C;
                case BREEDING_SURVIVAL -> 0xFFFF8FB8;
                case LOOK -> 0xFF8BE36E;
            };
        }
    }
}
