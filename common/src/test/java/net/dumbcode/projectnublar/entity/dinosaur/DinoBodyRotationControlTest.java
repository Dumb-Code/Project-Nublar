package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The body yaw of a dinosaur against its yaw, on a client with vanilla's own spawn, moves and
 * teleports. The renderer draws a body between the places and the yaws of the last two ticks.
 */
class DinoBodyRotationControlTest {
    private static final float EPSILON = 1.0E-3F;

    /** The most that the head of a dinosaur turns away from its body, in degrees. */
    private static final float HEAD_LIMIT = 2;

    private static final Vec3 START = new Vec3(8.5, 64, 8.5);

    /** The yaw at the spawn: 8 steps of a packet, so its packet holds it exactly. */
    private static final float YAW = 11.25F;

    /** Vanilla interpolates a move over so many ticks. */
    private static final int MOVE_TICKS = 3;

    private BareDinosaur animal;
    private DinoBodyRotationControl control;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void spawnTheAnimal() {
        this.animal = BareDinosaur.make();
        this.animal.putOnClient(BareDinosaur.withoutConstructor(ClientLevel.class));
        this.control = new DinoBodyRotationControl(this.animal);
        this.spawn(START, YAW, YAW);
        this.drawFrame();
    }

    // One tick.

    @Test
    void theBodyIsTheYawInTheSameTick() {
        // The server: no yaw of it is rounded.
        this.animal.level = BareDinosaur.withoutConstructor(ServerLevel.class);
        for (float yaw : new float[] {10, 11, 31, 170, -170, 0}) {
            ((Dinosaur) this.animal).turnTo(yaw);
            this.control.clientTick();
            assertEquals(yaw, this.animal.yBodyRot, "in the tick of the turn");
        }
    }

    @Test
    void aHeadThatTurnsDoesNotTurnAStandingBody() {
        for (int tick = 0; tick < 60; tick++) {
            this.beginTick();
            this.animal.yHeadRot = 100;
            this.control.clientTick();
            assertEquals(YAW, this.animal.yBodyRot, "tick " + tick);
            assertEquals(YAW, this.animal.yBodyRotO, "tick " + tick);
        }
    }

    @Test
    void theHeadStaysInsideItsLimit() {
        for (float head : new float[] {-160, -30, 10, YAW, 12.5F, 60, 190}) {
            this.animal.yHeadRot = head;
            this.control.clientTick();
            float off = Mth.degreesDifference(YAW, this.animal.yHeadRot);
            float wanted = Mth.clamp(Mth.degreesDifference(YAW, head), -HEAD_LIMIT, HEAD_LIMIT);
            assertEquals(wanted, off, EPSILON, "a head that wants to " + head);
        }
    }

    // Moves.

    /**
     * Packets 3 ticks apart, one that comes too early, a blocked step, and a load in the middle.
     */
    @Test
    void onAClientTheBodyYawFollowsTheLerpedYaw() {
        Vec3 place = START;
        float yaw = YAW;
        for (int packet = 0; packet < 12; packet++) {
            boolean isBlocked = packet == 5;
            place = isBlocked ? place : place.add(0.3, 0, 0.2);
            yaw += isBlocked ? 0 : 17;
            this.animal.moveOrInterpolateTo(place, rounded(yaw), 0);
            int ticks = packet == 3 ? 1 : MOVE_TICKS;
            for (int tick = 0; tick < ticks; tick++) {
                this.tickAndCheck("packet " + packet + ", tick " + tick);
            }
            if (packet == 8) {
                this.spawn(place, yaw, 0);
            }
        }
        assertSameYaw(rounded(yaw), this.animal.yBodyRot, "at the end");
    }

    /**
     * A walk ends at 37.9 degrees and its packets say 36.56. When the server sends the exact place
     * and yaw some time later, the animal stands, and its body does not turn. It takes the yaw on
     * its way, and a push of a thousandth of a block turns nothing that shows.
     */
    @Test
    void theExactYawAfterAWalkTurnsNoStandingBody() {
        float yaw = 37.9F;
        Vec3 sent = START.add(0.3, 0, 0.2);
        this.animal.moveOrInterpolateTo(sent, rounded(yaw), 0);
        this.runTicks(MOVE_TICKS);
        assertEquals(36.5625F, this.animal.yBodyRot, "the rounded yaw");

        // A packet of a move has the place in steps of 1/4096 block.
        this.animal.moveOrInterpolateTo(sent.add(1.0E-4, 0, -1.0E-4), yaw, 0);
        for (int tick = 0; tick < 10; tick++) {
            this.runTicks(1);
            assertEquals(36.5625F, this.animal.yBodyRotO, "the yaw before, tick " + tick);
            assertEquals(36.5625F, this.animal.yBodyRot, "the yaw now, tick " + tick);
        }
        assertEquals(yaw, this.animal.getYRot(), EPSILON, "the exact yaw has come");

        this.animal.moveOrInterpolateTo(sent.add(0.001, 0, 0), yaw, 0);
        this.runTicks(MOVE_TICKS);
        double most = Math.toDegrees(0.0012 / this.animal.getBbWidth());
        assertEquals(36.5625F, this.animal.yBodyRot, most, "after a push");

        this.animal.moveOrInterpolateTo(sent.add(0.3, 0, 0.3), yaw, 0);
        this.runTicks(MOVE_TICKS);
        assertEquals(yaw, this.animal.yBodyRot, EPSILON, "after a step");
    }

    /** The seat turns it, also slowly and on the spot. */
    @Test
    void aPassengerTurnsWithItsSeat() {
        this.animal.rides = true;
        for (int tick = 0; tick < 10; tick++) {
            this.beginTick();
            this.animal.setYRot(YAW + tick);
            this.control.clientTick();
            assertEquals(YAW + tick, this.animal.yBodyRot, "tick " + tick);
        }
    }

    private void runTicks(int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            this.clientTick();
            this.drawFrame();
        }
    }

    /** One tick: the two yaws of the body belong to the two places that the frames lie between. */
    private void tickAndCheck(String when) {
        Vec3 placeBefore = this.animal.position();
        float yawBefore = this.animal.getYRot();
        this.clientTick();
        this.drawFrame();
        assertEquals(placeBefore, this.animal.oldPosition(), when);
        assertSameYaw(yawBefore, this.animal.yBodyRotO, when + ": the yaw of the place before");
        assertSameYaw(
                this.animal.getYRot(), this.animal.yBodyRot, when + ": the yaw of the place now");
        assertTrue(Float.isFinite(this.animal.yBodyRot), when);
    }

    // Teleports.

    @Test
    void anAbsoluteTeleport() {
        this.teleport(START.add(20, 0, 5), 100, Set.of());
        this.arrivesFacing(START.add(20, 0, 5), 100);
    }

    @Test
    void aTeleportWithARelativeYaw() {
        this.teleport(START.add(20, 0, 5), 100, Set.of(Relative.Y_ROT));
        this.arrivesFacing(START.add(20, 0, 5), YAW + 100);
    }

    /** Vanilla sets such a one at once, and leaves the two yaws of the body as they were. */
    @Test
    void aTeleportOver64Blocks() {
        for (boolean isRelative : new boolean[] {false, true}) {
            this.spawnTheAnimal();
            Vec3 goal = START.add(0, 0, 100);
            this.teleport(goal, 100, isRelative ? Set.of(Relative.Y_ROT) : Set.of());
            assertEquals(goal, this.animal.position(), "at once");
            this.staysFacing(goal, isRelative ? YAW + 100 : 100);
        }
        // The same by a place that the server corrects.
        this.animal.snapTo(START, -60, 0);
        this.staysFacing(START, -60);
    }

    /** Vanilla gives the body the yaw of the head at a spawn. */
    @Test
    void aSpawnWithAnotherHeadYaw() {
        for (float headYaw : new float[] {-45, 91.40625F}) {
            this.spawn(START, 90, headYaw);
            this.staysFacing(START, 90);
        }
    }

    /** A teleport in the first tick of a step to another place. */
    @Test
    void anInterruptedInterpolation() {
        this.animal.moveOrInterpolateTo(START.add(0.3, 0, 0), 40, 0);
        this.tickAndCheck("the step");
        this.teleport(START.add(20, 0, 5), -80, Set.of());
        this.arrivesFacing(START.add(20, 0, 5), -80);
    }

    private void arrivesFacing(Vec3 goal, float yaw) {
        for (int tick = 0; tick < MOVE_TICKS; tick++) {
            this.tickAndCheck("on its way, tick " + tick);
        }
        this.clientTick();
        this.staysFacing(goal, yaw);
    }

    /** The first frame at a place, before any tick there, and the frames of the ticks after it. */
    private void staysFacing(Vec3 place, float yaw) {
        for (int tick = 0; tick < 10; tick++) {
            this.drawFrame();
            String when = "frame " + tick + " at the new place";
            assertTrue(place.distanceTo(this.animal.position()) < EPSILON, when);
            assertTrue(place.distanceTo(this.animal.oldPosition()) < EPSILON, when);
            assertSameYaw(yaw, this.animal.yBodyRotO, when + ", the yaw before");
            assertSameYaw(yaw, this.animal.yBodyRot, when + ", the yaw now");
            this.clientTick();
        }
    }

    // The client.

    private void spawn(Vec3 place, float yaw, float headYaw) {
        this.animal.recreateFromPacket(
                new ClientboundAddEntityPacket(
                        1,
                        new UUID(1, 1),
                        place.x,
                        place.y,
                        place.z,
                        0,
                        yaw,
                        EntityTypes.PIG,
                        0,
                        Vec3.ZERO,
                        headYaw));
        // As its first tick does.
        this.animal.setOldPosAndRot();
    }

    /** The yaw as the packet of a move holds it. */
    private static float rounded(float yaw) {
        return Mth.unpackDegrees(Mth.packDegrees(yaw));
    }

    /** What the client does with the packet of a teleport. */
    private void teleport(Vec3 place, float yaw, Set<Relative> relatives) {
        try {
            Method set =
                    ClientPacketListener.class.getDeclaredMethod(
                            "setValuesFromPositionPacket",
                            PositionMoveRotation.class,
                            Set.class,
                            Entity.class,
                            boolean.class);
            set.setAccessible(true);
            set.invoke(
                    null,
                    new PositionMoveRotation(place, Vec3.ZERO, yaw, 0),
                    relatives,
                    this.animal,
                    true);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The steps of a client tick that count here, in vanilla's order. */
    private void clientTick() {
        this.beginTick();
        this.animal.getInterpolation().interpolate();
        this.control.clientTick();
    }

    private void beginTick() {
        this.animal.setOldPosAndRot();
        this.animal.yHeadRotO = this.animal.yHeadRot;
        this.animal.yBodyRotO = this.animal.yBodyRot;
    }

    /** What the renderer does with an animal before it reads it. */
    private void drawFrame() {
        DinoBodyRotationControl.follow(this.animal);
    }

    private static void assertSameYaw(float expected, float yaw, String what) {
        assertEquals(0, Mth.degreesDifference(expected, yaw), EPSILON, what);
    }

    /** The level of a client with nothing in it. */
    private static final class ClientLevel extends ServerLevel {
        private ClientLevel() {
            super(null, null, null, null, null, null, false, 0, null, false);
        }

        @Override
        public boolean isClientSide() {
            return true;
        }

        @Override
        public boolean noCollision(@Nullable Entity entity, AABB box) {
            return true;
        }
    }
}
