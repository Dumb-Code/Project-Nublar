package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.world.phys.Vec3;

/**
 * The fall of a vehicle over the side of a ramp, from the tick in which its last wheel leaves the
 * edge until its drawn body is down. It must come down in one go: a fault was that it stood still
 * half over the edge, tipped with its tail high up, stood still again and slammed down.
 *
 * <p>It looks once per tick at the model without the springs. On a fault the log has the numbers of
 * every tick.
 */
final class EdgeFall {
    /** In each tick of the fall the nose or the tail goes farther than this, in blocks. */
    private static final double STILL = 0.015;

    /**
     * The looks before the check: the tick before the edge, the one in which the last wheel leaves
     * it, and the one in which the slide begins. The drawn body follows in the next one.
     */
    private static final int STILL_LOOKS = 3;

    /** The tail comes no higher than this above its place in the tick before the edge. */
    private static final double MOST_TAIL_RISE = 0.3;

    /** The nose goes up by no more than this again after its lowest place. */
    private static final double MOST_NOSE_RISE = 0.05;

    private static final int LIMIT_TICKS = 100;

    /** The vehicle is over the edge about so many blocks after its start, a truck later. */
    private static final double FALLS_AFTER = 26;

    private static final double DOWN_BLOCKS = 0.05;
    private static final double DOWN_DEGREES = 1;

    /** What was drawn in one tick; heights above the low ground, in blocks and degrees. */
    private record Look(int tick, double nose, double tail, double height, double pitch) {
        static Look at(VehicleRun.Moment now) {
            VehicleEntity car = now.car();
            VehicleProbe.Stance stance = VehicleProbe.stance(car, VehicleRun.END_OF_TICK);
            double place = car.getY() - VehicleScene.GROUND_Y;
            VehicleSpec spec = car.spec();
            return new Look(
                    now.tick(),
                    place + stance.ofGround(new VehicleSpec.Point(spec.nose(), 0, 0)).up(),
                    place + stance.ofGround(new VehicleSpec.Point(spec.tail(), 0, 0)).up(),
                    place + stance.height(),
                    stance.groundPitch());
        }

        boolean isDown() {
            return this.height < DOWN_BLOCKS && Math.abs(this.pitch) < DOWN_DEGREES;
        }

        /** Returns how far the nose or the tail has gone since another tick. */
        double wayFrom(Look before) {
            return Math.max(Math.abs(this.nose - before.nose), Math.abs(this.tail - before.tail));
        }

        @Override
        public String toString() {
            return String.format(
                    Locale.ROOT,
                    "%d: nose %.3f tail %.3f height %.3f pitch %.1f",
                    this.tick,
                    this.nose,
                    this.tail,
                    this.height,
                    this.pitch);
        }
    }

    private final VehicleRun run;

    private final boolean isDriver;

    /** The tick before the edge, and all since then. */
    private final List<Look> looks = new ArrayList<>();

    private boolean isDown;
    private double lowestNose = Double.POSITIVE_INFINITY;
    private double leastWay = Double.POSITIVE_INFINITY;
    private double tailRise = Double.NEGATIVE_INFINITY;
    private double noseRise;
    private int goodLandings;
    private int badLandings;
    private int sparks;
    private boolean isWrong;

    /**
     * Makes the look at one drive.
     *
     * @param isDriver whether the tested player drives; only then this client knows the landing
     */
    EdgeFall(VehicleRun run, boolean isDriver) {
        this.run = run;
        this.isDriver = isDriver;
    }

    /**
     * Another player drives over the edge with the gas held, and the tested player looks on from
     * the low side. The server runs that car, and this client draws it some ticks late.
     */
    static void ofAnother(VehicleScene scene, VehicleEdgeClientGameTest.Case drive) {
        VehicleGuest driver =
                VehicleRun.guest(scene, "Faller", drive.start().add(-4, 0, 20 * drive.side()));
        UUID id = VehicleRun.placed(scene, drive.kind(), drive.start(), drive.yaw(), 1);
        scene.seat(id, 0, driver);
        Vec3 fallsAt = drive.start().add(FALLS_AFTER, 0, 0);
        scene.stand(fallsAt.add(0, 0, 20 * drive.side()), fallsAt);
        scene.settle();
        scene.guestKeys(id, CarInput.GAS);
        scene.rollAt(id, drive.speed());
        try (VehicleRun run = new VehicleRun(scene, id, drive.name())) {
            run.atMost(drive.speed());
            EdgeFall fall = new EdgeFall(run, false);
            try {
                run.until(
                        "its drawn body is down",
                        LIMIT_TICKS,
                        now -> {
                            fall.look(now, drive.isOver(now.car()));
                            return fall.isDown;
                        });
                // The sparks of a bad landing come with the drawn wheels.
                run.ticks(5, now -> fall.look(now, true));
            } finally {
                // A body that never comes down needs the numbers of its ticks most of all.
                fall.report();
            }
        } finally {
            scene.guestKeys(id, 0);
            scene.discard(id);
            scene.sendHome(driver);
        }
    }

    /** Looks at a tick; call it in every tick of the drive. Client thread. */
    void look(VehicleRun.Moment now, boolean isOver) {
        this.sparks += DrawnPuff.born(now.client(), DrawnPuff.SPARK).size();
        if (this.isDriver) {
            byte landing = VehicleDrive.landing(now.car());
            this.goodLandings += landing == VehicleStatePayload.GOOD_LANDING ? 1 : 0;
            this.badLandings += landing == VehicleStatePayload.BAD_LANDING ? 1 : 0;
        }
        if (this.isDown) {
            return;
        }
        Look look = Look.at(now);
        if (!isOver && this.looks.size() < 2) {
            this.looks.clear();
            this.looks.add(look);
            return;
        }
        this.looks.add(look);
        if (this.looks.size() == 1) {
            return;
        }
        Look before = this.looks.get(this.looks.size() - 2);
        this.tailRise = Math.max(this.tailRise, look.tail - this.looks.getFirst().tail);
        this.lowestNose = Math.min(this.lowestNose, look.nose);
        this.noseRise = Math.max(this.noseRise, look.nose - this.lowestNose);
        check(
                this.tailRise <= MOST_TAIL_RISE,
                now,
                "its tail goes up by " + this.tailRise + " in the fall");
        check(
                this.noseRise <= MOST_NOSE_RISE,
                now,
                "its nose goes up by " + this.noseRise + " again in the fall");
        this.isDown = look.isDown();
        if (!this.isDown && this.looks.size() > STILL_LOOKS) {
            double way = look.wayFrom(before);
            this.leastWay = Math.min(this.leastWay, way);
            check(way > STILL, now, "in the fall it stands still: it moves by only " + way);
        }
    }

    private void check(boolean passed, VehicleRun.Moment now, String fault) {
        this.run.check(passed, now.tick(), fault);
        this.isWrong |= !passed;
    }

    /** Requires the end of the fall and writes what was seen into the log. */
    void report() {
        this.run.check(this.isDown, "its drawn body never came down: " + this.looks.getLast());
        this.run.check(
                this.badLandings == 0 && this.sparks == 0,
                "the fall ends in a bad landing, with " + this.sparks + " sparks");
        this.run.check(
                !this.isDriver || this.goodLandings > 0, "the fall over the edge has no landing");
        this.isWrong |= !this.isDown || this.badLandings > 0;
        Constants.LOG.info(
                "Playtest fall {}: {} ticks to the ground, least way {} in a tick, tail up {}, nose"
                        + " up again {}, {} good landings",
                this.run.name,
                this.looks.size() - 1,
                this.leastWay,
                this.tailRise,
                this.noseRise,
                this.goodLandings);
        if (this.isWrong) {
            Constants.LOG.error("Playtest fall {}, tick by tick: {}", this.run.name, this.looks);
        }
    }
}
