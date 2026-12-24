package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.DataTickets;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.clientgametest.DrawnFrames.Frame;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The steps of {@link LooksClientGameTest} on the preview of the Edit page, and on what a change of
 * the sex or of the height does to an animal. GameTest thread only.
 */
final class LookPreviews {
    private static final String TALL_SET = "tall_set";
    private static final double TALL = 1.1;
    private static final double TOLERANCE = 0.02;

    /** Vanilla makes the box of an animal larger by this on each side, to look for it. */
    private static final double BOX_ROOM = 0.5;

    private static final String FEMALE = "tyrannosaurus_rex";
    private static final String MALE = "tyrannosaurus_rex_male";

    /** 88 and 93 cubes of 24 vertices. */
    private static final int FEMALE_VERTICES = 2112;

    private static final int MALE_VERTICES = 2232;

    private static final int PREVIEW_FRAMES = 1200;
    private static final int SETTLE_FRAMES = 20;

    /** A new skin takes one frame of the baker, and its files a few more. */
    private static final int READ_FRAMES = 600;

    private static final int MOVING_FRAMES = 60;

    /** The breathing sway of the code turns neither of these bones, and the idle clip does. */
    private static final Map<String, String> ARMS =
            Map.of("forearmLeft", "shoulders", "forearmRight", "shoulders");

    /** In the slowest second of the clip a lower arm goes 0.008 blocks from the shoulders. */
    private static final double ARM_BLOCKS = 0.002;

    private static final double RUNS_SECONDS = 1;

    /** A clip that starts in a frame has played for no time yet. */
    private static final double STARTS_SECONDS = 0.05;

    private static final int CLIENT_TIMEOUT_TICKS = 400;

    private final LookStudio studio;
    private final StillAnimalScene scene;
    private final ClientGameTestContext context;

    LookPreviews(LookStudio studio) {
        this.studio = studio;
        this.scene = studio.scene;
        this.context = studio.context;
    }

    // The world.

    /** The server gives the height of a set as the size ratio; the client must not add its own. */
    void aTallerAnimalIsDrawnAndCulledTaller() {
        boolean before = this.scene.setScaleMode(true);
        try (Restore _ = tallSet()) {
            for (boolean isOn : new boolean[] {true, false}) {
                this.scene.setScaleMode(isOn);
                Size base = sizeOf(HerdCostCases.genome(Body.GALLIMIMUS, Gender.MALE, Map.of()));
                DinoData tall =
                        TestSpecies.ofSet(
                                sized(HerdCostCases.genome(Body.GALLIMIMUS, Gender.MALE, Map.of())),
                                TALL_SET);
                Size taller = sizeOf(tall);
                double model = taller.drawn().sizeAgainst(base.drawn());
                double box = taller.cullingHeight() / base.cullingHeight();
                String mode = "With the scale mode " + (isOn ? "on" : "off");
                Constants.LOG.info("Playtest: {}: model x {}, box x {}", mode, model, box);
                this.scene.check(
                        Math.abs(taller.ratio() / base.ratio() / TALL - 1) < 1e-3,
                        mode + " the size ratio is " + taller.ratio());
                this.scene.check(isTall(model), mode + " the model is " + model + " as tall");
                this.scene.check(isTall(box), mode + " the culling box is " + box + " as tall");
            }
        } finally {
            this.scene.setScaleMode(before);
        }
    }

    private static boolean isTall(double ratio) {
        return Math.abs(ratio / TALL - 1) <= TOLERANCE;
    }

    private Restore tallSet() {
        return TestSpecies.change(
                this.context,
                Body.GALLIMIMUS,
                species ->
                        TestSpecies.withSet(
                                species, TestSpecies.set(species, TALL_SET, "", null, TALL)));
    }

    /** Returns the same genome of an animal whose hatch rolled a size of 1.1. */
    private static DinoData sized(DinoData genome) {
        CloneVariation rolled = genome.variation();
        return genome.withVariation(
                new CloneVariation(
                        rolled.statFactors(),
                        TALL,
                        rolled.gender(),
                        rolled.riskBehaviour(),
                        rolled.randomGenePercents(),
                        rolled.layerColours(),
                        rolled.horns(),
                        rolled.yellowTips(),
                        rolled.coloursEdited(),
                        rolled.pigmentLook()));
    }

    /**
     * How large an animal is.
     *
     * @param drawn what one frame drew of it
     * @param cullingHeight the height of the box that the game looks for in the view
     * @param ratio its size ratio on the client
     */
    private record Size(DrawnAnimal drawn, double cullingHeight, double ratio) {}

    private Size sizeOf(DinoData genome) {
        UUID id = this.studio.show(Body.GALLIMIMUS, genome);
        DrawnAnimal drawn = GameDraws.ofAnimal(this.context, id, 1).getFirst();
        Size size =
                this.scene.onClient(
                        id,
                        (client, animal) ->
                                new Size(
                                        drawn,
                                        cullingBox(client, animal).getYsize() - 2 * BOX_ROOM,
                                        animal.getEntityData().get(Dinosaur.SIZE_RATIO)));
        this.scene.discard(id);
        return size;
    }

    /** Returns the box that the renderer gives to the view. */
    private static AABB cullingBox(Minecraft client, Dinosaur animal) {
        var camera = client.gameRenderer.mainCamera();
        AABB[] asked = {null};
        Frustum listener =
                new Frustum(camera.getCullFrustum()) {
                    @Override
                    public boolean isVisible(AABB box) {
                        asked[0] = box;
                        return super.isVisible(box);
                    }
                };
        Vec3 eye = camera.position();
        client.getEntityRenderDispatcher().shouldRender(animal, listener, eye.x, eye.y, eye.z);
        require(asked[0] != null, "The renderer asked for no box");
        return asked[0];
    }

    /** The first frame with the male model shows the start of the clip of the male file. */
    void aChangeOfTheSexStartsTheClipAgain() {
        Body body = Body.TYRANNOSAURUS;
        UUID id = this.studio.show(body, HerdCostCases.genome(body, Gender.FEMALE, Map.of()));
        PresentedFrames.until(
                this.context,
                PREVIEW_FRAMES,
                "the idle clip of the female file",
                (client, _) -> {
                    PlayedClip clip = clipOf(EggScene.dinosaur(client.level, id));
                    return clip != null && clip.isOf(FEMALE) && clip.seconds() > RUNS_SECONDS;
                });
        DinoData male = HerdCostCases.genome(body, Gender.MALE, Map.of());
        DrawnFrames layer = GameDraws.start(this.context, id);
        PlayedClip[] first = {null};
        try {
            this.scene.change(id, animal -> animal.setDinoData(male));
            int entity = GameDraws.entityId(this.context, id);
            PresentedFrames.until(
                    this.context,
                    PREVIEW_FRAMES,
                    "a frame with the male model",
                    (client, number) -> {
                        for (Frame frame : GameDraws.inFrame(layer, number)) {
                            if (frame.entityId() == entity
                                    && frame.drawn().vertices(0) == MALE_VERTICES) {
                                first[0] = clipOf(EggScene.dinosaur(client.level, id));
                                return true;
                            }
                        }
                        return false;
                    });
        } finally {
            this.context.runOnClient(_ -> layer.stop());
        }
        boolean isMale = this.context.computeOnClient(_ -> first[0] != null && first[0].isOf(MALE));
        this.scene.check(isMale, "The first frame with the male model plays " + first[0]);
        this.scene.check(
                first[0] != null && first[0].seconds() <= STARTS_SECONDS,
                "The clip did not start again with the male model: " + first[0]);
        this.scene.discard(id);
    }

    private static @Nullable PlayedClip clipOf(Dinosaur animal) {
        return PlayedClip.of(
                animal.getAnimatableInstanceCache().getManagerForId(animal.getId()),
                PlayedClip.IDLE);
    }

    // The Edit page.

    /** The preview of the Edit page: its clip and sex, a reversed look, and a taller set. */
    void thePreviewShowsTheGenome() {
        Playtest test = new Playtest(this.context, this.scene.eggs.world);
        this.scene.eggs.input.gameMode(GameType.CREATIVE);
        this.scene.eggs.input.stand(new Vec3(4.5, -60, -3.5), new Vec3(4.5, -59, 0.5));
        var tyrannosaurus = Body.TYRANNOSAURUS.type();
        DriveData drive = Playtest.driveWith(tyrannosaurus, Body.GALLIMIMUS.type());
        DinoData female =
                Playtest.genome(tyrannosaurus).withGenderChoice(GenderChoice.FEMALE, true);
        try (Restore _ = test.scene.window(Playtest.WIDE)) {
            // With no choice of the sex the page shows a female.
            test.place(drive, Playtest.genome(tyrannosaurus));
            test.openEdit();
            test.named("Advanced");
            requireIdle(FEMALE, FEMALE_VERTICES);
            test.capture("f24_looks_preview_female");
            test.chooseMale();
            // This closes the window of the gene.
            test.escape();
            requireIdle(MALE, MALE_VERTICES);
            test.capture("f24_looks_preview_male");

            aReversedOrderIsDrawnReversed(test, drive, female);
            aTallerSetIsPreviewedTaller(test, drive);
            test.close();
        }
    }

    /** Waits for the idle clip of a file, and checks that both arms move with it. */
    private void requireIdle(String model, int vertices) {
        PresentedFrames.until(
                this.context,
                PREVIEW_FRAMES,
                "the preview with the idle clip of " + model,
                (client, _) -> {
                    PlayedClip clip = previewClip(client);
                    return clip != null
                            && clip.isOf(model)
                            && clip.seconds() > RUNS_SECONDS
                            && drawnPreview(client).vertices(0) == vertices;
                });
        List<DrawnAnimal> poses = new ArrayList<>();
        double[] played = {0, Double.NaN};
        PresentedFrames.until(
                this.context,
                PREVIEW_FRAMES,
                "a second of the idle clip of " + model,
                (client, _) -> {
                    PlayedClip clip = previewClip(client);
                    require(clip != null, "The preview stopped its idle clip");
                    // At the end of a round the time of the clip goes back.
                    double step = clip.seconds() - played[1];
                    played[0] += step > 0 ? step : 0;
                    played[1] = clip.seconds();
                    poses.add(drawnPreview(client));
                    return poses.size() >= MOVING_FRAMES && played[0] >= RUNS_SECONDS;
                });
        ARMS.forEach((arm, body) -> {
            double bend =
                    this.context.computeOnClient(
                            _ -> ModelBones.of(Constants.modLoc(model)).bend(poses, arm, body));
            Constants.LOG.info("Playtest: {} of {} moves {} blocks", arm, model, bend);
            this.scene.check(
                    bend > ARM_BLOCKS,
                    "In the preview of " + model + " the " + arm + " moves only " + bend);
        });
    }

    private static @Nullable PlayedClip previewClip(Minecraft client) {
        LivingEntityRenderState state = ColourDrag.previewState(client);
        var manager = state == null ? null : state.getGeckolibData(DataTickets.ANIMATABLE_MANAGER);
        return manager == null ? null : PlayedClip.of(manager, PlayedClip.IDLE);
    }

    private static DrawnAnimal drawnPreview(Minecraft client) {
        LivingEntityRenderState state = ColourDrag.previewState(client);
        require(state != null, "The preview shows no animal");
        return DrawnAnimal.of(client, state);
    }

    private void aReversedOrderIsDrawnReversed(Playtest test, DriveData drive, DinoData female) {
        var species = EntityType.getKey(Body.TYRANNOSAURUS.type());
        List<VariantLayer> order =
                this.context.computeOnClient(_ ->
                        LookRows.defaultOrder(
                                new SpeciesLayers.OfSpecies(species),
                                SkinSets.of(
                                        SpeciesRegistry.projections()
                                                .get(Body.TYRANNOSAURUS.type())
                                                .skins()),
                                SkinSets.BASE,
                                Gender.FEMALE));
        List<VariantLayer> reversed = Lists.reverse(order);
        require(order.size() > 1, "The female has only the layers " + order);
        DinoData genome =
                TestSpecies.ofSet(
                        female,
                        SkinSets.BASE,
                        new LayerPicks(Map.of(BaseSpecies.BASE_LAYER, SkinSets.BASE), reversed));
        // A player may order the layers once every skin set of the species hatched from the drive.
        // Before that the page and the synthesis leave the order out.
        DriveData hatched = drive.withHatch(Body.TYRANNOSAURUS.type());
        load(test, hatched, genome, now -> now.lookChoices().equals(genome.lookChoices()));
        List<String> expected = reversed.stream().map(VariantLayer::layer).toList();
        // The preview keeps the skin before until the new one is finished.
        List<String> drawn =
                lastRead(
                        client -> {
                            BakeKey key = ColourDrag.previewKey(client);
                            return key == null
                                    ? List.of()
                                    : key.layers().stream().map(SkinWatch::nameOf).toList();
                        },
                        layers -> startsWith(layers, expected));
        Constants.LOG.info("Playtest: the preview of the reversed order draws {}", drawn);
        this.scene.check(
                startsWith(drawn, expected),
                "The preview draws " + drawn + ", and the saved order is " + expected);
    }

    /** Whether the picked layers come right after the base, in this order. */
    private static boolean startsWith(List<String> layers, List<String> picked) {
        return layers.size() > picked.size() && layers.subList(1, 1 + picked.size()).equals(picked);
    }

    /**
     * Reads something of the preview in each frame until it is as wanted, and returns the last one.
     * It must be in a frame: the game forgets what a screen draws at the end of each one, so
     * between two frames there is no preview.
     */
    private <T> T lastRead(Function<Minecraft, T> read, Predicate<T> isWanted) {
        List<T> last = new ArrayList<>();
        int[] frames = {0};
        PresentedFrames.until(
                this.context,
                PREVIEW_FRAMES,
                "the preview in " + READ_FRAMES + " frames",
                (client, _) -> {
                    last.clear();
                    last.add(read.apply(client));
                    return isWanted.test(last.getFirst()) || ++frames[0] >= READ_FRAMES;
                });
        return last.getFirst();
    }

    private void aTallerSetIsPreviewedTaller(Playtest test, DriveData drive) {
        DinoData base =
                Playtest.genome(Body.GALLIMIMUS.type()).withGenderChoice(GenderChoice.FEMALE, true);
        DinoData tall = TestSpecies.ofSet(base, TALL_SET);
        try (Restore _ = tallSet()) {
            load(test, drive, base, now -> now.lookChoices().equals(base.lookChoices()));
            DrawnAnimal before = lastRead(LookPreviews::drawnPreview, _ -> true);
            load(test, drive, tall, now -> now.lookChoices().equals(tall.lookChoices()));
            double ratio =
                    lastRead(
                            client -> drawnPreview(client).sizeAgainst(before),
                            LookPreviews::isTall);
            Constants.LOG.info("Playtest: the preview of the taller set is x {}", ratio);
            this.scene.check(isTall(ratio), "The preview of a taller set is " + ratio + " as tall");
        }
    }

    /** Gives the Sequencer another genome and waits until its preview has the skin of it. */
    private void load(
            Playtest test, DriveData drive, DinoData genome, Predicate<DinoData> isThere) {
        test.load(drive, genome);
        this.context.waitFor(
                client -> {
                    DinoData now = Playtest.syncedGenome(client);
                    return now.getBaseDino() == genome.getBaseDino() && isThere.test(now);
                },
                CLIENT_TIMEOUT_TICKS);
        PresentedFrames.until(
                this.context,
                PREVIEW_FRAMES,
                "a preview of the new genome",
                (client, _) -> {
                    LivingEntityRenderState state = ColourDrag.previewState(client);
                    return state != null
                            && state.entityType == genome.getBaseDino()
                            && ColourDrag.previewKey(client) != null;
                });
        PresentedFrames.pass(this.context, SETTLE_FRAMES);
    }
}
