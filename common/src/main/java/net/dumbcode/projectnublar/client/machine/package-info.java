/**
 * The client side of the shared machine framework. Both loaders' client set-up call
 * {@code MachineClientHooks.register()}, which hooks this package into the common block entity
 * ({@code MachineBlockEntity.setClientSyncListener}), so common code names no client class. It
 * holds the work loop sound ({@code MachineLoopSound}) and the renderer base
 * ({@code MachineRenderer}), with a machine's looks ({@code MachineLook}) and its render box
 * ({@code MachineRenderBounds}), and the ids of the shared status sprites
 * ({@code MachineSprites}). Each machine's renderer extends the base, and each loader's client
 * set-up registers it. Every class here runs on the client thread only.
 */
package net.dumbcode.projectnublar.client.machine;
