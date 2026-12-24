package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.clientgametest.DrawnFrames.Frame;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * F2.1A scene 2: an animal dies and leaves a carcass. The animals are adults, side-on with the head
 * at the right, on a light blue floor at noon.
 *
 * <ul>
 *   <li>{@code carcass_<species>_dying}: the last moment of the death. The animal is red all over.
 *       A Tyrannosaurus, Velociraptor, Dilophosaurus, Triceratops and Brachiosaurus lies on the
 *       floor as its death clip lays it. The Gallimimus stands: its clip is missing.
 *   <li>{@code carcass_<species>_lying}: the carcass in the same place and the same pose, in the
 *       colours of the living animal and not red. The Tyrannosaurus has green patches, as its
 *       genome says. No body lies deep in the floor, and none has a shadow.
 *   <li>{@code carcass_tyrannosaurus_falls_5}, {@code _10} and {@code _15}: 5, 10 and 15 ticks
 *       after the death. The red animal goes down in one movement and never lies on its back or
 *       stands on its side with stiff legs.
 *   <li>{@code carcass_tint_steps}: four Tyrannosaurus carcasses from above, side by side: from the
 *       left fresh, then a quarter, a half and three quarters of a day old. Each is clearly darker
 *       than the one at its left.
 *   <li>{@code carcass_tint_steps_green}: the same with green patches, which also get greyer.
 * </ul>
 */
public final class CarcassClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1600, 700, 2);
    private static final float DEADLY = 100_000F;
    private static final LayerColour GREEN = LayerColour.of(0x3C_8C_50);

    /** The rows of the overlay texture: vanilla's red of a hurt body, and none. */
    private static final int RED_ROW = 3;

    private static final int NO_RED_ROW = 10;

    /** How much redder the pixels of the dying animal are than those of its carcass, 0 to 255. */
    private static final double MIN_REDNESS = 25;

    /** A jump of a pose that a player beside the animal does not see: under two pixels of it. */
    private static final double SAME_POSE_BLOCKS = 0.1;

    /** The carcass lies in exactly the last frame of the clip. */
    private static final double SAME_FRAME_BLOCKS = 0.005;

    /** The blend from the idle pose into the clip, which a clip that starts from rest lacks. */
    private static final int BLEND_TICKS = 8;

    /** A frame of the death differs from the clip by less than this share of the body's height. */
    private static final double CLIP_SHARE = 0.05;

    private static final int FRAMES_PER_TICK = 4;
    private static final int FALL_END_TICKS = 12;
    private static final int[] FALL_TICKS = {5, 10, 15};

    /** A death clip moves a part of the body by more than this share of the body's height. */
    private static final double FALL_SHARE = 0.25;

    /** The deepest part of a lying body is less than this share of its height in the floor. */
    private static final double LYING_DEPTH_SHARE = 0.06;

    /** The deepest that a part of the Triceratops goes into the floor while it falls, in blocks. */
    private static final double TRICERATOPS_FALL_DEPTH = 0.22;

    private static final int LYING_TICKS = 40;
    private static final int LATE_TICKS = 40;

    private static final int CARCASS_TICKS = 24_000;
    private static final int STEPS = 4;
    private static final int[] BRIGHTNESS = {255, 217, 179, 140};

    /**
     * How far a texel of a darkened skin may be off, 0 to 255: each layer is rounded when it gets
     * darker and again when it is laid.
     */
    private static final int TEXEL_ROUNDING = 3;

    /** A green carcass loses at least this share of its brightness and saturation in each step. */
    private static final double MIN_LOSS = 0.02;

    /** The frames that a new skin and its way back from the graphics card may take, in ticks. */
    private static final int SKIN_TIMEOUT_TICKS = 100;

    private static final double TINT_SPACING_BLOCKS = 5.5;

    /** What a carcass has left until its next tint step when it comes into the world. */
    private static final int BEFORE_STEP_TICKS = 60;

    private static final String DEATH_TIME_KEY = "death_game_time";

    private static final int REX_STAGES = 4;
    private static final int AFTER_CLICK_TICKS = 20;

    /** Two repeats of the held button, and less than the ten ticks between two harvests. */
    private static final int HOLD_TICKS = 8;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.eggs.narrowView();
                    Restore _ = scene.noHud()) {
                for (Body body : Body.values()) {
                    die(scene, body);
                }
                tintSteps(scene, clean(Body.TYRANNOSAURUS), "carcass_tint_steps", true);
                tintSteps(scene, green(), "carcass_tint_steps_green", false);
                harvest(scene);
            }
            scene.report();
        }
    }

    private static DinoData clean(Body body) {
        return DefaultBase.cleanGenome(body.type());
    }

    private static DinoData green() {
        DinoData genome = clean(Body.TYRANNOSAURUS);
        String variant = genome.lookChoices().phenotype().modelVariant();
        return genome.withLayerColours(Map.of(new VariantLayer(variant, "base"), GREEN));
    }

    /**
     * The ticks from the death to the carcass: the length of the clip and 8 more for the blend into
     * it and a late client, or vanilla's 20 with no clip.
     */
    private static int deathTicks(Body body) {
        return switch (body) {
            case GALLIMIMUS -> 20;
            case TYRANNOSAURUS -> 28;
            case DILOPHOSAURUS -> 37;
            case VELOCIRAPTOR -> 43;
            case TRICERATOPS -> 53;
            case BRACHIOSAURUS -> 173;
        };
    }

    // The death.

    /** One adult dies for the checks, and others for the pictures. */
    private static void die(StillAnimalScene scene, Body body) {
        DinoData genome = body == Body.TYRANNOSAURUS ? green() : clean(body);
        List<DrawnAnimal> clip =
                scene.eggs.context.computeOnClient(client -> clip(client, body, genome));
        checkClip(scene, body, clip);
        scene.look(lyingBox(body, clip));

        // A picture takes a tick or two, and would hide the last frame of the death.
        Death checked = watchDeath(scene, body, genome, clip, Map.of());
        // The client hears of the death a tick late, and in the last tick the carcass is there.
        double late = checked.lastTick() - deathTicks(body);
        scene.check(
                Math.abs(late) <= 2,
                body + " lay dying for " + checked.lastTick() + " ticks, not " + deathTicks(body));
        checkCarcass(scene, body, clip, checked);
        scene.eggs.clear();

        String name = "carcass_" + body.name().toLowerCase(Locale.ROOT);
        String dying = name + "_dying";
        int lastMoment = (int) checked.lastTick() - 1;
        Death shown = watchDeath(scene, body, genome, clip, Map.of(lastMoment, dying));
        checkRedness(scene, body, shown.pictures().get(dying), scene.picture(name + "_lying"));
        scene.eggs.clear();

        if (body == Body.TYRANNOSAURUS) {
            Map<Integer, String> falls = new TreeMap<>();
            for (int tick : FALL_TICKS) {
                falls.put(tick, name + "_falls_" + tick);
            }
            watchDeath(scene, body, genome, clip, falls);
            scene.eggs.clear();
        }
    }

    /**
     * The clip lays the animal down: without this check, an animal that plays no clip at all would
     * agree with its display animal, which plays none either. The clip of the Gallimimus is
     * missing.
     */
    private static void checkClip(StillAnimalScene scene, Body body, List<DrawnAnimal> clip) {
        double fall = clip.getLast().farthest(clip.getFirst());
        Constants.LOG.info("Playtest: the death clip moves {} by {} blocks", body, fall);
        scene.check(
                body == Body.GALLIMIMUS
                        ? fall < SAME_FRAME_BLOCKS
                        : fall > FALL_SHARE * body.modelTop,
                "The death clip moves " + body + " by " + fall + " blocks");
        double lying = depth(clip.getLast());
        double falling =
                clip.stream().mapToDouble(CarcassClientGameTest::depth).max().orElseThrow();
        Constants.LOG.info(
                "Playtest: {} lies {} blocks in the floor, in the fall {}", body, lying, falling);
        scene.check(
                lying < LYING_DEPTH_SHARE * body.modelTop,
                body + " lies " + lying + " blocks in the floor");
        scene.check(
                body != Body.TRICERATOPS || falling < TRICERATOPS_FALL_DEPTH,
                body + " falls " + falling + " blocks into the floor");
    }

    /** Returns how far the lowest corner of a model is under the floor, in blocks. */
    private static double depth(DrawnAnimal drawn) {
        return -drawn.box(Vec3.ZERO).minY;
    }

    /** Returns the box round the animal at the end of its fall and when it lies. */
    private static AABB lyingBox(Body body, List<DrawnAnimal> clip) {
        AABB box = clip.getLast().box(StillAnimalScene.SPOT);
        for (int tick = deathTicks(body) - FALL_END_TICKS; tick < deathTicks(body); tick++) {
            box = box.minmax(clip.get(tick * FRAMES_PER_TICK).box(StillAnimalScene.SPOT));
        }
        return box;
    }

    /**
     * Kills an adult and checks each frame until its carcass is there.
     *
     * @param pictures the names of the pictures to take, by the first tick of the death for each
     */
    private static Death watchDeath(
            StillAnimalScene scene,
            Body body,
            DinoData genome,
            List<DrawnAnimal> clip,
            Map<Integer, String> pictures) {
        UUID id = scene.spawn(body, genome, 1, StillAnimalScene.SPOT);
        ClientGameTestScreenshots.requireEntityInView(scene.eggs.context, id, "carcass of " + body);
        DrawnFrames frames = scene.onClient(id, DrawnFrames::start);
        scene.change(id, CarcassClientGameTest::kill);
        try {
            return watchFrames(scene, body, clip, frames, pictures);
        } finally {
            scene.eggs.context.runOnClient(client -> frames.stop());
        }
    }

    private static Death watchFrames(
            StillAnimalScene scene,
            Body body,
            List<DrawnAnimal> clip,
            DrawnFrames frames,
            Map<Integer, String> pictures) {
        Frame last = null;
        NavigableMap<Integer, String> left = new TreeMap<>(pictures);
        Map<String, Path> taken = new HashMap<>();
        int emptyTicks = 0;
        for (int tick = 0; tick < deathTicks(body) + LATE_TICKS; tick++) {
            scene.eggs.context.waitTick();
            List<Frame> drawn = scene.eggs.context.computeOnClient(client -> frames.take());
            emptyTicks = drawn.isEmpty() ? emptyTicks + 1 : 0;
            scene.check(emptyTicks <= 1, body + " is not drawn for " + emptyTicks + " ticks");
            for (Frame now : drawn) {
                if (now.deathTime() > 0) {
                    last = now;
                    checkRed(scene, body, now);
                    checkPose(scene, body, now, clip);
                } else if (now.isDead() && last != null) {
                    require(left.isEmpty(), "The death of " + body + " ended before " + left);
                    return new Death(last.drawn(), last.deathTime(), now.drawn(), taken);
                }
            }
            if (last != null && !left.isEmpty() && last.deathTime() >= left.firstKey()) {
                String name = left.pollFirstEntry().getValue();
                taken.put(name, scene.picture(name));
            }
        }
        throw new IllegalStateException(body + " left no carcass");
    }

    private static void kill(Dinosaur animal) {
        ServerLevel level = (ServerLevel) animal.level();
        animal.hurtServer(level, level.damageSources().genericKill(), DEADLY);
        require(animal.isDeadOrDying(), animal + " lives");
    }

    /**
     * Plays the death clip of a species on an animal in no world, whose death time stays 0, so that
     * nothing else can turn it. The last frame is long after the end of the clip.
     */
    private static List<DrawnAnimal> clip(Minecraft client, Body body, DinoData genome) {
        Dinosaur display = StillAnimalScene.display(client, body, genome);
        display.setHealth(0);
        List<DrawnAnimal> frames = new ArrayList<>();
        for (int tick = 0; tick < deathTicks(body) + LATE_TICKS; tick++) {
            display.tickCount = tick;
            for (int part = 0; part < FRAMES_PER_TICK; part++) {
                frames.add(DrawnAnimal.of(client, display, (float) part / FRAMES_PER_TICK));
            }
        }
        return frames;
    }

    /** Returns the tick of the clip whose frame is the nearest to a drawing. */
    private static double nearest(List<DrawnAnimal> clip, DrawnAnimal drawn) {
        int nearest = 0;
        for (int frame = 1; frame < clip.size(); frame++) {
            if (drawn.mean(clip.get(frame)) < drawn.mean(clip.get(nearest))) {
                nearest = frame;
            }
        }
        return (double) nearest / FRAMES_PER_TICK;
    }

    /** Every pass of the dying animal has vanilla's red. */
    private static void checkRed(StillAnimalScene scene, Body body, Frame now) {
        Set<Integer> rows = now.drawn().overlayRows();
        scene.check(
                rows.equals(Set.of(RED_ROW)),
                body + " has the overlay rows " + rows + " in tick " + now.deathTime());
    }

    /** The dying animal moves by its clip only: nothing rolls it over a second time. */
    private static void checkPose(
            StillAnimalScene scene, Body body, Frame now, List<DrawnAnimal> clip) {
        if (now.deathTime() < BLEND_TICKS) {
            return;
        }
        int frame = (int) (nearest(clip, now.drawn()) * FRAMES_PER_TICK);
        double nearest = now.drawn().mean(clip.get(frame));
        scene.check(
                nearest < CLIP_SHARE * body.modelTop,
                body
                        + " is "
                        + nearest
                        + " blocks from every frame of its clip in tick "
                        + now.deathTime());
    }

    /** The carcass is the last frame of the clip from its first drawn frame on. */
    private static void checkCarcass(
            StillAnimalScene scene, Body body, List<DrawnAnimal> clip, Death death) {
        DrawnAnimal carcass = death.carcass();
        DrawnAnimal lastDying = death.lastDying();
        double fromClip = carcass.farthest(clip.getLast());
        double jump = carcass.farthest(lastDying);
        String shown =
                body
                        + " is drawn dying until its tick "
                        + death.lastTick()
                        + ", at tick "
                        + nearest(clip, lastDying)
                        + " of the clip with its blend; then a part jumps "
                        + jump
                        + " blocks (mean "
                        + carcass.mean(lastDying)
                        + ") into the carcass";
        Constants.LOG.info("Playtest: {}; {} from the end of the clip", shown, fromClip);
        scene.check(
                fromClip < SAME_FRAME_BLOCKS,
                body + ": the carcass is " + fromClip + " blocks off the last frame of the clip");
        scene.check(jump < SAME_POSE_BLOCKS, shown);
        scene.check(
                carcass.overlayRows().equals(Set.of(NO_RED_ROW)),
                body + ": the carcass has the overlay rows " + carcass.overlayRows());
        scene.check(
                carcass.types().equals(lastDying.types())
                        && carcass.colours().equals(lastDying.colours()),
                body + ": the carcass has another skin: " + carcass.types());
        checkNoShadow(scene, body, death);

        lying(scene, body);
        scene.eggs.context.waitTicks(LYING_TICKS);
        double moved = lying(scene, body).farthest(carcass);
        scene.check(
                moved < SAME_FRAME_BLOCKS,
                body + ": the lying carcass moved by " + moved + " blocks in 40 ticks");
    }

    /** The body lies beside its position, and a shadow there would lie beside the body. */
    private static void checkNoShadow(StillAnimalScene scene, Body body, Death death) {
        List<Float> dying = death.lastDying().shadowRadii();
        List<Float> carcass = death.carcass().shadowRadii();
        scene.check(
                dying.isEmpty() && carcass.isEmpty(),
                body + " has the shadows " + dying + " while it dies and " + carcass + " after it");
    }

    /** Checks that the only carcass lies where the animal died; returns its drawing. */
    private static DrawnAnimal lying(StillAnimalScene scene, Body body) {
        Vec3 place =
                scene.eggs.context.computeOnClient(client -> onlyCarcass(client, body).position());
        double off = place.distanceTo(StillAnimalScene.SPOT);
        scene.check(
                off < SAME_FRAME_BLOCKS,
                body + ": the carcass lies " + off + " blocks from the place of the death");
        return scene.eggs.context.computeOnClient(
                client -> DrawnAnimal.of(client, onlyCarcass(client, body)));
    }

    private static CarcassEntity onlyCarcass(Minecraft client, Body body) {
        List<CarcassEntity> found = carcasses(client);
        require(found.size() == 1, body + " left " + found);
        return found.getFirst();
    }

    /** The animal's own pixels are redder while it dies than when it lies there. */
    private static void checkRedness(StillAnimalScene scene, Body body, Path dying, Path lying) {
        BufferedImage first = Pictures.read(dying);
        BufferedImage second = Pictures.read(lying);
        double sum = 0;
        int count = 0;
        for (int y = 0; y < first.getHeight(); y++) {
            for (int x = 0; x < first.getWidth(); x++) {
                int before = first.getRGB(x, y);
                int after = second.getRGB(x, y);
                if (Pictures.differs(before, after, Pictures.CHANGE)) {
                    sum += redness(before) - redness(after);
                    count++;
                }
            }
        }
        double redder = count == 0 ? 0 : sum / count;
        Constants.LOG.info("Playtest: {} is redder by {} in {} pixels", body, redder, count);
        scene.check(
                count > first.getWidth() * first.getHeight() / 100 && redder > MIN_REDNESS,
                body + " is redder by " + redder + " in " + count + " pixels while it dies");
    }

    private static double redness(int rgb) {
        return ((rgb >> 16) & 0xFF) - (((rgb >> 8) & 0xFF) + (rgb & 0xFF)) / 2.0;
    }

    private static List<CarcassEntity> carcasses(Minecraft client) {
        List<CarcassEntity> found = new ArrayList<>();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof CarcassEntity carcass) {
                found.add(carcass);
            }
        }
        return found;
    }

    // The tint.

    /** Four carcasses, of which three reach their next tint step while the client looks. */
    private static void tintSteps(
            StillAnimalScene scene, DinoData genome, String picture, boolean isWhite) {
        List<UUID> ids = new ArrayList<>();
        for (int step = 0; step < STEPS; step++) {
            // The camera looks south, so east is on the left.
            Vec3 feet =
                    StillAnimalScene.SPOT.add(
                            ((STEPS - 1) / 2.0 - step) * TINT_SPACING_BLOCKS, 0, 0);
            long age = step == 0 ? 0 : step * CARCASS_TICKS / STEPS - BEFORE_STEP_TICKS;
            ids.add(scene.eggs.onServer(level -> carcass(level, genome, feet, age)));
        }
        scene.eggs.context.waitFor(client -> carcasses(client).size() == STEPS);
        List<Integer> before = steps(scene, ids);
        scene.check(before.equals(List.of(0, 0, 1, 2)), "The early tint steps are " + before);

        double half = STEPS * TINT_SPACING_BLOCKS / 2;
        double reach = Body.TYRANNOSAURUS.reach;
        scene.eggs.look(
                new AABB(
                        StillAnimalScene.SPOT.add(-half, 0, -reach),
                        StillAnimalScene.SPOT.add(half, 1, reach)),
                EggScene.ABOVE);
        scene.eggs.context.waitTicks(BEFORE_STEP_TICKS);
        List<Integer> after = steps(scene, ids);
        scene.check(after.equals(List.of(0, 1, 2, 3)), "The tint steps are " + after);
        checkColours(scene, ids, isWhite);
        scene.picture(picture);
        scene.eggs.clear();
    }

    /** Puts a carcass of an adult of this genome into the world that died this long ago. */
    private static UUID carcass(ServerLevel level, DinoData genome, Vec3 feet, long ageTicks) {
        Dinosaur animal = Body.TYRANNOSAURUS.type().create(level, EntitySpawnReason.COMMAND);
        require(animal != null, "Could not make a Tyrannosaurus");
        // The head points at the camera.
        animal.snapTo(feet.x, feet.y, feet.z, 180, 0);
        animal.setYBodyRot(180);
        animal.prepareSpawn(genome, 1);
        CarcassEntity.spawnFrom(animal);
        CarcassEntity fresh =
                level.getEntitiesOfClass(CarcassEntity.class, AABB.ofSize(feet, 1, 1, 1))
                        .getFirst();
        TagValueOutput saved =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, level.registryAccess());
        fresh.saveWithoutId(saved);
        CompoundTag tag = saved.buildResult();
        fresh.discard();
        // The loaded carcass is a new one.
        tag.remove("UUID");
        tag.putLong(DEATH_TIME_KEY, level.getGameTime() - ageTicks);
        Entity old =
                EntityType.loadEntityRecursive(
                        EntityInit.CARCASS.get(),
                        tag,
                        level,
                        EntitySpawnReason.LOAD,
                        loaded -> loaded);
        require(old != null && level.addFreshEntity(old), "No carcass loaded from " + tag);
        return old.getUUID();
    }

    private static List<Integer> steps(StillAnimalScene scene, List<UUID> ids) {
        return scene.eggs.context.computeOnClient(
                client -> ids.stream().map(id -> carcass(client, id).tintStep()).toList());
    }

    private static CarcassEntity carcass(Minecraft client, UUID id) {
        if (client.level.getEntity(id) instanceof CarcassEntity carcass) {
            return carcass;
        }
        throw new IllegalStateException("The client lacks the carcass " + id);
    }

    /**
     * The finished skin gets darker in each step, and nothing else does: the one pass draws it in
     * white. In a skin with no saved colour each texel has the brightness of its step, 15 % less
     * for each; a green skin also gets greyer.
     */
    private static void checkColours(StillAnimalScene scene, List<UUID> ids, boolean isWhite) {
        List<int[]> skins = new ArrayList<>();
        for (int step = 0; step < STEPS; step++) {
            skins.add(texels(scene, awaitSkin(scene, ids.get(step), step)));
        }
        for (int step = 1; step < STEPS; step++) {
            if (isWhite) {
                checkBrightness(scene, skins.getFirst(), skins.get(step), step);
            } else {
                checkLoss(scene, Tone.of(skins.get(step - 1)), Tone.of(skins.get(step)), step);
            }
        }
    }

    /**
     * Waits until a carcass draws the finished skin of a tint step, and checks that it draws it in
     * one white pass.
     *
     * @return the texture of the skin
     */
    private static Identifier awaitSkin(StillAnimalScene scene, UUID id, int step) {
        ClientGameTestContext context = scene.eggs.context;
        context.waitFor(client -> finishedSkin(client, id, step) != null, SKIN_TIMEOUT_TICKS);
        return context.computeOnClient(client -> {
            Identifier skin = finishedSkin(client, id, step);
            DrawnAnimal drawn = DrawnAnimal.of(client, carcass(client, id));
            scene.check(
                    drawn.types().equals(List.of(RenderTypes.entityCutout(skin))),
                    "Step " + step + " draws " + drawn.types() + ", not only " + skin);
            scene.check(
                    drawn.colours().equals(List.of(Set.of(ARGB.white(1F)))),
                    "Step " + step + " draws its skin in the colours " + drawn.colours());
            return skin;
        });
    }

    /** Returns the skin that a carcass draws, or null while it is not the one of the tint step. */
    private static @Nullable Identifier finishedSkin(Minecraft client, UUID id, int step) {
        Dinosaur animal = carcass(client, id).displayAnimal();
        if (animal == null) {
            return null;
        }
        Identifier skin = SkinLooks.skinOf(animal, FrameCount.now());
        BakeKey key = SkinBaker.get().keyOf(skin);
        DrawnSkin state = animal.drawnSkin();
        boolean isFinished = state.waitingFor() == null && !state.isStandIn();
        return isFinished && key != null && key.carcassStep() == step ? skin : null;
    }

    /** Reads the texels of a texture back from the graphics card, as ARGB. */
    private static int[] texels(StillAnimalScene scene, Identifier texture) {
        AtomicReference<int[]> read = new AtomicReference<>();
        scene.eggs.context.runOnClient(client ->
                readBack(client.getTextureManager().getTexture(texture).getTexture(), read::set));
        scene.eggs.context.waitFor(_ -> read.get() != null, SKIN_TIMEOUT_TICKS);
        return read.get();
    }

    /**
     * Asks for the texels of a texture, as {@code TextureUtil.writeAsPNG} does: the graphics card
     * gives them in a later frame.
     */
    private static void readBack(GpuTexture texture, Consumer<int[]> result) {
        int count = texture.getWidth(0) * texture.getHeight(0);
        GpuBuffer buffer =
                RenderSystem.getDevice()
                        .createBuffer(
                                () -> "Skin of a carcass",
                                GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST,
                                (long) count * Integer.BYTES);
        Runnable copied =
                () -> {
                    int[] argb = new int[count];
                    try (GpuBufferSlice.MappedView view = buffer.map(true, false)) {
                        ByteBuffer data = view.data();
                        for (int texel = 0; texel < count; texel++) {
                            argb[texel] = ARGB.fromABGR(data.getInt(texel * Integer.BYTES));
                        }
                    }
                    buffer.close();
                    result.accept(argb);
                };
        RenderSystem.getDevice()
                .createCommandEncoder()
                .copyTextureToBuffer(texture, buffer, 0, copied, 0);
    }

    /** Each texel of a skin with no saved colour is the fresh one times the brightness. */
    private static void checkBrightness(StillAnimalScene scene, int[] fresh, int[] dark, int step) {
        require(fresh.length == dark.length, "The skins of two steps have two sizes");
        int solid = 0;
        int most = 0;
        int cutouts = 0;
        for (int texel = 0; texel < fresh.length; texel++) {
            if (ARGB.alpha(fresh[texel]) != ARGB.alpha(dark[texel])) {
                cutouts++;
            } else if (ARGB.alpha(fresh[texel]) != 0) {
                solid++;
                most = Math.max(most, farthest(fresh[texel], dark[texel], BRIGHTNESS[step]));
            }
        }
        Constants.LOG.info("Playtest: step {} is off by {} in {} texels", step, most, solid);
        require(solid > 0, "The skin of a carcass is clear");
        scene.check(
                most <= TEXEL_ROUNDING,
                "A texel of step " + step + " is " + most + " off its brightness");
        scene.check(cutouts == 0, cutouts + " texels of step " + step + " show or hide");
    }

    /** Returns how far a texel is from the fresh one times a brightness of 0 to 255. */
    private static int farthest(int fresh, int dark, int brightness) {
        int farthest = 0;
        for (int shift = 0; shift < 24; shift += 8) {
            int wanted = Math.round(((fresh >> shift) & 0xFF) * brightness / 255F);
            farthest = Math.max(farthest, Math.abs(((dark >> shift) & 0xFF) - wanted));
        }
        return farthest;
    }

    private static void checkLoss(StillAnimalScene scene, Tone before, Tone after, int step) {
        Constants.LOG.info("Playtest: from {} to {} in step {}", before, after, step);
        scene.check(
                after.brightness() < before.brightness() * (1 - MIN_LOSS),
                "The green skin is not darker in step " + step + ": " + before + ", " + after);
        scene.check(
                after.saturation() < before.saturation() * (1 - MIN_LOSS),
                "The green skin is not greyer in step " + step + ": " + before + ", " + after);
        scene.check(after.saturation() > 0, "The green skin is grey in step " + step);
    }

    /**
     * The mean colour strength of a skin.
     *
     * @param brightness the mean of the highest channel of each texel, 0 to 255
     * @param saturation how far the highest and the lowest channel are apart, as a share of the
     *     highest one: 0 for a grey skin
     */
    private record Tone(double brightness, double saturation) {
        static Tone of(int[] skin) {
            long highest = 0;
            long lowest = 0;
            int solid = 0;
            for (int argb : skin) {
                if (ARGB.alpha(argb) != 0) {
                    int red = ARGB.red(argb);
                    int green = ARGB.green(argb);
                    int blue = ARGB.blue(argb);
                    highest += Math.max(red, Math.max(green, blue));
                    lowest += Math.min(red, Math.min(green, blue));
                    solid++;
                }
            }
            require(solid > 0 && highest > 0, "The skin of a carcass is clear or black");
            return new Tone((double) highest / solid, (double) (highest - lowest) / highest);
        }
    }

    // The harvest.

    /**
     * A real click takes one stage, and one in adventure mode takes none. A right button that is
     * held for a moment is one use too, though the game repeats it every four ticks.
     */
    private static void harvest(StillAnimalScene scene) {
        UUID id =
                scene.eggs.onServer(level ->
                        carcass(level, clean(Body.TYRANNOSAURUS), StillAnimalScene.SPOT, 0));
        scene.eggs.context.waitFor(client -> client.level.getEntity(id) instanceof CarcassEntity);
        requireStages(scene, id, REX_STAGES, "before the first click");

        scene.eggs.input.give(Map.of());
        click(scene, id, GameType.ADVENTURE);
        requireStages(scene, id, REX_STAGES, "after a click in adventure mode");
        click(scene, id, GameType.SURVIVAL);
        requireStages(scene, id, REX_STAGES - 1, "after one click");
        // The player still stands there and looks at the carcass.
        boolean isAimed =
                scene.eggs.context.computeOnClient(client ->
                        client.hitResult instanceof EntityHitResult hit
                                && hit.getEntity().getUUID().equals(id));
        require(isAimed, "The crosshair left the carcass");
        scene.eggs.context.getInput().holdMouseFor(GLFW.GLFW_MOUSE_BUTTON_RIGHT, HOLD_TICKS);
        scene.eggs.context.waitTicks(AFTER_CLICK_TICKS);
        requireStages(scene, id, REX_STAGES - 2, "after one click and one held for 8 ticks");
        scene.eggs.input.gameMode(GameType.SPECTATOR);
        scene.eggs.clear();
    }

    private static void click(StillAnimalScene scene, UUID id, GameType mode) {
        scene.eggs.input.gameMode(mode);
        scene.eggs.input.useOnEntity(StillAnimalScene.SPOT.add(0, 0, -2.8), id);
        // More than the ten ticks between two harvests.
        scene.eggs.context.waitTicks(AFTER_CLICK_TICKS);
    }

    private static void requireStages(StillAnimalScene scene, UUID id, int expected, String when) {
        int server =
                scene.eggs.onServer(level ->
                        level.getEntity(id) instanceof CarcassEntity carcass
                                ? carcass.stagesLeft()
                                : -1);
        int client = scene.eggs.context.computeOnClient(game -> carcass(game, id).stagesLeft());
        scene.check(
                server == expected && client == expected,
                "The carcass has " + server + " stages, on the client " + client + ", " + when);
    }

    /**
     * What the client showed of a whole death.
     *
     * @param lastDying the last frame of the dying animal
     * @param lastTick the ticks since the death in that frame
     * @param carcass the first frame of the carcass
     * @param pictures the pictures by their names
     */
    private record Death(
            DrawnAnimal lastDying,
            float lastTick,
            DrawnAnimal carcass,
            Map<String, Path> pictures) {}
}
