package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.client.vehicle.BodyMotion;
import net.dumbcode.projectnublar.client.vehicle.VehicleClientState;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Reads what the client keeps to itself: how the body of a vehicle stands, and the live particles.
 * Client thread only.
 */
final class VehicleProbe {
    private VehicleProbe() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns how the body of a vehicle stands now.
     *
     * @param vehicle a vehicle of the client's level
     * @param partialTick the part of the running tick, 0 to 1
     */
    static Stance stance(VehicleEntity vehicle, float partialTick) {
        Object pose =
                call(
                        BodyMotion.class,
                        VehicleClientState.of(vehicle).body,
                        "drawnPose",
                        new Class<?>[] {float.class},
                        partialTick);
        double[] wheels = new double[vehicle.spec().wheelCount()];
        for (int wheel = 0; wheel < wheels.length; wheel++) {
            wheels[wheel] =
                    (double)
                            call(pose.getClass(), pose, "wheel", new Class<?>[] {int.class}, wheel);
        }
        return new Stance(
                Math.toDegrees(number(pose, "groundPitch")),
                Math.toDegrees(number(pose, "bodyPitch")),
                Math.toDegrees(number(pose, "bodyRoll")),
                number(pose, "height"),
                List.of(box(wheels)),
                new Matrix4f((Matrix4f) call(pose.getClass(), pose, "ground", NONE)),
                new Matrix4f((Matrix4f) field(pose.getClass(), "body", pose)));
    }

    private static final Class<?>[] NONE = {};

    private static double number(Object pose, String name) {
        return (double) call(pose.getClass(), pose, name, NONE);
    }

    private static Double[] box(double[] values) {
        Double[] boxed = new Double[values.length];
        for (int i = 0; i < values.length; i++) {
            boxed[i] = values[i];
        }
        return boxed;
    }

    /** Returns every particle that lives now or shows from the next tick on. */
    static List<Puff> particles(Minecraft client, float partialTick) {
        List<Puff> found = new ArrayList<>();
        Map<?, ?> groups =
                (Map<?, ?>) field(ParticleEngine.class, "particles", client.particleEngine);
        for (Object group : groups.values()) {
            add(found, (Collection<?>) field(ParticleGroup.class, "particles", group), partialTick);
        }
        add(
                found,
                (Collection<?>)
                        field(ParticleEngine.class, "particlesToAdd", client.particleEngine),
                partialTick);
        return found;
    }

    private static void add(List<Puff> found, Collection<?> particles, float partialTick) {
        for (Object particle : particles) {
            boolean isQuad = particle instanceof SingleQuadParticle;
            found.add(
                    new Puff(
                            particle.getClass().getSimpleName(),
                            new Vec3(at(particle, "xo"), at(particle, "yo"), at(particle, "zo")),
                            new Vec3(at(particle, "x"), at(particle, "y"), at(particle, "z")),
                            (int) field(Particle.class, "age", particle),
                            isQuad
                                    ? 2 * ((SingleQuadParticle) particle).getQuadSize(partialTick)
                                    : 0,
                            isQuad
                                    ? (float) field(SingleQuadParticle.class, "alpha", particle)
                                    : 1));
        }
    }

    private static double at(Object particle, String name) {
        return (double) field(Particle.class, name, particle);
    }

    /** Returns the value of a field that no other class may read. */
    static Object field(Class<?> owner, String name, Object holder) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(holder);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot read " + owner + "." + name, failure);
        }
    }

    /** Calls a method that no other class may call. */
    static Object call(
            Class<?> owner, Object holder, String name, Class<?>[] types, Object... values) {
        try {
            Method method = owner.getDeclaredMethod(name, types);
            method.setAccessible(true);
            return method.invoke(holder, values);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot call " + owner + "." + name, failure);
        }
    }

    /**
     * How the body of a vehicle stands, as the renderer gets it.
     *
     * @param groundPitch the pitch of the model without the springs, in degrees; above 0 nose up
     * @param bodyPitch the pitch of the body on its springs, in degrees; above 0 nose up
     * @param bodyRoll the roll of the body on its springs, in degrees; above 0 it leans to the left
     * @param height the blocks that the model stands above the vehicle's place
     * @param wheels the blocks that each wheel stands above its place in the tilted model
     * @param ground the move of the model without the springs: x right, y up, z to the rear
     * @param body the same with the springs
     */
    record Stance(
            double groundPitch,
            double bodyPitch,
            double bodyRoll,
            double height,
            List<Double> wheels,
            Matrix4fc ground,
            Matrix4fc body) {
        /**
         * Returns where a point of the body is drawn, from the vehicle's place: ahead, left, up.
         */
        VehicleSpec.Point ofBody(VehicleSpec.Point point) {
            return move(this.body, point);
        }

        /** As {@link #ofBody}, for a point that does not feel the springs. */
        VehicleSpec.Point ofGround(VehicleSpec.Point point) {
            return move(this.ground, point);
        }

        private static VehicleSpec.Point move(Matrix4fc turn, VehicleSpec.Point point) {
            Vector3f moved =
                    turn.transformPosition(
                            (float) -point.left(),
                            (float) point.up(),
                            (float) -point.forward(),
                            new Vector3f());
            return new VehicleSpec.Point(-moved.z, -moved.x, moved.y);
        }
    }

    /**
     * One particle.
     *
     * @param kind the simple name of its class
     * @param from its place at the begin of the running tick
     * @param to its place at the end of the running tick
     * @param age its age in ticks
     * @param width the width of its picture in blocks, 0 when it has none
     * @param alpha its opacity in the last frame, 0 to 1
     */
    record Puff(String kind, Vec3 from, Vec3 to, int age, double width, float alpha) {
        /** Returns where it is drawn at a part of the running tick. */
        Vec3 at(double partialTick) {
            return this.from.lerp(this.to, partialTick);
        }
    }
}
