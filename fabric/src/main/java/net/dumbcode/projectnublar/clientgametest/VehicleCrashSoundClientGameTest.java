package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMover;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * Measures how late the driver hears his own crash (F1.15 V16a). It makes no picture, and no number
 * of it is a fault.
 *
 * <p>The player drives a Jeep into a wall at 20 blocks per second, ten times. Each start lies a
 * tenth of a block farther ahead, so the wall comes at another part of a tick each time. The log
 * has a line {@code CRASH SOUND} for each crash, with three client ticks: that in which the
 * client's own mover cut the step of the car, that in which the crash sound of the server arrived,
 * and that in which the sound engine first played it. A last line has the smallest and the largest
 * of the two waits between them.
 *
 * <p>Not in these numbers: a server on another machine adds the time of the connection, and the
 * quiet start of the sound file comes on top. It is a fault when a crash has no cut step, or when
 * its sound does not arrive or play.
 */
public final class VehicleCrashSoundClientGameTest implements FabricClientGameTest {
    private static final int CRASHES = 10;

    /** The Jeep is held at this speed on its way, in blocks per second: one block in a tick. */
    private static final double SPEED = 20;

    private static final double START_STEP = 0.1;

    /** The west face of the wall. */
    private static final int WALL = 24;

    private static final int WALL_HALF_WIDTH = 6;
    private static final int WALL_HEIGHT = 3;

    /** The way to the wall takes about 21 ticks, and the sound has the rest. */
    private static final int LIMIT_TICKS = 80;

    private static final int CHANNEL_LIMIT_SECONDS = 10;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            requireSoundEngine(scene);
            scene.floor(Blocks.STONE, -24, -28, 40, 28);
            List<Crash> crashes = new ArrayList<>();
            for (int i = 0; i < CRASHES; i++) {
                double start = i * START_STEP;
                part(
                        scene,
                        "crash " + (i + 1),
                        () -> {
                            buildWall(scene);
                            crashes.add(crash(scene, start));
                        });
            }
            logWaits(crashes);
            scene.report();
        }
    }

    /**
     * The client ticks of one crash, counted from the start of its drive.
     *
     * @param cut that in which the client's own mover cut the step
     * @param arrived that in which the crash sound of the server came to the sound engine
     * @param played that in which the engine first played it
     */
    private record Crash(int cut, int arrived, int played) {
        int untilArrived() {
            return this.arrived - this.cut;
        }

        int untilPlayed() {
            return this.played - this.arrived;
        }
    }

    private static void buildWall(VehicleScene scene) {
        scene.box(
                Blocks.STONE.defaultBlockState(),
                WALL,
                VehicleScene.GROUND_Y,
                -WALL_HALF_WIDTH,
                WALL + 1,
                VehicleScene.GROUND_Y + WALL_HEIGHT - 1,
                WALL_HALF_WIDTH);
    }

    private static Crash crash(VehicleScene scene, double start) {
        UUID id = parked(scene, VehicleKind.JEEP, start, 0);
        Ear ear = new Ear();
        scene.context.runOnClient(client -> client.getSoundManager().addListener(ear));
        int[] cut = {0};
        int[] arrived = {0};
        int[] played = {0};
        String name = "a jeep from " + start + " into a wall";
        try (VehicleRun run = new VehicleRun(scene, id, name)) {
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(id, SPEED);
            run.atMost(SPEED);
            run.until(
                    "the crash is heard",
                    LIMIT_TICKS,
                    now -> {
                        if (cut[0] == 0 && isCut(now.car())) {
                            cut[0] = now.tick();
                        }
                        if (arrived[0] == 0 && ear.crash != null) {
                            arrived[0] = now.tick();
                        }
                        if (ear.crash != null && isPlaying(now.client(), ear.crash)) {
                            played[0] = now.tick();
                        }
                        return played[0] > 0;
                    });
            run.check(cut[0] > 0, "the crash sounds, but no step was cut");
        } finally {
            scene.context.runOnClient(client -> client.getSoundManager().removeListener(ear));
        }
        Crash crash = new Crash(cut[0], arrived[0], played[0]);
        Constants.LOG.info(
                "CRASH SOUND: start {}, step cut in tick {}, arrived in tick {}, played in tick {}",
                start,
                crash.cut,
                crash.arrived,
                crash.played);
        leave(scene, id);
        return crash;
    }

    private static void logWaits(List<Crash> crashes) {
        var way = crashes.stream().mapToInt(Crash::untilArrived).summaryStatistics();
        var engine = crashes.stream().mapToInt(Crash::untilPlayed).summaryStatistics();
        Constants.LOG.info(
                "CRASH SOUND: {} crashes; to the server and back {} to {} ticks,"
                        + " in the sound engine {} to {} ticks",
                crashes.size(),
                way.getMin(),
                way.getMax(),
                engine.getMin(),
                engine.getMax());
    }

    /** Hears the first crash sound that comes to the sound engine. Client thread only. */
    private static final class Ear implements SoundEventListener {
        private @Nullable SoundInstance crash;

        @Override
        public void onPlaySound(SoundInstance sound, WeighedSoundEvents event, float range) {
            Identifier id = sound.getIdentifier();
            boolean isCrash =
                    id.equals(VehicleInit.CRASH_HARD_CRASH.getId())
                            || id.equals(VehicleInit.CRASH_SLOW_BUMP.getId());
            if (isCrash && this.crash == null) {
                this.crash = sound;
            }
        }
    }

    // ---- What no other class may read ----

    /** Returns whether something ahead has cut the last step of a car that this client runs. */
    private static boolean isCut(VehicleEntity car) {
        Object drive = VehicleProbe.field(VehicleEntity.class, "drive", car);
        var result = (VehicleMover.Result) VehicleProbe.field(drive.getClass(), "result", drive);
        return result.cutX || result.cutZ;
    }

    private static void requireSoundEngine(VehicleScene scene) {
        scene.context.runOnClient(client ->
                require(
                        (boolean)
                                VehicleProbe.field(
                                        SoundEngine.class, "loaded", soundEngine(client)),
                        "The sound engine did not start, so no crash can sound"
                                + " (start the run with ALSOFT_DRIVERS=null)"));
    }

    private static Object soundEngine(Minecraft client) {
        return VehicleProbe.field(SoundManager.class, "soundEngine", client.getSoundManager());
    }

    /**
     * Returns whether a sound runs on its channel. The engine first loads the file on a thread of
     * its own, so a sound that it has taken can still be silent. One that is over has run too.
     */
    private static boolean isPlaying(Minecraft client, SoundInstance sound) {
        Map<?, ?> channels =
                (Map<?, ?>)
                        VehicleProbe.field(
                                SoundEngine.class, "instanceToChannel", soundEngine(client));
        if (!(channels.get(sound) instanceof ChannelAccess.ChannelHandle handle)) {
            return false;
        }
        CompletableFuture<Boolean> playing = new CompletableFuture<>();
        handle.execute(channel -> playing.complete(channel.playing() || channel.stopped()));
        return playing.completeOnTimeout(false, CHANNEL_LIMIT_SECONDS, TimeUnit.SECONDS).join();
    }
}
