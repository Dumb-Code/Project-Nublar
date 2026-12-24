package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.IncubatorPlay.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.renderer.GeoBlockRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.8 X12, a "say if" scene. Does the arm of a working Incubator cut the closed dome of an
 * Incubator that touches it? One Incubator turns all nine eggs of its nest, one after the other.
 * The neighbour on the side of its arm has leaves and two eggs, no egg is due there, and its dome
 * stays shut. For the numbers two more stand behind them, one back to back and one diagonal.
 *
 * <p>In each tick of each turn and of the way back the code draws the machines through their own
 * renderer and reads the corners of every cube of the six arm bones and of the two glass cubes of
 * the neighbour's dome. A cut is the shortest move, in model pixels, that would take the cube out
 * of the glass. A cut goes to the log as FINDING and does not fail the scene. The scene fails when
 * no arm was measured or when a neighbour's dome opened.
 *
 * <p>The first three pictures show the frozen tick of the deepest cut in the glass of the neighbour
 * at the side, or of the nearest approach if there is no cut.
 *
 * <ul>
 *   <li>{@code f18_x12_above}: from above: the working machine with its dome up and its arm over
 *       the nest; right beside its shoulder the shut dome of the neighbour, with leaves and two
 *       eggs.
 *   <li>{@code f18_x12_close}: from the front, a little from above: the shoulder of the arm and the
 *       near edge of the neighbour's glass. Judge if a part of the shoulder stands in the glass.
 *   <li>{@code f18_x12_back}: the same place from behind.
 *   <li>{@code f18_x12_rest}: the view of {@code f18_x12_close} with the arm at rest.
 * </ul>
 */
public final class IncubatorNeighbourGlassClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1290, 1080, 3);
    private static final BlockPos SIDE = MASTER.east(2);
    private static final BlockPos BACK = MASTER.west().south();
    private static final BlockPos DIAGONAL = MASTER.east().south();

    /** The neighbours by the words of the log. */
    private static final Map<String, BlockPos> NEIGHBOURS =
            Map.of("side by side", SIDE, "back to back", BACK, "diagonal", DIAGONAL);

    private static final AABB BOTH = new AABB(-1.2, 1, -0.5, 3, 2, 1.2).move(MASTER);

    /** The shoulder and the edge of the dome beside it. */
    private static final AABB SHOULDER = new AABB(0.3, 1.15, 0, 1.3, 1.75, 1).move(MASTER);

    private static final Vec3 FROM_ABOVE = new Vec3(0, 1, -0.05);
    private static final Vec3 FROM_FRONT = new Vec3(0, 0.35, -1);
    private static final Vec3 FROM_BEHIND = new Vec3(0, 0.35, 1);
    private static final int START_TICKS = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            new Pair(new IncubatorPlay(context, world)).run();
        }
    }

    /** The machines, the turns and the pictures. */
    private static final class Pair {
        private final IncubatorPlay play;
        private final ScreenFrames frames;
        private final Map<String, Deepest> deepest = new TreeMap<>();
        private int samples;

        Pair(IncubatorPlay play) {
            this.play = play;
            this.frames = new ScreenFrames(play.scene, MASTER, _ -> {});
        }

        void run() {
            play.calmWorld();
            play.input.gameMode(GameType.CREATIVE);
            play.input.give(Map.of(0, new ItemStack(BlockInit.INCUBATOR.assembledItem().get())));
            play.input.select(0);
            for (BlockPos master : List.of(MASTER, SIDE, BACK, DIAGONAL)) {
                place(master);
            }
            play.input.gameMode(GameType.SPECTATOR);
            try (Restore _ = play.scene.window(WINDOW);
                    Restore _ = play.scene.hideReadouts();
                    Restore _ = play.pictures.narrowView()) {
                measureTurns();
                Deepest worst = deepest.get("side by side");
                require(samples > 0 && worst != null, "No arm was measured");
                deepest.forEach((name, found) -> report(name, found));
                takePictures(worst);
            }
        }

        /** Places one finished machine by hand from its front, and a source in the floor. */
        private void place(BlockPos master) {
            Direction front = front(master);
            Vec3 stand = Vec3.atBottomCenterOf(master).relative(front, 3);
            play.input.useOn(stand, master.below(), Direction.UP);
            Fixture.waitForMachine(play.context, master, IncubatorFixtures.block());
            play.scene.scene.place(master.below(), BlockInit.CREATIVE_GENERATOR.get());
            play.context.runOnClient(client ->
                    require(
                            machine(client.level, master)
                                            .getBlockState()
                                            .getValue(MachineBlock.FACING)
                                    == front,
                            "The Incubator at " + master + " faces another way"));
        }

        private static Direction front(BlockPos master) {
            return master.getZ() == MASTER.getZ() ? Direction.NORTH : Direction.SOUTH;
        }

        private static IncubatorBlockEntity machine(BlockGetter level, BlockPos master) {
            return (IncubatorBlockEntity) ScreenFrames.machine(level, master);
        }

        /** Measures one chain of nine turns and the way back. */
        private void measureTurns() {
            loadNeighbours(List.of(SIDE, BACK, DIAGONAL));
            loadWorker(true);
            awaitFirstTurn();
            try (Restore _ = frames.freeze()) {
                int move = 1;
                ArmEvent event = event();
                while (true) {
                    measure(event, move);
                    if (event.kind() == ArmEvent.Kind.RETURN) {
                        break;
                    }
                    event = next(event);
                    move++;
                }
                Constants.LOG.info(
                        "[F18] X12 measured {} moves of the arm, {} poses", move, samples);
                require(move == EGG_PLACES + 1, "The arm made " + move + " moves, not ten");
            }
        }

        private void loadNeighbours(List<BlockPos> masters) {
            play.world
                    .getServer()
                    .runOnServer(server -> {
                        for (BlockPos master : masters) {
                            var machine = machine(server.overworld(), master);
                            Bed.THREE.load(
                                    machine, MachineDye.NONE, EggPrinterScene.FULL_ENERGY_FE, 0, 0);
                            machine.setItem(2, ItemStack.EMPTY);
                        }
                    });
            play.context.waitFor(client ->
                    masters.stream()
                            .map(master -> machine(client.level, master))
                            .allMatch(machine ->
                                    machine.bedded()
                                            && machine.eggSpot(1) != null
                                            && machine.eggSpot(2) == null));
        }

        /** Fills the nest of the working machine. Due eggs turn in the order of their places. */
        private void loadWorker(boolean due) {
            play.world
                    .getServer()
                    .runOnServer(server -> {
                        var machine = IncubatorPlay.machine(server);
                        Bed.MIXED.load(
                                machine, MachineDye.NONE, EggPrinterScene.FULL_ENERGY_FE, 0, 0);
                        if (due) {
                            makeDue(machine);
                        }
                    });
            play.context.waitFor(client -> Bed.MIXED.matches(IncubatorPlay.machine(client.level)));
        }

        private static void makeDue(IncubatorBlockEntity machine) {
            var registries = machine.getLevel().registryAccess();
            CompoundTag save = machine.saveWithFullMetadata(registries);
            var eggs = save.getCompoundOrEmpty(Constants.MODID).getListOrEmpty("eggs");
            int interval = NublarConfig.incubationArmTurnIntervalTicks();
            for (int place = 0; place < EGG_PLACES; place++) {
                eggs.getCompoundOrEmpty(place).putInt("turn_wait", interval + EGG_PLACES - place);
            }
            machine.loadWithComponents(
                    TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
        }

        private void awaitFirstTurn() {
            play.context.waitFor(
                    client ->
                            IncubatorPlay.machine(client.level).armEvent().kind()
                                    == ArmEvent.Kind.TURN,
                    START_TICKS);
        }

        private ArmEvent event() {
            return play.context.computeOnClient(
                    client -> IncubatorPlay.machine(client.level).armEvent());
        }

        private static int ticks(ArmEvent event) {
            if (event.kind() == ArmEvent.Kind.RETURN) {
                return ArmTimeline.RETURN_TICKS;
            }
            return event.chainStep() == 1
                    ? ArmTimeline.FIRST_TURN_TICKS
                    : ArmTimeline.CHAIN_TURN_TICKS;
        }

        /** Runs the frozen world to the end of a move and returns the next one. */
        private ArmEvent next(ArmEvent event) {
            frames.restoreClock();
            long end = event.startGameTime() + ticks(event);
            frames.step(Math.toIntExact(end - frames.gameTime()));
            play.context.waitFor(
                    client -> !IncubatorPlay.machine(client.level).armEvent().equals(event));
            return event();
        }

        /** Sets the client clock to each tick of a move and measures the arm that it draws. */
        private void measure(ArmEvent event, int move) {
            for (int tick = 0; tick < ticks(event); tick++) {
                long time = event.startGameTime() + tick;
                int at = tick;
                play.context.runOnClient(client -> {
                    client.level.setTimeFromServer(time);
                    List<DrawnCube> arm = arm(client);
                    samples++;
                    for (var neighbour : NEIGHBOURS.entrySet()) {
                        List<DrawnCube> glass = glass(client, neighbour.getValue());
                        Cut cut = deepest(arm, glass);
                        Deepest found =
                                deepest.computeIfAbsent(neighbour.getKey(), _ -> new Deepest());
                        found.take(cut, new Moment(event, move, at));
                    }
                });
            }
        }

        private static List<DrawnCube> arm(Minecraft client) {
            List<DrawnCube> arm =
                    DrawnCube.of(client, MASTER).stream()
                            .filter(cube -> cube.bone().startsWith("RoboticHand"))
                            .toList();
            require(!arm.isEmpty(), "The renderer drew no arm");
            return arm;
        }

        /** Returns the lower and the upper dome. The other cubes of the bone are housing. */
        private static List<DrawnCube> glass(Minecraft client, BlockPos master) {
            var lid = machine(client.level, master).lid();
            require(
                    !lid.up() && !lid.moving(client.level.getGameTime()),
                    "The dome of the neighbour at " + master + " opened");
            List<DrawnCube> glass =
                    DrawnCube.of(client, master).stream()
                            .filter(cube -> cube.bone().equals("cover") && cube.index() < 2)
                            .toList();
            require(glass.size() == 2, "The renderer drew no dome at " + master);
            return glass;
        }

        private static Cut deepest(List<DrawnCube> arm, List<DrawnCube> glass) {
            Cut worst = null;
            for (DrawnCube cube : arm) {
                for (DrawnCube dome : glass) {
                    double depth = cube.depthIn(dome);
                    if (worst == null || depth > worst.depthPx()) {
                        worst = new Cut(depth, cube.bone(), cube.index());
                    }
                }
            }
            return worst;
        }

        private static void report(String name, Deepest found) {
            Cut cut = found.cut;
            Moment moment = found.moment;
            ArmFrame frame = new ArmFrame();
            ArmTimeline.pose(
                    moment.event(), moment.event().startGameTime() + moment.tick(), 0, frame);
            Constants.LOG.info(
                    "[F18] X12 deepest cut {}, {}: {} px, cube {} of {}, yaw {}, tick {} of move {}"
                            + " ({}, egg place {}); {} ticks with a cut",
                    cut.depthPx() > 0 ? "FINDING" : "none (below 0 is the gap)",
                    name,
                    number(cut.depthPx()),
                    cut.cube(),
                    cut.bone(),
                    number(frame.yaw),
                    moment.tick(),
                    moment.move(),
                    moment.event().kind(),
                    moment.event().place(),
                    found.ticksWithCut);
        }

        private static String number(double value) {
            return String.format(Locale.ROOT, "%.3f", value);
        }

        /** Runs the same chain again without the machines behind, up to the worst moment. */
        private void takePictures(Deepest worst) {
            play.world
                    .getServer()
                    .runOnServer(server -> {
                        for (BlockPos master : List.of(BACK, DIAGONAL)) {
                            var level = server.overworld();
                            machine(level, master).clearContent();
                            level.setBlockAndUpdate(master, Blocks.AIR.defaultBlockState());
                        }
                    });
            play.context.waitFor(client -> {
                var machine = IncubatorPlay.machine(client.level);
                ArmEvent event = machine.armEvent();
                // The end of a return sends no sync, so the client can keep the return.
                boolean rests =
                        event.kind() == ArmEvent.Kind.REST
                                || event.kind() == ArmEvent.Kind.RETURN
                                        && ArmTimeline.over(event, client.level.getGameTime());
                return rests
                        && !machine.lid().up()
                        && !machine.lid().moving(client.level.getGameTime());
            });
            loadWorker(false);
            play.pictures.look(SHOULDER, FROM_FRONT);
            play.pictures.picture("f18_x12_rest");

            loadWorker(true);
            awaitFirstTurn();
            try (Restore _ = frames.freeze()) {
                ArmEvent event = event();
                for (int move = 1; move < worst.moment.move(); move++) {
                    event = next(event);
                }
                require(
                        event.kind() == worst.moment.event().kind()
                                && event.place() == worst.moment.event().place(),
                        "The second chain is another one: " + event);
                long time = event.startGameTime() + worst.moment.tick();
                double depth =
                        play.context.computeOnClient(client -> {
                            client.level.setTimeFromServer(time);
                            return deepest(arm(client), glass(client, SIDE)).depthPx();
                        });
                Constants.LOG.info(
                        "[F18] X12 the pictures show {} px, measured {} px",
                        number(depth),
                        number(worst.cut.depthPx()));
                picture("f18_x12_above", BOTH, FROM_ABOVE, time);
                picture("f18_x12_close", SHOULDER, FROM_FRONT, time);
                picture("f18_x12_back", SHOULDER, FROM_BEHIND, time);
            }
        }

        /** A frozen frame shows the end of the tick, so its clock is one tick behind. */
        private void picture(String name, AABB box, Vec3 direction, long shownTime) {
            play.pictures.look(box, direction);
            play.pictures.hideHud(true);
            try {
                play.context.runOnClient(client -> client.level.setTimeFromServer(shownTime - 1));
                play.scene.capture(name);
            } finally {
                play.pictures.hideHud(false);
            }
        }
    }

    /**
     * The worst pair of cubes of one pose.
     *
     * @param depthPx how far the cube is in the glass, or the gap below 0, in model pixels
     * @param cube the number of the cube in its bone, from 0, as in the model file
     */
    private record Cut(double depthPx, String bone, int cube) {}

    /**
     * A tick of the chain.
     *
     * @param move the number of the arm's move in the chain, from 1
     * @param tick the ticks since the start of that move
     */
    private record Moment(ArmEvent event, int move, int tick) {}

    /** The worst pose of all that were measured against one neighbour. */
    private static final class Deepest {
        private Cut cut;
        private Moment moment;
        private int ticksWithCut;

        void take(Cut next, Moment when) {
            if (next.depthPx() > 0) {
                ticksWithCut++;
            }
            if (cut == null || next.depthPx() > cut.depthPx()) {
                cut = next;
                moment = when;
            }
        }
    }

    /**
     * One cube of the model where the renderer draws it.
     *
     * @param index the number of the cube in its bone, from 0
     * @param corners the corners of its faces in the world; each corner comes up to three times
     */
    private record DrawnCube(String bone, int index, List<Vec3> corners) {
        private static final int FACE_CORNERS = 4;
        private static final double PIXELS_PER_BLOCK = 16;
        private static final double SAME_DIRECTION = 0.999_9;
        private static final double NO_LENGTH = 1.0E-6;

        /** Draws the machine as the frame does and returns its cubes. Client thread only. */
        static List<DrawnCube> of(Minecraft client, BlockPos master) {
            var machine = ScreenFrames.machine(client.level, master);
            var dispatcher = client.getBlockEntityRenderDispatcher();
            var state = dispatcher.tryExtractRenderState(machine, 0, null, true);
            require(state != null, "The renderer does not draw the machine at " + master);
            require(
                    dispatcher.getRenderer(machine) instanceof GeoBlockRenderer<?, ?>,
                    "No GeckoLib renderer for the machine at " + master);
            var renderer = (GeoBlockRenderer<?, ?>) dispatcher.getRenderer(machine);
            BakedGeoModel model =
                    renderer.getGeoModel().getBakedModel(Constants.modLoc("block/incubator"));

            List<Named> order = new ArrayList<>();
            for (GeoBone bone : model.topLevelBones()) {
                collect(bone, order);
            }
            int size = order.stream().mapToInt(Named::vertices).sum();
            ModelReader reader = new ModelReader(size);
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), reader, camera);
            require(
                    reader.model != null,
                    "No pass of the machine at " + master + " draws the whole model");

            List<DrawnCube> cubes = new ArrayList<>();
            int at = 0;
            Vec3 corner = Vec3.atLowerCornerOf(master);
            for (Named cube : order) {
                List<Vec3> corners =
                        reader.model.subList(at, at + cube.vertices()).stream()
                                .map(corner::add)
                                .toList();
                cubes.add(new DrawnCube(cube.bone(), cube.index(), corners));
                at += cube.vertices();
            }
            return cubes;
        }

        /** Lists the cubes in the order in which GeckoLib draws them: a bone, then its children. */
        private static void collect(GeoBone bone, List<Named> order) {
            if (bone instanceof CuboidGeoBone cuboid) {
                for (int index = 0; index < cuboid.cubes.length; index++) {
                    int faces = 0;
                    for (var quad : cuboid.cubes[index].quads()) {
                        faces += quad == null ? 0 : 1;
                    }
                    order.add(new Named(bone.name(), index, faces * FACE_CORNERS));
                }
            }
            for (GeoBone child : bone.children()) {
                collect(child, order);
            }
        }

        /**
         * Returns the length of the shortest move that takes this cube out of the other one, in
         * model pixels. Below 0 is the width of the widest gap between the two along one of the
         * tested directions, which is never more than their distance.
         */
        double depthIn(DrawnCube other) {
            List<Vec3> mine = edges();
            List<Vec3> theirs = other.edges();
            List<Vec3> directions = new ArrayList<>(mine);
            directions.addAll(theirs);
            for (Vec3 a : mine) {
                for (Vec3 b : theirs) {
                    Vec3 across = a.cross(b);
                    if (across.length() > NO_LENGTH) {
                        directions.add(across.normalize());
                    }
                }
            }
            double least = Double.MAX_VALUE;
            for (Vec3 direction : directions) {
                least = Math.min(least, overlap(corners, other.corners, direction));
            }
            return least * PIXELS_PER_BLOCK;
        }

        private static double overlap(List<Vec3> mine, List<Vec3> theirs, Vec3 direction) {
            double[] a = span(mine, direction);
            double[] b = span(theirs, direction);
            return Math.min(a[1] - b[0], b[1] - a[0]);
        }

        private static double[] span(List<Vec3> points, Vec3 direction) {
            double least = Double.MAX_VALUE;
            double most = -Double.MAX_VALUE;
            for (Vec3 point : points) {
                double at = point.dot(direction);
                least = Math.min(least, at);
                most = Math.max(most, at);
            }
            return new double[] {least, most};
        }

        /** Returns the three directions of the cube's edges, which are also those of its faces. */
        private List<Vec3> edges() {
            List<Vec3> found = new ArrayList<>(3);
            for (int face = 0; face < corners.size(); face += FACE_CORNERS) {
                for (int side = 0; side < 2; side++) {
                    Vec3 edge = corners.get(face + side + 1).subtract(corners.get(face + side));
                    Vec3 direction = edge.normalize();
                    if (edge.length() > NO_LENGTH
                            && found.stream()
                                    .noneMatch(known ->
                                            Math.abs(known.dot(direction)) > SAME_DIRECTION)) {
                        found.add(direction);
                    }
                }
            }
            require(found.size() == 3, "Cube " + index + " of " + bone + " has edges " + found);
            return found;
        }
    }

    /**
     * A cube in the draw order.
     *
     * @param vertices the vertices of its faces; the file can leave a face out
     */
    private record Named(String bone, int index, int vertices) {}

    /** Keeps the corners of the first pass that draws the whole model. */
    private static final class ModelReader extends SubmitNodeStorage {
        private final int size;
        private List<Vec3> model;

        ModelReader(int size) {
            this.size = size;
        }

        @Override
        public void submitCustomGeometry(
                PoseStack pose, RenderType type, CustomGeometryRenderer renderer) {
            List<Vec3> corners = new ArrayList<>(size);
            renderer.render(pose.last(), new CornerReader(corners));
            if (model == null && corners.size() == size) {
                model = corners;
            }
        }
    }

    private static final class CornerReader extends VertexReader {
        private final List<Vec3> corners;

        CornerReader(List<Vec3> corners) {
            this.corners = corners;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            corners.add(new Vec3(x, y, z));
            return this;
        }
    }
}
