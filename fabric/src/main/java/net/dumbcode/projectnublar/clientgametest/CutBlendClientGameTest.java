package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animation.state.AnimationTimeline;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.DrawnPoses.Frame;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * Something interrupts an animal in the middle of a change of its pose (F1.15). The new motion
 * starts from the pose that the player sees, with no jump back. {@link DrawnPoses} keeps each frame
 * that the game itself draws, and the notes give the largest turn of a bone in each of them. In the
 * frame in which the new clip starts, no bone turns by more than {@value #MOST_DEGREES} degrees.
 *
 * <p>An adult Tyrannosaurus, Brachiosaurus and Velociraptor play three cases each. {@code
 * f115_cut_blend_<species>} shows the animal before the first one: it stands with its nose to the
 * left.
 *
 * <ul>
 *   <li>A hit, 5 ticks after a thirsty animal at water began to lower its head.
 *   <li>A walk, 3 ticks after the animal began to sniff at the ground.
 *   <li>A hit in the first ticks after a walk, while the legs still go back to their stand.
 * </ul>
 *
 * <p>Then a Tyrannosaurus rests, is rested and gets up. The idle that begins for one tick between
 * the two must not show: no bone turns by more than {@value #MOST_DEGREES} degrees in any frame of
 * the whole rise. In {@code f115_cut_blend_rise} it stands on its feet again.
 *
 * <p>The limit does not hold for each later frame of the first three cases, with or without a cut:
 * the walk turns a foot of a Velociraptor by 27 degrees in one tick, its stop by 25, and the clip
 * of a hit turns its head by 17. A frame that is more than a tick after the last one may turn a
 * bone by as much more.
 */
public final class CutBlendClientGameTest implements FabricClientGameTest {
    private static final double MOST_DEGREES = 15;

    private static final String WALK = "move.walk";
    private static final String SNIFF = "sniffground";

    /** GeckoLib's name for the empty clip of a blend to rest. */
    private static final String REST_BLEND = "internal.wait";

    /** The server's change shows on the client a tick later. */
    private static final int HIT_AFTER_TICKS = 4;

    private static final int WALK_AFTER_TICKS = 3;

    /** From the hit to the order to walk in the first try. Each other one goes by the last. */
    private static final int FIRST_ORDER_TICKS = 20;

    private static final int TRIES = 6;
    private static final int SETTLE_TICKS = 20;
    private static final int AFTER_TICKS = 20;
    private static final int SYNC_TICKS = 40;
    private static final int WALK_TICKS = 400;
    private static final int REST_TICKS = 400;
    private static final int WALK_BLOCKS = 6;

    /** Each case has its own ground: the one before leaves its water there. */
    private static final int CASE_BLOCKS = 48;

    private static final int ROW = 12;

    private final List<IllegalStateException> failures = new ArrayList<>();
    private int cases;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(CutBlendClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                for (EntityType<? extends Dinosaur> type :
                        List.of(
                                EntityInit.TYRANNOSAURUS_REX.get(),
                                EntityInit.BRACHIOSAURUS.get(),
                                EntityInit.VELOCIRAPTOR.get())) {
                    play(scene, type, "a hit in a drink", CutBlendClientGameTest::hitInADrink);
                    play(scene, type, "a walk in a sniff", CutBlendClientGameTest::walkInASniff);
                    play(scene, type, "a hit after a walk", CutBlendClientGameTest::hitAfterAWalk);
                }
                play(
                        scene,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        "the rise from a rest",
                        CutBlendClientGameTest::riseFromARest);
            } finally {
                context.runOnClient(_ -> ClientTickWatch.set(null));
            }
            scene.saveNotes("f115_cut_blend_notes");
        }
        if (!this.failures.isEmpty()) {
            IllegalStateException all =
                    new IllegalStateException(this.failures.size() + " of the cases failed");
            this.failures.forEach(all::addSuppressed);
            throw all;
        }
    }

    /** One case with animals of a species, on the ground from {@code x} on. */
    @FunctionalInterface
    private interface Case {
        void play(AnimalScene scene, String name, EntityType<? extends Dinosaur> type, int x);
    }

    /** Plays one case. The others still run when it fails, and the test fails at its end. */
    private void play(
            AnimalScene scene, EntityType<? extends Dinosaur> type, String what, Case played) {
        String name = EntityType.getKey(type).getPath() + ", " + what;
        int x = CASE_BLOCKS * this.cases++;
        try {
            // The client knows an animal only near the camera.
            scene.lookFrom(new Vec3(x + 0.5, GROUND_Y + 5, ROW - 20), placeAt(x));
            played.play(scene, name, type, x);
        } catch (IllegalStateException | AssertionError failure) {
            Constants.LOG.error("Failed in {}", name, failure);
            this.failures.add(new IllegalStateException("In " + name, failure));
            removeAnimals(scene);
        }
    }

    private static void removeAnimals(AnimalScene scene) {
        scene.world
                .getServer()
                .runOnServer(server -> {
                    List<Entity> animals = new ArrayList<>();
                    server.overworld()
                            .getAllEntities()
                            .forEach(entity -> {
                                if (entity instanceof Dinosaur) {
                                    animals.add(entity);
                                }
                            });
                    animals.forEach(Entity::discard);
                });
        scene.world.getConnection().waitForClientboundPackets();
    }

    // The cases.

    private static void hitInADrink(
            AnimalScene scene, String name, EntityType<? extends Dinosaur> type, int x) {
        UUID id = scene.spawn(type, 1, placeAt(x), EAST);
        lookAt(scene, id, 0);
        // The notes need a picture, also when a later case fails.
        scene.capture("f115_cut_blend_" + EntityType.getKey(type).getPath(), id);
        List<Frame> frames =
                watch(
                        scene,
                        id,
                        () -> {
                            scene.runOnServer(id, CutBlendClientGameTest::giveWater);
                            scene.waitForClient(id, Dinosaur::isDrinking, SYNC_TICKS, "it drinks");
                            scene.context.waitTicks(HIT_AFTER_TICKS);
                            scene.runOnServer(id, CutBlendClientGameTest::hit);
                            scene.waitForClient(
                                    id, Dinosaur::isFlinching, SYNC_TICKS, "the hit shows");
                            scene.context.waitTicks(AFTER_TICKS);
                        });
        scene.discard(id);

        int cut = first(frames, 1, frame -> isOf(AnimationChoice.FLINCH, frame.mainClip()));
        require(cut > 0, "No hit shows: " + clips(frames));
        require(
                isOf(AnimationChoice.DRINK, frames.get(cut - 1).mainClip())
                        && isMainBlending(frames, cut - 1),
                "The hit did not cut the blend into the drink: " + clips(frames));
        judgeCut(scene, name, frames, cut);
    }

    /**
     * The order to walk comes before the sniff begins, because an animal needs some ticks to set
     * off. So a hit goes first, and the sniff begins when that is over. A try whose walk comes too
     * early or too late moves the order for the next one.
     */
    private static void walkInASniff(
            AnimalScene scene, String name, EntityType<? extends Dinosaur> type, int x) {
        int orderTicks = FIRST_ORDER_TICKS;
        List<String> tries = new ArrayList<>();
        scene.context.runOnClient(_ -> ClientTickWatch.set(CutBlendClientGameTest::pickTheSniff));
        try {
            for (int i = 0; i < TRIES; i++) {
                List<Frame> frames = hitThenWalk(scene, type, x, orderTicks);
                int free =
                        first(frames, 1, frame -> isOf(AnimationChoice.FLINCH, frame.mainClip()));
                require(free > 0, "No hit shows: " + clips(frames));
                free =
                        first(
                                frames,
                                free,
                                frame -> !isOf(AnimationChoice.FLINCH, frame.mainClip()));
                int cut = first(frames, 1, frame -> WALK.equals(frame.gaitClip()));
                require(free > 0 && cut > 0, "The hit has no end, or no walk: " + clips(frames));
                if (SNIFF.equals(frames.get(cut - 1).mainClip())
                        && isMainBlending(frames, cut - 1)) {
                    judgeCut(scene, name, frames, cut);
                    return;
                }
                double late = frames.get(cut).age() - frames.get(free).age();
                tries.add("%d: %.1f ticks after it, %s".formatted(orderTicks, late, clips(frames)));
                orderTicks = Math.max(0, orderTicks + (int) Math.round(WALK_AFTER_TICKS - late));
            }
        } finally {
            scene.context.runOnClient(_ -> ClientTickWatch.set(null));
        }
        throw new IllegalStateException("No walk began in the blend into the sniff: " + tries);
    }

    private static List<Frame> hitThenWalk(
            AnimalScene scene, EntityType<? extends Dinosaur> type, int x, int orderTicks) {
        UUID id = scene.spawnWithNoWill(type, 1, placeAt(x), EAST);
        lookAt(scene, id, WALK_BLOCKS);
        List<Frame> frames =
                watch(
                        scene,
                        id,
                        () -> {
                            scene.runOnServer(id, CutBlendClientGameTest::hit);
                            scene.context.waitTicks(orderTicks);
                            scene.runOnServer(id, CutBlendClientGameTest::walkEast);
                            scene.waitForClient(
                                    id,
                                    animal -> AnimalScene.clips(animal).contains(WALK),
                                    WALK_TICKS,
                                    "it walks");
                            scene.waitForClient(
                                    id,
                                    animal -> !animal.isFlinching(),
                                    WALK_TICKS,
                                    "the hit ends");
                            scene.context.waitTicks(AFTER_TICKS);
                        });
        scene.discard(id);
        return frames;
    }

    /** The hit comes in the tick in which the client no longer plays the walk. */
    private static void hitAfterAWalk(
            AnimalScene scene, String name, EntityType<? extends Dinosaur> type, int x) {
        Predicate<Dinosaur> walks = animal -> AnimalScene.clips(animal).contains(WALK);
        List<String> tries = new ArrayList<>();
        for (int i = 0; i < TRIES; i++) {
            UUID id = scene.spawnWithNoWill(type, 1, placeAt(x), EAST);
            lookAt(scene, id, WALK_BLOCKS);
            List<Frame> frames =
                    watch(
                            scene,
                            id,
                            () -> {
                                scene.runOnServer(id, CutBlendClientGameTest::walkEast);
                                scene.waitForClient(id, walks, WALK_TICKS, "it walks");
                                scene.waitForClient(id, walks.negate(), WALK_TICKS, "it stops");
                                scene.runOnServer(id, CutBlendClientGameTest::hit);
                                scene.waitForClient(
                                        id, Dinosaur::isFlinching, SYNC_TICKS, "the hit shows");
                                scene.context.waitTicks(AFTER_TICKS);
                            });
            scene.discard(id);

            int cut = first(frames, 1, frame -> isOf(AnimationChoice.FLINCH, frame.mainClip()));
            require(cut > 0, "No hit shows: " + clips(frames));
            Frame before = frames.get(cut - 1);
            if (REST_BLEND.equals(before.gaitClip()) && before.isGaitBlending()) {
                judgeCut(scene, name, frames, cut);
                return;
            }
            tries.add(clips(frames).toString());
        }
        throw new IllegalStateException("No hit began while the legs went back: " + tries);
    }

    private static void riseFromARest(
            AnimalScene scene, String name, EntityType<? extends Dinosaur> type, int x) {
        UUID id = scene.spawn(type, 1, placeAt(x), EAST);
        lookAt(scene, id, 0);
        scene.runOnServer(
                id,
                animal -> {
                    DinoNeedsUtils.setCurrentStamina(
                            animal, DinoNeedsUtils.getMaxStamina(animal) / 10);
                    BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
                });
        scene.waitForClient(id, Dinosaur::isResting, REST_TICKS, "it rests");
        scene.context.waitTicks(SETTLE_TICKS);
        List<Frame> frames =
                watch(
                        scene,
                        id,
                        () -> {
                            scene.runOnServer(
                                    id,
                                    animal ->
                                            DinoNeedsUtils.setCurrentStamina(
                                                    animal, DinoNeedsUtils.getMaxStamina(animal)));
                            scene.waitForClient(id, Dinosaur::isRising, SYNC_TICKS, "it gets up");
                            scene.waitForClient(
                                    id, animal -> !animal.isRising(), REST_TICKS, "it is up");
                        });
        scene.capture("f115_cut_blend_rise", id);
        scene.discard(id);

        int start = first(frames, 1, frame -> isOf(AnimationChoice.GET_UP, frame.mainClip()));
        require(start > 0, "No clip to get up shows: " + clips(frames));
        List<Turn> turns = turns(frames);
        note(scene, name, frames, turns, start);
        for (Turn turn : turns) {
            require(turn.degrees() <= MOST_DEGREES, "A bone jumps in the rise: " + turn);
        }
    }

    // What the server's animal does.

    /** Water in reach that the animal knows of, and a reason to drink it. */
    private static void giveWater(Dinosaur animal) {
        BlockPos water = animal.blockPosition().offset(1, -1, 0);
        animal.level().setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        animal.getNavigation().stop();
        BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get(), water);
        DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal) / 2);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    private static void walkEast(Dinosaur animal) {
        BlockPos goal = animal.blockPosition().offset(WALK_BLOCKS, 0, 0);
        Path path = animal.getNavigation().createPath(goal, 0);
        require(path != null, "No way to " + goal);
        animal.getNavigation().moveTo(path, 1);
    }

    private static void hit(Dinosaur animal) {
        boolean isHurt =
                animal.hurtServer(
                        (ServerLevel) animal.level(), animal.damageSources().generic(), 1);
        require(isHurt, "The hit did not count");
    }

    /**
     * Gives the random numbers of each animal on the client such a start in each tick that a new
     * idle is the sniff: by chance it comes about once in two minutes.
     */
    private static void pickTheSniff(Minecraft client) {
        if (client.level == null) {
            return;
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof Dinosaur animal) {
                animal.getRandom().setSeed(seedOfTheSniff(animal));
            }
        }
    }

    private static long seedOfTheSniff(Dinosaur animal) {
        int[] idles =
                DinoAnimationAvailability.available(animal.drawnModel(), AnimationChoice.IDLE);
        for (int i = 0; i < 10_000; i++) {
            // Seeds next to each other give nearly the same first number.
            long seed = RandomSupport.mixStafford13(i);
            double roll = RandomSource.create(seed).nextDouble();
            if (AnimationChoice.IDLE.name(AnimationChoice.pickIdle(idles, roll)).equals(SNIFF)) {
                return seed;
            }
        }
        throw new IllegalStateException(animal.drawnModel() + " has no " + SNIFF);
    }

    // The view.

    private static Vec3 placeAt(int x) {
        return new Vec3(x + 0.5, GROUND_Y, ROW + 0.5);
    }

    /** Looks at the whole way of an animal from the side, until its first blend is over. */
    private static void lookAt(AnimalScene scene, UUID id, int wayBlocks) {
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        scene.look(body.expandTowards(wayBlocks, 1, 0), FROM_NORTH);
        scene.context.waitTicks(SETTLE_TICKS);
    }

    /** Returns the frames that the game draws of an animal during some moves. */
    private static List<Frame> watch(AnimalScene scene, UUID id, Runnable moves) {
        DrawnPoses poses =
                scene.onClient(id, animal -> DrawnPoses.start(Minecraft.getInstance(), animal));
        try {
            moves.run();
        } catch (IllegalStateException failure) {
            List<Frame> frames = scene.context.computeOnClient(_ -> poses.stop());
            throw new IllegalStateException("It played " + clips(frames), failure);
        }
        return scene.context.computeOnClient(_ -> poses.stop());
    }

    // The frames.

    /** Returns the first frame from an index on that passes the check, or -1. */
    private static int first(List<Frame> frames, int from, Predicate<Frame> check) {
        return IntStream.range(from, frames.size())
                .filter(i -> check.test(frames.get(i)))
                .findFirst()
                .orElse(-1);
    }

    private static boolean isOf(AnimationChoice choice, @Nullable String clip) {
        return IntStream.range(0, choice.size()).anyMatch(i -> choice.name(i).equals(clip));
    }

    /** Whether the main clip of a frame is still in the blend into it. */
    private static boolean isMainBlending(List<Frame> frames, int index) {
        return frames.get(index).mainStart() instanceof AnimationTimeline clip
                && blendTicks(frames, index) < 20 * clip.stages()[0].endTime();
    }

    /** How many ticks before a frame its main clip started. */
    private static double blendTicks(List<Frame> frames, int index) {
        Object start = frames.get(index).mainStart();
        int first = first(frames, 0, frame -> frame.mainStart() == start);
        return frames.get(index).age() - frames.get(first).age();
    }

    /** Returns the clips of the body and of the legs in the order in which they showed. */
    private static List<String> clips(List<Frame> frames) {
        List<String> names = new ArrayList<>();
        for (Frame frame : frames) {
            String name = frame.mainClip() + "/" + frame.gaitClip();
            if (names.isEmpty() || !names.getLast().equals(name)) {
                names.add(name);
            }
        }
        return names;
    }

    /**
     * The bone that turns most from one frame to the next.
     *
     * @param degrees how far it turns, for each tick when the frame comes more than one later
     */
    private record Turn(double age, double degrees, String bone) {
        @Override
        public String toString() {
            return "%.2f: %.1f %s".formatted(this.age, this.degrees, this.bone);
        }
    }

    /** The turn into each frame but the first. */
    private static List<Turn> turns(List<Frame> frames) {
        return IntStream.range(1, frames.size())
                .mapToObj(i -> turn(frames.get(i - 1), frames.get(i)))
                .toList();
    }

    private static Turn turn(Frame before, Frame now) {
        double most = 0;
        String mostBone = "no bone";
        List<String> bones = new ArrayList<>(before.rotations().keySet());
        bones.addAll(now.rotations().keySet());
        for (String bone : bones) {
            // A bone that no clip moves is at rest.
            Quaternionf from = before.rotations().getOrDefault(bone, new Quaternionf());
            Quaternionf to = now.rotations().getOrDefault(bone, new Quaternionf());
            double degrees = Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(from.dot(to)))));
            if (degrees > most) {
                most = degrees;
                mostBone = bone;
            }
        }
        return new Turn(now.age(), most / Math.max(1, now.age() - before.age()), mostBone);
    }

    /** Checks the frame in which the new clip starts, and notes each frame. */
    private static void judgeCut(AnimalScene scene, String name, List<Frame> frames, int cut) {
        List<Turn> turns = turns(frames);
        note(scene, name, frames, turns, cut);
        Turn turn = turns.get(cut - 1);
        require(turn.degrees() <= MOST_DEGREES, "A bone jumps at the cut: " + turn);
    }

    private static void note(
            AnimalScene scene, String name, List<Frame> frames, List<Turn> turns, int cut) {
        Turn most = turns.getFirst();
        for (Turn turn : turns.subList(cut - 1, turns.size())) {
            most = turn.degrees() > most.degrees() ? turn : most;
        }
        scene.note(
                "%s: at the cut %s; most from there on %s; the clip before showed for %.1f ticks"
                        .formatted(name, turns.get(cut - 1), most, blendTicks(frames, cut - 1)));
        scene.note("  body/legs: " + clips(frames));
        scene.note("  age: degrees and bone of each frame: " + turns);
    }
}
