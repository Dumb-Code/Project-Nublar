package net.dumbcode.projectnublar.gametest.gene;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.ColourTrialResult;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.s2c.ColourTrialPayload;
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
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * GameTests of the colour buttons and the colour presets on the server (F1.5 Task 11): a mock
 * server player opens the Sequencer's screen, presses Natural, Random or Reset through the menu
 * button route, and sends "Save preset" to the packet's handler, as the loader does on the server
 * thread. The Sequencer's genome is a Tyrannosaurus; its drive holds all the Tyrannosaurus DNA and,
 * for the colour gene, a sample of every fish colour or of none. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case:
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
 * </ul>
 */
public final class ColourButtonGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final double FULL_PERCENT = 100D;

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
                trialOfPress(helper, player, SequencerMenu.MenuButton.COLOUR_NATURAL);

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

        for (SequencerMenu.MenuButton button :
                List.of(
                        SequencerMenu.MenuButton.COLOUR_NATURAL,
                        SequencerMenu.MenuButton.COLOUR_RANDOM)) {
            ColourTrialPayload trial = trialOfPress(helper, player, button);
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
                trialOfPress(helper, player, SequencerMenu.MenuButton.COLOUR_RESET);

        helper.assertValueEqual(trial.result(), ColourTrialResult.RESET, "the try's result");
        helper.assertValueEqual(trial.colours(), Map.of(), "the try's colours");
        assertUnchanged(helper, sequencer, before, "Reset");
        helper.succeed();
    }

    /** A saved preset is on the drive in the slot under the base species, and under no other. */
    public static void aSavedPresetIsOnTheDriveUnderItsSpecies(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        ServerPlayer player = openScreen(helper, sequencer);

        savePreset(player, GREEN_BASE);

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

        savePreset(player, GREEN_BASE);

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

        savePreset(player, GREEN_BASE);

        helper.assertValueEqual(driveIn(sequencer), before, "the drive");
        helper.succeed();
    }

    /** A copy of a drive with a preset has the same preset: a shared drive shares them (D584). */
    public static void aCopiedDriveHasTheSamePresets(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, rexDriveWithColourGeneIsolated());
        ServerPlayer player = openScreen(helper, sequencer);
        savePreset(player, GREEN_BASE);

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

        SequencerMenu.MenuButton random = SequencerMenu.MenuButton.COLOUR_RANDOM;
        helper.assertValueEqual(
                trialOfPress(helper, player, random).colours().keySet(), female, "its own drive");
        insertDrive(sequencer, rexDriveWithColourGeneIsolated());
        helper.assertValueEqual(
                trialOfPress(helper, player, random).colours().keySet(), both, "another drive");
        insertDrive(sequencer, withColourGeneIsolated(fullDrive(raptor)));
        Set<VariantLayer> ofRaptor = colourLayers(raptor, GenderChoice.RANDOM);
        helper.assertValueEqual(
                trialOfPress(helper, player, random).colours().keySet(),
                ofRaptor,
                "a drive with no Tyrannosaurus");
        Set<VariantLayer> natural =
                trialOfPress(helper, player, SequencerMenu.MenuButton.COLOUR_NATURAL)
                        .colours()
                        .keySet();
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
            savePreset(player, GREEN_BASE);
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

    /** A drive with all the DNA of one species and an id. */
    private static DriveData fullDrive(EntityType<?> type) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1D);
        return DriveData.EMPTY.withSample(sample).withId(UUID.randomUUID());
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
     * Presses a button of the open menu, as the vanilla button packet reaches the server, and
     * returns the last colour try that the server sent the player for this press. A try sent before
     * the press does not count; fails when the press sent none.
     */
    private static ColourTrialPayload trialOfPress(
            GameTestHelper helper, ServerPlayer player, SequencerMenu.MenuButton button) {
        List<Packet<?>> sent =
                ((MachineFrameworkGameTests.RecordingPacketListener) player.connection).sent();
        int sentBefore = sent.size();
        player.connection.handleContainerButtonClick(
                new ServerboundContainerButtonClickPacket(
                        player.containerMenu.containerId, button.getId()));
        ColourTrialPayload last = null;
        for (Packet<?> packet : sent.subList(sentBefore, sent.size())) {
            if (packet instanceof ClientboundCustomPayloadPacket custom
                    && custom.payload() instanceof ColourTrialPayload trial) {
                last = trial;
            }
        }
        helper.assertTrue(last != null, button + " sent no colour try");
        return last;
    }

    /**
     * Runs the "Save preset" packet's server handler for {@code player}, as the loader does, with
     * the Sequencer's view version now (F1.5b Task 16). The player has the Sequencer's menu open
     * ({@link #openScreen}).
     */
    private static void savePreset(ServerPlayer player, Map<VariantLayer, LayerColour> colours) {
        SequencerMenu menu = (SequencerMenu) player.containerMenu;
        int version = ((SequencerBlockEntity) menu.machine()).viewVersion();
        new SaveColourPresetPacket(menu.containerId, colours, version, 1)
                .handle(player, SpeciesRegistry::get);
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
