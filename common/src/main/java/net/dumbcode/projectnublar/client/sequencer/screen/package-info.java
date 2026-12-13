/**
 * {@code SequencerScreen} lays out the wide or narrow frame on open and resize. It draws the rings,
 * logo and the tab indicator. {@code MachineScreen} supplies the status bar, warning tab and
 * linked-machine tabs. Display slots open a shared {@code SlotPopup}.
 *
 * <p>The frame hosts {@code SequencePage}, {@code EditPage} and {@code LegacySynthesisPage}. The
 * Sequence tab's Regular view shows drive entries, the animal card and the helix progress track.
 * Its Isolated view shows genes and their donor progress. In the narrow Sequence layout, a card
 * opens in place of its list. The Edit tab switches between its Basic and Advanced views and reads
 * one {@code EditModel} for the candidate genome, effect rows and risk. Basic sets the DNA mix.
 * Advanced opens the gene controls, Phenotype list and colour window. The 320-pixel frame places
 * the view controls under the tabs and narrows the preview. Resizing keeps the view, pick, open
 * panel and colour try. Apply keeps the try until the server's genome holds its colours. A refusal
 * shows its reason and keeps the try. The Synthesis page reads the stored genome for its risk and
 * gender summary.
 *
 * <p>The Edit page classes share this package with the frame and its scrolling lists. {@code
 * SequencerScreen} and {@code EditPage} refer to each other, so an Edit sub-package would create a
 * cycle that {@code ArchitectureTest} rejects. The pages use shared widgets and motion settings
 * from {@code nublar-gui}.
 *
 * <p>Outside this package, only each loader's client setup and client GameTests name these classes.
 * No common class outside this package depends on it ({@code ArchitectureTest}). A dedicated server
 * never loads it. Client thread only.
 */
package net.dumbcode.projectnublar.client.sequencer.screen;
