package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.WEST;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.entity.dinosaur.animation.MovementGait;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The legs in a turn on the spot, in the first steps of a walk and in the last ones (F2.2): no foot
 * slides on the ground.
 *
 * <ul>
 *   <li>{@code f22_turn_<species>_0} to {@code _3}: an adult Brachiosaurus and an adult
 *       Tyrannosaurus turn round in a pen that is too narrow for a curve. The feet are in different
 *       places from picture to picture: the animal steps through the turn, its body does not slide
 *       round. The neck, body and tail of the Tyrannosaurus bend into the turn.
 *   <li>{@code f22_start_<species>_0} to {@code _3}: a Brachiosaurus and a Gallimimus set off from
 *       right to left, one picture each {@value #PICTURE_GAP_TICKS} ticks from the first moving
 *       tick. A foot that is on the ground in two pictures stands at the same place on the grass.
 *   <li>{@code f22_stop_<species>_0} to {@code _3}: the same animals from the first slower tick of
 *       their stop on, as fast as the game takes pictures. The same is true for their feet, and in
 *       the last picture they stand.
 * </ul>
 */
public final class TurnAndStartClientGameTest implements FabricClientGameTest {
    private static final double ROW = 12.5;
    private static final int PICTURE_GAP_TICKS = 4;
    private static final int SETTLE_TICKS = 20;

    /** The pen is 9 blocks wide. The trunk of a Brachiosaurus needs 6.15 for a turn on the spot. */
    private static final int PEN_FIRST_Z = 8;

    private static final int PEN_LAST_Z = 16;
    private static final int PEN_LENGTH = 20;
    private static final int TURN_TICKS = 300;
    private static final float LEAST_TURN_DEGREES = 120;

    /** A body yaw that moves less in a tick is the easing of the client, not a step. */
    private static final float TURNING_DEGREES = 0.5F;

    private static final int WALK_BLOCKS = 16;
    private static final int WALK_TICKS = 900;
    private static final double MOVING_BLOCKS = 0.002;
    private static final double STEADY_SHARE = 0.05;
    private static final int FIRST_COUNTED_TICK = 3;
    private static final double SLIDE_SHARE = 0.15;

    /** Ticks without a move after which an animal stands. */
    private static final int STANDING_TICKS = 5;

    private final List<IllegalStateException> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(TurnAndStartClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                play(
                        "the turn of a Brachiosaurus",
                        () -> turnRound(scene, EntityInit.BRACHIOSAURUS.get(), 0, false));
                play(
                        "the turn of a Tyrannosaurus",
                        () -> turnRound(scene, EntityInit.TYRANNOSAURUS_REX.get(), 60, true));
                play(
                        "the walk of a Brachiosaurus",
                        () -> walk(scene, EntityInit.BRACHIOSAURUS.get(), 120));
                play(
                        "the walk of a Gallimimus",
                        () -> walk(scene, EntityInit.GALLIMIMUS.get(), 200));
            }
            scene.saveNotes("f22_turn_and_start_notes");
        }
        if (!this.failures.isEmpty()) {
            IllegalStateException all =
                    new IllegalStateException(this.failures.size() + " of the moves failed");
            this.failures.forEach(all::addSuppressed);
            throw all;
        }
    }

    /** Plays one move. The others still run when it fails, and the test fails at its end. */
    private void play(String name, Runnable move) {
        try {
            move.run();
        } catch (IllegalStateException | AssertionError failure) {
            Constants.LOG.error("Failed in {}", name, failure);
            this.failures.add(new IllegalStateException("In " + name, failure));
        }
    }

    // The turn.

    private static void turnRound(
            AnimalScene scene, EntityType<? extends Dinosaur> type, int x, boolean hasTurnPose) {
        String name = "f22_turn_" + EntityType.getKey(type).getPath() + "_";
        buildPen(scene, x);
        UUID id = scene.spawnWithNoWill(type, 1, new Vec3(x + 8, GROUND_Y, ROW), WEST);
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        scene.look(body.inflate(1, 0, 0), new Vec3(0.3, 0.35, -1));
        scene.context.waitTicks(SETTLE_TICKS);
        scene.runOnServer(id, animal -> walkTo(animal, new BlockPos(x + 15, GROUND_Y, 12)));

        Turn turn = new Turn(scene, id);
        int pictures = 0;
        for (int tick = 0; !turn.isOver(); tick++) {
            require(tick < TURN_TICKS, "The turn has no end: " + turn);
            scene.context.waitTick();
            if (pictures < 4 && turn.turned() > pictures * LEAST_TURN_DEGREES / 4) {
                scene.capture(name + pictures, id);
                pictures++;
            }
        }
        double pace = scene.onClient(id, TurnAndStartClientGameTest::cyclesPerTurningTick);
        turn.end();
        scene.note("  " + name + " " + turn);
        scene.discard(id);
        require(pictures == 4, "Only " + pictures + " pictures of the turn");
        turn.judge(pace, hasTurnPose);
    }

    /**
     * The part of a walk cycle that the legs do in a tick of a turn on the spot: 0.75 of the pace
     * of the walk.
     */
    private static double cyclesPerTurningTick(Dinosaur animal) {
        return 0.75 * animal.walkBlocksPerTick() / blocksPerCycle(animal);
    }

    /**
     * The way of the body for one cycle of the walk clip when no foot slides, as the clip is made.
     */
    private static double blocksPerCycle(Dinosaur animal) {
        String species = EntityType.getKey(animal.getType()).getPath();
        double blocks = MovementGait.strides(species).walk() * animal.scaleFactor();
        require(blocks > 0, "The stride of " + species + " is not measured");
        return blocks;
    }

    private static void buildPen(AnimalScene scene, int x) {
        int top = GROUND_Y + 9;
        BlockPos first = new BlockPos(x, GROUND_Y, PEN_FIRST_Z);
        BlockPos last = new BlockPos(x + PEN_LENGTH, top, PEN_LAST_Z);
        // The camera sees through the walls, so all four feet show.
        scene.fill(first.offset(-1, 0, -1), last.offset(1, 0, 1), Blocks.BARRIER);
        scene.fill(first, last, Blocks.AIR);
        scene.world.getConnection().waitForClientboundPackets();
    }

    private static void walkTo(Dinosaur animal, BlockPos goal) {
        Path path = animal.getNavigation().createPath(goal, 0);
        require(path != null && path.canReach(), "No way to " + goal + ": " + path);
        animal.getNavigation().moveTo(path, 1);
    }

    // The start and the stop.

    /**
     * Walks the same way twice: first with the whole way in the picture, because the game moves a
     * clip on only while it draws the animal, and then near the camera for the pictures.
     */
    private static void walk(AnimalScene scene, EntityType<? extends Dinosaur> type, int row) {
        String species = EntityType.getKey(type).getPath();
        // A path leads the middle of a wide body along the line between two blocks. An animal that
        // starts beside that line would turn first, and its legs would step for the turn.
        double z = row + (int) (type.getWidth() + 1) * 0.5;
        // The client knows an animal only near the camera.
        scene.lookFrom(new Vec3(0.5, GROUND_Y + 5, z - 20), new Vec3(0.5, GROUND_Y + 2, z));
        UUID id = scene.spawnWithNoWill(type, 1, new Vec3(0.5, GROUND_Y, z), EAST);
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        double half = body.getXsize() / 2 + 1;
        look(scene, body, -half, WALK_BLOCKS + half, z);
        scene.context.waitTicks(SETTLE_TICKS);
        Walk measured = new Walk(scene, id, cycleSeconds(type));
        scene.runOnServer(id, animal -> walkTo(animal, new BlockPos(WALK_BLOCKS, GROUND_Y, row)));
        measured.await(Walk::hasMoved, 60);
        measured.await(Walk::stands, WALK_TICKS);
        measured.end();
        double authored = scene.onClient(id, TurnAndStartClientGameTest::blocksPerCycle);
        scene.discard(id);

        UUID pictured = scene.spawnWithNoWill(type, 1, new Vec3(0.5, GROUND_Y, z), EAST);
        look(scene, body, -half, half + 2, z);
        scene.context.waitTicks(SETTLE_TICKS);
        Walk walk = new Walk(scene, pictured, cycleSeconds(type));
        scene.runOnServer(
                pictured, animal -> walkTo(animal, new BlockPos(WALK_BLOCKS, GROUND_Y, row)));
        walk.await(Walk::hasMoved, 60);
        for (int picture = 0; picture < 4; picture++) {
            scene.capture("f22_start_" + species + "_" + picture, pictured);
            scene.context.waitTicks(PICTURE_GAP_TICKS);
        }
        look(scene, body, WALK_BLOCKS - half - 2, WALK_BLOCKS + half, z);
        walk.await(Walk::brakes, WALK_TICKS);
        for (int picture = 0; picture < 3; picture++) {
            // The whole stop of a Gallimimus lasts 9 ticks, and each picture takes some of them.
            scene.capture("f22_stop_" + species + "_" + picture, pictured);
        }
        walk.await(Walk::stands, WALK_TICKS);
        scene.capture("f22_stop_" + species + "_3", pictured);
        walk.end();
        scene.discard(pictured);
        measured.judge(species, authored);
    }

    /** Looks at a stretch of the way from the side. */
    private static void look(AnimalScene scene, AABB body, double from, double to, double z) {
        scene.look(new AABB(from, GROUND_Y, z, to, body.maxY + 0.5, z), FROM_NORTH);
    }

    private static double cycleSeconds(EntityType<?> type) {
        int ticks = DinoAnimationLengths.lengthTicks(EntityType.getKey(type), AnimationChoice.WALK);
        require(ticks > 0, "No walk clip for " + type);
        return ticks / 20.0;
    }

    /**
     * One turn. It looks at each tick of the client by itself, also while a picture is taken, from
     * the first tick until the body has its new direction.
     */
    private static final class Turn {
        private final AnimalScene scene;
        private final UUID id;
        private final double cycleSeconds;

        // Written on the client thread; the test thread reads them there too.
        private final LegFrames legs;
        private final Set<Integer> turningTicks = new HashSet<>();
        private final List<String> wrongClips = new ArrayList<>();
        private int ticks;
        private int posedTicks;
        private int restingTicks;

        /** How far the body turned in the last tick, in degrees. */
        private float change;

        private float turned;

        /** Fabric keeps a listener for the whole run. After the end it does nothing. */
        private boolean isEnded;

        private double cycles;

        Turn(AnimalScene scene, UUID id) {
            this.scene = scene;
            this.id = id;
            this.cycleSeconds = scene.onClient(id, animal -> cycleSeconds(animal.getType()));
            this.legs =
                    scene.onClient(id, animal -> LegFrames.start(Minecraft.getInstance(), animal));
            scene.context.runOnClient(_ -> ClientTickEvents.END_CLIENT_TICK.register(this::tick));
        }

        private void tick(Minecraft client) {
            if (this.isEnded
                    || client.level == null
                    || !(client.level.getEntity(this.id) instanceof Dinosaur animal)) {
                return;
            }
            if (this.turningTicks.contains(this.ticks)) {
                lookAtLastTick(AnimalScene.clips(animal));
            }
            this.legs.tick();
            this.ticks++;
            this.change = Mth.degreesDifference(animal.yBodyRotO, animal.yBodyRot);
            this.turned += Math.abs(this.change);
            if (Math.abs(this.change) < TURNING_DEGREES) {
                this.restingTicks++;
            } else {
                this.restingTicks = 0;
                this.turningTicks.add(this.ticks);
            }
        }

        /**
         * A clip changes in the frame after its tick, so the clips of a tick show in the next one.
         */
        private void lookAtLastTick(Set<String> clips) {
            if (!clips.contains("move.walk")
                    || clips.stream().anyMatch(clip -> clip.contains("idle"))) {
                this.wrongClips.add("tick " + this.ticks + ": " + clips);
            }
            // The yaw grows to the right.
            this.posedTicks += clips.contains(this.change > 0 ? "turn_right" : "turn_left") ? 1 : 0;
        }

        float turned() {
            return this.scene.context.computeOnClient(_ -> this.turned);
        }

        /** Whether the body has turned far and has its new direction. */
        boolean isOver() {
            return this.scene.context.computeOnClient(
                    _ -> this.turned >= LEAST_TURN_DEGREES && this.restingTicks >= STANDING_TICKS);
        }

        void end() {
            this.scene.context.runOnClient(_ -> {
                this.isEnded = true;
                List<LegFrames.Frame> frames = this.legs.stop();
                for (int i = 1; i < frames.size(); i++) {
                    if (this.turningTicks.contains(frames.get(i - 1).tick())) {
                        this.cycles += cycles(frames.get(i - 1), frames.get(i), this.cycleSeconds);
                    }
                }
            });
        }

        /**
         * Checks the whole turn.
         *
         * @param pace the part of a walk cycle that the legs do in a turning tick
         */
        void judge(double pace, boolean hasTurnPose) {
            require(this.wrongClips.isEmpty(), "It turns with still legs, in " + this.wrongClips);
            // The clip can play so slowly that the legs stand still to the eye.
            double least = this.turningTicks.size() * pace / 2;
            require(this.cycles >= least, "The legs are too slow, below " + least + ": " + this);
            if (hasTurnPose) {
                // The pose starts in the tick after the turn intent comes to the client.
                require(
                        this.posedTicks >= this.turningTicks.size() / 2,
                        "The turn pose of its side is missing: " + this);
            }
        }

        @Override
        public String toString() {
            return "%.0f degrees in %d turning ticks, %.2f walk cycles, the turn pose in %d"
                    .formatted(this.turned, this.turningTicks.size(), this.cycles, this.posedTicks);
        }
    }

    /** The way of the legs between two frames, in walk cycles. */
    private static double cycles(LegFrames.Frame before, LegFrames.Frame now, double seconds) {
        // A walk clip can begin at any phase, so its first frame says nothing about a way.
        if (Double.isNaN(now.walkSeconds()) || Double.isNaN(before.walkSeconds())) {
            return 0;
        }
        double way = now.walkSeconds() - before.walkSeconds();
        return (way < 0 ? way + seconds : way) / seconds;
    }

    /**
     * One walk: the way of the body beside the way of the legs. It counts the ticks of the client
     * by itself, also while a picture is taken or the camera moves.
     */
    private static final class Walk {
        private final AnimalScene scene;
        private final double cycleSeconds;
        private final UUID id;

        // Written on the client thread; the test thread reads them there too.
        private final List<Double> steps = new ArrayList<>();
        private final LegFrames legs;
        private List<LegFrames.Frame> frames = List.of();

        /** Fabric keeps a listener for the whole run. After the end it does nothing. */
        private boolean isOver;

        Walk(AnimalScene scene, UUID id, double cycleSeconds) {
            this.scene = scene;
            this.id = id;
            this.cycleSeconds = cycleSeconds;
            this.legs =
                    scene.onClient(id, animal -> LegFrames.start(Minecraft.getInstance(), animal));
            scene.context.runOnClient(_ -> ClientTickEvents.END_CLIENT_TICK.register(this::tick));
        }

        private void tick(Minecraft client) {
            if (!this.isOver
                    && client.level != null
                    && client.level.getEntity(this.id) instanceof Dinosaur animal) {
                this.steps.add(Math.hypot(animal.getX() - animal.xo, animal.getZ() - animal.zo));
                this.legs.tick();
            }
        }

        void await(Predicate<Walk> isDone, int ticks) {
            for (int tick = 0; tick < ticks; tick++) {
                this.scene.context.waitTick();
                if (this.scene.context.computeOnClient(
                        _ -> !this.steps.isEmpty() && isDone.test(this))) {
                    return;
                }
            }
            throw new IllegalStateException("Not in " + ticks + " ticks: the steps are " + this);
        }

        void end() {
            this.scene.context.runOnClient(_ -> {
                this.isOver = true;
                this.frames = this.legs.stop();
            });
        }

        @Override
        public String toString() {
            StringBuilder text = new StringBuilder();
            for (LegFrames.Frame frame : this.frames) {
                text.append(
                        "%d:%.3f/%.3f ".formatted(frame.tick(), frame.x(), frame.walkSeconds()));
            }
            return this.steps + " " + text;
        }

        boolean hasMoved() {
            return this.steps.getLast() > MOVING_BLOCKS;
        }

        /** The middle step of the whole walk is a step at the steady speed. */
        private double steady() {
            List<Double> moving =
                    this.steps.stream().filter(step -> step > MOVING_BLOCKS).sorted().toList();
            return moving.get(moving.size() / 2);
        }

        boolean brakes() {
            return this.steps.size() > 60 && this.steps.getLast() < steady() * (1 - STEADY_SHARE);
        }

        boolean stands() {
            return this.steps.size() > STANDING_TICKS
                    && this.steps
                            .subList(this.steps.size() - STANDING_TICKS, this.steps.size())
                            .stream()
                            .allMatch(step -> step < MOVING_BLOCKS);
        }

        /**
         * Checks the start, the stop and the steady walk.
         *
         * @param authored the way of the body for one cycle with which no foot slides
         */
        void judge(String species, double authored) {
            double steady = steady();
            int first = 0;
            while (this.steps.get(first) <= MOVING_BLOCKS) {
                first++;
            }
            int full = first;
            while (this.steps.get(full) < steady * (1 - STEADY_SHARE)) {
                full++;
            }
            int last = this.steps.size() - 1;
            while (this.steps.get(last) <= MOVING_BLOCKS) {
                last--;
            }
            int fall = last;
            while (this.steps.get(fall) < steady * (1 - STEADY_SHARE)) {
                fall--;
            }
            Span start = span(first + FIRST_COUNTED_TICK - 1, full);
            Span middle = span(full, fall + 1);
            Span stop = span(fall + 1, last + 1);
            this.scene.note(
                    "  %s: steady %.4f blocks per tick; start %s, steady %s, stop %s"
                            .formatted(species, steady, start, middle, stop));
            this.scene.note("  steps, then tick:x/seconds of each frame: " + this);
            require(middle.cycles() > 1, "Less than one steady cycle: " + middle);
            require(
                    Math.abs(middle.blocksPerCycle() / authored - 1) <= SLIDE_SHARE,
                    "The feet slide in the whole walk: "
                            + middle
                            + ", the clip is made for "
                            + authored);
            check("start", start, middle);
            check("stop", stop, middle);
            checkWholeCycles(first + FIRST_COUNTED_TICK - 1, last + 1, middle);
        }

        /** No whole cycle of the walk hides a slide that a longer span evens out. */
        private void checkWholeCycles(int from, int end, Span steady) {
            int begin = from;
            for (int tick = from + 1; tick <= end; tick++) {
                Span cycle = span(begin, tick);
                if (cycle.cycles() >= 1) {
                    check("cycle from tick " + begin, cycle, steady);
                    begin = tick;
                }
            }
        }

        /** The frames from the start of tick {@code from} to the start of tick {@code end}. */
        private Span span(int from, int end) {
            double blocks = 0;
            double cycles = 0;
            // Tick n is the n-th step: the frames after it draw the body on its way through it.
            for (int i = 1; i < this.frames.size(); i++) {
                LegFrames.Frame before = this.frames.get(i - 1);
                LegFrames.Frame now = this.frames.get(i);
                if (before.tick() > from && before.tick() <= end) {
                    blocks += Math.hypot(now.x() - before.x(), now.z() - before.z());
                    cycles += cycles(before, now, this.cycleSeconds);
                }
            }
            return new Span(Math.max(0, end - from), blocks, cycles);
        }

        private static void check(String name, Span span, Span steady) {
            require(span.ticks() > 0, "The " + name + " has no tick");
            require(span.cycles() > 0, "The legs stand still in the " + name + ": " + span);
            double share = span.blocksPerCycle() / steady.blocksPerCycle();
            require(
                    Math.abs(share - 1) <= SLIDE_SHARE,
                    "The feet slide in the " + name + ": " + span + ", steady " + steady);
        }
    }

    /**
     * A part of a walk.
     *
     * @param ticks its length
     * @param blocks the way of the body
     * @param cycles the way of the legs, in walk cycles
     */
    private record Span(int ticks, double blocks, double cycles) {
        double blocksPerCycle() {
            return this.blocks / this.cycles;
        }

        @Override
        public String toString() {
            return "%d ticks, %.3f blocks, %.3f cycles, %.3f blocks per cycle"
                    .formatted(this.ticks, this.blocks, this.cycles, blocksPerCycle());
        }
    }
}
