package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps rain and snow out of the vehicles that have a closed roof. The game lets them fall in each
 * block column down to its highest block, and it knows no vehicle there. The mixins of the weather
 * ask this class for each column.
 *
 * <p>Only the picture changes: for the server a rider under a roof is still in the rain, and the
 * rain sounds as it does under the open sky.
 *
 * <p>Client thread only.
 */
public final class RoofCover {
    /** No vehicle has its roof farther from its own place than this, in blocks. */
    private static final double VEHICLE_REACH = 12.0;

    private static final EntityTypeTest<Entity, VehicleEntity> VEHICLES =
            EntityTypeTest.forClass(VehicleEntity.class);

    /** The vehicles of {@link #frame} while it runs; empty at any other time. */
    private static final List<VehicleEntity> FOUND = new ArrayList<>();

    /** The roofs of the last frame are the first {@link #count}; the others are for later ones. */
    private static final List<Roof> ROOFS = new ArrayList<>();

    private static int count;

    /** Lets it rain into every vehicle. For the client tests, which look at the difference. */
    public static boolean offForTests;

    private RoofCover() {
        throw new AssertionError("No instances");
    }

    /** One closed roof and where it is. It is used again in each frame. */
    private static final class Roof {
        private final RoofShape shape = new RoofShape();
        private double x;
        private double z;

        /** The first block height at which nothing of the roof is. */
        private int top;
    }

    /**
     * Finds the closed roofs near the camera, as this frame draws them. Runs once per frame, before
     * the game asks for the columns.
     *
     * @param level the level of the client
     * @param camera the place of the camera
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static void frame(ClientLevel level, Vec3 camera, float partialTick) {
        count = 0;
        if (offForTests || level.getRainLevel(partialTick) <= 0.0F) {
            return;
        }
        double reach = Minecraft.getInstance().options.weatherRadius().get() + VEHICLE_REACH;
        level.getEntities(
                VEHICLES,
                AABB.ofSize(camera, 2.0 * reach, 2.0 * reach, 2.0 * reach),
                VehicleEntity::coversRiders,
                FOUND);
        for (int i = 0; i < FOUND.size(); i++) {
            add(FOUND.get(i), partialTick);
        }
        FOUND.clear();
    }

    private static void add(VehicleEntity vehicle, float partialTick) {
        if (count == ROOFS.size()) {
            ROOFS.add(new Roof());
        }
        Roof roof = ROOFS.get(count);
        BodyMotion.Pose pose = VehicleClientState.of(vehicle).body.pose(partialTick);
        float yaw = vehicle.getYRot(partialTick);
        if (roof.shape.take(vehicle.kind(), vehicle.variation(), vehicle.parts(), pose, yaw)) {
            roof.x = Mth.lerp(partialTick, vehicle.xOld, vehicle.getX());
            roof.z = Mth.lerp(partialTick, vehicle.zOld, vehicle.getZ());
            double y = Mth.lerp(partialTick, vehicle.yOld, vehicle.getY());
            roof.top = Mth.ceil(y + roof.shape.top());
            count++;
        }
    }

    /**
     * Returns the height at which the rain or the snow of a column ends: on the highest roof of a
     * vehicle that covers it, or where the game lets it end when that is higher.
     *
     * @param height the height of the game: the first one above the highest block
     * @param x the column
     * @param z the column
     */
    public static int raise(int height, int x, int z) {
        int raised = height;
        for (int i = 0; i < count; i++) {
            Roof roof = ROOFS.get(i);
            if (roof.top > raised && roof.shape.covers(x + 0.5 - roof.x, z + 0.5 - roof.z)) {
                raised = roof.top;
            }
        }
        return raised;
    }

    /**
     * Returns whether the ground of a column is below the closed roof of a vehicle, so that no drop
     * splashes on it.
     *
     * @param height the height of the ground, as for {@link #raise}
     * @param x the column
     * @param z the column
     */
    public static boolean isUnder(int height, int x, int z) {
        return raise(height, x, z) > height;
    }
}
