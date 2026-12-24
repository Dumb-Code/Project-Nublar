package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.TyreMark;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.client.Camera;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which wheels mark the ground, and how the squares of a mark follow each other. */
class TyreMarkRuleTest {
    private static final double CLOSE = 1.0E-4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aHardBrakeMarksEveryWheelAndTheHandbrakeOnlyTheRearWheels() {
        int hardBrake = CarModel.BRAKING | CarModel.HARD_BRAKE;
        assertTrue(TyreMarkRule.marks(hardBrake, true));
        assertTrue(TyreMarkRule.marks(hardBrake, false));
        int[] rearOnly = {
            CarModel.BRAKING | CarModel.WHEELS_LOCKED,
            CarModel.DRIFT_LEFT,
            CarModel.DRIFT_RIGHT,
            CarModel.BURNOUT
        };
        for (int flags : rearOnly) {
            assertTrue(TyreMarkRule.marks(flags, true), "bits " + flags);
            assertFalse(TyreMarkRule.marks(flags, false), "bits " + flags);
        }
    }

    @Test
    void brakingBelowTheHardBrakeLeavesNoMark() {
        assertFalse(TyreMarkRule.marks(CarModel.BRAKING, true));
        assertFalse(TyreMarkRule.marks(CarModel.BRAKING, false));
        assertFalse(TyreMarkRule.marks(CarModel.GAS | CarModel.BOOST, true));
    }

    @Test
    void aCarInTheAirLeavesNoMark() {
        assertFalse(TyreMarkRule.marks(CarModel.HARD_BRAKE | CarModel.AIR, true));
        assertFalse(TyreMarkRule.marks(CarModel.DRIFT_LEFT | CarModel.AIR, true));
    }

    @Test
    void noMarksOnSandMudOrIce() {
        assertTrue(TyreMarkRule.takesMarks(GroundKind.ROAD));
        assertTrue(TyreMarkRule.takesMarks(GroundKind.GRASS));
        assertTrue(TyreMarkRule.takesMarks(GroundKind.DIRT));
        assertFalse(TyreMarkRule.takesMarks(GroundKind.SAND));
        assertFalse(TyreMarkRule.takesMarks(GroundKind.MUD));
        assertFalse(TyreMarkRule.takesMarks(GroundKind.ICE));
    }

    @Test
    void aPieceOfOnePointFourBlocksOfTheJeepIsThreeSquaresAndTheNextPieceGoesOnAtTheSamePhase() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(0.0, 0.0);
        // One print is 0.919 long, so a square is 0.4595. The car goes to +x, which is yaw −90.
        assertSquare(trail, 1.4, 0.2298, 0.0F);
        assertSquare(trail, 1.4, 0.6893, 0.5F);
        assertSquare(trail, 1.4, 1.1488, 0.0F);
        assertFalse(trail.next(Tread.JEEP, 1.4, 0.0));

        trail.start(1.4, 0.0);
        assertSquare(trail, 2.8, 1.6083, 0.5F);
        assertSquare(trail, 2.8, 2.0678, 0.0F);
        assertSquare(trail, 2.8, 2.5273, 0.5F);
        assertFalse(trail.next(Tread.JEEP, 2.8, 0.0));
    }

    private static void assertSquare(
            TyreMarkRule.Trail trail, double wheelX, double middle, float print) {
        assertTrue(trail.next(Tread.JEEP, wheelX, 0.0));
        assertEquals(middle, trail.middleX(), CLOSE);
        assertEquals(0.0, trail.middleZ(), CLOSE);
        assertEquals(-90.0F, trail.yaw(), CLOSE);
        assertEquals(print, trail.printStart(), CLOSE);
        assertEquals(print + 0.5F, trail.printEnd(), CLOSE);
    }

    @Test
    void aSquareOfTheTruckShowsAWholePrint() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(0.0, 0.0);
        for (int square = 0; square < 3; square++) {
            assertTrue(trail.next(Tread.TRUCK, 0.0, 1.7));
            assertEquals(0.2813 + 0.5625 * square, trail.middleZ(), CLOSE);
            assertEquals(0.0F, trail.yaw(), CLOSE);
            assertEquals(0.0F, trail.printStart());
            assertEquals(1.0F, trail.printEnd());
        }
        assertFalse(trail.next(Tread.TRUCK, 0.0, 1.7));
    }

    @Test
    void aMarkThatHasEndedBeginsAnewAtTheWheel() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(0.0, 0.0);
        assertFalse(trail.next(Tread.TRUCK, 0.4, 0.0));
        trail.stop();
        trail.start(10.0, 0.0);
        assertTrue(trail.next(Tread.TRUCK, 10.6, 0.0));
        assertEquals(10.2813, trail.middleX(), CLOSE);
    }

    @Test
    void theSquaresOfACurveTouchEachOther() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(10.0, 0.0);
        double endX = 10.0;
        double endZ = 0.0;
        for (int tick = 1; tick <= 30; tick++) {
            double angle = 0.12 * tick;
            double x = 10.0 * Math.cos(angle);
            double z = 10.0 * Math.sin(angle);
            while (trail.next(Tread.JEEP, x, z)) {
                double yaw = Math.toRadians(trail.yaw());
                double halfX = -Math.sin(yaw) * 0.4595 / 2.0;
                double halfZ = Math.cos(yaw) * 0.4595 / 2.0;
                assertEquals(endX, trail.middleX() - halfX, CLOSE);
                assertEquals(endZ, trail.middleZ() - halfZ, CLOSE);
                endX = trail.middleX() + halfX;
                endZ = trail.middleZ() + halfZ;
                assertEquals(10.0, Math.hypot(endX, endZ), 0.08, "on the way of the wheel");
            }
        }
    }

    @Test
    void aMarkIsAsWideAsTheTyre() {
        assertEquals(Tread.JEEP, TyreMarkRule.tread(VehicleKind.JEEP));
        assertEquals(Tread.TRUCK, TyreMarkRule.tread(VehicleKind.TRUCK));
        assertEquals(0.467, new TestMark(Tread.JEEP, 0.0F).draw(0.0F).width(), CLOSE);
        assertEquals(0.5625, new TestMark(Tread.TRUCK, 0.0F).draw(0.0F).width(), CLOSE);
    }

    @Test
    void aMarkFadesInTenSecondsAndLiesStill() {
        TestMark mark = new TestMark(Tread.TRUCK, 0.0F);
        mark.bornAt(0.25);
        SmokeRuleTest.Frame early = new SmokeRuleTest.Frame();
        mark.extract(early, new Camera(), 0.2F);
        assertTrue(early.quads.isEmpty(), "the wheel is still on it");
        assertEquals(0.8, mark.draw(0.25F).opacity(), 0.005);
        for (int tick = 0; tick < 100; tick++) {
            mark.tick();
        }
        assertEquals(0.4, mark.draw(0.25F).opacity(), 0.005);
        assertEquals(5.0, mark.draw(0.25F).x(), CLOSE);
        for (int tick = 0; tick < 101; tick++) {
            assertTrue(mark.isAlive());
            mark.tick();
        }
        assertFalse(mark.isAlive());
    }

    /** The game draws the upper side of a picture at +y, its right side at +x, its face at +z. */
    @Test
    void aMarkLiesFlatWithTheUpperSideOfItsPictureAhead() {
        for (float yaw : new float[] {0.0F, 90.0F, 37.0F}) {
            Vector3f face = TyreMarkParticle.turnTo(yaw).transform(new Vector3f(0, 0, 1));
            assertVector(0.0, 1.0, 0.0, face);
        }
        // Yaw 0 looks to +z, and 90 to −x.
        assertVector(0, 0, 1, TyreMarkParticle.turnTo(0.0F).transform(new Vector3f(0, 1, 0)));
        assertVector(-1, 0, 0, TyreMarkParticle.turnTo(90.0F).transform(new Vector3f(0, 1, 0)));
    }

    private static void assertVector(double x, double y, double z, Vector3f actual) {
        assertEquals(x, actual.x, CLOSE);
        assertEquals(y, actual.y, CLOSE);
        assertEquals(z, actual.z, CLOSE);
    }

    /** A mark with no level and no picture. */
    private static final class TestMark extends TyreMarkParticle {
        TestMark(Tread tread, float yaw) {
            super(null, 5.0, 0.0, 0.0, new TyreMark(tread, yaw, 0.0F, 1.0F), null);
        }

        @Override
        protected int getLightCoords(float partialTick) {
            return 0;
        }

        @Override
        protected float getU0() {
            return 0.0F;
        }

        @Override
        protected float getU1() {
            return 1.0F;
        }

        @Override
        protected float getV0() {
            return 0.0F;
        }

        @Override
        protected float getV1() {
            return 1.0F;
        }

        SmokeRuleTest.Quad draw(float partialTick) {
            SmokeRuleTest.Frame frame = new SmokeRuleTest.Frame();
            extract(frame, new Camera(), partialTick);
            assertEquals(1, frame.quads.size());
            return frame.quads.getFirst();
        }
    }
}
