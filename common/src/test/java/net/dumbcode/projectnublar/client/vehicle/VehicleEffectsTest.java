package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.SmokeRuleTest.TestPuff;
import net.dumbcode.projectnublar.client.vehicle.TyreMarkRuleTest.TestMark;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.TyreMark;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which particles of a vehicle the game shows, and how many vehicles share the limits. */
class VehicleEffectsTest {
    private static final double CLOSE = 1.0E-4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // ---- What a player sees ----

    @Test
    void smokeShowsUpToThirtyTwoBlocksAndMarksUpToSixtyFour() {
        Game game = new Game();
        game.puff(at(31.9), -1, 1.0, 20);
        game.puff(at(32.1), -1, 1.0, 20);
        assertEquals(1, game.puffs.size());
        game.mark(at(63.9), Tread.JEEP, laid());
        game.mark(at(64.1), Tread.JEEP, laid());
        assertEquals(1, game.marks.size());

        // The rear of a truck is 10 blocks behind its place.
        assertEquals(VehicleEffects.View.ALL, game.viewOf(0.0, 42.9, 0.0));
        assertEquals(VehicleEffects.View.MARKS, game.viewOf(0.0, 43.1, 0.0));
        assertEquals(VehicleEffects.View.MARKS, game.viewOf(0.0, 0.0, -74.9));
        assertEquals(VehicleEffects.View.NONE, game.viewOf(0.0, 0.0, -75.1));
    }

    @Test
    void decreasedLeavesOutAThirdOfTheSmokeAndNoMark() {
        Game game = new Game();
        game.status = ParticleStatus.DECREASED;
        for (int i = 0; i < 3000; i++) {
            game.puff(at(1.0), -1, 1.0, 20);
        }
        assertEquals(2000, game.puffs.size(), 150);
        for (int i = 0; i < 20; i++) {
            game.mark(at(1.0), Tread.JEEP, laid());
        }
        assertEquals(20, game.marks.size());

        game.status = ParticleStatus.MINIMAL;
        game.puffs.clear();
        game.puff(at(1.0), -1, 1.0, 20);
        game.landingPuff(at(1.0), -1, 1.0, 20);
        game.mark(at(1.0), Tread.JEEP, laid());
        assertTrue(game.puffs.isEmpty());
        assertEquals(20, game.marks.size());
    }

    // ---- The shared limits ----

    /** The vehicles may make 10.8 puffs in a tick. */
    @Test
    void smokeThatNobodySeesTakesNoPartOfTheLimit() {
        assertEquals(1.0, shareAfter(10.0, 1.0, ParticleStatus.ALL), CLOSE);
        assertEquals(0.54, shareAfter(20.0, 1.0, ParticleStatus.ALL), CLOSE);
        assertEquals(0.54, shareAfter(20.0, 31.9, ParticleStatus.ALL), CLOSE);
        assertEquals(1.0, shareAfter(20.0, 32.1, ParticleStatus.ALL), CLOSE);
        assertEquals(0.81, shareAfter(20.0, 1.0, ParticleStatus.DECREASED), CLOSE);
        assertEquals(1.0, shareAfter(20.0, 1.0, ParticleStatus.MINIMAL), CLOSE);
    }

    private static double shareAfter(double puffs, double away, ParticleStatus status) {
        Game game = new Game();
        game.status = status;
        return shareAfter(game, puffs, away);
    }

    private static double shareAfter(Game game, double puffs, double away) {
        for (int tick = 0; tick < 60; tick++) {
            game.smokeShare(tick);
            game.wantSmoke(puffs, away, 0.0, 0.0);
        }
        return game.smokeShare(60);
    }

    /** The time of the next world can be earlier, the same or later. */
    @Test
    void aNewLevelHasNoSmokeOfTheLastOne() {
        for (long time : new long[] {5, 60, 90_000}) {
            Game game = new Game();
            game.enter("the last level");
            assertEquals(0.54, shareAfter(game, 20.0, 1.0), CLOSE);
            game.enter("the last level");
            assertEquals(0.54, game.smokeShare(60), CLOSE, "still the same level");
            game.enter("a new level");
            assertEquals(1.0, game.smokeShare(time), CLOSE, "at time " + time);
        }
    }

    @Test
    void theMarksOfACrowdFadeSoonerAndNoneIsLeftOut() {
        Road road = new Road();
        for (int tick = 0; tick < 100; tick++) {
            for (int square = 0; square < 61; square++) {
                road.lay();
            }
            road.engine.tick();
            // 3686 marks lie on the ground at a time: with 61 in a tick each lies for 60 ticks.
            TestMark first = road.game.marks.getFirst();
            assertEquals(tick < 60, first.isAlive(), "tick " + tick);
            if (tick == 45) {
                // Alone it would have 64 % left.
                assertEquals(0.435, first.draw(0.0F).opacity(), 0.005);
            }
        }
        assertEquals(0, road.refused);
        assertEquals(3686, road.engine.living);

        // The crowd has gone, and the last mark has its ten seconds.
        TestMark last = road.game.marks.getLast();
        for (int tick = 1; tick <= 200; tick++) {
            road.engine.tick();
            assertTrue(last.isAlive(), "after " + tick + " ticks");
        }
        road.engine.tick();
        assertEquals(0, road.engine.living);
    }

    /** At top speed each of the eight wheels lays three squares in a tick. */
    @Test
    void theMarksOfTwoJeepsThatBrakeTogetherShowForTenSeconds() {
        Road road = new Road();
        TestMark alone = new TestMark(Tread.JEEP, 0.0F);
        for (int tick = 0; tick < 229; tick++) {
            for (int square = 0; tick < 28 && square < 24; square++) {
                road.lay();
            }
            road.engine.tick();
            int ticksOfMarks = Math.min(tick, 27) + 1 - Math.max(0, tick - 200);
            assertEquals(24 * ticksOfMarks, road.engine.living, "tick " + tick);
            if (tick > 0 && tick <= 200) {
                alone.tick();
                double expected = alone.draw(0.0F).opacity();
                assertEquals(expected, road.game.marks.getFirst().draw(0.0F).opacity(), CLOSE);
            }
        }
        assertEquals(0, road.refused);
    }

    /**
     * Twenty Jeeps brake from 40 blocks per second. Each of the 80 wheels lays 60 squares in 18
     * ticks, which is more than the limit of the game.
     */
    @Test
    void eachWheelOfTwentyBrakingJeepsKeepsTheNewestPartOfItsMark() {
        for (boolean lastWheelFirst : new boolean[] {false, true}) {
            Road road = new Road();
            List<List<TestMark>> wheels = new ArrayList<>();
            for (int wheel = 0; wheel < 80; wheel++) {
                wheels.add(new ArrayList<>());
            }
            for (int tick = 0; tick < 18; tick++) {
                for (int i = 0; i < 80; i++) {
                    List<TestMark> wheel = wheels.get(lastWheelFirst ? 79 - i : i);
                    for (int square = 0; square < (tick % 3 == 2 ? 4 : 3); square++) {
                        wheel.add(road.lay());
                    }
                }
                road.engine.tick();
            }
            assertEquals(0, road.refused);
            assertEquals(3686, road.engine.living);
            for (List<TestMark> wheel : wheels) {
                assertEquals(60, wheel.size());
                int lying = (int) wheel.stream().filter(TestMark::isAlive).count();
                assertTrue(lying >= 44 && lying <= 47, "squares of a wheel: " + lying);
                List<TestMark> newest = wheel.subList(60 - lying, 60);
                assertTrue(newest.stream().allMatch(TestMark::isAlive), "a mark has a gap");
            }
        }
    }

    /** A road that takes the marks of many wheels, with the particle engine of the game. */
    private static final class Road {
        private final Game game = new Game();
        private final CountingEngine engine = new CountingEngine();
        private int refused;

        private Road() {
            game.eye = new Vec3(5.5, 64.0, 0.5);
        }

        /** Lays a square on the block of stone that each test mark has. */
        private TestMark lay() {
            VehicleEffects.Birth birth = new VehicleEffects.Birth();
            game.mark(birth.at(0.0, 5.5, 64.013, 0.5), Tread.JEEP, laid());
            TestMark mark = game.marks.getLast();
            int before = engine.living;
            engine.add(mark);
            refused += engine.living == before ? 1 : 0;
            return mark;
        }
    }

    /** The game's own engine: it refuses a particle over the limit, and it ages all others. */
    private static final class CountingEngine extends ParticleEngine {
        private int living;

        private CountingEngine() {
            super(null, null);
        }

        @Override
        protected void updateCount(ParticleLimit limit, int change) {
            super.updateCount(limit, change);
            living += change;
        }
    }

    // ---- The puffs ----

    @Test
    void theDustOfALandingSpreadsMoreThanTheSmokeOfATyre() {
        Game game = new Game();
        game.puff(at(1.0), -1, 0.5, 20);
        game.landingPuff(at(1.0), -1, 0.5, 20);
        TestPuff tyre = game.puffs.get(0);
        TestPuff landing = game.puffs.get(1);
        assertEquals(0.425, tyre.draw(0.0F).width(), CLOSE);
        assertEquals(0.275, landing.draw(0.0F).width(), CLOSE);
        for (int tick = 0; tick < 20; tick++) {
            tyre.tick();
            landing.tick();
        }
        assertEquals(0.855, tyre.draw(0.0F).width(), CLOSE);
        assertEquals(0.925, landing.draw(0.0F).width(), CLOSE);
    }

    @Test
    void aPuffOfALandingShowsFromItsMomentOn() {
        Game game = new Game();
        VehicleEffects.Birth birth = at(1.0);
        birth.partOfTick = 0.5;
        game.landingPuff(birth, -1, 0.5, 20);
        assertEquals(0, game.puffs.getFirst().count(0.4F));
        assertEquals(1, game.puffs.getFirst().count(0.6F));
    }

    /** Returns a mark that has just laid a square. */
    private static TyreMarkRule.Trail laid() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(Tread.JEEP, 0.0, 0.0);
        assertTrue(trail.next(Tread.JEEP, 0.5, 0.0));
        return trail;
    }

    private static VehicleEffects.Birth at(double x) {
        return new VehicleEffects.Birth().at(0.0, x, 0.0, 0.0);
    }

    /** The code of the game with a stand-in for the camera, the option and the particle engine. */
    static final class Game extends VehicleEffects {
        final List<TestPuff> puffs = new ArrayList<>();
        final List<TestMark> marks = new ArrayList<>();
        Vec3 eye = Vec3.ZERO;
        ParticleStatus status = ParticleStatus.ALL;

        @Override
        Vec3 camera() {
            return eye;
        }

        @Override
        ParticleStatus status() {
            return status;
        }

        @Override
        ParticleType<VehicleParticleOptions> type(
                Supplier<ParticleType<VehicleParticleOptions>> registered) {
            return SmokeRuleTest.TYPE;
        }

        @Override
        Particle make(Birth birth, ParticleOptions options) {
            if (options instanceof TyreMark square) {
                TestMark mark = new TestMark(square, birth.x, birth.y, birth.z);
                marks.add(mark);
                return mark;
            }
            TestPuff puff =
                    new TestPuff((VehicleParticleOptions) options, birth.x, birth.y, birth.z);
            puff.setParticleSpeed(birth.speedX, birth.speedY, birth.speedZ);
            puffs.add(puff);
            return puff;
        }
    }
}
