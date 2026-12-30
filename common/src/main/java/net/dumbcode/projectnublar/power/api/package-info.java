/**
 * The small, one-way door between the mod's blocks and the power networks of lab power (F1.11).
 *
 * <ul>
 *   <li>{@code PowerHooks}: where a member block entity says that it loaded or left, where a
 *       machine or a generator says that its draw or supply changed, and where a conduit asks which
 *       neighbours it connects to. The network package installs the handler at start-up.
 *   <li>{@code PowerSource}: what a generator tells its network.
 *   <li>{@code PowerConsumer}: what a block that the network feeds by rated draw tells its network.
 *   <li>{@code PowerKeeper}: how a fence post keeps its charge while its network feeds nobody, and
 *       what its fence spends.
 *   <li>{@code AwayMember}: how a generator or a lab machine waits for its line and gets the work
 *       of the time in which its chunk was away.
 * </ul>
 *
 * <p>This package depends on Minecraft and Java only. The mod's blocks and block entities depend on
 * it, and the network package ({@code net.dumbcode.projectnublar.power}) implements it. So no
 * block, block entity or machine class depends on the network package, and no package cycle forms.
 */
package net.dumbcode.projectnublar.power.api;
