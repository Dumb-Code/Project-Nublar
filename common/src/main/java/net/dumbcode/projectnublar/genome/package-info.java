/**
 * The pure rules of gene editing that the Sequencer's Edit tab and the server share: {@code
 * EditRules} decides what a drive allows. The rules read the genome and drive types of {@code
 * api.dinosaur} and the editing values of {@code config} ({@code EditGates}, {@code
 * RiskCoefficients}), and no game state, so a unit test needs no world and no loaded config file.
 * The two value records live in {@code config}: that package is on a package cycle, and a
 * dependency from it to this package would put this package on the cycle too.
 */
package net.dumbcode.projectnublar.genome;
