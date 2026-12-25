package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.RiderModels;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The arms and legs of the riders against the real vehicle models: nobody's sleeve shows through
 * the soft top, and nobody's knee is in the roll bar. Skins count with their second layer, wide and
 * slim, during a whole breath.
 */
class RiderFitTest {
    /** A touch of less than this is not visible, in blocks. */
    private static final double TOUCH = 0.002;

    /** In ticks. The arms of a player swing out and in again within 70. */
    private static final float BREATH = 100.0F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open", "1, truck_fmtv"})
    void theOuterArmOfARiderTouchesNothingOfTheBody(int variation, String name) throws IOException {
        Collection<List<ModelFaces.Face>> body = bodyCubes(name, cube -> true);
        assertClear(name, variation, body, true);
    }

    /** The posts and the canvas stand higher than the seats; the thighs sink into the low parts. */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open", "1, truck_fmtv"})
    void theOuterLegOfARiderIsInNoPost(int variation, String name) throws IOException {
        Collection<List<ModelFaces.Face>> posts =
                bodyCubes(
                        name,
                        cube ->
                                cube.stream()
                                        .flatMap(face -> face.corners().stream())
                                        .anyMatch(corner -> corner.up() > 2.0));
        assertTrue(!posts.isEmpty(), "each model has a post, a roof or a windscreen");
        assertClear(name, variation, posts, false);
    }

    private static Collection<List<ModelFaces.Face>> bodyCubes(
            String name, Predicate<List<ModelFaces.Face>> wanted) throws IOException {
        return ModelFaces.of(name).faces().stream()
                .filter(face -> face.bone().equals("body"))
                .collect(Collectors.groupingBy(ModelFaces.Face::cube))
                .values()
                .stream()
                .filter(wanted)
                .toList();
    }

    private static void assertClear(
            String name, int variation, Collection<List<ModelFaces.Face>> cubes, boolean arms) {
        VehicleSpec spec = name.startsWith("jeep") ? VehicleSpec.JEEP : VehicleSpec.TRUCK;
        List<Solid> solids = cubes.stream().map(RiderFitTest::solid).toList();
        for (int seat = 0; seat < spec.seats().size(); seat++) {
            boolean left = spec.seats().get(seat).left() > 0.0;
            for (float age = 0.0F; age < BREATH; age += 10.0F) {
                for (boolean slim : new boolean[] {false, true}) {
                    PlayerModel rider =
                            RiderModels.onSeat(spec.seats().get(seat).left(), true, age, slim);
                    ModelPart arm = left ? rider.leftArm : rider.rightArm;
                    ModelPart leg = left ? rider.leftLeg : rider.rightLeg;
                    for (Solid limb : limb(arms ? arm : leg, spec, seat, variation)) {
                        for (Solid solid : solids) {
                            String where = name + ", seat " + seat + ", " + solid.name;
                            assertEquals(0.0, depth(limb, solid), TOUCH, where);
                        }
                    }
                }
            }
        }
    }

    /**
     * A box that can be turned, in the frame of the vehicle.
     *
     * @param name what a failed test says
     * @param corners its corners
     * @param axes the ways of its edges
     */
    private record Solid(String name, List<Vector3d> corners, List<Vector3d> axes) {}

    private static Solid solid(List<ModelFaces.Face> cube) {
        List<Vector3d> corners = new ArrayList<>();
        List<Vector3d> axes = new ArrayList<>();
        for (ModelFaces.Face face : cube) {
            List<Vector3d> round = new ArrayList<>();
            for (VehicleSpec.Point corner : face.corners()) {
                round.add(new Vector3d(corner.forward(), corner.left(), corner.up()));
            }
            corners.addAll(round);
            addAxes(round, axes);
        }
        return new Solid(cube.getFirst().bone() + " " + cube.getFirst().cube(), corners, axes);
    }

    /** Returns the limb and the second layer of the skin over it. */
    private static List<Solid> limb(ModelPart part, VehicleSpec spec, int seat, int variation) {
        VehicleSpec.Point place = spec.seats().get(seat);
        double up = spec.seatUp(seat, variation);
        List<Solid> boxes = new ArrayList<>();
        part.visit(
                new PoseStack(),
                (pose, path, _, cube) -> {
                    List<Vector3d> corners = new ArrayList<>();
                    List<Vector3d> axes = new ArrayList<>();
                    for (ModelPart.Polygon side : cube.polygons) {
                        List<Vector3d> round = new ArrayList<>();
                        for (ModelPart.Vertex corner : side.vertices()) {
                            Vector3f at =
                                    new Vector3f(corner.worldX(), corner.worldY(), corner.worldZ());
                            pose.pose().transformPosition(at);
                            // The model looks to −z, +x is its left and y goes down from 1.501. The
                            // game draws a player 0.9375 as large, and he sits 0.6 above his feet.
                            round.add(
                                    new Vector3d(
                                            place.forward() - 0.9375 * at.z,
                                            place.left() + 0.9375 * at.x,
                                            up + 0.9375 * (1.501 - at.y) - 0.6));
                        }
                        corners.addAll(round);
                        addAxes(round, axes);
                    }
                    boxes.add(new Solid(path, corners, axes));
                });
        return boxes;
    }

    /** Adds the two edges of a face and the way out of it. A flat cube has edges of length 0. */
    private static void addAxes(List<Vector3d> face, List<Vector3d> axes) {
        Vector3d along = new Vector3d(face.get(1)).sub(face.get(0));
        Vector3d across = new Vector3d(face.get(3)).sub(face.get(0));
        for (Vector3d axis : List.of(along, across, new Vector3d(along).cross(across))) {
            addAxis(axis, axes);
        }
    }

    private static void addAxis(Vector3d axis, List<Vector3d> axes) {
        if (axis.length() > 1.0E-6) {
            axis.normalize();
            if (axes.stream().noneMatch(known -> Math.abs(known.dot(axis)) > 0.9999)) {
                axes.add(axis);
            }
        }
    }

    /** Returns how far one box would have to move to leave the other, 0 when they are apart. */
    private static double depth(Solid one, Solid other) {
        List<Vector3d> axes = new ArrayList<>(one.axes);
        axes.addAll(other.axes);
        for (Vector3d edge : one.axes) {
            for (Vector3d otherEdge : other.axes) {
                addAxis(new Vector3d(edge).cross(otherEdge), axes);
            }
        }
        double least = Double.POSITIVE_INFINITY;
        for (Vector3d axis : axes) {
            double way =
                    Math.min(
                            reach(one, axis) + reach(other, back(axis)),
                            reach(other, axis) + reach(one, back(axis)));
            if (way <= 0.0) {
                return 0.0;
            }
            least = Math.min(least, way);
        }
        return least;
    }

    private static Vector3d back(Vector3d axis) {
        return new Vector3d(axis).negate();
    }

    private static double reach(Solid box, Vector3d axis) {
        return box.corners.stream().mapToDouble(axis::dot).max().orElseThrow();
    }
}
