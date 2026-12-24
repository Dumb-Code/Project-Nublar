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

    /**
     * Returns how far in blocks a herd animal notices a newcomer of its herd ({@code
     * attention.newcomer_radius}).
     */
    public static double newcomerRadius() {
        return NublarConfig.species().newcomerRadius();
    }

    /**
     * Returns the most newcomers of one event that an animal looks for; 0 turns the looks off
     * ({@code attention.newcomer_scan_max}).
     */
    public static int newcomerScanMax() {
        return NublarConfig.species().newcomerScanMax();
    }

    /**
     * Returns how far in blocks a young animal looks for a companion ({@code
     * companion.pick_radius}).
     */
    public static double companionPickRadius() {
        return NublarConfig.species().companionPickRadius();
    }

    /**
     * Returns the distance in blocks up to which two companions count as together ({@code
     * companion.together_radius}).
     */
    public static double companionTogetherRadius() {
        return NublarConfig.species().companionTogetherRadius();
    }

    /**
     * Returns the most animals near it that a young animal checks in one search for a companion
     * ({@code companion.pick_candidates}).
     */
    public static int companionPickCandidates() {
        return NublarConfig.species().companionPickCandidates();
    }

    /**
     * Returns the ticks between two searches of a young animal for a companion ({@code
     * companion.pick_interval_ticks}).
     */
    public static int companionPickIntervalTicks() {
        return NublarConfig.species().companionPickIntervalTicks();
    }

    /**
     * Returns the ticks apart after which two companions are no longer companions ({@code
     * companion.apart_ticks}).
     */
    public static int companionApartTicks() {
        return NublarConfig.species().companionApartTicks();
    }
}
