package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.RaptorRecolourScene.Setup.NORTH;
import static net.dumbcode.projectnublar.clientgametest.RaptorRecolourScene.Setup.SOUTH;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A hatched clone shows its rolled natural colour (F1.5 Task 8c, D587), in the scene of {@link
 * RaptorRecolourScene}: one Velociraptor side-on in a frozen world.
 *
 * <ol>
 *   <li>{@code f15_raptor_unedited} matches the golden image of the female's natural coat.
 *   <li>{@code f15_raptor_rolled_colour} shows the six colour layers in dark brown with their
 *       surface shading intact. Eyes and other fixed details keep their original colours.
 *   <li>{@code f15_raptor_far_hue} shows the same six layers in blue (HSL 200 degrees, 50%, 40%).
 *       At least 80% of its changed pixels must carry the blue, with surface shading still visible.
 *   <li>The raptor is removed. The unedited and removed pictures must still give the outline in
 *       {@code f15_raptor_silhouette.png}, from which both recolour tests take the raptor's body
 *       pixels ({@link RaptorRecolourScene#body}).
 * </ol>
 *
 * <p>In each picture the raptor is one pass: its finished skin, with its colours in the texture,
 * and vanilla's render type. The scene checks this before it takes a picture.
 *
 * <p>After each of the first three, two close-ups ({@link RaptorRecolourScene#closeUps}): {@code
 * _head}, where the eyes and teeth keep their own colours in every picture, and {@code _flank},
 * where the body layers retain their surface shading. The same pictures with a shader pack are in
 * {@code DinosaurRecolourIrisClientGameTest}.
 *
 * <p>For {@code f15_raptor_south_unedited}, the camera and the raptor both turn 180 degrees ({@link
 * RaptorRecolourScene.Setup#SOUTH}). The camera now looks north. The same flank still faces the
 * camera with the head on the right. Against {@code f15_raptor_south_removed}, the outline must
 * still match {@code f15_raptor_silhouette.png}.
 *
 * <p>F1.14, in a second world ({@link StillAnimalScene}):
 *
 * <ul>
 *   <li>{@code f114_p14_natural_backs}: ten male Velociraptors from above, in two rows of five.
 *       Each has colours of its own from the Natural button. The yellow backs of several of them
 *       are clearly lighter, darker or greyer than the others (P14). In code: the finished skin of
 *       each is made with the colour that was rolled for its back.
 *   <li>{@code f114_p44_mouth_right} and {@code _left}: the head of a Velociraptor from each side.
 *       The cheek and the lower teeth each show one clean surface, with no stripes or specks where
 *       two surfaces lie in one plane (P44).
 *   <li>{@code f114_p45_frill_back} and {@code _front}: the head of a Triceratops from above, from
 *       behind and from before it. The feet of the spikes on the frill show no such stripes (P45).
 * </ul>
 *
 * <p>{@code ModelFaultsTest} measures the surfaces of P44 and P45. Here only the picture shows a
 * flicker.
 */
public final class DinosaurRecolourClientGameTest implements FabricClientGameTest {
    private static final String UNEDITED = "f15_raptor_unedited";
    private static final String ROLLED = "f15_raptor_rolled_colour";
    private static final String FAR_HUE = "f15_raptor_far_hue";
    private static final String SOUTH_UNEDITED = "f15_raptor_south_unedited";
    private static final String SOUTH_EMPTY = "f15_raptor_south_removed";
    private static final String EMPTY = "f15_raptor_removed";

    /**
     * Approximate HSL 19 degrees, 37%, 20%. A fixed dark-brown fixture colour applied uniformly to
     * the female's colour layers to isolate the renderer from the hatch palette roll.
     */
    private static final int ROLLED_RGB = 0x462C20;

    private static final float ROLLED_HUE_DEGREES = 19F;

    /** HSL 200 degrees, 50 %, 40 %: a blue far from the texture's own brown. */
    private static final int FAR_RGB = 0x337799;

    private static final float FAR_HUE_DEGREES = 200F;

    /** The share of the far blue's changed pixels that must carry the blue. */
    private static final double MIN_FAR_ON_HUE_OF_CHANGED = 0.8;

    /** The share of the body that must be bright enough to measure a change. */
    private static final double MIN_MEASURABLE_SHARE = 0.25;

    private static final float HUE_TOLERANCE_DEGREES = 10F;

    /**
     * A brown near the painted colours can leave many measurable pixels close to their original.
     */
    private static final double MIN_ROLLED_CHANGED_SHARE = 0.3;

    /** The far hue must change most lit pixels even with the unpainted eyes, mouth and claws. */
    private static final double MIN_FAR_CHANGED_SHARE = 0.7;

    /** The share of the changed pixels with a hue that must carry the rolled hue. */
    private static final double MIN_ON_HUE_SHARE = 0.9;

    /**
     * Minimum remaining lightness spread. D935 separates the painted regions, so giving every
     * region one target also removes some of the lightness contrast between regions.
     */
    private static final double MIN_DETAIL_SHARE = 0.35;

    private static final int ROLLS = 10;
    private static final int ROLL_SEED = 14;
    private static final double ROLL_SPACING_X = 6.6;
    private static final double ROLL_SPACING_Z = 1.8;

    /** Six of ten rolls look different. Before P14 it was fewer than one, so 3 of 10 are enough. */
    private static final int MIN_CHANGED_BACKS = 3;

    /** The layer whose name on the screen is Back. */
    private static final VariantLayer BACK = VariantLayer.ownSet("yellow");

    private static final String BACK_FILE = "velociraptor/male/yellow.png";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            // The templates are older than the shadows of the dinosaurs and show none.
            boolean before =
                    context.computeOnClient(client -> client.options.entityShadows().get());
            context.runOnClient(client -> client.options.entityShadows().set(false));
            try {
                photograph(context);
                photographFixedFaults(context);
            } finally {
                context.runOnClient(client -> client.options.entityShadows().set(before));
            }
        }
        ClientGameTestScreenshots.reportMismatches(context);
    }

    private static void photograph(ClientGameTestContext context) {
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            UUID raptor = RaptorRecolourScene.frozenRaptor(context, world, NORTH, UNEDITED);
            Path unedited =
                    ClientGameTestScreenshots.captureAndCompare(
                            context, UNEDITED, RaptorRecolourScene.RAPTOR, List.of());
            RaptorRecolourScene.closeUps(context, world, NORTH, UNEDITED);
            RaptorRecolourScene.colour(context, world, raptor, ROLLED_RGB);
            Path rolled = ClientGameTestScreenshots.capture(context, ROLLED);
            RaptorRecolourScene.closeUps(context, world, NORTH, ROLLED);
            RaptorRecolourScene.colour(context, world, raptor, FAR_RGB);
            Path far = ClientGameTestScreenshots.capture(context, FAR_HUE);
            RaptorRecolourScene.closeUps(context, world, NORTH, FAR_HUE);
            RaptorRecolourScene.remove(context, world, raptor);
            Path empty = ClientGameTestScreenshots.capture(context, EMPTY);

            checkSouthSilhouette(context, world);
            RaptorRecolourScene.requireSilhouette(unedited, empty);
            BitSet body = RaptorRecolourScene.body();
            RaptorRecolourScene.requireDrawn(body, unedited, empty);
            RaptorRecolourScene.Counts counts =
                    RaptorRecolourScene.compare(
                            body, unedited, rolled, ROLLED_HUE_DEGREES, HUE_TOLERANCE_DEGREES);
            RaptorRecolourScene.Counts farCounts =
                    RaptorRecolourScene.compare(
                            body, unedited, far, FAR_HUE_DEGREES, HUE_TOLERANCE_DEGREES);
            Constants.LOG.info("Rolled colour check: {}; far hue check: {}", counts, farCounts);
            if (!counts.bright(MIN_MEASURABLE_SHARE)) {
                throw new IllegalStateException("The scene is too dark to judge: " + counts);
            }
            if (!counts.shows(MIN_ROLLED_CHANGED_SHARE, MIN_ON_HUE_SHARE)
                    || !counts.keepsDetail(MIN_DETAIL_SHARE)) {
                throw new IllegalStateException("The rolled colour does not show: " + counts);
            }
            if (!farCounts.shows(MIN_FAR_CHANGED_SHARE, MIN_ON_HUE_SHARE)
                    || !farCounts.carriesHue(MIN_FAR_ON_HUE_OF_CHANGED)
                    || !farCounts.keepsDetail(MIN_DETAIL_SHARE)) {
                throw new IllegalStateException("The far blue does not show: " + farCounts);
            }
        }
    }

    /** P14, P44 and P45. */
    private static void photographFixedFaults(ClientGameTestContext context) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.narrowView();
                    Restore _ = scene.noHud()) {
                naturalBacks(scene);
                Vec3 right = new Vec3(0, 0, -1);
                head(scene, Body.VELOCIRAPTOR, 0.75, "f114_p44_mouth_right", right);
                head(scene, Body.VELOCIRAPTOR, 0.75, "f114_p44_mouth_left", right.reverse());
                head(scene, Body.TRICERATOPS, 1.8, "f114_p45_frill_back", new Vec3(1, 0.8, -0.4));
                head(scene, Body.TRICERATOPS, 1.8, "f114_p45_frill_front", new Vec3(-1, 0.8, -0.4));
            }
        }
    }

    /** P14: ten rolls of the Natural button on a male Velociraptor. */
    private static void naturalBacks(StillAnimalScene scene) {
        RandomSource random = RandomSource.create(ROLL_SEED);
        List<UUID> raptors = new ArrayList<>();
        List<LayerColour> rolled = new ArrayList<>();
        AABB shown = null;
        for (int index = 0; index < ROLLS; index++) {
            Vec3 feet =
                    StillAnimalScene.SPOT.add(
                            (index % 2 - 0.5) * ROLL_SPACING_X,
                            0,
                            (index / 2 - 2) * ROLL_SPACING_Z);
            Map<VariantLayer, LayerColour> colours =
                    scene.eggs.onServer(level ->
                            CloneRoll.rollNatural(
                                    SpeciesRegistry.records().get(Body.VELOCIRAPTOR.type()),
                                    Gender.MALE,
                                    random));
            raptors.add(scene.spawn(Body.VELOCIRAPTOR, male(colours), 1, feet));
            rolled.add(colours.get(BACK));
            AABB box = Body.VELOCIRAPTOR.sideView(feet, 1);
            shown = shown == null ? box : shown.minmax(box);
        }
        scene.eggs.look(shown, new Vec3(0, 1, -0.8));
        raptors.forEach(raptor -> BakedSkins.await(scene.eggs.context, raptor));
        Set<Integer> backs = new HashSet<>();
        for (int index = 0; index < ROLLS; index++) {
            LayerColour colour = rolled.get(index);
            backs.add(
                    scene.onClient(
                            raptors.get(index), (_, animal) -> requireBack(animal, colour)));
        }
        long changed =
                rolled.stream().filter(DinosaurRecolourClientGameTest::isAwayFromTheMiddle).count();
        require(
                changed >= MIN_CHANGED_BACKS && backs.size() >= MIN_CHANGED_BACKS,
                changed + " of 10 backs are away from the middle colour, drawn in " + backs.size());
        scene.picture("f114_p14_natural_backs");
        raptors.forEach(scene::discard);
    }

    /**
     * Requires the finished skin of an animal to have the rolled colour on its back; returns that
     * colour, as the skin is baked in it. Client thread only.
     */
    private static int requireBack(Dinosaur animal, LayerColour rolled) {
        Identifier skin = BakedSkins.finishedSkinOf(animal);
        require(skin != null, "The skin of " + animal + " is not finished");
        List<Integer> drawn =
                SkinBaker.get().keyOf(skin).layers().stream()
                        .filter(layer -> layer.texture().getPath().endsWith(BACK_FILE))
                        .map(BakeLayer::packedColour)
                        .toList();
        var species = Dinosaur.speciesProjection(animal.getType());
        require(species != null, "The client has no data of the Velociraptor");
        int wanted = LayerTint.pack(rolled, species.medianOf(BACK, Gender.MALE), false);
        require(
                drawn.equals(List.of(wanted)),
                "The skin has the back in " + drawn + ", and " + wanted + " was rolled");
        return wanted;
    }

    /** Returns the rule of {@code CloneRollTest} for a back that looks different. */
    private static boolean isAwayFromTheMiddle(LayerColour back) {
        float red = ARGB.redFloat(back.rgb());
        float green = ARGB.greenFloat(back.rgb());
        float blue = ARGB.blueFloat(back.rgb());
        double most = Math.max(red, Math.max(green, blue));
        double least = Math.min(red, Math.min(green, blue));
        double lightness = (most + least) / 2;
        double saturation = (most - least) / (1 - Math.abs(2 * lightness - 1));
        return lightness <= 0.53 || lightness >= 0.6 || saturation <= 0.49 || saturation >= 0.54;
    }

    private static DinoData male(Map<VariantLayer, LayerColour> colours) {
        return DefaultBase.cleanGenome(Body.VELOCIRAPTOR.type())
                .withVariation(
                        new CloneVariation(
                                Map.of(),
                                1,
                                Optional.of(Gender.MALE),
                                RiskBehaviour.NONE,
                                Map.of(),
                                colours));
    }

    /** Pictures the head of a still adult, which looks west, from near. */
    private static void head(
            StillAnimalScene scene, Body body, double blocks, String name, Vec3 direction) {
        UUID id = scene.spawn(body, 1, StillAnimalScene.SPOT);
        AABB head =
                scene.onClient(
                        id,
                        (client, animal) ->
                                DrawnAnimal.of(client, animal).westEnd(animal.position(), blocks));
        scene.eggs.look(head, direction);
        BakedSkins.await(scene.eggs.context, id);
        scene.picture(name);
        scene.discard(id);
    }

    /**
     * Photographs the scene from the south ({@link RaptorRecolourScene.Setup#SOUTH}), which the
     * Iris test uses under a pack whose noon sun leans south, and checks that the silhouette
     * template is the raptor's outline there too.
     */
    private static void checkSouthSilhouette(
            ClientGameTestContext context, TestSingleplayerContext world) {
        UUID raptor = RaptorRecolourScene.frozenRaptor(context, world, SOUTH, SOUTH_UNEDITED);
        Path unedited = ClientGameTestScreenshots.capture(context, SOUTH_UNEDITED);
        RaptorRecolourScene.remove(context, world, raptor);
        Path empty = ClientGameTestScreenshots.capture(context, SOUTH_EMPTY);
        RaptorRecolourScene.requireSilhouette(unedited, empty);
    }
}
