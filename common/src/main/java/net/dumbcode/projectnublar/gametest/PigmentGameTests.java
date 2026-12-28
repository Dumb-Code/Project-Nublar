package net.dumbcode.projectnublar.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGene;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentPull;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;

/**
 * GameTests of the pigment genes on the server: a clone keeps the ones that its hatch rolled, the
 * egg knows the fossil biomes of its drive, a young has one copy of each gene from each parent, and
 * a pick of the player hatches. Run a test with {@code /test run projectnublar:<name>}, where the
 * name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code aclonekeepsitscopiesanditslookoversaveandload}
 *   <li>{@code beginwritesthepullofthedriveintotheegg}
 *   <li>{@code twobreedinganimalsoftwosetsgetayoungwithcopiesandlayersofboth}
 *   <li>{@code apigmentpickandatippickhatchaspickedandsurvivesaveandload}
 * </ul>
 */
public final class PigmentGameTests {
    /** The id of the skin set that the breeding test adds to a species. */
    private static final String SECOND_SET = "test_set";

    /** One clone in about 330 is piebald, and about half of those also carry a hidden copy. */
    private static final int MAX_EGGS = 20_000;

    /** With no pick, 1 of these clones in 10 has yellow tips and 1 in 100 is melanistic. */
    private static final int PICKED_EGGS = 100;

    /** Half of the young have a belly of one parent and a pattern of the other. */
    private static final int MAX_YOUNG = 40;

    private PigmentGameTests() {
        throw new AssertionError("No PigmentGameTests instances");
    }

    /**
     * The first egg of a list of ids that hatches a piebald animal with one copy of a condition
     * that it does not show, by the chances of the loaded server file. After a save and a load the
     * animal has the same copies of its genes, also those that it does not show, and the same
     * strength, seed and patches.
     */
    public static void aCloneKeepsItsCopiesAndItsLookOverSaveAndLoad(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        DinoData clone = piebaldClone(helper, type);
        PigmentLook look = clone.variation().pigmentLook();
        helper.assertTrue(look.main().piebald().isPresent(), "a piebald clone with no patches");
        helper.assertTrue(look.main().strength() > 0, "a clone with no strength");
        Dinosaur hatched = GenomeGameTests.hatch(helper, type, genome -> {});
        hatched.setDinoData(clone);

        Dinosaur loaded = GenomeHatchGameTests.reloadedAs(helper, type, hatched, UUID.randomUUID());

        helper.assertValueEqual(loaded.getDinoData().pigment(), clone.pigment(), "the copies");
        helper.assertValueEqual(
                loaded.getDinoData().variation().pigmentLook(), look, "the rolled look");
        helper.succeed();
    }

    private static DinoData piebaldClone(GameTestHelper helper, EntityType<?> type) {
        DinoData egg = DefaultBase.cleanGenome(type);
        SpeciesData species = SpeciesRegistry.get(type);
        for (int i = 0; i < MAX_EGGS; i++) {
            UUID id = UUID.nameUUIDFromBytes(("piebald-" + i).getBytes(StandardCharsets.UTF_8));
            EggHatch.Result baby = EggHatch.roll(egg, species, id, EggOrigin.LAB);
            PigmentGenes genes = baby.rolled().pigment();
            if (genes.shown().contains(PigmentCondition.PIEBALD) && hasHiddenCopy(genes)) {
                return baby.rolled();
            }
        }
        throw helper.assertionException(
                "no piebald clone with a hidden copy in " + MAX_EGGS + " eggs");
    }

    private static boolean hasHiddenCopy(PigmentGenes genes) {
        for (PigmentGene gene : PigmentGene.values()) {
            PigmentGenes.Copies copies = genes.copies(gene);
            if (copies.first() != copies.second()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The syringe of a run has the DNA shares of the biomes that favour a condition, from the drive
     * in the slot: with the edits of that drive, and with another drive, which has none of them.
     * The animal of the egg has them too. The Edit data never get them.
     */
    public static void beginWritesThePullOfTheDriveIntoTheEgg(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        BaseSpecies facts = BaseSpecies.of(rex, SpeciesRegistry::get);
        DriveData snowy = drive(rex, Map.of(BiomeGroup.TAIGA, 0.6, BiomeGroup.RIVER, 0.4));
        DriveData mixed =
                drive(
                        rex,
                        Map.of(
                                BiomeGroup.FOREST, 0.5,
                                BiomeGroup.BADLANDS, 0.3,
                                BiomeGroup.PLAINS, 0.2));
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        insert(sequencer, snowy);
        DinoData wish = DefaultBase.cleanGenome(rex).withGenderChoice(GenderChoice.MALE, false);
        helper.assertValueEqual(
                sequencer.applyEdit(wish, facts), EditVerdict.OK, "the verdict of the edit");
        DinoData edited = sequencer.getDinoData().copy();
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> begin(helper, sequencer, facts))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            printed.getFirst(),
                            edited.withPigmentPull(new PigmentPull(0.6, 0, 0, 0, 0.4)),
                            "the syringe of the edited drive");
                    // The rig fills the inputs again. It also brings Edit data of its own.
                    SequencerMachine.rigSynthesis(sequencer);
                    insert(sequencer, mixed);
                    sequencer.setDinoData(edited);
                })
                .thenWaitUntil(() -> begin(helper, sequencer, facts))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    DinoData syringe = printed.getLast();
                    PigmentPull pull = new PigmentPull(0, 0.5, 0.3, 0, 0);
                    helper.assertValueEqual(
                            syringe.pigmentPull(), pull, "the pull of the other drive");
                    helper.assertValueEqual(
                            syringe.genderChoice(), GenderChoice.RANDOM, "an edit of the first");
                    helper.assertValueEqual(sequencer.getDinoData(), edited, "the Edit data");
                    Dinosaur clone = GenomeGameTests.hatchRexEgg(helper, syringe);
                    helper.assertValueEqual(
                            clone.getDinoData().pigmentPull(), pull, "the pull of the clone");
                    // Clears this drive's waiting hatch from the shared ledger.
                    HatchLedger.of(helper.getLevel()).collect(mixed);
                })
                .thenSucceed();
    }

    /** A drive with an id and all the DNA of one species: the share from each biome group. */
    private static DriveData drive(EntityType<?> type, Map<BiomeGroup, Double> parts) {
        DriveData drive = DriveData.EMPTY.withId(UUID.randomUUID());
        for (Map.Entry<BiomeGroup, Double> part : parts.entrySet()) {
            drive =
                    drive.withSample(
                            SequencingFixtures.fossilDna(type, part.getValue(), part.getKey()));
        }
        return drive;
    }

    private static void insert(SequencerBlockEntity sequencer, DriveData drive) {
        ItemStack stack = new ItemStack(ItemInit.HARD_DRIVE.get());
        drive.saveTo(stack);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, stack);
    }

    /** Presses Begin; fails while the Sequencer cannot synthesize yet, so a wait tries again. */
    private static void begin(
            GameTestHelper helper, SequencerBlockEntity sequencer, BaseSpecies facts) {
        helper.assertTrue(sequencer.canSynth(), "cannot synthesize: " + sequencer.synthesisBlock());
        helper.assertTrue(sequencer.beginSynthesis(null, facts), "Begin was refused");
    }

    /** Takes the syringe of a run out and keeps its genome; fails while the run goes on. */
    private static void takeSyringe(
            GameTestHelper helper, SequencerBlockEntity sequencer, List<DinoData> printed) {
        int output = SequencerMachine.SLOT_SYNTHESIS_OUTPUT;
        helper.assertTrue(
                SyringeItem.isDinoEmbryo(sequencer.getItem(output)) && !sequencer.isSynthesizing(),
                "the run made no dinosaur-embryo syringe yet");
        printed.add(DinoData.fromStack(sequencer.removeItem(output, 1)));
    }

    /**
     * A female of the base set and a male of a second set of a test record, each with two different
     * copies of the dark gene. Each young has one copy of the mother and one of the father, and
     * soon one of them has layers of both sets.
     */
    public static void twoBreedingAnimalsOfTwoSetsGetAYoungWithCopiesAndLayersOfBoth(
            GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        EntityType<? extends Dinosaur> type = EntityInit.DILOPHOSAURUS.get();
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        SpeciesData record = loaded.get(type);
        SpeciesData.Variant second = new SpeciesData.Variant(SECOND_SET, "badlands", SECOND_SET);
        SpeciesData twoSets = record.withLook(record.look().withVariants(List.of(second)));
        try {
            SpeciesRegistry.replace(SpeciesRecordSwap.withRecord(loaded, type, twoSets));
            Dinosaur mother =
                    parent(
                            helper,
                            type,
                            Gender.FEMALE,
                            SkinSets.BASE,
                            darkGene(PigmentCondition.ALBINO, PigmentCondition.MELANISTIC));
            Dinosaur father =
                    parent(
                            helper,
                            type,
                            Gender.MALE,
                            SECOND_SET,
                            darkGene(PigmentCondition.INO, PigmentCondition.ISABELLINE));
            mother.createDinosaurFamily(father);

            boolean mixed = false;
            for (int i = 0; i < MAX_YOUNG && !mixed; i++) {
                Dinosaur young = GenomeHatchGameTests.breed(helper, type, mother, father);
                PigmentGenes.Copies copies = young.getDinoData().pigment().copies(PigmentGene.DARK);
                helper.assertTrue(
                        copies.first() == PigmentCondition.ALBINO
                                || copies.first() == PigmentCondition.MELANISTIC,
                        "the copy of the mother is " + copies.first());
                helper.assertTrue(
                        copies.second() == PigmentCondition.INO
                                || copies.second() == PigmentCondition.ISABELLINE,
                        "the copy of the father is " + copies.second());
                mixed = hasLayersOfBothSets(young);
                young.discard();
            }
            helper.assertTrue(mixed, "no young of " + MAX_YOUNG + " has layers of both sets");
            // Each breeding drops experience.
            helper.getEntities(EntityTypes.EXPERIENCE_ORB).forEach(Entity::discard);
        } finally {
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    /**
     * A drive whose clone hatched as a melanistic animal has that condition unlocked, and no other
     * one. The server stores a pick of it and of yellow tips, the run prints both into the egg, and
     * the Triceratops of each egg shows both. A second run with the pick "off", stored and printed
     * in the same way, gives plain horns to each clone, also to one that rolled yellow tips. After
     * a save and a load the animal has the same picks and shows the same.
     */
    public static void aPigmentPickAndATipPickHatchAsPickedAndSurviveSaveAndLoad(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        BaseSpecies facts = BaseSpecies.of(type, SpeciesRegistry::get);
        DriveData drive = drive(type, Map.of(BiomeGroup.PLAINS, 1.0));
        HatchLedger ledger = HatchLedger.of(helper.getLevel());
        HatchLedger.recordHatch(
                helper.getLevel(),
                DefaultBase.cleanGenome(type)
                        .withPigment(
                                darkGene(PigmentCondition.MELANISTIC, PigmentCondition.MELANISTIC))
                        .withSourceDrive(drive.id().orElseThrow()));
        DriveData unlocked = ledger.collect(drive);
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        insert(sequencer, unlocked);

        helper.assertValueEqual(
                sequencer.applyEdit(picks(type, PigmentCondition.ALBINO, true), facts),
                EditVerdict.LOOK_CLOSED,
                "the verdict of a locked condition");
        applyPicks(helper, sequencer, facts, picks(type, PigmentCondition.MELANISTIC, true));
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> begin(helper, sequencer, facts))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    DinoData egg = printed.getFirst();
                    helper.assertValueEqual(
                            egg.pigment(), PigmentGenes.NORMAL, "the copies in the syringe");
                    checkClonesOfPicks(helper, type, egg, true);
                    // The rig fills the inputs again. It also brings Edit data of its own.
                    SequencerMachine.rigSynthesis(sequencer);
                    insert(sequencer, unlocked);
                    DinoData off = picks(type, PigmentCondition.MELANISTIC, false);
                    applyPicks(helper, sequencer, facts, off);
                })
                .thenWaitUntil(() -> begin(helper, sequencer, facts))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    DinoData egg = printed.getLast();
                    helper.assertValueEqual(
                            egg.lookChoices().yellowTips(),
                            Optional.of(false),
                            "the yellow tips in the second syringe");
                    checkClonesOfPicks(helper, type, egg, false);
                })
                .thenSucceed();
    }

    /** Applies picks as the Edit tab's packet does; fails when the server does not store them. */
    private static void applyPicks(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            BaseSpecies facts,
            DinoData wish) {
        helper.assertValueEqual(
                sequencer.applyEdit(wish, facts), EditVerdict.OK, "the verdict of the picks");
        helper.assertValueEqual(
                sequencer.getDinoData().lookChoices(), wish.lookChoices(), "the stored picks");
    }

    /** The picks of a condition and of the yellow tips, on a clean genome. */
    private static DinoData picks(EntityType<?> type, PigmentCondition condition, boolean tips) {
        return DefaultBase.cleanGenome(type)
                .withLookChoices(
                        new LookChoices(
                                Phenotype.NONE.withPigment(condition),
                                Optional.empty(),
                                Optional.empty(),
                                Optional.of(tips),
                                List.of()));
    }

    /**
     * Hatches some eggs of a genome with a melanistic pick, and loads the first animal again. Some
     * of the clones roll the other yellow tips than the picked ones, and the pick wins.
     */
    private static void checkClonesOfPicks(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            DinoData egg,
            boolean tips) {
        DinoData first = null;
        boolean hasOtherRoll = false;
        for (int i = 0; i < PICKED_EGGS; i++) {
            UUID id = UUID.nameUUIDFromBytes(("picked-" + i).getBytes(StandardCharsets.UTF_8));
            EggHatch.Result baby = EggHatch.roll(egg, SpeciesRegistry.get(type), id, EggOrigin.LAB);
            if (baby.hatched()) {
                checkShowsPicks(helper, baby.rolled(), tips, "clone " + i);
                first = first == null ? baby.rolled() : first;
                hasOtherRoll |= baby.rolled().variation().yellowTips() != tips;
            }
        }
        helper.assertTrue(first != null, "no egg of " + PICKED_EGGS + " hatched");
        helper.assertTrue(hasOtherRoll, "each clone rolled the tips of the pick: " + tips);
        Dinosaur hatched = GenomeGameTests.hatch(helper, type, genome -> {});
        hatched.setDinoData(first);

        Dinosaur loaded = GenomeHatchGameTests.reloadedAs(helper, type, hatched, UUID.randomUUID());

        helper.assertValueEqual(
                loaded.getDinoData().lookChoices(), egg.lookChoices(), "the loaded picks");
        checkShowsPicks(helper, loaded.getDinoData(), tips, "the loaded animal");
        hatched.discard();
        loaded.discard();
    }

    private static void checkShowsPicks(
            GameTestHelper helper, DinoData animal, boolean tips, String what) {
        helper.assertValueEqual(
                animal.pigment().copies(PigmentGene.DARK),
                new PigmentGenes.Copies(PigmentCondition.MELANISTIC, PigmentCondition.MELANISTIC),
                "the dark gene of " + what);
        helper.assertValueEqual(HornLook.yellowTips(animal), tips, "the yellow tips of " + what);
    }

    private static PigmentGenes darkGene(PigmentCondition first, PigmentCondition second) {
        return PigmentGenes.NORMAL.with(PigmentGene.DARK, first, second);
    }

    /** An adult of a whole skin set, as one half of a breeding pair. */
    private static Dinosaur parent(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            Gender gender,
            String set,
            PigmentGenes genes) {
        Dinosaur animal = GenomeHatchGameTests.parent(helper, type, gender, Map.of());
        Phenotype look = new Phenotype(Optional.of(set), Optional.empty(), Optional.empty());
        animal.setDinoData(
                animal.getDinoData()
                        .withPigment(genes)
                        .withLookChoices(
                                new LookChoices(
                                        look, Optional.empty(), Optional.empty(), List.of())));
        return animal;
    }

    private static boolean hasLayersOfBothSets(Dinosaur animal) {
        return animal
                        .getDinoData()
                        .lookChoices()
                        .phenotype()
                        .layers()
                        .map(LayerPicks::order)
                        .orElse(List.of())
                        .stream()
                        .map(VariantLayer::variant)
                        .collect(Collectors.toSet())
                        .size()
                == 2;
    }
}
