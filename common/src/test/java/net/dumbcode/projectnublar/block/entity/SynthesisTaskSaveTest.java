package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The genome of a synthesis run in the Sequencer's save (D931): the optional key of F1.6. */
class SynthesisTaskSaveTest {
    /** The save key; a change of it loses the genome of every run in a saved world. */
    private static final String RUN_GENOME_KEY = "synthesisGenome";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theRunGenomeReadsBackEqual() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.COW);
        genome.setBasePercentage(60);
        genome = genome.withGenderChoice(GenderChoice.MALE, true);

        CompoundTag save = saved(genome);

        assertTrue(save.contains(RUN_GENOME_KEY), "the save has no " + RUN_GENOME_KEY);
        DinoData read = read(save);
        assertNotNull(read, "the genome of the save");
        assertEquals(EntityTypes.COW, read.getBaseDino(), "the base of the read genome");
        assertEquals(genome, read);
    }

    @Test
    void aSaveWithNoRunGenomeReadsNone() {
        CompoundTag save = saved(null);

        assertTrue(save.isEmpty(), "a Sequencer with no run saved " + save);
        assertNull(read(save));
    }

    /** A genome of a dinosaur that is gone is no missing one, which would take the Edit data. */
    @Test
    void aRunGenomeOfAnUnknownDinosaurReadsWithNoBase() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.COW);
        CompoundTag save = saved(genome);
        save.getCompoundOrEmpty(RUN_GENOME_KEY).putString("baseDino", "projectnublar:gone");

        DinoData read = read(save);

        assertNotNull(read, "the genome of the save");
        assertNull(read.getBaseDino(), "the base of the read genome");
    }

    private static CompoundTag saved(@Nullable DinoData genome) {
        TagValueOutput output = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
        SynthesisTask.saveRunGenome(output, genome);
        return output.buildResult();
    }

    private static @Nullable DinoData read(CompoundTag save) {
        return SynthesisTask.loadRunGenome(
                TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, save));
    }
}
