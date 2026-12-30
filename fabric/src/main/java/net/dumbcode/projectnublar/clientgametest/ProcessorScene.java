package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ScreenTemplate.ScreenPart;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.AllowedTick;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.lwjgl.glfw.GLFW;

/**
 * Set-up, mouse input, time and settings for the F1.3 Fossil Processor playtests, on the flat-world
 * {@link Scene} of the power playtests. GameTest thread only: each method schedules its own work on
 * the client or the server.
 *
 * <p>The client and the server tick only while the GameTest thread waits. Calls with no wait
 * between them see the same frame.
 */
final class ProcessorScene {
    /** The master cell; the cells reach west, south and up, so the front faces north. */
    static final BlockPos MASTER = new BlockPos(4, -60, 0);

    /** The window of the pictures with large item icons: a GUI of 320 x 240 pixels, 4 x drawn. */
    static final WindowSize LARGE_ICONS = new WindowSize(1280, 960, 4);

    private static final int STAND_OFF_BLOCKS = 3;
    private static final int SLOT_CENTRE = 8;
    private static final int AWAY = 2;
    private static final int SETTLE_TICKS = 5;
    private static final int RUN_END_TIMEOUT_TICKS = 60;

    /** Ticks that a run may take to begin when it is paid by hand. */
    private static final int SPARE_TICKS = 40;

    private static final String BYPRODUCT_WEIGHT = "processor.byproduct_weight.";

    final ClientGameTestContext context;
    final TestSingleplayerContext world;

    /** The camera, the placement and the packet helpers of the other machine playtests. */
    final Scene scene;

    ProcessorScene(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        this.scene = new Scene(context, world);
    }

    /** Creates the creative flat world. No advancement writes a chat line over a picture. */
    static TestSingleplayerContext createWorld(ClientGameTestContext context) {
        return context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(settings -> {
                    ClientGameTestScreenshots.configureWorld(settings);
                    settings.getGameRules().set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
                })
                .create();
    }

    /** Returns a desert ribcage. It is no special piece, so it has its quality's own yield. */
    static ItemStack fossil(Identifier species, Quality quality) {
        return FossilItem.create(species, FossilPiece.RIBCAGE, quality, BiomeGroup.DESERT);
    }

    static ProcessorBlockEntity machine(BlockGetter level, BlockPos master) {
        BlockEntity blockEntity = level.getBlockEntity(master);
        require(
                blockEntity instanceof ProcessorBlockEntity,
                "Missing the Fossil Processor at " + master);
        return (ProcessorBlockEntity) blockEntity;
    }

    /** Places a finished Processor with empty slots, an empty tank and an empty buffer. */
    void place(BlockPos master) {
        this.world
                .getServer()
                .runOnServer(server -> {
                    ProcessorFixtures.place(server.overworld(), master);
                    require(
                            machine(server.overworld(), master).isAssembled(),
                            "The placed Processor is not finished at " + master);
                });
        Fixture.waitForMachine(this.context, master, BlockInit.PROCESSOR_MACHINE.block().get());
    }

    /** Places a Creative Generator against the machine's east side. */
    void power(BlockPos master) {
        this.scene.place(master.east(), BlockInit.CREATIVE_GENERATOR.get());
    }

    /** Changes or checks the machine at {@link #MASTER} on the server. */
    void change(Consumer<ProcessorBlockEntity> change) {
        this.world
                .getServer()
                .runOnServer(server -> change.accept(machine(server.overworld(), MASTER)));
    }

    /** Fills the buffer of a finished machine and waits until the client shows it with power. */
    void powerUp(BlockPos master) {
        this.world.getServer().runOnServer(server -> charge(machine(server.overworld(), master)));
        this.context.waitFor(client ->
                client.level.getBlockEntity(master) instanceof ProcessorBlockEntity machine
                        && machine.isPowered());
    }

    /** Fills the machine's energy buffer. Server thread only. */
    static void charge(MachineBlockEntity machine) {
        machine.getEnergyStorage().setEnergy(machine.getEnergyStorage().getCapacity());
    }

    /**
     * Moves the run of the machine in the frozen world to an exact progress ({@link #payRunTo}). A
     * real run would take up to four minutes.
     */
    void advanceRunTo(int progressTicks) {
        change(processor ->
                require(
                        ProcessorFixtures.progress(processor) > 0,
                        "The run to tick " + progressTicks + " has not begun"));
        payRunTo(MASTER, 0, progressTicks);
    }

    /**
     * Moves a run of any machine in the frozen world to an exact progress, one paid tick of the
     * machine at a time, leaves a full buffer, and waits until the player's game shows exactly this
     * progress.
     *
     * <p>The frozen game time stands still while the ticks are paid, so the clock of the run, from
     * which the client reads the progress, stays at the start of the run. A save and a load of the
     * machine before the last paid tick stop that clock, as a load of the world does, and the last
     * tick makes a new one at the paid progress.
     *
     * @param master the machine's master cell
     * @param task the index of the run's task
     * @param progressTicks the progress to stop at
     */
    void payRunTo(BlockPos master, int task, int progressTicks) {
        RunClock clock =
                this.world
                        .getServer()
                        .computeOnServer(server -> {
                            ServerLevel level = server.overworld();
                            require(level.tickRateManager().isFrozen(), "Freeze the ticks first");
                            MachineBlockEntity machine = ScreenFrames.machine(level, master);
                            payTicks(level, machine, task, progressTicks);
                            this.world
                                    .getConnection()
                                    .getServerPlayer()
                                    .connection
                                    .send(machine.getUpdatePacket());
                            return machine.clock(task);
                        });
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitFor(client ->
                client.level.getBlockEntity(master) instanceof MachineBlockEntity machine
                        && machine.clock(task).equals(clock));
        // A frozen frame shows the end of its tick.
        long shown = clock.edgeGameTime() + progressTicks - clock.ticksAtEdge();
        this.context.runOnClient(client -> ClientTime.set(client.level, shown - 1));
    }

    private static void payTicks(
            ServerLevel level, MachineBlockEntity machine, int task, int progressTicks) {
        MachineTask run = machine.tasks().get(task);
        int start = run.progressTicks();
        require(
                start <= progressTicks,
                "The run is at tick " + start + ", not before " + progressTicks);
        boolean isLoadedAgain = false;
        int most = progressTicks - start + SPARE_TICKS;
        for (int tick = 0; tick < most && run.progressTicks() < progressTicks; tick++) {
            if (!isLoadedAgain && run.progressTicks() == progressTicks - 1) {
                isLoadedAgain = true;
                var registries = level.registryAccess();
                machine.loadWithComponents(
                        TagValueInput.create(
                                ProblemReporter.DISCARDING,
                                registries,
                                machine.saveWithFullMetadata(registries)));
            }
            charge(machine);
            AllowedTick.allow(machine, level);
            MachineBlockEntity.serverTick(
                    level, machine.getBlockPos(), machine.getBlockState(), machine);
        }
        charge(machine);
        require(
                run.progressTicks() == progressTicks
                        && machine.clock(task).running()
                        && machine.clock(task).ticksAt(level.getGameTime()) == progressTicks,
                "The run stopped at tick " + run.progressTicks() + " with " + machine.clock(task));
    }

    /**
     * Ends the open machine's run at turbo speed. Waits for its tube in the first grid slot, then
     * until the open menu shows the machine at rest with no input for the next run.
     */
    void finishRun() {
        int tubeSlot = ProcessorBlockEntity.OUTPUT_SLOT_START;
        var server = this.world.getServer();
        server.runOnServer(s -> {
            require(
                    machine(s.overworld(), MASTER).getItem(tubeSlot).isEmpty(),
                    "The grid held a result before the run ended");
            ProcessorFixtures.turbo(true);
        });
        try {
            server.waitFor(
                    s ->
                            s.overworld().getBlockEntity(MASTER)
                                            instanceof ProcessorBlockEntity machine
                                    && !machine.getItem(tubeSlot).isEmpty(),
                    RUN_END_TIMEOUT_TICKS);
        } finally {
            server.runOnServer(s -> ProcessorFixtures.turbo(false));
        }
        // The tube arrives in the run's last tick. The machine stops in a later one.
        this.context.waitFor(client -> {
            if (!(client.gui.screen() instanceof ProcessorScreen screen)) {
                return false;
            }
            ProcessorMenu menu = screen.getMenu();
            return menu.getSlot(tubeSlot).hasItem()
                    && (menu.data(MachineMenu.DATA_FLAGS) & MachineBlockEntity.FLAG_ACTIVE) == 0
                    && menu.data(MachineMenu.DATA_ISSUES) == 0;
        });
    }

    void command(String command) {
        this.scene.command(command);
    }

    /** Uses the held stack on one side of the master from three blocks away. */
    void useOn(BlockPos master, Direction side) {
        Vec3 stand = Vec3.atBottomCenterOf(master).relative(side, STAND_OFF_BLOCKS);
        Vec3 target = Vec3.atCenterOf(master);
        this.scene.view(stand.x, stand.y, stand.z, target.x, target.y, target.z);
        Fixture.waitForMachine(this.context, master, BlockInit.PROCESSOR_MACHINE.block().get());
        this.scene.machines.use(master, side);
    }

    /** Opens the machine's screen with an empty hand and moves the mouse off the panel. */
    void open(BlockPos master, Direction side) {
        this.scene.machines.hold(ItemStack.EMPTY);
        useOn(master, side);
        this.context.waitForScreen(ProcessorScreen.class);
        this.context.waitFor(client ->
                client.gui.screen() instanceof ProcessorScreen screen
                        && screen.getMenu().machine().getBlockPos().equals(master)
                        && screen.getMenu().tankMb() > 0);
        parkMouse();
    }

    /** Closes the open screen, as the Escape key does. */
    void close() {
        this.context.runOnClient(client -> client.gui.screen().onClose());
        this.scene.machines.sync();
        this.context.runOnClient(
                client -> require(client.gui.screen() == null, "The screen did not close"));
    }

    /** Empties the player's inventory, then puts each stack in its inventory slot. */
    void give(Map<Integer, ItemStack> stacks) {
        this.world
                .getServer()
                .runOnServer(server -> {
                    Inventory inventory =
                            this.world.getConnection().getServerPlayer().getInventory();
                    inventory.clearContent();
                    stacks.forEach((slot, stack) -> inventory.setItem(slot, stack.copy()));
                });
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitFor(client ->
                stacks.entrySet().stream()
                        .allMatch(entry ->
                                ItemStack.matches(
                                        client.player.getInventory().getItem(entry.getKey()),
                                        entry.getValue())));
    }

    /** Returns the open menu's index of a slot of the player's inventory. */
    int inventorySlot(int inventoryIndex) {
        return this.context.computeOnClient(client ->
                client.player.containerMenu.slots.stream()
                        .filter(slot ->
                                slot.container == client.player.getInventory()
                                        && slot.getContainerSlot() == inventoryIndex)
                        .findFirst()
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "The menu lacks inventory slot " + inventoryIndex))
                        .index);
    }

    /** Moves the mouse to a place in GUI pixels from the open panel's corner. No tick passes. */
    void pointAt(Panel panel, int x, int y) {
        Point corner = this.context.computeOnClient(panel::corner);
        this.scene.machines.pointAtGui(corner.x() + x, corner.y() + y);
    }

    /** Moves the mouse to the middle of a slot of the open menu. No tick passes. */
    void pointAtSlot(Panel panel, int menuSlot) {
        Point centre =
                this.context.computeOnClient(client -> {
                    Slot slot = client.player.containerMenu.getSlot(menuSlot);
                    return new Point(slot.x + SLOT_CENTRE, slot.y + SLOT_CENTRE);
                });
        pointAt(panel, centre.x(), centre.y());
    }

    /** Moves the mouse to the window's corner, off every panel. No tick passes. */
    void parkMouse() {
        this.scene.machines.pointAtGui(AWAY, AWAY);
    }

    /** Clicks a slot of the open menu with the left mouse button and waits for the server. */
    void clickSlot(Panel panel, int menuSlot) {
        pointAtSlot(panel, menuSlot);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.scene.machines.sync();
    }

    /** Presses and releases the left mouse button on a Processor slot. No tick passes. */
    void clickSlotInThisFrame(int machineSlot) {
        pointAtSlot(Panel.PROCESSOR, machineSlot);
        this.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    /** Takes a stack of the player's inventory onto the mouse pointer of the Processor screen. */
    void pickUp(int inventoryIndex) {
        clickSlot(Panel.PROCESSOR, inventorySlot(inventoryIndex));
        this.context.runOnClient(client ->
                require(
                        !client.player.containerMenu.getCarried().isEmpty(),
                        "Inventory slot " + inventoryIndex + " gave no stack to the pointer"));
    }

    /** Carries a stack from the inventory to a Processor slot, then moves the mouse away. */
    void moveToMachine(int inventoryIndex, int machineSlot) {
        pickUp(inventoryIndex);
        clickSlot(Panel.PROCESSOR, machineSlot);
        parkMouse();
    }

    /** Draws the open Processor screen at the mouse and returns a reading of the frame. */
    <T> T frame(Function<ProcessorFrame, T> reading) {
        return this.context.computeOnClient(client -> reading.apply(new ProcessorFrame(client)));
    }

    /** Draws the open Processor screen at the mouse and checks the frame. */
    void checkFrame(Consumer<ProcessorFrame> check) {
        this.context.runOnClient(client -> check.accept(new ProcessorFrame(client)));
    }

    /** Saves a picture of this moment with no toast over it, such as the one of a new recipe. */
    Path capture(String name) {
        clearToasts();
        return ClientGameTestScreenshots.capture(this.context, name);
    }

    /** Saves a toast-free picture and compares the chosen regions in the window. */
    void captureAndCompare(String name, Region region, Part... parts) {
        clearToasts();
        ClientGameTestScreenshots.captureAndCompare(this.context, name, region, List.of(parts));
    }

    private void clearToasts() {
        this.context.runOnClient(client -> client.gui.toastManager().clear());
    }

    /** Saves a picture of the still Processor screen and compares it with its template. */
    void captureScreen(String name, ScreenPart... more) {
        captureStill(
                name,
                Panel.PROCESSOR,
                Stream.concat(ScreenTemplate.PROCESSOR.stream(), Stream.of(more)).toList());
    }

    /** Saves a picture of a still screen and compares these parts of it with its template. */
    void captureStill(String name, Panel panel, List<ScreenPart> parts) {
        List<Part> inWindow =
                this.context.computeOnClient(client -> {
                    Point corner = panel.corner(client);
                    int scale = client.getWindow().getGuiScale();
                    return parts.stream().map(part -> part.inWindow(corner, scale)).toList();
                });
        ScreenTemplate.compare(this.context, name, capture(name), inWindow);
    }

    /** Saves a picture of the world with the machine's twelve cells in the camera's view. */
    void captureMachine(String name) {
        this.world.getConnection().waitForChunksRender();
        this.context.runOnClient(client -> requireInView(client, MASTER));
        capture(name);
    }

    /** Returns the number of particles in the air. Client thread only. */
    static int particles(Minecraft client) {
        // The text has a count per group, then the total after a "T". With no group it is "T 0".
        String counts = client.particleEngine.countParticles();
        return Integer.parseInt(counts.substring(counts.lastIndexOf(' ') + 1));
    }

    /** Requires a Processor whose twelve cells are in view, with no screen over it. */
    static void requireInView(Minecraft client, BlockPos master) {
        require(client.gui.screen() == null, "A screen covers the machine at " + master);
        machine(client.level, master);
        for (BlockPos cell : BlockPos.betweenClosed(master, master.offset(-1, 2, 1))) {
            GeneratorLookClientGameTest.requireInView(client, cell);
        }
    }

    /** Holds every moving part of the machine screens still until the restore. */
    Restore reducedMotion() {
        return clientSwitch("screen", "reduced_motion", true);
    }

    /** Hides the hover box and the status panels, which would cover the model, until restore. */
    Restore hideReadouts() {
        Restore hover = clientSwitch("hover_box", "enabled", false);
        Restore panel = clientSwitch("status_display", "enabled", false);
        return () -> {
            panel.close();
            hover.close();
        };
    }

    private Restore clientSwitch(String section, String key, boolean value) {
        ModConfigSpec.BooleanValue setting =
                this.context.computeOnClient(
                        client -> MachineHoverBoxClientGameTest.configValue(section, key));
        boolean before = this.context.computeOnClient(client -> setting.get());
        this.context.runOnClient(client -> setting.set(value));
        return () -> this.context.runOnClient(client -> setting.set(before));
    }

    /** Makes sand the only by-product until the restore, so a run fills the grid the same way. */
    Restore onlySand() {
        List<String> others = List.of("gravel", "iron_nugget", "gold_nugget", "diamond");
        var server = this.world.getServer();
        List<Integer> before =
                server.computeOnServer(
                        s -> others.stream().map(item -> weight(item).get()).toList());
        server.runOnServer(s -> {
            require(weight("sand").get() > 0, "Sand has no by-product weight");
            others.forEach(item -> weight(item).set(0));
        });
        return () ->
                server.runOnServer(s -> {
                    for (int i = 0; i < others.size(); i++) {
                        weight(others.get(i)).set(before.get(i));
                    }
                });
    }

    private static ModConfigSpec.IntValue weight(String item) {
        return NublarConfig.SERVER_SPEC.getValues().get(BYPRODUCT_WEIGHT + item);
    }

    /** Stops the world's ticks until the restore. The open menu still syncs. */
    Restore frozenTicks() {
        command("tick freeze");
        return () -> command("tick unfreeze");
    }

    /** Resizes the window and sets its GUI scale until the restore. */
    Restore window(WindowSize size) {
        return window(this.context, size);
    }

    /** As {@link #window(WindowSize)}, with no scene. */
    static Restore window(ClientGameTestContext context, WindowSize size) {
        WindowSize before =
                context.computeOnClient(client ->
                        new WindowSize(
                                client.getWindow().getScreenWidth(),
                                client.getWindow().getScreenHeight(),
                                client.options.guiScale().get()));
        resize(context, size);
        int guiWidth = context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
        // The game rounds the size of the GUI up.
        if (guiWidth != Math.ceilDiv(size.width(), size.scale())) {
            resize(context, before);
            throw new IllegalStateException(
                    "The GUI is " + guiWidth + " pixels wide in the window " + size);
        }
        return () -> resize(context, before);
    }

    private static void resize(ClientGameTestContext context, WindowSize size) {
        // The window first: the GUI scale option refuses a scale that the window is too small for.
        context.getInput().resizeWindow(size.width(), size.height());
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> {
            client.options.guiScale().set(size.scale());
            client.resizeGui();
        });
        context.waitTicks(SETTLE_TICKS);
    }

    /** Puts a setting back. Use it in a try-with-resources statement inside the world's own. */
    @FunctionalInterface
    interface Restore extends AutoCloseable {
        @Override
        void close();
    }

    /**
     * A window and its GUI scale.
     *
     * @param width the window's width in pixels
     * @param height the window's height in pixels
     * @param scale the GUI scale option; 0 for automatic
     */
    record WindowSize(int width, int height, int scale) {}

    /** A container panel by its size in GUI pixels. */
    enum Panel {
        PROCESSOR(176, 222),
        CRAFTING(176, 166),
        INVENTORY(176, 166),
        CREATIVE(195, 136);

        private final int width;
        private final int height;

        Panel(int width, int height) {
            this.width = width;
            this.height = height;
        }

        int width() {
            return this.width;
        }

        int height() {
            return this.height;
        }

        /** Returns the panel's top-left corner in the open screen. Client thread only. */
        Point corner(Minecraft client) {
            var screen = client.gui.screen();
            require(screen != null, "No screen is open");
            return corner(screen);
        }

        Point corner(Screen screen) {
            if (this == PROCESSOR) {
                var corner = PlayerInput.corner((ProcessorScreen) screen);
                return new Point(corner.x(), corner.y());
            }
            return new Point((screen.width - this.width) / 2, (screen.height - this.height) / 2);
        }
    }

    /** A place in GUI pixels. */
    record Point(int x, int y) {}
}
