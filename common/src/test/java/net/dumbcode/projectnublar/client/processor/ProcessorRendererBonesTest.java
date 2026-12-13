package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ProcessorRendererBonesTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachTankTierShowsItsTanks() {
        assertEquals(
                Set.of("iron_tanks", "gold_tanks", "diamond_tanks"),
                ProcessorRenderer.hiddenTankBones(0));
        assertEquals(Set.of("gold_tanks", "diamond_tanks"), ProcessorRenderer.hiddenTankBones(1));
        assertEquals(Set.of("diamond_tanks"), ProcessorRenderer.hiddenTankBones(2));
        assertEquals(Set.of(), ProcessorRenderer.hiddenTankBones(3));
    }

    @Test
    void aNetheriteTankShowsTheDiamondTanks() {
        assertEquals(Set.of(), ProcessorRenderer.hiddenTankBones(4));
    }
}
