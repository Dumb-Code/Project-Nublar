package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** How much a vehicle smokes, and where, how large and how fast each puff is drawn. */
class SmokeRuleTest {
    private static final double CLOSE = 1.0E-4;

    /** The black opening of the truck's stack, and the end of the Jeep's left frame rail. */
    static final VehicleSpec.Point TRUCK_OPENING = new VehicleSpec.Point(-1.41, 1.375, 3.575);

    static final VehicleSpec.Point TRUCK_WAY = new VehicleSpec.Point(0.0, 1.0, 0.0);
    static final VehicleSpec.Point JEEP_OPENING = new VehicleSpec.Point(-2.92, 0.61, 0.59);
    static final VehicleSpec.Point JEEP_WAY = new VehicleSpec.Point(-1.0, 0.0, 0.0);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // ---- The tyres ----

    @Test
    void oneBlockOfDriftGivesAboutThreePuffsPerRearWheel() {
        assertEquals(2.857, SmokeRule.tyrePuffs(CarModel.DRIFT_LEFT, GroundKind.ROAD, 1.0), 0.001);
        assertEquals(0.0, SmokeRule.tyrePuffs(CarModel.GAS, GroundKind.ROAD, 1.0));

        // At 5 blocks per second a tick is 0.25 blocks: 28 blocks of drift are 80 puffs.
        SmokeRule.Drops drops = new SmokeRule.Drops();
        int puffs = 0;
        for (int tick = 0; tick < 112; tick++) {
            puffs += drops.take(SmokeRule.tyrePuffs(CarModel.DRIFT_RIGHT, GroundKind.GRASS, 0.25));
        }
        assertEquals(80, puffs, 1);
    }

    @Test
    void thePuffsOfAFastCarStandEvenlyOnItsWayAlsoFromTickToTick() {
        SmokeRule.Drops drops = new SmokeRule.Drops();
        double last = Double.NaN;
        int puffs = 0;
        for (int tick = 0; tick < 20; tick++) {
            // 28 blocks per second.
            int born = drops.take(1.4 / 0.35 * 0.9);
            for (int i = 0; i < born; i++) {
                double place = 1.4 * (tick + drops.partOfTick(i));
                if (puffs++ > 0) {
                    assertEquals(0.3889, place - last, 0.001, "tick " + tick);
                }
                last = place;
            }
        }
        assertEquals(72, puffs, 1);
    }

    @Test
    void aFullChargeGivesLargerPuffsAndSparks() {
        int drift = CarModel.DRIFT_LEFT;
        int small = drift | CarModel.CHARGE_SMALL;
        int full = small | CarModel.CHARGE_FULL;
        assertEquals(2.0, SmokeRule.tyreSize(drift, 1.0, 1.0), CLOSE);
        assertEquals(2.32, SmokeRule.tyreSize(small, 1.0, 1.0), CLOSE);
        assertEquals(2.64, SmokeRule.tyreSize(full, 1.0, 1.0), CLOSE);
        assertEquals(0.275, SmokeRule.tyreSize(drift, 0.0, 0.0), CLOSE);

        assertEquals(0, SmokeRule.sparks(drift));
        assertEquals(2, SmokeRule.sparks(small));
        assertEquals(2, SmokeRule.sparks(full));
        assertEquals(0x66FAFF, SmokeRule.sparkColour(small));
        assertEquals(0xFFAA29, SmokeRule.sparkColour(full));
        assertEquals(0, SmokeRule.sparks(CarModel.CHARGE_FULL), "a charge with no drift");
    }

    @Test
    void dirtSandAndMudGiveSmallerDustWithNoDrift() {
        for (GroundKind loose : List.of(GroundKind.DIRT, GroundKind.SAND, GroundKind.MUD)) {
            assertEquals(2.0, SmokeRule.tyrePuffs(0, loose, 0.7), CLOSE);
            assertEquals(0.0, SmokeRule.tyrePuffs(0, loose, 0.05), "1 block per second");
        }
        for (GroundKind firm : List.of(GroundKind.ROAD, GroundKind.GRASS, GroundKind.ICE)) {
            assertEquals(0.0, SmokeRule.tyrePuffs(CarModel.GAS, firm, 0.7));
        }
        assertEquals(1.48, SmokeRule.tyreSize(CarModel.GAS, 1.0, 1.0), CLOSE);
    }

    @Test
    void theTintIsTheGroundColourMixedTowardWhite() {
        // Stone is 112, 112, 112 on a map, and grass 127, 178, 56.
        assertEquals(0x9B9B9B, SmokeRule.tint(0x707070));
        assertEquals(0xA5C974, SmokeRule.tint(0x7FB238));
        assertEquals(0xFFFFFF, SmokeRule.tint(0), "glass has no colour on a map");
        assertEquals(0x80112233, SmokeRule.argb(0.5, 0x112233));
        assertEquals(0xFF112233, SmokeRule.argb(1.2, 0x112233));
    }

    @Test
    void anAmountOfZeroGivesNoSmoke() {
        SmokeRule.Drops drops = new SmokeRule.Drops();
        for (int tick = 0; tick < 100; tick++) {
            assertEquals(0, drops.take(4.0 * 0.0));
        }
        // Half of the smoke is half of the puffs.
        int puffs = 0;
        for (int tick = 0; tick < 100; tick++) {
            puffs += drops.take(4.0 * 0.5);
        }
        assertEquals(200, puffs);
    }

    @Test
    void aBurnoutSmokesAtRest() {
        int burnout = CarModel.BURNOUT | CarModel.GAS | CarModel.BRAKING;
        assertEquals(3.0, SmokeRule.tyrePuffs(burnout, GroundKind.ROAD, 0.0));
        assertEquals(SmokeRule.Engine.WORK, SmokeRule.engine(100, burnout, 0.0, 28.0));
    }

    @Test
    void grassFliesOnlyOnGrassFromEightBlocksPerSecond() {
        assertEquals(0.0, SmokeRule.grassChance(GroundKind.GRASS, 7.9));
        assertEquals(0.1778, SmokeRule.grassChance(GroundKind.GRASS, 8.0), CLOSE);
        assertEquals(0.6222, SmokeRule.grassChance(GroundKind.GRASS, 28.0), CLOSE);
        assertEquals(0.0, SmokeRule.grassChance(GroundKind.ROAD, 28.0));
        assertEquals(0.0, SmokeRule.grassChance(GroundKind.DIRT, 28.0));
    }

    // ---- Many cars ----

    @Test
    void tenDriftingCarsShareTheSmokeAndStayBelowTheLimit() {
        SmokeRule.Crowd crowd = new SmokeRule.Crowd(270.0, 25.0);
        SmokeRule.Drops[] cars = new SmokeRule.Drops[10];
        int[] puffs = new int[cars.length];
        List<Integer> born = new ArrayList<>();
        for (int car = 0; car < cars.length; car++) {
            cars[car] = new SmokeRule.Drops();
        }
        for (int tick = 0; tick < 400; tick++) {
            int now = 0;
            for (int car = 0; car < cars.length; car++) {
                // A Jeep at 28 blocks per second makes 4 puffs with each of 2 wheels.
                double share = crowd.share(1000L + tick);
                crowd.want(8.0);
                int made = cars[car].take(8.0 * share);
                now += made;
                puffs[car] += tick >= 100 ? made : 0;
            }
            born.add(now);
            int alive = 0;
            for (int i = Math.max(0, tick - 24); i <= tick; i++) {
                alive += born.get(i);
            }
            // All ten begin in one tick here; the engine itself refuses the few that are too many.
            assertTrue(alive <= (tick < 30 ? 330 : 300), "tick " + tick + ": " + alive);
        }
        for (int made : puffs) {
            // 270 puffs of 25 ticks are 10.8 in a tick, so 1.08 for each car.
            assertEquals(324, made, 15);
        }
    }

    @Test
    void oneCarAloneGetsAllOfItsSmoke() {
        SmokeRule.Crowd crowd = new SmokeRule.Crowd(270.0, 25.0);
        for (int tick = 0; tick < 200; tick++) {
            assertEquals(1.0, crowd.share(tick));
            crowd.want(8.0);
        }
    }

    // ---- The exhaust ----

    @Test
    void theExhaustIsThickAtWorkThinWhileCruisingAndOffWithNoDriver() {
        int gas = CarModel.GAS;
        assertEquals(SmokeRule.Engine.OFF, SmokeRule.engine(0, gas, 10.0, 28.0));
        assertEquals(SmokeRule.Engine.WORK, SmokeRule.engine(1, 0, 0.0, 28.0), "it starts");
        assertEquals(SmokeRule.Engine.WORK, SmokeRule.engine(9, 0, 0.0, 28.0));
        assertEquals(SmokeRule.Engine.IDLE, SmokeRule.engine(10, 0, 0.0, 28.0));
        assertEquals(SmokeRule.Engine.WORK, SmokeRule.engine(10, gas, 0.0, 28.0));
        assertEquals(SmokeRule.Engine.WORK, SmokeRule.engine(10, gas, 25.1, 28.0));
        assertEquals(SmokeRule.Engine.CRUISE, SmokeRule.engine(10, gas, 25.3, 28.0));
        assertEquals(SmokeRule.Engine.CRUISE, SmokeRule.engine(10, 0, 5.0, 28.0));
        assertEquals(SmokeRule.Engine.CRUISE, SmokeRule.engine(10, gas | CarModel.AIR, 10.0, 28.0));

        SmokeRule.Pipe jeep = SmokeRule.Pipe.of(VehicleKind.JEEP);
        SmokeRule.Pipe truck = SmokeRule.Pipe.of(VehicleKind.TRUCK);
        assertEquals(0.0, truck.puffs(SmokeRule.Engine.OFF, 1.0));
        assertEquals(0.3333, jeep.puffs(SmokeRule.Engine.IDLE, 0.0), CLOSE);
        assertEquals(0.5, truck.puffs(SmokeRule.Engine.IDLE, 0.0));
        assertEquals(0.25, jeep.puffs(SmokeRule.Engine.CRUISE, 1.4));
        assertEquals(1.0, jeep.puffs(SmokeRule.Engine.WORK, 0.0));
        assertEquals(2.0, jeep.puffs(SmokeRule.Engine.WORK, 0.75));
        assertEquals(3.0, jeep.puffs(SmokeRule.Engine.WORK, 1.45));
        assertEquals(3.0, jeep.puffs(SmokeRule.Engine.WORK, 2.2));

        assertEquals(0.32, jeep.size(SmokeRule.Engine.IDLE, 0.0), CLOSE);
        assertEquals(0.65, jeep.size(SmokeRule.Engine.WORK, 1.0), CLOSE);
        assertEquals(0.44, truck.size(SmokeRule.Engine.CRUISE, 0.0), CLOSE);
        assertEquals(0.91, truck.size(SmokeRule.Engine.WORK, 1.0), CLOSE);
        assertEquals(0x5C5A57, truck.colour(SmokeRule.Engine.IDLE));
        assertEquals(0x2E2C2A, truck.colour(SmokeRule.Engine.WORK));
        assertEquals(0xF0F0EE, jeep.colour(SmokeRule.Engine.CRUISE));
        assertEquals(0xD2D2D0, jeep.colour(SmokeRule.Engine.WORK));
    }

    /** The opening of the truck's stack is 0.19 wide and 0.125 high. */
    @Test
    void anExhaustPuffIsBornInTheOutletNoWiderThanTheOpening() {
        for (SmokeRule.Engine engine : List.of(SmokeRule.Engine.IDLE, SmokeRule.Engine.WORK)) {
            TestPuff truck = puffOf(VehicleKind.TRUCK, engine, standing(VehicleKind.TRUCK), 0.0);
            assertEquals(0.12, truck.draw(0.0F).width(), CLOSE);
            // At yaw 0 the front is +z and the left is +x: 0.06 to the left of the opening.
            assertPlace(1.435, 3.575, -1.41, truck.draw(0.0F), CLOSE);
            assertPlace(1.435, 3.575, -1.41, truck.draw(0.99F), CLOSE);

            TestPuff jeep = puffOf(VehicleKind.JEEP, engine, standing(VehicleKind.JEEP), 0.0);
            assertEquals(0.15, jeep.draw(0.0F).width(), CLOSE);
            assertPlace(0.61, 0.59, -2.98, jeep.draw(0.0F), CLOSE);
        }
    }

    @Test
    void theTruckPuffLeavesToTheLeftAndTheJeepPuffToTheRear() {
        TestPuff truck =
                puffOf(VehicleKind.TRUCK, SmokeRule.Engine.IDLE, standing(VehicleKind.TRUCK), 0.0);
        TestPuff jeep =
                puffOf(VehicleKind.JEEP, SmokeRule.Engine.IDLE, standing(VehicleKind.JEEP), 0.0);
        truck.tick();
        jeep.tick();
        // 1.2 and 0.8 blocks per second are 0.06 and 0.04 blocks in a tick.
        assertEquals(1.495, truck.draw(1.0F).x(), CLOSE);
        assertEquals(-3.02, jeep.draw(1.0F).z(), CLOSE);
        truck.tick();
        jeep.tick();
        // The next tick is 18 % shorter.
        assertEquals(1.5442, truck.draw(1.0F).x(), CLOSE);
        assertEquals(-3.0528, jeep.draw(1.0F).z(), CLOSE);
        assertEquals(-1.41, truck.draw(1.0F).z(), CLOSE);
        assertEquals(0.61, jeep.draw(1.0F).x(), CLOSE);

        TestPuff working =
                puffOf(VehicleKind.TRUCK, SmokeRule.Engine.WORK, standing(VehicleKind.TRUCK), 0.0);
        working.tick();
        assertEquals(1.555, working.draw(1.0F).x(), CLOSE, "2.4 blocks per second");
    }

    @Test
    void afterEightTicksAPuffHasItsFullSizeAndRises() {
        TestPuff puff =
                puffOf(VehicleKind.TRUCK, SmokeRule.Engine.IDLE, standing(VehicleKind.TRUCK), 0.0);
        double lastHeight = puff.draw(1.0F).y();
        double[] rises = new double[12];
        for (int tick = 1; tick < rises.length; tick++) {
            assertEquals(
                    0.12 + (0.5 - 0.12) * Math.min(8.0, tick) / 8.0,
                    puff.draw(1.0F).width(),
                    CLOSE,
                    "tick " + tick);
            puff.tick();
            rises[tick] = puff.draw(1.0F).y() - lastHeight;
            lastHeight = puff.draw(1.0F).y();
        }
        // 1.6 blocks per second are 0.08 in a tick.
        assertEquals(0.01, rises[1], CLOSE, "it hardly rises in the opening");
        assertEquals(0.04, rises[4], CLOSE);
        assertEquals(0.08, rises[8], CLOSE);
        assertEquals(0.08, rises[11], CLOSE);
    }

    /**
     * A truck at 20 and a Jeep at 28 blocks per second climb a slope in a drift with a running
     * engine. Up to 3 puffs are born in a tick, and each comes out of the drawn opening.
     */
    @Test
    void inItsFirstTickAPuffIsDrawnAtTheDrawnOutletAtEachPartialTick() {
        for (VehicleKind kind : VehicleKind.values()) {
            Moving moving = moving(kind, kind == VehicleKind.JEEP ? 1.4 : 1.0);
            for (double born : new double[] {0.0, 1.0 / 3.0, 2.0 / 3.0}) {
                TestPuff puff = puffOf(kind, SmokeRule.Engine.WORK, moving, born);
                for (float partial : new float[] {0.0F, 0.25F, 0.5F, 0.75F, 1.0F}) {
                    if (partial < born) {
                        assertEquals(0, puff.count(partial), "not before its birth");
                        continue;
                    }
                    Vec3 wanted = moving.drawnOutlet(partial);
                    Quad drawn = puff.draw(partial);
                    // The way of the opening is an arc, and the puff takes the straight line.
                    assertPlace(wanted.x, wanted.y, wanted.z, drawn, 0.03);
                }
            }
        }
    }

    /** At 20 blocks per second the car goes 1 block in the tick. */
    @Test
    void aPuffOfAMovingTruckIsBornBehindTheCabAndFallsBack() {
        Moving south = new Moving(VehicleKind.TRUCK, flat(VehicleKind.TRUCK));
        south.go(0.0, 0.0, 1.0, 0.0F, 0.0F);
        TestPuff puff = puffOf(VehicleKind.TRUCK, SmokeRule.Engine.WORK, south, 0.0);
        assertPlace(1.435, 3.575, -1.41, puff.draw(0.0F), CLOSE);
        assertPlace(1.435, 3.575, -0.91, puff.draw(0.5F), CLOSE);
        assertPlace(1.435, 3.575, -0.41, puff.draw(1.0F), CLOSE);
        puff.tick();
        // It keeps 82 % of the speed of the truck, so it is 0.18 behind the opening now.
        assertEquals(-0.41 + 0.82, puff.draw(1.0F).z(), CLOSE);
        puff.tick();
        assertEquals(-0.41 + 0.82 + 0.6724, puff.draw(1.0F).z(), CLOSE);
    }

    @Test
    void thePuffsOfOneTickPartWhenTheyLeaveAFastCar() {
        Moving south = new Moving(VehicleKind.TRUCK, flat(VehicleKind.TRUCK));
        south.go(0.0, 0.0, 1.0, 0.0F, 0.0F);
        List<Double> places = new ArrayList<>();
        for (double born : new double[] {0.0, 1.0 / 3.0, 2.0 / 3.0}) {
            TestPuff puff = puffOf(VehicleKind.TRUCK, SmokeRule.Engine.WORK, south, born);
            for (int tick = 0; tick < 10; tick++) {
                puff.tick();
            }
            places.add(puff.draw(1.0F).z());
        }
        // The later one stays with the car a little longer. 0.3 blocks each closes the trail.
        assertTrue(places.get(1) - places.get(0) > 0.2, places::toString);
        assertTrue(places.get(2) - places.get(1) > 0.2, places::toString);
        assertTrue(places.get(2) - places.get(0) < 0.7, places::toString);
    }

    // ---- The life of a puff ----

    @Test
    void aPuffOfATyreSpreadsAndFadesWithNoStep() {
        TestPuff puff = new TestPuff(new VehicleParticleOptions(TYPE, 0x80FFFFFF, 1.0F, 20));
        puff.setParticleSpeed(0.05, 0.0, 0.0);
        puff.bornAt(0.5);
        assertEquals(0, puff.count(0.49F));
        assertEquals(0.0, puff.draw(0.5F).x(), CLOSE, "at its place at its birth");
        assertEquals(0.025, puff.draw(1.0F).x(), CLOSE);
        assertEquals(0.85, puff.draw(0.5F).width(), CLOSE);

        double lastWidth = 0.0;
        double lastOpacity = 1.0;
        for (int tick = 1; tick <= 20; tick++) {
            puff.tick();
            for (float partial : new float[] {0.0F, 0.5F, 1.0F}) {
                Quad drawn = puff.draw(partial);
                assertTrue(drawn.width() >= lastWidth, "it only grows");
                assertTrue(drawn.width() - lastWidth < 0.9 || lastWidth == 0.0);
                assertTrue(drawn.opacity() <= lastOpacity + 0.001, "it only fades");
                lastWidth = drawn.width();
                lastOpacity = drawn.opacity();
            }
        }
        assertEquals(1.71, lastWidth, 0.01);
        assertEquals(0.0, lastOpacity, 0.01);
        puff.tick();
        assertTrue(!puff.isAlive());
    }

    // ---- What the tests draw with ----

    static final ParticleType<VehicleParticleOptions> TYPE =
            new ParticleType<>(false) {
                @Override
                public MapCodec<VehicleParticleOptions> codec() {
                    throw new UnsupportedOperationException();
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, VehicleParticleOptions>
                        streamCodec() {
                    throw new UnsupportedOperationException();
                }
            };

    /** No picture: a unit test has no texture. */
    private static final SpriteSet NO_SPRITES =
            new SpriteSet() {
                @Override
                public TextureAtlasSprite get(int index, int max) {
                    return null;
                }

                @Override
                public TextureAtlasSprite get(RandomSource random) {
                    return null;
                }

                @Override
                public TextureAtlasSprite first() {
                    return null;
                }
            };

    /** What the game draws of a particle in one frame, with the camera at the origin. */
    record Quad(double x, double y, double z, double width, double opacity, int rgb) {}

    /** Notes what a particle draws. */
    static final class Frame extends QuadParticleRenderState {
        final List<Quad> quads = new ArrayList<>();

        @Override
        public void add(
                SingleQuadParticle.Layer layer,
                float x,
                float y,
                float z,
                float turnX,
                float turnY,
                float turnZ,
                float turnW,
                float scale,
                float u0,
                float u1,
                float v0,
                float v1,
                int color,
                int light) {
            quads.add(new Quad(x, y, z, 2.0 * scale, ARGB.alphaFloat(color), color & 0xFFFFFF));
        }
    }

    /** A puff in open air: no block stops it, and it needs no level and no picture. */
    static final class TestPuff extends SmokeParticle {
        TestPuff(VehicleParticleOptions options) {
            this(options, 0.0, 0.0, 0.0);
        }

        TestPuff(VehicleParticleOptions options, double x, double y, double z) {
            super(null, x, y, z, options, NO_SPRITES);
        }

        @Override
        public void move(double wayX, double wayY, double wayZ) {
            setPos(x + wayX, y + wayY, z + wayZ);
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

        int count(float partialTick) {
            Frame frame = new Frame();
            extract(frame, new Camera(), partialTick);
            return frame.quads.size();
        }

        Quad draw(float partialTick) {
            Frame frame = new Frame();
            extract(frame, new Camera(), partialTick);
            assertEquals(1, frame.quads.size());
            return frame.quads.getFirst();
        }
    }

    /** A vehicle as it is drawn in one tick. */
    static final class Moving {
        final VehicleKind kind;
        final BodyMotion body;
        final VehicleSpec.Point opening;
        final VehicleSpec.Point way;
        final SmokeRule.Outlet before = new SmokeRule.Outlet();
        final SmokeRule.Outlet now = new SmokeRule.Outlet();
        double stepX;
        double stepY;
        double stepZ;
        float oldYaw;
        float yaw;

        Moving(VehicleKind kind, BodyMotion body) {
            this.kind = kind;
            this.body = body;
            opening = kind == VehicleKind.TRUCK ? TRUCK_OPENING : JEEP_OPENING;
            way = kind == VehicleKind.TRUCK ? TRUCK_WAY : JEEP_WAY;
        }

        /** Goes from the origin of the world by a step. */
        void go(double stepX, double stepY, double stepZ, float oldYaw, float yaw) {
            this.stepX = stepX;
            this.stepY = stepY;
            this.stepZ = stepZ;
            this.oldYaw = oldYaw;
            this.yaw = yaw;
            before.find(body.pose(0.0F), opening, way, 0.0, 0.0, 0.0, oldYaw);
            now.find(body.pose(1.0F), opening, way, stepX, stepY, stepZ, yaw);
        }

        /** Returns the place 0.06 outside the opening as the renderer draws the body. */
        Vec3 drawnOutlet(float partial) {
            Vector3f moved =
                    body.pose(partial)
                            .moveWithBody(
                                    opening.forward() + 0.06 * way.forward(),
                                    opening.left() + 0.06 * way.left(),
                                    opening.up(),
                                    new Vector3f());
            // The renderer turns the model by 180 degrees minus the yaw; its nose looks to −z.
            Vector3f turned =
                    moved.rotateY(
                            (float) Math.toRadians(180.0 - Mth.rotLerp(partial, oldYaw, yaw)));
            return new Vec3(
                    partial * stepX + turned.x,
                    partial * stepY + turned.y,
                    partial * stepZ + turned.z);
        }
    }

    private static BodyMotion.Tick quiet() {
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.setting = BodySprings.Setting.OFF;
        return tick;
    }

    private static BodyMotion flat(VehicleKind kind) {
        BodyMotion body = new BodyMotion();
        body.step(kind, quiet(), pose -> VehicleBonesTest.tilted(kind, pose, 0.0, 0.0));
        return body;
    }

    private static Moving standing(VehicleKind kind) {
        Moving moving = new Moving(kind, flat(kind));
        moving.go(0.0, 0.0, 0.0, 0.0F, 0.0F);
        return moving;
    }

    /** A vehicle in a drift up a slope, with its engine and its springs at work. */
    private static Moving moving(VehicleKind kind, double way) {
        BodyMotion body = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.engineOn = true;
        tick.topSpeed = 28.0;
        for (int i = 0; i < 7; i++) {
            tick.count = i;
            tick.way = way;
            tick.speed = way * 20.0;
            tick.heading = 0.06 * i;
            tick.drifting = true;
            double pitch = 3.0 * i;
            body.step(kind, tick, pose -> VehicleBonesTest.tilted(kind, pose, pitch, 4.0));
        }
        Moving moving = new Moving(kind, body);
        moving.go(way * 0.8, way * 0.3, way * 0.55, 118.0F, 125.0F);
        return moving;
    }

    private static TestPuff puffOf(
            VehicleKind kind, SmokeRule.Engine engine, Moving moving, double born) {
        SmokeRule.Pipe pipe = SmokeRule.Pipe.of(kind);
        double size = 0.5;
        TestPuff puff =
                new TestPuff(
                        new VehicleParticleOptions(
                                TYPE, -1, (float) size, 26, (float) pipe.birthShare(size)),
                        moving.now.x,
                        moving.now.y,
                        moving.now.z);
        double speed = SmokeRule.perTick(pipe.leavingSpeed(engine));
        puff.setParticleSpeed(
                moving.now.outX * speed, moving.now.outY * speed, moving.now.outZ * speed);
        puff.leaveExhaust(moving.before, moving.now, 1.6 / 20.0, born);
        return puff;
    }

    private static void assertPlace(double x, double y, double z, Quad drawn, double close) {
        assertEquals(x, drawn.x(), close, "x");
        assertEquals(y, drawn.y(), close, "y");
        assertEquals(z, drawn.z(), close, "z");
    }
}
