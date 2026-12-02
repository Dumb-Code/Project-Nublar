package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The state line of a machine's hover box: "Add the &lt;part&gt; first" on an unfinished machine,
 * else the top issue's words when the issue mask is not 0, else "Working NN %" while a task runs,
 * else "Idle".
 */
class MachineHoverLinesTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void anUnfinishedMachineNamesItsMissingPart() {
        int noInput = 1 << MachineIssue.NO_INPUT.bit();
        assertEquals(MachineBlock.PART_FIRST_KEY,
                MachineBlockEntity.stateKey(false, noInput, false),
                "the missing part wins over No input");
        assertEquals(MachineBlock.PART_FIRST_KEY, MachineBlockEntity.stateKey(false, 0, false));
    }

    @Test
    void aFaultWinsOverWorking() {
        int noPower = 1 << MachineIssue.NO_POWER.bit();
        assertEquals(MachineIssue.NO_POWER.translationKey(),
                MachineBlockEntity.stateKey(true, noPower, true));
        int outputFullAndNoInput = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL,
                MachineIssue.NO_INPUT);
        assertEquals(MachineIssue.NO_INPUT.translationKey(),
                MachineBlockEntity.stateKey(true, outputFullAndNoInput, false),
                "the top issue in the fault order shows");
    }

    @Test
    void runningIsWorking() {
        assertEquals(MachineBlockEntity.WORKING_KEY, MachineBlockEntity.stateKey(true, 0, true));
        assertEquals("gui.projectnublar.machine.working", MachineBlockEntity.WORKING_KEY,
                "the hover box shares the machine screen's key");
    }

    @Test
    void nothingIsIdle() {
        assertEquals(MachineBlockEntity.IDLE_KEY, MachineBlockEntity.stateKey(true, 0, false));
        assertEquals(MachineBlockEntity.IDLE_KEY, MachineBlockEntity.stateKey(true, 1 << 7, false),
                "a bit that names no issue is no fault");
    }
}
