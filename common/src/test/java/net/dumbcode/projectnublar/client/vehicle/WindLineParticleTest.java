package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** How a line of wind lies in the world and shows to the camera. */
class WindLineParticleTest {
    private static final double CLOSE = 1.0E-4;

    @Test
    void aLineLiesAlongItsWayAndLooksToTheCamera() {
        // The line flies to −x. The camera is above it and to the south.
        Quaternionf turn = turnTo(new Vector3f(-0.3F, 0, 0), new Vector3f(2.0F, 3.0F, 4.0F));
        Vector3f along = turn.transform(new Vector3f(1, 0, 0));
        Vector3f face = turn.transform(new Vector3f(0, 0, 1));
        assertEquals(-1.0, along.x, CLOSE);
        assertEquals(0.0, face.x, CLOSE);
        assertEquals(0.6, face.y, CLOSE);
        assertEquals(0.8, face.z, CLOSE);
    }

    @Test
    void aLineShowsFromEverySide() {
        for (int angle = 0; angle < 360; angle += 15) {
            float turned = (float) Math.toRadians(angle);
            Vector3f camera = new Vector3f(1.0F, 0.0F, 5.0F).rotateX(turned);
            Quaternionf turn = turnTo(new Vector3f(0.2F, 0.0F, 0.0F), new Vector3f(camera));
            Vector3f face = turn.transform(new Vector3f(0, 0, 1));
            assertTrue(face.dot(camera) > 4.9F, "angle " + angle);
        }
    }

    @Test
    void aLineToTheCameraAndOneWithNoWayDoNotBreakThePicture() {
        assertUnit(turnTo(new Vector3f(1, 0, 0), new Vector3f(3, 0, 0)));
        assertUnit(turnTo(new Vector3f(0, 1, 0), new Vector3f(0, -2, 0)));
        assertUnit(turnTo(new Vector3f(), new Vector3f(1, 2, 3)));
        assertUnit(turnTo(new Vector3f(), new Vector3f()));
    }

    private static Quaternionf turnTo(Vector3f along, Vector3f toCamera) {
        return WindLineParticle.turnTo(along, toCamera, new Matrix3f(), new Quaternionf());
    }

    private static void assertUnit(Quaternionf turn) {
        assertEquals(1.0, turn.lengthSquared(), CLOSE);
    }
}
