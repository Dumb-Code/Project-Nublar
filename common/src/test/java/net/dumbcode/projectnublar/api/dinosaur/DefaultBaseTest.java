package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.UUID;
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
 * threshold, else the first dinosaur by id at the threshold, else the first dinosaur by id. Edits
 * of another drive take that dinosaur too when the drive in the slot cannot make their base. A unit
 * test has no dinosaur of the mod, so the donkey and the horse stand in as the dinosaurs; the
 * donkey's id sorts first.
 */
class DefaultBaseTest {
    private static final EditGates GATES = EditGates.DEFAULTS;

    /** The drive that the edits were made on, and the one in the slot. */
    private static final UUID FIRST = new UUID(0L, 1L);

    private static final UUID SLOT = new UUID(0L, 2L);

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

    /**
     * The edits of another drive keep their dinosaur while the drive in the slot can make it. A
     * drive with none of its DNA, or too little of it, has its own dinosaur: the selected one, else
     * the first by id. The selection does not count while the base stays.
     */
    @Test
    void editsOfAnotherDriveTakeItsOwnDinosaurOnlyWithoutEnoughDnaOfTheirBase() {
        EntityType<?> horse = EntityTypes.HORSE;
        EntityType<?> donkey = EntityTypes.DONKEY;

        assertSame(horse, forEdits(horse, true, drive(donkey, 1.0, horse, 0.5), donkey), "at 50 %");
        assertSame(donkey, forEdits(horse, true, drive(donkey, 1.0, horse, 0.49), null), "at 49 %");
        assertSame(
                donkey,
                forEdits(horse, true, drive(donkey, 1.0, EntityTypes.PIG, 1.0), EntityTypes.PIG),
                "no DNA");
        assertSame(donkey, forEdits(EntityTypes.PIG, true, drive(donkey, 1.0, horse, 1.0), null));
        DriveData three = drive(donkey, 1.0, horse, 1.0);
        assertSame(donkey, forEdits(EntityTypes.CAMEL, true, three, null), "the first by id");
        assertSame(horse, forEdits(EntityTypes.CAMEL, true, three, horse), "the selected one");
    }

    /** When the other drive can make no dinosaur, the base stays, and Begin asks for its DNA. */
    @Test
    void editsOfAnotherDriveKeepTheirBaseWhenItCanMakeNoDinosaur() {
        EntityType<?> horse = EntityTypes.HORSE;
        DriveData weak = drive(EntityTypes.DONKEY, 0.49, EntityTypes.PIG, 1.0);

        assertSame(horse, forEdits(horse, true, weak, EntityTypes.DONKEY));
        assertSame(
                horse,
                forEdits(horse, true, drive(EntityTypes.PIG, 1.0, EntityTypes.CAT, 1.0), null));
    }

    /**
     * The own drive of the edits, old edits that name no drive and an empty slot change no base.
     */
    @Test
    void theBaseOfOtherEditsStaysWhateverTheDriveHolds() {
        EntityType<?> horse = EntityTypes.HORSE;
        EntityType<?> donkey = EntityTypes.DONKEY;
        DriveData other = drive(donkey, 1.0, EntityTypes.PIG, 1.0);

        assertSame(horse, forEdits(horse, false, other, donkey), "its own drive");
        DinoData old = DefaultBase.cleanGenome(horse);
        assertSame(horse, forEdits(old, other.withId(SLOT), donkey), "no source drive");
        assertSame(
                horse,
                forEdits(old.withSourceDrive(FIRST), DriveData.EMPTY, donkey),
                "an empty slot");
        assertSame(donkey, forEdits(new DinoData(), other.withId(SLOT), null), "no base at all");
    }

    /**
     * A request names the dinosaur that the Edit tab shows. While the drive's own dinosaur is the
     * base, each dinosaur that the drive can make passes, the second by id too. One that is not on
     * the drive or has too little DNA there, and an animal that is no dinosaur, are refused.
     */
    @Test
    void aRequestForADinosaurThatTheDriveCannotMakeIsRefused() {
        EntityType<?> horse = EntityTypes.HORSE;
        EntityType<?> donkey = EntityTypes.DONKEY;
        DinoData edits = edits(EntityTypes.CAMEL, true);
        DriveData both = drive(donkey, 1.0, horse, 1.0);

        assertSame(EditVerdict.OK, checkShown(edits, both, donkey));
        assertSame(EditVerdict.OK, checkShown(edits, both, horse));
        assertSame(
                EditVerdict.BASE_BELOW_CLONE_THRESHOLD,
                checkShown(edits, both, EntityTypes.CAMEL),
                "the dinosaur of the stored edits is not on the drive");
        assertSame(
                EditVerdict.BASE_BELOW_CLONE_THRESHOLD,
                checkShown(edits, drive(donkey, 1.0, horse, 0.49), horse));
        assertSame(
                EditVerdict.BASE_NOT_DINOSAUR,
                checkShown(edits, drive(donkey, 1.0, EntityTypes.PIG, 1.0), EntityTypes.PIG));
    }

    /**
     * Where the stored edits give the base, a request passes for that dinosaur alone: on their own
     * drive, and on another drive that can make their base or can make no dinosaur.
     */
    @Test
    void aRequestForAnotherDinosaurThanTheStoredOneIsRefused() {
        EntityType<?> horse = EntityTypes.HORSE;
        EntityType<?> donkey = EntityTypes.DONKEY;
        DriveData both = drive(donkey, 1.0, horse, 1.0);

        DriveData makesNone = drive(donkey, 0.4, horse, 0.4);

        assertSame(EditVerdict.OK, checkShown(edits(horse, false), both, horse), "own drive");
        assertSame(EditVerdict.OK, checkShown(edits(horse, true), both, horse), "another drive");
        assertSame(EditVerdict.OK, checkShown(edits(horse, true), makesNone, horse), "no dinosaur");
        assertSame(
                EditVerdict.STALE_VIEW, checkShown(edits(horse, false), both, donkey), "own drive");
        assertSame(
                EditVerdict.STALE_VIEW,
                checkShown(edits(horse, true), both, donkey),
                "another drive");
        assertSame(
                EditVerdict.STALE_VIEW,
                checkShown(edits(horse, true), makesNone, donkey),
                "a drive that makes none");
        assertSame(
                EditVerdict.BASE_NOT_DINOSAUR,
                checkShown(edits(horse, false), both, EntityTypes.PIG),
                "no dinosaur at all");
    }

    private static EditVerdict checkShown(DinoData edits, DriveData drive, EntityType<?> shown) {
        return DefaultBase.checkShown(
                edits, drive.withId(SLOT), DefaultBaseTest::isDinosaur, GATES, shown);
    }

    /** Edits of the first drive, or of the drive in the slot, on a drive with an id. */
    private static @Nullable EntityType<?> forEdits(
            EntityType<?> base,
            boolean ofAnotherDrive,
            DriveData drive,
            @Nullable EntityType<?> selected) {
        return forEdits(edits(base, ofAnotherDrive), drive.withId(SLOT), selected);
    }

    private static DinoData edits(EntityType<?> base, boolean ofAnotherDrive) {
        return DefaultBase.cleanGenome(base).withSourceDrive(ofAnotherDrive ? FIRST : SLOT);
    }

    private static @Nullable EntityType<?> forEdits(
            DinoData edits, DriveData drive, @Nullable EntityType<?> selected) {
        return DefaultBase.forEdits(edits, drive, DefaultBaseTest::isDinosaur, GATES, selected);
    }

    private static DefaultBase.Missing missing(@Nullable DriveData drive) {
        return DefaultBase.missing(drive, DefaultBaseTest::isDinosaur, GATES);
    }

    private static @Nullable EntityType<?> base(DriveData drive, @Nullable EntityType<?> selected) {
        return DefaultBase.of(drive, DefaultBaseTest::isDinosaur, GATES, selected);
    }

    /** The camel is a dinosaur of the first drive only. */
    private static boolean isDinosaur(EntityType<?> type) {
        return type == EntityTypes.HORSE || type == EntityTypes.DONKEY || type == EntityTypes.CAMEL;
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
