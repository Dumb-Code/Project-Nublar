package net.dumbcode.projectnublar.clientgametest;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Morph;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.layer.LayerRecolour;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * A hatched clone shows its rolled natural colour (F1.5 Task 8c, D587). One Velociraptor stands
 * side-on, five blocks from the player, in a world frozen before the raptor exists: it never ticks,
 * so every run draws the first frame of its idle animation.
 *
 * <ol>
 *   <li>Unedited, it must match {@code f15_raptor_unedited.png}, which the renderer from before the
 *       recolour drew: an animal with no colour draws as before.
 *   <li>The hatch's rolled colour goes onto its base layer. The pixels of the raptor must change,
 *       and the changed pixels must carry the rolled hue.
 *   <li>The raptor is removed, so the last picture shows which pixels are the raptor's.
 * </ol>
 */
public final class DinosaurRecolourClientGameTest implements FabricClientGameTest {
    private static final String UNEDITED = "f15_raptor_unedited";
    private static final String ROLLED = "f15_raptor_rolled_colour";
    private static final String EMPTY = "f15_raptor_removed";

    /**
     * HSL 19 degrees, 37 %, 20 %: a dark brown inside the female Velociraptor's base palette
     * ({@code velociraptor.json}). A raptor with no gender data is female.
     */
    private static final int ROLLED_RGB = 0x462C20;

    private static final float ROLLED_HUE_DEGREES = 19F;
    private static final float FULL_TURN_DEGREES = 360F;
    private static final float SIDE_ON_YAW = 90F;
    private static final int SETTLE_TICKS = 5;

    /** The raptor and some sky and grass around it, in window pixels. */
    private static final Region RAPTOR = new Region(195, 130, 350, 160);

    /** A pixel differs when one channel moved by at least this, of 255. */
    private static final int MIN_CHANNEL_DIFFERENCE = 16;

    /** The share of the raptor's pixels that the rolled colour must change. */
    private static final double MIN_CHANGED_SHARE = 0.8;

    /** A changed pixel with less chroma than this, of 255, has no hue to read. */
    private static final int MIN_CHROMA = 16;

    private static final float HUE_TOLERANCE_DEGREES = 10F;

    /** The share of the changed pixels with a hue that must carry the rolled hue. */
    private static final double MIN_ON_HUE_SHARE = 0.9;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            photograph(context);
        }
        ClientGameTestScreenshots.reportMismatches(context);
    }

    private static void photograph(ClientGameTestContext context) {
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("weather clear");
            world.getServer().runCommand("tp @p 0.5 -60 -4.5 0 12");
            world.getConnection().waitForChunksDownload();
            // Frozen before the raptor exists, so its animation time stays at its first frame.
            world.getServer().runCommand("tick freeze");
            context.waitFor(client -> client.level.tickRateManager().isFrozen());
            world.getServer()
                    .runCommand(
                            "summon projectnublar:velociraptor 0.5 -60 0.5 "
                                    + "{NoAI:1b,Rotation:["
                                    + SIDE_ON_YAW
                                    + "f,0f]}");
            world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());
            UUID raptor =
                    world.getServer().computeOnServer(server -> onlyRaptor(server.overworld()));
            world.getConnection().waitForChunksRender();
            context.waitTicks(SETTLE_TICKS);
            context.runOnClient(client -> requireSideOn(client, raptor));
            ClientGameTestScreenshots.requireEntityInView(context, raptor, UNEDITED);
            Path unedited =
                    ClientGameTestScreenshots.captureAndCompare(
                            context, UNEDITED, RAPTOR, List.of());

            world.getServer().runOnServer(server -> giveRolledColour(server.overworld(), raptor));
            context.waitFor(client -> hasRolledColour(client, raptor));
            context.waitTicks(SETTLE_TICKS);
            Path rolled = ClientGameTestScreenshots.capture(context, ROLLED);

            // A frozen client does not move an entity, so the raptor is taken out of the world.
            world.getServer().runOnServer(server -> remove(server.overworld(), raptor));
            context.waitFor(client -> client.level.getEntity(raptor) == null);
            context.waitTicks(SETTLE_TICKS);
            Path empty = ClientGameTestScreenshots.capture(context, EMPTY);
            requireRolledHue(unedited, rolled, empty);
        }
    }

    private static UUID onlyRaptor(ServerLevel level) {
        List<? extends Entity> raptors =
                level.getEntities(EntityInit.VELOCIRAPTOR.get(), Entity::isAlive);
        if (raptors.size() != 1) {
            throw new IllegalStateException("Expected 1 velociraptor, found " + raptors.size());
        }
        return raptors.getFirst().getUUID();
    }

    private static void requireSideOn(Minecraft client, UUID id) {
        if (!(client.level.getEntity(id) instanceof Dinosaur raptor)) {
            throw new IllegalStateException("The client has no velociraptor " + id);
        }
        float[] yaws = {
            raptor.getYRot(),
            raptor.yBodyRot,
            raptor.yBodyRotO,
            raptor.getYHeadRot(),
            raptor.yHeadRotO
        };
        for (float yaw : yaws) {
            if (Mth.degreesDifferenceAbs(yaw, SIDE_ON_YAW) > 1F) {
                throw new IllegalStateException("The velociraptor is not side-on: yaw " + yaw);
            }
        }
    }

    /** What a hatch rolls onto the egg's genome: here only the base layer's colour. */
    private static void giveRolledColour(ServerLevel level, UUID id) {
        if (!(level.getEntity(id) instanceof Dinosaur raptor)) {
            throw new IllegalStateException("The server has no velociraptor " + id);
        }
        CloneVariation rolled =
                new CloneVariation(
                        Map.of(),
                        1,
                        Morph.NONE,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of(VariantLayer.ownSet("base"), LayerColour.of(ROLLED_RGB)));
        raptor.setDinoData(raptor.getDinoData().withVariation(rolled));
    }

    private static boolean hasRolledColour(Minecraft client, UUID id) {
        return client.level.getEntity(id) instanceof Dinosaur raptor
                && !raptor.getDinoData().colourOf("base").isUnset();
    }

    private static void remove(ServerLevel level, UUID id) {
        Entity raptor = level.getEntity(id);
        if (raptor == null) {
            throw new IllegalStateException("The server has no velociraptor " + id);
        }
        raptor.discard();
    }

    /**
     * The raptor's pixels are those of the unedited picture that differ from the empty one. At
     * least {@link #MIN_CHANGED_SHARE} of them must differ in the rolled picture, and at least
     * {@link #MIN_ON_HUE_SHARE} of those with a readable hue must be within {@link
     * #HUE_TOLERANCE_DEGREES} of the rolled hue.
     */
    private static void requireRolledHue(Path unedited, Path rolled, Path empty) {
        try (NativeImage before = read(unedited);
                NativeImage after = read(rolled);
                NativeImage scene = read(empty)) {
            int raptorPixels = 0;
            int changed = 0;
            int withHue = 0;
            int onHue = 0;
            for (int y = RAPTOR.y(); y < RAPTOR.y() + RAPTOR.height(); y++) {
                for (int x = RAPTOR.x(); x < RAPTOR.x() + RAPTOR.width(); x++) {
                    int pixel = after.getPixel(x, y);
                    if (!differs(before.getPixel(x, y), scene.getPixel(x, y))) {
                        continue;
                    }
                    raptorPixels++;
                    if (!differs(pixel, before.getPixel(x, y))) {
                        continue;
                    }
                    changed++;
                    if (chroma(pixel) >= MIN_CHROMA) {
                        withHue++;
                        if (isOnRolledHue(pixel)) {
                            onHue++;
                        }
                    }
                }
            }
            String counts =
                    raptorPixels
                            + " raptor pixels, "
                            + changed
                            + " changed, "
                            + withHue
                            + " with a hue, "
                            + onHue
                            + " on the rolled hue";
            if (raptorPixels == 0
                    || changed < raptorPixels * MIN_CHANGED_SHARE
                    || withHue == 0
                    || onHue < withHue * MIN_ON_HUE_SHARE) {
                throw new IllegalStateException("The rolled colour does not show: " + counts);
            }
            Constants.LOG.info("Rolled colour check: {}", counts);
        }
    }

    private static boolean differs(int first, int second) {
        return Math.abs(ARGB.red(first) - ARGB.red(second)) >= MIN_CHANNEL_DIFFERENCE
                || Math.abs(ARGB.green(first) - ARGB.green(second)) >= MIN_CHANNEL_DIFFERENCE
                || Math.abs(ARGB.blue(first) - ARGB.blue(second)) >= MIN_CHANNEL_DIFFERENCE;
    }

    private static int chroma(int pixel) {
        int high = Math.max(ARGB.red(pixel), Math.max(ARGB.green(pixel), ARGB.blue(pixel)));
        int low = Math.min(ARGB.red(pixel), Math.min(ARGB.green(pixel), ARGB.blue(pixel)));
        return high - low;
    }

    private static boolean isOnRolledHue(int pixel) {
        float hue = LayerRecolour.hueOf(pixel) * FULL_TURN_DEGREES;
        return Mth.degreesDifferenceAbs(hue, ROLLED_HUE_DEGREES) <= HUE_TOLERANCE_DEGREES;
    }

    private static NativeImage read(Path file) {
        try (InputStream stream = Files.newInputStream(file)) {
            return NativeImage.read(stream);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }
}
