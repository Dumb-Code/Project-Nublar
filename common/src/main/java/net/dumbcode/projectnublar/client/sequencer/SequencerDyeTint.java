package net.dumbcode.projectnublar.client.sequencer;

import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.block.entity.SequencerDyeCache;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

/**
 * The dye colour of a Sequencer's dye faces (F1.4 Task 9), as the first block tint of its master
 * block and as the colour of the renderer's tint layer ({@link #tint}). The dye mask ({@code
 * textures/block/sequencer_dye_mask.png}) holds the black parts of the texture as light greys; the
 * game multiplies it by this colour, as it dyes a sheep's wool.
 *
 * <ul>
 *   <li>A Sequencer with no colour gets a colour with no alpha: the idle block models force the dye
 *       mask translucent, so their dye faces draw nothing, and the renderer draws no tint layer.
 *   <li>With power the dye shows its own colour ({@code DyeColor.getTextureDiffuseColor}).
 *   <li>Without power (the unlit idle model and the renderer's dark texture) it shows that colour
 *       times {@link #UNLIT_SHADE}, the shade of the housing in the dark texture, so the dye goes
 *       dark with the rest of the machine.
 * </ul>
 *
 * <p>The block tint reads the colour from a {@link SequencerDyeCache} by the master's position,
 * never from the block entity, because the game asks it on a section build thread. It is no tint of
 * the Sequencer's breaking and walking particles. Thread-safe: it keeps only the cache.
 */
public final class SequencerDyeTint implements BlockTintSource {
    /**
     * How much darker the dye shows without power: {@code BODY} of {@code
     * tools/machine-looks/sequencer_looks.py}, the housing's shade in the dark texture. A guess
     * until the lead's check in game, as that value is.
     */
    static final float UNLIT_SHADE = 0.78F;

    /** The colour of no dye: no alpha, so a dye face draws nothing. */
    private static final int NO_DYE = 0;

    /** The colour that leaves a particle as the texture draws it. */
    private static final int WHITE = -1;

    /** The one block state value that changes the tint: power. */
    private static final Set<Property<?>> RELEVANT_PROPERTIES = Set.of(MachineBlock.POWERED);

    private final SequencerDyeCache cache;

    /**
     * Makes the block tint of the Sequencer's master block.
     *
     * @param cache the dye colours by master position; the game passes {@link
     *     SequencerDyeCache#client()}
     */
    public SequencerDyeTint(SequencerDyeCache cache) {
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    /**
     * Returns the colour of the dye faces: 0 (no alpha) for no colour, the dye's opaque colour, or
     * that colour times {@link #UNLIT_SHADE} without power.
     *
     * @param colour the Sequencer's dye colour, or null for none
     * @param unlit whether the Sequencer shows its unlit look (no power, or dark)
     * @return the colour, ARGB
     */
    public static int tint(@Nullable DyeColor colour, boolean unlit) {
        if (colour == null) {
            return NO_DYE;
        }
        int lit = ARGB.opaque(colour.getTextureDiffuseColor());
        return unlit ? ARGB.scaleRGB(lit, UNLIT_SHADE) : lit;
    }

    /** Returns no dye: a Sequencer drawn with no level shows its texture. */
    @Override
    public int color(BlockState state) {
        return NO_DYE;
    }

    /**
     * Returns the colour of the Sequencer whose master cell is at the position, unlit when the
     * master's block state has {@code POWERED} false.
     */
    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        boolean powered = state.getValueOrElse(MachineBlock.POWERED, Boolean.TRUE);
        return tint(this.cache.colour(pos), !powered);
    }

    /** Returns white: the particles keep the texture's colours. */
    @Override
    public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return WHITE;
    }

    /** Returns {@code POWERED}, the one block state value that changes the tint. */
    @Override
    public Set<Property<?>> relevantProperties() {
        return RELEVANT_PROPERTIES;
    }
}
