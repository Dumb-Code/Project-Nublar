package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.FencePower;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects.JumpRule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

/**
 * The one jump rule (F2.1, D754; F2.2): how high an animal can jump now, by its species, its size
 * and its jump gene (D575). The path search, the take-off and the move control all ask {@link
 * #riseBlocks(Dinosaur)}, so none of them plans or refuses what another one does not. It also reads
 * the config and the electric fence, so that the path search needs none of theirs.
 */
public final class JumpRules {
    /**
     * The highest rise of a species with {@code two_block_jump} and no raised jump gene, in blocks
     * (D754).
     */
    public static final double ORDINARY_RISE_BLOCKS = 2;

    private JumpRules() {
        throw new AssertionError("No JumpRules instances");
    }

    /**
     * Returns how high an animal can jump now, in blocks: 0 for one that rides and for a species
     * that does not jump. Its needs, its calm and the power of a fence change nothing. A rise that
     * is no higher than its step is no jump.
     *
     * @param animal the animal, on the server
     * @return the rise; NaN for an animal with no size yet
     */
    public static double riseBlocks(Dinosaur animal) {
        if (animal.isPassenger()) {
            return 0;
        }
        return riseBlocks(
                animal.getSpeciesData().movement(),
                BodyMass.sizeRatio(animal),
                animal.geneFactors().jumpPercent(),
                JumpRule.of(NublarConfig.editing()));
    }

    /**
     * Returns how high an animal can jump, in blocks. With {@code two_block_jump} it is 2 for an
     * adult and less for a smaller animal. A raised jump gene gives its own height, which shrinks
     * with the size too and is never above the highest jump of the server file, to a species with
     * {@code jumps_with_gene}. The higher one counts.
     *
     * @param movement the movement block of the species
     * @param sizeRatio the size of the animal against an adult of its species
     * @param jumpPercent the percent of its jump gene, without the roll of the hatch ({@link
     *     GeneFactors#jumpPercent}); a gene that is not above 0 is not raised
     * @param rule the jump numbers of the server file
     * @return the rise, 0 for none; NaN for a size that is not a number
     */
    public static double riseBlocks(
            SpeciesData.Movement movement, double sizeRatio, double jumpPercent, JumpRule rule) {
        double rise =
                movement.twoBlockJump()
                        ? Math.min(ORDINARY_RISE_BLOCKS, ORDINARY_RISE_BLOCKS * sizeRatio)
                        : 0;
        if (!movement.jumpsWithGene() || jumpPercent <= 0) {
            return rise;
        }
        double height = rule.height(GeneFactors.factorOf(jumpPercent, 1));
        return Math.max(rise, Math.min(rule.maxHeight(), height * sizeRatio));
    }

    /** Returns the shortest time from the start of a jump to the next one, in ticks. */
    public static int gapTicks() {
        return NublarConfig.species().jumpGapTicks();
    }

    /**
     * Whether a block is a post or a wire of an electric fence with power.
     *
     * @param level the blocks
     * @param pos the place of the block
     */
    public static boolean isPoweredFence(BlockGetter level, BlockPos pos) {
        return FencePower.isPowered(level, pos);
    }
}
