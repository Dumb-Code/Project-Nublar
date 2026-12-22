package net.dumbcode.projectnublar.client.printer;

import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.GHOST;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.NONE;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.Drawing.PRINTED;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.baseYPx;
import static net.dumbcode.projectnublar.client.printer.EggOnPlatform.drawing;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.dumbcode.projectnublar.printer.rule.EggShow;
import org.junit.jupiter.api.Test;

/** The platform shows at most one egg and keeps its base on the moving panel. */
final class EggOnPlatformTest {
    @Test
    void aPrintingKindDrawsTheCutEgg() {
        assertEquals(PRINTED, drawing(EggShow.PRINTING, 0.015625F, true, true));
        assertEquals(PRINTED, drawing(EggShow.PRINTING, 4.5F, true, false));
    }

    @Test
    void aCutOfZeroDrawsNothing() {
        assertEquals(NONE, drawing(EggShow.PRINTING, 0, true, true));
    }

    @Test
    void aReadyKindDrawsTheWholeEgg() {
        assertEquals(PRINTED, drawing(EggShow.PRINTING, 12.6F, true, true));
        assertEquals(PRINTED, drawing(EggShow.READY, 12.6F, true, true));
        assertEquals(PRINTED, drawing(EggShow.READY, 12.6F, true, false));
    }

    @Test
    void theGhostKindDrawsTheGhostAndNoCutEgg() {
        assertEquals(GHOST, drawing(EggShow.GHOST, 0, true, true));
        assertEquals(GHOST, drawing(EggShow.GHOST, 4.5F, true, true));
    }

    @Test
    void theGhostIsDrawnOnlyWhileAnimatedIsTrue() {
        assertEquals(GHOST, drawing(EggShow.GHOST, 0, true, true));
        assertEquals(NONE, drawing(EggShow.GHOST, 0, true, false));
    }

    @Test
    void noKindDrawsNothing() {
        assertEquals(NONE, drawing(EggShow.NONE, 0, true, true));
        assertEquals(NONE, drawing(EggShow.NONE, 12.6F, true, true));
    }

    @Test
    void anUnfinishedPrinterDrawsNoEgg() {
        assertEquals(NONE, drawing(EggShow.PRINTING, 4.5F, false, true));
        assertEquals(NONE, drawing(EggShow.READY, 12.6F, false, true));
        assertEquals(NONE, drawing(EggShow.GHOST, 0, false, true));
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
