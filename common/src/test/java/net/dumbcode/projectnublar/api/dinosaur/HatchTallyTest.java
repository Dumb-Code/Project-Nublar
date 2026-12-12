package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link HatchTally}: the hatches and failed eggs that wait for their drive, and how a drive takes
 * them (D577, decision 17).
 */
class HatchTallyTest {
    private static final UUID FIRST_DRIVE = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID SECOND_DRIVE =
            UUID.fromString("00000000-0000-0000-0000-0000000000a2");

    /** A look variant of a species (D811), as a species file's {@code look.variants} names it. */
    private static final String SORNA = "sorna";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A genome of {@code species} whose last checked edit was against {@code drive}. */
    static DinoData genome(EntityType<?> species, UUID drive) {
        DinoData genome = new DinoData();
        genome.setBaseDino(species);
        return genome.withSourceDrive(drive);
    }

    /** A genome as {@link #genome(EntityType, UUID)} makes it, whose animal draws {@code look}. */
    private static DinoData genome(EntityType<?> species, UUID drive, String look) {
        Phenotype phenotype = new Phenotype(Optional.of(look), Optional.empty(), Optional.empty());
        LookChoices choices =
                new LookChoices(phenotype, Optional.empty(), Optional.empty(), List.of());
        return genome(species, drive).withLookChoices(choices);
    }

    /**
     * A drive named {@code id} whose cow hatch count is the largest int: the save of a drive with
     * one cow hatch, with that count raised to {@link Integer#MAX_VALUE}.
     */
    static DriveData atTheHatchLimit(UUID id) {
        DriveData oneHatch = DriveData.EMPTY.withHatch(EntityTypes.COW).withId(id);
        CompoundTag tag =
                (CompoundTag) DriveData.CODEC.encodeStart(NbtOps.INSTANCE, oneHatch).getOrThrow();
        tag.getListOrEmpty("species").getCompoundOrEmpty(0).putInt("hatched", Integer.MAX_VALUE);
        DriveData full = DriveData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(Integer.MAX_VALUE, full.hatched(EntityTypes.COW), "the drive's cow hatches");
        return full;
    }

    @Test
    void aRecordedHatchWaitsForItsDrive() {
        HatchTally tally = new HatchTally();

        assertTrue(tally.recordHatch(genome(EntityTypes.COW, FIRST_DRIVE)));

        assertEquals(1, tally.waitingDrives());
        DriveData other = DriveData.EMPTY.withId(SECOND_DRIVE);
        assertSame(other, tally.collect(other), "another drive takes nothing");
        assertEquals(1, tally.waitingDrives(), "the hatch still waits for its own drive");
        DriveData own = tally.collect(DriveData.EMPTY.withId(FIRST_DRIVE));
        assertEquals(1, own.hatched(EntityTypes.COW));
        assertEquals(1, own.hatched(EntityTypes.COW, VariantLayer.OWN_SET));
    }

    @Test
    void collectAddsTheWaitingCountsAndClearsThem() {
        HatchTally tally = new HatchTally();
        tally.recordHatch(genome(EntityTypes.COW, FIRST_DRIVE));
        tally.recordHatch(genome(EntityTypes.COW, FIRST_DRIVE, SORNA));
        tally.recordFailedEgg(genome(EntityTypes.COW, FIRST_DRIVE));
        tally.recordHatch(genome(EntityTypes.PIG, FIRST_DRIVE));
        DNAData cow = new DNAData();
        cow.setEntityType(EntityTypes.COW);
        cow.setDnaPercentage(0.5);
        DriveData drive =
                DriveData.EMPTY
                        .withSample(cow)
                        .withHatch(EntityTypes.COW)
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withId(FIRST_DRIVE);

        DriveData collected = tally.collect(drive);

        assertEquals(4, collected.hatched(EntityTypes.COW));
        assertEquals(2, collected.failed(EntityTypes.COW));
        assertEquals(6, collected.cloneCount(EntityTypes.COW));
        assertEquals(3, collected.hatched(EntityTypes.COW, VariantLayer.OWN_SET));
        assertEquals(1, collected.hatched(EntityTypes.COW, SORNA));
        assertEquals(1, collected.hatched(EntityTypes.PIG));
        assertEquals(drive.ids(), collected.ids());
        assertEquals(5_000, collected.percentHundredths(cow.getStorageName()));
        assertEquals(Optional.of(FIRST_DRIVE), collected.id());
        assertEquals(0, tally.waitingDrives());
        assertSame(collected, tally.collect(collected), "a second collect adds nothing");
    }

    @Test
    void aDriveWithNothingWaitingIsReturnedAsItIs() {
        HatchTally tally = new HatchTally();
        tally.recordHatch(genome(EntityTypes.COW, FIRST_DRIVE));
        DriveData named = DriveData.EMPTY.withHatch(EntityTypes.PIG).withId(SECOND_DRIVE);
        DriveData unnamed = DriveData.EMPTY.withHatch(EntityTypes.PIG);

        assertSame(named, tally.collect(named));
        assertSame(unnamed, tally.collect(unnamed), "a drive with no id takes nothing");
        assertEquals(1, tally.waitingDrives());
    }

    /**
     * A collect whose sum would pass the largest count fails, and the counts keep waiting: a copy
     * of the drive that can take them collects them later.
     */
    @Test
    void aCollectThatOverflowsKeepsTheWaitingCounts() {
        HatchTally tally = new HatchTally();
        tally.recordHatch(genome(EntityTypes.COW, FIRST_DRIVE));
        DriveData full = atTheHatchLimit(FIRST_DRIVE);

        assertThrows(ArithmeticException.class, () -> tally.collect(full));

        assertEquals(1, tally.waitingDrives(), "the hatch still waits for its drive");
        DriveData copy = tally.collect(DriveData.EMPTY.withId(FIRST_DRIVE));
        assertEquals(1, copy.hatched(EntityTypes.COW), "hatches on a copy that can take them");
        assertEquals(0, tally.waitingDrives());
    }

    /** Decision 18: a genome that no checked edit touched names no drive, and counts nowhere. */
    @Test
    void aGenomeWithNoDriveRecordsNothing() {
        HatchTally tally = new HatchTally();
        DinoData noDrive = new DinoData();
        noDrive.setBaseDino(EntityTypes.COW);
        DinoData noSpecies = new DinoData().withSourceDrive(FIRST_DRIVE);

        assertFalse(tally.recordHatch(noDrive));
        assertFalse(tally.recordFailedEgg(noDrive));
        assertFalse(tally.recordHatch(noSpecies), "a genome with no base species counts nowhere");
        assertEquals(0, tally.waitingDrives());
    }

    @Test
    void theTallyRoundTripsInItsSave() {
        HatchTally tally = new HatchTally();
        tally.recordHatch(genome(EntityTypes.COW, FIRST_DRIVE, SORNA));
        tally.recordFailedEgg(genome(EntityTypes.COW, FIRST_DRIVE));
        tally.recordHatch(genome(EntityTypes.PIG, SECOND_DRIVE));

        Tag saved = HatchTally.CODEC.encodeStart(NbtOps.INSTANCE, tally).getOrThrow();
        HatchTally loaded = HatchTally.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();

        assertEquals(2, loaded.waitingDrives());
        DriveData first = DriveData.EMPTY.withId(FIRST_DRIVE);
        DriveData second = DriveData.EMPTY.withId(SECOND_DRIVE);
        DriveData firstLoaded = loaded.collect(first);
        assertEquals(tally.collect(first), firstLoaded);
        assertEquals(tally.collect(second), loaded.collect(second));
        assertEquals(2, firstLoaded.cloneCount(EntityTypes.COW));
        assertEquals(1, firstLoaded.hatched(EntityTypes.COW, SORNA));
        assertEquals(0, loaded.waitingDrives());
    }
}
