package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gui.widget.CentredSlider;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import org.lwjgl.glfw.GLFW;

/**
 * F1.5 P1. A donor share moves at 60% DNA while the Advanced grid stays locked.
 *
 * <p>{@code f15_p1_basic} shows Brachiosaurus and Turtle at 50% each, with the next donor row
 * marked "Locked" and "75% DNA".
 *
 * <p>{@code f15_p1_advanced} shows every gene bar dim and the preview unobstructed.
 */
public final class EditGatesClientGameTest implements FabricClientGameTest {
    private static final double BASE_DNA = 0.60;
    private static final int MAX_DONOR_SHARE = 50;
    private static final int GRID_CELLS = 80;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                var turtle = EntityTypes.TURTLE;
                var base = EntityInit.BRACHIOSAURUS.get();
                var drive = Playtest.sample(Playtest.driveWith(turtle), base, BASE_DNA);
                for (var donor : GeneTable.current().donors(GeneInit.IMMUNITY.get())) {
                    drive = Playtest.sample(drive, donor, 1.0);
                }
                test.place(drive, Playtest.genome(base, turtle, 10));
                test.openEdit();
                test.dragDonorToMaximum();
                test.syncGenome(genome -> genome.donorSharePercent() == MAX_DONOR_SHARE);
                test.check(frame -> {
                    require(frame.hasText("Locked") && frame.hasText("75% DNA"), "Missing 75% row");
                    require(
                            sliders(frame.client()).stream()
                                    .map(ShareSlider::value)
                                    .toList()
                                    .equals(List.of(50, 50)),
                            "Basic must show the accepted 50/50 mix");
                });
                test.capture("f15_p1_basic");
                test.named("Advanced");
                checkLocked(test);
                test.capture("f15_p1_advanced");
            }
        }
    }

    private static void checkLocked(Playtest test) {
        ScreenRectangle cell = test.geneCell(GeneInit.IMMUNITY.get());
        int x = cell.left() + cell.width() / 2;
        int y = cell.top() + cell.height() / 2;
        test.context.runOnClient(client ->
                require(
                        Playtest.frame(client, x, y).hasText("Immunity · needs 70% DNA"),
                        "The pointer must be on the locked Immunity cell before clicking"));
        test.click(x, y);
        test.check(frame -> {
            require(
                    frame.count("gene_bar") == GRID_CELLS
                            && frame.count("gene_bar_open") == 0
                            && frame.count("gene_bar_selected") == 0,
                    "Every grid cell must remain dim at 60% after a click");
            require(frame.count("panel_raised") == 0, "A locked gene opened a control");
        });
        var stored = test.serverGenome();
        require(
                stored.editCount() == 0 && stored.getAdvancedGenes().isEmpty(),
                "A gene edit reached the server at 60%");
    }

    static List<ShareSlider> sliders(Minecraft client) {
        return Playtest.widgets(client, ShareSlider.class);
    }

    /** Shared Sequencer rig and live widget input for these playtests. */
    static final class Playtest {
        static final WindowSize WIDE = new WindowSize(1080, 720, 3);
        private static final int PRIMARY = GLFW.GLFW_MOUSE_BUTTON_LEFT;
        private static final int AWAY = 2;
        private static final int PICKER_ROW_PITCH = 13;
        private static final int GENE_COLUMNS = 4;
        private static final int GENES_PER_GROUP = 16;
        private static final int GENE_COLUMN_PITCH = 21;
        private static final int GENE_ROW_PITCH = 6;

        final ClientGameTestContext context;
        final TestSingleplayerContext world;
        final ProcessorScene scene;
        final Fixture fixture;

        Playtest(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            this.scene = new ProcessorScene(context, world);
            this.fixture = this.scene.scene.machines;
        }

        void place(DriveData drive, DinoData genome) {
            this.world
                    .getServer()
                    .runOnServer(server -> {
                        var machine =
                                MachineChainClientGameTest.placeSequencer(
                                        server.overworld(), Fixture.MASTER);
                        load(machine, drive, genome);
                    });
            this.fixture.sync();
        }

        void load(DriveData drive, DinoData genome) {
            this.world
                    .getServer()
                    .runOnServer(server -> load(machine(server.overworld()), drive, genome));
            this.fixture.sync();
        }

        private static void load(SequencerBlockEntity machine, DriveData drive, DinoData genome) {
            ItemStack stack = new ItemStack(ItemInit.SSD.get());
            drive.saveTo(stack);
            machine.setItem(SequencerMachine.SLOT_STORAGE, stack);
            machine.setDinoData(genome);
        }

        private static SequencerBlockEntity machine(BlockGetter level) {
            return (SequencerBlockEntity) level.getBlockEntity(Fixture.MASTER);
        }

        static DriveData driveWith(EntityType<?>... donors) {
            DriveData drive = DriveData.EMPTY.withId(UUID.randomUUID());
            for (EntityType<?> donor : donors) {
                drive = sample(drive, donor, 1.0);
            }
            return drive;
        }

        static DriveData sample(DriveData drive, EntityType<?> type, double fraction) {
            DNAData sample = new DNAData();
            sample.setEntityType(type);
            sample.setDnaPercentage(fraction);
            return drive.withSample(sample);
        }

        static DinoData genome(EntityType<?> base, EntityType<?> donor, int share) {
            DinoData genome = new DinoData();
            genome.setBaseDino(base);
            genome.setBasePercentage(100 - share);
            genome.addEntity(new DinoData.EntityInfo(donor, null), share);
            return genome;
        }

        static DinoData genome(EntityType<?> base) {
            DinoData genome = new DinoData();
            genome.setBaseDino(base);
            genome.setBasePercentage(100);
            return genome;
        }

        void open() {
            this.context.waitFor(client ->
                    client.level != null
                            && client.level.getBlockEntity(Fixture.MASTER)
                                    instanceof SequencerBlockEntity machine
                            && machine.isAssembled());
            this.fixture.use(Fixture.MASTER, Direction.NORTH);
            this.context.waitForScreen(SequencerScreen.class);
        }

        void openEdit() {
            open();
            named("Edit");
            this.context.waitFor(client -> !widgets(client, ShareSlider.class).isEmpty());
        }

        void close() {
            this.context.runOnClient(client -> screen(client).onClose());
            this.fixture.sync();
        }

        DinoData serverGenome() {
            return this.world
                    .getServer()
                    .computeOnServer(server -> machine(server.overworld()).getDinoData().copy());
        }

        static DinoData syncedGenome(Minecraft client) {
            return machine(client.level).getDinoData();
        }

        void syncGenome(Predicate<DinoData> expected) {
            this.fixture.sync();
            this.context.waitFor(client -> expected.test(syncedGenome(client)));
            var stored = serverGenome();
            require(expected.test(stored), "Server did not accept the edit: " + stored);
        }

        static SequencerScreen screen(Minecraft client) {
            require(client.gui.screen() instanceof SequencerScreen, "Expected the Sequencer");
            return (SequencerScreen) client.gui.screen();
        }

        static <T extends AbstractWidget> List<T> widgets(Minecraft client, Class<T> type) {
            return screen(client).children().stream()
                    .filter(type::isInstance)
                    .map(type::cast)
                    .filter(widget -> widget.visible)
                    .toList();
        }

        ScreenRectangle box(String type) {
            return this.context.computeOnClient(client ->
                    widgets(client, AbstractWidget.class).stream()
                            .filter(widget -> widget.getClass().getSimpleName().equals(type))
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException("Missing widget: " + type))
                            .getRectangle());
        }

        void named(String label) {
            click(
                    this.context.computeOnClient(client ->
                            widgets(client, AbstractWidget.class).stream()
                                    .filter(widget -> widget.getMessage().getString().equals(label))
                                    .findFirst()
                                    .orElseThrow(() ->
                                            new IllegalStateException("Missing control: " + label))
                                    .getRectangle()));
        }

        void gene(Genes.Gene gene) {
            click(geneCell(gene));
        }

        ScreenRectangle geneCell(Genes.Gene gene) {
            List<Genes.Gene> group =
                    GeneInit.getList().stream()
                            .filter(entry -> entry.group() == gene.group())
                            .toList();
            require(group.contains(gene), "Missing gene in the grid: " + gene);
            return gridCell(gene.group().ordinal() * GENES_PER_GROUP + group.indexOf(gene));
        }

        void look(LookChoice choice) {
            int genesInLook =
                    (int)
                            GeneInit.getList().stream()
                                    .filter(gene -> gene.group() == GeneGroup.LOOK)
                                    .count();
            click(
                    gridCell(
                            GeneGroup.LOOK.ordinal() * GENES_PER_GROUP
                                    + genesInLook
                                    + choice.ordinal()));
        }

        private ScreenRectangle gridCell(int index) {
            ScreenRectangle grid = box("GeneGrid");
            return new ScreenRectangle(
                    grid.left() + 2 + index % GENE_COLUMNS * GENE_COLUMN_PITCH,
                    grid.top() + 12 + index / GENE_COLUMNS * GENE_ROW_PITCH,
                    GENE_COLUMN_PITCH - 1,
                    GENE_ROW_PITCH);
        }

        void addDonor(int row) {
            ScreenRectangle box =
                    this.context.computeOnClient(client -> {
                        List<AbstractWidget> rows =
                                widgets(client, AbstractWidget.class).stream()
                                        .filter(widget ->
                                                widget.getClass()
                                                        .getSimpleName()
                                                        .equals("DonorRowWidget"))
                                        .toList();
                        return rows.get(row).getRectangle();
                    });
            // The row's middle, as a player clicks it: on the base row it is the slider, which
            // leaves the click to the row while it cannot move (lead's bug, 2026-12-13).
            click(box);
        }

        void pointAtPickerRow(int index) {
            ScreenRectangle list = box("AnimalPicker");
            this.fixture.pointAtGui(
                    list.left() + list.width() / 2,
                    list.top() + 1 + PICKER_ROW_PITCH / 2 + index * PICKER_ROW_PITCH);
        }

        void clickPickerRow(int index) {
            pointAtPickerRow(index);
            this.context.getInput().pressMouse(PRIMARY);
            this.fixture.sync();
        }

        void dragDonorToMaximum() {
            ScreenRectangle donor =
                    this.context.computeOnClient(client -> sliders(client).get(1).getRectangle());
            int y = donor.top() + donor.height() / 2;
            this.fixture.pointAtGui(donor.left() + donor.width() / 10, y);
            this.context.waitTick();
            this.context.getInput().holdMouse(PRIMARY);
            this.context.waitTick();
            this.fixture.pointAtGui(donor.right() - 2, y);
            this.context.waitTick();
            this.context.getInput().releaseMouse(PRIMARY);
            this.fixture.sync();
        }

        void maximiseNumber() {
            ScreenRectangle slider =
                    this.context.computeOnClient(client ->
                            widgets(client, CentredSlider.class).getFirst().getRectangle());
            int y = slider.top() + slider.height() / 2;
            this.fixture.pointAtGui(slider.left() + slider.width() / 2, y);
            this.context.waitTick();
            this.context.getInput().holdMouse(PRIMARY);
            this.context.waitTick();
            this.fixture.pointAtGui(slider.right() + 1, y);
            this.context.waitTick();
            this.context.getInput().releaseMouse(PRIMARY);
            this.fixture.sync();
        }

        void click(ScreenRectangle box) {
            click(box.left() + box.width() / 2, box.top() + box.height() / 2);
        }

        void chooseMale() {
            gene(GeneInit.GENDER.get());
            click(box("CycleChip"));
            syncGenome(genome -> genome.genderSure() && genome.genderChoice() == GenderChoice.MALE);
        }

        static boolean hasEdit(DinoData genome, Genes.Gene gene, int value) {
            return Double.valueOf(value).equals(genome.getAdvancedGenes().get(gene));
        }

        void click(int x, int y) {
            this.fixture.pointAtGui(x, y);
            this.context.getInput().pressMouse(PRIMARY);
            this.fixture.sync();
        }

        void escape() {
            this.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            this.fixture.sync();
        }

        void capture(String name) {
            this.fixture.pointAtGui(AWAY, AWAY);
            this.context.waitTick();
            this.fixture.capture(name);
        }

        void check(Consumer<Frame> assertion) {
            this.context.runOnClient(client -> assertion.accept(frame(client)));
        }

        static Frame frame(Minecraft client) {
            return frame(client, AWAY, AWAY);
        }

        static Frame frame(Minecraft client, int mouseX, int mouseY) {
            return new Frame(client, GuiProbe.screen(client, screen(client), mouseX, mouseY));
        }

        record Frame(Minecraft client, GuiRenderState state) {
            List<GuiProbe.DrawnText> texts() {
                return GuiProbe.text(this.state);
            }

            boolean hasText(String text) {
                return texts().stream().anyMatch(line -> line.value().equals(text));
            }

            int count(String sprite) {
                return GuiProbe.blits(
                                this.client,
                                this.state,
                                Constants.modLoc("sequencer/edit/" + sprite))
                        .size();
            }

            boolean hasSprite(String sprite) {
                return GuiProbe.hasSprite(
                        this.client, this.state, Constants.modLoc("sequencer/" + sprite));
            }
        }
    }
}
