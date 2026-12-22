package net.dumbcode.projectnublar.gametest.gene;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.ColourDistance;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.Morph;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.dumbcode.projectnublar.gametest.GenomeGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the colour rules of an Apply and a saved preset (F1.5b Task 21, D796) and of the
 * hidden colours that go with a genome to the animal (D927). A mock server player opens the
 * Sequencer's screen and runs the packets' handlers, as the loader does on the server thread. Where
 * a test needs layers that look alike, or linked layers, the handler gets a Tyrannosaurus record
 * with four plain layers; the loaded records never change. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code apickwithin34issavednudged}
 *   <li>{@code afollowereditedaloneisrefused}
 *   <li>{@code anudgedswatchthenanothereditthenthedonorleaves}
 *   <li>{@code asavedpresetisresolved}
 *   <li>{@code apresetusedagainisnudgedatapply}
 *   <li>{@code aneditstorestheoldcolourashidden}
 *   <li>{@code hiddencoloursreachtheanimalandnotracker}
 *   <li>{@code asyringehidesthecoloursofitsowngenome}
 *   <li>{@code noblockupdatetagholdsahiddencolour}
 *   <li>{@code twoeggswithunequalhiddencoloursdonotstack}
 *   <li>{@code ananimalsavedwithouthiddencoloursloadswithnone}
 * </ul>
 */
public final class ApplyColourGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    /** The cores of an Incubator and an Egg Printer, clear of the Sequencer and of the egg. */
    private static final BlockPos INCUBATOR = new BlockPos(17, 1, 4);

    private static final BlockPos PRINTER = new BlockPos(17, 1, 17);

    /** Where the egg hatches: the middle of the arena. */
    private static final BlockPos EGG_POS = new BlockPos(12, 1, 12);

    private static final int EGG_SLOT = 0;
    private static final int BONE_MEAL_COUNT = 16;
    private static final double FULL_PERCENT = 100D;
    private static final String BLACK_WOLF = "minecraft:black";
    private static final double WOLF_SHARE = 25D;

    /** Another share of the same donor: an edit that changes no colour. */
    private static final double OTHER_WOLF_SHARE = 20D;

    /** A donor share that leaves the base less than its least share, 50 % by default. */
    private static final double LARGE_WOLF_SHARE = 60D;

    /** The save key of the hidden colours of a Sequencer and of an animal. */
    private static final String HIDDEN_KEY = "hidden_colours";

    /** The save key of the hidden colours of a synthesis run; it ends in {@link #HIDDEN_KEY}. */
    private static final String RUN_HIDDEN_KEY = "run_hidden_colours";

    /** The compound at the root of a Sequencer's save that holds both keys. */
    private static final String ADDED_KEYS = "projectnublar";

    /** The save key of the genome that Begin gave a synthesis run. */
    private static final String RUN_GENOME_KEY = "synthesisGenome";

    /** The save key of the hidden colours of a stack; it ends in {@link #HIDDEN_KEY}. */
    private static final String HIDDEN_COMPONENT = "projectnublar:hidden_colours";

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer BACK = VariantLayer.ownSet("back");
    private static final VariantLayer PATTERN = VariantLayer.ownSet("pattern");

    private static final LayerColour BROWN = LayerColour.of(0x8E583D);

    /** Another brown: 3.4 (ΔE00) from {@link #BROWN}, under the default least difference of 3.5. */
    private static final LayerColour NEAR_BROWN = LayerColour.of(0x965A35);

    private static final LayerColour GREEN = LayerColour.of(0x3D8F3D);
    private static final LayerColour BLUE = LayerColour.of(0x3D3D8F);

    private ApplyColourGameTests() {
        throw new AssertionError("No ApplyColourGameTests instances");
    }

    /**
     * A pick a little too close to another layer is accepted with the wish's number and saved a
     * little shifted; the other layer keeps its colour.
     */
    public static void aPickWithin34IsSavedNudged(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, colourDrive(), rexWith(Map.of(BASE, BROWN)));
        ServerPlayer player = openScreen(helper, sequencer);
        helper.assertTrue(
                distance(BROWN, NEAR_BROWN) < minDifference(), "the pick is not too close");
        int from = sentTo(player).size();

        DinoData wish = rexWith(Map.of(BASE, BROWN, BELLY, NEAR_BROWN));
        send(player, sequencer, wish, fourLayers(helper), 7);

        assertAnswers(helper, player, from, answer(player, 7, EditVerdict.OK, ""));
        DinoData stored = sequencer.getDinoData();
        helper.assertValueEqual(stored.layerColour(BASE), BROWN, "the base");
        assertApart(helper, BROWN, stored.layerColour(BELLY));
        helper.succeed();
    }

    /**
     * Of two linked pairs the second follower is edited alone: the server refuses it, changes
     * nothing and names the second lead.
     */
    public static void aFollowerEditedAloneIsRefused(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                place(helper, colourDrive(), rexWith(Map.of(BACK, BROWN, PATTERN, GREEN)));
        DinoData before = sequencer.getDinoData().copy();
        ServerPlayer player = openScreen(helper, sequencer);
        Function<EntityType<?>, SpeciesData> linked =
                fourLayers(
                        helper,
                        new SpeciesData.ColourLink(BASE.layer(), BELLY.layer()),
                        new SpeciesData.ColourLink(BACK.layer(), PATTERN.layer()));
        int from = sentTo(player).size();

        send(player, sequencer, rexWith(Map.of(BACK, BROWN, PATTERN, BLUE)), linked, 3);

        assertAnswers(
                helper,
                player,
                from,
                answer(player, 3, EditVerdict.COLOUR_LINKED_FOLLOWER, BACK.layer()));
        helper.assertValueEqual(sequencer.getDinoData(), before, "the genome after the refusal");
        helper.succeed();
    }

    /**
     * With the colour gene locked, the same wolf colour on two layers is saved apart, and the moved
     * one keeps its swatch. It passes the next edit unchanged, and goes when the wolf leaves.
     */
    public static void aNudgedSwatchThenAnotherEditThenTheDonorLeaves(GameTestHelper helper) {
        DriveData drive = wolfDrive();
        SequencerBlockEntity sequencer = place(helper, drive, rexWith(Map.of()));
        ServerPlayer player = openScreen(helper, sequencer);
        Function<EntityType<?>, SpeciesData> species = fourLayers(helper);
        helper.assertFalse(
                EditRules.canColourFreely(drive, FULL_PERCENT, NublarConfig.editing().gates()),
                "the drive allows every colour");
        LayerColour swatch = LayerColour.of(blackWolfColour(helper));
        int from = sentTo(player).size();

        send(player, sequencer, wolfMix(WOLF_SHARE, Map.of(BASE, swatch)), species, 1);
        DinoData twice = wolfMix(WOLF_SHARE, Map.of(BASE, swatch, BELLY, swatch));
        send(player, sequencer, twice, species, 2);
        Map<VariantLayer, LayerColour> nudged = sequencer.getDinoData().layerColours();
        helper.assertValueEqual(nudged.get(BASE), swatch, "the untouched swatch");
        LayerColour belly = nudged.get(BELLY);
        helper.assertTrue(belly != null, "the belly has no colour");
        helper.assertValueEqual(
                belly.swatch(), Optional.of(swatch.rgb()), "the swatch of the moved colour");
        assertApart(helper, swatch, belly);

        send(player, sequencer, wolfMix(OTHER_WOLF_SHARE, nudged), species, 3);
        helper.assertValueEqual(
                sequencer.getDinoData().layerColours(), nudged, "the colours after another edit");

        DinoData alone = rexWith(nudged);
        send(player, sequencer, alone, species, 4);
        // The screen drops the colours that a candidate may not have, and sends the rest.
        BaseSpecies rex = BaseSpecies.of(EntityInit.TYRANNOSAURUS_REX.get(), species);
        DinoData cleared = EditRules.withoutLockedColours(alone, EditContext.of(drive, rex));
        helper.assertValueEqual(cleared.layerColours(), Map.of(), "the colours without the wolf");
        send(player, sequencer, cleared, species, 5);

        assertAnswers(
                helper,
                player,
                from,
                answer(player, 1, EditVerdict.OK, ""),
                answer(player, 2, EditVerdict.OK, ""),
                answer(player, 3, EditVerdict.OK, ""),
                answer(player, 4, EditVerdict.COLOUR_LOCKED, ""),
                answer(player, 5, EditVerdict.OK, ""));
        helper.assertValueEqual(
                sequencer.getDinoData().layerColours(), Map.of(), "the stored colours");
        helper.succeed();
    }

    /** "Save preset" with two layers of one shade: the drive holds the two apart. */
    public static void aSavedPresetIsResolved(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, colourDrive(), rexWith(Map.of()));
        DinoData before = sequencer.getDinoData().copy();
        ServerPlayer player = openScreen(helper, sequencer);
        int from = sentTo(player).size();

        savePreset(player, sequencer, Map.of(BASE, BROWN, BELLY, BROWN), fourLayers(helper), 4);

        assertAnswers(helper, player, from, presetSaved(player, 4));
        Map<VariantLayer, LayerColour> saved = onlyPreset(helper, sequencer);
        helper.assertTrue(
                saved.containsKey(BASE) && saved.containsKey(BELLY), "the preset is " + saved);
        assertApart(helper, saved.get(BASE), saved.get(BELLY));
        helper.assertValueEqual(sequencer.getDinoData(), before, "the genome after the save");
        helper.succeed();
    }

    /**
     * A preset from before this rule has two layers of one shade. The screen puts its colours, and
     * no other, in place of those of the genome; the Apply moves one of the two and leaves the
     * preset on the drive as it is.
     */
    public static void aPresetUsedAgainIsNudgedAtApply(GameTestHelper helper) {
        Map<VariantLayer, LayerColour> old = Map.of(BASE, BROWN, BELLY, NEAR_BROWN);
        DriveData drive = colourDrive().withColourPreset(EntityInit.TYRANNOSAURUS_REX.get(), old);
        SequencerBlockEntity sequencer = place(helper, drive, rexWith(Map.of(BACK, GREEN)));
        ServerPlayer player = openScreen(helper, sequencer);
        int from = sentTo(player).size();

        DinoData wish = rexWith(onlyPreset(helper, sequencer));
        send(player, sequencer, wish, fourLayers(helper), 2);

        assertAnswers(helper, player, from, answer(player, 2, EditVerdict.OK, ""));
        Map<VariantLayer, LayerColour> stored = sequencer.getDinoData().layerColours();
        helper.assertValueEqual(stored.keySet(), old.keySet(), "the coloured layers");
        assertApart(helper, stored.get(BASE), stored.get(BELLY));
        helper.assertValueEqual(onlyPreset(helper, sequencer), old, "the preset on the drive");
        helper.succeed();
    }

    /**
     * An edit hides the layer's first colour, and the next view of the player's screen shows it.
     * The Sequencer saves it, another edit keeps it, the same colour again clears it, and another
     * base species starts with none.
     */
    public static void anEditStoresTheOldColourAsHidden(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, colourDrive(), rexWith(Map.of()));
        ServerPlayer player = openScreen(helper, sequencer);
        send(player, sequencer, rexWith(Map.of(BASE, BROWN)), SpeciesRegistry::get, 1);
        assertHidden(helper, sequencer.hiddenColours(), Map.of(), "after the first colour");

        int from = sentTo(player).size();
        send(player, sequencer, rexWith(Map.of(BASE, GREEN)), SpeciesRegistry::get, 2);
        Map<VariantLayer, Integer> brown = Map.of(BASE, BROWN.rgb());
        assertHidden(helper, sequencer.hiddenColours(), brown, "after the second colour");
        player.containerMenu.broadcastChanges();
        List<EditViewPayload> views = payloads(player, from, EditViewPayload.class);
        helper.assertFalse(views.isEmpty(), "the edit sent no view");
        assertHidden(helper, views.getLast().hidden(), brown, "in the view");

        send(player, sequencer, rexWith(Map.of(BASE, BLUE)), SpeciesRegistry::get, 3);
        assertHidden(helper, sequencer.hiddenColours(), brown, "after the third colour");
        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = sequencer.saveWithFullMetadata(registries);
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        sequencer.getBlockPos(), sequencer.getBlockState(), saved, registries);
        helper.assertTrue(loaded instanceof SequencerBlockEntity, "the save loaded as " + loaded);
        HiddenColours kept = ((SequencerBlockEntity) loaded).hiddenColours();
        assertHidden(helper, kept, brown, "after a save and a load");

        send(player, sequencer, rexWith(Map.of(BASE, BROWN)), SpeciesRegistry::get, 4);
        assertHidden(helper, sequencer.hiddenColours(), Map.of(), "at the first colour again");

        send(player, sequencer, rexWith(Map.of(BASE, BLUE)), SpeciesRegistry::get, 5);
        assertHidden(helper, sequencer.hiddenColours(), brown, "before another base");
        DinoData raptor = new DinoData();
        raptor.setBaseDino(EntityInit.VELOCIRAPTOR.get());
        raptor.setBasePercentage(FULL_PERCENT);
        sequencer.setDinoData(raptor);
        assertHidden(helper, sequencer.hiddenColours(), Map.of(), "of another base");
        helper.succeed();
    }

    /**
     * An edited genome goes from the Sequencer through the syringe, the Egg Printer and the
     * Incubator to a hatched Tyrannosaurus. The run holds the hidden colours of Begin: an edit
     * during the run, and a save and a load, change nothing in the syringe. The animal holds the
     * hidden colour and saves it. The update tag of the Sequencer and the synced data of the animal
     * hold none; only the view for the player at the screen does ({@code EditViewPayload}). The
     * first edit cleared the belly, so the hatch rolls it, and the animal has no hidden colour
     * there.
     */
    public static void hiddenColoursReachTheAnimalAndNoTracker(GameTestHelper helper) {
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        EggPrinterBlockEntity printer = readyPrinter(helper);
        insertDrive(sequencer, colourDrive());
        sequencer.setDinoData(rexWith(Map.of(BASE, BROWN, BELLY, BLUE)));
        BaseSpecies rex = BaseSpecies.of(EntityInit.TYRANNOSAURUS_REX.get(), SpeciesRegistry::get);
        helper.assertValueEqual(
                sequencer.applyEdit(rexWith(Map.of(BASE, GREEN)), rex), EditVerdict.OK, "the edit");
        Map<VariantLayer, Integer> both = Map.of(BASE, BROWN.rgb(), BELLY, BLUE.rgb());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    helper.assertTrue(sequencer.beginSynthesis(null, rex), "Begin was refused");
                    EditVerdict verdict = sequencer.applyEdit(rexWith(Map.of(BASE, BROWN)), rex);
                    helper.assertValueEqual(verdict, EditVerdict.OK, "the edit during the run");
                    assertHidden(
                            helper,
                            sequencer.hiddenColours(),
                            Map.of(BELLY, BLUE.rgb()),
                            "of the Edit data after the second edit");
                    assertOnlyTheSaveHas(helper, sequencer, RUN_HIDDEN_KEY);
                    reload(helper, sequencer, sequencerSave(helper, sequencer));
                })
                .thenWaitUntil(() -> assertSyringeMade(helper, sequencer))
                .thenExecute(() -> {
                    ItemStack syringe =
                            sequencer.removeItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, 1);
                    assertHidden(helper, HiddenColours.of(syringe), both, "on the syringe");
                    helper.assertFalse(
                            sequencerSave(helper, sequencer).toString().contains(RUN_HIDDEN_KEY),
                            "the Sequencer keeps the hidden colours of a run that is over");
                    printer.setItem(EggPrinterBlockEntity.SLOT_EMBRYO_INPUT, syringe);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                printer.getItem(EggPrinterBlockEntity.SLOT_EGG_OUTPUT)
                                        .is(ItemInit.UNINCUBATED_EGG.get()),
                                "the Egg Printer made no egg"))
                .thenExecute(() -> {
                    ItemStack printed =
                            printer.removeItem(EggPrinterBlockEntity.SLOT_EGG_OUTPUT, 1);
                    Dinosaur baby = hatch(helper, incubated(helper, printed, both));
                    // A morph, which is rare, rolls no layer and keeps both.
                    boolean isMorph = baby.getDinoData().variation().morph() != Morph.NONE;
                    assertHatchlingHolds(helper, baby, isMorph ? both : Map.of(BASE, BROWN.rgb()));
                    // Clears this drive's waiting hatches from the shared ledger.
                    HatchLedger.of(helper.getLevel()).collect(driveIn(sequencer));
                })
                .thenSucceed();
    }

    /**
     * A syringe hides the colours of its own genome only. A drive that refuses the stored gene edit
     * makes Begin print a clean genome, and that syringe hides nothing, while the Edit data keeps
     * its hidden colour. A run of a save from before F1.6 has no genome of its own: it takes the
     * Edit data at its end, with its hidden colours. A mix with less base than the least share
     * prints with its donor cut (D919), and keeps the colours and the hidden ones.
     */
    public static void aSyringeHidesTheColoursOfItsOwnGenome(GameTestHelper helper) {
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        EntityType<?> type = EntityInit.TYRANNOSAURUS_REX.get();
        BaseSpecies rex = BaseSpecies.of(type, SpeciesRegistry::get);
        DinoData edited = rexWith(Map.of(BASE, GREEN));
        edited.setGeneValue(GeneInit.SPEED.get(), 1);
        sequencer.setDinoData(rexWith(Map.of(BASE, BROWN)));
        sequencer.setDinoData(edited);
        DNAData least = fullSample(type);
        least.setDnaPercentage(NublarConfig.editing().gates().cloneThreshold() / FULL_PERCENT);
        insertDrive(sequencer, DriveData.EMPTY.withSample(least).withId(UUID.randomUUID()));
        ItemStack nextEmbryo = sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT).copy();
        Map<VariantLayer, Integer> brown = Map.of(BASE, BROWN.rgb());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() ->
                        helper.assertTrue(sequencer.beginSynthesis(null, rex), "Begin was refused"))
                .thenWaitUntil(() -> assertSyringeMade(helper, sequencer))
                .thenExecute(() -> {
                    ItemStack clean =
                            sequencer.removeItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, 1);
                    helper.assertValueEqual(
                            DinoData.fromStack(clean).layerColours(),
                            Map.of(),
                            "the colours of the clean genome");
                    assertHidden(helper, HiddenColours.of(clean), Map.of(), "on the clean syringe");
                    assertHidden(helper, sequencer.hiddenColours(), brown, "of the Edit data");
                    sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, nextEmbryo);
                })
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot start again"))
                .thenExecute(() -> {
                    helper.assertTrue(sequencer.beginSynthesis(null, rex), "Begin was refused");
                    CompoundTag old = sequencerSave(helper, sequencer);
                    helper.assertTrue(old.contains(RUN_GENOME_KEY), "the run saved no genome");
                    old.remove(RUN_GENOME_KEY);
                    old.getCompoundOrEmpty(ADDED_KEYS).remove(RUN_HIDDEN_KEY);
                    reload(helper, sequencer, old);
                })
                .thenWaitUntil(() -> assertSyringeMade(helper, sequencer))
                .thenExecute(() -> {
                    ItemStack syringe =
                            sequencer.removeItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, 1);
                    assertHidden(
                            helper, HiddenColours.of(syringe), brown, "on the old run's syringe");
                    SequencerMachine.rigSynthesis(sequencer);
                    insertDrive(sequencer, colourDrive().withSample(fullWolf()));
                    sequencer.setDinoData(wolfMix(LARGE_WOLF_SHARE, Map.of(BASE, BROWN)));
                    sequencer.setDinoData(wolfMix(LARGE_WOLF_SHARE, Map.of(BASE, GREEN)));
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(sequencer.canSynth(), "cannot start the mix"))
                .thenExecute(() ->
                        helper.assertTrue(sequencer.beginSynthesis(null, rex), "Begin was refused"))
                .thenWaitUntil(() -> assertSyringeMade(helper, sequencer))
                .thenExecute(() -> {
                    ItemStack cut = sequencer.removeItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, 1);
                    int floor = NublarConfig.editing().gates().baseMinShare();
                    helper.assertValueEqual(
                            DinoData.fromStack(cut),
                            wolfMix(FULL_PERCENT - floor, Map.of(BASE, GREEN))
                                    .withSourceDrive(driveIn(sequencer).id().orElseThrow()),
                            "the genome of the mix below the floor");
                    assertHidden(helper, HiddenColours.of(cut), brown, "on the syringe of the mix");
                })
                .thenSucceed();
    }

    /**
     * The update tags of the Sequencer, the Incubator and the Egg Printer go to every player near
     * them: none holds the hidden colours of a stack or of the Edit data, and each save does.
     */
    public static void noBlockUpdateTagHoldsAHiddenColour(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, colourDrive(), rexWith(Map.of(BASE, BROWN)));
        sequencer.setDinoData(rexWith(Map.of(BASE, GREEN)));
        sequencer.setItem(
                SequencerMachine.SLOT_SYNTHESIS_OUTPUT, stackHiding(ItemInit.SYRINGE.get(), BROWN));
        IncubatorBlockEntity incubator =
                placeMachine(
                        helper, BlockInit.INCUBATOR.get(), INCUBATOR, IncubatorBlockEntity.class);
        incubator.setItem(EGG_SLOT, stackHiding(ItemInit.UNINCUBATED_EGG.get(), BROWN));
        // An installed part is the player's whole stack, so it can have the component too.
        // No container: the two container upgrades are plain items, which the Incubator takes from
        // nobody and cannot read.
        incubator.setBulbStack(stackHiding(ItemInit.HOT_BULB.get(), BROWN));
        incubator.setTankStack(stackHiding(ItemInit.IRON_PLANT_TANK.get(), BROWN));
        incubator.setNestStack(stackHiding(ItemInit.INCUBATOR_NEST.get(), BROWN));
        incubator.setLidStack(stackHiding(ItemInit.INCUBATOR_LID.get(), BROWN));
        incubator.setBaseStack(stackHiding(ItemInit.INCUBATOR_ARM_BASE.get(), BROWN));
        incubator.setArmStack(stackHiding(ItemInit.INCUBATOR_ARM.get(), BROWN));
        EggPrinterBlockEntity printer =
                placeMachine(
                        helper, BlockInit.EGG_PRINTER.get(), PRINTER, EggPrinterBlockEntity.class);
        printer.setItem(
                EggPrinterBlockEntity.SLOT_EMBRYO_INPUT,
                stackHiding(ItemInit.SYRINGE.get(), BROWN));
        printer.setItem(
                EggPrinterBlockEntity.SLOT_EGG_OUTPUT,
                stackHiding(ItemInit.UNINCUBATED_EGG.get(), BROWN));

        for (BlockEntity machine : List.of(sequencer, incubator, printer)) {
            assertOnlyTheSaveHas(helper, machine, HIDDEN_COMPONENT);
        }
        assertHidden(
                helper,
                HiddenColours.of(incubator.getItem(EGG_SLOT)),
                Map.of(BASE, BROWN.rgb()),
                "on the egg after its update tag");
        helper.succeed();
    }

    /** Two eggs of one genome stack only when they hide the same colours. */
    public static void twoEggsWithUnequalHiddenColoursDoNotStack(GameTestHelper helper) {
        Item egg = ItemInit.INCUBATED_EGG.get();
        var slots = new SimpleContainer(2);
        slots.addItem(stackHiding(egg, BROWN));
        slots.addItem(stackHiding(egg, GREEN));
        helper.assertValueEqual(slots.getItem(0).getCount(), 1, "the eggs that hide brown");
        helper.assertValueEqual(slots.getItem(1).getCount(), 1, "the eggs that hide green");

        slots.addItem(stackHiding(egg, GREEN));
        helper.assertValueEqual(slots.getItem(0).getCount(), 1, "the eggs that hide brown");
        helper.assertValueEqual(slots.getItem(1).getCount(), 2, "the equal eggs");
        helper.succeed();
    }

    /**
     * An animal with hidden colours loads with them. A save without the key, as every save from
     * before it, loads with none, and an animal that hides none writes no key.
     */
    public static void anAnimalSavedWithoutHiddenColoursLoadsWithNone(GameTestHelper helper) {
        Dinosaur animal =
                EntityInit.TYRANNOSAURUS_REX
                        .get()
                        .create(helper.getLevel(), EntitySpawnReason.LOAD);
        helper.assertTrue(animal != null, "no Tyrannosaurus was made");
        helper.assertFalse(saved(helper, animal).contains(HIDDEN_KEY), "none wrote the key");

        Map<VariantLayer, Integer> brown = Map.of(BASE, BROWN.rgb());
        animal.setHiddenColours(new HiddenColours(brown));
        CompoundTag tag = saved(helper, animal);
        assertHidden(helper, loaded(helper, animal, tag).hiddenColours(), brown, "of the save");

        tag.remove(HIDDEN_KEY);
        assertHidden(
                helper, loaded(helper, animal, tag).hiddenColours(), Map.of(), "of an old save");
        helper.succeed();
    }

    // The way of a genome to the animal

    /** Places an Egg Printer that prints in 10 ticks; with its sensor no egg cracks. */
    private static EggPrinterBlockEntity readyPrinter(GameTestHelper helper) {
        EggPrinterBlockEntity printer =
                placeMachine(
                        helper, BlockInit.EGG_PRINTER.get(), PRINTER, EggPrinterBlockEntity.class);
        printer.getEnergyStorage().setEnergy(printer.getEnergyStorage().getCapacity());
        printer.setSensor(new ItemStack(ItemInit.LEVELING_SENSOR.get()));
        printer.setChip(new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        printer.setItem(
                EggPrinterBlockEntity.SLOT_BONEMEAL_INPUT,
                new ItemStack(Items.BONE_MEAL, BONE_MEAL_COUNT));
        return printer;
    }

    private static void assertSyringeMade(GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertTrue(
                SyringeItem.isDinoEmbryo(sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)),
                "synthesis made no dinosaur-embryo syringe");
    }

    /** Fails unless the save of a machine has {@code key} and its update tag no hidden colour. */
    private static void assertOnlyTheSaveHas(
            GameTestHelper helper, BlockEntity machine, String key) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        String name = machine.getClass().getSimpleName();
        CompoundTag update = machine.getUpdateTag(registries);
        helper.assertFalse(
                update.toString().contains(HIDDEN_KEY),
                "the update tag of " + name + " holds hidden colours: " + update);
        CompoundTag saved = machine.saveWithFullMetadata(registries);
        helper.assertTrue(saved.toString().contains(key), "the save of " + name + " has no " + key);
    }

    private static CompoundTag sequencerSave(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        return sequencer.saveWithFullMetadata(helper.getLevel().registryAccess());
    }

    /** Loads a save into the same Sequencer: a run in it goes on. */
    private static void reload(
            GameTestHelper helper, SequencerBlockEntity sequencer, CompoundTag save) {
        sequencer.loadWithComponents(
                TagValueInput.create(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), save));
    }

    /** Incubates the egg at once and returns it; fails unless it keeps {@code hidden}. */
    private static ItemStack incubated(
            GameTestHelper helper, ItemStack egg, Map<VariantLayer, Integer> hidden) {
        assertHidden(helper, HiddenColours.of(egg), hidden, "on the printed egg");
        IncubatorBlockEntity incubator =
                placeMachine(
                        helper, BlockInit.INCUBATOR.get(), INCUBATOR, IncubatorBlockEntity.class);
        incubator.setItem(EGG_SLOT, egg);
        helper.assertValueEqual(incubator.finishRunsNow(), 1, "the eggs that were incubated");
        ItemStack done = incubator.removeItem(EGG_SLOT, 1);
        helper.assertTrue(done.is(ItemInit.INCUBATED_EGG.get()), "the Incubator made " + done);
        assertHidden(helper, HiddenColours.of(done), hidden, "on the incubated egg");
        return done;
    }

    private static Dinosaur hatch(GameTestHelper helper, ItemStack egg) {
        Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(EGG_POS));
        PlacedEggEntity placed =
                EggTestSupport.sureEgg(
                        PlacedEggEntity.place(helper.getLevel(), position, egg).orElseThrow());
        helper.assertValueEqual(placed.completeHatchNow(), HatchResult.HATCHED, "the egg hatch");
        List<? extends Dinosaur> animals = helper.getEntities(EntityInit.TYRANNOSAURUS_REX.get());
        helper.assertValueEqual(animals.size(), 1, "the hatchlings");
        return animals.getFirst();
    }

    /** Fails unless the baby holds and saves {@code hidden} and no synced value of it does. */
    private static void assertHatchlingHolds(
            GameTestHelper helper, Dinosaur baby, Map<VariantLayer, Integer> hidden) {
        assertHidden(helper, baby.hiddenColours(), hidden, "of the hatchling");
        Dinosaur reloaded = loaded(helper, baby, saved(helper, baby));
        assertHidden(helper, reloaded.hiddenColours(), hidden, "of the hatchling after a load");

        DinoData genome = baby.getDinoData();
        helper.assertValueEqual(genome.layerColour(BASE), GREEN, "the colour that it shows");
        String synced = DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow().toString();
        helper.assertFalse(synced.contains("hidden"), "the synced genome is " + synced);
        List<SynchedEntityData.DataValue<?>> values = baby.getEntityData().getNonDefaultValues();
        helper.assertTrue(values != null, "the hatchling syncs nothing");
        for (SynchedEntityData.DataValue<?> value : values) {
            helper.assertFalse(
                    value.value() instanceof HiddenColours,
                    "the synced value " + value.id() + " is the hidden colours");
        }
    }

    private static CompoundTag saved(GameTestHelper helper, Dinosaur animal) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        animal.saveWithoutId(output);
        return output.buildResult();
    }

    /** Loads a save as an animal that is in no level. */
    private static Dinosaur loaded(GameTestHelper helper, Dinosaur animal, CompoundTag tag) {
        Entity loaded =
                EntityType.loadEntityRecursive(
                        animal.getType(),
                        tag,
                        helper.getLevel(),
                        EntitySpawnReason.LOAD,
                        entity -> entity);
        helper.assertTrue(loaded instanceof Dinosaur, "the animal loaded as " + loaded);
        return (Dinosaur) loaded;
    }

    /** One item with a Tyrannosaurus genome that hides a colour on its base. */
    private static ItemStack stackHiding(Item item, LayerColour hidden) {
        ItemStack stack = new ItemStack(item);
        rexWith(Map.of(BASE, BLUE)).saveTo(stack);
        new HiddenColours(Map.of(BASE, hidden.rgb())).saveTo(stack);
        return stack;
    }

    private static void assertHidden(
            GameTestHelper helper,
            HiddenColours actual,
            Map<VariantLayer, Integer> expected,
            String where) {
        helper.assertValueEqual(actual.byLayer(), expected, "the hidden colours " + where);
    }

    // The screen and its packets

    private static void send(
            ServerPlayer player,
            SequencerBlockEntity sequencer,
            DinoData wish,
            Function<EntityType<?>, SpeciesData> species,
            int number) {
        new UpdateEditInfoPacket(wish, sequencer.getBlockPos(), sequencer.viewVersion(), number)
                .handle(player, species);
    }

    private static void savePreset(
            ServerPlayer player,
            SequencerBlockEntity sequencer,
            Map<VariantLayer, LayerColour> colours,
            Function<EntityType<?>, SpeciesData> species,
            int number) {
        int menuId = player.containerMenu.containerId;
        new SaveColourPresetPacket(menuId, colours, sequencer.viewVersion(), number)
                .handle(player, species);
    }

    private static EditAnswerPayload answer(
            ServerPlayer player, int number, EditVerdict verdict, String detail) {
        return new EditAnswerPayload(
                player.containerMenu.containerId,
                EditAnswerPayload.Request.EDIT,
                number,
                verdict,
                detail);
    }

    private static EditAnswerPayload presetSaved(ServerPlayer player, int number) {
        return new EditAnswerPayload(
                player.containerMenu.containerId,
                EditAnswerPayload.Request.PRESET,
                number,
                EditVerdict.OK,
                "");
    }

    /** Fails unless the answers sent after the first {@code from} packets are {@code expected}. */
    private static void assertAnswers(
            GameTestHelper helper, ServerPlayer player, int from, EditAnswerPayload... expected) {
        helper.assertValueEqual(
                payloads(player, from, EditAnswerPayload.class),
                List.of(expected),
                "the answers to the player");
    }

    private static <T extends CustomPacketPayload> List<T> payloads(
            ServerPlayer player, int from, Class<T> kind) {
        List<Packet<?>> sent = sentTo(player);
        List<T> found = new ArrayList<>();
        for (Packet<?> packet : sent.subList(from, sent.size())) {
            if (packet instanceof ClientboundCustomPayloadPacket custom
                    && kind.isInstance(custom.payload())) {
                found.add(kind.cast(custom.payload()));
            }
        }
        return found;
    }

    private static List<Packet<?>> sentTo(ServerPlayer player) {
        return ((MachineFrameworkGameTests.RecordingPacketListener) player.connection).sent();
    }

    private static ServerPlayer openScreen(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        Services.PLATFORM.openMenu(player, sequencer, sequencer.getBlockPos());
        helper.assertTrue(
                player.containerMenu instanceof SequencerMenu,
                "the screen did not open: " + player.containerMenu);
        return player;
    }

    // The machines, the drives and the genomes

    private static SequencerBlockEntity place(
            GameTestHelper helper, DriveData drive, DinoData genome) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        insertDrive(sequencer, drive);
        sequencer.setDinoData(genome);
        return sequencer;
    }

    /** Places an Egg Printer or an Incubator with its item, as a creative player does. */
    private static <T extends BlockEntity> T placeMachine(
            GameTestHelper helper, Block block, BlockPos core, Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
        BlockPos floor = helper.absolutePos(core.below());
        BlockHitResult top =
                new BlockHitResult(
                        Vec3.atCenterOf(floor).relative(Direction.UP, 0.5),
                        Direction.UP,
                        floor,
                        false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
        return helper.getBlockEntity(core, type);
    }

    private static void insertDrive(SequencerBlockEntity sequencer, DriveData drive) {
        ItemStack stack = new ItemStack(ItemInit.HARD_DRIVE.get());
        drive.saveTo(stack);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, stack);
    }

    private static DriveData driveIn(SequencerBlockEntity sequencer) {
        return DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
    }

    private static Map<VariantLayer, LayerColour> onlyPreset(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        List<Map<VariantLayer, LayerColour>> presets =
                driveIn(sequencer).colourPresets(EntityInit.TYRANNOSAURUS_REX.get());
        helper.assertValueEqual(presets.size(), 1, "the presets on the drive");
        return presets.getFirst();
    }

    /** All the Tyrannosaurus DNA and every fish colour: the drive allows each colour. */
    private static DriveData colourDrive() {
        CompoundTag saved = new CompoundTag();
        saved.store("fish_colours", DyeColor.CODEC.listOf(), EditRules.colourNeeds());
        return DriveData.CODEC
                .parse(NbtOps.INSTANCE, saved)
                .getOrThrow()
                .withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                .withId(UUID.randomUUID());
    }

    /** All the Tyrannosaurus and Black Wolf DNA and no fish colour: the colour gene is locked. */
    private static DriveData wolfDrive() {
        return DriveData.EMPTY
                .withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()))
                .withSample(fullWolf())
                .withId(UUID.randomUUID());
    }

    private static DNAData fullWolf() {
        DNAData wolf = fullSample(EntityTypes.WOLF);
        wolf.setVariant(BLACK_WOLF);
        return wolf;
    }

    private static DNAData fullSample(EntityType<?> type) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1D);
        return sample;
    }

    /** The first colour of the Black Wolf's coat, read from the loaded gene data itself. */
    private static int blackWolfColour(GameTestHelper helper) {
        List<Integer> colours = GeneTable.current().of(EntityTypes.WOLF).colors().get("black");
        helper.assertTrue(
                colours != null && !colours.isEmpty(), "the wolf has no coat named black");
        return colours.getFirst();
    }

    private static DinoData rexWith(Map<VariantLayer, LayerColour> colours) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityInit.TYRANNOSAURUS_REX.get());
        genome.setBasePercentage(FULL_PERCENT);
        return genome.withLayerColours(colours);
    }

    /** A Tyrannosaurus with {@code share} percent of Black Wolf and these colours. */
    private static DinoData wolfMix(double share, Map<VariantLayer, LayerColour> colours) {
        DinoData genome = rexWith(colours);
        genome.setBasePercentage(FULL_PERCENT - share);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, BLACK_WOLF), share);
        return genome;
    }

    /**
     * The species records with four plain layers of one painted colour on the Tyrannosaurus, in the
     * order base, belly, back and pattern, so two equal colours on two layers also look equal.
     */
    private static Function<EntityType<?>, SpeciesData> fourLayers(
            GameTestHelper helper, SpeciesData.ColourLink... links) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        SpeciesData record = SpeciesRegistry.records().get(rex);
        helper.assertTrue(record != null, "no loaded Tyrannosaurus record");
        SpeciesData.Look look = record.look();
        SpeciesData changed =
                new SpeciesData(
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
                                look.variants(),
                                List.of(layer(BASE), layer(BELLY), layer(BACK), layer(PATTERN)),
                                SpeciesData.Look.DEFAULT_COLOUR_RANGE,
                                List.of(),
                                List.of(links)),
                        record.carriedOver(),
                        record.body(),
                        record.mouth(),
                        record.bodyProfile());
        return type -> type == rex ? changed : SpeciesRegistry.get(type);
    }

    private static Palette.Layer layer(VariantLayer key) {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(20, 60),
                        new InclusiveRange<>(30, 60),
                        10);
        return new Palette.Layer(
                key,
                Optional.empty(),
                List.of(palette),
                Optional.empty(),
                Optional.of(new Palette.Median(40, 45)));
    }

    private static double minDifference() {
        return NublarConfig.colours().gates().minDifference();
    }

    /** How far apart two colours look on two layers of {@link #fourLayers}. */
    private static double distance(LayerColour one, LayerColour other) {
        Palette.Layer layer = layer(BASE);
        return ColourDistance.deltaE00(
                LayerTint.drawn(one, layer, null), LayerTint.drawn(other, layer, null));
    }

    private static void assertApart(GameTestHelper helper, LayerColour one, LayerColour other) {
        double distance = distance(one, other);
        helper.assertTrue(
                distance >= minDifference(), one + " and " + other + " are at " + distance);
    }
}
