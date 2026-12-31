package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A flat world by day with dinosaurs in it, seen by a spectator with a narrow view and no HUD. The
 * test sets the place, the age and the needs of each animal. GameTest thread only: each method
 * schedules its own work on the client or the server.
 */
final class AnimalScene {
    /** The height of the feet of an animal that stands on the grass. */
    static final int GROUND_Y = -60;

    /** The surface of still water, above the bottom of its highest block. */
    static final double SURFACE_IN_BLOCK = 8.0 / 9.0;

    /** The yaw of an animal that looks to higher x. */
    static final float EAST = -90F;

    /** The yaw of an animal that looks to lower x. */
    static final float WEST = 90F;

    /** The direction to a camera that looks to higher z. Higher x is on its left. */
    static final Vec3 FROM_NORTH = new Vec3(0, 0, -1);

    /** The shape of the window, for which {@link EggScene#distance} fits a box. */
    static final int PICTURE_WIDTH = 1280;

    static final int PICTURE_HEIGHT = 720;

    /** The clip that moves the legs at any pace: the mix of the walk and the run of the animal. */
    static final String GAIT = "move.gait";

    /** The walls of a tank and of the ground beside it are this much higher than the bank. */
    private static final int WALL_BLOCKS = 6;

    private static final int NARROW_FOV_DEGREES = 30;
    private static final int CAMERA_SETTLE_TICKS = 3;
    private static final double PLACE_TOLERANCE = 0.01;

    /** Vanilla makes the culling box larger by this much before it looks for it in the view. */
    private static final double CULLING_INFLATE = 0.5;

    /** Neither drops nor neighbour updates: the water stays where the test puts it. */
    private static final int FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    final ClientGameTestContext context;
    final TestSingleplayerContext world;
    final PlayerInput input;
    private final List<String> notes = new ArrayList<>();
    private @Nullable Path lastPicture;

    AnimalScene(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        this.input = new PlayerInput(context, world);
        for (String rule : new String[] {"advance_time", "advance_weather", "spawn_mobs"}) {
            this.input.command("gamerule minecraft:" + rule + " false");
        }
        this.input.command("time set 1000");
        this.input.command("weather clear");
        this.input.gameMode(GameType.SPECTATOR);
    }

    // The view.

    /** Hides the HUD and narrows the view until the restore. */
    Restore narrowView() {
        return hiddenHudView(NARROW_FOV_DEGREES);
    }

    /** Hides the HUD and sets the view angle until the restore. */
    Restore hiddenHudView(int fovDegrees) {
        int fov = this.context.computeOnClient(client -> client.options.fov().get());
        double effects =
                this.context.computeOnClient(client -> client.options.fovEffectScale().get());
        setView(fovDegrees, 0, true);
        return () -> setView(fov, effects, false);
    }

    /** Sets the view angle, and hides the HUD or shows it. */
    void setView(int fovDegrees, double effects, boolean isHudHidden) {
        this.context.runOnClient(client -> {
            client.options.fov().set(fovDegrees);
            client.options.fovEffectScale().set(effects);
            if (client.gui.hud.isHidden() != isHudHidden) {
                client.gui.hud.toggle();
            }
        });
        this.context.waitTicks(CAMERA_SETTLE_TICKS);
    }

    /**
     * Puts the camera on the line from the middle of the box in this direction, at the least
     * distance at which the whole box is in the picture, and turns it to the middle.
     */
    void look(AABB box, Vec3 direction) {
        double distance =
                this.context.computeOnClient(client -> EggScene.distance(client, box, direction));
        lookFrom(box.getCenter().add(direction.normalize().scale(distance)), box.getCenter());
    }

    /** Puts the camera at a place, turns it to a point and waits until all chunks are drawn. */
    void lookFrom(Vec3 eye, Vec3 target) {
        lookFrom(
                eye,
                target,
                () -> {
                    this.world.getConnection().waitForChunksDownload();
                    this.world.getConnection().waitForChunksRender();
                });
    }

    /**
     * As {@link #lookFrom(Vec3, Vec3)}, with the wait of the frame rates: for a render distance
     * above that of the other scenes, at which Fabric's own wait never ends.
     */
    void lookFar(Vec3 eye, Vec3 target, int timeoutTicks) {
        lookFrom(
                eye,
                target,
                () -> FramePerformance.awaitChunks(this.context, this.world, timeoutTicks));
    }

    private void lookFrom(Vec3 eye, Vec3 target, Runnable chunks) {
        double eyeHeight =
                this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
        this.input.stand(eye.subtract(0, eyeHeight, 0), target);
        chunks.run();
        this.context.waitTicks(CAMERA_SETTLE_TICKS);
        Vec3 camera =
                this.context.computeOnClient(client -> client.gameRenderer.mainCamera().position());
        require(camera.distanceTo(eye) < PLACE_TOLERANCE, camera + " is not at " + eye);
    }

    /** Saves a picture of this tick, and a note on each of the animals. */
    Path capture(String name, UUID... animals) {
        Path picture =
                this.context.takeScreenshot(
                        TestScreenshotOptions.of(name).withSize(PICTURE_WIDTH, PICTURE_HEIGHT));
        for (UUID id : animals) {
            note(name + ": " + onClient(id, AnimalScene::describe));
        }
        this.lastPicture = picture;
        return picture;
    }

    /** Keeps a line for {@link #saveNotes}. */
    void note(String line) {
        this.notes.add(line);
    }

    /** Saves the notes beside the pictures. */
    void saveNotes(String name) {
        require(this.lastPicture != null, "No picture for the notes " + this.notes);
        PictureSheet.notes(this.lastPicture, name, this.notes);
    }

    /** Returns how many entities the game drew in the last frame. */
    int drawnEntities() {
        return this.context.computeOnClient(client ->
                client.gameRenderer.gameRenderState().levelRenderState.lastEntityRenderStateCount);
    }

    /** Returns true when the hitbox alone, which vanilla would test, is in the view. */
    boolean isHitboxInView(UUID id) {
        return onClient(
                id,
                animal ->
                        Minecraft.getInstance()
                                .gameRenderer
                                .mainCamera()
                                .getCullFrustum()
                                .isVisible(animal.getBoundingBox().inflate(CULLING_INFLATE)));
    }

    // The blocks.

    /** Sets a box of blocks, with no neighbour updates. */
    void fill(BlockPos first, BlockPos last, Block block) {
        BlockState state = block.defaultBlockState();
        this.world
                .getServer()
                .runOnServer(server -> {
                    for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
                        server.overworld().setBlock(pos, state, FLAGS);
                    }
                });
    }

    /**
     * Builds water on the grass, with a wall of barriers round it. The camera sees through the wall
     * in the north, so the whole body of a swimmer shows from the side. The wall in the south is
     * grey.
     *
     * @param water the water: whole blocks, from the grass up
     * @param bankBlocks how far the bank goes on in the east; 0 for a barrier there too
     * @param bankAbove how many blocks the bank is above the top water block
     */
    void buildPond(AABB water, int bankBlocks, int bankAbove) {
        BlockPos first = BlockPos.containing(water.minX, water.minY, water.minZ);
        BlockPos last = BlockPos.containing(water.maxX - 1, water.maxY - 1, water.maxZ - 1);
        BlockPos end = last.offset(bankBlocks, bankAbove, 0);
        BlockPos wallTop = end.offset(1, WALL_BLOCKS, 1);
        fill(first.offset(-1, 0, -1), wallTop, Blocks.BARRIER);
        fill(
                new BlockPos(first.getX(), first.getY(), last.getZ() + 1),
                new BlockPos(end.getX(), last.getY(), last.getZ() + 1),
                Blocks.SMOOTH_STONE);
        fill(first, end.above(WALL_BLOCKS), Blocks.AIR);
        if (bankBlocks > 0) {
            fill(new BlockPos(last.getX() + 1, first.getY(), first.getZ()), end, Blocks.STONE);
        }
        fill(first, last, Blocks.WATER);
        this.world.getConnection().waitForClientboundPackets();
    }

    // The animals.

    /** Adds an animal of its own species with every value of its age, and waits for the client. */
    UUID spawn(EntityType<? extends Dinosaur> type, double fraction, Vec3 feet, float yaw) {
        return add(level -> create(level, type, fraction, feet, yaw));
    }

    /** Adds an animal that has no behaviours: it does only what the test asks. */
    UUID spawnWithNoWill(
            EntityType<? extends Dinosaur> type, double fraction, Vec3 feet, float yaw) {
        return add(level -> {
            Dinosaur animal = create(level, type, fraction, feet, yaw);
            // Before its first tick, so no behaviour starts.
            animal.removeFreeWill();
            return animal;
        });
    }

    private UUID add(Function<ServerLevel, Dinosaur> maker) {
        UUID id =
                this.world
                        .getServer()
                        .computeOnServer(server -> {
                            Dinosaur animal = maker.apply(server.overworld());
                            require(
                                    server.overworld().addFreshEntity(animal),
                                    animal + " was not added");
                            return animal.getUUID();
                        });
        this.context.waitFor(client -> client.level.getEntity(id) instanceof Dinosaur);
        return id;
    }

    private static Dinosaur create(
            ServerLevel level,
            EntityType<? extends Dinosaur> type,
            double fraction,
            Vec3 feet,
            float yaw) {
        Dinosaur animal = type.create(level, EntitySpawnReason.EVENT);
        require(animal != null, "No animal of " + type);
        animal.snapTo(feet.x, feet.y, feet.z, yaw, 0F);
        animal.setYBodyRot(yaw);
        animal.setYHeadRot(yaw);
        animal.prepareSpawn(DefaultBase.cleanGenome(type), fraction);
        return animal;
    }

    /** Takes an animal out of the world and waits until the client has none. */
    void discard(UUID id) {
        runOnServer(id, Dinosaur::discard);
        this.context.waitFor(client -> client.level.getEntity(id) == null);
    }

    /** Runs work on the server's copy of an animal. */
    void runOnServer(UUID id, Consumer<Dinosaur> work) {
        this.world.getServer().runOnServer(server -> work.accept(animal(server.overworld(), id)));
    }

    /** Computes a value from the server's copy of an animal. */
    <T> T onServer(UUID id, Function<Dinosaur, T> work) {
        return this.world
                .getServer()
                .computeOnServer(server -> work.apply(animal(server.overworld(), id)));
    }

    /** Computes a value from the client's copy of an animal, which is the one that is drawn. */
    <T> T onClient(UUID id, Function<Dinosaur, T> work) {
        return this.context.computeOnClient(client -> work.apply(animal(client.level, id)));
    }

    /**
     * Waits until the client's copy of an animal passes the check.
     *
     * @return the ticks that it took
     */
    int waitForClient(UUID id, Predicate<Dinosaur> check, int ticks, String what) {
        for (int tick = 0; tick < ticks; tick++) {
            if (onClient(id, check::test)) {
                return tick;
            }
            this.context.waitTick();
        }
        throw new IllegalStateException(
                "Not in " + ticks + " ticks: " + what + "; " + onClient(id, AnimalScene::describe));
    }

    private static Dinosaur animal(Level level, UUID id) {
        require(level.getEntity(id) instanceof Dinosaur, "No animal " + id);
        return (Dinosaur) level.getEntity(id);
    }

    /** Returns the box that holds the drawn model in its bind pose, at the place of the animal. */
    static AABB modelBox(Dinosaur animal) {
        EntityDimensions bounds = animal.modelBounds();
        double half = bounds.width() * animal.scaleFactor() / 2;
        double halfBody = animal.bodyBox().width() / 2;
        Vec3 feet = animal.position();
        return new AABB(
                feet.x - half,
                feet.y,
                feet.z - halfBody,
                feet.x + half,
                feet.y + bounds.height() * animal.scaleFactor(),
                feet.z + halfBody);
    }

    /** Returns the names of the clips that the client plays on an animal now. */
    static Set<String> clips(Dinosaur animal) {
        AnimatableManager<Dinosaur> manager =
                animal.getAnimatableInstanceCache().getManagerForId(animal.getId());
        Set<String> names = new TreeSet<>();
        for (AnimationController<Dinosaur> controller :
                manager.getAnimationControllers().values()) {
            RawAnimation raw = controller.getCurrentRawAnimation();
            // The stance holds the legs of a standing animal. It plays no clip of the files.
            boolean isStance = controller.getName().equals("stance");
            if (controller.getPlayState() == PlayState.CONTINUE && raw != null && !isStance) {
                names.add(raw.getAnimationStages().getFirst().animationName());
            }
        }
        return names;
    }

    /** Returns the share of the run clip that the pace of the last tick gives the legs, 0 to 1. */
    static double runShare(Dinosaur animal) {
        double blocks = Math.hypot(animal.getX() - animal.xo, animal.getZ() - animal.zo);
        GaitMix.Numbers gait = new GaitNumbers().of(animal);
        return MassRules.runClipShare(20 * blocks, gait.walkClipSpeed(), gait.runClipSpeed());
    }

    /** Returns what a person needs to read a picture of the animal. */
    static String describe(Dinosaur animal) {
        return "%s at %.3f %.3f %.3f, height %.3f, yaw %.1f, body %.1f, swims %s, clips %s"
                .formatted(
                        EntityType.getKey(animal.getType()).getPath(),
                        animal.getX(),
                        animal.getY(),
                        animal.getZ(),
                        animal.bodyBox().height(),
                        animal.getYRot(),
                        animal.yBodyRot,
                        animal.getEntityData().get(Dinosaur.IS_SWIMMING_STATE),
                        animal.level().isClientSide() ? clips(animal) : "of the client only");
    }
}
