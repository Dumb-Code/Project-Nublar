package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;

/**
 * The lead's bug of 2026-12-13 (fix-base-pick). A Sequencer that no edit has touched, with two
 * dinosaurs sequenced to 100 % through the Sequence tab, showed "Pig Base 100%", "Pig · 0% DNA" and
 * "Locked · 50% DNA" on the Edit tab; the base row took no click, and after a drive went in through
 * the slot pop-up the gene bars lost their tooltips. The player here does what the lead did: puts
 * an SSD and DNA samples in through the pop-ups, closes each with a click outside it, picks
 * Tyrannosaurus on the Sequence tab and opens the Edit tab. The Sequencer's genome is never set by
 * the test.
 *
 * <p>{@code f15_base_no_dinosaur}: the Edit tab with the empty SSD. In the place of the base row,
 * the lock and "Sequence a dinosaur" in two lines; under it the row locked at "50% DNA". No pig
 * anywhere on the page.
 *
 * <p>{@code f15_base_lead_drive}: the lead's state, Brachiosaurus and Tyrannosaurus at 100 %. The
 * base row reads "Tyrannosaurus Base 100%" (the dinosaur selected on the Sequence tab), the next
 * row is the amber "+ Add donor (0)" button and no row is locked. The preview shows the
 * Tyrannosaurus.
 *
 * <p>{@code f15_base_picker}: the base picker open after a click on the middle of the base row: the
 * raised panel "Swap Tyrannosaurus" right of the rows, with Brachiosaurus at the top and
 * Tyrannosaurus under it as the solid blue chosen row, both at 100%.
 *
 * <p>{@code f15_base_changed}: after the pick, the base row reads "Brachiosaurus Base 100%" and the
 * preview shows the Brachiosaurus.
 *
 * <p>{@code f15_base_grid_tooltip}: the Advanced view with the pointer on the Immunity bar, which
 * has a white outline, and its tooltip "Immunity · …" in the hover frame beside the pointer, whole
 * and inside the window.
 *
 * <p>{@code f15_base_donor_added}: after a Turtle sample went onto the drive and the "+ Add donor"
 * row's pick, the rows read "Brachiosaurus Base 90%" and "Turtle 10%", with a two-part DNA mix bar.
 */
public final class EditBasePickClientGameTest implements FabricClientGameTest {
    private static final int SSD = 0;
    private static final int REX_TUBE = 1;
    private static final int BRACHIOSAURUS_TUBE = 2;
    private static final int TURTLE_TUBE = 3;
    private static final int SLOT_SIZE = 16;
    private static final int RUN_TIMEOUT_TICKS = 200;
    private static final int DONOR_SHARE = 10;

    /** A point in the frame left of the pop-up's inventory, where a click closes the pop-up. */
    private static final int OUTSIDE_X = 20;

    private static final int OUTSIDE_Y = 100;

    /** The species list's rows (ListScroll: 2 px of room, then a row each 16 px). */
    private static final int LIST_ROOM = 2;

    private static final int LIST_PITCH = 16;

    /** The base row's name line: its text starts 2 px under the row's top edge. */
    private static final int NAME_LINE = 4;

    /** A second wide window, 390 GUI pixels wide, for the resize under a pop-up. */
    private static final ProcessorScene.WindowSize RESIZED =
            new ProcessorScene.WindowSize(1170, 720, 3);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            boolean turbo = world.getServer().computeOnServer(server -> MachineTurbo.isOn());
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                world.getServer().runOnServer(server -> MachineTurbo.set(true));
                rig(test);
                test.open();
                checkTooltip(test, "with no drive");
                insertDrive(test);
                checkNoDinosaur(test);
                sequence(test, EntityInit.TYRANNOSAURUS_REX.get(), REX_TUBE);
                sequence(test, EntityInit.BRACHIOSAURUS.get(), BRACHIOSAURUS_TUBE);
                selectRex(test);
                checkLeadsState(test);
                checkResizeUnderPopup(test);
                pickTheOtherBase(test);
                int[] bar = checkTooltip(test, "with the lead's drive");
                test.fixture.pointAtGui(bar[0], bar[1]);
                context.waitTick();
                test.fixture.capture("f15_base_grid_tooltip");
                addTurtle(test);
            } finally {
                world.getServer().runOnServer(server -> MachineTurbo.set(turbo));
            }
        }
    }

    /**
     * A Sequencer with no stored genome and the player's SSD and samples in the hotbar, as a
     * survival player brings them. The genome is never set: every other Edit playtest sets one.
     */
    private static void rig(Playtest test) {
        test.world
                .getServer()
                .runOnServer(server ->
                        MachineChainClientGameTest.placeSequencer(
                                server.overworld(), Fixture.MASTER));
        test.fixture.sync();
        test.scene.give(
                Map.of(
                        SSD, new ItemStack(ItemInit.SSD.get()),
                        REX_TUBE, tube(EntityInit.TYRANNOSAURUS_REX.get()),
                        BRACHIOSAURUS_TUBE, tube(EntityInit.BRACHIOSAURUS.get()),
                        TURTLE_TUBE, tube(EntityTypes.TURTLE)));
    }

    /** A test tube with all the DNA of a species, as the Processor fills it. */
    private static ItemStack tube(EntityType<?> species) {
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        DNAData dna = new DNAData();
        dna.setEntityType(species);
        dna.setDnaPercentage(1.0);
        dna.saveTo(tube);
        return tube;
    }

    /** Puts the SSD in through the drive slot's pop-up and closes it with a click outside. */
    private static void insertDrive(Playtest test) {
        insertThroughPopup(test, menu -> menu.storageDisplaySlot, menu -> menu.storageSlot, SSD);
        test.world
                .getServer()
                .waitFor(
                        server ->
                                machine(server.overworld())
                                        .getItem(SequencerMachine.SLOT_STORAGE)
                                        .is(ItemInit.SSD.get()),
                        RUN_TIMEOUT_TICKS);
        test.fixture.sync();
    }

    /**
     * Opens a machine slot's pop-up with a click on its display slot, carries a stack of the hotbar
     * into the machine slot, and closes the pop-up with a click outside the inventory, as the lead
     * did. Before the fix, the page widgets stayed off after that close; after the first fix, the
     * hidden Synthesis tab's Begin button came on with them, and a click on its empty place on the
     * Sequence tab toggled synthesis.
     */
    private static void insertThroughPopup(
            Playtest test,
            Function<SequencerMenu, Slot> display,
            Function<SequencerMenu, Slot> machineSlot,
            int inventoryIndex) {
        test.named("Sequence");
        clickSlot(test, display);
        require(
                test.context.computeOnClient(client -> machineSlot.apply(menu(client)).isActive()),
                "The display slot's click opened no pop-up");
        int stack = test.scene.inventorySlot(inventoryIndex);
        clickSlot(test, menu -> menu.getSlot(stack));
        clickSlot(test, machineSlot);
        closeOutside(test, machineSlot);
    }

    /**
     * Closes the open pop-up of a machine slot with a click outside the inventory, and checks that
     * it closed and that the hidden Synthesis tab's Begin button stayed off.
     */
    private static void closeOutside(Playtest test, Function<SequencerMenu, Slot> machineSlot) {
        int[] outside =
                test.context.computeOnClient(client -> {
                    SequencerScreen screen = Playtest.screen(client);
                    return new int[] {screen.leftPos() + OUTSIDE_X, screen.topPos() + OUTSIDE_Y};
                });
        test.click(outside[0], outside[1]);
        require(
                test.context.computeOnClient(client -> !machineSlot.apply(menu(client)).isActive()),
                "The click outside left the pop-up open");
        require(
                !test.context.computeOnClient(EditBasePickClientGameTest::takesBegin),
                "Closing the pop-up switched the hidden Synthesis tab's Begin button on");
    }

    /** True when the Synthesis tab's Begin (or Cancel) button takes clicks. */
    private static boolean takesBegin(Minecraft client) {
        return Playtest.widgets(client, AbstractWidget.class).stream()
                .filter(AbstractWidget::isActive)
                .map(widget -> widget.getMessage().getString())
                .anyMatch(text -> text.equals("Begin") || text.equals("Cancel"));
    }

    /** Clicks the middle of a slot of the open Sequencer, as the mouse does. */
    private static void clickSlot(Playtest test, Function<SequencerMenu, Slot> pick) {
        test.click(
                test.context.computeOnClient(client -> {
                    SequencerScreen screen = Playtest.screen(client);
                    Slot slot = pick.apply(screen.getMenu());
                    return new ScreenRectangle(
                            screen.leftPos() + slot.x,
                            screen.topPos() + slot.y,
                            SLOT_SIZE,
                            SLOT_SIZE);
                }));
    }

    /** Puts a sample in through the DNA input's pop-up and waits for its Sequence run. */
    private static void sequence(Playtest test, EntityType<?> species, int inventoryIndex) {
        insertThroughPopup(
                test, menu -> menu.dnaInputDisplaySlot, menu -> menu.dnaInputSlot, inventoryIndex);
        test.world
                .getServer()
                .waitFor(
                        server -> isSequenced(machine(server.overworld()), species),
                        RUN_TIMEOUT_TICKS);
        test.fixture.sync();
    }

    private static boolean isSequenced(SequencerBlockEntity machine, EntityType<?> species) {
        DriveData drive = DriveData.fromStack(machine.getItem(SequencerMachine.SLOT_STORAGE));
        return machine.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty()
                && drive.speciesHundredths(species) >= DriveData.FULL_HUNDREDTHS;
    }

    /** With the empty SSD in the slot, the base row says to sequence a dinosaur: never a pig. */
    private static void checkNoDinosaur(Playtest test) {
        openEditRows(test);
        test.check(EditBasePickClientGameTest::requireNoPig);
        requireRow(test, 0, "Sequence a dinosaur", "The base row does not say what to do");
        requireRow(test, 1, "Locked", "The donor row is not locked with no base");
        test.capture("f15_base_no_dinosaur");
    }

    /** Selects Tyrannosaurus in the Sequence tab's species list, as the lead had it. */
    private static void selectRex(Playtest test) {
        test.named("Sequence");
        ScreenRectangle list = test.box("SpeciesList");
        // Brachiosaurus is row 0 and Tyrannosaurus row 1: the list sorts by name.
        test.click(
                list.left() + list.width() / 2,
                list.top() + LIST_ROOM + LIST_PITCH + LIST_PITCH / 2);
        test.check(frame ->
                require(
                        frame.texts().stream()
                                        .filter(text -> text.value().equals("Tyrannosaurus"))
                                        .count()
                                >= 2,
                        "The Tyrannosaurus card did not open beside its row"));
    }

    /**
     * The lead's state on the Edit tab: the dinosaur selected on the Sequence tab is the base at
     * 100 %, the tab sent its clean genome to the server, and "+ Add donor" opens the donor picker.
     */
    private static void checkLeadsState(Playtest test) {
        require(
                !DefaultBase.isDinosaur(test.serverGenome().getBaseDino()),
                "The test is not on a Sequencer that no edit has touched");
        openEditRows(test);
        test.check(frame -> {
            requireNoPig(frame);
            require(!frame.hasText("Locked"), "A donor row is locked at 100% DNA");
        });
        requireRow(test, 0, "Tyrannosaurus. Base. 100%", "The base row is not the selected one");
        requireRow(test, 1, "Add donor (0)", "There is no + Add donor row at 100% DNA");
        test.syncGenome(genome -> isClean(genome, EntityInit.TYRANNOSAURUS_REX.get()));
        test.capture("f15_base_lead_drive");
        test.addDonor(1);
        test.check(frame -> require(frame.hasText("Pick a donor"), "+ Add donor opened no picker"));
        test.escape();
    }

    /**
     * A resize while a slot pop-up is open keeps the page widgets' own flags (rereview of
     * e5cafd2d): the drive slot's pop-up opens on the Sequence tab, the window changes size, and a
     * click outside closes the pop-up. Then the base row's middle opens the base picker and the
     * Immunity bar shows its tooltip. Before the fix, the resize saved the covered flags, so the
     * Edit rows and the gene grid stayed off. Ends on the Edit tab's Basic view.
     */
    private static void checkResizeUnderPopup(Playtest test) {
        test.named("Sequence");
        clickSlot(test, menu -> menu.storageDisplaySlot);
        require(
                test.context.computeOnClient(client -> menu(client).storageSlot.isActive()),
                "The drive slot's click opened no pop-up");
        try (Restore window = test.scene.window(RESIZED)) {
            closeOutside(test, menu -> menu.storageSlot);
            openEditRows(test);
            test.addDonor(0);
            requireBasePicker(test, "the base row after a resize under a pop-up");
            test.escape();
            checkTooltip(test, "after a resize under a pop-up");
        }
        test.named("Sequence");
        openEditRows(test);
    }

    /**
     * Clicks the base row as a player does, in its middle (on the slider, which cannot move) and on
     * its name, picks the other dinosaur and checks the base on the server.
     */
    private static void pickTheOtherBase(Playtest test) {
        test.addDonor(0);
        requireBasePicker(test, "the middle of the base row");
        test.capture("f15_base_picker");
        test.escape();
        require(
                !test.context.computeOnClient(EditBasePickClientGameTest::showsPicker),
                "Esc did not close the base picker");
        ScreenRectangle base = baseRow(test);
        test.click(base.left() + base.width() / 2, base.top() + NAME_LINE);
        requireBasePicker(test, "the base dinosaur's name");
        // The picker lists by name: Brachiosaurus, then Tyrannosaurus (chosen).
        test.clickPickerRow(0);
        test.syncGenome(genome -> isClean(genome, EntityInit.BRACHIOSAURUS.get()));
        test.check(EditBasePickClientGameTest::requireNoPig);
        requireRow(test, 0, "Brachiosaurus. Base", "The base row does not show the Brachiosaurus");
        test.capture("f15_base_changed");
    }

    private static boolean isClean(DinoData genome, EntityType<?> base) {
        return genome.getBaseDino() == base
                && genome.getBasePercentage() == 100
                && genome.getEntityPercentages().isEmpty();
    }

    /**
     * The base picker is open: its title is "Swap Tyrannosaurus", cut to its room. The pick of its
     * first row, which reaches the server as Brachiosaurus, shows that it lists both dinosaurs.
     */
    private static void requireBasePicker(Playtest test, String clicked) {
        test.check(frame ->
                require(
                        showsPicker(frame.client())
                                && frame.texts().stream()
                                        .anyMatch(text -> text.value().startsWith("Swap Tyran")),
                        "A click on " + clicked + " opened no base picker"));
    }

    private static boolean showsPicker(Minecraft client) {
        return Playtest.widgets(client, AbstractWidget.class).stream()
                .anyMatch(widget -> widget.getClass().getSimpleName().equals("AnimalPicker"));
    }

    /**
     * Shows the Advanced view and checks that the pointer on the Immunity bar draws its tooltip
     * whole and inside the window, also after a drive went in through the pop-up. Returns the bar's
     * middle; the Advanced view stays.
     */
    private static int[] checkTooltip(Playtest test, String state) {
        openEditRows(test);
        test.named("Advanced");
        ScreenRectangle cell = test.geneCell(GeneInit.IMMUNITY.get());
        int[] bar = {cell.left() + cell.width() / 2, cell.top() + cell.height() / 2};
        test.context.runOnClient(client -> {
            List<GuiProbe.DrawnText> tips =
                    Playtest.frame(client, bar[0], bar[1]).texts().stream()
                            .filter(text -> text.value().startsWith("Immunity ·"))
                            .toList();
            require(tips.size() == 1, "The Immunity bar shows no tooltip " + state);
            requireInWindow(client, tips.getFirst(), state);
        });
        return bar;
    }

    private static void requireInWindow(Minecraft client, GuiProbe.DrawnText tip, String state) {
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        boolean inside =
                tip.x() >= 0
                        && tip.y() >= 0
                        && tip.x() + client.font.width(tip.value()) <= width
                        && tip.y() + client.font.lineHeight <= height;
        require(inside, "The tooltip runs off the window " + state + ": " + tip);
    }

    /**
     * Sequences a Turtle sample, then picks it on the "+ Add donor" row: the donor lands on the
     * server beside the Brachiosaurus base.
     */
    private static void addTurtle(Playtest test) {
        sequence(test, EntityTypes.TURTLE, TURTLE_TUBE);
        openEditRows(test);
        requireRow(test, 1, "Add donor (1)", "The Turtle is not a donor to pick");
        test.addDonor(1);
        test.check(frame ->
                require(
                        frame.hasText("Pick a donor") && frame.hasText("Turtle"),
                        "The donor picker does not list the Turtle"));
        test.clickPickerRow(0);
        test.syncGenome(EditBasePickClientGameTest::hasTurtleDonor);
        test.capture("f15_base_donor_added");
    }

    private static boolean hasTurtleDonor(DinoData genome) {
        return genome.getBaseDino() == EntityInit.BRACHIOSAURUS.get()
                && genome.getBasePercentage() == 100 - DONOR_SHARE
                && genome.getEntityPercentage(new DinoData.EntityInfo(EntityTypes.TURTLE, null))
                        == DONOR_SHARE;
    }

    /** Shows the Edit tab and waits for its rows. */
    private static void openEditRows(Playtest test) {
        test.named("Edit");
        test.context.waitFor(client -> !rows(client).isEmpty());
    }

    /**
     * Requires the row of a slot to start with a text: its whole message, its texts joined as the
     * narration joins them (". "), which a cut name keeps (the base row's name has little room
     * beside "Base" and the share).
     */
    private static void requireRow(Playtest test, int slot, String start, String failure) {
        String message =
                test.context.computeOnClient(
                        client -> rows(client).get(slot).getMessage().getString());
        require(message.startsWith(start), failure + ": " + message);
    }

    private static ScreenRectangle baseRow(Playtest test) {
        return test.context.computeOnClient(client -> rows(client).getFirst().getRectangle());
    }

    private static List<AbstractWidget> rows(Minecraft client) {
        Predicate<AbstractWidget> row =
                widget -> widget.getClass().getSimpleName().equals("DonorRowWidget");
        return Playtest.widgets(client, AbstractWidget.class).stream().filter(row).toList();
    }

    private static void requireNoPig(Playtest.Frame frame) {
        require(
                frame.texts().stream().noneMatch(text -> text.value().contains("Pig"))
                        && rows(frame.client()).stream()
                                .noneMatch(row -> row.getMessage().getString().contains("Pig")),
                "The Edit tab shows a pig");
    }

    private static SequencerMenu menu(Minecraft client) {
        return Playtest.screen(client).getMenu();
    }

    private static SequencerBlockEntity machine(BlockGetter level) {
        return (SequencerBlockEntity) level.getBlockEntity(Fixture.MASTER);
    }
}
