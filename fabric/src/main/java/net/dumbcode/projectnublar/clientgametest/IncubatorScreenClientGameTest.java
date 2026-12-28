package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineNetworkLookup;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.TiledBlitRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * F1.8 I1. The Incubator through its open menu, from the first plant matter to an egg ready or
 * dead. The five approved panels go to the left of the matching live views. The other pictures show
 * the mouse gestures, the gauges, the two long-run readings and the narrow window.
 *
 * <p>F1.14 P49: while the screen is open, the item's own tooltip has the lines of the picture
 * {@code f18_i01_hover}, with the time left. Mods such as Iceberg draw these lines.
 */
public final class IncubatorScreenClientGameTest implements FabricClientGameTest {
    private static final String PREFIX = "f18_i01_";
    private static final String APPROVED = "2026-12-22-incubator-screen-approved.png";
    private static final int SCALE = 3;
    private static final WindowSize WINDOW = new WindowSize(1290, 1080, SCALE);
    private static final WindowSize NARROW = new WindowSize(1280, 1080, 4);
    private static final BlockPos PROCESSOR = MASTER.west(3);
    private static final BlockPos PRINTER = MASTER.east(3);
    private static final int STORAGE = 9;
    private static final int SPARE = 10;
    private static final int MAX_RETURN_ATTEMPTS = 3;
    private static final int SECOND_X = 100;
    private static final int BASE_RUN = 36_000;
    private static final String PROMPT = "Press shift for DNA breakdown";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Bed bed = new Bed(context, world);
            MachineNetworkLookup before = bed.place();
            try (Restore _ = bed.scene.window(WINDOW)) {
                bed.open();
                bed.plants();
                bed.rapidReturn();
                bed.hoverAndPower();
                bed.gestures();
                bed.refusals();
                bed.controls();
                bed.fullBed();
                bed.results();
                bed.scene.close();
                bed.wideFont();
            } finally {
                world.getServer().runOnServer(server -> MachineNetworks.setLookup(before));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Cannot prepare or remove the wide font pack", exception);
        }
    }

    /** One open Incubator, driven from the GameTest thread. */
    private static final class Bed {
        private final ClientGameTestContext context;
        private final TestSingleplayerContext world;
        private final PlayerInput input;
        private final ProcessorScene scene;

        Bed(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            input = new PlayerInput(context, world);
            scene = new ProcessorScene(context, world);
        }

        MachineNetworkLookup place() {
            input.gameMode(GameType.SURVIVAL);
            scene.place(PROCESSOR);
            world.getServer()
                    .runOnServer(server -> {
                        EggPrinterFixtures.place(server.overworld(), PRINTER);
                        ProcessorScene.charge(IncubatorFixtures.place(server.overworld(), MASTER));
                    });
            Fixture.waitForMachine(context, PRINTER, EggPrinterFixtures.block());
            Fixture.waitForMachine(context, MASTER, IncubatorFixtures.block());
            return world.getServer()
                    .computeOnServer(server -> {
                        var before = MachineNetworks.lookup();
                        List<BlockPos> chain = List.of(PROCESSOR, PRINTER, MASTER);
                        MachineNetworks.setLookup(
                                (level, master) -> chain.contains(master) ? chain : List.of());
                        return before;
                    });
        }

        void open() {
            change(machine -> Services.PLATFORM.openMenu(input.player(), machine, MASTER));
            context.waitForScreen(IncubatorScreen.class);
            input.parkMouse();
            await(menu -> menu.tabs().size() == 3 && menu.plantCapacity() > 0);
            context.waitTicks(2);
        }

        private void change(Consumer<IncubatorBlockEntity> edit) {
            world.getServer()
                    .runOnServer(server ->
                            edit.accept(
                                    (IncubatorBlockEntity)
                                            server.overworld().getBlockEntity(MASTER)));
        }

        private void await(Predicate<IncubatorMenu> ready) {
            context.waitFor(
                    client ->
                            client.gui.screen() instanceof IncubatorScreen screen
                                    && ready.test(screen.getMenu()),
                    100);
        }

        private GuiPoint corner() {
            return context.computeOnClient(client -> PlayerInput.corner(screen(client)));
        }

        private void point(int px, int py) {
            GuiPoint corner = corner();
            input.pointAtGui(corner.x() + PANE_X + px, corner.y() + PANE_Y + py);
        }

        private void sheet(String name, int left, int top) {
            sheet(name, left, top, 0);
        }

        private void hoverSheet(String name) {
            // The live tooltip can reach panel x 236, beyond the frame at 176.
            sheet(name, 1224, 132, 70);
        }

        private void sheet(String name, int left, int top, int extraRight) {
            Path picture = scene.capture(PREFIX + name);
            GuiPoint corner = corner();
            BufferedImage game = Pictures.read(picture);
            BufferedImage approved = PictureSheet.mockUp(picture, APPROVED);
            // Include the 8-pixel power strip and 20-pixel tabs at the approved scale.
            PictureSheet.beside(
                    picture,
                    PREFIX + "sheet_" + name,
                    panel(approved, left, top, 0),
                    panel(game, corner.x() * SCALE, corner.y() * SCALE, extraRight));
        }

        private static BufferedImage panel(BufferedImage image, int left, int top, int extraRight) {
            return image.getSubimage(
                    left - 8 * SCALE, top - 20 * SCALE, (184 + extraRight) * SCALE, 242 * SCALE);
        }

        private void chip(String label, String colour) {
            context.runOnClient(client -> {
                var state = frame(client);
                int top = PlayerInput.corner(screen(client)).y();
                require(
                        GuiProbe.text(state).stream()
                                .anyMatch(line ->
                                        line.value().equals(label)
                                                && line.y() >= top + 18
                                                && line.y() < top + 30),
                        "Missing chip " + label + " in " + GuiProbe.text(state));
                sprite(client, state, "chip_" + colour);
            });
        }

        private int energyHeight() {
            return context.computeOnClient(client -> {
                var screen = screen(client);
                var state = frame(client);
                var corner = PlayerInput.corner(screen);
                var bar =
                        screen.children().stream()
                                .filter(StatusBarWidget.class::isInstance)
                                .map(StatusBarWidget.class::cast)
                                .findFirst()
                                .orElseThrow();
                require(
                        bar.getX() + bar.getWidth() == corner.x()
                                && bar.getY() == corner.y()
                                && bar.getHeight() == 222
                                && GuiProbe.hasSprite(client, state, MachineSprites.STATUS_BAR),
                        "Energy bar missing from the left edge");
                int pixels =
                        fillSpans(client, state).stream().mapToInt(span -> span[1] - span[0]).sum();
                int energy = screen.getMenu().data(MachineMenu.DATA_ENERGY_PER_MILLE);
                require(
                        pixels == energy * 216 / 1000,
                        "Green fill " + pixels + " for " + energy + " per mille");
                return pixels;
            });
        }

        private void steady(String what) {
            int before = energyHeight();
            context.waitTicks(8);
            int after = energyHeight();
            require(
                    before > 0 && before == after,
                    what + " energy changed " + before + " to " + after);
        }

        void plants() {
            await(menu ->
                    menu.state() == IncubatorState.EMPTY
                            && menu.plantMatter() == 0
                            && menu.plantCapacity() == 100
                            && menu.data(MachineMenu.DATA_ENERGY_PER_MILLE) > 0);
            chip("Empty bed", "ok");
            context.runOnClient(client -> {
                upgrade(client, SLOT_BULB, "slot_bulb", 128);
                upgrade(client, SLOT_CONTAINER, "slot_container", 148);
            });
            sheet("empty", 42, 132);
            steady("Empty bed");
            gauge(50, 100);
            scene.capture(PREFIX + "half");
            gauge(60, 100);
            intake();
            scene.close();
            open();
            gauge(100, 100);
            scene.capture(PREFIX + "full");
            change(machine -> {
                machine.setItem(
                        SLOT_CONTAINER, new ItemStack(ItemInit.LARGE_CONTAINER_UPGRADE.get()));
                load(machine, 170, 1000, 0, 0);
            });
            await(menu -> menu.plantMatter() == 170 && menu.plantCapacity() == 200);
            change(machine ->
                    machine.setItem(
                            SLOT_CONTAINER, new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get())));
            await(menu -> menu.plantMatter() == 170 && menu.plantCapacity() == 150);
            Path over = scene.capture(PREFIX + "over_capacity");
            checkFullBar(Pictures.read(over), corner());
            change(machine -> {
                machine.setItem(SLOT_CONTAINER, ItemStack.EMPTY);
                load(machine, 0, 1000, 0, 0);
            });
            await(menu -> menu.plantMatter() == 0 && menu.plantCapacity() == 100);
        }

        private void gauge(int units, int capacity) {
            change(machine -> load(machine, units, 1000, 0, 0));
            await(menu -> menu.plantMatter() == units && menu.plantCapacity() == capacity);
            context.runOnClient(client ->
                    require(
                            texts(frame(client)).contains(Integer.toString(units)),
                            "Missing plant matter reading " + units));
        }

        private static void upgrade(Minecraft client, int index, String name, int x) {
            var slot = screen(client).getMenu().getSlot(index);
            var corner = PlayerInput.corner(screen(client));
            var frames =
                    GuiProbe.blits(client, frame(client), Constants.modLoc("incubator/" + name));
            require(
                    !slot.hasItem()
                            && slot.x == x
                            && slot.y == 109
                            && frames.size() == 1
                            && frames.getFirst().x0() == corner.x() + x
                            && frames.getFirst().y0() == corner.y() + 109,
                    "Missing empty upgrade frame " + name + " at " + x + ",109");
        }

        private static void checkFullBar(BufferedImage picture, GuiPoint corner) {
            int left = (corner.x() + 28) * SCALE;
            int y = (corner.y() + 123) * SCALE;
            for (int x = 0; x < 63; x++) {
                int pixel = picture.getRGB(left + x * SCALE + 1, y);
                require(
                        !Pictures.differs(pixel, 0xFFA9E245, 5),
                        "The 170/150 bar stops at " + x + " of 63 pixels");
            }
        }

        private void intake() {
            ModConfigSpec.BooleanValue reduced =
                    context.computeOnClient(client ->
                            MachineHoverBoxClientGameTest.configValue("screen", "reduced_motion"));
            boolean before = context.computeOnClient(client -> reduced.get());
            try {
                context.runOnClient(client -> reduced.set(false));
                change(machine ->
                        machine.setItem(SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, 5)));
                await(menu ->
                        menu.plantMatter() == 65
                                && menu.plantCapacity() == 100
                                && menu.intakeItem() == Items.OAK_LEAVES);
                context.waitFor(
                        client -> {
                            var state = frame(client);
                            if (!texts(state).contains("+5 plant matter")) {
                                return false;
                            }
                            var corner = PlayerInput.corner(screen(client));
                            List<Integer> icons = new ArrayList<>();
                            state.forEachItem(item -> {
                                if (item.x() > corner.x() + 7
                                        && item.x() < corner.x() + 24
                                        && item.y() > corner.y() + 95
                                        && item.y() < corner.y() + 110) {
                                    icons.add(item.x());
                                }
                            });
                            return !icons.isEmpty();
                        },
                        20);
                chip("Add an egg", "warn");
                sheet("intake", 633, 132);
            } finally {
                context.runOnClient(client -> reduced.set(before));
            }
        }

        /** Only a missed double-click window can retry. A wrong transfer fails on the first try. */
        void rapidReturn() {
            ItemStack eggs = egg();
            for (int attempt = 1; attempt <= MAX_RETURN_ATTEMPTS; attempt++) {
                if (attempt > 1) {
                    // A fresh screen resets vanilla's last click and returns any carried eggs.
                    clearBed();
                    scene.close();
                    open();
                }
                input.give(Map.of(STORAGE, eggs.copyWithCount(3), SPARE, eggs.copyWithCount(4)));
                int source = input.inventorySlot(STORAGE);
                int spare = input.inventorySlot(SPARE);
                long elapsed = placeAndReturn(source);
                input.sync();
                if (elapsed >= MouseHandler.DOUBLE_CLICK_THRESHOLD_MS) {
                    require(
                            attempt < MAX_RETURN_ATTEMPTS,
                            "Missed the 250 ms window on all attempts, last gap "
                                    + elapsed
                                    + " ms");
                    continue;
                }
                await(menu -> at(menu, MID_PX, MID_PY));
                context.runOnClient(
                        client -> returned(screen(client).getMenu(), source, spare, eggs));
                world.getServer()
                        .runOnServer(server ->
                                returned(input.player().containerMenu, source, spare, eggs));
                break;
            }
            input.parkMouse();
            scene.capture(PREFIX + "rapid_return");
            input.give(Map.of());
        }

        /**
         * Measures from the bed press through the next press on the source slot, in milliseconds.
         */
        private long placeAndReturn(int source) {
            input.pointAtSlot(source);
            context.getInput().holdMouseFor(GLFW_MOUSE_BUTTON_LEFT, 0);
            point(MID_PX, MID_PY);
            long start = Util.getMillis();
            context.getInput().holdMouseFor(GLFW_MOUSE_BUTTON_LEFT, 0);
            input.pointAtSlot(source);
            context.getInput().holdMouse(GLFW_MOUSE_BUTTON_LEFT);
            try {
                return Util.getMillis() - start;
            } finally {
                context.getInput().releaseMouse(GLFW_MOUSE_BUTTON_LEFT);
            }
        }

        private static void returned(
                AbstractContainerMenu menu, int source, int spare, ItemStack egg) {
            require(
                    menu.getCarried().isEmpty()
                            && ItemStack.matches(
                                    menu.getSlot(source).getItem(), egg.copyWithCount(2))
                            && ItemStack.matches(
                                    menu.getSlot(spare).getItem(), egg.copyWithCount(4))
                            && ItemStack.matches(menu.getSlot(0).getItem(), egg),
                    "Rapid return left "
                            + menu.getCarried()
                            + " on cursor, "
                            + menu.getSlot(source).getItem()
                            + " at source and "
                            + menu.getSlot(spare).getItem()
                            + " spare");
        }

        void hoverAndPower() {
            await(menu -> menu.state() == IncubatorState.NO_PLANT_MATTER);
            chip("No plant matter", "warn");
            context.runOnClient(client -> {
                var corner = PlayerInput.corner(screen(client));
                var glow =
                        GuiProbe.blits(
                                client,
                                frame(client),
                                Constants.modLoc("incubator/glow_slot_warn"));
                require(
                        glow.size() == 1
                                && glow.getFirst().x0() == corner.x() + 7 - 14
                                && glow.getFirst().y0() == corner.y() + 110 - 14,
                        "Expected amber glow around the plant matter slot");
            });
            sheet("no_plant_matter", 90, 915);
            ScreenFrames frames = new ScreenFrames(scene, MASTER, client -> screen(client));
            try (Restore _ = frames.freeze()) {
                checkpoint(frames, 14_400, 40, "18:00");
                hoverSheet("hover");
                context.getInput().holdShift();
                try {
                    context.waitTicks(2);
                    hover(40, "18:00", true);
                    hoverSheet("genome");
                } finally {
                    context.getInput().releaseShift();
                }
                checkpoint(frames, 33_000, 91, "02:30");
                hoverSheet("33000");
                checkpoint(frames, 33_600, 93, "02:00");
                hoverSheet("33600");
            }
            input.parkMouse();
            int before = energyHeight();
            context.waitTicks(8);
            int after = energyHeight();
            require(
                    after > 0 && after < before,
                    "Running energy height " + before + " to " + after);
            chip("Incubating", "run");
            scene.capture(PREFIX + "draining");
            change(machine -> load(machine, 100, 0, 33_600, 0));
            await(menu ->
                    menu.state() == IncubatorState.NO_POWER
                            && menu.incubator().clock(0).ticksAtEdge() == 33_600
                            && !menu.incubator().clock(0).running());
            chip("No power", "fault");
            require(energyHeight() == 0, "No power still has a green fill");
            sheet("no_power", 1008, 915);
        }

        /**
         * Let the actual run cross each target on its fourth paid tick, including the sync delay.
         */
        private void checkpoint(ScreenFrames frames, int ticks, int percent, String left) {
            change(machine -> load(machine, 100, 1000, ticks - 4, 0));
            frames.step(4);
            long now = frames.gameTime();
            context.runOnClient(client -> {
                // A frozen frame shows the end of its tick, and the clock then keeps this time.
                ClientTime.set(client.level, now - 1);
                ClientClock.now(client.level, 1);
            });
            change(machine ->
                    require(
                            IncubatorFixtures.progress(machine, 0) == ticks,
                            "Server did not reach " + ticks));
            await(menu ->
                    menu.state() == IncubatorState.INCUBATING
                            && menu.plantMatter() == 100
                            && menu.incubator().clock(0).running()
                            && menu.incubator().clock(0).ticksAtEdge() == ticks - 3);
            input.pointAtSlot(0);
            context.waitTick();
            context.runOnClient(client -> {
                var clock = screen(client).getMenu().incubator().clock(0);
                require(
                        clock.runTimeTicks() == BASE_RUN
                                && clock.ticksAt(ClientClock.ticks(client.level, 0)) == ticks,
                        "Client clock at "
                                + ClientClock.ticks(client.level, 0)
                                + " for "
                                + ticks
                                + ": "
                                + clock);
            });
            chip("Incubating", "run");
            hover(percent, left, false);
        }

        private void hover(int percent, String left, boolean shift) {
            context.runOnClient(client -> {
                List<String> lines =
                        GuiProbe.text(frame(client)).stream()
                                .sorted(Comparator.comparingInt(GuiProbe.DrawnText::y))
                                .map(GuiProbe.DrawnText::value)
                                .filter(line ->
                                        !line.equals("Incubating")
                                                && !line.equals("No power")
                                                && !line.equals("100"))
                                .toList();
                List<String> start =
                        List.of(
                                "Gallimimus",
                                "Incubation progress: " + percent + "%",
                                "Time left: " + left);
                require(
                        lines.size() >= 4 && lines.subList(0, 3).equals(start),
                        "Expected " + start + " first on the egg, got " + lines);
                List<String> own = itemLines(client);
                require(
                        own.containsAll(start) && own.contains(PROMPT) != shift,
                        "The item's own tooltip has " + own + ", not " + start);
                if (shift) {
                    require(
                            !lines.contains(PROMPT)
                                    && lines.stream()
                                            .anyMatch(List.of("Male", "Female", "Random")::contains)
                                    && lines.stream()
                                            .anyMatch(line ->
                                                    line.matches("Incubation failure: [0-9]+%")),
                            "Shift did not replace the DNA prompt with the genome: " + lines);
                } else {
                    require(
                            lines.size() == 4 && lines.get(3).equals(PROMPT),
                            "Wrong DNA prompt or extra lines: " + lines);
                }
            });
        }

        /** Returns the tooltip that the egg on the bed gives to any code that asks the item. */
        private static List<String> itemLines(Minecraft client) {
            ItemStack egg = screen(client).getMenu().getSlot(0).getItem();
            return egg
                    .getTooltipLines(
                            Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
                    .stream()
                    .map(Component::getString)
                    .toList();
        }

        void gestures() {
            input.give(Map.of(STORAGE, egg()));
            input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            cue(SECOND_X, MID_PY, true, "fits");
            cue(MID_PX, MID_PY, false, "taken");
            for (int slot : List.of(SLOT_PLANT_MATTER, SLOT_BULB, SLOT_CONTAINER)) {
                var centre =
                        context.computeOnClient(client -> PlayerInput.slotCentre(client, slot));
                var origin = corner();
                cue(
                        centre.x() - origin.x() - PANE_X,
                        centre.y() - origin.y() - PANE_Y,
                        false,
                        "over_" + slot);
            }
            input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            input.pointAtSlot(0);
            context.waitTick();
            context.getInput().holdMouse(GLFW_MOUSE_BUTTON_LEFT);
            try {
                point(SECOND_X, MID_PY);
                context.waitTicks(2);
                context.runOnClient(client -> sprite(client, frame(client), "cue_check"));
                scene.capture(PREFIX + "drag");
            } finally {
                context.getInput().releaseMouse(GLFW_MOUSE_BUTTON_LEFT);
            }
            input.sync();
            await(menu -> at(menu, SECOND_X, MID_PY) && menu.getCarried().isEmpty());
            input.pointAtSlot(0);
            hover(93, "02:00", false);
            scene.capture(PREFIX + "moved");
            input.clickSlot(0, GLFW_MOUSE_BUTTON_LEFT);
            await(menu ->
                    !menu.getSlot(0).hasItem()
                            && menu.getCarried().is(ItemInit.UNINCUBATED_EGG.get()));
            point(MID_PX, MID_PY);
            scene.capture(PREFIX + "picked_up");
            input.clickSlot(input.inventorySlot(SPARE), GLFW_MOUSE_BUTTON_LEFT);
            input.give(Map.of());
            input.parkMouse();
        }

        private void cue(int px, int py, boolean fits, String name) {
            if (name.equals("nine")) {
                cue(px, py, fits, "Bed full", "warn", name);
            } else {
                cue(px, py, fits, fits ? "Place egg" : "No room here", fits ? "ok" : "warn", name);
            }
        }

        private void cue(int px, int py, boolean fits, String label, String colour, String name) {
            point(px, py);
            context.waitTick();
            chip(label, colour);
            context.runOnClient(client -> {
                var state = frame(client);
                sprite(client, state, fits ? "cue_ok" : "cue_full");
                sprite(client, state, fits ? "cue_check" : "cue_cross");
            });
            scene.capture(PREFIX + name);
        }

        /**
         * An egg that the bed never takes has a red square and its reason, and a click keeps it.
         */
        void refusals() {
            refusal(ItemInit.INCUBATED_EGG.get(), "Already incubated", "already_incubated");
            refusal(ItemInit.CRACKED_ARTIFICIAL_EGG.get(), "Dead egg", "dead_egg");
            // Without a genome.
            refusal(ItemInit.UNINCUBATED_EGG.get(), "Unknown egg", "unknown_egg");
            input.parkMouse();
        }

        private void refusal(Item egg, String label, String name) {
            input.give(Map.of(STORAGE, new ItemStack(egg)));
            input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            cue(MID_PX, MID_PY, false, label, "fault", name);
            context.getInput().pressMouse(GLFW_MOUSE_BUTTON_LEFT);
            input.sync();
            await(menu -> menu.getCarried().is(egg) && !menu.getSlot(0).hasItem());
            input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            input.give(Map.of());
        }

        /** A round egg can get close to the corners. Search outwards from each control centre. */
        private void nearest(int x, int y) {
            GuiPoint spot = nearestSpot(x, y);
            change(machine ->
                    require(
                            machine.moveEgg(input.player(), 0, spot.x(), spot.y()),
                            "Could not move an egg beside " + x + "," + y));
            await(menu -> at(menu, spot.x(), spot.y()));
        }

        private static GuiPoint nearestSpot(int x, int y) {
            List<GuiPoint> candidates = new ArrayList<>();
            for (int px = 8; px <= 149; px++) {
                for (int py = 30; py <= 90; py++) {
                    candidates.add(new GuiPoint(px, py));
                }
            }
            candidates.sort(
                    Comparator.comparingDouble(
                            point -> Math.hypot(point.x() + PANE_X - x, point.y() + PANE_Y - y)));
            EggSpot[] empty = new EggSpot[0];
            return candidates.stream()
                    .filter(point ->
                            ArmClearance.spotFits(
                                    IncubatorRules.nestX(point.x()),
                                    IncubatorRules.nestZ(point.y()),
                                    EggShapes.ROUND,
                                    empty,
                                    0))
                    .findFirst()
                    .orElseThrow();
        }

        void controls() {
            change(machine -> {
                load(machine, 100, 1000, 0, 0);
                put(
                        machine,
                        IncubatorMachine.unincubatedEgg(EntityInit.BRACHIOSAURUS.get()),
                        MID_PX);
            });
            await(menu -> at(menu, MID_PX, MID_PY) && menu.plantMatter() == 100);
            for (int slot : List.of(SLOT_PLANT_MATTER, SLOT_BULB, SLOT_CONTAINER)) {
                var centre =
                        context.computeOnClient(client -> PlayerInput.slotCentre(client, slot));
                var origin = corner();
                nearest(centre.x() - origin.x(), centre.y() - origin.y());
                ItemStack stack =
                        new ItemStack(
                                switch (slot) {
                                    case SLOT_PLANT_MATTER -> Items.OAK_LEAVES;
                                    case SLOT_BULB -> ItemInit.WARM_BULB.get();
                                    case SLOT_CONTAINER -> ItemInit.SMALL_CONTAINER_UPGRADE.get();
                                    default ->
                                            throw new IllegalArgumentException(
                                                    "Unexpected control " + slot);
                                });
                input.give(Map.of(STORAGE, stack));
                input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
                input.clickSlot(slot, GLFW_MOUSE_BUTTON_LEFT);
                await(menu ->
                        ItemStack.matches(menu.getSlot(slot).getItem(), stack)
                                && menu.getCarried().isEmpty()
                                && menu.getSlot(0).isActive());
                scene.capture(PREFIX + "control_" + slot);
                input.clickSlot(slot, GLFW_MOUSE_BUTTON_LEFT);
                await(menu ->
                        ItemStack.matches(menu.getCarried(), stack) && menu.getSlot(0).isActive());
                input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            }
            input.give(Map.of());
            // The chip, gauge and energy strip are readouts. Their clicks must leave the egg alone.
            for (GuiPoint readout :
                    List.of(
                            new GuiPoint(140, 23),
                            new GuiPoint(34, 115),
                            new GuiPoint(59, 123),
                            new GuiPoint(-4, 80))) {
                nearest(readout.x(), readout.y());
                var origin = corner();
                input.pointAtGui(origin.x() + readout.x(), origin.y() + readout.y());
                context.getInput().pressMouse(GLFW_MOUSE_BUTTON_LEFT);
                input.sync();
                await(menu -> menu.getSlot(0).isActive() && menu.getCarried().isEmpty());
            }
            for (BlockPos target : List.of(MASTER, PRINTER, PROCESSOR)) {
                clickTab(target);
            }
        }

        private void clickTab(BlockPos target) {
            int index =
                    context.computeOnClient(client -> {
                        var tabs = screen(client).getMenu().tabs();
                        for (int i = 0; i < tabs.size(); i++) {
                            if (tabs.get(i).master().equals(target) && tabs.get(i).inReach()) {
                                return i;
                            }
                        }
                        throw new IllegalStateException("No tab for " + target);
                    });
            int x = index * TabBarWidget.TAB_SPACING + TabBarWidget.TAB_WIDTH / 2;
            nearest(x, -9);
            var origin = corner();
            input.pointAtGui(origin.x() + x, origin.y() - 9);
            context.getInput().pressMouse(GLFW_MOUSE_BUTTON_LEFT);
            input.sync();
            if (!target.equals(MASTER)) {
                context.waitForScreen(
                        target.equals(PRINTER) ? EggPrinterScreen.class : ProcessorScreen.class);
                scene.close();
                open();
            }
            await(menu -> menu.getSlot(0).isActive() && menu.getCarried().isEmpty());
        }

        /** Use the fixed three-by-three nest so a random lean cannot crowd the ninth egg out. */
        void fullBed() {
            var round = IncubatorBuildAndTurnClientGameTest.Bed.ROUND;
            change(machine -> round.load(machine, MachineDye.NONE, 1000, 0, 0));
            await(menu -> round.matches(menu.incubator()) && menu.getSlot(8).isActive());
            input.give(Map.of(STORAGE, egg()));
            input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            cue(130, MID_PY, false, "nine");
            input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            input.give(Map.of());
            input.parkMouse();
            clearBed();
        }

        private void clearBed() {
            change(IncubatorBlockEntity::clearContent);
            await(menu -> menu.incubator().eggSpot(0) == null && !menu.getSlot(0).hasItem());
        }

        void results() {
            change(machine -> {
                put(machine, egg(), MID_PX);
                load(machine, 100, 1000, BASE_RUN - 10, 0);
                machine.queueRolls(new float[] {1});
            });
            await(menu ->
                    menu.state() == IncubatorState.DONE
                            && at(menu, MID_PX, MID_PY)
                            && menu.getSlot(0).getItem().is(ItemInit.INCUBATED_EGG.get()));
            message("Egg ready", "ok");
            chip("Egg ready", "ok");
            scene.capture(PREFIX + "ready");
            steady("Ready egg");
            clearBed();
            scene.close();
            open();
            change(machine -> {
                put(machine, egg(), MID_PX);
                load(machine, 0, 1000, 0, 5999);
            });
            cracked(IncubatorState.EGG_DIED);
            chip("Egg died", "fault");
            scene.capture(PREFIX + "died");
            clearBed();
            scene.close();
            open();
            // The second egg still needs power when the first dies.
            change(machine -> {
                put(machine, egg(), MID_PX);
                put(machine, egg(), SECOND_X);
                load(machine, 100, 0, 0, 5999);
            });
            cracked(IncubatorState.NO_POWER);
            chip("No power", "fault");
            sheet("died_no_power", 1008, 915);
            clearBed();
        }

        private void cracked(IncubatorState state) {
            await(menu ->
                    menu.state() == state
                            && at(menu, MID_PX, MID_PY)
                            && menu.getSlot(0).getItem().is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
            message("Egg died", "fault");
        }

        private void message(String label, String colour) {
            context.waitFor(
                    client -> {
                        int top = PlayerInput.corner(screen(client)).y();
                        var state = frame(client);
                        return GuiProbe.hasSprite(
                                        client,
                                        state,
                                        Constants.modLoc("incubator/message_bar_" + colour))
                                && GuiProbe.text(state).stream()
                                        .anyMatch(line ->
                                                line.y() > top + 70
                                                        && line.y() < top + 110
                                                        && line.value().equals(label));
                    },
                    60);
            context.waitTicks(5);
        }

        void wideFont() throws IOException {
            List<String> packs =
                    context.computeOnClient(client ->
                            List.copyOf(client.getResourcePackRepository().getSelectedIds()));
            Path pack = context.computeOnClient(MachineWideFontClientGameTest::writePack);
            try (Restore _ = scene.window(NARROW)) {
                MachineWideFontClientGameTest.reload(context, packs, "file/" + pack.getFileName());
                change(machine -> {
                    put(machine, egg(), MID_PX);
                    load(machine, 0, 1000, 0, 0);
                });
                open();
                await(menu ->
                        menu.state() == IncubatorState.NO_PLANT_MATTER && at(menu, MID_PX, MID_PY));
                context.runOnClient(Bed::checkFits);
                Path wide = scene.capture(PREFIX + "wide");
                var origin = corner();
                var approved = PictureSheet.mockUp(wide, APPROVED);
                PictureSheet.beside(
                        wide,
                        PREFIX + "sheet_wide",
                        panel(approved, 90, 915, 0),
                        Pictures.read(wide)
                                .getSubimage(
                                        (origin.x() - 8) * 4,
                                        (origin.y() - 20) * 4,
                                        184 * 4,
                                        242 * 4));
                scene.close();
            } finally {
                MachineWideFontClientGameTest.reload(context, packs, "");
                Files.deleteIfExists(pack);
            }
        }

        private static void checkFits(Minecraft client) {
            var screen = screen(client);
            var corner = PlayerInput.corner(screen);
            require(screen.width == 320, "Wide font needs a 320 pixel GUI");
            boolean chip = false;
            boolean units = false;
            for (var line : GuiProbe.text(frame(client))) {
                int right = line.x() + client.font.width(line.value());
                require(line.x() >= 0 && right <= 320, "Text left the narrow window: " + line);
                if (line.value().equals("0")) {
                    units = true;
                    require(
                            line.x() == corner.x() + 30 && right <= corner.x() + 91,
                            "Gauge overflow " + line);
                } else {
                    String label = line.value();
                    boolean cut = label.endsWith("…");
                    require(
                            (cut
                                            ? "No plant matter"
                                                    .startsWith(
                                                            label.substring(0, label.length() - 1))
                                            : label.equals("No plant matter"))
                                    && line.x() >= corner.x() + 15
                                    && right <= corner.x() + 160,
                            "Unexpected or clipped wide label " + line);
                    chip = true;
                }
            }
            require(chip && units, "Missing wide chip or plant matter count");
        }

        private void put(IncubatorBlockEntity machine, ItemStack egg, int px) {
            var player = input.player();
            require(
                    player.containerMenu.getCarried().isEmpty(),
                    "Unexpected carried stack before setup");
            player.containerMenu.setCarried(egg);
            require(machine.placeEgg(player, px, MID_PY), "No egg placed at " + px + "," + MID_PY);
        }
    }

    private static ItemStack egg() {
        return IncubatorMachine.unincubatedEgg(EntityInit.GALLIMIMUS.get());
    }

    /** Sets only the starting readings. The machine ticks, sends its clock and finishes the run. */
    private static void load(
            IncubatorBlockEntity machine, int units, int energy, int progress, int stall) {
        var registries = machine.getLevel().registryAccess();
        var save = machine.saveWithFullMetadata(registries);
        save.putInt("energy", energy);
        save.putBoolean("working", false);
        save.putBoolean("powered", energy > 0);
        save.putBoolean("no_power", energy == 0 && stall > 0);
        save.putInt("unfed_ticks", 0);
        var added = save.getCompoundOrEmpty(Constants.MODID);
        added.putInt("plant_matter", units);
        added.putInt("drain_milli", 0);
        if (stall > 0) {
            added.getListOrEmpty("eggs").getCompoundOrEmpty(0).putInt("stall", stall);
        }
        int[] ticks = save.getIntArray("task_progress").orElseThrow().clone();
        ticks[0] = progress;
        save.putIntArray("task_progress", ticks);
        machine.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
    }

    private static boolean at(IncubatorMenu menu, int px, int py) {
        var slot = menu.getSlot(0);
        return slot.isActive()
                && slot.x + 8 == PANE_X + px
                && slot.y + 8 == PANE_Y + py
                && menu.incubator().eggSpot(0) != null;
    }

    private static IncubatorScreen screen(Minecraft client) {
        require(
                client.gui.screen() instanceof IncubatorScreen,
                "Expected the Incubator, found " + client.gui.screen());
        return (IncubatorScreen) client.gui.screen();
    }

    private static GuiRenderState frame(Minecraft client) {
        var window = client.getWindow();
        return GuiProbe.screen(
                client,
                screen(client),
                (int) client.mouseHandler.getScaledXPos(window),
                (int) client.mouseHandler.getScaledYPos(window));
    }

    private static List<String> texts(GuiRenderState frame) {
        return GuiProbe.text(frame).stream().map(GuiProbe.DrawnText::value).toList();
    }

    private static void sprite(Minecraft client, GuiRenderState frame, String name) {
        require(
                GuiProbe.hasSprite(client, frame, Constants.modLoc("incubator/" + name)),
                "Missing Incubator sprite " + name);
    }

    /**
     * Returns the vertical spans {y0, y1} of the green fill. The fill sprite tiles, so it is drawn
     * as a {@link TiledBlitRenderState}, not a plain blit; both kinds count.
     */
    private static List<int[]> fillSpans(Minecraft client, GuiRenderState state) {
        var atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        var sprite = atlas.getSprite(MachineSprites.STATUS_BAR_FILL);
        List<int[]> spans = new ArrayList<>();
        for (var blit : GuiProbe.blits(client, state, MachineSprites.STATUS_BAR_FILL)) {
            spans.add(new int[] {blit.y0(), blit.y1()});
        }
        state.forEachElement(
                element -> {
                    if (element instanceof TiledBlitRenderState tile
                            && tile.textureSetup().texure0() == atlas.getTextureView()
                            && tile.u0() >= sprite.getU0()
                            && tile.u1() <= sprite.getU1()
                            && tile.v0() >= sprite.getV0()
                            && tile.v1() <= sprite.getV1()) {
                        spans.add(new int[] {tile.y0(), tile.y1()});
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        return spans;
    }
}
