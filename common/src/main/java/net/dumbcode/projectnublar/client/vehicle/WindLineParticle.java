package net.dumbcode.projectnublar.client.vehicle;

import java.util.Objects;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A short line of wind beside a vehicle in a slipstream. It lies along the way that it flies, which
 * is the axis of the car, and turns about that axis to the camera, so it shows from every side.
 */
final class WindLineParticle extends VehicleParticle {
    private static final float SHORTEST = 1.0E-4F;

    // Reused in each frame.
    private final Vector3f along = new Vector3f();
    private final Vector3f toCamera = new Vector3f();
    private final Matrix3f axes = new Matrix3f();
    private final Quaternionf turn = new Quaternionf();

    private WindLineParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            VehicleParticleOptions options,
            TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite, options.argb(), options.sizeBlocks(), options.lifeTicks());
        hasPhysics = false;
    }

    @Override
    protected void draw(QuadParticleRenderState state, Camera camera, float partialTick) {
        Vec3 eye = camera.position();
        toCamera.set(
                eye.x - Mth.lerp(partialTick, xo, x),
                eye.y - Mth.lerp(partialTick, yo, y),
                eye.z - Mth.lerp(partialTick, zo, z));
        turnTo(along.set(xd, yd, zd), toCamera, axes, turn);
        extractRotatedQuad(state, camera, turn, partialTick);
    }

    /**
     * Finds the turn of a picture whose lower side lies along a line, and whose face looks to the
     * camera as far as the line lets it.
     *
     * @param along the way of the line, of any length; it changes
     * @param toCamera the way from the line to the camera; it changes
     * @param axes takes the sides of the picture and its face
     * @param out takes the turn
     * @return {@code out}
     */
    static Quaternionf turnTo(Vector3f along, Vector3f toCamera, Matrix3f axes, Quaternionf out) {
        if (along.lengthSquared() < SHORTEST * SHORTEST) {
            along.set(1.0F, 0.0F, 0.0F);
        }
        along.normalize();
        toCamera.fma(-along.dot(toCamera), along);
        if (toCamera.lengthSquared() < SHORTEST * SHORTEST) {
            // The camera looks along the line, which is then a point.
            along.orthogonalizeUnit(along, toCamera);
        }
        axes.setColumn(0, along).setColumn(2, toCamera.normalize());
        axes.setColumn(1, toCamera.cross(along));
        return out.setFromNormalized(axes);
    }

    /**
     * Makes lines that fly with the speed that the caller gives.
     *
     * @param sprites the picture of a line from its left side to its right side
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<VehicleParticleOptions> {
        /** Binds the picture. */
        Provider {
            Objects.requireNonNull(sprites, "sprites");
        }

        @Override
        public WindLineParticle createParticle(
                VehicleParticleOptions options,
                ClientLevel level,
                double x,
                double y,
                double z,
                double speedX,
                double speedY,
                double speedZ,
                RandomSource random) {
            WindLineParticle line =
                    new WindLineParticle(level, x, y, z, options, sprites.get(random));
            line.setParticleSpeed(speedX, speedY, speedZ);
            return line;
        }
    }
}
