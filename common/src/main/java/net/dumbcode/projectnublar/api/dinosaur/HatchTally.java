package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The pure core of the {@link HatchLedger}: for each drive id, the hatches and failed eggs that
 * wait for the drive (D577, decision 17). A hatch or a failed egg counts for the drive that its
 * genome names ({@link DinoData#sourceDrive()}), under the genome's base species; a hatch also
 * counts under the look variant that the animal draws ({@link Phenotype#modelVariant()}, D811). A
 * genome that names no drive, or no base species, counts nowhere (decision 18).
 *
 * <p>The counts that wait for one drive are a {@link DriveData} that holds only egg counts, so the
 * save reuses the drive's codec, with its handling of a species that is gone. Not thread-safe: the
 * ledger uses it on the server thread only.
 */
public final class HatchTally {
    /** The saved form: each drive id, as text, to the egg counts that wait for it. */
    public static final Codec<HatchTally> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, DriveData.CODEC)
                    .xmap(HatchTally::new, tally -> tally.waiting);

    /** Drive id to the egg counts that wait for it; a drive with nothing waiting has no entry. */
    private final Map<UUID, DriveData> waiting;

    /** Makes a tally with nothing waiting. */
    public HatchTally() {
        this(Map.of());
    }

    private HatchTally(Map<UUID, DriveData> saved) {
        this.waiting = new LinkedHashMap<>(saved);
    }

    /**
     * Records one hatch of {@code genome} for the drive that it names.
     *
     * @param genome the genome of the animal that hatched
     * @return true when the hatch waits for a drive; false for a genome that names no drive or no
     *     base species
     */
    public boolean recordHatch(DinoData genome) {
        UUID drive = driveOf(genome);
        if (drive == null) {
            return false;
        }
        String look = genome.lookChoices().phenotype().modelVariant();
        waiting.put(drive, waitingFor(drive).withHatch(genome.getBaseDino(), look));
        return true;
    }

    /**
     * Records one failed egg of {@code genome} for the drive that it names. A failed egg counts as
     * a clone, as a hatch does (D304), but under no look variant.
     *
     * @param genome the genome of the egg that failed
     * @return true when the failed egg waits for a drive; false for a genome that names no drive or
     *     no base species
     */
    public boolean recordFailedEgg(DinoData genome) {
        UUID drive = driveOf(genome);
        if (drive == null) {
            return false;
        }
        waiting.put(drive, waitingFor(drive).withFailedEgg(genome.getBaseDino()));
        return true;
    }

    /**
     * Returns {@code drive} with the egg counts that wait for it added, and forgets them. A drive
     * with no id, or with nothing waiting, is returned as it is: the same object. The machine tick
     * can call it: when nothing waits, it makes no object.
     *
     * @param drive the drive's data
     * @return the drive with its waiting counts, or {@code drive} itself when none waited
     * @throws ArithmeticException if a count of the drive would pass {@link Integer#MAX_VALUE}; the
     *     counts then keep waiting
     */
    public DriveData collect(DriveData drive) {
        UUID id = Objects.requireNonNull(drive, "drive").idOrNull();
        DriveData counts = id == null ? null : waiting.get(id);
        if (counts == null) {
            return drive;
        }
        DriveData collected = drive.withEggCountsOf(counts);
        // Only after the sum succeeded, so a failed sum loses no count.
        waiting.remove(id);
        return collected;
    }

    /** Returns how many drives have hatches or failed eggs waiting. */
    public int waitingDrives() {
        return waiting.size();
    }

    private DriveData waitingFor(UUID drive) {
        return waiting.getOrDefault(drive, DriveData.EMPTY);
    }

    /** Returns the drive that {@code genome} counts for, or null when it counts nowhere. */
    private static @Nullable UUID driveOf(DinoData genome) {
        EntityType<?> species = Objects.requireNonNull(genome, "genome").getBaseDino();
        return species == null ? null : genome.sourceDrive().orElse(null);
    }
}
