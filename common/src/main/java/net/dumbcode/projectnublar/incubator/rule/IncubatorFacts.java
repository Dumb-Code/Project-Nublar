package net.dumbcode.projectnublar.incubator.rule;

/**
 * What the rules read of one Incubator.
 *
 * @param unincubated the unincubated eggs on the bed
 * @param incubated the incubated eggs on the bed
 * @param dead the Cracked Artificial Eggs on the bed
 * @param taskRuns whether at least one egg incubates now
 * @param gauge the units of plant matter in the gauge
 * @param plantInSlot the items in the plant matter slot
 */
public record IncubatorFacts(
        int unincubated, int incubated, int dead, boolean taskRuns, int gauge, int plantInSlot) {}
