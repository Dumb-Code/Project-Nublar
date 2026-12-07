/**
 * The Sequencer screen: the frame ({@code SequencerScreen}) and the pages it hosts ({@code
 * SequencerPage}). The frame draws the art of {@code gui/sequencer.png}, the turning rings and the
 * "PN" logo, the three tabs with the sliding line under the chosen one, and the wide or narrow
 * frame; the framework's {@code MachineScreen} adds the status bar, the warning tab and the
 * linked-machine tabs. The pages are the Sequence, Edit and Synthesis tabs. The Edit and Synthesis
 * pages and the Isolated view of the Sequence page are the code of the screen before the framework,
 * cut out with no change, until F1.5, F1.6 and Task 18 rebuild them.
 *
 * <p>Only each loader's client set-up names this package, so no common class depends on it ({@code
 * ArchitectureTest}: the pages use the widget package, which the common client code reaches) and a
 * server never loads it. Client thread only.
 */
package net.dumbcode.projectnublar.client.sequencer.screen;
