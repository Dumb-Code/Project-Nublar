package net.dumbcode.projectnublar.gametest.gene;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.ColourTrialResult;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.block.entity.SequencerMenu.ColourButton;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.network.c2s.ColourButtonPayload;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.s2c.ColourTrialPayload;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the colour buttons and the colour presets on the server (F1.5 Task 11): a mock
 * server player opens the Sequencer's screen, and sends Natural, Random, Reset and "Save preset" to
 * the handlers of their payloads, as the loader does on the server thread. The Sequencer's genome
 * is a Tyrannosaurus; its drive holds all the Tyrannosaurus DNA and, for the colour gene, a sample
 * of every fish colour or of none. Run a test with {@code /test run projectnublar:<name>}, where
 * the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code anaturalrollleavesthegenomeunchanged}
 *   <li>{@code arollwiththecolourgenelockedisrefused}
 *   <li>{@code resetgivesthespeciesdefault}
 *   <li>{@code asavedpresetisonthedriveunderitsspecies}
 *   <li>{@code asavedpresetleavesthegenomeunchanged}
 *   <li>{@code apresetwiththecolourgenelockedisrefused}
 *   <li>{@code acopieddrivehasthesamepresets}
 *   <li>{@code arollonanotherdriveisforacleananimal}
 *   <li>{@code apresetonanotherdriveisunderitsowndinosaur}
 *   <li>{@code arollisforthedinosaurthatthepageshows}
 *   <li>{@code apresetisunderthedinosaurthatthepageshows}
 *   <li>{@code onitsowndrivethestoreddinosaurdecides}
 * </ul>
 */
public final class ColourButtonGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final double FULL_PERCENT = 100D;

    /** Presses of Natural for one sex: a coin for the sex would give the other one in them. */
    private static final int ROLLS_OF_ONE_SEX = 10;

    /** The drive save's key of the sampled fish colours. */
    private static final String FISH_COLOURS_KEY = "fish_colours";

    /** A colour on the Tyrannosaurus' base layer, which both sexes have. */
    private static final Map<VariantLayer, LayerColour> GREEN_BASE =
            Map.of(VariantLayer.ownSet("base"), LayerColour.of(0x3A5F2B));

    private ColourButtonGameTests() {
        throw new AssertionError("No ColourButtonGameTests instances");
    }

    /**
     * Natural sends a try of the Tyrannosaurus palettes to the player who pressed, and the
     * Sequencer's genome stays as it was.
     */
    public static void aNaturalRollLeavesTheGenomeUnchanged(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData before = sequencer.getDinoData().copy();

        ColourTrialPayload trial =
                trialOfPress(
                        helper, player, ColourButton.NATURAL, EntityInit.TYRANNOSAURUS_REX.get());

        helper.assertValueEqual(trial.result(), ColourTrialResult.NATURAL, "the try's result");
        helper.assertValueEqual(
                trial.containerId(), player.containerMenu.containerId, "the try's menu id");
        helper.assertTrue(!trial.colours().isEmpty(), "Natural rolled no colour");
        assertUnchanged(helper, sequencer, before, "Natural");
        helper.succeed();
    }

    /**
     * Natural and Random with a drive that has not isolated the colour gene answer {@code LOCKED}
     * with no colour, and change nothing.
     */
    public static void aRollWithTheColourGeneLockedIsRefused(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneLocked());
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData before = sequencer.getDinoData().copy();

        for (ColourButton button : List.of(ColourButton.NATURAL, ColourButton.RANDOM)) {
            ColourTrialPayload trial =
                    trialOfPress(helper, player, button, EntityInit.TYRANNOSAURUS_REX.get());
            helper.assertValueEqual(trial.result(), ColourTrialResult.LOCKED, button + " result");
            helper.assertValueEqual(trial.colours(), Map.of(), button + " colours");
            assertUnchanged(helper, sequencer, before, button.name());
        }
        helper.succeed();
    }

    /**
     * Reset answers the species default, every layer unset (no colour), while the genome keeps the
     * colour it has: the try waits for Apply.
     */
    public static void resetGivesTheSpeciesDefault(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        sequencer.setDinoData(rexGenome().withLayerColours(GREEN_BASE));
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData before = sequencer.getDinoData().copy();

        ColourTrialPayload trial =
                trialOfPress(
                        helper, player, ColourButton.RESET, EntityInit.TYRANNOSAURUS_REX.get());

        helper.assertValueEqual(trial.result(), ColourTrialResult.RESET, "the try's result");
        helper.assertValueEqual(trial.colours(), Map.of(), "the try's colours");
        assertUnchanged(helper, sequencer, before, "Reset");
        helper.succeed();
    }

    /** A saved preset is on the drive in the slot under the base species, and under no other. */
    public static void aSavedPresetIsOnTheDriveUnderItsSpecies(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        ServerPlayer player = openScreen(helper, sequencer);

        savePreset(player, EntityInit.TYRANNOSAURUS_REX.get(), GREEN_BASE);

        DriveData drive = driveIn(sequencer);
        helper.assertValueEqual(
                drive.colourPresets(EntityInit.TYRANNOSAURUS_REX.get()),
                List.of(GREEN_BASE),
                "the Tyrannosaurus presets");
        helper.assertValueEqual(
                drive.colourPresets(EntityInit.VELOCIRAPTOR.get()),
                List.of(),
                "the Velociraptor presets");
        helper.succeed();
    }

    /** A saved preset never changes the genome. */
    public static void aSavedPresetLeavesTheGenomeUnchanged(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        ServerPlayer player = openScreen(helper, sequencer);
        DinoData before = sequencer.getDinoData().copy();

        savePreset(player, EntityInit.TYRANNOSAURUS_REX.get(), GREEN_BASE);

        helper.assertValueEqual(
                driveIn(sequencer).colourPresets(EntityInit.TYRANNOSAURUS_REX.get()).size(),
                1,
                "the saved presets");
        assertUnchanged(helper, sequencer, before, "a saved preset");
        helper.succeed();
    }

    /** With the colour gene not isolated on the drive, "Save preset" changes nothing. */
    public static void aPresetWithTheColourGeneLockedIsRefused(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneLocked());
        ServerPlayer player = openScreen(helper, sequencer);
        DriveData before = driveIn(sequencer);

        savePreset(player, EntityInit.TYRANNOSAURUS_REX.get(), GREEN_BASE);

        helper.assertValueEqual(driveIn(sequencer), before, "the drive");
        helper.succeed();
    }

    /** A copy of a drive with a preset has the same preset: a shared drive shares them (D584). */
    public static void aCopiedDriveHasTheSamePresets(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        ServerPlayer player = openScreen(helper, sequencer);
        savePreset(player, EntityInit.TYRANNOSAURUS_REX.get(), GREEN_BASE);

        ItemStack copy = sequencer.getItem(SequencerMachine.SLOT_STORAGE).copy();

        helper.assertValueEqual(
                DriveData.fromStack(copy).colourPresets(EntityInit.TYRANNOSAURUS_REX.get()),
                List.of(GREEN_BASE),
                "the copy's presets");
        helper.succeed();
    }

    /**
     * The edits belong to their drive, a female Tyrannosaurus here. On its own drive Random colours
     * the layers of a female. On another drive with all the Tyrannosaurus DNA the animal has no sex
     * pick, so Random colours the layers of both sexes. On a drive with Velociraptor DNA alone
     * Random and Natural are for a Velociraptor. No press changes the stored edits.
     */
    public static void aRollOnAnotherDriveIsForACleanAnimal(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        DriveData own = rexDriveWithColourGeneIsolated();
        SequencerBlockEntity sequencer = place(helper, own);
        DinoData edited = femaleOf(own);
        sequencer.setDinoData(edited.copy());
        ServerPlayer player = openScreen(helper, sequencer);
        Set<VariantLayer> female = colourLayers(rex, GenderChoice.FEMALE);
        Set<VariantLayer> both = colourLayers(rex, GenderChoice.RANDOM);
        helper.assertTrue(
                !female.equals(both), "a female has every layer: the test proves nothing");

        helper.assertValueEqual(
                layersOfPress(helper, player, ColourButton.RANDOM, rex), female, "its own drive");
        insertDrive(sequencer, rexDriveWithColourGeneIsolated());
        helper.assertValueEqual(
                layersOfPress(helper, player, ColourButton.RANDOM, rex), both, "another drive");
        insertDrive(sequencer, withColourGeneIsolated(fullDrive(raptor)));
        Set<VariantLayer> ofRaptor = colourLayers(raptor, GenderChoice.RANDOM);
        helper.assertValueEqual(
                layersOfPress(helper, player, ColourButton.RANDOM, raptor),
                ofRaptor,
                "a drive with no Tyrannosaurus");
        Set<VariantLayer> natural = layersOfPress(helper, player, ColourButton.NATURAL, raptor);
        helper.assertTrue(
                !natural.isEmpty() && ofRaptor.containsAll(natural),
                "Natural of a Velociraptor coloured " + natural);
        assertUnchanged(helper, sequencer, edited, "a press");
        helper.succeed();
    }

    /**
     * "Save preset" while the stored edits, a Tyrannosaurus, are of another drive. A drive with all
     * the Tyrannosaurus DNA has the preset under the Tyrannosaurus. A drive with Velociraptor DNA
     * alone has it under the Velociraptor, whose colours the Edit tab shows. The stored edits do
     * not change.
     */
    public static void aPresetOnAnotherDriveIsUnderItsOwnDinosaur(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        DriveData own = rexDriveWithColourGeneIsolated();
        SequencerBlockEntity sequencer = place(helper, own);
        DinoData edited = femaleOf(own);
        sequencer.setDinoData(edited.copy());
        ServerPlayer player = openScreen(helper, sequencer);

        for (EntityType<?> type : List.of(rex, raptor)) {
            insertDrive(sequencer, withColourGeneIsolated(fullDrive(type)));
            savePreset(player, type, GREEN_BASE);
            DriveData drive = driveIn(sequencer);
            for (EntityType<?> species : List.of(rex, raptor)) {
                helper.assertValueEqual(
                        drive.colourPresets(species),
                        species == type ? List.of(GREEN_BASE) : List.of(),
                        "the presets of " + species + " on a drive of " + type);
            }
        }
        assertUnchanged(helper, sequencer, edited, "a saved preset");
        helper.succeed();
    }

    /**
     * The stored edits, a Tyrannosaurus, are of another drive, and the drive in the slot has a
     * Triceratops and a Velociraptor. Random and Natural are for the one that the player's page
     * shows, also the second by id. A press that names a dinosaur which is not on the drive, or an
     * animal that is no dinosaur, gets no colour try. The page has no sex pick, so Natural rolls
     * the colours of the sex that the preview draws. No press changes the edits or the drive.
     */
    public static void aRollIsForTheDinosaurThatThePageShows(GameTestHelper helper) {
        EntityType<?> triceratops = EntityInit.TRICERATOPS.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        DinoData edited = femaleOf(driveIn(sequencer));
        sequencer.setDinoData(edited.copy());
        insertDrive(sequencer, withColourGeneIsolated(fullDrive(triceratops, raptor)));
        ServerPlayer player = openScreen(helper, sequencer);
        DriveData drive = driveIn(sequencer);
        helper.assertTrue(
                !colourLayers(triceratops, GenderChoice.RANDOM)
                        .equals(colourLayers(raptor, GenderChoice.RANDOM)),
                "both dinosaurs have the same layers: the test proves nothing");

        for (EntityType<?> shown : List.of(triceratops, raptor)) {
            Set<VariantLayer> layers = colourLayers(shown, GenderChoice.RANDOM);
            helper.assertValueEqual(
                    layersOfPress(helper, player, ColourButton.RANDOM, shown),
                    layers,
                    "Random with the page on " + shown);
            Set<VariantLayer> natural = layersOfPress(helper, player, ColourButton.NATURAL, shown);
            helper.assertTrue(
                    !natural.isEmpty() && layers.containsAll(natural),
                    "Natural of " + shown + " coloured " + natural);
        }
        for (Gender sex : Gender.values()) {
            Map<VariantLayer, LayerColour> ofSex =
                    CloneRoll.rollNatural(SpeciesRegistry.get(raptor), sex, RandomSource.create(0));
            for (int roll = 0; roll < ROLLS_OF_ONE_SEX; roll++) {
                ColourTrialPayload trial = press(player, ColourButton.NATURAL, raptor, sex);
                helper.assertTrue(trial != null, "Natural sent no colour try for a " + sex);
                helper.assertValueEqual(
                        trial.colours().keySet(), ofSex.keySet(), "the layers of a " + sex);
            }
        }
        for (EntityType<?> forged : List.of(EntityInit.TYRANNOSAURUS_REX.get(), EntityTypes.PIG)) {
            for (ColourButton button : List.of(ColourButton.NATURAL, ColourButton.RANDOM)) {
                helper.assertTrue(
                        press(player, button, forged) == null,
                        button + " answered for " + forged + ", which the drive cannot make");
            }
        }
        assertUnchanged(helper, sequencer, edited, "a press");
        helper.assertValueEqual(driveIn(sequencer), drive, "the drive after the presses");
        helper.succeed();
    }

    /**
     * "Save preset" on the same two drives as {@link #aRollIsForTheDinosaurThatThePageShows}: the
     * preset is under the Velociraptor that the page shows, the second dinosaur by id, and under no
     * other. A save that names a dinosaur which is not on the drive, or an animal that is no
     * dinosaur, is refused with its reason and changes nothing.
     */
    public static void aPresetIsUnderTheDinosaurThatThePageShows(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> triceratops = EntityInit.TRICERATOPS.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        DinoData edited = femaleOf(driveIn(sequencer));
        sequencer.setDinoData(edited.copy());
        insertDrive(sequencer, withColourGeneIsolated(fullDrive(triceratops, raptor)));
        ServerPlayer player = openScreen(helper, sequencer);
        DriveData before = driveIn(sequencer);

        helper.assertValueEqual(
                savePreset(player, rex, GREEN_BASE),
                EditVerdict.BASE_BELOW_CLONE_THRESHOLD,
                "the answer for a dinosaur that is not on the drive");
        helper.assertValueEqual(
                savePreset(player, EntityTypes.PIG, GREEN_BASE),
                EditVerdict.BASE_NOT_DINOSAUR,
                "the answer for a Pig");
        helper.assertValueEqual(driveIn(sequencer), before, "the drive after refused saves");

        helper.assertValueEqual(
                savePreset(player, raptor, GREEN_BASE), EditVerdict.OK, "the answer to the save");
        DriveData drive = driveIn(sequencer);
        helper.assertValueEqual(
                drive.colourPresets(raptor), List.of(GREEN_BASE), "the Velociraptor presets");
        for (EntityType<?> other : List.of(rex, triceratops)) {
            helper.assertValueEqual(
                    drive.colourPresets(other), List.of(), "the presets of " + other);
        }
        assertUnchanged(helper, sequencer, edited, "a save");
        helper.succeed();
    }

    /**
     * The edits, a female Tyrannosaurus, are of the drive in the slot, which has a Velociraptor
     * too. The stored dinosaur decides: Random colours a female Tyrannosaurus and the preset is
     * under the Tyrannosaurus. A press and a save that name the Velociraptor are refused, and
     * neither dinosaur gets a preset.
     */
    public static void onItsOwnDriveTheStoredDinosaurDecides(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        DriveData own = withColourGeneIsolated(fullDrive(rex, raptor));
        SequencerBlockEntity sequencer = place(helper, own);
        DinoData edited = femaleOf(own);
        sequencer.setDinoData(edited.copy());
        ServerPlayer player = openScreen(helper, sequencer);

        DriveData before = driveIn(sequencer);
        for (ColourButton button : ColourButton.values()) {
            helper.assertTrue(
                    press(player, button, raptor) == null, button + " answered for a Velociraptor");
        }
        helper.assertValueEqual(
                savePreset(player, raptor, GREEN_BASE),
                EditVerdict.STALE_VIEW,
                "the answer to a save for the Velociraptor");
        helper.assertValueEqual(driveIn(sequencer), before, "the drive after the refused save");

        helper.assertValueEqual(
                layersOfPress(helper, player, ColourButton.RANDOM, rex),
                colourLayers(rex, GenderChoice.FEMALE),
                "the layers that Random coloured");
        helper.assertValueEqual(
                savePreset(player, rex, GREEN_BASE), EditVerdict.OK, "the answer to the save");

        DriveData drive = driveIn(sequencer);
        helper.assertValueEqual(
                drive.colourPresets(rex), List.of(GREEN_BASE), "the Tyrannosaurus presets");
        helper.assertValueEqual(drive.colourPresets(raptor), List.of(), "the Velociraptor presets");
        assertUnchanged(helper, sequencer, edited, "a request");
        helper.succeed();
    }

    /** A female Tyrannosaurus that a player edited on this drive. */
    private static DinoData femaleOf(DriveData drive) {
        return rexGenome()
                .withGenderChoice(GenderChoice.FEMALE, true)
                .withSourceDrive(drive.id().orElseThrow());
    }

    /** The colour layers that an animal of the species and the gender choice can have. */
    private static Set<VariantLayer> colourLayers(EntityType<?> type, GenderChoice choice) {
        BaseSpecies species = BaseSpecies.of(type, SpeciesRegistry::get);
        Set<VariantLayer> layers = new HashSet<>();
        for (BaseSpecies.ColourLayer layer : species.colourLayers()) {
            if (species.isColourLayer(layer.key(), choice)) {
                layers.add(layer.key());
            }
        }
        return layers;
    }

    /**
     * A drive with all the Tyrannosaurus DNA, an id and no fish colour: the colour gene is locked.
     */
    private static DriveData rexDriveWithColourGeneLocked() {
        return fullDrive(EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** A drive with all the DNA of each of the species and an id. */
    private static DriveData fullDrive(EntityType<?>... types) {
        DriveData drive = DriveData.EMPTY.withId(UUID.randomUUID());
        for (EntityType<?> type : types) {
            DNAData sample = new DNAData();
            sample.setEntityType(type);
            sample.setDnaPercentage(1D);
            drive = drive.withSample(sample);
        }
        return drive;
    }

    /** {@link #rexDriveWithColourGeneLocked} with the colour gene isolated. */
    private static DriveData rexDriveWithColourGeneIsolated() {
        return withColourGeneIsolated(rexDriveWithColourGeneLocked());
    }

    /**
     * The drive with a sample of every fish colour that the colour gene needs, written into its
     * save as a sequenced tropical fish leaves it: the colour gene is isolated.
     */
    private static DriveData withColourGeneIsolated(DriveData drive) {
        CompoundTag saved =
                (CompoundTag) DriveData.CODEC.encodeStart(NbtOps.INSTANCE, drive).getOrThrow();
        ListTag colours = new ListTag();
        for (DyeColor colour : EditRules.colourNeeds()) {
            colours.add(StringTag.valueOf(colour.getSerializedName()));
        }
        saved.put(FISH_COLOURS_KEY, colours);
        return DriveData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
    }

    /** Places a Sequencer with a Tyrannosaurus genome and a Hard Drive that holds {@code drive}. */
    private static SequencerBlockEntity place(GameTestHelper helper, DriveData drive) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        insertDrive(sequencer, drive);
        sequencer.setDinoData(rexGenome());
        return sequencer;
    }

    private static void insertDrive(SequencerBlockEntity sequencer, DriveData drive) {
        ItemStack stack = new ItemStack(ItemInit.HARD_DRIVE.get());
        drive.saveTo(stack);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, stack);
    }

    /** A Tyrannosaurus at 100 % share with no donor and no edit. */
    private static DinoData rexGenome() {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        DinoData genome = new DinoData();
        genome.setBaseDino(rex);
        genome.setBasePercentage(FULL_PERCENT);
        return genome;
    }

    /** A player opens the Sequencer's screen on the server, as a use on the machine does. */
    private static ServerPlayer openScreen(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        Services.PLATFORM.openMenu(player, sequencer, sequencer.getBlockPos());
        helper.assertTrue(
                player.containerMenu instanceof SequencerMenu,
                "the screen did not open: " + player.containerMenu);
        return player;
    }

    /**
     * Presses a colour button with the page on a dinosaur, and returns the colour try that the
     * server sent for it; fails when it sent none.
     */
    private static ColourTrialPayload trialOfPress(
            GameTestHelper helper, ServerPlayer player, ColourButton button, EntityType<?> shown) {
        ColourTrialPayload trial = press(player, button, shown);
        helper.assertTrue(trial != null, button + " sent no colour try");
        return trial;
    }

    /** The layers that the colour try of a press colours ({@link #trialOfPress}). */
    private static Set<VariantLayer> layersOfPress(
            GameTestHelper helper, ServerPlayer player, ColourButton button, EntityType<?> shown) {
        return trialOfPress(helper, player, button, shown).colours().keySet();
    }

    /**
     * Runs the server handler of a colour button's payload for {@code player}, as the loader does.
     * The player has the Sequencer's menu open ({@link #openScreen}).
     *
     * @return the colour try that the server sent the player for this press, or null for none
     */
    private static @Nullable ColourTrialPayload press(
            ServerPlayer player, ColourButton button, EntityType<?> shown) {
        return press(player, button, shown, Gender.FEMALE);
    }

    /** As the other method, with the sex that the preview of the page draws. */
    private static @Nullable ColourTrialPayload press(
            ServerPlayer player, ColourButton button, EntityType<?> shown, Gender shownSex) {
        int sentBefore = sentTo(player).size();
        new ColourButtonPayload(player.containerMenu.containerId, button, shown, shownSex)
                .handle(player);
        return lastSent(player, sentBefore, ColourTrialPayload.class);
    }

    /**
     * Runs the "Save preset" packet's server handler for {@code player}, as the loader does, with
     * the Sequencer's view version now (F1.5b Task 16). The player has the Sequencer's menu open
     * ({@link #openScreen}).
     *
     * @return the verdict that the server sent the player for this save, or null for none
     */
    private static @Nullable EditVerdict savePreset(
            ServerPlayer player, EntityType<?> shown, Map<VariantLayer, LayerColour> colours) {
        int sentBefore = sentTo(player).size();
        SequencerMenu menu = (SequencerMenu) player.containerMenu;
        int version = ((SequencerBlockEntity) menu.machine()).viewVersion();
        new SaveColourPresetPacket(menu.containerId, shown, colours, version, 1)
                .handle(player, SpeciesRegistry::get);
        EditAnswerPayload answer = lastSent(player, sentBefore, EditAnswerPayload.class);
        return answer == null ? null : answer.verdict();
    }

    private static List<Packet<?>> sentTo(ServerPlayer player) {
        return ((MachineFrameworkGameTests.RecordingPacketListener) player.connection).sent();
    }

    /** The last payload of a type that the player got after the first {@code from} packets. */
    private static <T extends CustomPacketPayload> @Nullable T lastSent(
            ServerPlayer player, int from, Class<T> type) {
        List<Packet<?>> sent = sentTo(player);
        T last = null;
        for (Packet<?> packet : sent.subList(from, sent.size())) {
            if (packet instanceof ClientboundCustomPayloadPacket custom
                    && type.isInstance(custom.payload())) {
                last = type.cast(custom.payload());
            }
        }
        return last;
    }

    private static DriveData driveIn(SequencerBlockEntity sequencer) {
        return DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
    }

    /** Fails unless the Sequencer's genome equals {@code before}, a copy taken before the press. */
    private static void assertUnchanged(
            GameTestHelper helper, SequencerBlockEntity sequencer, DinoData before, String action) {
        helper.assertTrue(
                sequencer.getDinoData().equals(before),
                action + " changed the genome to " + sequencer.getDinoData());
    }
}
