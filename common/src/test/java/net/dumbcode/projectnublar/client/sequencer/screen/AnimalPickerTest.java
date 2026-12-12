package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The animal picker of the Edit tab (F1.5 Task 16): which animals it lists for a donor row and for
 * the base row, how an animal in the mix and a dinosaur below the clone threshold read, and the
 * candidate that a pick gives. A unit test has no dinosaur of the mod, so the horse and the donkey
 * stand in as the sequenced dinosaurs.
 */
class AnimalPickerTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final ColourSwatch GREY = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000a016");

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        Genes.Gene speed = Genes.byName("speed");
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE, new GeneData(Map.of(speed, 10.0), Map.of()),
                        EntityTypes.WOLF, new GeneData(Map.of(speed, 25.0), Map.of()),
                        EntityTypes.PIG, new GeneData(Map.of(speed, -10.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void aDonorRowListsTheSequencedAnimalsWithGeneDataAndNoDinosaur() {
        List<AnimalPicker.Choice> choices =
                AnimalPicker.choices(new AnimalPicker.ForNewDonor(), baseOnly(), pool());

        assertEquals(
                List.of(EntityTypes.PIG, EntityTypes.TURTLE, EntityTypes.WOLF), animals(choices));
        AnimalPicker.Choice pig = choices.getFirst();
        assertEquals(AnimalPicker.State.PICKABLE, pig.state());
        assertEquals(EntityTypes.PIG.getDescription(), pig.name());
        assertEquals(Component.literal("50%"), pig.detail());
    }

    @Test
    void anAnimalInTheMixIsDimAndReadsInMix() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 10, GATES);

        AnimalPicker.Choice turtle =
                find(
                        AnimalPicker.choices(new AnimalPicker.ForNewDonor(), candidate, pool()),
                        EntityTypes.TURTLE);

        assertEquals(AnimalPicker.State.IN_MIX, turtle.state());
        assertEquals(Component.translatable(AnimalPicker.IN_MIX_KEY), turtle.detail());
    }

    @Test
    void theSwappedAnimalIsTheChosenRowAndTheTitleNamesIt() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 10, GATES);
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(EntityTypes.TURTLE);

        List<AnimalPicker.Choice> choices = AnimalPicker.choices(swap, candidate, pool());

        assertEquals(AnimalPicker.State.CHOSEN, find(choices, EntityTypes.TURTLE).state());
        assertEquals(AnimalPicker.State.PICKABLE, find(choices, EntityTypes.WOLF).state());
        assertEquals(
                Component.translatable(AnimalPicker.SWAP_KEY, EntityTypes.TURTLE.getDescription()),
                swap.title());
        assertEquals(
                Component.translatable(AnimalPicker.PICK_DONOR_KEY),
                new AnimalPicker.ForNewDonor().title());
    }

    @Test
    void theBaseRowListsTheSequencedDinosaursAndOneBelowFiftyPercentNeedsDna() {
        List<AnimalPicker.Choice> choices =
                AnimalPicker.choices(
                        new AnimalPicker.ForBase(EntityTypes.HORSE), baseOnly(), pool());

        assertEquals(List.of(EntityTypes.DONKEY, EntityTypes.HORSE), animals(choices));
        AnimalPicker.Choice donkey = choices.get(0);
        assertEquals(AnimalPicker.State.NEEDS_DNA, donkey.state());
        assertEquals(
                Component.translatable(AnimalPicker.NEEDS_DNA_KEY, GATES.cloneThreshold()),
                donkey.detail());
        AnimalPicker.Choice horse = choices.get(1);
        assertEquals(AnimalPicker.State.CHOSEN, horse.state());
        assertEquals(Component.literal("60%"), horse.detail());
        assertNull(horse.animal().variant());
    }

    @Test
    void aPickForTheAddRowAddsTheAnimalAtTenPercentFromTheBase() {
        AnimalPicker.Choice wolf =
                find(
                        AnimalPicker.choices(new AnimalPicker.ForNewDonor(), baseOnly(), pool()),
                        EntityTypes.WOLF);

        DinoData next = AnimalPicker.pick(new AnimalPicker.ForNewDonor(), baseOnly(), wolf, GATES);

        assertEquals(90.0, next.getBasePercentage());
        assertEquals(10.0, next.getEntityPercentage(info(EntityTypes.WOLF)));
    }

    @Test
    void aPickForAFilledRowSwapsTheAnimalAndKeepsItsShare() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 20, GATES);
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(EntityTypes.TURTLE);
        AnimalPicker.Choice wolf =
                find(AnimalPicker.choices(swap, candidate, pool()), EntityTypes.WOLF);

        DinoData next = AnimalPicker.pick(swap, candidate, wolf, GATES);

        assertEquals(80.0, next.getBasePercentage());
        assertEquals(20.0, next.getEntityPercentage(info(EntityTypes.WOLF)));
        assertEquals(1, next.getEntityPercentages().size());
    }

    @Test
    void aPickForTheBaseRowChangesTheBaseAndKeepsTheShares() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 20, GATES);
        AnimalPicker.Target target = new AnimalPicker.ForBase(EntityTypes.HORSE);
        AnimalPicker.Choice donkey =
                find(AnimalPicker.choices(target, candidate, pool()), EntityTypes.DONKEY);

        DinoData next = AnimalPicker.pick(target, candidate, donkey, GATES);

        assertEquals(EntityTypes.DONKEY, next.getBaseDino());
        assertEquals(80.0, next.getBasePercentage());
        assertEquals(20.0, next.getEntityPercentage(info(EntityTypes.TURTLE)));
    }

    // Helpers.

    private static AnimalPicker.Pool pool() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.HORSE, 0.6))
                        .withSample(dna(EntityTypes.DONKEY, 0.4))
                        .withSample(dna(EntityTypes.TURTLE, 1.0))
                        .withSample(dna(EntityTypes.WOLF, 1.0))
                        .withSample(dna(EntityTypes.PIG, 0.5))
                        .withSample(dna(EntityTypes.CAT, 0.3))
                        .withId(DRIVE_ID);
        return new AnimalPicker.Pool(
                drive,
                GeneTable.current(),
                type -> type == EntityTypes.HORSE || type == EntityTypes.DONKEY,
                GATES,
                type -> GREY);
    }

    private static List<EntityType<?>> animals(List<AnimalPicker.Choice> choices) {
        List<EntityType<?>> animals = new ArrayList<>();
        for (AnimalPicker.Choice choice : choices) {
            animals.add(choice.animal().type());
        }
        return animals;
    }

    private static AnimalPicker.Choice find(
            List<AnimalPicker.Choice> choices, EntityType<?> animal) {
        for (AnimalPicker.Choice choice : choices) {
            if (choice.animal().type() == animal) {
                return choice;
            }
        }
        throw new AssertionError("no row of " + animal);
    }

    private static DinoData baseOnly() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(100);
        return genome;
    }

    private static DinoData.EntityInfo info(EntityType<?> type) {
        return new DinoData.EntityInfo(type, null);
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }
}
