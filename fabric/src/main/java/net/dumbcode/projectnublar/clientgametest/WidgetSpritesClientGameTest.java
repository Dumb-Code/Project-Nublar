package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.client.widget.AdvancedColorWidget;
import net.dumbcode.projectnublar.client.widget.BorderedButton;
import net.dumbcode.projectnublar.client.widget.DNASlider;
import net.dumbcode.projectnublar.client.widget.EntityWidget;
import net.dumbcode.projectnublar.client.widget.GeneButton;
import net.dumbcode.projectnublar.client.widget.GeneSlider;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.widget.DropdownSprites;
import net.dumbcode.projectnublar.gui.widget.EditBox;
import net.dumbcode.projectnublar.gui.widget.FilteredSelectionWidget;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.gui.widget.SliderSprites;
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
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * P8. The Sequencer's Nublar widget sprites on each tab that draws them.
 * <p>
 * {@code f110_p08_dna_sliders} shows the basic Edit tab's DNA sliders: the select boxes in the
 * text box frame, the Nublar slider tracks and handles.
 * {@code f110_p08_slider_normal} shows a percentage gene's slider in Advanced Edit.
 * {@code f110_p08_slider_highlight} shows its highlighted handle under the pointer.
 * {@code f110_p08_slider_track} shows the highlighted track after arrow-key navigation.
 * {@code f110_p08_dropdown_closed} and {@code f110_p08_dropdown_open}: the Color editor's
 * closed down arrow and open up arrow, with the open filter focused in the focused text box frame,
 * the list in the text box frame and its scroll bar. {@code f110_p08_dropdown_row}: the row under
 * the pointer in the highlighted button frame and the ribbed thumb.
 * {@code f110_p08_scroll_normal} and {@code f110_p08_scroll_highlight} show the species list of the
 * SSD beside its info card, with its normal thumb and its ribbed thumb on hover.
 * {@code f110_p08_synthesis_normal} and {@code f110_p08_synthesis_highlight}: the Synthesis
 * tab's Begin button at rest and under the pointer.
 * {@code f14_t15_tab_hover} shows the white hover light on the Edit tab under the pointer.
 * {@code f14_t15_narrow_330} and {@code f14_t15_narrow_320} show the 320 px narrow frame in a
 * window 330 and 320 GUI pixels wide, with the status bar inside the window.
 * {@code f14_t15_wide_scale_1} and {@code f14_t15_wide_scale_3} show the wide frame at GUI scales 1
 * and 3.
 * {@code f14_t16_popup_outline} and {@code f14_t16_popup} show the pop-up of the sample slot while
 * its outline grows and after it, over the dimmed page.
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
 * {@code f14_t17_sweep} shows the sweep of light after the end of the run, and
 * {@code f14_t17_done} the full helix with the leftover tube.
 * {@code f14_t17_leftover_full} shows a run that waits for room: the glow on the full leftover slot
 * and the red "Output full" chip right of "Isolated" (D533). {@code f14_t17_chip_cut} shows a
 * longer text on that chip, cut, and its whole text at the pointer.
 * {@code f14_t17_thirty_half} shows 30 entries, scrolled half way by a drag of the bar.
 * {@code f14_t17_edit_scrolled} shows the animal list of the Edit tab after three wheel steps, and
 * {@code f14_t17_edit_rebuilt} the same list with the three dinosaurs of the drive, from the top.
 * {@code f14_t18_no_drive} shows the Isolated view with no drive: what each gene needs.
 * {@code f14_t18_locked} shows a drive with "3 of 19 isolated" and the card of a locked gene with
 * "Next: Turtle to 100%", and {@code f14_t18_run_42} the same gene while a turtle sample runs.
 * {@code f14_t18_message} shows the message of the end of that run, and {@code f14_t18_isolated}
 * the purple row and card with the line to the Edit tab. {@code f14_t18_edit_tab} shows the tab
 * that a click on the line opens. {@code f14_t18_dark_animals} shows the bars of two dark animals,
 * which are a little lighter than the animals. {@code f14_t18_size} shows the 13 animals of one gene, scrolled.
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
    /** The places of some genes in the list, which is sorted by name. */
    private static final int COLOUR_ROW = 1;
    private static final int GENDER_ROW = 5;
    private static final int IMMUNITY_ROW = 10;
    private static final int NOCTURNAL_ROW = 13;
    private static final int SIZE_ROW = 15;
    /** The most wheel steps that the gene list can scroll: 21 rows, of which 6 show. */
    private static final int GENE_SCROLL_STEPS = 15;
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
            checkSliders(fixture);
            checkDropdown(fixture);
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
        machine.setItem(SequencerMachine.SLOT_EMPTY_TUBE_INPUT,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
    }

    private static void rigGenome(SequencerBlockEntity machine) {
        var rex = EntityInit.TYRANNOSAURUS_REX.get();
        // A full hoglin sample unlocks Aggression. Eight distinct rows overflow the sample list.
        DriveData storage = DriveData.EMPTY;
        for (EntityType<?> type : List.of(rex, EntityTypes.HOGLIN, EntityTypes.COW, EntityTypes.PIG,
                EntityTypes.SHEEP, EntityTypes.CHICKEN, EntityTypes.RABBIT, EntityTypes.HORSE)) {
            DNAData sample = new DNAData();
            sample.setEntityType(type);
            sample.setDnaPercentage(1.0);
            storage = storage.withSample(sample);
        }
        ItemStack drive = new ItemStack(ItemInit.SSD.get());
        storage.saveTo(drive);
        machine.setItem(SequencerMachine.SLOT_STORAGE, drive);
        DinoData genome = new DinoData();
        genome.setBaseDino(rex);
        genome.addEntity(new DinoData.EntityInfo(rex, null), 100);
        machine.setDinoData(genome);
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

    private static void checkSliders(Fixture fixture) {
        click(fixture, atPanel(fixture, 210, 10));
        fixture.context.runOnClient(client -> require(screen(client).children().stream()
                        .anyMatch(child -> child instanceof DNASlider slider && slider.visible),
                "The basic Edit tab shows no DNA slider"));
        capture(fixture, "f110_p08_dna_sliders", AWAY, List.of(EditBox.FRAME_SPRITE,
                SliderSprites.NUBLAR.track(), SliderSprites.NUBLAR.handle()));
        click(fixture, atPanel(fixture, 49, 13));
        GuiPoint gene = fixture.context.computeOnClient(client -> center(
                geneButton(screen(client), false)));
        click(fixture, gene);
        GuiPoint slider = fixture.context.computeOnClient(client -> {
            GeneSlider widget = geneSlider(screen(client));
            require(widget != null,
                    "Advanced Edit did not open the selected gene's percentage slider");
            return center(widget);
        });
        var sprites = SliderSprites.NUBLAR;
        capture(fixture, "f110_p08_slider_normal", AWAY,
                List.of(sprites.track(), sprites.handle()));
        capture(fixture, "f110_p08_slider_highlight", slider,
                List.of(sprites.track(), sprites.handleHighlighted()));
        // NGLSlider handles arrow keys itself and does not forward Enter to AbstractSliderButton.
        // Moving focus right from the gene buttons, then down, reaches the slider outside
        // value-edit mode. Before D531 this path went through the machine frame's warning tab.
        int widgets = fixture.context.computeOnClient(client -> screen(client).children().size());
        for (int step = 0; step < widgets; step++) {
            if (fixture.context.computeOnClient(client -> focusesGeneSlider(screen(client)))) {
                break;
            }
            boolean onGenes = fixture.context.computeOnClient(
                    client -> screen(client).getFocused() instanceof GeneButton);
            fixture.context.getInput().pressKey(onGenes ? GLFW.GLFW_KEY_RIGHT : GLFW.GLFW_KEY_DOWN);
        }
        fixture.context.runOnClient(client -> require(focusesGeneSlider(screen(client)),
                "Arrow-key navigation did not focus the gene slider"));
        capture(fixture, "f110_p08_slider_track", slider,
                List.of(sprites.trackHighlighted(), sprites.handleHighlighted()));
    }

    private static void checkDropdown(Fixture fixture) {
        GuiPoint gene = fixture.context.computeOnClient(client -> center(
                geneButton(screen(client), true)));
        click(fixture, gene);
        GuiPoint arrow = fixture.context.computeOnClient(client -> {
            var dropdown = dropdown(screen(client));
            require(!dropdown.isExtended(), "The Color dropdown should start closed");
            return new GuiPoint(dropdown.getX() + dropdown.getWidth() - 10, dropdown.getY() + 4);
        });
        capture(fixture, "f110_p08_dropdown_closed", AWAY, List.of(DropdownSprites.NUBLAR.down()));
        click(fixture, arrow);
        GuiPoint filter = atPanel(fixture, 255, 44);
        click(fixture, filter);
        GuiPoint row = fixture.context.computeOnClient(client -> {
            var dropdown = dropdown(screen(client));
            require(dropdown.isExtended() && dropdown.isFocused(),
                    "The Color dropdown should be open with its text filter focused");
            require(dropdown.stream().count() > 4,
                    "The Color dropdown needs more than four rows to show its scroll bar");
            return new GuiPoint(dropdown.getX() + 10, dropdown.getY() + 27);
        });
        capture(fixture, "f110_p08_dropdown_open", filter, List.of(DropdownSprites.NUBLAR.up(),
                EditBox.FRAME_FOCUSED_SPRITE, EditBox.FRAME_SPRITE,
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                ScrollingButtonListWidget.SCROLL_THUMB_SPRITE));
        capture(fixture, "f110_p08_dropdown_row", row, List.of(
                FilteredSelectionWidget.HOVERED_ROW_SPRITE,
                ScrollingButtonListWidget.SCROLL_THUMB_HIGHLIGHTED_SPRITE));
    }

    private static FilteredSelectionWidget<?, ?> dropdown(SequencerScreen screen) {
        AdvancedColorWidget editor = null;
        for (var child : screen.children()) {
            if (child instanceof AdvancedColorWidget colour && colour.visible && colour.active) {
                editor = colour;
            }
        }
        require(editor != null, "The Color gene did not open its dropdown editor");
        for (var child : editor.children()) {
            if (child instanceof FilteredSelectionWidget<?, ?> dropdown) {
                return dropdown;
            }
        }
        throw new IllegalStateException("The Color editor has no dropdown widget");
    }

    private static void checkSynthesis(Fixture fixture) {
        click(fixture, atPanel(fixture, 305, 10));
        GuiPoint button = fixture.context.computeOnClient(client -> {
            var screen = screen(client);
            BorderedButton begin = beginButton(screen);
            require(screen.getMenu().waterInputDisplaySlot.isActive() && begin.active,
                    "The Synthesis tab and Begin button did not activate");
            return center(begin);
        });
        capture(fixture, "f110_p08_synthesis_normal", AWAY, List.of(BorderedButton.SPRITE));
        capture(fixture, "f110_p08_synthesis_highlight", button,
                List.of(BorderedButton.HIGHLIGHTED_SPRITE));
    }

    /** Returns the first active gene button of the Advanced view: Color, or another gene. */
    private static GeneButton geneButton(SequencerScreen screen, boolean colour) {
        for (var child : screen.children()) {
            if (child instanceof GeneButton button && button.active
                    && (button.type == GeneInit.COLOR.get()) == colour) {
                return button;
            }
        }
        throw new IllegalStateException("No active gene button, colour " + colour);
    }

    /** Returns the shown percentage control of the chosen gene, or null when none shows. */
    private static GeneSlider geneSlider(SequencerScreen screen) {
        for (var child : screen.children()) {
            if (child instanceof GeneSlider slider && slider.active && slider.visible) {
                return slider;
            }
        }
        return null;
    }

    private static boolean focusesGeneSlider(SequencerScreen screen) {
        GeneSlider slider = geneSlider(screen);
        return slider != null && screen.getFocused() == slider;
    }

    private static BorderedButton beginButton(SequencerScreen screen) {
        for (var child : screen.children()) {
            if (child instanceof BorderedButton button) {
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
     * The pop-up of the sample slot: it shows with its outline from the first frame, stays open
     * through a resize and closes on a click outside it.
     */
    private static void checkSlotPopup(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        GuiPoint sampleSlot = atPanel(fixture, 35, 161);
        fixture.pointAtGui(sampleSlot.x(), sampleSlot.y());
        context.waitTick();
        context.getInput().pressMouse(0);
        context.runOnClient(client -> {
            requirePopup(client, true, "The click on the sample slot");
            require(showsText(client, "Insert Genetic Material"), "The pop-up has no title");
        });
        fixture.capture("f14_t16_popup_outline");
        fixture.sync();
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !shows(client, screen, POPUP_OUTLINE));
        context.runOnClient(Minecraft::resizeGui);
        context.waitTick();
        context.runOnClient(client -> {
            requirePopup(client, true, "A resize with the pop-up open");
            require(!screen(client).getMenu().storageDisplaySlot.isActive(),
                    "A resize showed a display slot over the dim");
        });
        capture(fixture, "f14_t16_popup", AWAY, List.of(SLOT_DIALOG, GLOW_SLOT,
                Constants.modLoc("sequencer/slot_well")));
        click(fixture, sampleSlot);
        context.runOnClient(client -> requirePopup(client, false, "A second click on the slot"));

        click(fixture, sampleSlot);
        setCarried(fixture, new ItemStack(Items.STONE));
        click(fixture, sampleSlot);
        context.runOnClient(client -> {
            requirePopup(client, false, "A click on the slot with a carried stack");
            var menu = screen(client).getMenu();
            require(menu.getCarried().is(Items.STONE) && menu.dnaInputSlot.getItem().isEmpty(),
                    "The click that closed the pop-up moved the carried stack");
        });
        setCarried(fixture, ItemStack.EMPTY);

        click(fixture, sampleSlot);
        context.runOnClient(client -> requirePopup(client, true, "A new click on the slot"));
        click(fixture, AWAY);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !shows(client, screen, POPUP_OUTLINE));
        context.runOnClient(client -> requirePopup(client, false, "A click outside the frame"));
        checkSynthesisPopup(fixture);
    }

    /**
     * The pop-up of a Synthesis slot: a click on the part of the Begin button above it only closes
     * it, a tab change with the keyboard closes it, and a resize, which switches this tab's open
     * slot off, closes it and leaves no dim.
     */
    private static void checkSynthesisPopup(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        click(fixture, atPanel(fixture, 305, 10));
        GuiPoint waterSlot = context.computeOnClient(client -> {
            var slot = screen(client).getMenu().waterInputDisplaySlot;
            return new GuiPoint(screen(client).leftPos() + slot.x + 8,
                    screen(client).topPos() + slot.y + 8);
        });
        click(fixture, waterSlot);
        context.runOnClient(client -> requirePopup(client, true, "The click on the water slot"));
        changeSequencer(fixture, machine -> require(machine.canSynth() && !machine.isSynthesizing(),
                "The Sequencer is not ready for a synthesis"));
        click(fixture, context.computeOnClient(client -> {
            BorderedButton begin = beginButton(screen(client));
            return new GuiPoint(begin.getX() + begin.getWidth() / 2, begin.getY() + 4);
        }));
        context.runOnClient(client -> requirePopup(client, false, "A click on the Begin button"));
        changeSequencer(fixture, machine -> require(!machine.isSynthesizing(),
                "The click that closed the pop-up started a synthesis"));

        click(fixture, waterSlot);
        context.runOnClient(client -> requirePopup(client, true, "A new click on the water slot"));
        chooseTabWithKeyboard(fixture, "Sequence");
        context.runOnClient(client -> {
            requirePopup(client, false, "A tab change with the keyboard");
            var menu = screen(client).getMenu();
            require(menu.storageDisplaySlot.isActive() && !menu.waterInputSlot.isActive()
                            && menu.inventorySlots.stream().noneMatch(Slot::isActive),
                    "A tab change with the keyboard left the slots of the pop-up on");
        });

        click(fixture, atPanel(fixture, 305, 10));
        click(fixture, waterSlot);
        context.runOnClient(client -> {
            requirePopup(client, true, "A click on the water slot after the tab change");
            client.resizeGui();
            requirePopup(client, false, "A resize on the Synthesis tab");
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
        checkEditList(fixture);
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
        texts.add(Component.translatable(CHIP_KEY + "isolated", 4, 19)
                .withStyle(ChatFormatting.BOLD));
        texts.add(Component.translatable(CHIP_KEY + "isolated", 19, 19));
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

    /**
     * The animal list of the Edit tab: the wheel scrolls it, and a rebuild with fewer rows starts
     * at the top, so the player can pick the base dinosaur.
     */
    private static void checkEditList(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine -> machine.setItem(SequencerMachine.SLOT_STORAGE,
                drive(thirtySpecies()
                        .withSample(sample(EntityInit.TYRANNOSAURUS_REX.get(), null, 1.0))
                        .withSample(sample(EntityInit.TRICERATOPS.get(), null, 0.6))
                        .withSample(sample(EntityInit.VELOCIRAPTOR.get(), null, 0.7)))));
        click(fixture, atPanel(fixture, 210, 10));
        if (context.computeOnClient(client -> screen(client).children().stream()
                .anyMatch(child -> child instanceof GeneButton gene && gene.active))) {
            click(fixture, atPanel(fixture, 49, 13));
        }
        click(fixture, sliderBox(fixture, 1));
        GuiPoint middle = context.computeOnClient(client -> {
            require(animalList(client).size() == 30, "The list does not have the 30 animals");
            return center(animalList(client));
        });
        fixture.pointAtGui(middle.x(), middle.y());
        context.getInput().scroll(-3);
        context.waitFor(client -> {
            if (!(client.gui.screen() instanceof SequencerScreen screen)) {
                return false;
            }
            var list = findAnimalList(screen);
            return list != null && !list.getButtons().isEmpty()
                    && list.getButtons().getFirst().getY() == list.getY() - 30;
        });
        capture(fixture, "f14_t17_edit_scrolled", middle, List.of());

        click(fixture, sliderBox(fixture, 0));
        GuiPoint first = context.computeOnClient(client -> {
            var list = animalList(client);
            require(list.size() == 3, "The list does not have the three dinosaurs");
            require(list.getButtons().getFirst().getY() == list.getY(),
                    "The rebuilt list does not start at its first row");
            return center(list.getButtons().getFirst());
        });
        capture(fixture, "f14_t17_edit_rebuilt", first, List.of());
        boolean before = context.computeOnClient(WidgetSpritesClientGameTest::firstAnimalIsChosen);
        click(fixture, first);
        context.runOnClient(client -> require(firstAnimalIsChosen(client) != before,
                "A click on the first dinosaur does not reach it"));
    }

    private static boolean firstAnimalIsChosen(Minecraft client) {
        return ((EntityWidget) animalList(client).getButtons().getFirst()).isSelected();
    }

    /** Returns a point on the select box of a DNA slider of the Edit tab. */
    private static GuiPoint sliderBox(Fixture fixture, int index) {
        return fixture.context.computeOnClient(client -> {
            List<DNASlider> sliders = screen(client).children().stream()
                    .filter(DNASlider.class::isInstance).map(DNASlider.class::cast).toList();
            DNASlider slider = sliders.get(index);
            require(slider.visible && slider.active, "The Edit tab shows no slider " + index);
            return new GuiPoint(slider.getX() + 4, slider.getY() + 4);
        });
    }

    private static ScrollingButtonListWidget<?> animalList(Minecraft client) {
        var list = findAnimalList(screen(client));
        require(list != null, "The Edit tab shows no animal list");
        return list;
    }

    private static @Nullable ScrollingButtonListWidget<?> findAnimalList(SequencerScreen screen) {
        for (var child : screen.children()) {
            if (child instanceof ScrollingButtonListWidget<?> list && list.active && list.visible) {
                return list;
            }
        }
        return null;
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
                        && !shows(client, ROW_BAR_WAVE) && !shows(client, HELIX_READ_HEAD),
                "The end of the run does not show the new percent with a flat bar"));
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
                showsText(client, "0/2") && showsText(client, "Next: Pig to 100%"),
                "The view does not show what a gene needs with no drive"));

        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, drive(donors())));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "3 of 19 isolated"));
        context.waitTicks(SETTLE_TICKS);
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
        context.runOnClient(client -> require(showsText(client, "4 of 19 isolated")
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

    /** A click on the purple line opens the Edit tab with its gene buttons in the same frame. */
    private static void checkEditLink(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        GuiPoint link = atPanel(fixture, 250, 114);
        fixture.pointAtGui(link.x(), link.y());
        context.getInput().pressMouse(0);
        context.runOnClient(client -> require(!showsText(client, "4 of 19 isolated")
                        && screen(client).children().stream().anyMatch(child ->
                                child instanceof GeneButton gene && gene.active
                                        && gene.type == GeneInit.IMMUNITY.get()),
                "A click on the purple line does not open the Edit tab with the isolated gene"));
        fixture.sync();
        context.waitTicks(SETTLE_TICKS);
        capture(fixture, "f14_t18_edit_tab", AWAY, List.of());
        // Back to the Basic view, which the next checks expect, then to the Isolated view.
        click(fixture, atPanel(fixture, 49, 13));
        click(fixture, atPanel(fixture, 131, 10));
        click(fixture, atPanel(fixture, 195, 25));
    }

    private static void checkOtherGenes(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        clickGene(fixture, NOCTURNAL_ROW);
        capture(fixture, "f14_t18_dark_animals", AWAY, List.of());
        clickGene(fixture, SIZE_ROW);
        context.runOnClient(client -> require(showsText(client, "1/13") && showsText(client, "Bat"),
                "The card of Size does not start at its first animal"));
        GuiPoint animals = atPanel(fixture, 260, 85);
        fixture.pointAtGui(animals.x(), animals.y());
        context.getInput().scroll(-2);
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && !showsText(client, screen, "Bat"));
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
                        && showsText(client, "Next: Pig to 100%"),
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
        GuiPoint parrot = atNarrowFrame(fixture, 80, 45 + 5 * 16 + 7);
        fixture.pointAtGui(parrot.x(), parrot.y());
        context.getInput().scroll(-3);
        context.waitTicks(2 * SETTLE_TICKS);
        context.runOnClient(client -> {
            require(!showsText(client, "Yellow Blue Parrot") && text(client).stream()
                            .anyMatch(line -> line.value().matches("Yellow Blue .*…")),
                    "The row does not cut a name that is too long");
            require(GuiProbe.text(GuiProbe.screen(client, screen(client), parrot.x(), parrot.y()))
                            .stream().anyMatch(line -> line.value().equals("Yellow Blue Parrot")),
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
        context.runOnClient(client -> requirePopup(client, true, "A click on the drive slot"));
        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY));
        context.waitFor(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        && showsText(client, screen, "Insert a storage drive"));
        context.runOnClient(client -> requirePopup(client, true, "A drive that goes"));
        click(fixture, AWAY);
        context.runOnClient(client -> requirePopup(client, false, "A click outside the frame"));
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

    /** The eight species and a parrot, whose name is too long for a row; it is the last row. */
    private static DriveData nineSpecies() {
        return eightSpecies().withSample(sample(EntityTypes.PARROT, "yellow_blue", 0.71));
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

    /** The animals of the mock-up: Immunity needs 30 % of a turtle, and three genes are isolated. */
    private static DriveData donors() {
        return DriveData.EMPTY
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

    private static void requirePopup(Minecraft client, boolean open, String action) {
        require(shows(client, SLOT_DIALOG) == open,
                action + (open ? " shows no pop-up" : " leaves the pop-up open"));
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

    private record WindowSize(int width, int height, int scale) {
    }
}
