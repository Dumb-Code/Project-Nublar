package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.client.widget.AdvancedColorWidget;
import net.dumbcode.projectnublar.client.widget.BorderedButton;
import net.dumbcode.projectnublar.client.widget.DNASlider;
import net.dumbcode.projectnublar.client.widget.GeneButton;
import net.dumbcode.projectnublar.client.widget.GeneSlider;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.gui.widget.DropdownSprites;
import net.dumbcode.projectnublar.gui.widget.EditBox;
import net.dumbcode.projectnublar.gui.widget.FilteredSelectionWidget;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.gui.widget.SliderSprites;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
 * {@code f110_p08_scroll_normal} and {@code f110_p08_scroll_highlight} show the framed Sequence
 * details beside the SSD sample list, with its normal thumb and its ribbed thumb on hover.
 * {@code f110_p08_synthesis_normal} and {@code f110_p08_synthesis_highlight}: the Synthesis
 * tab's Begin button at rest and under the pointer.
 * {@code f14_t15_tab_hover} shows the white hover light on the Edit tab under the pointer.
 * {@code f14_t15_narrow_330} and {@code f14_t15_narrow_320} show the 320 px narrow frame in a
 * window 330 and 320 GUI pixels wide, with the status bar and the warning tab inside the window.
 * {@code f14_t15_wide_scale_1} and {@code f14_t15_wide_scale_3} show the wide frame at GUI scales 1
 * and 3.
 * {@code f14_t16_popup_outline} and {@code f14_t16_popup} show the pop-up of the sample slot while
 * its outline grows and after it, over the dimmed page.
 * {@code f14_t16_next_drive} shows the empty Sequencer: the glow and the label on the drive slot,
 * the faint icons and the "Insert a drive" chip.
 * {@code f14_t16_run} shows the chip of a run with no glow, and {@code f14_t16_message} the event
 * message of a drive that gained DNA. {@code f14_t16_message_part} shows the same message while it
 * is covered again from its top edge down.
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
            world.getConnection().waitForClientboundPackets();
            fixture.use(Fixture.MASTER, Direction.NORTH);
            context.waitForScreen(SequencerScreen.class);
            context.waitFor(client -> screen(client).getMenu().storageSlot.getItem()
                    .is(ItemInit.SSD.get()));
            checkScrollBox(fixture);
            checkSliders(fixture);
            checkDropdown(fixture);
            checkSynthesis(fixture);
            checkFrame(fixture);
            checkSlotPopup(fixture);
            checkGuidance(fixture);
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
        fixture.context.waitFor(client -> screen(client).children().stream()
                .anyMatch(child -> child instanceof ScrollingButtonListWidget<?> list
                        && list.visible && list.size() >= 8));
        GuiPoint pointer = atPanel(fixture, 100, 49);
        click(fixture, pointer);
        fixture.context.runOnClient(client -> require(GuiProbe.text(
                        GuiProbe.screen(client, screen(client), pointer.x(), pointer.y())).stream()
                        .anyMatch(line -> line.value().equals("Time Period")),
                "Selecting a server-supplied sample did not populate its details box"));
        capture(fixture, "f110_p08_scroll_normal", AWAY, List.of(EditBox.FRAME_SPRITE,
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                ScrollingButtonListWidget.SCROLL_THUMB_SPRITE));
        capture(fixture, "f110_p08_scroll_highlight", pointer, List.of(EditBox.FRAME_SPRITE,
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
        // Moving focus right from the gene buttons reaches the slider outside value-edit mode. The
        // machine frame's warning tab right of the screen shares the first gene row's height, so
        // right from that row ends on the tab; down from the tab reaches the slider below it.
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
     * and the wide frame at GUI scales 1 and 3. In each size the status bar and the warning tab
     * stay inside the window.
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
        context.runOnClient(client -> requireFramePartsInWindow(screen(client), name));
        capture(fixture, name, AWAY, List.of());
    }

    /** Requires the status bar and a shown warning tab to lie wholly inside the window. */
    private static void requireFramePartsInWindow(SequencerScreen screen, String name) {
        boolean bar = false;
        for (var child : screen.children()) {
            if (!(child instanceof AbstractWidget widget) || !widget.visible) {
                continue;
            }
            boolean statusBar = widget instanceof StatusBarWidget;
            if (!statusBar && !"WarningTab".equals(widget.getClass().getSimpleName())) {
                continue;
            }
            bar = bar || statusBar;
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
        context.waitFor(client -> !shows(client, POPUP_OUTLINE));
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
        context.waitFor(client -> !shows(client, POPUP_OUTLINE));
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
                ItemStack.matches(screen(client).getMenu().getCarried(), stack));
    }

    /** The next-input glow and its label, the chip of a run and the event message. */
    private static void checkGuidance(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        changeSequencer(fixture, machine ->
                machine.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY));
        context.waitFor(client -> showsText(client, "Insert a drive"));
        context.runOnClient(client -> require(showsText(client, "Drive")
                        && !showsText(client, "DNA in") && !showsText(client, "Leftover"),
                "Only the drive slot has a label while it is needed next"));
        capture(fixture, "f14_t16_next_drive", AWAY, List.of(GLOW_SLOT,
                Constants.modLoc("sequencer/slot_drive"), Constants.modLoc("sequencer/slot_sample"),
                Constants.modLoc("sequencer/slot_leftover"),
                Constants.modLoc("sequencer/chip_alert")));

        changeSequencer(fixture, machine -> {
            rigGenome(machine);
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigSample());
        });
        context.waitFor(client -> text(client).stream()
                .anyMatch(line -> line.value().startsWith("Sequencing ")));
        context.runOnClient(client -> require(!shows(client, GLOW_SLOT),
                "A run needs no input, and a slot glows"));
        capture(fixture, "f14_t16_run", AWAY, List.of(Constants.modLoc("sequencer/chip_frame")));

        changeSequencer(fixture, machine -> {
            DNAData gain = new DNAData();
            gain.setEntityType(EntityInit.VELOCIRAPTOR.get());
            gain.setDnaPercentage(0.04);
            ItemStack drive = machine.getItem(SequencerMachine.SLOT_STORAGE).copy();
            DriveData.fromStack(drive).withSample(gain).saveTo(drive);
            machine.setItem(SequencerMachine.SLOT_STORAGE, drive);
        });
        context.waitFor(client -> showsText(client, "+4% Velociraptor DNA")
                && messageClipHeight(client) == MESSAGE_CLIP_HEIGHT);
        capture(fixture, "f14_t16_message", AWAY, List.of(MESSAGE_ACCENT));
        context.runOnClient(WidgetSpritesClientGameTest::coverHalfOfTheMessage);
        fixture.capture("f14_t16_message_part");
    }

    /** Moves the screen's clock on until the message is about half covered on its way out. */
    private static void coverHalfOfTheMessage(Minecraft client) {
        try {
            Field clock = SequencerScreen.class.getDeclaredField("frameSeconds");
            clock.setAccessible(true);
            int height = messageClipHeight(client);
            require(height == MESSAGE_CLIP_HEIGHT, "The event message is not fully shown");
            while (height > HALF_MESSAGE_CLIP_HEIGHT) {
                clock.setDouble(screen(client), clock.getDouble(screen(client)) + 0.002);
                height = messageClipHeight(client);
            }
            require(height > 0, "The event message went with no part-way height");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot move the clock of the screen", exception);
        }
    }

    /** Returns the height of the event message's clip, or 0 when no message shows. */
    private static int messageClipHeight(Minecraft client) {
        var blits = GuiProbe.blits(client,
                GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y()), MESSAGE_ACCENT);
        if (blits.isEmpty()) {
            return 0;
        }
        var clip = blits.getFirst().scissorArea();
        require(clip != null, "The event message has no clip");
        return clip.height();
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
        return GuiProbe.hasSprite(client,
                GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y()), sprite);
    }

    private static boolean showsText(Minecraft client, String value) {
        return text(client).stream().anyMatch(line -> line.value().equals(value));
    }

    private static List<GuiProbe.DrawnText> text(Minecraft client) {
        return GuiProbe.text(GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y()));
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

    private record GuiPoint(int x, int y) {
    }

    private record WindowSize(int width, int height, int scale) {
    }
}
