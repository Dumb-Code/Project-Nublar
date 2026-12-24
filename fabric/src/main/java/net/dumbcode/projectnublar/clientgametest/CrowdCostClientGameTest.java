package net.dumbcode.projectnublar.clientgametest;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * What a frame costs with a herd in view and without it, on one computer: the comparison of {@code
 * docs/performance-baseline.md}. The test logs numbers and takes no picture. It checks only that
 * every animal is there; no time passes or fails it. It names nothing of the baked skins, so the
 * same class also measures the older version of the mod, which drew each colour layer in a pass of
 * its own. {@link FramePerformance} says what each number means.
 *
 * <p>Two views, each first empty:
 *
 * <ul>
 *   <li>The herds of {@link HerdCostCases}, 20 Gallimimus and ten Dilophosaurus, in a window of
 *       1920 x 1080 pixels, once with the Fast and once with the Fancy graphics.
 *   <li>The {@link Crowd}: 100 unedited Gallimimus, then 140 that a player coloured, in a window of
 *       1280 x 720 pixels with the graphics of the client tests.
 * </ul>
 *
 * <p>Each herd first stands in view once with no line, in both versions. Else the first line, that
 * of the Fast graphics, would be the one of code that Java has not compiled yet. A line in the log
 * names what the two versions do not draw alike.
 *
 * <p>Both have V-Sync off, no frame limit, and 12 chunks of render and simulation distance. The
 * page names the time 1000 and clear weather too, and so does this world.
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class CrowdCostClientGameTest implements FabricClientGameTest {
    private static final WindowSize HERD_WINDOW = new WindowSize(1920, 1080, 4);

    /** The ground below the camera of the herds. */
    private static final Vec3 HERD_GROUND = new Vec3(8.5, EggScene.FLOOR_Y, -28);

    // The camera of HerdCostCases, over that ground.
    private static final Vec3 HERD_EYE = HERD_GROUND.add(0, 12, 0);
    private static final Vec3 HERD_MIDDLE = HERD_GROUND.add(0, 1.5, 9.5);

    /** What the reader of two logs must know. The line is the same in both. */
    private static final String DIFFERENCES =
            "the version with baked skins and the one before it do not draw the same picture. Of"
                + " the 100 unedited animals 32 have colours of their own with baked skins, and the"
                + " others share those of their species; before, all 100 have their own. The male"
                + " Dilophosaurus has new art with baked skins, with three layers fewer:"
                + " frillsgreen, frillswhite and whiteoutline";

    private static final int UNEDITED = 100;
    private static final int EDITED = 140;

    private static final int WARM_UP_FRAMES = 200;
    private static final int TIMED_FRAMES = 300;

    /** After this the first skin of a new herd is there, and one more comes in each frame. */
    private static final int SKIN_TICKS = 40;

    private static final int CLIENT_TIMEOUT_TICKS = 400;
    private static final int CHUNK_TIMEOUT_TICKS = 2400;
    private static final int QUIET_TICKS = 40;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        try (Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            scene.eggs.input.command("time set 1000");
            scene.eggs.input.command("weather clear");
            Run run = new Run(scene);
            Constants.LOG.info("Performance: {}", DIFFERENCES);
            try (Restore _ = scene.noHud()) {
                try (Restore _ = scene.eggs.processor.window(HERD_WINDOW)) {
                    run.warmUp();
                    run.herds(GraphicsPreset.FAST);
                    run.herds(GraphicsPreset.FANCY);
                }
                try (Restore _ = scene.eggs.processor.window(Crowd.WINDOW);
                        Restore _ = FramePerformance.graphics(context, null)) {
                    run.crowds();
                }
            }
        }
    }

    /** Creates the creative flat world with no time, weather or mob change. */
    private static TestSingleplayerContext createWorld(ClientGameTestContext context) {
        return context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(settings -> {
                    ClientGameTestScreenshots.configureWorld(settings);
                    GameRules rules = settings.getGameRules();
                    rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
                    rules.set(GameRules.ADVANCE_TIME, false, null);
                    rules.set(GameRules.ADVANCE_WEATHER, false, null);
                    rules.set(GameRules.SPAWN_MOBS, false, null);
                })
                .create();
    }

    /** The stages with their scene. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;

        private Run(StillAnimalScene scene) {
            this.scene = scene;
            this.context = scene.eggs.context;
        }

        /** Draws each herd and each crowd until Java has compiled the drawing. */
        void warmUp() {
            try (Restore _ = FramePerformance.graphics(this.context, GraphicsPreset.FAST);
                    FramePerformance frames = timer()) {
                standAt(HERD_EYE, HERD_MIDDLE);
                HerdCostCases.place(this.context, this.scene.eggs.world, HERD_GROUND);
                this.context.waitTicks(SKIN_TICKS);
                frames.warmUp("the herds", WARM_UP_FRAMES);
                this.scene.eggs.clear();
                standAt(Crowd.EYE, Crowd.MIDDLE);
                add(Crowd.rows(0, UNEDITED, false));
                frames.warmUp("the unedited crowd", WARM_UP_FRAMES);
                this.scene.eggs.clear();
                add(Crowd.rows(0, EDITED, true));
                frames.warmUp("the edited crowd", WARM_UP_FRAMES);
                this.scene.eggs.clear();
            }
        }

        void herds(GraphicsPreset preset) {
            String name = preset.getSerializedName().toUpperCase(Locale.ROOT);
            try (Restore _ = FramePerformance.graphics(this.context, preset)) {
                FramePerformance.logSettings(this.context, "the herds, " + name);
                standAt(HERD_EYE, HERD_MIDDLE);
                try (FramePerformance frames = timer()) {
                    settled(frames, "view of the herds, empty, " + name, 0);
                    HerdCostCases.place(this.context, this.scene.eggs.world, HERD_GROUND);
                    this.context.waitTicks(SKIN_TICKS);
                    settled(
                            frames,
                            "view with 20 Gallimimus and 10 Dilophosaurus, " + name,
                            HerdCostCases.GALLIMIMUS + HerdCostCases.DILOPHOSAURUS);
                }
                this.scene.eggs.clear();
            }
        }

        void crowds() {
            FramePerformance.logSettings(this.context, "the crowds");
            standAt(Crowd.EYE, Crowd.MIDDLE);
            try (FramePerformance frames = timer()) {
                settled(frames, "empty floor", 0);
                add(Crowd.rows(0, UNEDITED, false));
                settled(frames, UNEDITED + " Gallimimus settled", UNEDITED);
                this.scene.eggs.clear();
                add(Crowd.rows(0, EDITED, true));
                settled(frames, EDITED + " edited settled", EDITED);
                this.scene.eggs.clear();
            }
        }

        private FramePerformance timer() {
            List<EntityType<?>> animals =
                    List.of(Body.GALLIMIMUS.type(), Body.DILOPHOSAURUS.type());
            return FramePerformance.start(this.context, animals);
        }

        private static void settled(FramePerformance frames, String name, int animals) {
            frames.settled(name, WARM_UP_FRAMES, TIMED_FRAMES, animals, () -> "");
        }

        private void add(List<Crowd.Animal> animals) {
            Set<UUID> ids = Crowd.add(this.scene, animals);
            this.context.waitFor(
                    client ->
                            ids.stream()
                                    .allMatch(id -> client.level.getEntity(id) instanceof Dinosaur),
                    CLIENT_TIMEOUT_TICKS);
            this.context.waitTicks(SKIN_TICKS);
        }

        private void standAt(Vec3 eye, Vec3 target) {
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            this.scene.eggs.input.stand(eye.subtract(0, eyeHeight, 0), target);
            // Fabric's wait for the download asks for a square, and with 12 chunks the server
            // sends a round area. So this waits until no more chunks come.
            int[] chunks = {0, 0};
            this.context.waitFor(
                    client -> {
                        int now = client.level.getChunkSource().getLoadedChunksCount();
                        chunks[1] = now == chunks[0] ? chunks[1] + 1 : 0;
                        chunks[0] = now;
                        return chunks[1] >= QUIET_TICKS;
                    },
                    CHUNK_TIMEOUT_TICKS);
            this.scene.eggs.world.getConnection().waitForChunksRender(false, CHUNK_TIMEOUT_TICKS);
        }
    }
}
