package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The generator's hover box (F1.11 Task 6): the state line as a function of the switch, the trip
 * and the burn ("Off" wins over "Overload", and "Overload" wins over "Burning" and "Idle"), and the
 * fuel line's time left as minutes and whole seconds.
 */
class GeneratorHoverLinesTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void offWinsOverEveryOtherState() {
        assertEquals(GeneratorBlockEntity.OFF_KEY, GeneratorBlockEntity.stateKey(true, true, true));
        assertEquals(
                GeneratorBlockEntity.OFF_KEY, GeneratorBlockEntity.stateKey(true, true, false));
        assertEquals(
                GeneratorBlockEntity.OFF_KEY, GeneratorBlockEntity.stateKey(true, false, true));
        assertEquals(
                GeneratorBlockEntity.OFF_KEY, GeneratorBlockEntity.stateKey(true, false, false));
    }

    @Test
    void overloadWinsOverBurningAndIdle() {
        assertEquals(
                GeneratorBlockEntity.OVERLOAD_KEY,
                GeneratorBlockEntity.stateKey(false, true, true));
        assertEquals(
                GeneratorBlockEntity.OVERLOAD_KEY,
                GeneratorBlockEntity.stateKey(false, true, false));
    }

    @Test
    void anUntrippedGeneratorThatIsOnBurnsOrIdles() {
        assertEquals(
                GeneratorBlockEntity.BURNING_KEY,
                GeneratorBlockEntity.stateKey(false, false, true));
        assertEquals(
                MachineBlockEntity.IDLE_KEY, GeneratorBlockEntity.stateKey(false, false, false));
    }

    @Test
    void oneCoalShowsOneMinuteTwenty() {
        assertEquals("1:20", GeneratorBlockEntity.fuelTimeText(1_600L));
    }

    @Test
    void noFuelShowsZero() {
        assertEquals("0:00", GeneratorBlockEntity.fuelTimeText(0L));
    }

    @Test
    void theTextRoundsDownToWholeSeconds() {
        assertEquals("10:00", GeneratorBlockEntity.fuelTimeText(12_010L));
        assertEquals("0:00", GeneratorBlockEntity.fuelTimeText(19L));
        assertEquals("0:09", GeneratorBlockEntity.fuelTimeText(199L));
    }

    @Test
    void anHourShowsSixtyMinutes() {
        assertEquals("60:00", GeneratorBlockEntity.fuelTimeText(72_000L));
    }
}
