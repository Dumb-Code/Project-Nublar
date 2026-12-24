package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;
import static net.dumbcode.projectnublar.clientgametest.IncubatorPlay.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_WIDTH;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;

/**
 * F1.8 X7 to X11 and B5. What a player or the world does to an Incubator while it works or while
 * its screen is open. Each part starts from a new machine, and a failed part does not stop the next
 * one; the test then fails at its end with the messages of all parts.
 *
 * <p>X7. The open screen with 50 of 100 plant matter and three eggs, after a change of the window,
 * the GUI scale, the resources and the screen itself. The code compares each GUI pixel of the
 * leaves with the first picture, and checks the places of the eggs, the chip, the gauges and the
 * upgrade slots.
 *
 * <ul>
 *   <li>{@code f18_x7_start}: the Incubator screen: the bed under twigs, green and some leaves,
 *       three eggs on it, the green chip "Incubating" at the top right, "50" and a half green bar
 *       at the bottom left, two empty upgrade slots at the bottom right.
 *   <li>{@code f18_x7_small_window}, {@code f18_x7_scale_2}, {@code f18_x7_scale_4}, {@code
 *       f18_x7_reloaded}, {@code f18_x7_full_size}, {@code f18_x7_back}, {@code f18_x7_reopened}:
 *       the same screen, larger or smaller, with the same leaves and eggs at the same places of the
 *       bed; no pink and black square and no bare bed.
 * </ul>
 *
 * <p>X8. An Incubator with a red pedestal, a cyan dome and nine eggs, left in the middle of an arm
 * turn: once by saving, quitting and loading the world, once by going 400 blocks away until its
 * chunk unloads.
 *
 * <ul>
 *   <li>{@code f18_x8_relog_before}, {@code f18_x8_unload_before}: the dome is up and the arm holds
 *       an egg over the nest.
 *   <li>{@code f18_x8_relog_after}, {@code f18_x8_unload_after}: the same colours, leaves and nine
 *       eggs at the same places; the arm goes on, goes back or rests, and is in no egg, no glass
 *       and not in the tray.
 * </ul>
 *
 * <p>B5 and X9. A full Incubator (nine eggs with their own percents, leaves in the slot, a bulb and
 * a container) breaks. The plant matter in the gauge is lost; all else drops once.
 *
 * <ul>
 *   <li>{@code f18_b5_drops}: no machine; its five parts, eggs, leaves, a bulb and a container lie
 *       on the blue floor where it stood.
 *   <li>{@code f18_x9_tnt_after}, {@code f18_x9_creeper_after}: a crater with the same drops, and
 *       no part of the machine, no egg in the air and no glass dome.
 *   <li>{@code f18_x9_piston_screen}: the screen is still open with nine eggs: a piston cannot move
 *       the machine.
 *   <li>{@code f18_x9_piston_after}: the whole Incubator with nine eggs, and a piston beside its
 *       pedestal that did not extend.
 * </ul>
 *
 * <p>X10. The readouts of an Incubator with nine eggs, seen from the front at 3 blocks.
 *
 * <ul>
 *   <li>{@code f18_x10_status_panel}: the panel above the machine: nine lines with a percent and a
 *       bar each, all readable, none over another one, none cut by the edge of the picture.
 *   <li>{@code f18_x10_hover_box}: the box beside the crosshair: the name, the state, the bulb and
 *       the container, each on its own line.
 * </ul>
 *
 * <p>X11, a "say if" part with no limit: four Incubators, two side by side and two back to back
 * with them, all with nine eggs and an arm at work. The log gives the smallest distance between an
 * arm and the dome of a neighbour, and how far the domes of two machines back to back overlap.
 *
 * <ul>
 *   <li>{@code f18_x11_above}, {@code f18_x11_east}, {@code f18_x11_west}: the four machines with
 *       their domes up. Judge if an arm goes through the dome of another machine.
 * </ul>
 */
public final class IncubatorScreenStressClientGameTest implements FabricClientGameTest {
    static final WindowSize WINDOW = new WindowSize(1290, 1080, 3);
    private static final String RUN_MINUTES = "incubation.minutes";
    private static final int FULL_ENERGY_FE = EggPrinterScene.FULL_ENERGY_FE;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        SceneParts parts = new SceneParts("IncubatorScreenStress");
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            IncubatorYard yard = new IncubatorYard(new IncubatorPlay(context, world));
            yard.play.calmWorld();
            yard.play.input.gameMode(GameType.SURVIVAL);
            // The longest run: an egg gets a new percent only every 1,440 ticks with the hot bulb.
            try (Restore _ = yard.play.scene.window(WINDOW);
                    Restore _ =
                            yard.play.serverValues(
                                    Map.of(IncubatorPlay.PLANT_USE, 0, RUN_MINUTES, 240))) {
                new OpenScreen(yard).run(parts);
                IncubatorBreaks breaks = new IncubatorBreaks(yard);
                parts.run("B5 survival break", breaks::byHand);
                parts.run("X9 TNT", () -> breaks.byExplosion("tnt", "minecraft:tnt", "{fuse:20}"));
                parts.run(
                        "X9 creeper",
                        () ->
                                breaks.byExplosion(
                                        "creeper", "minecraft:creeper", "{ignited:1b,Fuse:20}"));
                parts.run("X9 piston", breaks::byPiston);
                Readouts readouts = new Readouts(yard);
                parts.run("X10 status panel", readouts::statusPanel);
                parts.run("X10 hover box", readouts::hoverBox);
                parts.run("X11 neighbours", new Neighbours(yard)::run);
                yard.play.closeAnyScreen();
            }
        }
        parts.run("X8 relog", () -> IncubatorAway.relog(context));
        parts.run("X8 unload", () -> IncubatorAway.unload(context));
        parts.finish();
    }

    // X7.

    /** The open screen under changes of the window and of the resources. */
    private static final class OpenScreen {
        private static final int UNITS = 50;
        private static final int EGGS = 3;
        private static final int EGG_SLOT = 9;
        private static final int SETTLE_TICKS = 5;
        private static final int RELOAD_TICKS = 2400;

        private static final WindowSize SMALL = new WindowSize(860, 720, 2);
        private static final WindowSize SCALE_2 = new WindowSize(1290, 1080, 2);
        private static final WindowSize SCALE_4 = new WindowSize(1280, 1080, 4);
        private static final WindowSize FULL_SIZE = new WindowSize(1920, 1080, 3);

        /** The part of the bed that no chip, no text and no slot covers, in pane pixels. */
        private static final int TOP = 24;

        private static final int BOTTOM = 90;
        private static final int EDGE = 5;

        private static final int EGG_PIXELS = 16;
        private static final int SLACK = 4;
        private static final int BARE_BED_X = 176;
        private static final int ART_WIDTH = 334;
        private static final int BAR_X = 28;
        private static final int BAR_Y = 123;
        private static final int BAR_COLOUR = 0xFF_A9_E2_45;

        /** The bar has 63 pixels, so 50 of 100 units fill 31 or 32. */
        private static final int SURE_FILL = 31;

        private static final int SURE_EMPTY = 33;
        private static final double LEAST_LEAVES = 0.2;

        private final IncubatorYard yard;
        private final IncubatorPlay play;
        private int @Nullable [] first;

        OpenScreen(IncubatorYard yard) {
            this.yard = yard;
            this.play = yard.play;
        }

        void run(SceneParts parts) {
            parts.run("X7 start", this::start);
            parts.run("X7 small window", () -> sized("small_window", SMALL));
            parts.run("X7 GUI scale 2", () -> sized("scale_2", SCALE_2));
            parts.run("X7 GUI scale 4", () -> sized("scale_4", SCALE_4));
            parts.run("X7 reload", this::reload);
            parts.run("X7 full size", () -> sized("full_size", FULL_SIZE));
            parts.run("X7 back", () -> look("back"));
            parts.run("X7 second screen", this::reopen);
        }

        private void start() {
            yard.reset();
            yard.plantMatter(UNITS);
            Map<Integer, ItemStack> eggs = new HashMap<>();
            for (int egg = 0; egg < EGGS; egg++) {
                eggs.put(EGG_SLOT + egg, IncubatorYard.egg(egg, 0));
            }
            play.openByHand();
            play.input.put(eggs);
            for (int egg = 0; egg < EGGS; egg++) {
                // Three places far apart: 0, 4 and 8 of the nine.
                GuiPoint wish = IncubatorPlay.NINE.get(4 * egg);
                play.placeEgg(EGG_SLOT + egg, wish.x(), wish.y());
            }
            play.context.waitFor(client -> IncubatorPlay.menu(client).plantMatter() == UNITS);
            look("start");
        }

        private void sized(String name, WindowSize size) {
            try (Restore _ = play.scene.window(size)) {
                look(name);
            }
        }

        /** Loads the resources again, as the keys F3 and T do. */
        private void reload() {
            var reload = play.context.computeOnClient(Minecraft::reloadResourcePacks);
            play.context.waitFor(_ -> reload.isDone(), RELOAD_TICKS);
            reload.join();
            play.context.waitFor(client -> client.gui.overlay() == null, RELOAD_TICKS);
            look("reloaded");
        }

        private void reopen() {
            play.closeAnyScreen();
            play.openByHand();
            look("reopened");
        }

        private void look(String name) {
            play.input.parkMouse();
            play.context.waitTicks(SETTLE_TICKS);
            play.context.runOnClient(OpenScreen::checkPlaces);
            Path picture = play.scene.capture("f18_x7_" + name);
            BufferedImage image = Pictures.read(picture);
            int[] shown = pane(image);
            checkGauge(image);
            checkLeaves(name, shown);
        }

        /** Requires every readout and every egg at its place in the panel. Client thread only. */
        private static void checkPlaces(Minecraft client) {
            var screen = (IncubatorScreen) client.gui.screen();
            var menu = IncubatorPlay.menu(client);
            GuiPoint corner = PlayerInput.corner(screen);
            require(
                    corner.x() >= 0
                            && corner.y() >= 0
                            && corner.x() + 176 <= screen.width
                            && corner.y() + 222 <= screen.height,
                    "The panel at " + corner + " leaves the window");
            GuiRenderState frame = IncubatorScreenClientGameTest.frame(client);
            var text = GuiProbe.text(frame);
            require(
                    text.stream()
                            .anyMatch(line ->
                                    line.value().equals("Incubating")
                                            && line.y() >= corner.y() + 18
                                            && line.y() < corner.y() + 30
                                            && line.x() > corner.x() + 15
                                            && line.x() < corner.x() + 160),
                    "No chip \"Incubating\" at its place: " + text);
            require(
                    text.stream()
                            .anyMatch(line ->
                                    line.value().equals(Integer.toString(UNITS))
                                            && line.x() == corner.x() + 30
                                            && line.y() == corner.y() + 111),
                    "No plant matter count at its place: " + text);
            for (int slot : List.of(SLOT_BULB, SLOT_CONTAINER)) {
                String name = slot == SLOT_BULB ? "slot_bulb" : "slot_container";
                var frames = GuiProbe.blits(client, frame, Constants.modLoc("incubator/" + name));
                require(
                        frames.size() == 1
                                && frames.getFirst().x0() == corner.x() + menu.getSlot(slot).x
                                && frames.getFirst().y0() == corner.y() + menu.getSlot(slot).y,
                        "The frame " + name + " is not at its slot: " + frames);
            }
            var bar =
                    screen.children().stream()
                            .filter(StatusBarWidget.class::isInstance)
                            .map(StatusBarWidget.class::cast)
                            .findFirst()
                            .orElseThrow();
            require(
                    bar.getX() + bar.getWidth() == corner.x() && bar.getY() == corner.y(),
                    "The energy bar left the panel's edge");
            checkEggs(menu, corner, frame);
        }

        private static void checkEggs(IncubatorMenu menu, GuiPoint corner, GuiRenderState frame) {
            List<GuiPoint> items = new ArrayList<>();
            // The slots draw their items from the panel's corner, by the pose of the frame.
            frame.forEachItem(item -> {
                Vector2f at = item.pose().transformPosition(item.x(), item.y(), new Vector2f());
                items.add(new GuiPoint(Math.round(at.x), Math.round(at.y)));
            });
            for (int place = 0; place < EGGS; place++) {
                var slot = menu.getSlot(place);
                var at = new GuiPoint(corner.x() + slot.x, corner.y() + slot.y);
                require(
                        slot.isActive() && items.contains(at),
                        "The egg of place " + place + " is not drawn at " + at + ": " + items);
            }
        }

        /** Returns the colour in the middle of each GUI pixel of the bed's free part. */
        private int[] pane(BufferedImage image) {
            GuiPoint pane = play.pane();
            int scale = play.context.computeOnClient(client -> client.getWindow().getGuiScale());
            int[] colours = new int[PANE_WIDTH * (BOTTOM - TOP)];
            for (int at = 0; at < colours.length; at++) {
                int x = pane.x() + at % PANE_WIDTH;
                int y = pane.y() + TOP + at / PANE_WIDTH;
                colours[at] = image.getRGB(x * scale + scale / 2, y * scale + scale / 2);
            }
            return colours;
        }

        private void checkGauge(BufferedImage image) {
            GuiPoint corner =
                    play.context.computeOnClient(
                            client -> PlayerInput.corner((IncubatorScreen) client.gui.screen()));
            int scale = play.context.computeOnClient(client -> client.getWindow().getGuiScale());
            int y = (corner.y() + BAR_Y) * scale;
            for (int x : new int[] {0, SURE_FILL - 1, SURE_EMPTY}) {
                int pixel = image.getRGB((corner.x() + BAR_X + x) * scale + scale / 2, y);
                boolean filled = !Pictures.differs(pixel, BAR_COLOUR, SLACK);
                require(
                        filled == x < SURE_FILL,
                        "Pixel " + x + " of the plant matter bar is " + Integer.toHexString(pixel));
            }
        }

        private void checkLeaves(String name, int[] shown) {
            int[] bare = play.context.computeOnClient(OpenScreen::bareBed);
            List<GuiPoint> eggs =
                    play.context.computeOnClient(client ->
                            IntStream.range(0, EGGS)
                                    .mapToObj(place -> IncubatorPlay.menu(client).getSlot(place))
                                    .map(slot -> new GuiPoint(slot.x, slot.y))
                                    .toList());
            int free = 0;
            int leaves = 0;
            int changed = 0;
            int missing = 0;
            for (int at = 0; at < shown.length; at++) {
                int x = at % PANE_WIDTH;
                int y = TOP + at / PANE_WIDTH;
                if (x < EDGE || x >= PANE_WIDTH - EDGE || underEgg(eggs, x, y)) {
                    continue;
                }
                free++;
                leaves += Pictures.differs(shown[at], bare[at], SLACK) ? 1 : 0;
                changed += first != null && Pictures.differs(shown[at], first[at], SLACK) ? 1 : 0;
                missing += isMagenta(shown[at]) ? 1 : 0;
            }
            Constants.LOG.info(
                    "[F18] X7 {}: leaves on {} of {} bed pixels, {} other than at the start, {}"
                            + " magenta",
                    name,
                    leaves,
                    free,
                    changed,
                    missing);
            require(missing == 0, name + " shows a missing texture on " + missing + " pixels");
            require(leaves > LEAST_LEAVES * free, name + " shows a bare bed: " + leaves);
            if (first == null) {
                require(name.equals("start"), "The first picture is not there to compare with");
                first = shown;
            }
            require(changed == 0, name + " changed " + changed + " pixels of the leaves");
        }

        private static boolean underEgg(List<GuiPoint> eggs, int x, int y) {
            for (GuiPoint egg : eggs) {
                int dx = x - (egg.x() - PANE_X);
                int dy = y - (egg.y() - PANE_Y);
                if (dx >= -1 && dx <= EGG_PIXELS && dy >= -1 && dy <= EGG_PIXELS) {
                    return true;
                }
            }
            return false;
        }

        private static boolean isMagenta(int pixel) {
            return !Pictures.differs(pixel, 0xFF_F8_00_F8, 12);
        }

        /** Returns the same pixels as {@link #pane} from the art of the bed with no plants. */
        private static int[] bareBed(Minecraft client) {
            try (InputStream in =
                    client.getResourceManager()
                            .open(Constants.modLoc("textures/gui/incubator.png"))) {
                BufferedImage art = ImageIO.read(in);
                int scale = art.getWidth() / ART_WIDTH;
                int[] colours = new int[PANE_WIDTH * (BOTTOM - TOP)];
                for (int at = 0; at < colours.length; at++) {
                    colours[at] =
                            art.getRGB(
                                    (BARE_BED_X + at % PANE_WIDTH) * scale,
                                    (TOP + at / PANE_WIDTH) * scale);
                }
                return colours;
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot read the bed art", exception);
            }
        }
    }

    // X10.

    /** What the world shows about a full machine. */
    private static final class Readouts {
        private static final int LOOK_TICKS = 15;
        private static final double PANEL_LOOK_HEIGHT = 3.2;

        /** The pixels of the panel from its top to its bottom: nine rows of 15 and two insets. */
        private static final int PANEL_PIXELS = 9 * 15 + 2 * 4;

        private final IncubatorYard yard;
        private final IncubatorPlay play;

        Readouts(IncubatorYard yard) {
            this.yard = yard;
            this.play = yard.play;
        }

        private static Vec3 front() {
            return IncubatorPlay.standBefore(MASTER).add(-0.5, 0, 0);
        }

        void statusPanel() {
            yard.fill();
            play.closeAnyScreen();
            require(
                    play.context.computeOnClient(_ -> NublarConfig.statusDisplayEnabled()),
                    "The status display is off");
            Vec3 above = Vec3.atLowerCornerOf(MASTER).add(0, PANEL_LOOK_HEIGHT, 0.5);
            play.input.stand(front(), above);
            play.context.waitTicks(LOOK_TICKS);
            // Turn to the panel itself, whose size follows the distance.
            play.input.stand(
                    front(), play.context.computeOnClient(client -> middle(panel(client))));
            play.context.waitTicks(LOOK_TICKS);
            play.scene.capture("f18_x10_status_panel");
            play.context.runOnClient(Readouts::checkPanel);
        }

        private static PanelProbe panel(Minecraft client) {
            PanelProbe panel = PanelProbe.of(client, MASTER);
            require(!panel.frame.isEmpty(), "No status panel above the Incubator");
            return panel;
        }

        private static Vec3 middle(PanelProbe panel) {
            Vec3 sum = Vec3.ZERO;
            for (var vertex : panel.frame) {
                sum = sum.add(vertex.position());
            }
            return Vec3.atLowerCornerOf(MASTER).add(sum.scale(1.0 / panel.frame.size()));
        }

        private static void checkPanel(Minecraft client) {
            PanelProbe panel = panel(client);
            double top = Double.MAX_VALUE;
            double bottom = -Double.MAX_VALUE;
            double left = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            var window = client.getWindow();
            for (var vertex : panel.frame) {
                Vec3 at =
                        client.gameRenderer.projectPointToScreen(
                                Vec3.atLowerCornerOf(MASTER).add(vertex.position()));
                left = Math.min(left, (at.x + 1) / 2 * window.getWidth());
                right = Math.max(right, (at.x + 1) / 2 * window.getWidth());
                top = Math.min(top, (1 - at.y) / 2 * window.getHeight());
                bottom = Math.max(bottom, (1 - at.y) / 2 * window.getHeight());
            }
            double pixelSize = (bottom - top) / PANEL_PIXELS;
            Constants.LOG.info(
                    "[F18] X10 status panel: {} lines {}, on the picture x {} to {}, y {} to {}, one"
                            + " panel pixel is {} picture pixels",
                    panel.lines.size(),
                    panel.lines,
                    Math.round(left),
                    Math.round(right),
                    Math.round(top),
                    Math.round(bottom),
                    pixelSize);
            require(
                    panel.lines.size() == EGG_PLACES
                            && panel.lines.stream().allMatch(line -> line.contains("%")),
                    "The panel does not show nine percents: " + panel.lines);
            require(
                    left >= 0
                            && top >= 0
                            && right <= window.getWidth()
                            && bottom <= window.getHeight(),
                    "The status panel does not fit the view at 3 blocks");
            require(
                    pixelSize >= 1,
                    "A pixel of the panel's text is smaller than one of the picture: " + pixelSize);
        }

        void hoverBox() {
            yard.fill();
            play.closeAnyScreen();
            play.input.aim(
                    front(),
                    PlayerInput.faceCentre(MASTER.west(), Direction.NORTH),
                    hit -> IncubatorPlay.isCell(hit.getBlockPos()));
            play.context.waitTicks(LOOK_TICKS);
            play.scene.capture("f18_x10_hover_box");
            play.context.runOnClient(Readouts::checkBox);
        }

        private static void checkBox(Minecraft client) {
            GuiRenderState state = new GuiRenderState();
            GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(client, state, 0, 0);
            HoverBoxOverlay.extract(graphics, client.getDeltaTracker());
            List<GuiProbe.DrawnText> lines =
                    GuiProbe.text(state).stream()
                            .sorted(Comparator.comparingInt(GuiProbe.DrawnText::y))
                            .toList();
            Constants.LOG.info("[F18] X10 hover box: {}", lines);
            // The name, the state, the bulb and the container.
            require(lines.size() == 4, "The hover box of a full Incubator reads " + lines);
            for (int i = 0; i < lines.size(); i++) {
                var line = lines.get(i);
                require(
                        line.x() >= 0
                                && line.x() + client.font.width(line.value()) <= graphics.guiWidth()
                                && line.y() >= 0
                                && line.y() + client.font.lineHeight <= graphics.guiHeight(),
                        "The hover box leaves the window: " + line);
                require(
                        i == 0 || line.y() >= lines.get(i - 1).y() + client.font.lineHeight,
                        "Two lines of the hover box overlap: " + lines);
            }
        }
    }

    // X11.

    /** Four machines that touch. */
    private static final class Neighbours {
        /** Two that face north, side by side, then the two at their backs, which face south. */
        private static final List<BlockPos> MASTERS =
                List.of(MASTER, MASTER.east(2), MASTER.west().south(), MASTER.east().south());

        private static final AABB ALL = new AABB(-1.3, 0, -1, 3, 3, 3).move(MASTER);
        private static final int START_TICKS = 100;

        /** The arm is over the nest with its claw at the egg. */
        private static final int AT_WORK_TICKS = 85;

        private static final int WATCH_TICKS = 300;
        private static final int LID_PART = IncubatorMachine.LID;
        private static final double PIXELS = 16;
        private static final int STEPS = 8;

        /** Half the diagonal of the arm's cubes, which are 3 pixels thick, in blocks. */
        private static final double HALF_ARM = 1.5 * Math.sqrt(2) / PIXELS;

        private final IncubatorYard yard;
        private final IncubatorPlay play;
        private double nearest = Double.MAX_VALUE;
        private String nearestAt = "";

        Neighbours(IncubatorYard yard) {
            this.yard = yard;
            this.play = yard.play;
        }

        void run() {
            yard.reset();
            place();
            play.world
                    .getServer()
                    .runOnServer(server -> {
                        for (BlockPos master : MASTERS) {
                            Bed.TURN.load(
                                    machine(server.overworld(), master),
                                    MachineDye.NONE,
                                    FULL_ENERGY_FE,
                                    0,
                                    0);
                        }
                    });
            int waited = 0;
            while (!allAtWork()) {
                require(waited++ < START_TICKS + AT_WORK_TICKS, "The four arms did not start");
                measure();
                play.context.waitTick();
            }
            try (Restore _ = play.scene.frozenTicks()) {
                play.context.waitTicks(2);
                play.worldPicture("f18_x11_above", ALL, new Vec3(0, 1, -0.05));
                play.worldPicture("f18_x11_east", ALL, new Vec3(1, 0.25, 0));
                play.worldPicture("f18_x11_west", ALL, new Vec3(-1, 0.25, 0));
            }
            for (int tick = 0; tick < WATCH_TICKS; tick++) {
                measure();
                play.context.waitTick();
            }
            AABB front = domes(MASTER, Direction.NORTH, 0).getFirst();
            AABB back = domes(MASTERS.get(2), Direction.SOUTH, 0).getFirst();
            Constants.LOG.info(
                    "[F18] X11 smallest distance from an arm to a neighbour's dome: {} blocks to"
                            + " its middle line, {} blocks to its side, {}",
                    nearest,
                    nearest - HALF_ARM,
                    nearestAt);
            Constants.LOG.info(
                    "[F18] X11 the domes of two Incubators back to back {}: {} and {}",
                    front.intersects(back)
                            ? "overlap by " + (front.maxZ - back.minZ) + " blocks"
                            : "do not overlap",
                    front,
                    back);
            require(nearest < Double.MAX_VALUE, "No arm was measured");
        }

        /** A creative player places the machines, each from its own front side. */
        private void place() {
            PlayerInput input = play.input;
            input.gameMode(GameType.CREATIVE);
            input.give(Map.of(0, new ItemStack(BlockInit.INCUBATOR.assembledItem().get())));
            input.select(0);
            for (BlockPos master : MASTERS.subList(1, MASTERS.size())) {
                Vec3 stand =
                        facing(master) == Direction.NORTH
                                ? IncubatorPlay.standBefore(master)
                                : Vec3.atBottomCenterOf(master).add(0, 0, 3);
                input.useOn(stand, master.below(), Direction.UP);
                Fixture.waitForMachine(play.context, master, IncubatorFixtures.block());
                play.scene.scene.place(master.below(), BlockInit.CREATIVE_GENERATOR.get());
            }
            play.context.runOnClient(client -> {
                for (BlockPos master : MASTERS) {
                    require(
                            machine(client.level, master)
                                            .getBlockState()
                                            .getValue(MachineBlock.FACING)
                                    == facing(master),
                            "The Incubator at " + master + " faces another way");
                }
            });
        }

        private static Direction facing(BlockPos master) {
            return master.getZ() == MASTER.getZ() ? Direction.NORTH : Direction.SOUTH;
        }

        private static IncubatorBlockEntity machine(BlockGetter level, BlockPos master) {
            return (IncubatorBlockEntity) ScreenFrames.machine(level, master);
        }

        private boolean allAtWork() {
            return play.context.computeOnClient(client -> {
                long now = client.level.getGameTime();
                for (BlockPos master : MASTERS) {
                    ArmEvent event = machine(client.level, master).armEvent();
                    if (event.kind() != ArmEvent.Kind.TURN
                            || now - event.startGameTime() < AT_WORK_TICKS) {
                        return false;
                    }
                }
                return true;
            });
        }

        /** Takes the distance of each arm to the domes of the other three in this tick. */
        private void measure() {
            play.context.runOnClient(client -> {
                long now = client.level.getGameTime();
                for (BlockPos master : MASTERS) {
                    var machine = machine(client.level, master);
                    if (machine.armEvent().kind() == ArmEvent.Kind.REST) {
                        continue;
                    }
                    List<Vec3> arm = arm(machine.armEvent(), now, master);
                    for (BlockPos other : MASTERS) {
                        if (!other.equals(master)) {
                            float lift = machine(client.level, other).lid().heightPx(now, 0);
                            compare(master, arm, other, domes(other, facing(other), lift));
                        }
                    }
                }
            });
        }

        private void compare(BlockPos master, List<Vec3> arm, BlockPos other, List<AABB> domes) {
            for (Vec3 point : arm) {
                for (AABB dome : domes) {
                    double distance = Math.sqrt(dome.distanceToSqr(point));
                    if (distance < nearest) {
                        nearest = distance;
                        nearestAt = "arm of " + master + " at " + point + ", dome of " + other;
                    }
                }
            }
        }

        /** Returns points along the middle line of the arm in the world. */
        private static List<Vec3> arm(ArmEvent event, long now, BlockPos master) {
            ArmFrame frame = new ArmFrame();
            ArmTimeline.pose(event, now, 0, frame);
            float[] joints = new float[12];
            ArmSolver.points(frame, joints);
            List<Vec3> points = new ArrayList<>();
            for (int joint = 0; joint < 3; joint++) {
                Vec3 from = world(joints, joint, master);
                Vec3 to = world(joints, joint + 1, master);
                for (int step = 0; step <= STEPS; step++) {
                    points.add(from.lerp(to, (double) step / STEPS));
                }
            }
            return points;
        }

        /** Turns a joint in model pixels into the world, as the shapes of the machine are made. */
        private static Vec3 world(float[] joints, int joint, BlockPos master) {
            int at = 3 * joint;
            double x = (PIXELS / 2 - joints[at]) / PIXELS;
            double y = joints[at + 1] / PIXELS;
            double z = (joints[at + 2] + PIXELS / 2) / PIXELS;
            boolean north = facing(master) == Direction.NORTH;
            return Vec3.atLowerCornerOf(master).add(north ? x : 1 - x, y, north ? z : 1 - z);
        }

        private static List<AABB> domes(BlockPos master, Direction facing, float liftPx) {
            List<AABB> boxes = new ArrayList<>();
            for (AABB box : IncubatorMachine.DEFINITION.parts().get(LID_PART).shape().toAabbs()) {
                AABB turned =
                        facing == Direction.NORTH
                                ? box
                                : new AABB(
                                        1 - box.maxX,
                                        box.minY,
                                        1 - box.maxZ,
                                        1 - box.minX,
                                        box.maxY,
                                        1 - box.minZ);
                boxes.add(turned.move(master).move(0, liftPx / PIXELS, 0));
            }
            return boxes;
        }
    }
}
