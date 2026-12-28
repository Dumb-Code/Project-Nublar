/**
 * The pure rules of lab power (F1.11): plain values and functions with no world access, so unit
 * tests check them without a game.
 *
 * <ul>
 *   <li>{@code FuelBurn}: the energy of a burn, and the burn time that passes while a generator's
 *       chunk is away.
 *   <li>{@code PowerSplit}: how one tick's energy is shared between the endpoints of a network.
 *   <li>{@code OverloadRule}: when a network trips its generators, and when they may start again.
 *   <li>{@code FlickerGuard}: holds a network unpowered when its power flips too often.
 *   <li>{@code LineWait} and {@code SlotCredit}: when a line gets the work of the time that it was
 *       away, and which items count for that work.
 *   <li>{@code PowerBudget}: the budget numbers of the spec, for tests.
 * </ul>
 *
 * This package never imports game classes.
 */
package net.dumbcode.projectnublar.power.rule;
