package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Contents;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggFaces;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.printer.rule.PrinterPose;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * F1.14 P6, P7, P9, P15, P19 and P51: the motion of the Egg Printer and the eggs that it makes.
 *
 * <p>What to look for:
 *
 * <ul>
 *   <li>{@code f114_s8_round_first}, {@code _10}, {@code _50}, {@code _90} and the same four of
 *       {@code f114_s8_rex}: a Brachiosaurus and a Tyrannosaurus egg at the first layer that shows
 *       and at 10, 50 and 90 % of the print. The tip of the needle touches the flat top of the egg
 *       in each picture, with no gap and not inside the shell. The platform is high at the first
 *       layer and lower in each later picture.
 *   <li>{@code f114_s8_cut_at_once} and {@code f114_s8_cut_later}: a print at 50 % that lost its
 *       power, and the same printer 40 ticks later. The platform, the egg, the needle and the rail
 *       are in the same place in both. The lights can differ.
 *   <li>{@code f114_s8_end_<tick>}: the last ticks of a print and those after it. The whole egg
 *       goes down with the platform and never floats over it or sinks into it.
 *   <li>{@code f114_s8_lid_undyed_<n>} and {@code f114_s8_lid_orange_<n>}: one picture for each
 *       tick in which the lid opens and shuts, of a printer with no dye and of one with orange
 *       glass. Each shows one ghost egg, equally solid, and one lid with its panes. No picture is
 *       brighter or darker than the two beside it, and no part is missing. In the undyed series the
 *       block model gives the printer to the renderer and takes it back.
 *   <li>{@code f114_s8_loss_idle_<n>} and {@code f114_s8_loss_printing_<n>}: the 12 ticks after an
 *       idle and a working printer lost their power. The lights go out over the ticks. No stripes
 *       of lit and dark pixels cover the housing (P51, which nobody could show again). The same
 *       names with {@code _built} show the same tick after the client built the chunk again: a
 *       correct one is equal to its partner. A lit part that is only in the first one is old light.
 *   <li>{@code f114_s8_qr_<model>}: the north side of each of the five eggs, level and near. The
 *       code is sharp and square, and the camera of a phone opens https://youtu.be/HuYUoLM8BNA from
 *       the picture.
 *   <li>{@code f114_s8_round_and_velociraptor}: a placed Brachiosaurus egg at the right, clearly
 *       wider and rounder than the Velociraptor's at the left, and nearly as high.
 *   <li>{@code f114_s8_brachiosaurus_baby}: that egg beside a newborn Brachiosaurus, side-on. The
 *       egg is not tiny beside the baby that came out of it.
 * </ul>
 *
 * <p>Code checks, on the corners of the faces that the renderer draws: the top of the printed egg
 * is at the needle's tip and its base on the platform; the needle and the rail sweep over the whole
 * cut face and not past it; nothing moves in the 40 ticks after a power loss; the platform only
 * goes down at the end of a print, with the egg on it; the ghost egg is drawn once in each frame of
 * the lid's move, and the orange glass once; the five eggs have their stamps and the placed
 * Brachiosaurus egg its size. The flash and the stale lights are measured on the pictures, with
 * limits that are guesses until a first run.
 */
public final class EggPrinterPrintClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1280, 960, 2);
    private static final Vec3 LEVEL = new Vec3(0, 0.02, -1);
    private static final MachineDye ORANGE_GLASS = new MachineDye(null, DyeColor.ORANGE);
    private static final double PIXEL = 1 / 16.0;

    /** Where the needle and the top of the platform are at rest, from the master's corner. */
    private static final AABB NEEDLE_AT_REST = new AABB(-0.04, 0.84, 0.49, 0.04, 0.97, 0.51);

    private static final AABB PLATFORM_AT_REST = new AABB(-0.44, 0.218, -0.005, 0.44, 0.2195, 0.88);

    private static final AABB EVERYWHERE = new AABB(-9, -9, -9, 9, 9, 9);
    private static final double RAIL_AT_REST = 0.5;

    /** Between the top of the shut lid, 1.1 blocks high, and that of the open one, about 2. */
    private static final double LID_HALF_UP = 1.4;

    /** A fifth of a pixel of the model. */
    private static final double TOUCH = 0.2 * PIXEL;

    /** The corners this near to the top of the egg belong to the cut face. */
    private static final double FACE_DEPTH = 0.05 * PIXEL;

    private static final double MIN_SWEEP = 0.5 * PIXEL;
    private static final double SAME_PLACE = 1.0e-4;
    private static final int FIRST_LAYER_TIMEOUT_TICKS = 100;

    /** The platform goes up in the first half second of a print. */
    private static final int RISE_TICKS = 10;

    private static final List<Integer> PERCENTS = List.of(10, 50, 90);

    /** A tick of the needle's round at which the needle and the rail are off their middles. */
    private static final int OFF_MIDDLE_TICK = 3;

    private static final int LATER_TICKS = 40;
    private static final int STOP_TIMEOUT_TICKS = 40;
    private static final int BEFORE_END_TICKS = 8;
    private static final int END_TICKS = 32;
    private static final List<Integer> SHOWN_END_TICKS = List.of(6, 8, 12, 16, 20, 32);
    private static final double MIN_DESCENT = 0.6 * PIXEL;
    private static final float NO_BREAK = 1;

    /** The move of the lid is 10 ticks; the server sees the open and the shut screen a bit late. */
    private static final int LID_TICKS = 16;

    /** Until the block model has an undyed printer back and the renderer has let it go. */
    private static final int LID_SHUT_TICKS = 32;

    private static final int LOSS_TICKS = 12;

    /** The largest mean brightness, of 255, by which one frame may stand out. A guess. */
    private static final double MAX_FLASH = 4;

    /** The largest share of pixels that a new build of the chunk may change. A guess. */
    private static final double MAX_STALE_SHARE = 0.005;

    private static final Vec3 EGG_PLACE = StillAnimalScene.SPOT;
    private static final double EGG_SPACING_BLOCKS = 0.6;
    private static final double QR_BOX_BLOCKS = 0.45;
    private static final int BETWEEN_ROCKS_TICKS = 15;

    /** The placed Brachiosaurus egg is 1.5 times as large as its model: 5 px wide, 6.4 px high. */
    private static final double ROUND_WIDTH = 1.5 * 5 * PIXEL;

    private static final double ROUND_HEIGHT = 1.5 * 6.4 * PIXEL;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            try (Restore _ = scene.studio(WINDOW)) {
                Parts parts = findParts(scene);
                showPrint(scene, parts, EntityInit.BRACHIOSAURUS.get(), "round");
                showPrint(scene, parts, EntityInit.TYRANNOSAURUS_REX.get(), "rex");
                cutPower(scene, parts);
                endPrint(scene, parts);
                moveLid(scene, MachineDye.NONE, "undyed");
                moveLid(scene, ORANGE_GLASS, "orange");
                losePower(scene, false);
                losePower(scene, true);
            }
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            showEggs(new StillAnimalScene(context, world));
        }
    }

    /** Finds the needle and the platform on a dyed printer, which the renderer draws at rest. */
    private static Parts findParts(EggPrinterScene scene) {
        scene.loadIdle(true, ORANGE_GLASS);
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.GHOST_VIEW);
        return scene.context.computeOnClient(client -> {
            EggPrinterScene.requireRendererAtRest(client);
            DrawnMachine printer = DrawnMachine.of(client, MASTER);
            Parts parts =
                    new Parts(
                            printer.cornersIn(NEEDLE_AT_REST), printer.cornersIn(PLATFORM_AT_REST));
            require(
                    parts.needle().length > 0 && parts.platform().length > 0,
                    "The model has "
                            + parts.needle().length
                            + " corners of the needle and "
                            + parts.platform().length
                            + " of the platform");
            return parts;
        });
    }

    // The print (P6, P7).

    private static void showPrint(
            EggPrinterScene scene, Parts parts, EntityType<?> species, String name) {
        scene.loadPrint(species, 1, MachineDye.NONE);
        scene.look(EggPrinterScene.CLOSED_BOX, LEVEL);
        try (Restore _ = scene.frames.freeze()) {
            RunClock clock = scene.clock();
            long start = ScreenFrames.runTime(clock, 0);
            long first = firstLayer(scene, start);
            List<Pose> poses = new ArrayList<>();
            poses.add(showMoment(scene, parts, "f114_s8_" + name + "_first", start, first));
            for (int percent : PERCENTS) {
                long time = ScreenFrames.runTime(clock, percent);
                poses.add(showMoment(scene, parts, "f114_s8_" + name + "_" + percent, start, time));
            }
            for (int i = 1; i < poses.size(); i++) {
                require(
                        poses.get(i).platformTop() < poses.get(i - 1).platformTop(),
                        "The platform does not go down while the egg grows: " + poses);
            }
        }
    }

    /** Returns the game time of the first frame that shows a layer; none may show in the rise. */
    private static long firstLayer(EggPrinterScene scene, long start) {
        for (long time = start + 1; time < start + FIRST_LAYER_TIMEOUT_TICKS; time++) {
            long shown = time;
            boolean isDrawn =
                    scene.context.computeOnClient(client -> {
                        ClientTime.set(client.level, shown - 1);
                        return !Pictures.submittedItemCorners(client, MASTER).isEmpty();
                    });
            if (isDrawn) {
                require(time >= start + RISE_TICKS, "A layer shows before the platform is up");
                return time;
            }
        }
        throw new IllegalStateException("No layer shows in " + FIRST_LAYER_TIMEOUT_TICKS);
    }

    /**
     * Saves the picture of a frame and requires the egg between the platform and the needle's tip.
     * Then follows one round of the needle, which must reach the sides of the cut face.
     */
    private static Pose showMoment(
            EggPrinterScene scene, Parts parts, String name, long start, long time) {
        scene.pictureAt(name, time);
        Pose shown = poseAt(scene, parts, time);
        shown.requireEggUnderNeedle(name);
        double across = 0;
        double along = 0;
        // The drawn print never goes a few ticks back, so the round comes after the picture.
        for (int tick = 0; tick < PrinterPose.RASTER_X_PERIOD_TICKS; tick++) {
            Pose pose = poseAt(scene, parts, time + tick);
            pose.requireEggUnderNeedle(name + " + " + tick);
            across = Math.max(across, Math.abs(pose.needleX()));
            along = Math.max(along, Math.abs(pose.railZ()));
        }
        AABB face = shown.cutFace();
        require(
                near(across, Math.max(face.getXsize() / 2, MIN_SWEEP), TOUCH)
                        && near(along, Math.max(face.getZsize() / 2, MIN_SWEEP), TOUCH),
                String.format(
                        Locale.ROOT,
                        "%s, tick %d: the needle reaches %.4f across and %.4f along, the cut face"
                                + " is %.4f by %.4f",
                        name,
                        time - start,
                        across,
                        along,
                        face.getXsize(),
                        face.getZsize()));
        return shown;
    }

    private static boolean near(double found, double wanted, double tolerance) {
        return Math.abs(found - wanted) <= tolerance;
    }

    private static Pose poseAt(EggPrinterScene scene, Parts parts, long shownTime) {
        return scene.context.computeOnClient(client -> {
            ClientTime.set(client.level, shownTime - 1);
            return Pose.of(client, parts);
        });
    }

    // The power loss in a print (P7).

    private static void cutPower(EggPrinterScene scene, Parts parts) {
        scene.loadPrint(
                EntityInit.BRACHIOSAURUS.get(), EggPrinterScene.PRINT_TICKS / 2, MachineDye.NONE);
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.ABOVE);
        try (Restore _ = scene.frames.freeze()) {
            scene.change(ProcessorScene::charge);
            int progress =
                    scene.world
                            .getServer()
                            .computeOnServer(server ->
                                    EggPrinterFixtures.progress(
                                            EggPrinterScene.printer(server.overworld())));
            int round = PrinterPose.RASTER_X_PERIOD_TICKS;
            scene.frames.step(Math.floorMod(OFF_MIDDLE_TICK - progress, round) + round);
            scene.change(printer -> printer.getEnergyStorage().setEnergy(0));
            scene.frames.stepUntil(machine -> !machine.isActive(), STOP_TIMEOUT_TICKS, "The stop");
            awaitServerClock(scene);
            Pose stopped = poseNow(scene, parts);
            scene.picture("f114_s8_cut_at_once");
            require(
                    stopped.egg() != null
                            && Math.abs(stopped.needleX()) > MIN_SWEEP / 2
                            && Math.abs(stopped.railZ()) > MIN_SWEEP / 2,
                    "The print did not stop in the middle of the needle's way: " + stopped);
            scene.frames.step(LATER_TICKS);
            awaitServerClock(scene);
            Pose later = poseNow(scene, parts);
            scene.picture("f114_s8_cut_later");
            require(
                    stopped.isAt(later),
                    "In the dark the printer moved from " + stopped + " to " + later);
        }
    }

    /** Waits until the client has the server's clock of the print, and shows the server's time. */
    private static void awaitServerClock(EggPrinterScene scene) {
        // A change of the clock goes out two ticks after it.
        scene.frames.step(MachineBlockEntity.SYNC_DELAY_TICKS);
        RunClock clock =
                scene.world
                        .getServer()
                        .computeOnServer(
                                server -> EggPrinterScene.printer(server.overworld()).clock(0));
        scene.await(printer -> printer.clock(0).equals(clock));
        scene.frames.restoreClock();
    }

    private static Pose poseNow(EggPrinterScene scene, Parts parts) {
        return scene.context.computeOnClient(client -> Pose.of(client, parts));
    }

    // The end of a print (P7).

    private static void endPrint(EggPrinterScene scene, Parts parts) {
        scene.loadIdle(true, MachineDye.NONE);
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.FRONT);
        try (Restore _ = scene.frames.freeze()) {
            int progress = EggPrinterScene.PRINT_TICKS - BEFORE_END_TICKS;
            scene.load(Contents.print(EntityInit.BRACHIOSAURUS.get(), progress), NO_BREAK);
            // The client gets the print two ticks after its first paid tick.
            int synced = MachineBlockEntity.SYNC_DELAY_TICKS + 2;
            scene.frames.step(synced);
            scene.await(printer -> printer.eggShow() == EggShow.PRINTING);
            scene.frames.restoreClock();
            Pose first = poseNow(scene, parts);
            Pose before = first;
            for (int tick = synced + 1; tick <= END_TICKS; tick++) {
                scene.frames.step(1);
                Pose pose = poseNow(scene, parts);
                pose.requireEggOnPlatform("The end of the print, tick " + tick);
                require(
                        pose.platformTop() <= before.platformTop() + SAME_PLACE,
                        "The platform goes up again at tick " + tick + ", " + before + ", " + pose);
                before = pose;
                if (SHOWN_END_TICKS.contains(tick)) {
                    scene.picture(String.format(Locale.ROOT, "f114_s8_end_%02d", tick));
                }
            }
            scene.await(printer -> printer.eggShow() == EggShow.READY);
            require(
                    first.platformTop() - before.platformTop() >= MIN_DESCENT,
                    "The finished egg did not go down, from " + first + " to " + before);
        }
    }

    // The lid (P19).

    /** Opens and shuts the screen of an idle printer, with a picture in each tick of both moves. */
    private static void moveLid(EggPrinterScene scene, MachineDye dye, String name) {
        scene.loadIdle(true, dye);
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.GHOST_VIEW);
        int faces = scene.context.computeOnClient(EggPrinterScene::ghostFaces);
        String prefix = "f114_s8_lid_" + name;
        FlashMeter flash = flashMeter(scene, EggPrinterScene.OPEN_BOX);
        try (Restore _ = scene.frames.freeze();
                Restore _ = scene.hiddenHud()) {
            require(modelTop(scene) < LID_HALF_UP, "The lid is open before the screen");
            double open;
            try (Restore _ = scene.openBehindWorld()) {
                followLid(scene, 0, LID_TICKS, faces, prefix, flash, dye);
                open = modelTop(scene);
            }
            followLid(scene, LID_TICKS, LID_TICKS + LID_SHUT_TICKS, faces, prefix, flash, dye);
            require(
                    open > LID_HALF_UP && modelTop(scene) < LID_HALF_UP,
                    "The lid did not open and shut: " + open + ", then " + modelTop(scene));
        }
        if (dye.isNone()) {
            scene.awaitBlockModel();
        } else {
            scene.context.runOnClient(EggPrinterScene::requireRendererAtRest);
        }
    }

    /** Returns the height of the model that the renderer draws; 0 when the block model shows it. */
    private static double modelTop(EggPrinterScene scene) {
        return scene.context.computeOnClient(client -> {
            if (!Pictures.rendererDrawsBody(client, MASTER)) {
                return 0.0;
            }
            DrawnMachine printer = DrawnMachine.of(client, MASTER);
            return printer.box(printer.cornersIn(EVERYWHERE)).maxY;
        });
    }

    private static void followLid(
            EggPrinterScene scene,
            int from,
            int to,
            int faces,
            String prefix,
            FlashMeter flash,
            MachineDye dye) {
        for (int tick = from; tick < to; tick++) {
            String name = String.format(Locale.ROOT, "%s_%02d", prefix, tick);
            scene.context.runOnClient(client -> checkLidFrame(client, name, dye, faces));
            flash.add(name, Pictures.read(scene.processor.capture(name)));
            scene.frames.step(1);
        }
    }

    private static void checkLidFrame(Minecraft client, String name, MachineDye dye, int faces) {
        var printer = EggPrinterScene.printer(client.level);
        require(printer.isPowered(), name + " lost power");
        require(printer.dye().equals(dye), name + " expected " + dye + ", got " + printer.dye());
        if (!dye.isNone()) {
            require(
                    EggPrinterScene.animated(printer) && Pictures.rendererDrawsBody(client, MASTER),
                    name + " lost the dyed body");
        }
        int ghost = EggPrinterScene.ghostFaces(client);
        require(ghost == faces, name + ": the ghost has " + ghost + " faces, not " + faces);
        int glass = DrawnMachine.of(client, MASTER).passes("egg_printer_glass_mask");
        require(
                glass == (dye.equals(ORANGE_GLASS) ? 1 : 0),
                name + ": the coloured glass is drawn " + glass + " times");
    }

    private static FlashMeter flashMeter(EggPrinterScene scene, AABB box) {
        return new FlashMeter("Egg Printer", scene.boxOf(box), MAX_FLASH);
    }

    // The lights of a power loss (P51).

    /**
     * Follows an undyed printer for the ticks after a power loss. Each frame is taken twice, the
     * second time after the client has built the chunk again, so an old lit block model that shows
     * through the renderer's dark one changes between the two.
     */
    private static void losePower(EggPrinterScene scene, boolean isPrinting) {
        String name = "f114_s8_loss_" + (isPrinting ? "printing" : "idle");
        if (isPrinting) {
            int half = EggPrinterScene.PRINT_TICKS / 2;
            scene.loadPrint(EntityInit.GALLIMIMUS.get(), half, MachineDye.NONE);
        } else {
            scene.loadIdle(true, MachineDye.NONE);
        }
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.FRONT);
        PixelBox box = scene.boxOf(EggPrinterScene.CLOSED_BOX);
        FlashMeter flash = flashMeter(scene, EggPrinterScene.CLOSED_BOX);
        try (Restore _ = scene.frames.freeze();
                Restore _ = scene.hiddenHud()) {
            scene.change(printer -> printer.getEnergyStorage().setEnergy(0));
            scene.frames.stepUntil(machine -> !machine.isPowered(), STOP_TIMEOUT_TICKS, name);
            for (int tick = 0; tick < LOSS_TICKS; tick++) {
                String picture = String.format(Locale.ROOT, "%s_%02d", name, tick);
                BufferedImage now = Pictures.read(scene.processor.capture(picture));
                scene.settleChunks();
                BufferedImage built = Pictures.read(scene.processor.capture(picture + "_built"));
                Difference stale = Difference.of(now, built, box);
                EggPrinterScene.checkGuessedLimit(
                        stale.changedShare() <= MAX_STALE_SHARE,
                        picture + ": a new build of the chunk changes it, " + stale);
                flash.add(picture, built);
                scene.frames.step(1);
            }
            scene.await(printer -> !printer.isPowered());
        }
    }

    // The eggs (P9, P15).

    private static void showEggs(StillAnimalScene animals) {
        EggScene scene = animals.eggs;
        try (Restore _ = scene.processor.window(WINDOW);
                Restore _ = scene.narrowView()) {
            for (Species species : Species.FIVE_MODELS) {
                showCode(scene, species);
            }
            Vec3 aside = EGG_PLACE.add(EGG_SPACING_BLOCKS, 0, 0);
            Egg round = scene.place(Species.BRACHIOSAURUS, EGG_PLACE);
            Egg small = scene.place(Species.VELOCIRAPTOR, aside);
            // A rock turns the egg by up to 3.4 degrees, and its box grows with that.
            standStill(scene, List.of(round, small));
            Map<Egg, AABB> shells =
                    scene.context.computeOnClient(client ->
                            Map.of(round, shell(client, round), small, shell(client, small)));
            AABB large = shells.get(round);
            require(
                    near(large.getXsize(), ROUND_WIDTH, TOUCH)
                            && near(large.getZsize(), ROUND_WIDTH, TOUCH)
                            && near(large.getYsize(), ROUND_HEIGHT, TOUCH)
                            && large.getXsize() > shells.get(small).getXsize(),
                    "The placed eggs are " + shells);
            scene.look(EggScene.rowBox(EGG_PLACE.lerp(aside, 0.5), 2, EGG_SPACING_BLOCKS), LEVEL);
            scene.picture("f114_s8_round_and_velociraptor");
            scene.clear();
            showBaby(animals);
        }
    }

    /** Stops the ticks between two rocks of the eggs, so that they stand upright. */
    private static void standStill(EggScene scene, List<Egg> eggs) {
        scene.freeze();
        scene.setStage(eggs, 0, BETWEEN_ROCKS_TICKS);
    }

    private static AABB shell(Minecraft client, Egg egg) {
        return EggFaces.of(client, egg).box(egg.sprite("shell"));
    }

    /** One egg from the side of its stamp, so near that the code can be read from the picture. */
    private static void showCode(EggScene scene, Species species) {
        Egg egg = scene.place(species, EGG_PLACE);
        standStill(scene, List.of(egg));
        EggFaces faces = scene.faces(List.of(egg)).getFirst();
        faces.requireStampOnShell();
        double middle = faces.box(egg.sprite("stamp")).getCenter().y;
        Vec3 centre = EGG_PLACE.add(0, middle, 0);
        AABB code = AABB.ofSize(centre, QR_BOX_BLOCKS, QR_BOX_BLOCKS, QR_BOX_BLOCKS);
        scene.look(code, new Vec3(0, 0, -1));
        // "item/egg/round_stamp" gives the model's name.
        String stamp = egg.sprite("stamp").getPath();
        String model = stamp.substring(stamp.lastIndexOf('/') + 1).replace("_stamp", "");
        scene.picture("f114_s8_qr_" + model);
        scene.clear();
    }

    private static void showBaby(StillAnimalScene animals) {
        EggScene scene = animals.eggs;
        Egg egg = scene.place(Species.BRACHIOSAURUS, EGG_PLACE);
        UUID baby = animals.spawn(Body.BRACHIOSAURUS, 0, EGG_PLACE.add(0, 0, 1));
        // The baby stands behind the egg and moves aside by half of its own length.
        double length =
                animals.onClient(
                        baby,
                        (client, animal) ->
                                (double) animal.modelBounds().width() * animal.scaleFactor());
        double height =
                animals.onClient(
                        baby,
                        (client, animal) ->
                                (double) animal.modelBounds().height() * animal.scaleFactor());
        Vec3 place = EGG_PLACE.add(EGG_SPACING_BLOCKS + length / 2, 0, 0);
        animals.change(baby, animal -> animal.setPos(place));
        scene.context.waitFor(client ->
                EggScene.dinosaur(client.level, baby).position().distanceTo(place)
                        < EggScene.PLACE_TOLERANCE);
        AABB shown =
                new AABB(
                        EGG_PLACE.add(-EGG_SPACING_BLOCKS / 2, 0, -length / 4),
                        place.add(length / 2, Math.max(height, ROUND_HEIGHT), length / 4));
        scene.look(shown, EggScene.FRONT);
        standStill(scene, List.of(egg));
        BakedSkins.await(scene.context, baby);
        String name = "f114_s8_brachiosaurus_baby";
        ClientGameTestScreenshots.requireEntityInView(scene.context, egg.id(), name);
        ClientGameTestScreenshots.requireEntityInView(scene.context, baby, name);
        require(
                animals.onClient(baby, (client, animal) -> animal.isBaby()),
                "The animal beside the egg is no baby");
        scene.picture(name);
        scene.clear();
    }

    /**
     * The corners of two moving parts in the list of the model's corners.
     *
     * @param needle the corners of the needle
     * @param platform the corners of the platform's upper side
     */
    private record Parts(int[] needle, int[] platform) {}

    /**
     * What one frame draws, in blocks from the corner of the master's block.
     *
     * @param needle the box of the needle
     * @param platformTop the height of the platform's upper side
     * @param egg the box of the egg, or null with no egg
     * @param cutFace the box of the corners at the top of the egg, or null with no egg
     */
    private record Pose(
            AABB needle, double platformTop, @Nullable AABB egg, @Nullable AABB cutFace) {
        static Pose of(Minecraft client, Parts parts) {
            DrawnMachine printer = DrawnMachine.of(client, MASTER);
            AABB needle = printer.box(parts.needle());
            double platformTop = printer.box(parts.platform()).maxY;
            List<Vec3> corners = Pictures.submittedItemCorners(client, MASTER);
            if (corners.isEmpty()) {
                return new Pose(needle, platformTop, null, null);
            }
            AABB egg = DrawnMachine.around(corners);
            List<Vec3> top =
                    corners.stream().filter(corner -> corner.y >= egg.maxY - FACE_DEPTH).toList();
            return new Pose(needle, platformTop, egg, DrawnMachine.around(top));
        }

        double needleX() {
            return this.needle.getCenter().x;
        }

        double railZ() {
            return this.needle.getCenter().z - RAIL_AT_REST;
        }

        void requireEggOnPlatform(String when) {
            require(this.egg != null, when + ": no egg shows");
            require(
                    near(this.egg.minY, this.platformTop, TOUCH),
                    when + ": the egg does not stand on the platform, " + this);
        }

        void requireEggUnderNeedle(String when) {
            requireEggOnPlatform(when);
            require(
                    near(this.egg.maxY, this.needle.minY, TOUCH),
                    when + ": the top of the egg is not at the needle's tip, " + this);
        }

        /** Returns true when the parts and the egg are in the same places. */
        boolean isAt(Pose other) {
            return isSame(this.needle, other.needle)
                    && near(this.platformTop, other.platformTop, SAME_PLACE)
                    && this.egg != null
                    && other.egg != null
                    && isSame(this.egg, other.egg);
        }

        private static boolean isSame(AABB first, AABB second) {
            return first.getMinPosition().distanceTo(second.getMinPosition()) < SAME_PLACE
                    && first.getMaxPosition().distanceTo(second.getMaxPosition()) < SAME_PLACE;
        }
    }
}
