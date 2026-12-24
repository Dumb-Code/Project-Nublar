package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.BASE_TICKS;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.LAST_STALL;
import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.frame;
import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.screen;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * F1.8 checklist line C9: the Incubator screen at GUI scale 1, 2 and 3 in one window, and at scale
 * 2 in the smallest window that still gives a GUI of 320 x 240 pixels.
 *
 * <p>What a correct picture shows. {@code <size>} is {@code scale1}, {@code scale2}, {@code scale3}
 * or {@code scale2_small}:
 *
 * <ul>
 *   <li>{@code f18_c9_rest_<size>}: nine eggs on green leaves, the chip "Incubating", 64 leaves in
 *       the plant slot, the number 200 over a full bar, a bulb and a container in their slots, and
 *       the player's inventory. No text is cut and nothing lies over something else.
 *   <li>{@code f18_c9_hover_<size>}: the same with the hover text of one egg: its species, 40 %,
 *       the time left and the line about the DNA. The whole text is in the window.
 *   <li>{@code f18_c9_message_<size>}: the amber chip "No plant matter", the longest chip text, and
 *       the message bar "Egg died" with a red strip over the slots. One of three eggs is cracked.
 *   <li>{@code f18_c9_sheet_rest}, {@code f18_c9_sheet_hover}, {@code f18_c9_sheet_message}: the
 *       panels of the four sizes, enlarged to one size, in the order of the list above. They look
 *       the same but for the state of the clock.
 * </ul>
 *
 * <p>The scene goes on after a fault, saves each picture and fails once at the end with all of
 * them.
 */
public final class IncubatorGuiScalesClientGameTest implements FabricClientGameTest {
    private static final List<Size> SIZES =
            List.of(
                    new Size("scale1", new WindowSize(1290, 1080, 1)),
                    new Size("scale2", new WindowSize(1290, 1080, 2)),
                    new Size("scale3", new WindowSize(1290, 1080, 3)),
                    new Size("scale2_small", new WindowSize(640, 480, 2)));

    /** The least common multiple of the three scales. */
    private static final int SHEET_SCALE = 6;

    private static final int PERCENT = 40;
    private static final int UNITS = 200;
    private static final int LEAVES = 64;

    /** The nine eggs, the leaves, the bulb and the container. */
    private static final int MACHINE_ITEMS = EGG_PLACES + 3;

    /** An egg at the left of the bed, so its hover text ends near the panel. */
    private static final int HOVERED = 1;

    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 222;
    private static final int STRIP_WIDTH = 8;
    private static final int HOVER_ROOM = 40;
    private static final int SLOT = 16;

    // The place of vanilla's stack count from the slot's corner, with its shadow.
    private static final int COUNT_RIGHT = 17;
    private static final int COUNT_TOP = 9;
    private static final int COUNT_BOTTOM = 18;

    private static final String LONGEST_CHIP = "No plant matter";
    private static final String MESSAGE = "Egg died";

    // The room of each text in the panel's own GUI pixels, with one pixel for the shadow.
    private static final Box CHIP = new Box(15, 18, 161, 31);
    private static final Box NUMBER = new Box(30, 110, 92, 121);
    private static final Box MESSAGE_BAR = new Box(9, 79, 168, 101);

    /** The text line of a message that has stopped, from the panel's top. */
    private static final int MESSAGE_LINE = 89;

    private static final int STATE_LIMIT_TICKS = 200;
    private static final int MESSAGE_TIMEOUT_TICKS = 60;
    private static final int MESSAGE_ATTEMPTS = 3;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Findings findings = new Findings("C9");
            Player player = new Player(context, world, findings);
            player.place();
            List<Shot> rest = new ArrayList<>();
            List<Shot> hover = new ArrayList<>();
            List<Shot> message = new ArrayList<>();
            for (Size size : SIZES) {
                findings.collect(
                        size.name(), () -> player.atSize(size, List.of(rest, hover, message)));
            }
            sheet("rest", rest);
            sheet("hover", hover);
            sheet("message", message);
            findings.report();
        }
    }

    private static void sheet(String state, List<Shot> shots) {
        if (shots.isEmpty()) {
            // Each missing picture is a finding of its own.
            return;
        }
        PictureSheet.beside(
                shots.getFirst().picture(),
                "f18_c9_sheet_" + state,
                shots.stream().map(Shot::panel).toArray(BufferedImage[]::new));
    }

    /** The frame with the energy strip at its left lies in the window at the wanted scale. */
    private static void checkPanel(Minecraft client, Size size, Findings findings) {
        var window = client.getWindow();
        GuiPoint corner = PlayerInput.corner(screen(client));
        String found =
                size.name()
                        + ": the panel is at "
                        + corner
                        + " in a GUI of "
                        + window.getGuiScaledWidth()
                        + " x "
                        + window.getGuiScaledHeight()
                        + " at scale "
                        + window.getGuiScale();
        Constants.LOG.info("[F18] C9 {}", found);
        findings.check(
                window.getGuiScale() == size.window().scale()
                        && corner.x() >= STRIP_WIDTH
                        && corner.y() >= 0
                        && corner.x() + PANEL_WIDTH <= window.getGuiScaledWidth()
                        && corner.y() + PANEL_HEIGHT <= window.getGuiScaledHeight(),
                found);
    }

    /**
     * Returns each text of a frame with the place where the player sees it, in GUI pixels. The
     * bounds of a text have the right corner, also for a slot's text, whose pose starts at the
     * panel. But they end with the 8 pixel cell of the last letter, which is wider than the letter.
     */
    private static List<Word> words(Minecraft client, GuiRenderState state) {
        List<ScreenRectangle> places = new ArrayList<>();
        state.forEachText(text -> places.add(text.bounds()));
        List<DrawnText> texts = GuiProbe.text(state);
        List<Word> words = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            ScreenRectangle place = places.get(i);
            if (place != null) {
                String value = texts.get(i).value();
                // The width has one pixel after the last letter, in which its shadow lies.
                int right = place.left() + client.font.width(value);
                words.add(
                        new Word(value, new Box(place.left(), place.top(), right, place.bottom())));
            }
        }
        return List.copyOf(words);
    }

    /** Checks each word whole, in its own field and off every other word. */
    private static void checkFields(
            Minecraft client, String name, List<Word> words, Findings findings) {
        GuiPoint corner = PlayerInput.corner(screen(client));
        for (Word word : words) {
            checkWhole(client, name, word, findings);
            Box place = word.place().move(-corner.x(), -corner.y());
            findings.check(
                    CHIP.holds(place)
                            || NUMBER.holds(place)
                            || MESSAGE_BAR.holds(place)
                            || isSlotCount(client, word.value(), place),
                    name + ": " + word + " is at " + place + " of the panel, in no field");
        }
        for (int i = 0; i < words.size(); i++) {
            for (int j = i + 1; j < words.size(); j++) {
                findings.check(
                        !words.get(i).place().meets(words.get(j).place()),
                        name + ": " + words.get(i) + " touches " + words.get(j));
            }
        }
    }

    private static void checkWhole(Minecraft client, String name, Word word, Findings findings) {
        var window = client.getWindow();
        Box gui = new Box(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight());
        findings.check(
                !word.value().endsWith("…") && gui.holds(word.place()),
                name + ": " + word + " is cut or leaves the window " + gui);
    }

    /**
     * Returns whether a text is the count of a stack at the place of its slot. Vanilla draws it at
     * the slot's lower right corner, one pixel over the right edge and two over the lower one with
     * the shadow.
     */
    private static boolean isSlotCount(Minecraft client, String value, Box place) {
        for (Slot slot : screen(client).getMenu().slots) {
            int count = slot.getItem().getCount();
            if (slot.isActive()
                    && count > 1
                    && value.equals(Integer.toString(count))
                    && place.right() == slot.x + COUNT_RIGHT
                    && place.top() == slot.y + COUNT_TOP
                    && place.bottom() <= slot.y + COUNT_BOTTOM) {
                return true;
            }
        }
        return false;
    }

    private static void checkSlots(Minecraft client, String name, Findings findings) {
        List<Slot> slots = screen(client).getMenu().slots.stream().filter(Slot::isActive).toList();
        for (int i = 0; i < slots.size(); i++) {
            Slot one = slots.get(i);
            for (int j = i + 1; j < slots.size(); j++) {
                Slot other = slots.get(j);
                findings.check(
                        Math.abs(one.x - other.x) >= SLOT || Math.abs(one.y - other.y) >= SLOT,
                        name + ": slot " + one.index + " lies over slot " + other.index);
            }
        }
    }

    private static boolean says(List<Word> words, String value) {
        return words.stream().anyMatch(word -> word.value().equals(value));
    }

    private record Size(String name, WindowSize window) {}

    /** A saved picture and its panel at the scale of the sheets. */
    private record Shot(Path picture, BufferedImage panel) {}

    private record Word(String value, Box place) {}

    /** A box in GUI pixels: left and top inside, right and bottom just outside. */
    private record Box(int left, int top, int right, int bottom) {
        Box move(int x, int y) {
            return new Box(left + x, top + y, right + x, bottom + y);
        }

        boolean holds(Box other) {
            return other.left >= left
                    && other.top >= top
                    && other.right <= right
                    && other.bottom <= bottom;
        }

        boolean meets(Box other) {
            return left < other.right
                    && other.left < right
                    && top < other.bottom
                    && other.top < bottom;
        }
    }

    /** The player at the open Incubator. GameTest thread only. */
    private static final class Player {
        private final ClientGameTestContext context;
        private final TestSingleplayerContext world;
        private final PlayerInput input;
        private final ProcessorScene scene;
        private final Findings findings;

        Player(ClientGameTestContext context, TestSingleplayerContext world, Findings findings) {
            this.context = context;
            this.world = world;
            input = new PlayerInput(context, world);
            scene = new ProcessorScene(context, world);
            this.findings = findings;
        }

        /** Photographs the resting screen, the hover text and the message in one window. */
        void atSize(Size size, List<List<Shot>> shots) {
            try (Restore _ = scene.window(size.window())) {
                IncubatorBench.open(input, MASTER);
                context.runOnClient(client -> checkPanel(client, size, findings));
                findings.collect("rest " + size.name(), () -> shots.get(0).add(rest(size)));
                findings.collect("hover " + size.name(), () -> shots.get(1).add(hover(size)));
                findings.collect("message " + size.name(), () -> shots.get(2).add(message(size)));
            } finally {
                if (context.computeOnClient(client -> client.gui.screen() != null)) {
                    input.closeScreen();
                }
            }
        }

        void place() {
            input.command("gamerule minecraft:spawn_mobs false");
            input.command("gamerule minecraft:advance_time false");
            input.gameMode(GameType.SURVIVAL);
            scene.scene.place(MASTER.below(), BlockInit.CREATIVE_GENERATOR.get());
            world.getServer()
                    .runOnServer(server ->
                            ProcessorScene.charge(
                                    IncubatorFixtures.place(server.overworld(), MASTER)));
            Fixture.waitForMachine(context, MASTER, IncubatorFixtures.block());
        }

        private void change(Consumer<IncubatorBlockEntity> change) {
            world.getServer()
                    .runOnServer(
                            server -> change.accept(IncubatorBench.at(server.overworld(), MASTER)));
        }

        /** Waits for a state. Without it the pictures still show what there is. */
        private void await(String name, Predicate<IncubatorMenu> ready) {
            boolean stands = false;
            for (int tick = 0; !stands && tick < STATE_LIMIT_TICKS; tick++) {
                context.waitTick();
                stands = context.computeOnClient(client -> ready.test(screen(client).getMenu()));
            }
            findings.check(stands, name + ": the screen did not get to its state");
            context.waitTick();
        }

        /** Nine eggs at 40 % with every slot of the machine in use and a full gauge. */
        Shot rest(Size size) {
            change(machine -> {
                Bed.ROUND.load(
                        machine,
                        MachineDye.NONE,
                        EggPrinterScene.FULL_ENERGY_FE,
                        BASE_TICKS * PERCENT / 100,
                        0);
                machine.setItem(SLOT_BULB, new ItemStack(ItemInit.WARM_BULB.get()));
                machine.setItem(
                        SLOT_CONTAINER, new ItemStack(ItemInit.LARGE_CONTAINER_UPGRADE.get()));
                setUnits(machine, UNITS);
                machine.setItem(SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, LEAVES));
            });
            String name = "f18_c9_rest_" + size.name();
            await(
                    name,
                    menu ->
                            menu.state() == IncubatorState.INCUBATING
                                    && menu.plantMatter() == UNITS
                                    && menu.plantCapacity() == UNITS
                                    && Bed.ROUND.matches(menu.incubator())
                                    && menu.getSlot(EGG_PLACES - 1).isActive()
                                    && menu.getSlot(SLOT_PLANT_MATTER).getItem().getCount()
                                            == LEAVES
                                    && menu.getSlot(SLOT_BULB).hasItem()
                                    && menu.getSlot(SLOT_CONTAINER).hasItem());
            context.runOnClient(client -> {
                GuiRenderState state = frame(client);
                List<Word> words = words(client, state);
                findings.check(
                        says(words, "Incubating")
                                && says(words, Integer.toString(UNITS))
                                && says(words, Integer.toString(LEAVES)),
                        name + " lacks a text: " + words);
                checkFields(client, name, words, findings);
                checkSlots(client, name, findings);
                List<Integer> items = new ArrayList<>();
                state.forEachItem(item -> items.add(item.x()));
                findings.check(
                        items.size() == MACHINE_ITEMS,
                        name + " draws " + items.size() + " items, not " + MACHINE_ITEMS);
            });
            return shoot(name, size, 0);
        }

        private static void setUnits(IncubatorBlockEntity machine, int units) {
            IncubatorBench.edit(
                    machine,
                    save -> save.getCompoundOrEmpty(Constants.MODID).putInt("plant_matter", units));
        }

        Shot hover(Size size) {
            List<Word> before = context.computeOnClient(client -> words(client, frame(client)));
            input.pointAtSlot(HOVERED);
            context.waitTicks(2);
            String name = "f18_c9_hover_" + size.name();
            context.runOnClient(client -> {
                List<Word> text = new ArrayList<>(words(client, frame(client)));
                text.removeAll(before);
                findings.check(
                        says(text, "Incubation progress: " + PERCENT + "%")
                                && text.stream()
                                        .anyMatch(word -> word.value().startsWith("Time left: ")),
                        name + " lacks the hover text of the egg: " + text);
                text.forEach(word -> checkWhole(client, name, word, findings));
            });
            Shot shot = shoot(name, size, HOVER_ROOM);
            input.parkMouse();
            context.waitTick();
            return shot;
        }

        /**
         * One of three eggs dies with no plant matter in the machine. The message goes by real
         * time, so a slow frame can miss it; only then the egg dies once more.
         */
        Shot message(Size size) {
            String name = "f18_c9_message_" + size.name();
            for (int attempt = 1; attempt <= MESSAGE_ATTEMPTS; attempt++) {
                change(machine -> {
                    machine.setItem(SLOT_PLANT_MATTER, ItemStack.EMPTY);
                    Bed.THREE.load(machine, MachineDye.NONE, EggPrinterScene.FULL_ENERGY_FE, 0, 0);
                });
                // The screen gives a message only for an egg that it has seen alive.
                await(name, menu -> Bed.THREE.matches(menu.incubator()));
                change(machine ->
                        IncubatorBench.edit(
                                machine,
                                save -> {
                                    var added = save.getCompoundOrEmpty(Constants.MODID);
                                    added.putInt("plant_matter", 0);
                                    added.getListOrEmpty("eggs")
                                            .getCompoundOrEmpty(0)
                                            .putInt("stall", LAST_STALL);
                                }));
                if (awaitMessage()) {
                    context.runOnClient(client -> checkMessage(client, name));
                    return shoot(name, size, 0);
                }
                Constants.LOG.info("[F18] C9 {}: attempt {} missed the message", name, attempt);
            }
            findings.check(
                    false,
                    name
                            + ": no message came to rest, the last frame has "
                            + context.computeOnClient(client -> words(client, frame(client))));
            return shoot(name, size, 0);
        }

        private void checkMessage(Minecraft client, String name) {
            List<Word> words = words(client, frame(client));
            findings.check(
                    says(words, LONGEST_CHIP) && says(words, MESSAGE) && says(words, "0"),
                    name + " lacks the chip, the message or the number: " + words);
            checkFields(client, name, words, findings);
            checkSlots(client, name, findings);
        }

        /** Waits until the message has stopped in its place, and returns false when it did not. */
        private boolean awaitMessage() {
            for (int tick = 0; tick < MESSAGE_TIMEOUT_TICKS; tick++) {
                boolean stands =
                        context.computeOnClient(client -> {
                            int top = PlayerInput.corner(screen(client)).y();
                            var menu = screen(client).getMenu();
                            return menu.incubator().eggKind(0) == EggKind.DEAD
                                    && menu.state() == IncubatorState.NO_PLANT_MATTER
                                    && words(client, frame(client)).stream()
                                            .anyMatch(word ->
                                                    word.value().equals(MESSAGE)
                                                            && word.place().top()
                                                                    <= top + MESSAGE_LINE);
                        });
                if (stands) {
                    return true;
                }
                context.waitTick();
            }
            return false;
        }

        private Shot shoot(String name, Size size, int extraRight) {
            Path picture = scene.capture(name);
            BufferedImage image = Pictures.read(picture);
            int scale = size.window().scale();
            var panel =
                    IncubatorBench.onPicture(
                            IncubatorBench.corner(input),
                            -STRIP_WIDTH,
                            0,
                            STRIP_WIDTH + PANEL_WIDTH + extraRight,
                            PANEL_HEIGHT,
                            scale);
            // A panel that leaves the window is a finding of its own.
            var box =
                    new PixelBox(
                            Math.max(0, panel.left()),
                            Math.max(0, panel.top()),
                            Math.min(image.getWidth(), panel.right()),
                            Math.min(image.getHeight(), panel.bottom()));
            return new Shot(
                    picture,
                    IncubatorBench.enlarge(IncubatorBench.crop(image, box), SHEET_SCALE / scale));
        }
    }
}
