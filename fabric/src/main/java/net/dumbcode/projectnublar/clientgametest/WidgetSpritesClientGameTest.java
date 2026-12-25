package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.client.sequencer.screen.BeginButton;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.joml.Quaternionfc;
import org.lwjgl.glfw.GLFW;

/**
 * P8. The Sequencer's Nublar widget sprites on each tab that draws them.
 * <p>
 * {@code f15_t15_view_basic} shows the Edit tab as it opens, with the cyan line under "Basic", and
 * {@code f15_t15_view_advanced} the cyan line under "Advanced" after a click on it.
 * {@code f15_t16_rows} shows the Basic view's base row with its share slider and the glowing
 * "+ Add donor" row, {@code f15_t16_picker} the open animal picker with its glow, and
 * {@code f15_t16_donor_added} the cow's donor row after a pick, with the message.
 * {@code f15_t17_preview_fit} shows the whole Brachiosaurus in the preview beside the player,
 * {@code f15_t17_preview_zoom} its zoom of 3x under the pointer with the "Zoom 3x" chip, the hint
 * and the Inspect button, {@code f15_t17_preview_inspect} the Inspect view over the page, and
 * {@code f15_t17_preview_censored} the black animal under the static at 20 % DNA.
 * {@code f110_p08_scroll_normal} and {@code f110_p08_scroll_highlight} show the species list of the
 * SSD beside its info card, with its normal thumb and its ribbed thumb on hover.
 * {@code f110_p08_synthesis_normal} and {@code f110_p08_synthesis_highlight}: the Synthesis
 * tab's Begin button at rest and under the pointer.
 * {@code f14_t15_tab_hover} shows the white hover light on the Edit tab under the pointer.
 * {@code f14_t15_narrow_330} and {@code f14_t15_narrow_320} show the 320 px narrow frame in a
 * window 330 and 320 GUI pixels wide, with the status bar inside the window.
 * {@code f14_t15_wide_scale_1} and {@code f14_t15_wide_scale_3} show the wide frame at GUI scales 1
 * and 3.
 * {@code f14_t16_popup_outline} shows the outline growing from the sample slot over the dimmed
 * page, with no dialog yet. {@code f14_t16_popup} shows the titled dialog and inventory after
 * the outline arrives. The frame of the click is checked in the outline's time: a frame that came
 * too late opens the pop-up again, at most five times. After a pop-up closes by a click outside
 * its frame, and after one closes by a tab change with the keyboard, the page's controls work
 * again (F1.4c P17): a click on another species row selects it (the card shows its diet with the
 * pointer away); the drive's tooltip shows over its page slot; a click on the sample's page slot
 * opens its pop-up again; every widget of the two tabs that was active before the first pop-up
 * opened is active again; and on the Edit tab, which the click on its tab shows, a click on the
 * other view label moves the cyan line under that label.
 * {@code f14_t16_next_drive} shows the empty Sequencer: the glow and the label on the drive slot,
 * the faint icons and the "Insert a drive" chip.
 * {@code f14_p02_full_entry} shows a sample whose entry is full already, during a synthesis: the
 * glow on its slot, the "Already at 100%" chip and no sign of a run.
 * {@code f14_t16_run} shows the chip of a run with no glow, and {@code f14_t16_message} the event
 * message of a drive that gained DNA. {@code f14_t16_message_part} shows the same message while it
 * is covered again from its top edge down.
 * {@code f14_t17_no_drive} shows the Sequence tab with no drive, and {@code f14_t17_species} a drive
 * of 8 entries with the Tyrannosaurus row selected and its card. {@code f14_t17_vanilla_card} and
 * {@code f14_t17_variant_card} show the cards of a cow and of a tabby cat.
 * {@code f14_t17_helix_tip} shows "18s (13%)" at the pointer on the helix, and
 * {@code f14_t17_run_42} a run at 42 % with the light on the helix and the waving bar.
 * {@code f14_t17_sweep} shows the message of the end of the run and {@code f14_t17_done} the
 * leftover tube: in both the helix is dark, because the run used up the sample (P20).
 * {@code f14_t17_leftover_full} shows a run that waits for room: the glow on the full leftover slot
 * and the red "Output full" chip right of "Isolated" (D533). {@code f14_t17_chip_cut} shows a
 * longer text on that chip, cut, and its whole text at the pointer.
 * {@code f14_t17_thirty_half} shows 30 entries, scrolled half way by a drag of the bar.
 * {@code f14_t18_no_drive} shows the Isolated view with no drive: what each gene needs.
 * {@code f14_t18_locked} shows a drive with "2 of 23 isolated" and the card of a locked gene with
 * "Next: Turtle to 100%", and {@code f14_t18_run_42} the same gene while a turtle sample runs.
 * {@code f14_t18_message} shows the message of the end of that run, and {@code f14_t18_isolated}
 * the purple row and card with the line to the Edit tab. {@code f14_t18_edit_tab} shows the tab
 * that a click on the line opens, in its Advanced view.
 * {@code f14_t18_dark_animals} shows the bars of two dark animals,
 * which are a little lighter than the animals. {@code f14_t18_size} shows the scrolled list of
 * 14 Size donors. F1.4c Task 11 added Silverfish as the 14th donor.
 * {@code f14_t18_colour} shows the colour gene with 3 of 15, and {@code f14_t18_gender} the gene
 * that no animal gives.
 * The {@code f14_t19} pictures show the Sequence tab in the narrow frame, in windows that are 320
 * and 350 GUI pixels wide: {@code species} the list that fills the width, {@code species_card} the
 * card in its place with the link back, {@code genes} and {@code gene_card} the same for a gene,
 * and {@code run} and {@code run_card} a run at 42 %. {@code f14_t19_no_drive_320} shows the hint
 * in the list, and {@code f14_t19_long_name_320} a cut name with the whole one at the pointer.
 * {@code f14_t19_wide_351} and {@code f14_t19_wide_360} show the wide frame in the two windows with
 * no room beside it. In all of them no two parts cross.
 */
public final class WidgetSpritesClientGameTest implements FabricClientGameTest {
    private static final GuiPoint AWAY = new GuiPoint(2, 2);
    private static final Identifier TAB_HOVER = Constants.modLoc("sequencer/tab_hover");
    private static final Identifier GLOW_SLOT = Constants.modLoc("sequencer/glow_slot");
    private static final Identifier POPUP_OUTLINE = Constants.modLoc("sequencer/popup_outline");
    private static final Identifier SLOT_DIALOG = Constants.modLoc("machine/slot_dialog");
    private static final Identifier SLOT_WELL = Constants.modLoc("sequencer/slot_well");
    /** The mock-up's dim colour, ignoring the changing alpha. */
    private static final int POPUP_DIM_RGB = 0xFF040A10;
    private static final long POPUP_OUTLINE_NANOS =
            Math.round(Easing.POPUP_OUTLINE_IN_SECONDS * TimeUnit.SECONDS.toNanos(1));
    /** One outline duration plus another for slow frames. The screen uses real time. */
    private static final long POPUP_TIMEOUT_NANOS = 2 * POPUP_OUTLINE_NANOS;
    /** The openings of a pop-up tried before the test gives up on a frame in the outline's time. */
    private static final int OPENING_TRIES = 5;
    /** The diets on the cards of the rig's first two species rows, Chicken and Cow. */
    private static final List<String> ROW_CARDS =
            List.of("Modern \u00b7 Omnivore", "Modern \u00b7 Herbivore");
    private static final String PREVIEW_HAND = "PreviewHand";
    private static final Identifier MESSAGE_ACCENT = Constants.modLoc("sequencer/message_accent");
    /** The clip of a fully shown event message: its 14 px body and 5 px below it. */
    private static final int MESSAGE_CLIP_HEIGHT = 19;
    /** The clip of an event message that is about half uncovered. */
    private static final int HALF_MESSAGE_CLIP_HEIGHT = 14;
    /** The ticks that a window resize takes to reach the screen. */
    private static final int SETTLE_TICKS = 5;
    private static final Identifier CHIP_FRAME = Constants.modLoc("sequencer/chip_frame");
    private static final Identifier CHIP_ALERT = Constants.modLoc("sequencer/chip_alert");
    private static final String CHIP_KEY = "gui.projectnublar.sequencer.chip.";
    private static final Identifier ROW_BAR_FILL = Constants.modLoc("sequencer/row_bar_fill");
    private static final Identifier ROW_BAR_WAVE = Constants.modLoc("sequencer/row_bar_wave");
    private static final Identifier GENE_MARK = Constants.modLoc("sequencer/gene_mark");
    private static final Identifier SHARE_HANDLE = Constants.modLoc("sequencer/edit/share_handle");
    private static final Identifier ROW_ADD = Constants.modLoc("sequencer/edit/row_add");
    private static final Identifier PANEL_RAISED = Constants.modLoc("sequencer/edit/panel_raised");
    private static final Identifier GLOW_BUTTON = Constants.modLoc("sequencer/glow_button");
    private static final Identifier GLOW_PANEL = Constants.modLoc("sequencer/glow_panel");
    /** The cyan line under the chosen view label; the tabs of the frame draw it too. */
    private static final Identifier MARKER_LINE = Constants.modLoc("sequencer/marker_line");
    private static final Identifier PREVIEW_INSPECT_ICON =
            Constants.modLoc("sequencer/edit/icon_inspect");
    private static final Identifier PREVIEW_INSPECT_FRAME =
            Constants.modLoc("sequencer/edit/inspect_frame");
    private static final Identifier PREVIEW_CENSOR_STATIC =
            Constants.modLoc("sequencer/edit/censor_static");
    /** The top of the cyan line from the top of the label's text. */
    private static final int UNDERLINE_DOWN = 9;
    /** The slack of the preview's read scale and turn. */
    private static final float SCALE_SLACK = 1.0E-3F;
    private static final double DEGREE_SLACK = 1.0;
    /** The places of some genes in the list, which is sorted by name: Agility is the second. */
    private static final int COLOUR_ROW = 4;
    private static final int GENDER_ROW = 9;
    private static final int IMMUNITY_ROW = 13;
    private static final int NOCTURNAL_ROW = 16;
    private static final int SIZE_ROW = 18;
    /** The most wheel steps that the gene list can scroll: 25 rows, of which 6 show. */
    private static final int GENE_SCROLL_STEPS = 19;
    private static final Identifier HELIX_LIGHT = Constants.modLoc("sequencer/helix_light");
    private static final Identifier HELIX_READ_HEAD =
            Constants.modLoc("sequencer/helix_read_head");
    /** The ticks of a Hard Drive run; it is 2.5 thousandths further at each tick. */
    private static final int RUN_TICKS = 400;
    private static final List<String> VANILLA_WIDGETS = List.of(
            "slider", "slider_highlighted", "slider_handle", "slider_handle_highlighted",
            "button", "button_disabled", "button_highlighted", "scroller", "scroller_background",
            "text_field", "text_field_highlighted");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            // The player stands clear of the Sequencer's cells first, so the assembled item fits.
            fixture.view(4.5, -60, -3.5, 1.0);
            world.getServer().runOnServer(server -> rigSequencer(server.overworld()));
            Fixture.waitForMachine(context, Fixture.MASTER, BlockInit.SEQUENCER.block().get());
            fixture.use(Fixture.MASTER, Direction.NORTH);
            context.waitForScreen(SequencerScreen.class);
            context.waitFor(client -> client.gui.screen() instanceof SequencerScreen screen
                    && screen.getMenu().storageSlot.getItem().is(ItemInit.SSD.get()));
            checkScrollBox(fixture);
            checkViewSwitch(fixture);
            checkDonorRows(fixture);
            checkAdvanced(fixture);
            checkColour(fixture);
            checkPreview(fixture);
            checkSynthesis(fixture);
            checkFrame(fixture);
            checkSlotPopup(fixture);
            checkGuidance(fixture);
            checkSequenceTab(fixture);
            checkSmallWindows(fixture);
        }
    }

    private static void rigSequencer(ServerLevel level) {
        SequencerBlockEntity machine =
                MachineChainClientGameTest.placeSequencer(level, Fixture.MASTER);
        rigGenome(machine);
        machine.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        machine.setItem(SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL, 16));
        machine.setItem(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, 16));
        machine.setItem(SequencerMachine.SLOT_PLANT_MATTER,
                new ItemStack(Items.OAK_LEAVES, 16));
        machine.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, SequencerPlayer.birdEmbryo());
    }

    private static void rigGenome(SequencerBlockEntity machine) {
        var rex = EntityInit.TYRANNOSAURUS_REX.get();
        machine.setItem(SequencerMachine.SLOT_STORAGE, rigDrive(DriveData.EMPTY));
        DinoData genome = new DinoData();
        genome.setBaseDino(rex);
        genome.addEntity(new DinoData.EntityInfo(rex, null), 100);
        machine.setDinoData(genome);
    }

    /** The rig's storage drive: {@code start} with a full sample of each of eight animals. */
    private static ItemStack rigDrive(DriveData start) {
        // A full hoglin sample unlocks Heat. Eight distinct rows overflow the sample list.
        DriveData storage = start;
        for (EntityType<?> type : List.of(EntityInit.TYRANNOSAURUS_REX.get(), EntityTypes.HOGLIN,
                EntityTypes.COW, EntityTypes.PIG, EntityTypes.SHEEP, EntityTypes.CHICKEN,
                EntityTypes.RABBIT, EntityTypes.HORSE)) {
            DNAData sample = new DNAData();
            sample.setEntityType(type);
            sample.setDnaPercentage(1.0);
            storage = storage.withSample(sample);
        }
        ItemStack drive = new ItemStack(ItemInit.SSD.get());
        storage.saveTo(drive);
        return drive;
    }

    private static void checkScrollBox(Fixture fixture) {
        fixture.context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Chicken"));
        GuiPoint pointer = row(fixture, 1);
        click(fixture, pointer);
        fixture.context.runOnClient(client -> require(showsText(client, "Modern · Herbivore"),
                "Selecting the cow of the server's drive did not fill the info card"));
        capture(fixture, "f110_p08_scroll_normal", AWAY, List.of(
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                ScrollingButtonListWidget.SCROLL_THUMB_SPRITE));
        capture(fixture, "f110_p08_scroll_highlight", pointer, List.of(
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                ScrollingButtonListWidget.SCROLL_THUMB_HIGHLIGHTED_SPRITE));
    }

    /**
     * The Edit tab's view switch: it opens with the cyan line under "Basic"; a click on "Advanced"
     * chooses that view, and the cyan line slides under it.
     */
    private static void checkViewSwitch(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        click(fixture, atPanel(fixture, 210, 10));
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(underlineIsUnder(client, "Basic"),
                "The Edit tab does not open with the cyan line under Basic"));
        capture(fixture, "f15_t15_view_basic", AWAY, List.of(MARKER_LINE));
        GuiPoint advanced =
                fixture.context.computeOnClient(client -> textCentre(client, "Advanced"));
        click(fixture, advanced);
        context.waitTicks(2 * SETTLE_TICKS);
        context.runOnClient(client -> require(underlineIsUnder(client, "Advanced"),
                "A click on Advanced does not move the cyan line under it"));
        capture(fixture, "f15_t15_view_advanced", AWAY, List.of(MARKER_LINE));
    }

    /**
     * The Basic view's rows (F1.5 Task 16), the successors of the legacy DNA sliders and animal list:
     * the base row with its share slider and the glowing "+ Add donor" row; a click on it opens the
     * picker; a click on an animal fills the row and closes the picker in the same frame, and the
     * server stores the new donor only when the left button is let go, not on a click of another
     * button or a key step of a share slider while it is held; the donor's slider let go at 0 %
     * takes it out of the mix again; a picker that the mouse opened takes Down and Enter; Esc
     * closes an open picker and leaves the screen open.
     */
    private static void checkDonorRows(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        click(fixture, context.computeOnClient(client -> textCentre(client, "Basic")));
        context.waitTicks(SETTLE_TICKS);
        context.waitFor(client -> showsText(client, "Add donor (7)"));
        capture(fixture, "f15_t16_rows", AWAY, List.of(SHARE_HANDLE, ROW_ADD, GLOW_BUTTON));
        click(fixture, atPanel(fixture, 54, 66));
        context.runOnClient(client -> require(showsText(client, "Pick a donor")
                        && showsText(client, "Pick one \u2192") && showsText(client, "Cow"),
                "A click on the add row does not open the picker with its animals"));
        context.waitTicks(SETTLE_TICKS);
        capture(fixture, "f15_t16_picker", AWAY, List.of(PANEL_RAISED, GLOW_PANEL));
        // The picker lists Chicken, Cow, ... from y 42 in rows of 13 px; its texts are row-local.
        GuiPoint cow = atPanel(fixture, 284, 61);
        fixture.pointAtGui(cow.x(), cow.y());
        context.getInput().holdMouse(0);
        context.runOnClient(client -> require(!showsText(client, "Pick a donor")
                        && showsText(client, "90%") && showsText(client, "10%"),
                "A pick does not fill the row and close the picker in the same frame"));
        fixture.sync();
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(donorShare(client, EntityTypes.COW) < 0,
                "A pick was sent before the mouse was let go"));
        // A click of another button while the left one holds the pick does not send it.
        context.getInput().pressMouse(1);
        fixture.sync();
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(donorShare(client, EntityTypes.COW) < 0,
                "The release of another mouse button sent the pick"));
        // Nor does a key step of a share slider that the keyboard reaches while the pick is held.
        context.runOnClient(client -> focusShareSlider(screen(client)));
        context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT);
        fixture.sync();
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(donorShare(client, EntityTypes.COW) < 0,
                "A key step of a share slider sent the pick before the mouse was let go"));
        context.getInput().releaseMouse(0);
        fixture.sync();
        context.waitFor(client -> donorShare(client, EntityTypes.COW) == 10
                && showsText(client, "Cow added as a donor"));
        capture(fixture, "f15_t16_donor_added", AWAY, List.of(SHARE_HANDLE));
        removeSecondRowDonor(fixture, EntityTypes.COW);
        // Opened by the mouse, the picker still takes Down and Enter: Chicken is its first row.
        click(fixture, atPanel(fixture, 54, 66));
        context.getInput().pressKey(GLFW.GLFW_KEY_DOWN);
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        fixture.sync();
        context.waitFor(client -> donorShare(client, EntityTypes.CHICKEN) == 10);
        removeSecondRowDonor(fixture, EntityTypes.CHICKEN);
        click(fixture, atPanel(fixture, 54, 66));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        context.runOnClient(client -> require(!showsText(client, "Pick a donor"),
                "Esc does not close the picker"));
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(client.gui.screen() instanceof SequencerScreen,
                "Esc on the open picker closed the screen"));
    }

    /**
     * The Edit tab's preview (F1.5 Task 17, D811), in pictures for the judges: the largest dinosaur
     * fitted whole beside the player; a zoom of 3x by the wheel, with its chip, the hint and the
     * Inspect button under the pointer; the Inspect view; and below 30 % DNA the black animal under
     * a light static. In code: a double-click brings back the fitted 1x, a drag turns the animal,
     * Back and Esc close the Inspect view, and a cut chip shows its whole text under the pointer.
     */
    private static void checkPreview(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        // A donor message of the case before would cover the player and the hint.
        context.waitFor(client -> text(client).stream()
                .noneMatch(line -> line.value().endsWith(" added as a donor")));
        rigPreview(fixture, 1.0);
        context.waitFor(client -> showsText(client, "Brachiosaurus · 100%"));
        capture(fixture, "f15_t17_preview_fit", AWAY, List.of());
        float fitted = context.computeOnClient(client -> previewGroup(client).scale());
        checkPreviewZoom(fixture, fitted);
        checkPreviewDrag(fixture);
        checkInspect(fixture);
        checkPreviewCutChip(fixture);
        rigPreview(fixture, 0.2);
        context.waitFor(client -> showsText(client, "Brachiosaurus · 20%"));
        capture(fixture, "f15_t17_preview_censored", AWAY, List.of(PREVIEW_CENSOR_STATIC));
        changeSequencer(fixture, WidgetSpritesClientGameTest::rigGenome);
        context.waitFor(client -> showsText(client, "Tyrannosaurus · 100%"));
    }

    /** A zoom of 3x by the wheel; a double-click brings back the fitted 1x in the box's middle. */
    private static void checkPreviewZoom(Fixture fixture, float fitted) {
        ClientGameTestContext context = fixture.context;
        GuiPoint inside = atPanel(fixture, 223, 74);
        fixture.pointAtGui(inside.x(), inside.y());
        for (int quarter = 0; quarter < 8; quarter++) {
            context.getInput().scroll(1);
        }
        context.waitFor(client -> showsText(client, "Zoom 3x"));
        capture(fixture, "f15_t17_preview_zoom", inside, List.of(PREVIEW_INSPECT_ICON));
        context.runOnClient(client -> require(
                Math.abs(previewGroup(client).scale() - 3 * fitted) < SCALE_SLACK,
                "The 3x zoom does not draw the models three times as large"));
        context.getInput().pressMouse(0);
        context.getInput().pressMouse(0);
        context.waitFor(client -> !showsText(client, "Zoom 3x"));
        GuiPoint middle = atPanel(fixture, 223, 0);
        context.runOnClient(client -> {
            GuiEntityGroupRenderState group = previewGroup(client);
            require(Math.abs(group.scale() - fitted) < SCALE_SLACK
                            && group.entities().get(0).x() == middle.x(),
                    "A double-click does not bring back the fitted 1x in the box's middle");
        });
    }

    /** With reduced motion the animal stands still, and a drag of 30 px turns it 30 degrees. */
    private static void checkPreviewDrag(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        ModConfigSpec.BooleanValue reducedMotion = context.computeOnClient(
                client -> MachineHoverBoxClientGameTest.configValue("screen", "reduced_motion"));
        boolean before = context.computeOnClient(client -> reducedMotion.get());
        try {
            context.runOnClient(client -> reducedMotion.set(true));
            context.waitTicks(SETTLE_TICKS);
            double still = context.computeOnClient(WidgetSpritesClientGameTest::previewDegrees);
            context.waitTicks(SETTLE_TICKS);
            double later = context.computeOnClient(WidgetSpritesClientGameTest::previewDegrees);
            require(Math.abs(later - still) < DEGREE_SLACK, "With reduced motion the animal turns");
            GuiPoint from = atPanel(fixture, 200, 74);
            fixture.pointAtGui(from.x(), from.y());
            // The game hands a move that no frame has seen yet to the next press as a drag.
            context.waitTicks(1);
            context.getInput().holdMouse(0);
            context.waitTicks(1);
            fixture.pointAtGui(from.x() + 30, from.y());
            context.waitTicks(1);
            context.getInput().releaseMouse(0);
            context.waitTicks(SETTLE_TICKS);
            double turned = context.computeOnClient(WidgetSpritesClientGameTest::previewDegrees);
            double change = Math.floorMod(Math.round(turned - still), 360);
            require(Math.abs(change - 30) < DEGREE_SLACK, "A drag of 30 px turns the animal by "
                    + change + " degrees (from " + still + " to " + turned + ")");
        } finally {
            context.runOnClient(client -> reducedMotion.set(before));
        }
    }

    /** The Inspect view hides the rows; Back closes it, and Esc closes it and keeps the screen. */
    private static void checkInspect(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        GuiPoint inspect = atPanel(fixture, 332, 115);
        click(fixture, inspect);
        context.waitFor(client -> showsText(client, "Back")
                && showsText(client, "Brachiosaurus · 100%")
                && !showsText(client, "DNA mix"));
        capture(fixture, "f15_t17_preview_inspect", AWAY, List.of(PREVIEW_INSPECT_FRAME));
        click(fixture, context.computeOnClient(client -> textCentre(client, "Back")));
        context.waitFor(client -> !showsText(client, "Back") && showsText(client, "DNA mix"));
        click(fixture, inspect);
        context.waitFor(client -> showsText(client, "Back"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(client.gui.screen() instanceof SequencerScreen
                        && !showsText(client, "Back") && showsText(client, "DNA mix"),
                "Esc keeps the Inspect view or the hidden rows, or closes the screen"));
    }

    /** With the picker open the box narrows and cuts the chip; the pointer on it shows it whole. */
    private static void checkPreviewCutChip(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        String whole = "Brachiosaurus · 100%";
        click(fixture, context.computeOnClient(client -> textStartCentre(client, "Add donor")));
        context.waitFor(client -> !showsText(client, whole));
        context.waitTicks(SETTLE_TICKS);
        GuiPoint chip = atPanel(fixture, 130, 29);
        context.runOnClient(client -> require(showsTextAt(client, chip, whole),
                "The cut chip does not show its whole text under the pointer"));
        checkEditResize(fixture, "picker", "Pick a donor", List.of(PANEL_RAISED), () -> {
            GuiPoint narrowChip = atNarrowFrame(fixture, 130, 39);
            context.runOnClient(client -> require(underlineIsUnder(client, "Basic")
                            && textCentre(client, "Basic").y() == screen(client).topPos() + 26
                            && text(client).stream().anyMatch(line ->
                                    line.value().matches("Brach.*… · 100%"))
                            && showsTextAt(client, narrowChip, whole),
                    "The narrow Basic switch or the cut preview chip lost its place or hover"));
        });
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        context.waitFor(client -> showsText(client, whole));
    }

    /** Gives the Sequencer a Brachiosaurus genome and the rig's drive with that much of its DNA. */
    private static void rigPreview(Fixture fixture, double dna) {
        changeSequencer(fixture, machine -> rigBrachiosaurus(machine, dna));
    }

    private static void rigBrachiosaurus(SequencerBlockEntity machine, double dna) {
        var brachiosaurus = EntityInit.BRACHIOSAURUS.get();
        DNAData sample = new DNAData();
        sample.setEntityType(brachiosaurus);
        sample.setDnaPercentage(dna);
        machine.setItem(
                SequencerMachine.SLOT_STORAGE, rigDrive(DriveData.EMPTY.withSample(sample)));
        DinoData genome = new DinoData();
        genome.setBaseDino(brachiosaurus);
        genome.addEntity(new DinoData.EntityInfo(brachiosaurus, null), 100);
        machine.setDinoData(genome);
    }

    /**
     * Returns the preview's group of models. The game's GUI state is empty between frames, so the
     * screen is extracted once; the preview adds its group to the game's GUI state, as in a frame.
     */
    private static GuiEntityGroupRenderState previewGroup(Minecraft client) {
        GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y());
        List<GuiEntityGroupRenderState> groups = new ArrayList<>();
        client.gameRenderer.gameRenderState().guiRenderState.forEachPictureInPicture(state -> {
            if (state instanceof GuiEntityGroupRenderState group) {
                groups.add(group);
            }
        });
        require(!groups.isEmpty(), "The preview drew no models");
        return groups.get(groups.size() - 1);
    }

    /** Returns the animal's turn in degrees: its rotation is rotationZ(PI), then rotateY. */
    private static double previewDegrees(Minecraft client) {
        Quaternionfc turn = previewGroup(client).entities().get(0).rotation();
        // rotationZ(PI) times rotateY(d) is (-sin(d/2), 0, cos(d/2), 0).
        return Math.toDegrees(2 * Math.atan2(-turn.x(), turn.z()));
    }

    /** Returns the middle of the first drawn text that starts with {@code start}. */
    private static GuiPoint textStartCentre(Minecraft client, String start) {
        for (GuiProbe.DrawnText line : text(client)) {
            if (line.value().startsWith(start)) {
                return new GuiPoint(line.x() + client.font.width(line.value()) / 2, line.y() + 4);
            }
        }
        throw new IllegalStateException("No text that starts with " + start);
    }

    /** Returns true when the screen, with the pointer at a place, draws a text. */
    private static boolean showsTextAt(Minecraft client, GuiPoint pointer, String value) {
        var state = GuiProbe.screen(client, screen(client), pointer.x(), pointer.y());
        return GuiProbe.text(state).stream().anyMatch(line -> line.value().equals(value));
    }

    /** The grid at both sides of the edit gate, a held number change and the two Look controls. */
    private static void checkAdvanced(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        context.waitFor(client -> text(client).stream()
                .noneMatch(line -> line.value().endsWith(" added as a donor")));
        click(fixture, context.computeOnClient(client -> textCentre(client, "Advanced")));
        context.waitTicks(2 * SETTLE_TICKS);
        rigAdvanced(fixture, 60);
        GuiPoint immunity = atPanel(fixture, 42, 113);
        click(fixture, immunity);
        context.runOnClient(client -> require(!shows(client, PANEL_RAISED)
                        && !shows(client, editSprite("gene_bar_open")),
                "The locked grid allowed a pick at 60%"));
        capture(fixture, "f15_t19_grid_60", AWAY,
                List.of(editSprite("gene_bar"), editSprite("group_strip")));
        rigAdvanced(fixture, 90);
        capture(fixture, "f15_t19_grid_90", immunity,
                List.of(editSprite("gene_bar_open"), editSprite("gene_bar_hover")));
        click(fixture, immunity);
        checkNumberControl(fixture);
        rigAdvanced(fixture, 100);
        click(fixture, atPanel(fixture, 42, 137));
        context.waitTicks(SETTLE_TICKS);
        click(fixture, atPanel(fixture, 265, 47));
        context.waitFor(client -> storedGenome(client).genderSure());
        capture(fixture, "f15_t19_gender", AWAY, List.of(PANEL_RAISED,
                Constants.modLoc("sequencer/chip_tick"), editSprite("chip_button")));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        click(fixture, atPanel(fixture, 63, 137));
        context.waitFor(client -> showsText(client, "‹ Phenotype") && text(client).stream()
                .noneMatch(line -> line.value().endsWith(" edits used")));
        capture(fixture, "f15_t19_phenotype", AWAY, List.of(editSprite("row_grip"),
                editSprite("variant_dot"), editSprite("tick_box_on")));
        checkEditResize(fixture, "phenotype", "‹ Phenotype", List.of(editSprite("row_grip")),
                () -> context.runOnClient(client -> {
                    GuiPoint back = textCentre(client, "‹ Phenotype");
                    require(back.x() >= 9 && back.x() < 103 && underlineIsUnder(client, "Advanced"),
                            "Phenotype did not stay in the narrow left column");
                }));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        click(fixture, context.computeOnClient(client -> textCentre(client, "Basic")));
        changeSequencer(fixture, WidgetSpritesClientGameTest::rigGenome);
        context.waitFor(client -> showsText(client, "Tyrannosaurus · 100%"));
    }

    private static void rigAdvanced(Fixture fixture, int percent) {
        changeSequencer(fixture, machine -> {
            var base = EntityInit.BRACHIOSAURUS.get();
            // The screen is already open, so this drive missed the UUID assigned on open.
            DriveData storage = DriveData.EMPTY.withId(UUID.randomUUID())
                    .withSample(sample(base, null, percent / 100.0))
                    .withHatch(base);
            for (EntityType<?> donor : GeneTable.current().donors(GeneInit.IMMUNITY.get())) {
                storage = storage.withSample(sample(donor, null, 1.0));
            }
            machine.setItem(SequencerMachine.SLOT_STORAGE, drive(storage));
            DinoData genome = new DinoData();
            genome.setBaseDino(base);
            genome.setBasePercentage(100);
            machine.setDinoData(genome);
        });
        fixture.context.waitFor(client ->
                showsText(client, "Brachiosaurus · " + percent + "%"));
    }

    private static Identifier editSprite(String name) {
        return Constants.modLoc("sequencer/edit/" + name);
    }

    private static DinoData storedGenome(Minecraft client) {
        return ((SequencerBlockEntity) client.level.getBlockEntity(Fixture.MASTER)).getDinoData();
    }

    private static void checkNumberControl(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        context.waitTicks(SETTLE_TICKS);
        GuiPoint handle = atPanel(fixture, 317, 75);
        fixture.pointAtGui(handle.x(), handle.y());
        context.getInput().holdMouse(0);
        fixture.sync();
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(shows(client, editSprite("value_box_dragging"))
                        && shows(client, editSprite("edit_pip_filled"))
                        && storedGenome(client).getAdvancedGenes().isEmpty(),
                "Immunity was sent before release or the held edit was not shown"));
        context.getInput().releaseMouse(0);
        fixture.sync();
        context.waitFor(client -> storedGenome(client).getAdvancedGenes()
                .getOrDefault(GeneInit.IMMUNITY.get(), 0D) > 0);
        capture(fixture, "f15_t19_number", AWAY, List.of(PANEL_RAISED,
                editSprite("gene_bar_selected"), editSprite("centre_track"),
                editSprite("centre_mark"), editSprite("value_box"), editSprite("edit_pip_filled")));
        checkEditResize(fixture, "gene", "Advanced", List.of(PANEL_RAISED,
                editSprite("gene_bar_selected"), editSprite("centre_track")), () -> {
            GuiPoint immunity = atNarrowFrame(fixture, 42, 113);
            context.runOnClient(client -> {
                var state = GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y());
                var selected =
                        boxOf(GuiProbe.blits(client, state, editSprite("gene_bar_selected")));
                require(selected.orElseThrow().containsPoint(immunity.x(), immunity.y())
                                && underlineIsUnder(client, "Advanced"),
                        "Resizing lost the selected Immunity bar");
            });
        });
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
    }

    /**
     * The colour window (F1.5 Task 20; the successor of the colour editor case that Task 15
     * removed): the colour bar opens it over the grid, a click on the wheel is a try that only
     * Apply sends, "Save preset" puts the colours on the drive, a click on a preset loads it, Apply
     * beside an open panel applies, and closing the screen drops a try.
     */
    private static void checkColour(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        click(fixture, context.computeOnClient(client -> textCentre(client, "Advanced")));
        context.waitTicks(2 * SETTLE_TICKS);
        rigColour(fixture);
        capture(fixture, "f15_t20_grid_closed", AWAY, List.of(editSprite("gene_bar_open")));
        click(fixture, atPanel(fixture, 21, 137));
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(showsText(client, "Layers")
                        && shows(client, editSprite("colour_wheel"))
                        && !shows(client, editSprite("effect_track")),
                "The colour bar did not open the colour window over the effect panel"));
        capture(fixture, "f15_t20_colour_window", AWAY, List.of(PANEL_RAISED,
                editSprite("colour_wheel"), editSprite("colour_frame"),
                editSprite("brightness_strip"), editSprite("chip_button")));
        // Right of the wheel's middle: red on the selected Base layer, a try only.
        click(fixture, atPanel(fixture, 70, 80));
        context.waitFor(client -> showsText(client, "Unapplied changes"));
        context.runOnClient(client -> require(storedGenome(client).layerColours().isEmpty(),
                "A colour try reached the server before Apply"));
        capture(fixture, "f15_t20_unapplied", AWAY, List.of(editSprite("row_add_edge")));
        checkEditResize(fixture, "colour", "Unapplied changes",
                List.of(editSprite("colour_wheel"), editSprite("row_add_edge")),
                () -> context.runOnClient(client -> require(
                        storedGenome(client).layerColours().isEmpty(),
                        "Resizing sent a colour try before Apply")));
        var first = applyAndSaveColour(fixture, "Preset 1", true);
        // Above the wheel's middle: a second colour, applied and saved as Preset 2.
        click(fixture, atPanel(fixture, 50, 60));
        context.waitFor(client -> showsText(client, "Unapplied changes"));
        var second = applyAndSaveColour(fixture, "Preset 2", false);
        require(!first.equals(second), "The two presets hold the same colours");
        // Preset 1 is not the genome's colours: it loads as a try that only Apply would send.
        click(fixture, presetRow(fixture, 0));
        context.waitFor(client -> showsText(client, "Unapplied changes"));
        context.runOnClient(client -> require(
                storedGenome(client).layerColours().equals(second),
                "Loading Preset 1 changed the Sequencer's genome before Apply"));
        capture(fixture, "f15_t20_preset_loaded", AWAY,
                List.of(Constants.modLoc("sequencer/row_selected"), editSprite("row_add_edge")));
        checkApplyBesidePanels(fixture, first, second);
        // Closing the screen drops a try: Preset 1 again, then close and reopen the screen.
        click(fixture, context.computeOnClient(client -> textCentre(client, "Advanced")));
        context.waitTicks(SETTLE_TICKS);
        click(fixture, atPanel(fixture, 21, 137));
        context.waitTicks(SETTLE_TICKS);
        click(fixture, presetRow(fixture, 0));
        context.waitFor(client -> showsText(client, "Unapplied changes"));
        context.runOnClient(client -> client.player.closeContainer());
        context.waitForScreen(null);
        fixture.use(Fixture.MASTER, Direction.NORTH);
        context.waitForScreen(SequencerScreen.class);
        click(fixture, context.computeOnClient(client -> textCentre(client, "Edit")));
        context.waitFor(client -> showsText(client, "Brachiosaurus · 100%"));
        context.runOnClient(client -> require(
                storedGenome(client).layerColours().equals(second)
                        && !showsText(client, "Unapplied changes"),
                "Closing the screen did not drop the colour try"));
        changeSequencer(fixture, WidgetSpritesClientGameTest::rigGenome);
        context.waitFor(client -> showsText(client, "Tyrannosaurus · 100%"));
    }

    /**
     * Apply beside an open gene control and beside the open animal picker applies the try and
     * leaves the panel open. Starts with Preset 1 as a try in the open colour window, while the
     * genome holds {@code second}; ends in the Basic view with the genome at {@code second}.
     */
    private static void checkApplyBesidePanels(Fixture fixture,
            Map<VariantLayer, LayerColour> first, Map<VariantLayer, LayerColour> second) {
        ClientGameTestContext context = fixture.context;
        // The gender bar's control narrows the preview; Apply sits in the room left of it.
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        context.waitFor(client -> showsText(client, "Unapplied changes"));
        click(fixture, atPanel(fixture, 42, 137));
        context.waitFor(client -> shows(client, PANEL_RAISED));
        context.waitTicks(SETTLE_TICKS);
        click(fixture, context.computeOnClient(client -> textCentre(client, "Apply")));
        context.waitFor(client -> storedGenome(client).layerColours().equals(first)
                && !showsText(client, "Unapplied changes"));
        context.runOnClient(client -> require(shows(client, PANEL_RAISED),
                "Apply beside the gene control closed the control"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        // Preset 2 as a try again, then the animal picker of the Basic view.
        click(fixture, atPanel(fixture, 21, 137));
        context.waitTicks(SETTLE_TICKS);
        click(fixture, presetRow(fixture, 1));
        context.waitFor(client -> showsText(client, "Unapplied changes"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        click(fixture, context.computeOnClient(client -> textCentre(client, "Basic")));
        context.waitTicks(SETTLE_TICKS);
        click(fixture, atPanel(fixture, 54, 66));
        context.waitFor(client -> showsText(client, "Pick a donor"));
        context.waitTicks(SETTLE_TICKS);
        click(fixture, context.computeOnClient(client -> textCentre(client, "Apply")));
        context.waitFor(client -> storedGenome(client).layerColours().equals(second)
                && !showsText(client, "Unapplied changes"));
        context.runOnClient(client -> require(showsText(client, "Pick a donor"),
                "Apply beside the animal picker closed the picker"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
    }

    /** Carries an open Edit control across both sides of the frame boundary (F1.5 Task 21). */
    private static void checkEditResize(Fixture fixture, String panel, String label,
            List<Identifier> sprites, Runnable checkNarrow) {
        ClientGameTestContext context = fixture.context;
        var original = context.computeOnClient(client -> new WindowSize(
                client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight(),
                client.options.guiScale().get()));
        try {
            resize(fixture, panel, new WindowSize(640, 520, 2), 320);
            context.runOnClient(client -> {
                require(showsText(client, label), "Lost " + label + " at 320 px");
                var state = GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y());
                var frame = new ScreenRectangle(0, screen(client).topPos(), 320, 199);
                for (Identifier sprite : sprites) {
                    // The Phenotype rows draw at a translated origin. Use screen-space bounds.
                    var blits = GuiProbe.blits(client, state, sprite);
                    require(!blits.isEmpty(), "Missing " + sprite);
                    for (var blit : blits) {
                        var box = blit.bounds();
                        require(box != null && frame.encompasses(box),
                                panel + " outside the narrow frame at " + box);
                    }
                }
            });
            checkNarrow.run();
            capture(fixture, "f15_t21_" + panel + "_320", AWAY, sprites);
            resize(fixture, panel, new WindowSize(702, 520, 2), 351);
            context.runOnClient(client -> require(showsText(client, label)
                            && sprites.stream().allMatch(sprite -> shows(client, sprite))
                            && textCentre(client, "Basic").y() < screen(client).topPos() + 19,
                    "Lost " + panel + " or the wide view switch at 351 px"));
        } finally {
            context.getInput().resizeWindow(original.width(), original.height());
            context.waitTicks(SETTLE_TICKS);
            context.runOnClient(client -> {
                client.options.guiScale().set(original.scale());
                client.resizeGui();
            });
            context.waitTicks(SETTLE_TICKS);
        }
    }

    /**
     * Returns the middle of a row of the colour window's preset list. The list draws its rows
     * moved by the pose, and the probe reads texts before the pose, so a row's text cannot place
     * the click: the window is at (4, 23), the list at (106, 103) in it, its rows 81 x 11 px.
     *
     * @param index the row, 0 for Preset 1
     */
    private static GuiPoint presetRow(Fixture fixture, int index) {
        return atPanel(fixture, 4 + 106 + 40, 23 + 103 + 5 + index * 11);
    }

    /**
     * Applies the colour try, waits until the Sequencer's genome holds it, saves it as a preset
     * and waits for the preset's row and "Preset saved". With {@code resizeDuringSave} the screen
     * resizes in the frame of the Save click, before the server answers: the save's wait lives on
     * the page, so "Preset saved" still shows.
     *
     * @return the applied colours
     */
    private static Map<VariantLayer, LayerColour> applyAndSaveColour(
            Fixture fixture, String preset, boolean resizeDuringSave) {
        ClientGameTestContext context = fixture.context;
        var before = context.computeOnClient(client -> storedGenome(client).layerColours());
        click(fixture, context.computeOnClient(client -> textCentre(client, "Apply")));
        context.waitFor(client -> !storedGenome(client).layerColours().isEmpty()
                && !storedGenome(client).layerColours().equals(before)
                && !showsText(client, "Unapplied changes"));
        if (resizeDuringSave) {
            context.runOnClient(client -> {
                GuiPoint save = textCentre(client, "Save preset");
                SequencerScreen screen = screen(client);
                screen.mouseClicked(
                        new MouseButtonEvent(save.x(), save.y(), new MouseButtonInfo(0, 0)), false);
                screen.resize(screen.width, screen.height);
            });
        } else {
            click(fixture, context.computeOnClient(client -> textCentre(client, "Save preset")));
        }
        context.waitFor(client -> showsText(client, preset) && showsText(client, "Preset saved"));
        return context.computeOnClient(client -> storedGenome(client).layerColours());
    }

    /** A Brachiosaurus at 100 % on a drive with every fish colour: the colour gene is isolated. */
    private static void rigColour(Fixture fixture) {
        changeSequencer(fixture, machine -> {
            var base = EntityInit.BRACHIOSAURUS.get();
            DriveData storage = DriveData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                            "{\"fish_colours\": [\"white\", \"orange\", \"magenta\","
                                    + " \"light_blue\", \"yellow\", \"lime\", \"pink\","
                                    + " \"gray\", \"light_gray\", \"cyan\", \"purple\","
                                    + " \"blue\", \"brown\", \"green\", \"red\"]}"))
                    .getOrThrow()
                    .withId(UUID.randomUUID())
                    .withSample(sample(base, null, 1.0))
                    // A donor on the drive, so the Basic view's picker opens.
                    .withSample(sample(EntityTypes.COW, null, 1.0))
                    .withHatch(base);
            machine.setItem(SequencerMachine.SLOT_STORAGE, drive(storage));
            DinoData genome = new DinoData();
            genome.setBaseDino(base);
            genome.setBasePercentage(100);
            machine.setDinoData(genome);
        });
        fixture.context.waitFor(client -> showsText(client, "Brachiosaurus · 100%"));
    }

    /** Lets go of the second row's slider at 0 %, so its donor leaves the mix on the server. */
    private static void removeSecondRowDonor(Fixture fixture, EntityType<?> donor) {
        click(fixture, atPanel(fixture, 12, 73));
        fixture.context.waitFor(client -> donorShare(client, donor) < 0
                && showsText(client, "Add donor (7)"));
    }

    /** Returns the share of a donor in the Sequencer's genome as the client has it; -1 for none. */
    private static int donorShare(Minecraft client, EntityType<?> animal) {
        var sequencer = (SequencerBlockEntity) client.level.getBlockEntity(Fixture.MASTER);
        for (var entry : sequencer.getDinoData().getEntityPercentages().entrySet()) {
            if (entry.getKey().type() == animal) {
                return (int) Math.round(entry.getValue());
            }
        }
        return -1;
    }

    /** Returns true when a cyan line exactly as wide as a view label stands under it (D914). */
    private static boolean underlineIsUnder(Minecraft client, String label) {
        var state = GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y());
        for (GuiProbe.DrawnText line : GuiProbe.text(state)) {
            if (line.value().equals(label)) {
                int right = line.x() + client.font.width(label);
                return GuiProbe.blits(client, state, MARKER_LINE).stream().anyMatch(blit ->
                        blit.x0() == line.x() && blit.x1() == right
                                && blit.y0() == line.y() + UNDERLINE_DOWN);
            }
        }
        return false;
    }

    /** Returns the middle of a drawn text. */
    private static GuiPoint textCentre(Minecraft client, String value) {
        for (GuiProbe.DrawnText line : text(client)) {
            if (line.value().equals(value)) {
                return new GuiPoint(line.x() + client.font.width(value) / 2, line.y() + 4);
            }
        }
        throw new IllegalStateException("No text " + value);
    }

    private static void checkSynthesis(Fixture fixture) {
        click(fixture, atPanel(fixture, 305, 10));
        GuiPoint button = fixture.context.computeOnClient(client -> {
            var screen = screen(client);
            BeginButton begin = beginButton(screen);
            require(screen.getMenu().waterInputDisplaySlot.isActive() && begin.active,
                    "The Synthesis tab and Begin button did not activate");
            return center(begin);
        });
        capture(fixture, "f110_p08_synthesis_normal", AWAY, List.of(BeginButton.READY_SPRITE));
        capture(fixture, "f110_p08_synthesis_highlight", button,
                List.of(BeginButton.HOVER_SPRITE));
    }

    /** Gives the keyboard focus to the first share slider that shows, as Tab would. */
    private static void focusShareSlider(SequencerScreen screen) {
        for (var child : screen.children()) {
            if (child instanceof ShareSlider slider && slider.visible) {
                screen.setFocused(slider);
                return;
            }
        }
        throw new IllegalStateException("The Edit tab shows no share slider");
    }

    private static BeginButton beginButton(SequencerScreen screen) {
        for (var child : screen.children()) {
            if (child instanceof BeginButton button) {
                return button;
            }
        }
        throw new IllegalStateException("The Synthesis tab has no Begin button");
    }

    /**
     * The Sequence tab's frame: the hover light on a tab, then the narrow frame at 330 and 320 px
     * and the wide frame at GUI scales 1 and 3. In each size the status bar stays inside the
     * window.
     */
    private static void checkFrame(Fixture fixture) {
        click(fixture, atPanel(fixture, 131, 10));
        capture(fixture, "f14_t15_tab_hover", atPanel(fixture, 215, 10), List.of(TAB_HOVER));
        ClientGameTestContext context = fixture.context;
        var original = context.computeOnClient(client -> new WindowSize(
                client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight(),
                client.options.guiScale().get()));
        try {
            captureAtSize(fixture, "f14_t15_narrow_330", new WindowSize(660, 520, 2), 330);
            captureAtSize(fixture, "f14_t15_narrow_320", new WindowSize(640, 520, 2), 320);
            captureAtSize(fixture, "f14_t15_wide_scale_1",
                    new WindowSize(original.width(), original.height(), 1), original.width());
            captureAtSize(fixture, "f14_t15_wide_scale_3", new WindowSize(1080, 720, 3), 360);
        } finally {
            context.getInput().resizeWindow(original.width(), original.height());
            context.runOnClient(client -> {
                client.options.guiScale().set(original.scale());
                client.resizeGui();
            });
        }
    }

    private static void captureAtSize(Fixture fixture, String name, WindowSize size,
            int guiWidth) {
        resize(fixture, name, size, guiWidth);
        fixture.context.runOnClient(client -> requireFramePartsInWindow(screen(client), name));
        capture(fixture, name, AWAY, List.of());
    }

    private static void resize(Fixture fixture, String name, WindowSize size, int guiWidth) {
        ClientGameTestContext context = fixture.context;
        // The window first: the GUI scale option refuses a scale that the current window is too
        // small for.
        context.getInput().resizeWindow(size.width(), size.height());
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> {
            client.options.guiScale().set(size.scale());
            client.resizeGui();
        });
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> {
            var window = client.getWindow();
            require(window.getGuiScaledWidth() == guiWidth && screen(client).width == guiWidth,
                    name + ": the window is " + window.getScreenWidth() + " x "
                            + window.getScreenHeight() + " at GUI width "
                            + window.getGuiScaledWidth() + ", not GUI width " + guiWidth);
        });
    }

    /** Requires the status bar to lie wholly inside the window. */
    private static void requireFramePartsInWindow(SequencerScreen screen, String name) {
        boolean bar = false;
        for (var child : screen.children()) {
            if (!(child instanceof AbstractWidget widget) || !widget.visible) {
                continue;
            }
            if (!(widget instanceof StatusBarWidget)) {
                continue;
            }
            bar = true;
            require(widget.getX() >= 0 && widget.getX() + widget.getWidth() <= screen.width,
                    name + ": " + widget.getClass().getSimpleName() + " at x " + widget.getX()
                            + ", width " + widget.getWidth() + " is outside the window of width "
                            + screen.width);
        }
        require(bar, name + ": no status bar");
    }

    /**
     * The empty sample slot's dialog waits for the outline, stays open through a resize and
     * closes on a click outside it.
     */
    private static void checkSlotPopup(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        ActiveControls controls = activeControls(fixture);
        GuiPoint sampleSlot = atPanel(fixture, 35, 161);
        openInOutlineTime(fixture, sampleSlot, "The click on the sample slot",
                (client, state) -> require(screen(client).getMenu().dnaInputSlot.isActive(),
                        "The sample slot is still off"),
                (client, state) -> require(GuiProbe.text(state).stream()
                                .noneMatch(line -> line.value().equals("Insert Genetic Material")),
                        "The sample title appeared before the outline arrived"));
        fixture.capture("f14_t16_popup_outline");
        fixture.sync();
        waitForPopup(context, "The click on the sample slot");
        context.runOnClient(client -> require(showsText(client, "Insert Genetic Material"),
                "The pop-up has no title"));
        context.runOnClient(Minecraft::resizeGui);
        context.waitTick();
        waitForPopup(context, "A resize with the pop-up open");
        context.runOnClient(client -> require(
                !screen(client).getMenu().storageDisplaySlot.isActive(),
                "A resize showed a display slot over the dim"));
        capture(fixture, "f14_t16_popup", AWAY, List.of(SLOT_DIALOG, GLOW_SLOT, SLOT_WELL));
        click(fixture, sampleSlot);
        context.runOnClient(client -> requirePopupClosed(client, "A second click on the slot"));

        click(fixture, sampleSlot);
        setCarried(fixture, new ItemStack(Items.STONE));
        click(fixture, sampleSlot);
        context.runOnClient(client -> {
            requirePopupClosed(client, "A click on the slot with a carried stack");
            var menu = screen(client).getMenu();
            require(menu.getCarried().is(Items.STONE) && menu.dnaInputSlot.getItem().isEmpty(),
                    "The click that closed the pop-up moved the carried stack");
        });
        setCarried(fixture, ItemStack.EMPTY);

        click(fixture, sampleSlot);
        waitForPopup(context, "A new click on the slot");
        click(fixture, AWAY);
        context.runOnClient(client -> requirePopupClosed(client, "A click outside the frame"));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !shows(client, screen, POPUP_OUTLINE));
        requireControlsWork(fixture, controls, "A click outside the frame");
        checkDrivePopup(fixture);
        checkSynthesisPopup(fixture, controls);
    }

    /**
     * Returns the widgets of the Sequence and Edit tabs that are active now. Visits the Edit tab,
     * requires that the click on its tab shows it with some active widgets, and comes back to the
     * Sequence tab.
     */
    private static ActiveControls activeControls(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        context.runOnClient(client -> requireSequenceTab(client, "Before the first pop-up"));
        Set<String> sequence = context.computeOnClient(client -> activeWidgets(screen(client)));
        click(fixture, atPanel(fixture, 210, 10));
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> requireEditTab(client, "Before the first pop-up"));
        Set<String> edit = context.computeOnClient(client -> activeWidgets(screen(client)));
        require(!edit.isEmpty(), "The Edit tab has no active widget before the first pop-up");
        click(fixture, atPanel(fixture, 131, 10));
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> requireSequenceTab(client, "Back from the Edit tab"));
        return new ActiveControls(sequence, edit);
    }

    /**
     * After a pop-up closed: on the Sequence tab a click on another species row selects it, the
     * drive's page slot shows its tooltip, the sample's page slot opens its pop-up on a click, and
     * every widget that was active before is active again; on the Edit tab the same, and a click on
     * the other view label moves the cyan line under it. Leaves the Sequence tab shown.
     */
    private static void requireControlsWork(Fixture fixture, ActiveControls before,
            String after) {
        ClientGameTestContext context = fixture.context;
        context.runOnClient(client -> {
            requirePopupClosed(client, after);
            requireSequenceTab(client, after);
            requireActive(screen(client), before.sequence(), after + ", the Sequence tab");
        });
        requireRowClickSelects(fixture, after);
        GuiPoint drive = context.computeOnClient(client ->
                slotCentre(screen(client), screen(client).getMenu().storageDisplaySlot));
        fixture.pointAtGui(drive.x(), drive.y());
        context.waitTicks(2);
        context.runOnClient(client -> {
            var screen = screen(client);
            ItemStack stack = screen.getMenu().storageDisplaySlot.getItem();
            require(!stack.isEmpty(), after + ": the drive's page slot shows no drive");
            String name = stack.getHoverName().getString();
            require(GuiProbe.text(GuiProbe.screen(client, screen, drive.x(), drive.y())).stream()
                            .anyMatch(line -> line.value().equals(name)),
                    after + ": no tooltip " + name + " over the drive's slot");
        });
        GuiPoint sample = atPanel(fixture, 35, 161);
        click(fixture, sample);
        waitForPopup(context, after + ", then a click on the sample's slot");
        click(fixture, sample);
        context.runOnClient(client -> requirePopupClosed(client, after + ", the second click"));
        context.waitFor(client -> !shows(client, screen(client), POPUP_OUTLINE));

        click(fixture, atPanel(fixture, 210, 10));
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> {
            requireEditTab(client, after);
            requireActive(screen(client), before.edit(), after + ", the Edit tab");
        });
        requireViewLabelWorks(fixture, after);
        click(fixture, atPanel(fixture, 131, 10));
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> requireSequenceTab(client, after + ", back"));
    }

    /** Returns a name for each visible and active control of the screen. */
    private static Set<String> activeWidgets(SequencerScreen screen) {
        Set<String> found = new HashSet<>();
        for (var child : screen.children()) {
            // The status bar takes no clicks. Its initially empty narration changes on draw,
            // so its message cannot identify a page control across the pop-up's resize.
            if (child instanceof StatusBarWidget) {
                continue;
            }
            if (child instanceof AbstractWidget widget && widget.isActive()) {
                found.add(describe(widget));
            }
        }
        return Set.copyOf(found);
    }

    /** Requires that each widget of {@code before} shows and is active again. */
    private static void requireActive(SequencerScreen screen, Set<String> before, String when) {
        requireFramePartsInWindow(screen, when);
        Set<String> off = new HashSet<>(before);
        off.removeAll(activeWidgets(screen));
        require(off.isEmpty(), when + ": these widgets are off or gone: " + off);
    }

    /** Requires the Sequence tab: its drive slot shows on the page. */
    private static void requireSequenceTab(Minecraft client, String when) {
        require(screen(client).getMenu().storageDisplaySlot.isActive()
                        && !screen(client).getMenu().waterInputDisplaySlot.isActive(),
                when + ": the Sequence tab is not shown");
        require(screen(client).children().stream().anyMatch(child ->
                        child instanceof AbstractWidget widget && widget.isActive()
                                && widget.getClass().getSimpleName().equals(PREVIEW_HAND)),
                when + ": the Sequence preview hand is missing or inactive");
    }

    /** Requires the Edit tab: its view switch with both labels and the cyan line. */
    private static void requireEditTab(Minecraft client, String when) {
        require(showsText(client, "Basic") && showsText(client, "Advanced")
                        && (underlineIsUnder(client, "Basic")
                                || underlineIsUnder(client, "Advanced"))
                        && !screen(client).getMenu().storageDisplaySlot.isActive(),
                when + ": the click on the Edit tab did not show it");
    }

    /**
     * Of the first two species rows, Chicken and Cow, clicks the one whose card does not show,
     * and requires that the card shows that row's diet with the pointer away: the row is selected.
     */
    private static void requireRowClickSelects(Fixture fixture, String after) {
        ClientGameTestContext context = fixture.context;
        fixture.pointAtGui(AWAY.x(), AWAY.y());
        context.waitTick();
        int shown = context.computeOnClient(WidgetSpritesClientGameTest::selectedCard);
        require(shown >= 0, after + ": the card shows neither " + ROW_CARDS);
        int other = 1 - shown;
        click(fixture, row(fixture, other));
        fixture.pointAtGui(AWAY.x(), AWAY.y());
        context.waitTick();
        context.runOnClient(client -> require(selectedCard(client) == other,
                after + ": a click on the row with the card " + ROW_CARDS.get(other)
                        + " did not select it"));
    }

    /** Returns the index in {@link #ROW_CARDS} of the card that shows, or -1. */
    private static int selectedCard(Minecraft client) {
        for (int index = 0; index < ROW_CARDS.size(); index++) {
            if (showsText(client, ROW_CARDS.get(index))) {
                return index;
            }
        }
        return -1;
    }

    /**
     * Clicks the view label that the cyan line is not under and requires that the line moves
     * under it, then clicks the first label again and requires that it comes back.
     */
    private static void requireViewLabelWorks(Fixture fixture, String after) {
        ClientGameTestContext context = fixture.context;
        String first = context.computeOnClient(client ->
                underlineIsUnder(client, "Basic") ? "Basic" : "Advanced");
        String second = first.equals("Basic") ? "Advanced" : "Basic";
        for (String label : List.of(second, first)) {
            click(fixture, context.computeOnClient(client -> textCentre(client, label)));
            context.waitTicks(2 * SETTLE_TICKS);
            context.runOnClient(client -> require(underlineIsUnder(client, label),
                    after + ": a click on " + label + " did not move the cyan line under it"));
        }
    }

    private static String describe(AbstractWidget widget) {
        String type = widget.getClass().getSimpleName();
        // The same preview hand narrates Chicken or Cow as the row selection changes.
        String label = type.equals(PREVIEW_HAND)
                ? "" : " '" + widget.getMessage().getString() + "'";
        return type + label + " at " + widget.getX() + ", " + widget.getY();
    }

    /**
     * Clicks a slot of the page and checks the frame of the click: {@code always} in any case,
     * the dim, and {@code early} when the frame came before the outline arrived. A frame that came
     * too late closes the pop-up with a click outside the frame and clicks the slot again, at most
     * {@value #OPENING_TRIES} times; then the test fails.
     */
    private static void openInOutlineTime(Fixture fixture, GuiPoint slot, String action,
            BiConsumer<Minecraft, GuiRenderState> always,
            BiConsumer<Minecraft, GuiRenderState> early) {
        ClientGameTestContext context = fixture.context;
        for (int attempt = 1; attempt <= OPENING_TRIES; attempt++) {
            long startNanos = clickSlotWithoutSync(fixture, slot);
            boolean inTime = context.computeOnClient(client -> {
                var state = GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y());
                always.accept(client, state);
                if (!checkOpeningFrame(client, state, startNanos)) {
                    return false;
                }
                early.accept(client, state);
                return true;
            });
            if (inTime) {
                return;
            }
            fixture.sync();
            waitForPopup(context, action + ", a late try");
            click(fixture, AWAY);
            context.runOnClient(client -> requirePopupClosed(client, action + ", a late try"));
            context.waitFor(client -> !shows(client, screen(client), POPUP_OUTLINE));
        }
        throw new IllegalStateException(action + ": no frame of " + OPENING_TRIES
                + " openings came before the outline arrived");
    }

    /** Returns a lower bound on the time of the frame the screen uses to open the pop-up. */
    private static long clickSlotWithoutSync(Fixture fixture, GuiPoint slot) {
        fixture.pointAtGui(slot.x(), slot.y());
        // The click uses the preceding frame's clock. Fabric's pressMouse then waits a tick.
        long startNanos = System.nanoTime();
        fixture.context.waitTick();
        fixture.context.getInput().pressMouse(0);
        return startNanos;
    }

    /** Checks the dim and returns false only if a slow frame missed the opening outline. */
    private static boolean checkOpeningFrame(
            Minecraft client, GuiRenderState state, long startNanos) {
        long elapsedNanos = System.nanoTime() - startNanos;
        var screen = screen(client);
        var area = new ScreenRectangle(0, 0, screen.width, screen.height);
        List<ColoredRectangleRenderState> fills = new ArrayList<>();
        state.forEachElement(element -> {
            if (element instanceof ColoredRectangleRenderState fill && area.equals(fill.bounds())) {
                fills.add(fill);
            }
        }, GuiRenderState.TraverseRange.ALL);
        require(fills.stream().anyMatch(fill -> ARGB.opaque(fill.col1()) == POPUP_DIM_RGB
                        && ARGB.alpha(fill.col1()) > 0),
                "The pop-up did not dim the page on click");
        boolean outline = GuiProbe.hasSprite(client, state, POPUP_OUTLINE);
        boolean dialog = GuiProbe.hasSprite(client, state, SLOT_DIALOG);
        if (!outline && dialog && elapsedNanos >= POPUP_OUTLINE_NANOS) {
            Constants.LOG.warn("Pop-up probe took {} ms. Skipping checks before outline arrival.",
                    TimeUnit.NANOSECONDS.toMillis(elapsedNanos));
            return false;
        }
        require(outline, "No outline on click");
        require(!dialog, "The dialog appeared on click");
        require(!GuiProbe.hasSprite(client, state, SLOT_WELL), "The wells appeared on click");
        return true;
    }

    /** The page keeps its drive under the dim while the second copy waits for the outline. */
    private static void checkDrivePopup(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        GuiPoint driveSlot = context.computeOnClient(client ->
                slotCentre(screen(client), screen(client).getMenu().storageDisplaySlot));
        openInOutlineTime(fixture, driveSlot, "The click on the loaded drive slot",
                (client, state) -> {
                    var screen = screen(client);
                    require(screen.getMenu().storageSlot.isActive(), "The drive slot is still off");
                    requireDrive(client, state, screen, screen.getMenu().storageDisplaySlot);
                },
                (client, state) -> require(
                        itemModelsAt(state, screen(client), screen(client).getMenu().storageSlot)
                                .isEmpty(),
                        "An item appeared in the pop-up before the outline arrived"));
        waitForPopup(context, "The click on the loaded drive slot");
        context.runOnClient(client -> {
            var screen = screen(client);
            var state = GuiProbe.screen(client, screen, AWAY.x(), AWAY.y());
            requireDrive(client, state, screen, screen.getMenu().storageSlot);
        });
        click(fixture, AWAY);
        context.runOnClient(client -> requirePopupClosed(client, "Closing the drive pop-up"));
    }

    private static void requireDrive(Minecraft client, GuiRenderState state,
            SequencerScreen screen, Slot slot) {
        ItemStack drive = slot.getItem();
        require(drive.is(ItemInit.SSD.get()), "The test drive is missing");
        var model = new TrackingItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(
                model, drive, ItemDisplayContext.GUI, client.level, client.player, 0);
        require(itemModelsAt(state, screen, slot).contains(model.getModelIdentity()),
                "No drive drawn at " + slotCentre(screen, slot));
    }

    /** Item bounds include the translation from the slot's local coordinates to the screen. */
    private static List<Object> itemModelsAt(
            GuiRenderState state, SequencerScreen screen, Slot slot) {
        GuiPoint centre = slotCentre(screen, slot);
        List<Object> models = new ArrayList<>();
        state.forEachItem(item -> {
            var bounds = item.bounds();
            if (bounds != null && bounds.containsPoint(centre.x(), centre.y())) {
                models.add(item.itemStackRenderState().getModelIdentity());
            }
        });
        return models;
    }

    private static GuiPoint slotCentre(SequencerScreen screen, Slot slot) {
        return new GuiPoint(screen.leftPos() + slot.x + 8, screen.topPos() + slot.y + 8);
    }

    /**
     * The pop-up of a Synthesis slot: a click on the part of the Begin button above it only closes
     * it, a tab change with the keyboard closes it, and a resize, which switches this tab's open
     * slot off, closes it and leaves no dim.
     */
    private static void checkSynthesisPopup(Fixture fixture, ActiveControls controls) {
        ClientGameTestContext context = fixture.context;
        click(fixture, atPanel(fixture, 305, 10));
        GuiPoint waterSlot = context.computeOnClient(client ->
                slotCentre(screen(client), screen(client).getMenu().waterInputDisplaySlot));
        click(fixture, waterSlot);
        waitForPopup(context, "The click on the water slot");
        changeSequencer(fixture, machine -> require(machine.canSynth() && !machine.isSynthesizing(),
                "The Sequencer is not ready for a synthesis"));
        click(fixture, context.computeOnClient(client -> {
            BeginButton begin = beginButton(screen(client));
            return new GuiPoint(begin.getX() + begin.getWidth() / 2, begin.getY() + 4);
        }));
        context.runOnClient(client -> requirePopupClosed(client, "A click on the Begin button"));
        changeSequencer(fixture, machine -> require(!machine.isSynthesizing(),
                "The click that closed the pop-up started a synthesis"));

        click(fixture, waterSlot);
        waitForPopup(context, "A new click on the water slot");
        chooseTabWithKeyboard(fixture, "Sequence");
        context.runOnClient(client -> {
            requirePopupClosed(client, "A tab change with the keyboard");
            var menu = screen(client).getMenu();
            require(menu.storageDisplaySlot.isActive() && !menu.waterInputSlot.isActive(),
                    "A tab change with the keyboard left the slots of the pop-up on");
        });
        requireControlsWork(fixture, controls, "A tab change with the keyboard");

        click(fixture, atPanel(fixture, 305, 10));
        click(fixture, waterSlot);
        waitForPopup(context, "A click on the water slot after the tab change");
        context.runOnClient(client -> {
            client.resizeGui();
            requirePopupClosed(client, "A resize on the Synthesis tab");
        });
        click(fixture, atPanel(fixture, 131, 10));
    }

    /** Moves the focus to a tab of the frame with the Tab key, then presses Enter on it. */
    private static void chooseTabWithKeyboard(Fixture fixture, String name) {
        ClientGameTestContext context = fixture.context;
        int widgets = context.computeOnClient(client -> screen(client).children().size());
        for (int step = 0; step < widgets && !context.computeOnClient(
                client -> focuses(screen(client), name)); step++) {
            context.getInput().pressKey(GLFW.GLFW_KEY_TAB);
        }
        context.runOnClient(client -> require(focuses(screen(client), name),
                "The Tab key did not reach the tab " + name));
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        fixture.sync();
    }

    private static boolean focuses(SequencerScreen screen, String name) {
        return screen.getFocused() instanceof AbstractWidget widget
                && widget.getMessage().getString().equals(name);
    }

    private static void setCarried(Fixture fixture, ItemStack stack) {
        fixture.world.getServer().runOnServer(server -> fixture.world.getConnection()
                .getServerPlayer().containerMenu.setCarried(stack));
        fixture.sync();
        fixture.context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && ItemStack.matches(screen.getMenu().getCarried(), stack));
    }

    /** The next-input glow and its label, the chip of a run and the event message. */
    private static void checkGuidance(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Insert a drive"));
        context.runOnClient(client -> require(showsText(client, "Drive")
                        && !showsText(client, "DNA in") && !showsText(client, "Leftover"),
                "Only the drive slot has a label while it is needed next"));
        capture(fixture, "f14_t16_next_drive", AWAY, List.of(GLOW_SLOT,
                Constants.modLoc("sequencer/slot_drive"), Constants.modLoc("sequencer/slot_sample"),
                Constants.modLoc("sequencer/slot_leftover"), CHIP_ALERT));
        checkFullEntry(fixture);

        changeSequencer(fixture, machine -> machine.setItem(SequencerMachine.SLOT_DNA_INPUT,
                tube(sample(EntityInit.TRICERATOPS.get(), null, 0.6))));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && text(client, screen).stream()
                        .anyMatch(line -> line.value().startsWith("Sequencing ")));
        context.runOnClient(client -> require(!shows(client, GLOW_SLOT),
                "A run needs no input, and a slot glows"));
        capture(fixture, "f14_t16_run", AWAY, List.of(Constants.modLoc("sequencer/chip_frame")));

        changeSequencer(fixture, machine -> {
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
            ItemStack drive = machine.getItem(SequencerMachine.SLOT_STORAGE).copy();
            DriveData.fromStack(drive)
                    .withSample(sample(EntityInit.VELOCIRAPTOR.get(), null, 0.04)).saveTo(drive);
            machine.setItem(SequencerMachine.SLOT_STORAGE, drive);
        });
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "+4% Velociraptor DNA")
                        && messageClipHeight(client, screen) == MESSAGE_CLIP_HEIGHT);
        capture(fixture, "f14_t16_message", AWAY, List.of(MESSAGE_ACCENT));
        context.runOnClient(WidgetSpritesClientGameTest::coverHalfOfTheMessage);
        fixture.capture("f14_t16_message_part");
    }

    /** A sample that the drive needs no more, during a synthesis, which is no sequencing run. */
    private static void checkFullEntry(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> {
            rigGenome(machine);
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigSample());
            machine.toggleSynth();
            require(machine.isSynthesizing(), "The synthesis does not start");
        });
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Already at 100%")
                        && screen.getMenu().machine().clock(SequencerMachine.SYNTHESIS_TASK)
                        .running());
        // Tyrannosaurus is the last of the eight rows.
        GuiPoint list = row(fixture, 0);
        fixture.pointAtGui(list.x(), list.y());
        context.getInput().scroll(-GENE_SCROLL_STEPS);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsRow(client, screen, "Tyrannosaurus"));
        context.waitTicks(2 * SETTLE_TICKS);
        context.runOnClient(client -> require(!shows(client, ROW_BAR_WAVE)
                        && !shows(client, HELIX_LIGHT) && !shows(client, HELIX_READ_HEAD),
                "A synthesis shows as a run of the sample in the input slot"));
        capture(fixture, "f14_p02_full_entry", AWAY, List.of(GLOW_SLOT, CHIP_ALERT));
        fixture.pointAtGui(list.x(), list.y());
        context.getInput().scroll(GENE_SCROLL_STEPS);
        changeSequencer(fixture, SequencerBlockEntity::toggleSynth);
    }

    /** The Regular view of the Sequence tab: the list, the card and the helix through a run. */
    private static void checkSequenceTab(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> {
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
            machine.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, ItemStack.EMPTY);
            machine.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY);
        });
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Insert a storage drive")
                        && !shows(client, screen, MESSAGE_ACCENT));
        context.runOnClient(client -> require(showsText(client, "No dinosaur selected"),
                "The card names an animal with no drive"));
        capture(fixture, "f14_t17_no_drive", AWAY, List.of(
                Constants.modLoc("sequencer/list_panel"), Constants.modLoc("sequencer/card_panel"),
                Constants.modLoc("sequencer/card_bracket")));

        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, drive(eightSpecies())));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Tyrannosaurus"));
        context.runOnClient(client -> require(showsText(client, "Jurassic · Herbivore"),
                "The card does not show the first row of a new drive, Brachiosaurus"));
        GuiPoint tyrannosaurus = row(fixture, 5);
        fixture.pointAtGui(tyrannosaurus.x(), tyrannosaurus.y());
        context.getInput().pressMouse(0);
        context.runOnClient(client -> require(showsText(client, "Cretaceous · Carnivore"),
                "A click on a row does not show its card in the same frame"));
        fixture.sync();
        capture(fixture, "f14_t17_species", AWAY, List.of(
                Constants.modLoc("sequencer/row_selected"), ROW_BAR_FILL,
                Constants.modLoc("sequencer/row_bar_fill_done"),
                Constants.modLoc("sequencer/row_bar_track_selected")));
        context.runOnClient(client -> require(showsText(client, "4") && showsText(client, "1")
                        && showsText(client, "Hatched") && showsText(client, "Failed"),
                "The card does not show the clone stats of the drive"));
        click(fixture, row(fixture, 1));
        capture(fixture, "f14_t17_vanilla_card", AWAY, List.of());
        context.runOnClient(client -> require(showsText(client, "Modern · Herbivore"),
                "The card of a cow does not show Modern and Herbivore"));
        checkNewDiet(fixture);
        click(fixture, row(fixture, 3));
        capture(fixture, "f14_t17_variant_card", AWAY, List.of());
        click(fixture, tyrannosaurus);
        checkRun(fixture);
        checkFullLeftover(fixture);
        checkLongList(fixture);
        checkViewChange(fixture);
        checkIsolatedView(fixture);
    }

    /** The cards of a data pack reload reach the open card of the cow. */
    private static void checkNewDiet(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        Map<Identifier, AnimalCard> cards = context.computeOnClient(client -> AnimalCard.synced());
        Map<Identifier, AnimalCard> carnivores = new HashMap<>(cards);
        carnivores.replaceAll((id, card) -> new AnimalCard(AnimalCard.Diet.CARNIVORE));
        context.runOnClient(client -> AnimalCard.acceptSynced(carnivores));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Modern · Carnivore"));
        context.runOnClient(client -> AnimalCard.acceptSynced(cards));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Modern · Herbivore"));
    }

    /** The species data of a data pack reload reaches the open list, which shows the periods. */
    private static void checkNewPeriod(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        List<SpeciesProjection> species = context.computeOnClient(
                client -> List.copyOf(SpeciesRegistry.projections().values()));
        List<SpeciesProjection> triassic = species.stream().map(one -> new SpeciesProjection(
                one.entityType(), one.baseHeightBlocks(), "triassic")).toList();
        context.runOnClient(client -> {
            require(showsText(client, "Jurassic"), "The list does not show a period");
            SpeciesRegistry.acceptProjections(triassic);
        });
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Triassic")
                        && !showsText(client, screen, "Jurassic"));
        context.runOnClient(client -> SpeciesRegistry.acceptProjections(species));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Jurassic")
                        && !showsText(client, screen, "Triassic"));
    }

    /** A run that waits for room in the leftover slot, and the place of each text of the chip. */
    private static void checkFullLeftover(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> {
            ItemStack leftovers = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
            leftovers.setCount(leftovers.getMaxStackSize());
            machine.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, leftovers);
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT,
                    tube(sample(EntityInit.TYRANNOSAURUS_REX.get(), null, 0.04)));
        });
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Output full"), 2 * RUN_TICKS);
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(WidgetSpritesClientGameTest::requireChipRightOfLabels);
        context.runOnClient(WidgetSpritesClientGameTest::requireChipTextsFit);
        capture(fixture, "f14_t17_leftover_full", AWAY, List.of(GLOW_SLOT));
        checkCutChip(fixture);
        changeSequencer(fixture, machine -> {
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
            machine.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                    new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        });
    }

    /** A translation that is too long for the chip: it is cut, and the pointer shows it whole. */
    private static void checkCutChip(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        String whole = "Collect the leftover item";
        Language english = context.computeOnClient(client -> Language.getInstance());
        try {
            context.runOnClient(client -> {
                Language.inject(
                        new OneOtherText(english, MachineIssue.OUTPUT_FULL.translationKey(), whole));
                client.resizeGui();
            });
            context.waitTicks(SETTLE_TICKS);
            GuiPoint chip = atPanel(fixture, 300, 26);
            fixture.pointAtGui(chip.x(), chip.y());
            context.waitTicks(SETTLE_TICKS);
            context.runOnClient(client -> {
                requireChipRightOfLabels(client);
                require(!showsText(client, whole) && text(client).stream()
                                .anyMatch(line -> line.value().matches("Collect the .*…")),
                        "The chip does not cut a text that is too long");
                // The hover frame wraps the text at 170 px, which this one does not reach.
                require(GuiProbe.text(GuiProbe.screen(client, screen(client), chip.x(), chip.y()))
                                .stream().anyMatch(line -> line.value().equals(whole)),
                        "The pointer on a cut chip does not show its whole text");
            });
            fixture.capture("f14_t17_chip_cut");
        } finally {
            context.runOnClient(client -> {
                Language.inject(english);
                client.resizeGui();
            });
            context.waitTicks(SETTLE_TICKS);
        }
    }

    /** Requires that the drawn frame of the status chip starts right of the "Isolated" label. */
    private static void requireChipRightOfLabels(Minecraft client) {
        int top = screen(client).topPos() + 21;
        int left = GuiProbe.blits(client,
                        GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y()), CHIP_FRAME)
                .stream().filter(blit -> blit.y0() >= top && blit.y0() < top + StatusChip.HEIGHT)
                .mapToInt(BlitRenderState::x0).min().orElseThrow();
        int labels = isolatedLabel(client).getRight();
        require(left >= labels, "The chip starts at " + left + ", left of " + labels);
    }

    /** Measures every other text of the chip in the game's font. */
    private static void requireChipTextsFit(Minecraft client) {
        List<Component> texts = new ArrayList<>();
        for (String state : List.of("drive", "sample", "full", "leftover")) {
            texts.add(Component.translatable(CHIP_KEY + state));
        }
        texts.add(Component.translatable(CHIP_KEY + "done").withStyle(ChatFormatting.BOLD));
        texts.add(Component.translatable(CHIP_KEY + "sequencing", 100));
        texts.add(Component.translatable(CHIP_KEY + "isolated", 3, 25)
                .withStyle(ChatFormatting.BOLD));
        texts.add(Component.translatable(CHIP_KEY + "isolated", 25, 25));
        for (MachineIssue issue : List.of(
                MachineIssue.NO_POWER, MachineIssue.NO_INPUT, MachineIssue.OUTPUT_FULL)) {
            texts.add(Component.translatable(issue.translationKey()));
        }
        int room = screen(client).leftPos() + 340 - isolatedLabel(client).getRight() - 18;
        for (Component text : texts) {
            int width = client.font.width(text);
            Constants.LOG.info("Chip text '{}': {} of {} px", text.getString(), width, room);
            require(width <= room, "The chip cuts '" + text.getString() + "'");
        }
    }

    private static AbstractWidget isolatedLabel(Minecraft client) {
        for (var child : screen(client).children()) {
            if (child instanceof AbstractWidget widget
                    && widget.getMessage().getString().equals("Isolated")) {
                return widget;
            }
        }
        throw new IllegalStateException("The Sequence tab has no Isolated label");
    }

    /** A run on a Hard Drive, frozen at 13 % and at 42 %, then its end. */
    private static void checkRun(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> machine.setItem(SequencerMachine.SLOT_DNA_INPUT,
                tube(sample(EntityInit.TYRANNOSAURUS_REX.get(), null, 0.04))));
        freezeRunAt(fixture, 130);
        GuiPoint helix = atPanel(fixture, 120, 161);
        fixture.pointAtGui(helix.x(), helix.y());
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(GuiProbe.text(
                        GuiProbe.screen(client, screen(client), helix.x(), helix.y())).stream()
                        .anyMatch(line -> line.value().equals("18s (13%)")),
                "The helix has no tip with 18s (13%) under the pointer"));
        fixture.capture("f14_t17_helix_tip");

        fixture.command("tick unfreeze");
        freezeRunAt(fixture, 420);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Sequencing 42%"));
        context.waitTicks(SETTLE_TICKS);
        capture(fixture, "f14_t17_run_42", AWAY,
                List.of(ROW_BAR_WAVE, HELIX_LIGHT, HELIX_READ_HEAD));

        fixture.command("tick unfreeze");
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "+4% Tyrannosaurus DNA"), RUN_TICKS);
        fixture.capture("f14_t17_sweep");
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !shows(client, screen, MESSAGE_ACCENT));
        context.runOnClient(client -> require(showsText(client, "92%") && showsText(client, "Done")
                        && !shows(client, ROW_BAR_WAVE) && !shows(client, HELIX_READ_HEAD)
                        && !shows(client, HELIX_LIGHT),
                "The end of the run does not show the new percent, a flat bar and a dark helix"));
        capture(fixture, "f14_t17_done", AWAY, List.of());
    }

    /** Freezes the game when the run has done some thousandths, and waits for the client. */
    private static void freezeRunAt(Fixture fixture, int perMille) {
        fixture.world.getServer().waitFor(server ->
                fixture.world.getConnection().getServerPlayer().containerMenu
                                instanceof SequencerMenu menu
                        && menu.getDataSlot(SequencerBlockEntity.DATA_SEQUENCING_PER_MILLE)
                                == perMille, RUN_TICKS);
        fixture.command("tick freeze");
        fixture.context.waitFor(client -> client.gui.screen() instanceof SequencerScreen screen
                && screen.getMenu().getDataSlot(SequencerBlockEntity.DATA_SEQUENCING_PER_MILLE)
                        == perMille);
    }

    /** 30 entries: the wheel scrolls by rows, and a drag of the bar scrolls half way. */
    private static void checkLongList(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> machine.setItem(SequencerMachine.SLOT_STORAGE,
                drive(thirtySpecies())));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Allay"));
        GuiPoint list = row(fixture, 2);
        fixture.pointAtGui(list.x(), list.y());
        context.getInput().scroll(-2);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !showsRow(client, screen, "Allay"));
        context.getInput().scroll(2);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsRow(client, screen, "Allay"));

        GuiPoint thumb = atPanel(fixture, 182, 50);
        fixture.pointAtGui(thumb.x(), thumb.y());
        context.getInput().holdMouse(0);
        context.waitTick();
        GuiPoint middle = atPanel(fixture, 182, 93);
        fixture.pointAtGui(middle.x(), middle.y());
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsRow(client, screen, "Goat") && !showsRow(client, screen, "Allay"));
        context.getInput().releaseMouse(0);
        context.waitTicks(SETTLE_TICKS);
        fixture.pointAtGui(thumb.x(), thumb.y());
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> require(showsRow(client, "Goat"),
                "The list scrolls on after the bar was let go"));
        capture(fixture, "f14_t17_thirty_half", AWAY, List.of(
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                ScrollingButtonListWidget.SCROLL_THUMB_SPRITE));
    }

    /** "Isolated" shows its view in the same frame, and "Regular" brings the list back. */
    private static void checkViewChange(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        GuiPoint isolated = atPanel(fixture, 195, 25);
        fixture.pointAtGui(isolated.x(), isolated.y());
        context.getInput().pressMouse(0);
        context.runOnClient(client -> require(
                !showsRow(client, "Goat") && showsRow(client, "Aggression"),
                "The Isolated view does not show its genes in the frame of the click"));
        fixture.sync();
        click(fixture, atPanel(fixture, 155, 25));
        context.runOnClient(client -> require(
                showsRow(client, "Goat") && !showsRow(client, "Aggression"),
                "The Regular label does not bring the species list back"));
    }

    /** The Isolated view: a locked gene, the run that isolates it, and the other kinds of gene. */
    private static void checkIsolatedView(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> {
            machine.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY);
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
            machine.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, ItemStack.EMPTY);
        });
        click(fixture, atPanel(fixture, 195, 25));
        clickGene(fixture, IMMUNITY_ROW);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Insert a drive"));
        capture(fixture, "f14_t18_no_drive", AWAY, List.of(GLOW_SLOT));
        context.runOnClient(client -> require(
                showsText(client, "0/4") && showsText(client, "Next: Armadillo to 100%"),
                "The view does not show what a gene needs with no drive"));

        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, drive(donors())));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "2 of 23 isolated"));
        // The card shows two and a half rows of Immunity's four animals; the turtle is the last.
        GuiPoint animals = atPanel(fixture, 260, 85);
        fixture.pointAtGui(animals.x(), animals.y());
        context.getInput().scroll(-2);
        context.waitTicks(2 * SETTLE_TICKS);
        context.runOnClient(client -> {
            requireChipRightOfLabels(client);
            require(showsText(client, "Locked") && showsText(client, "70%")
                            && showsText(client, "Next: Turtle to 100%")
                            && !showsText(client, "Edit it in the Edit tab \u2192"),
                    "The card of Immunity does not show its state and its next step");
        });
        capture(fixture, "f14_t18_locked", AWAY, List.of(GENE_MARK,
                Constants.modLoc("sequencer/row_selected_gene"),
                Constants.modLoc("sequencer/gene_square"),
                Constants.modLoc("sequencer/gene_square_filled"),
                Constants.modLoc("sequencer/gene_square_isolated"),
                Constants.modLoc("sequencer/badge_locked"),
                Constants.modLoc("sequencer/animal_tick")));
        checkIsolatingRun(fixture);
        checkEditLink(fixture);
        checkOtherGenes(fixture);
        click(fixture, atPanel(fixture, 155, 25));
    }

    /** A turtle sample of 30 %: its bar waves while it fills, and its end isolates Immunity. */
    private static void checkIsolatingRun(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> machine.setItem(SequencerMachine.SLOT_DNA_INPUT,
                tube(sample(EntityTypes.TURTLE, null, 0.3))));
        freezeRunAt(fixture, 420);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Sequencing 42%")
                        && showsText(client, screen, "82%"));
        context.waitTicks(SETTLE_TICKS);
        capture(fixture, "f14_t18_run_42", AWAY, List.of(ROW_BAR_WAVE, HELIX_READ_HEAD));
        context.runOnClient(client -> require(showsText(client, "Locked"),
                "The gene is isolated before the run ends"));

        fixture.command("tick unfreeze");
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Immunity isolated")
                        && isolatedMessageClipHeight(client, screen) == MESSAGE_CLIP_HEIGHT,
                RUN_TICKS);
        context.waitTicks(2);
        fixture.capture("f14_t18_message");
        context.runOnClient(client -> require(showsText(client, "3 of 23 isolated")
                        && showsText(client, "Edit it in the Edit tab \u2192")
                        && !shows(client, ROW_BAR_WAVE) && !shows(client, HELIX_LIGHT),
                "The end of the run does not show the isolated gene with a flat bar"));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && isolatedMessageClipHeight(client, screen) == 0);
        capture(fixture, "f14_t18_isolated", AWAY, List.of(GENE_MARK,
                Constants.modLoc("sequencer/row_selected_isolated"),
                Constants.modLoc("sequencer/badge_isolated"),
                Constants.modLoc("sequencer/chip_dot")));
        context.runOnClient(WidgetSpritesClientGameTest::requireChipRightOfLabels);
    }

    private static int isolatedMessageClipHeight(Minecraft client, SequencerScreen screen) {
        return clipHeight(client, screen, Constants.modLoc("sequencer/message_accent_isolated"));
    }

    /** A click on the purple line opens the Edit tab in its Advanced view in the same frame. */
    private static void checkEditLink(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        GuiPoint link = atPanel(fixture, 250, 114);
        fixture.pointAtGui(link.x(), link.y());
        context.getInput().pressMouse(0);
        context.runOnClient(client -> require(!showsText(client, "3 of 23 isolated")
                        && underlineIsUnder(client, "Advanced"),
                "A click on the purple line does not open the Edit tab in its Advanced view"));
        fixture.sync();
        context.waitTicks(SETTLE_TICKS);
        GuiPoint immunity = atPanel(fixture, 42, 113);
        context.runOnClient(client -> {
            var state = GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y());
            var selected = boxOf(GuiProbe.blits(client, state, editSprite("gene_bar_selected")));
            boolean picked = selected.filter(box ->
                    box.containsPoint(immunity.x(), immunity.y())).isPresent();
            require(picked && underlineIsUnder(client, "Advanced"),
                    "The Edit link did not pick the isolated Immunity gene");
        });
        capture(fixture, "f14_t18_edit_tab", AWAY, List.of(PANEL_RAISED,
                editSprite("gene_bar_selected"), editSprite("centre_track")));
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        // Back to the Isolated view; the Edit tab goes back to its Basic view when it hides.
        click(fixture, atPanel(fixture, 131, 10));
        click(fixture, atPanel(fixture, 195, 25));
    }

    private static void checkOtherGenes(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        clickGene(fixture, NOCTURNAL_ROW);
        capture(fixture, "f14_t18_dark_animals", AWAY, List.of());
        clickGene(fixture, SIZE_ROW);
        context.runOnClient(client -> require(
                showsText(client, "1/14") && showsText(client, "Axolotl"),
                "The card of Size does not start at its first animal"));
        GuiPoint animals = atPanel(fixture, 260, 85);
        fixture.pointAtGui(animals.x(), animals.y());
        context.getInput().scroll(-2);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !showsText(client, screen, "Axolotl"));
        context.waitTicks(SETTLE_TICKS);
        capture(fixture, "f14_t18_size", AWAY, List.of(
                ScrollingButtonListWidget.SCROLL_THUMB_SPRITE));

        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, drive(threeFishColours())));
        clickGene(fixture, COLOUR_ROW);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "3/15"));
        context.waitTicks(SETTLE_TICKS);
        capture(fixture, "f14_t18_colour", AWAY, List.of());
        context.runOnClient(client -> require(showsText(client, "Every color but black")
                        && showsText(client, "Next: Orange fish"),
                "The card of the colour gene does not name the next colour"));
        clickGene(fixture, GENDER_ROW);
        context.waitTicks(SETTLE_TICKS);
        capture(fixture, "f14_t18_gender", AWAY, List.of());
        context.runOnClient(client -> require(showsText(client, "No animal gives this gene")
                        && showsText(client, "Locked"),
                "The card of Gender does not say that no animal gives it"));
    }

    /** The Sequence tab in the narrow frame, and in the wide one with no room beside it. */
    private static void checkSmallWindows(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        click(fixture, atPanel(fixture, 131, 10));
        changeSequencer(fixture, machine -> {
            machine.setItem(SequencerMachine.SLOT_STORAGE, drive(nineSpecies()));
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
            machine.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, ItemStack.EMPTY);
        });
        var original = context.computeOnClient(client -> new WindowSize(
                client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight(),
                client.options.guiScale().get()));
        try {
            resize(fixture, "narrow 320", new WindowSize(640, 520, 2), 320);
            checkNarrowTab(fixture, "_320");
            checkNarrowFocus(fixture);
            checkNewPeriod(fixture);
            checkNarrowLongName(fixture);
            checkCardWithoutDrive(fixture);
            resize(fixture, "narrow 350", new WindowSize(700, 520, 2), 350);
            checkNarrowTab(fixture, "_350");
            checkWideAgain(fixture);
            resize(fixture, "wide 360", new WindowSize(1080, 720, 3), 360);
            capturePartsApart(fixture, "f14_t19_wide_360", "list_panel", "card_panel");
        } finally {
            context.getInput().resizeWindow(original.width(), original.height());
            context.runOnClient(client -> {
                client.options.guiScale().set(original.scale());
                client.resizeGui();
            });
        }
    }

    /** The list, the card and the way back in both views, then a run; the list shows at the end. */
    private static void checkNarrowTab(Fixture fixture, String suffix) {
        ClientGameTestContext context = fixture.context;
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Insert a sample"));
        capturePartsApart(fixture, "f14_t19_species" + suffix, "list_panel");
        GuiPoint list = atNarrowFrame(fixture, 80, 52);
        fixture.pointAtGui(list.x(), list.y());
        context.getInput().scroll(-3);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !showsRow(client, screen, "Cow")
                        && showsRow(client, screen, "Tyrannosaurus"));
        // The scrolling eases to its place in less than half a second.
        context.waitTicks(2 * SETTLE_TICKS);
        // Tyrannosaurus is the sixth row, and three rows are scrolled away.
        GuiPoint rex = atNarrowFrame(fixture, 80, 45 + 2 * 16 + 7);
        fixture.pointAtGui(rex.x(), rex.y());
        context.getInput().pressMouse(0);
        context.runOnClient(client -> require(showsText(client, "Species")
                        && showsText(client, "Carnivore") && showsText(client, "Hatched")
                        && !showsRow(client, "Wolf"),
                "A click on a row does not show its card in the same frame"));
        fixture.sync();
        context.waitTicks(2 * SETTLE_TICKS);
        capturePartsApart(fixture, "f14_t19_species_card" + suffix, "card_panel");
        click(fixture, atNarrowFrame(fixture, 60, 45));
        context.runOnClient(client -> require(showsRow(client, "Tyrannosaurus")
                        && !showsRow(client, "Cow") && !showsText(client, "Carnivore"),
                "Back does not show the list at its old place"));

        click(fixture, atNarrowFrame(fixture, 180, 25));
        clickGene(fixture, IMMUNITY_ROW);
        context.runOnClient(client -> require(showsText(client, "Genes")
                        && showsText(client, "Next: Armadillo to 100%"),
                "A click on a gene does not show its card"));
        context.waitTicks(2 * SETTLE_TICKS);
        capturePartsApart(fixture, "f14_t19_gene_card" + suffix, "card_panel");
        click(fixture, atNarrowFrame(fixture, 60, 45));
        context.waitTicks(2 * SETTLE_TICKS);
        capturePartsApart(fixture, "f14_t19_genes" + suffix, "list_panel");
        click(fixture, atNarrowFrame(fixture, 140, 25));
        checkNarrowRun(fixture, suffix);
    }

    private static void checkNarrowRun(Fixture fixture, String suffix) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> machine.setItem(SequencerMachine.SLOT_DNA_INPUT,
                tube(sample(EntityInit.TYRANNOSAURUS_REX.get(), null, 0.04))));
        freezeRunAt(fixture, 420);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Sequencing 42%"));
        context.waitTicks(SETTLE_TICKS);
        capturePartsApart(fixture, "f14_t19_run" + suffix, "list_panel");
        click(fixture, atNarrowFrame(fixture, 80, 45 + 2 * 16 + 7));
        context.waitTicks(2 * SETTLE_TICKS);
        capturePartsApart(fixture, "f14_t19_run_card" + suffix, "card_panel");
        click(fixture, atNarrowFrame(fixture, 60, 45));
        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY));
        fixture.command("tick unfreeze");
        GuiPoint list = atNarrowFrame(fixture, 80, 52);
        fixture.pointAtGui(list.x(), list.y());
        context.getInput().scroll(GENE_SCROLL_STEPS);
        context.waitTicks(2 * SETTLE_TICKS);
    }

    /**
     * Enter on the list opens the card of its row, and Enter on the link goes back. A click on a
     * row and on the link do the same, and the keyboard goes on from there.
     */
    private static void checkNarrowFocus(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        chooseTabWithKeyboard(fixture, "Species on the drive");
        context.runOnClient(client -> require(showsText(client, "Hatched")
                        && focuses(screen(client), "Species"),
                "Enter on the list does not open the card with the focus on its link"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        context.runOnClient(client -> require(!showsText(client, "Hatched")
                        && focuses(screen(client), "Species on the drive"),
                "Enter on the link does not bring the list back with the focus"));

        click(fixture, atNarrowFrame(fixture, 80, 52));
        context.runOnClient(client -> require(showsText(client, "Hatched")
                        && focuses(screen(client), "Species"),
                "A click on a row does not open the card with the focus on its link"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        context.runOnClient(client -> require(!showsText(client, "Hatched"),
                "Enter after a click on a row does not go back to the list"));
        click(fixture, atNarrowFrame(fixture, 80, 52));
        click(fixture, atNarrowFrame(fixture, 60, 45));
        context.runOnClient(client -> require(!showsText(client, "Hatched")
                        && focuses(screen(client), "Species on the drive"),
                "A click on the link does not bring the list back with the focus"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        context.runOnClient(client -> require(showsText(client, "Hatched"),
                "Enter after a click on the link does not open the card of the row"));
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
    }

    /** A name that is too long for its row ends in "…" and shows whole at the pointer. */
    private static void checkNarrowLongName(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        // The rabbit is the eighth row, and three rows are scrolled away.
        GuiPoint rabbit = atNarrowFrame(fixture, 80, 45 + 4 * 16 + 7);
        fixture.pointAtGui(rabbit.x(), rabbit.y());
        context.getInput().scroll(-3);
        context.waitTicks(2 * SETTLE_TICKS);
        context.runOnClient(client -> {
            require(!showsText(client, "White Splotched Rabbit") && text(client).stream()
                            .anyMatch(line -> line.value().matches("White Spl.*…")),
                    "The row does not cut a name that is too long");
            require(GuiProbe.text(GuiProbe.screen(client, screen(client), rabbit.x(), rabbit.y()))
                            .stream()
                            .anyMatch(line -> line.value().equals("White Splotched Rabbit")),
                    "The pointer on a cut name does not show it whole");
        });
        fixture.capture("f14_t19_long_name_320");
        context.getInput().scroll(3);
        context.waitTicks(2 * SETTLE_TICKS);
    }

    /** The list comes back when the drive of an open card goes, also under an open pop-up. */
    private static void checkCardWithoutDrive(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        click(fixture, atNarrowFrame(fixture, 80, 52));
        context.runOnClient(client -> require(showsText(client, "Hatched"),
                "A click on the first row does not open its card"));
        click(fixture, atNarrowFrame(fixture, 18, 52));
        waitForPopup(context, "A click on the drive slot");
        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Insert a storage drive"));
        waitForPopup(context, "A drive that goes");
        click(fixture, AWAY);
        context.runOnClient(client -> requirePopupClosed(client, "A click outside the frame"));
        context.waitTicks(2 * SETTLE_TICKS);
        capturePartsApart(fixture, "f14_t19_no_drive_320", "list_panel");
        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, drive(nineSpecies())));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsRow(client, screen, "Cow"));
    }

    /** From an open narrow card to 351 px: the list with its selected row, and the card beside it. */
    private static void checkWideAgain(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        click(fixture, atNarrowFrame(fixture, 80, 45 + 16 + 7));
        context.runOnClient(client -> require(showsText(client, "Modern")
                        && showsText(client, "Herbivore") && !showsRow(client, "Cow"),
                "A click on the cow does not open its card"));
        resize(fixture, "wide 351", new WindowSize(702, 520, 2), 351);
        context.runOnClient(client -> require(showsRow(client, "Cow")
                        && showsText(client, "Modern · Herbivore") && !showsText(client, "Species"),
                "The wide frame does not show the list and the card of the selected row"));
        capturePartsApart(fixture, "f14_t19_wide_351", "list_panel", "card_panel");
    }

    /**
     * Requires that the drawn parts of the Sequence tab and of the frame do not cross, then takes
     * the picture.
     *
     * @param panels the sprites of the panels that the frame must show
     */
    private static void capturePartsApart(Fixture fixture, String name, String... panels) {
        // The hover light of a view label has the sprite of the chip, and fades in this time.
        fixture.pointAtGui(AWAY.x(), AWAY.y());
        fixture.context.waitTicks(2 * SETTLE_TICKS);
        fixture.context.runOnClient(client -> {
            requireFramePartsInWindow(screen(client), name);
            Map<String, ScreenRectangle> parts = drawnParts(client);
            for (String panel : panels) {
                require(parts.containsKey(panel), name + " does not show " + panel);
            }
            List<String> names = List.copyOf(parts.keySet());
            for (int i = 0; i < names.size(); i++) {
                for (int j = i + 1; j < names.size(); j++) {
                    ScreenRectangle one = parts.get(names.get(i));
                    ScreenRectangle other = parts.get(names.get(j));
                    require(!one.overlaps(other), name + ": " + names.get(i) + " at " + one
                            + " crosses " + names.get(j) + " at " + other);
                }
            }
        });
        capture(fixture, name, AWAY, List.of());
    }

    /** Returns the boxes of what the Sequence tab and the frame draw, by name. */
    private static Map<String, ScreenRectangle> drawnParts(Minecraft client) {
        SequencerScreen screen = screen(client);
        Map<String, ScreenRectangle> parts = new LinkedHashMap<>();
        for (var child : screen.children()) {
            String type = child.getClass().getSimpleName();
            if (!(child instanceof AbstractWidget widget) || !widget.visible) {
                continue;
            }
            String name = type + " " + widget.getMessage().getString();
            if (type.equals("ViewLabel")) {
                // The click boxes of the two labels share 2 px in the mock-up; the texts do not.
                parts.put(name, new ScreenRectangle(
                        widget.getX() + 4, widget.getY(), widget.getWidth() - 8, widget.getHeight()));
            } else if (List.of("StatusBarWidget", "TabButton").contains(type)) {
                parts.put(name, widget.getRectangle());
            }
        }
        var state = GuiProbe.screen(client, screen, AWAY.x(), AWAY.y());
        for (String panel : List.of("list_panel", "card_panel")) {
            boxOf(GuiProbe.blits(client, state, Constants.modLoc("sequencer/" + panel)))
                    .ifPresent(box -> parts.put(panel, box));
        }
        int chipTop = screen.topPos() + 21;
        boxOf(GuiProbe.blits(client, state, CHIP_FRAME).stream()
                .filter(blit -> blit.y0() >= chipTop && blit.y1() <= chipTop + StatusChip.HEIGHT)
                .toList()).ifPresent(box -> parts.put("status chip", box));
        var menu = screen.getMenu();
        for (Slot slot : List.of(menu.storageDisplaySlot, menu.dnaInputDisplaySlot,
                menu.emptyVialOutputDisplaySlot)) {
            parts.put("slot " + slot.index, new ScreenRectangle(
                    screen.leftPos() + slot.x - 3, screen.topPos() + slot.y - 3, 21, 21));
        }
        for (GuiProbe.DrawnText line : GuiProbe.text(state)) {
            if (List.of("Drive", "DNA in", "Leftover").contains(line.value())) {
                parts.put("label " + line.value(), new ScreenRectangle(line.x(), line.y(),
                        client.font.width(line.value()), client.font.lineHeight));
            }
        }
        return parts;
    }

    private static Optional<ScreenRectangle> boxOf(List<BlitRenderState> blits) {
        if (blits.isEmpty()) {
            return Optional.empty();
        }
        int left = blits.stream().mapToInt(BlitRenderState::x0).min().orElseThrow();
        int top = blits.stream().mapToInt(BlitRenderState::y0).min().orElseThrow();
        int right = blits.stream().mapToInt(BlitRenderState::x1).max().orElseThrow();
        int bottom = blits.stream().mapToInt(BlitRenderState::y1).max().orElseThrow();
        return Optional.of(new ScreenRectangle(left, top, right - left, bottom - top));
    }

    /** Returns a point from the left top corner of the narrow frame. */
    private static GuiPoint atNarrowFrame(Fixture fixture, int x, int y) {
        // The 320 px frame is in the middle of the 351 px screen.
        return atPanel(fixture, 15 + x, y);
    }

    /** The eight species and a rabbit whose name is too long for a row; only Wolf is below it. */
    private static DriveData nineSpecies() {
        return eightSpecies().withSample(sample(EntityTypes.RABBIT, "white_splotched", 0.71));
    }

    /** Scrolls the gene list to a row and clicks the row. */
    private static void clickGene(Fixture fixture, int index) {
        GuiPoint list = row(fixture, 0);
        fixture.pointAtGui(list.x(), list.y());
        fixture.context.getInput().scroll(GENE_SCROLL_STEPS);
        int steps = Math.clamp(index - 2, 0, GENE_SCROLL_STEPS);
        if (steps > 0) {
            fixture.context.getInput().scroll(-steps);
        }
        // The scrolling eases to its place in less than half a second.
        fixture.context.waitTicks(2 * SETTLE_TICKS);
        click(fixture, row(fixture, index - steps));
    }

    /**
     * The animals of the mock-up, and the other two animals that give Immunity in full: Immunity
     * needs 30 % of a turtle, and two genes are isolated.
     */
    private static DriveData donors() {
        return DriveData.EMPTY
                // The Edit link needs an editable base on the same drive as Immunity.
                .withSample(sample(EntityInit.TYRANNOSAURUS_REX.get(), null, 1.0))
                .withSample(sample(EntityTypes.ARMADILLO, null, 1.0))
                .withSample(sample(EntityTypes.MOOSHROOM, null, 1.0))
                .withSample(sample(EntityTypes.PIG, null, 1.0))
                .withSample(sample(EntityTypes.TURTLE, null, 0.7))
                .withSample(sample(EntityTypes.HORSE, "black", 1.0))
                .withSample(sample(EntityTypes.HOGLIN, null, 1.0))
                .withSample(sample(EntityTypes.COW, null, 1.0))
                .withSample(sample(EntityTypes.BAT, null, 0.6))
                .withSample(sample(EntityTypes.PANDA, null, 0.45));
    }

    private static DriveData threeFishColours() {
        return DriveData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"fish_colours\": [\"white\", \"red\", \"light_blue\"]}")).getOrThrow();
    }

    private static DNAData sample(EntityType<?> type, String variant, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setVariant(variant);
        sample.setDnaPercentage(fraction);
        return sample;
    }

    private static ItemStack tube(DNAData sample) {
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(tube);
        return tube;
    }

    private static ItemStack drive(DriveData data) {
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        data.saveTo(drive);
        return drive;
    }

    /** Eight entries, most with the percents of the mock-up; Tyrannosaurus is the sixth row. */
    private static DriveData eightSpecies() {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        DriveData data = DriveData.EMPTY
                .withSample(sample(EntityInit.VELOCIRAPTOR.get(), null, 0.62))
                .withSample(sample(rex, null, 0.88))
                .withSample(sample(EntityInit.TRICERATOPS.get(), null, 0.35))
                .withSample(sample(EntityInit.GALLIMIMUS.get(), null, 1.0))
                .withSample(sample(EntityInit.BRACHIOSAURUS.get(), null, 0.21))
                .withSample(sample(EntityTypes.COW, null, 0.54))
                .withSample(sample(EntityTypes.CAT, "minecraft:tabby", 0.46))
                .withSample(sample(EntityTypes.WOLF, null, 0.93))
                .withFailedEgg(rex);
        for (int egg = 0; egg < 4; egg++) {
            data = data.withHatch(rex);
        }
        return data;
    }

    private static DriveData thirtySpecies() {
        List<EntityType<?>> types = List.of(EntityTypes.ALLAY, EntityTypes.ARMADILLO,
                EntityTypes.AXOLOTL, EntityTypes.BAT, EntityTypes.BEE, EntityTypes.CAMEL,
                EntityTypes.CHICKEN, EntityTypes.COD, EntityTypes.COW, EntityTypes.DOLPHIN,
                EntityTypes.DONKEY, EntityTypes.FOX, EntityTypes.FROG, EntityTypes.GLOW_SQUID,
                EntityTypes.GOAT, EntityTypes.HOGLIN, EntityTypes.HORSE, EntityTypes.LLAMA,
                EntityTypes.MOOSHROOM, EntityTypes.OCELOT, EntityTypes.PANDA, EntityTypes.PIG,
                EntityTypes.POLAR_BEAR, EntityTypes.RABBIT, EntityTypes.SALMON, EntityTypes.SHEEP,
                EntityTypes.SQUID, EntityTypes.STRIDER, EntityTypes.TURTLE, EntityTypes.WOLF);
        require(types.size() == 30, "The long list has " + types.size() + " entries");
        DriveData data = DriveData.EMPTY;
        for (int i = 0; i < types.size(); i++) {
            data = data.withSample(sample(types.get(i), null, (i * 37 % 100 + 1) / 100.0));
        }
        return data;
    }

    /** Returns the middle of a row of the species list that is not scrolled. */
    private static GuiPoint row(Fixture fixture, int index) {
        return atPanel(fixture, 80, 45 + index * 16 + 7);
    }

    /** Returns true when a row of the species list shows a name: its text is at (4, 4) there. */
    private static boolean showsRow(Minecraft client, String name) {
        return showsRow(client, screen(client), name);
    }

    static boolean showsRow(Minecraft client, SequencerScreen screen, String name) {
        return text(client, screen).stream().anyMatch(
                line -> line.value().equals(name) && line.x() == 4 && line.y() == 4);
    }

    /** Moves the screen's clock on until the message is about half covered on its way out. */
    private static void coverHalfOfTheMessage(Minecraft client) {
        try {
            Field clock = SequencerScreen.class.getDeclaredField("frameSeconds");
            clock.setAccessible(true);
            SequencerScreen screen = screen(client);
            int height = messageClipHeight(client, screen);
            require(height == MESSAGE_CLIP_HEIGHT, "The event message is not fully shown");
            while (height > HALF_MESSAGE_CLIP_HEIGHT) {
                clock.setDouble(screen, clock.getDouble(screen) + 0.002);
                height = messageClipHeight(client, screen);
            }
            require(height > 0, "The event message went with no part-way height");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot move the clock of the screen", exception);
        }
    }

    /** Returns the clip height, zero for no message, or -1 for an unclipped message. */
    private static int messageClipHeight(Minecraft client, SequencerScreen screen) {
        return clipHeight(client, screen, MESSAGE_ACCENT);
    }

    private static int clipHeight(Minecraft client, SequencerScreen screen, Identifier accent) {
        var blits = GuiProbe.blits(client,
                GuiProbe.screen(client, screen, AWAY.x(), AWAY.y()), accent);
        if (blits.isEmpty()) {
            return 0;
        }
        var clip = blits.getFirst().scissorArea();
        return clip == null ? -1 : clip.height();
    }

    private static void changeSequencer(Fixture fixture, Consumer<SequencerBlockEntity> change) {
        fixture.world.getServer().runOnServer(server -> change.accept(
                (SequencerBlockEntity) server.overworld().getBlockEntity(Fixture.MASTER)));
        fixture.sync();
    }

    private static void waitForPopup(ClientGameTestContext context, String action) {
        long start = System.nanoTime();
        context.waitFor(client -> {
            var state = GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y());
            if (GuiProbe.hasSprite(client, state, SLOT_DIALOG)) {
                require(!GuiProbe.hasSprite(client, state, POPUP_OUTLINE),
                        action + " showed the frame before the outline arrived");
                return true;
            }
            require(System.nanoTime() - start < POPUP_TIMEOUT_NANOS, action + " shows no pop-up");
            return false;
        });
    }

    private static void requirePopupClosed(Minecraft client, String action) {
        var menu = screen(client).getMenu();
        require(!shows(client, SLOT_DIALOG)
                        && menu.inventorySlots.stream().noneMatch(Slot::isActive),
                action + " leaves the pop-up open");
    }

    private static boolean shows(Minecraft client, Identifier sprite) {
        return shows(client, screen(client), sprite);
    }

    private static boolean shows(Minecraft client, SequencerScreen screen, Identifier sprite) {
        return GuiProbe.hasSprite(client,
                GuiProbe.screen(client, screen, AWAY.x(), AWAY.y()), sprite);
    }

    private static boolean showsText(Minecraft client, String value) {
        return showsText(client, screen(client), value);
    }

    private static boolean showsText(Minecraft client, SequencerScreen screen, String value) {
        return text(client, screen).stream().anyMatch(line -> line.value().equals(value));
    }

    private static List<GuiProbe.DrawnText> text(Minecraft client) {
        return text(client, screen(client));
    }

    private static List<GuiProbe.DrawnText> text(Minecraft client, SequencerScreen screen) {
        return GuiProbe.text(GuiProbe.screen(client, screen, AWAY.x(), AWAY.y()));
    }

    private static void capture(Fixture fixture, String name, GuiPoint mouse,
            List<Identifier> sprites) {
        fixture.pointAtGui(mouse.x(), mouse.y());
        fixture.context.waitTick();
        fixture.context.runOnClient(client -> {
            var state = GuiProbe.screen(client, screen(client), mouse.x(), mouse.y());
            for (Identifier sprite : sprites) {
                require(GuiProbe.hasSprite(client, state, sprite),
                        name + " did not draw " + sprite);
            }
            for (String widget : VANILLA_WIDGETS) {
                Identifier vanilla = Identifier.withDefaultNamespace("widget/" + widget);
                require(!GuiProbe.hasSprite(client, state, vanilla),
                        name + " drew vanilla sprite " + vanilla);
            }
        });
        fixture.capture(name);
    }

    private static void click(Fixture fixture, GuiPoint point) {
        fixture.pointAtGui(point.x(), point.y());
        fixture.context.getInput().pressMouse(0);
        fixture.sync();
    }

    private static GuiPoint atPanel(Fixture fixture, int x, int y) {
        return fixture.context.computeOnClient(client -> new GuiPoint(
                screen(client).leftPos() + x, screen(client).topPos() + y));
    }

    private static GuiPoint center(AbstractWidget widget) {
        return new GuiPoint(widget.getX() + widget.getWidth() / 2,
                widget.getY() + widget.getHeight() / 2);
    }

    private static SequencerScreen screen(Minecraft client) {
        require(client.gui.screen() instanceof SequencerScreen, "Expected the Sequencer screen");
        return (SequencerScreen) client.gui.screen();
    }

    /** A language with another text for one key. */
    private static final class OneOtherText extends Language {
        private final Language base;
        private final String key;
        private final String text;

        OneOtherText(Language base, String key, String text) {
            this.base = base;
            this.key = key;
            this.text = text;
        }

        @Override
        public String getOrDefault(String id, String fallback) {
            return id.equals(this.key) ? this.text : this.base.getOrDefault(id, fallback);
        }

        @Override
        public boolean has(String id) {
            return this.base.has(id);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return this.base.isDefaultRightToLeft();
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText logicalOrder) {
            return this.base.getVisualOrder(logicalOrder);
        }
    }

    private record GuiPoint(int x, int y) {
    }

    /**
     * The widgets that were active on each tab before the first pop-up opened.
     *
     * @param sequence the names of the Sequence tab's active widgets
     * @param edit the names of the Edit tab's active widgets
     */
    private record ActiveControls(Set<String> sequence, Set<String> edit) {
    }

    private record WindowSize(int width, int height, int scale) {
    }
}
