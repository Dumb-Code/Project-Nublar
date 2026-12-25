package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

/**
 * {@code f15b_layers_female_raptor} shows the female Velociraptor beside its colour window, with
 * Base, Belly, Back, Stripes, Head and Feet. {@code f15b_layers_male_brachiosaurus} shows the male
 * Brachiosaurus beside its colour window, with Base, Back, Belly and the Blue crest and neck layer.
 * The finished skin of each animal is made of the file of each of these layers, and of no colour
 * layer that the window does not list.
 */
public final class F15bColourLayersClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        photograph(
                context,
                EntityInit.VELOCIRAPTOR.get(),
                GenderChoice.FEMALE,
                List.of("Base", "Belly", "Back", "Stripes", "Head", "Feet"),
                "f15b_layers_female_raptor");
        photograph(
                context,
                EntityInit.BRACHIOSAURUS.get(),
                GenderChoice.MALE,
                List.of("Base", "Belly", "Back", "Blue"),
                "f15b_layers_male_brachiosaurus");
    }

    private static void photograph(
            ClientGameTestContext context,
            EntityType<? extends Dinosaur> type,
            GenderChoice sex,
            List<String> layers,
            String picture) {
        try (var world = Fixture.createWorld(context)) {
            var test = new Playtest(context, world);
            try (var motion = test.scene.reducedMotion();
                    var window = test.scene.window(Playtest.WIDE)) {
                var drive = Playtest.sample(EditToHatchClientGameTest.colourDrive(), type, 1.0);
                test.place(
                        drive.withHatch(type), Playtest.genome(type).withGenderChoice(sex, true));
                EditColourTryClientGameTest.openColour(test);
                test.check(frame -> {
                    for (String layer : layers) {
                        require(frame.hasText(layer), "Missing " + layer + " in " + picture);
                    }
                    var animal = (LivingEntityRenderState) EditPreviewClientGameTest.animal(frame);
                    require(
                            animal.entityType == type
                                    && Boolean.valueOf(sex == GenderChoice.MALE)
                                            .equals(animal.getGeckolibData(DinosaurRenderer.MALE)),
                            "The colour window shows the wrong animal or sex");
                    requireLayers(
                            BakedSkins.filesOf(EditPreviewClientGameTest.skin(frame)),
                            type,
                            sex == GenderChoice.MALE ? Gender.MALE : Gender.FEMALE,
                            layers.size());
                });
                test.capture(picture);
            }
        }
    }

    /**
     * Checks that a skin has each colour layer and each detail of its species, and as many colour
     * layers as the window lists.
     */
    private static void requireLayers(
            List<Identifier> laid, EntityType<?> type, Gender sex, int listed) {
        var wanted = DinosaurPasses.layerTextures(type, sex);
        require(
                Set.copyOf(laid).equals(wanted),
                "The skin has the layers " + laid + ", not " + wanted);
        var details =
                SpeciesLayers.of(EntityType.getKey(type), SkinSets.BASE, sex).stream()
                        .filter(row -> row.kind() == SpeciesLayers.Kind.DETAIL)
                        .map(SpeciesLayers.Layer::name)
                        .toList();
        long coloured = laid.stream().filter(file -> !details.contains(layerOf(file))).count();
        require(
                coloured == listed,
                "The skin has " + coloured + " colour layers, and the window lists " + listed);
    }

    private static String layerOf(Identifier file) {
        String path = file.getPath();
        return path.substring(path.lastIndexOf('/') + 1, path.lastIndexOf('.'));
    }
}
