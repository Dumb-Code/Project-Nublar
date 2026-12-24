/**
 * Fabric hooks for vanilla item pickup, the tracking range of each species ({@code
 * EntityTypeTrackingMixin}), the client language load, the first synced data of an animal on a
 * client ({@code ClientPacketListenerMixin}), the selected item's name colour above the hotbar
 * ({@code HudMixin}), the server's check of a park vehicle's moves ({@code VehicleMovePacketMixin})
 * and what its riders pick up ({@code VehicleItemPickupMixin}).
 *
 * <p>Seven client hooks belong to the riders of a park vehicle: the camera ({@code CameraMixin}),
 * the wider view in a boost ({@code AbstractClientPlayerMixin}), no empty hand of the game over the
 * steering wheel ({@code ItemInHandRendererMixin}), the drawn rider, who tilts with the seat and
 * holds the wheel ({@code AvatarRendererMixin}, {@code LivingEntityRendererMixin}, {@code
 * HumanoidModelMixin}), and his upright figure in the inventory ({@code InventoryScreenMixin}).
 *
 * <p>{@code SectionCompileCountMixin} is for the client GameTests only: it counts how often the
 * game builds a chunk section for drawing. In play it changes nothing.
 */
package net.dumbcode.projectnublar.mixin;
