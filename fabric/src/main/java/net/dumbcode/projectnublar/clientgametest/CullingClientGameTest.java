package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.Pictures.Pixel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * Two dinosaurs that vanilla would not draw (F2.1). Each is in the count of drawn entities, and the
 * picture changes when it goes away.
 *
 * <ul>
 *   <li>{@code f21_culling_neck}: the head and the neck of an adult Brachiosaurus against the sky.
 *       Its hitbox, at the body, is out of the picture on the right.
 *   <li>{@code f21_culling_neck_gone}: the same view with no animal, only sky and grass.
 *   <li>{@code f21_hatchling_30_blocks}: a Velociraptor hatchling, 17 cm high, stands on the grass
 *       30 blocks away, small in the middle of the picture. Vanilla's rule stopped at 6 blocks.
 *   <li>{@code f21_hatchling_30_blocks_enlarged}: the middle of that picture, each pixel 8 times as
 *       large: the outline of a small dinosaur, dark against the grass or the sky.
 * </ul>
 */
public final class CullingClientGameTest implements FabricClientGameTest {
    private static final Vec3 BRACHIOSAURUS = new Vec3(0.5, GROUND_Y, 12.5);

    /** The eye and what it looks at, from the feet of the animal, which looks to higher x. */
    private static final Vec3 NECK_EYE = new Vec3(3.3, 11, -6);

    private static final Vec3 BEFORE_NECK = new Vec3(4.9, 11, 0);

    private static final Vec3 HATCHLING = new Vec3(60.5, GROUND_Y, 40.5);
    private static final double HATCHLING_DISTANCE = 30;
    private static final double HATCHLING_EYE_HEIGHT = 1.5;

    /** The least part of the picture that the neck covers. */
    private static final double NECK_SHARE = 0.03;

    private static final int HATCHLING_PIXELS = 20;
    private static final int CROP_WIDTH = 160;
    private static final int CROP_HEIGHT = 90;
    private static final int ENLARGED = 8;
    private static final int SETTLE_TICKS = 20;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(CullingClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                aNeckInViewIsDrawn(scene);
                aHatchlingIsDrawnAtThirtyBlocks(scene);
            }
        }
    }

    private static void aNeckInViewIsDrawn(AnimalScene scene) {
        UUID id = spawnStill(scene, EntityInit.BRACHIOSAURUS.get(), 1, BRACHIOSAURUS);
        scene.lookFrom(BRACHIOSAURUS.add(NECK_EYE), BRACHIOSAURUS.add(BEFORE_NECK));
        Path with = scene.capture("f21_culling_neck");
        int drawn = scene.drawnEntities();
        require(!scene.isHitboxInView(id), "The hitbox is in view: this shows nothing");
        scene.discard(id);
        Path without = scene.capture("f21_culling_neck_gone");
        requireOneLess(drawn, scene.drawnEntities(), "Brachiosaurus");
        int changed = changed(with, without, 1);
        double share = (double) changed / (AnimalScene.PICTURE_WIDTH * AnimalScene.PICTURE_HEIGHT);
        require(share > NECK_SHARE, "The neck covers only " + share + " of the picture");
    }

    private static void aHatchlingIsDrawnAtThirtyBlocks(AnimalScene scene) {
        UUID id = spawnStill(scene, EntityInit.VELOCIRAPTOR.get(), 0, HATCHLING);
        double height = scene.onClient(id, animal -> (double) animal.bodyBox().height());
        Vec3 middle = HATCHLING.add(0, height / 2, 0);
        double back =
                Math.sqrt(
                        HATCHLING_DISTANCE * HATCHLING_DISTANCE
                                - HATCHLING_EYE_HEIGHT * HATCHLING_EYE_HEIGHT);
        Vec3 eye = middle.add(0, HATCHLING_EYE_HEIGHT, -back);
        scene.lookFrom(eye, middle);
        Path with = scene.capture("f21_hatchling_30_blocks");
        int drawn = scene.drawnEntities();
        BufferedImage picture = Pictures.read(with);
        BufferedImage crop =
                picture.getSubimage(
                        (picture.getWidth() - CROP_WIDTH) / 2,
                        (picture.getHeight() - CROP_HEIGHT) / 2,
                        CROP_WIDTH,
                        CROP_HEIGHT);
        PictureSheet.beside(with, "f21_hatchling_30_blocks_enlarged", enlarged(crop));
        scene.discard(id);
        Path without = scene.capture("f21_hatchling_30_blocks_gone");
        requireOneLess(drawn, scene.drawnEntities(), "Velociraptor hatchling");
        int changed = changed(with, without, (double) CROP_WIDTH / picture.getWidth());
        require(changed >= HATCHLING_PIXELS, "The hatchling covers only " + changed + " pixels");
    }

    /** An animal with no AI: it stands where it is and looks to higher x. */
    private static UUID spawnStill(
            AnimalScene scene, EntityType<? extends Dinosaur> type, double fraction, Vec3 feet) {
        // The camera goes there first: a client gets no animal from far away.
        scene.lookFrom(feet.add(0, 5, -10), feet);
        UUID id = scene.spawn(type, fraction, feet, EAST);
        scene.runOnServer(id, animal -> animal.setNoAi(true));
        TestSpecies.keepMainIdle(scene.context);
        scene.context.waitTicks(SETTLE_TICKS);
        return id;
    }

    private static void requireOneLess(int with, int without, String what) {
        require(
                with - without == 1,
                what + ": " + with + " entities drawn with it and " + without + " without it");
    }

    /** Returns how many pixels in the middle of the two pictures are not the same. */
    private static int changed(Path with, Path without, double share) {
        BufferedImage before = Pictures.read(without);
        Pictures.PixelBox middle = Pictures.middle(before, share);
        List<Pixel> changed = Pictures.changedPixels(before, Pictures.read(with));
        int count = 0;
        for (Pixel pixel : changed) {
            if (middle.contains(pixel)) {
                count++;
            }
        }
        return count;
    }

    private static BufferedImage enlarged(BufferedImage image) {
        BufferedImage large =
                new BufferedImage(
                        image.getWidth() * ENLARGED,
                        image.getHeight() * ENLARGED,
                        BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < large.getHeight(); y++) {
            for (int x = 0; x < large.getWidth(); x++) {
                large.setRGB(x, y, image.getRGB(x / ENLARGED, y / ENLARGED));
            }
        }
        return large;
    }
}
