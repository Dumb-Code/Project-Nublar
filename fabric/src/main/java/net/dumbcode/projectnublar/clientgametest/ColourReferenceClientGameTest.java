package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.DeviceInfo;
import com.mojang.blaze3d.systems.DeviceType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.serialization.JsonOps;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The reference pictures of every coloured species, and the counts of its drawing. Each picture
 * shows one still adult side-on, with its head at the right, on a light blue floor at noon. Every
 * colour layer has a saved colour. On each animal one layer lies half clear over the layers below,
 * and on each but the female Brachiosaurus one layer has a tint strength of 0, so it shows its
 * painted colour. The world is frozen before the animal exists, so each run draws the first frame
 * of its idle clip and of its breathing sway.
 *
 * <ul>
 *   <li>{@code f24_reference_tyrannosaurus_rex_female} and {@code _male}: a whole Tyrannosaurus
 *       with a cream belly, the female rust red above it, the male purple and green with orange
 *       feet.
 *   <li>{@code f24_reference_velociraptor_female} and {@code _male}: a whole Velociraptor with a
 *       cream belly, the female orange with dark green stripes, the male green with brown stripes.
 *   <li>{@code f24_reference_dilophosaurus_female} and {@code _male}: a whole Dilophosaurus with
 *       its two crests, the female violet with a dark green pattern, the male orange with a dark
 *       brown one.
 *   <li>{@code f24_reference_gallimimus_female} and {@code _male}: a whole Gallimimus with a cream
 *       belly, the female brown above it, the male green and ochre.
 *   <li>{@code f24_reference_triceratops_female} and {@code _male}: a whole Triceratops with the
 *       first horn set in brown, the female olive and yellow, the male red.
 *   <li>{@code f24_reference_triceratops_female_brown}, {@code _grey} and {@code _black}: the same
 *       female with the second, third and fourth horn set, in the horn colour that the name says.
 *   <li>{@code f24_reference_brachiosaurus_female} and {@code _male}: a whole Brachiosaurus, from
 *       the feet to the top of the head, with a bright yellow body. Its back is yellow mixed with
 *       red on the female and with green on the male.
 *   <li>{@code f24_reference_<species>_empty}: the same view with no animal, only floor and sky.
 *   <li>{@code f24_reference_herd}: 20 Gallimimus and behind them ten Dilophosaurus from above, no
 *       two of a species in the same colours, none cut by the edge of the picture.
 * </ul>
 *
 * <p>The system property {@code nublar.clientgametest.references} ({@code
 * -PclientGameTestReferences}) sets the mode.
 *
 * <ul>
 *   <li>{@code record} saves the pictures under the names of their templates, with no number, to be
 *       copied to {@code templates/software/}. It also checks that each animal draws the passes of
 *       a drawing layer by layer. So a record run fails once each animal draws one baked skin: the
 *       references can come only from the drawing before it.
 *   <li>{@code compare}, the default, fails when a picture differs from its template by more than
 *       {@value #MAX_CHANNEL_DIFFERENCE} levels in a channel on more than 0.5 % of the animal's
 *       pixels.
 * </ul>
 *
 * <p>Only software drawing has templates: a graphics card rounds colours in its own way, so on one
 * the pictures are saved and not compared. The males of the Tyrannosaurus, the Dilophosaurus and
 * the Triceratops are never compared: their art or their scale changes with the skin sets.
 *
 * <p>The log has a line "Colour reference" with the passes and the vertices of each animal, and a
 * line "Herd counts" with those of the two herds of {@link HerdCostCases}.
 */
public final class ColourReferenceClientGameTest implements FabricClientGameTest {
    private static final String MODE_PROPERTY = "nublar.clientgametest.references";
    private static final String PREFIX = "f24_reference_";

    /** The kind of machine that has templates, and the name of their folder. */
    private static final String SOFTWARE = "software";

    /** Names of a drawing device that uses no graphics card, next to the type of the device. */
    private static final List<String> SOFTWARE_DEVICES =
            List.of("llvmpipe", "softpipe", "lavapipe", "swrast", "swiftshader");

    private static final WindowSize WINDOW = new WindowSize(1280, 720, 2);
    private static final double NARROW_FOV_DEGREES = 30;
    private static final double FOV_TOLERANCE = 0.0001;
    private static final int FOV_TIMEOUT_TICKS = 100;
    private static final int CLIENT_TIMEOUT_TICKS = 60;
    private static final int SETTLE_TICKS = 10;

    /** The most that a channel of a pixel may differ from the template, of 255 levels. */
    private static final int MAX_CHANNEL_DIFFERENCE = 2;

    /** The most of the animal's pixels that may differ by more than that. */
    private static final double MAX_CHANGED_SHARE = 0.005;

    /** A pixel belongs to the animal when a channel differs from the empty scene by 16 levels. */
    private static final int EMPTY_SCENE_SLACK = 15;

    /** The least part of the picture that a whole animal covers. */
    private static final double MIN_ANIMAL_SHARE = 0.02;

    private static final int RGB = 0xFF_FF_FF;
    private static final float YAW_TOLERANCE = 0.5F;
    private static final double SIZE_TOLERANCE = 0.001;

    /** The ground below the camera of the herds, north of the light blue floor's middle. */
    private static final Vec3 HERD_GROUND = new Vec3(8.5, EggScene.FLOOR_Y, -28);

    private static final Horns FIRST_BROWN_HORNS = new Horns(1, "brown");

    private static final List<Subject> SUBJECTS =
            Stream.of(
                            tyrannosaurus(),
                            velociraptor(),
                            dilophosaurus(),
                            gallimimus(),
                            triceratops(),
                            brachiosaurus())
                    .flatMap(List::stream)
                    .toList();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        Mode mode = Mode.of(System.getProperty(MODE_PROPERTY, "compare"));
        boolean isSoftware = context.computeOnClient(client -> isSoftwareDrawing());
        Constants.LOG.info(
                "Colour references: mode {}, {} drawing",
                mode,
                isSoftware ? SOFTWARE : "graphics card");
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.noHud()) {
                world.getConnection().waitForChunksRender();
                // Before the first animal, so its clip and its sway stand at their first frame.
                scene.eggs.freeze();
                try (Restore _ = scene.eggs.narrowView()) {
                    awaitNarrowView(context);
                    photographAll(scene, mode, isSoftware);
                }
                countHerds(context, world);
            }
            scene.report();
        }
    }

    /** The camera's distance follows from the view angle, which eases into its new value. */
    private static void awaitNarrowView(ClientGameTestContext context) {
        context.waitFor(
                client ->
                        Math.abs(client.gameRenderer.mainCamera().getFov() - NARROW_FOV_DEGREES)
                                < FOV_TOLERANCE,
                FOV_TIMEOUT_TICKS);
    }

    private static boolean isSoftwareDrawing() {
        DeviceInfo device = RenderSystem.getDevice().getDeviceInfo();
        Constants.LOG.info("Drawing device: {} ({})", device.name(), device.type());
        String name = device.name().toLowerCase(Locale.ROOT);
        return device.type() == DeviceType.CPU
                || SOFTWARE_DEVICES.stream().anyMatch(name::contains);
    }

    // The pictures.

    private static void photographAll(StillAnimalScene scene, Mode mode, boolean isSoftware) {
        for (Body body : Body.values()) {
            scene.look(body.sideView(StillAnimalScene.SPOT, 1));
            String emptyName = PREFIX + EntityType.getKey(body.type()).getPath() + "_empty";
            BufferedImage empty = Pictures.read(save(scene.eggs.context, emptyName));
            for (Subject subject : SUBJECTS) {
                if (subject.body() == body) {
                    boolean isCompared =
                            mode == Mode.COMPARE && isSoftware && subject.keepsItsArt();
                    photograph(scene, subject, empty, mode, isCompared);
                }
            }
        }
    }

    private static void photograph(
            StillAnimalScene scene,
            Subject subject,
            BufferedImage empty,
            Mode mode,
            boolean isCompared) {
        String name = PREFIX + subject.name();
        if (mode == Mode.RECORD || isCompared) {
            requireEveryLayerColoured(subject);
        }
        UUID id = spawn(scene, subject);
        ClientGameTestScreenshots.requireEntityInView(scene.eggs.context, id, name);
        BufferedImage picture = Pictures.read(save(scene.eggs.context, name));
        int pixels = checkWhole(scene, name, picture, empty);
        DrawnAnimal drawn = scene.onClient(id, DrawnAnimal::of);
        int passes = drawn.types().size();
        Constants.LOG.info(
                "Colour reference {}: {} passes, {} vertices, {} pixels, {}",
                name,
                passes,
                drawn.vertices(),
                pixels,
                isCompared ? "compared" : "not compared");
        if (mode == Mode.RECORD) {
            scene.check(
                    passes == subject.layerPasses(),
                    name
                            + " draws "
                            + passes
                            + " passes, not the "
                            + subject.layerPasses()
                            + " of a drawing layer by layer: it is no reference");
        }
        if (isCompared) {
            compare(scene, name, picture, empty);
        }
        scene.discard(id);
    }

    /** Adds the animal to the frozen world and waits until the client shows it as it was made. */
    private static UUID spawn(StillAnimalScene scene, Subject subject) {
        ClientGameTestContext context = scene.eggs.context;
        UUID id =
                scene.eggs.onServer(level -> {
                    require(level.tickRateManager().isFrozen(), "Freeze the world first");
                    return HerdCostCases.addStill(
                            level, subject.body(), subject.genome(), StillAnimalScene.SPOT);
                });
        context.waitFor(
                client -> client.level.getEntity(id) instanceof Dinosaur, CLIENT_TIMEOUT_TICKS);
        // The game loads the textures of the species with the first frames.
        context.waitTicks(SETTLE_TICKS);
        context.runOnClient(client -> requireAsMade(client, id, subject));
        return id;
    }

    private static void requireAsMade(Minecraft client, UUID id, Subject subject) {
        Dinosaur animal = EggScene.dinosaur(client.level, id);
        String name = subject.name();
        require(animal.tickCount == 0, name + " is not in its first tick: " + animal.tickCount);
        require(
                Mth.degreesDifferenceAbs(animal.yBodyRot, StillAnimalScene.SIDE_ON) < YAW_TOLERANCE
                        && Mth.degreesDifferenceAbs(animal.yBodyRotO, StillAnimalScene.SIDE_ON)
                                < YAW_TOLERANCE,
                name + " is not side-on: " + animal.yBodyRotO + " to " + animal.yBodyRot);
        float size = animal.getEntityData().get(Dinosaur.SIZE_RATIO);
        require(Math.abs(size - 1) < SIZE_TOLERANCE, name + " has the size " + size + ", not 1");
        require(animal.isMale() == (subject.sex() == Gender.MALE), name + " has the other sex");
        require(
                animal.getDinoData().layerColours().equals(subject.genome().layerColours()),
                name + " has the colours " + animal.getDinoData().layerColours());
        Horns horns = subject.horns();
        if (horns != null) {
            require(
                    animal.hornSet() == horns.set()
                            && animal.hornColour() == HornLook.COLOURS.indexOf(horns.colour()),
                    name + " shows other horns than " + horns);
        }
    }

    /** A layer of the species that this test forgot would show its painted colour. */
    private static void requireEveryLayerColoured(Subject subject) {
        var layers = HerdCostCases.colourLayers(subject.body(), subject.sex());
        require(
                layers.equals(subject.colours().keySet()),
                subject.name()
                        + " has the colour layers "
                        + layers
                        + ", and the test colours "
                        + subject.colours().keySet());
    }

    /** Saves a picture of this moment in the run's folder, under exactly this name. */
    private static Path save(ClientGameTestContext context, String name) {
        // The HUD is hidden, and with it the chat.
        context.runOnClient(client -> client.gui.toastManager().clear());
        return context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }

    /**
     * Checks that the picture shows a whole animal: enough pixels differ from the empty scene, and
     * none of them lies on the edge of the picture.
     *
     * @return the pixels of the animal
     */
    private static int checkWhole(
            StillAnimalScene scene, String name, BufferedImage picture, BufferedImage empty) {
        require(haveOneSize(picture, empty), name + " has not the size of the empty scene");
        Outline outline = Outline.of(picture, empty);
        double share = (double) outline.pixels() / (picture.getWidth() * picture.getHeight());
        scene.check(
                share >= MIN_ANIMAL_SHARE,
                name + " shows no animal: only " + share + " of it differs from the empty scene");
        scene.check(
                outline.onEdge() == 0,
                name + " cuts the animal at " + outline.onEdge() + " pixels of its edge");
        return outline.pixels();
    }

    private static boolean haveOneSize(BufferedImage first, BufferedImage second) {
        return first.getWidth() == second.getWidth() && first.getHeight() == second.getHeight();
    }

    private static boolean isAnimal(BufferedImage picture, BufferedImage empty, int x, int y) {
        return Pictures.differs(
                picture.getRGB(x, y) & RGB, empty.getRGB(x, y) & RGB, EMPTY_SCENE_SLACK);
    }

    /** Compares the animal with the one of the template. */
    private static void compare(
            StillAnimalScene scene, String name, BufferedImage picture, BufferedImage empty) {
        BufferedImage template = Pictures.read(templatePath(name));
        if (!haveOneSize(template, picture)) {
            scene.check(false, "The template of " + name + " has another size");
            return;
        }
        Difference difference = Difference.of(template, picture, empty);
        Constants.LOG.info("Colour reference {}: {}", name, difference);
        scene.check(
                difference.isSmall(),
                name
                        + " differs from its template by more than "
                        + MAX_CHANNEL_DIFFERENCE
                        + " levels: "
                        + difference);
    }

    private static Path templatePath(String name) {
        String file = "templates/" + SOFTWARE + "/" + name + ".png";
        // A missing template must fail: the picture under test must never become its own template.
        return FabricLoader.getInstance()
                .getModContainer(Constants.MODID)
                .flatMap(mod -> mod.findPath(file))
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Missing "
                                        + file
                                        + ": record it with -PclientGameTestReferences=record"));
    }

    // The herds.

    private static void countHerds(ClientGameTestContext context, TestSingleplayerContext world) {
        HerdCostCases herds = HerdCostCases.place(context, world, HERD_GROUND);
        save(context, PREFIX + "herd");
        for (HerdCostCases.Count count : herds.count()) {
            Constants.LOG.info("Herd counts: {}", count);
        }
    }

    // The animals. A layer that is named here and not in the game, or the other way round, fails.

    private static List<Subject> tyrannosaurus() {
        return List.of(
                new Subject(
                        "tyrannosaurus_rex_female",
                        Body.TYRANNOSAURUS,
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xB5502A),
                                "belly", solid(0xE8D9A8),
                                "back", halfClear(0x2F7D32),
                                "pattern", untinted(0xD81B60)),
                        null,
                        13,
                        true),
                new Subject(
                        "tyrannosaurus_rex_male",
                        Body.TYRANNOSAURUS,
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x8E44AD),
                                "belly", solid(0xF0E0C0),
                                "back", halfClear(0x2E7D32),
                                "pattern", untinted(0xD81B60),
                                "feet", solid(0xE67E22),
                                "yellow", solid(0xF4C430)),
                        null,
                        17,
                        false));
    }

    private static List<Subject> velociraptor() {
        return List.of(
                new Subject(
                        "velociraptor_female",
                        Body.VELOCIRAPTOR,
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xE07A1F),
                                "belly", solid(0xF3E3B3),
                                "back", halfClear(0x7B1FA2),
                                "stripes", solid(0x1B5E20),
                                "head", solid(0x3E2723),
                                "feet", untinted(0xC62828)),
                        null,
                        16,
                        true),
                new Subject(
                        "velociraptor_male",
                        Body.VELOCIRAPTOR,
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x3C9A45),
                                "belly", solid(0xE6D690),
                                "yellow", halfClear(0xC2185B),
                                "stripes", solid(0x5D2E0C),
                                "head", solid(0x212121),
                                "feet", untinted(0xC62828)),
                        null,
                        16,
                        true));
    }

    private static List<Subject> dilophosaurus() {
        return List.of(
                new Subject(
                        "dilophosaurus_female",
                        Body.DILOPHOSAURUS,
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0x7E57C2),
                                "back", halfClear(0xD32F2F),
                                "belly", solid(0xFFE0B2),
                                "pattern", solid(0x33691E),
                                "red", solid(0xFF7043),
                                "whiteoutline", untinted(0x00796B)),
                        null,
                        19,
                        true),
                new Subject(
                        "dilophosaurus_male",
                        Body.DILOPHOSAURUS,
                        Gender.MALE,
                        Map.of(
                                "base", solid(0xEF8E19),
                                "back", halfClear(0x388E3C),
                                "belly", solid(0xFFF3C4),
                                "pattern", solid(0x4E342E),
                                "red", solid(0xAD1457),
                                "whiteoutline", untinted(0x00796B)),
                        null,
                        19,
                        false));
    }

    private static List<Subject> gallimimus() {
        return List.of(
                new Subject(
                        "gallimimus_female",
                        Body.GALLIMIMUS,
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xD98295),
                                "body-darkness", halfClear(0x6A1B4D),
                                "peach", solid(0xFFAB91),
                                "tail-darkness", solid(0x8D3B2F),
                                "brown", solid(0x9E5A2B),
                                "body-stripes", solid(0x2E7D32),
                                "belly", solid(0xFFF0D0),
                                "tail-stripes", untinted(0x6A1B9A)),
                        null,
                        18,
                        true),
                new Subject(
                        "gallimimus_male",
                        Body.GALLIMIMUS,
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x558B2F),
                                "speckle", halfClear(0xBF360C),
                                "green", solid(0x9CCC3C),
                                "belly", solid(0xF5E6A8),
                                "tail", solid(0x7B3F00),
                                "pattern", solid(0xC9A227),
                                "body-stripes", untinted(0xAD1457)),
                        null,
                        16,
                        true));
    }

    private static List<Subject> triceratops() {
        Map<String, LayerColour> female =
                Map.of(
                        "base", solid(0x8A8B2E),
                        "belly", halfClear(0xF2C14E),
                        "osteoderms", untinted(0x9C27B0));
        return List.of(
                femaleTriceratops("triceratops_female", female, FIRST_BROWN_HORNS),
                new Subject(
                        "triceratops_male",
                        Body.TRICERATOPS,
                        Gender.MALE,
                        Map.of(
                                "base", solid(0x9B2D1F),
                                "midtone", solid(0xC75B39),
                                "darkercolor", halfClear(0x4A148C),
                                "pattern", solid(0xE0A030),
                                "head", solid(0x5E7D2A),
                                "brown", solid(0x6D4323),
                                "spots", solid(0xF1E3B0),
                                "eyesockets", untinted(0xD81B60)),
                        FIRST_BROWN_HORNS,
                        19,
                        false),
                femaleTriceratops("triceratops_female_brown", female, new Horns(2, "brown")),
                femaleTriceratops("triceratops_female_grey", female, new Horns(3, "grey")),
                femaleTriceratops("triceratops_female_black", female, new Horns(4, "black")));
    }

    private static Subject femaleTriceratops(
            String name, Map<String, LayerColour> colours, Horns horns) {
        return new Subject(name, Body.TRICERATOPS, Gender.FEMALE, colours, horns, 9, true);
    }

    private static List<Subject> brachiosaurus() {
        return List.of(
                new Subject(
                        "brachiosaurus_female",
                        Body.BRACHIOSAURUS,
                        Gender.FEMALE,
                        Map.of(
                                "base", solid(0xFFD800),
                                "back", halfClear(0xC62828),
                                "belly", solid(0xFFE14D)),
                        null,
                        8,
                        true),
                new Subject(
                        "brachiosaurus_male",
                        Body.BRACHIOSAURUS,
                        Gender.MALE,
                        Map.of(
                                "base", solid(0xFFD800),
                                "back", halfClear(0x2E7D32),
                                "belly", solid(0xFFE14D),
                                "blue", untinted(0xD84315)),
                        null,
                        10,
                        true));
    }

    private static LayerColour solid(int rgb) {
        return LayerColour.of(rgb);
    }

    private static LayerColour halfClear(int rgb) {
        return new LayerColour(rgb, 100, 50, 100);
    }

    private static LayerColour untinted(int rgb) {
        return new LayerColour(rgb, 100, 100, 0);
    }

    /**
     * The pixels of a picture that differ from the empty scene.
     *
     * @param pixels all of them
     * @param onEdge those on the edge of the picture
     */
    record Outline(int pixels, int onEdge) {
        static Outline of(BufferedImage picture, BufferedImage empty) {
            int right = picture.getWidth() - 1;
            int bottom = picture.getHeight() - 1;
            int pixels = 0;
            int onEdge = 0;
            for (int y = 0; y <= bottom; y++) {
                for (int x = 0; x <= right; x++) {
                    if (isAnimal(picture, empty, x, y)) {
                        pixels++;
                        onEdge += x == 0 || y == 0 || x == right || y == bottom ? 1 : 0;
                    }
                }
            }
            return new Outline(pixels, onEdge);
        }
    }

    /**
     * How far a picture is from its template. A pixel counts when either of the two shows the
     * animal there, so a part of the body that is gone counts too.
     *
     * @param animal the pixels of the animal
     * @param changed those of them with a channel that differs by more than the allowed levels
     */
    record Difference(int animal, int changed) {
        static Difference of(BufferedImage template, BufferedImage picture, BufferedImage empty) {
            int animal = 0;
            int changed = 0;
            for (int y = 0; y < picture.getHeight(); y++) {
                for (int x = 0; x < picture.getWidth(); x++) {
                    if (isAnimal(picture, empty, x, y) || isAnimal(template, empty, x, y)) {
                        animal++;
                        int before = template.getRGB(x, y) & RGB;
                        int now = picture.getRGB(x, y) & RGB;
                        changed += Pictures.differs(before, now, MAX_CHANNEL_DIFFERENCE) ? 1 : 0;
                    }
                }
            }
            return new Difference(animal, changed);
        }

        boolean isSmall() {
            return this.animal > 0 && this.changed <= this.animal * MAX_CHANGED_SHARE;
        }

        @Override
        public String toString() {
            return this.changed + " of " + this.animal + " pixels of the animal differ";
        }
    }

    /** What the test does with its pictures. */
    private enum Mode {
        /** Saves them, to become the templates. */
        RECORD,
        /** Saves them and compares them with the templates. */
        COMPARE;

        static Mode of(String value) {
            for (Mode mode : values()) {
                if (mode.name().toLowerCase(Locale.ROOT).equals(value)) {
                    return mode;
                }
            }
            throw new IllegalArgumentException(
                    MODE_PROPERTY + " must be record or compare, not '" + value + "'");
        }
    }

    /**
     * The horns that a Triceratops picks. With no pick they would come from its random id.
     *
     * @param set the number of the horn set, 1 to 4
     * @param colour the id of the horn colour
     */
    private record Horns(int set, String colour) {
        DinoData on(DinoData genome) {
            JsonObject picks = new JsonObject();
            picks.addProperty("hornSet", HornLook.SETS.get(this.set - 1));
            picks.addProperty("hornColour", this.colour);
            // From the saved form: these two picks do not depend on the other ones of a genome.
            LookChoices look = LookChoices.CODEC.parse(JsonOps.INSTANCE, picks).getOrThrow();
            require(look.hornSet().isPresent() && look.hornColour().isPresent(), "No horns picked");
            return genome.withLookChoices(look);
        }
    }

    /**
     * One animal of the pictures.
     *
     * @param name the name of its picture, after the common start
     * @param body its species
     * @param sex its sex
     * @param colours the saved colour of each colour layer of its species and sex
     * @param horns the horns of a Triceratops, else null
     * @param layerPasses how many passes a drawing layer by layer takes: the base pass, two for
     *     each opaque colour layer, one for a half clear one and one for each detail layer that
     *     shows on a waking animal
     * @param keepsItsArt whether its picture is compared with the template
     */
    private record Subject(
            String name,
            Body body,
            Gender sex,
            Map<String, LayerColour> colours,
            @Nullable Horns horns,
            int layerPasses,
            boolean keepsItsArt) {
        DinoData genome() {
            DinoData genome = HerdCostCases.genome(this.body, this.sex, this.colours);
            return this.horns == null ? genome : this.horns.on(genome);
        }
    }
}
