package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A machine renderer hides the bones of the parts that are not placed, and only those. */
class HiddenBonesTest {
    private static final List<MachinePart> PARTS = List.of(
            new MachinePart("base", "base", 0, Shapes.box(0, 0, 0, 1, 1, 1), true),
            new MachinePart("top", "top", 0b01, Shapes.box(0, 1, 0, 1, 2, 1), true));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void onlyUnplacedPartsAreHidden() {
        assertEquals(Set.of("top"), MachineRenderer.hiddenBones(PARTS, 0b01));
        assertEquals(Set.of(), MachineRenderer.hiddenBones(PARTS, 0b11));
    }

    /** The parts value of a block state may hold bits that this machine has no part for. */
    @Test
    void bitsOfPartsTheMachineDoesNotHaveAreIgnored() {
        assertEquals(Set.of("top"), MachineRenderer.hiddenBones(PARTS, 0b11101));
        assertEquals(Set.of("base", "top"), MachineRenderer.hiddenBones(PARTS, 0));
    }

    /** The set is the renderer's to fill further ({@code addHiddenBones}), so it can change. */
    @Test
    void theSetTakesMoreBones() {
        Set<String> hidden = MachineRenderer.hiddenBones(PARTS, 0b11);
        hidden.add("tank_iron");

        assertEquals(Set.of("tank_iron"), hidden);
    }
}
