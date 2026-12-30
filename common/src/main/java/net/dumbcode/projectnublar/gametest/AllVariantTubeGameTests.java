package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.SequencingFixtures.FORTY_PERCENT;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MID_RUN_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertDna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertPlainTubes;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.dna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.drive;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.leftover;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placePowered;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeWithSsd;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.progress;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.sample;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.samples;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** The creative DNA samples: the tubes of every variant, and which entities have a sample. */
public final class AllVariantTubeGameTests {
    /** More ticks than two runs of the dev SSD take. */
    private static final int TWO_RUNS_TICKS = 30;

    /** The variants of each animal in the game without data packs. */
    private static final Map<EntityType<?>, Integer> VARIANT_COUNTS =
            Map.ofEntries(
                    Map.entry(EntityTypes.WOLF, 9),
                    Map.entry(EntityTypes.CAT, 11),
                    Map.entry(EntityTypes.COW, 3),
                    Map.entry(EntityTypes.PIG, 3),
                    Map.entry(EntityTypes.CHICKEN, 3),
                    Map.entry(EntityTypes.FROG, 3),
                    Map.entry(EntityTypes.AXOLOTL, 5),
                    Map.entry(EntityTypes.PARROT, 5),
                    Map.entry(EntityTypes.RABBIT, 7),
                    Map.entry(EntityTypes.MOOSHROOM, 2),
                    Map.entry(EntityTypes.SHEEP, 6),
                    Map.entry(EntityTypes.HORSE, 35),
                    Map.entry(EntityTypes.LLAMA, 4));

    /** The plain coats of a horse: a creative syringe has no marking. */
    private static final Set<String> HORSE_COATS =
            Set.of("white", "creamy", "chestnut", "brown", "black", "gray", "dark_brown");

    private AllVariantTubeGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * One run of the creative wolf tube fills the entry of every wolf variant. A second tube then
     * stays in its slot: it has nothing left to add.
     */
    public static void anAllVariantTubeIsSequencedOntoTheDrive(GameTestHelper helper) {
        List<String> wolves =
                helper.getLevel()
                        .registryAccess()
                        .lookupOrThrow(Registries.WOLF_VARIANT)
                        .listElementIds()
                        .map(wolf -> wolf.identifier().toString())
                        .toList();
        ItemStack tube = allVariantTube(helper, EntityTypes.WOLF);
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.DEV_SSD.get()));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());

        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (String wolf : wolves) {
                        assertDna(
                                helper,
                                sequencer,
                                DNAData.createStorageKey(EntityTypes.WOLF, wolf),
                                DriveData.FULL_HUNDREDTHS,
                                "after the wolf tube");
                    }
                    helper.assertValueEqual(
                            drive(sequencer).ids().size(), wolves.size(), "drive entries");
                })
                .thenExecute(() -> sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy()))
                .thenExecuteAfter(
                        TWO_RUNS_TICKS,
                        () -> {
                            helper.assertValueEqual(samples(sequencer), 1, "second wolf tubes");
                            helper.assertValueEqual(progress(sequencer), 0, "second progress");
                            assertPlainTubes(helper, leftover(sequencer), 1, "the leftover slot");
                        })
                .thenSucceed();
    }

    /**
     * A plain wolf syringe from an old world, swapped in the middle of its run for the tube of
     * every variant, gives the tube no progress: they are two samples.
     */
    public static void anAllVariantTubeStartsItsOwnRun(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        sequencer.setItem(
                SequencerMachine.SLOT_DNA_INPUT,
                sample(ItemInit.SYRINGE.get(), dna(EntityTypes.WOLF, FORTY_PERCENT)));

        helper.startSequence()
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            helper.assertTrue(progress(sequencer) > 0, "the syringe does not run");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT,
                                    allVariantTube(helper, EntityTypes.WOLF));
                            helper.assertValueEqual(progress(sequencer), 0, "tube progress");
                        })
                .thenSucceed();
    }

    /** One run of the creative tropical-fish tube records every colour, so Colour is isolated. */
    public static void theFishTubeIsolatesTheColourGene(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.DEV_SSD.get()));
        sequencer.setItem(
                SequencerMachine.SLOT_DNA_INPUT, allVariantTube(helper, EntityTypes.TROPICAL_FISH));

        helper.succeedWhen(() ->
                helper.assertValueEqual(
                        drive(sequencer).geneCompletion(GeneInit.COLOR.get(), List.of()),
                        1.0,
                        "completion of the Colour gene"));
    }

    /**
     * The test tube tab has one plain tube per dinosaur, and after them one full tube of every
     * variant for each animal with variants and for the tropical fish.
     */
    public static void theTestTubeTabHasOneAllVariantTubePerVariantAnimal(GameTestHelper helper) {
        Set<EntityType<?>> plain = new HashSet<>();
        Map<EntityType<?>, Integer> found = new HashMap<>();
        for (ItemStack stack : contents(helper, CreativeTabInit.DNA_TAB.get())) {
            DNAData sample = stack.get(DataComponentInit.DNA_DATA.get());
            if (sample == null || sample.getAllVariants().isEmpty()) {
                helper.assertTrue(found.isEmpty(), "a plain tube after the tubes of every variant");
                if (sample != null) {
                    plain.add(sample.getEntityType());
                }
                continue;
            }
            helper.assertTrue(
                    stack.is(ItemInit.TEST_TUBE_ITEM.get())
                            && sample.getDnaPercentage() == 1.0
                            && sample.getVariant() == null,
                    "unexpected sample of every variant " + stack);
            Integer other = found.put(sample.getEntityType(), sample.getAllVariants().size());
            helper.assertTrue(other == null, "two tubes of " + sample.getEntityType());
        }
        Map<EntityType<?>, Integer> expected = new HashMap<>(VARIANT_COUNTS);
        expected.put(EntityTypes.TROPICAL_FISH, DriveData.GENE_COLOURS.size());
        helper.assertValueEqual(found, expected, "variants in the tubes of every variant");
        helper.assertValueEqual(plain, dinosaurs(), "entities of the plain tubes");
        helper.succeed();
    }

    /**
     * The syringe tab has one DNA syringe per variant of each animal with variants, and for the
     * horse one per coat, with no marking.
     */
    public static void theSyringeTabHasOneSyringePerVariantAndHorseCoat(GameTestHelper helper) {
        Map<EntityType<?>, Integer> found = new HashMap<>();
        Set<String> horses = new HashSet<>();
        for (ItemStack stack : contents(helper, CreativeTabInit.SYRINGE_TAB.get())) {
            DNAData sample = stack.get(DataComponentInit.DNA_DATA.get());
            if (sample != null && VARIANT_COUNTS.containsKey(sample.getEntityType())) {
                helper.assertTrue(
                        sample.getVariant() != null,
                        "a syringe with no variant of " + sample.getEntityType());
                // The tab refuses two equal stacks, so each one has its own variant.
                found.merge(sample.getEntityType(), 1, Integer::sum);
                if (sample.getEntityType() == EntityTypes.HORSE) {
                    horses.add(sample.getVariant());
                }
            }
        }
        Map<EntityType<?>, Integer> expected = new HashMap<>(VARIANT_COUNTS);
        expected.put(EntityTypes.HORSE, HORSE_COATS.size());
        helper.assertValueEqual(found, expected, "DNA syringes per animal");
        helper.assertValueEqual(horses, HORSE_COATS, "coats of the horse syringes");
        helper.succeed();
    }

    /** Returns the mod's dinosaurs in a new set. */
    public static Set<EntityType<?>> dinosaurs() {
        return new HashSet<>(
                List.of(
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.PARASAUROLOPHUS.get()));
    }

    /** Returns the tube of every variant of the species, as the creative tab gives it. */
    private static ItemStack allVariantTube(GameTestHelper helper, EntityType<?> species) {
        for (ItemStack stack : contents(helper, CreativeTabInit.DNA_TAB.get())) {
            DNAData sample = stack.get(DataComponentInit.DNA_DATA.get());
            if (sample != null
                    && sample.getEntityType() == species
                    && !sample.getAllVariants().isEmpty()) {
                return stack.copy();
            }
        }
        throw helper.assertionException(
                Component.literal("no tube of every variant of " + species));
    }

    /** Builds the creative tab for the test's level and returns its items in order. */
    public static Collection<ItemStack> contents(GameTestHelper helper, CreativeModeTab tab) {
        ServerLevel level = helper.getLevel();
        tab.buildContents(
                new CreativeModeTab.ItemDisplayParameters(
                        level.enabledFeatures(), false, level.registryAccess()));
        return tab.getDisplayItems();
    }
}
