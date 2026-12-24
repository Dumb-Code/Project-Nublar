package net.dumbcode.projectnublar.clientgametest;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * The scene of the recolour client GameTests (F1.5 Task 8c): one Velociraptor side-on, five blocks
 * from the player, in a world frozen before the raptor exists, so every run draws the first frame
 * of its idle animation. The hatch's rolled colour goes onto every colour layer. The last picture
 * shows the scene after the raptor is removed. The checks count only the raptor's body pixels
 * ({@link #body}). Before each picture the raptor draws the finished skin of its colours, in one
 * pass with vanilla's own render type ({@link #requireOnePass}).
 *
 * <p>Close-ups ({@link #closeUps}) look at the head, with its fixed eyes and teeth, and at the
 * flank and belly, from about a block and a half, for a person or an agent to judge.
 */
final class RaptorRecolourScene {
    /** The raptor and some sky and grass around it, in window pixels. */
    static final Region RAPTOR = new Region(195, 130, 350, 160);

    private static final float FULL_TURN_DEGREES = 360F;
    private static final int SETTLE_TICKS = 5;

    /** The skins of a frame are made one by one, and the game first reads their layer files. */
    private static final int SKIN_TIMEOUT_TICKS = 200;

    /** A pixel differs when one channel moved by at least this, of 255. */
    private static final int MIN_CHANNEL_DIFFERENCE = 16;

    /** A changed pixel with less chroma than this, of 255, has no hue to read. */
    private static final int MIN_CHROMA = 16;

    /**
     * A body pixel whose brightest channel is below this, of 255, in the unedited picture is too
     * dark to measure a change: a new colour moves it by fewer than {@link #MIN_CHANNEL_DIFFERENCE}
     * levels. Under the MakeUp pack the shaded side went from 12 to 23 of 255 and did not count.
     * Only brighter body pixels count towards the share of changed pixels and the hue checks.
     */
    private static final int MIN_MEASURABLE_BRIGHTNESS = 32;

    /**
     * The raptor's outline in {@link #RAPTOR}, drawn without a shader pack: white where {@code
     * f15_raptor_unedited} differs from {@code f15_raptor_removed} by 16 levels or more. Both
     * {@link Setup}s see the same outline.
     */
    private static final String SILHOUETTE = "templates/f15_raptor_silhouette.png";

    /** The share of the outline that a run without a pack may draw otherwise: 1 %. */
    private static final double MAX_SILHOUETTE_MISMATCH = 0.01;

    /**
     * The share of the body where the unedited picture must differ from the one without the raptor.
     * With and without a pack the runs so far differed on 8894 or 8895 of the 8895 body pixels.
     */
    private static final double MIN_DRAWN_SHARE = 0.9;

    private static final int HALF_CHANNEL = 127;

    /** The main view: five blocks from the raptor, its side to the camera. */
    private static final View MAIN = new View(0, -5, 12F);

    /** The head: the eyes and teeth, which no colour changes. */
    private static final View HEAD = new View(-1.1, -0.9, -4F);

    /** The middle of the body: the flank above and the belly below. */
    private static final View FLANK = new View(-0.1, -1.1, 20F);

    /** Where the summon puts the raptor, and the ground the player stands on. */
    private static final double RAPTOR_X = 0.5;

    private static final double RAPTOR_Z = 0.5;
    private static final double STAND_Y = -60;

    private static final double ARRIVED = 0.01;

    private RaptorRecolourScene() {
        throw new AssertionError("No instances");
    }

    /**
     * Freezes the world at noon, summons the raptor side-on in front of the player as {@code setup}
     * places them and waits until the client draws it.
     *
     * @return the raptor's id
     */
    static UUID frozenRaptor(
            ClientGameTestContext context,
            TestSingleplayerContext world,
            Setup setup,
            String screenshot) {
        world.getConnection().waitForChunksRender();
        world.getServer().runCommand("time set noon");
        world.getServer().runCommand("weather clear");
        world.getServer().runCommand(MAIN.command(setup));
        world.getConnection().waitForChunksDownload();
        // Frozen before the raptor exists, so its animation time stays at its first frame.
        world.getServer().runCommand("tick freeze");
        context.waitFor(client -> client.level.tickRateManager().isFrozen());
        world.getServer()
                .runCommand(
                        String.format(
                                Locale.ROOT,
                                "summon projectnublar:velociraptor %s %s %s"
                                        + " {NoAI:1b,Rotation:[%sf,0f]}",
                                RAPTOR_X,
                                STAND_Y,
                                RAPTOR_Z,
                                setup.raptorYaw));
        world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());
        UUID raptor = world.getServer().computeOnServer(server -> onlyRaptor(server.overworld()));
        world.getConnection().waitForChunksRender();
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> requireSideOn(client, raptor, setup.raptorYaw));
        requireOnePass(context, raptor);
        ClientGameTestScreenshots.requireEntityInView(context, raptor, screenshot);
        return raptor;
    }

    /**
     * Takes the close-ups {@code <screenshot>_head} and {@code <screenshot>_flank} with the HUD and
     * hand hidden (vanilla's F1), then returns to the main view with them shown, so the next
     * picture is taken from exactly where the first one was.
     */
    static void closeUps(
            ClientGameTestContext context,
            TestSingleplayerContext world,
            Setup setup,
            String screenshot) {
        context.runOnClient(client -> hideHud(client, true));
        lookFrom(context, world, setup, HEAD);
        ClientGameTestScreenshots.capture(context, screenshot + "_head");
        lookFrom(context, world, setup, FLANK);
        ClientGameTestScreenshots.capture(context, screenshot + "_flank");
        context.runOnClient(client -> hideHud(client, false));
        lookFrom(context, world, setup, MAIN);
    }

    private static void hideHud(Minecraft client, boolean hidden) {
        if (client.gui.hud.isHidden() != hidden) {
            client.gui.hud.toggle();
        }
    }

    private static void lookFrom(
            ClientGameTestContext context, TestSingleplayerContext world, Setup setup, View view) {
        world.getServer().runCommand(view.command(setup));
        context.waitFor(client -> view.reached(setup, client.player));
        world.getConnection().waitForChunksRender();
        context.waitTicks(SETTLE_TICKS);
    }

    /**
     * Waits for the finished skin of the raptor's present colours, and checks that each draw of the
     * raptor by the game is this skin in one white pass of vanilla's cutout type. So the colours
     * are in the texture, and a shader pack lights them as those of any other animal. A pack can
     * draw the raptor a second time, for its shadow.
     */
    private static void requireOnePass(ClientGameTestContext context, UUID id) {
        context.waitFor(client -> finishedSkin(client, id) != null, SKIN_TIMEOUT_TICKS);
        Identifier skin = context.computeOnClient(client -> finishedSkin(client, id));
        List<DrawnFrames.Frame> frame = GameDraws.ofSpecies(context, id, 1).getFirst();
        if (frame.isEmpty()) {
            throw new IllegalStateException("The game does not draw the velociraptor");
        }
        for (DrawnFrames.Frame draw : frame) {
            DrawnAnimal drawn = draw.drawn();
            if (!drawn.types().equals(List.of(RenderTypes.entityCutout(skin)))
                    || !drawn.colours().equals(List.of(Set.of(ARGB.white(1F))))) {
                throw new IllegalStateException(
                        "The velociraptor does not draw "
                                + skin
                                + " in one white pass: "
                                + drawn.types()
                                + " in "
                                + drawn.colours());
            }
        }
    }

    private static @Nullable Identifier finishedSkin(Minecraft client, UUID id) {
        return client.level.getEntity(id) instanceof Dinosaur raptor
                ? BakedSkins.finishedSkinOf(raptor)
                : null;
    }

    /**
     * Gives every colour layer of the raptor the test hatch colour {@code rgb} and waits until it
     * draws the skin of that colour.
     */
    static void colour(
            ClientGameTestContext context, TestSingleplayerContext world, UUID raptor, int rgb) {
        world.getServer().runOnServer(server -> giveRolledColour(server.overworld(), raptor, rgb));
        context.waitFor(client -> hasColour(client, raptor, rgb));
        requireOnePass(context, raptor);
        context.waitTicks(SETTLE_TICKS);
    }

    /**
     * Removes the raptor (a frozen client moves no entity) and waits until the client has not it.
     */
    static void remove(ClientGameTestContext context, TestSingleplayerContext world, UUID raptor) {
        world.getServer().runOnServer(server -> discard(server.overworld(), raptor));
        context.waitFor(client -> client.level.getEntity(raptor) == null);
        context.waitTicks(SETTLE_TICKS);
    }

    private static UUID onlyRaptor(ServerLevel level) {
        List<? extends Entity> raptors =
                level.getEntities(EntityInit.VELOCIRAPTOR.get(), Entity::isAlive);
        if (raptors.size() != 1) {
            throw new IllegalStateException("Expected 1 velociraptor, found " + raptors.size());
        }
        return raptors.getFirst().getUUID();
    }

    private static void requireSideOn(Minecraft client, UUID id, float sideOnYaw) {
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
            if (Mth.degreesDifferenceAbs(yaw, sideOnYaw) > 1F) {
                throw new IllegalStateException("The velociraptor is not side-on: yaw " + yaw);
            }
        }
    }

    /** Sets a rolled colour on every editable layer, leaving the artist's details alone. */
    private static void giveRolledColour(ServerLevel level, UUID id, int rgb) {
        if (!(level.getEntity(id) instanceof Dinosaur raptor)) {
            throw new IllegalStateException("The server has no velociraptor " + id);
        }
        CloneVariation rolled =
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        rolledLayers(raptor.getDinoData(), rgb));
        raptor.setDinoData(raptor.getDinoData().withVariation(rolled));
    }

    private static boolean hasColour(Minecraft client, UUID id, int rgb) {
        return client.level.getEntity(id) instanceof Dinosaur raptor
                && raptor.getDinoData()
                        .variation()
                        .layerColours()
                        .equals(rolledLayers(raptor.getDinoData(), rgb));
    }

    private static Map<VariantLayer, LayerColour> rolledLayers(DinoData genome, int rgb) {
        var layers =
                SpeciesLayers.of(
                        Constants.modLoc("velociraptor"), VariantLayer.OWN_SET, genome.gender());
        Map<VariantLayer, LayerColour> colours = new LinkedHashMap<>();
        for (var layer : layers) {
            if (layer.kind() != SpeciesLayers.Kind.DETAIL) {
                colours.put(VariantLayer.ownSet(layer.name()), LayerColour.of(rgb));
            }
        }
        if (colours.isEmpty()) {
            throw new IllegalStateException("The velociraptor has no colour layers");
        }
        return colours;
    }

    private static void discard(ServerLevel level, UUID id) {
        Entity raptor = level.getEntity(id);
        if (raptor == null) {
            throw new IllegalStateException("The server has no velociraptor " + id);
        }
        raptor.discard();
    }

    /**
     * Returns the raptor's body pixels in {@link #RAPTOR}, at {@code y * width + x}: the template
     * {@code f15_raptor_silhouette.png}, eroded by one pixel. The scene, the camera and the frozen
     * pose are the same in every run, so the outline that the renderer draws without a shader pack
     * is the raptor's body under any pack too. A pack casts the raptor's shadow on the grass and
     * blends its edge pixels with the background; neither is the body, and neither changes with the
     * colour. The erosion drops the edge pixels; the shadow lies outside the outline.
     */
    static BitSet body() {
        BitSet outline = silhouette();
        int width = RAPTOR.width();
        BitSet body = new BitSet(width * RAPTOR.height());
        for (int y = 1; y < RAPTOR.height() - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int i = y * width + x;
                if (outline.get(i)
                        && outline.get(i - 1)
                        && outline.get(i + 1)
                        && outline.get(i - width)
                        && outline.get(i + width)) {
                    body.set(i);
                }
            }
        }
        return body;
    }

    /**
     * Checks, in a run without a shader pack, that the silhouette template still is the raptor's
     * outline: the pixels of {@code unedited} that differ from {@code empty}. A changed model or
     * pose fails here, with the hint to make the template again from these two pictures.
     *
     * @throws IllegalStateException if more than 1 % of the outline's pixels disagree
     */
    static void requireSilhouette(Path unedited, Path empty) {
        BitSet outline = silhouette();
        int disagree = 0;
        try (NativeImage before = read(unedited);
                NativeImage scene = read(empty)) {
            for (int y = 0; y < RAPTOR.height(); y++) {
                for (int x = 0; x < RAPTOR.width(); x++) {
                    boolean drawn =
                            differs(
                                    before.getPixel(RAPTOR.x() + x, RAPTOR.y() + y),
                                    scene.getPixel(RAPTOR.x() + x, RAPTOR.y() + y));
                    if (drawn != outline.get(y * RAPTOR.width() + x)) {
                        disagree++;
                    }
                }
            }
        }
        if (disagree > outline.cardinality() * MAX_SILHOUETTE_MISMATCH) {
            throw new IllegalStateException(
                    disagree
                            + " pixels disagree with "
                            + SILHOUETTE
                            + " ("
                            + outline.cardinality()
                            + " raptor pixels): make it again from "
                            + unedited.getFileName()
                            + " and "
                            + empty.getFileName()
                            + " (white where they differ by 16 levels or more)");
        }
    }

    /**
     * Checks that the unedited raptor is really drawn: on at least 90 % of the body pixels {@code
     * unedited} differs from {@code empty}, the scene without the raptor. A raptor that is not
     * drawn leaves the background inside the fixed body, which the colour checks could pass.
     *
     * @throws IllegalStateException if the raptor covers less of the body
     */
    static void requireDrawn(BitSet body, Path unedited, Path empty) {
        int drawn = 0;
        try (NativeImage before = read(unedited);
                NativeImage scene = read(empty)) {
            for (int i = body.nextSetBit(0); i >= 0; i = body.nextSetBit(i + 1)) {
                int x = RAPTOR.x() + i % RAPTOR.width();
                int y = RAPTOR.y() + i / RAPTOR.width();
                if (differs(before.getPixel(x, y), scene.getPixel(x, y))) {
                    drawn++;
                }
            }
        }
        if (drawn < body.cardinality() * MIN_DRAWN_SHARE) {
            throw new IllegalStateException(
                    "The raptor is not drawn: "
                            + unedited.getFileName()
                            + " differs from "
                            + empty.getFileName()
                            + " on only "
                            + drawn
                            + " of "
                            + body.cardinality()
                            + " body pixels");
        }
    }

    /**
     * Counts the pixels of {@link #RAPTOR} outside the body that differ between {@code unedited}
     * and {@code empty}: under a shader pack, the raptor's cast shadow and its edge pixels.
     */
    static int outsideBody(BitSet body, Path unedited, Path empty) {
        int count = 0;
        try (NativeImage before = read(unedited);
                NativeImage scene = read(empty)) {
            for (int y = 0; y < RAPTOR.height(); y++) {
                for (int x = 0; x < RAPTOR.width(); x++) {
                    if (!body.get(y * RAPTOR.width() + x)
                            && differs(
                                    before.getPixel(RAPTOR.x() + x, RAPTOR.y() + y),
                                    scene.getPixel(RAPTOR.x() + x, RAPTOR.y() + y))) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /**
     * Compares a coloured picture with the unedited one, on the raptor's lit body pixels: every
     * count and the lightness skip the pixels too dark to measure, so dark pixels cannot pass a
     * flat colour.
     *
     * @param body the body pixels, from {@link #body}
     * @param hueDegrees the hue that the changed pixels should carry
     * @param tolerance the largest hue difference that counts as that hue, in degrees
     */
    static Counts compare(
            BitSet body, Path unedited, Path coloured, float hueDegrees, float tolerance) {
        try (NativeImage before = read(unedited);
                NativeImage after = read(coloured)) {
            int measurable = 0;
            int changed = 0;
            int withHue = 0;
            int onHue = 0;
            Lightness lightBefore = new Lightness();
            Lightness lightAfter = new Lightness();
            for (int i = body.nextSetBit(0); i >= 0; i = body.nextSetBit(i + 1)) {
                int x = RAPTOR.x() + i % RAPTOR.width();
                int y = RAPTOR.y() + i / RAPTOR.width();
                int pixel = after.getPixel(x, y);
                int old = before.getPixel(x, y);
                if (brightest(old) < MIN_MEASURABLE_BRIGHTNESS) {
                    continue;
                }
                measurable++;
                lightBefore.add(old);
                lightAfter.add(pixel);
                if (!differs(pixel, old)) {
                    continue;
                }
                changed++;
                if (chroma(pixel) >= MIN_CHROMA) {
                    withHue++;
                    float hue = LayerTint.hueOf(pixel) * FULL_TURN_DEGREES;
                    if (Mth.degreesDifferenceAbs(hue, hueDegrees) <= tolerance) {
                        onHue++;
                    }
                }
            }
            return new Counts(
                    body.cardinality(),
                    measurable,
                    changed,
                    withHue,
                    onHue,
                    lightBefore.mean(),
                    lightAfter.mean(),
                    lightBefore.spread(),
                    lightAfter.spread());
        }
    }

    /** Reads the silhouette template: white where the raptor is. */
    private static BitSet silhouette() {
        Path path =
                FabricLoader.getInstance()
                        .getModContainer(Constants.MODID)
                        .flatMap(mod -> mod.findPath(SILHOUETTE))
                        .filter(Files::isRegularFile)
                        .orElseThrow(() -> new IllegalStateException("Missing " + SILHOUETTE));
        try (NativeImage image = read(path)) {
            if (image.getWidth() != RAPTOR.width() || image.getHeight() != RAPTOR.height()) {
                throw new IllegalStateException(
                        SILHOUETTE + " is not " + RAPTOR.width() + " by " + RAPTOR.height());
            }
            BitSet outline = new BitSet(RAPTOR.width() * RAPTOR.height());
            for (int y = 0; y < RAPTOR.height(); y++) {
                for (int x = 0; x < RAPTOR.width(); x++) {
                    if (ARGB.red(image.getPixel(x, y)) > HALF_CHANNEL) {
                        outline.set(y * RAPTOR.width() + x);
                    }
                }
            }
            return outline;
        }
    }

    private static boolean differs(int first, int second) {
        return Math.abs(ARGB.red(first) - ARGB.red(second)) >= MIN_CHANNEL_DIFFERENCE
                || Math.abs(ARGB.green(first) - ARGB.green(second)) >= MIN_CHANNEL_DIFFERENCE
                || Math.abs(ARGB.blue(first) - ARGB.blue(second)) >= MIN_CHANNEL_DIFFERENCE;
    }

    private static int brightest(int pixel) {
        return Math.max(ARGB.red(pixel), Math.max(ARGB.green(pixel), ARGB.blue(pixel)));
    }

    private static int chroma(int pixel) {
        int high = Math.max(ARGB.red(pixel), Math.max(ARGB.green(pixel), ARGB.blue(pixel)));
        int low = Math.min(ARGB.red(pixel), Math.min(ARGB.green(pixel), ARGB.blue(pixel)));
        return high - low;
    }

    private static NativeImage read(Path file) {
        try (InputStream stream = Files.newInputStream(file)) {
            return NativeImage.read(stream);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    /**
     * Where the scene stands. In both the raptor is at 0.5 -60 0.5 and the camera five blocks away,
     * level with it: the raptor's side faces the camera, its head to the right. {@link #SOUTH} is
     * {@link #NORTH} turned half a turn about the raptor, so the camera sees the same outline.
     */
    enum Setup {
        /** The camera north of the raptor, looking south; the raptor faces west. */
        NORTH(90F, 0F),
        /** The camera south of the raptor, looking north; the raptor faces east. */
        SOUTH(270F, 180F);

        private final float raptorYaw;
        private final float cameraYaw;

        Setup(float raptorYaw, float cameraYaw) {
            this.raptorYaw = raptorYaw;
            this.cameraYaw = cameraYaw;
        }

        /**
         * Returns the world x of the point at ({@code dx}, {@code dz}) from the raptor in {@link
         * #NORTH}, turned about the raptor by this setup's camera yaw.
         */
        double x(double dx, double dz) {
            double turn = Math.toRadians(cameraYaw);
            return RAPTOR_X + dx * Math.cos(turn) - dz * Math.sin(turn);
        }

        /** Returns the world z of the same point. */
        double z(double dx, double dz) {
            double turn = Math.toRadians(cameraYaw);
            return RAPTOR_Z + dx * Math.sin(turn) + dz * Math.cos(turn);
        }
    }

    /**
     * Where the player stands, given as in {@link Setup#NORTH} and turned with the setup, and how
     * far down it looks; it faces the raptor.
     *
     * @param dx the offset along x from the raptor in {@link Setup#NORTH}
     * @param dz the offset along z from the raptor in {@link Setup#NORTH}
     * @param pitch degrees down
     */
    private record View(double dx, double dz, float pitch) {
        String command(Setup setup) {
            return String.format(
                    Locale.ROOT,
                    "tp @p %.3f %s %.3f %s %s",
                    setup.x(dx, dz),
                    STAND_Y,
                    setup.z(dx, dz),
                    setup.cameraYaw,
                    pitch);
        }

        boolean reached(Setup setup, Entity player) {
            return Math.abs(player.getX() - setup.x(dx, dz)) < ARRIVED
                    && Math.abs(player.getZ() - setup.z(dx, dz)) < ARRIVED
                    && Math.abs(player.getXRot() - pitch) < ARRIVED;
        }
    }

    /** The mean and the spread of the HSL lightness of some pixels, 0 to 1. */
    private static final class Lightness {
        private int count;
        private double sum;
        private double squares;

        void add(int pixel) {
            int high = Math.max(ARGB.red(pixel), Math.max(ARGB.green(pixel), ARGB.blue(pixel)));
            int low = Math.min(ARGB.red(pixel), Math.min(ARGB.green(pixel), ARGB.blue(pixel)));
            double lightness = (high + low) / (2.0 * 255);
            count++;
            sum += lightness;
            squares += lightness * lightness;
        }

        double mean() {
            return count == 0 ? 0 : sum / count;
        }

        double spread() {
            return count == 0 ? 0 : Math.sqrt(Math.max(0, squares / count - mean() * mean()));
        }
    }

    /**
     * What {@link #compare} counted and measured.
     *
     * @param raptorPixels the raptor's body pixels ({@link #body})
     * @param measurable the body pixels bright enough to measure a change ({@link
     *     #MIN_MEASURABLE_BRIGHTNESS} in the unedited picture)
     * @param changed the measurable pixels that the colour changed
     * @param withHue the changed pixels with enough chroma to read a hue
     * @param onHue the changed pixels with a hue within the tolerance
     * @param lightnessBefore the mean lightness of the measurable pixels in the unedited picture
     * @param lightnessAfter the same in the coloured picture
     * @param spreadBefore the standard deviation of that lightness in the unedited picture: the
     *     light and dark detail
     * @param spreadAfter the same in the coloured picture
     */
    record Counts(
            int raptorPixels,
            int measurable,
            int changed,
            int withHue,
            int onHue,
            double lightnessBefore,
            double lightnessAfter,
            double spreadBefore,
            double spreadAfter) {
        /**
         * Whether at least {@code changedShare} of the measurable pixels changed and {@code
         * hueShare} of those with a hue carry the hue.
         */
        boolean shows(double changedShare, double hueShare) {
            return measurable > 0
                    && changed >= measurable * changedShare
                    && withHue > 0
                    && onHue >= withHue * hueShare;
        }

        /**
         * Whether at least {@code share} of the changed pixels carry the hue, so a few coloured
         * pixels among grey ones do not pass.
         */
        boolean carriesHue(double share) {
            return changed > 0 && onHue >= changed * share;
        }

        /** Whether at least {@code share} of the body is bright enough to measure a change. */
        boolean bright(double share) {
            return raptorPixels > 0 && measurable >= raptorPixels * share;
        }

        /** Whether the coloured picture keeps at least {@code share} of the lightness spread. */
        boolean keepsDetail(double share) {
            return spreadAfter >= spreadBefore * share;
        }

        @Override
        public String toString() {
            return String.format(
                    Locale.ROOT,
                    "%d raptor pixels, %d measurable, %d changed, %d with a hue, %d on the hue;"
                            + " lightness %.3f to %.3f, spread %.3f to %.3f",
                    raptorPixels,
                    measurable,
                    changed,
                    withHue,
                    onHue,
                    lightnessBefore,
                    lightnessAfter,
                    spreadBefore,
                    spreadAfter);
        }
    }
}
