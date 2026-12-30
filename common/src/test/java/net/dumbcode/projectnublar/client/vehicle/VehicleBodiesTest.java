package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.renderer.CubeMeshes;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** A pass of a paint or a lamp draws the faces that its texture paints, and no other ones. */
class VehicleBodiesTest {
    private static final int CORNERS = 4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A corner of a drawn face. */
    private record Corner(float x, float y, float z, float u, float v) {}

    @ParameterizedTest
    @CsvSource({
        "jeep_roll_bar,_lamps_head,7",
        "jeep_roll_bar,_lamps_tail,2",
        "jeep_roll_bar,_lamps_reverse,2",
        "jeep_roll_bar,_dye_number,3",
        "jeep_open,_lamps_head,3",
        "jeep_soft_top,_dye_seats,35",
        "jeep_roll_bar,_dye_wheels,216",
        "jeep_soft_top,_dye_soft_top,10",
        "jeep_open,_dye_doors,30",
        "truck_fmtv,_dye_doors,92",
        "truck_fmtv,_lamps_head,5",
        "truck_fmtv,_lamps_tail,1",
        "truck_fmtv,_dye_body,476"
    })
    void aPassLeavesOutOnlyFacesWithNoPaintedTexel(String file, String ending, int faces)
            throws IOException {
        BakedGeoModel model = VehicleBonesTest.bake(file);
        BufferedImage mask = picture(file + ending);
        List<List<Corner>> whole = draw(model, new CubeMeshes());
        List<List<Corner>> part = draw(model, new CubeMeshes(texels(mask)));

        assertEquals(faces, part.size());
        Set<List<Corner>> drawn = new HashSet<>(part);
        List<List<Corner>> kept = whole.stream().filter(drawn::contains).toList();
        assertEquals(kept, part, "the same corners, in the same order");
        for (List<Corner> face : whole) {
            assertTrue(drawn.contains(face) || !isPainted(face, mask), "a painted face is missing");
        }
    }

    /** The table of the places that take a dye. What a model does not have is never drawn. */
    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "JEEP | 1 | jeep_roll_bar | BODY STRIPES NUMBER SEATS WHEELS DOORS",
                "JEEP | 2 | jeep_soft_top | BODY STRIPES NUMBER SEATS WHEELS SOFT_TOP DOORS",
                "JEEP | 3 | jeep_open | BODY STRIPES NUMBER SEATS WHEELS DOORS",
                "TRUCK | 1 | truck_fmtv | BODY SEATS DOORS"
            })
    void eachColouredZoneOfTheTableIsOnePassAndAZoneWithNoColourIsNone(
            VehicleKind kind, int variation, String file, String table) throws IOException {
        var drawing = new VehicleBonesTest.Drawing(kind, file);
        var layer = new VehicleDyeLayer(drawing.renderer, kind);
        EntityRenderState frame = VehicleBonesTest.frame(kind.spec().allParts());
        frame.addGeckolibData(VehicleRenderKeys.VARIATION, variation);
        assertEquals(List.of(), drawing.passes(layer, frame));

        List<String> zones = List.of(table.split(" "));
        int all = 0;
        Set<VehicleBonesTest.Pass> expected = new HashSet<>();
        for (VehiclePaint.Zone zone : VehiclePaint.Zone.values()) {
            DyeColor dye = DyeColor.byId(zone.ordinal() + 1);
            all = VehiclePaint.with(all, zone, dye);
            var pass =
                    new VehicleBonesTest.Pass(
                            RenderTypes.entityCutout(
                                    Constants.modLoc(
                                            "textures/entity/vehicle/"
                                                    + file
                                                    + "_dye_"
                                                    + zone.name().toLowerCase(Locale.ROOT)
                                                    + ".png")),
                            MachineDyeTint.bodyTint(dye, false, 1.0F));
            boolean hasZone = zones.contains(zone.name());
            frame.addGeckolibData(VehicleRenderKeys.PAINT, VehiclePaint.with(0, zone, dye));
            assertEquals(
                    hasZone ? List.of(pass) : List.of(), drawing.passes(layer, frame), zone.name());
            if (hasZone) {
                expected.add(pass);
            }
        }

        frame.addGeckolibData(VehicleRenderKeys.PAINT, all);
        List<VehicleBonesTest.Pass> passes = drawing.passes(layer, frame);
        assertEquals(zones.size(), passes.size());
        assertEquals(expected, Set.copyOf(passes));
        // The mask of the doors lies on that of the body.
        assertTrue(passes.getFirst().type().toString().contains("_dye_body"), passes::toString);
    }

    /** The colour of the wheels or the doors shows while one of them is on. */
    @Test
    void aZoneWithNoPartOnHasNoPass() throws IOException {
        var jeep = new VehicleBonesTest.Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        var layer = new VehicleDyeLayer(jeep.renderer, VehicleKind.JEEP);
        VehicleSpec spec = VehicleSpec.JEEP;
        int doors = 1 << spec.doorBit(true) | 1 << spec.doorBit(false);
        EntityRenderState frame = VehicleBonesTest.frame(spec.allParts() & ~doors);
        frame.addGeckolibData(
                VehicleRenderKeys.PAINT,
                VehiclePaint.with(0, VehiclePaint.Zone.DOORS, DyeColor.RED));
        assertEquals(List.of(), jeep.passes(layer, frame));

        int leftDoor = 1 << spec.doorBit(true);
        frame.addGeckolibData(VehicleRenderKeys.PARTS, VehicleBonesTest.BODY | leftDoor);
        assertEquals(1, jeep.passes(layer, frame).size());
        assertEquals(Set.of("door_left"), doorsOf(jeep.drawLayer(layer, frame)));
    }

    private static Set<String> doorsOf(Set<String> bones) {
        return bones.stream()
                .filter(bone -> bone.startsWith("door_"))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Test
    void theRenderTypeOfATextureIsOneObject() {
        for (Identifier file : VehicleGeoModel.textures(VehicleKind.JEEP, "_lamps_head")) {
            assertSame(RenderTypes.eyes(file), RenderTypes.eyes(file));
            assertSame(RenderTypes.entityCutout(file), RenderTypes.entityCutout(file));
        }
    }

    /**
     * Whether a texel with its middle on the face has paint. A thin face shows the texel beside it.
     */
    private static boolean isPainted(List<Corner> face, BufferedImage mask) {
        double left = face.stream().mapToDouble(Corner::u).min().orElseThrow() * mask.getWidth();
        double right = face.stream().mapToDouble(Corner::u).max().orElseThrow() * mask.getWidth();
        double top = face.stream().mapToDouble(Corner::v).min().orElseThrow() * mask.getHeight();
        double bottom = face.stream().mapToDouble(Corner::v).max().orElseThrow() * mask.getHeight();
        for (int y = 0; y < mask.getHeight(); y++) {
            for (int x = 0; x < mask.getWidth(); x++) {
                if (isOn(x, left, right) && isOn(y, top, bottom) && mask.getRGB(x, y) >>> 24 != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isOn(int texel, double from, double to) {
        return from == to ? texel == (int) from : texel + 0.5 > from && texel + 0.5 < to;
    }

    private static Occupancy texels(BufferedImage mask) {
        int width = mask.getWidth();
        int height = mask.getHeight();
        return Occupancy.of(mask.getRGB(0, 0, width, height, null, 0, width), width, height);
    }

    private static BufferedImage picture(String name) throws IOException {
        String path = "/assets/projectnublar/textures/entity/vehicle/" + name + ".png";
        try (var stream = VehicleBodiesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return ImageIO.read(stream);
        }
    }

    /** Draws a model as the game does, after all is submitted, and returns its faces. */
    private static List<List<Corner>> draw(BakedGeoModel model, CubeMeshes meshes) {
        EntityRenderState frame = VehicleBonesTest.frame(0);
        frame.addGeckolibData(DataTickets.PACKED_LIGHT, 0);
        frame.addGeckolibData(DataTickets.PACKED_OVERLAY, 0);
        frame.addGeckolibData(DataTickets.RENDER_COLOR, -1);
        var renderer = new VehicleBonesTest.Renderer(VehicleKind.JEEP);
        var pass =
                new RenderPassInfo<EntityRenderState>(
                        renderer, frame, new PoseStack(), model, null, true) {};
        List<Corner> corners = new ArrayList<>();
        VertexConsumer buffer =
                (VertexConsumer)
                        Proxy.newProxyInstance(
                                VertexConsumer.class.getClassLoader(),
                                new Class<?>[] {VertexConsumer.class},
                                (_, _, values) -> {
                                    corners.add(
                                            new Corner(
                                                    (float) values[0],
                                                    (float) values[1],
                                                    (float) values[2],
                                                    (float) values[4],
                                                    (float) values[5]));
                                    return null;
                                });
        SubmitNodeStorage tasks = new SubmitNodeStorage();
        meshes.submit(pass, tasks, RenderTypes.lines());
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> {
                    var draw = (CustomFeatureRenderer.Submit) submit;
                    draw.customGeometryRenderer().render(draw.pose(), buffer);
                }));
        List<List<Corner>> faces = new ArrayList<>();
        for (int first = 0; first < corners.size(); first += CORNERS) {
            faces.add(List.copyOf(corners.subList(first, first + CORNERS)));
        }
        return faces;
    }
}
