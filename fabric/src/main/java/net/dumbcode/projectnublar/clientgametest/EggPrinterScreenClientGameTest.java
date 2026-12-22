package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Contents;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.machine.MachineNetworkLookup;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * F1.7 P1. The Egg Printer's screen in its seven states, each picture beside its panel of the
 * approved {@code 2026-12-21-egg-printer-screen-approved.png}, then the same states in a GUI 320
 * pixels wide with a font 25 % wider. The moving parts stand still (reduced motion).
 *
 * <p>Code checks in each state: the chip's text, frame and icon; the glow on the right slot and on
 * no other; the chip slot and the sensor slot side by side under the egg, each in its frame of 22 x
 * 27 pixels; the status bar and the two tabs; the message "Egg ready" at "Done" and nowhere else.
 * At 40 % also the two lines on the egg and the hover text with the time left. A failed print has a
 * Cracked Artificial Egg in the egg slot. With the wide font each text fits its room or ends in
 * "…".
 *
 * <p>What to look for. In each {@code f17_p01_sheet_<state>.png} the approved panel is on the left
 * and the game on the right; the two must look the same, but for the items in the slots:
 *
 * <ul>
 *   <li>{@code idle}: a green chip "Idle", an empty gauge, an empty egg shape, no glow.
 *   <li>{@code add_bone_meal}: an amber chip and an amber glow around the bone meal slot.
 *   <li>{@code add_syringe}: an amber chip, a full gauge and an amber glow around the syringe slot.
 *   <li>{@code printing}: a cyan chip with a ring, the egg filled to 40 % with two lines at its
 *       edge, and the hover frame with "5m 59s (40%)" or "6m 0s (40%)".
 *   <li>{@code no_power}: a red chip "No power" and an empty status bar.
 *   <li>{@code done}: a green chip, a whole egg, a green glow around the egg in the egg slot and
 *       the message "Egg ready" over the lower part of the panel.
 *   <li>{@code failed}: a red chip "Print failed", the Cracked Artificial Egg in the egg slot with
 *       an amber glow, and no message. It has no approved panel, so only the game shows.
 * </ul>
 *
 * <p>{@code f17_p01_wide_<state>.png}: no text leaves its plate or lies on another part.
 */
public final class EggPrinterScreenClientGameTest implements FabricClientGameTest {
    /** The approved picture has three pixels for one of the GUI, so this window has too. */
    private static final int SCALE = 3;

    private static final WindowSize WINDOW = new WindowSize(1290, 1080, SCALE);
    private static final WindowSize NARROW = new WindowSize(1280, 1080, 4);
    private static final String MOCK_UP = "2026-12-21-egg-printer-screen-approved.png";

    /** The room around a panel in the sheets, in GUI pixels: the status bar and the tabs. */
    private static final int MARGIN_LEFT = 8;

    private static final int MARGIN_TOP = 22;
    private static final int CROP_WIDTH = 192;
    private static final int CROP_HEIGHT = 257;

    private static final BlockPos LINKED = MASTER.east(4);
    private static final int PERCENT_40 = EggPrinterScene.PRINT_TICKS * 2 / 5;
    private static final int LAST_TICKS = EggPrinterScene.PRINT_TICKS - 10;
    private static final float NO_BREAK = 0.8F;
    private static final float BREAK = 0;
    private static final int STATE_TIMEOUT_TICKS = 100;

    private static final int PANEL_WIDTH = 176;
    private static final int CHIP_LEFT = 49;
    private static final int CHIP_RIGHT = 171;
    private static final int GLOW_MARGIN = 14;
    private static final int UPGRADE_WIDTH = 22;
    private static final int UPGRADE_HEIGHT = 27;
    private static final int CHIP_FRAME_X = 58;
    private static final int SENSOR_FRAME_X = 96;
    private static final int UPGRADE_FRAME_Y = 101;
    private static final int EGG_MIDDLE_X = 86;
    private static final int EGG_MIDDLE_Y = 61;
    private static final int EGG_TOP = 28;
    private static final int LINE_GAP = 3;

    /** The egg is 66 pixels high; 40 % of it is 26 pixels, so its edge is 40 below its top. */
    private static final int EDGE_AT_40 = 40;

    private static final int NO_SLOT = -1;
    private static final String EGG_READY = "Egg ready";

    private static final Look IDLE =
            new Look("idle", "Idle", PrintState.IDLE, "ok", NO_SLOT, "", new Panel(42, 123));
    private static final Look ADD_BONE_MEAL =
            new Look(
                    "add_bone_meal",
                    "Add bone meal",
                    PrintState.NEEDS_BONE_MEAL,
                    "warn",
                    EggPrinterMachine.SLOT_BONE_MEAL,
                    "warn",
                    new Panel(633, 123));
    private static final Look ADD_SYRINGE =
            new Look(
                    "add_syringe",
                    "Add syringe",
                    PrintState.NEEDS_SYRINGE,
                    "warn",
                    EggPrinterMachine.SLOT_SYRINGE,
                    "warn",
                    new Panel(1224, 123));
    private static final Look PRINTING =
            new Look(
                    "printing",
                    "Printing",
                    PrintState.PRINTING,
                    "run",
                    NO_SLOT,
                    "",
                    new Panel(42, 918));
    private static final Look NO_POWER =
            new Look(
                    "no_power",
                    "No power",
                    PrintState.NO_POWER,
                    "fault",
                    NO_SLOT,
                    "",
                    new Panel(633, 918));
    private static final Look DONE =
            new Look(
                    "done",
                    "Done",
                    PrintState.DONE,
                    "ok",
                    EggPrinterMachine.SLOT_EGG_OUTPUT,
                    "ok",
                    new Panel(1224, 1068));
    private static final Look FAILED =
            new Look(
                    "failed",
                    "Print failed",
                    PrintState.FAILED,
                    "fault",
                    EggPrinterMachine.SLOT_EGG_OUTPUT,
                    "warn",
                    null);

    /** "Done" comes right after another state, so that the egg arrives in the open screen. */
    private static final List<Look> LOOKS =
            List.of(IDLE, ADD_BONE_MEAL, ADD_SYRINGE, PRINTING, NO_POWER, DONE, FAILED);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            scene.processor.place(LINKED);
            MachineNetworkLookup before = link(world);
            try (Restore _ = scene.studio(WINDOW);
                    Restore _ = scene.processor.reducedMotion()) {
                scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.FRONT);
                open(scene);
                for (Look look : LOOKS) {
                    show(scene, look);
                    check(scene, look);
                    Path picture = scene.processor.capture("f17_p01_" + look.name());
                    sheet(scene, look, picture);
                }
                scene.processor.close();
                checkWideFont(scene);
            } finally {
                world.getServer().runOnServer(server -> MachineNetworks.setLookup(before));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write or delete the wide font pack", exception);
        }
    }

    /** Puts the printer and the Fossil Processor on one network, for the tabs of the screen. */
    private static MachineNetworkLookup link(TestSingleplayerContext world) {
        return world.getServer()
                .computeOnServer(server -> {
                    MachineNetworkLookup before = MachineNetworks.lookup();
                    List<BlockPos> chain = List.of(MASTER, LINKED);
                    MachineNetworks.setLookup(
                            (level, master) -> chain.contains(master) ? chain : List.of());
                    return before;
                });
    }

    /** Opens the screen on an idle printer and waits for its two tabs. */
    private static void open(EggPrinterScene scene) {
        scene.loadIdle(true, MachineDye.NONE);
        scene.openScreen();
        scene.context.waitFor(client ->
                client.gui.screen() instanceof EggPrinterScreen screen
                        && screen.getMenu().tabs().size() == 2);
    }

    /** Brings the printer behind the open screen into a state and waits until the menu has it. */
    private static void show(EggPrinterScene scene, Look look) {
        var species = EntityInit.TYRANNOSAURUS_REX.get();
        Contents print = Contents.print(species, PERCENT_40);
        scene.input.parkMouse();
        switch (look.state()) {
            case IDLE -> scene.load(with(Contents.idle(true), 0));
            case NEEDS_BONE_MEAL -> scene.load(with(Contents.print(species, 0), 0));
            case NEEDS_SYRINGE -> scene.load(Contents.idle(true));
            case PRINTING -> {
                scene.placeSource();
                scene.load(print);
            }
            case NO_POWER -> {
                scene.removeSource();
                scene.load(
                        new Contents(
                                0,
                                print.progressTicks(),
                                print.syringe(),
                                print.boneMeal(),
                                print.egg(),
                                print.dye()));
            }
            case DONE -> scene.load(Contents.print(species, LAST_TICKS), NO_BREAK);
            case FAILED -> scene.load(Contents.print(species, LAST_TICKS), BREAK);
            case OUTPUT_FULL -> throw new IllegalStateException("No picture of " + look);
        }
        scene.context.waitFor(client -> shows(client, look), STATE_TIMEOUT_TICKS);
        if (look == PRINTING) {
            GuiPoint corner = corner(scene);
            scene.input.pointAtGui(corner.x() + EGG_MIDDLE_X, corner.y() + EGG_MIDDLE_Y);
            // The hover text takes its numbers in the screen's tick.
            scene.context.waitTicks(2);
        }
    }

    private static Contents with(Contents contents, int boneMeal) {
        return new Contents(
                contents.energyFe(),
                contents.progressTicks(),
                contents.syringe(),
                boneMeal,
                contents.egg(),
                contents.dye());
    }

    private static boolean shows(Minecraft client, Look look) {
        if (!(client.gui.screen() instanceof EggPrinterScreen screen)
                || screen.getMenu().printState() != look.state()) {
            return false;
        }
        var menu = screen.getMenu();
        ItemStack egg = menu.getSlot(EggPrinterMachine.SLOT_EGG_OUTPUT).getItem();
        boolean syringe = menu.getSlot(EggPrinterMachine.SLOT_SYRINGE).hasItem();
        return switch (look.state()) {
            case IDLE -> menu.boneMeal() == 0 && !syringe;
            case NEEDS_BONE_MEAL -> menu.boneMeal() == 0 && syringe;
            case NEEDS_SYRINGE -> menu.boneMeal() == PrintRules.GAUGE_UNITS && !syringe;
            case PRINTING ->
                    menu.machine().clock(EggPrinterMachine.PRINT_TASK).ticksAtEdge() >= PERCENT_40;
            case NO_POWER -> egg.isEmpty() && syringe;
            case DONE -> egg.is(ItemInit.UNINCUBATED_EGG.get());
            case FAILED -> egg.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get());
            case OUTPUT_FULL -> false;
        };
    }

    private static GuiPoint corner(EggPrinterScene scene) {
        return scene.context.computeOnClient(client -> PlayerInput.corner(screen(client)));
    }

    private static EggPrinterScreen screen(Minecraft client) {
        require(
                client.gui.screen() instanceof EggPrinterScreen,
                "Expected the Egg Printer screen, found " + client.gui.screen());
        return (EggPrinterScreen) client.gui.screen();
    }

    /** Reads the frame that the screen draws now and checks every part of the state. */
    private static void check(EggPrinterScene scene, Look look) {
        scene.context.runOnClient(client -> {
            GuiPoint corner = PlayerInput.corner(screen(client));
            GuiRenderState frame = frame(client, look, corner);
            List<String> texts =
                    GuiProbe.text(frame).stream().map(GuiProbe.DrawnText::value).toList();
            require(texts.contains(look.chip()), look.name() + " has no chip text in " + texts);
            String icon = look == PRINTING ? "icon_run_ring" : "icon_" + look.colour();
            for (String part : List.of("chip_" + look.colour(), icon)) {
                require(
                        GuiProbe.hasSprite(client, frame, sprite(part)),
                        look.name() + " has no sprite " + part);
            }
            require(
                    texts.contains(EGG_READY) == (look == DONE),
                    look.name() + ": the message is wrong in " + texts);
            checkGlow(client, frame, look, corner);
            requireBox(client, frame, "slot_chip", corner.x() + CHIP_FRAME_X, corner.y());
            requireBox(client, frame, "slot_sensor", corner.x() + SENSOR_FRAME_X, corner.y());
            require(
                    GuiProbe.hasSprite(client, frame, MachineSprites.STATUS_BAR)
                            && GuiProbe.hasSprite(
                                    client, frame, EggPrinterMachine.DEFINITION.tabActive())
                            && GuiProbe.hasSprite(
                                    client, frame, ProcessorMachine.DEFINITION.tabInactive()),
                    look.name() + " lacks the status bar or a tab");
            if (look == PRINTING) {
                checkPrinting(client, frame, texts, corner);
            }
        });
    }

    private static GuiRenderState frame(Minecraft client, Look look, GuiPoint corner) {
        return look == PRINTING
                ? GuiProbe.screen(
                        client,
                        screen(client),
                        corner.x() + EGG_MIDDLE_X,
                        corner.y() + EGG_MIDDLE_Y)
                : GuiProbe.screen(client, screen(client), 0, 0);
    }

    /** Requires the state's glow around its slot, and no glow anywhere else. */
    private static void checkGlow(
            Minecraft client, GuiRenderState frame, Look look, GuiPoint corner) {
        for (String colour : List.of("warn", "ok")) {
            List<BlitRenderState> glows =
                    GuiProbe.blits(client, frame, sprite("glow_slot_" + colour));
            if (!colour.equals(look.glow())) {
                require(glows.isEmpty(), look.name() + " has a wrong glow: " + colour);
                continue;
            }
            Slot slot = screen(client).getMenu().getSlot(look.glowSlot());
            require(
                    glows.size() == 1
                            && glows.getFirst().x0() == corner.x() + slot.x - GLOW_MARGIN
                            && glows.getFirst().y0() == corner.y() + slot.y - GLOW_MARGIN,
                    look.name() + " does not glow around slot " + look.glowSlot());
        }
    }

    private static void requireBox(
            Minecraft client, GuiRenderState frame, String name, int left, int panelTop) {
        List<BlitRenderState> found = GuiProbe.blits(client, frame, sprite(name));
        require(
                found.size() == 1
                        && found.getFirst().x0() == left
                        && found.getFirst().y0() == panelTop + UPGRADE_FRAME_Y
                        && found.getFirst().x1() - found.getFirst().x0() == UPGRADE_WIDTH
                        && found.getFirst().y1() - found.getFirst().y0() == UPGRADE_HEIGHT,
                "The frame " + name + " is not under the egg: " + found);
    }

    private static void checkPrinting(
            Minecraft client, GuiRenderState frame, List<String> texts, GuiPoint corner) {
        List<Integer> lines =
                GuiProbe.blits(client, frame, sprite("egg_lines")).stream()
                        .map(BlitRenderState::y0)
                        .sorted()
                        .toList();
        int edge = corner.y() + EGG_TOP + EDGE_AT_40;
        require(
                lines.equals(List.of(edge, edge + LINE_GAP)),
                "The egg's two lines are at " + lines + ", not from " + edge);
        require(
                texts.stream().anyMatch(text -> text.matches("\\d+m \\d+s \\(40%\\)")),
                "The egg shows no time left on hover: " + texts);
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc("egg_printer/" + name);
    }

    /** Saves the approved panel and the game's, cut out with the same margins. */
    private static void sheet(EggPrinterScene scene, Look look, Path picture) {
        GuiPoint corner = corner(scene);
        BufferedImage game = panel(Pictures.read(picture), corner.x() * SCALE, corner.y() * SCALE);
        String name = "f17_p01_sheet_" + look.name();
        Panel approved = look.approved();
        if (approved == null) {
            PictureSheet.beside(picture, name, game);
            return;
        }
        BufferedImage all = PictureSheet.mockUp(picture, MOCK_UP);
        PictureSheet.beside(picture, name, panel(all, approved.left(), approved.top()), game);
    }

    private static BufferedImage panel(BufferedImage image, int left, int top) {
        return image.getSubimage(
                left - MARGIN_LEFT * SCALE,
                top - MARGIN_TOP * SCALE,
                CROP_WIDTH * SCALE,
                CROP_HEIGHT * SCALE);
    }

    /** Shows every state again at 320 GUI pixels with a font pack 25 % wider. */
    private static void checkWideFont(EggPrinterScene scene) throws IOException {
        ClientGameTestContext context = scene.context;
        List<String> packs =
                context.computeOnClient(
                        client -> List.copyOf(client.getResourcePackRepository().getSelectedIds()));
        Path pack = context.computeOnClient(MachineWideFontClientGameTest::writePack);
        try (Restore _ = scene.processor.window(NARROW)) {
            MachineWideFontClientGameTest.reload(context, packs, "file/" + pack.getFileName());
            open(scene);
            for (Look look : LOOKS) {
                show(scene, look);
                context.runOnClient(client -> checkFits(client, look));
                scene.processor.capture("f17_p01_wide_" + look.name());
            }
            scene.processor.close();
        } finally {
            MachineWideFontClientGameTest.reload(context, packs, "");
            Files.deleteIfExists(pack);
        }
    }

    /**
     * Requires each text of the frame in the window, the chip's text on its plate, whole or cut
     * with "…", and the message of "Done" on the panel.
     */
    private static void checkFits(Minecraft client, Look look) {
        GuiPoint corner = PlayerInput.corner(screen(client));
        int window = client.getWindow().getGuiScaledWidth();
        boolean chip = false;
        boolean message = false;
        for (var text : GuiProbe.text(frame(client, look, corner))) {
            int right = text.x() + client.font.width(text.value());
            require(
                    text.x() >= 0 && right <= window,
                    look.name() + ": a text leaves the window of " + window + ": " + text);
            boolean cut = text.value().endsWith("…");
            String shown =
                    cut ? text.value().substring(0, text.value().length() - 1) : text.value();
            if (cut ? look.chip().startsWith(shown) : look.chip().equals(shown)) {
                chip = true;
                require(
                        text.x() >= corner.x() + CHIP_LEFT && right <= corner.x() + CHIP_RIGHT,
                        look.name() + ": the chip text leaves its plate: " + text);
            } else if (EGG_READY.equals(shown)) {
                message = true;
                require(
                        text.x() >= corner.x() && right <= corner.x() + PANEL_WIDTH,
                        "The message leaves the panel: " + text);
            }
        }
        require(chip, look.name() + " shows no chip text with the wide font");
        require(
                message == (look == DONE),
                look.name() + ": the message is wrong with the wide font");
    }

    /**
     * The state that a picture shows.
     *
     * @param name the end of the picture's name
     * @param chip the chip's text
     * @param state the state that the menu gives
     * @param colour the end of the chip's sprite names
     * @param glowSlot the slot with the glow, or {@link #NO_SLOT}
     * @param glow the end of the glow's sprite name, empty for no glow
     * @param approved the state's panel in the approved picture, or null when it has none
     */
    private record Look(
            String name,
            String chip,
            PrintState state,
            String colour,
            int glowSlot,
            String glow,
            @Nullable Panel approved) {}

    /**
     * The corner of a panel in the approved picture, in its pixels.
     *
     * @param left the left edge
     * @param top the top edge
     */
    private record Panel(int left, int top) {}
}
