package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One particle as the game draws it at a moment: the particle draws itself once more, into a
 * collector. So a puff that is born in the middle of a tick is not here before that moment. A
 * particle in this list can still be out of the picture. Client thread only.
 *
 * @param particle the particle itself, to find it again in a later tick
 * @param age its age in ticks; 0 = it was born in the running tick
 * @param place the middle of its picture
 * @param width the width of its picture in blocks
 * @param argb its colour with its opacity in the high byte
 */
record DrawnPuff(SingleQuadParticle particle, int age, Vec3 place, double width, int argb) {
    /** The puffs of tyres, landings and exhausts. */
    static final String SMOKE = "SmokeParticle";

    static final String SPARK = "SparkParticle";
    static final String TYRE_MARK = "TyreMarkParticle";

    private static final int RGB = 0xFFFFFF;

    /** A puff that shows first nearer to the opening of the exhaust than this comes out of it. */
    private static final double FROM_EXHAUST = 0.3;

    /** A tick is cut into so many moments to find the first one in which a particle shows. */
    private static final int MOMENTS = 20;

    /**
     * Returns the live particles of a class.
     *
     * @param kind the simple name of the class
     */
    static List<SingleQuadParticle> living(Minecraft client, String kind) {
        List<SingleQuadParticle> found = new ArrayList<>();
        Map<?, ?> groups =
                (Map<?, ?>)
                        VehicleProbe.field(
                                ParticleEngine.class, "particles", client.particleEngine);
        for (Object group : groups.values()) {
            var particles =
                    (Collection<?>) VehicleProbe.field(ParticleGroup.class, "particles", group);
            for (Object particle : particles) {
                if (particle instanceof SingleQuadParticle quad
                        && quad.getClass().getSimpleName().equals(kind)) {
                    found.add(quad);
                }
            }
        }
        return found;
    }

    /** Returns what the game draws of the particles of a class at a part of the running tick. */
    static List<DrawnPuff> all(Minecraft client, String kind, float partialTick) {
        List<DrawnPuff> drawn = new ArrayList<>();
        for (SingleQuadParticle particle : living(client, kind)) {
            DrawnPuff puff = at(client, particle, partialTick);
            if (puff != null) {
                drawn.add(puff);
            }
        }
        return drawn;
    }

    /** Returns the particles of a class that were born in the running tick. */
    static List<SingleQuadParticle> born(Minecraft client, String kind) {
        return living(client, kind).stream().filter(particle -> age(particle) == 0).toList();
    }

    /** Returns the puffs that came out of the exhaust in the running tick, and not from a tyre. */
    static List<SingleQuadParticle> fromExhaust(VehicleRun.Moment now) {
        return born(now.client(), SMOKE).stream()
                .filter(puff -> {
                    float moment = firstMoment(now.client(), puff);
                    DrawnPuff first = at(now.client(), puff, moment);
                    Vec3 middle = VehicleRun.drawn(now.car(), now.car().spec().exhaust(), moment);
                    return first != null && first.place().closerThan(middle, FROM_EXHAUST);
                })
                .toList();
    }

    /** Returns the first part of the running tick in which a new particle shows, above 0. */
    static float firstMoment(Minecraft client, SingleQuadParticle particle) {
        for (int moment = 1; moment < MOMENTS; moment++) {
            float partialTick = (float) moment / MOMENTS;
            if (at(client, particle, partialTick) != null) {
                return partialTick;
            }
        }
        return 1;
    }

    /** Returns how a particle is drawn at a part of the running tick, or null when it is not. */
    static @Nullable DrawnPuff at(
            Minecraft client, SingleQuadParticle particle, float partialTick) {
        Camera camera = client.gameRenderer.mainCamera();
        Recorder recorder = new Recorder();
        particle.extract(recorder, camera, partialTick);
        if (!recorder.isDrawn) {
            return null;
        }
        return new DrawnPuff(
                particle,
                age(particle),
                camera.position().add(recorder.x, recorder.y, recorder.z),
                2.0 * recorder.scale,
                recorder.argb);
    }

    private static int age(SingleQuadParticle particle) {
        return (int) VehicleProbe.field(Particle.class, "age", particle);
    }

    /** Returns its colour with no opacity. */
    int rgb() {
        return this.argb & RGB;
    }

    /** Keeps the one picture that a particle draws. */
    private static final class Recorder extends QuadParticleRenderState {
        private boolean isDrawn;
        private float x;
        private float y;
        private float z;
        private float scale;
        private int argb;

        @Override
        @SuppressWarnings("checkstyle:parameternumber")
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
                int colour,
                int light) {
            this.isDrawn = true;
            this.x = x;
            this.y = y;
            this.z = z;
            this.scale = scale;
            this.argb = colour;
        }
    }
}
