package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;

/**
 * The keys of the server config for the travel of dinosaurs (F2.2), for the herd and path classes,
 * which may not name the config package. Each method gives the value as the config has it now, and
 * the default of its key while no server file is loaded.
 */
public final class TravelKeys {
    private TravelKeys() {
        throw new AssertionError("no instances");
    }

    /** Returns the number of loads and reloads of the rules so far ({@link RuleReloads#count}). */
    public static int ruleLoads() {
        return RuleReloads.count();
    }

    /**
     * Returns the most path searches of all dinosaurs of one level in one tick ({@code
     * ai.path_budget_per_tick}).
     */
    public static int pathBudgetPerTick() {
        return NublarConfig.species().pathBudgetPerTick();
    }

    /**
     * Returns how near in blocks to the rest of its path a changed block makes an animal ask a new
     * path; 0 turns this off ({@code ai.path.invalidate_range_blocks}).
     */
    public static double pathInvalidateRangeBlocks() {
        return NublarConfig.species().pathInvalidateRangeBlocks();
    }

    /**
     * Returns how many path points ahead an animal looks for an open gate; 0 turns the line-up off
     * ({@code ai.path.gate_lookahead_nodes}).
     */
    public static int pathGateLookaheadNodes() {
        return NublarConfig.species().pathGateLookaheadNodes();
    }

    /**
     * Returns how far in blocks before an open gate an animal starts to line up with it ({@code
     * ai.path.gate_align_blocks}).
     */
    public static double pathGateAlignBlocks() {
        return NublarConfig.species().pathGateAlignBlocks();
    }

    /**
     * Returns how far in blocks beside the middle of an open gate an animal may be to line up with
     * it ({@code ai.path.gate_lateral_blocks}).
     */
    public static double pathGateLateralBlocks() {
        return NublarConfig.species().pathGateLateralBlocks();
    }

    /**
     * Returns how far in blocks the last step against being stuck moves an animal to a free place
     * ({@code ai.stuck.snap_reach_blocks}).
     */
    public static double stuckSnapReachBlocks() {
        return NublarConfig.species().stuckSnapReachBlocks();
    }

    /**
     * Returns the most blocks of ground that the pen check of one level reads in one tick ({@code
     * room.fill_cells_per_tick}).
     */
    public static int roomFillCellsPerTick() {
        return NublarConfig.species().roomFillCellsPerTick();
    }

    /**
     * Returns the least ticks between two checks of a pen that changed ({@code
     * room.refill_gap_ticks}).
     */
    public static int roomRefillGapTicks() {
        return NublarConfig.species().roomRefillGapTicks();
    }
}
