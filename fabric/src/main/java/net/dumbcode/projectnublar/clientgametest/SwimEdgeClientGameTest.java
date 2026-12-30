package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.SURFACE_IN_BLOCK;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dinosaurs in deep water (F2.1, row B130b): the start of a swim that a client hears, the height at
 * which each species floats and the {@code swim} clip. The water is a tank with a wall that the
 * camera sees through, so each picture shows the animal from the side, above and under the water.
 *
 * <p>Code checks, with a listener that is there before the first synced value arrives: a client
 * that starts to track a Gallimimus that already swims hears nothing; one that sees a Gallimimus go
 * from the land into the water hears one start. Each animal starts below its waterline and must
 * rise to it. While it floats it plays its main idle and no other: an idle of the land, such as the
 * sniff at the ground, puts its head under water.
 *
 * <ul>
 *   <li>{@code f21_swim_hatchling_0} to {@code _2}: a Triceratops hatchling, 10 ticks apart. It
 *       floats level at the same height in all three, a little less than half under the water, with
 *       its back and its nostrils dry. It floats still, so its legs do not have to move.
 *   <li>{@code f21_float_<species>}: an adult that lies still in the water, from the side, its nose
 *       to the left. On the four with two legs the head, the neck and the upper third of the trunk
 *       are out. The judge says whether it floats too high or too low for its model: the nostrils
 *       must be above the surface.
 *   <li>{@code f21_swim_<species>_0} and {@code _1}: the same adult while it swims to the left, 10
 *       ticks apart. The legs or the tail have another pose in each, from its {@code swim} clip,
 *       and the body does not sink: its back stays above the water. Of the Brachiosaurus only the
 *       top of the back at the shoulders is out, by about 0.2 blocks, and the neck.
 *   <li>{@code f21_water_<species>}: the same view with no animal, to count its pixels.
 * </ul>
 */
public final class SwimEdgeClientGameTest implements FabricClientGameTest {
    /** Deep enough for a Brachiosaurus, which floats with its feet 5.34 blocks under water. */
    private static final AABB TANK = new AABB(0, GROUND_Y, 8, 40, GROUND_Y + 9, 22);

    private static final double SURFACE = GROUND_Y + 8 + SURFACE_IN_BLOCK;
    private static final double MIDDLE_X = 18;
    private static final double MIDDLE_Z = 14;

    private static final double CAMERA_OVER_SURFACE = 0.1;

    /** Near the wall that the camera looks through. */
    private static final double HATCHLING_Z = 8.6;

    private static final Vec3 ON_LAND = new Vec3(20, GROUND_Y, 2);

    /** Out of the tracking range of every animal, which is 160 blocks. */
    private static final Vec3 FAR_AWAY = new Vec3(600, GROUND_Y + 10, 0);

    private static final double HATCHLING_LINE = 0.108;
    private static final double LINE_TOLERANCE = 0.05;
    private static final double SAME_HEIGHT = 0.01;

    private static final int FLOAT_TICKS = 60;

    /** An idle that began on land is still the clip in the tick that brings the swim flag. */
    private static final int CLIP_CHANGE_TICKS = 5;

    private static final int PICTURE_GAP_TICKS = 10;
    private static final int TRACK_TICKS = 200;
    private static final int SWIM_CLIP_TICKS = 100;
    private static final int WATCH_TICKS = 200;

    /** Each animal starts this far under its line, and must rise to it. */
    private static final double START_BELOW = 0.5;

    private static final double HATCHLING_START_BELOW = 0.1;

    /** The least part of a picture that is hatchling above the water. */
    private static final double HATCHLING_DRY_SHARE = 0.14;

    private static final double HATCHLING_MOST_DRY_SHARE = 0.17;

    /** What an animal that floats still plays, and GeckoLib's name for a blend to rest. */
    private static final Set<String> FLOAT_CLIPS = Set.of("misc.idle", "internal.wait");

    /** The surface has a height of some pixels when the camera is a little above it. */
    private static final int EDGE_PIXELS = 4;

    private static final int QUIET_TICKS = 20;

    /** Every change of a swim that the client heard, by animal. Client thread only. */
    private final Map<UUID, List<Boolean>> heard = new HashMap<>();

    /** What is wrong with a species. The others still get their pictures. */
    private final List<String> faults = new ArrayList<>();

    /** Fabric keeps a listener for the whole run. After the test it does nothing. */
    private boolean isListening;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(SwimEdgeClientGameTest.class)) {
            return;
        }
        // The event comes when the client adds the animal, before the first synced values.
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> this.listenTo(entity));
        context.runOnClient(_ -> this.isListening = true);
        try {
            playScenes(context);
        } finally {
            context.runOnClient(_ -> {
                this.isListening = false;
                this.heard.clear();
            });
        }
        require(this.faults.isEmpty(), "Faults of the swimmers: " + this.faults);
    }

    /** Client thread only. */
    private void listenTo(Entity entity) {
        if (this.isListening && entity instanceof Dinosaur animal) {
            List<Boolean> changes = new ArrayList<>();
            this.heard.put(animal.getUUID(), changes);
            animal.swimEdge().listen(changes::add);
        }
    }

    private void playScenes(ClientGameTestContext context) {
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            scene.buildPond(TANK, 0, 0);
            scene.input.command("forceload add 0 0 40 24");
            try (Restore _ = scene.narrowView()) {
                aClientThatFindsASwimmerHearsNothing(scene);
                aClientThatSeesTheStartHearsItOnce(scene);
                pictureHatchling(scene);
                for (Swimmer swimmer : Swimmer.values()) {
                    pictureAdult(scene, swimmer);
                }
                scene.saveNotes("f21_swim_notes");
                // Also in the log: the end of the world comes before the failure.
                this.faults.forEach(fault -> Constants.LOG.error("Fault: {}", fault));
            }
        }
    }

    // What the client hears.

    private void aClientThatFindsASwimmerHearsNothing(AnimalScene scene) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        UUID id = scene.spawnWithNoWill(type, 1, floating(Swimmer.GALLIMIMUS), EAST);
        scene.waitForClient(id, SwimEdgeClientGameTest::swims, TRACK_TICKS, "it swims");

        lookAtNothing(scene);
        scene.context.waitFor(client -> client.level.getEntity(id) == null, TRACK_TICKS);
        require(
                scene.onServer(id, Dinosaur::waterMode) == Mode.SWIM,
                "The Gallimimus stopped its swim while no client was near");
        this.heard.remove(id);
        scene.look(TANK, FROM_NORTH);
        scene.context.waitFor(client -> client.level.getEntity(id) != null, TRACK_TICKS);
        scene.context.waitTicks(QUIET_TICKS);
        require(scene.onClient(id, SwimEdgeClientGameTest::swims), "The client sees no swim");
        requireHeard(scene, id, List.of(), "found a Gallimimus that swims");

        // The listener works: it hears the end of this swim.
        scene.runOnServer(id, animal -> animal.setPos(ON_LAND));
        scene.waitForClient(id, animal -> !swims(animal), TRACK_TICKS, "it stands on land");
        requireHeard(scene, id, List.of(false), "saw the end of the swim");
        scene.discard(id);
    }

    private static void lookAtNothing(AnimalScene scene) {
        scene.lookFrom(FAR_AWAY, FAR_AWAY.add(1, 0, 0));
    }

    private void aClientThatSeesTheStartHearsItOnce(AnimalScene scene) {
        UUID id = scene.spawnWithNoWill(EntityInit.GALLIMIMUS.get(), 1, ON_LAND, EAST);
        scene.context.waitTicks(QUIET_TICKS);
        requireHeard(scene, id, List.of(), "saw a Gallimimus on land");
        scene.runOnServer(id, animal -> animal.setPos(floating(Swimmer.GALLIMIMUS)));
        scene.waitForClient(id, SwimEdgeClientGameTest::swims, TRACK_TICKS, "it swims");
        scene.context.waitTicks(FLOAT_TICKS);
        requireHeard(scene, id, List.of(true), "saw it go into the water");
        scene.discard(id);
    }

    private void requireHeard(AnimalScene scene, UUID id, List<Boolean> expected, String what) {
        List<Boolean> changes = scene.context.computeOnClient(_ -> this.heard.get(id));
        require(changes != null, "No listener on the animal of a client that " + what);
        require(
                changes.equals(expected),
                "A client that " + what + " heard " + changes + " and not " + expected);
    }

    private static boolean swims(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.IS_SWIMMING_STATE);
    }

    // The pictures.

    private void pictureHatchling(AnimalScene scene) {
        double line = SURFACE - HATCHLING_LINE;
        Vec3 start = new Vec3(MIDDLE_X, line - HATCHLING_START_BELOW, HATCHLING_Z);
        UUID id = scene.spawnWithNoWill(EntityInit.TRICERATOPS.get(), 0, start, EAST);
        floatStill(scene, id, "hatchling");
        scene.look(scene.onClient(id, AnimalScene::modelBox), FROM_NORTH);
        double first = scene.onClient(id, Dinosaur::getY);
        List<Path> pictures = new ArrayList<>();
        for (int picture = 0; picture < 3; picture++) {
            checkLine(scene, id, HATCHLING_LINE, "hatchling");
            double height = scene.onClient(id, Dinosaur::getY);
            if (Math.abs(height - first) >= SAME_HEIGHT) {
                this.faults.add("hatchling bobs from " + first + " to " + height);
            }
            pictures.add(scene.capture("f21_swim_hatchling_" + picture, id));
            scene.context.waitTicks(PICTURE_GAP_TICKS);
        }
        scene.discard(id);
        checkDry(
                scene,
                pictures,
                "hatchling",
                HATCHLING_Z,
                HATCHLING_DRY_SHARE,
                HATCHLING_MOST_DRY_SHARE);
    }

    private void pictureAdult(AnimalScene scene, Swimmer swimmer) {
        String species = swimmer.fileName();
        Vec3 start = floating(swimmer).subtract(0, START_BELOW, 0);
        // Fix the crest before the first size calculation.
        UUID id =
                swimmer == Swimmer.PARASAUROLOPHUS
                        ? GaitMixClientGameTest.Model.PARA.add(scene, start, EAST)
                        : scene.spawnWithNoWill(swimmer.type.get(), 1, start, EAST);
        floatStill(scene, id, species);
        checkLine(scene, id, swimmer.line, species);
        scene.look(aboveSurface(scene.onClient(id, AnimalScene::modelBox)), FROM_NORTH);
        List<Path> pictures = new ArrayList<>();
        pictures.add(scene.capture("f21_float_" + species, id));

        if (startsToSwim(scene, id)) {
            pictureSwim(scene, id, swimmer, pictures);
        } else {
            this.faults.add(species + " never plays its swim clip");
        }
        scene.discard(id);
        checkDry(scene, pictures, species, MIDDLE_Z, swimmer.leastDryShare, swimmer.mostDryShare);
    }

    /**
     * Makes a box higher until its middle, where the camera is, lies above the surface. From below
     * the camera would see the dry part of the animal through the water.
     */
    private static AABB aboveSurface(AABB box) {
        double top = Math.max(box.maxY, 2 * (SURFACE + CAMERA_OVER_SURFACE) - box.minY);
        return box.setMaxY(top);
    }

    /** Waits until the animal is at rest at its line, and looks at its clips in each tick. */
    private void floatStill(AnimalScene scene, UUID id, String species) {
        Set<String> wrong = new TreeSet<>();
        int floating = 0;
        for (int tick = 0; tick < FLOAT_TICKS; tick++) {
            scene.context.waitTick();
            if (scene.onClient(id, SwimEdgeClientGameTest::swims)) {
                floating++;
            }
            if (floating > CLIP_CHANGE_TICKS) {
                wrong.addAll(scene.onClient(id, AnimalScene::clips));
            }
        }
        wrong.removeAll(FLOAT_CLIPS);
        if (!wrong.isEmpty()) {
            this.faults.add(species + " floats with the clips " + wrong);
        }
    }

    private static boolean startsToSwim(AnimalScene scene, UUID id) {
        for (int tick = 0; tick < SWIM_CLIP_TICKS; tick++) {
            swimOn(scene, id);
            if (playsSwim(scene, id)) {
                return true;
            }
        }
        return false;
    }

    private void pictureSwim(AnimalScene scene, UUID id, Swimmer swimmer, List<Path> pictures) {
        String species = swimmer.fileName();
        List<Integer> ticksWithNoClip = new ArrayList<>();
        double way = 0;
        for (int tick = 1; tick <= WATCH_TICKS; tick++) {
            swimOn(scene, id);
            if (!playsSwim(scene, id)) {
                ticksWithNoClip.add(tick);
            }
            way += scene.onClient(id, SwimEdgeClientGameTest::step);
            if (tick == PICTURE_GAP_TICKS || tick == 2 * PICTURE_GAP_TICKS) {
                checkLine(scene, id, swimmer.line, species);
                String name = "f21_swim_" + species + "_" + (tick / PICTURE_GAP_TICKS - 1);
                pictures.add(scene.capture(name, id));
            }
        }
        scene.note(
                "  %s: %.4f blocks per tick, no swim clip in %d of %d ticks: %s"
                        .formatted(
                                species,
                                way / WATCH_TICKS,
                                ticksWithNoClip.size(),
                                WATCH_TICKS,
                                ticksWithNoClip));
        if (!ticksWithNoClip.isEmpty()) {
            this.faults.add(
                    species + " swims " + ticksWithNoClip.size() + " ticks with no swim clip");
        }
    }

    /** Counts the animal above the water in each picture. The animal is gone, the camera is not. */
    private void checkDry(
            AnimalScene scene,
            List<Path> pictures,
            String species,
            double z,
            double leastShare,
            double mostShare) {
        Path empty = scene.capture("f21_water_" + species);
        for (Path picture : pictures) {
            double share = shareAboveSurface(scene, picture, empty, z);
            scene.note(
                    "  %s: %.4f of the picture is animal above the water"
                            .formatted(picture.getFileName(), share));
            if (share < leastShare || share > mostShare) {
                this.faults.add(
                        "%s shows %.4f of animal above the water, not %.4f to %.4f"
                                .formatted(picture.getFileName(), share, leastShare, mostShare));
            }
        }
    }

    private static boolean playsSwim(AnimalScene scene, UUID id) {
        return scene.onClient(id, AnimalScene::clips).contains("swim");
    }

    private static double step(Dinosaur animal) {
        return Math.hypot(animal.getX() - animal.xo, animal.getZ() - animal.zo);
    }

    /** Sends the animal straight on for one tick. */
    private static void swimOn(AnimalScene scene, UUID id) {
        scene.runOnServer(
                id,
                animal ->
                        animal.getMoveControl()
                                .setWantedPosition(
                                        animal.getX() + 4, animal.getY(), animal.getZ(), 1));
        scene.context.waitTick();
    }

    /**
     * Returns the part of a picture that changes above the water when the animal goes. The model
     * can sink while the feet of the entity stay at their height.
     *
     * @param z the place of the animal on the way from the camera
     */
    private static double shareAboveSurface(AnimalScene scene, Path picture, Path empty, double z) {
        BufferedImage before = Pictures.read(empty);
        int row =
                scene.context.computeOnClient(client -> {
                    var camera = client.gameRenderer.mainCamera();
                    double up = (SURFACE - camera.position().y) / (z - camera.position().z);
                    double half = Math.tan(Math.toRadians(camera.getFov() / 2));
                    return (int) (before.getHeight() / 2.0 * (1 - up / half));
                });
        PixelBox dry = new PixelBox(0, 0, before.getWidth(), row - EDGE_PIXELS);
        long count =
                Pictures.changedPixels(before, Pictures.read(picture)).stream()
                        .filter(dry::contains)
                        .count();
        return (double) count / (before.getWidth() * before.getHeight());
    }

    private void checkLine(AnimalScene scene, UUID id, double line, String species) {
        if (!scene.onClient(id, SwimEdgeClientGameTest::swims)) {
            this.faults.add(species + " does not swim");
        }
        double depth = SURFACE - scene.onClient(id, Dinosaur::getY);
        if (Math.abs(depth - line) >= LINE_TOLERANCE) {
            this.faults.add(
                    species + " has its feet " + depth + " blocks under water, and not " + line);
        }
    }

    private static Vec3 floating(Swimmer swimmer) {
        return new Vec3(MIDDLE_X, SURFACE - swimmer.line, MIDDLE_Z);
    }

    /**
     * The adults, how deep the feet of each are under the surface (its waterline times its height),
     * and the least and the most part of a picture that is animal above the water: about nine
     * tenths and twelve tenths of what a run shows. Each fails when it floats with half its height
     * under water: the Triceratops and the Brachiosaurus too low, the others too high.
     */
    private enum Swimmer {
        TYRANNOSAURUS(EntityInit.TYRANNOSAURUS_REX::get, 3.08, 0.02, 0.04),
        VELOCIRAPTOR(EntityInit.VELOCIRAPTOR::get, 1.281, 0.02, 0.034),
        DILOPHOSAURUS(EntityInit.DILOPHOSAURUS::get, 2.0468, 0.031, 0.046),
        GALLIMIMUS(EntityInit.GALLIMIMUS::get, 2.112, 0.015, 0.024),
        TRICERATOPS(EntityInit.TRICERATOPS::get, 1.35, 0.134, 0.19),
        BRACHIOSAURUS(EntityInit.BRACHIOSAURUS::get, 12.43 * 0.43, 0.0165, 0.022),
        // Provisional picture limits until the first shared round measures the dry silhouette.
        PARASAUROLOPHUS(EntityInit.PARASAUROLOPHUS::get, 4.25 * 0.65, 0.01, 0.15);

        private final Supplier<EntityType<? extends Dinosaur>> type;
        private final double line;
        private final double leastDryShare;
        private final double mostDryShare;

        Swimmer(
                Supplier<EntityType<? extends Dinosaur>> type,
                double line,
                double leastDryShare,
                double mostDryShare) {
            this.type = type;
            this.line = line;
            this.leastDryShare = leastDryShare;
            this.mostDryShare = mostDryShare;
        }

        private String fileName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
