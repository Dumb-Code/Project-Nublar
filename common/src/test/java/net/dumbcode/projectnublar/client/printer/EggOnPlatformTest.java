package net.dumbcode.projectnublar.client.printer;

import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.GHOST;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.NONE;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.PRINTED;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.baseYPx;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.drawing;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.HandOverTest;
import net.dumbcode.projectnublar.client.machine.StatusDisplay;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The platform shows at most one egg and keeps its base on the moving panel. */
final class EggOnPlatformTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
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
    void theGhostKindDrawsTheGhostAndNoCutEgg() {
        assertEquals(GHOST, drawing(EggShow.GHOST, 0, true));
        assertEquals(GHOST, drawing(EggShow.GHOST, 4.5F, true));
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
        assertEquals(3.375F, baseYPx(0.125F));
        assertEquals(3F, baseYPx(0.5F));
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
