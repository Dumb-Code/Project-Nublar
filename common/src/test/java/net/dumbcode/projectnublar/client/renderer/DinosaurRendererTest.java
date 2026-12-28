package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGene;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What only the source of the renderer can show. No unit test can load the class: a loader opens a
 * method of vanilla that GeckoLib's renderer overrides. What it draws is tested in the small
 * classes that it asks.
 */
class DinosaurRendererTest {
    private static final Path SOURCES = Path.of("common/src/main/java/net/dumbcode/projectnublar");

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /**
     * The synced values of an animal are the server's. The renderer once wrote the head position.
     */
    @Test
    void theRendererWritesNoSyncedValue() throws IOException {
        String source = renderer();

        assertFalse(source.contains("getEntityData"));
        assertFalse(source.contains("EntityDataAccessor"));
    }

    @Test
    void theAnimalRegistersItsFourControllers() throws IOException {
        List<AnimationController<?>> added = new ArrayList<>();
        BareDinosaur.make().registerControllers(new AnimatableManager.ControllerRegistrar(added));
        assertEquals(
                List.of("movement", "dino_controller", "turn_pose", "stance"),
                added.stream().map(AnimationController::getName).toList());

        try (Stream<Path> files = Files.walk(RepositoryFiles.resolve(SOURCES))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                assertFalse(
                        Files.readString(file).contains("dino_secondary_Controller"),
                        file::toString);
            }
        }
    }

    /** Each small class does nothing in the game until the renderer asks it. */
    @Test
    void theRendererAsksEachOfItsSmallClasses() throws IOException {
        String source = renderer();
        List<String> missing = new ArrayList<>();

        for (String line :
                new String[] {
                    "return TallLight.skyLight(animal);",
                    "animal.isOnFire() ? super.getBlockLightLevel(animal, pos) :"
                            + " TallLight.blockLight(animal);",
                    "withRenderLayer(new DinoEyelidLayer(this));",
                    "withRenderLayer(new DinoGlowLayer(this));",
                    "animatable.restartClipsIfModelChanged();",
                    "animatable.drawnHandScale()",
                    "CullingMemory.around(",
                    "getGeckolibData(GROUP_LEADER) && !renderState.isInvisibleToPlayer",
                    "state.addGeckolibData(DinoGlowLayer.GLOW_MARKS, marks);",
                    "if (eyes != null && DinoGlowLayer.eyesShine(",
                    "TallLight.atHead(animal)",
                    "state.addGeckolibData(DinoGlowLayer.EYESHINE, eyes);",
                    "animal.isResting() && !animal.showsPigmentCondition()",
                    "state.addGeckolibData(DinoEyelidLayer.EYELIDS, lids);",
                    "new Outline(this::submitBody);",
                    "this.outline.submitWithBody(renderPassInfo, renderTasks, renderType);",
                    "bones.throats().sway(snapshots, seconds, strength);",
                    "FarPose.decide(drawn, animal.getId(), Math.sqrt(state.distanceToCameraSq),",
                    "this.entityRenderDispatcher.camera.getFov(),",
                    "FarPose.largestSide(animal.adultBodyBox(), BodyMass.sizeRatio(animal)),",
                    "renderState.addGeckolibData(BODY_HEIGHT, animatable.drawnBodyHeight());",
                    "renderState.addGeckolibData(REACH, animatable.drawnReach(",
                    // The bones are one object for all animals of a model: no lambda for each one.
                    "PosedBody.of(bones.drawn(), pass, bones, pass.getGeckolibData(FarPose.DRAWN),",
                    "renderState.getGeckolibData(BODY_HEIGHT) + CROWN_GAP",
                    "aimedAt instanceof DinosaurPart part",
                    "state.addGeckolibData(FarPose.DRAWN, drawn);",
                    "drawn.view() == DrawnSkin.View.BACK",
                    "state.addGeckolibData(RestartableAnimationController.BACK_IN_VIEW, true);",
                    "new FarPose(super::applyAnimationControllers);",
                    "this.farPose.pose(renderPassInfo,",
                    "RenderNotices.once(RenderNotices.Reason.CULLING_FALLBACK,",
                    "RenderCounts.count(FrameCount.now(),"
                            + " renderState.getGeckolibData(FarPose.DRAWN),",
                    "this.submitted.begin()",
                    "this.submitted.end(around)"
                }) {
            if (!source.contains(line)) {
                missing.add(line);
            }
        }
        assertEquals(List.of(), missing);
    }

    /** An albino, and not an animal that only carries the gene: its closed eyes are in its skin. */
    @Test
    void anAnimalWithTwoEqualCopiesShowsAPigmentCondition() {
        BareDinosaur animal = BareDinosaur.make();
        assertFalse(animal.showsPigmentCondition());

        animal.genome = withDarkGene(PigmentCondition.ALBINO, PigmentCondition.NORMAL);
        assertFalse(animal.showsPigmentCondition());

        animal.genome = withDarkGene(PigmentCondition.ALBINO, PigmentCondition.ALBINO);
        assertTrue(animal.showsPigmentCondition());
    }

    private static DinoData withDarkGene(PigmentCondition first, PigmentCondition second) {
        return new DinoData()
                .withPigment(PigmentGenes.NORMAL.with(PigmentGene.DARK, first, second));
    }

    /** A herd that does not grow makes no new number in each frame. */
    @Test
    void theScaleIsTheSameObjectUntilItChanges() {
        BareDinosaur animal = BareDinosaur.make();
        animal.scale = 1.75F;
        Float scale = animal.drawnHandScale();
        assertEquals(1.75F, scale);
        assertSame(scale, animal.drawnHandScale());

        animal.scale = 1.8F;
        assertEquals(1.8F, animal.drawnHandScale());
    }

    @Test
    void theReachAndTheBodyHeightAreTheSameObjectsUntilTheyChange() {
        BareDinosaur animal = BareDinosaur.make();
        Float reach = animal.drawnReach(7.25F);
        assertEquals(7.25F, reach);
        assertSame(reach, animal.drawnReach(7.25F));
        assertEquals(7.5F, animal.drawnReach(7.5F));

        Float height = animal.drawnBodyHeight();
        assertEquals(animal.adultBodyBox().height(), height);
        assertSame(height, animal.drawnBodyHeight());
        animal.getEntityData().set(Dinosaur.SIZE_RATIO, 0.5F);
        assertEquals(animal.adultBodyBox().height() / 2, animal.drawnBodyHeight());
    }

    /** The code of the renderer: no comment, and each line break as one space. */
    private static String renderer() throws IOException {
        Path file = SOURCES.resolve("client/renderer/DinosaurRenderer.java");
        return Files.readString(RepositoryFiles.resolve(file))
                .replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("//.*", "")
                .replaceAll("\\s+", " ");
    }
}
