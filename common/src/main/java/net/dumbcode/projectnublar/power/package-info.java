/**
 * The server-side power networks of lab power (F1.11). One {@link PowerNetworkManager} per level
 * builds the networks from connected conduits and generators. A network feeds the endpoints that
 * its conductors touch. A machine can connect through any cell and receives energy at its master.
 *
 * <p>{@link net.dumbcode.projectnublar.power.api.PowerLine} reports the combined state. One live
 * line gives {@code LIT}. A cable alone gives {@code DARK}. The manager reports {@code NONE} only
 * after it can check every cell for a connection. It checks a missing neighbour again at the
 * heartbeat. A line in grid memory keeps its last state and sends no update.
 *
 * <p>Networks that share a lab machine are one line. The manager keeps and saves a {@link
 * net.dumbcode.projectnublar.power.LineRecord} for each line with a generator, so that the line
 * still knows its generators, its lab machines and what its other users drew while a part of it is
 * not loaded. Nothing else of a network is saved. Before each tick of the level the manager gives
 * the line its verdict, and a generator or a lab machine does only a tick that its line allowed
 * ({@code AwayMember.allowTick}). A line that was away replays the ticks that it owes. This is
 * still switched off in play.
 *
 * <p>This package may use other common mod packages. Blocks, block entities and machines use only
 * the leaf contracts in {@code power.api}: {@code PowerHooks} for membership and draw or supply
 * changes, {@code PowerSource} for generators, and {@code PowerConsumer} for rated endpoints. This
 * direction keeps these packages free of new dependency cycles. The pure rules are in {@code
 * power.rule}.
 *
 * <p>The Fabric and NeoForge entry points install the hook handler with {@code
 * PowerNetworkManager.installHooks()}. They set the linked-machine lookup with {@code
 * MachineNetworks.setLookup}. The loaders connect the manager to the start and the end of each
 * server level tick. The entry points also register the power GameTests through {@code
 * PowerTestInit}.
 */
package net.dumbcode.projectnublar.power;
