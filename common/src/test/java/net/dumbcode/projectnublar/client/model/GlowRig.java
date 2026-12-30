package net.dumbcode.projectnublar.client.model;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The masks of the dinosaurs with the files, the models and the graphics card of the test. A file
 * is there when the test puts it here.
 */
public final class GlowRig implements GlowMasks.Game {
    /** The side of a small test skin in texels. */
    public static final int SIDE = 16;

    private static final String ASSETS = "/assets/projectnublar/";

    /** The masks under test. */
    public final GlowMasks masks = new GlowMasks(this);

    /** The layer files that are read. */
    public final Map<Identifier, SparseLayer> layers = new HashMap<>();

    /** The glow mask files of the resource packs. */
    public final Map<Identifier, int[]> glowFiles = new HashMap<>();

    /** The loaded models by name. */
    public final Map<Identifier, BakedGeoModel> models = new HashMap<>();

    /** The pigment tables by the species. */
    public final Map<Identifier, PigmentTable> tables = new HashMap<>();

    /** The layer files that were asked for, in order. */
    public final List<Identifier> askedLayers = new ArrayList<>();

    /** The files that a resource pack was asked for, in order. */
    public final List<Identifier> askedFiles = new ArrayList<>();

    /** The names of the pictures that went to the graphics card, in order. */
    public final List<Identifier> uploads = new ArrayList<>();

    /** The names that were freed, in order. */
    public final List<Identifier> released = new ArrayList<>();

    /** The picture of each name that has a texture made by code. */
    public final Map<Identifier, int[]> textures = new HashMap<>();

    /** Creates the rig, with no file and no model. */
    public GlowRig() {}

    /** A name of the mod. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    /** A clear picture of a small test skin. */
    public static int[] clear() {
        return new int[SIDE * SIDE];
    }

    /** A picture of a small test skin with one texel. */
    public static int[] texel(int x, int y, int argb) {
        int[] picture = clear();
        picture[y * SIDE + x] = argb;
        return picture;
    }

    /** Puts a layer file of a small test skin here. */
    public void layer(String file, int[] argb) {
        this.layers.put(id("textures/entity/" + file + ".png"), SparseLayer.of(argb, SIDE, SIDE));
    }

    /**
     * Puts a model of small cubes here. Each bone is {@code "name parent u v"}, with "-" for no
     * parent, and with no u and v for a bone with no cube. The six sides of a cube lie in the box
     * of 4 x 2 texels from (u, v) on, and the cube stands 4 u to the side, with its pivot below it.
     */
    public BakedGeoModel model(String name, String... bones) {
        BakedGeoModel model = small(name, bones);
        this.models.put(id(name), model);
        return model;
    }

    private static BakedGeoModel small(String name, String... bones) {
        JsonArray list = new JsonArray();
        for (String text : bones) {
            String[] words = text.split(" ");
            JsonObject bone = new JsonObject();
            bone.addProperty("name", words[0]);
            if (!words[1].equals("-")) {
                bone.addProperty("parent", words[1]);
            }
            bone.add("pivot", numbers(0, 0, 0));
            if (words.length > 2) {
                int u = Integer.parseInt(words[2]);
                int v = Integer.parseInt(words[3]);
                bone.add("pivot", numbers(4 * u, v, 0));
                JsonObject cube = new JsonObject();
                cube.add("origin", numbers(4 * u, v, 0));
                cube.add("size", numbers(1, 1, 1));
                cube.add("uv", numbers(u, v));
                JsonArray cubes = new JsonArray();
                cubes.add(cube);
                bone.add("cubes", cubes);
            }
            list.add(bone);
        }
        JsonObject description = new JsonObject();
        description.addProperty("identifier", "geometry." + name);
        description.addProperty("texture_width", SIDE);
        description.addProperty("texture_height", SIDE);
        JsonObject geometry = new JsonObject();
        geometry.add("description", description);
        geometry.add("bones", list);
        JsonArray geometries = new JsonArray();
        geometries.add(geometry);
        JsonObject file = new JsonObject();
        file.addProperty("format_version", "1.12.0");
        file.add("minecraft:geometry", geometries);
        return bake(name, file);
    }

    private static JsonArray numbers(int... values) {
        JsonArray array = new JsonArray();
        for (int value : values) {
            array.add(value);
        }
        return array;
    }

    /** Bakes a model file as GeckoLib does. */
    static BakedGeoModel bake(String name, JsonObject file) {
        return Geometry.GSON.fromJson(file, Geometry.class).bake(id("entity/" + name));
    }

    /** Puts a shipped model here. */
    public BakedGeoModel shippedModel(String name) throws IOException {
        return shippedModel(name, name);
    }

    /** Puts a shipped model here under another name, as if it were the one of a new animal. */
    public BakedGeoModel shippedModel(String source, String name) throws IOException {
        return shippedModel(source, name, _ -> {});
    }

    /**
     * Puts a changed copy of a shipped model here.
     *
     * @param change changes the JSON object of each bone of the file
     */
    public BakedGeoModel shippedModel(String source, String name, Consumer<JsonObject> change)
            throws IOException {
        try (InputStream stream = open("geckolib/models/entity/" + source + ".geo.json")) {
            JsonObject file =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            JsonObject geometry =
                    file.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            geometry.getAsJsonArray("bones").forEach(bone -> change.accept(bone.getAsJsonObject()));
            BakedGeoModel model = bake(name, file);
            this.models.put(id(name), model);
            return model;
        }
    }

    /** Puts a shipped layer file here, for example {@code velociraptor/male/eyes}. */
    public void shippedLayer(String file) throws IOException {
        String path = "textures/entity/" + file + ".png";
        try (InputStream stream = open(path)) {
            BufferedImage image = ImageIO.read(stream);
            int width = image.getWidth();
            int height = image.getHeight();
            int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
            this.layers.put(id(path), SparseLayer.of(argb, width, height));
        }
    }

    /** Reads the shipped pigment table of a species. */
    static PigmentTable shippedTable(String species) throws IOException {
        try (InputStream stream = open("pigment/" + species + ".json")) {
            var reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return PigmentTable.CODEC
                    .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .getOrThrow();
        }
    }

    private static InputStream open(String path) {
        return Objects.requireNonNull(GlowRig.class.getResourceAsStream(ASSETS + path), path);
    }

    /**
     * An animal of a shipped species in its base set, with the shipped files of its eyes and its
     * base, and its shipped model.
     *
     * @param model the name of the model of this sex
     */
    GlowMasks.Skin shippedAnimal(
            String species, String model, Gender sex, SpeciesData.@Nullable Eyeshine shine)
            throws IOException {
        shippedModel(model);
        List<SpeciesLayers.Layer> rows = SpeciesLayers.of(id(species), SkinSets.BASE, sex);
        SkinSet base = GlowMasksTest.set("", null);
        SkinFiles.Resolved files =
                SkinFiles.check(id(species), List.of(base), (_, _, _) -> rows, _ -> true)
                        .sets()
                        .get(SkinSets.BASE)
                        .get(sex);
        for (String layer : List.of("base", "eyes")) {
            // Some species have one eyes file for both sexes.
            String path = Objects.requireNonNull(files.file(layer, null), layer).getPath();
            shippedLayer(
                    path.substring("textures/entity/".length(), path.length() - ".png".length()));
        }
        return new GlowMasks.Skin(id(species), SkinSets.BASE, sex, files, id(model), shine);
    }

    /** The eyeshine pass of a shipped animal, asked for in a frame of its own. */
    public GlowMasks.@Nullable Pass shippedEyeshine(
            String species, String model, Gender sex, SpeciesData.@Nullable Eyeshine shine)
            throws IOException {
        FrameCount.next();
        return this.masks.eyeshine(shippedAnimal(species, model, sex, shine));
    }

    @Override
    public @Nullable SparseLayer layer(Identifier file) {
        this.askedLayers.add(file);
        return this.layers.get(file);
    }

    @Override
    public ModelSurface surface(Identifier model, int skinSize) {
        return ModelSurfaces.make(Objects.requireNonNull(this.models.get(model)), skinSize);
    }

    @Override
    public GlowMasks.@Nullable Picture read(Identifier file) {
        this.askedFiles.add(file);
        int[] argb = this.glowFiles.get(file);
        return argb == null ? null : new GlowMasks.Picture(argb.clone(), SIDE, SIDE);
    }

    @Override
    public @Nullable PigmentTable pigments(Identifier species) {
        return this.tables.get(species);
    }

    @Override
    public void upload(Identifier name, GlowMasks.Picture picture) {
        this.uploads.add(name);
        this.textures.put(name, picture.argb.clone());
    }

    @Override
    public void release(Identifier name) {
        this.released.add(name);
        this.textures.remove(name);
    }
}
