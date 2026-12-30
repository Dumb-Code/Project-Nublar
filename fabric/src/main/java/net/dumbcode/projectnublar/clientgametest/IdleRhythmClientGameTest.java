package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.cache.animation.Animation;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A standing animal is calm, does one act, and is calm again (F1.15). One adult of each species
 * stands on its place for two minutes, all in one view. Three acts in a row are different, each act
 * ends when its clip does, and the main idle plays between two of them for as long as the file of
 * the species says. A Triceratops has no main idle: it stands still in its place. The notes list
 * each idle with its ticks.
 *
 * <ul>
 *   <li>{@code f115_idle_rhythm}: the seven animals after two minutes.
 *   <li>{@code f115_idle_rhythm_rest}: a Triceratops 200 ticks after its rest began. It lies.
 * </ul>
 */
public final class IdleRhythmClientGameTest implements FabricClientGameTest {
    private static final int WATCH_TICKS = 2_400;

    /** The least ticks of an act that holds its last frame. */
    private static final int LEAST_HOLD_TICKS = 40;

    /** A count at the end of a tick can miss the first and the last frame of a clip. */
    private static final int TOLERANCE_TICKS = 2;

    /** What the controller plays while an animal with no main idle is calm. */
    private static final Set<String> STANDS_STILL = Set.of("", "internal.wait");

    private static final String MAIN_CONTROLLER = "dino_controller";
    private static final int WIDE_FOV_DEGREES = 70;

    /** No animal comes near another one, or it would start. */
    private static final int COLUMN_BLOCKS = 16;

    private static final int ROW_BLOCKS = 16;
    private static final int COLUMNS = 4;
    private static final int FIRST_ROW = 12;

    private static final int WAIT_TICKS = 400;
    private static final int REST_TICKS = 200;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(IdleRhythmClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.hiddenHudView(WIDE_FOV_DEGREES)) {
                standForTwoMinutes(scene);
            } finally {
                context.runOnClient(_ -> ClientTickWatch.set(null));
            }
            try (Restore _ = scene.narrowView()) {
                restForTenSeconds(scene);
            }
            scene.saveNotes("f115_idle_rhythm_notes");
        }
    }

    // Two minutes of standing.

    private static void standForTwoMinutes(AnimalScene scene) {
        AABB all =
                new AABB(0, GROUND_Y, FIRST_ROW, 1, GROUND_Y + 1, FIRST_ROW + 1)
                        .expandTowards((COLUMNS - 1) * COLUMN_BLOCKS, 0, ROW_BLOCKS)
                        .inflate(8, 0, 4)
                        .expandTowards(0, Body.BRACHIOSAURUS.modelTop, 0);
        // The client knows an animal only near the camera.
        scene.look(all, new Vec3(0, 0.4, -1));
        Map<Body, UUID> animals = new EnumMap<>(Body.class);
        for (Body body : Body.values()) {
            Vec3 place = placeOf(body.ordinal());
            animals.put(body, scene.spawnWithNoWill(body.type(), 1, place, EAST));
        }

        Map<Body, List<Idle>> played = new EnumMap<>(Body.class);
        animals.keySet().forEach(body -> played.put(body, new ArrayList<>()));
        scene.context.runOnClient(_ ->
                ClientTickWatch.set(client ->
                        animals.forEach((body, id) -> tick(client, id, played.get(body)))));
        scene.context.waitTicks(WATCH_TICKS);
        scene.context.runOnClient(_ -> ClientTickWatch.set(null));

        scene.capture("f115_idle_rhythm", animals.values().toArray(UUID[]::new));
        List<String> faults = new ArrayList<>();
        animals.forEach((body, id) -> {
            List<Idle> idles = played.get(body);
            String model = scene.onClient(id, animal -> animal.drawnModel().getPath());
            scene.note("  " + model + ": " + idles);
            scene.context.runOnClient(_ -> judge(body, model, idles, faults));
        });
        animals.values().forEach(scene::discard);
        require(faults.isEmpty(), String.join("; ", faults));
    }

    /** The Brachiosaurus stands in the row behind, where it hides no other animal. */
    private static Vec3 placeOf(int index) {
        int column = index % COLUMNS;
        int row = index / COLUMNS;
        return new Vec3(column * COLUMN_BLOCKS + 0.5, GROUND_Y, FIRST_ROW + row * ROW_BLOCKS + 0.5);
    }

    /** An idle that showed at the end of so many client ticks in a row. */
    private record Idle(String clip, int ticks) {
        boolean isCalm() {
            return this.clip.equals(PlayedClip.IDLE) || STANDS_STILL.contains(this.clip);
        }

        @Override
        public String toString() {
            return (this.isCalm() ? "calm" : this.clip) + " " + this.ticks;
        }
    }

    /** Counts one tick more of the idle that an animal shows. */
    private static void tick(Minecraft client, UUID id, List<Idle> played) {
        if (client.level == null || !(client.level.getEntity(id) instanceof Dinosaur animal)) {
            return;
        }
        Idle now = new Idle(clipOf(animal), 1);
        Idle last = played.isEmpty() ? null : played.getLast();
        boolean goesOn =
                last != null && (last.isCalm() ? now.isCalm() : last.clip().equals(now.clip()));
        if (goesOn) {
            played.set(played.size() - 1, new Idle(last.clip(), last.ticks() + 1));
        } else {
            played.add(now);
        }
    }

    /** The name of the clip that the body plays, or an empty text for none. */
    private static String clipOf(Dinosaur animal) {
        AnimationController<?> body = bodyOf(animal);
        RawAnimation clip = body == null ? null : body.getCurrentRawAnimation();
        return clip == null || body.getPlayState() != PlayState.CONTINUE
                ? ""
                : clip.getAnimationStages().getFirst().animationName();
    }

    private static @Nullable AnimationController<?> bodyOf(Dinosaur animal) {
        return animal.getAnimatableInstanceCache()
                .getManagerForId(animal.getId())
                .getAnimationControllers()
                .get(MAIN_CONTROLLER);
    }

    /**
     * Checks the idles of one animal. The first one began before the watch, and the last one is not
     * over. Client thread.
     */
    private static void judge(Body body, String model, List<Idle> idles, List<String> faults) {
        List<Idle> whole = idles.subList(0, idles.size() - 1);
        IdleHabits habits = SpeciesRegistry.projections().get(body.type()).idle();
        List<Idle> acts = whole.stream().filter(idle -> !idle.isCalm()).toList();
        if (acts.size() < 3) {
            faults.add(body + " acts only " + acts.size() + " times in 2 minutes");
        }
        for (int i = 0; i < whole.size(); i++) {
            Idle idle = whole.get(i);
            if (idle.isCalm() != (i % 2 == 0)) {
                faults.add(body + " is not calm between two acts: idle " + i);
            }
            int least =
                    idle.isCalm() ? habits.calmTicks().minInclusive() : ticksOf(model, idle.clip());
            int most = idle.isCalm() ? habits.calmTicks().maxInclusive() : least;
            boolean isShort = i > 0 && idle.ticks() < least - TOLERANCE_TICKS;
            if (isShort || idle.ticks() > most + TOLERANCE_TICKS) {
                faults.add(body + ": " + idle + " is not within " + least + " to " + most);
            }
        }
        for (int i = 2; i < acts.size(); i++) {
            String act = acts.get(i).clip();
            if (act.equals(acts.get(i - 1).clip()) || act.equals(acts.get(i - 2).clip())) {
                faults.add(body + " repeats " + act);
            }
        }
    }

    /** The ticks of one whole act: the blend into its clip and the clip. */
    private static int ticksOf(String model, String name) {
        Animation clip = PlayedClip.inFile(model, name);
        int ticks = AnimationChoice.ticks(clip.length());
        if (clip.loopType() == LoopType.HOLD_ON_LAST_FRAME) {
            ticks = Math.max(ticks, LEAST_HOLD_TICKS);
        }
        AnimationChoice idle = AnimationChoice.IDLE;
        int act =
                IntStream.range(0, idle.size())
                        .filter(index -> idle.name(index).equals(name))
                        .findFirst()
                        .orElseThrow();
        return idle.entryTicks(act) + ticks;
    }

    // The rest of a Triceratops.

    /** Its clip for the rest is empty, so the last frame of the lie-down must stay. */
    private static void restForTenSeconds(AnimalScene scene) {
        Vec3 place = placeOf(0);
        scene.lookFrom(place.add(0, 5, -20), place);
        UUID id = scene.spawn(EntityInit.TRICERATOPS.get(), 1, place, EAST);
        scene.look(scene.onClient(id, AnimalScene::modelBox), FROM_NORTH);
        scene.runOnServer(
                id,
                animal -> {
                    DinoNeedsUtils.setCurrentStamina(
                            animal, DinoNeedsUtils.getMaxStamina(animal) / 10);
                    BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
                });
        scene.waitForClient(id, Dinosaur::isResting, WAIT_TICKS, "it rests");
        scene.context.waitTicks(REST_TICKS);

        scene.capture("f115_idle_rhythm_rest", id);
        String clip = scene.onClient(id, IdleRhythmClientGameTest::clipOf);
        double seconds = scene.onClient(id, animal -> bodyOf(animal).getCurrentAnimationTime());
        boolean isResting = scene.onClient(id, Dinosaur::isResting);
        double length =
                scene.context.computeOnClient(
                        _ -> PlayedClip.inFile("triceratops", "rest").length());
        scene.note("  the rest: " + clip + " at " + seconds + " of " + length + " seconds");
        require(isResting, "The rest is over");
        require(clip.equals("rest"), "A resting Triceratops plays " + clip);
        require(seconds >= length - 0.01, "The lie-down stands at " + seconds);
        scene.discard(id);
    }
}
