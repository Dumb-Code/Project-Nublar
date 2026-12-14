package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The base dinosaur of a genome that has none, one rule for the Edit tab and the server (the lead's
 * bug of 2026-12-13): the dinosaur that the Sequence tab selects when it has DNA at the clone
 * threshold, else the first dinosaur by id at the threshold, else the first dinosaur by id. A unit
 * test has no dinosaur of the mod, so the donkey and the horse stand in as the dinosaurs; the
 * donkey's id sorts first.
 */
class DefaultBaseTest {
    private static final EditGates GATES = EditGates.DEFAULTS;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * The lead's state: two dinosaurs at 100 % and the second by id selected on the Sequence tab.
     * The selected one is the base, not the first by id.
     */
    @Test
    void theSelectedDinosaurAtTheThresholdIsTheBase() {
        DriveData drive = drive(EntityTypes.DONKEY, 1.0, EntityTypes.HORSE, 1.0);

        assertSame(EntityTypes.HORSE, base(drive, EntityTypes.HORSE));
        assertSame(EntityTypes.DONKEY, base(drive, EntityTypes.DONKEY));
    }

    /** A selected dinosaur below the threshold leaves the base to the rule by id. */
    @Test
    void aSelectedDinosaurBelowTheThresholdGivesTheFirstByIdAtTheThreshold() {
        DriveData drive = drive(EntityTypes.DONKEY, 0.4, EntityTypes.HORSE, 0.6);

        assertSame(EntityTypes.HORSE, base(drive, EntityTypes.DONKEY));
    }

    /**
     * A selected animal that is no dinosaur, such as a Turtle row of the Sequence tab, or a
     * dinosaur that is not on the drive, is never the base.
     */
    @Test
    void aSelectedAnimalOrAMissingDinosaurIsNeverTheBase() {
        DriveData drive = drive(EntityTypes.DONKEY, 1.0, EntityTypes.TURTLE, 1.0);

        assertSame(EntityTypes.DONKEY, base(drive, EntityTypes.TURTLE));
        assertSame(EntityTypes.DONKEY, base(drive, EntityTypes.HORSE));
    }

    /**
     * With no selection, as on the server, the base is the first dinosaur by id that has DNA at the
     * threshold: the Donkey at 40 % sorts first but needs DNA, so the Horse at 60 %.
     */
    @Test
    void withNoSelectionTheBaseIsTheFirstDinosaurByIdAtTheThreshold() {
        assertSame(
                EntityTypes.HORSE,
                base(drive(EntityTypes.DONKEY, 0.4, EntityTypes.HORSE, 0.6), null));
        assertSame(
                EntityTypes.DONKEY,
                base(drive(EntityTypes.HORSE, 0.6, EntityTypes.DONKEY, 0.6), null));
    }

    /**
     * With no dinosaur at the threshold, the base is the first dinosaur by id, which the Edit tab
     * shows with too little DNA; the pig beside it is never the base.
     */
    @Test
    void withNoDinosaurAtTheThresholdTheBaseIsTheFirstDinosaurById() {
        assertSame(
                EntityTypes.HORSE,
                base(drive(EntityTypes.HORSE, 0.3, EntityTypes.PIG, 1.0), EntityTypes.HORSE));
        assertSame(
                EntityTypes.DONKEY,
                base(drive(EntityTypes.HORSE, 0.3, EntityTypes.DONKEY, 0.3), EntityTypes.HORSE));
    }

    /**
     * A drive with no dinosaur DNA, only animals, or an empty drive, gives no base: never the pig.
     */
    @Test
    void aDriveWithNoDinosaurDnaHasNoBase() {
        assertNull(base(drive(EntityTypes.PIG, 1.0, EntityTypes.TURTLE, 1.0), EntityTypes.PIG));
        assertNull(base(DriveData.EMPTY, null));
    }

    /**
     * The server's dinosaur test takes no base and no animal, such as the Pig of an untouched save.
     */
    @Test
    void noBaseAndThePigAreNoDinosaurOnTheServer() {
        assertFalse(DefaultBase.isDinosaur(null));
        assertFalse(DefaultBase.isDinosaur(EntityTypes.PIG));
    }

    /**
     * Begin refuses a genome with no dinosaur base with no drive in the slot, with a drive that
     * holds no dinosaur DNA, and with a drive whose only dinosaur is below the clone threshold, so
     * synthesis never prints a Pig base.
     */
    @Test
    void synthesisMissesTheDriveADinosaurOrItsDna() {
        assertEquals(DefaultBase.Missing.DRIVE, missing(null));
        assertEquals(DefaultBase.Missing.DINOSAUR, missing(DriveData.EMPTY));
        assertEquals(
                DefaultBase.Missing.DINOSAUR,
                missing(drive(EntityTypes.PIG, 1.0, EntityTypes.TURTLE, 1.0)));
        assertEquals(
                DefaultBase.Missing.DNA,
                missing(drive(EntityTypes.HORSE, 0.3, EntityTypes.PIG, 1.0)));
    }

    /** A dinosaur at the clone threshold, beside one below it, gives Begin a base. */
    @Test
    void aDinosaurAtTheThresholdMissesNothing() {
        assertEquals(
                DefaultBase.Missing.NONE,
                missing(drive(EntityTypes.DONKEY, 0.3, EntityTypes.HORSE, 0.5)));
    }

    private static DefaultBase.Missing missing(@Nullable DriveData drive) {
        return DefaultBase.missing(drive, DefaultBaseTest::isDinosaur, GATES);
    }

    private static @Nullable EntityType<?> base(DriveData drive, @Nullable EntityType<?> selected) {
        return DefaultBase.of(drive, DefaultBaseTest::isDinosaur, GATES, selected);
    }

    private static boolean isDinosaur(EntityType<?> type) {
        return type == EntityTypes.HORSE || type == EntityTypes.DONKEY;
    }

    /** A drive with two animals at the given shares of their DNA, from 0 to 1. */
    private static DriveData drive(
            EntityType<?> first, double firstShare, EntityType<?> second, double secondShare) {
        return DriveData.EMPTY
                .withSample(dna(first, firstShare))
                .withSample(dna(second, secondShare));
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData dna = new DNAData();
        dna.setEntityType(type);
        dna.setDnaPercentage(fraction);
        return dna;
    }
}
