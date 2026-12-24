package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * The shipped layer textures and the faces of the shipped models, for the tests that measure them:
 * {@link SpeciesPalettesTest}, {@link VelociraptorLayersTest} and {@code SkinAssetTest}.
 */
public final class LayerTextures {
    /** The other gender's crest bone, which {@code DinosaurRenderer} hides (Brachiosaurus only). */
    private static final Map<Gender, String> HIDDEN_CREST =
            Map.of(Gender.MALE, "crestFemale1", Gender.FEMALE, "crestMale1");

    private LayerTextures() {
        throw new AssertionError("No LayerTextures instances");
    }

    /**
     * Reads one layer texture of the base set on its own model.
     *
     * @param species the path of the species' id
     * @param sex the sex that draws the texture
     * @param layer the layer name
     * @return the texels
     * @throws IOException if the file cannot be read
     */
    static Texture read(String species, Gender sex, String layer) throws IOException {
        List<SpeciesLayers.Layer> rows =
                SpeciesLayers.of(Constants.modLoc(species), SkinSets.BASE, sex);
        return read(fileOf(species, "", null, isShared(rows, layer), sex, layer));
    }

    /**
     * Returns the file of a layer by the path rules of the game.
     *
     * @param species the path of the species' id
     * @param set the skin set of the layer
     * @param model the model that draws it; null for the model of the species
     * @param sex the sex that draws it
     * @param layer the layer name
     * @return the path from {@code textures/entity/} on
     */
    public static String fileOf(
            String species, SkinSet set, @Nullable Identifier model, Gender sex, String layer) {
        Identifier id = Constants.modLoc(species);
        boolean isOwn = Objects.equals(set.model().map(SkinModel::files).orElse(null), model);
        return fileOf(
                species,
                set.textureSet(),
                isOwn ? null : (model == null ? id : model).getPath(),
                isShared(SpeciesLayers.fitted(id, set, model, sex), layer),
                sex,
                layer);
    }

    private static String fileOf(
            String species,
            String textureSet,
            @Nullable String otherModel,
            boolean isShared,
            Gender sex,
            String layer) {
        return species
                + "/"
                + (textureSet.isEmpty() ? "" : textureSet + "/")
                + (otherModel == null ? "" : "on_" + otherModel + "/")
                + (isShared ? "shared" : sex.name().toLowerCase(Locale.ROOT))
                + "/"
                + layer
                + ".png";
    }

    private static boolean isShared(List<SpeciesLayers.Layer> rows, String layer) {
        return rows.stream().anyMatch(row -> row.name().equals(layer) && row.sharedByGenders());
    }

    /**
     * Reads one texture.
     *
     * @param file the path from {@code textures/entity/} on, as {@link #fileOf} gives it
     * @return the texels
     * @throws IOException if the file cannot be read
     */
    public static Texture read(String file) throws IOException {
        String path = "/assets/projectnublar/textures/entity/" + file;
        try (InputStream stream = LayerTextures.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the test class path");
            BufferedImage image = ImageIO.read(stream);
            int width = image.getWidth();
            int height = image.getHeight();
            return new Texture(width, height, image.getRGB(0, 0, width, height, null, 0, width));
        }
    }

    /**
     * Whether each texel of a layer texture (row by row) lies on a face of the sex's model, as
     * {@code uv_mask} of the script reads the geo: the male T. rex geo for the male, the other
     * gender's crest left out. A texel that no face uses never draws.
     */
    static boolean[] onModel(String species, Gender sex, int width, int height) throws IOException {
        return onModel(species, null, sex, width, height);
    }

    /**
     * Whether each texel lies on a face of a model, as {@link #onModel(String, Gender, int, int)}.
     *
     * @param model the model of a skin set; null for the one that the sex has from its species
     */
    static boolean[] onModel(
            String species, @Nullable Identifier model, Gender sex, int width, int height)
            throws IOException {
        JsonObject geo = model == null ? geo(species, sex) : geo(model.getPath());
        JsonObject description = geo.getAsJsonObject("description");
        double scaleX = (double) width / GsonHelper.getAsInt(description, "texture_width");
        double scaleY = (double) height / GsonHelper.getAsInt(description, "texture_height");
        JsonArray bones = geo.getAsJsonArray("bones");
        Set<String> hidden = boneAndBelow(bones, HIDDEN_CREST.get(sex));
        boolean[] onModel = new boolean[width * height];
        for (JsonElement element : bones) {
            JsonObject bone = element.getAsJsonObject();
            if (hidden.contains(GsonHelper.getAsString(bone, "name"))) {
                continue;
            }
            for (JsonElement cube : GsonHelper.getAsJsonArray(bone, "cubes", new JsonArray())) {
                for (double[] rect : faceRects(cube.getAsJsonObject())) {
                    mark(onModel, width, rect, scaleX, scaleY);
                }
            }
        }
        return onModel;
    }

    /**
     * Marks the texels under one face rectangle {u, v, width, height} (geo pixels, scaled to the
     * texture): every texel that the rectangle touches, as the script's floor and ceiling.
     */
    private static void mark(
            boolean[] onModel, int width, double[] rect, double scaleX, double scaleY) {
        int height = onModel.length / width;
        int left = Math.max(0, (int) Math.floor(Math.min(rect[0], rect[0] + rect[2]) * scaleX));
        int right = Math.min(width, (int) Math.ceil(Math.max(rect[0], rect[0] + rect[2]) * scaleX));
        int top = Math.max(0, (int) Math.floor(Math.min(rect[1], rect[1] + rect[3]) * scaleY));
        int bottom =
                Math.min(height, (int) Math.ceil(Math.max(rect[1], rect[1] + rect[3]) * scaleY));
        for (int y = top; y < bottom; y++) {
            Arrays.fill(onModel, y * width + left, y * width + Math.max(left, right), true);
        }
    }

    /** The sex's geometry: {@code <species>_male.geo.json} for a male when there is one. */
    private static JsonObject geo(String species, Gender sex) throws IOException {
        String folder = "/assets/projectnublar/geckolib/models/entity/" + species;
        URL male =
                sex == Gender.MALE
                        ? LayerTextures.class.getResource(folder + "_male.geo.json")
                        : null;
        URL url = male != null ? male : LayerTextures.class.getResource(folder + ".geo.json");
        return geo(url, folder);
    }

    private static JsonObject geo(String model) throws IOException {
        String path = "/assets/projectnublar/geckolib/models/entity/" + model;
        return geo(LayerTextures.class.getResource(path + ".geo.json"), path);
    }

    private static JsonObject geo(@Nullable URL url, String path) throws IOException {
        assertNotNull(url, path + ".geo.json is not on the test class path");
        try (Reader reader = new InputStreamReader(url.openStream(), StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader)
                    .getAsJsonArray("minecraft:geometry")
                    .get(0)
                    .getAsJsonObject();
        }
    }

    /** The names of a bone and of every bone under it. */
    private static Set<String> boneAndBelow(JsonArray bones, String root) {
        Set<String> names = new HashSet<>(Set.of(root));
        boolean grew = true;
        while (grew) {
            grew = false;
            for (JsonElement element : bones) {
                JsonObject bone = element.getAsJsonObject();
                if (bone.has("parent") && names.contains(GsonHelper.getAsString(bone, "parent"))) {
                    grew |= names.add(GsonHelper.getAsString(bone, "name"));
                }
            }
        }
        return names;
    }

    /**
     * The texture rectangles {u, v, width, height} of a cube's faces, in geo pixels: its per-face
     * UV, or the six faces of box UV.
     */
    private static List<double[]> faceRects(JsonObject cube) {
        JsonElement uv = cube.get("uv");
        if (uv.isJsonObject()) {
            List<double[]> rects = new ArrayList<>();
            for (Map.Entry<String, JsonElement> face : uv.getAsJsonObject().entrySet()) {
                JsonObject faceUv = face.getValue().getAsJsonObject();
                double[] at = doubles(faceUv.getAsJsonArray("uv"));
                double[] size = doubles(faceUv.getAsJsonArray("uv_size"));
                rects.add(new double[] {at[0], at[1], size[0], size[1]});
            }
            return rects;
        }
        double[] at = doubles(uv.getAsJsonArray());
        double[] size = doubles(cube.getAsJsonArray("size"));
        double u = at[0];
        double v = at[1];
        double w = size[0];
        double h = size[1];
        double d = size[2];
        return List.of(
                new double[] {u, v + d, d, h},
                new double[] {u + d, v + d, w, h},
                new double[] {u + d + w, v + d, d, h},
                new double[] {u + 2 * d + w, v + d, w, h},
                new double[] {u + d, v, w, d},
                new double[] {u + d + w, v, w, d});
    }

    private static double[] doubles(JsonArray array) {
        double[] values = new double[array.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = array.get(i).getAsDouble();
        }
        return values;
    }

    /**
     * One texture.
     *
     * @param width the width in texels
     * @param height the height in texels
     * @param argb the texels, row by row
     */
    public record Texture(int width, int height, int[] argb) {}
}
