package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.clientgametest.BonePose.Step;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.PlacedEggOpeningClientGameTest.Opening;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.printer.rule.Blend;
import net.dumbcode.projectnublar.printer.rule.PrinterPose;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Lines D6 and E1 of the 0.0.34 checklist, tick by tick in a stopped world: the ghost egg while the
 * lid of a dyed Egg Printer moves, and the last ticks of a hatch. Both ask a person for an opinion,
 * so the scene measures and shows, and fails only when the thing to judge is not there.
 *
 * <p>In each strip the first frame is at the top left, and the frames run to the right, row by row.
 *
 * <ul>
 *   <li>{@code w34_d6_orange}, {@code w34_d6_blue} and {@code w34_d6_clear} (no dye, to compare
 *       with): the idle Egg Printer with its see-through ghost egg on the platform. First the lid
 *       is shut, then it goes up in even steps, stands open, and goes down again. The ghost egg is
 *       there once in every frame and keeps its shade. Up to 30 degrees the solid front bar of the
 *       lid passes in front of the egg, and up to 18 degrees the coloured pane does; that is no
 *       fault. The log compares each dyed frame with the undyed one of the same lid angle, and
 *       takes the largest step of the shade only from 36 degrees up, where the lid is clear of the
 *       egg.
 *   <li>{@code w34_e1_velociraptor} and {@code w34_e1_brachiosaurus}: nine ticks of a hatch, from 4
 *       ticks before the end of the climb to 4 after it. The baby stands up out of the open shell.
 *       From one frame to the next it must not jump to another place, turn round or change its size
 *       at once. The log gives for each tick the bone that turns most, the clips and the head.
 *   <li>No picture: five more Velociraptors hatch in a world that runs, and {@link RunningHatches}
 *       logs whether a head dips there, as a player would see it.
 *   <li>{@code w34_d6_<colour>_<number>} and {@code w34_e1_<species>_<tick>}: the single frames.
 * </ul>
 */
public final class EggLidAndHatchEndClientGameTest implements FabricClientGameTest {
    private static final WindowSize LID_WINDOW = new WindowSize(720, 540, 1);
    private static final WindowSize HATCH_WINDOW = new WindowSize(640, 480, 1);
    private static final int LID_COLUMNS = 6;
    private static final int HATCH_COLUMNS = 3;

    private static final int CHANGE_TIMEOUT_TICKS = 40;

    /** The ten ticks of the lid and three more, in which the block model comes back. */
    private static final int LID_FRAMES = Blend.TICKS + 3;

    private static final int LEAST_MOVING_FRAMES = 6;

    /** From this angle on, the lid and its panes are clear of the ghost egg in this view. */
    private static final float CLEAR_LID_DEGREES = 36;

    /** The renderer draws on for a few ticks after the block model is back. */
    private static final int HANDOVER_TICKS = 6;

    /** The idle ghost before and after the move, as the largest difference of its mean colour. */
    private static final int SAME_SHADE = 3;

    private static final String HEAD = "head";
    private static final int FIRST_TICK = 56;
    private static final int LAST_TICK = 64;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        GapParts parts = new GapParts("The printer lid and the end of a hatch");
        parts.run("D6", () -> lids(context, parts));
        parts.run("E1", () -> hatches(context, parts));
        parts.finish();
    }

    // D6: the ghost egg under a lid that moves.

    private static void lids(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            try (Restore _ = scene.studio(LID_WINDOW)) {
                List<GhostShade> undyed = new ArrayList<>();
                parts.run("D6 clear", () -> undyed.addAll(lid(scene, null, List.of())));
                parts.run("D6 orange", () -> lid(scene, DyeColor.ORANGE, undyed));
                parts.run("D6 blue", () -> lid(scene, DyeColor.BLUE, undyed));
            }
        }
    }

    /**
     * Opens and shuts the lid once, saves each tick of both moves and returns the ghost's shade in
     * each frame.
     */
    private static List<GhostShade> lid(
            EggPrinterScene scene, @Nullable DyeColor glass, List<GhostShade> undyed) {
        String name = "w34_d6_" + (glass == null ? "clear" : glass.getName());
        scene.loadIdle(true, new MachineDye(null, glass));
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.SHEET);
        List<LidFrame> frames = new ArrayList<>();
        PixelBox ghost;
        try (Restore _ = scene.frames.freeze();
                Restore _ = scene.hiddenHud()) {
            scene.context.runOnClient(EggPrinterScene::requireBlockModel);
            frames.add(lidFrame(scene, name, 0));
            try (Restore _ = scene.openBehindWorld()) {
                follow(scene, name, true, frames);
                ghost = ghostMiddle(scene);
            }
            follow(scene, name, false, frames);
            // Idle again: the block model alone draws the ghost egg.
            scene.frames.stepUntil(
                    machine -> !machine.getBlockState().getValue(MachineBlock.ANIMATED),
                    CHANGE_TIMEOUT_TICKS,
                    "The change back to the block model");
            scene.frames.step(HANDOVER_TICKS);
            scene.settleChunks();
            scene.context.runOnClient(EggPrinterScene::requireBlockModel);
            frames.add(lidFrame(scene, name, frames.size()));
        }

        PixelBox crop = scene.boxOf(EggPrinterScene.OPEN_BOX);
        FrameStrip strip = new FrameStrip(LID_COLUMNS);
        frames.forEach(frame -> strip.add(frame.picture(), crop));
        strip.save(name);
        List<GhostShade> shades = shades(frames, ghost);
        report(name, frames, shades, undyed);
        requireMove(name, frames.subList(1, 1 + LID_FRAMES), true);
        requireMove(name, frames.subList(1 + LID_FRAMES, frames.size()), false);
        for (LidFrame frame : frames) {
            require(
                    frame.isRendererGhost() || frame.isBlockGhost(),
                    frame.picture().getFileName() + " has no ghost egg");
        }
        int change = Difference.distance(shades.getFirst().colour(), shades.getLast().colour());
        require(
                change <= SAME_SHADE,
                name + ": the idle ghost egg differs by " + change + " before and after the move");
        return shades;
    }

    /** Waits for the lid to start and saves each tick of its move. */
    private static void follow(
            EggPrinterScene scene, String name, boolean opens, List<LidFrame> frames) {
        scene.frames.stepUntil(
                machine -> ((EggPrinterBlockEntity) machine).lidBlend().active() == opens,
                CHANGE_TIMEOUT_TICKS,
                "The start of the lid's move");
        scene.await(printer -> printer.lidBlend().active() == opens);
        for (int i = 0; i < LID_FRAMES; i++) {
            frames.add(lidFrame(scene, name, frames.size()));
            scene.frames.step(1);
        }
    }

    private static LidFrame lidFrame(EggPrinterScene scene, String name, int number) {
        // The block model draws the idle ghost, so its chunk section must be up to date.
        scene.settleChunks();
        scene.frames.restoreClock();
        Path picture = scene.processor.capture("%s_%02d".formatted(name, number));
        return scene.context.computeOnClient(client -> {
            EggPrinterBlockEntity printer = EggPrinterScene.printer(client.level);
            Blend lid = printer.lidBlend();
            float degrees =
                    lid.value(
                            lid.active() ? PrinterPose.LID_OPEN_DEGREES : 0,
                            client.level.getGameTime(),
                            ScreenFrames.FROZEN_PARTIAL_TICK);
            boolean isRendererGhost =
                    Pictures.submittedItemSprites(client, MASTER)
                            .equals(Set.of(EggPrinterScene.GHOST_SPRITE));
            return new LidFrame(
                    picture, degrees, isRendererGhost, !EggPrinterScene.animated(printer));
        });
    }

    /** Returns the middle of the ghost egg that the renderer draws now, in pixels. */
    private static PixelBox ghostMiddle(EggPrinterScene scene) {
        PixelBox ghost =
                scene.context.computeOnClient(client ->
                        Pictures.submittedItemBox(
                                client,
                                MASTER,
                                client.getWindow().getWidth(),
                                client.getWindow().getHeight()));
        int width = ghost.right() - ghost.left();
        int height = ghost.bottom() - ghost.top();
        return ghost.grow(-width / 4, -height / 4);
    }

    private static List<GhostShade> shades(List<LidFrame> frames, PixelBox ghost) {
        return frames.stream()
                .map(frame ->
                        new GhostShade(
                                frame.lidDegrees(),
                                PictureMeans.colour(Pictures.read(frame.picture()), ghost)))
                .toList();
    }

    private static void report(
            String name, List<LidFrame> frames, List<GhostShade> shades, List<GhostShade> undyed) {
        int largest = 0;
        int farthest = 0;
        for (int i = 0; i < frames.size(); i++) {
            LidFrame frame = frames.get(i);
            GhostShade shade = shades.get(i);
            boolean isClear = i > 0 && shade.isClearOfLid() && shades.get(i - 1).isClearOfLid();
            int step = i == 0 ? 0 : Difference.distance(shades.get(i - 1).colour(), shade.colour());
            largest = isClear ? Math.max(largest, step) : largest;

            String against = "";
            // Both runs save the same ticks of the move.
            if (i < undyed.size() && undyed.get(i).lidDegrees() == shade.lidDegrees()) {
                int off = Difference.distance(undyed.get(i).colour(), shade.colour());
                farthest = shade.isClearOfLid() ? Math.max(farthest, off) : farthest;
                against = ", %d off the undyed #%06x".formatted(off, undyed.get(i).colour());
            }
            GapParts.log(
                    "D6",
                    "%s: lid %.1f degrees, ghost #%06x, brightness %.1f, step %d of 255%s%s"
                            .formatted(
                                    frame.picture().getFileName(),
                                    shade.lidDegrees(),
                                    shade.colour(),
                                    PictureMeans.brightness(shade.colour()),
                                    step,
                                    isClear ? "" : " (the lid may cover the egg)",
                                    against));
        }
        GapParts.log(
                "D6",
                "%s: from %.0f degrees up the largest step of the ghost's shade is %d of 255%s"
                        .formatted(
                                name,
                                CLEAR_LID_DEGREES,
                                largest,
                                undyed.isEmpty()
                                        ? ""
                                        : ", and the largest difference from the undyed printer "
                                                + farthest));
    }

    /** Requires a lid that goes on in the same direction for enough frames, to its end. */
    private static void requireMove(String name, List<LidFrame> frames, boolean opens) {
        int moves = 0;
        for (int i = 1; i < frames.size(); i++) {
            float step = frames.get(i).lidDegrees() - frames.get(i - 1).lidDegrees();
            require(opens ? step >= 0 : step <= 0, name + ": the lid turns back by " + step);
            moves += step == 0 ? 0 : 1;
        }
        float end = frames.getLast().lidDegrees();
        require(
                moves >= LEAST_MOVING_FRAMES && end == (opens ? PrinterPose.LID_OPEN_DEGREES : 0),
                name + ": the lid moves in " + moves + " frames and ends at " + end + " degrees");
    }

    // E1: the end of a hatch.

    private static void hatches(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            try (Restore _ = scene.processor.window(HATCH_WINDOW);
                    Restore _ = scene.narrowView()) {
                scene.input.gameMode(GameType.SPECTATOR);
                for (Species species : List.of(Species.VELOCIRAPTOR, Species.BRACHIOSAURUS)) {
                    parts.run("E1 " + species, () -> hatch(scene, species));
                }
                parts.run("E1 in a running world", () -> new RunningHatches(scene).run());
            }
        }
    }

    /** Hatches one egg and measures the baby that the game draws in each tick round the end. */
    private static void hatch(EggScene scene, Species species) {
        String name = "w34_e1_" + species.id().getPath();
        FrameStrip strip = new FrameStrip(HATCH_COLUMNS);
        List<BabyFrame> frames = new ArrayList<>();
        try {
            Egg egg = scene.sure(scene.place(species, PlacedEggOpeningClientGameTest.SPOT));
            try (StoppedWorld stopped = new StoppedWorld(scene.context, scene.world)) {
                scene.hatch(egg);
                Opening opening = scene.onServer(level -> Opening.start(level, egg));
                scene.look(opening.shown(), opening.view());
                PoseLog bones =
                        scene.context.computeOnClient(client ->
                                DinosaurBones.start(
                                        client, EggScene.dinosaur(client.level, opening.baby())));
                // A stopped world draws the tick after the game time.
                stopped.step(FIRST_TICK - 2, opening.baby());
                for (int tick = FIRST_TICK; tick <= LAST_TICK; tick++) {
                    stopped.step(1, opening.baby());
                    frames.add(babyFrame(scene, opening, bones, tick));
                    strip.add(scene.picture(name + "_" + tick), 1);
                }
                scene.context.runOnClient(_ -> bones.stop());
            }
        } finally {
            scene.clear();
        }
        strip.save(name);
        report(name, frames);
    }

    private static BabyFrame babyFrame(EggScene scene, Opening opening, PoseLog bones, int tick) {
        scene.context.runOnClient(_ -> bones.takeLast());
        scene.context.waitTick();
        return scene.context.computeOnClient(client -> {
            Dinosaur baby = EggScene.dinosaur(client.level, opening.baby());
            boolean climbs = baby.eggClimbPose(0F) != null;
            require(
                    climbs == tick <= EggOpening.OPEN_TICKS,
                    "At tick "
                            + tick
                            + " the baby "
                            + (climbs ? "still" : "no longer")
                            + " climbs");
            BonePose pose =
                    bones.takeLast()
                            .orElseThrow(() ->
                                    new IllegalStateException("No baby is drawn at tick " + tick));
            Vec3 camera = client.gameRenderer.mainCamera().position();
            Vector3f place = pose.model().getTranslation(new Vector3f());
            Vector3f ahead = pose.model().transformDirection(new Vector3f(0, 0, -1));
            return new BabyFrame(
                    tick,
                    camera.add(new Vec3(place)).subtract(PlacedEggOpeningClientGameTest.SPOT),
                    Math.toDegrees(Math.atan2(ahead.x, ahead.z)),
                    Math.toDegrees(Math.asin(ahead.y / ahead.length())),
                    ahead.length(),
                    pose,
                    head(baby),
                    DinosaurBones.clipTimes(baby));
        });
    }

    /** Returns where the entity looks, now and in the tick before. No bone follows it. */
    private static String head(Dinosaur baby) {
        return "entity pitch %.2f (before %.2f), head yaw %.2f (before %.2f)"
                .formatted(baby.getXRot(), baby.xRotO, baby.yHeadRot, baby.yHeadRotO);
    }

    private static void report(String name, List<BabyFrame> frames) {
        Largest move = new Largest("move in blocks");
        Largest turn = new Largest("turn of the heading in degrees");
        Largest tilt = new Largest("tilt in degrees");
        Largest growth = new Largest("change of the size in percent");
        Largest bone = new Largest("turn of one bone in degrees");
        BabyFrame before = null;
        for (BabyFrame frame : frames) {
            GapParts.log(
                    "E1",
                    ("%s tick %d: place %.4f %.4f %.4f from the egg, heading %.2f, tilt %.2f,"
                                    + " size %.4f")
                            .formatted(
                                    name,
                                    frame.tick(),
                                    frame.place().x,
                                    frame.place().y,
                                    frame.place().z,
                                    frame.heading(),
                                    frame.tilt(),
                                    frame.size()));
            Step most =
                    before == null
                            ? BonePose.NONE
                            : frame.pose().largestTurn(before.pose(), BonePose.ALL);
            GapParts.log(
                    "E1",
                    "%s tick %d: age %.3f, %s turns most, by %.2f degrees; bone %s; %s; %s"
                            .formatted(
                                    name,
                                    frame.tick(),
                                    frame.pose().age(),
                                    most.bone(),
                                    most.amount(),
                                    frame.pose().angles(HEAD),
                                    frame.head(),
                                    frame.clips()));
            if (before != null) {
                move.add(frame.tick(), frame.place().distanceTo(before.place()));
                turn.add(
                        frame.tick(),
                        Math.abs(Mth.wrapDegrees(frame.heading() - before.heading())));
                tilt.add(frame.tick(), Math.abs(frame.tilt() - before.tilt()));
                growth.add(frame.tick(), Math.abs(frame.size() / before.size() - 1) * 100);
                bone.add(frame.tick(), most.amount());
            }
            before = frame;
        }
        for (Largest largest : List.of(move, turn, tilt, growth, bone)) {
            GapParts.log("E1", name + ": " + largest);
        }
        reportEnd(name, frames);
    }

    /** Compares the two frames round the first tick after the climb. */
    private static void reportEnd(String name, List<BabyFrame> frames) {
        // A bone that dips for one tick turns far in both ticks and little over the two.
        BonePose end = frames.get(EggOpening.OPEN_TICKS - FIRST_TICK).pose();
        BonePose later = frames.get(EggOpening.OPEN_TICKS + 2 - FIRST_TICK).pose();
        Step both = later.largestTurn(end, BonePose.ALL);
        GapParts.log(
                "E1",
                "%s: from tick %d straight to %d %s turns most, by %.2f degrees, and the head %.2f"
                        .formatted(
                                name,
                                EggOpening.OPEN_TICKS,
                                EggOpening.OPEN_TICKS + 2,
                                both.bone(),
                                both.amount(),
                                later.largestTurn(end, HEAD::equals).amount()));
    }

    /**
     * One frame of the lid's move.
     *
     * @param picture the saved picture
     * @param lidDegrees the angle of the lid that it shows
     * @param isRendererGhost whether the renderer draws the ghost egg, and only that
     * @param isBlockGhost whether the block model draws the ghost egg
     */
    private record LidFrame(
            Path picture, float lidDegrees, boolean isRendererGhost, boolean isBlockGhost) {}

    /**
     * The mean colour of the middle of the ghost egg in a frame.
     *
     * @param lidDegrees the angle of the lid
     * @param colour as {@code 0xRRGGBB}
     */
    private record GhostShade(float lidDegrees, int colour) {
        boolean isClearOfLid() {
            return this.lidDegrees >= CLEAR_LID_DEGREES - 0.01F;
        }
    }

    /**
     * The baby as the game drew it in one tick of the opening.
     *
     * @param tick the tick of the opening
     * @param place its feet, from the place of the egg, in blocks
     * @param heading where its snout points on the ground, in degrees
     * @param tilt how far its snout points up, in degrees
     * @param size the size of the model, 1 for the size of its file
     * @param pose its bones
     * @param head where the entity looks
     * @param clips its clips and their times
     */
    private record BabyFrame(
            int tick,
            Vec3 place,
            double heading,
            double tilt,
            double size,
            BonePose pose,
            String head,
            String clips) {}

    /** The steps of one value from tick to tick. */
    private static final class Largest {
        private final String what;
        private final StringBuilder steps = new StringBuilder();
        private double largest = -1;
        private int largestTick;

        Largest(String what) {
            this.what = what;
        }

        void add(int tick, double step) {
            this.steps.append(" %.4f".formatted(step));
            if (step > this.largest) {
                this.largest = step;
                this.largestTick = tick;
            }
        }

        @Override
        public String toString() {
            return "the largest %s is %.4f, into tick %d; all steps:%s"
                    .formatted(this.what, this.largest, this.largestTick, this.steps);
        }
    }
}
