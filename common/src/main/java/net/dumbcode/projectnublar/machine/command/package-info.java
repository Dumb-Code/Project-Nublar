/**
 * The tester commands of the shared machine framework ({@code /projectnublar machine}, T11). It
 * sits apart from {@code net.dumbcode.projectnublar.machine} because its {@code kit} names the
 * mod's upgrade items ({@code ItemInit}), and the registry package already depends on the
 * machine package; nothing in the machine package refers to this package. Each loader registers
 * the commands from its command registration event.
 */
package net.dumbcode.projectnublar.machine.command;
