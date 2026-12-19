/**
 * The pure rules of the Sequencer: plain values and functions with no world access, so unit tests
 * check them without a game.
 *
 * <ul>
 *   <li>{@code SequenceRun}: the run time of a drive and the power draw of a run.
 *   <li>{@code SynthesisRun}: what a synthesis run uses, and what fits into a tank.
 *   <li>{@code SynthesisBlock}: the reasons why a synthesis cannot start or waits.
 *   <li>{@code LeftoverRule}: whether the leftover slot can take the empty tube or syringe.
 * </ul>
 */
package net.dumbcode.projectnublar.sequencer.rule;
