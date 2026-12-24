package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SequencerEditState}, the Sequencer's part of the Edit tab beside its genome (F1.5b final
 * fix 5): the count of other drive data in the slot, which raises the view version (D927), and
 * Begin's choice of the genome and the hidden colours of a run. {@code EditViewGameTests} and
 * {@code ApplyColourGameTests} test both on a real Sequencer. The horse stands in for a dinosaur.
 */
class SequencerEditStateTest {
    private static final HiddenColours HIDDEN =
            new HiddenColours(Map.of(VariantLayer.ownSet("belly"), 0x2E5A1C));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void onlyOtherDriveDataInTheSlotRaiseTheCount() {
        SequencerEditState state = new SequencerEditState();
        DriveData first = DriveData.EMPTY.withId(new UUID(0L, 1L));
        DriveData second = DriveData.EMPTY.withId(new UUID(0L, 2L));

        state.ownDrive(first);
        state.seeDrive(first);
        assertEquals(0, state.driveChanges(), "the loaded drive counted");
        state.seeDrive(second);
        state.seeDrive(null);
        assertEquals(2, state.driveChanges());
        state.ownDrive(first);
        state.seeDrive(first);
        assertEquals(2, state.driveChanges(), "the Sequencer's own write counted");
    }

    /** With no dinosaur base the run takes a copy of the Edit data and their hidden colours. */
    @Test
    void withNoDinosaurBaseTheRunTakesACopyOfTheEditData() {
        DinoData stored = DefaultBase.cleanGenome(EntityTypes.HORSE);

        var start = SequencerEditState.runStart(stored, EntityTypes.HORSE, HIDDEN, null);

        assertEquals(stored, start.genome());
        assertNotSame(stored, start.genome());
        assertSame(HIDDEN, start.hidden());
    }

    /**
     * Begin prints the skin set of the drive's biomes, the plains' Nublar here: a clean genome
     * hides nothing. At 100 % DNA a genome with a pick of the player goes as it is, with its hidden
     * colours.
     */
    @Test
    void aCleanGenomeThatBeginPrintsHidesNothing() {
        DinoData stored = DefaultBase.cleanGenome(EntityTypes.HORSE);
        DNAData plains = new DNAData();
        plains.setEntityType(EntityTypes.HORSE);
        plains.setDnaPercentage(0.8);
        plains.setBiomeGroup(BiomeGroup.PLAINS);
        DriveData drive = DriveData.EMPTY.withSample(plains).withId(new UUID(0L, 3L));
        DNAData more = new DNAData();
        more.setEntityType(EntityTypes.HORSE);
        more.setDnaPercentage(0.2);

        var eighty = SequencerEditState.runStart(stored, EntityTypes.HORSE, HIDDEN, context(drive));
        DinoData picked =
                stored.withLookChoices(
                        new LookChoices(
                                new Phenotype(
                                        Optional.of("nublar"), Optional.empty(), Optional.empty()),
                                Optional.empty(),
                                Optional.empty(),
                                List.of()));
        var full =
                SequencerEditState.runStart(
                        picked, EntityTypes.HORSE, HIDDEN, context(drive.withSample(more)));

        assertEquals(Optional.of("nublar"), eighty.genome().lookChoices().phenotype().variant());
        assertSame(HiddenColours.NONE, eighty.hidden());
        assertEquals(picked, full.genome());
        assertSame(HIDDEN, full.hidden());
    }

    private static EditContext context(DriveData drive) {
        List<SkinSet> sets =
                LookRowsTest.setsOf(
                        new SpeciesData.Variant("sorna", "forest", "sorna"),
                        new SpeciesData.Variant("nublar", "plains", "nublar"));
        BaseSpecies species =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        List.of(VariantLayer.OWN_SET, "sorna", "nublar"),
                        List.of(),
                        BaseSpecies.LookLists.NONE,
                        List.of(),
                        Map.of(),
                        List.of(),
                        sets,
                        null);
        return new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species);
    }
}
