package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;
import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.frame;
import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.screen;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * F1.8 checklist lines A1, A2 and A3: the bed of the open Incubator screen fills leaf by leaf, each
 * Incubator has its own leaf pattern, and an Incubator keeps its pattern.
 *
 * <p>What a correct picture shows:
 *
 * <ul>
 *   <li>{@code f18_a1_start}: 64 leaves in the slot at the bottom left, the number 0, an empty bar
 *       and a bare bed.
 *   <li>{@code f18_a1_tick20}: 44 leaves in the slot, the number 20, the bar at a fifth and brown
 *       twigs on about a third of the bed. The message "+64 plant matter" can still be there.
 *   <li>{@code f18_a1_tick40}: 24 leaves, the number 40, the bar at two fifths, twigs on the whole
 *       bed and the first few green leaves.
 *   <li>{@code f18_a1_end}: an empty slot, the number 64, the bar at about two thirds and green
 *       leaves on about a third of the bed.
 *   <li>{@code f18_a1_sheet}: the panels of these four, left to right.
 *   <li>{@code f18_a1_reference_0}, {@code _20}, {@code _40}, {@code _64}, {@code _100}: the same
 *       Incubator with that much plant matter from its save and an empty slot; at 100 about half of
 *       the bed is green.
 *   <li>{@code f18_a2_first}, {@code f18_a2_second}: two Incubators, each with the number 50 and a
 *       bar at a half, and with other leaf patterns.
 *   <li>{@code f18_a2_sheet}: the two beds side by side; their leaves lie at other places.
 *   <li>{@code f18_a3_reopened}, {@code f18_a3_after_other}, {@code f18_a3_after_reload}: each the
 *       same bed as {@code f18_a2_first}.
 *   <li>{@code f18_a3_second_reopened}, {@code f18_a3_second_after_reload}: each the same bed as
 *       {@code f18_a2_second}.
 *   <li>{@code f18_a3_sheet}: the bed of the first Incubator four times, all equal.
 * </ul>
 */
public final class IncubatorPlantBedClientGameTest implements FabricClientGameTest {
    private static final int SCALE = 3;
    private static final WindowSize WINDOW = new WindowSize(1290, 1080, SCALE);
    private static final BlockPos FIRST = MASTER;
    private static final BlockPos SECOND = MASTER.east(6);

    private static final int LEAVES = 64;
    private static final int LIMIT = 100;
    private static final int HALF = 50;
    private static final int STORAGE = 9;
    private static final Map<Integer, String> MOMENTS =
            Map.of(20, "tick20", 40, "tick40", 64, "end");
    private static final int LIVE_LIMIT_TICKS = 120;
    private static final int TICKS_PER_SECOND = 20;

    // The panel's number and bar, in its own GUI pixels.
    private static final int NUMBER_X = 30;
    private static final int NUMBER_Y = 111;
    private static final int BAR_X = 28;
    private static final int BAR_Y = 123;
    private static final int BAR_WIDTH = 63;
    private static final int BAR_COLOUR = 0xA9E245;
    private static final int WHITE = 0xFFFFFF;
    private static final int COLOUR_SLACK = 5;

    // The place of vanilla's stack count in a slot.
    private static final int COUNT_RIGHT = 17;
    private static final int COUNT_Y = 9;

    // The part of the pane with only leaves: under the chip, over the message and the controls.
    private static final int CLEAR_LEFT = 8;
    private static final int CLEAR_TOP = 24;
    private static final int CLEAR_RIGHT = 150;
    private static final int CLEAR_BOTTOM = 66;

    /** The unit test of the formula asks for more than half at 65 of 100 in the whole pane. */
    private static final double LEAST_DIFFERENT_SHARE = 0.2;

    /**
     * The shares of the clear part of the first Incubator's bed, by the original mod's own shader
     * ({@code shaders/core/incubator_bed.fsh}), worked out outside the mod's code. A new place of
     * the Incubator or a new clear part needs new numbers.
     */
    private static final List<Cover> COVERS =
            List.of(
                    new Cover(20, 32.8, 0),
                    new Cover(40, 99.8, 5.3),
                    new Cover(LEAVES, 100, 36.1),
                    new Cover(LIMIT, 100, 52));

    private static final double COVER_SLACK_POINTS = 3;

    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 222;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        TestWorldSave save;
        List<Look> firstLooks = new ArrayList<>();
        Look second;
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Beds beds = new Beds(context, world);
            beds.place();
            try (Restore _ = beds.scene.window(WINDOW)) {
                beds.fillStepByStep();
                beds.fillLive();
                firstLooks.add(beds.look(FIRST, "f18_a2_first"));
                second = beds.look(SECOND, "f18_a2_second");
                compareTwo(firstLooks.getFirst(), second);
                firstLooks.add(beds.look(FIRST, "f18_a3_after_other"));
                firstLooks.add(beds.look(FIRST, "f18_a3_reopened"));
                requireSame(second, beds.look(SECOND, "f18_a3_second_reopened"));
            }
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            world.getConnection().waitForChunksRender();
            Beds beds = new Beds(context, world);
            beds.await();
            try (Restore _ = beds.scene.window(WINDOW)) {
                firstLooks.add(beds.look(FIRST, "f18_a3_after_reload"));
                requireSame(second, beds.look(SECOND, "f18_a3_second_after_reload"));
            }
        }
        IncubatorBench.grid(
                firstLooks.getFirst().picture(),
                "f18_a3_sheet",
                2,
                firstLooks.stream().map(Look::pane).toList());
        firstLooks.forEach(look -> requireSame(firstLooks.getFirst(), look));
    }

    private static void compareTwo(Look first, Look second) {
        PictureSheet.beside(first.picture(), "f18_a2_sheet", first.pane(), second.pane());
        int different = differences(first.clear(), second.clear());
        double share = (double) different / first.clear().length;
        Constants.LOG.info(
                "[F18] A2 {} of {} bed pixels differ between two Incubators at {} of {}: {} %",
                different, first.clear().length, HALF, LIMIT, percent(share));
        require(
                share >= LEAST_DIFFERENT_SHARE,
                "The beds of two Incubators differ in only " + percent(share) + " % of the pixels");
    }

    private static void requireSame(Look before, Look after) {
        int different = differences(before.wide(), after.wide());
        Constants.LOG.info(
                "[F18] A3 {} against {}: {} of {} pane pixels differ",
                after.picture().getFileName(),
                before.picture().getFileName(),
                different,
                before.wide().length);
        require(
                different == 0,
                after.picture() + " differs from " + before.picture() + " in " + different);
    }

    private static int differences(int[] one, int[] other) {
        int different = 0;
        for (int i = 0; i < one.length; i++) {
            if (one[i] != other[i]) {
                different++;
            }
        }
        return different;
    }

    private static String percent(double share) {
        return String.format(Locale.ROOT, "%.1f", share * 100);
    }

    /** Reads one window pixel for each GUI pixel of a part of the bed pane. */
    private static int[] pane(
            BufferedImage image, GuiPoint corner, int left, int top, int right, int bottom) {
        int[] pixels = new int[(right - left) * (bottom - top)];
        int next = 0;
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                pixels[next++] =
                        image.getRGB(
                                        (corner.x() + PANE_X + x) * SCALE + 1,
                                        (corner.y() + PANE_Y + y) * SCALE + 1)
                                & 0xFFFFFF;
            }
        }
        return pixels;
    }

    /**
     * The bed of one closed and reopened Incubator.
     *
     * @param picture the whole picture
     * @param pane the bed cut from it, in window pixels
     * @param clear the part of the bed with only leaves
     * @param wide the bed under the chip, with the number, the bar and the slots
     */
    private record Look(Path picture, BufferedImage pane, int[] clear, int[] wide) {}

    /**
     * What covers the bed at one fill.
     *
     * @param plants the percent of the pixels with a twig or a leaf
     * @param green the percent of the pixels with a leaf
     */
    private record Cover(int units, double plants, double green) {}

    /**
     * One server tick of the live fill.
     *
     * @param gameTime the server's game time
     * @param units the plant matter in the gauge
     * @param inSlot the leaves in the slot
     */
    private record Reading(long gameTime, int units, int inSlot) {}

    /** Two Incubators and the player who opens them. GameTest thread only. */
    private static final class Beds {
        private final ClientGameTestContext context;
        private final TestSingleplayerContext world;
        private final PlayerInput input;
        private final ProcessorScene scene;

        Beds(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            input = new PlayerInput(context, world);
            scene = new ProcessorScene(context, world);
        }

        void place() {
            input.command("gamerule minecraft:spawn_mobs false");
            input.command("gamerule minecraft:advance_time false");
            input.gameMode(GameType.SURVIVAL);
            for (BlockPos master : List.of(FIRST, SECOND)) {
                world.getServer()
                        .runOnServer(server ->
                                IncubatorScreenClientGameTest.load(
                                        IncubatorFixtures.place(server.overworld(), master),
                                        HALF,
                                        EggPrinterScene.FULL_ENERGY_FE,
                                        0,
                                        0));
            }
            await();
        }

        void await() {
            for (BlockPos master : List.of(FIRST, SECOND)) {
                Fixture.waitForMachine(context, master, IncubatorFixtures.block());
            }
        }

        /** Opens an Incubator with the mouse, reads its bed and closes it with Escape. */
        Look look(BlockPos master, String name) {
            IncubatorBench.open(input, master);
            awaitUnits(HALF);
            context.runOnClient(client -> requireNumber(client, HALF));
            Path picture = scene.capture(name);
            BufferedImage image = Pictures.read(picture);
            GuiPoint corner = IncubatorBench.corner(input);
            requireBar(image, corner, HALF, name);
            input.closeScreen();
            var box =
                    IncubatorBench.onPicture(
                            corner,
                            PANE_X,
                            PANE_Y,
                            IncubatorRules.PANE_WIDTH,
                            IncubatorRules.PANE_HEIGHT,
                            SCALE);
            return new Look(
                    picture,
                    IncubatorBench.crop(image, box),
                    clear(image, corner),
                    pane(
                            image,
                            corner,
                            0,
                            CLEAR_TOP,
                            IncubatorRules.PANE_WIDTH,
                            IncubatorRules.PANE_HEIGHT));
        }

        private static int[] clear(BufferedImage image, GuiPoint corner) {
            return pane(image, corner, CLEAR_LEFT, CLEAR_TOP, CLEAR_RIGHT, CLEAR_BOTTOM);
        }

        private void load(int units) {
            world.getServer()
                    .runOnServer(server ->
                            IncubatorScreenClientGameTest.load(
                                    IncubatorBench.at(server.overworld(), FIRST),
                                    units,
                                    EggPrinterScene.FULL_ENERGY_FE,
                                    0,
                                    0));
            awaitUnits(units);
        }

        private void awaitUnits(int units) {
            context.waitFor(client -> {
                var menu = screen(client).getMenu();
                return menu.plantMatter() == units && menu.plantCapacity() == LIMIT;
            });
            context.waitTick();
        }

        private Reading read() {
            return world.getServer()
                    .computeOnServer(server -> {
                        var machine = IncubatorBench.at(server.overworld(), FIRST);
                        return new Reading(
                                server.overworld().getGameTime(),
                                machine.plantMatter(),
                                machine.getItem(SLOT_PLANT_MATTER).getCount());
                    });
        }

        /** Takes the leaves on the mouse pointer and leaves the pointer over the plant slot. */
        private void pickUpLeaves() {
            input.give(Map.of(STORAGE, new ItemStack(Items.OAK_LEAVES, LEAVES)));
            input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
            context.runOnClient(client ->
                    require(
                            screen(client).getMenu().getCarried().getCount() == LEAVES,
                            "The pointer holds " + screen(client).getMenu().getCarried()));
            input.pointAtSlot(SLOT_PLANT_MATTER);
        }

        /**
         * Lets the world run one tick at a time, so the slot, the number, the bar and the bed of a
         * picture belong to one tick. Each picture is held against the same fill from a save.
         */
        void fillStepByStep() {
            IncubatorBench.open(input, FIRST);
            Map<Integer, int[]> references = new HashMap<>();
            for (int units : List.of(0, 20, 40, LEAVES, LIMIT)) {
                load(units);
                Path picture = scene.capture("f18_a1_reference_" + units);
                references.put(units, clear(Pictures.read(picture), IncubatorBench.corner(input)));
            }
            COVERS.forEach(cover -> requireCover(references, cover));

            load(0);
            ScreenFrames frames =
                    new ScreenFrames(scene, FIRST, IncubatorScreenClientGameTest::screen);
            List<BufferedImage> panels = new ArrayList<>();
            try (Restore _ = frames.freeze()) {
                pickUpLeaves();
                input.clickSlot(SLOT_PLANT_MATTER, GLFW_MOUSE_BUTTON_LEFT);
                input.parkMouse();
                requireTick(0);
                Fill last = fill("f18_a1_start", 0, null, references, panels);
                for (int tick = 1; tick <= LEAVES; tick++) {
                    frames.step(1);
                    // The menu sends a change at the start of the next server tick.
                    input.sync();
                    requireTick(tick);
                    if (MOMENTS.containsKey(tick)) {
                        String name = "f18_a1_" + MOMENTS.get(tick);
                        last = fill(name, tick, last, references, panels);
                    }
                }
                PictureSheet.beside(
                        last.picture(), "f18_a1_sheet", panels.toArray(BufferedImage[]::new));
            }
            load(0);
        }

        /** The fill from the save is the measure of the pictures, so it needs one of its own. */
        private static void requireCover(Map<Integer, int[]> references, Cover cover) {
            int[] bed = references.get(cover.units());
            double plants = 100.0 * differences(references.get(0), bed) / bed.length;
            double green = 100.0 * greenPixels(bed) / bed.length;
            String found =
                    String.format(
                            Locale.ROOT,
                            "at %d plant matter plants cover %.1f %% of the bed and green leaves"
                                    + " %.1f %%, by the original shader %.1f %% and %.1f %%",
                            cover.units(),
                            plants,
                            green,
                            cover.plants(),
                            cover.green());
            Constants.LOG.info("[F18] A1 {}", found);
            require(
                    Math.abs(plants - cover.plants()) <= COVER_SLACK_POINTS
                            && Math.abs(green - cover.green()) <= COVER_SLACK_POINTS,
                    found);
        }

        /** The server and the open screen agree on this tick of the fill. */
        private void requireTick(int tick) {
            Reading server = read();
            require(
                    server.units() == tick && server.inSlot() == LEAVES - tick,
                    "After " + tick + " ticks the server has " + server);
            context.runOnClient(client -> {
                var menu = screen(client).getMenu();
                int inSlot = menu.getSlot(SLOT_PLANT_MATTER).getItem().getCount();
                require(
                        menu.plantMatter() == tick && inSlot == LEAVES - tick,
                        "After "
                                + tick
                                + " ticks the screen has "
                                + menu.plantMatter()
                                + " plant matter and "
                                + inSlot
                                + " leaves");
                requireNumber(client, tick);
                requireCount(client, inSlot);
            });
        }

        private static void requireNumber(Minecraft client, int units) {
            GuiPoint corner = PlayerInput.corner(screen(client));
            List<DrawnText> texts = GuiProbe.text(frame(client));
            require(
                    texts.stream()
                            .anyMatch(text ->
                                    text.value().equals(Integer.toString(units))
                                            && text.x() == corner.x() + NUMBER_X
                                            && text.y() == corner.y() + NUMBER_Y),
                    "The screen does not show the number " + units + ": " + texts);
        }

        /** Vanilla draws no count on one item, and the slots are drawn from the panel's corner. */
        private static void requireCount(Minecraft client, int inSlot) {
            if (inSlot <= 1) {
                return;
            }
            var slot = screen(client).getMenu().getSlot(SLOT_PLANT_MATTER);
            String count = Integer.toString(inSlot);
            List<DrawnText> texts = GuiProbe.text(frame(client));
            require(
                    texts.stream()
                            .anyMatch(text ->
                                    text.value().equals(count)
                                            && text.x()
                                                    == slot.x
                                                            + COUNT_RIGHT
                                                            - client.font.width(count)
                                            && text.y() == slot.y + COUNT_Y),
                    "The plant slot does not show " + inSlot + ": " + texts);
        }

        /** Saves one moment of the fill and holds its bar and its bed against its number. */
        private Fill fill(
                String name,
                int units,
                Fill before,
                Map<Integer, int[]> references,
                List<BufferedImage> panels) {
            Path picture = scene.capture(name);
            BufferedImage image = Pictures.read(picture);
            GuiPoint corner = IncubatorBench.corner(input);
            requireBar(image, corner, units, name);
            int[] bed = clear(image, corner);
            int wrong = differences(references.get(units), bed);
            int[] bare = references.get(0);
            int plants = differences(bare, bed);
            int green = greenPixels(bed);
            Constants.LOG.info(
                    "[F18] A1 {}: slot {}, plant matter {}, plants on {} of {} bed pixels ({} %),"
                            + " green leaves on {} %",
                    name,
                    LEAVES - units,
                    units,
                    plants,
                    bed.length,
                    percent((double) plants / bed.length),
                    percent((double) green / bed.length));
            require(
                    wrong == 0,
                    name + " differs in " + wrong + " bed pixels from the bed at " + units);
            if (before != null) {
                // The brown twigs cover the bed first. From then on only the green can grow.
                require(
                        plants >= before.plants()
                                && green >= before.green()
                                && plants + green > before.plants() + before.green(),
                        name
                                + " has "
                                + plants
                                + " plant pixels and "
                                + green
                                + " green ones after "
                                + before);
                for (int i = 0; i < bed.length; i++) {
                    require(
                            before.bed()[i] == bare[i] || bed[i] != bare[i],
                            name + " lost the plant at bed pixel " + i);
                }
            }
            panels.add(
                    IncubatorBench.crop(
                            image,
                            IncubatorBench.onPicture(
                                    corner, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, SCALE)));
            return new Fill(picture, bed, plants, green);
        }

        /** The bare bed and the twigs have more red than green. */
        private static int greenPixels(int[] bed) {
            int green = 0;
            for (int pixel : bed) {
                if (((pixel >> 8) & 0xFF) > ((pixel >> 16) & 0xFF)) {
                    green++;
                }
            }
            return green;
        }

        /** The part of the bar that just came in is white; both parts together are the reading. */
        private static void requireBar(
                BufferedImage image, GuiPoint corner, int units, String name) {
            int length = 0;
            while (length < BAR_WIDTH) {
                int pixel =
                        image.getRGB(
                                (corner.x() + BAR_X + length) * SCALE + 1,
                                (corner.y() + BAR_Y) * SCALE + 1);
                if (Pictures.differs(pixel, BAR_COLOUR, COLOUR_SLACK)
                        && Pictures.differs(pixel, WHITE, COLOUR_SLACK)) {
                    break;
                }
                length++;
            }
            int expected = Math.round((float) BAR_WIDTH * units / LIMIT);
            require(
                    length == expected,
                    name + ": the bar has " + length + " pixels, not " + expected);
        }

        /** The same click in a running world, read once in each tick. */
        void fillLive() {
            pickUpLeaves();
            context.getInput().holdMouse(GLFW_MOUSE_BUTTON_LEFT);
            context.getInput().releaseMouse(GLFW_MOUSE_BUTTON_LEFT);
            List<Reading> readings = new ArrayList<>();
            List<Integer> shown = new ArrayList<>();
            Set<String> messages = new LinkedHashSet<>();
            do {
                require(
                        readings.size() < LIVE_LIMIT_TICKS,
                        "The leaves did not go in: " + readings + ", shown " + shown);
                context.waitTick();
                Reading now = read();
                if (now.units() + now.inSlot() == LEAVES) {
                    readings.add(now);
                } else {
                    require(readings.isEmpty(), "Leaves got lost: " + readings + ", then " + now);
                }
                shown.add(
                        context.computeOnClient(client -> {
                            GuiProbe.text(frame(client)).stream()
                                    .map(DrawnText::value)
                                    .filter(text -> text.endsWith("plant matter"))
                                    .forEach(messages::add);
                            return screen(client).getMenu().plantMatter();
                        }));
            } while (shown.getLast() < LEAVES && shown.size() < LIVE_LIMIT_TICKS);
            input.parkMouse();
            reportLive(readings, shown, messages);
            load(HALF);
            input.closeScreen();
            input.give(Map.of());
        }

        private static void reportLive(
                List<Reading> readings, List<Integer> shown, Set<String> messages) {
            require(
                    !readings.isEmpty() && readings.getLast().units() == LEAVES,
                    "The live fill stopped: " + readings + ", shown " + shown);
            for (int i = 1; i < readings.size(); i++) {
                Reading before = readings.get(i - 1);
                Reading now = readings.get(i);
                long expected =
                        Math.min(LEAVES, before.units() + now.gameTime() - before.gameTime());
                require(
                        now.units() == expected,
                        "One leaf per tick gives "
                                + expected
                                + ", not "
                                + now
                                + " after "
                                + before);
            }
            int largestStep = 0;
            for (int i = 1; i < shown.size(); i++) {
                int step = shown.get(i) - shown.get(i - 1);
                require(step >= 0, "The number on the screen dropped: " + shown);
                largestStep = Math.max(largestStep, step);
            }
            Reading start = readings.getFirst();
            Reading end =
                    readings.stream()
                            .filter(reading -> reading.units() == LEAVES)
                            .findFirst()
                            .orElseThrow();
            long ticks = end.gameTime() - start.gameTime() + start.units();
            Constants.LOG.info(
                    "[F18] A1 live: {} leaves in {} ticks ({} s), the screen's number rose by at"
                            + " most {} from tick to tick, messages {}",
                    LEAVES,
                    ticks,
                    (double) ticks / TICKS_PER_SECOND,
                    largestStep,
                    messages);
            require(ticks == LEAVES, "The live fill took " + ticks + " ticks");
        }
    }

    /**
     * One moment of the fill.
     *
     * @param plants the pixels of the clear part of the bed with a twig or a leaf
     * @param green the pixels with a leaf
     */
    private record Fill(Path picture, int[] bed, int plants, int green) {
        @Override
        public String toString() {
            return picture.getFileName() + " with " + plants + " and " + green;
        }
    }
}
