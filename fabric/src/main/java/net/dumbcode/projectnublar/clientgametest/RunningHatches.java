package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.clientgametest.BonePose.Step;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.PlacedEggOpeningClientGameTest.Opening;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;

/**
 * Hatches Velociraptors one after the other in a world that runs, and keeps the bones of every
 * frame that the game draws round the end of the climb. So the clips have the clock of a real game.
 * Logs a head that dips and comes back at once; that is a finding and no failure. GameTest thread
 * only.
 */
final class RunningHatches {
    private static final int EGGS = 5;
    private static final int FIRST_TICK = 50;
    private static final int LAST_TICK = 80;
    private static final int TIMEOUT_TICKS = 200;

    /** Fewer frames than this over the ticks show no dip of one tick. */
    private static final int LEAST_FRAMES = LAST_TICK - FIRST_TICK;

    private static final double DIP_DEGREES = 8;

    /** Two frames at nearly the same time: a turn there would give a rate with no meaning. */
    private static final double LEAST_TIME = 0.01;

    private final EggScene scene;

    RunningHatches(EggScene scene) {
        this.scene = scene;
    }

    /** Hatches the eggs and logs in how many a head or a neck dips. */
    void run() {
        int dips = 0;
        for (int egg = 1; egg <= EGGS; egg++) {
            try {
                dips += hatch(egg) ? 1 : 0;
            } finally {
                this.scene.clear();
            }
        }
        GapParts.log(
                "E1",
                "%sin a running world the head or the neck dips in %d of %d hatches"
                        .formatted(dips > 0 ? "FINDING " : "", dips, EGGS));
    }

    private boolean hatch(int number) {
        Egg egg =
                this.scene.sure(
                        this.scene.place(
                                Species.VELOCIRAPTOR, PlacedEggOpeningClientGameTest.SPOT));
        // Both in one tick: the opening counts from the time of the hatch.
        Opening opening =
                this.scene.onServer(level -> {
                    HatchResult result = EggScene.egg(level, egg.id()).completeHatchNow();
                    require(result == HatchResult.HATCHED, egg + " gave " + result);
                    return Opening.start(level, egg);
                });
        this.scene.context.waitFor(
                client -> client.level.getEntity(opening.baby()) instanceof Dinosaur);
        this.scene.look(opening.shown(), opening.view());
        List<Frame> frames = record(opening);
        String name = "running hatch " + number;
        require(
                frames.size() >= LEAST_FRAMES,
                name + ": only " + frames.size() + " frames from tick " + FIRST_TICK);
        logLargest(name, "head or neck", frames, RunningHatches::isHeadOrNeck);
        logLargest(name, "any bone", frames, BonePose.ALL);
        dip(frames, bone -> !isHeadOrNeck(bone))
                .ifPresent(dip -> GapParts.log("E1", name + ": another bone too: " + dip));
        Optional<String> dip = dip(frames, RunningHatches::isHeadOrNeck);
        // These two clips swing the head to and fro that fast by themselves.
        boolean isShake =
                dip.filter(text -> text.contains("shakehead") || text.contains("headshake"))
                        .isPresent();
        dip.ifPresent(text ->
                GapParts.log(
                        "E1",
                        (isShake ? "the clip shakes the head, not counted, " : "FINDING ")
                                + name
                                + ": "
                                + text));
        return dip.isPresent() && !isShake;
    }

    /** Keeps the frames of the wanted ticks, with what the animal does. */
    private List<Frame> record(Opening opening) {
        List<Frame> frames = new ArrayList<>();
        PoseLog bones =
                this.scene.context.computeOnClient(client ->
                        DinosaurBones.start(
                                client, EggScene.dinosaur(client.level, opening.baby())));
        try {
            // The age of a frame counts from the first tick of the entity. A time packet can move
            // the client's clock for a moment, so this is read once.
            long offset =
                    this.scene.context.computeOnClient(client ->
                            client.level.getGameTime()
                                    - opening.start()
                                    - EggScene.dinosaur(client.level, opening.baby()).tickCount);
            long tick = 0;
            for (int waited = 0; tick <= LAST_TICK; waited++) {
                require(waited < TIMEOUT_TICKS, "The hatch stays at tick " + tick);
                this.scene.context.waitTick();
                tick =
                        this.scene.context.computeOnClient(client -> {
                            Dinosaur baby = EggScene.dinosaur(client.level, opening.baby());
                            long now = baby.tickCount + offset;
                            require(
                                    waitedInTime(now, frames),
                                    "The camera was ready only at tick " + now);
                            String state = describe(baby);
                            for (BonePose pose : bones.takeAll()) {
                                double shown = pose.age() + offset;
                                if (shown >= FIRST_TICK && shown <= LAST_TICK) {
                                    frames.add(new Frame(shown, pose, state));
                                }
                            }
                            return now;
                        });
            }
        } finally {
            this.scene.context.runOnClient(_ -> bones.stop());
        }
        return frames;
    }

    private static boolean waitedInTime(long now, List<Frame> frames) {
        return now <= FIRST_TICK + 1 || !frames.isEmpty();
    }

    private static String describe(Dinosaur baby) {
        return "%s; entity pitch %.1f, head yaw %.1f, body yaw %.1f"
                .formatted(
                        DinosaurBones.clipTimes(baby),
                        baby.getXRot(),
                        baby.getYHeadRot(),
                        baby.yBodyRot);
    }

    private static boolean isHeadOrNeck(String bone) {
        return bone.startsWith("head") || bone.startsWith("neck");
    }

    private static void logLargest(
            String name, String what, List<Frame> frames, Predicate<String> isWanted) {
        double fastest = -1;
        String text = "no two frames";
        for (int i = 1; i < frames.size(); i++) {
            Frame before = frames.get(i - 1);
            Frame now = frames.get(i);
            double time = now.tick() - before.tick();
            Step turn = now.pose().largestTurn(before.pose(), isWanted);
            double rate = turn.amount() / Math.max(time, LEAST_TIME);
            if (rate > fastest) {
                fastest = rate;
                text =
                        ("%.2f degrees per tick: %s turns %.2f degrees in %.3f ticks into frame %d,"
                                        + " tick %d, partial tick %.3f; %s")
                                .formatted(
                                        rate,
                                        turn.bone(),
                                        turn.amount(),
                                        time,
                                        i,
                                        (long) Math.floor(now.tick()),
                                        now.tick() - Math.floor(now.tick()),
                                        now.state());
            }
        }
        GapParts.log(
                "E1",
                "%s, %d frames, %s: the fastest turn is %s"
                        .formatted(name, frames.size(), what, text));
    }

    /**
     * Finds a bone that turns away by more than {@link #DIP_DEGREES} within one tick, or into the
     * next frame, and is back near its old place within one more.
     */
    private static Optional<String> dip(List<Frame> frames, Predicate<String> isWanted) {
        for (int low = 1; low < frames.size() - 1; low++) {
            Frame out = frames.get(low);
            for (int from = low - 1; from >= 0 && isNear(frames, from, low); from--) {
                Map<String, Double> away = out.pose().turns(frames.get(from).pose(), isWanted);
                for (int to = low + 1; to < frames.size() && isNear(frames, low, to); to++) {
                    Frame back = frames.get(to);
                    Map<String, Double> home = back.pose().turns(out.pose(), isWanted);
                    Map<String, Double> left = back.pose().turns(frames.get(from).pose(), isWanted);
                    for (Map.Entry<String, Double> turn : away.entrySet()) {
                        double least = Math.min(turn.getValue(), home.get(turn.getKey()));
                        if (least > DIP_DEGREES && left.get(turn.getKey()) < least / 2) {
                            return Optional.of(
                                    ("%s turns %.1f degrees away from tick %.2f to %.2f and %.1f"
                                                    + " back until %.2f; %s")
                                            .formatted(
                                                    turn.getKey(),
                                                    turn.getValue(),
                                                    frames.get(from).tick(),
                                                    out.tick(),
                                                    home.get(turn.getKey()),
                                                    back.tick(),
                                                    out.state()));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isNear(List<Frame> frames, int from, int to) {
        return to - from == 1 || frames.get(to).tick() - frames.get(from).tick() <= 1;
    }

    /**
     * One frame that the game drew.
     *
     * @param tick the time since the hatch, with the partial tick
     * @param pose the bones
     * @param state the clips and the look of the animal at the end of the frame's tick
     */
    private record Frame(double tick, BonePose pose, String state) {}
}
