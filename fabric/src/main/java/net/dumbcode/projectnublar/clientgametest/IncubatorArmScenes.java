package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.CLOSED;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.OPEN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.ORIGIN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.TIMEOUT;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.await;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.machine;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The F1.14 lines of the Incubator's arm, for {@link IncubatorBuildAndTurnClientGameTest}, whose
 * Javadoc says what its pictures show: the outline round the screen (P22), two machines beside this
 * one (P23), each tick of a turn (P24), the elbow (P25) and an egg that the player moves while the
 * arm turns it (P26). Then the claw on an egg of each model, for PT9 of F1.15. GameTest thread
 * only.
 */
final class IncubatorArmScenes {
    private static final String SCENE = "F1.14 IncubatorBuildAndTurnClientGameTest";

    /** The middle of the screen plate, which stands before the tower. */
    private static final Vec3 PLATE = ORIGIN.add(0.59, 0.78, 0.21);

    /** The front of the outline round the plate lies before this, the one of the tower behind. */
    private static final double PLATE_FRONT_Z = ORIGIN.z + 0.25;

    private static final Vec3 FRONT = new Vec3(0, 0.18, -1);
    private static final double MAX_FLASH = 3;

    /** The cubes of the forearm at the elbow, on the arm at rest. */
    private static final AABB ELBOW_AT_REST = new AABB(0.46, 1.87, 0.28, 0.725, 2.065, 0.47);

    private static final List<Integer> ELBOW_TICKS = List.of(0, 90, 120);
    private static final List<Integer> NEIGHBOUR_TICKS = List.of(30, 50, 73, 90, 120);

    /** The two glass boxes of a closed dome, from the corner of its master, and a bit smaller. */
    private static final List<AABB> DOME =
            List.of(
                    new AABB(-1.125, 1.1875, -0.125, 0.125, 1.5625, 1.125).deflate(0.01),
                    new AABB(-1.0625, 1.5625, -0.0625, 0.0625, 1.8125, 1.0625).deflate(0.01));

    /**
     * The corner of the turning shoulder stands 0.85 pixels behind the glass of the next machine
     * when the arm faces its bed: the model's shoulder is longer than the gap. ArmSweepTest holds
     * the elbow and the claw outside the whole glass.
     */
    private static final double SHOULDER_BLOCKS = 1 / 16.0;

    /** Two machines side by side are two blocks apart. */
    private static final int SIDE_BLOCKS = 2;

    /** Ticks into the first turn at which the claw holds the egg and spins it. */
    private static final int IN_THE_SPIN = 115;

    private static final int MOVE_STEP_PIXELS = 4;
    private static final double MIN_MOVE_PIXELS = 4;
    private static final int AFTER_RETURN_TICKS = 6;

    /** The turn back is 3.6 degrees in a tick, 0.02 blocks at the tip of the egg. A guess. */
    private static final double MAX_STEP_BLOCKS = 0.06;

    private static final double MIN_WAY_BLOCKS = 0.02;

    /**
     * Ticks into a first turn: the claw is closed, and the egg is half way to its new direction.
     */
    private static final int CLOSED_TICK = 95;

    private static final int HALF_WAY_TICK = 120;

    /** Half the side of the box that the pictures of the claw show, in blocks: 4 model pixels. */
    private static final double CLAW_VIEW_BLOCKS = 0.25;

    private static final double PIXELS_PER_BLOCK = 16;

    private final EggPrinterScene scene;

    private IncubatorArmScenes(EggPrinterScene scene) {
        this.scene = scene;
    }

    /** Runs the scenes on the finished machine, which faces north. */
    static void run(EggPrinterScene scene) {
        IncubatorArmScenes scenes = new IncubatorArmScenes(scene);
        scene.placeSource();
        scenes.outlineOfTheScreen();
        scenes.everyTickOfATurn();
        scenes.besideNeighbours();
        scenes.movedEgg();
        scenes.clawOnEachModel();
    }

    /** P22: the crosshair on the screen plate meets an outline that stands before the plate. */
    private void outlineOfTheScreen() {
        this.scene.input.gameMode(GameType.CREATIVE);
        this.scene.processor.scene.machines.hold(ItemStack.EMPTY);
        try (Restore _ = this.scene.frames.closeUp(ORIGIN.add(0.9, 0, -2.2), PLATE, 40)) {
            this.scene.context.waitFor(IncubatorBuildAndTurnClientGameTest::onMachine, TIMEOUT);
            this.scene.context.runOnClient(client -> {
                Vec3 hit = client.hitResult.getLocation();
                require(
                        hit.z < PLATE_FRONT_Z,
                        "The outline does not go round the screen: the crosshair meets it at "
                                + hit.subtract(ORIGIN));
            });
            this.scene.processor.capture("f114_p22_outline_screen");
        }
        this.scene.input.gameMode(GameType.SPECTATOR);
    }

    /** P24 and P25: a picture of each tick of a first turn, and the elbow from both sides. */
    private void everyTickOfATurn() {
        int[] elbow =
                this.scene.context.computeOnClient(
                        client -> DrawnMachine.of(client, MASTER).cornersIn(ELBOW_AT_REST));
        require(elbow.length > 0, "The arm at rest has no elbow in " + ELBOW_AT_REST);
        this.scene.look(OPEN, FRONT);
        long start = startTurn(Bed.TURN);
        try (Restore _ = this.scene.frames.freeze()) {
            FlashMeter flash = new FlashMeter(SCENE, this.scene.boxOf(OPEN), MAX_FLASH);
            for (int tick = 0; tick < ArmTimeline.FIRST_TURN_TICKS; tick++) {
                String name = String.format(Locale.ROOT, "f114_p24_turn_%03d", tick);
                flash.add(name, Pictures.read(this.scene.pictureAt(name, start + tick)));
            }
            for (int tick : ELBOW_TICKS) {
                AABB joint =
                        this.scene.context.computeOnClient(client -> {
                            ClientTime.set(client.level, start + tick - 1);
                            return DrawnMachine.of(client, MASTER).box(elbow);
                        });
                AABB shown = joint.move(MASTER).inflate(0.12);
                this.scene.look(shown, new Vec3(1, 0.25, -0.5));
                this.scene.pictureAt("f114_p25_elbow_" + tick + "_outside", start + tick);
                this.scene.look(shown, new Vec3(-1, 0.25, -0.5));
                this.scene.pictureAt("f114_p25_elbow_" + tick + "_inside", start + tick);
            }
        }
    }

    /**
     * P23: the arm turns the egg at the spot that brings its elbow nearest to the next machine, and
     * the front egg of a full bed. No face of the machine may be in the dome of a side neighbour,
     * more than one pixel behind the glass ({@link #SHOULDER_BLOCKS}).
     */
    private void besideNeighbours() {
        List<BlockPos> beside = List.of(MASTER.east(SIDE_BLOCKS), MASTER.west(SIDE_BLOCKS));
        for (BlockPos master : beside) {
            this.scene
                    .world
                    .getServer()
                    .runOnServer(server -> IncubatorFixtures.place(server.overworld(), master));
            Fixture.waitForMachine(this.scene.context, master, IncubatorFixtures.block());
        }
        this.scene.settleChunks();
        // The check finds the faces of the machine's own dome, so it can find those of an arm.
        this.scene.context.runOnClient(client ->
                require(
                        DrawnMachine.of(client, MASTER).hasFaceIn(DOME.getFirst().inflate(0.05)),
                        "No face at the machine's own dome"));
        for (Bed bed : List.of(Bed.WIDE, Bed.TURN)) {
            String name = "f114_p23_" + bed.name().toLowerCase(Locale.ROOT);
            this.scene.look(CLOSED.inflate(0.4, 0, 0), new Vec3(0, 0.6, -1));
            long start = startTurn(bed);
            try (Restore _ = this.scene.frames.freeze()) {
                for (int tick = 0; tick < ArmTimeline.FIRST_TURN_TICKS; tick++) {
                    if (NEIGHBOUR_TICKS.contains(tick)) {
                        this.scene.pictureAt(name + "_" + tick, start + tick);
                    }
                    requireClear(name + ", tick " + tick, start + tick);
                }
            }
        }
        for (BlockPos master : beside) {
            this.scene.processor.scene.place(master, Blocks.AIR);
        }
        this.scene.settleChunks();
    }

    private void requireClear(String when, long shownTime) {
        this.scene.context.runOnClient(client -> {
            ClientTime.set(client.level, shownTime - 1);
            DrawnMachine drawn = DrawnMachine.of(client, MASTER);
            for (AABB glass : DOME) {
                AABB behind = glass.deflate(SHOULDER_BLOCKS, 0, 0);
                for (int side : new int[] {-SIDE_BLOCKS, SIDE_BLOCKS}) {
                    require(
                            !drawn.hasFaceIn(behind.move(side, 0, 0)),
                            when + ": the arm is in the dome of the machine " + side + " beside");
                }
            }
        });
    }

    /**
     * P26: the player moves the egg while the claw spins it. The egg shows at its new place and
     * turns back to its own lie there in small steps, with a picture of each tick.
     */
    private void movedEgg() {
        this.scene.look(OPEN, new Vec3(-0.4, 0.7, -1));
        long start = startTurn(Bed.WIDE);
        try (Restore _ = this.scene.frames.freeze()) {
            this.scene.frames.step(
                    Math.toIntExact(start + IN_THE_SPIN - this.scene.frames.gameTime()));
            this.scene.frames.restoreClock();
            this.scene.picture("f114_p26_before");
            EggSpot moved =
                    this.scene
                            .world
                            .getServer()
                            .computeOnServer(server ->
                                    moveFar(
                                            (IncubatorBlockEntity)
                                                    this.scene.frames.machine(server)));
            List<Vec3> before = List.of();
            double way = 0;
            int ticks = ArmTimeline.RETURN_TICKS + AFTER_RETURN_TICKS;
            for (int tick = 1; tick <= ticks; tick++) {
                this.scene.frames.step(1);
                List<Vec3> egg = this.scene.context.computeOnClient(client -> eggAt(client, moved));
                if (!before.isEmpty()) {
                    double step = largestStep(before, egg);
                    way += step;
                    EggPrinterScene.checkGuessedLimit(
                            SCENE,
                            step <= MAX_STEP_BLOCKS,
                            String.format(
                                    Locale.ROOT,
                                    "The moved egg jumps %.3f blocks at tick %d, at most %.2f",
                                    step,
                                    tick,
                                    MAX_STEP_BLOCKS));
                }
                before = egg;
                this.scene.picture(String.format(Locale.ROOT, "f114_p26_moved_%02d", tick));
            }
            require(!before.isEmpty(), "The client never showed the egg at " + moved);
            require(way >= MIN_WAY_BLOCKS, "The moved egg did not turn back, it moved " + way);
        }
    }

    /** PT9: the claw on an egg of each model, before it moves the egg and half way through. */
    private void clawOnEachModel() {
        for (Bed bed : Bed.GRIPS) {
            String egg = bed.name().substring("GRIP_".length()).toLowerCase(Locale.ROOT);
            this.scene.look(OPEN, FRONT);
            long start = startTurn(bed);
            try (Restore _ = this.scene.frames.freeze()) {
                ArmEvent turn =
                        this.scene.context.computeOnClient(client -> machine(client).armEvent());
                require(turn.turnTo() != null, "The egg gets no new direction: " + turn);
                clawPicture(turn, "f115_pt9_" + egg + "_closed", start + CLOSED_TICK);
                clawPicture(turn, "f115_pt9_" + egg + "_spin", start + HALF_WAY_TICK);
            }
        }
    }

    /** Looks at the finger tips along the axis of the hand that both fingers lie across. */
    private void clawPicture(ArmEvent turn, String name, long shownTime) {
        ArmFrame hand = new ArmFrame();
        ArmTimeline.pose(turn, shownTime, 0, hand);
        float[] points = new float[12];
        ArmSolver.points(hand, points);
        double[] axes = new double[9];
        ArmSolver.handAxes(hand, axes);
        // The machine faces north, so its model's x and z grow to the west and to the south.
        Vec3 tips =
                ORIGIN.add(
                        0.5 - points[9] / PIXELS_PER_BLOCK,
                        points[10] / PIXELS_PER_BLOCK,
                        0.5 + points[11] / PIXELS_PER_BLOCK);
        Vec3 across = new Vec3(-axes[3], axes[4], axes[5]);
        // From the front or from the side away from the arm, where nothing is in the way.
        boolean fromBehind = across.x + across.z > 0;
        this.scene.look(
                new AABB(tips, tips).inflate(CLAW_VIEW_BLOCKS),
                fromBehind ? across.reverse() : across);
        this.scene.pictureAt(name, shownTime);
    }

    /** Moves the egg to the first place of the pane that takes it, from the far end on. */
    private EggSpot moveFar(IncubatorBlockEntity incubator) {
        EggSpot old = incubator.eggSpot(0);
        require(
                incubator.armEvent().kind() == ArmEvent.Kind.TURN,
                "The arm does not turn the egg: " + incubator.armEvent());
        for (int px = IncubatorRules.PANE_MAX_X;
                px >= IncubatorRules.PANE_MIN_X;
                px -= MOVE_STEP_PIXELS) {
            for (int py = IncubatorRules.PANE_MIN_Y;
                    py <= IncubatorRules.PANE_MAX_Y;
                    py += MOVE_STEP_PIXELS) {
                if (incubator.moveEgg(this.scene.input.player(), 0, px, py)) {
                    EggSpot spot = incubator.eggSpot(0);
                    require(
                            Math.hypot(spot.x() - old.x(), spot.z() - old.z()) >= MIN_MOVE_PIXELS
                                    && incubator.armEvent().movedEgg(),
                            "The egg did not move out of the claw: " + old + ", then " + spot);
                    return spot;
                }
            }
        }
        throw new IllegalStateException("No place of the bed takes the egg");
    }

    /** Returns the corners of the drawn egg, or none while the client has the old spot. */
    private static List<Vec3> eggAt(Minecraft client, EggSpot spot) {
        return spot.equals(machine(client).eggSpot(0))
                ? Pictures.submittedItemCorners(client, MASTER)
                : List.of();
    }

    private static double largestStep(List<Vec3> before, List<Vec3> now) {
        require(before.size() == now.size(), "The egg changed its faces");
        double largest = 0;
        for (int corner = 0; corner < now.size(); corner++) {
            largest = Math.max(largest, before.get(corner).distanceTo(now.get(corner)));
        }
        return largest;
    }

    /** Loads a bed with an egg that is due and returns the start of its first turn. */
    private long startTurn(Bed bed) {
        IncubatorBuildAndTurnClientGameTest.show(this.scene, bed);
        await(this.scene, client -> client.armEvent().chainStep() == 1 && client.lid().up());
        return this.scene.context.computeOnClient(client -> {
            ArmEvent turn = machine(client).armEvent();
            require(turn.kind() == ArmEvent.Kind.TURN, "The arm does not turn an egg: " + turn);
            return turn.startGameTime();
        });
    }
}
