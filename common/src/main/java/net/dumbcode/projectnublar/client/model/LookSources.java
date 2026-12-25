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
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.CarcassRules;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.OkLab;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTint;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.bake.LookPart;
import net.dumbcode.projectnublar.client.renderer.mask.EyeshineMask;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.PatchKind;
import net.dumbcode.projectnublar.client.renderer.mask.PatchMask;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * Makes the layers of one skin when it is baked: the painted texels that show, each layer with its
 * recolour, and the white patches of a piebald animal or of vitiligo. A chimera has two halves,
 * each with its own colours, conditions and patches, and one eye of another colour.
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

    /**
     * The start of the names of the frill layers. No colour of a player lies on them, but they are
     * skin and no eye, mouth or claw, so a paler male has a paler frill too.
     */
    private static final String FRILL = "frills";

    /** Turns a split from nose to tail round, so that the halves change places. */
    private static final double HALF_TURN_DEGREES = 180;

    private static final int OPAQUE = 0xFF << 24;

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
     * @param hides the bones on which no other layer shows, whatever its place; empty for most
     * @param second its colour on the second half of a chimera; for any other animal that of the
     *     whole body
     */
    record Row(
            BakeLayer layer,
            String name,
            boolean isDetail,
            PigmentTable.@Nullable Skin skin,
            PigmentTable.@Nullable Skin named,
            List<String> hides,
            LookPart.SecondLayer second) {
        /** Returns the same row with another part in the key. */
        Row with(BakeLayer other) {
            return new Row(
                    other,
                    this.name,
                    this.isDetail,
                    this.skin,
                    this.named,
                    this.hides,
                    this.second);
        }

        /** Returns whether white patches lie on this layer too, of piebald or of vitiligo. */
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

    /**
     * Returns the texels of a detail layer in the colour that the layer has in another skin set, as
     * the skin of an animal with no condition lays them. Its shape and its shading stay.
     *
     * @param painted the layer file that draws
     * @param layer the layer name
     * @param movesTo the middle colour of the layer in the other set
     * @param skin the pigment table entry of the set whose file draws, or null for none
     * @param named the entry of the other set, or null for none
     */
    static SparseLayer moved(
            SparseLayer painted,
            String layer,
            int movesTo,
            PigmentTable.@Nullable Skin skin,
            PigmentTable.@Nullable Skin named) {
        IntBinaryOperator recolour =
                PigmentTint.forMovedDetail(
                        skin, named, layer, middleOf(painted), movesTo, List.of(), false, 0);
        int[] argb = new int[painted.width() * painted.height()];
        for (int i = 0; i < painted.size(); i++) {
            argb[painted.index(i)] = recolour.applyAsInt(painted.argb(i), 0);
        }
        return SparseLayer.of(argb, painted.width(), painted.height());
    }

    /**
     * One half of the body, or the whole one of an animal that is no chimera.
     *
     * @param look its pigment look
     * @param isSecond whether it is the second half
     * @param conditions the conditions that it shows, in gene order
     * @param ownColour how far its coat is from its natural colour
     * @param patch its white patches, or null for none
     */
    private record Side(
            LookPart.HalfPart look,
            boolean isSecond,
            List<PigmentCondition> conditions,
            double ownColour,
            @Nullable PatchMask patch) {
        /** Whether the half has vitiligo: only its patches still spread. */
        private boolean hasVitiligo() {
            LookPart.Patch spread = this.look.patch();
            return spread != null && spread.step() != LookPart.Patch.FULL;
        }

        /** The colour of a layer on this half. */
        private int packedColourOf(Row row) {
            return this.isSecond ? row.second().packedColour() : row.layer().packedColour();
        }

        private int passesOf(Row row) {
            return this.isSecond ? row.second().passes() : row.layer().passes();
        }
    }

    /** Lays out the layers. One that cannot be read is out. */
    @Override
    public List<LayerCompositor.Source> get() {
        LookPart.SecondPart second = this.key.look().second();
        LookPart.HalfPart look = this.key.look().main();
        Side main = side(look, false, patch(look.patch()));
        return second == null ? wholeBody(main) : twoHalves(main, second);
    }

    private List<LayerCompositor.Source> wholeBody(Side body) {
        List<LayerCompositor.Source> sources = new ArrayList<>(this.rows.size());
        for (Row row : this.rows) {
            SparseLayer painted = this.texels.get(row.layer().texture());
            if (painted != null) {
                sources.add(new LayerCompositor.Source(half(row, painted, body), null, null));
            }
        }
        return sources;
    }

    /** The layers of a chimera: each one twice, and its second eye after its eyes. */
    private List<LayerCompositor.Source> twoHalves(Side main, LookPart.SecondPart second) {
        // A vitiligo spreads over both halves, so they have one mask.
        LookPart.Patch patch = second.look().patch();
        boolean isShared = Objects.equals(patch, main.look().patch());
        Side other = side(second.look(), true, isShared ? main.patch() : patch(patch));
        Occupancy secondEye = eyeTexels(second.leftEye());
        PatchMask split = split(second, secondEye);
        List<LayerCompositor.Source> sources = new ArrayList<>(this.rows.size() + 1);
        for (Row row : this.rows) {
            SparseLayer painted = this.texels.get(row.layer().texture());
            if (painted == null) {
                continue;
            }
            if (row.name().equals(EYES) && secondEye != null && isSkin(painted)) {
                // The split does not part the eyes: across the body both lie on one half.
                sources.add(
                        new LayerCompositor.Source(
                                without(secondEye, half(row, painted, main)), null, null));
                sources.add(
                        new LayerCompositor.Source(
                                secondEye(row, painted, secondEye, other), null, null));
            } else {
                LayerCompositor.Half onOther = split == null ? null : half(row, painted, other);
                sources.add(new LayerCompositor.Source(half(row, painted, main), onOther, split));
            }
        }
        return sources;
    }

    private Side side(LookPart.HalfPart look, boolean isSecond, @Nullable PatchMask patch) {
        List<PigmentCondition> conditions =
                look.conditions().stream()
                        .map(PigmentCondition.CODEC::byName)
                        .filter(Objects::nonNull)
                        .toList();
        return new Side(look, isSecond, conditions, ownColour(isSecond), patch);
    }

    /** One layer on one half of the body, before the split leaves a part of it out. */
    private LayerCompositor.Half half(Row row, SparseLayer painted, Side side) {
        return new LayerCompositor.Half(
                shown(row, painted, side.look().growth()),
                recolour(row, painted, side),
                side.passesOf(row),
                row.takesPatches() ? side.patch() : null);
    }

    private static LayerCompositor.Half without(Occupancy left, LayerCompositor.Half half) {
        return new LayerCompositor.Half(
                half.texels().without(left), half.recolour(), half.passes(), half.patch());
    }

    // The colours

    private IntBinaryOperator recolour(Row row, SparseLayer painted, Side side) {
        double strength = LookPart.strengthOf(side.look().strengthStep());
        if (row.isMoved()) {
            IntBinaryOperator moved =
                    PigmentTint.forMovedDetail(
                            row.skin(),
                            row.named(),
                            row.name(),
                            middleOf(painted),
                            row.layer().movesTo(),
                            side.conditions(),
                            side.hasVitiligo(),
                            strength);
            return decayed(duller(moved, row.name(), chroma(row)), LayerTint.NONE);
        }
        boolean isRare = !side.conditions().isEmpty() || side.hasVitiligo();
        int packedColour = side.packedColourOf(row);
        IntBinaryOperator recolour =
                PigmentTint.forLayer(
                        isRare ? row.skin() : null,
                        row.name(),
                        packedColour,
                        side.conditions(),
                        side.hasVitiligo(),
                        strength,
                        chroma(row),
                        row.isDetail() ? 0 : side.ownColour());
        return decayed(recolour, packedColour);
    }

    /** The factor of the colour strength of a layer, with what the decay of a carcass takes. */
    private double chroma(Row row) {
        LookPart look = this.key.look();
        double chroma = isPaintedSkin(row.isDetail(), row.name()) ? look.chromaFactor() : 1;
        return look.darkensWhole()
                ? chroma * CarcassRules.saturation(this.key.carcassStep())
                : chroma;
    }

    /**
     * Returns whether a layer fades with the colours of a paler sex: every colour layer, and of the
     * detail layers only those of the frill.
     */
    static boolean isPaintedSkin(boolean isDetail, String layer) {
        return !isDetail || layer.startsWith(FRILL);
    }

    /** The recolour with the darkness of a carcass, on a layer that its genome does not darken. */
    private IntBinaryOperator decayed(IntBinaryOperator recolour, int packedColour) {
        int step = this.key.carcassStep();
        boolean isDarker = this.key.look().darkensWhole() || packedColour == LayerTint.NONE;
        return step > 0 && isDarker ? darker(recolour, CarcassRules.brightness(step)) : recolour;
    }

    /**
     * The eye of the second half of a chimera: its iris has the eye colour of that half and keeps
     * the shading of the artist, and the pupil and the highlight stay. The conditions of the half
     * act on all of it.
     */
    private LayerCompositor.Half secondEye(
            Row row, SparseLayer painted, Occupancy texels, Side side) {
        LookPart.SecondPart second = Objects.requireNonNull(this.key.look().second(), "second");
        SparseLayer eye = only(painted, texels);
        IntBinaryOperator iris =
                PigmentTint.forMovedDetail(
                        row.skin(),
                        null,
                        row.name(),
                        middleOfIris(eye),
                        OPAQUE | second.eyeColour(),
                        side.conditions(),
                        side.hasVitiligo(),
                        LookPart.strengthOf(side.look().strengthStep()));
        IntBinaryOperator ofIris = decayed(duller(iris, row.name(), chroma(row)), LayerTint.NONE);
        IntBinaryOperator ofRest = recolour(row, painted, side);
        return new LayerCompositor.Half(
                eye,
                (argb, patch) ->
                        (EyeshineMask.isIris(argb) ? ofIris : ofRest).applyAsInt(argb, patch),
                side.passesOf(row),
                null);
    }

    private static int middleOfIris(SparseLayer eye) {
        int[] iris = new int[eye.size()];
        for (int i = 0; i < iris.length; i++) {
            iris[i] = EyeshineMask.isIris(eye.argb(i)) ? eye.argb(i) : 0;
        }
        return OkLab.middleOf(iris);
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

    /** How far the coat of a half is from its natural colour; read by the pale conditions. */
    private double ownColour(boolean isSecond) {
        double largest = 0;
        for (Row row : this.rows) {
            if (!row.isDetail() && row.skin() != null) {
                int packed = isSecond ? row.second().packedColour() : row.layer().packedColour();
                largest = Math.max(largest, PigmentTint.coatShift(row.skin(), row.name(), packed));
            }
        }
        return PigmentTint.ownColour(largest);
    }

    // The texels

    /**
     * The texels of a layer that show: a grown pattern, without the bones that another row hides.
     * The player can move a crest of another skin set down, so it hides the crest of the body in
     * the layers over it too.
     */
    private SparseLayer shown(Row row, SparseLayer painted, LookPart.@Nullable Growth growth) {
        // The baker leaves a layer of another size than the base out.
        if (!isSkin(painted)) {
            return painted;
        }
        SparseLayer shown = painted;
        if (growth != null && row.isAbundant()) {
            Occupancy look = texelsOf(skinSize(), _ -> true);
            shown = PatchMask.grown(surface(), shown, look, growth.growth(), growth.seed());
        }
        for (Row other : this.rows) {
            if (other != row && !other.hides().isEmpty() && laid(other) != null) {
                shown = shown.without(texelsOn(surface(), other.hides()));
            }
        }
        return shown;
    }

    /** The texels of a row; null when the baker leaves it out: no file, or one of another size. */
    private @Nullable SparseLayer laid(Row row) {
        SparseLayer painted = this.texels.get(row.layer().texture());
        return painted != null && isSkin(painted) ? painted : null;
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

    /** The white patches of a half; of a vitiligo the part that has spread. */
    private @Nullable PatchMask patch(LookPart.@Nullable Patch patch) {
        int size = skinSize();
        if (patch == null || size == 0) {
            return null;
        }
        PatchMask whole =
                PatchMask.of(
                        surface(),
                        eyes(size),
                        patch.kind(),
                        patch.seed(),
                        patch.seeds(),
                        patch.coverage(),
                        0);
        return patch.step() == LookPart.Patch.FULL
                ? whole
                : whole.atStep(patch.step(), PigmentLook.VITILIGO_STEPS);
    }

    // The two halves of a chimera

    /**
     * Where the second half shows. From nose to tail it is the side of its own eye: the seed alone
     * would put it on either side.
     */
    private @Nullable PatchMask split(LookPart.SecondPart second, @Nullable Occupancy secondEye) {
        int size = skinSize();
        if (size == 0) {
            return null;
        }
        LookPart.Split split = second.split();
        PatchMask halves = halves(split.kind(), split.seed(), split.angleDegrees(), size);
        boolean isTurned =
                split.kind() == PatchKind.SPLIT_LENGTH
                        && secondEye != null
                        && !liesOn(halves, secondEye);
        return isTurned
                ? halves(PatchKind.SPLIT_SLANTED, split.seed(), HALF_TURN_DEGREES, size)
                : halves;
    }

    private PatchMask halves(PatchKind kind, long seed, double angleDegrees, int size) {
        return PatchMask.of(surface(), eyes(size), kind, seed, 0, 0, angleDegrees);
    }

    /** Whether more than half of some texels lie on the second half. */
    private static boolean liesOn(PatchMask halves, Occupancy texels) {
        int on = 0;
        for (int texel = 0; texel < texels.width() * texels.height(); texel++) {
            if (texels.contains(texel)) {
                on += halves.strengthAt(texel) > 0 ? 1 : -1;
            }
        }
        return on > 0;
    }

    /** The texels of one eye on the drawn model, or null when no eyes layer fits the skin. */
    private @Nullable Occupancy eyeTexels(boolean left) {
        for (Row row : this.rows) {
            SparseLayer eyes = row.name().equals(EYES) ? laid(row) : null;
            if (eyes != null) {
                // Only the places of the mask count here, not its shine.
                return EyeshineMask.eyeshine(eyes, surface(), 0, 0).eyeTexels(left);
            }
        }
        return null;
    }

    private static SparseLayer only(SparseLayer painted, Occupancy texels) {
        int[] argb = new int[painted.width() * painted.height()];
        for (int i = 0; i < painted.size(); i++) {
            int texel = painted.index(i);
            argb[texel] = texels.contains(texel) ? painted.argb(i) : 0;
        }
        return SparseLayer.of(argb, painted.width(), painted.height());
    }

    /** The painted texels of the eyes of the drawn model; none when they do not fit the skin. */
    private Occupancy eyes(int size) {
        return texelsOf(size, row -> row.name().equals(EYES));
    }

    /** The painted texels of the rows that pass the test and that the baker lays. */
    private Occupancy texelsOf(int size, Predicate<Row> which) {
        int[] argb = new int[size * size];
        for (Row row : this.rows) {
            SparseLayer painted = which.test(row) ? laid(row) : null;
            if (painted != null) {
                for (int i = 0; i < painted.size(); i++) {
                    argb[painted.index(i)] = painted.argb(i);
                }
            }
        }
        return Occupancy.of(argb, size, size);
    }
}
