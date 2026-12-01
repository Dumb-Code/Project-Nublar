/**
 * The GameTest-only test machine of the shared machine framework (T7) and the framework's
 * GameTests. {@code TestMachine} holds its definition, {@code TestMachineInit} registers it and
 * {@code TestMachineBlockEntity} is its master block entity. It uses vanilla art only (the iron
 * block texture, a hand-written two-cube geo model) and is in no creative tab.
 * <p>
 * {@code MachineFrameworkGameTests} holds the test bodies; {@code GameTestInit} registers them and
 * {@code ModGameTestProvider} writes their test instances, as for the tests of the parent package.
 */
package net.dumbcode.projectnublar.gametest.machine;
