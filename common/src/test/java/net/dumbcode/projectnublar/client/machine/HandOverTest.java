package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.MachineRenderer.InsidePass;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The mesh can arrive on either side of the block entity's change of pose. */
public final class HandOverTest {
    private static final Identifier WINDOW =
            Constants.modLoc("textures/block/egg_printer_glass_mask.png");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Checks both the visibility decision and which pass will receive the ghost. */
    public static void assertGhostPass(
            boolean model, double distanceSqr, boolean panel, boolean ghost, boolean posed) {
        assertTrue(model || MachineRenderer.needsIdleDraw(panel, ghost));
        assertEquals(
                posed ? InsidePass.MODEL : InsidePass.REST,
                MachineRenderer.insidePass(model, distanceSqr, 48, ghost));
    }

    @Test
    void theRenderersModelStandsInFrontOfTheBlockModelOnTheSameLineOfSight() {
        var poses = new PoseStack();
        // The machine is 3 blocks right of the camera, 1 below it and 5 behind it.
        poses.translate(3, -1, 5);
        Vector3f block = poses.last().pose().transformPosition(new Vector3f(0.5F, 1.25F, -0.5F));
        MachineRenderer.inFrontOfBlockModel(poses);
        Vector3f drawn = poses.last().pose().transformPosition(new Vector3f(0.5F, 1.25F, -0.5F));

        assertTrue(drawn.length() < block.length());
        assertEquals(0, drawn.angle(block), 1.0E-3);
        assertEquals(block.length(), drawn.length(), 0.01);
    }

    @Test
    void inAHandOverNoSeeThroughFaceIsDrawnTwiceOrNotAtAll() throws IOException {
        for (String suffix : List.of("", "_unlit")) {
            String file =
                    "common/src/main/resources/assets/projectnublar/models/block/egg_printer_idle";
            var path = RepositoryFiles.resolve(Path.of(file + suffix + ".json"));
            var model = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            int ghosts = 0;
            int panes = 0;
            for (var element : model.getAsJsonArray("elements")) {
                for (var face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    String slot = face.getValue().getAsJsonObject().get("texture").getAsString();
                    if (slot.equals("#ghost")) {
                        ghosts++;
                    }
                    if (slot.equals("#glass")) {
                        panes++;
                    }
                }
            }
            for (boolean starting : List.of(false, true)) {
                for (int arrival = -5; arrival <= 15; arrival++) {
                    for (int tick = -5; tick <= 15; tick++) {
                        checkFrame(starting, arrival, tick, ghosts, panes);
                    }
                }
            }
        }
    }

    private static void checkFrame(boolean starting, int arrival, int tick, int ghosts, int panes) {
        boolean animated = (tick >= 0) == starting;
        boolean mesh = (tick < arrival) == starting;
        // Tick -1 was the last animated tick on the way back to the idle model.
        long end = starting ? Long.MIN_VALUE : MachineRenderer.handoverEnd(-1);
        boolean model = animated || MachineRenderer.inHandover(tick, end);
        assertEquals(animated || !starting && tick < 10, model);

        for (double distanceSqr : List.of(4.0, 10_000.0)) {
            // Only the plain printer can change owners. Its window stays clear throughout.
            checkContents(model, mesh ? ghosts : 0, mesh ? panes : 0, distanceSqr, false);
            // A dyed printer keeps the full model on both sides of the lid motion.
            checkContents(true, 0, 0, distanceSqr, true);
        }
    }

    private static void checkContents(
            boolean model, int ghosts, int panes, double distanceSqr, boolean dyed) {
        boolean visible = model || MachineRenderer.needsIdleDraw(false, true);
        var pass = MachineRenderer.insidePass(model, distanceSqr, 48, true);
        if (visible && pass == InsidePass.REST) {
            ghosts++;
        }
        if (model) {
            if (pass == InsidePass.MODEL) {
                ghosts++;
            }
            int colour = MachineDyeTint.glassTint(dyed ? DyeColor.BLUE : null);
            var glass = MachineRenderer.glassPass(WINDOW, colour, null);
            int tint = MachineRenderer.glassPassColour(WINDOW, colour);
            if (MachineRenderer.drawsGlass(glass, tint)) {
                panes++;
            }
        }
        assertEquals(1, ghosts);
        assertEquals(dyed ? 1 : 0, panes);
    }
}
