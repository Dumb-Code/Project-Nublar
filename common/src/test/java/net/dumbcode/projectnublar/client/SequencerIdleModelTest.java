package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.sequencer.SequencerRenderer;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The block model that an idle Sequencer shows ({@code ANIMATED} false) is the geo model that the
 * renderer draws, with the door closed, plus its glow faces, and it is lit as the renderer lights
 * the geo model, so the Sequencer does not change its look at the switch (F1.4 Task 7).
 */
class SequencerIdleModelTest {
    private static final String IDLE_MODEL =
            "/assets/projectnublar/models/block/sequencer_idle.json";
    private static final String UNLIT_IDLE_MODEL =
            "/assets/projectnublar/models/block/sequencer_idle_unlit.json";
    private static final String GEO_MODEL =
            "/assets/projectnublar/geckolib/models/block/sequencer.geo.json";
    private static final String BLOCKSTATE = "/assets/projectnublar/blockstates/sequencer.json";

    /** The texture slot of the base faces in the idle model. */
    private static final String TEXTURE_SLOT = "#texture";

    /** The texture slot of the glow faces in the idle model. */
    private static final String GLOW_SLOT = "#glow";

    /** The texture slot of the dye faces in the idle models. */
    private static final String DYE_SLOT = "#dye";

    /** The glow mask's texture as the block model names it. */
    private static final String GLOW_TEXTURE = "projectnublar:block/sequencer_glow";

    /** The dye mask's texture as the block model names it. */
    private static final String DYE_TEXTURE = "projectnublar:block/sequencer_dye_mask";

    /**
     * The tint index of the dye faces: the first block tint of the Sequencer, the dye colour
     * ({@code SequencerDyeTint}).
     */
    private static final int DYE_TINT_INDEX = 0;

    /** The dark texture as the block model names it. */
    private static final String DARK_TEXTURE = "projectnublar:block/sequencer_dark";

    /** The idle model of the finished Sequencer with power: the lit look. */
    private static final String IDLE_MODEL_ID = "projectnublar:block/sequencer_idle";

    /** The idle model of the finished Sequencer without power: the unlit look. */
    private static final String UNLIT_IDLE_MODEL_ID = "projectnublar:block/sequencer_idle_unlit";

    /** The empty model that the master shows while the renderer draws it. */
    private static final String EMPTY_MODEL_ID = "projectnublar:block/sequencer_empty";

    /** A geo model's x and z count from the block's centre; a block model's from its corner. */
    private static final double HALF_BLOCK_PIXELS = 8.0;

    /** The block model limits of 26.2 ({@code CuboidModelElement}). */
    private static final double MIN_EXTENT = -16.0;

    private static final double MAX_EXTENT = 32.0;

    /** The block light that a glow face gives itself: full, as a lit texture. */
    private static final int FULL_LIGHT_EMISSION = 15;

    private static final double EPSILON = 1.0E-3;

    /** The renderer's class needs the game's registries ({@code GeoBlockRenderer}). */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * GeckoLib mirrors a geo cube's x ({@code GeometryCube.bake}: x becomes -(x + width)), so the
     * base element of each geo cube spans x from 8 - (x + width) to 8 - x, with one element per
     * cube.
     */
    @Test
    void theIdleModelHasOneElementPerCubeOfTheGeoModel() throws IOException {
        List<double[]> geoBoxes = new ArrayList<>();
        JsonObject geometry =
                read(GEO_MODEL).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        for (JsonElement bone : geometry.getAsJsonArray("bones")) {
            JsonArray cubes = bone.getAsJsonObject().getAsJsonArray("cubes");
            if (cubes == null) {
                continue;
            }
            for (JsonElement cube : cubes) {
                double[] origin = vector(cube.getAsJsonObject().getAsJsonArray("origin"));
                double[] size = vector(cube.getAsJsonObject().getAsJsonArray("size"));
                geoBoxes.add(
                        new double[] {
                            HALF_BLOCK_PIXELS - origin[0] - size[0],
                            origin[1],
                            origin[2] + HALF_BLOCK_PIXELS,
                            HALF_BLOCK_PIXELS - origin[0],
                            origin[1] + size[1],
                            origin[2] + size[2] + HALF_BLOCK_PIXELS
                        });
            }
        }

        List<double[]> idleBoxes = new ArrayList<>(geoBoxes.size());
        for (JsonObject element : elementsWithSlot(read(IDLE_MODEL), TEXTURE_SLOT)) {
            idleBoxes.add(box(element));
        }
        // The idle model keeps the original file order. The chip bones now follow the last rack.
        geoBoxes.sort(java.util.Arrays::compare);
        idleBoxes.sort(java.util.Arrays::compare);
        assertEquals(geoBoxes.size(), idleBoxes.size(), "one base element per geo cube");
        for (int i = 0; i < idleBoxes.size(); i++) {
            double[] box = idleBoxes.get(i);
            for (int axis = 0; axis < box.length; axis++) {
                assertEquals(geoBoxes.get(i)[axis], box[axis], EPSILON, "element " + i + " box");
            }
        }
    }

    @Test
    void everyElementIsInsideTheBlockModelLimits() throws IOException {
        for (JsonElement element : read(IDLE_MODEL).getAsJsonArray("elements")) {
            for (double value : box(element.getAsJsonObject())) {
                assertTrue(
                        value >= MIN_EXTENT && value <= MAX_EXTENT,
                        "outside the block model limits: " + element);
            }
        }
    }

    /**
     * The renderer lights the model as the game lights a block model with no ambient occlusion and
     * the default face shade ({@code MachineRenderer}, "One brightness").
     */
    @Test
    void theIdleModelIsLitFlatWithFaceShade() throws IOException {
        JsonObject model = read(IDLE_MODEL);
        assertTrue(
                model.has("ambientocclusion") && !model.get("ambientocclusion").getAsBoolean(),
                "the idle model sets \"ambientocclusion\": false");
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject cube = element.getAsJsonObject();
            assertTrue(
                    !cube.has("shade") || cube.get("shade").getAsBoolean(),
                    "an element turns its face shade off: " + cube);
        }
    }

    /**
     * The idle model is the powered look: glow faces with the glow mask at full light emission,
     * each on the box and rotation of a base element, so it lies on that element's face.
     */
    @Test
    void theGlowElementsNameTheGlowMaskAndLieOnBaseElements() throws IOException {
        JsonObject model = read(IDLE_MODEL);
        assertEquals(GLOW_TEXTURE, model.getAsJsonObject("textures").get("glow").getAsString());
        List<JsonObject> base = elementsWithSlot(model, TEXTURE_SLOT);
        List<JsonObject> glow = elementsWithSlot(model, GLOW_SLOT);
        assertFalse(glow.isEmpty(), "the idle model has no glow face");
        for (JsonObject element : glow) {
            assertEquals(
                    FULL_LIGHT_EMISSION, element.get("light_emission").getAsInt(), "" + element);
            assertTrue(
                    hasMatchingBase(element, base),
                    "a glow element on no base element: " + element);
        }
        for (JsonObject element : base) {
            assertFalse(element.has("light_emission"), "a base element glows: " + element);
        }
    }

    /**
     * Without power the idle Sequencer shows the unlit look: the base elements of the lit look,
     * with the dark texture, then its dye elements (the block tint darkens the dye without power,
     * as the renderer does), and no glow face, as the renderer draws an assembled Sequencer with no
     * power.
     */
    @Test
    void theUnlitIdleModelIsTheBaseWithTheDarkTextureAndNoGlow() throws IOException {
        JsonObject unlit = read(UNLIT_IDLE_MODEL);
        assertEquals(DARK_TEXTURE, unlit.getAsJsonObject("textures").get("texture").getAsString());
        assertEquals(
                unlit.getAsJsonObject("textures").get("dye"),
                read(IDLE_MODEL).getAsJsonObject("textures").get("dye"),
                "the unlit look names the dye mask as the lit look does");
        assertTrue(
                unlit.has("ambientocclusion") && !unlit.get("ambientocclusion").getAsBoolean(),
                "the unlit idle model sets \"ambientocclusion\": false");
        JsonObject lit = read(IDLE_MODEL);
        List<JsonObject> litBase = elementsWithSlot(lit, TEXTURE_SLOT);
        List<JsonObject> litDye = elementsWithSlot(lit, DYE_SLOT);
        JsonArray elements = unlit.getAsJsonArray("elements");
        assertEquals(
                litBase.size() + litDye.size(),
                elements.size(),
                "the unlit look has only base and dye elements");
        for (int i = 0; i < litBase.size(); i++) {
            assertEquals(litBase.get(i), elements.get(i), "unlit element " + i);
        }
        for (int i = 0; i < litDye.size(); i++) {
            assertEquals(litDye.get(i), elements.get(litBase.size() + i), "unlit dye element " + i);
        }
        assertEquals(
                textureFile(Identifier.parse(DARK_TEXTURE)), SequencerRenderer.LOOK.darkTexture());
    }

    /**
     * Each idle model shows the dye: one more element on the box and rotation of a base element for
     * each cube with a face that holds dye mask pixels, every face of it on the dye mask with the
     * dye's tint index, and no light emission. The dye mask is forced translucent, so a tint with
     * no alpha (a Sequencer with no colour) draws nothing on the blue paint. No base or glow face
     * takes a tint.
     */
    @Test
    void theDyeElementsNameTheDyeMaskWithTheTintAndLieOnBaseElements() throws IOException {
        JsonObject model = read(IDLE_MODEL);
        JsonObject dyeTexture = model.getAsJsonObject("textures").getAsJsonObject("dye");
        assertNotNull(dyeTexture, "the idle model names no dye texture");
        assertEquals(DYE_TEXTURE, dyeTexture.get("sprite").getAsString());
        assertTrue(
                dyeTexture.get("force_translucent").getAsBoolean(),
                "the dye mask is not forced translucent");
        List<JsonObject> base = elementsWithSlot(model, TEXTURE_SLOT);
        List<JsonObject> dye = elementsWithSlot(model, DYE_SLOT);
        assertFalse(dye.isEmpty(), "the idle model has no dye face");
        for (JsonObject element : dye) {
            assertFalse(element.has("light_emission"), "a dye element glows: " + element);
            assertTrue(
                    hasMatchingBase(element, base), "a dye element on no base element: " + element);
            for (Map.Entry<String, JsonElement> face :
                    element.getAsJsonObject("faces").entrySet()) {
                JsonObject faceObject = face.getValue().getAsJsonObject();
                assertTrue(faceObject.has("tintindex"), "an untinted dye face: " + element);
                assertEquals(DYE_TINT_INDEX, faceObject.get("tintindex").getAsInt(), "" + element);
            }
        }
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject cube = element.getAsJsonObject();
            for (Map.Entry<String, JsonElement> face : cube.getAsJsonObject("faces").entrySet()) {
                JsonObject faceObject = face.getValue().getAsJsonObject();
                if (!DYE_SLOT.equals(faceObject.get("texture").getAsString())) {
                    assertFalse(faceObject.has("tintindex"), "a tinted face off the dye: " + cube);
                }
            }
        }
    }

    /** The renderer's glow and dye layers and the idle model draw the same masks. */
    @Test
    void theRendererAndTheIdleModelUseTheSameLooks() throws IOException {
        Map<String, JsonElement> textures = read(IDLE_MODEL).getAsJsonObject("textures").asMap();
        assertEquals(
                textureFile(Identifier.parse(textures.get("glow").getAsString())),
                SequencerRenderer.LOOK.glowMask());
        assertEquals(
                textureFile(Identifier.parse(textures.get("texture").getAsString())),
                SequencerRenderer.LOOK.texture());
        assertEquals(
                Identifier.fromNamespaceAndPath(
                        "projectnublar", "textures/block/sequencer_dark.png"),
                SequencerRenderer.LOOK.darkTexture());
        assertEquals(
                textureFile(
                        Identifier.parse(
                                textures.get("dye").getAsJsonObject().get("sprite").getAsString())),
                SequencerRenderer.DYE_MASK);
    }

    /**
     * The idle master shows the lit idle model with power and the unlit one without ({@code
     * MachineBlock.POWERED}), each turned as {@code GeoBlockRenderer} turns the geo model for each
     * facing (north none, east 90, south 180, west 270 degrees about y); the master of a machine
     * that the renderer draws shows the empty model.
     */
    @Test
    void theBlockstateTurnsTheIdleModelAsTheRendererTurnsTheGeoModel() throws IOException {
        JsonObject variants = read(BLOCKSTATE).getAsJsonObject("variants");
        Map<String, Integer> turns = Map.of("north", 0, "east", 90, "south", 180, "west", 270);
        Map<String, String> looks = Map.of("true", IDLE_MODEL_ID, "false", UNLIT_IDLE_MODEL_ID);
        for (Map.Entry<String, Integer> facing : turns.entrySet()) {
            for (Map.Entry<String, String> look : looks.entrySet()) {
                String key =
                        "animated=false,facing=" + facing.getKey() + ",powered=" + look.getKey();
                JsonObject idle = variants.getAsJsonObject(key);
                assertNotNull(idle, "no variant " + key);
                assertEquals(look.getValue(), idle.get("model").getAsString(), key);
                int turn = idle.has("y") ? idle.get("y").getAsInt() : 0;
                assertEquals(facing.getValue(), turn, "turn of " + key);
            }

            JsonObject drawn = variants.getAsJsonObject("animated=true,facing=" + facing.getKey());
            assertNotNull(drawn, "no drawn variant facing " + facing.getKey());
            assertEquals(EMPTY_MODEL_ID, drawn.get("model").getAsString());
        }
        assertEquals(
                (looks.size() + 1) * turns.size(),
                variants.size(),
                "one variant per state of the master");
    }

    /** Returns the texture file of a block model texture id. */
    private static Identifier textureFile(Identifier texture) {
        return texture.withPath(path -> "textures/" + path + ".png");
    }

    private static boolean hasMatchingBase(JsonObject glow, List<JsonObject> base) {
        for (JsonObject element : base) {
            if (element.get("from").equals(glow.get("from"))
                    && element.get("to").equals(glow.get("to"))
                    && String.valueOf(element.get("rotation"))
                            .equals(String.valueOf(glow.get("rotation")))) {
                return true;
            }
        }
        return false;
    }

    /** Returns the elements whose faces all use one texture slot. */
    private static List<JsonObject> elementsWithSlot(JsonObject model, String slot) {
        List<JsonObject> found = new ArrayList<>();
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
            boolean all = !faces.isEmpty();
            for (Map.Entry<String, JsonElement> face : faces.entrySet()) {
                all &= slot.equals(face.getValue().getAsJsonObject().get("texture").getAsString());
            }
            if (all) {
                found.add(element.getAsJsonObject());
            }
        }
        return found;
    }

    private static double[] box(JsonObject element) {
        double[] from = vector(element.getAsJsonArray("from"));
        double[] to = vector(element.getAsJsonArray("to"));
        return new double[] {from[0], from[1], from[2], to[0], to[1], to[2]};
    }

    private static double[] vector(JsonArray array) {
        return new double[] {
            array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble()
        };
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = SequencerIdleModelTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
