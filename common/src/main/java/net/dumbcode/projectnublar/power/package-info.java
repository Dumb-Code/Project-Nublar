/**
 * The power networks of lab power (F1.11): {@code PowerNetworkManager}, one per server level,
 * builds and keeps the {@code PowerNetwork}s, the connected groups of conduits and generators with
 * the machines and other energy blocks that they touch; {@code PowerMembers} says which blocks
 * belong.
 *
 * <p>This package may depend on any package of the mod, but no block, block entity, machine or
 * registry class depends on it: they reach it only through {@code power.api}, whose handler the
 * NeoForge and Fabric entry points install at start-up with the manager's level tick. So this
 * package closes no package cycle. The pure rules are in {@code power.rule}.
 */
package net.dumbcode.projectnublar.power;
