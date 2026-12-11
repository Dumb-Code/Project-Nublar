package net.dumbcode.projectnublar.client.sequencer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.SequencerDyeCache;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The dye colour that the Sequencer's dye faces take (F1.4 Task 9), in the renderer's tint layer
 * and in the block tint of the idle block model: none for a Sequencer with no colour, the dye's
 * colour with power, and that colour darker without power, as the dark texture darkens the housing.
 */
class SequencerDyeTintTest {
    private static final BlockPos MASTER = new BlockPos(4, -60, 0);

    /**
     * The shade of the housing in the dark texture (D540): 30 % of the full step of {@code BODY}
     * 0.78 of {@code sequencer_looks.py}, so 1 - 0.3 * 0.22.
     */
    private static final float HOUSING_SHADE = 0.934F;

    private static final boolean LIT = false;
    private static final boolean UNLIT = true;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * A Sequencer with no colour gives a colour with no alpha: the forced-translucent dye faces of
     * the idle model draw nothing, and the renderer draws no tint layer ({@code NO_TINT} is 0).
     */
    @Test
    void noColourDrawsNothing() {
        assertEquals(0, SequencerDyeTint.tint(null, LIT));
        assertEquals(0, SequencerDyeTint.tint(null, UNLIT));
    }

    /** With power each dye shows its own colour, opaque, as vanilla dyes wool and leather. */
    @Test
    void withPowerEachDyeShowsItsColour() {
        for (DyeColor colour : DyeColor.values()) {
            assertEquals(
                    ARGB.opaque(colour.getTextureDiffuseColor()),
                    SequencerDyeTint.tint(colour, LIT),
                    colour.getName());
        }
    }

    /** Without power the dye is darker by the housing's shade, and still opaque. */
    @Test
    void withoutPowerTheDyeIsDarkerByTheHousingShade() {
        for (DyeColor colour : DyeColor.values()) {
            int lit = SequencerDyeTint.tint(colour, LIT);
            int unlit = SequencerDyeTint.tint(colour, UNLIT);
            assertEquals(ARGB.scaleRGB(lit, HOUSING_SHADE), unlit, colour.getName());
            assertEquals(0xFF, ARGB.alpha(unlit), colour.getName());
        }
    }

    /**
     * The block tint reads the colour of the Sequencer at the position from the cache, and a block
     * state with no {@code powered} value counts as powered.
     */
    @Test
    void theBlockTintReadsTheCache() {
        SequencerDyeCache cache = new SequencerDyeCache();
        SequencerDyeTint tint = new SequencerDyeTint(cache);
        BlockState state = Blocks.STONE.defaultBlockState();

        assertEquals(0, tint.colorInWorld(state, null, MASTER), "no colour yet");
        cache.put(MASTER, DyeColor.CYAN);
        assertEquals(
                SequencerDyeTint.tint(DyeColor.CYAN, LIT),
                tint.colorInWorld(state, null, MASTER.mutable()));
        assertEquals(0, tint.color(state), "a Sequencer drawn with no level shows no dye");
    }

    /**
     * The dye is no tint of the Sequencer's breaking and walking particles: they keep the colours
     * of the texture, also with no colour (a 0 there would turn them black).
     */
    @Test
    void particlesKeepTheTexture() {
        SequencerDyeCache cache = new SequencerDyeCache();
        SequencerDyeTint tint = new SequencerDyeTint(cache);
        cache.put(MASTER, DyeColor.RED);
        BlockState state = Blocks.STONE.defaultBlockState();

        assertEquals(-1, tint.colorAsTerrainParticle(state, null, MASTER));
        assertEquals(-1, tint.colorAsTerrainParticle(state, null, MASTER.above()));
    }

    /** The tint follows the power value of the master's block state, so it says so. */
    @Test
    void thePowerValueIsTheTintsOnlyBlockStateInput() {
        SequencerDyeTint tint = new SequencerDyeTint(new SequencerDyeCache());

        assertEquals(1, tint.relevantProperties().size());
        assertTrue(tint.relevantProperties().contains(MachineBlock.POWERED));
    }
}
