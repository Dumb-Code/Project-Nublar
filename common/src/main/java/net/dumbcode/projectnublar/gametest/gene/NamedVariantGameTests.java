package net.dumbcode.projectnublar.gametest.gene;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.GeneValues;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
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
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * GameTests of the named variants on the server (F1.5b Task 24, D800, D928) and of the variant that
 * the biome gives below 100 % DNA (D180). No shipped species lists a named variant or a variant, so
 * each test gives the Sequencer the real Tyrannosaurus facts with test variants added, as the
 * packet's handler gives them. Run a test with {@code /test run projectnublar:<name>}, where the
 * name is the method name in lower case.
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
            DinoData clone =
                    CloneRoll.roll(EditCheckGameTests.rexWish(), species, EggOrigin.LAB, random);
            helper.assertValueEqual(phenotype(clone), Phenotype.NONE, "the look of clone " + i);
        }
        helper.assertValueEqual(
                phenotype(CloneRoll.roll(picked, species, EggOrigin.LAB, random)),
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
                        EggOrigin.NEST,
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
     * Below 100 % DNA the Variant row and the preview ({@link EditRules#biomeVariant} of the view's
     * variants and the drive), the syringe and its clone have one variant. A drive with equal
     * shares gives the own set, and a drive swapped in with no edit gives its own variant.
     */
    public static void theRowThePreviewAndTheTubeHaveOneVariant(GameTestHelper helper) {
        EntityType<?> type = EntityInit.TYRANNOSAURUS_REX.get();
        List<SpeciesData.Variant> variants = biomeVariants();
        BaseSpecies rex = rexWith(List.of(), variants);
        DriveData plains = biomeDrive(EIGHTY, 0);
        DriveData even = biomeDrive(EIGHTY / 2, EIGHTY / 2);
        DriveData forest = biomeDrive(0, EIGHTY);
        helper.assertValueEqual(
                EditRules.biomeVariant(variants, plains.biomeShare(type)),
                Optional.of(NUBLAR),
                "the row's variant");
        helper.assertValueEqual(
                EditRules.biomeVariant(variants, even.biomeShare(type)),
                Optional.empty(),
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
                            List.of(Optional.of(NUBLAR), Optional.empty(), Optional.of(SORNA)),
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
     * A pick and a health edit stored at 100 %, then only a drive at 99 % and a synthesis with no
     * edit: the syringe has no pick and none of its genes but has the health edit, so it is no
     * clean genome. The Edit data keep the pick.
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
        EditCheckGameTests.insertDrive(sequencer, isolating(rexAt(NINETY_NINE), genes));
        List<DinoData> printed = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> begin(helper, sequencer, rex))
                .thenWaitUntil(() -> takeSyringe(helper, sequencer, printed))
                .thenExecute(() -> {
                    DinoData syringe = printed.getFirst();
                    helper.assertValueEqual(phenotype(syringe), Phenotype.NONE, "the look");
                    helper.assertValueEqual(
                            syringe.getAdvancedGenes().get(health), SMALL_EDIT, "the edit");
                    helper.assertValueEqual(
                            phenotype(sequencer.getDinoData()).namedVariant(),
                            Optional.of(ALPHA),
                            "the pick of the Edit data");
                })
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
                    new BasePickPayload(sequencer.getBlockPos(), Optional.empty(), true)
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
     * Through the edit at 99 %: the wish keeps the stored pick and adds a health edit. The server
     * drops the pick and stores the edit, with {@link EditVerdict#OK}.
     */
    public static void aDriveAt99PercentDropsTheKeptPickAndStoresTheHealthEdit(
            GameTestHelper helper) {
        BaseSpecies rex = aggressive(List.of());
        List<Genes.Gene> genes = List.of(GeneInit.AGGRESSION.get(), GeneInit.HEALTH.get());
        SequencerBlockEntity sequencer =
                EditCheckGameTests.place(helper, isolating(fullRex(), genes));
        assertVerdict(
                helper,
                sequencer.applyEdit(pick(EditCheckGameTests.rexWish(), ALPHA, Map.of()), rex),
                EditVerdict.OK,
                "the pick");
        EditCheckGameTests.insertDrive(sequencer, isolating(rexAt(NINETY_NINE), genes));
        DinoData wish = sequencer.getDinoData().copy();
        wish.setGeneValue(GeneInit.HEALTH.get(), SMALL_EDIT);

        assertVerdict(helper, sequencer.applyEdit(wish, rex), EditVerdict.OK, "the wish at 99 %");
        DinoData stored = sequencer.getDinoData();
        helper.assertValueEqual(phenotype(stored), Phenotype.NONE, "the look");
        helper.assertValueEqual(
                stored.getAdvancedGenes().get(GeneInit.HEALTH.get()), SMALL_EDIT, "the edit");
        helper.succeed();
    }

    /** The Tyrannosaurus facts of the server with these named variants and variants. */
    private static BaseSpecies rexWith(
            List<NamedVariant> named, List<SpeciesData.Variant> variants) {
        BaseSpecies rex = BaseSpecies.of(EntityInit.TYRANNOSAURUS_REX.get(), SpeciesRegistry::get);
        List<String> ids = new ArrayList<>();
        for (SpeciesData.Variant variant : variants) {
            ids.add(variant.id());
        }
        return new BaseSpecies(
                rex.dinosaur(),
                rex.noDonorJump(),
                rex.hornLists(),
                ids.isEmpty() ? rex.variants() : ids,
                rex.colourLayers(),
                rex.lookLists(),
                rex.detailLayers(),
                rex.colourUnits(),
                named,
                variants);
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
     * Starts a run with the given facts, as the Begin packet's handler does; fails while the
     * Sequencer cannot synthesize yet, so a wait tries again.
     */
    private static void begin(
            GameTestHelper helper, SequencerBlockEntity sequencer, BaseSpecies rex) {
        helper.assertTrue(sequencer.canSynth(), "cannot synthesize: " + sequencer.synthesisBlock());
        helper.assertTrue(sequencer.beginSynthesis(null, rex), "Begin was refused");
    }

    /** Presses Begin with a pick of the Sequence tab, as the screen sends it. */
    private static void beginByPacket(
            ServerPlayer player, SequencerBlockEntity sequencer, EntityType<?> pick) {
        new BasePickPayload(sequencer.getBlockPos(), Optional.of(pick), true)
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
