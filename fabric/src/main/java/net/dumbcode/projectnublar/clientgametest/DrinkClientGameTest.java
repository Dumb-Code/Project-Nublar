package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The drink of an adult Brachiosaurus on a real client (F1.15): its clip plays from the first to
 * the last frame, on the variant that the server sent, and only then does it stand idle.
 *
 * <ul>
 *   <li>{@code f115_drink_half} and {@code f115_drink_sorna_half} show the head at the water
 *       halfway through the chosen clip.
 *   <li>The corresponding {@code _after} pictures show the animal standing after the drink.
 * </ul>
 */
public final class DrinkClientGameTest implements FabricClientGameTest {
    private static final int NUBLAR_TICKS = 251;
    private static final List<String> CLIPS = List.of("drink", "Drinking2");
    private static final int SORNA_TICKS = 415;
    private static final int SECOND_SORNA_TICKS = 436;
    private static final int BLEND_TICKS = 10;

    /** One round of the clip fills the rest of its thirst bar. */
    private static final float THIRST_SHARE = 0.75F;

    private static final BlockPos POOL = new BlockPos(2, GROUND_Y - 1, 12);
    private static final int WAIT_TICKS = 100;
    private static final int SETTLE_TICKS = 20;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(DrinkClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                drinkOneRound(scene, false);
                drinkOneRound(scene, true);
                scene.saveNotes("f115_drink_notes");
            } finally {
                context.runOnClient(_ -> ClientTickWatch.set(null));
            }
        }
    }

    private static void drinkOneRound(AnimalScene scene, boolean sorna) {
        String name = sorna ? "f115_drink_sorna" : "f115_drink";
        Vec3 feet = new Vec3(0.5, GROUND_Y, POOL.getZ() + 0.5);
        // The client knows an animal only near the camera.
        scene.lookFrom(feet.add(0, 5, -20), feet.add(0, 5, 0));
        UUID id = scene.spawn(EntityInit.BRACHIOSAURUS.get(), 1, feet, EAST);
        if (sorna) {
            scene.runOnServer(
                    id,
                    animal -> animal.setDinoData(TestSpecies.ofSet(animal.getDinoData(), "sorna")));
        }
        String model = sorna ? "brachiosaurus_sorna" : "brachiosaurus";
        scene.waitForClient(
                id, animal -> animal.drawnModel().getPath().equals(model), WAIT_TICKS, model);
        BakedSkins.await(scene.context, id);
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        scene.look(body, FROM_NORTH);
        Clips clips = new Clips(scene, id);

        scene.fill(POOL, POOL, Blocks.WATER);
        scene.runOnServer(id, DrinkClientGameTest::makeThirsty);
        scene.waitForClient(id, Dinosaur::isDrinking, WAIT_TICKS, "it drinks");
        int variant = scene.onServer(id, Dinosaur::actionVariant);
        require(variant == 0 || sorna && variant == 2, model + " picked variant " + variant);
        int length = sorna ? (variant == 0 ? SORNA_TICKS : SECOND_SORNA_TICKS) : NUBLAR_TICKS;

        scene.context.waitTicks(BLEND_TICKS + length / 2);
        scene.capture(name + "_half", id);
        scene.waitForClient(id, animal -> !animal.isDrinking(), length, "the drink ends");
        scene.context.waitTicks(SETTLE_TICKS);
        scene.capture(name + "_after", id);

        clips.judge(variant == 0 ? "drink" : "Drinking2", length);
        require(scene.onServer(id, DinoNeedsUtils::isThirstFull), "One round did not fill the bar");
        scene.context.runOnClient(_ -> ClientTickWatch.set(null));
        scene.discard(id);
        scene.fill(POOL, POOL, Blocks.GRASS_BLOCK);
    }

    private static void makeThirsty(Dinosaur animal) {
        DinoNeedsUtils.setCurrentThirst(animal, THIRST_SHARE * DinoNeedsUtils.getMaxThirst(animal));
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    /** The clips that the animal shows in each client tick from now on. */
    private static final class Clips {
        private final AnimalScene scene;
        private final UUID id;

        // Written on the client thread; the test thread reads them there too.
        private int drinkTicks;
        private double lastSeconds;
        private @Nullable String clip;
        private int otherClipTicks;
        private int idleTicksInDrink;

        Clips(AnimalScene scene, UUID id) {
            this.scene = scene;
            this.id = id;
            scene.context.runOnClient(_ -> ClientTickWatch.set(this::tick));
        }

        private void tick(Minecraft client) {
            if (client.level == null
                    || !(client.level.getEntity(this.id) instanceof Dinosaur animal)) {
                return;
            }
            for (String name : CLIPS) {
                PlayedClip played = clipOf(animal, name);
                if (played != null) {
                    if (this.clip != null && !this.clip.equals(name)) {
                        this.otherClipTicks++;
                    }
                    this.clip = name;
                    this.drinkTicks++;
                    // The clip can begin again for a tick, before the end of the drink arrives.
                    this.lastSeconds = Math.max(this.lastSeconds, played.seconds());
                }
            }
            if (this.drinkTicks > 0
                    && animal.isDrinking()
                    && clipOf(animal, PlayedClip.IDLE) != null) {
                this.idleTicksInDrink++;
            }
        }

        private static @Nullable PlayedClip clipOf(Dinosaur animal, String name) {
            return PlayedClip.of(
                    animal.getAnimatableInstanceCache().getManagerForId(animal.getId()), name);
        }

        /** Checks the whole drink: which clip played, and for how long. */
        void judge(String name, int length) {
            this.scene.context.runOnClient(_ -> {
                int expected = BLEND_TICKS + length;
                this.scene.note(
                        "  %s shows in %d ticks, up to %.2f seconds of its blend and its clip"
                                .formatted(this.clip, this.drinkTicks, this.lastSeconds));
                require(
                        name.equals(this.clip) && this.otherClipTicks == 0,
                        "The server sent " + name + ", but " + this.clip + " plays");
                // A count at the end of a tick misses the ticks before the first frame of the clip,
                // and the end of the drink can be one tick late.
                require(
                        Math.abs(this.drinkTicks - expected) <= 2,
                        "It drinks for " + this.drinkTicks + " ticks, not " + expected);
                require(
                        this.lastSeconds * 20 >= expected - 2,
                        "The clip stopped after " + this.lastSeconds + " seconds");
                require(
                        this.idleTicksInDrink == 0,
                        "It stands idle in " + this.idleTicksInDrink + " ticks of its drink");
            });
        }
    }
}
