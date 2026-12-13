package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The world's ledger of the hatches and failed eggs that wait for their drive (D577, decisions 16
 * and 17): a hatch happens far from the drive, so it waits here until the drive is in a Sequencer
 * again, and the Sequencer then writes the counts onto the drive ({@link #collect}). So the clone
 * count rises the next time the drive is in a Sequencer. The copies of a drive have one id: the
 * first copy that is in a Sequencer collects the counts that wait, and the other copies keep the
 * counts that they had.
 *
 * <p>One ledger for the whole world, in the server's own saved data (the store of 26.2 for data of
 * the whole world, beside the weather and the game rules), not in one dimension. The counts are
 * kept by {@link HatchTally}. It has no data fixer: both loaders read a saved data file with no
 * fixer type as it is. Game-thread only: call every method on the server thread.
 */
public final class HatchLedger extends SavedData {
    /** The saved data type; package-private for the save test. */
    static final SavedDataType<HatchLedger> TYPE =
            new SavedDataType<>(
                    Constants.modLoc("hatch_ledger"),
                    HatchLedger::new,
                    HatchTally.CODEC.xmap(HatchLedger::new, ledger -> ledger.tally),
                    null);

    private final HatchTally tally;

    private HatchLedger() {
        this(new HatchTally());
    }

    /** Makes a ledger that keeps {@code tally}: the save's read; package-private for the tests. */
    HatchLedger(HatchTally tally) {
        this.tally = tally;
    }

    /**
     * Returns the world's ledger, made on the first call.
     *
     * @param level any level of the server
     * @return the server's one ledger
     */
    public static HatchLedger of(ServerLevel level) {
        return level.getServer().getDataStorage().computeIfAbsent(TYPE);
    }

    /**
     * Records the hatch of an animal for the drive that its genome names; a genome that names no
     * drive records nothing. {@code IncubatedEggItem} calls it for each animal that it hatches, and
     * F1.9's hatch keeps the call.
     *
     * @param level the level where the animal hatched
     * @param genome the genome of the animal
     */
    public static void recordHatch(ServerLevel level, DinoData genome) {
        Objects.requireNonNull(genome, "genome");
        HatchLedger ledger = of(level);
        if (ledger.tally.recordHatch(genome)) {
            ledger.setDirty();
        }
    }

    /**
     * Records a failed egg for the drive that its genome names; a genome that names no drive
     * records nothing. F1.9 calls it when an egg fails, which counts as a clone (D304).
     *
     * @param level the level where the egg failed
     * @param genome the genome of the egg
     */
    public static void recordFailedEgg(ServerLevel level, DinoData genome) {
        Objects.requireNonNull(genome, "genome");
        HatchLedger ledger = of(level);
        if (ledger.tally.recordFailedEgg(genome)) {
            ledger.setDirty();
        }
    }

    /**
     * Returns {@code drive} with the hatches and failed eggs that wait for it added, and removes
     * them from the ledger ({@link HatchTally#collect}); the ledger is then marked for the next
     * save. A drive with nothing waiting is returned as it is: the same object, and the ledger does
     * not change.
     *
     * @param drive the data of the drive in a Sequencer
     * @return the drive with its waiting counts, or {@code drive} itself
     * @throws ArithmeticException if a count of the drive would pass {@link Integer#MAX_VALUE}; the
     *     ledger then does not change
     */
    public DriveData collect(DriveData drive) {
        DriveData collected = tally.collect(drive);
        if (collected != drive) {
            setDirty();
        }
        return collected;
    }

    /** Returns how many drives have hatches or failed eggs waiting. */
    public int waitingDrives() {
        return tally.waitingDrives();
    }
}
