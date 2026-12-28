package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.client.incubator.EggsInNest.Drawing.CRACKED;
import static net.dumbcode.projectnublar.client.incubator.EggsInNest.Drawing.NOTHING;
import static net.dumbcode.projectnublar.client.incubator.EggsInNest.Drawing.WHOLE;
import static net.dumbcode.projectnublar.client.incubator.EggsInNest.drawing;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual.EggLook;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.incubator.EggsInNest.PlacedEgg;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Each egg shows its look and lies at its spot, and the egg in the claw turns with the claw. */
final class EggsInNestTest {
    private static final double TOLERANCE_PX = 0.01;
    private static final double TRAY_Y = 19;
    private static final List<String> MODELS =
            List.of("round", "tall_3", "normal", "velociraptor", "tyrannosaurus");
    private static final List<double[]> NO_CORNERS = List.of();

    // The defaults of the three wobble values: 30 and 90 seconds, 4 degrees.
    private static final int MIN_TICKS = 600;
    private static final int MAX_TICKS = 1800;
    private static final float PEAK_DEGREES = 4;

    /** The egg of place 0, which rocks from tick 7,400 to 7,420, and an egg beside it. */
    private static final EggSpot EGG = EggSpot.of(13.5F, -6.5F, 80, 45, EggShapes.ROUND);

    private static final EggSpot OTHER_EGG = EggSpot.of(13.5F, 6.5F, 80, 45, EggShapes.NORMAL);
    private static final BlockPos MASTER = new BlockPos(0, 64, 0);
    private static final long SEED = EggsInNest.seed(MASTER, 0);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void anIncubatingAndAReadyEggDrawTheWholeEgg() {
        assertEquals(WHOLE, drawing(EggKind.INCUBATING, true, true));
        assertEquals(WHOLE, drawing(EggKind.READY, true, true));
        assertEquals(0, WHOLE.crackStage);
    }

    @Test
    void aDeadEggDrawsWithCrackStageTwo() {
        assertEquals(CRACKED, drawing(EggKind.DEAD, true, true));
        assertEquals(2, CRACKED.crackStage);
    }

    @Test
    void aPlaceWithNoSpotDrawsNothing() {
        assertEquals(NOTHING, drawing(EggKind.INCUBATING, false, true));
        assertEquals(NOTHING, drawing(EggKind.DEAD, false, true));
    }

    @Test
    void anEmptyPlaceDrawsNothing() {
        assertEquals(NOTHING, drawing(EggKind.NONE, true, true));
        assertEquals(NOTHING, drawing(EggKind.NONE, false, true));
    }

    @Test
    void anUnfinishedIncubatorDrawsNoEgg() {
        for (EggKind kind : EggKind.values()) {
            assertEquals(NOTHING, drawing(kind, true, false));
        }
    }

    @Test
    void onlyAnEggWhoseClockRunsWobbles() {
        float widest = 0;
        for (int tick = 0; tick < MIN_TICKS + MAX_TICKS; tick++) {
            widest = Math.max(widest, Math.abs(wobble(true, tick)));
            assertEquals(0, wobble(false, tick));
        }
        assertEquals(PEAK_DEGREES, widest, 0.01);
    }

    private static float wobble(boolean clockRuns, long tick) {
        return EggsInNest.wobble(ArmEvent.AT_REST, 0, EGG, clockRuns, 7, tick, 0);
    }

    /** Returns the lean of an egg that no claw comes near. */
    private static float freeWobble(int place, long seed, long time) {
        return EggsInNest.wobble(ArmEvent.AT_REST, place, EGG, true, seed, time, 0);
    }

    /** The clock of an egg runs on in the claw, and this egg would rock from tick 80 to 100. */
    @Test
    void anEggDoesNotRockFromTheGripToTheReleaseWhileItsClockRuns() {
        long start = 7320;
        ArmEvent event = move(ArmEvent.Kind.TURN, 0, start, 1, HandPose.REST, EGG);
        assertEquals(-4, freeWobble(0, SEED, start + 95), 0.01);
        assertNotEquals(0, EggsInNest.wobble(event, 0, EGG, true, SEED, start + 84, 0));

        long otherSeed = EggsInNest.seed(MASTER, 1);
        for (int tick = 0; tick < ArmTimeline.FIRST_TURN_TICKS; tick++) {
            long time = start + tick;
            if (tick <= 75 || tick >= 85) {
                float expected = tick <= 75 ? freeWobble(0, SEED, time) : 0;
                float drawn = EggsInNest.wobble(event, 0, EGG, true, SEED, time, 0);
                assertEquals(expected, drawn, 0.0001, "tick " + tick);
            }

            // The turn of one egg does not hold the others.
            float other = EggsInNest.wobble(event, 1, OTHER_EGG, true, otherSeed, time, 0);
            assertEquals(freeWobble(1, otherSeed, time), other);
        }
    }

    /** The claw closes from tick 85 of a first turn, and from tick 40 of each next one. */
    @Test
    void anEggComesToRestBeforeTheGripAndIsFreeAgainAfterTheRelease() {
        for (int chainStep = 1; chainStep <= 3; chainStep++) {
            int grip = chainStep == 1 ? 85 : 40;
            int end = grip + 70;
            ArmEvent event = turn(EGG, 0, chainStep, 0);
            assertEquals(1, freedom(event, grip - 10));
            assertEquals(0.5F, freedom(event, grip - 5), 0.001);
            assertEquals(0, freedom(event, grip));
            assertEquals(0, freedom(event, end - 1));

            for (ArmEvent next : movesAfter(event, end)) {
                assertEquals(0, freedom(next, end));
                assertEquals(0.5F, freedom(next, end + 5), 0.001);
                assertEquals(1, freedom(next, end + 10));
                assertEquals(1, freedom(next, end + 2000));
            }
        }
        assertEquals(1, freedom(ArmEvent.AT_REST, 120));
    }

    private static float freedom(ArmEvent event, long time) {
        return EggsInNest.freedom(event, 0, EGG, time, 0);
    }

    /** Returns the two moves that can follow a turn: to the next egg of the chain, and back. */
    private static List<ArmEvent> movesAfter(ArmEvent turn, long time) {
        ArmFrame hand = new ArmFrame();
        ArmTimeline.pose(turn, time, 0, hand);
        HandPose from = hand.toHandPose();
        return List.of(
                move(ArmEvent.Kind.TURN, 1, time, turn.chainStep() + 1, from, OTHER_EGG),
                move(ArmEvent.Kind.RETURN, 0, time, turn.chainStep(), from, EGG));
    }

    @Test
    void anEggThatRocksDoesNotSnapAtTheGripOrAtTheRelease() {
        checkNoSnap(PEAK_DEGREES);

        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(file);
        file.set("incubation.egg_wobble_degrees", 15.0);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
        try {
            checkNoSnap(15);
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
    }

    /** Lets the grip and then the release come at each tick of one wobble, from 7,400 to 7,420. */
    private static void checkNoSnap(float peakDegrees) {
        float widest = 0;
        for (int tick = 7395; tick <= 7425; tick++) {
            for (int start : new int[] {tick - 85, tick - 155}) {
                ArmEvent turn = move(ArmEvent.Kind.TURN, 0, start, 1, HandPose.REST, EGG);
                for (ArmEvent next : movesAfter(turn, start + 155)) {
                    widest = Math.max(widest, checkSteps(turn, next, peakDegrees));
                }
            }
        }
        assertEquals(peakDegrees, widest, 0.01, "no egg rocked");
    }

    /** Checks the steps between half ticks and returns the widest lean. */
    private static float checkSteps(ArmEvent turn, ArmEvent next, float peakDegrees) {
        float widest = 0;
        float last = 0;
        for (int half = 0; half < 400; half++) {
            long time = turn.startGameTime() + half / 2;
            ArmEvent event = time < next.startGameTime() ? turn : next;
            float lean = EggsInNest.wobble(event, 0, EGG, true, SEED, time, half % 2 / 2F);
            // A free wobble alone takes steps of up to 0.16 of its peak.
            assertEquals(last, lean, 0.25 * peakDegrees, event.kind() + " at " + time);
            widest = Math.max(widest, Math.abs(lean));
            last = lean;
        }
        return widest;
    }

    @Test
    void theDistantEggKeepsItsSpotAndStoredSpinWhileTheNearEggTurns() {
        var egg = placedEgg(new ArrayList<>());
        var items = new EggItems(List.of(new double[] {0, 0, 0}, new double[] {5, 10, 5}));
        var event = turn(EGG, 0, 1, 180);
        egg.show(WHOLE, EGG, null, false);
        egg.pose(ArmEvent.AT_REST, 0, 180, false, SEED, 0, 0, true);
        var resting = submit(egg, items).getFirst();
        egg.pose(event, 0, 180, false, SEED, 120, 0, true);
        assertNotEquals(resting, submit(egg, items).getFirst());
        egg.pose(event, 0, 180, true, SEED, 120, 0, false);
        assertEquals(resting, submit(egg, items).getFirst());
        // The free egg rocks by four degrees at this tick.
        egg.pose(ArmEvent.AT_REST, 0, 180, true, SEED, 7415, 0, true);
        assertNotEquals(resting, submit(egg, items).getFirst());
        egg.pose(ArmEvent.AT_REST, 0, 180, true, SEED, 7415, 0, false);
        assertEquals(resting, submit(egg, items).getFirst());
    }

    @Test
    void theStampShellAndCracksUseTheSolidItemPassBeforeGlass() throws IOException {
        for (String model : MODELS) {
            for (String layer : List.of("", "_stamp", "_crack_1", "_crack_2")) {
                var file =
                        BakedIncubator.read(
                                "/assets/projectnublar/models/egg/" + model + layer + ".json");
                var sprite = file.getAsJsonObject("textures").get("texture");
                // A plain sprite has no force_translucent flag. Any intermediate alpha
                // sends the entire layer to translucentBlocksAndItems, after the glass.
                assertTrue(sprite.isJsonPrimitive());
                String path =
                        "/assets/projectnublar/textures/"
                                + sprite.getAsString().substring("projectnublar:".length())
                                + ".png";
                try (var stream = EggsInNestTest.class.getResourceAsStream(path)) {
                    var image = ImageIO.read(stream);
                    for (int y = 0; y < image.getHeight(); y++) {
                        for (int x = 0; x < image.getWidth(); x++) {
                            int alpha = image.getRGB(x, y) >>> 24;
                            assertTrue(alpha == 0 || alpha == 255, path);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theActiveEggTakesItsSpinFromTheTimeline() {
        ArmEvent event = turn(EggSpot.of(13.5F, 0, 80, 0, EggShapes.NORMAL), 3, 1, 180);
        // The turn of 180 degrees goes from tick 95 to tick 145.
        assertEquals(180, EggsInNest.spin(event, 3, 180, 95, 0), 0.01);
        assertEquals(270, EggsInNest.spin(event, 3, 180, 119, 1), 0.01);
        assertEquals(360, EggsInNest.spin(event, 3, 180, 145, 0), 0.01);
        assertEquals(180, EggsInNest.spin(event, 4, 180, 120, 0));

        ArmEvent back =
                new ArmEvent(ArmEvent.Kind.RETURN, 3, 0, 1, event.from(), event.to(), 15.9F, 90, 0);
        assertEquals(180, EggsInNest.spin(back, 3, 180, 5, 0));
        assertEquals(0, EggsInNest.spin(ArmEvent.AT_REST, 3, 0, 5, 0));
    }

    @Test
    void anEggThatIsMovedDuringATurnNeverStepsByMoreThanTheTurnsSpeed() {
        EggSpot old = EggSpot.of(13.5F, 0, 80, 0, EggShapes.ROUND);
        EggSpot moved = EggSpot.of(16.5F, 0, 50, 0, EggShapes.ROUND);
        ArmEvent turn = turn(old, 0, 1, 180);
        for (int percent : new int[] {10, 25, 50, 75, 90}) {
            // A quarter and three quarters of the spin fall between server ticks.
            int tick = 95 + percent / 2;
            float partial = percent % 2 * 0.5F;
            ArmFrame hand = new ArmFrame();
            ArmTimeline.pose(turn, tick, partial, hand);
            float shown = EggsInNest.spin(turn, 0, 180, tick, partial);
            ArmEvent back =
                    new ArmEvent(
                            ArmEvent.Kind.RETURN,
                            0,
                            tick,
                            1,
                            hand.toHandPose(),
                            turn.to(),
                            turn.gripDegrees(),
                            shown,
                            0,
                            true);
            assertEquals(180 + 1.8 * percent, shown, 0.001);
            var lean = new ArmTimeline.EggLean();
            double lastTilt = 10;
            for (int elapsed = 0; elapsed <= 65; elapsed++) {
                float spin = EggsInNest.spin(back, 0, 180, tick + elapsed, 0);
                assertEquals(180 + Math.max(0, percent * 1.8 - elapsed * 3.6), spin, 0.001);
                assertTrue(Math.abs(spin - shown) <= 3.601);
                lean.set(moved, back, 0, tick + elapsed, 0);
                double tilt = Math.toDegrees(lean.tiltRadians());
                assertTrue(tilt >= lastTilt - 0.001 && tilt <= lastTilt + 3.601);
                assertTrue(tilt <= 40.001);
                assertEquals(180, EggsInNest.spin(back, 1, 180, tick + elapsed, 0));
                lastTilt = tilt;
                shown = spin;
            }
            assertEquals(40, lastTilt, 0.001);
        }
    }

    @Test
    void aNewEggInThePlaceOfARemovedOneStartsAtRest() {
        ArmEvent turn = turn(EGG, 0, 1, 180);
        ArmFrame hand = new ArmFrame();
        ArmTimeline.pose(turn, 120, 0, hand);
        ArmEvent moved = turn.startReturn(120, hand.toHandPose(), true);
        assertEquals(270, EggsInNest.spin(moved, 0, 180, 120, 0), 0.001);
        ArmEvent removed = moved.withoutMovedEgg();
        assertEquals(0, removed.spinAtStart());
        var lean = new ArmTimeline.EggLean();
        EggSpot replacement = EggSpot.of(16.5F, 0, 60, 0, EggShapes.NORMAL);
        for (int tick = 120; tick <= 185; tick++) {
            assertEquals(0, EggsInNest.spin(removed, 0, 0, tick, 0));
            lean.set(replacement, removed, 0, tick, 0);
            assertEquals(30, Math.toDegrees(lean.tiltRadians()), 0.001);
        }
    }

    private static ArmEvent turn(EggSpot spot, int place, int chainStep, float spin) {
        return new ArmEvent(
                ArmEvent.Kind.TURN,
                place,
                0,
                chainStep,
                HandPose.REST,
                ArmSolver.grip(spot),
                EggShapes.gripDegrees(spot.shape()),
                spin,
                0);
    }

    private static ArmEvent move(
            ArmEvent.Kind kind, int place, long start, int chainStep, HandPose from, EggSpot spot) {
        float grip = EggShapes.gripDegrees(spot.shape());
        return new ArmEvent(kind, place, start, chainStep, from, ArmSolver.grip(spot), grip, 0, 0);
    }

    /** Each look makes one stack and one item model, however many frames show it. */
    @Test
    void theSameKindAndSpeciesKeepTheirStackObject() {
        List<EggLook> looks = new ArrayList<>();
        PlacedEgg egg = placedEgg(looks);
        EggItems items = new EggItems(NO_CORNERS);
        SpeciesProjection first = species(EggModels.TYRANNOSAURUS, 0x123456);
        SpeciesProjection second = species(EggModels.VELOCIRAPTOR, 0x654321);
        EggSpot spot = EggSpot.of(12, 0, 80, 0, EggShapes.TYRANNOSAURUS);

        draw(egg, items, WHOLE, spot, first);
        draw(egg, items, WHOLE, EggSpot.of(9, 3, 70, 15, EggShapes.TYRANNOSAURUS), first);
        assertEquals(
                List.of(new EggLook(EggModels.TYRANNOSAURUS, 0x123456, true, 0, false)), looks);
        draw(egg, items, WHOLE, spot, second);
        draw(egg, items, CRACKED, spot, second);
        assertEquals(
                new EggLook(EggModels.TYRANNOSAURUS, 0x654321, true, 2, false), looks.getLast());
        assertEquals(3, looks.size());

        egg.hide();
        assertEquals(0, submit(egg, items).size());
        draw(egg, items, CRACKED, spot, second);
        assertEquals(3, looks.size());

        // With no species the spot alone decides the model.
        draw(egg, items, WHOLE, spot, null);
        draw(egg, items, WHOLE, EggSpot.of(12, 0, 80, 0, EggShapes.ROUND), null);
        draw(egg, items, WHOLE, EggSpot.of(12, 0, 80, 0, EggShapes.ROUND), null);
        assertEquals(new EggLook(EggModels.ROUND, 0xFFFFFF, true, 0, false), looks.getLast());
        assertEquals(5, looks.size());
        assertEquals(5, items.resolved);
    }

    /** A creative egg can come to the place of a printed one of its species. */
    @Test
    void aPlainEggHasNoStampAndAModelOfItsOwn() {
        List<EggLook> looks = new ArrayList<>();
        PlacedEgg egg = placedEgg(looks);
        EggItems items = new EggItems(NO_CORNERS);
        SpeciesProjection species = species(EggModels.ROUND, 0x123456);
        draw(egg, items, WHOLE, EGG, species);
        for (int frame = 0; frame < 2; frame++) {
            egg.show(WHOLE, EGG, species, true);
            submit(egg, items);
        }
        assertEquals(
                List.of(
                        new EggLook(EggModels.ROUND, 0x123456, true, 0, false),
                        new EggLook(EggModels.ROUND, 0x123456, false, 0, false)),
                looks);
        assertEquals(2, items.resolved);
    }

    /** The claw and the fit rule know the shape of the spot, whatever a data pack changed since. */
    @Test
    void anEggWhoseSpeciesGotAnotherModelKeepsTheModelOfItsSpot() {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            for (Identifier model : EggModels.all()) {
                EggLook look = EggsInNest.look(WHOLE, species(model, 0x123456), shape, false);
                assertEquals(MODELS.get(shape), look.eggModel().getPath());
                assertEquals(0x123456, look.tintRgb());
            }
        }
    }

    @Test
    void anEggOfAnUnknownSpeciesHasTheModelOfItsSpotInWhite() {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            EggLook look = EggsInNest.look(WHOLE, null, shape, false);
            assertEquals(MODELS.get(shape), look.eggModel().getPath());
            assertEquals(0xFFFFFF, look.tintRgb());
        }
    }

    @Test
    void theEggInTheNestAndTheItemKeepTheirSize() throws IOException {
        SpeciesProjection large = species(EggModels.ROUND, 0xDDE8D0, 1.5F);
        List<double[]> corners = eggCorners(EggShapes.ROUND);
        List<EggLook> looks = new ArrayList<>();
        List<Matrix4f> poses = draw(placedEgg(looks), new EggItems(corners), WHOLE, EGG, large);
        assertEquals(1, poses.size());
        assertEquals(Constants.modLoc("egg/round"), EggVisual.itemModel(looks.getFirst()));
        assertEquals(9, IncubatorRules.EGG_PLACES);

        double bottom = corners.stream().mapToDouble(point -> point[1]).min().orElseThrow();
        double top = corners.stream().mapToDouble(point -> point[1]).max().orElseThrow();
        assertEquals(6.4, top - bottom, 1.0E-6);

        // The egg leans in the nest. Measure along its own axis in the submitted pose.
        var axis = new Vector3f(0, (float) (top - bottom) / 16, 0);
        assertEquals(3.2, poses.getFirst().transformDirection(axis).length() * 16, TOLERANCE_PX);
    }

    /** The item model goes to the collector with its base centre on the spot, at half its size. */
    @Test
    void theSubmittedItemStandsOnItsBaseCentre() throws IOException {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            EggSpot spot = EggSpot.of(15, -4, 60, 30, shape);
            EggItems items = new EggItems(eggCorners(shape));
            List<Matrix4f> poses = draw(placedEgg(new ArrayList<>()), items, WHOLE, spot, null);
            assertEquals(1, poses.size());

            // The space of the model file: a block wide, with the egg on the middle of its floor.
            double length = EggShapes.lengthPx(shape);
            float top = (float) (2 * length / 16);
            double[] base = BakedIncubator.toFile(poses.getFirst(), new Vector3f(0.5F, 0, 0.5F));
            double[] end = BakedIncubator.toFile(poses.getFirst(), new Vector3f(0.5F, top, 0.5F));
            String name = MODELS.get(shape);
            assertEquals(15, base[0], TOLERANCE_PX, name);
            assertEquals(ArmSolver.baseY(spot), base[1], TOLERANCE_PX, name);
            assertEquals(-4, base[2], TOLERANCE_PX, name);
            assertEquals(base[0] + spot.dirX() * length, end[0], TOLERANCE_PX, name);
            assertEquals(base[1] + spot.dirY() * length, end[1], TOLERANCE_PX, name);
            assertEquals(base[2] + spot.dirZ() * length, end[2], TOLERANCE_PX, name);
        }
    }

    /** Returns a place that keeps each look in a list. The mod's items are not registered here. */
    private static PlacedEgg placedEgg(List<EggLook> looks) {
        return new PlacedEgg(look -> {
            looks.add(look);
            return ItemStack.EMPTY;
        });
    }

    private static SpeciesProjection species(Identifier eggModel, int tint) {
        return species(eggModel, tint, 1F);
    }

    private static SpeciesProjection species(Identifier eggModel, int tint, float eggScale) {
        return new SpeciesProjection(
                Constants.modLoc("test"),
                1,
                "",
                List.of(),
                Optional.of(eggModel),
                tint,
                1,
                1,
                10,
                10,
                1,
                eggScale);
    }

    private static List<Matrix4f> draw(
            PlacedEgg egg,
            EggItems items,
            EggsInNest.Drawing drawing,
            EggSpot spot,
            @Nullable SpeciesProjection species) {
        egg.show(drawing, spot, species, false);
        egg.pose(ArmEvent.AT_REST, 0, 0, false, SEED, 0, 0, false);
        return submit(egg, items);
    }

    /** Returns the pose of each item layer that the egg submits. */
    private static List<Matrix4f> submit(PlacedEgg egg, EggItems items) {
        List<Matrix4f> poses = new ArrayList<>();
        var tasks =
                new SubmitNodeStorage() {
                    @Override
                    public void submitItem(
                            PoseStack poseStack,
                            ItemDisplayContext context,
                            int light,
                            int overlay,
                            int outline,
                            int[] tints,
                            List<BakedQuad> quads,
                            ItemStackRenderState.FoilType foil) {
                        poses.add(new Matrix4f(poseStack.last().pose()));
                    }
                };
        egg.submit(items, new PoseStack(), tasks, 0);
        return poses;
    }

    /** Stands in for the client's item models: one layer with these corners for each stack. */
    private static final class EggItems extends ItemModelResolver {
        private final Vector3fc[] corners;
        private int resolved;

        /**
         * Makes the models.
         *
         * @param corners the corners of the egg from its base centre, in pixels
         */
        EggItems(List<double[]> corners) {
            super(null);
            this.corners =
                    corners.stream()
                            .map(corner ->
                                    new Vector3f(
                                                    (float) corner[0] + 8,
                                                    (float) corner[1],
                                                    (float) corner[2] + 8)
                                            .div(16))
                            .toArray(Vector3fc[]::new);
        }

        @Override
        public void updateForTopItem(
                ItemStackRenderState output,
                ItemStack item,
                ItemDisplayContext context,
                @Nullable Level level,
                @Nullable ItemOwner owner,
                int seed) {
            resolved++;
            output.clear();
            output.newLayer().setExtents(() -> corners);
        }
    }

    @Test
    void eachEggRestsOnTheTrayAtItsSpotAlongItsDirection() throws IOException {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            List<double[]> corners = eggCorners(shape);
            for (float pitch : new float[] {80, 55, 25}) {
                for (float yawOffset : new float[] {-60, 0, 45}) {
                    EggSpot spot = EggSpot.of(12, -3, pitch, yawOffset, shape);
                    String place = MODELS.get(shape) + " " + pitch + "/" + yawOffset;
                    double lowest = Double.POSITIVE_INFINITY;
                    for (double[] corner : corners) {
                        lowest = Math.min(lowest, inNest(spot, 0, 0, corner)[1]);
                    }
                    assertEquals(TRAY_Y, lowest, TOLERANCE_PX, place);

                    double[] base = inNest(spot, 0, 0, new double[] {0, 0, 0});
                    assertEquals(12, base[0], TOLERANCE_PX, place);
                    assertEquals(-3, base[2], TOLERANCE_PX, place);
                    double length = EggShapes.lengthPx(shape);
                    // The item is twice as large as the egg in the nest.
                    double[] top = inNest(spot, 0, 0, new double[] {0, 2 * length, 0});
                    assertEquals(base[0] + spot.dirX() * length, top[0], TOLERANCE_PX, place);
                    assertEquals(base[1] + spot.dirY() * length, top[1], TOLERANCE_PX, place);
                    assertEquals(base[2] + spot.dirZ() * length, top[2], TOLERANCE_PX, place);
                }
            }
        }
    }

    /** The egg leans toward the arm and back, about its base, and not to a side. */
    @Test
    void aWobbleRocksTheEggAlongItsDirectionAlsoWhenItIsTurned() {
        EggSpot spot = EggSpot.of(18, 5, 60, 30, EggShapes.NORMAL);
        double level = Math.hypot(spot.dirX(), spot.dirZ());
        for (float spin : new float[] {0, 180, 73}) {
            double[] base = inNest(spot, spin, 4, new double[] {0, 0, 0});
            double[] top = inNest(spot, spin, 4, new double[] {0, 10, 0});
            assertEquals(18, base[0], TOLERANCE_PX);
            assertEquals(5, base[2], TOLERANCE_PX);
            double lean = Math.toRadians(90 - 60 + 4);
            double out = 5 * Math.sin(lean) / level;
            assertEquals(base[0] + spot.dirX() * out, top[0], TOLERANCE_PX);
            assertEquals(base[1] + 5 * Math.cos(lean), top[1], TOLERANCE_PX);
            assertEquals(base[2] + spot.dirZ() * out, top[2], TOLERANCE_PX);
        }
    }

    /**
     * The drawn claw and the drawn egg turn as one piece: each corner of the egg keeps its distance
     * to each corner of both fingers. So the two turn to the same side, about the same line.
     */
    @Test
    void theEggTurnsWithTheClawThatHoldsIt() throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        ArmBones bones = new ArmBones();
        ArmFrame frame = new ArmFrame();
        for (int shape = 0; shape < MODELS.size(); shape++) {
            EggSpot spot = EggSpot.of(13.5F, 6.5F, 70, 45, shape);
            for (int chainStep = 1; chainStep <= 2; chainStep++) {
                // The first turn swings the egg to a new direction, the second turns it in place.
                EggSpot end = chainStep == 1 ? EggSpot.of(13.5F, 6.5F, 40, -30, shape) : null;
                ArmEvent event = turn(spot, 0, chainStep, 180).endingAt(end, 4 - chainStep);
                int spinStart = chainStep == 1 ? 95 : 50;
                List<Double> held = null;
                for (int ticks = 0; ticks <= ArmTimeline.SPIN; ticks += 5) {
                    int time = spinStart + ticks;
                    ArmTimeline.pose(event, time, 0, frame);
                    bones.set(frame);
                    bones.turn(incubator.snapshots());
                    float spin = EggsInNest.spin(event, 0, 180, time, 0);
                    var lean = new ArmTimeline.EggLean();
                    lean.set(spot, event, 0, time, 0);
                    List<Double> gaps = gaps(incubator, spot, lean, spin, eggCorners(shape));
                    if (held == null) {
                        held = gaps;
                    }
                    assertGaps(held, gaps, MODELS.get(shape) + " at tick " + time);
                }
            }
        }
    }

    private static List<Double> gaps(
            BakedIncubator incubator,
            EggSpot spot,
            ArmTimeline.EggLean lean,
            float spin,
            List<double[]> egg) {
        List<double[]> claw = new ArrayList<>();
        for (String finger : List.of("RoboticHand5", "RoboticHand6")) {
            var cube = incubator.cubes(finger).getFirst();
            for (int corner = 0; corner < BakedIncubator.CORNERS; corner++) {
                claw.add(incubator.drawn(finger, BakedIncubator.corner(cube, corner)));
            }
        }
        List<Double> gaps = new ArrayList<>();
        for (double[] corner : egg) {
            double[] drawn = inNest(spot, lean, spin, 0, corner);
            for (double[] point : claw) {
                gaps.add(
                        Math.hypot(
                                Math.hypot(drawn[0] - point[0], drawn[1] - point[1]),
                                drawn[2] - point[2]));
            }
        }
        return gaps;
    }

    private static void assertGaps(List<Double> expected, List<Double> actual, String place) {
        for (int i = 0; i < expected.size(); i++) {
            // The drawn elbow is 0.0125 px off the solved one.
            assertEquals(expected.get(i), actual.get(i), 0.05, place);
        }
    }

    /** Returns where a point of an egg model is drawn, from its base centre in item pixels. */
    private static double[] inNest(EggSpot spot, float spin, float wobble, double[] point) {
        var lean = new ArmTimeline.EggLean();
        lean.set(spot, ArmEvent.AT_REST, 0, 0, 0);
        return inNest(spot, lean, spin, wobble, point);
    }

    private static double[] inNest(
            EggSpot spot, ArmTimeline.EggLean lean, float spin, float wobble, double[] point) {
        PoseStack poses = new PoseStack();
        EggsInNest.place(poses, spot, lean, spin, wobble, new Quaternionf());
        // The egg is an item, so its x is not mirrored on the way in.
        Vector3f item = new Vector3f((float) point[0], (float) point[1], (float) point[2]);
        return BakedIncubator.toFile(poses, item.div(16));
    }

    private static List<double[]> eggCorners(int shape) throws IOException {
        List<double[]> corners = new ArrayList<>();
        var file =
                BakedIncubator.read(
                        "/assets/projectnublar/models/egg/" + MODELS.get(shape) + ".json");
        for (JsonElement element : file.getAsJsonArray("elements")) {
            double[] from = BakedIncubator.numbers(element.getAsJsonObject(), "from");
            double[] to = BakedIncubator.numbers(element.getAsJsonObject(), "to");
            for (int corner = 0; corner < BakedIncubator.CORNERS; corner++) {
                corners.add(
                        new double[] {
                            ((corner & 1) == 0 ? from : to)[0] - 8,
                            ((corner & 2) == 0 ? from : to)[1],
                            ((corner & 4) == 0 ? from : to)[2] - 8
                        });
            }
        }
        return corners;
    }
}
