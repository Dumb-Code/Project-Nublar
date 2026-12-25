package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Two herds for the cost of drawing, seen from above at 12 to 24 blocks: 20 adult Gallimimus, ten
 * of each sex, and behind them ten adult Dilophosaurus, five of each sex. Each animal has a colour
 * set of its own, with an opaque colour on every colour layer, and stands still with its main idle
 * clip only. The fixture counts what the renderer submits for them in one frame; it times nothing.
 * GameTest thread only, but for {@link #count(Minecraft)} and {@link #describe}, which run on the
 * client thread.
 */
final class HerdCostCases {
    static final int GALLIMIMUS = 20;
    static final int DILOPHOSAURUS = 10;

    /** The base pass's colour has this layer name, also in a species with no such row. */
    private static final String BASE_LAYER = "base";

    /** The old gender gene of a male. */
    private static final double MALE_GENE = 2.0;

    private static final double NEAREST_BLOCKS = 12;
    private static final double FARTHEST_BLOCKS = 24;

    /** The camera, so high that the front rows do not hide the ones behind them. */
    private static final Vec3 EYE = new Vec3(0, 12, 0);

    /** What the camera looks at: the middle of the herds. */
    private static final Vec3 MIDDLE = new Vec3(0, 1.5, 9.5);

    /**
     * The rows from the front to the back. At a view angle of 70 degrees and a picture of 16 to 9,
     * each animal is whole in the picture.
     */
    private static final List<Row> ROWS =
            List.of(
                    new Row(Body.GALLIMIMUS, 5, 4, 5),
                    new Row(Body.GALLIMIMUS, 7.6, 5, 5),
                    new Row(Body.GALLIMIMUS, 10.2, 6, 5),
                    new Row(Body.GALLIMIMUS, 12.8, 5, 5.5),
                    new Row(Body.DILOPHOSAURUS, 15.4, 5, 6.7),
                    new Row(Body.DILOPHOSAURUS, 17.8, 4, 6.7),
                    new Row(Body.DILOPHOSAURUS, 20, 1, 0));

    /** The step of the hue from one layer to the next: neighbours never look alike. */
    private static final double LAYER_HUE_STEP = 0.38;

    private static final float SATURATION = 0.75F;
    private static final float BRIGHTNESS = 0.85F;

    private static final int CLIENT_TIMEOUT_TICKS = 200;
    private static final int CHUNK_TIMEOUT_TICKS = 1200;
    private static final int SETTLE_TICKS = 20;
    private static final double PLACE_TOLERANCE = 0.01;

    private final ClientGameTestContext context;
    private final Map<Body, List<UUID>> herds;

    private HerdCostCases(ClientGameTestContext context, Map<Body, List<UUID>> herds) {
        this.context = context;
        this.herds = herds;
    }

    /**
     * Moves the camera above a place, adds the two herds south of it and waits until the client
     * draws them. The ground must be flat and free 21 blocks to the south and 16 to each side. The
     * world may be frozen.
     *
     * @param ground the place on the ground below the camera
     */
    static HerdCostCases place(
            ClientGameTestContext context, TestSingleplayerContext world, Vec3 ground) {
        // The camera goes there first: a client gets no animal from far away.
        look(context, world, ground);
        BlockPos middle = BlockPos.containing(ground.add(MIDDLE));
        world.getServer()
                .waitFor(server -> server.overworld().isLoaded(middle), CHUNK_TIMEOUT_TICKS);
        Map<Body, List<UUID>> herds =
                world.getServer().computeOnServer(server -> spawn(server.overworld(), ground));
        context.waitFor(
                client ->
                        herds.values().stream()
                                .flatMap(List::stream)
                                .allMatch(id -> client.level.getEntity(id) instanceof Dinosaur),
                CLIENT_TIMEOUT_TICKS);
        world.getConnection().waitForChunksRender(false, CHUNK_TIMEOUT_TICKS);
        context.waitTicks(SETTLE_TICKS);
        return new HerdCostCases(context, herds);
    }

    /** Puts the camera to where all animals are in view, and waits for it. */
    private static void look(
            ClientGameTestContext context, TestSingleplayerContext world, Vec3 ground) {
        world.getServer()
                .runOnServer(server -> {
                    var player = world.getConnection().getServerPlayer();
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                });
        Vec3 eye = ground.add(EYE);
        double eyeHeight = context.computeOnClient(client -> (double) client.player.getEyeHeight());
        new PlayerInput(context, world).stand(eye.subtract(0, eyeHeight, 0), ground.add(MIDDLE));
        // No wait for the download: with 12 chunks the server never sends the whole square.
        world.getConnection().waitForChunksRender(false, CHUNK_TIMEOUT_TICKS);
        context.waitTicks(SETTLE_TICKS);
        Vec3 camera =
                context.computeOnClient(client -> client.gameRenderer.mainCamera().position());
        require(camera.distanceTo(eye) < PLACE_TOLERANCE, camera + " is not at " + eye);
    }

    private static Map<Body, List<UUID>> spawn(ServerLevel level, Vec3 ground) {
        Map<Body, List<UUID>> herds = new EnumMap<>(Body.class);
        for (Row row : ROWS) {
            List<UUID> herd = herds.computeIfAbsent(row.body(), body -> new ArrayList<>());
            for (int place = 0; place < row.animals(); place++) {
                int number = herd.size();
                Gender sex = number % 2 == 0 ? Gender.FEMALE : Gender.MALE;
                DinoData genome =
                        genome(row.body(), sex, colours(row.body(), sex, number, sizeOf(row)));
                herd.add(addStill(level, row.body(), genome, ground.add(row.offset(place))));
            }
        }
        return herds;
    }

    private static int sizeOf(Row row) {
        return row.body() == Body.GALLIMIMUS ? GALLIMIMUS : DILOPHOSAURUS;
    }

    /** Returns the colours of one animal: its own hue on the base, another on each layer. */
    private static Map<String, LayerColour> colours(
            Body body, Gender sex, int number, int herdSize) {
        Map<String, LayerColour> colours = new LinkedHashMap<>();
        for (String layer : colourLayers(body, sex)) {
            double hue = Mth.frac((double) number / herdSize + colours.size() * LAYER_HUE_STEP);
            colours.put(layer, LayerColour.of(Mth.hsvToRgb((float) hue, SATURATION, BRIGHTNESS)));
        }
        return colours;
    }

    /**
     * Returns the names of the layers of a species that take a colour, the base first: every row of
     * its own set but the details.
     */
    static Set<String> colourLayers(Body body, Gender sex) {
        Set<String> names = new LinkedHashSet<>();
        names.add(BASE_LAYER);
        for (SpeciesLayers.Layer layer :
                SpeciesLayers.of(EntityType.getKey(body.type()), VariantLayer.OWN_SET, sex)) {
            if (layer.kind() != SpeciesLayers.Kind.DETAIL) {
                names.add(layer.name());
            }
        }
        return names;
    }

    /** Returns a clean genome of a sex with a saved colour on the named layers of its own set. */
    static DinoData genome(Body body, Gender sex, Map<String, LayerColour> colours) {
        DinoData genome = DefaultBase.cleanGenome(body.type());
        if (sex == Gender.MALE) {
            genome.setGeneValue(GeneInit.GENDER.get(), MALE_GENE);
        }
        Map<VariantLayer, LayerColour> own = new LinkedHashMap<>();
        colours.forEach((layer, colour) -> own.put(VariantLayer.ownSet(layer), colour));
        return genome.withLayerColours(own);
    }

    /**
     * Adds an adult with no AI that stands side-on and plays its main idle clip only, with the head
     * up. The client has its body turned from the first frame on, so it also stands right in a
     * frozen world, where no tick turns a body. Server thread only.
     *
     * @return its id
     */
    static UUID addStill(ServerLevel level, Body body, DinoData genome, Vec3 feet) {
        Dinosaur animal = body.type().create(level, EntitySpawnReason.COMMAND);
        require(animal != null, "Could not make a " + body);
        animal.snapTo(feet.x, feet.y, feet.z, StillAnimalScene.SIDE_ON, 0);
        animal.setYBodyRot(StillAnimalScene.SIDE_ON);
        animal.setYHeadRot(StillAnimalScene.SIDE_ON);
        // With no AI the server leaves the value of the herd as it is.
        animal.setNoAi(true);
        animal.getEntityData().set(Dinosaur.HERD_TRAVELS, true);
        animal.prepareSpawn(genome, 1);
        require(level.addFreshEntity(animal), body + " did not spawn at " + feet);
        return animal.getUUID();
    }

    /** Draws the base texture alone on every dinosaur, until the restore. */
    Restore layersOff() {
        boolean before = DebugFlags.skipDinoColourLayers;
        DebugFlags.skipDinoColourLayers = true;
        return () -> DebugFlags.skipDinoColourLayers = before;
    }

    /** Counts both herds in the frame that shows now; see {@link #count(Minecraft)}. */
    List<Count> count() {
        return this.context.computeOnClient(this::count);
    }

    /**
     * Counts what the renderer submits for each herd in the frame that shows now. Client thread
     * only.
     *
     * @return the Gallimimus first, then the Dilophosaurus
     * @throws IllegalStateException if an animal is missing or is not whole in the picture at 12 to
     *     24 blocks, if a herd does not have as many males as females, or if two animals of a herd
     *     have the same colours
     */
    List<Count> count(Minecraft client) {
        int drawn =
                client.gameRenderer.gameRenderState().levelRenderState.lastEntityRenderStateCount;
        require(
                drawn >= GALLIMIMUS + DILOPHOSAURUS,
                "The game drew only " + drawn + " entities in its last frame");
        return List.of(
                count(client, Body.GALLIMIMUS, GALLIMIMUS),
                count(client, Body.DILOPHOSAURUS, DILOPHOSAURUS));
    }

    private Count count(Minecraft client, Body body, int animals) {
        List<UUID> herd = this.herds.getOrDefault(body, List.of());
        require(herd.size() == animals, herd.size() + " " + body + " spawned, not " + animals);
        Vec3 eye = client.gameRenderer.mainCamera().position();
        Matrix4f view =
                client.gameRenderer.mainCamera().getViewRotationProjectionMatrix(new Matrix4f());
        Count count = Count.NONE;
        int males = 0;
        Set<Map<VariantLayer, LayerColour>> colourSets = new HashSet<>();
        for (UUID id : herd) {
            Dinosaur animal = EggScene.dinosaur(client.level, id);
            DrawnAnimal drawn = DrawnAnimal.of(client, animal);
            double blocks = eye.distanceTo(animal.position());
            require(
                    blocks >= NEAREST_BLOCKS && blocks <= FARTHEST_BLOCKS,
                    animal + " is " + blocks + " blocks away");
            require(
                    isInPicture(drawn.box(animal.position()), eye, view),
                    animal + " is not whole in the picture");
            count = count.with(body, blocks, drawn);
            males += animal.isMale() ? 1 : 0;
            colourSets.add(animal.getDinoData().layerColours());
        }
        require(2 * males == animals, males + " of " + animals + " " + body + " are male");
        require(
                colourSets.size() == animals,
                animals + " " + body + " have only " + colourSets.size() + " colour sets");
        return count;
    }

    private static boolean isInPicture(AABB box, Vec3 eye, Matrix4f viewProjection) {
        for (double x : new double[] {box.minX, box.maxX}) {
            for (double y : new double[] {box.minY, box.maxY}) {
                for (double z : new double[] {box.minZ, box.maxZ}) {
                    // The camera's matrix turns and projects places relative to the camera.
                    Vector4f clip =
                            new Vector4f(
                                            (float) (x - eye.x),
                                            (float) (y - eye.y),
                                            (float) (z - eye.z),
                                            1)
                                    .mul(viewProjection);
                    if (clip.w <= 0 || Math.abs(clip.x) > clip.w || Math.abs(clip.y) > clip.w) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Returns the counts of both herds as one line of a report. Client thread only. */
    String describe(Minecraft client) {
        return count(client).stream().map(Count::toString).collect(Collectors.joining("; "));
    }

    /**
     * One row of a herd, across the view, with its middle in front of the camera.
     *
     * @param body the species
     * @param southBlocks how far south of the camera it stands
     * @param animals how many animals stand in it
     * @param spacingBlocks from one animal to the next
     */
    private record Row(Body body, double southBlocks, int animals, double spacingBlocks) {
        Vec3 offset(int place) {
            double fromMiddle = place - (this.animals - 1) / 2.0;
            return new Vec3(fromMiddle * this.spacingBlocks, 0, this.southBlocks);
        }
    }

    /**
     * What the renderer submits for a herd in one frame.
     *
     * @param species the path of the species' id
     * @param animals the drawn animals
     * @param nearestBlocks from the camera to the feet of the nearest animal
     * @param farthestBlocks from the camera to the feet of the farthest animal
     * @param fewestPasses the passes of the animal with the fewest
     * @param mostPasses the passes of the animal with the most
     * @param passes the passes of all animals
     * @param vertices the vertices of all passes of all animals
     */
    record Count(
            String species,
            int animals,
            double nearestBlocks,
            double farthestBlocks,
            int fewestPasses,
            int mostPasses,
            int passes,
            int vertices) {
        private static final Count NONE =
                new Count("", 0, Double.MAX_VALUE, 0, Integer.MAX_VALUE, 0, 0, 0);

        /** Returns this count with one more animal of the herd. */
        private Count with(Body body, double blocks, DrawnAnimal drawn) {
            int more = drawn.types().size();
            return new Count(
                    EntityType.getKey(body.type()).getPath(),
                    this.animals + 1,
                    Math.min(this.nearestBlocks, blocks),
                    Math.max(this.farthestBlocks, blocks),
                    Math.min(this.fewestPasses, more),
                    Math.max(this.mostPasses, more),
                    this.passes + more,
                    this.vertices + drawn.vertices());
        }

        @Override
        public String toString() {
            return String.format(
                    Locale.ROOT,
                    "%d %s at %.1f to %.1f blocks, %d to %d passes per animal, %d passes and %d"
                            + " vertices per frame",
                    this.animals,
                    this.species,
                    this.nearestBlocks,
                    this.farthestBlocks,
                    this.fewestPasses,
                    this.mostPasses,
                    this.passes,
                    this.vertices);
        }
    }
}
