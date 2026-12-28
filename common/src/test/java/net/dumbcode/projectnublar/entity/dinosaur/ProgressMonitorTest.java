package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ProgressMonitorTest {

    @Test
    void theWindowFollowsTheOwnPaceOfTheAnimal() {
        assertEquals(40, ProgressMonitor.windowTicks(0.25D));
        assertEquals(40, ProgressMonitor.windowTicks(0.252111D), "Gallimimus");
        assertEquals(51, ProgressMonitor.windowTicks(0.223473D), "Tyrannosaurus");
        assertEquals(79, ProgressMonitor.windowTicks(0.178269D), "Triceratops");
        assertEquals(
                120,
                ProgressMonitor.windowTicks(0.133064D),
                "a Brachiosaurus hatchling: 142 without the limit");
        assertEquals(120, ProgressMonitor.windowTicks(0D), "an animal that cannot move");
    }
}
