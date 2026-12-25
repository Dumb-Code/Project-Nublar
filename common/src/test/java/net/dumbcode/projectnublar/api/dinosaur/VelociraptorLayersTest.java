package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.Test;

/**
 * The layer textures of the Velociraptor (F1.5b Task 17). They are cut from the painted skin of its
 * model, {@code base.png}: the layers before them were painted for another model, so nearly all of
 * their paint lay where no face of this model looks.
 */
class VelociraptorLayersTest {
    private static final String VELOCIRAPTOR = "velociraptor";

    /** The layers over the base of each sex: without this list a table with none would pass. */
    private static final Map<Gender, Set<String>> LAYER_NAMES =
            Map.of(
                    Gender.MALE,
                    Set.of(
                            "belly",
                            "yellow",
                            "stripes",
                            "head",
                            "feet",
                            "claws",
                            "mouth",
                            "nostrils",
                            "eyes",
                            "eyelids"),
                    Gender.FEMALE,
                    Set.of(
                            "belly",
                            "back",
                            "stripes",
                            "head",
                            "feet",
                            "claws",
                            "mouth",
                            "nostrils",
                            "eyes",
                            "eyelids"));

    /** The width and height of the model's UV map, which its faces count in. */
    private static final int UV_SIZE = 256;

    private static final int TEXTURE_SIZE = 1_024;

    /** How many texels one pixel of the UV map is wide and high. */
    private static final int SCALE = TEXTURE_SIZE / UV_SIZE;

    /**
     * Each layer paints at least one texel, and only pixels of the UV map that a face of the model
     * touches. A whole pixel counts, because a face can end inside one.
     */
    @Test
    void eachLayerLiesOnTheFacesOfTheModel() throws IOException {
        for (Gender sex : Gender.values()) {
            boolean[] faces = LayerTextures.onModel(VELOCIRAPTOR, sex, UV_SIZE, UV_SIZE);
            for (SpeciesLayers.Layer layer : layersOverTheBase(sex)) {
                int painted = 0;
                int offTheModel = 0;
                int[] argb = texels(sex, layer);
                for (int i = 0; i < argb.length; i++) {
                    if (ARGB.alpha(argb[i]) > 0) {
                        int u = i % TEXTURE_SIZE / SCALE;
                        int v = i / TEXTURE_SIZE / SCALE;
                        painted++;
                        offTheModel += faces[v * UV_SIZE + u] ? 0 : 1;
                    }
                }
                assertTrue(painted > 0, sex + " " + layer.name() + " is empty");
                assertEquals(0, offTheModel, sex + " " + layer.name() + " paints off the model");
            }
        }
    }

    /**
     * No texel is in two layers, so the order of the layers never hides one of them. The eyelids
     * are the exception: they draw over the eyes, and only while the animal rests.
     */
    @Test
    void noTexelIsInTwoLayers() throws IOException {
        for (Gender sex : Gender.values()) {
            String[] owners = new String[TEXTURE_SIZE * TEXTURE_SIZE];
            for (SpeciesLayers.Layer layer : layersOverTheBase(sex)) {
                if (layer.name().equals("eyelids")) {
                    continue;
                }
                int[] argb = texels(sex, layer);
                for (int i = 0; i < argb.length; i++) {
                    if (ARGB.alpha(argb[i]) == 0) {
                        continue;
                    }
                    if (owners[i] != null) {
                        fail(sex + " " + layer.name() + " shares a texel with " + owners[i]);
                    }
                    owners[i] = layer.name();
                }
            }
        }
    }

    private static int[] texels(Gender sex, SpeciesLayers.Layer layer) throws IOException {
        LayerTextures.Texture texture = LayerTextures.read(VELOCIRAPTOR, sex, layer.name());
        assertEquals(TEXTURE_SIZE, texture.width(), sex + " " + layer.name() + " width");
        assertEquals(TEXTURE_SIZE, texture.height(), sex + " " + layer.name() + " height");
        return texture.argb();
    }

    /** The rows of the layer table but the base, after a check that they are the expected ones. */
    private static List<SpeciesLayers.Layer> layersOverTheBase(Gender sex) {
        List<SpeciesLayers.Layer> layers =
                SpeciesLayers.of(Constants.modLoc(VELOCIRAPTOR), VariantLayer.OWN_SET, sex).stream()
                        .filter(layer -> !layer.name().equals(BaseSpecies.BASE_LAYER))
                        .toList();
        assertEquals(
                LAYER_NAMES.get(sex),
                layers.stream().map(SpeciesLayers.Layer::name).collect(Collectors.toSet()),
                sex + " layers in the table");
        return layers;
    }
}
