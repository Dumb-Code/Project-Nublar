package net.dumbcode.projectnublar.client.model;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.OkLab;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.mask.EyeshineMask;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;

/**
 * The skin of a male Tyrannosaurus, baked from the shipped layers, model and pigment table, for a
 * test of another package that has no client. It tells what lies on the left and on the right side
 * of the animal.
 */
public final class ChimeraRig {
    private static final Identifier SPECIES = GlowRig.id("tyrannosaurus_rex");
    private static final String MODEL = "tyrannosaurus_rex_male";
    private static final UUID ANIMAL = new UUID(2, 4);
    private static final int CORNERS = 4;

    private final SpeciesProjection projection =
            new SpeciesProjection(SPECIES, 4, "cretaceous", List.of());
    private final GlowRig files = new GlowRig();
    private final ModelSurface surface;
    private final SkinLooks.Source source;
    private final SparseLayer eyes;
    private final EyeshineMask eyeMask;

    /** Creates the rig and reads the files. */
    public ChimeraRig() throws IOException {
        this.surface = ModelSurfaces.make(this.files.shippedModel(MODEL), 1024);
        SkinFiles.OfSpecies checked = SkinFiles.check(this.projection, ChimeraRig::exists);
        LayerSources texels = new BakerRig().baker.sources();
        texels.replace(
                LayerSources.decode(checked.skins(), (file, _) -> painted(file), Runnable::run)
                        .join());
        PigmentTable table = table();
        this.source =
                new SkinLooks.Source(
                        SpeciesLayers.OfSpecies::new,
                        (_, set, sex) -> checked.sets().get(set).get(sex),
                        texels,
                        () -> SPECIES,
                        _ -> table,
                        (_, _) -> this.surface);
        this.eyes = painted(GlowRig.id("textures/entity/tyrannosaurus_rex/male/eyes.png"));
        this.eyeMask = EyeshineMask.eyeshine(this.eyes, this.surface, 0, 0);
    }

    private static boolean exists(Identifier file) {
        return ChimeraRig.class.getResource("/assets/projectnublar/" + file.getPath()) != null;
    }

    private SparseLayer painted(Identifier file) {
        String path = file.getPath();
        try {
            this.files.shippedLayer(
                    path.substring("textures/entity/".length(), path.length() - ".png".length()));
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
        return this.files.layers.get(file);
    }

    private static PigmentTable table() throws IOException {
        String path = "/assets/projectnublar/pigment/tyrannosaurus_rex.json";
        try (InputStream stream = ChimeraRig.class.getResourceAsStream(path)) {
            var reader =
                    new InputStreamReader(
                            Objects.requireNonNull(stream, path), StandardCharsets.UTF_8);
            return PigmentTable.CODEC
                    .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .getOrThrow();
        }
    }

    /** The finished skin of a male with this genome, as ARGB. */
    public int[] bake(DinoData genome) {
        if (genome.gender() != Gender.MALE) {
            throw new IllegalArgumentException("The rig has the files of the male");
        }
        SkinSet base = SkinSets.of(this.projection.skins()).getFirst();
        SkinLooks.Animal animal =
                new SkinLooks.Animal()
                        .set(SPECIES, genome, ANIMAL, base, GlowRig.id(MODEL), this.projection, 0);
        DrawnSkin.Look look = SkinLooks.lookOf(new DrawnSkin(), animal, this.source);
        int[] skin = new int[1024 * 1024];
        LayerCompositor.composite(skin, look.own().sources().get());
        return skin;
    }

    /** Whether the model has a bone of its own for an eye. */
    public boolean hasEyeBones() {
        return this.surface.faces().stream().anyMatch(face -> face.bone().startsWith("eye"));
    }

    /** The middle colour of the iris of one eye of a skin, as RGB. */
    public int iris(int[] skin, boolean left) {
        return middle(skin, left, true);
    }

    /** The middle colour of the pupil and the highlight of one eye of a skin, as RGB. */
    public int restOfTheEye(int[] skin, boolean left) {
        return middle(skin, left, false);
    }

    private int middle(int[] skin, boolean left, boolean isIris) {
        Occupancy eye = this.eyeMask.eyeTexels(left);
        int[] texels = new int[this.eyes.size()];
        for (int i = 0; i < texels.length; i++) {
            int texel = this.eyes.index(i);
            boolean counts =
                    eye.contains(texel) && EyeshineMask.isIris(this.eyes.argb(i)) == isIris;
            texels[i] = counts ? skin[texel] : 0;
        }
        return OkLab.middleOf(texels) & 0xFFFFFF;
    }

    /** Whether most of the head differs between two skins: the bones that carry the eyes. */
    public boolean isBlueBesideTheEyes(int[] before, int[] after) {
        long all = 0;
        long changed = 0;
        for (ModelSurface.Face face : this.surface.faces()) {
            if (this.eyeMask.bones().contains(face.bone())) {
                for (int v = Math.min(face.v0(), face.v1());
                        v < Math.max(face.v0(), face.v1());
                        v++) {
                    int from = Math.min(face.u0(), face.u1());
                    for (int u = from; u < Math.max(face.u0(), face.u1()); u++) {
                        all++;
                        changed += before[v * 1024 + u] == after[v * 1024 + u] ? 0 : 1;
                    }
                }
            }
        }
        return 2 * changed > all;
    }

    /**
     * How much of one side of the animal differs between two skins, 0 to 1. Only a cube face counts
     * whose four corners lie on that side.
     */
    public double changed(int[] before, int[] after, boolean left) {
        long all = 0;
        long changed = 0;
        for (ModelSurface.Face face : this.surface.faces()) {
            if (!liesOn(face, left)) {
                continue;
            }
            for (int v = Math.min(face.v0(), face.v1()); v < Math.max(face.v0(), face.v1()); v++) {
                int from = Math.min(face.u0(), face.u1());
                for (int u = from; u < Math.max(face.u0(), face.u1()); u++) {
                    int texel = v * 1024 + u;
                    all++;
                    changed += before[texel] == after[texel] ? 0 : 1;
                }
            }
        }
        return (double) changed / all;
    }

    private static boolean liesOn(ModelSurface.Face face, boolean left) {
        float[] corners = face.corners();
        for (int corner = 0; corner < CORNERS; corner++) {
            // The animal looks toward -z, so its left is -x.
            if (left ? corners[3 * corner] >= 0 : corners[3 * corner] <= 0) {
                return false;
            }
        }
        return true;
    }
}
