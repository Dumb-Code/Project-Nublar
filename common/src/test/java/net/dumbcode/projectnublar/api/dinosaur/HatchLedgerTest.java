package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link HatchLedger}: it marks itself for the next save on each change and on no other call, and
 * its save loads back with the same waiting counts (D577, decision 17).
 */
class HatchLedgerTest {
    private static final UUID FIRST_DRIVE = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID SECOND_DRIVE =
            UUID.fromString("00000000-0000-0000-0000-0000000000c2");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A ledger, as a load makes it, with one cow hatch that waits for {@link #FIRST_DRIVE}. */
    private static HatchLedger ledgerWithACowHatch() {
        HatchTally tally = new HatchTally();
        tally.recordHatch(HatchTallyTest.genome(EntityTypes.COW, FIRST_DRIVE));
        return new HatchLedger(tally);
    }

    @Test
    void aCollectWithNothingToTakeLeavesTheLedgerClean() {
        HatchLedger ledger = ledgerWithACowHatch();

        ledger.collect(DriveData.EMPTY.withId(SECOND_DRIVE));
        ledger.collect(DriveData.EMPTY);

        assertFalse(ledger.isDirty(), "the ledger is marked for saving");
        assertEquals(1, ledger.waitingDrives());
    }

    @Test
    void aCollectThatTakesCountsMarksTheLedgerDirty() {
        HatchLedger ledger = ledgerWithACowHatch();

        DriveData collected = ledger.collect(DriveData.EMPTY.withId(FIRST_DRIVE));

        assertEquals(1, collected.hatched(EntityTypes.COW));
        assertTrue(ledger.isDirty(), "the ledger is not marked for saving");
        assertEquals(0, ledger.waitingDrives());
    }

    @Test
    void aCollectThatOverflowsLeavesTheLedgerAsItWas() {
        HatchLedger ledger = ledgerWithACowHatch();
        DriveData full = HatchTallyTest.atTheHatchLimit(FIRST_DRIVE);

        assertThrows(ArithmeticException.class, () -> ledger.collect(full));

        assertEquals(1, ledger.waitingDrives(), "the hatch still waits for its drive");
        assertFalse(ledger.isDirty(), "the ledger is marked for saving");
    }

    @Test
    void theLedgerRoundTripsInItsSave() {
        HatchLedger ledger = ledgerWithACowHatch();
        Codec<HatchLedger> codec = HatchLedger.TYPE.codec();

        Tag saved = codec.encodeStart(NbtOps.INSTANCE, ledger).getOrThrow();
        HatchLedger loaded = codec.parse(NbtOps.INSTANCE, saved).getOrThrow();

        assertFalse(loaded.isDirty(), "a loaded ledger is marked for saving");
        assertEquals(1, loaded.waitingDrives());
        DriveData drive = DriveData.EMPTY.withId(FIRST_DRIVE);
        assertEquals(ledger.collect(drive), loaded.collect(drive));
    }
}
