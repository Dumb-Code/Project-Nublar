/**
 * Fabric hooks for vanilla item pickup, the tracking range of each species
 * ({@code EntityTypeTrackingMixin}), the shape of leaves for a dinosaur ({@code LeavesBlockMixin}),
 * the changed blocks of a level ({@code ServerLevelBlockChangeMixin}), the client language load, the first synced data of an animal
 * on a client ({@code ClientPacketListenerMixin}), the selected item's name colour above the hotbar
 * ({@code HudMixin}), the frame count with the dinosaur skins ({@code MinecraftMixin}), the
 * server's check of a park vehicle's moves ({@code VehicleMovePacketMixin}), what its riders pick
 * up ({@code VehicleItemPickupMixin}), where they stand after getting out in a portal
 * ({@code VehicleDismountMixin}) and the roof that stops a spear ({@code VehicleStabMixin}).
 *
 * <p>{@code WeatherRoofMixin} and {@code ClientLevelMixin} keep rain and snow out of a vehicle with
 * a closed roof.
 *
 * <p>Seven client hooks belong to the riders of a park vehicle: the camera ({@code CameraMixin}),
 * the wider view in a boost ({@code AbstractClientPlayerMixin}), no empty hand of the game over the
 * steering wheel ({@code ItemInHandRendererMixin}), the drawn rider, who tilts with the seat and
 * holds the wheel ({@code AvatarRendererMixin}, {@code LivingEntityRendererMixin}, {@code
 * HumanoidModelMixin}), and his upright figure in the inventory ({@code InventoryScreenMixin}).
 *
 * <p>{@code LocalPlayerAimMixin} lets the crosshair find a park vehicle where it is drawn, on a
 * slope and on a wheel, and {@code MinecraftAimMixin} sends the click there.
 *
 * <p>{@code VehicleLightPacketMixin} keeps the light blocks of the server apart from those of the
 * headlights.
 *
 * <p>{@code SectionCompileCountMixin} is for the client GameTests only: it counts how often the
 * game builds a chunk section for drawing. In play it changes nothing.
 */
package net.dumbcode.projectnublar.mixin;
