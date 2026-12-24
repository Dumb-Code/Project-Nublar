package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * "Save preset" of the colour control (F1.5b Task 16, D927): each save has its own number, and its
 * wait ends at the server's answer to that number, also when the server stored other colours than
 * the ones sent. A horse stands in for a dinosaur of its own set.
 */
class PresetSaveTest {
    private static final int MENU_ID = 7;
    private static final VariantLayer BASE = VariantLayer.ownSet("base");

    private static final BaseSpecies SPECIES =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(new BaseSpecies.ColourLayer(BASE, null)));

    private final PresetSave save = new PresetSave();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void dropTheView() {
        EditView.clear();
    }

    @Test
    void aSaveEndsAtItsAnswer() {
        SaveColourPresetPacket packet = this.save.start(MENU_ID, coloured());
        assertNotNull(packet);
        assertTrue(this.save.isWaiting());

        assertEquals(PresetSave.SAVED, this.save.answered(packet.request(), EditVerdict.OK));

        assertFalse(this.save.isWaiting());
        assertEquals(MENU_ID, packet.containerId());
        assertSame(EntityTypes.HORSE, packet.base(), "the dinosaur that the page shows");
        assertEquals(EditView.NO_VERSION, packet.viewVersion(), "a save with no view");
    }

    /** The drive never holds the sent colours: only the answer ends the wait. */
    @Test
    void aSecondSaveStartsAfterASaveThatTheServerChanged() {
        SaveColourPresetPacket first = this.save.start(MENU_ID, coloured());
        assertNotNull(first);
        assertNull(this.save.start(MENU_ID, coloured()), "a second save went out at once");

        this.save.answered(first.request(), EditVerdict.OK);
        SaveColourPresetPacket second = this.save.start(MENU_ID, coloured());

        assertNotNull(second, "the second save waits for a preset that never lands");
        assertNotEquals(first.request(), second.request(), "two saves have one number");
    }

    @Test
    void anAnswerOfAnotherNumberKeepsTheWait() {
        SaveColourPresetPacket packet = this.save.start(MENU_ID, coloured());
        assertNotNull(packet);

        assertNull(this.save.answered(packet.request() + 1, EditVerdict.OK));
        assertNull(this.save.answered(packet.request() + 1, EditVerdict.COLOUR_LOCKED));

        assertTrue(this.save.isWaiting());
    }

    @Test
    void aRefusalShowsItsReason() {
        SaveColourPresetPacket packet = this.save.start(MENU_ID, coloured());
        assertNotNull(packet);

        assertEquals(
                ColourRules.refusal(EditVerdict.STALE_VIEW),
                this.save.answered(packet.request(), EditVerdict.STALE_VIEW));

        assertFalse(this.save.isWaiting());
        assertNull(this.save.answered(packet.request(), EditVerdict.STALE_VIEW));
    }

    /** The model of a horse genome with a green base layer. */
    private static EditModel coloured() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(100);
        return EditModel.of(
                genome.withLayerColours(Map.of(BASE, LayerColour.of(0x3A5F2B))),
                new EditModel.Sources(
                        DriveData.EMPTY,
                        GeneTable.current(),
                        EditGates.DEFAULTS,
                        RiskCoefficients.DEFAULTS,
                        SPECIES,
                        type -> ColourSwatch.WHITE));
    }
}
