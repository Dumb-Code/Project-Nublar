package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.client.renderer.JawBoxes.BoxEnd;
import net.dumbcode.projectnublar.client.renderer.JawBoxes.Lip;
import net.dumbcode.projectnublar.client.renderer.JawBoxes.Mouth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The skin of one cheek: a sheet that code stretches from the upper lip to the lower one, in place
 * of the flat panel of the model. It opens and closes with the mouth, so it never stands out of a
 * closed mouth and never leaves a gap in an open one.
 *
 * <p>Every animal gets it by the names of its bones, somewhere below a bone with {@code jaw} in its
 * name: {@code cheekLeft} and {@code cheekRight}, a flat panel each, or {@code cheek1}, {@code
 * cheek2} and so on, boxes as wide as the mouth, one before the other. They give the paint, and are
 * not drawn. {@link CheekPoints} says where the skin hangs.
 *
 * <p>This class holds the edges of the skin at rest, each in the space of the bone that carries it.
 * {@link CheekPose} makes the sheet of one animal from them. Immutable: one object serves every
 * animal that draws the model, on any thread.
 */
final class CheekSkin {
    private static final Pattern PANEL = Pattern.compile("cheek(Left|Right)");
    private static final Pattern BOX = Pattern.compile("cheek\\d+");
    private static final String JAW = "jaw";
    private static final String HEAD = "head";

    /** Bones of a head that are no lip: a skin that hung from them would hang from a tooth. */
    private static final List<String> NO_LIP =
            List.of("teeth", "cheek", "throat", "tongue", "horn", "frill", "crest", "quill");

    /** The places along the mouth at which the lips are looked for, in units of the model file. */
    private static final float STEP = 0.04F;

    /** So many places before the joint have no lip in a head that has no mouth. */
    private static final int MOST_BEHIND = 100;

    /** The parts into which the way along the mouth is cut, before those on one line go. */
    private static final int PARTS = 20;

    /** The bulge of a cheek grows near the joint, so the sheet has a corner there. */
    private static final int BULGE_PART = 5;

    /** Where a lip moves so far at once, to the side or up, the edge of the skin has a corner. */
    private static final float STEP_IN_JAW = 0.1F;

    /** The slanted end of a box changes the height of the lip at so few places, or fewer. */
    private static final int THIN = 3;

    /** A corner that lies so near the line between its neighbours is left out. */
    private static final float ON_LINE = 0.05F;

    /** An edge that is less far inside is flush with the jaw, and stands out by {@link #LIFT}. */
    private static final float FLUSH = 0.02F;

    /** So far a flush skin stands out of the jaw, or the two would flicker through each other. */
    private static final float LIFT = 0.012F;

    /** An edge stays so far inside the narrower part of a jaw, where it looks for the lip. */
    private static final float CLEAR_OF_SIDE = 0.06F;

    /** The paint keeps this far from the edge of its tile, in units of the texture. */
    private static final float TILE_MARGIN = 0.06F;

    private final List<Integer> cheeks;
    private final int skull;
    private final int jaw;

    /** The corners of the edge on the upper lip in the space of the skull bone. */
    private final Vector3f[] top;

    /** The corners of the edge on the lower lip, in the space of the jaw bone. */
    private final Vector3f[] bottom;

    /** For each corner how far along the skin it is: 0 at the joint, 1 at the open edge. */
    private final float[] parts;

    private final Vector3f up;
    private final Vector3f outward;
    private final CheekPoints.Point middle;

    /** For each corner how much of the height of the skin the two lips cover. */
    private final float[] covered;

    private final List<Paint> paints;

    private CheekSkin(Builder made) {
        this.cheeks = made.cheeks.stream().map(cheek -> made.places.get(cheek.bone())).toList();
        this.skull = made.places.get(made.skull);
        this.jaw = made.places.get(made.jaw);
        this.top = Builder.edge(made.tops, new Matrix4f());
        this.bottom = Builder.edge(made.bottoms, made.mouth.toSkull(made.jaw).invertAffine());
        this.parts = toFloats(made.parts);
        this.up = made.mouth.up();
        this.outward = made.mouth.outward();
        this.middle = made.points.middle();
        this.covered = toFloats(made.covered);
        this.paints = made.paints();
    }

    private static float[] toFloats(List<Float> numbers) {
        float[] floats = new float[numbers.size()];
        for (int i = 0; i < floats.length; i++) {
            floats[i] = numbers.get(i);
        }
        return floats;
    }

    /**
     * Makes the cheek skins of a model.
     *
     * @param model the model
     * @param places the place of each bone in the list of the drawn bones, by reference
     * @return the skins; none for a model with no cheek bones
     */
    static List<CheekSkin> of(BakedGeoModel model, Map<GeoBone, Integer> places) {
        CheekPoints points = CheekPoints.of(nameOf(model));
        List<Builder> builders = new ArrayList<>();
        for (CuboidGeoBone panel : named(model, PANEL)) {
            builders.add(Builder.of(model, List.of(panel), middleX(panel) < 0 ? -1 : 1, places));
        }
        List<CuboidGeoBone> boxes = named(model, BOX);
        if (builders.isEmpty() && !boxes.isEmpty()) {
            builders.add(Builder.of(model, boxes, -1, places));
            builders.add(Builder.of(model, boxes, 1, places));
        }
        List<CheekSkin> skins = new ArrayList<>();
        for (Builder builder : builders) {
            if (builder != null && builder.hang(points)) {
                skins.add(new CheekSkin(builder));
            }
        }
        return List.copyOf(skins);
    }

    /** The bones with boxes whose whole name matches, in the order of their names. */
    private static List<CuboidGeoBone> named(BakedGeoModel model, Pattern name) {
        List<CuboidGeoBone> found = new ArrayList<>();
        for (GeoBone bone : model.boneLookup().get().values()) {
            if (name.matcher(bone.name()).matches()
                    && bone instanceof CuboidGeoBone cuboid
                    && cuboid.cubes.length > 0) {
                found.add(cuboid);
            }
        }
        found.sort(Comparator.comparing(GeoBone::name));
        return found;
    }

    /** A number with the sign of the side on which a panel is. */
    private static float middleX(CuboidGeoBone panel) {
        float sum = 0;
        for (GeoQuad quad : panel.cubes[0].quads()) {
            if (quad != null) {
                for (GeoVertex vertex : quad.vertices()) {
                    sum += vertex.posX();
                }
            }
        }
        return sum;
    }

    /** The name of the model file, with no folders and no ending. */
    private static String nameOf(BakedGeoModel model) {
        String path = model.properties().resourcePath().getPath();
        String file = path.substring(path.lastIndexOf('/') + 1);
        int end = file.indexOf('.');
        return end < 0 ? file : file.substring(0, end);
    }

    /** Whether a bone is a part of a jaw, by its name. */
    static boolean isJaw(GeoBone bone) {
        return Builder.hasName(bone, JAW);
    }

    /** Returns the places of the cheek bones, whose own boxes the skin replaces; unmodifiable. */
    List<Integer> cheeks() {
        return this.cheeks;
    }

    /** Returns the place of the first cheek bone. While it is hidden, so is the skin. */
    int cheek() {
        return this.cheeks.getFirst();
    }

    /** Returns the place of the bone that carries the upper edge. */
    int skull() {
        return this.skull;
    }

    /** Returns the place of the bone that carries the lower edge. */
    int jaw() {
        return this.jaw;
    }

    /** Returns how many corners each edge has. */
    int corners() {
        return this.parts.length;
    }

    /** Returns how far along the skin a corner is, 0 to 1. */
    float partOf(int corner) {
        return this.parts[corner];
    }

    /** Sets a vector to a corner of the upper edge, in the space of the skull bone. */
    Vector3f top(int corner, Vector3f to) {
        return to.set(this.top[corner]);
    }

    /** Sets a vector to a corner of the lower edge, in the space of the jaw bone. */
    Vector3f bottom(int corner, Vector3f to) {
        return to.set(this.bottom[corner]);
    }

    /** Returns the direction from the lower lip to the upper one, in the skull; not to change. */
    Vector3f up() {
        return this.up;
    }

    /** Returns the direction out of the mouth to this cheek, in the skull; not to be changed. */
    Vector3f outward() {
        return this.outward;
    }

    /** Returns where the middle of the open edge is. */
    CheekPoints.Point middle() {
        return this.middle;
    }

    /**
     * Returns how much of the height of the skin the lips cover at a corner, in units of the model
     * file. A skin that is not higher there shows nothing.
     */
    float coveredAt(int corner) {
        return this.covered[corner];
    }

    /** Returns the paints from the joint to the open edge; unmodifiable. */
    List<Paint> paints() {
        return this.paints;
    }

    /** Whether a corner and the next one are in the same place, with a new paint after it. */
    boolean isSeam(int corner) {
        return this.parts[corner] == this.parts[corner + 1];
    }

    /**
     * The paint of one piece of the skin.
     *
     * @param first its first corner, on the side of the joint
     * @param last its last corner
     * @param outer what a player sees from outside
     * @param inner what a player sees through the open mouth
     * @param length how long it is along the mouth, in units of the model file
     * @param height how high it is, in units of the model file
     */
    record Paint(int first, int last, Tile outer, Tile inner, float length, float height) {}

    /** A cheek bone, where it ends, and its paint. */
    private record Cheek(CuboidGeoBone bone, BoxEnd end, Tile outer, Tile inner) {
        private Paint paint(int first, int last) {
            var size = this.bone.cubes[0].size();
            return new Paint(first, last, this.outer, this.inner, (float) size.z, (float) size.y);
        }
    }

    /**
     * The place of the paint of one side in the texture.
     *
     * @param frontU the u of its front end
     * @param backU the u at the joint of the jaw
     * @param topV the v of its upper end
     * @param bottomV the v at the lower lip
     */
    record Tile(float frontU, float backU, float topV, float bottomV) {
        private static @Nullable Tile of(CuboidGeoBone cheek, int side, float texels) {
            for (GeoQuad quad : cheek.cubes[0].quads()) {
                if (quad != null && quad.normalX() * side > 0.5F) {
                    GeoVertex frontTop = quad.vertices()[0];
                    GeoVertex backBottom = frontTop;
                    for (GeoVertex vertex : quad.vertices()) {
                        if (vertex.posZ() <= frontTop.posZ() && vertex.posY() >= frontTop.posY()) {
                            frontTop = vertex;
                        }
                        if (vertex.posZ() >= backBottom.posZ()
                                && vertex.posY() <= backBottom.posY()) {
                            backBottom = vertex;
                        }
                    }
                    float marginU =
                            Math.signum(backBottom.texU() - frontTop.texU()) * TILE_MARGIN / texels;
                    float marginV =
                            Math.signum(backBottom.texV() - frontTop.texV()) * TILE_MARGIN / texels;
                    return new Tile(
                            frontTop.texU() + marginU,
                            backBottom.texU() - marginU,
                            frontTop.texV() + marginV,
                            backBottom.texV() - marginV);
                }
            }
            return null;
        }
    }

    /** Finds the edges of a skin in the rest pose of the model. */
    private static final class Builder {
        private final Map<GeoBone, Integer> places;
        private final List<Cheek> cheeks;
        private final boolean isOfBoxes;
        private final GeoBone skull;
        private final GeoBone jaw;
        private final Mouth mouth;
        private final JawBoxes skullBoxes;
        private final JawBoxes jawBoxes;

        private final List<Lip> upperLips = new ArrayList<>();
        private final List<Lip> lowerLips = new ArrayList<>();
        private CheekPoints points;

        /** The first of the places along the mouth that has both lips. */
        private int firstStep;

        private List<Float> parts = new ArrayList<>();
        private List<Vector3f> tops = new ArrayList<>();
        private List<Vector3f> bottoms = new ArrayList<>();
        private List<Float> covered = new ArrayList<>();

        /** For each corner the cheek with its paint. Two corners in one place part two paints. */
        private List<Cheek> paints = new ArrayList<>();

        private Builder(
                Map<GeoBone, Integer> places, List<Cheek> cheeks, GeoBone jaw, Mouth mouth) {
            this.places = places;
            this.cheeks = cheeks;
            this.jaw = jaw;
            this.skull = jaw.parent();
            this.mouth = mouth;
            this.isOfBoxes = BOX.matcher(cheeks.getFirst().bone().name()).matches();
            this.skullBoxes =
                    new JawBoxes(this.mouth, 1, headOf(this.skull), Builder::canBeLip, jaw);
            this.jawBoxes = new JawBoxes(this.mouth, -1, jaw, Builder::canBeLip, null);
        }

        /**
         * Returns a builder, or null when the bones of the model cannot carry a skin.
         *
         * @param cheeks the bones that the skin replaces
         * @param side 1 or -1: the side of the head
         */
        private static @Nullable Builder of(
                BakedGeoModel model,
                List<CuboidGeoBone> cheeks,
                int side,
                Map<GeoBone, Integer> places) {
            GeoBone jaw = null;
            for (GeoBone bone = cheeks.getFirst().parent(); bone != null; bone = bone.parent()) {
                if (isJaw(bone)) {
                    jaw = bone;
                }
            }
            if (jaw == null || jaw.parent() == null) {
                return null;
            }
            float texels = model.properties().textureWidth();
            var mouth = new Mouth(jaw.parent(), jaw, side);
            List<Cheek> found = new ArrayList<>();
            for (CuboidGeoBone bone : cheeks) {
                Tile outer = Tile.of(bone, side, texels);
                Tile inner = Tile.of(bone, -side, texels);
                if (outer == null || inner == null) {
                    return null;
                }
                found.add(new Cheek(bone, mouth.endOf(bone), outer, inner));
            }
            found.sort(Comparator.comparing(cheek -> cheek.end().bottom()));
            return new Builder(places, found, jaw, mouth);
        }

        private static GeoBone headOf(GeoBone skull) {
            GeoBone head = skull;
            while (head.parent() != null && hasName(head.parent(), HEAD)) {
                head = head.parent();
            }
            return head;
        }

        private static boolean hasName(GeoBone bone, String part) {
            return bone.name().toLowerCase(Locale.ROOT).contains(part);
        }

        private static boolean canBeLip(String bone) {
            String name = bone.toLowerCase(Locale.ROOT);
            return NO_LIP.stream().noneMatch(name::contains);
        }

        /**
         * Hangs the skin from the lips.
         *
         * @param set the points of the model, or null for those that fit its size
         * @return whether the mouth has lips
         */
        private boolean hang(@Nullable CheekPoints set) {
            Lip upper = null;
            Lip lower = null;
            // The joint can lie behind the boxes of the jaw.
            while ((upper == null || lower == null) && this.firstStep < MOST_BEHIND) {
                this.firstStep++;
                upper = this.skullBoxes.lipAt(this.firstStep * STEP, null);
                lower = this.jawBoxes.lipAt(this.firstStep * STEP, null);
            }
            if (upper == null || lower == null) {
                return false;
            }
            if (set == null && this.isOfBoxes) {
                BoxEnd front = this.cheeks.getLast().end();
                findLips(upper, lower, Math.max(front.top(), front.bottom()));
                this.points = pointsOfBoxes();
            } else {
                this.points =
                        set != null
                                ? set
                                : CheekPoints.forSize(
                                        Math.min(upper.side(), lower.side()),
                                        this.skullBoxes.length());
                findLips(
                        upper,
                        lower,
                        Math.max(this.points.top().forward(), this.points.bottom().forward()));
            }
            var parts = new TreeSet<Float>();
            for (int i = 0; i <= PARTS; i++) {
                parts.add((float) i / PARTS);
            }
            addSteps(parts, this.upperLips, this.points.top().forward());
            addSteps(parts, this.lowerLips, this.points.bottom().forward());
            float from = 0;
            for (int i = 0; i < this.cheeks.size() && from < 1; i++) {
                boolean isLast = i == this.cheeks.size() - 1;
                float to =
                        isLast
                                ? 1
                                : this.cheeks.get(i).end().bottom()
                                        / this.points.bottom().forward();
                if (to > from) {
                    to = Math.min(1, to);
                    parts.add(to);
                    addCorners(parts.subSet(from, true, to, true), this.cheeks.get(i));
                    from = to;
                }
            }
            leaveOutStraightCorners();
            return true;
        }

        /** Adds the corners of the piece of the skin that has the paint of one cheek. */
        private void addCorners(Set<Float> parts, Cheek cheek) {
            for (float part : parts) {
                Corner top = cornerOn(this.skullBoxes, this.upperLips, this.points.top(), part);
                Corner bottom = cornerOn(this.jawBoxes, this.lowerLips, this.points.bottom(), part);
                this.parts.add(part);
                this.tops.add(top.place());
                this.bottoms.add(bottom.place());
                this.covered.add(top.depth() + bottom.depth());
                this.paints.add(cheek);
            }
        }

        /** Finds the lips from the first step to the front end of the skin. */
        private void findLips(Lip upper, Lip lower, float end) {
            this.upperLips.add(upper);
            this.lowerLips.add(lower);
            for (int i = this.firstStep + 1; (i - 1 - THIN) * STEP < end; i++) {
                this.upperLips.add(this.skullBoxes.lipAt(i * STEP, this.upperLips.getLast()));
                this.lowerLips.add(this.jawBoxes.lipAt(i * STEP, this.lowerLips.getLast()));
            }
            leaveOutThinSteps(this.upperLips);
            leaveOutThinSteps(this.lowerLips);
        }

        /** Gives each place the middle height of its neighbours: a slanted end is no step. */
        private static void leaveOutThinSteps(List<Lip> lips) {
            List<Lip> found = List.copyOf(lips);
            for (int i = 0; i < found.size(); i++) {
                int around = Math.min(THIN, Math.min(i, found.size() - 1 - i));
                float middle =
                        found.subList(i - around, i + around + 1).stream()
                                .map(Lip::away)
                                .sorted()
                                .toList()
                                .get(around);
                lips.set(i, new Lip(found.get(i).side(), middle));
            }
        }

        /** The points of cheeks that the artist built as boxes: the front of the foremost box. */
        private CheekPoints pointsOfBoxes() {
            BoxEnd first = this.cheeks.getFirst().end();
            BoxEnd last = this.cheeks.getLast().end();
            float joint =
                    Math.min(this.upperLips.getFirst().side(), this.lowerLips.getFirst().side());
            return CheekPoints.ofBoxes(
                    joint - first.side(),
                    new CheekPoints.Point(
                            lipAt(this.upperLips, last.top()).side() - last.side(), last.top()),
                    new CheekPoints.Point(
                            lipAt(this.lowerLips, last.bottom()).side() - last.side(),
                            last.bottom()));
        }

        private void addSteps(TreeSet<Float> parts, List<Lip> lips, float end) {
            for (int i = 1; i < lips.size(); i++) {
                Lip lip = lips.get(i);
                Lip before = lips.get(i - 1);
                if (Math.abs(lip.side() - before.side()) > STEP_IN_JAW
                        || Math.abs(lip.away() - before.away()) > STEP_IN_JAW) {
                    for (int place = i - 1; place <= i; place++) {
                        float part = (this.firstStep + place) * STEP / end;
                        if (part < 1) {
                            parts.add(part);
                        }
                    }
                }
            }
        }

        private Lip lipAt(List<Lip> lips, float forward) {
            int place = Math.round(forward / STEP) - this.firstStep;
            return lips.get(Math.clamp(place, 0, lips.size() - 1));
        }

        /**
         * A corner of an edge: on the straight line from the joint to the end on the lip, and along
         * the side of the jaw where that line would leave the jaw.
         */
        private Corner cornerOn(JawBoxes boxes, List<Lip> lips, CheekPoints.Point end, float part) {
            float forward = Math.max(this.firstStep * STEP, part * end.forward());
            Lip lip = lipAt(lips, forward);
            float in = this.points.jointIn() + (end.in() - this.points.jointIn()) * part;
            float first = lips.getFirst().side() - this.points.jointIn();
            float last = lipAt(lips, end.forward()).side() - end.in();
            float side =
                    Math.min(first + (last - first) * part, lip.side() - in)
                            + (in < FLUSH ? LIFT : 0);
            float sideInLip = Math.min(side, lip.side() - CLEAR_OF_SIDE);
            float away = boxes.edgeAt(sideInLip, forward, lip, this.points.lips());
            // Where the lip ends at once, as at the front of a wide box, the edge goes up to the
            // higher part while the lower one still hides it. If not, a hole stays between them.
            float higher =
                    Math.max(lipAt(lips, forward - STEP).away(), lipAt(lips, forward + STEP).away())
                            - lip.away();
            if (higher > STEP_IN_JAW) {
                away += higher;
            }
            float up = boxes == this.skullBoxes ? away : -away;
            return new Corner(
                    this.mouth.place(new Vector3f(), side, forward, up),
                    boxes.depthOf(sideInLip, forward, away));
        }

        /**
         * A corner of an edge.
         *
         * @param place its place in the space of the skull bone
         * @param depth how deep it lies in the lip
         */
        private record Corner(Vector3f place, float depth) {}

        private List<Paint> paints() {
            List<Paint> pieces = new ArrayList<>();
            int first = 0;
            for (int i = 0; i < this.paints.size(); i++) {
                if (i == this.paints.size() - 1 || this.paints.get(i) != this.paints.get(i + 1)) {
                    pieces.add(this.paints.get(i).paint(first, i));
                    first = i + 1;
                }
            }
            return List.copyOf(pieces);
        }

        private void leaveOutStraightCorners() {
            var keeps = new TreeSet<Integer>();
            int from = 0;
            for (int i = 1; i < this.parts.size(); i++) {
                boolean isBulge = this.parts.get(i) == (float) BULGE_PART / PARTS;
                boolean isEnd = i == this.parts.size() - 1;
                if (isBulge
                        || isEnd
                        || this.paints.get(i) != this.paints.get(i - 1)
                        || this.paints.get(i) != this.paints.get(i + 1)) {
                    keep(from, i, keeps);
                    from = i;
                }
            }
            this.parts = keeps.stream().map(this.parts::get).toList();
            this.tops = keeps.stream().map(this.tops::get).toList();
            this.bottoms = keeps.stream().map(this.bottoms::get).toList();
            this.covered = keeps.stream().map(this.covered::get).toList();
            this.paints = keeps.stream().map(this.paints::get).toList();
        }

        /** Keeps two corners, and the ones between them that are not on the line. */
        private void keep(int from, int to, TreeSet<Integer> keeps) {
            keeps.add(from);
            keeps.add(to);
            int farthest = from;
            float most = ON_LINE;
            for (int i = from + 1; i < to; i++) {
                float share =
                        (this.parts.get(i) - this.parts.get(from))
                                / (this.parts.get(to) - this.parts.get(from));
                float off =
                        Math.max(
                                offLine(this.tops, from, i, to, share),
                                offLine(this.bottoms, from, i, to, share));
                if (off > most) {
                    most = off;
                    farthest = i;
                }
            }
            if (farthest != from) {
                keep(from, farthest, keeps);
                keep(farthest, to, keeps);
            }
        }

        private static float offLine(List<Vector3f> edge, int from, int at, int to, float share) {
            return new Vector3f(edge.get(from)).lerp(edge.get(to), share).distance(edge.get(at));
        }

        private static Vector3f[] edge(List<Vector3f> corners, Matrix4f toBone) {
            return corners.stream()
                    .map(corner -> toBone.transformPosition(new Vector3f(corner)))
                    .toArray(Vector3f[]::new);
        }
    }
}
