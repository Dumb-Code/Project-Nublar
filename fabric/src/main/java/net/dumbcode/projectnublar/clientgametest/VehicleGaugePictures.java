package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.word;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The pictures of the driver's gauge (F1.15 V14b) in every state of the approved page. {@link
 * VehicleSeatClientGameTest} runs them on its field and says what a right one shows. GameTest
 * thread only.
 */
final class VehicleGaugePictures {
    /** The size of the pictures of the page. */
    private static final WindowSize PAGE = new WindowSize(1280, 720, 3);

    /** The speed of the page's pictures, in blocks per second. */
    private static final double SPEED = 14;

    private static final int DRIFT_LIMIT_TICKS = 80;
    private static final int SYNC_LIMIT_TICKS = 60;

    /** The walls of the pool, in blocks from the parked vehicle. */
    private static final int POOL_HALF = 7;

    private static final int POOL_DEPTH = 3;

    private final VehicleScene scene;
    private final VehicleKind kind;
    private final JudgeSheet sheet;

    private VehicleGaugePictures(VehicleScene scene, VehicleKind kind) {
        this.scene = scene;
        this.kind = kind;
        List<String> states =
                new ArrayList<>(
                        List.of(
                                "driving",
                                "boost",
                                "drift",
                                "handbrake",
                                "song",
                                "offhand",
                                "snow",
                                "stalled",
                                "night"));
        if (kind == VehicleKind.JEEP) {
            states.add("winch");
        }
        sheet = JudgeSheet.whole("f115_gauge_" + word(kind), 2, states);
    }

    /** Takes the pictures of both vehicles. The needles stand at their goal at once. */
    static void take(VehicleScene scene) {
        try (Restore _ = reducedMotion(scene)) {
            for (VehicleKind kind : VehicleKind.values()) {
                try (Restore _ = ProcessorScene.window(scene.context, PAGE)) {
                    new VehicleGaugePictures(scene, kind).takeStates();
                }
                takeSizes(scene, kind);
            }
        }
    }

    private static Restore reducedMotion(VehicleScene scene) {
        ModConfigSpec.ConfigValue<Boolean> setting =
                NublarConfig.CLIENT_SPEC.getValues().get("screen.reduced_motion");
        boolean before = scene.context.computeOnClient(_ -> setting.get());
        scene.context.runOnClient(_ -> setting.set(true));
        return () -> scene.context.runOnClient(_ -> setting.set(before));
    }

    private void takeStates() {
        part("driving", run -> photographAt(run, "driving", SPEED));
        part("boost", run -> photographAt(run, "boost", kind == VehicleKind.JEEP ? 31 : 23));
        part("drift", this::drift);
        part("handbrake", this::handbrake);
        part("song", this::song);
        part("offhand", this::offhand);
        part("snow", this::snow);
        part("stalled", this::stalled);
        if (kind == VehicleKind.JEEP) {
            part("winch", this::winch);
        }
        scene.input.command("time set midnight");
        part("night", this::night);
        scene.input.command("time set noon");
        scene.part(word(kind) + ": the sheet of the gauge", () -> sheet.save(scene));
    }

    /** Runs one state with a fresh vehicle on the field. */
    private void part(String state, Consumer<VehicleRun> steps) {
        String name = word(kind) + ", gauge: " + state;
        VehicleRun.part(
                scene,
                name,
                () -> {
                    UUID id = parked(scene, kind, 0, 0);
                    try (VehicleRun run = new VehicleRun(scene, id, name)) {
                        steps.accept(run);
                    }
                    leave(scene, id);
                });
    }

    /** Drives, and shows the vehicle at exactly this speed. */
    private void photographAt(VehicleRun run, String state, double speed) {
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(run.id, speed);
        run.atMost(speed);
        run.ticks(10, _ -> {});
        run.ticks(
                1,
                now -> {
                    setSpeed(now, speed);
                    String shown = VehicleSeatClientGameTest.gaugeSpeed(now.client());
                    run.check(
                            Long.toString(Math.round(speed)).equals(shown),
                            now.tick(),
                            "the gauge reads " + shown);
                    run.picture(now.client(), sheet.cell(state), VehicleRun.END_OF_TICK);
                });
    }

    private static void setSpeed(VehicleRun.Moment now, double speed) {
        CarState car = now.car().car();
        car.speed = speed;
        car.oldSpeed = speed;
    }

    private void drift(VehicleRun run) {
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(run.id, VehicleRun.topSpeed(kind));
        run.ticks(3, _ -> {});
        scene.hold(VehicleKeys.LEFT, VehicleKeys.HANDBRAKE);
        run.until(
                "the drift is fully charged",
                DRIFT_LIMIT_TICKS,
                now -> now.car().flag(CarModel.CHARGE_FULL));
        photograph(run, "drift");
    }

    private void handbrake(VehicleRun run) {
        scene.hold(VehicleKeys.HANDBRAKE);
        run.ticks(5, _ -> {});
        run.ticks(1, now -> run.check(now.car().car().wheelsLocked, "the handbrake does not hold"));
        photograph(run, "handbrake");
    }

    /** A guest puts the disc of the page into the radio. */
    private void song(VehicleRun run) {
        VehicleGuest guest = scene.guest("Hand", VehicleRun.onField(0, 4));
        scene.change(level -> {
            guest.setItemInHand(
                    InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_PRECIPICE));
            guest.interactOn(
                    VehicleScene.vehicle(level, run.id),
                    InteractionHand.MAIN_HAND,
                    new Vec3(0, 1, 0));
        });
        run.until(
                "the radio plays", SYNC_LIMIT_TICKS, now -> now.car().flag(VehicleEntity.RADIO_ON));
        run.ticks(1, now -> requireMessage(run, now, ".+\\.\\.\\."));
        photographAt(run, "song", SPEED);
        scene.sendHome(guest);
    }

    /** A left-handed player: his other hand is on the side of the gauge. */
    private void offhand(VehicleRun run) {
        scene.change(_ ->
                scene.input
                        .player()
                        .setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH)));
        setHand(HumanoidArm.LEFT, AttackIndicatorStatus.HOTBAR);
        try {
            run.ticks(5, _ -> {});
            run.ticks(1, now -> now.client().player.resetAttackStrengthTicker());
            photographAt(run, "offhand", SPEED);
        } finally {
            setHand(HumanoidArm.RIGHT, AttackIndicatorStatus.CROSSHAIR);
            scene.change(_ ->
                    scene.input.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY));
        }
    }

    private void setHand(HumanoidArm arm, AttackIndicatorStatus indicator) {
        scene.context.runOnClient(client -> {
            client.options.attackIndicator().set(indicator);
            client.options.mainHand().set(arm);
            client.options.broadcastOptions();
        });
        scene.until(
                "the main hand is the " + arm,
                SYNC_LIMIT_TICKS,
                client -> client.player.getMainArm() == arm);
    }

    private void snow(VehicleRun run) {
        int road = VehicleScene.GROUND_Y - 1;
        scene.box(Blocks.SNOW_BLOCK.defaultBlockState(), -24, road, -24, 120, road, 24);
        scene.settle();
        photographAt(run, "snow", SPEED);
        scene.box(Blocks.STONE.defaultBlockState(), -24, road, -24, 120, road, 24);
    }

    /** The vehicle stands in a pool that is deep enough to stop its engine (V11). */
    private void stalled(VehicleRun run) {
        int bottom = VehicleScene.GROUND_Y;
        int top = bottom + POOL_DEPTH - 1;
        int half = POOL_HALF;
        // The water first: no block may stand in the vehicle, not even for a tick.
        scene.box(Blocks.WATER.defaultBlockState(), -half, bottom, -half, half, top, half);
        BlockState wall = Blocks.GLASS.defaultBlockState();
        scene.box(wall, -half, bottom, -half, half, top, -half);
        scene.box(wall, -half, bottom, half, half, top, half);
        scene.box(wall, -half, bottom, -half, -half, top, half);
        scene.box(wall, half, bottom, -half, half, top, half);
        try {
            run.until(
                    "the gauge says that the engine is stalled",
                    SYNC_LIMIT_TICKS,
                    now -> hasMessage(now, "Engine stalled"));
            photograph(run, "stalled");
        } finally {
            scene.box(Blocks.AIR.defaultBlockState(), -half, bottom, -half, half, top, half);
        }
    }

    private void winch(VehicleRun run) {
        int logX = 11;
        int ground = VehicleScene.GROUND_Y;
        scene.box(Blocks.OAK_LOG.defaultBlockState(), logX, ground, 0, logX, ground + 3, 0);
        try {
            scene.hookByHand(run.id, new BlockPos(logX, ground + 1, 0));
            scene.hold(VehicleKeys.GAS);
            run.until(
                    "the winch pulls",
                    SYNC_LIMIT_TICKS,
                    now -> now.car().flag(VehicleEntity.WINCH_PULL));
            run.ticks(1, now -> requireMessage(run, now, "Winch: \\d+( of |/)24 blocks"));
            photograph(run, "winch");
        } finally {
            scene.box(Blocks.AIR.defaultBlockState(), logX, ground, 0, logX, ground + 3, 0);
        }
    }

    private void night(VehicleRun run) {
        NightRoads.awaitLights(scene, run.id, true);
        photographAt(run, "night", SPEED);
    }

    private void photograph(VehicleRun run, String state) {
        run.ticks(1, now -> run.picture(now.client(), sheet.cell(state), VehicleRun.END_OF_TICK));
    }

    private static void requireMessage(VehicleRun run, VehicleRun.Moment now, String pattern) {
        run.check(hasMessage(now, pattern), now.tick(), "the gauge has no message " + pattern);
    }

    private static boolean hasMessage(VehicleRun.Moment now, String pattern) {
        return VehicleRun.hudText(now.client()).stream()
                .anyMatch(text -> text.value().matches(pattern));
    }

    /** At GUI scale 1, 2 and 4, and in the narrow window; at the real size of each window. */
    private static void takeSizes(VehicleScene scene, VehicleKind kind) {
        List<WindowSize> sizes =
                List.of(
                        new WindowSize(1280, 720, 1),
                        new WindowSize(1280, 720, 2),
                        new WindowSize(2560, 1440, 4),
                        new WindowSize(640, 480, 2));
        for (WindowSize size : sizes) {
            String name = word(kind) + (size.width() == 640 ? "_narrow" : "_scale_" + size.scale());
            VehicleRun.part(
                    scene,
                    "the gauge, " + name,
                    () -> {
                        try (Restore _ = ProcessorScene.window(scene.context, size)) {
                            UUID id = parked(scene, kind, 0, 0);
                            try (VehicleRun run = new VehicleRun(scene, id, name)) {
                                scene.hold(VehicleKeys.GAS);
                                scene.rollAt(id, SPEED);
                                run.atMost(SPEED);
                                run.ticks(10, _ -> {});
                                run.ticks(1, now -> setSpeed(now, SPEED));
                            }
                            scene.context.takeScreenshot("f115_gauge_" + name);
                            leave(scene, id);
                        }
                    });
        }
    }
}
