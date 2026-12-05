package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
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
 */
public final class WidgetSpritesClientGameTest implements FabricClientGameTest {
    private static final GuiPoint AWAY = new GuiPoint(2, 2);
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
}
