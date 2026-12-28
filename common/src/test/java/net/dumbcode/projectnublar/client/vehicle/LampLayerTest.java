package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Drawing;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Pass;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which lamps of a vehicle glow, and how bright. */
class LampLayerTest {
    private static final int TRUCK_ALL = 0b1111_1111_1111;
    private static final int LIGHTS = 1;
    private static final int BRAKES = 2;
    private static final int REVERSE = 4;

    private static final int FULL = 0xFFFFFFFF;

    /** 52 % of 255 is 132.6. */
    private static final int WEAK = 0x84FFFFFF;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theHeadlightsAndTheWeakRearLampsGlowWithTheLightsOn() throws IOException {
        Set<Pass> both = Set.of(pass("jeep_open_lamps_head", FULL), tail("jeep_open", WEAK));
        assertEquals(both, passes(VehicleKind.JEEP, "jeep_open", 3, LIGHTS));
        Set<Pass> ofTheTruck =
                Set.of(pass("truck_fmtv_lamps_head", FULL), tail("truck_fmtv", WEAK));
        assertEquals(ofTheTruck, passes(VehicleKind.TRUCK, "truck_fmtv", 1, LIGHTS));
    }

    @Test
    void theRearLampsGlowFullWhileTheDriverBrakesByDayToo() throws IOException {
        assertEquals(
                Set.of(tail("jeep_soft_top", FULL)),
                passes(VehicleKind.JEEP, "jeep_soft_top", 2, BRAKES));
        assertEquals(
                Set.of(pass("jeep_soft_top_lamps_head", FULL), tail("jeep_soft_top", FULL)),
                passes(VehicleKind.JEEP, "jeep_soft_top", 2, LIGHTS | BRAKES));
    }

    @Test
    void onlyTheJeepHasAReverseLamp() throws IOException {
        assertEquals(
                Set.of(pass("jeep_roll_bar_lamps_reverse", FULL)),
                passes(VehicleKind.JEEP, "jeep_roll_bar", 1, REVERSE));
        assertEquals(Set.of(), passes(VehicleKind.TRUCK, "truck_fmtv", 1, REVERSE));
    }

    @Test
    void aVehicleWithItsLampsOffHasNoPass() throws IOException {
        assertEquals(Set.of(), passes(VehicleKind.JEEP, "jeep_open", 3, 0));
    }

    @Test
    void everyLampMaskIsAFile() {
        List<Identifier> files = new ArrayList<>();
        for (String ending : List.of("_lamps_head", "_lamps_tail")) {
            files.addAll(VehicleGeoModel.textures(VehicleKind.JEEP, ending));
            files.addAll(VehicleGeoModel.textures(VehicleKind.TRUCK, ending));
        }
        files.addAll(VehicleGeoModel.textures(VehicleKind.JEEP, "_lamps_reverse"));
        assertEquals(11, files.size());
        for (Identifier file : files) {
            String path = "/assets/" + file.getNamespace() + "/" + file.getPath();
            assertNotNull(LampLayerTest.class.getResource(path), path);
        }
    }

    /** Returns the passes. They do not touch each other, so their order is nothing to see. */
    private static Set<Pass> passes(VehicleKind kind, String file, int variation, int lamps)
            throws IOException {
        Drawing drawing = new Drawing(kind, file);
        EntityRenderState frame = VehicleBonesTest.frame(TRUCK_ALL);
        frame.addGeckolibData(VehicleRenderKeys.VARIATION, variation);
        frame.addGeckolibData(LampLayer.LAMPS, lamps);
        List<Pass> passes = drawing.passes(new LampLayer(drawing.renderer, kind), frame);
        assertEquals(passes.size(), Set.copyOf(passes).size());
        return Set.copyOf(passes);
    }

    private static Pass tail(String file, int colour) {
        return pass(file + "_lamps_tail", colour);
    }

    private static Pass pass(String file, int colour) {
        return new Pass(
                RenderTypes.eyes(Constants.modLoc("textures/entity/vehicle/" + file + ".png")),
                colour);
    }
}
