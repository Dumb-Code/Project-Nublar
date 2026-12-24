package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The preview animals of the Sequencer screen ({@link LegacyEntityPreview}): the age that moves the
 * clip of a dinosaur, the place of its skin, its size, and the UUID. The horns of a Triceratops
 * with no pick come from the UUID, and the screen makes a new animal each time the shown row or
 * base changes, so it must be one per species (F1.5b).
 */
class LegacyEntityPreviewTest {
    private static final double TOLERANCE = 1.0e-4;

    private final PreviewRig rig = new PreviewRig();
    private final LegacyEntityPreview previews = new LegacyEntityPreview(Room.PRIORITY, this.rig);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void twoPreviewAnimalsOfOneSpeciesHaveOneUuid() {
        UUID first = LegacyEntityPreview.previewUuid(Constants.modLoc("triceratops"));
        UUID second = LegacyEntityPreview.previewUuid(Constants.modLoc("triceratops"));

        assertEquals(first, second);
        assertNotEquals(
                first, LegacyEntityPreview.previewUuid(Constants.modLoc("tyrannosaurus_rex")));
    }

    /** At a partial tick of 1 GeckoLib moves no clip on, so no frame may have it. */
    @Test
    void aPreviewAnimalAgesAndIsExtractedBelowPartialTickOne() {
        Dinosaur rex = dinosaur();
        this.previews.renderState(rex);
        assertEquals(0, this.rig.last().age(), TOLERANCE);

        // 3 seconds at 144 FPS are 60 ticks.
        double before = 0;
        for (int frame = 0; frame < 432; frame++) {
            this.previews.age(1.0 / 144.0);
            this.previews.renderState(rex);
            assertTrue(this.rig.last().age() > before, "the clip stood still in frame " + frame);
            before = this.rig.last().age();
        }
        assertEquals(60, before, TOLERANCE);
        assertTrue(
                this.rig.extractions.stream()
                        .allMatch(frame -> frame.partialTick() >= 0 && frame.partialTick() < 1));

        // The last billionth of a tick, which a float rounds up.
        this.previews.age(0.05 - 1.0e-11);
        this.previews.renderState(rex);
        assertTrue(this.rig.last().partialTick() < 1, "the clip is held for this frame");
        assertEquals(61, this.rig.last().age(), TOLERANCE);

        // The next animal of the screen starts at its own age.
        this.previews.renderState(dinosaur());
        assertEquals(0, this.rig.last().age(), TOLERANCE);
    }

    @Test
    void aVanillaAnimalAndThePlayerAreExtractedAtPartialTickOneAndGetNoAge() {
        LivingEntity cow = (LivingEntity) this.previews.createPreview(EntityTypes.COW);
        assertNotNull(cow);
        LivingEntity player = PreviewRig.withoutConstructor(LocalPlayer.class);
        for (LivingEntity still : List.of(cow, player)) {
            still.tickCount = 7;
            this.previews.age(2.5);
            this.previews.renderState(still);

            assertEquals(1.0F, this.rig.last().partialTick());
            assertEquals(7, this.rig.last().tickCount(), "the age that the entity had");
        }
    }

    @Test
    void withReducedMotionItStaysStill() {
        Dinosaur rex = dinosaur();
        this.previews.age(1.02);
        this.previews.renderState(rex);
        assertEquals(20.4, this.rig.last().age(), TOLERANCE);

        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        for (int frame = 0; frame < 5; frame++) {
            this.previews.age(1);
            this.previews.renderState(rex);
            assertEquals(1.0F, this.rig.last().partialTick());
            assertEquals(20, this.rig.last().tickCount());
        }

        // With full motion again the clip goes on from there, with no jump.
        MotionSettings.setSource(MotionSettings.DEFAULTS);
        this.previews.age(0.01);
        this.previews.renderState(rex);
        assertEquals(20.6, this.rig.last().age(), TOLERANCE);
    }

    /**
     * The animal compares its model with the one of the frame before ({@code DinoAnimatorTest} has
     * the restart itself); the preview asks it before the state of the clips is taken, also with
     * reduced motion.
     */
    @Test
    void aChangedModelRestartsTheRunningClipOfThePreview() {
        Dinosaur rex = dinosaur();
        this.previews.renderState(rex);
        assertEquals(1, this.rig.last().modelChecks());

        rex.setDinoData(genomeOf(PreviewRig.LONG));
        this.previews.renderState(rex);
        assertEquals(2, this.rig.last().modelChecks());

        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        rex.setDinoData(new DinoData());
        this.previews.renderState(rex);
        assertEquals(3, this.rig.last().modelChecks());
    }

    @Test
    void theSkinOfAPreviewDinosaurGoesIntoTheRoomOfItsPartOfTheScreen() {
        assertEquals(Room.PRIORITY, dinosaur().drawnSkin().screenRoom());

        LegacyEntityPreview editTab = new LegacyEntityPreview(EditPreview.SKIN_ROOM, this.rig);
        Dinosaur edited = (Dinosaur) editTab.createPreview(PreviewRig.DINOSAUR);
        assertEquals(Room.PREVIEW, edited.drawnSkin().screenRoom());
        assertEquals(-1, edited.getId(), "a display animal");
    }

    @Test
    void aPreviewOfASetWithElevenTenthsOfTheHeightIsElevenTenthsAsTall() {
        PreviewSubject<Dinosaur> subject = subject();
        assertTrue(subject.followsGeneTable());
        assertEquals(3, subject.size().height(), TOLERANCE);
        assertEquals(6, subject.size().width(), TOLERANCE);
        assertFalse(subject.followsGeneTable());

        subject.animal().setDinoData(genomeOf(PreviewRig.TALL));
        assertTrue(subject.followsGeneTable(), "the pick of the taller set does not fit again");
        assertEquals(3.3, subject.size().height(), TOLERANCE);
        assertEquals(6.6, subject.size().width(), TOLERANCE);

        subject.animal().setDinoData(new DinoData());
        assertTrue(subject.followsGeneTable());
        assertEquals(3, subject.size().height(), TOLERANCE);
    }

    @Test
    void aSetWithALongerModelAtTheSameScaleFitsAgain() {
        PreviewSubject<Dinosaur> subject = subject();
        subject.followsGeneTable();

        subject.animal().setDinoData(genomeOf(PreviewRig.LONG));

        assertTrue(subject.followsGeneTable());
        assertEquals(7.5, subject.size().width(), TOLERANCE);
        assertEquals(3, subject.size().height(), TOLERANCE);
        assertFalse(subject.followsGeneTable());
    }

    /**
     * The bounds of its model are 4 blocks wide and 2 high. In its main idle the quills rise to
     * 3.585 blocks, and the tail reaches 5.192 blocks to the side.
     */
    @Test
    void thePreviewLeavesTheRoomOfTheMainIdle() {
        PreviewSubject<Dinosaur> subject = subject();
        subject.animal().setDinoData(genomeOf(PreviewRig.RAISED));

        assertTrue(subject.followsGeneTable());
        assertEquals(1.5 * 3.585, subject.size().height(), TOLERANCE);
        assertEquals(1.5 * 2 * 5.192, subject.size().width(), TOLERANCE);
    }

    /** As the Dilophosaurus. Random shows the look of the female, so it has her size too. */
    @Test
    void theFemaleOfASpeciesWithSizeWeightsIsElevenTenthsAsTall() {
        this.rig.sendLargerFemales();

        assertEquals(3, heightOf(GenderChoice.MALE), TOLERANCE);
        assertEquals(3.3, heightOf(GenderChoice.FEMALE), TOLERANCE);
        assertEquals(3.3, heightOf(GenderChoice.RANDOM), TOLERANCE);
    }

    @Test
    void aSpeciesWithNoSizeWeightsKeepsItsGenomeAndItsSize() {
        for (GenderChoice choice : GenderChoice.values()) {
            assertEquals(3, heightOf(choice), TOLERANCE);
        }
        DinoData genome = new DinoData();
        this.previews.setGenome(dinosaur(), genome);
        assertSame(genome, this.rig.made().getDinoData());
        assertSame(genome, PreviewSubject.withAverageSize(genome, null), "before the sync");
    }

    /** The colours that the donors tint and the sex are rolled values too: the size leaves them. */
    @Test
    void theSizeOfASexLeavesEveryOtherRolledValue() {
        this.rig.sendLargerFemales();
        CloneVariation before =
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.of(Gender.FEMALE),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of(VariantLayer.ownSet("frills"), LayerColour.of(0xE6C15E)),
                        Optional.of(new CloneVariation.RolledHorns("horn2", "grey")),
                        true,
                        true,
                        PigmentLook.NONE);
        DinoData genome = new DinoData().withVariation(before);

        this.previews.setGenome(dinosaur(), genome);

        CloneVariation shown = this.rig.made().getDinoData().variation();
        assertEquals(1.1, shown.sizeFactor());
        assertEquals(before.layerColours(), shown.layerColours());
        assertEquals(before.gender(), shown.gender());
        assertEquals(before.horns(), shown.horns());
        assertTrue(shown.yellowTips());
        assertTrue(shown.coloursEdited());
        assertEquals(before, genome.variation(), "the genome itself does not change");
    }

    /** The height of the Edit tab's dinosaur for a gender choice, in blocks. */
    private float heightOf(GenderChoice choice) {
        PreviewSubject<Dinosaur> subject = subject();
        subject.showGenome(
                new DinoData().withGenderChoice(choice, false), EditPreviewTest.sources());
        assertTrue(subject.followsGeneTable());
        return subject.size().height();
    }

    private Dinosaur dinosaur() {
        return (Dinosaur) this.previews.createPreview(PreviewRig.DINOSAUR);
    }

    /** The subject of the Edit tab's preview, with its dinosaur. */
    private PreviewSubject<Dinosaur> subject() {
        PreviewSubject<Dinosaur> subject =
                new PreviewSubject<>(new EditPreview.DinosaurAnimals(this.previews));
        assertNull(subject.animal());
        subject.makesNewAnimal(PreviewRig.DINOSAUR);
        return subject;
    }

    static DinoData genomeOf(String variant) {
        Phenotype pick = new Phenotype(Optional.of(variant), Optional.empty(), Optional.empty());
        return new DinoData()
                .withLookChoices(
                        new LookChoices(pick, Optional.empty(), Optional.empty(), List.of()));
    }
}
