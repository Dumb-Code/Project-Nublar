package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderer;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The rules of the Edit tab's preview (F1.5 Task 17, D811): the fit at every angle, the player's
 * scale and place, the turn, the zoom toward the pointer, the drawn depth, the censor, the room
 * left of a panel in each frame of the box's spring, when the preview shows its animal again, and
 * the frame in which a dragged colour shows.
 */
class EditPreviewTest {
    private static final double TOLERANCE = 1.0e-3;

    /** One frame at 60 FPS, in seconds. */
    private static final double FRAME_60_FPS = 1.0 / 60.0;

    /** More frames than the box's spring takes to come to rest. */
    private static final int SPRING_FRAMES = 120;

    /** The steps of the wheel from one whole zoom to the next. */
    private static final int WHEEL_STEPS_PER_ZOOM = Math.round(1 / PreviewView.ZOOM_STEP);

    /** The censor value of the default config, and the model and the drive of a show. */
    private static final int CENSOR_BELOW = 30;

    private static final Object MODEL = new Object();
    private static final Object DRIVE = new Object();

    /** The page's left top corner in GUI pixels, for the models' picture. */
    private static final int ORIGIN_X = 40;

    private static final int ORIGIN_Y = 30;

    /** A stand-in animal's turning circle and height at scale 1, in blocks. */
    private static final EntityDimensions STAND_IN = EntityDimensions.scalable(2.0F, 1.5F);

    /** The vanilla player: 0.6 by 1.8 blocks. */
    private static final EntityDimensions PLAYER = EntityDimensions.scalable(0.6F, 1.8F);

    /** {@code BrachiosaurusEntity}'s model bounds (reach 4.666, top 7.723) at its scale 1.61. */
    private static final EntityDimensions BRACHIOSAURUS =
            EntityDimensions.scalable(2 * 4.666F, 7.723F).scale(1.61F);

    /** {@code TyrannosaurusRexEntity}'s model bounds (reach 6.194, top 4.023) at its scale 1. */
    private static final EntityDimensions TYRANNOSAURUS =
            EntityDimensions.scalable(2 * 6.194F, 4.023F);

    /** {@code VelociraptorEntity}'s model bounds (reach 5.174, top 3.490) at its scale 0.6. */
    private static final EntityDimensions VELOCIRAPTOR =
            EntityDimensions.scalable(2 * 5.174F, 3.490F).scale(0.6F);

    private static final EditLayout WIDE = EditLayout.forFrame(false);

    private static final String PREVIEW_KEY = "gui.projectnublar.sequencer.edit.preview.";

    /** A window that has the pointer everywhere, for the buttons on the preview. */
    private static final PreviewHand.Window WINDOW =
            new PreviewHand.Window() {
                @Override
                public boolean isPointerOn(double mouseX, double mouseY) {
                    return true;
                }

                @Override
                public int left() {
                    return WIDE.preview.left();
                }

                @Override
                public int top() {
                    return WIDE.preview.top();
                }

                @Override
                public int right() {
                    return WIDE.preview.right();
                }

                @Override
                public int bottom() {
                    return WIDE.preview.bottom();
                }
            };

    /** The Inspect view over the page (D811). */
    private static final ScreenRectangle INSPECT = WIDE.inspect;

    /** The chip row above the animal and the ring under it, as the preview keeps them free. */
    private static final int CHIP_ROW = 15;

    private static final int FLOOR_ABOVE_BOTTOM = 12;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theAdultBrachiosaurusFitsTheBoxAtEveryAngle() {
        for (boolean panelOpen : new boolean[] {false, true}) {
            ScreenRectangle box = EditLayout.previewBox(panelOpen);
            PreviewFit.Fit fit =
                    PreviewFit.fit(box, PreviewFit.Stage.PREVIEW, BRACHIOSAURUS, PLAYER);

            assertFitsAtEveryAngle(box, fit, BRACHIOSAURUS);
            assertIsTheLargestFit(box, fit, BRACHIOSAURUS);
        }
    }

    @Test
    void theAdultTyrannosaurusFitsWithAThirtyPercentSizeEdit() {
        EntityDimensions edited = TYRANNOSAURUS.scale(1.3F);
        ScreenRectangle box = EditLayout.previewBox(false);
        PreviewFit.Fit plain = PreviewFit.fit(box, PreviewFit.Stage.PREVIEW, TYRANNOSAURUS, PLAYER);
        PreviewFit.Fit fit = PreviewFit.fit(box, PreviewFit.Stage.PREVIEW, edited, PLAYER);

        assertFitsAtEveryAngle(box, fit, edited);
        assertIsTheLargestFit(box, fit, edited);
        // The larger animal is drawn smaller per block: its size shows beside the player.
        assertEquals(plain.pixelsPerBlock() / 1.3F, fit.pixelsPerBlock(), TOLERANCE);
    }

    @Test
    void thePlayerHasTheAnimalsScale() {
        ScreenRectangle box = EditLayout.previewBox(false);
        // A small animal: the player beside it is the taller one and sets the scale.
        EntityDimensions small = EntityDimensions.scalable(1.0F, 0.5F);
        PreviewFit.Fit fit = PreviewFit.fit(box, PreviewFit.Stage.PREVIEW, small, PLAYER);

        float playerTop = fit.floorY() - PLAYER.height() * fit.pixelsPerBlock();
        assertEquals(box.top() + CHIP_ROW, playerTop, TOLERANCE);
        assertPlayerInside(box, fit);
        // A large animal sets the one scale; at it the player is small beside the animal.
        PreviewFit.Fit large = PreviewFit.fit(box, PreviewFit.Stage.PREVIEW, BRACHIOSAURUS, PLAYER);
        float roomHeight = box.height() - FLOOR_ABOVE_BOTTOM - CHIP_ROW;
        assertEquals(roomHeight, BRACHIOSAURUS.height() * large.pixelsPerBlock(), TOLERANCE);
        float playerHeight = PLAYER.height() * large.pixelsPerBlock();
        assertEquals(
                PLAYER.height() / BRACHIOSAURUS.height(), playerHeight / roomHeight, TOLERANCE);
        // The mock-up's place of the player, 19 px from the left, while its arms fit there.
        assertEquals(box.left() + 19, large.playerX(), TOLERANCE);
    }

    @Test
    void aSmallSpeciesLeavesRoomForThePlayersArmsInTheInspectView() {
        PreviewFit.Fit fit =
                PreviewFit.fit(INSPECT, PreviewFit.Stage.INSPECT, VELOCIRAPTOR, PLAYER);

        // The drawn arms, not the 0.6-block box, stay inside the view: the player steps right.
        assertTrue(PreviewFit.PLAYER_DRAWN_HALF_WIDTH > PLAYER.width() / 2);
        assertPlayerInside(INSPECT, fit);
        assertTrue(fit.playerX() > INSPECT.left() + 19);
        assertFitsAtEveryAngle(INSPECT, fit, VELOCIRAPTOR, PreviewFit.Stage.INSPECT);
    }

    @Test
    void theAngleGrowsWithTimeAndADragAddsToIt() {
        PreviewView view = new PreviewView();
        assertEquals(CardModel.START_DEGREES, view.degrees(), TOLERANCE);

        view.turn(0.5);
        assertEquals(40 + 15, view.degrees(), TOLERANCE);
        view.drag(30);
        assertEquals(85, view.degrees(), TOLERANCE);
        // The slow turn goes on from where the hand left the animal.
        view.turn(0.1);
        assertEquals(88, view.degrees(), TOLERANCE);
        view.turn(10.0);
        assertEquals((88 + 300) % 360, view.degrees(), TOLERANCE);
    }

    @Test
    void reducedMotionStandsStill() {
        assertTrue(EditPreview.turnsByItself(false, false, false));
        assertFalse(EditPreview.turnsByItself(true, false, false));
        // A drag holds the animal: the slow turn waits, the hand turns it.
        assertFalse(EditPreview.turnsByItself(false, true, false));
        PreviewView view = new PreviewView();
        view.drag(-50);
        assertEquals(350, view.degrees(), TOLERANCE);
    }

    @Test
    void aPausedPreviewDoesNotTurnByItself() {
        PreviewView view = new PreviewView();
        PreviewPauseButton button = new PreviewPauseButton(view, WINDOW);
        assertTrue(EditPreview.turnsByItself(false, false, view.isPaused()));
        assertEquals(Component.translatable(PREVIEW_KEY + "pause"), button.getMessage());

        button.onPress(null);
        assertFalse(EditPreview.turnsByItself(false, false, view.isPaused()));
        assertEquals(Component.translatable(PREVIEW_KEY + "play"), button.getMessage());

        button.onPress(null);
        assertTrue(EditPreview.turnsByItself(false, false, view.isPaused()));
        assertEquals(Component.translatable(PREVIEW_KEY + "pause"), button.getMessage());
    }

    @Test
    void reducedMotionHidesThePauseButton() {
        PreviewPauseButton button = new PreviewPauseButton(new PreviewView(), WINDOW);
        try {
            MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
            assertTrue(button.follow(true), "the hint gets the button's room");
            assertFalse(button.visible);
            assertFalse(button.isMouseOver(1, 1), "a hidden button takes a click");
            assertFalse(button.follow(true));

            // The setting can change while the preview shows.
            MotionSettings.setSource(MotionSettings.DEFAULTS);
            assertTrue(button.follow(true));
            assertTrue(button.visible);
            assertTrue(button.isMouseOver(1, 1));
            assertTrue(button.follow(false), "the button goes with its preview");
            assertFalse(button.visible);
        } finally {
            MotionSettings.setSource(MotionSettings.DEFAULTS);
        }
    }

    @Test
    void aClickOnThePreviewKeepsAnOpenGenePanel() {
        assertTrue(EditPreview.keepsPanel(true, true));
        // With no panel open there is nothing to keep: the page goes on as before.
        assertFalse(EditPreview.keepsPanel(false, true));
    }

    @Test
    void aClickBesideThePreviewStillClosesIt() {
        // The same open panel: a click on the preview keeps it, a click beside it does not.
        assertTrue(EditPreview.keepsPanel(true, true));
        assertFalse(EditPreview.keepsPanel(true, false));
        assertFalse(EditPreview.keepsPanel(false, false));
    }

    @Test
    void belowThirtyPercentTheAnimalIsCensoredAndAtThirtyItIsNot() {
        int below = EditGates.DEFAULTS.previewCensorBelow();
        assertEquals(30, below);

        assertTrue(EditPreview.isCensored(0, below));
        assertTrue(EditPreview.isCensored(29.99, below));
        assertFalse(EditPreview.isCensored(30, below));
        assertFalse(EditPreview.isCensored(100, below));
    }

    @Test
    void theAnimalOfAMaleChoiceIsMaleAndTheCandidateDoesNotChange() {
        StandInAnimals animals = new StandInAnimals();
        PreviewSubject<Object> subject = shownCow(animals);
        DinoData candidate = new DinoData().withGenderChoice(GenderChoice.MALE, false);

        subject.showGenome(candidate, sources());

        DinoData shown = animals.genome;
        assertNotNull(shown, "the animal got no genome");
        assertEquals(Gender.MALE, shown.gender());
        assertTrue(shown.isGenderRolled());
        assertEquals(GenderChoice.MALE, shown.genderChoice());
        assertEquals(Gender.FEMALE, candidate.gender());
        assertTrue(candidate.variation().isEmpty(), "the candidate gained a rolled value");
    }

    @Test
    void theAnimalOfAFemaleChoiceIsFemale() {
        StandInAnimals animals = new StandInAnimals();
        PreviewSubject<Object> subject = shownCow(animals);

        subject.showGenome(new DinoData().withGenderChoice(GenderChoice.FEMALE, true), sources());

        assertNotNull(animals.genome, "the animal got no genome");
        assertEquals(Gender.FEMALE, animals.genome.gender());
        assertTrue(animals.genome.isGenderRolled());
    }

    @Test
    void theAnimalOfARandomChoiceGetsTheCandidateAsItIs() {
        StandInAnimals animals = new StandInAnimals();
        PreviewSubject<Object> subject = shownCow(animals);
        DinoData candidate = new DinoData();

        subject.showGenome(candidate, sources());

        assertSame(candidate, animals.genome);
    }

    @Test
    void noAnimalGetsNoGenome() {
        StandInAnimals animals = new StandInAnimals();
        PreviewSubject<Object> subject = new PreviewSubject<>(animals);

        subject.showGenome(new DinoData().withGenderChoice(GenderChoice.MALE, true), sources());

        assertNull(animals.genome);
    }

    /**
     * Half a bee in the mix: each layer that the player did not colour shows the bee's colour at a
     * tint strength of 60 %, with a sex picked and with Random. The candidate, which the page sends
     * to the server, holds no rolled value.
     */
    @Test
    void thePreviewShowsTheTintAndTheCandidateHoldsNoRolledValue() {
        Map<EntityType<?>, GeneData> loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.BEE,
                        new GeneData(Map.of(), Map.of("base", List.of(0xE6C15E, 0x5A3023)))));
        try {
            for (GenderChoice choice : GenderChoice.values()) {
                StandInAnimals animals = new StandInAnimals();
                LayerColour picked = new LayerColour(0x336699, 80, 90, 70);
                DinoData candidate =
                        new DinoData()
                                .withGenderChoice(choice, false)
                                .withLayerColours(Map.of(VariantLayer.ownSet("belly"), picked));
                candidate.addEntity(new DinoData.EntityInfo(EntityTypes.BEE, null), 50);

                shownCow(animals).showGenome(candidate, sources("base", "belly", "stripes"));

                DinoData shown = animals.genome;
                assertNotNull(shown, "the animal got no genome");
                assertEquals(new LayerColour(0xE6C15E, 100, 100, 60), shown.colourOf("base"));
                assertEquals(new LayerColour(0x5A3023, 100, 100, 60), shown.colourOf("stripes"));
                assertEquals(picked, shown.colourOf("belly"), "the player's colour");
                Gender sex = choice == GenderChoice.MALE ? Gender.MALE : Gender.FEMALE;
                assertEquals(sex, shown.gender());
                assertEquals(choice != GenderChoice.RANDOM, shown.isGenderRolled());
                assertTrue(candidate.variation().isEmpty(), "the candidate gained a rolled value");
                assertTrue(candidate.colourOf("base").isUnset(), "the candidate gained a colour");
            }
        } finally {
            GeneTable.publishLoaded(loadedBefore);
        }
    }

    /** What the page knows, with these colour layers of the base species and the gene table. */
    static EditModel.Sources sources(String... layers) {
        List<BaseSpecies.ColourLayer> colourLayers =
                Stream.of(layers)
                        .map(layer -> new BaseSpecies.ColourLayer(VariantLayer.ownSet(layer), null))
                        .toList();
        return new EditModel.Sources(
                DriveData.EMPTY,
                GeneTable.current(),
                EditGates.DEFAULTS,
                RiskCoefficients.DEFAULTS,
                new BaseSpecies(true, false, false, List.of(VariantLayer.OWN_SET), colourLayers),
                _ -> EditModel.BASE_COLOURS);
    }

    /** A subject that shows a cow, the animal of the stand-ins. */
    private static PreviewSubject<Object> shownCow(StandInAnimals animals) {
        PreviewSubject<Object> subject = new PreviewSubject<>(animals);
        subject.showsAgain(MODEL, DRIVE, CENSOR_BELOW);
        subject.makesNewAnimal(EntityTypes.COW);
        return subject;
    }

    @Test
    void theStaticShowsANewFrameEveryTenthOfASecond() {
        assertEquals(0, EditPreview.staticFrame(0));
        assertEquals(0, EditPreview.staticFrame(0.09));
        assertEquals(1, EditPreview.staticFrame(0.1));
        assertEquals(3, EditPreview.staticFrame(0.35));
        assertEquals(0, EditPreview.staticFrame(0.4));
    }

    @Test
    void thePreviewMovesLeftWhileAPanelIsOpen() {
        ScreenRectangle wideBox = WIDE.preview;
        ScreenRectangle narrowBox = WIDE.besidePanel;
        PreviewFit.Fit wide =
                PreviewFit.fit(wideBox, PreviewFit.Stage.PREVIEW, TYRANNOSAURUS, PLAYER);
        PreviewFit.Fit narrow =
                PreviewFit.fit(narrowBox, PreviewFit.Stage.PREVIEW, TYRANNOSAURUS, PLAYER);

        assertTrue(narrow.centreX() < wide.centreX());
        assertTrue(
                narrow.centreX() + TYRANNOSAURUS.width() / 2 * narrow.pixelsPerBlock()
                        <= WIDE.picker.left());
        // The box narrows on the spring, and the animal stays in the middle of it.
        assertEquals(wideBox.right(), PreviewFit.edge(0, wideBox.right(), narrowBox.right()));
        assertEquals(narrowBox.right(), PreviewFit.edge(1, wideBox.right(), narrowBox.right()));
        int halfWay = PreviewFit.edge(0.5F, wideBox.right(), narrowBox.right());
        assertTrue(halfWay < wideBox.right() && halfWay > narrowBox.right());
        assertEquals(wide.centreX(), PreviewView.middle(wideBox.left(), wideBox.right()));
        assertEquals(narrow.centreX(), PreviewView.middle(narrowBox.left(), narrowBox.right()));
    }

    @Test
    void whileAPanelIsOpenTheZoomCentresOnTheNarrowBox() {
        ScreenRectangle wideBox = EditLayout.previewBox(false);
        ScreenRectangle narrowBox = EditLayout.previewBox(true);
        int middle = PreviewView.middle(narrowBox.left(), narrowBox.right());
        PreviewView view = new PreviewView();
        // Zoomed toward the right side of the wide box, before the picker opens.
        for (int step = 0; step < 3; step++) {
            zoomAt(view, WHEEL_STEPS_PER_ZOOM, wideBox.right() - 10, wideBox.top() + 50, wideBox);
        }
        assertEquals(PreviewView.MAX_ZOOM, view.zoom());

        // The box narrows: the pan is cut to it, so the zoomed preview still covers the box.
        clampPan(view, narrowBox);
        assertTrue(screenX(view, narrowBox.left(), narrowBox) <= narrowBox.left() + TOLERANCE);
        assertTrue(screenX(view, narrowBox.right(), narrowBox) >= narrowBox.right() - TOLERANCE);
        // A centred 4x zoom keeps the animal in the middle of the narrow box.
        view.centre();
        assertEquals(middle, view.screenX(middle, middle), TOLERANCE);
    }

    @Test
    void theInspectViewDrawsTheAnimalLargerAndStillWhole() {
        PreviewFit.Fit box =
                PreviewFit.fit(
                        EditLayout.previewBox(false),
                        PreviewFit.Stage.PREVIEW,
                        BRACHIOSAURUS,
                        PLAYER);
        PreviewFit.Fit fit =
                PreviewFit.fit(INSPECT, PreviewFit.Stage.INSPECT, BRACHIOSAURUS, PLAYER);

        assertTrue(fit.pixelsPerBlock() > box.pixelsPerBlock());
        assertTrue(fit.floorY() - BRACHIOSAURUS.height() * fit.pixelsPerBlock() >= INSPECT.top());
        assertTrue(fit.floorY() < INSPECT.bottom());
        // The odd width: the middle is a whole pixel, and the turning circle is inside the edges.
        assertEquals(Math.round(fit.centreX()), fit.centreX(), TOLERANCE);
        assertFitsAtEveryAngle(INSPECT, fit, BRACHIOSAURUS, PreviewFit.Stage.INSPECT);
        PreviewFit.Fit tyrannosaurus =
                PreviewFit.fit(INSPECT, PreviewFit.Stage.INSPECT, TYRANNOSAURUS, PLAYER);
        assertFitsAtEveryAngle(INSPECT, tyrannosaurus, TYRANNOSAURUS, PreviewFit.Stage.INSPECT);
    }

    @Test
    void aZoomKeepsThePointUnderThePointerInPlace() {
        PreviewView view = new PreviewView();
        ScreenRectangle window = EditLayout.previewBox(false);
        float pointerX = 150;
        float pointerY = 50;

        zoomAt(view, WHEEL_STEPS_PER_ZOOM, pointerX, pointerY, window);
        assertEquals(pointerX, screenX(view, pointerX, window), TOLERANCE);
        assertEquals(pointerY, screenY(view, pointerY, window), TOLERANCE);
        // The point under the pointer at 2x stays there at 3x as well.
        zoomAt(view, WHEEL_STEPS_PER_ZOOM, pointerX, pointerY, window);
        assertEquals(pointerX, screenX(view, pointerX, window), TOLERANCE);
        assertEquals(pointerY, screenY(view, pointerY, window), TOLERANCE);
    }

    @Test
    void aZoomAtTheEdgeShowsNothingPastThePreview() {
        PreviewView view = new PreviewView();
        for (ScreenRectangle window :
                new ScreenRectangle[] {EditLayout.previewBox(false), INSPECT}) {
            for (int step = 0; step < 3; step++) {
                zoomAt(
                        view,
                        WHEEL_STEPS_PER_ZOOM,
                        window.left() - 40,
                        window.bottom() + 40,
                        window);
            }
            assertTrue(screenX(view, window.left(), window) <= window.left() + TOLERANCE);
            assertTrue(screenX(view, window.right(), window) >= window.right() - TOLERANCE);
            assertTrue(screenY(view, window.top(), window) <= window.top() + TOLERANCE);
            assertTrue(screenY(view, window.bottom(), window) >= window.bottom() - TOLERANCE);
            // Back at 1x every point is where it was.
            zoomAt(view, -3 * WHEEL_STEPS_PER_ZOOM, 0, 0, window);
            assertEquals(window.left(), screenX(view, window.left(), window), TOLERANCE);
            assertEquals(window.top(), screenY(view, window.top(), window), TOLERANCE);
        }
    }

    @Test
    void aDoubleClickResetsTheZoomAndTheTurn() {
        PreviewView view = new PreviewView();
        ScreenRectangle window = EditLayout.previewBox(false);
        zoomAt(view, 1, 150, 50, window);
        zoomAt(view, 1, 150, 50, window);
        view.drag(70);

        view.reset();
        assertEquals(PreviewView.MIN_ZOOM, view.zoom());
        assertEquals(CardModel.START_DEGREES, view.degrees(), TOLERANCE);
        assertEquals(150, screenX(view, 150, window), TOLERANCE);
        assertEquals(50, screenY(view, 50, window), TOLERANCE);
    }

    @Test
    void theZoomedGroupStaysInsideTheDrawnDepth() {
        for (EntityDimensions animal : new EntityDimensions[] {TYRANNOSAURUS, BRACHIOSAURUS}) {
            PreviewFit.Fit fit = PreviewFit.fit(INSPECT, PreviewFit.Stage.INSPECT, animal, PLAYER);
            float perBlock = fit.pixelsPerBlock() * PreviewView.MAX_ZOOM;
            float radius = animal.width() / 2 * perBlock;
            // The far side of the turning animal, and the near side of the player in front of it.
            float far = -radius;
            float near = radius + PreviewFit.PLAYER_DRAWN_HALF_WIDTH * perBlock;
            for (int guiScale = 1; guiScale <= 8; guiScale++) {
                float depth =
                        GuiEntityGroupRenderer.depthRange(
                                (INSPECT.width() - 2) * guiScale,
                                (INSPECT.height() - 2) * guiScale);
                assertTrue(
                        near * guiScale <= depth, "The near side leaves the depth at " + guiScale);
                assertTrue(
                        far * guiScale >= -depth, "The far side leaves the depth at " + guiScale);
            }
        }
        // Vanilla's 1,000 px would cut a 4x Tyrannosaurus at GUI scale 4.
        PreviewFit.Fit fit =
                PreviewFit.fit(INSPECT, PreviewFit.Stage.INSPECT, TYRANNOSAURUS, PLAYER);
        float radius = TYRANNOSAURUS.width() / 2 * fit.pixelsPerBlock() * PreviewView.MAX_ZOOM;
        assertTrue(radius * 4 > GuiEntityGroupRenderer.VANILLA_DEPTH);
    }

    @Test
    void eachFrameOfTheBoxsSpringFitsTheAnimalInItsWholePixelWidth() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
        ScreenRectangle wideBox = WIDE.preview;
        ScreenRectangle narrowBox = WIDE.besidePanel;
        EntityDimensions[] animals = {TYRANNOSAURUS, TYRANNOSAURUS.scale(1.3F), BRACHIOSAURUS};
        boolean overshot = false;
        // A picker opens and closes: the box narrows and widens on its spring at 60 FPS.
        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 0);
        for (int target = 1; target >= 0; target--) {
            spring.set(target);
            for (int frame = 0; frame < SPRING_FRAMES; frame++) {
                spring.step(FRAME_60_FPS);
                overshot |= spring.value() > 1 || spring.value() < 0;
                float part = PreviewFit.boxPart(spring.value());
                int right = PreviewFit.edge(part, wideBox.right(), narrowBox.right());
                assertTrue(right >= narrowBox.right() && right <= wideBox.right());
                ScreenRectangle room =
                        new ScreenRectangle(
                                wideBox.left(),
                                wideBox.top(),
                                right - wideBox.left(),
                                wideBox.height());
                for (EntityDimensions animal : animals) {
                    PreviewFit.Fit fit =
                            PreviewFit.fit(room, PreviewFit.Stage.PREVIEW, animal, PLAYER);
                    assertFitsAtEveryAngle(room, fit, animal);
                    assertPlayerInside(room, fit);
                }
            }
        }
        // The spring passes its end, and the box still stays between the narrow and the wide one.
        assertTrue(overshot);
    }

    @Test
    void anOpenPanelTakesThePointerAtOnceWhileTheBoxNarrows() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
        ScreenRectangle wideBox = WIDE.preview;
        ScreenRectangle narrowBox = WIDE.besidePanel;
        ScreenRectangle panel = WIDE.picker;
        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 0);
        spring.set(1);
        for (int frame = 0; frame < SPRING_FRAMES; frame++) {
            spring.step(FRAME_60_FPS);
            float part = PreviewFit.boxPart(spring.value());
            int right = PreviewFit.edge(part, wideBox.right(), narrowBox.right());
            int hitRight = WIDE.hitRight(false, true, right);
            // A wheel turn over the picker goes to the picker, also while the box still covers it.
            assertTrue(panel.left() >= hitRight, "The preview takes the wheel over the picker");
            assertEquals(Math.min(right, narrowBox.right()), hitRight);
        }
        // With the panel closed the whole box takes the pointer; the Inspect view takes all of it.
        assertEquals(wideBox.right(), WIDE.hitRight(false, false, wideBox.right()));
        assertEquals(INSPECT.right(), WIDE.hitRight(true, true, INSPECT.right()));
    }

    @Test
    void besideTheColourWindowTheNameIsCutAndThePercentStaysWhole() {
        var font = new EditNarrowLayoutTest.TestFont();
        Component name = Component.literal("Brachiosaurus");
        Component suffix = Component.literal(" · 100%");
        FittedText title = EditPreview.fitTitle(name, suffix, 82, font);
        assertEquals("Brach… · 100%", title.shown().getString());
        assertEquals(78, title.width());
        assertTrue(title.cut());
        assertEquals("Brachiosaurus · 100%", title.full().getString());
    }

    @Test
    void aClickOnALayerMakesThePreviewAgainWithTheSameEditModel() {
        var animals = new StandInAnimals();
        var subject = new PreviewSubject<>(animals);
        var window = new ColourTry();
        EditModel model =
                ColourControlTest.model(ColourControlTest.genome(), ColourControlTest.SPECIES);
        subject.makesNewAnimal(EntityTypes.HORSE);
        assertTrue(subject.showsAgain(model, DRIVE, CENSOR_BELOW, null));
        window.select(VariantLayer.ownSet("stripes"));
        Gender sex = ColourRules.layerGender(model, window.selected());
        assertTrue(subject.showsAgain(model, DRIVE, CENSOR_BELOW, sex));
        subject.showGenome(model.candidate(), model.sources());
        assertNotNull(animals.genome);
        assertEquals(Gender.MALE, animals.genome.gender());
        assertFalse(subject.showsAgain(model, DRIVE, CENSOR_BELOW, sex));
        assertTrue(subject.showsAgain(model, DRIVE, CENSOR_BELOW, null));
        subject.showGenome(model.candidate(), model.sources());
        assertNotNull(animals.genome);
        assertEquals(Gender.FEMALE, animals.genome.gender());
    }

    @Test
    void theTextsGrowOnlyOnceTheBoxIsWideAgain() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
        ScreenRectangle wideBox = WIDE.preview;
        ScreenRectangle narrowBox = WIDE.besidePanel;
        // A picker opens: the texts fit the narrow box at once.
        assertEquals(narrowBox.width(), WIDE.textRoom(false, true, wideBox.right()));
        // The picker closes: the texts keep the narrow box until the box is wide.
        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 1);
        spring.set(0);
        for (int frame = 0; frame < SPRING_FRAMES; frame++) {
            spring.step(FRAME_60_FPS);
            float part = PreviewFit.boxPart(spring.value());
            int right = PreviewFit.edge(part, wideBox.right(), narrowBox.right());
            int room = WIDE.textRoom(false, false, right);
            assertEquals(right == wideBox.right() ? wideBox.width() : narrowBox.width(), room);
        }
        assertEquals(wideBox.width(), WIDE.textRoom(false, false, wideBox.right()));
        assertEquals(INSPECT.width(), WIDE.textRoom(true, true, narrowBox.right()));
    }

    @Test
    void thePictureKeepsItsSizeAndItsCutFollowsTheBox() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
        PreviewPicture picture = new PreviewPicture();
        // A picker opens and closes: the box narrows inside the wide box and widens again.
        assertPictureFollows(picture, WIDE.preview, WIDE.besidePanel);
        // The colour window opens and closes: the box moves right and down inside its way.
        assertPictureFollows(picture, PreviewFit.COLOUR_PICTURE, PreviewFit.COLOUR_BOX);

        // A still window keeps its cut: no new rectangle in each frame.
        ScreenRectangle narrow = WIDE.besidePanel;
        ScreenRectangle sameWindow =
                new ScreenRectangle(narrow.left(), narrow.top(), narrow.width(), narrow.height());
        ScreenRectangle first =
                picture.group(List.of(), 1, WIDE.preview, ORIGIN_X, ORIGIN_Y, narrow).scissorArea();
        ScreenRectangle next =
                picture.group(List.of(), 1, WIDE.preview, ORIGIN_X, ORIGIN_Y, sameWindow)
                        .scissorArea();
        assertNotNull(first);
        assertSame(first, next);
        // A page that slides moves the cut with it.
        ScreenRectangle slid =
                picture.group(List.of(), 1, WIDE.preview, ORIGIN_X + 1, ORIGIN_Y, narrow)
                        .scissorArea();
        assertEquals(first.left() + 1, slid.left());
    }

    @Test
    void aHiddenPageMakesTheAnimalAgainOnItsNextShow() {
        StandInAnimals animals = new StandInAnimals();
        PreviewSubject<Object> subject = new PreviewSubject<>(animals);
        assertTrue(subject.showsAgain(MODEL, DRIVE, CENSOR_BELOW));
        assertTrue(subject.makesNewAnimal(EntityTypes.COW));
        assertTrue(subject.followsGeneTable());
        Object first = subject.animal();
        assertEquals(1, animals.made);
        // The next frame changes nothing.
        assertFalse(subject.showsAgain(MODEL, DRIVE, CENSOR_BELOW));
        assertFalse(subject.makesNewAnimal(EntityTypes.COW));
        assertFalse(subject.followsGeneTable());

        // The page hides: the animal is freed, and the same model, drive and base make a new
        // animal on the next show and fit it.
        subject.hide();
        assertNull(subject.animal());
        assertNull(subject.base());
        assertFalse(subject.followsGeneTable());
        assertTrue(subject.showsAgain(MODEL, DRIVE, CENSOR_BELOW));
        assertTrue(subject.makesNewAnimal(EntityTypes.COW));
        assertTrue(subject.followsGeneTable());
        assertEquals(2, animals.made);
        assertNotSame(first, subject.animal());
        // A new base makes a new animal, fitted at the same scale as well; no base, no animal.
        assertTrue(subject.makesNewAnimal(EntityTypes.PIG));
        assertTrue(subject.followsGeneTable());
        assertTrue(subject.makesNewAnimal(null));
        assertNull(subject.animal());
    }

    @Test
    void aNewCensorValueShowsTheSameAnimalAgain() {
        StandInAnimals animals = new StandInAnimals();
        PreviewSubject<Object> subject = new PreviewSubject<>(animals);
        subject.showsAgain(MODEL, DRIVE, CENSOR_BELOW);
        subject.makesNewAnimal(EntityTypes.COW);
        double dna = 25;
        assertTrue(EditPreview.isCensored(dna, CENSOR_BELOW));

        // The server's config lowers the value while the page is open: the same model and drive
        // show again, with the same animal, now not censored.
        assertTrue(subject.showsAgain(MODEL, DRIVE, 20));
        assertFalse(subject.makesNewAnimal(EntityTypes.COW));
        assertEquals(1, animals.made);
        assertFalse(EditPreview.isCensored(dna, 20));
        assertFalse(subject.showsAgain(MODEL, DRIVE, 20));
    }

    /**
     * The player drags the colour wheel in front of a herd whose skins are not ready: each frame of
     * the drag shows its own colour, and the herd waits.
     */
    @Test
    void aDraggedColourBakesInTheSameFrame() {
        PreviewRig rig = new PreviewRig();
        LegacyEntityPreview previews = new LegacyEntityPreview(EditPreview.SKIN_ROOM, rig);
        PreviewSubject<Dinosaur> subject = shownDinosaur(previews);
        int[] wheel = {0xB34D4D, 0xB3804D, 0xB3B34D, 0x80B34D, 0x4DB34D, 0x4DB380, 0x4DB3B3};

        for (int frame = 0; frame < wheel.length; frame++) {
            DinoData candidate = basePainted(wheel[frame]);
            int firstColour = 1 + 5 * frame;
            rig.looks.bakes.frame(() -> {
                rig.looks.worldAsksFor(firstColour, 5);
                subject.showGenome(candidate, sources("base"));
                previews.renderState(subject.animal());
            });

            assertEquals(frame + 1, rig.looks.bakes.uploads.size(), "one bake in each frame");
            BakerRig.Upload baked = rig.looks.bakes.uploads.getLast();
            assertEquals(rig.last().texture(), baked.texture(), "the frame draws another skin");
            assertColour(wheel[frame], baked.colour());
        }
    }

    @Test
    void anUnchangedPreviewBakesNothing() {
        PreviewRig rig = new PreviewRig();
        LegacyEntityPreview previews = new LegacyEntityPreview(EditPreview.SKIN_ROOM, rig);
        PreviewSubject<Dinosaur> subject = shownDinosaur(previews);
        subject.showGenome(basePainted(0xB34D4D), sources("base"));
        rig.looks.bakes.frame(() -> previews.renderState(subject.animal()));
        assertEquals(1, rig.looks.bakes.uploads.size());
        Identifier skin = rig.last().texture();

        for (int frame = 0; frame < 60; frame++) {
            rig.looks.bakes.frame(() -> {
                previews.age(FRAME_60_FPS);
                previews.renderState(subject.animal());
            });
            assertEquals(skin, rig.last().texture());
        }

        assertEquals(1, rig.looks.bakes.uploads.size());
        assertEquals(20, rig.last().age(), 0.01, "its clip goes on");
    }

    /** The clip of the preview goes on with the time of its frames. */
    @Test
    void eachStepOfThePreviewMakesItsAnimalOlder() {
        PreviewRig rig = new PreviewRig();
        EditPreview preview = editPreview(rig);
        preview.follow(modelOf(0xB34D4D), DriveData.EMPTY, 0, null);

        preview.step(0.25);
        preview.step(0.5);
        preview.animalState(rig.made());

        assertEquals(15, rig.last().age(), TOLERANCE);
    }

    /**
     * A piebald animal is on the screen when the player puts in another drive with the same
     * dinosaur. The look on the new drive has patches too, so it takes some frames: until it is
     * ready the animal has no skin of its own, never the one of the old drive.
     */
    @Test
    void theLookOfTheDriveBeforeNeverShowsOnTheNextDrive() {
        PreviewRig rig = new PreviewRig();
        BakerRig bakes = rig.looks.bakes;
        EditPreview preview = editPreview(rig);
        preview.follow(modelOf(0xB34D4D), DriveData.EMPTY, 0, null);
        Dinosaur before = rig.made();
        bakes.frame(() -> askPatched(bakes, before, 1));
        bakes.background.runAll();
        bakes.frame(() -> askPatched(bakes, before, 1));
        assertNotNull(askPatched(bakes, before, 1), "the look of the first drive is ready");
        assertNotNull(askPatched(bakes, before, 2), "another edit keeps the picture till its own");
        preview.view().drag(25);
        double turned = preview.view().degrees();

        preview.letGoOfDrive();
        preview.follow(modelOf(0xB34D4D), DriveData.EMPTY, 0, null);

        assertNotSame(before, rig.made());
        assertNull(askPatched(bakes, rig.made(), 2), "the look of the old drive shows");
        assertEquals(Room.PREVIEW, rig.made().drawnSkin().screenRoom());
        assertEquals(turned, preview.view().degrees(), TOLERANCE, "the player's turn stays");

        // The same drive with another edit keeps its animal.
        Dinosaur now = rig.made();
        preview.follow(modelOf(0x4DB34D), DriveData.EMPTY, 0, null);
        assertSame(now, rig.made());
    }

    /** The player zoomed and turned one dinosaur: the view of the next one starts anew. */
    @Test
    void anotherDinosaurStartsWithNoZoomAndTheStartTurn() {
        EditPreview preview = zoomedPreview();
        preview.follow(modelOf(0xB34D4D, EntityTypes.COW), DriveData.EMPTY, 0, null);
        assertViewIsNew(preview);

        EditPreview swapped = zoomedPreview();
        swapped.letGoOfDrive();
        swapped.follow(modelOf(0xB34D4D, EntityTypes.COW), DriveData.EMPTY, 0, null);
        assertViewIsNew(swapped);
    }

    /** The empty box has its ring and no zoom chip, also when the drive before was zoomed. */
    @Test
    void aDriveWithNoDinosaurLeavesNoZoom() {
        EditPreview preview = zoomedPreview();
        preview.letGoOfDrive();
        preview.follow(modelOf(0xB34D4D, null), DriveData.EMPTY, 0, null);
        assertViewIsNew(preview);

        // The dinosaur of the first drive comes back: it is a new one to the view too.
        preview.view().drag(70);
        preview.follow(modelOf(0xB34D4D), DriveData.EMPTY, 0, null);
        assertViewIsNew(preview);
    }

    /** A preview of the rig's dinosaur that the player zoomed and turned. */
    private static EditPreview zoomedPreview() {
        EditPreview preview = editPreview(new PreviewRig());
        preview.follow(modelOf(0xB34D4D), DriveData.EMPTY, 0, null);
        zoomAt(preview.view(), 4, 150, 50, EditLayout.previewBox(false));
        preview.view().drag(70);
        assertEquals(2, preview.view().zoom(), "the player's zoom");
        return preview;
    }

    private static void assertViewIsNew(EditPreview preview) {
        assertEquals(PreviewView.MIN_ZOOM, preview.view().zoom(), "zoom");
        assertEquals(CardModel.START_DEGREES, preview.view().degrees(), TOLERANCE, "turn");
    }

    private static @Nullable Identifier askPatched(BakerRig bakes, Dinosaur animal, int colour) {
        return bakes.ask(animal.drawnSkin(), BakerRig.piebald("herd", colour), Room.PREVIEW);
    }

    /** The page's model of a genome whose base layer has a colour. */
    private static EditModel modelOf(int baseColour) {
        return modelOf(baseColour, PreviewRig.DINOSAUR);
    }

    private static EditModel modelOf(int baseColour, @Nullable EntityType<?> base) {
        DinoData genome = basePainted(baseColour);
        if (base != null) {
            genome.setBaseDino(base);
        }
        return EditModel.of(genome, sources("base"));
    }

    /** A preview on its page. It reads its first font from the client, which a test has not. */
    private static EditPreview editPreview(PreviewRig rig) {
        try {
            Field instance = Minecraft.class.getDeclaredField("instance");
            instance.setAccessible(true);
            Object clientBefore = instance.get(null);
            instance.set(null, PreviewRig.withoutConstructor(Minecraft.class));
            try {
                EditPreview preview = new EditPreview(() -> false, () -> false, rig);
                preview.place(0, 0, new EditNarrowLayoutTest.TestFont(), WIDE);
                preview.setShown(true);
                return preview;
            } finally {
                instance.set(null, clientBefore);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static PreviewSubject<Dinosaur> shownDinosaur(LegacyEntityPreview previews) {
        PreviewSubject<Dinosaur> subject =
                new PreviewSubject<>(new EditPreview.DinosaurAnimals(previews));
        subject.makesNewAnimal(PreviewRig.DINOSAUR);
        return subject;
    }

    private static DinoData basePainted(int rgb) {
        return new DinoData()
                .withLayerColours(Map.of(VariantLayer.ownSet("base"), LayerColour.of(rgb)));
    }

    /** The recolour keeps a colour in steps, so each channel can be a little off. */
    private static void assertColour(int expected, int drawn) {
        String colours = Integer.toHexString(expected) + " and " + Integer.toHexString(drawn);
        assertEquals(ARGB.red(expected), ARGB.red(drawn), 5, colours);
        assertEquals(ARGB.green(expected), ARGB.green(drawn), 5, colours);
        assertEquals(ARGB.blue(expected), ARGB.blue(drawn), 5, colours);
    }

    @Test
    void aNewGeneTableRefitsAnAnimalWithTheSameGenome() {
        StandInAnimals animals = new StandInAnimals();
        PreviewSubject<Object> subject = new PreviewSubject<>(animals);
        subject.showsAgain(MODEL, DRIVE, CENSOR_BELOW);
        subject.makesNewAnimal(EntityTypes.COW);
        assertTrue(subject.followsGeneTable());
        assertEquals(STAND_IN.width(), subject.size().width(), TOLERANCE);
        assertFalse(subject.followsGeneTable());

        // A /reload gives the size gene a new effect: no new model, drive or genome, and the
        // subject reads the new scale from the gene table in the next frame.
        animals.tableScale = 1.3F;
        assertFalse(subject.showsAgain(MODEL, DRIVE, CENSOR_BELOW));
        assertTrue(subject.followsGeneTable());
        assertEquals(1.3F * STAND_IN.width(), subject.size().width(), TOLERANCE);
        assertEquals(1.3F * STAND_IN.height(), subject.size().height(), TOLERANCE);
        assertFalse(subject.followsGeneTable());
        assertEquals(4, animals.followed);
    }

    /**
     * The model of the male Tyrannosaurus has the bounds and the scale of the one before it, but in
     * its main idle its tail tip reaches 6.745 blocks to the side.
     */
    @Test
    void anotherModelWithEqualBoundsFitsAgain() {
        PreviewSubject<Dinosaur> subject =
                shownDinosaur(new LegacyEntityPreview(EditPreview.SKIN_ROOM, new PreviewRig()));
        assertTrue(subject.followsGeneTable());
        assertEquals(1.5 * 4, subject.size().width(), TOLERANCE);

        subject.animal().setDinoData(LegacyEntityPreviewTest.genomeOf(PreviewRig.LONG_TAIL));

        assertTrue(subject.followsGeneTable(), "it keeps the turning room of the model before");
        assertEquals(1.5 * 2 * 6.745, subject.size().width(), TOLERANCE);
        assertFalse(subject.followsGeneTable());
    }

    private static boolean zoomAt(
            PreviewView view, double wheel, double x, double y, ScreenRectangle window) {
        return view.zoomAt(
                wheel, x, y, window.left(), window.top(), window.right(), window.bottom());
    }

    private static void clampPan(PreviewView view, ScreenRectangle window) {
        view.clampPan(window.left(), window.top(), window.right(), window.bottom());
    }

    private static float screenX(PreviewView view, float x, ScreenRectangle window) {
        return view.screenX(x, PreviewView.middle(window.left(), window.right()));
    }

    private static float screenY(PreviewView view, float y, ScreenRectangle window) {
        return view.screenY(y, PreviewView.middle(window.top(), window.bottom()));
    }

    /** The player's drawn arms stay inside the room, clear of its 1 px border. */
    private static void assertPlayerInside(ScreenRectangle room, PreviewFit.Fit fit) {
        float arms = PreviewFit.PLAYER_DRAWN_HALF_WIDTH * fit.pixelsPerBlock();
        assertTrue(
                fit.playerX() - arms >= room.left() + 1 - TOLERANCE,
                "The player's arms leave the room on the left: " + (fit.playerX() - arms));
        assertTrue(fit.playerX() + arms <= room.right() - 1 + TOLERANCE);
    }

    private static void assertFitsAtEveryAngle(
            ScreenRectangle box, PreviewFit.Fit fit, EntityDimensions animal) {
        assertFitsAtEveryAngle(box, fit, animal, PreviewFit.Stage.PREVIEW);
        assertEquals(box.bottom() - FLOOR_ABOVE_BOTTOM, fit.floorY(), TOLERANCE);
    }

    /** The turning animal's farthest point stays inside the box's border at every angle. */
    private static void assertFitsAtEveryAngle(
            ScreenRectangle box,
            PreviewFit.Fit fit,
            EntityDimensions animal,
            PreviewFit.Stage stage) {
        float reach = animal.width() / 2 * fit.pixelsPerBlock();
        for (int degrees = 0; degrees < 360; degrees++) {
            double x = fit.centreX() + reach * Math.cos(Math.toRadians(degrees));
            assertTrue(
                    x >= box.left() + 1 - TOLERANCE && x <= box.right() - 1 + TOLERANCE,
                    "The animal leaves the box at " + degrees + " degrees: x " + x);
        }
        float top = fit.floorY() - animal.height() * fit.pixelsPerBlock();
        int chipRow = stage == PreviewFit.Stage.PREVIEW ? CHIP_ROW : 16;
        assertTrue(
                top >= box.top() + chipRow - TOLERANCE, "The animal reaches the chip row: " + top);
    }

    /**
     * Moves the box on its spring from the wide box to a side box and back at 60 FPS, and checks
     * the models' picture in each frame: the inside of the place, at one size in every frame, cut
     * to the inside of the window, and drawn where the two meet.
     */
    private static void assertPictureFollows(
            PreviewPicture picture, ScreenRectangle place, ScreenRectangle side) {
        ScreenRectangle wideBox = WIDE.preview;
        ScreenRectangle inside =
                new ScreenRectangle(
                        ORIGIN_X + place.left() + 1,
                        ORIGIN_Y + place.top() + 1,
                        place.width() - 2,
                        place.height() - 2);
        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 0);
        for (int target = 1; target >= 0; target--) {
            spring.set(target);
            for (int frame = 0; frame < SPRING_FRAMES; frame++) {
                spring.step(FRAME_60_FPS);
                float part = PreviewFit.boxPart(spring.value());
                int left = PreviewFit.edge(part, wideBox.left(), side.left());
                int top = PreviewFit.edge(part, wideBox.top(), side.top());
                int right = PreviewFit.edge(part, wideBox.right(), side.right());
                int bottom = PreviewFit.edge(part, wideBox.bottom(), side.bottom());
                ScreenRectangle window = new ScreenRectangle(left, top, right - left, bottom - top);
                GuiEntityGroupRenderState group =
                        picture.group(List.of(), 1, place, ORIGIN_X, ORIGIN_Y, window);

                ScreenRectangle backing =
                        new ScreenRectangle(
                                group.x0(),
                                group.y0(),
                                group.x1() - group.x0(),
                                group.y1() - group.y0());
                assertEquals(inside, backing, "The picture changes its size with the box");
                ScreenRectangle cut =
                        window.equals(place)
                                ? null
                                : new ScreenRectangle(
                                        ORIGIN_X + left + 1,
                                        ORIGIN_Y + top + 1,
                                        window.width() - 2,
                                        window.height() - 2);
                assertEquals(cut, group.scissorArea(), "The cut does not follow the window");
                assertEquals(cut == null ? inside : cut, group.bounds());
            }
        }
    }

    /**
     * Stand-in animals for {@link PreviewSubject}: each made animal counts, the gene table gives
     * them its scale, as {@code GenomeEffects.followGeneTable} does for a dinosaur, and the last
     * genome that one got is kept.
     */
    private static final class StandInAnimals implements PreviewSubject.Animals<Object> {
        private int made;
        private int followed;
        private float tableScale = 1;
        private @Nullable DinoData genome;

        @Override
        public Object make(EntityType<?> base) {
            this.made++;
            return new Object();
        }

        @Override
        public float followGeneTable(Object animal) {
            this.followed++;
            return this.tableScale;
        }

        @Override
        public EntityDimensions bounds(Object animal) {
            return STAND_IN;
        }

        @Override
        public EntityDimensions size(Object animal, float scale) {
            return STAND_IN.scale(scale);
        }

        @Override
        public void setGenome(Object animal, DinoData genome) {
            this.genome = genome;
        }
    }

    /** The width or the height of the box stops a larger scale. */
    private static void assertIsTheLargestFit(
            ScreenRectangle box, PreviewFit.Fit fit, EntityDimensions animal) {
        float width = animal.width() * fit.pixelsPerBlock();
        float height = Math.max(animal.height(), PLAYER.height()) * fit.pixelsPerBlock();
        float roomHeight = box.height() - FLOOR_ABOVE_BOTTOM - CHIP_ROW;
        assertTrue(
                Math.abs(width - (box.width() - 2)) < TOLERANCE
                        || Math.abs(height - roomHeight) < TOLERANCE,
                "A larger scale would fit: " + width + " by " + height);
    }
}
