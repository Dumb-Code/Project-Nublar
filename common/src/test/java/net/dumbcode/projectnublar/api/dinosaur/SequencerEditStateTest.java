package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.jetbrains.annotations.Nullable;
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

        var start =
                SequencerEditState.runStart(
                        stored, EntityTypes.HORSE, HIDDEN, null, RegistryAccess.EMPTY);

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

        var eighty =
                SequencerEditState.runStart(
                        stored, EntityTypes.HORSE, HIDDEN, context(drive), RegistryAccess.EMPTY);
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
                        picked,
                        EntityTypes.HORSE,
                        HIDDEN,
                        context(drive.withSample(more)),
                        RegistryAccess.EMPTY);

        assertEquals(Optional.of("nublar"), eighty.genome().lookChoices().phenotype().variant());
        assertSame(HiddenColours.NONE, eighty.hidden());
        assertEquals(picked, full.genome());
        assertSame(HIDDEN, full.hidden());
    }

    /**
     * A drive of lush caves DNA favours yellow and blue, by the biome tags of the server. DNA of
     * the same caves group with no biome favours nothing.
     */
    @Test
    void beginReadsTheClassOfARememberedBiomeFromTheTags() {
        Identifier lushCaves = Biomes.LUSH_CAVES.identifier();
        DriveData drive =
                DriveData.EMPTY
                        .withSample(caveSample(0.3, lushCaves))
                        .withSample(caveSample(0.1, null))
                        .withId(new UUID(0L, 4L));
        DinoData stored = DefaultBase.cleanGenome(EntityTypes.HORSE);

        PigmentPull tagged =
                SequencerEditState.runStart(
                                stored,
                                EntityTypes.HORSE,
                                HIDDEN,
                                context(drive),
                                biomesWithOneTag(PigmentClass.SHIFTS))
                        .genome()
                        .pigmentPull();
        PigmentPull untagged =
                SequencerEditState.runStart(
                                stored,
                                EntityTypes.HORSE,
                                HIDDEN,
                                context(drive),
                                RegistryAccess.EMPTY)
                        .genome()
                        .pigmentPull();

        assertEquals(new PigmentPull(0, 0, 0, 0, 0.75), tagged);
        assertEquals(PigmentPull.NONE, untagged);
    }

    /** The registries of a server whose lush caves are in the tag of one class. */
    private static HolderLookup.Provider biomesWithOneTag(PigmentClass favouring) {
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        Biome biome =
                new Biome.BiomeBuilder()
                        .temperature(0.5F)
                        .downfall(0.5F)
                        .specialEffects(new BiomeSpecialEffects.Builder().waterColor(0).build())
                        .mobSpawnSettings(MobSpawnSettings.EMPTY)
                        .generationSettings(BiomeGenerationSettings.EMPTY)
                        .build();
        Holder<Biome> lushCaves =
                biomes.register(Biomes.LUSH_CAVES, biome, RegistrationInfo.BUILT_IN);
        biomes.bindTags(Map.of(PigmentBiomes.tag(favouring), List.of(lushCaves)));
        biomes.freeze();
        return HolderLookup.Provider.create(Stream.of(biomes));
    }

    private static DNAData caveSample(double fraction, @Nullable Identifier biome) {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityTypes.HORSE);
        sample.setDnaPercentage(fraction);
        sample.setBiomeGroup(BiomeGroup.CAVES);
        sample.setBiome(biome);
        return sample;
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
