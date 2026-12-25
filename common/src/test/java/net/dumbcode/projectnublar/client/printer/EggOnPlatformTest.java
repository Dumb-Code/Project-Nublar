package net.dumbcode.projectnublar.client.printer;

import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.GHOST;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.NONE;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.PRINTED;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.baseYPx;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.drawing;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.HandOverTest;
import net.dumbcode.projectnublar.client.machine.StatusDisplay;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.Blend;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.printer.rule.PrinterFrame;
import net.dumbcode.projectnublar.printer.rule.PrinterPose;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The platform shows at most one egg and keeps its base on the moving panel. */
final class EggOnPlatformTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensureItems();
    }

    @Test
    void aPrintingKindDrawsTheCutEgg() {
        assertEquals(PRINTED, drawing(EggShow.PRINTING, 0.015625F, true));
        assertEquals(PRINTED, drawing(EggShow.PRINTING, 4.5F, true));
    }

    @Test
    void aCutOfZeroDrawsNothing() {
        assertEquals(NONE, drawing(EggShow.PRINTING, 0, true));
    }

    @Test
    void aReadyKindDrawsTheWholeEgg() {
        assertEquals(PRINTED, drawing(EggShow.PRINTING, 12.6F, true));
        assertEquals(PRINTED, drawing(EggShow.READY, 12.6F, true));
    }

    @Test
    void submitInsideUsesTheCurrentCutWithoutAnEarlierPose() {
        var platform = new EggOnPlatform(species -> new ItemStack(Items.STONE));
        var resolver = new ShellResolver();
        var tasks = new SubmittedEgg();
        var poses = new PoseStack();
        // First frame after loading a finished egg, then a paused cut and a finish off camera.
        for (int height : new int[] {10, 3, 10}) {
            platform.frame.egg = height == 10 ? EggShow.READY : EggShow.PRINTING;
            platform.frame.eggCutPx = height;
            platform.frame.eggScale = 1;
            platform.beginFrame(true);
            tasks.quads = List.of();
            platform.submitInside(resolver, poses, tasks, 0, 0);
            assertFalse(tasks.quads.isEmpty());
            assertEquals(height, tasks.quads.getFirst().position(1).y() * 16);

            // The collector keeps the list until draw. A late bone update must leave it alone.
            var submitted = List.copyOf(tasks.quads);
            platform.prepare(resolver);
            assertEquals(submitted, tasks.quads);
        }
    }

    private static final class ShellResolver extends ItemModelResolver {
        ShellResolver() {
            super(null);
        }

        @Override
        public void appendItemLayers(
                ItemStackRenderState state,
                ItemStack stack,
                ItemDisplayContext context,
                @Nullable Level level,
                @Nullable ItemOwner owner,
                int seed) {
            var layer = state.newLayer();
            var low = new Vector3f();
            var high = new Vector3f(0.25F, 10F / 16, 0);
            var topLeft = new Vector3f(0, high.y, 0);
            var bottomRight = new Vector3f(high.x, 0, 0);
            layer.setExtents(() -> new Vector3f[] {low, high});
            layer.prepareQuadList().add(face(Direction.NORTH, low, topLeft, high, bottomRight));
        }
    }

    private static final class SubmittedEgg extends SubmitNodeStorage {
        private List<BakedQuad> quads = List.of();

        @Override
        public void submitItem(
                PoseStack poses,
                ItemDisplayContext context,
                int light,
                int overlay,
                int outline,
                int[] tints,
                List<BakedQuad> quads,
                ItemStackRenderState.FoilType foil) {
            this.quads = quads;
        }
    }

    @Test
    void theGhostKindDrawsTheGhostAndNoCutEgg() {
        assertEquals(GHOST, drawing(EggShow.GHOST, 0, true));
        assertEquals(GHOST, drawing(EggShow.GHOST, 4.5F, true));
    }

    @Test
    void aCancelledPrintWaitsForRoomBeforeShowingTheFullGhost() {
        var frame = new PrinterFrame();
        frame.egg = EggShow.GHOST;
        frame.dropPx = -9;
        assertEquals(NONE, drawing(frame, true));
        frame.dropPx = 0;
        assertEquals(GHOST, drawing(frame, true));
    }

    @Test
    void theGhostEggIsDrawnAtRestAndWhileTheModelDraws() {
        var ghost = drawing(EggShow.GHOST, 0, true);
        assertEquals(GHOST, ghost);
        HandOverTest.assertGhostPass(false, 4, true, ghost == GHOST, false);
        HandOverTest.assertGhostPass(true, 4, false, ghost == GHOST, true);
    }

    @Test
    void theGhostEggIsDrawnAtRestWithTheStatusPanelOff() {
        boolean panel = StatusDisplay.visible(4, 8, false, true);
        HandOverTest.assertGhostPass(
                false, 4, panel, drawing(EggShow.GHOST, 0, true) == GHOST, false);
    }

    @Test
    void theGhostEggIsDrawnPastTheViewDistance() {
        for (boolean model : List.of(false, true)) {
            HandOverTest.assertGhostPass(
                    model, 10_000, false, drawing(EggShow.GHOST, 0, true) == GHOST, false);
        }
    }

    @Test
    void theGhostHasOnePoseAtRestAndInTheModelPass() {
        var facings = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
        for (int turn = 0; turn < facings.size(); turn++) {
            var poses = new PoseStack();
            EggOnPlatform.facePrinter(poses, facings.get(turn));
            var model =
                    new Matrix4f()
                            .translate(0.5F, 0, 0.5F)
                            .rotateY((float) Math.toRadians(-90 * turn));
            for (float z : List.of(0F, 0.25F)) {
                var point = new Vector3f(-0.5F, 3.5F / 16, z);
                var expected = model.transformPosition(new Vector3f(point));
                var actual = poses.last().pose().transformPosition(point);
                assertEquals(0, actual.distance(expected), 0.00001, facings.get(turn).getName());
            }
        }
    }

    @Test
    void noKindDrawsNothing() {
        assertEquals(NONE, drawing(EggShow.NONE, 0, true));
        assertEquals(NONE, drawing(EggShow.NONE, 12.6F, true));
    }

    @Test
    void anUnfinishedPrinterDrawsNoEgg() {
        assertEquals(NONE, drawing(EggShow.PRINTING, 4.5F, false));
        assertEquals(NONE, drawing(EggShow.READY, 12.6F, false));
        assertEquals(NONE, drawing(EggShow.GHOST, 0, false));
    }

    @Test
    void theEggStandsOnThePlatformAndSinksWithIt() {
        assertEquals(3.5F, baseYPx(0));
        assertEquals(13.5F, baseYPx(-10));
        assertEquals(7.1F, baseYPx(-3.6F), 0.00001F);
        assertEquals(3F, baseYPx(0.5F));
    }

    @Test
    void theReachIsHalfTheWidthOfTheCutFace() throws IOException {
        for (String model : EggPrintFilesTest.EGGS) {
            JsonArray boxes = EggPrintFilesTest.elements(model);
            CutEgg cut = shell(boxes);
            var edges = new TreeSet<Float>();
            for (JsonElement box : boxes) {
                edges.add(point(box, "from").y);
                edges.add(point(box, "to").y);
            }
            float previous = 0;
            float scale = Math.min(1, 10.5F / edges.last());
            for (float edge : edges) {
                checkReach(cut, boxes, (previous + edge) / 2, scale);
                checkReach(cut, boxes, edge, scale);
                previous = edge;
            }
        }
    }

    private static void checkReach(CutEgg cut, JsonArray boxes, float height, float scale) {
        float width = 0;
        float depth = 0;
        // All five shells have concentric boxes. A step belongs to the box below it.
        for (JsonElement box : boxes) {
            Vector3f low = point(box, "from");
            Vector3f high = point(box, "to");
            if ((height == 0 ? low.y == 0 : low.y < height) && high.y >= height) {
                width = Math.max(width, high.x - low.x);
                depth = Math.max(depth, high.z - low.z);
            }
        }
        PrinterFrame frame = peak();
        frame.eggCutPx = height;
        frame.eggScale = scale;
        EggOnPlatform.cutAndPose(cut, frame);
        assertEquals(width * scale / 2, frame.needleXPx, 0.00001F);
        assertEquals(depth * scale / 2, frame.railZPx, 0.00001F);
    }

    @Test
    void theRoundEggIsCutBeforeScalingAndDrawnFromThePlatform() throws IOException {
        CutEgg cut = shell(EggPrintFilesTest.elements("round"));
        var frame = new PrinterFrame();
        Blend live = Blend.settled(true, 1);
        RunClock clock = new RunClock(0, 25, 100, false);
        frame.set(live, live, Blend.REST, clock, EggShow.PRINTING, 6.4F, 1.5F, 0, 0);
        EggOnPlatform.cutAndPose(cut, frame);
        assertEquals(3.75F, frame.needleXPx);
        assertEquals(3.75F, frame.railZPx);
        frame.set(live, live, Blend.REST, clock, EggShow.READY, 6.4F, 1.5F, 0, 0);
        EggOnPlatform.cutAndPose(cut, frame);
        var poses = new PoseStack();
        // The NONE display transform shifts the model by half a block.
        var bounds = new AABB(-0.15625, -0.5, -0.15625, 0.15625, -0.1, 0.15625);
        EggOnPlatform.place(poses, bounds, frame.dropPx, frame.eggScale);
        Matrix4f pose = poses.last().pose();
        assertEquals(3F, pose.transformPosition(new Vector3f(0, -0.5F, 0)).y * 16, 0.00001F);
        assertEquals(12.6F, pose.transformPosition(new Vector3f(0, -0.1F, 0)).y * 16, 0.00001F);
    }

    @Test
    void theReachFollowsAChangeOfTheWidthInTheSameFrame() throws IOException {
        CutEgg cut = shell(EggPrintFilesTest.elements("tyrannosaurus"));
        PrinterFrame frame = peak();
        frame.eggCutPx = 1;
        EggOnPlatform.cutAndPose(cut, frame);
        assertEquals(1.5F, frame.needleXPx);
        frame.eggCutPx = 1.015625F;
        EggOnPlatform.cutAndPose(cut, frame);
        assertEquals(2, frame.needleXPx);
        assertEquals(2, frame.railZPx);
        EggOnPlatform.cutAndPose(cut, frame);
        assertEquals(2, frame.needleXPx);
    }

    private static PrinterFrame peak() {
        var frame = new PrinterFrame();
        Blend live = Blend.settled(true, 1);
        RunClock clock = new RunClock(0, 25, 100, false);
        frame.set(live, live, Blend.REST, clock, EggShow.PRINTING, 10, 0, 0);
        return frame;
    }

    // Exercise the renderer's actual quad cut. Two opposite sides give all four cap corners.
    private static CutEgg shell(JsonArray boxes) {
        CutEgg cut = new CutEgg();
        var layer = cut.state.newLayer();
        var faces = layer.prepareQuadList();
        float height = 0;
        for (JsonElement box : boxes) {
            Vector3f low = point(box, "from").div(16);
            Vector3f high = point(box, "to").div(16);
            height = Math.max(height, high.y);
            float x = low.x;
            float y = low.y;
            float z = low.z;
            float right = high.x;
            float top = high.y;
            float back = high.z;
            Vector3f frontTopLeft = new Vector3f(x, top, z);
            Vector3f frontTopRight = new Vector3f(right, top, z);
            Vector3f frontBottomRight = new Vector3f(right, y, z);
            Vector3f backTopLeft = new Vector3f(x, top, back);
            Vector3f backBottomLeft = new Vector3f(x, y, back);
            Vector3f backBottomRight = new Vector3f(right, y, back);
            faces.add(face(Direction.NORTH, low, frontTopLeft, frontTopRight, frontBottomRight));
            faces.add(face(Direction.SOUTH, high, backTopLeft, backBottomLeft, backBottomRight));
            faces.add(face(Direction.DOWN, low, frontBottomRight, backBottomRight, backBottomLeft));
            faces.add(face(Direction.UP, high, frontTopRight, frontTopLeft, backTopLeft));
        }
        cut.cacheLayers(height);
        return cut;
    }

    private static BakedQuad face(Direction side, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        var shell = new BakedQuad.MaterialInfo(null, null, null, 0, true, 0);
        return new BakedQuad(a, b, c, d, 0, 0, 0, 0, side, shell);
    }

    private static Vector3f point(JsonElement box, String key) {
        JsonArray xyz = box.getAsJsonObject().getAsJsonArray(key);
        return new Vector3f(
                xyz.get(0).getAsFloat(), xyz.get(1).getAsFloat(), xyz.get(2).getAsFloat());
    }

    @Test
    void theLidAndRailClearTheRaisedPlatformThroughoutTheSwing() throws IOException {
        JsonObject model = asset("geckolib/models/block/egg_printer.geo.json");
        JsonObject geometry = model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonArray bones = geometry.getAsJsonArray("bones");
        JsonObject door = bone(bones, "Door");
        Vector3f pivot = point(door, "pivot");
        float top = baseYPx(-PrinterPose.NEEDLE_GAP_PX);
        assertEquals(13.5F, top);
        assertEquals(60, PrinterPose.LID_OPEN_DEGREES);
        assertTrue(pivot.y > top);
        for (JsonElement panel : bone(bones, "Panel").getAsJsonArray("cubes")) {
            Vector3f low = point(panel, "origin");
            assertTrue(low.z >= -8);
            assertTrue(low.y + point(panel, "size").y + 10 <= top);
        }
        for (JsonElement rail : bone(bones, "rail").getAsJsonArray("cubes")) {
            assertEquals(2, point(rail, "origin").y - top);
        }
        int uprights = 0;
        for (JsonElement cube : door.getAsJsonArray("cubes")) {
            Vector3f low = point(cube, "origin");
            Vector3f high = point(cube, "size").add(low);
            if (low.y != 10 || high.y != 14) {
                continue;
            }
            uprights++;
            // Below the hinge, dZ/d(angle) = Y - pivotY is negative. With the
            // upright in front of the hinge, Y increases over the whole opening.
            assertTrue(high.y < pivot.y && high.z < pivot.z);
            assertTrue(high.z <= -8);
            assertTrue(high.x <= 2 || low.x >= 14);
        }
        assertEquals(2, uprights);
        // Rotation about X preserves the space between the uprights for the whole egg.
        for (String egg : EggPrintFilesTest.EGGS) {
            for (JsonElement box : EggPrintFilesTest.elements(egg)) {
                assertTrue(point(box, "from").x >= 2 && point(box, "to").x <= 14, egg);
            }
        }
    }

    private static JsonObject bone(JsonArray bones, String name) {
        for (JsonElement bone : bones) {
            if (name.equals(bone.getAsJsonObject().get("name").getAsString())) {
                return bone.getAsJsonObject();
            }
        }
        throw new AssertionError(name);
    }

    @Test
    void theNeedleIconFillsTwelveOfSixteenPixels() throws IOException {
        JsonObject model = asset("models/item/egg_printer_needle.json");
        JsonObject gui = model.getAsJsonObject("display").getAsJsonObject("gui");
        Vector3f rotation = point(gui, "rotation").mul((float) Math.PI / 180);
        Matrix4f transform =
                new Matrix4f()
                        .translation(point(gui, "translation"))
                        .rotateXYZ(rotation.x, rotation.y, rotation.z)
                        .scale(point(gui, "scale"))
                        .translate(-8, -8, -8);
        JsonArray boxes = model.getAsJsonArray("elements");
        // Only the top of the rail and the front and back of the stem have paint.
        assertTrue(rotation.x > 0 && rotation.x < Math.PI / 2);
        assertEquals(0, rotation.y);
        assertEquals(0, rotation.z);
        assertTrue(paintedWidth(transform, boxes.get(0), true) >= 12);
        assertTrue(paintedWidth(transform, boxes.get(1), false) > 0);
    }

    private static float paintedWidth(Matrix4f transform, JsonElement box, boolean rail) {
        Vector3f low = point(box, "from");
        Vector3f high = point(box, "to");
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (int i = 0; i < 4; i++) {
            float x = (i & 1) == 0 ? low.x : high.x;
            float y = rail || (i & 2) == 0 ? high.y : low.y;
            float z = rail && (i & 2) == 0 ? low.z : high.z;
            var corner = transform.transformPosition(new Vector3f(x, y, z));
            min.min(corner);
            max.max(corner);
        }
        assertTrue(min.x >= -8 && min.y >= -8 && max.x <= 8 && max.y <= 8);
        // At GUI scale 1, a face between two pixel centres disappears.
        assertTrue(Math.ceil(min.x - 0.5) + 0.5 < max.x);
        assertTrue(Math.ceil(min.y - 0.5) + 0.5 < max.y);
        return max.x - min.x;
    }

    @Test
    void theOtherViewsOfTheNeedleAreAsToday() throws IOException {
        JsonObject model = asset("models/item/egg_printer_needle.json");
        assertEquals("minecraft:block/block", model.get("parent").getAsString());
        assertEquals(Set.of("gui"), model.getAsJsonObject("display").keySet());
    }

    private static JsonObject asset(String file) throws IOException {
        Path root =
                RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
        return JsonParser.parseString(Files.readString(root.resolve(file))).getAsJsonObject();
    }

    @Test
    void theSameSpeciesKeepsItsStackObject() {
        var eggs = new EggOnPlatform.LastStack<Object, Object>(species -> new Object());
        Object tyrannosaurus = new Object();
        Object velociraptor = new Object();
        Object first = eggs.forSpecies(tyrannosaurus);
        assertSame(first, eggs.forSpecies(tyrannosaurus));
        Object second = eggs.forSpecies(velociraptor);
        assertNotSame(first, second);
        assertSame(second, eggs.forSpecies(velociraptor));
    }
}
