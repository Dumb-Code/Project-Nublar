/**
 * Species data, drive contents, genomes and the rules for editing and hatching them.
 *
 * <p>{@link net.dumbcode.projectnublar.api.dinosaur.EditRules} checks a proposed genome against
 * the drive and species. The Sequencer screen and server use the same rules.
 * {@link net.dumbcode.projectnublar.api.dinosaur.GeneValues} combines donor effects, edits and
 * trade-offs for the screen and the animal's stat rebuild.
 *
 * <p>{@link net.dumbcode.projectnublar.api.dinosaur.CloneRoll} gives each hatchling its own
 * variation. The server's {@link net.dumbcode.projectnublar.api.dinosaur.HatchLedger} holds
 * counts by drive ID until the Sequencer collects them.
 */
package net.dumbcode.projectnublar.api.dinosaur;
