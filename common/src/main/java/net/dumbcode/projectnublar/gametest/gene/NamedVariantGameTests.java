package net.dumbcode.projectnublar.gametest.gene;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GeneValues;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.HatchInput;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentPull;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.EditingConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.gametest.GenomeGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.network.c2s.BasePickPayload;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.colour.EditViews;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * GameTests of the named variants on the server (D800, D928) and of the skin set that the biome of
 * the fossils gives (D180). Each test gives the Sequencer the real facts of a species with test
 * variants in place of its own, as the packet's handler gives them; the sets of the Velociraptor
 * and the Gallimimus have the biome groups that the game gives them. Run a test with {@code /test
 * run projectnublar:<name>}, where the name is the method name in lower case.
 */
public final class NamedVariantGameTests {
    private static final String ALPHA = "alpha";
    private static final String SORNA = "sorna";
    private static final String NUBLAR = "nublar";

    /** The written value of a named variant's gene, above the slider range of 30 %. */
    private static final double WRITTEN = 40D;

    /** An own edit inside the slider range. */
    private static final double SMALL_EDIT = 5D;

    /** The DNA of a drive below 100 %, as a fraction. */
    private static final double NINETY_NINE = 0.99D;

    /** The DNA of a drive that lets the biome decide the variant, as a fraction. */
    private static final double EIGHTY = 0.8D;

    private static final int HATCHES = 1_000;

    /** The male clones of the Sorna test. */
    private static final int SORNA_MALES = 20;

    private static final double TOLERANCE = 1.0E-6D;

    private static final String VARIATION_PERCENT = "editing.variation_percent";

    private NamedVariantGameTests() {
        throw new AssertionError("No NamedVariantGameTests instances");
    }

    /**
     * A named variant that sets three genes fits a genome whose edit slots are full: the pick uses
     * no slot, and the edit count and the three risk values are equal before and after it.
     */
    public static void aThreeGeneVariantAppliesWithNoFreeEditSlot(GameTestHelper helper) {
        List<Genes.Gene> genes =
                List.of(GeneInit.AGGRESSION.get(), GeneInit.SOCIAL.get(), GeneInit.AGILITY.get());
        Map<Genes.Gene, Double> written =
                Map.of(genes.get(0), WRITTEN, genes.get(1), SMALL_EDIT, genes.get(2), -SMALL_EDIT);
        BaseSpecies rex =
                rexWith(List.of(new NamedVariant(ALPHA, VariantLayer.OWN_SET, written)), List.of());
        DinoData full = EditCheckGameTests.rexWish();
        full.setGeneValue(GeneInit.SPEED.get(), SMALL_EDIT);
        full.setGeneValue(GeneInit.IMMUNITY.get(), SMALL_EDIT);
        DriveData drive = isolating(fullRex(), full.getAdvancedGenes().keySet());
        drive = isolating(drive, genes);
        SequencerBlockEntity sequencer = EditCheckGameTests.place(helper, drive);
        assertVerdict(helper, sequencer.applyEdit(full, rex), EditVerdict.OK, "the two edits");
        DinoData before = sequencer.getDinoData();
        helper.assertValueEqual(
                before.editCount(), editing().gates().startingEditSlots(), "the full edit slots");

        DinoData picked = pick(before, ALPHA, Map.of(genes.getFirst(), 1D));
        assertVerdict(helper, sequencer.applyEdit(picked, rex), EditVerdict.OK, "the pick");

        DinoData after = sequencer.getDinoData();
        helper.assertValueEqual(phenotype(after).namedVariant(), Optional.of(ALPHA), "the pick");
        helper.assertValueEqual(
                phenotype(after).namedVariantGenes().size(), genes.size(), "the pick's genes");
        helper.assertValueEqual(after.editCount(), before.editCount(), "the edit count");
        helper.assertValueEqual(
                GenomeRisk.evaluate(after, editing().risk()),
                GenomeRisk.evaluate(before, editing().risk()),
                "the three risk values");
        helper.succeed();
    }

    /** A new pick of a variant whose gene the drive has not isolated is refused. */
    public static void aGeneThatIsNotIsolatedIsRefused(GameTestHelper helper) {
        BaseSpecies rex =
                rexWith(
                        List.of(variant(ALPHA, VariantLayer.OWN_SET, GeneInit.NOCTURNAL.get())),
                        List.of());
        SequencerBlockEntity sequencer = EditCheckGameTests.place(helper, fullRex());
        assertRefused(
                helper,
                sequencer,
                pick(EditCheckGameTests.rexWish(), ALPHA, Map.of()),
                rex,
                EditVerdict.NAMED_VARIANT_GENE_NOT_ISOLATED);
        helper.succeed();
    }

    /**
     * At 99 % DNA a pick is refused, though the wish claims a base share of 100. The same wish
     * passes once the drive has 100 %: no other rule refuses it.
     */
    public static void aDriveAt99PercentIsRefused(GameTestHelper helper) {
        BaseSpecies rex = aggressive(List.of());
        List<Genes.Gene> aggression = List.of(GeneInit.AGGRESSION.get());
        SequencerBlockEntity sequencer =
                EditCheckGameTests.place(helper, isolating(rexAt(NINETY_NINE), aggression));
        DinoData wish = pick(EditCheckGameTests.rexWish(), ALPHA, Map.of());
        assertRefused(helper, sequencer, wish, rex, EditVerdict.LOOK_CLOSED);

        EditCheckGameTests.insertDrive(sequencer, isolating(fullRex(), aggression));
        assertVerdict(helper, sequencer.applyEdit(wish, rex), EditVerdict.OK, "the wish at 100 %");
        helper.assertValueEqual(
                phenotype(sequencer.getDinoData()).namedVariant(), Optional.of(ALPHA), "the pick");
        helper.succeed();
    }

    /**
     * A pick made on the view before a species data load is refused as stale, also when the load
     * gives the same values: the records list the named variant alpha before the view opens, and
     * the load gives them again. The answer is {@link EditVerdict#STALE_VIEW} and the genome stays.
     * The same wish on the view of the load passes. The records of the server are back at the end.
     */
    public static void aNamedVariantWishOfAnOldVersionIsRefused(GameTestHelper helper) {
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        Map<EntityType<?>, SpeciesData> withAlpha = new HashMap<>(loaded);
        withAlpha.put(EntityInit.TYRANNOSAURUS_REX.get(), rexRecord(List.of(), alphaOnly()));
        try {
            SpeciesRegistry.replace(withAlpha);
            DriveData drive = isolating(fullRex(), List.of(GeneInit.AGGRESSION.get()));
            SequencerBlockEntity sequencer = EditCheckGameTests.place(helper, drive);
            ServerPlayer player = EditCheckGameTests.openScreen(helper, sequencer);
            DinoData before = sequencer.getDinoData().copy();
            int oldVersion = sequencer.viewVersion();
            int sentBefore = sentTo(player).size();
            DinoData wish = pick(EditCheckGameTests.rexWish(), ALPHA, Map.of());

            SpeciesRegistry.replace(withAlpha);
            new UpdateEditInfoPacket(wish, sequencer.getBlockPos(), oldVersion, 1)
                    .handle(player, SpeciesRegistry::get);
            helper.assertValueEqual(
                    answers(player, sentBefore), List.of(EditVerdict.STALE_VIEW), "the answers");
            EditCheckGameTests.assertUnchanged(helper, sequencer, before, "the stale pick");

            new UpdateEditInfoPacket(wish, sequencer.getBlockPos(), sequencer.viewVersion(), 2)
                    .handle(player, SpeciesRegistry::get);
            helper.assertValueEqual(
                    answers(player, sentBefore),
                    List.of(EditVerdict.STALE_VIEW, EditVerdict.OK),
                    "the answers with the wish on the view of the load");
            helper.assertValueEqual(
                    phenotype(sequencer.getDinoData()).namedVariant(),
                    Optional.of(ALPHA),
                    "the pick on the view of the load");
        } finally {
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    /** A wish that changes the own edit under a pick's gene is refused: its bar is locked. */
    public static void aForgedEditOfALockedGeneIsRefused(GameTestHelper helper) {
        BaseSpecies rex = aggressive(List.of());
        DriveData drive = isolating(fullRex(), List.of(GeneInit.AGGRESSION.get()));
        SequencerBlockEntity sequencer = EditCheckGameTests.place(helper, drive);
        assertVerdict(
                helper,
                sequencer.applyEdit(pick(EditCheckGameTests.rexWish(), ALPHA, Map.of()), rex),
                EditVerdict.OK,
                "the pick");
        DinoData forged = sequencer.getDinoData().copy();
        forged.setGeneValue(GeneInit.AGGRESSION.get(), SMALL_EDIT);

        assertRefused(helper, sequencer, forged, rex, EditVerdict.GENE_SET_BY_VARIANT);
        helper.succeed();
    }

    /**
     * A skin that the species lacks is refused: as the skin of the species record's variant, and as
     * the variant that a forged wish sends.
     */
    public static void aSkinThatTheSpeciesLacksIsRefused(GameTestHelper helper) {
        DriveData drive = isolating(fullRex(), List.of(GeneInit.AGGRESSION.get()));
        SequencerBlockEntity sequencer = EditCheckGameTests.place(helper, drive);
        BaseSpecies lacking =
                rexWith(List.of(variant(ALPHA, SORNA, GeneInit.AGGRESSION.get())), List.of());
        DinoData wish = pick(EditCheckGameTests.rexWish(), ALPHA, Map.of());
        assertRefused(helper, sequencer, wish, lacking, EditVerdict.PHENOTYPE_UNKNOWN_VARIANT);

        DinoData forged =
                withPhenotype(
                        wish,
                        new Phenotype(
                                Optional.of(SORNA),
                                Optional.of(ALPHA),
                                Optional.empty(),
                                Map.of(GeneInit.AGGRESSION.get(), 1D)));
        assertRefused(
                helper,
                sequencer,
                forged,
                aggressive(List.of()),
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT);
        helper.succeed();
    }

    /** A pick and a health edit in one wish are stored together, with the server's values. */
    public static void aPickWithAHealthEditInOneWishPasses(GameTestHelper helper) {
        BaseSpecies rex = aggressive(List.of());
        DriveData drive =
                isolating(fullRex(), List.of(GeneInit.AGGRESSION.get(), GeneInit.HEALTH.get()));
        SequencerBlockEntity sequencer = EditCheckGameTests.place(helper, drive);
        DinoData wish = pick(EditCheckGameTests.rexWish(), ALPHA, Map.of());
        wish.setGeneValue(GeneInit.HEALTH.get(), SMALL_EDIT);

        assertVerdict(helper, sequencer.applyEdit(wish, rex), EditVerdict.OK, "the wish");
        DinoData stored = sequencer.getDinoData();
        helper.assertValueEqual(
                phenotype(stored).namedVariantGenes(),
                Map.of(GeneInit.AGGRESSION.get(), Math.min(WRITTEN, range())),
                "the pick's genes as the server applied them");
        helper.assertValueEqual(
                stored.getAdvancedGenes().get(GeneInit.HEALTH.get()), SMALL_EDIT, "the edit");
        helper.succeed();
    }

    /**
     * A thousand hatches of a genome with no pick roll none, though the species record lists the
     * named variant alpha, and keep a pick that is there.
     */
    public static void aThousandHatchesNeverPickANamedVariant(GameTestHelper helper) {
        SpeciesData species = rexRecord(List.of(), alphaOnly());
        helper.assertValueEqual(
                species.look().namedVariants().size(), 1, "the named variants of the record");
        RandomSource random = RandomSource.create(HATCHES);
        DinoData picked = pick(EditCheckGameTests.rexWish(), ALPHA, Map.of());
        for (int i = 0; i < HATCHES; i++) {
            DinoData clone = labClone(EditCheckGameTests.rexWish(), species, random);
            helper.assertValueEqual(phenotype(clone), Phenotype.NONE, "the look of clone " + i);
        }
        helper.assertValueEqual(
                phenotype(labClone(picked, species, random)),
                phenotype(picked),
                "the look of a clone with a pick");
        helper.succeed();
    }

    /**
     * A young of an animal with a pick has no name and none of its genes: its own edit under the
     * pick acts again. It keeps the skin.
     */
    public static void aYoungDoesNotInheritTheName(GameTestHelper helper) {
        EntityType<?> type = EntityInit.TYRANNOSAURUS_REX.get();
        Genes.Gene aggression = GeneInit.AGGRESSION.get();
        DinoData parent = EditCheckGameTests.rexWish();
        parent.setGeneValue(aggression, SMALL_EDIT);
        parent =
                withPhenotype(
                        parent,
                        new Phenotype(
                                Optional.of(SORNA),
                                Optional.of(ALPHA),
                                Optional.empty(),
                                Map.of(aggression, (double) range())));
        DinoData young =
                CloneRoll.roll(
                        parent.toBredYoung(),
                        SpeciesRegistry.get(type),
                        HatchInput.of(UUID.randomUUID(), EggOrigin.NEST),
                        RandomSource.create(1));

        Phenotype look = phenotype(young);
        helper.assertValueEqual(look.namedVariant(), Optional.empty(), "the young's name");
        helper.assertValueEqual(look.namedVariantGenes(), Map.of(), "the young's variant genes");
        helper.assertValueEqual(look.variant(), Optional.of(SORNA), "the young's skin");
        helper.assertTrue(
                Math.abs(valuesOf(young).percent(aggression) - SMALL_EDIT) < TOLERANCE,
                "the young's aggression is not its own edit: " + valuesOf(young));
        helper.succeed();
    }

    /**
     * A gene that a pick sets shows on the egg with the value of {@link GeneValues}, and the
     * hatched animal, whose rolled spread is 0, has that value.
     */
    public static void aNamedVariantGeneShowsOnTheEggAndTheAnimal(GameTestHelper helper) {
        Genes.Gene aggression = GeneInit.AGGRESSION.get();
        DinoData genome =
                pick(EditCheckGameTests.rexWish(), ALPHA, Map.of(aggression, (double) range()));
        double percent = valuesOf(genome).percent(aggression);
        helper.assertTrue(percent != 0, "the pick gives no aggression");
        Double shown = genome.eggValues().effects().get(aggression.name());
        helper.assertTrue(
                shown != null && Math.abs(shown - percent) < TOLERANCE,
                "the egg shows " + shown + ", not " + percent);

        Dinosaur animal = hatchWithNoSpread(helper, genome);
        double factor = animal.geneFactors().factor(aggression);
        helper.assertTrue(
                Math.abs(GenomeEffects.percentOf(factor) - percent) < TOLERANCE,
                "the animal has " + GenomeEffects.percentOf(factor) + ", not " + percent);
        helper.succeed();
    }

    /**
     * The Variant row and the preview ({@link EditRules#biomeVariant} of the species' sets and the
     * drive), the syringe and its clone have one variant. A drive with equal shares gives the base
     * set, and a drive swapped in with no edit gives its own variant.
     */
    public static void theRowThePreviewAndTheTubeHaveOneVariant(GameTestHelper helper) {
        EntityType<?> type = EntityInit.TYRANNOSAURUS_REX.get();
        BaseSpecies rex = rexWith(List.of(), biomeVariants());
        DriveData plains = biomeDrive(EIGHTY, 0);
        DriveData even = biomeDrive(EIGHTY / 2, EIGHTY / 2);
        DriveData forest = biomeDrive(0, EIGHTY);
        helper.assertValueEqual(
                EditRules.biomeVariant(rex.sets(), plains.biomeShare(type)),
                NUBLAR,
                "the row's variant");
        helper.assertValueEqual(
                EditRules.biomeVariant(rex.sets(), even.biomeShare(type)),
                VariantLayer.OWN_SET,
                "the row's variant at equal shares");
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        sequencer.setDinoData(EditCheckGameTests.rexWish());
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenExecute(() -> load(sequencer, plains))
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> load(sequencer, even))
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> load(sequencer, forest))
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            variantsOf(printed),
                            List.of(Optional.of(NUBLAR), Optional.of(""), Optional.of(SORNA)),
                            "the variants of the three syringes");
                    Dinosaur clone = GenomeGameTests.hatchRexEgg(helper, printed.getFirst());
                    helper.assertValueEqual(
                            phenotype(clone.getDinoData()).variant(),
                            Optional.of(NUBLAR),
                            "the clone's variant");
                    // Clears this drive's waiting hatch from the shared ledger.
                    HatchLedger.of(helper.getLevel()).collect(plains);
                })
                .thenSucceed();
    }

    /**
     * A pick and a health edit stored at 100 %, then only another drive at 99 % and a synthesis
     * with no edit: the syringe has a clean genome, as the edits belong to the first drive. The
     * Edit data keep the pick.
     */
    public static void aDriveSwapDropsThePickAtSynthesis(GameTestHelper helper) {
        BaseSpecies rex = aggressive(List.of());
        Genes.Gene health = GeneInit.HEALTH.get();
        List<Genes.Gene> genes = List.of(GeneInit.AGGRESSION.get(), health);
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        EditCheckGameTests.insertDrive(sequencer, isolating(fullRex(), genes));
        DinoData wish = pick(EditCheckGameTests.rexWish(), ALPHA, Map.of());
        wish.setGeneValue(health, SMALL_EDIT);
        assertVerdict(helper, sequencer.applyEdit(wish, rex), EditVerdict.OK, "the wish");
        // Only the drive changes: the rig's Edit data would replace the pick.
        DriveData other = isolating(rexAt(NINETY_NINE), genes);
        EditCheckGameTests.insertDrive(sequencer, other);
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            printed.getFirst(),
                            EditCheckGameTests.rexWish().withSourceDrive(other.id().orElseThrow()),
                            "the syringe of the other drive");
                    helper.assertValueEqual(
                            phenotype(sequencer.getDinoData()).namedVariant(),
                            Optional.of(ALPHA),
                            "the pick of the Edit data");
                })
                .thenSucceed();
    }

    /**
     * The edits stay with their drive. A pick, a health edit, a sure Male and a colour are made on
     * one drive with all the DNA, from the plains. A second full drive, from the forest, allows
     * them too, but its syringe has a clean Tyrannosaurus of the forest's set, and its view hides
     * no colour. The stored edits do not change meanwhile, and the first drive put back prints
     * them. A freshly crafted drive in between, with a save and a load, takes nothing from them
     * either ({@link #swapThroughANewDrive}).
     */
    public static void theEditsStayWithTheirDriveAtBegin(GameTestHelper helper) {
        BaseSpecies rex = aggressive(biomeVariants());
        Genes.Gene health = GeneInit.HEALTH.get();
        List<Genes.Gene> genes = List.of(GeneInit.AGGRESSION.get(), health);
        DriveData first = editingDrive(BiomeGroup.PLAINS, genes);
        DriveData second = editingDrive(BiomeGroup.FOREST, genes);
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        EditCheckGameTests.insertDrive(sequencer, first);
        DinoData wish =
                pick(EditCheckGameTests.rexWish(), ALPHA, Map.of())
                        .withGenderChoice(GenderChoice.MALE, true);
        wish.setGeneValue(health, SMALL_EDIT);
        for (int rgb : new int[] {0x3A5F2B, 0xC3A175}) {
            VariantLayer body = VariantLayer.ownSet(BaseSpecies.BASE_LAYER);
            wish = wish.withLayerColours(Map.of(body, LayerColour.of(rgb)));
            assertVerdict(helper, sequencer.applyEdit(wish, rex), EditVerdict.OK, "the wish");
        }
        DinoData edited = sequencer.getDinoData().copy();
        helper.assertTrue(edited.genderSure(), "the Male is not sure");
        helper.assertFalse(EditViews.of(0, sequencer).hidden().isEmpty(), "no hidden colour");
        helper.assertValueEqual(
                EditRules.check(edited, EditContext.of(second, rex)),
                EditVerdict.OK,
                "the edits on the second drive");

        swapThroughANewDrive(helper, sequencer, edited);
        EditCheckGameTests.insertDrive(sequencer, second);
        helper.assertTrue(
                EditViews.of(0, sequencer).hidden().isEmpty(), "the second drive hides a colour");
        DinoData clean =
                withPhenotype(
                                EditCheckGameTests.rexWish(),
                                new Phenotype(
                                        Optional.of(SORNA), Optional.empty(), Optional.empty()))
                        .withSourceDrive(second.id().orElseThrow())
                        .withPigmentPull(new PigmentPull(0, 1, 0, 0, 0));
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            printed.getFirst(), clean, "the second drive's syringe");
                    EditCheckGameTests.assertUnchanged(helper, sequencer, edited, "the swap");
                    loadWithTheSameEdits(sequencer, first);
                })
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                printed.getLast(), edited, "the first drive's syringe"))
                .thenSucceed();
    }

    /**
     * Swaps the drive in the slot for a freshly crafted one, saves and loads the Sequencer, and
     * puts the first drive back. The new drive has no data at all, and it is still another drive:
     * it shows a clean animal, and the Sequencer keeps the edits with their sure pick.
     */
    private static void swapThroughANewDrive(
            GameTestHelper helper, SequencerBlockEntity sequencer, DinoData edited) {
        int slot = SequencerMachine.SLOT_STORAGE;
        ItemStack first = sequencer.removeItem(slot, 1);
        sequencer.setItem(slot, new ItemStack(ItemInit.HARD_DRIVE.get()));
        EditCheckGameTests.assertUnchanged(helper, sequencer, edited, "a new drive");
        helper.assertFalse(
                sequencer.editsInSlot(null).genderSure(), "the new drive has the sure Male");
        helper.assertTrue(
                EditViews.of(0, sequencer).hidden().isEmpty(), "the new drive hides a colour");

        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag saved = sequencer.saveWithFullMetadata(registries);
        sequencer.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        sequencer.setChanged();
        EditCheckGameTests.assertUnchanged(helper, sequencer, edited, "a save and a load");

        sequencer.setItem(slot, first);
        EditCheckGameTests.assertUnchanged(helper, sequencer, edited, "the first drive back");
        helper.assertFalse(
                EditViews.of(0, sequencer).hidden().isEmpty(), "the hidden colour is gone");
    }

    /**
     * An edited Tyrannosaurus of one drive, and a second drive with all the DNA of the Triceratops
     * and the Velociraptor and none of the Tyrannosaurus. Begin through its packet prints the
     * second drive's own dinosaur, clean and with that drive's id: the picked one, and with no pick
     * the first by id. The stored edits do not change, and the first drive put back prints them.
     *
     * <p>Before that, a Begin that a page sent for the Tyrannosaurus of the first drive arrives
     * after the swap, with the old view and with the new one: it starts nothing and takes nothing.
     */
    public static void aDriveWithoutTheBasePrintsItsOwnDinosaur(GameTestHelper helper) {
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        EntityType<?> triceratops = EntityInit.TRICERATOPS.get();
        BaseSpecies rex = rexWith(List.of(), List.of());
        Genes.Gene health = GeneInit.HEALTH.get();
        DriveData first = isolating(fullRex(), List.of(health));
        DriveData second =
                DriveData.EMPTY
                        .withSample(EditCheckGameTests.fullSample(triceratops))
                        .withSample(EditCheckGameTests.fullSample(raptor))
                        .withId(UUID.randomUUID());
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        EditCheckGameTests.insertDrive(sequencer, first);
        DinoData wish = EditCheckGameTests.rexWish();
        wish.setGeneValue(health, SMALL_EDIT);
        assertVerdict(helper, sequencer.applyEdit(wish, rex), EditVerdict.OK, "the wish");
        DinoData edited = sequencer.getDinoData().copy();
        int seen = sequencer.viewVersion();
        EditCheckGameTests.insertDrive(sequencer, second);
        ServerPlayer player = EditCheckGameTests.openScreen(helper, sequencer);
        List<DinoData> printed = new ArrayList<>();
        GameTestSequence sequence = helper.startSequence();
        sequence.thenWaitUntil(() ->
                        helper.assertTrue(
                                sequencer.canSynth(),
                                "cannot synthesize: " + sequencer.synthesisBlock()))
                .thenExecute(() -> {
                    Optional<EntityType<?>> shown = Optional.of(EntityInit.TYRANNOSAURUS_REX.get());
                    for (int version : new int[] {seen, sequencer.viewVersion()}) {
                        EditCheckGameTests.assertBeginStartsNothing(
                                helper, player, sequencer, shown, version);
                    }
                });
        for (Optional<EntityType<?>> pick :
                List.of(Optional.<EntityType<?>>of(raptor), Optional.<EntityType<?>>empty())) {
            sequence.thenWaitUntil(() ->
                            helper.assertTrue(
                                    sequencer.canSynth(),
                                    "cannot synthesize: " + sequencer.synthesisBlock()))
                    .thenExecute(() -> {
                        new BasePickPayload(
                                        sequencer.getBlockPos(),
                                        pick,
                                        true,
                                        sequencer.viewVersion())
                                .handle(player, SpeciesRegistry::get);
                        helper.assertTrue(sequencer.isSynthesizing(), "Begin was refused");
                        EditCheckGameTests.assertUnchanged(helper, sequencer, edited, "Begin");
                    })
                    .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                    .thenExecute(() -> loadWithTheSameEdits(sequencer, second));
        }
        sequence.thenExecute(
                        () -> {
                            List<EntityType<?>> dinosaurs = new ArrayList<>();
                            for (DinoData syringe : printed) {
                                dinosaurs.add(syringe.getBaseDino());
                                helper.assertValueEqual(
                                        syringe.sourceDrive(),
                                        second.id(),
                                        "the drive of a syringe");
                                helper.assertValueEqual(
                                        syringe.getAdvancedGenes(),
                                        Map.of(),
                                        "the edits of a syringe");
                            }
                            helper.assertValueEqual(
                                    dinosaurs,
                                    List.of(raptor, triceratops),
                                    "the syringes' dinosaurs");
                            loadWithTheSameEdits(sequencer, first);
                        })
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                printed.getLast(), edited, "the first drive's syringe"))
                .thenSucceed();
    }

    /**
     * Begin through its packet on a Sequencer whose Edit data have no base, with a drive at 80 %
     * from the plains: the Sequencer takes the Tyrannosaurus, and the syringe has the variant of
     * the plains, as the Edit tab shows it.
     */
    public static void anUntouchedSequencerPrintsTheBiomeVariant(GameTestHelper helper) {
        EntityType<?> type = EntityInit.TYRANNOSAURUS_REX.get();
        SpeciesData record = rexRecord(biomeVariants(), List.of());
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        sequencer.setDinoData(new DinoData());
        DriveData plains = biomeDrive(EIGHTY, 0);
        EditCheckGameTests.insertDrive(sequencer, plains);
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    ServerPlayer player = EditCheckGameTests.openScreen(helper, sequencer);
                    new BasePickPayload(
                                    sequencer.getBlockPos(),
                                    Optional.empty(),
                                    true,
                                    sequencer.viewVersion())
                            .handle(player, of -> of == type ? record : SpeciesRegistry.get(of));
                    helper.assertTrue(sequencer.isSynthesizing(), "Begin was refused");
                })
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            sequencer.getDinoData().getBaseDino(), type, "the base taken");
                    helper.assertValueEqual(
                            variantsOf(printed), List.of(Optional.of(NUBLAR)), "the variant");
                })
                .thenSucceed();
    }

    /**
     * Begin through its packet on a Sequencer whose Edit data have no base, with a drive that holds
     * the Tyrannosaurus and the Velociraptor. A Begin for the Tyrannosaurus that the missing bird
     * Embryo Syringe refuses writes no base, so the next Begin, for the Velociraptor, prints the
     * Velociraptor.
     */
    public static void aRefusedBeginTakesNoBase(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        sequencer.setDinoData(new DinoData());
        EditCheckGameTests.insertDrive(
                sequencer,
                DriveData.EMPTY
                        .withSample(EditCheckGameTests.fullSample(rex))
                        .withSample(EditCheckGameTests.fullSample(raptor))
                        .withId(UUID.randomUUID()));
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    ServerPlayer player = EditCheckGameTests.openScreen(helper, sequencer);
                    int slot = SequencerMachine.SLOT_EMBRYO_INPUT;
                    ItemStack embryo = sequencer.removeItem(slot, 1);
                    beginByPacket(player, sequencer, rex);
                    helper.assertTrue(!sequencer.isSynthesizing(), "Begin with no embryo started");
                    helper.assertTrue(
                            sequencer.getDinoData().getBaseDino() == null,
                            "the refused Begin took " + sequencer.getDinoData().getBaseDino());
                    sequencer.setItem(slot, embryo);
                    beginByPacket(player, sequencer, raptor);
                    helper.assertTrue(sequencer.isSynthesizing(), "Begin was refused");
                })
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                printed.getFirst().getBaseDino(), raptor, "the syringe's base"))
                .thenSucceed();
    }

    /**
     * Through the edit on the drive of the pick, now at 99 %: the wish keeps the stored pick and
     * adds a health edit. The server drops the pick and stores the edit, with {@link
     * EditVerdict#OK}.
     */
    public static void aDriveAt99PercentDropsTheKeptPickAndStoresTheHealthEdit(
            GameTestHelper helper) {
        BaseSpecies rex = aggressive(List.of());
        List<Genes.Gene> genes = List.of(GeneInit.AGGRESSION.get(), GeneInit.HEALTH.get());
        DriveData full = isolating(fullRex(), genes);
        SequencerBlockEntity sequencer = EditCheckGameTests.place(helper, full);
        assertVerdict(
                helper,
                sequencer.applyEdit(pick(EditCheckGameTests.rexWish(), ALPHA, Map.of()), rex),
                EditVerdict.OK,
                "the pick");
        EditCheckGameTests.insertDrive(
                sequencer, isolating(rexAt(NINETY_NINE), genes).withId(full.id().orElseThrow()));
        DinoData wish = sequencer.getDinoData().copy();
        wish.setGeneValue(GeneInit.HEALTH.get(), SMALL_EDIT);

        assertVerdict(helper, sequencer.applyEdit(wish, rex), EditVerdict.OK, "the wish at 99 %");
        DinoData stored = sequencer.getDinoData();
        helper.assertValueEqual(phenotype(stored), Phenotype.NONE, "the look");
        helper.assertValueEqual(
                stored.getAdvancedGenes().get(GeneInit.HEALTH.get()), SMALL_EDIT, "the edit");
        helper.succeed();
    }

    /**
     * A Velociraptor from badlands fossils is a Sorna raptor and one from desert fossils a Nublar
     * one, at 80 % DNA and at 100 %: the syringe has the set, and the clone keeps it.
     */
    public static void aVelociraptorFromDesertFossilsIsNublarAndOneFromBadlandsFossilsIsSorna(
            GameTestHelper helper) {
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        SpeciesData record = withSet(raptor, SORNA, "badlands", "hills", "caves");
        List<DriveData> drives =
                List.of(
                        driveOf(raptor, Map.of(BiomeGroup.DESERT, 1D)),
                        driveOf(raptor, Map.of(BiomeGroup.BADLANDS, 1D)),
                        driveOf(raptor, Map.of(BiomeGroup.DESERT, EIGHTY)),
                        driveOf(raptor, Map.of(BiomeGroup.BADLANDS, EIGHTY)));
        printFromEach(
                helper,
                record,
                drives,
                printed -> {
                    List<Optional<String>> nublarThenSorna =
                            List.of(
                                    Optional.of(VariantLayer.OWN_SET),
                                    Optional.of(SORNA),
                                    Optional.of(VariantLayer.OWN_SET),
                                    Optional.of(SORNA));
                    helper.assertValueEqual(variantsOf(printed), nublarThenSorna, "the syringes");
                    RandomSource random = RandomSource.create(1);
                    List<DinoData> clones =
                            printed.stream().map(egg -> labClone(egg, record, random)).toList();
                    helper.assertValueEqual(variantsOf(clones), nublarThenSorna, "the clones");
                });
    }

    /**
     * A Gallimimus from 60 % badlands is of the second set. With equal DNA of the badlands and the
     * plains it is of the base set, and so it is with equal DNA of the badlands and the caves,
     * which both belong to the second set.
     */
    public static void aGallimimusMostlyFromBadlandsShowsTheSecondSetAndWithEqualDnaTheBaseSet(
            GameTestHelper helper) {
        EntityType<?> gallimimus = EntityInit.GALLIMIMUS.get();
        List<DriveData> drives =
                List.of(
                        driveOf(
                                gallimimus,
                                Map.of(BiomeGroup.BADLANDS, 0.6D, BiomeGroup.PLAINS, 0.4D)),
                        driveOf(
                                gallimimus,
                                Map.of(BiomeGroup.BADLANDS, 0.5D, BiomeGroup.PLAINS, 0.5D)),
                        driveOf(
                                gallimimus,
                                Map.of(BiomeGroup.BADLANDS, 0.5D, BiomeGroup.CAVES, 0.5D)));
        printFromEach(
                helper,
                withSet(gallimimus, "jw", "badlands", "caves"),
                drives,
                printed ->
                        helper.assertValueEqual(
                                variantsOf(printed),
                                List.of(Optional.of("jw"), Optional.of(""), Optional.of("")),
                                "the sets of the syringes"));
    }

    /**
     * Twenty male clones of one badlands syringe: each is male, has the whole Sorna set and no
     * layer pick. So each has the rows of that set, with its head quills, and none a mixed look.
     */
    public static void overTwentyMaleSornaClonesEachIsThePlainSornaSetWithNoLayerPicks(
            GameTestHelper helper) {
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        SpeciesData record = withSet(raptor, SORNA, "badlands", "hills", "caves");
        printFromEach(
                helper,
                record,
                List.of(driveOf(raptor, Map.of(BiomeGroup.BADLANDS, 1D))),
                printed -> {
                    DinoData male = printed.getFirst().withGenderChoice(GenderChoice.MALE, true);
                    RandomSource random = RandomSource.create(SORNA_MALES);
                    Phenotype wholeSorna =
                            new Phenotype(Optional.of(SORNA), Optional.empty(), Optional.empty());
                    for (int i = 0; i < SORNA_MALES; i++) {
                        DinoData clone = labClone(male, record, random);
                        helper.assertValueEqual(clone.gender(), Gender.MALE, "the sex of " + i);
                        helper.assertValueEqual(phenotype(clone), wholeSorna, "the look of " + i);
                        helper.assertValueEqual(
                                SkinSets.resolve(
                                                SkinSets.of(record),
                                                phenotype(clone).modelVariant())
                                        .id(),
                                SORNA,
                                "the skin set of " + i);
                    }
                });
    }

    /**
     * Prints a clean genome of a species once from each drive, one run after the other with no edit
     * between them, then checks the genomes of the syringes in their order. The Edit data stay the
     * same from the first run to the last, so a set that one run prints must not become a pick.
     */
    private static void printFromEach(
            GameTestHelper helper,
            SpeciesData record,
            List<DriveData> drives,
            Consumer<List<DinoData>> check) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(record.entityType());
        BaseSpecies facts = BaseSpecies.of(type, _ -> record);
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        sequencer.setDinoData(DefaultBase.cleanGenome(type));
        List<DinoData> printed = new ArrayList<>();
        GameTestSequence sequence = helper.startSequence();
        for (DriveData drive : drives) {
            sequence.thenExecute(() -> loadWithTheSameEdits(sequencer, drive))
                    .thenWaitUntil(() -> begin(helper, sequencer, facts))
                    .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed));
        }
        sequence.thenExecute(() -> check.accept(printed)).thenSucceed();
    }

    /** The server's record of a species with one more skin set, of these biome groups. */
    private static SpeciesData withSet(EntityType<?> type, String id, String... biomeGroups) {
        SpeciesData record = SpeciesRegistry.get(type);
        SpeciesData.Variant set =
                new SpeciesData.Variant(
                        id,
                        id,
                        List.of(biomeGroups),
                        Optional.empty(),
                        SkinSet.FULL_COLOUR_STRENGTH,
                        SkinProfile.Overrides.NONE);
        return record.withLook(record.look().withVariants(List.of(set)));
    }

    /** A drive with an id and DNA of one species: the share from each biome group. */
    private static DriveData driveOf(EntityType<?> type, Map<BiomeGroup, Double> parts) {
        DriveData drive = DriveData.EMPTY.withId(UUID.randomUUID());
        for (Map.Entry<BiomeGroup, Double> part : parts.entrySet()) {
            DNAData sample = EditCheckGameTests.sample(type, part.getValue());
            sample.setBiomeGroup(part.getKey());
            drive = drive.withSample(sample);
        }
        return drive;
    }

    /** What the hatch of a printed egg of this genome rolls, for a new animal. */
    private static DinoData labClone(DinoData egg, SpeciesData species, RandomSource random) {
        return CloneRoll.roll(
                egg, species, HatchInput.of(UUID.randomUUID(), EggOrigin.LAB), random);
    }

    /** The Tyrannosaurus facts of the server with these named variants and variants. */
    private static BaseSpecies rexWith(
            List<NamedVariant> named, List<SpeciesData.Variant> variants) {
        SpeciesData record = rexRecord(variants, named);
        return BaseSpecies.of(EntityInit.TYRANNOSAURUS_REX.get(), _ -> record);
    }

    /** The Tyrannosaurus with the named variant alpha, which sets aggression to 40. */
    private static BaseSpecies aggressive(List<SpeciesData.Variant> variants) {
        return rexWith(alphaOnly(), variants);
    }

    /** The named variant alpha of the own set, which sets aggression to 40, alone. */
    private static List<NamedVariant> alphaOnly() {
        return List.of(variant(ALPHA, VariantLayer.OWN_SET, GeneInit.AGGRESSION.get()));
    }

    /** The variant sorna of the forest and nublar of the plains. */
    private static List<SpeciesData.Variant> biomeVariants() {
        return List.of(
                new SpeciesData.Variant(SORNA, "forest", SORNA),
                new SpeciesData.Variant(NUBLAR, "plains", NUBLAR));
    }

    /**
     * The server's Tyrannosaurus record with these variants (its own ones for none) and these named
     * variants, as a species data load gives it.
     */
    private static SpeciesData rexRecord(
            List<SpeciesData.Variant> variants, List<NamedVariant> named) {
        SpeciesData record = SpeciesRegistry.get(EntityInit.TYRANNOSAURUS_REX.get());
        SpeciesData.Look look = record.look();
        return new SpeciesData(
                record.entityType(),
                record.clade(),
                record.stats(),
                record.group(),
                record.breeding(),
                record.growth(),
                record.behaviour(),
                record.diet(),
                record.fossil(),
                record.movement(),
                new SpeciesData.Look(
                        look.eggModel(),
                        look.eggTint(),
                        variants.isEmpty() ? look.variants() : variants,
                        look.palettes(),
                        look.colourRange(),
                        look.colourFamilies(),
                        look.colourLinks(),
                        named),
                record.carriedOver(),
                record.body(),
                record.mouth(),
                record.bodyProfile());
    }

    private static NamedVariant variant(String id, String skin, Genes.Gene gene) {
        return new NamedVariant(id, skin, Map.of(gene, WRITTEN));
    }

    /**
     * A copy of the genome with a pick of the own set, with the genes that the wish sends; with
     * none given, a forged aggression of 1, which the server never stores.
     */
    private static DinoData pick(DinoData genome, String id, Map<Genes.Gene, Double> genes) {
        Map<Genes.Gene, Double> sent =
                genes.isEmpty() ? Map.of(GeneInit.AGGRESSION.get(), 1D) : genes;
        return withPhenotype(
                genome, new Phenotype(Optional.empty(), Optional.of(id), Optional.empty(), sent));
    }

    private static DinoData withPhenotype(DinoData genome, Phenotype phenotype) {
        LookChoices look = genome.lookChoices();
        return genome.withLookChoices(
                new LookChoices(phenotype, look.hornSet(), look.hornColour(), look.specialGenes()));
    }

    private static Phenotype phenotype(DinoData genome) {
        return genome.lookChoices().phenotype();
    }

    /** A drive with all the Tyrannosaurus DNA and an id. */
    private static DriveData fullRex() {
        return EditCheckGameTests.rexDrive(UUID.randomUUID());
    }

    /** A drive with {@code fraction} of the Tyrannosaurus and an id. */
    private static DriveData rexAt(double fraction) {
        return DriveData.EMPTY
                .withSample(EditCheckGameTests.sample(EntityInit.TYRANNOSAURUS_REX.get(), fraction))
                .withId(UUID.randomUUID());
    }

    /** A drive with Tyrannosaurus DNA from the plains and from the forest, and an id. */
    private static DriveData biomeDrive(double plains, double forest) {
        DriveData drive = DriveData.EMPTY.withId(UUID.randomUUID());
        for (Map.Entry<BiomeGroup, Double> part :
                Map.of(BiomeGroup.PLAINS, plains, BiomeGroup.FOREST, forest).entrySet()) {
            if (part.getValue() > 0) {
                DNAData sample =
                        EditCheckGameTests.sample(
                                EntityInit.TYRANNOSAURUS_REX.get(), part.getValue());
                sample.setBiomeGroup(part.getKey());
                drive = drive.withSample(sample);
            }
        }
        return drive;
    }

    /**
     * A drive with an id and all the Tyrannosaurus DNA from one biome group. It has these genes and
     * the colour gene isolated, and two edit slots more than a new drive.
     */
    private static DriveData editingDrive(BiomeGroup group, Iterable<Genes.Gene> genes) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        DNAData sample = EditCheckGameTests.fullSample(rex);
        sample.setBiomeGroup(group);
        DriveData drive = isolating(EditCheckGameTests.colouredDrive().withSample(sample), genes);
        for (int i = 0; i < 2 * editing().gates().clonesPerEditSlot(); i++) {
            drive = drive.withHatch(rex);
        }
        return drive.withId(UUID.randomUUID());
    }

    /** The drive with each gene isolated. */
    private static DriveData isolating(DriveData drive, Iterable<Genes.Gene> genes) {
        DriveData full = drive;
        for (Genes.Gene gene : genes) {
            full = EditCheckGameTests.withAllDonorsOf(full, gene);
        }
        return full;
    }

    private static void assertVerdict(
            GameTestHelper helper, EditVerdict actual, EditVerdict expected, String what) {
        helper.assertValueEqual(actual, expected, "the verdict of " + what);
    }

    /** Fails unless the wish is refused for {@code reason} and the genome does not change. */
    private static void assertRefused(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            DinoData wish,
            BaseSpecies base,
            EditVerdict reason) {
        DinoData before = sequencer.getDinoData().copy();
        assertVerdict(helper, sequencer.applyEdit(wish, base), reason, "the wish");
        EditCheckGameTests.assertUnchanged(helper, sequencer, before, "the refused wish");
    }

    /** Refills the inputs of a run and puts the drive in. */
    private static void load(SequencerBlockEntity sequencer, DriveData drive) {
        SequencerMachine.rigSynthesis(sequencer);
        EditCheckGameTests.insertDrive(sequencer, drive);
    }

    /**
     * Refills the inputs of a run and puts the drive in, with the Edit data that the Sequencer has.
     * The rig alone brings those of a Tyrannosaurus, which Begin refuses for a drive with no DNA of
     * one.
     */
    private static void loadWithTheSameEdits(SequencerBlockEntity sequencer, DriveData drive) {
        DinoData edits = sequencer.getDinoData();
        load(sequencer, drive);
        sequencer.setDinoData(edits);
    }

    /**
     * Starts a run with the given facts, as the Begin packet's handler does; fails while the
     * Sequencer cannot synthesize yet, so a wait tries again.
     */
    private static void begin(
            GameTestHelper helper, SequencerBlockEntity sequencer, BaseSpecies rex) {
        helper.assertTrue(sequencer.canSynth(), "cannot synthesize: " + sequencer.synthesisBlock());
        helper.assertTrue(sequencer.beginSynthesis(null, rex), "Begin was refused");
    }

    /** Presses Begin for the dinosaur that the screen shows, as the screen sends it. */
    private static void beginByPacket(
            ServerPlayer player, SequencerBlockEntity sequencer, EntityType<?> pick) {
        new BasePickPayload(
                        sequencer.getBlockPos(), Optional.of(pick), true, sequencer.viewVersion())
                .handle(player, SpeciesRegistry::get);
    }

    /** Waits for the syringe of a run and takes it out, keeping its genome. */
    private static void takeSyringe(
            GameTestHelper helper, SequencerBlockEntity sequencer, List<DinoData> printed) {
        int output = SequencerMachine.SLOT_SYNTHESIS_OUTPUT;
        helper.assertTrue(
                SyringeItem.isDinoEmbryo(sequencer.getItem(output)) && !sequencer.isSynthesizing(),
                "the run made no dinosaur-embryo syringe yet");
        printed.add(DinoData.fromStack(sequencer.removeItem(output, 1)));
    }

    private static List<Optional<String>> variantsOf(List<DinoData> genomes) {
        List<Optional<String>> variants = new ArrayList<>();
        for (DinoData genome : genomes) {
            variants.add(phenotype(genome).variant());
        }
        return variants;
    }

    /**
     * Hatches the genome with a rolled spread of 0: the server file has its own value again at the
     * end of this call.
     */
    private static Dinosaur hatchWithNoSpread(GameTestHelper helper, DinoData genome) {
        ModConfigSpec.DoubleValue spread =
                NublarConfig.SERVER_SPEC.getValues().get(VARIATION_PERCENT);
        double before = spread.getAsDouble();
        spread.set(0D);
        try {
            return GenomeGameTests.hatchRexEgg(helper, genome);
        } finally {
            spread.set(before);
        }
    }

    /** The verdicts of the edit answers sent to the player from the packet {@code from} on. */
    private static List<EditVerdict> answers(ServerPlayer player, int from) {
        List<Packet<?>> sent = sentTo(player);
        List<EditVerdict> verdicts = new ArrayList<>();
        for (Packet<?> packet : sent.subList(from, sent.size())) {
            if (packet instanceof ClientboundCustomPayloadPacket custom
                    && custom.payload() instanceof EditAnswerPayload answer) {
                verdicts.add(answer.verdict());
            }
        }
        return verdicts;
    }

    private static List<Packet<?>> sentTo(ServerPlayer player) {
        return ((MachineFrameworkGameTests.RecordingPacketListener) player.connection).sent();
    }

    private static GeneValues valuesOf(DinoData genome) {
        EditingConfig editing = editing();
        return GeneValues.of(
                genome,
                GeneTable.current(),
                DonorEffects.noDonorJump(genome.getBaseDino()),
                editing.gates(),
                editing.risk());
    }

    private static EditingConfig editing() {
        return NublarConfig.editing();
    }

    /** The gene slider range at 100 % DNA of the server file. */
    private static int range() {
        return editing().gates().sliderRangeAtFull();
    }
}
