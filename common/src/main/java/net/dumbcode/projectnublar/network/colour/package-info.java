/**
 * The server's answer to the colour buttons of the Sequencer's Edit tab (F1.5 Task 11). The
 * Sequencer's menu takes a press through the vanilla menu button route and hands it to a hook
 * ({@code SequencerMenu.setColourButtons}); each loader's common set-up sets that hook to {@code
 * SequencerColourButtons.press}. The same set-up hands {@code EditRefusals} to the refusal hooks of
 * the edit packet and of "Save preset" ({@code RefusalAnswer}, F1.5 Task 20). No class of the
 * common module names this package, so its classes may name the menu, the species records and the
 * payloads without closing a package cycle.
 */
package net.dumbcode.projectnublar.network.colour;
