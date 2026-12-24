package net.dumbcode.projectnublar.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.CarcassRules;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.OkLab;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTint;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.bake.LookPart;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.PatchMask;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * Makes the layers of one skin when it is baked: the painted texels that show, each layer with its
 * recolour, and the white patches of a piebald animal.
 *
 * <p>It knows the key of the skin and what follows from the files of the key, never the animal. So
 * two skins with equal keys are equal, and any thread may call {@link #get}. Immutable.
 *
 * @param key the key of the skin
 * @param rows the layers of the key, in the same order
 * @param texels the painted texels of the files
 * @param surfaces the cube faces of the models
 */
record LookSources(BakeKey key, List<Row> rows, LayerSources texels, Surfaces surfaces)
        implements Supplier<List<LayerCompositor.Source>> {
    /** The name of the layer of the eyes. */
    private static final String EYES = "eyes";

    /** The middle colour of each layer file that gave or took a colour, for as long as it lives. */
    private static final Map<SparseLayer, Integer> middles =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** The texels on the hidden bones, by the model and the names of the bones. */
    private static final Map<ModelSurface, Map<List<String>, Occupancy>> hiddenTexels =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** Copies the rows. */
    LookSources {
        rows = List.copyOf(rows);
    }

    /** Finds the cube faces of a model. Any thread. */
    @FunctionalInterface
    interface Surfaces {
        /** Returns the faces, as {@link ModelSurfaces#of(Identifier, int)}. */
        ModelSurface of(Identifier model, int skinSize);
    }

    /**
     * One layer of a skin.
     *
     * @param layer what the key tells of it
     * @param name the layer name, as the pigment table has it
     * @param isDetail whether it keeps the colour of the artist, such as the eyes
     * @param skin the pigment table entry of the skin set whose file it draws, or null for none
     * @param named the entry of the skin set that a moved detail has its colour from; null for none
     *     and for every other layer
     * @param hides the bones on which no layer under this one shows; empty for most
     */
    record Row(
            BakeLayer layer,
            String name,
            boolean isDetail,
            PigmentTable.@Nullable Skin skin,
            PigmentTable.@Nullable Skin named,
            List<String> hides) {
        /** Returns the same row with another part in the key. */
        Row with(BakeLayer other) {
            return new Row(other, this.name, this.isDetail, this.skin, this.named, this.hides);
        }

        /** Returns whether the white patches of a piebald animal lie on this layer too. */
        boolean takesPatches() {
            return this.skin != null && !this.skin.noPatch().contains(this.name);
        }

        /** Returns whether the paint of this layer spreads on an abundant animal. */
        boolean isAbundant() {
            return this.skin != null && this.skin.abundantLayers().contains(this.name);
        }

        /** Returns whether the row takes the colour of another skin set. */
        boolean isMoved() {
            return this.layer.movesTo() != BakeLayer.NO_MOVE;
        }
    }

    /**
     * Returns the middle colour of a layer file. The first call for a file reads all its texels.
     *
     * @return the colour, opaque ARGB; {@link BakeLayer#NO_MOVE} for a file with no paint
     */
    static int middleOf(SparseLayer painted) {
        return middles.computeIfAbsent(painted, LookSources::newMiddle);
    }

    private static int newMiddle(SparseLayer painted) {
        int[] argb = new int[painted.size()];
        for (int i = 0; i < argb.length; i++) {
            argb[i] = painted.argb(i);
        }
        return OkLab.middleOf(argb);
    }

    /** Lays out the layers. One that cannot be read is out. */
    @Override
    public List<LayerCompositor.Source> get() {
        double ownColour = ownColour();
        PatchMask patch = patch();
        List<LayerCompositor.Source> sources = new ArrayList<>(this.rows.size());
        for (int i = 0; i < this.rows.size(); i++) {
            Row row = this.rows.get(i);
            SparseLayer painted = this.texels.get(row.layer().texture());
            if (painted != null) {
                LayerCompositor.Half main =
                        new LayerCompositor.Half(
                                shown(i, painted),
                                recolour(row, painted, ownColour),
                                row.layer().passes(),
                                row.takesPatches() ? patch : null);
                sources.add(new LayerCompositor.Source(main, null, null));
            }
        }
        return sources;
    }

    // The colours

    private IntBinaryOperator recolour(Row row, SparseLayer painted, double ownColour) {
        BakeLayer layer = row.layer();
        LookPart look = this.key.look();
        List<PigmentCondition> conditions = conditions();
        double strength = LookPart.strengthOf(look.main().strengthStep());
        int step = this.key.carcassStep();
        double chroma = row.isDetail() ? 1 : look.chromaFactor();
        if (look.darkensWhole()) {
            chroma *= CarcassRules.saturation(step);
        }

        IntBinaryOperator recolour;
        if (row.isMoved()) {
            IntBinaryOperator moved =
                    PigmentTint.forMovedDetail(
                            row.skin(),
                            row.named(),
                            row.name(),
                            middleOf(painted),
                            layer.movesTo(),
                            conditions,
                            false,
                            strength);
            recolour = duller(moved, row.name(), chroma);
        } else {
            recolour =
                    PigmentTint.forLayer(
                            conditions.isEmpty() ? null : row.skin(),
                            row.name(),
                            layer.packedColour(),
                            conditions,
                            false,
                            strength,
                            chroma,
                            row.isDetail() ? 0 : ownColour);
        }
        boolean isDarker = look.darkensWhole() || layer.packedColour() == LayerTint.NONE;
        return step > 0 && isDarker ? darker(recolour, CarcassRules.brightness(step)) : recolour;
    }

    private static IntBinaryOperator duller(
            IntBinaryOperator recolour, String layer, double chroma) {
        if (chroma == 1) {
            return recolour;
        }
        IntBinaryOperator dull =
                PigmentTint.forLayer(null, layer, LayerTint.NONE, List.of(), false, 0, chroma, 0);
        return (painted, patch) -> dull.applyAsInt(recolour.applyAsInt(painted, patch), 0);
    }

    private static IntBinaryOperator darker(IntBinaryOperator recolour, float brightness) {
        return (painted, patch) -> ARGB.scaleRGB(recolour.applyAsInt(painted, patch), brightness);
    }

    private List<PigmentCondition> conditions() {
        return this.key.look().main().conditions().stream()
                .map(PigmentCondition.CODEC::byName)
                .filter(Objects::nonNull)
                .toList();
    }

    /** How far the coat of the animal is from its natural colour; read by the pale conditions. */
    private double ownColour() {
        double largest = 0;
        for (Row row : this.rows) {
            if (!row.isDetail() && row.skin() != null) {
                int packed = row.layer().packedColour();
                largest = Math.max(largest, PigmentTint.coatShift(row.skin(), row.name(), packed));
            }
        }
        return PigmentTint.ownColour(largest);
    }

    // The texels

    /** The texels of a layer that show: a grown pattern, without the bones that a row hides. */
    private SparseLayer shown(int place, SparseLayer painted) {
        Row row = this.rows.get(place);
        LookPart.Growth growth = this.key.look().main().growth();
        SparseLayer shown = painted;
        // The baker leaves a layer of another size than the base out.
        if (!isSkin(painted)) {
            return shown;
        }
        if (growth != null && row.isAbundant()) {
            shown = PatchMask.grown(surface(), shown, growth.growth(), growth.seed());
        }
        for (Row above : this.rows.subList(place + 1, this.rows.size())) {
            if (!above.hides().isEmpty() && this.texels.get(above.layer().texture()) != null) {
                shown = shown.without(texelsOn(surface(), above.hides()));
            }
        }
        return shown;
    }

    /** Whether a layer has the size of a square skin: then the faces of the model fit on it. */
    private boolean isSkin(SparseLayer layer) {
        int size = skinSize();
        return size > 0 && layer.width() == size && layer.height() == size;
    }

    /** The width and the height of the skin, which are those of its base; 0 when they differ. */
    private int skinSize() {
        SparseLayer base = this.texels.get(this.rows.getFirst().layer().texture());
        return base != null && base.width() == base.height() ? base.width() : 0;
    }

    private ModelSurface surface() {
        return this.surfaces.of(this.key.model(), skinSize());
    }

    private static Occupancy texelsOn(ModelSurface surface, List<String> bones) {
        return hiddenTexels
                .computeIfAbsent(surface, _ -> new ConcurrentHashMap<>())
                .computeIfAbsent(bones, names -> Occupancy.ofBones(surface, Set.copyOf(names)));
    }

    private @Nullable PatchMask patch() {
        LookPart.Patch patch = this.key.look().main().patch();
        int size = skinSize();
        if (patch == null || size == 0) {
            return null;
        }
        return PatchMask.of(
                surface(),
                eyes(size),
                patch.kind(),
                patch.seed(),
                patch.seeds(),
                patch.coverage(),
                0);
    }

    /** The painted texels of the eyes of the drawn model; none when they do not fit the skin. */
    private Occupancy eyes(int size) {
        int[] argb = new int[size * size];
        for (Row row : this.rows) {
            SparseLayer eyes =
                    row.name().equals(EYES) ? this.texels.get(row.layer().texture()) : null;
            if (eyes != null && isSkin(eyes)) {
                for (int i = 0; i < eyes.size(); i++) {
                    argb[eyes.index(i)] = eyes.argb(i);
                }
            }
        }
        return Occupancy.of(argb, size, size);
    }
}
