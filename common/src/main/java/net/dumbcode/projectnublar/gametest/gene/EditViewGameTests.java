package net.dumbcode.projectnublar.gametest.gene;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.ColourPresets;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.colour.EditViews;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * GameTests of the Edit tab's view (F1.5b Task 16, D927): the server refuses an edit or a "Save
 * preset" that the screen made on older data with {@link EditVerdict#STALE_VIEW}, and answers each
 * request that reaches its Sequencer to the sender alone, with the request's number. A mock server
 * player opens the Sequencer's screen and runs the packets' handlers, as the loader does on the
 * server thread. Each test reads the view version and sends in one step, so the steps of other
 * tests cannot come between. Run a test with {@code /test run projectnublar:<name>}, where the name
 * is the method name in lower case:
 *
 * <ul>
 *   <li>{@code awishofanoldversionisrefusedandgetstheview}
 *   <li>{@code astalerefusalsyncsthegenomeandtheretryisstored}
 *   <li>{@code awishofanotherdriveisrefusedalsoonthenewview}
 *   <li>{@code apresetofanoldversionisrefused}
 *   <li>{@code twoeditsinarowbothpass}
 *   <li>{@code otherdrivedataraisetheversion}
 *   <li>{@code thesequencersowndrivewritesdonot}
 *   <li>{@code adatareloadandaconfigreloadraiseit}
 *   <li>{@code theanswergoestothesenderonly}
 *   <li>{@code oftwoplayersthelasteditwins}
 *   <li>{@code anoversizeddonororgenemapfailsthedecode}
 *   <li>{@code thegenelistfitsitsbound}
 * </ul>
 */
public final class EditViewGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final double FULL_PERCENT = 100D;

    /** Two speed edits inside the slider range at full DNA, 10 % by default. */
    private static final int SMALL_EDIT = 5;

    private static final int SMALLER_EDIT = 3;

    /** Ticks for the syncs of a change to go out: more than the machine's sync delay. */
    private static final int SYNC_SETTLE_TICKS = 5;

    /** The version of a screen with no view, which the server always refuses. */
    private static final int NO_VIEW = -1;

    /** The ticks from the command's end of a run to its result: the machine's next tick. */
    private static final int END_TICKS = 1;

    /** A colour on the Tyrannosaurus' base layer, which both sexes have. */
    private static final Map<VariantLayer, LayerColour> GREEN_BASE =
            Map.of(VariantLayer.ownSet("base"), LayerColour.of(0x3A5F2B));

    /** The keys of the saved genome's donor and gene compounds, as 1.20.1 wrote them. */
    private static final String DONORS_KEY = "entityPercentages";

    private static final String GENES_KEY = "genes";

    private EditViewGameTests() {
        throw new AssertionError("No EditViewGameTests instances");
    }

    /**
     * The drive is swapped after the screen saw the Sequencer: the wish of the old version is
     * refused with its number, the genome equals the one before, and the sender gets the new drive
     * and then the new view.
     */
    public static void aWishOfAnOldVersionIsRefusedAndGetsTheView(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, speedDrive());
        ServerPlayer player = openScreen(helper, sequencer);
        int seen = sequencer.viewVersion();
        DriveData swapped = speedDrive();
        insertDrive(sequencer, swapped);
        DinoData before = sequencer.getDinoData().copy();
        int from = sentTo(player).size();

        send(player, sequencer, speedEdit(SMALL_EDIT), seen, 3);

        assertAnswers(helper, player, from, answer(player, 3, EditVerdict.STALE_VIEW));
        assertUnchanged(helper, sequencer, before);
        List<EditViewPayload> views = payloads(player, from, EditViewPayload.class);
        helper.assertFalse(views.isEmpty(), "the refusal sent no view");
        helper.assertValueEqual(
                views.getLast(),
                new EditViewPayload(menuId(player), sequencer.viewVersion()),
                "the view sent after the refusal");
        assertDriveBeforeView(helper, player, from, swapped);
        helper.succeed();
    }

    /**
     * A stale refusal sends the genome again, so a screen that waits for its sent candidate lets
     * go; the same wish on the new view, with no change of the machine between, is stored.
     */
    public static void aStaleRefusalSyncsTheGenomeAndTheRetryIsStored(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, speedDrive());
        ServerPlayer player = openScreen(helper, sequencer);
        int seen = sequencer.viewVersion();
        DriveData swapped = speedDrive();
        insertDrive(sequencer, swapped);
        DinoData wish = speedEdit(SMALL_EDIT);
        int[] syncsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SYNC_SETTLE_TICKS,
                        () -> {
                            syncsBefore[0] = sequencer.syncsSent();
                            DinoData before = sequencer.getDinoData().copy();
                            send(player, sequencer, wish, seen, 1);
                            assertUnchanged(helper, sequencer, before);
                        })
                .thenExecuteAfter(
                        SYNC_SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    sequencer.syncsSent() > syncsBefore[0],
                                    "the stale refusal sent no sync of the genome");
                            int from = sentTo(player).size();
                            send(player, sequencer, wish, sequencer.viewVersion(), 2);
                            assertAnswers(helper, player, from, answer(player, 2, EditVerdict.OK));
                            assertStored(helper, sequencer, swapped, wish);
                        })
                .thenSucceed();
    }

    /**
     * A wish that names its drive, as one made from stored edits does, is of that drive. With
     * another drive in the slot it is refused with {@link EditVerdict#STALE_VIEW}, also when the
     * screen sends it with the new view, and the stored edits stay. The same wish with no drive, or
     * with the drive in the slot, is stored.
     */
    public static void aWishOfAnotherDriveIsRefusedAlsoOnTheNewView(GameTestHelper helper) {
        DriveData first = speedDrive();
        SequencerBlockEntity sequencer = place(helper, first);
        ServerPlayer player = openScreen(helper, sequencer);
        send(player, sequencer, speedEdit(SMALL_EDIT), sequencer.viewVersion(), 1);
        DinoData stored = sequencer.getDinoData().copy();
        DriveData second = speedDrive();
        insertDrive(sequencer, second);
        int from = sentTo(player).size();

        DinoData late = speedEdit(SMALLER_EDIT).withSourceDrive(first.id().orElseThrow());
        send(player, sequencer, late, sequencer.viewVersion(), 2);
        assertAnswers(helper, player, from, answer(player, 2, EditVerdict.STALE_VIEW));
        assertUnchanged(helper, sequencer, stored);

        DinoData own = speedEdit(SMALLER_EDIT).withSourceDrive(second.id().orElseThrow());
        for (DinoData wish : List.of(speedEdit(SMALL_EDIT), own)) {
            from = sentTo(player).size();
            send(player, sequencer, wish, sequencer.viewVersion(), 3);
            assertAnswers(helper, player, from, answer(player, 3, EditVerdict.OK));
            assertStored(helper, sequencer, second, wish);
        }
        helper.succeed();
    }

    /**
     * The drive is swapped between the send of "Save preset" and its handling, and both drives
     * allow the preset: it is refused, and neither drive holds it. The new drive reaches the player
     * before the new view, so a retry on that view is made on the new drive.
     */
    public static void aPresetOfAnOldVersionIsRefused(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, colourDrive().withId(UUID.randomUUID()));
        ServerPlayer player = openScreen(helper, sequencer);
        int seen = sequencer.viewVersion();
        ItemStack first = sequencer.removeItem(SequencerMachine.SLOT_STORAGE, 1);
        DriveData second = colourDrive().withId(UUID.randomUUID());
        insertDrive(sequencer, second);
        BaseSpecies rex = BaseSpecies.of(EntityInit.TYRANNOSAURUS_REX.get(), SpeciesRegistry::get);
        for (DriveData drive : List.of(DriveData.fromStack(first), driveIn(sequencer))) {
            helper.assertValueEqual(
                    ColourPresets.check(GREEN_BASE, EditContext.of(drive, rex)),
                    EditVerdict.OK,
                    "the preset check of a drive");
        }
        int from = sentTo(player).size();

        new SaveColourPresetPacket(
                        menuId(player), EntityInit.TYRANNOSAURUS_REX.get(), GREEN_BASE, seen, 4)
                .handle(player, SpeciesRegistry::get);

        assertAnswers(
                helper,
                player,
                from,
                new EditAnswerPayload(
                        menuId(player),
                        EditAnswerPayload.Request.PRESET,
                        4,
                        EditVerdict.STALE_VIEW,
                        ""));
        helper.assertValueEqual(
                presets(DriveData.fromStack(first)), List.of(), "the presets of the drive out");
        helper.assertValueEqual(
                presets(driveIn(sequencer)), List.of(), "the presets of the drive in the slot");
        assertDriveBeforeView(helper, player, from, second);
        helper.succeed();
    }

    /** Two edits of one view pass with their own numbers; an accepted edit keeps the version. */
    public static void twoEditsInARowBothPass(GameTestHelper helper) {
        DriveData drive = speedDrive();
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer player = openScreen(helper, sequencer);
        int version = sequencer.viewVersion();
        int from = sentTo(player).size();
        DinoData second = speedEdit(SMALLER_EDIT);

        send(player, sequencer, speedEdit(SMALL_EDIT), version, 1);
        send(player, sequencer, second, version, 2);

        assertAnswers(
                helper,
                player,
                from,
                answer(player, 1, EditVerdict.OK),
                answer(player, 2, EditVerdict.OK));
        assertStored(helper, sequencer, drive, second);
        helper.assertValueEqual(sequencer.viewVersion(), version, "the version after two edits");
        helper.succeed();
    }

    /**
     * Drive data that the Sequencer did not write raise the version: a swapped drive, and a
     * finished sequencing run, which writes its sample onto the drive by itself. That run adds the
     * sample and nothing else to a drive with no id, not even an id, so the page knows the drive
     * again and keeps the player's colour try.
     */
    public static void otherDriveDataRaiseTheVersion(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        sequencer.definition().rig().accept(sequencer);
        int beforeSwap = sequencer.viewVersion();
        DriveData withNoId = DriveData.EMPTY.withSample(fullSample(EntityTypes.PIG));
        insertDrive(sequencer, withNoId);
        helper.assertTrue(sequencer.viewVersion() > beforeSwap, "a swapped drive raised nothing");
        int beforeRun = sequencer.viewVersion();
        DNAData sample = DNAData.fromStack(sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT));

        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                MachineCommand.finishRuns(
                                        helper.getLevel(), helper.absolutePos(MASTER)),
                                OptionalInt.of(1),
                                "the runs that the command moved"))
                .thenExecuteAfter(
                        END_TICKS,
                        () -> {
                            helper.assertTrue(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty()
                                            && driveIn(sequencer)
                                                            .speciesHundredths(
                                                                    EntityInit.TYRANNOSAURUS_REX
                                                                            .get())
                                                    > 0,
                                    "the sample is not on the drive");
                            helper.assertValueEqual(
                                    driveIn(sequencer),
                                    withNoId.withSample(sample),
                                    "the drive after the run, as the colour try knows it");
                            helper.assertTrue(
                                    sequencer.viewVersion() > beforeRun,
                                    "a finished sample raised nothing");
                        })
                .thenSucceed();
    }

    /**
     * The Sequencer's own writes onto the drive keep the version: the drive's id at a screen
     * opening, a saved preset and the hatch news.
     */
    public static void theSequencersOwnDriveWritesDoNot(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, colourDrive());
        int version = sequencer.viewVersion();

        ServerPlayer player = openScreen(helper, sequencer);
        helper.assertTrue(driveIn(sequencer).hasId(), "the opened screen named no drive");
        helper.assertValueEqual(sequencer.viewVersion(), version, "the version after the id");

        int from = sentTo(player).size();
        new SaveColourPresetPacket(
                        menuId(player), EntityInit.TYRANNOSAURUS_REX.get(), GREEN_BASE, version, 1)
                .handle(player, SpeciesRegistry::get);
        helper.assertValueEqual(
                payloads(player, from, EditAnswerPayload.class).getFirst().verdict(),
                EditVerdict.OK,
                "the answer to the save");
        helper.assertValueEqual(presets(driveIn(sequencer)), List.of(GREEN_BASE), "the presets");
        helper.assertValueEqual(sequencer.viewVersion(), version, "the version after the preset");

        UUID id = driveIn(sequencer).id().orElseThrow();
        HatchLedger.recordHatch(helper.getLevel(), rexWish().withSourceDrive(id));
        sequencer.setChanged();
        helper.assertValueEqual(
                driveIn(sequencer).hatched(EntityInit.TYRANNOSAURUS_REX.get()),
                1,
                "the hatches on the drive");
        helper.assertValueEqual(sequencer.viewVersion(), version, "the version after the hatch");
        helper.succeed();
    }

    /**
     * A load of the species data and a reload of the server file each raise the version. After a
     * load the view has the named variants of each dinosaur that the page can show ({@link
     * #assertAViewOfEachDinosaur}). The test replaces the species records, so it runs alone.
     */
    public static void aDataReloadAndAConfigReloadRaiseIt(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, speedDrive());
        int before = sequencer.viewVersion();

        SpeciesRegistry.replace(SpeciesRegistry.records());
        int afterData = sequencer.viewVersion();
        RuleReloads.changed();

        helper.assertTrue(afterData > before, "the species data load raised nothing");
        helper.assertTrue(sequencer.viewVersion() > afterData, "the file reload raised nothing");
        assertAViewOfEachDinosaur(helper, sequencer);
        helper.succeed();
    }

    /**
     * The edits, a Tyrannosaurus, are of the first drive. The drive in the slot has a Triceratops
     * and a Velociraptor, each with a named variant of its own: the view is of the Triceratops, the
     * first by id, and holds one of the Velociraptor, which a row of the Sequence tab gives. The
     * view on the first drive holds no other.
     */
    private static void assertAViewOfEachDinosaur(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        EntityType<?> triceratops = EntityInit.TRICERATOPS.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        DriveData first = driveIn(sequencer);
        sequencer.setDinoData(rexWish().withSourceDrive(first.id().orElseThrow()));
        DriveData second = DriveData.EMPTY.withId(UUID.randomUUID());
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        Map<EntityType<?>, SpeciesData> named = new HashMap<>(loaded);
        for (EntityType<?> type : List.of(triceratops, raptor)) {
            second = second.withSample(fullSample(type));
            SpeciesData record = loaded.get(type);
            SpeciesData.Look look = record.look().withNamedVariants(List.of(namedVariant(type)));
            named.put(type, record.withLook(look));
        }
        try {
            SpeciesRegistry.replace(named);
            insertDrive(sequencer, second);
            EditViewPayload view = EditViews.of(0, sequencer);
            helper.assertValueEqual(
                    view.namedVariants(),
                    List.of(namedVariant(triceratops)),
                    "the named variants of the view");
            helper.assertValueEqual(
                    view.others().keySet(), Set.of(raptor), "the other dinosaurs of the view");
            helper.assertValueEqual(
                    view.others().get(raptor).namedVariants(),
                    List.of(namedVariant(raptor)),
                    "the named variants of the other view");

            insertDrive(sequencer, first);
            helper.assertValueEqual(
                    EditViews.of(0, sequencer).others(), Map.of(), "others on the first drive");
        } finally {
            SpeciesRegistry.replace(loaded);
        }
    }

    /** A named variant of the base set with an id of the species. */
    private static NamedVariant namedVariant(EntityType<?> type) {
        return new NamedVariant(
                "of_" + EntityType.getKey(type).getPath(),
                VariantLayer.OWN_SET,
                Map.of(GeneInit.AGGRESSION.get(), 10D));
    }

    /**
     * Two players have the screen open: the sender gets the answer with its number, for an {@code
     * OK} and for a refusal, and the other player gets none.
     */
    public static void theAnswerGoesToTheSenderOnly(GameTestHelper helper) {
        SequencerBlockEntity sequencer = place(helper, speedDrive());
        ServerPlayer sender = openScreen(helper, sequencer);
        ServerPlayer other = openScreen(helper, sequencer);
        int senderFrom = sentTo(sender).size();
        int otherFrom = sentTo(other).size();

        send(sender, sequencer, speedEdit(SMALL_EDIT), sequencer.viewVersion(), 7);
        send(sender, sequencer, speedEdit(SMALLER_EDIT), NO_VIEW, 8);

        assertAnswers(
                helper,
                sender,
                senderFrom,
                answer(sender, 7, EditVerdict.OK),
                answer(sender, 8, EditVerdict.STALE_VIEW));
        assertAnswers(helper, other, otherFrom);
        helper.succeed();
    }

    /** Two players edit one view: both edits pass, and the Sequencer keeps the last one. */
    public static void ofTwoPlayersTheLastEditWins(GameTestHelper helper) {
        DriveData drive = speedDrive();
        SequencerBlockEntity sequencer = place(helper, drive);
        ServerPlayer first = openScreen(helper, sequencer);
        ServerPlayer second = openScreen(helper, sequencer);
        int firstFrom = sentTo(first).size();
        int secondFrom = sentTo(second).size();
        DinoData last = speedEdit(SMALLER_EDIT);

        send(first, sequencer, speedEdit(SMALL_EDIT), sequencer.viewVersion(), 1);
        send(second, sequencer, last, sequencer.viewVersion(), 1);

        assertAnswers(helper, first, firstFrom, answer(first, 1, EditVerdict.OK));
        assertAnswers(helper, second, secondFrom, answer(second, 1, EditVerdict.OK));
        assertStored(helper, sequencer, drive, last);
        helper.succeed();
    }

    /**
     * A wish with 17 donor entries or 65 gene entries fails the decode before its entries are
     * merged or dropped; 16 donor entries of one animal and 64 unknown genes decode.
     */
    public static void anOversizedDonorOrGeneMapFailsTheDecode(GameTestHelper helper) {
        CompoundTag wish = saved(rexWish());
        CompoundTag oneDonor = saved(withDonor(rexWish())).getCompoundOrEmpty(DONORS_KEY);
        Tag donor = oneDonor.get(oneDonor.keySet().iterator().next());

        assertDecode(helper, withDonors(wish, donor, DinoData.MAX_WISH_DONORS), true, "16 donors");
        assertDecode(
                helper, withDonors(wish, donor, DinoData.MAX_WISH_DONORS + 1), false, "17 donors");
        assertDecode(helper, withGenes(wish, DinoData.MAX_WISH_GENES), true, "64 genes");
        assertDecode(helper, withGenes(wish, DinoData.MAX_WISH_GENES + 1), false, "65 genes");
        helper.succeed();
    }

    /** Every gene of the mod fits in a wish's gene map. */
    public static void theGeneListFitsItsBound(GameTestHelper helper) {
        helper.assertTrue(
                GeneInit.getList().size() <= DinoData.MAX_WISH_GENES,
                "the mod has " + GeneInit.getList().size() + " genes, more than a wish holds");
        helper.succeed();
    }

    // Fixtures.

    /** Places a Sequencer with a Tyrannosaurus genome and a Hard Drive that holds {@code drive}. */
    private static SequencerBlockEntity place(GameTestHelper helper, DriveData drive) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        insertDrive(sequencer, drive);
        sequencer.setDinoData(rexWish());
        return sequencer;
    }

    private static void insertDrive(SequencerBlockEntity sequencer, DriveData drive) {
        ItemStack stack = new ItemStack(ItemInit.HARD_DRIVE.get());
        drive.saveTo(stack);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, stack);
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

    /** Runs the edit packet's server handler for {@code player}, as the loader does. */
    private static void send(
            ServerPlayer player,
            SequencerBlockEntity sequencer,
            DinoData wish,
            int viewVersion,
            int number) {
        new UpdateEditInfoPacket(wish, sequencer.getBlockPos(), viewVersion, number)
                .handle(player, SpeciesRegistry::get);
    }

    private static int menuId(ServerPlayer player) {
        return player.containerMenu.containerId;
    }

    /** The answer to an edit packet of {@code player}'s open menu. */
    private static EditAnswerPayload answer(ServerPlayer player, int number, EditVerdict verdict) {
        return new EditAnswerPayload(
                menuId(player), EditAnswerPayload.Request.EDIT, number, verdict, "");
    }

    /** Fails unless the answers to the player from the packet {@code from} on are these. */
    private static void assertAnswers(
            GameTestHelper helper, ServerPlayer player, int from, EditAnswerPayload... expected) {
        helper.assertValueEqual(
                payloads(player, from, EditAnswerPayload.class),
                List.of(expected),
                "the answers to the player");
    }

    /**
     * Fails unless the packets of a stale answer, from the packet {@code from} on, give the player
     * the slot with {@code drive} first, then the view, then the answer: packets keep their order,
     * so the view never stands for a drive that the screen does not have yet.
     */
    private static void assertDriveBeforeView(
            GameTestHelper helper, ServerPlayer player, int from, DriveData drive) {
        SequencerMenu menu = (SequencerMenu) player.containerMenu;
        List<Packet<?>> sent = sentTo(player);
        int slot = -1;
        int view = -1;
        int answer = -1;
        for (int i = from; i < sent.size(); i++) {
            Packet<?> packet = sent.get(i);
            if (slot < 0
                    && packet instanceof ClientboundContainerSetSlotPacket set
                    && set.getContainerId() == menu.containerId
                    && set.getSlot() == menu.storageSlot.index
                    && DriveData.fromStack(set.getItem()).id().equals(drive.id())) {
                slot = i;
            } else if (packet instanceof ClientboundCustomPayloadPacket custom) {
                view = view < 0 && custom.payload() instanceof EditViewPayload ? i : view;
                answer = answer < 0 && custom.payload() instanceof EditAnswerPayload ? i : answer;
            }
        }
        helper.assertTrue(slot >= from, "the refusal sent no slot with the new drive");
        helper.assertTrue(
                slot < view && view < answer,
                "the order is slot " + slot + ", view " + view + ", answer " + answer);
    }

    /** The packets sent to the mock player, which its connection records; the list is live. */
    private static List<Packet<?>> sentTo(ServerPlayer player) {
        return ((MachineFrameworkGameTests.RecordingPacketListener) player.connection).sent();
    }

    /** The payloads of one kind sent to the player from the packet {@code from} on, in order. */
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

    /** Fails unless the Sequencer's genome equals {@code before}, a copy taken before the wish. */
    private static void assertUnchanged(
            GameTestHelper helper, SequencerBlockEntity sequencer, DinoData before) {
        helper.assertTrue(
                sequencer.getDinoData().equals(before),
                "the stale wish changed the genome to " + sequencer.getDinoData());
    }

    /** The server stored {@code wish} with the drive's id. */
    private static void assertStored(
            GameTestHelper helper, SequencerBlockEntity sequencer, DriveData drive, DinoData wish) {
        helper.assertValueEqual(
                sequencer.getDinoData(),
                wish.withSourceDrive(drive.id().orElseThrow()),
                "the stored genome");
    }

    /** Decodes an edit packet with the wish {@code saved}; fails unless it decodes as told. */
    private static void assertDecode(
            GameTestHelper helper, CompoundTag saved, boolean decodes, String what) {
        RegistryFriendlyByteBuf buf =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        buf.writeNbt(saved);
        BlockPos.STREAM_CODEC.encode(buf, BlockPos.ZERO);
        buf.writeVarInt(0);
        buf.writeVarInt(1);
        boolean decoded;
        try {
            UpdateEditInfoPacket.STREAM_CODEC.decode(buf);
            decoded = true;
        } catch (DecoderException refused) {
            decoded = false;
        }
        helper.assertValueEqual(decoded, decodes, "the decode of a wish with " + what);
    }

    private static CompoundTag withDonors(CompoundTag wish, Tag donor, int count) {
        CompoundTag donors = new CompoundTag();
        for (int i = 0; i < count; i++) {
            donors.put("entity_" + i, donor.copy());
        }
        CompoundTag changed = wish.copy();
        changed.put(DONORS_KEY, donors);
        return changed;
    }

    /** The wish with {@code count} gene values of names that no gene has. */
    private static CompoundTag withGenes(CompoundTag wish, int count) {
        CompoundTag genes = new CompoundTag();
        for (int i = 0; i < count; i++) {
            genes.putDouble("no_such_gene_" + i, 1D);
        }
        CompoundTag changed = wish.copy();
        changed.put(GENES_KEY, genes);
        return changed;
    }

    private static CompoundTag saved(DinoData genome) {
        return (CompoundTag) DinoData.CODEC.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();
    }

    private static DinoData withDonor(DinoData genome) {
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 1D);
        return genome;
    }

    /** A Tyrannosaurus at 100 % share with no donor and no edit. */
    private static DinoData rexWish() {
        DinoData wish = new DinoData();
        wish.setBaseDino(EntityInit.TYRANNOSAURUS_REX.get());
        wish.setBasePercentage(FULL_PERCENT);
        return wish;
    }

    private static DinoData speedEdit(int percent) {
        DinoData wish = rexWish();
        wish.setGeneValue(GeneInit.SPEED.get(), percent);
        return wish;
    }

    /** All the Tyrannosaurus DNA, all the DNA of each speed donor and a new id. */
    private static DriveData speedDrive() {
        DriveData drive =
                DriveData.EMPTY.withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()));
        for (EntityType<?> donor : GeneTable.current().donors(GeneInit.SPEED.get())) {
            drive = drive.withSample(fullSample(donor));
        }
        return drive.withId(UUID.randomUUID());
    }

    /** All the Tyrannosaurus DNA and all the sequenced fish colours, with no id. */
    private static DriveData colourDrive() {
        CompoundTag saved = new CompoundTag();
        saved.store("fish_colours", DyeColor.CODEC.listOf(), EditRules.colourNeeds());
        return DriveData.CODEC
                .parse(NbtOps.INSTANCE, saved)
                .getOrThrow()
                .withSample(fullSample(EntityInit.TYRANNOSAURUS_REX.get()));
    }

    private static DNAData fullSample(EntityType<?> type) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1D);
        return sample;
    }

    private static DriveData driveIn(SequencerBlockEntity sequencer) {
        return DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
    }

    private static List<Map<VariantLayer, LayerColour>> presets(DriveData drive) {
        return drive.colourPresets(EntityInit.TYRANNOSAURUS_REX.get());
    }
}
