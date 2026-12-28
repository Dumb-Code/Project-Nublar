package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The strip of the winch cable between its two ends, and where the far end is. */
class WinchRopeLayerTest {
    private static final float EXACT = 1.0E-5F;

    /** Light 3 from blocks and 15 from the sky at the winch, 7 and 0 at the hook. */
    private static final int LIGHT_AT_WINCH = 3 << 4 | 15 << 20;

    private static final int LIGHT_AT_HOOK = 7 << 4;

    /** 25 pairs of corners go there and 25 come back. */
    @Test
    void theCableGoesFromTheWinchToTheHookAndBack() {
        Corners corners = draw(new Vector3f(0.0F, 0.8F, 2.8F), new Vector3f(0.0F, 3.8F, 6.8F));
        assertEquals(100, corners.places.size());
        assertMiddle(0.0F, 0.8F, 2.8F, corners, 0);
        assertMiddle(0.0F, 2.3F, 4.8F, corners, 24);
        assertMiddle(0.0F, 3.8F, 6.8F, corners, 48);
        assertMiddle(0.0F, 3.8F, 6.8F, corners, 50);
        assertMiddle(0.0F, 0.8F, 2.8F, corners, 98);
    }

    /** Along z the one strip is 0.05 wide in x and the other one 0.05 high; both lean. */
    @Test
    void theCableHasAWidthFromEachSide() {
        Corners corners = draw(new Vector3f(), new Vector3f(0.0F, 0.0F, 8.0F));
        Vector3f there = width(corners, 0);
        assertEquals(0.05F, Math.abs(there.x), EXACT);
        assertEquals(0.05F, Math.abs(there.y), EXACT);
        Vector3f back = width(corners, 50);
        assertEquals(0.05F, Math.abs(back.x), EXACT);
        assertEquals(0.05F, Math.abs(back.y), EXACT);
        assertTrue(there.x * there.y * back.x * back.y < 0.0F, "the two strips cross");
    }

    @Test
    void aCableStraightUpIsNoFault() {
        Corners corners = draw(new Vector3f(), new Vector3f(0.0F, 9.0F, 0.0F));
        for (Vector3f corner : corners.places) {
            assertTrue(corner.isFinite(), "corner " + corner);
        }
    }

    @Test
    void theCableIsSteelGreyWithDarkTurnsAndTakesTheLightOfBothEnds() {
        Corners corners = draw(new Vector3f(), new Vector3f(0.0F, 0.0F, 8.0F));
        assertEquals(0xFF5A5F66, corners.colours.get(2));
        assertEquals(0xFF3F4247, corners.colours.getFirst());
        assertEquals(LIGHT_AT_WINCH, corners.lights.getFirst());
        assertEquals(LIGHT_AT_HOOK, corners.lights.get(48));
        // Half of the way: 5 from blocks, and 7 of 7.5 from the sky.
        assertEquals(5 << 4 | 7 << 20, corners.lights.get(24));
    }

    /** The hand moves with its player, so the cable follows it in each frame. */
    @Test
    void theCableEndsInTheHoldersHand() throws ReflectiveOperationException {
        Holder holder = holder();
        Vec3 hook = new Vec3(9.0, 65.0, 9.0);
        assertEquals(new Vec3(3.25, 65.0, 4.0), WinchRopeLayer.cableEnd(holder, null, 0.25F));
        assertEquals(new Vec3(3.75, 65.0, 4.0), WinchRopeLayer.cableEnd(holder, hook, 0.75F));
    }

    @Test
    void withNoHolderItEndsAtTheHook() {
        Vec3 hook = new Vec3(9.0, 65.0, 9.0);
        assertEquals(hook, WinchRopeLayer.cableEnd(null, hook, 0.5F));
        assertNull(WinchRopeLayer.cableEnd(null, null, 0.5F), "the hook is on the bumper");
    }

    /** Returns a player made with no constructor call, because a unit test has no level. */
    private static Holder holder() throws ReflectiveOperationException {
        TestBootstrap.ensure();
        // By name, because javac warns on a direct use of Unsafe.
        Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
        Field unsafe = unsafeType.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return (Holder)
                unsafeType
                        .getMethod("allocateInstance", Class.class)
                        .invoke(unsafe.get(null), Holder.class);
    }

    /** A player whose hand goes one block to the east in a tick. */
    private static final class Holder extends Player {
        private Holder(Level level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        public Vec3 getRopeHoldPosition(float partialTick) {
            return new Vec3(3.0 + partialTick, 65.0, 4.0);
        }

        @Override
        public GameType gameMode() {
            return GameType.SURVIVAL;
        }
    }

    private static Corners draw(Vector3f from, Vector3f to) {
        Corners corners = new Corners();
        new WinchRopeLayer.Rope(from, to, LIGHT_AT_WINCH, LIGHT_AT_HOOK)
                .render(new PoseStack().last(), corners);
        return corners;
    }

    private static void assertMiddle(float x, float y, float z, Corners corners, int pair) {
        Vector3f middle =
                new Vector3f(corners.places.get(pair)).add(corners.places.get(pair + 1)).mul(0.5F);
        assertEquals(x, middle.x, EXACT);
        assertEquals(y, middle.y, EXACT);
        assertEquals(z, middle.z, EXACT);
    }

    private static Vector3f width(Corners corners, int pair) {
        return new Vector3f(corners.places.get(pair + 1)).sub(corners.places.get(pair));
    }

    /** Keeps what is drawn. */
    private static final class Corners implements VertexConsumer {
        private final List<Vector3f> places = new ArrayList<>();
        private final List<Integer> colours = new ArrayList<>();
        private final List<Integer> lights = new ArrayList<>();

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            places.add(new Vector3f(x, y, z));
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor(a << 24 | r << 16 | g << 8 | b);
        }

        @Override
        public VertexConsumer setColor(int color) {
            colours.add(color);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            lights.add(u & 0xFFFF | v << 16);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
