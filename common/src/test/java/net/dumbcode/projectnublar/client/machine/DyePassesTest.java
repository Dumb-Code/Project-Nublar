package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

/** One pass of the whole model for a machine of one colour, and one more for each other colour. */
class DyePassesTest {
    /** The Base, the Lid and the Arm Base of an Incubator. */
    private static final int INCUBATOR = 0b01101;

    private static final MachineDye BLUE = new MachineDye(DyeColor.BLUE, null);

    private final DyePasses passes = new DyePasses();

    private void assertPass(int pass, DyeColor colour, int parts) {
        assertEquals(colour, passes.colour(pass));
        assertEquals(parts, passes.parts(pass));
    }

    @Test
    void aMachineOfOneColourHasOnePassOfTheWholeModel() {
        passes.select(BLUE, INCUBATOR);
        assertEquals(1, passes.count());
        assertPass(0, DyeColor.BLUE, DyePasses.WHOLE_MODEL);
        // The Nest between the painted parts has no say.
        passes.select(BLUE.withBody(1, DyeColor.RED), INCUBATOR);
        assertEquals(1, passes.count());
        assertPass(0, DyeColor.BLUE, DyePasses.WHOLE_MODEL);
    }

    @Test
    void aMachineWithoutDyeHasNoPass() {
        passes.select(BLUE, INCUBATOR);
        passes.select(MachineDye.NONE, INCUBATOR);
        assertEquals(0, passes.count());
        // A test machine takes no dye.
        passes.select(BLUE, 0);
        assertEquals(0, passes.count());
    }

    @Test
    void eachOtherColourHasOnePassOfItsParts() {
        passes.select(BLUE.withBody(3, DyeColor.RED), INCUBATOR);
        assertEquals(2, passes.count());
        assertPass(0, DyeColor.BLUE, 0b00101);
        assertPass(1, DyeColor.RED, 0b01000);

        passes.select(BLUE.withBody(2, null).withBody(3, DyeColor.BLUE), INCUBATOR);
        assertEquals(1, passes.count());
        assertPass(0, DyeColor.BLUE, 0b01001);

        var five = BLUE;
        for (int part = 0; part < 5; part++) {
            five = five.withBody(part, DyeColor.byId(part));
        }
        passes.select(five, 0b11111);
        assertEquals(5, passes.count());
        assertPass(4, DyeColor.byId(4), 0b10000);
    }

    @Test
    void aPartThatIsNotPlacedGivesNoPass() {
        passes.select(BLUE.withBody(3, DyeColor.RED), 0b00101);
        assertEquals(1, passes.count());
        assertPass(0, DyeColor.BLUE, DyePasses.WHOLE_MODEL);
    }
}
