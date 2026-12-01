/**
 * The client side of the shared machine framework. Both loaders' client set-up call
 * {@code MachineClientHooks.register()}, which hooks this package into the common block entity
 * ({@code MachineBlockEntity.setClientSyncListener}), so common code names no client class. Today
 * it holds the work loop sound ({@code MachineLoopSound}). Every class here runs on the client
 * thread only.
 */
package net.dumbcode.projectnublar.client.machine;
