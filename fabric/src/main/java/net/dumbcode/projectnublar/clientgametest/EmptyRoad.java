package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/**
 * The first 90 blocks of the flat road by night, in the level and in its picture from straight
 * above: when the real light of a vehicle has gone, both are as before.
 *
 * <p>The two can differ. The first run of the night scene left a lit patch on a dark road: the game
 * builds a chunk section with the light in one frame and without it in the next, and when both are
 * ready at once, either of them can win. That is chance, so {@link #flash} tries it many times.
 *
 * <p>Each result is a line {@code EMPTY ROAD} in the log, the level and the picture apart. Only
 * when a picture is wrong, a file {@code f43_night_empty_road_...} shows the road before, above,
 * and after.
 */
final class EmptyRoad {
    private static final int CAMERA_BLOCKS_UP = 45;
    private static final double CAMERA_Z = 35;
    private static final int LAST_Z = 90;

    /** The rows of the picture that show the road and nothing of the next one. */
    private static final int TOP_ROW = 110;

    private static final int BOTTOM_ROW = 610;

    /** One block has about 130 pixels in the picture, and light makes it 40 levels brighter. */
    private static final int MOST_CHANGED_PIXELS = 100;

    private static final int SAME_LEVELS = 6;

    private static final int FLASHES = 10;

    /** Longer than a build takes, and shorter than the 20 ticks. */
    private static final int AT_ONCE_TICKS = 5;

    private final VehicleScene scene;
    private final int[] before;

    /** Looks at the road before the first vehicle comes. */
    EmptyRoad(VehicleScene scene) {
        this.scene = scene;
        goToTheStart();
        // As before each later picture: in a regular world the last piece of land comes late.
        scene.context.waitTicks(NightRoads.MENDED_TICKS);
        lookDown();
        this.before = look();
        scene.ownView(CameraType.FIRST_PERSON);
    }

    /** Goes back to the start and requires that the road is as before the first vehicle. */
    void check(String when) {
        goToTheStart();
        this.scene.context.waitTicks(NightRoads.MENDED_TICKS);
        lookDown();
        compare(this.before, when);
    }

    /**
     * Lets the real light of a parked Jeep shine for one or two ticks, again and again, and
     * requires that the road is dark in the end.
     *
     * @param z the place of the Jeep
     */
    void flash(int z) {
        String when = "flash_at_" + z;
        // Nothing else moves or shines, so only the real light can change the picture.
        try (Restore _ = this.scene.setting("headlight_real_light", false);
                Restore _ = this.scene.setting("headlight_soft_light", false);
                Restore _ = this.scene.setting("body_movement", BodySprings.Setting.OFF)) {
            NightVehicle.lit(this.scene, VehicleKind.JEEP, NightRoads.FLAT_X, z + 0.5);
            lookDown();
            int[] dark = look();
            int lit = 0;
            int wrong = 0;
            for (int i = 0; i < FLASHES; i++) {
                try (Restore _ = this.scene.setting("headlight_real_light", true)) {
                    this.scene.context.waitTicks(1 + i % 2);
                    lit += lightInTheLevel().isEmpty() ? 0 : 1;
                }
                this.scene.context.waitTicks(AT_ONCE_TICKS);
                wrong += changedPixels(dark, look()) > MOST_CHANGED_PIXELS ? 1 : 0;
            }
            // With 0 wrong ones this run has not met the fault, and its pass says little.
            Constants.LOG.info(
                    "EMPTY ROAD, {}: after {} of {} flashes the picture was wrong {} ticks later",
                    when,
                    wrong,
                    FLASHES,
                    AT_ONCE_TICKS);
            this.scene.check(lit == FLASHES, when + ": light in only " + lit + " flashes");
            this.scene.context.waitTicks(NightRoads.MENDED_TICKS);
            this.scene.settle();
            compare(dark, when);
        }
    }

    private void goToTheStart() {
        Vec3 start = new Vec3(NightRoads.FLAT_X, VehicleScene.GROUND_Y, NightRoads.START_Z);
        this.scene.stand(start.add(6, 0, 0), start);
        this.scene.settle();
    }

    private void lookDown() {
        double y = VehicleScene.GROUND_Y + CAMERA_BLOCKS_UP;
        Vec3 eye = new Vec3(NightRoads.FLAT_X, y, CAMERA_Z);
        // The least step aside gives the view a direction: high z is at the right.
        this.scene.watch(eye, eye.add(0.01, -CAMERA_BLOCKS_UP, 0));
        this.scene.settle();
    }

    /** Returns the pixels of this moment. */
    private int[] look() {
        int[][] seen = {{}};
        List<CompletableFuture<Void>> open = new ArrayList<>();
        this.scene.context.runOnClient(client -> {
            // The smoke and the tyre marks of a drive last longer than the drive.
            client.particleEngine.clearParticles();
            open.add(VehicleScene.shoot(client, 1, image -> seen[0] = image.getPixels()));
        });
        this.scene.finish(open);
        return seen[0];
    }

    private void compare(int[] wanted, String when) {
        int[] now = look();
        String light = lightInTheLevel();
        int changed = changedPixels(wanted, now);
        Constants.LOG.info(
                "EMPTY ROAD, {}: light in the level: {}; pixels of the picture that differ: {}",
                when,
                light.isEmpty() ? "none" : light,
                changed);
        this.scene.check(
                light.isEmpty(), "Empty road, " + when + ": the level has the light " + light);
        this.scene.check(
                changed <= MOST_CHANGED_PIXELS,
                "Empty road, " + when + ": " + changed + " pixels of the picture differ");
        if (changed > MOST_CHANGED_PIXELS) {
            FrameSheet sheet =
                    new FrameSheet(1, VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
            sheet.add(wanted);
            sheet.add(now);
            sheet.save("f43_night_empty_road_" + when);
        }
    }

    /** Returns the first block light over the road and its place, or an empty text. */
    private String lightInTheLevel() {
        return this.scene.context.computeOnClient(client -> {
            int y = VehicleScene.GROUND_Y;
            for (BlockPos pos : BlockPos.betweenClosed(-20, y, -20, 20, y + 2, LAST_Z)) {
                int light = client.level.getBrightness(LightLayer.BLOCK, pos);
                if (light > 0) {
                    return light + " at " + pos.toShortString();
                }
            }
            return "";
        });
    }

    private static int changedPixels(int[] before, int[] after) {
        int width = VehicleScene.PICTURE_WIDTH;
        require(before.length == after.length, "Two pictures of different sizes");
        int changed = 0;
        for (int i = TOP_ROW * width; i < BOTTOM_ROW * width; i++) {
            changed += isSame(before[i], after[i]) ? 0 : 1;
        }
        return changed;
    }

    private static boolean isSame(int before, int after) {
        return Math.abs(ARGB.red(before) - ARGB.red(after)) <= SAME_LEVELS
                && Math.abs(ARGB.green(before) - ARGB.green(after)) <= SAME_LEVELS
                && Math.abs(ARGB.blue(before) - ARGB.blue(after)) <= SAME_LEVELS;
    }
}
