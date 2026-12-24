package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.LargeGeneratorCells;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.LargeGeneratorDisplay.Reading;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LargeGeneratorRendererTest {
    private static final BlockPos CORE = new BlockPos(10, 64, -20);
    private static final double EPSILON = 1.0E-6;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static LargeGeneratorRenderer renderer() {
        // Turning the pose needs none of the client's model resolvers.
        var context =
                new BlockEntityRendererProvider.Context(
                        null, null, null, null, null, null, null, null);
        return new LargeGeneratorRenderer(context);
    }

    @Test
    void thePoseMoveGivesTheFootprintCentreInEachFacing() throws IOException {
        var renderer = renderer();
        var model = bake();
        assertMove(renderer, model, Direction.NORTH, 0.5, -1.5);
        assertMove(renderer, model, Direction.SOUTH, -0.5, 1.5);
        assertMove(renderer, model, Direction.EAST, 1.5, 0.5);
        assertMove(renderer, model, Direction.WEST, -1.5, -0.5);
    }

    private static void assertMove(
            LargeGeneratorRenderer renderer,
            BakedGeoModel model,
            Direction facing,
            double x,
            double z) {
        var state = renderState();
        state.addGeckolibData(GeoBlockRenderer.DIRECTION_FACING, facing);
        PoseStack poses = new PoseStack();
        var pass =
                new RenderPassInfo<BlockEntityRenderState>(
                        renderer, state, poses, model, null, true) {};
        renderer.adjustRenderPose(pass);

        var pose = poses.last().pose();
        assertEquals(x, pose.m30(), EPSILON);
        assertEquals(0, pose.m31(), EPSILON);
        assertEquals(z, pose.m32(), EPSILON);
        var centre = LargeGeneratorCells.footprint(CORE, facing).getCenter();
        assertEquals(centre.x, CORE.getX() + 0.5 + pose.m30(), EPSILON);
        assertEquals(centre.z, CORE.getZ() + 0.5 + pose.m32(), EPSILON);
    }

    // The game supplies this map through a mixin. Common tests have no mixins.
    private static BlockEntityRenderState renderState() {
        return new BlockEntityRenderState() {
            private final Map<DataTicket<?>, Object> data = new HashMap<>();

            @Override
            public Map<DataTicket<?>, Object> getDataMap() {
                return data;
            }
        };
    }

    private record Layer(RenderType type, int colour) {}

    @Test
    void hullAndPortLayersFollowTheDyeAndOnlyLitTexturesGlow() throws IOException {
        var renderer = renderer();
        var pass =
                new RenderPassInfo<BlockEntityRenderState>(
                        renderer, renderState(), new PoseStack(), bake(), null, true) {};
        var red = new MachineDye(DyeColor.RED, null);
        var lime = new MachineDye(DyeColor.LIME, null);
        String base = "textures/block/large_generator";
        var mask = RenderTypes.entityCutout(Constants.modLoc(base + "_dye_mask.png"));
        var redHull = new Layer(mask, 0xFFB02E26);
        var limeHull = new Layer(mask, 0xFF80C71F);
        var lamps =
                new Layer(RenderTypes.entityCutout(Constants.modLoc(base + "_shade_lime.png")), -1);
        var glow =
                new Layer(
                        RenderTypes.entityTranslucentEmissive(Constants.modLoc(base + "_glow.png")),
                        -1);
        var lampGlow =
                new Layer(
                        RenderTypes.entityTranslucentEmissive(
                                Constants.modLoc(base + "_shade_lime_glow.png")),
                        -1);

        assertEquals(List.of(), layers(renderer, pass, MachineDye.NONE, false));
        assertEquals(List.of(glow), layers(renderer, pass, MachineDye.NONE, true));
        assertEquals(List.of(redHull), layers(renderer, pass, red, false));
        assertEquals(List.of(redHull, glow), layers(renderer, pass, red, true));
        assertEquals(List.of(limeHull, lamps), layers(renderer, pass, lime, false));
        assertEquals(List.of(limeHull, lamps, glow, lampGlow), layers(renderer, pass, lime, true));
    }

    private static List<Layer> layers(
            LargeGeneratorRenderer renderer,
            RenderPassInfo<BlockEntityRenderState> pass,
            MachineDye dye,
            boolean lit) {
        // Uniform face lighting leaves the submitted tint intact on every vertex.
        var flat = new CardinalLighting(1, 1, 1, 1, 1, 1);
        var level = new BlockFaceLightingTest.LightLevel(Map.of(), CORE.above(2), 0, flat);
        var lighting = new BlockFaceLighting(() -> false);
        lighting.sample(level, CORE, level.getBlockState(CORE), 0);
        var tasks = new SubmitNodeStorage();
        renderer.submitLayers(pass, tasks, new PosedDraw.Pool(lighting), dye, lit);
        List<Layer> layers = new ArrayList<>();
        for (var draw : drain(tasks)) {
            var buffer = new BlockFaceLightingTest.Recorder();
            draw.customGeometryRenderer().render(draw.pose(), buffer);
            layers.add(new Layer(draw.renderType(), buffer.color));
        }
        return List.copyOf(layers);
    }

    @Test
    void queuedDrawsClearEveryBoneAndReuseOnlyCompletedCallbacks() throws IOException {
        var renderer = renderer();
        var model = bake();
        var pose = renderer.newPose(model);
        pose.update(ride(), 0.01);
        var pool = new PosedDraw.Pool(new BlockFaceLighting(() -> false));
        pool.bind(pose.snapshots);
        var pass =
                new RenderPassInfo<BlockEntityRenderState>(
                        renderer, renderState(), new PoseStack(), model, null, true) {
                    @Override
                    public int packedLight() {
                        // PosedDraw asks for light just as it hands the model to GeckoLib.
                        for (var snapshot : pose.snapshots) {
                            assertSame(snapshot, snapshot.getBone().frameSnapshot);
                        }
                        return super.packedLight();
                    }
                };
        var tasks = new SubmitNodeStorage();
        var type = RenderTypes.entityCutout(Constants.modLoc("textures/block/large_generator.png"));
        pool.submit(pass, tasks.order(0), type, 0xFFFF0000);
        pool.submit(pass, tasks.order(1), type, 0xFF00FF00);
        var queued = drain(tasks);
        assertEquals(2, queued.size());
        var first = queued.getFirst();
        var second = queued.getLast();
        assertNotSame(first.customGeometryRenderer(), second.customGeometryRenderer());
        drawAndCheckBones(first, model, 0x00FF0000);

        pool.submit(pass, tasks.order(2), type, 0xFF0000FF);
        var reused = drain(tasks).getFirst();
        assertSame(first.customGeometryRenderer(), reused.customGeometryRenderer());
        drawAndCheckBones(second, model, 0x0000FF00);
        drawAndCheckBones(reused, model, 0x000000FF);
    }

    private static List<CustomFeatureRenderer.Submit> drain(SubmitNodeStorage tasks) {
        List<CustomFeatureRenderer.Submit> draws = new ArrayList<>();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> draws.add((CustomFeatureRenderer.Submit) submit)));
        return draws;
    }

    private static void drawAndCheckBones(
            CustomFeatureRenderer.Submit draw, BakedGeoModel model, int channel) {
        var buffer = new BlockFaceLightingTest.Recorder();
        draw.customGeometryRenderer().render(draw.pose(), buffer);
        for (var bone : model.boneLookup().get().values()) {
            assertNull(bone.frameSnapshot, bone.name());
        }
        assertTrue((buffer.color & channel) != 0, "missing or wrong draw colour");
    }

    private static BakedGeoModel bake(String... omitted) throws IOException {
        Path geo =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/main/resources/assets/projectnublar",
                                "geckolib/models/block/large_generator.geo.json"));
        Geometry geometry;
        try (var reader = Files.newBufferedReader(geo)) {
            var file = JsonParser.parseReader(reader).getAsJsonObject();
            var bones =
                    file.getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject()
                            .getAsJsonArray("bones");
            Set<String> missing = Set.of(omitted);
            bones.asList()
                    .removeIf(bone ->
                            missing.contains(bone.getAsJsonObject().get("name").getAsString()));
            geometry = Geometry.GSON.fromJson(file, Geometry.class);
        }
        return geometry.bake(Constants.modLoc("block/large_generator"));
    }

    @Test
    void everyBoneNameOfThePoseIsInTheGeoFile() throws IOException {
        var model = bake();
        Set<String> expected = new HashSet<>(model.boneLookup().get().keySet());
        // The chassis and these other parts never need their own transform or visibility.
        expected.removeAll(
                Set.of(
                        "root",
                        "chassis",
                        "button_charge",
                        "power_port_left",
                        "power_port_right",
                        "door_rear",
                        "digits_stored",
                        "digits_fuel",
                        "roof_hatch",
                        "logo_roof"));
        var pose = renderer().newPose(model);
        Set<String> names = new HashSet<>();
        for (BoneSnapshot snapshot : pose.snapshots) {
            String name = snapshot.getBone().name();
            assertTrue(names.add(name), name);
        }
        // 42 segments, seven drawers, 17 lamps and 23 other moving or hidden bones.
        assertEquals(89, names.size());
        assertEquals(expected, names);
    }

    @Test
    void missingBonesLeaveTheOtherPartsWorking() throws IOException {
        var model =
                bake(
                        "door_left_front",
                        "meter_output",
                        "digit_stored_tens_a",
                        "screen_bolt_off",
                        "light_port_left",
                        "button_close",
                        "breaker_pump");
        var pose = renderer().newPose(model);
        pose.update(ride(), 0.01);
        var parts = byName(pose);
        assertEquals(82, parts.size());
        assertFalse(parts.containsKey("door_left_front"));
        assertFalse(parts.containsKey("meter_output"));
        assertFalse(parts.get("light_port_right").isHidden());
        assertTrue(parts.get("door_right_front").getRotZ() > 0);
        assertEquals(0.28, parts.get("meter_output_overload").getTranslateZ(), EPSILON);
    }

    @Test
    void rideAndTripKeepSeparatePosesOnTheSameModel() throws IOException {
        var renderer = renderer();
        var model = bake();
        var riding = renderer.newPose(model);
        var tripped = renderer.newPose(model);
        riding.update(ride(), 0.01);
        Reading trip =
                new Reading()
                        .set(
                                State.TRIPPED,
                                false,
                                false,
                                true,
                                false,
                                0,
                                80_000,
                                400,
                                800,
                                0,
                                500,
                                40,
                                100);
        tripped.update(trip, 0.01);

        var first = byName(riding);
        var second = byName(tripped);
        for (String name : first.keySet()) {
            assertNotSame(first.get(name), second.get(name), name);
        }
        assertDigits(first, "stored", "abdeg", "acdfg");
        assertDigits(first, "output", "abcdfg", "abcdfg");
        assertDigits(first, "fuel", "abcdefg", "abcdef");
        assertEquals(0.25, first.get("meter_stored").getScaleY(), EPSILON);
        assertEquals(0.8, first.get("meter_fuel").getScaleY(), EPSILON);
        assertTrue(first.get("meter_output").isHidden());
        assertFalse(first.get("meter_output_overload").isHidden());
        assertEquals(0.28, first.get("meter_output_overload").getTranslateZ(), EPSILON);
        assertFalse(first.get("sector_7").isHidden());
        assertFalse(first.get("screen_bolt_overload").isHidden());
        assertEquals(0.44, first.get("screen_bolt_overload").getTranslateZ(), EPSILON);
        assertTrue(first.get("screen_bolt_on").isHidden());

        assertDigits(second, "output", "g", "g");
        assertTrue(second.get("meter_stored").isHidden());
        assertTrue(second.get("meter_output").isHidden());
        assertTrue(second.get("meter_output_overload").isHidden());
        assertTrue(second.get("sector_7").isHidden());
        assertFalse(second.get("screen_bolt_overload").isHidden());
        assertTrue(second.get("flag_closed").isHidden());
        assertEquals(0, second.get("body").getRotX(), EPSILON);
        assertTrue(first.get("body").getRotX() > 0);
        assertTrue(first.get("door_right_rear").getRotX() > 0);
        assertTrue(first.get("body").getRotZ() > 0);
    }

    @Test
    void theThreeDisplaysGoDarkInOrderOnTheSamePose() throws IOException {
        var pose = renderer().newPose(bake());
        var parts = byName(pose);
        pose.update(ride(), 0);
        assertFalse(parts.get("display_stored").isHidden());
        assertFalse(parts.get("meter_stored").isHidden());
        pose.update(afterPowerLoss(3), 0);
        assertTrue(parts.get("display_stored").isHidden());
        assertFalse(parts.get("display_output").isHidden());
        assertFalse(parts.get("display_fuel").isHidden());
        assertTrue(parts.get("meter_stored").isHidden());
        assertEquals(1, parts.get("meter_stored").getScaleY(), EPSILON);
        pose.update(afterPowerLoss(7), 0);
        assertTrue(parts.get("display_output").isHidden());
        assertFalse(parts.get("display_fuel").isHidden());
        pose.update(afterPowerLoss(12), 0);
        assertTrue(parts.get("display_fuel").isHidden());
    }

    private static Reading afterPowerLoss(float ticks) {
        return new Reading()
                .set(State.OFF, false, false, false, false, 0, 80_000, 0, 800, 0, 500, 100, ticks);
    }

    @Test
    void thePumpTurnsOnTheRearDoorAboutZ() throws IOException {
        var pose = renderer().newPose(bake());
        var pump = byName(pose).get("breaker_pump");
        assertEquals("door_right_rear", pump.getBone().parent().name());
        pose.update(pumpStroke(0), 0);
        assertEquals(0, pump.getRotZ(), EPSILON);
        pose.update(pumpStroke(3.4F), .17);
        assertEquals(Math.toRadians(29), pump.getRotZ(), EPSILON);
        assertEquals(0, pump.getRotX(), EPSILON);
        assertEquals(0, pump.getRotY(), EPSILON);
    }

    private static Reading pumpStroke(float ticks) {
        return new Reading()
                .set(State.OFF, false, false, false, false, 0, 80_000, 0, 800, 0, 500, ticks, 100);
    }

    @Test
    void theCloseButtonMovesInwardAndReleasesOnTheSamePose() throws IOException {
        var pose = renderer().newPose(bake());
        var parts = byName(pose);
        Reading starting =
                new Reading()
                        .set(
                                State.STARTING,
                                false,
                                false,
                                true,
                                false,
                                0,
                                80_000,
                                0,
                                800,
                                0,
                                500,
                                60,
                                100);
        pose.update(starting, 0);
        assertEquals(0.24, parts.get("button_close").getTranslateX(), EPSILON);
        assertEquals(0, parts.get("button_open").getTranslateX(), EPSILON);
        pose.update(ride(), 0);
        assertEquals(0, parts.get("button_close").getTranslateX(), EPSILON);
    }

    private static Reading ride() {
        return new Reading()
                .set(
                        State.ON, true, true, true, false, 20_000, 80_000, 1200, 800, 400, 500, 200,
                        100);
    }

    private static Map<String, BoneSnapshot> byName(LargeGeneratorRenderer.Pose pose) {
        Map<String, BoneSnapshot> result = new HashMap<>();
        for (BoneSnapshot snapshot : pose.snapshots) {
            result.put(snapshot.getBone().name(), snapshot);
        }
        return result;
    }

    private static void assertDigits(
            Map<String, BoneSnapshot> pose, String display, String tens, String ones) {
        assertSegments(pose, "digit_" + display + "_tens_", tens);
        assertSegments(pose, "digit_" + display + "_ones_", ones);
    }

    private static void assertSegments(Map<String, BoneSnapshot> pose, String prefix, String lit) {
        for (char segment = 'a'; segment <= 'g'; segment++) {
            String name = prefix + segment;
            assertEquals(lit.indexOf(segment) == -1, pose.get(name).isHidden(), name);
        }
    }

    @Test
    void theRenderBoxHoldsAllSixteenCells() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            AABB box = LargeGeneratorRenderer.renderBox(CORE, facing);
            for (int cell = 0; cell < 16; cell++) {
                BlockPos pos = LargeGeneratorCells.cellPos(CORE, facing, cell);
                assertTrue(box.contains(pos.getX(), pos.getY(), pos.getZ()), pos::toString);
                assertTrue(
                        box.contains(pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1),
                        pos::toString);
            }
            AABB footprint = LargeGeneratorCells.footprint(CORE, facing);
            assertEquals(footprint.minX - 0.5, box.minX, EPSILON);
            assertEquals(footprint.minY - 0.5, box.minY, EPSILON);
            assertEquals(footprint.minZ - 0.5, box.minZ, EPSILON);
            assertEquals(footprint.maxX + 0.5, box.maxX, EPSILON);
            assertEquals(footprint.maxY + 0.5, box.maxY, EPSILON);
            assertEquals(footprint.maxZ + 0.5, box.maxZ, EPSILON);
        }
    }
}
