package net.dumbcode.projectnublar.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import org.junit.jupiter.api.Test;

class AdvancedGeneratorPartsTest {
    @Test
    void theNineSetsOfPartsAreTheOnlyOnesThatCanBeBuilt() {
        assertEquals(5, AdvancedGeneratorParts.COUNT);
        assertEquals(31, AdvancedGeneratorParts.FULL_MASK);
        assertEquals(0, AdvancedGeneratorParts.requiresMask(0));
        assertEquals(1, AdvancedGeneratorParts.requiresMask(1));
        for (int part = 2; part < 5; part++) {
            assertEquals(3, AdvancedGeneratorParts.requiresMask(part));
        }

        Set<Integer> built = new HashSet<>();
        // Adding a bit always increases the mask. Visit each reachable set once.
        for (int mask = 0; mask < 32; mask++) {
            if (mask != 0 && !built.contains(mask)) {
                continue;
            }
            for (int part = 0; part < 5; part++) {
                if (MachineAssembly.canPlace(
                        mask, part, AdvancedGeneratorParts.requiresMask(part))) {
                    built.add(mask | (1 << part));
                }
            }
        }
        assertEquals(Set.of(1, 3, 7, 11, 15, 19, 23, 27, 31), built);
    }
}
