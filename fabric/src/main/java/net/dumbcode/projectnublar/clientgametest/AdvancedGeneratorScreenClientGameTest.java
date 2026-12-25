package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.client.screen.AdvancedGeneratorScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F1.11b S3. The Advanced Generator's screen in its seven states, beside {@code
 * docs/mockups/2026-12-21-large-generator-screen-approved.png}. The code checks the texts, the
 * sprites, the hover texts and the input.
 *
 * <p>The world stands still in each picture, at the peak of the bolt's pulse. The hotbar holds a
 * Advanced Generator: the dark item, whole inside its slot.
 *
 * <ul>
 *   <li>{@code f111b_s3_off}, {@code _starting}, {@code _idle}, {@code _working}, {@code _overload}
 *       and {@code _tripped}: coal in all four slots and 64,000 FE. The line under the state is the
 *       fuel time, but in the overload it is "Trip: 20 s".
 *   <li>{@code f111b_s3_no_fuel}: empty slots and no energy.
 *   <li>{@code f111b_s3_working_scale_4}: the working screen at GUI scale 4.
 * </ul>
 *
 * <p>Each picture has the panel with its energy bar as its template region. A picture with no
 * template yet is only saved, with a warning in the log.
 */
public final class AdvancedGeneratorScreenClientGameTest implements FabricClientGameTest {
    private static final BlockPos FIRST = new BlockPos(4, -60, 0);
    private static final BlockPos SECOND = FIRST.east(2);
    private static final BlockPos NO_FUEL = new BlockPos(14, -60, 0);
    private static final WindowSize SCALE_2 = new WindowSize(1280, 960, 2);
    private static final WindowSize SCALE_4 = new WindowSize(1280, 960, 4);
    private static final int ITEM_HOTBAR_SLOT = 4;
    private static final int FUEL_SLOTS = 4;
    private static final int STACK = 64;
    private static final int SHOWN_ENERGY_FE = 64_000;
    private static final int WORKING_FE = 1200;
    private static final int OVERLOAD_FE = 2000;
    private static final int STATE_TIMEOUT_TICKS = 200;
    private static final int OFF_STROKE_TICKS = 16;
    private static final int HOVER_TICKS = 5;
    private static final int MOST_TABS = 6;
    private static final int PULSE_PERIOD_TICKS = 40;
    private static final int PULSE_PEAK_TICK = 20;

    // Places in GUI pixels from the frame's corner, from the plan's screen table.
    private static final int FRAME_WIDTH = 176;
    private static final int FRAME_HEIGHT = 182;
    private static final int BAR_WIDTH = 8;
    private static final GuiPoint SWITCH = new GuiPoint(42, 71);
    private static final GuiPoint LOAD_LINE = new GuiPoint(80, 70);
    private static final GuiPoint FUEL_LINE = new GuiPoint(120, 18);
    private static final GuiPoint ENERGY_BAR = new GuiPoint(-4, 90);

    private static final String ENERGY = "64,000 / 80,000 FE";
    private static final String FUEL = "Fuel: 11 h";

    /** Two full buffers, 400 FE per tick short: 396 ticks. */
    private static final String TRIP = "Trip: 20 s";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = site.scene.processor.window(SCALE_2)) {
                site.scene.input.gameMode(GameType.CREATIVE);
                new Run(site).play();
            }
        }
        ClientGameTestScreenshots.reportMismatches(context);
    }

    /**
     * What the screen shows in one state.
     *
     * @param word the state word
     * @param fuel the fuel line, or the time to the trip
     * @param label the word over the stored energy
     * @param energy the stored energy
     * @param load the load line
     * @param chip the chip's sprite
     * @param bolt the bolt's sprite
     * @param pulse whether green rows lie over the bolt
     * @param tick whether the energy bar has its red tick
     * @param on whether the switch says "On"
     */
    private record Shown(
            String word,
            String fuel,
            String label,
            String energy,
            String load,
            String chip,
            String bolt,
            boolean pulse,
            boolean tick,
            boolean on) {
        private static final Set<String> CHIPS =
                Set.of("chip_burning", "chip_off", "chip_overload");
        private static final Set<String> BOLTS = Set.of("bolt_unlit", "bolt_off", "bolt_overload");

        /** Returns a stopped state: grey chip, slashed bolt and no tick. */
        static Shown stopped(
                String word, String fuel, String label, String energy, String load, boolean on) {
            return new Shown(
                    word, fuel, label, energy, load, "chip_off", "bolt_off", false, false, on);
        }

        void check(Minecraft client) {
            var screen = screen(client);
            GuiRenderState state = GuiProbe.screen(client, screen, 2, 2);
            List<String> texts = texts(state);
            // A cut text ends in an ellipsis, so a whole one proves that it fits its room.
            require(
                    texts.containsAll(
                            List.of(
                                    "Advanced Generator",
                                    word,
                                    fuel,
                                    label,
                                    energy,
                                    load,
                                    on ? "On" : "Off",
                                    "Inventory")),
                    "Expected " + this + ", drawn " + texts);
            require(
                    texts.stream().noneMatch(text -> text.contains("projectnublar")),
                    "A raw language key shows: " + texts);

            requireOnly(client, state, CHIPS, chip);
            requireOnly(client, state, BOLTS, bolt);
            requireOnly(
                    client,
                    state,
                    Set.of("switch_on", "switch_off"),
                    on ? "switch_on" : "switch_off");
            boolean green =
                    IntStream.range(0, 5)
                            .anyMatch(frame ->
                                    hasSprite(client, state, "generator/bolt_pulse_" + frame));
            require(green == pulse, word + ": green rows on the bolt are " + green);
            boolean red = hasSprite(client, state, "machine/status_bar_tick");
            require(red == tick, word + ": the red tick is " + red);
        }

        private void requireOnly(
                Minecraft client, GuiRenderState state, Set<String> family, String expected) {
            Set<String> drawn =
                    family.stream()
                            .filter(name -> hasSprite(client, state, "generator/" + name))
                            .collect(Collectors.toSet());
            require(drawn.equals(Set.of(expected)), word + " draws " + drawn + ", not " + expected);
        }

        private static boolean hasSprite(Minecraft client, GuiRenderState state, String sprite) {
            return GuiProbe.hasSprite(client, state, Constants.modLoc(sprite));
        }
    }

    private static AdvancedGeneratorScreen screen(Minecraft client) {
        if (client.gui.screen() instanceof AdvancedGeneratorScreen screen) {
            return screen;
        }
        throw new IllegalStateException("Expected the Advanced Generator's screen");
    }

    private static List<String> texts(GuiRenderState state) {
        return GuiProbe.text(state).stream().map(GuiProbe.DrawnText::value).toList();
    }

    /** One pass through the states with the generators of the scene. GameTest thread only. */
    private static final class Run {
        private final Site site;
        private final ClientGameTestContext context;
        private final PlayerInput input;
        private final AdvancedGeneratorFixtures first;
        private final AdvancedGeneratorFixtures second;
        private final AdvancedGeneratorFixtures noFuel;
        private final TestConsumerBlockEntity consumer;

        Run(Site site) {
            this.site = site;
            this.context = site.context;
            this.input = site.scene.input;
            this.first = site.place(FIRST, Direction.SOUTH);
            this.second = site.place(SECOND, Direction.SOUTH);
            this.noFuel = site.place(NO_FUEL, Direction.SOUTH);
            // The second generator stands at the first one's left socket, so the two are one line.
            BlockPos socket =
                    Site.socket(FIRST, Direction.SOUTH, AdvancedGeneratorCells.PORT_RIGHT_CELL);
            this.consumer = site.load(this.first, socket, 0);
        }

        void play() {
            fillSlots(this.first, Items.COAL);
            this.site.server(level -> this.second.fuel(STACK));
            this.input.give(
                    Map.of(ITEM_HOTBAR_SLOT, new ItemStack(BlockInit.ADVANCED_GENERATOR.get())));
            open(FIRST);
            offAndStarting();
            idle();
            working();
            overloadAndTrip();
            keyboard();
            this.input.closeScreen();
            noFuel();
        }

        private void fillSlots(AdvancedGeneratorFixtures generator, Item item) {
            this.site.server(level -> {
                for (int slot = 0; slot < FUEL_SLOTS; slot++) {
                    generator.core().setItem(slot, new ItemStack(item, STACK));
                }
            });
        }

        /** Opens the screen by a right-click on the display end, beside the pump. */
        private void open(BlockPos core) {
            Vec3 feet = new Vec3(core.getX() + 0.5, core.getY(), core.getZ() - 3);
            this.input.useOn(feet, core.above(), Direction.NORTH);
            this.context.waitForScreen(AdvancedGeneratorScreen.class);
            this.input.parkMouse();
        }

        private void offAndStarting() {
            freeze(menu -> menu.value(GeneratorMenu.SWITCHED_ON) == 0);
            picture(
                    "f111b_s3_off",
                    Shown.stopped("Off", FUEL, "Draining", ENERGY, "Load: 0 / 0", false));

            // The network's hold on a stopped generator, as while another one keeps a trip.
            this.site.server(level -> this.first.core().setTripped(true));
            await(menu -> menu.value(AdvancedGeneratorMenu.HELD) == 1);
            check(Shown.stopped("Off", FUEL, "Stored", ENERGY, "Load: 0 / 0", false));
            this.site.server(level -> this.first.core().setTripped(false));
            this.site.thaw();

            this.site.start(this.second);
            clickSwitch();
            freeze(menu -> menu.value(AdvancedGeneratorMenu.STARTING) == 1);
            picture(
                    "f111b_s3_starting",
                    Shown.stopped("Starting", FUEL, "Draining", ENERGY, "Load: 0 / 0", false));
            hover(SWITCH, "Starting. Wait for the engine.", 1);
            this.site.thaw();
        }

        private void idle() {
            freeze(menu ->
                    menu.value(GeneratorMenu.BURNING) == 1
                            && menu.value(GeneratorMenu.LOAD_SUPPLY) == 1600);
            picture("f111b_s3_idle", running("Idle", "Load: 0 / 1,600", false));
            this.site.thaw();
        }

        private static Shown running(String word, String load, boolean pulse) {
            return new Shown(
                    word,
                    FUEL,
                    "Stored",
                    ENERGY,
                    load,
                    "chip_burning",
                    "bolt_unlit",
                    pulse,
                    true,
                    true);
        }

        private void working() {
            demand(WORKING_FE);
            freeze(menu -> menu.value(GeneratorMenu.LOAD_DEMAND) == WORKING_FE);
            Shown shown = running("Working", "Load: 1,200 / 1,600", true);
            picture("f111b_s3_working", shown);
            hover(LOAD_LINE, "Load: 1,200 / 1,600 FE/t", 1);
            // The readout and the bar's tooltip hold the same text.
            hover(ENERGY_BAR, ENERGY, 2);
            carriedStack();
            try (Restore _ = this.site.scene.processor.window(SCALE_4)) {
                picture("f111b_s3_working_scale_4", shown);
            }
            this.site.thaw();
        }

        private void demand(int demandFe) {
            this.site.server(level -> this.consumer.setRatedDrawFePerTick(demandFe));
        }

        /** Points the real mouse at a place and requires this whole text so many times. */
        private void hover(GuiPoint place, String text, int times) {
            GuiPoint mouse = onScreen(place);
            this.input.pointAtGui(mouse.x(), mouse.y());
            // A widget's tooltip shows from the second frame.
            this.context.waitTicks(HOVER_TICKS);
            this.context.runOnClient(client -> {
                List<String> texts =
                        texts(GuiProbe.screen(client, screen(client), mouse.x(), mouse.y()));
                long found = texts.stream().filter(text::equals).count();
                require(
                        found == times,
                        "Hover shows \"" + text + "\" " + found + " times: " + texts);
            });
            this.input.parkMouse();
        }

        private GuiPoint onScreen(GuiPoint place) {
            return this.context.computeOnClient(client -> {
                GuiPoint corner = PlayerInput.corner(screen(client));
                return new GuiPoint(corner.x() + place.x(), corner.y() + place.y());
            });
        }

        private void clickAt(GuiPoint place) {
            GuiPoint mouse = onScreen(place);
            this.input.pointAtGui(mouse.x(), mouse.y());
            this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            this.input.sync();
        }

        private void clickSwitch() {
            clickAt(SWITCH);
            this.input.parkMouse();
        }

        /** A click on the bar, outside the frame, does not drop the stack on the cursor. */
        private void carriedStack() {
            this.input.clickSlot(0, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            ItemStack before = carried();
            require(before.is(Items.COAL), "The click took " + before + " from the fuel slot");
            clickAt(ENERGY_BAR);
            require(
                    ItemStack.matches(carried(), before),
                    "After a click on the energy bar the cursor holds " + carried());
            this.site.server(level -> {
                var dropped =
                        level.getEntitiesOfClass(ItemEntity.class, new AABB(FIRST).inflate(12));
                require(dropped.isEmpty(), "The click on the energy bar dropped " + dropped);
            });
            this.input.clickSlot(0, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            require(carried().isEmpty(), "The stack did not go back to its slot");
            this.input.parkMouse();
        }

        private ItemStack carried() {
            return this.site.scene.onServer(
                    level -> this.input.player().containerMenu.getCarried().copy());
        }

        private void overloadAndTrip() {
            // A buffer that is part full shortens the ride.
            this.site.server(level -> {
                this.first.fill();
                this.second.fill();
            });
            demand(OVERLOAD_FE);
            Predicate<AdvancedGeneratorMenu> overloaded =
                    menu ->
                            menu.value(AdvancedGeneratorMenu.OVERLOADED) == 1
                                    && menu.value(GeneratorMenu.LOAD_DEMAND) == OVERLOAD_FE;
            await(overloaded);
            // No step to the pulse's peak: the red bolt has no pulse, and the time would run on.
            this.site.scene.freeze();
            showEnergy(overloaded);
            picture("f111b_s3_overload", red("Overload", TRIP, "Load: 2,000 / 1,600", true));
            this.site.thaw();

            // The network makes the same calls when no reserve is left.
            this.site.server(level -> {
                this.first.core().setTripped(true);
                this.second.core().setTripped(true);
            });
            freeze(menu ->
                    menu.value(GeneratorMenu.TRIPPED) == 1
                            && menu.value(GeneratorMenu.LOAD_SUPPLY) == 0);
            picture("f111b_s3_tripped", red("Tripped", FUEL, "Load: 2,000 / 0", false));
            this.site.thaw();

            clickSwitch();
            await(menu ->
                    menu.value(GeneratorMenu.TRIPPED) == 0
                            && menu.value(GeneratorMenu.SWITCHED_ON) == 0);
            requireServerState(State.OFF);
        }

        private static Shown red(String word, String time, String load, boolean tick) {
            return new Shown(
                    word,
                    time,
                    "Stored",
                    ENERGY,
                    load,
                    "chip_overload",
                    "bolt_overload",
                    false,
                    tick,
                    true);
        }

        private void requireServerState(State expected) {
            this.site.server(level -> {
                State state = this.first.core().breakerState();
                require(state == expected, "The breaker is " + state + ", not " + expected);
            });
        }

        /** Tab reaches the switch and Enter presses it. */
        private void keyboard() {
            this.context.waitTicks(OFF_STROKE_TICKS);
            // The mouse click before gave the switch the focus.
            this.context.runOnClient(client -> screen(client).setFocused(null));
            require(!isSwitchFocused(), "The switch kept the focus");
            for (int tab = 0; tab < MOST_TABS && !isSwitchFocused(); tab++) {
                this.context.getInput().pressKey(GLFW.GLFW_KEY_TAB);
                this.context.waitTick();
            }
            require(isSwitchFocused(), "Tab does not reach the switch");
            this.context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
            this.input.sync();
            requireServerState(State.STARTING);
        }

        private boolean isSwitchFocused() {
            return this.context.computeOnClient(
                    client -> screen(client).getFocused() instanceof AbstractButton);
        }

        private void noFuel() {
            this.site.start(this.noFuel);
            this.site.waitAge(NO_FUEL, Site.RUNNING_AGE);
            open(NO_FUEL);
            await(menu -> menu.value(GeneratorMenu.SWITCHED_ON) == 1);
            this.site.scene.freeze();
            atPulsePeak();
            picture(
                    "f111b_s3_no_fuel",
                    Shown.stopped(
                            "No fuel",
                            "Fuel: 0:00",
                            "Stored",
                            "0 / 80,000 FE",
                            "Load: 0 / 0",
                            true));

            // Four stacks of coal blocks last over 100 hours, which is wider than the chip.
            fillSlots(this.noFuel, Items.COAL_BLOCK);
            this.input.sync();
            this.context.runOnClient(client -> {
                List<String> texts = texts(GuiProbe.screen(client, screen(client), 2, 2));
                require(
                        texts.stream()
                                .anyMatch(text -> text.startsWith("Fuel") && text.endsWith("…")),
                        "The long fuel time is not cut: " + texts);
            });
            hover(FUEL_LINE, "Fuel: 113 h", 1);
            this.site.thaw();
            this.input.closeScreen();
        }

        private void await(Predicate<AdvancedGeneratorMenu> ready) {
            this.context.waitFor(
                    client -> ready.test(screen(client).getMenu()), STATE_TIMEOUT_TICKS);
        }

        /** Waits for the state, stops the ticks and sets the energy that the pictures show. */
        private void freeze(Predicate<AdvancedGeneratorMenu> ready) {
            await(ready);
            this.site.scene.freeze();
            atPulsePeak();
            showEnergy(ready);
        }

        /** Sets the energy that the pictures show in the stopped world. */
        private void showEnergy(Predicate<AdvancedGeneratorMenu> ready) {
            this.site.server(level -> this.first.core().buffer().setEnergy(SHOWN_ENERGY_FE));
            await(menu ->
                    ready.test(menu) && menu.value(GeneratorMenu.STORED_ENERGY) == SHOWN_ENERGY_FE);
        }

        private void atPulsePeak() {
            long now = this.context.computeOnClient(client -> client.level.getGameTime());
            this.site.advance(Math.floorMod(PULSE_PEAK_TICK - now, PULSE_PERIOD_TICKS));
        }

        private void check(Shown shown) {
            this.context.runOnClient(shown::check);
        }

        /** Checks the state in code, then saves the picture and compares it with its template. */
        private void picture(String name, Shown shown) {
            check(shown);
            boolean hasTemplate =
                    FabricLoader.getInstance()
                            .getModContainer(Constants.MODID)
                            .flatMap(mod -> mod.findPath("templates/" + name + ".png"))
                            .filter(Files::isRegularFile)
                            .isPresent();
            if (hasTemplate) {
                this.site.scene.processor.captureAndCompare(name, panel());
            } else {
                Constants.LOG.warn("No template for {} yet: two judges check the picture", name);
                this.site.scene.processor.capture(name);
            }
        }

        /** Returns the panel and its energy bar in picture pixels. */
        private Region panel() {
            GuiPoint corner = onScreen(new GuiPoint(-BAR_WIDTH, 0));
            int scale = this.context.computeOnClient(client -> client.options.guiScale().get());
            return new Region(
                    corner.x() * scale,
                    corner.y() * scale,
                    (BAR_WIDTH + FRAME_WIDTH) * scale,
                    FRAME_HEIGHT * scale);
        }
    }
}
