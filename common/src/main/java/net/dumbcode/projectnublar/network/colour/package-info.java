/**
 * The server's answers to the Sequencer's Edit tab (F1.5 Task 11, F1.5b Task 16). The Sequencer's
 * menu takes a colour button press from its payload ({@code ColourButtonPayload}) and hands it to a
 * hook ({@code SequencerMenu.setColourButtons}); each loader's common set-up sets that hook to
 * {@code SequencerColourButtons.press}, the menu's view hook ({@code SequencerMenu.setViewSender})
 * to {@code EditViews.send}, and the answer hooks of the edit packet and of "Save preset" ({@code
 * ServerAnswer}) to {@code EditAnswers}. No class of the common module names this package, so its
 * classes may name the menu, the species records and the payloads without closing a package cycle.
 */
package net.dumbcode.projectnublar.network.colour;
