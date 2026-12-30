package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.clientgametest.DrawnFrames.Frame;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The light on a dinosaur and the light that it gives: its eyes in the dark, its glow marks, its
 * outline after a spectral arrow, and the light of a tall body. Each animal is an adult, side-on
 * with the head at the right, on a light blue floor.
 *
 * <ul>
 *   <li>{@code f24_light_eyes_tyrannosaurus}, {@code _velociraptor} and {@code _dilophosaurus}: the
 *       head of a male at midnight. The eye shines, with a darker pupil and a white highlight:
 *       green-yellow on the Tyrannosaurus and the Dilophosaurus, amber gold on the Velociraptor.
 *       The rest of the head is dark. {@code ..._beside}: the approved sheet at the left and this
 *       picture at the right; the eye has the colour, the pupil and the highlight of the approved
 *       tile (A, C and A).
 *   <li>{@code f24_light_eyes_parasaurolophus} shows the shining eye below the crest at midnight.
 *   <li>{@code f24_light_eyes_gallimimus}, {@code _triceratops} and {@code _brachiosaurus}: the
 *       same of the plant eaters, in the colours of {@code docs/mockups/f1.15/eggs-and-eyes}: ice
 *       blue, red-orange and pale green. No jaw and no brow glows.
 *   <li>{@code f24_light_eyes_tyrannosaurus_female}, {@code _velociraptor_sorna} and {@code
 *       _brachiosaurus_sorna}: the eyes of the three other models, in the colour of the species.
 *   <li>{@code f24_light_glow_marks}: a Tyrannosaurus that lies at midnight with its eyes closed.
 *       The end of its tail and one part of its neck are light green and bright. Nothing else of it
 *       is bright, and no eye shines.
 *   <li>{@code f24_light_head_in_stone}: a whole Brachiosaurus at noon. One stone block hangs in
 *       the air above its back, at the left of its neck: there the game measures the light of the
 *       head. The drawn head is not in it; its eyes are about 1.5 blocks higher. The animal is as
 *       bright as the open air round it, from the nose to the tail. It is not black.
 *   <li>{@code f24_light_outline}: a stone wall at noon. The white outline of a Velociraptor that
 *       stands behind it shows through the wall.
 * </ul>
 */
public final class LightAndGlowClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1280, 720, 2);

    /** How many frames in a row each rule is watched for. */
    private static final int WATCHED_FRAMES = 20;

    /** The files of a skin are read off the render thread, and its masks come one in a frame. */
    private static final int FRAME_LIMIT = 600;

    private static final int LIGHT_TIMEOUT_TICKS = 200;
    private static final int GLOW_TIMEOUT_TICKS = 100;
    private static final int CHUNK_TIMEOUT_TICKS = 1200;
    private static final int HALF_A_DAY = 12_000;

    private static final int FULL_LIGHT = 15;

    /** What the sky leaves at midnight, of 15. */
    private static final int MIDNIGHT_LIGHT = 4;

    /** Under one solid block, the open air on each side leaves one level less. */
    private static final int LIGHT_UNDER_ONE_BLOCK = 14;

    /** Two glow marks of one cube each, with 6 faces of 4 vertices. */
    private static final int TWO_CUBES = 48;

    /** The whole model of a Dilophosaurus: 105 cubes. */
    private static final int WHOLE_DILOPHOSAURUS = 2520;

    /** The bones that carry the eyes, the same in each model of a species. */
    private static final Map<Body, Set<String>> EYE_BONES =
            Map.of(
                    Body.TYRANNOSAURUS, Set.of("newcube", "newcube0"),
                    Body.VELOCIRAPTOR, Set.of("eye_Left", "eye_Right"),
                    Body.DILOPHOSAURUS, Set.of("eye_Left", "eye_Right"),
                    Body.GALLIMIMUS, Set.of("head"),
                    Body.TRICERATOPS, Set.of("head"),
                    Body.BRACHIOSAURUS, Set.of("head1"),
                    Body.PARASAUROLOPHUS, Set.of("head"));

    private static final String SORNA = "sorna";

    /** The bones of the Tyrannosaurus that the test's glow mask is painted on. */
    private static final Set<String> GLOWING_BONES = Set.of("tail4", "neck2");

    /** The closed eyes of a female Tyrannosaurus. */
    private static final Identifier EYELIDS =
            Constants.modLoc("textures/entity/tyrannosaurus_rex/female/eyelids.png");

    private static final int GLOW_COLOUR = 0xFF_80_FF_A0;
    private static final int OPAQUE_BLACK = 0xFF_00_00_00;
    private static final int SKIN_SIZE = 1024;

    /** The part of the body's length that a picture of the head shows. */
    private static final double HEAD_SHARE = 0.45;

    /** A closed stone box on the grass, out of the view of the other scenes. */
    private static final BlockPos CAVE_CORNER = new BlockPos(60, -61, -20);

    private static final BlockPos CAVE_END = new BlockPos(92, -44, 8);
    private static final Vec3 IN_CAVE = new Vec3(76.5, EggScene.FLOOR_Y, -4.5);
    private static final Vec3 CAVE_EYE = new Vec3(76.5, -53, -17);

    /** A Velociraptor's arrow comes from here, level with its chest, and flies north. */
    private static final Vec3 BEFORE_HIT = new Vec3(0, 1.3, 2);

    /** From the Velociraptor to the wall that hides it from the camera. */
    private static final double WALL_NORTH = 2;

    private static final double CORNER_TOLERANCE = 0.001;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (LogLines log = LogLines.start();
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.noHud();
                    Restore _ = scene.eggs.narrowView()) {
                Run run = new Run(scene, log);
                run.aBrachiosaurusWithItsHeadInStoneIsAsBrightAsTheOpenAir();
                run.inADarkCaveItIsDark();
                run.theOutlineShowsThroughAWall();
                run.halfADay();
                run.theEyesShineInTheDark(
                        Body.TYRANNOSAURUS, "2026-12-23-eyeshine-tyrannosaurus-a-approved.png");
                run.theEyesShineInTheDark(
                        Body.VELOCIRAPTOR, "2026-12-23-eyeshine-velociraptor-c-approved.png");
                run.theEyesShineInTheDark(
                        Body.DILOPHOSAURUS, "2026-12-23-eyeshine-dilophosaurus-a-approved.png");
                run.theEyesShineInTheDark(Body.GALLIMIMUS, null);
                run.theEyesShineInTheDark(Body.TRICERATOPS, null);
                run.theEyesShineInTheDark(Body.BRACHIOSAURUS, null);
                run.theEyesShineInTheDark(Body.PARASAUROLOPHUS, null);
                run.theEyesOfTheOtherModelsShine();
                run.glowMarksShowOnTheirBonesOnly();
            } catch (RuntimeException | AssertionError failure) {
                // The client can hang while the world closes, and then nobody sees the failure.
                Constants.LOG.error("Playtest: the scene stopped", failure);
                throw failure;
            }
            checkModels(scene, log);
            scene.report();
        }
    }

    /** GeckoLib catches the error of a model that it cannot draw, and writes a line. */
    private static void checkModels(StillAnimalScene scene, LogLines log) {
        scene.check(
                log.with("Error while rendering GeckoLib model").isEmpty(),
                "GeckoLib could not draw a model; the log says why");
    }

    /** The steps with their scene. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;
        private final LogLines log;

        private Run(StillAnimalScene scene, LogLines log) {
            this.scene = scene;
            this.context = scene.eggs.context;
            this.log = log;
        }

        // The light of a tall body.

        void aBrachiosaurusWithItsHeadInStoneIsAsBrightAsTheOpenAir() {
            this.scene.look(Body.BRACHIOSAURUS.sideView(StillAnimalScene.SPOT, 1));
            UUID id = this.scene.spawn(Body.BRACHIOSAURUS, 1, StillAnimalScene.SPOT);
            // Its head in the stone must not hurt it: a hurt animal is red.
            this.scene.change(id, animal -> animal.setInvulnerable(true));
            BlockPos head = head(id);
            awaitLight(head, FULL_LIGHT);
            int open = drawnLight(id);
            this.scene.check(
                    LightCoordsUtil.sky(open) == FULL_LIGHT,
                    "A Brachiosaurus in the open has the sky light " + LightCoordsUtil.sky(open));

            set(head, Blocks.STONE.defaultBlockState());
            // The one point that vanilla asks.
            awaitLight(head, 0);
            awaitLight(head.below(), LIGHT_UNDER_ONE_BLOCK);
            int inStone = drawnLight(id);
            this.scene.check(
                    LightCoordsUtil.sky(inStone) >= LIGHT_UNDER_ONE_BLOCK,
                    "With its eyes in a stone block a Brachiosaurus has the sky light "
                            + LightCoordsUtil.sky(inStone));
            ClientGameTestScreenshots.requireEntityInView(this.context, id, "head in stone");
            this.scene.picture("f24_light_head_in_stone");
            set(head, Blocks.AIR.defaultBlockState());
            this.scene.discard(id);
        }

        void inADarkCaveItIsDark() {
            stand(CAVE_EYE, IN_CAVE.add(0, CAVE_EYE.y - IN_CAVE.y, 0));
            this.scene
                    .eggs
                    .world
                    .getServer()
                    .waitFor(
                            server ->
                                    server.overworld().isLoaded(CAVE_CORNER)
                                            && server.overworld().isLoaded(CAVE_END),
                            CHUNK_TIMEOUT_TICKS);
            this.scene.eggs.input.command(
                    "fill %s %s minecraft:stone hollow"
                            .formatted(place(CAVE_CORNER), place(CAVE_END)));
            UUID id = this.scene.spawn(Body.BRACHIOSAURUS, 1, IN_CAVE);
            BlockPos head = head(id);
            awaitLight(head, 0);
            awaitLight(BlockPos.containing(IN_CAVE), 0);
            this.scene.eggs.world.getConnection().waitForChunksRender();
            int light = drawnLight(id);
            this.scene.check(
                    light == 0,
                    "In a dark cave a Brachiosaurus has the sky light "
                            + LightCoordsUtil.sky(light)
                            + " and the block light "
                            + LightCoordsUtil.block(light));
            this.scene.discard(id);
        }

        /** Returns the one light of the body in each watched frame. */
        private int drawnLight(UUID id) {
            Set<Integer> lights = new TreeSet<>();
            for (DrawnAnimal drawn : GameDraws.ofAnimal(this.context, id, WATCHED_FRAMES)) {
                lights.addAll(drawn.lights(0));
            }
            require(lights.size() == 1, "The body is drawn with the lights " + lights);
            return lights.iterator().next();
        }

        // The outline.

        void theOutlineShowsThroughAWall() {
            // A spectator sees an invisible animal; a player does not.
            this.scene.eggs.input.gameMode(GameType.CREATIVE);
            fly();
            Vec3 spot = StillAnimalScene.SPOT;
            this.scene.look(Body.VELOCIRAPTOR.sideView(spot, 1).inflate(0.5, 0, 0));
            UUID id = this.scene.spawn(Body.VELOCIRAPTOR, 1, spot);
            BlockPos wall = BlockPos.containing(spot.add(0, 0, -WALL_NORTH));
            wall(wall, Blocks.STONE.defaultBlockState());

            hit(id);
            requireWallBefore(id, spot);
            GameDraws.until(
                    this.context,
                    id,
                    FRAME_LIMIT,
                    "the outline of the Velociraptor behind the wall",
                    drawn -> outlines(drawn) == 1);
            this.scene.picture("f24_light_outline");
            watchOutline(id, "a Velociraptor", 1);

            this.scene.change(
                    id,
                    animal ->
                            animal.addEffect(
                                    new MobEffectInstance(
                                            MobEffects.INVISIBILITY,
                                            MobEffectInstance.INFINITE_DURATION)));
            this.context.waitFor(
                    client -> EggScene.dinosaur(client.level, id).isInvisibleTo(client.player),
                    GLOW_TIMEOUT_TICKS);
            requireNotDrawn(id);
            hit(id);
            watchOutline(id, "an invisible Velociraptor", 0);

            // It is there all the time: without the effect its body shows again.
            this.scene.change(id, animal -> animal.removeEffect(MobEffects.INVISIBILITY));
            GameDraws.until(
                    this.context,
                    id,
                    FRAME_LIMIT,
                    "the body of the Velociraptor that is no longer invisible",
                    drawn -> drawn.types().size() == 1 && !drawn.types().getFirst().isOutline());
            wall(wall, Blocks.AIR.defaultBlockState());
            this.scene.discard(id);
            this.scene.eggs.input.gameMode(GameType.SPECTATOR);
        }

        private void fly() {
            PlayerInput input = this.scene.eggs.input;
            this.scene.change(level -> {
                input.player().getAbilities().flying = true;
                input.player().onUpdateAbilities();
            });
            this.context.waitFor(client -> client.player.getAbilities().flying, GLOW_TIMEOUT_TICKS);
        }

        /** Shoots a spectral arrow at an animal and waits until the client sees it glow. */
        private void hit(UUID id) {
            Vec3 from = StillAnimalScene.SPOT.add(BEFORE_HIT);
            this.scene.eggs.input.command(
                    String.format(
                            Locale.ROOT,
                            "summon minecraft:spectral_arrow %.2f %.2f %.2f"
                                    + " {Motion:[0.0d,0.0d,-1.5d]}",
                            from.x,
                            from.y,
                            from.z));
            this.context.waitFor(
                    client -> client.shouldEntityAppearGlowing(EggScene.dinosaur(client.level, id)),
                    GLOW_TIMEOUT_TICKS);
        }

        /** The camera, the wall and the animal stand in one line. */
        private void requireWallBefore(UUID id, Vec3 spot) {
            this.context.runOnClient(client -> {
                Vec3 eye = client.gameRenderer.mainCamera().position();
                Vec3 chest = spot.add(0, 1, 0);
                Vec3 atWall = eye.lerp(chest, (spot.z - WALL_NORTH - eye.z) / (spot.z - eye.z));
                BlockState block = client.level.getBlockState(BlockPos.containing(atWall));
                require(
                        block.is(Blocks.STONE),
                        "Before the animal " + id + " stands " + block + ", no wall");
            });
        }

        /**
         * Watches every frame from the hit until some frames after the end of the glow.
         *
         * @param bodies how many passes that are no outline each frame has
         */
        private void watchOutline(UUID id, String who, int bodies) {
            int entity = GameDraws.entityId(this.context, id);
            DrawnFrames layer = GameDraws.start(this.context, id);
            int[] glowing = {0};
            int[] after = {0};
            Set<String> wrong = new TreeSet<>();
            try {
                PresentedFrames.until(
                        this.context,
                        20 * FRAME_LIMIT,
                        "the end of the glow of " + who,
                        (client, number) -> {
                            boolean glows =
                                    client.shouldEntityAppearGlowing(
                                            EggScene.dinosaur(client.level, id));
                            glowing[0] += glows ? 1 : 0;
                            after[0] += glows ? 0 : 1;
                            int outlines = 0;
                            int others = 0;
                            for (Frame frame : GameDraws.inFrame(layer, number)) {
                                if (frame.entityId() == entity) {
                                    int found = outlines(frame.drawn());
                                    outlines += found;
                                    others += frame.drawn().types().size() - found;
                                }
                            }
                            if (outlines != (glows ? 1 : 0) || others != bodies) {
                                wrong.add(
                                        outlines
                                                + " outlines and "
                                                + others
                                                + " other passes while it "
                                                + (glows ? "glows" : "does not glow"));
                            }
                            return after[0] >= WATCHED_FRAMES;
                        });
            } finally {
                this.context.runOnClient(client -> layer.stop());
            }
            Constants.LOG.info(
                    "Playtest: {} glowed in {} frames, then not in {}", who, glowing[0], after[0]);
            this.scene.check(
                    glowing[0] >= WATCHED_FRAMES,
                    who + " glowed in only " + glowing[0] + " frames");
            this.scene.check(wrong.isEmpty(), who + " was drawn with " + wrong);
        }

        /** Counts the outlines of a drawing, each with the texture of the body that it is of. */
        private static int outlines(DrawnAnimal drawn) {
            List<RenderType> types = drawn.types();
            List<Integer> found = GameDraws.passes(drawn, RenderType::isOutline);
            for (int pass : found) {
                RenderType body = types.getFirst();
                require(
                        body.isOutline() || body.outline().orElseThrow() == types.get(pass),
                        types.get(pass) + " is not the outline of " + body);
                require(
                        drawn.vertices(pass) == drawn.vertices(0),
                        "An outline of " + drawn.vertices(pass) + " vertices");
            }
            return found.size();
        }

        private void requireNotDrawn(UUID id) {
            for (List<Frame> frame : GameDraws.ofSpecies(this.context, id, WATCHED_FRAMES)) {
                require(frame.isEmpty(), "An invisible animal is drawn: " + frame);
            }
        }

        private void wall(BlockPos middle, BlockState block) {
            this.scene.change(level -> {
                BlockPos first = middle.offset(-4, 0, 0);
                BlockPos last = middle.offset(4, 3, 0);
                for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
                    level.setBlockAndUpdate(pos, block);
                }
            });
            this.context.waitFor(
                    client -> client.level.getBlockState(middle).equals(block),
                    LIGHT_TIMEOUT_TICKS);
            this.scene.eggs.world.getConnection().waitForChunksRender();
        }

        // The eyes.

        /** Goes from noon to midnight, or from midnight to noon. */
        void halfADay() {
            this.scene.eggs.input.command("time add " + HALF_A_DAY);
        }

        void theEyesShineInTheDark(Body body, @Nullable String approvedFile) {
            Vec3 spot = StillAnimalScene.SPOT;
            this.scene.look(body.sideView(spot, 1));
            // The approved sheets show males.
            UUID id = spawn(body, Gender.MALE, SkinSets.BASE);
            BlockPos head = head(id);

            awaitLight(head, MIDNIGHT_LIGHT);
            awaitEyeshine(id, body);
            checkGlows(id, 1, body + " at midnight in the open");
            DrawnAnimal night = checkEyes(id, body);
            String name = "f24_light_eyes_" + body.name().toLowerCase(Locale.ROOT);
            Path picture = photographHead(body, night, name);
            if (approvedFile != null) {
                PictureSheet.beside(
                        picture,
                        name + "_beside",
                        PictureSheet.mockUp(picture, approvedFile),
                        Pictures.read(picture));
            }
            this.scene.look(body.sideView(spot, 1));

            setLight(head, 6);
            checkGlows(id, 1, body + " with the light 6 at its head");
            setLight(head, 7);
            checkGlows(id, 0, body + " with the light 7 at its head");
            set(head, Blocks.AIR.defaultBlockState());
            awaitLight(head, MIDNIGHT_LIGHT);
            checkGlows(id, 1, body + " in the dark again");

            // At the height of the head: from the ground no light gets up to a Brachiosaurus.
            BlockPos lamp = head.offset(2, 0, 0);
            set(lamp, Blocks.SEA_LANTERN.defaultBlockState());
            awaitLightAbove(head, MIDNIGHT_LIGHT + 3);
            checkGlows(id, 0, body + " beside a lamp at midnight");
            set(lamp, Blocks.AIR.defaultBlockState());
            awaitLight(head, MIDNIGHT_LIGHT);

            halfADay();
            awaitLight(head, FULL_LIGHT);
            checkGlows(id, 0, body + " at noon in the open");
            halfADay();
            awaitLight(head, MIDNIGHT_LIGHT);
            // So the eyes were dark at noon because of the light, and not for good.
            checkGlows(id, 1, body + " at the next midnight");
            this.scene.discard(id);
        }

        /** The models that no male of a base set has. */
        void theEyesOfTheOtherModelsShine() {
            theEyesShine(
                    Body.TYRANNOSAURUS,
                    Gender.FEMALE,
                    SkinSets.BASE,
                    "f24_light_eyes_tyrannosaurus_female");
            theEyesShine(
                    Body.VELOCIRAPTOR, Gender.MALE, SORNA, "f24_light_eyes_velociraptor_sorna");
            theEyesShine(
                    Body.BRACHIOSAURUS, Gender.MALE, SORNA, "f24_light_eyes_brachiosaurus_sorna");
        }

        private void theEyesShine(Body body, Gender sex, String set, String name) {
            this.scene.look(body.sideView(StillAnimalScene.SPOT, 1));
            UUID id = spawn(body, sex, set);
            awaitLight(head(id), MIDNIGHT_LIGHT);
            awaitEyeshine(id, body);
            checkGlows(id, 1, name);
            photographHead(body, checkEyes(id, body), name);
            this.scene.discard(id);
        }

        private UUID spawn(Body body, Gender sex, String set) {
            DinoData genome = HerdCostCases.genome(body, sex, Map.of());
            if (!set.equals(SkinSets.BASE)) {
                genome = TestSpecies.ofSet(genome, set);
            }
            UUID id = this.scene.spawn(body, genome, 1, StillAnimalScene.SPOT);
            require(
                    this.scene.onClient(
                            id,
                            (client, animal) ->
                                    animal.isMale() == (sex == Gender.MALE)
                                            && animal.skinSet().id().equals(set)),
                    "The " + body + " is no " + sex + " of the set '" + set + "'");
            return id;
        }

        private void awaitEyeshine(UUID id, Body body) {
            GameDraws.until(
                    this.context,
                    id,
                    FRAME_LIMIT,
                    body + " with shining eyes at midnight",
                    drawn -> glows(drawn) == 1);
        }

        private static int glows(DrawnAnimal drawn) {
            return GameDraws.passes(drawn, GameDraws::isGlow).size();
        }

        /** Checks that each watched frame draws the body and this many passes of light. */
        private void checkGlows(UUID id, int expected, String who) {
            Set<Integer> found = new TreeSet<>();
            for (DrawnAnimal drawn : GameDraws.ofAnimal(this.context, id, WATCHED_FRAMES)) {
                found.add(glows(drawn));
                require(
                        !GameDraws.isGlow(drawn.types().getFirst()) && drawn.vertices(0) > 0,
                        who + " has no body");
            }
            Constants.LOG.info("Playtest: {}: {} passes of light", who, found);
            this.scene.check(
                    found.equals(Set.of(expected)),
                    who + ": " + found + " passes of light, not " + expected);
        }

        /** Checks that the eyes are drawn on the bones that carry them, and on no other bone. */
        private DrawnAnimal checkEyes(UUID id, Body body) {
            DrawnAnimal drawn = GameDraws.ofAnimal(this.context, id, 1).getFirst();
            int pass = GameDraws.passes(drawn, GameDraws::isGlow).getFirst();
            checkBones(id, drawn, pass, EYE_BONES.get(body));
            return drawn;
        }

        /** Checks that a pass draws some bones and no other one, each in the pose of the body. */
        private void checkBones(UUID id, DrawnAnimal drawn, int pass, Set<String> bones) {
            List<Vec3> expected =
                    this.scene.onClient(
                            id,
                            (client, animal) ->
                                    ModelBones.of(animal).cornersOf(drawn.corners(0), bones));
            List<Vec3> found = drawn.corners(pass);
            boolean isSame = found.size() == expected.size();
            for (int i = 0; isSame && i < found.size(); i++) {
                isSame = found.get(i).closerThan(expected.get(i), CORNER_TOLERANCE);
            }
            this.scene.check(
                    isSame,
                    drawn.types().get(pass)
                            + " draws "
                            + found.size()
                            + " corners, which are not the "
                            + expected.size()
                            + " of the bones "
                            + bones);
        }

        /** Saves a picture of the head, with the bones of the eyes in the middle. */
        private Path photographHead(Body body, DrawnAnimal drawn, String name) {
            int eyes = GameDraws.passes(drawn, GameDraws::isGlow).getFirst();
            AABB box = null;
            for (Vec3 corner : drawn.corners(eyes)) {
                AABB point = new AABB(corner, corner);
                box = box == null ? point : box.minmax(point);
            }
            double width = body.reach * HEAD_SHARE;
            Vec3 middle = StillAnimalScene.SPOT.add(box.getCenter());
            this.scene.look(
                    AABB.ofSize(
                            middle, width, width * WINDOW.height() / WINDOW.width(), width / 4));
            return this.scene.picture(name);
        }

        // The glow marks.

        void glowMarksShowOnTheirBonesOnly() {
            Vec3 spot = StillAnimalScene.SPOT;
            this.scene.look(Body.TYRANNOSAURUS.sideView(spot, 1));
            UUID id = this.scene.spawn(Body.TYRANNOSAURUS, 1, spot);
            awaitLight(head(id), MIDNIGHT_LIGHT);
            awaitEyeshine(id, Body.TYRANNOSAURUS);
            this.scene.change(
                    id, animal -> animal.getEntityData().set(Dinosaur.IS_RESTING_STATE, true));
            this.context.waitFor(
                    client -> EggScene.dinosaur(client.level, id).isResting(), GLOW_TIMEOUT_TICKS);
            checkGlows(id, 0, "A resting Tyrannosaurus with no glow mask file");
            this.scene.check(
                    this.log.with("glowmask").isEmpty(),
                    "A glow mask that no pack has is in the log: " + this.log.with("glowmask"));

            checkModels(this.scene, this.log);
            this.log.clear();
            Identifier marks = glowFile("tyrannosaurus_rex");
            Identifier broken = glowFile("dilophosaurus");
            TestPack pack =
                    new TestPack()
                            .with(marks, mask("tyrannosaurus_rex", GLOWING_BONES))
                            .with(broken, brokenMask());
            try (Restore _ = pack.select(this.context)) {
                RenderType type = this.context.computeOnClient(client -> RenderTypes.eyes(marks));
                GameDraws.until(
                        this.context,
                        id,
                        FRAME_LIMIT,
                        "the glow marks of the resource pack",
                        drawn -> drawn.types().contains(type));
                checkGlows(id, 1, "A resting Tyrannosaurus with a glow mask");
                DrawnAnimal drawn = GameDraws.ofAnimal(this.context, id, 1).getFirst();
                int pass = drawn.types().indexOf(type);
                require(pass > 0, "The light of a resting Tyrannosaurus is not its glow mask");
                this.scene.check(
                        drawn.vertices(pass) == TWO_CUBES,
                        "The glow marks have " + drawn.vertices(pass) + " vertices");
                checkBones(id, drawn, pass, GLOWING_BONES);
                RenderType lids =
                        this.context.computeOnClient(client -> RenderTypes.entityCutout(EYELIDS));
                GameDraws.until(
                        this.context,
                        id,
                        FRAME_LIMIT,
                        "the closed eyelids of the Tyrannosaurus",
                        lying -> lying.types().contains(lids));
                this.scene.picture("f24_light_glow_marks");
                this.scene.discard(id);
                aMaskWithABlackTexelCoversTheWholeModel(broken);
            }
        }

        private void aMaskWithABlackTexelCoversTheWholeModel(Identifier file) {
            this.scene.look(Body.DILOPHOSAURUS.sideView(StillAnimalScene.SPOT, 1));
            UUID id = this.scene.spawn(Body.DILOPHOSAURUS, 1, StillAnimalScene.SPOT);
            RenderType type = this.context.computeOnClient(client -> RenderTypes.eyes(file));
            GameDraws.until(
                    this.context,
                    id,
                    FRAME_LIMIT,
                    "the glow of the broken mask",
                    drawn -> drawn.types().contains(type));
            for (DrawnAnimal drawn : GameDraws.ofAnimal(this.context, id, WATCHED_FRAMES)) {
                int vertices = drawn.vertices(drawn.types().indexOf(type));
                require(
                        vertices == WHOLE_DILOPHOSAURUS,
                        "A broken glow mask draws " + vertices + " vertices, not the whole model");
            }
            List<String> notices = this.log.with("Bad mask", file.getPath());
            this.scene.check(
                    notices.size() == 1, "The broken glow mask has the notices " + notices);
            this.scene.check(
                    this.log.with("Bad mask").size() == notices.size(),
                    "Another mask is broken too: " + this.log.with("Bad mask"));
            this.scene.discard(id);
        }

        /** The file of the females of a species with one model for both sexes or for females. */
        private static Identifier glowFile(String species) {
            return Constants.modLoc(
                    "textures/entity/%s/glow/%s_female_glowmask.png".formatted(species, species));
        }

        /** Paints the faces of each bone. No other bone shows their texels. */
        private BufferedImage mask(String model, Set<String> bones) {
            return this.context.computeOnClient(client -> {
                ModelBones faces = ModelBones.of(Constants.modLoc(model));
                BufferedImage mask =
                        new BufferedImage(SKIN_SIZE, SKIN_SIZE, BufferedImage.TYPE_INT_ARGB);
                for (String bone : bones) {
                    faces.ownFacesOf(bone).forEach(face -> paint(mask, face));
                }
                return mask;
            });
        }

        private static void paint(BufferedImage mask, Rectangle face) {
            for (int y = face.y; y < face.y + face.height; y++) {
                for (int x = face.x; x < face.x + face.width; x++) {
                    mask.setRGB(x, y, GLOW_COLOUR);
                }
            }
        }

        /** A good mark on the hips with one opaque black texel in it. */
        private BufferedImage brokenMask() {
            BufferedImage mask = mask("dilophosaurus", Set.of("hips"));
            for (int i = 0; i < SKIN_SIZE * SKIN_SIZE; i++) {
                int x = i % SKIN_SIZE;
                int y = i / SKIN_SIZE;
                if (mask.getRGB(x, y) == GLOW_COLOUR) {
                    mask.setRGB(x, y, OPAQUE_BLACK);
                    return mask;
                }
            }
            throw new IllegalStateException("The mask is empty");
        }

        // The blocks and their light.

        /**
         * Returns the block at the eyes of an animal: what a rule on the light at the head asks.
         */
        private BlockPos head(UUID id) {
            return this.scene.onClient(
                    id,
                    (client, animal) ->
                            BlockPos.containing(animal.getX(), animal.getEyeY(), animal.getZ()));
        }

        private void setLight(BlockPos pos, int level) {
            set(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level));
            awaitLight(pos, level);
        }

        private void set(BlockPos pos, BlockState block) {
            this.scene.change(level -> level.setBlockAndUpdate(pos, block));
            this.context.waitFor(
                    client -> client.level.getBlockState(pos).equals(block), LIGHT_TIMEOUT_TICKS);
        }

        /** Waits until the client has this light at a block, of the lamps or of the sky of now. */
        private void awaitLight(BlockPos pos, int light) {
            awaitLight(pos, light, light);
        }

        private void awaitLightAbove(BlockPos pos, int least) {
            awaitLight(pos, least, FULL_LIGHT);
        }

        private void awaitLight(BlockPos pos, int least, int most) {
            int now = -1;
            for (int tick = 0; tick < LIGHT_TIMEOUT_TICKS; tick++) {
                now =
                        this.context.computeOnClient(
                                client -> client.level.getMaxLocalRawBrightness(pos));
                if (now >= least && now <= most) {
                    return;
                }
                this.context.waitTick();
            }
            throw new IllegalStateException(
                    "The light at " + pos + " is " + now + ", not " + least + " to " + most);
        }

        private void stand(Vec3 eye, Vec3 target) {
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            this.scene.eggs.input.stand(eye.subtract(0, eyeHeight, 0), target);
            this.scene.eggs.world.getConnection().waitForChunksRender();
        }

        private static String place(BlockPos pos) {
            return pos.getX() + " " + pos.getY() + " " + pos.getZ();
        }
    }
}
