package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SPOT;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.clientgametest.MachineCostClientGameTest.FrameClock;
import net.dumbcode.projectnublar.clientgametest.MachineCostClientGameTest.FrameWindow;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The frame time and the server tick with four stages in view. A client GameTest runs the client
 * and the server in turns, so a slow server tick shows in the frame time as well. The numbers are
 * for this machine only; the same stage in two runs, with and without other mods, gives the
 * difference. GameTest thread only.
 */
final class OtherModsCostPart {
    private static final FrameClock CLOCK = new FrameClock();
    private static final WindowSize COST_WINDOW = new WindowSize(1280, 720, 2);
    private static final int UNLIMITED_FRAME_RATE = 260;
    private static final int SETTLE_TICKS = 100;

    /** The server keeps the times of its last 100 ticks; four such windows are 20 seconds. */
    private static final int TICKS_IN_WINDOW = 100;

    private static final int WINDOWS = 4;

    /** With a shader pack a tick takes about a quarter of a second on this machine. */
    private static final int SHADER_WINDOWS = 1;

    private static final int WARM_UP_TICKS = 600;
    private static final int SHADER_WARM_UP_TICKS = 100;

    /** The run of a Hard Drive in seconds: longer than the stage stands. The default is 20. */
    private static final int LONG_DRIVE_SECONDS = 3600;

    private static final double NANOS_IN_MILLI = 1.0e6;
    private static final int OBJECTS = 8;
    private static final int ANIMALS = 20;
    private static final int COLUMNS = 4;
    private static final int COLUMN_BLOCKS = 5;
    private static final int ROW_BLOCKS = 6;
    private static final Vec3 CAMERA = new Vec3(5, -55, -13);
    private static final Vec3 TARGET = new Vec3(5, -60, 3);

    private final OtherModsRig rig;

    OtherModsCostPart(OtherModsRig rig) {
        this.rig = rig;
    }

    void play() {
        this.rig.context.runOnClient(client -> CLOCK.registerOnce());
        this.rig.part("cost warm_up", this::warmUp);
        this.rig.part("cost nothing", () -> measure("nothing", () -> {}));
        this.rig.part("cost vanilla", () -> measure("8_furnaces_20_cows", this::vanilla));
        this.rig.part(
                "cost machines",
                () -> {
                    try (Restore _ = longDrives()) {
                        measure("8_nublar_machines", this::machines);
                        requireWork("at the end");
                    }
                });
        this.rig.part(
                "cost dinosaurs",
                () ->
                        measure(
                                "20_velociraptors",
                                () -> herd(EntityInit.VELOCIRAPTOR.get(), new Vec3(-3, -60, -2))));
    }

    /** Lets the plugins and the compiler of the game settle the same way in each run. */
    private void warmUp() {
        this.rig.input.gameMode(GameType.SPECTATOR);
        try (Restore _ = this.rig.window(COST_WINDOW);
                Restore _ = unlimitedFrames()) {
            this.rig.input.stand(CAMERA, TARGET);
            this.rig.context.waitTicks(hasShaders() ? SHADER_WARM_UP_TICKS : WARM_UP_TICKS);
        }
    }

    private static boolean hasShaders() {
        return OtherModsRig.isLoaded("iris");
    }

    /** Makes one sample keep a Sequencer at work through the whole measurement. */
    private Restore longDrives() {
        ModConfigSpec.IntValue seconds =
                NublarConfig.COMMON_SPEC.getValues().get("sequencer.drive_seconds.hard_drive");
        int before = this.rig.onServer(level -> seconds.getAsInt());
        this.rig.runOnServer(level -> seconds.set(LONG_DRIVE_SECONDS));
        return () -> this.rig.runOnServer(level -> seconds.set(before));
    }

    private static BlockPos place(int index) {
        return new BlockPos(
                SPOT.getX() - 6 + COLUMN_BLOCKS * (index % COLUMNS),
                SPOT.getY(),
                SPOT.getZ() + ROW_BLOCKS * (index / COLUMNS));
    }

    private void vanilla() {
        this.rig.runOnServer(level -> {
            for (int i = 0; i < OBJECTS; i++) {
                OtherModsThing.FURNACE.place(level, place(i));
                Container furnace = (Container) level.getBlockEntity(place(i));
                furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
                furnace.setItem(1, new ItemStack(Items.COAL, 64));
            }
        });
        herd(EntityTypes.COW, new Vec3(-3, -60, 2));
    }

    private void machines() {
        this.rig.runOnServer(level -> {
            for (int i = 0; i < OBJECTS; i++) {
                var thing = OtherModsThing.MACHINES.get(i % OtherModsThing.MACHINES.size());
                thing.place(level, place(i));
                var machine = (MachineBlockEntity) level.getBlockEntity(place(i));
                machine.definition().rig().accept(machine);
            }
        });
        for (int i = 0; i < OBJECTS; i++) {
            this.rig.power(place(i));
        }
        this.rig.context.waitTicks(SETTLE_TICKS);
        requireWork("at the start");
    }

    private void requireWork(String moment) {
        List<Integer> idle =
                this.rig.onServer(level -> {
                    List<Integer> found = new ArrayList<>();
                    for (int i = 0; i < OBJECTS; i++) {
                        if (!(level.getBlockEntity(place(i)) instanceof MachineBlockEntity machine)
                                || !machine.isActive()) {
                            found.add(i);
                        }
                    }
                    return found;
                });
        this.rig.check(idle.isEmpty(), "machines that do not work " + moment + ": " + idle);
    }

    private void herd(EntityType<?> type, Vec3 corner) {
        OtherModsAnimals.spawnHerd(this.rig, type, ANIMALS, corner, 3);
    }

    /**
     * Times 20 seconds, or 5 with a shader pack, of a stage that a spectator sees from one fixed
     * place.
     */
    private void measure(String what, Runnable stage) {
        this.rig.input.gameMode(GameType.SPECTATOR);
        try (Restore _ = this.rig.window(COST_WINDOW);
                Restore _ = unlimitedFrames()) {
            stage.run();
            this.rig.input.stand(CAMERA, TARGET);
            this.rig.world.getConnection().waitForChunksRender();
            this.rig.context.waitTicks(SETTLE_TICKS);
            this.rig.picture("cost_" + what);
            int windows = hasShaders() ? SHADER_WINDOWS : WINDOWS;
            long[] serverNanos = new long[windows * TICKS_IN_WINDOW];
            this.rig.context.runOnClient(client -> CLOCK.start());
            for (int window = 0; window < windows; window++) {
                this.rig.context.waitTicks(TICKS_IN_WINDOW);
                long[] last =
                        this.rig.onServer(level -> level.getServer().getTickTimesNanos().clone());
                System.arraycopy(last, 0, serverNanos, window * TICKS_IN_WINDOW, TICKS_IN_WINDOW);
            }
            FrameWindow frames = this.rig.context.computeOnClient(client -> CLOCK.stop());
            Arrays.sort(serverNanos);
            note(
                    "cost {} frame {} server {} (frames {}, mean {}, ticks {}, mean {})",
                    what,
                    millis(frames.medianMillis()),
                    millis(serverNanos[serverNanos.length / 2] / NANOS_IN_MILLI),
                    frames.frames(),
                    millis(frames.totalNanos() / NANOS_IN_MILLI / frames.frames()),
                    serverNanos.length,
                    millis(Arrays.stream(serverNanos).average().orElseThrow() / NANOS_IN_MILLI));
        }
    }

    private static String millis(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    private Restore unlimitedFrames() {
        return this.rig.context.computeOnClient(client -> {
            var options = client.options;
            boolean vsync = options.enableVsync().get();
            int limit = options.framerateLimit().get();
            InactivityFpsLimit inactivity = options.inactivityFpsLimit().get();
            options.enableVsync().set(false);
            options.framerateLimit().set(UNLIMITED_FRAME_RATE);
            options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
            return () ->
                    this.rig.context.runOnClient(later -> {
                        options.enableVsync().set(vsync);
                        options.framerateLimit().set(limit);
                        options.inactivityFpsLimit().set(inactivity);
                    });
        });
    }
}
