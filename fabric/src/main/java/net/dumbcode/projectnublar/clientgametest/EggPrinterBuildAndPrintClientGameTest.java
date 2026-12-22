package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Contents;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.PrinterPose;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.7 P2. The Egg Printer in the world: its build, its prints, its lid, its ghost egg and the
 * sound of its work. The HUD, the hover box and the status panel are hidden, and each printer has
 * its state from its save data ({@link EggPrinterScene#load}).
 *
 * <p>What to look for:
 *
 * <ul>
 *   <li>{@code f17_p02_parts_<mask>_front} and {@code _back}: the base alone (1), then with the
 *       needle on its rail (3), the platform (7) and the body with the lid (15). The copper cable
 *       port shows only with the body. {@code f17_p02_sheet_port}: the approved back with its port,
 *       and the game's.
 *   <li>{@code f17_p02_gallimimus_0}, {@code _40}, {@code _100}: no egg, then an egg on the
 *       platform with a flat cream top, then a whole egg; the needle is over it.
 *   <li>{@code f17_p02_sheet_tyrannosaurus}: the middle column of the approved sheet, and the
 *       game's Tyrannosaurus egg at 100 %: the egg is under the needle and stays in the printer.
 *       {@code f17_p02_tyrannosaurus_99} shows the flat cream top just before the end.
 *   <li>{@code f17_p02_needle_a} and {@code _b}: 5 ticks apart; the needle is at one side, then in
 *       the middle, and the rail has moved to the front or the back.
 *   <li>{@code f17_p02_lid_egg}: the lid stands 60 degrees open over a waiting egg. {@code
 *       f17_p02_lid_screen}: the same lid over the ghost egg while a player has the screen open.
 *   <li>{@code f17_p02_sheet_ghost}: the approved ghost egg (its middle picture, 35 %) and the
 *       game's. {@code f17_p02_ghost_steep}: from steep above. On all its faces the ghost is
 *       equally solid; only a thin ring at its shoulder and a thin line at its foot are denser.
 *   <li>{@code f17_p02_pair_front} and {@code _above}: the idle printer as the block model on the
 *       left and drawn by the renderer at rest on the right: body, shut lid, rails, needle, port,
 *       both side handles and ghost are equal.
 *   <li>{@code f17_p02_ghost_open_1} to {@code _3} and {@code _shut_1} to {@code _3}: the first
 *       ticks after the block model gives the printer to the renderer and after it takes it back.
 *       The ghost may be missing or drawn twice here. {@code f17_p02_ghost_change.txt} has a line
 *       for each. In {@code _open_settled} and {@code _shut_settled} there is exactly one ghost.
 * </ul>
 *
 * <p>Code checks, besides the pairs of {@link EggPrinterScene#comparePair}: the port's copper with
 * the body only; the egg's sprites and its growth; the needle's move; the two lids; one ghost after
 * each change (the picture stays the same when the client builds every chunk section again); the
 * print sound starts once with the work, still plays 60 ticks later and stops with the print.
 */
public final class EggPrinterBuildAndPrintClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1280, 960, 2);
    private static final Vec3 LEVEL = new Vec3(0, 0.02, -1);
    private static final Vec3 STEEP = new Vec3(0, 3, -1);

    /** The parts masks of a build in the order of the parts: base, needle, platform, body. */
    private static final int[] BUILD_MASKS = {1, 3, 7, 15};

    /** The least red over blue of the port's copper; the body around it is a cold grey. */
    private static final int COPPER_WARMTH = 40;

    private static final Identifier PRINT_CAP = Constants.modLoc("item/egg/print_cap");
    private static final int NEEDLE_STEP_TICKS = 5;

    /** The lid's front window and the needle's way behind it. */
    private static final AABB NEEDLE_ROOM = new AABB(-0.4, 0.8, 0.1, 0.4, 1, 0.8).move(MASTER);

    private static final int MIN_NEEDLE_PIXELS = 50;
    private static final int LID_TICKS = 12;
    private static final int CHANGE_TIMEOUT_TICKS = 40;
    private static final int FIRST_TICKS = 3;
    private static final int SOUND_TIMEOUT_TICKS = 60;
    private static final int SOUND_HOLD_TICKS = 60;

    /** The approved picture of the back with the cable port, right of the back without it. */
    private static final PixelBox PORT_TILE = new PixelBox(812, 0, 1612, 636);

    /** The approved ghost egg, 35 % solid, between those of 20 and 50 %. */
    private static final PixelBox GHOST_TILE = new PixelBox(672, 0, 1332, 720);

    /** The approved Tyrannosaurus egg at 83 % of its size, between two that were not picked. */
    private static final PixelBox REX_COLUMN = new PixelBox(912, 0, 1811, 1190);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            try (Restore _ = scene.studio(WINDOW)) {
                showBuild(scene);
                showGallimimus(scene);
                showTyrannosaurus(scene);
                showLids(scene);
                showGhost(scene);
                scene.comparePair("f17_p02", MachineDye.NONE);
                followGhost(scene);
                listenToPrint(scene);
            }
        }
    }

    private static void showBuild(EggPrinterScene scene) {
        // The finished printer has power, as in the approved picture of its back.
        scene.change(ProcessorScene::charge);
        for (int mask : BUILD_MASKS) {
            scene.world
                    .getServer()
                    .runOnServer(server -> {
                        var level = server.overworld();
                        level.setBlockAndUpdate(
                                MASTER,
                                level.getBlockState(MASTER).setValue(MachineBlock.PARTS, mask));
                    });
            Fixture.waitForMachine(scene.context, MASTER, EggPrinterFixtures.block(), mask);
            boolean finished = mask == BUILD_MASKS[BUILD_MASKS.length - 1];
            if (finished) {
                scene.await(printer ->
                        !EggPrinterScene.animated(printer)
                                && printer.getBlockState().getValue(MachineBlock.POWERED));
            }
            scene.settleChunks();
            scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.FRONT);
            scene.picture("f17_p02_parts_" + mask + "_front");
            scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.BACK);
            Path back = scene.picture("f17_p02_parts_" + mask + "_back");
            int port = scene.colourAt(Pictures.read(back), EggPrinterScene.PORT_COPPER);
            int warmth = ((port >> 16) & 0xFF) - (port & 0xFF);
            EggPrinterScene.checkGuessedLimit(
                    finished == (warmth >= COPPER_WARMTH),
                    "Parts "
                            + mask
                            + ": the place of the port is red over blue by "
                            + warmth
                            + ", copper from "
                            + COPPER_WARMTH);
            if (finished) {
                sheet(
                        back,
                        "f17_p02_sheet_port",
                        "2026-12-21-egg-printer-cable-port.png",
                        PORT_TILE);
            }
        }
    }

    /** Saves a part of an approved picture beside the game's picture. */
    private static void sheet(Path picture, String name, String mockUp, PixelBox part) {
        BufferedImage approved =
                PictureSheet.mockUp(picture, mockUp)
                        .getSubimage(
                                part.left(),
                                part.top(),
                                part.right() - part.left(),
                                part.bottom() - part.top());
        PictureSheet.beside(picture, name, approved, Pictures.read(picture));
    }

    private static void showGallimimus(EggPrinterScene scene) {
        scene.loadPrint(EntityInit.GALLIMIMUS.get(), 1, MachineDye.NONE);
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.ABOVE);
        try (Restore _ = scene.frames.freeze()) {
            RunClock clock = scene.clock();
            long start = ScreenFrames.runTime(clock, 0);
            require(sprites(scene, start).isEmpty(), "An egg shows at 0 %");
            scene.pictureAt("f17_p02_gallimimus_0", start);

            long part = ScreenFrames.runTime(clock, 40);
            require(
                    sprites(scene, part).contains(PRINT_CAP),
                    "The part-printed egg has no flat top: " + sprites(scene, part));
            int partHeight = eggHeight(scene, part);
            scene.pictureAt("f17_p02_gallimimus_40", part);

            long end = ScreenFrames.runTime(clock, 100);
            int wholeHeight = eggHeight(scene, end);
            require(
                    wholeHeight > partHeight,
                    "The egg did not grow: " + partHeight + " then " + wholeHeight + " pixels");
            scene.pictureAt("f17_p02_gallimimus_100", end);
            showNeedle(scene, part);
        }
    }

    private static Set<Identifier> sprites(EggPrinterScene scene, long shownTime) {
        return scene.context.computeOnClient(client -> {
            client.level.setTimeFromServer(shownTime - 1);
            return Pictures.submittedItemSprites(client, MASTER);
        });
    }

    private static int eggHeight(EggPrinterScene scene, long shownTime) {
        return scene.context.computeOnClient(client -> {
            client.level.setTimeFromServer(shownTime - 1);
            PixelBox egg =
                    Pictures.submittedItemBox(
                            client,
                            MASTER,
                            client.getWindow().getWidth(),
                            client.getWindow().getHeight());
            return egg.bottom() - egg.top();
        });
    }

    /** Two frames of the frozen print: the needle at one side, then 5 ticks later in the middle. */
    private static void showNeedle(EggPrinterScene scene, long after) {
        long side =
                Math.ceilDiv(after, PrinterPose.RASTER_X_PERIOD_TICKS)
                                * PrinterPose.RASTER_X_PERIOD_TICKS
                        + NEEDLE_STEP_TICKS;
        Path first = scene.pictureAt("f17_p02_needle_a", side);
        Path second = scene.pictureAt("f17_p02_needle_b", side + NEEDLE_STEP_TICKS);
        PixelBox room = scene.boxOf(NEEDLE_ROOM);
        long moved =
                Pictures.changedPixels(Pictures.read(first), Pictures.read(second)).stream()
                        .filter(room::contains)
                        .count();
        EggPrinterScene.checkGuessedLimit(
                moved >= MIN_NEEDLE_PIXELS,
                "The needle and its rail moved "
                        + moved
                        + " pixels in 5 ticks, at least "
                        + MIN_NEEDLE_PIXELS);
    }

    private static void showTyrannosaurus(EggPrinterScene scene) {
        scene.loadPrint(EntityInit.TYRANNOSAURUS_REX.get(), 1, MachineDye.NONE);
        scene.look(EggPrinterScene.CLOSED_BOX, LEVEL);
        try (Restore _ = scene.frames.freeze()) {
            RunClock clock = scene.clock();
            long almost = ScreenFrames.runTime(clock, 99);
            require(
                    sprites(scene, almost).contains(PRINT_CAP),
                    "The Tyrannosaurus egg has no flat top at 99 %");
            scene.pictureAt("f17_p02_tyrannosaurus_99", almost);
            Path whole =
                    scene.pictureAt("f17_p02_tyrannosaurus_100", ScreenFrames.runTime(clock, 100));
            sheet(
                    whole,
                    "f17_p02_sheet_tyrannosaurus",
                    "2026-12-21-egg-printer-tyrannosaurus-egg.png",
                    REX_COLUMN);
        }
    }

    private static void showLids(EggPrinterScene scene) {
        scene.loadEgg(EntityInit.GALLIMIMUS.get(), MachineDye.NONE);
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.SHEET);
        scene.awaitOpenLid();
        scene.picture("f17_p02_lid_egg");

        scene.loadIdle(true, MachineDye.NONE);
        try (Restore _ = scene.openBehindWorld()) {
            scene.awaitOpenLid();
            scene.picture("f17_p02_lid_screen");
        }
        scene.await(printer -> !EggPrinterScene.animated(printer));
    }

    private static void showGhost(EggPrinterScene scene) {
        scene.loadIdle(true, MachineDye.NONE);
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.GHOST_VIEW);
        scene.context.runOnClient(EggPrinterScene::requireBlockModel);
        Path picture = scene.picture("f17_p02_ghost_idle");
        sheet(picture, "f17_p02_sheet_ghost", "2026-12-21-egg-printer-ghost-egg.png", GHOST_TILE);
        scene.look(EggPrinterScene.CLOSED_BOX, STEEP);
        scene.picture("f17_p02_ghost_steep");
    }

    /**
     * Follows the ghost from the block model to the renderer, when a player opens the screen of the
     * idle printer, and back, when the lid has shut again. The world is stopped and runs one tick
     * at a time, so that the pictures show the first ticks after each change.
     */
    private static void followGhost(EggPrinterScene scene) {
        scene.loadIdle(true, MachineDye.NONE);
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.FRONT);
        Path before = scene.picture("f17_p02_ghost_before");
        List<String> notes = new ArrayList<>();
        try (Restore _ = scene.frames.freeze();
                Restore _ = scene.hiddenHud()) {
            Path opened;
            try (Restore _ = scene.openBehindWorld()) {
                stepUntilAnimated(scene, true);
                firstTicks(scene, "open", notes);
                scene.frames.step(LID_TICKS);
                opened = settled(scene, "open", notes);
                scene.context.runOnClient(client ->
                        require(
                                Pictures.submittedItemSprites(client, MASTER)
                                        .equals(Set.of(EggPrinterScene.GHOST_SPRITE)),
                                "The renderer does not draw the ghost under the open lid"));
            }
            stepUntilAnimated(scene, false);
            firstTicks(scene, "shut", notes);
            // The renderer draws on for the handover ticks after the block model is back.
            scene.frames.step(FIRST_TICKS);
            Path shut = settled(scene, "shut", notes);
            scene.context.runOnClient(EggPrinterScene::requireBlockModel);
            scene.compare("the ghost before and after the screen", before, shut);
            PictureSheet.notes(opened, "f17_p02_ghost_change", notes);
        }
    }

    private static void stepUntilAnimated(EggPrinterScene scene, boolean animated) {
        scene.frames.stepUntil(
                machine -> machine.getBlockState().getValue(MachineBlock.ANIMATED) == animated,
                CHANGE_TIMEOUT_TICKS,
                "The change to " + (animated ? "the renderer" : "the block model"));
        scene.await(printer -> EggPrinterScene.animated(printer) == animated);
    }

    /** Pictures of the first ticks after a change, with no wait for the chunk sections. */
    private static void firstTicks(EggPrinterScene scene, String change, List<String> notes) {
        for (int tick = 1; tick <= FIRST_TICKS; tick++) {
            String name = "f17_p02_ghost_" + change + "_" + tick;
            notes.add(name + ": " + scene.context.computeOnClient(client -> drawers(client)));
            scene.processor.capture(name);
            scene.frames.step(1);
        }
    }

    /**
     * Waits for the chunk sections and takes the picture that must show one ghost: it stays the
     * same after the client has built every section again, so no old block model is left in it.
     */
    private static Path settled(EggPrinterScene scene, String change, List<String> notes) {
        scene.settleChunks();
        String name = "f17_p02_ghost_" + change + "_settled";
        Path picture = scene.processor.capture(name);
        notes.add(name + ": " + scene.context.computeOnClient(client -> drawers(client)));
        scene.context.runOnClient(client -> client.levelExtractor.allChanged());
        scene.settleChunks();
        Path rebuilt = scene.processor.capture(name + "_rebuilt");
        scene.compare("the ghost after the " + change + " change", picture, rebuilt);
        return picture;
    }

    /** Says who draws the ghost in the frame that the client would draw now. */
    private static String drawers(Minecraft client) {
        boolean renderer =
                Pictures.submittedItemSprites(client, MASTER)
                        .contains(EggPrinterScene.GHOST_SPRITE);
        boolean animated = EggPrinterScene.animated(EggPrinterScene.printer(client.level));
        boolean built = client.levelRenderer.hasRenderedAllSections();
        return "the renderer draws "
                + (renderer ? "one ghost" : "no ghost")
                + "; the block state asks for "
                + (animated ? "no ghost" : "one ghost")
                + " in the chunk section, which is "
                + (built ? "built" : "still in the build queue");
    }

    private static void listenToPrint(EggPrinterScene scene) {
        scene.loadIdle(true, MachineDye.NONE);
        scene.placeSource();
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.FRONT);
        try (PrintSound sound = new PrintSound(scene)) {
            scene.load(Contents.print(EntityInit.GALLIMIMUS.get(), 0));
            scene.context.waitFor(client -> sound.playing(client), SOUND_TIMEOUT_TICKS);
            scene.context.waitTicks(SOUND_HOLD_TICKS);
            scene.context.runOnClient(client ->
                    require(
                            sound.playing(client) && sound.plays.size() == 1,
                            "After 60 ticks the print sound plays: "
                                    + sound.playing(client)
                                    + ", with "
                                    + sound.plays.size()
                                    + " starts"));
            scene.change(
                    printer -> printer.setItem(EggPrinterMachine.SLOT_SYRINGE, ItemStack.EMPTY));
            scene.context.waitFor(client -> !sound.playing(client), SOUND_TIMEOUT_TICKS);
            scene.context.runOnClient(client ->
                    require(sound.plays.size() == 1, "The print sound started again at the end"));
        }
        scene.removeSource();
    }

    /** Keeps every start of the print sound that the client's sound engine gets. */
    private static final class PrintSound implements SoundEventListener, AutoCloseable {
        private final EggPrinterScene scene;
        private final Identifier print = SoundInit.EGG_PRINTER_PRINT.get().location();
        private final List<SoundInstance> plays = new ArrayList<>();
        private boolean hears;

        /** Starts to listen; fails when the game has no sound device and so plays no sound. */
        PrintSound(EggPrinterScene scene) {
            this.scene = scene;
            scene.context.runOnClient(client -> {
                client.getSoundManager().addListener(this);
                client.getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
                require(this.hears, "The game started no sound engine");
            });
        }

        @Override
        public void onPlaySound(SoundInstance sound, WeighedSoundEvents event, float range) {
            this.hears = true;
            if (sound.getIdentifier().equals(this.print)) {
                this.plays.add(sound);
            }
        }

        /** Returns true while the last started print sound plays. Client thread only. */
        boolean playing(Minecraft client) {
            return !this.plays.isEmpty() && client.getSoundManager().isActive(this.plays.getLast());
        }

        @Override
        public void close() {
            this.scene.context.runOnClient(client -> client.getSoundManager().removeListener(this));
        }
    }
}
