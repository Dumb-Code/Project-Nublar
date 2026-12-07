/**
 * The pure rules of the machine framework: plain values and functions with no world access, so
 * unit tests check them without a game.
 * <ul>
 *   <li>{@code MachineIssue}: the issue mask bits and the fault order (D414).</li>
 *   <li>{@code MachineProgress}: progress as a per-mille fraction, which fits the 16-bit
 *       {@code ContainerData} values.</li>
 *   <li>{@code RunCost}: the extra energy that a faster upgrade tier costs.</li>
 *   <li>{@code RunClock}: a run's progress worked out from game time, for the client's progress
 *       bars and for code-driven machine animation.</li>
 *   <li>{@code DoorSwing}: the door angle and whether it moves, from the screen-open flag,
 *       the flip time, the angle at the flip and the current game time.</li>
 *   <li>{@code MachineAssembly}: the order in which a player places a machine's parts.</li>
 *   <li>{@code EnergySync}: when a stored energy value that a client shows syncs.</li>
 * </ul>
 * This package never imports {@code net.dumbcode.projectnublar.machine}.
 */
package net.dumbcode.projectnublar.machine.rule;
