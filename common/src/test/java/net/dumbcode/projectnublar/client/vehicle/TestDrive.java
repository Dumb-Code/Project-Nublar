package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.client.vehicle.SmokeRuleTest.TestPuff;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.world.phys.Vec3;

/**
 * Drives a vehicle in a test and notes what it leaves behind. The code of the game makes the puffs
 * of its exhaust, in {@link #game}.
 */
final class TestDrive extends VehicleEffects {
    final VehicleEffectsTest.Game game = new VehicleEffectsTest.Game();
    private final EffectState state = new EffectState();
    final EffectState.Drive tick = new EffectState.Drive();
    private final BodyMotion body = new BodyMotion();
    final BodyMotion.Tick bodyTick = VehicleBonesTest.standing();
    final Floor floor = new Floor();
    final List<Puff> puffs = new ArrayList<>();
    final List<Puff> rings = new ArrayList<>();
    final List<Puff> exhaust = new ArrayList<>();
    final List<Puff> sparks = new ArrayList<>();
    final List<Puff> lines = new ArrayList<>();
    final List<Mark> marks = new ArrayList<>();
    private final List<Vec3> places = new ArrayList<>();
    private final List<Float> yaws = new ArrayList<>();
    private int ticks;
    int shakes;

    /** Takes what the vehicle leaves behind: this object, or one that many vehicles share. */
    VehicleEffects effects = this;

    /** What stands in for the share of the limit, and how much smoke the vehicle asked for. */
    double share = 1.0;

    double wanted;

    /** The puffs of the exhaust that the game had made before the last tick. */
    private int oldPuffs;

    /** Sets the vehicle on its ground in each tick; flat at first. */
    Consumer<GroundPose> terrain;

    /** By how much the vehicle turns in each tick, in degrees of yaw. */
    float turn;

    /** The birth of a puff, a spark or a line of wind, with the tick in which it was. */
    record Puff(
            int tick,
            double born,
            double x,
            double y,
            double z,
            double speedX,
            double speedY,
            double speedZ,
            int argb,
            double size,
            int life) {}

    record Mark(int tick, double born, double x, double y, double z, float yaw, float print) {}

    /** Flat ground at a height, and lower from an edge on; west of a line it lies under water. */
    static final class Floor extends EffectState.Ground {
        GroundKind ground = GroundKind.ROAD;
        double height;
        double edge = Double.POSITIVE_INFINITY;
        double drop = 0.5;
        double waterBelowX = Double.NEGATIVE_INFINITY;

        @Override
        boolean find(double x, double y, double z) {
            kind = ground;
            tint = 0x9B9B9B;
            wet = x < waterBelowX;
            top = x > edge ? height - drop : height;
            return Math.abs(top - y) <= 0.6;
        }
    }

    TestDrive(VehicleKind kind, float yaw) {
        boolean truck = kind == VehicleKind.TRUCK;
        tick.kind = kind;
        tick.yaw = yaw;
        tick.oldYaw = yaw;
        tick.topSpeed = 28.0;
        tick.opening = truck ? SmokeRuleTest.TRUCK_OPENING : SmokeRuleTest.JEEP_OPENING;
        tick.direction = truck ? SmokeRuleTest.TRUCK_WAY : SmokeRuleTest.JEEP_WAY;
        bodyTick.setting = BodySprings.Setting.OFF;
        terrain = pose -> VehicleBonesTest.tilted(kind, pose, 0.0, 0.0);
    }

    /** Returns the puffs that came out of the exhaust in the last tick. */
    List<TestPuff> bornInTheLastTick() {
        return game.puffs.subList(oldPuffs, game.puffs.size());
    }

    /**
     * Lets some ticks pass.
     *
     * @param way how far the vehicle goes ahead in each of them
     * @param count how many
     * @return the state after them
     */
    EffectState go(double way, int count) {
        for (int i = 0; i < count; i++) {
            places.add(new Vec3(tick.x, 0.0, tick.z));
            yaws.add(tick.yaw);
            tick.oldX = tick.x;
            tick.oldZ = tick.z;
            tick.oldYaw = tick.yaw;
            tick.yaw += turn;
            tick.x += VehicleSpec.offsetX(way, 0.0, tick.yaw);
            tick.z += VehicleSpec.offsetZ(way, 0.0, tick.yaw);
            bodyTick.count = ticks;
            bodyTick.way = way;
            body.step(tick.kind, bodyTick, terrain);
            tick.gameTime = 100 + ticks;
            oldPuffs = game.puffs.size();
            game.eye = new Vec3(tick.x, 0.0, tick.z);
            state.step(tick, body, floor, effects);
            ticks++;
        }
        return state;
    }

    /** Returns where a wheel of the last axle of a truck is drawn at a moment. */
    Vec3 wheelAt(int tick, double partOfTick, double left) {
        boolean last = tick + 1 == places.size();
        Vec3 from = places.get(tick);
        Vec3 to = last ? new Vec3(this.tick.x, 0.0, this.tick.z) : places.get(tick + 1);
        float yaw = yaws.get(tick) + (float) partOfTick * turn;
        return from.lerp(to, partOfTick)
                .add(
                        VehicleSpec.offsetX(-7.82, left, yaw),
                        0.0,
                        VehicleSpec.offsetZ(-7.82, left, yaw));
    }

    /** Returns how many dark puffs a backfire has made. */
    int dark() {
        return (int) exhaust.stream().filter(puff -> puff.size == 0.26).count();
    }

    @Override
    double smokeShare(long gameTime) {
        return share;
    }

    @Override
    void wantSmoke(double puffs, double x, double y, double z) {
        wanted += puffs;
    }

    private Puff note(Birth birth, int argb, double size, int life) {
        return new Puff(
                ticks,
                birth.partOfTick,
                birth.x,
                birth.y,
                birth.z,
                birth.speedX,
                birth.speedY,
                birth.speedZ,
                argb,
                size,
                life);
    }

    @Override
    void puff(Birth birth, int argb, double size, int lifeTicks) {
        puffs.add(note(birth, argb, size, lifeTicks));
    }

    @Override
    void landingPuff(Birth birth, int argb, double size, int lifeTicks) {
        rings.add(note(birth, argb, size, lifeTicks));
    }

    @Override
    void exhaustPuff(
            SmokeRule.Outlet before,
            Birth birth,
            SmokeRule.Outlet now,
            double rise,
            int argb,
            double size,
            int lifeTicks,
            double birthShare) {
        exhaust.add(note(birth, argb, size, lifeTicks));
        game.exhaustPuff(before, birth, now, rise, argb, size, lifeTicks, birthShare);
    }

    @Override
    void spark(Birth birth, int rgb, double size, int lifeTicks) {
        sparks.add(note(birth, rgb, size, lifeTicks));
    }

    @Override
    void windLine(Birth birth, int argb, double size, int lifeTicks) {
        lines.add(note(birth, argb, size, lifeTicks));
    }

    @Override
    void mark(Birth birth, Tread tread, TyreMarkRule.Trail trail, long gameTime) {
        marks.add(
                new Mark(
                        ticks,
                        birth.partOfTick,
                        birth.x,
                        birth.y,
                        birth.z,
                        trail.yaw(),
                        trail.printStart()));
    }

    @Override
    void shakeView() {
        shakes++;
    }
}
