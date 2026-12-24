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
        game.mark(at(63.9), Tread.JEEP, laid(), 1);
        game.mark(at(64.1), Tread.JEEP, laid(), 1);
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
            game.mark(at(1.0), Tread.JEEP, laid(), 1);
        }
        assertEquals(20, game.marks.size());

        game.status = ParticleStatus.MINIMAL;
        game.puffs.clear();
        game.puff(at(1.0), -1, 1.0, 20);
        game.landingPuff(at(1.0), -1, 1.0, 20);
        game.mark(at(1.0), Tread.JEEP, laid(), 1);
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
        for (int tick = 0; tick < 60; tick++) {
            game.smokeShare(tick);
            game.wantSmoke(puffs, away, 0.0, 0.0);
        }
        return game.smokeShare(60);
    }

    @Test
    void theMarksOfACrowdFadeSoonerAndNoneIsLeftOut() {
        Game game = new Game();
        for (int tick = 0; tick < 100; tick++) {
            for (int square = 0; square < 61; square++) {
                game.mark(at(1.0), Tread.JEEP, laid(), tick);
            }
        }
        assertEquals(6100, game.marks.size());
        assertEquals(200, game.marks.getFirst().getLifetime(), "one car alone: 10 seconds");
        // 3686 marks live at a time: with 61 in a tick each lives for 60 ticks.
        assertEquals(60, game.marks.getLast().getLifetime(), 1);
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
