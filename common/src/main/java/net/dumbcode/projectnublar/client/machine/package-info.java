/**
 * The client side of the shared machine framework. Both loaders' client set-up call
 * {@code MachineClientHooks.register()}, which hooks this package into the common block entity
 * ({@code MachineBlockEntity.setClientSyncListener}), so common code names no client class.
 * {@link WorkLoops} tracks machine and generator sounds. Each {@link WorkLoopSound} fades
 * as work starts and stops. The Advanced Generator's pitch follows the load on its power line.
 * The package also holds the renderer base ({@code MachineRenderer}), with a machine's looks
 * ({@code MachineLook}) and its render box ({@code MachineRenderBounds}), the ids of the
 * shared status sprites ({@code MachineSprites}), and the screen base ({@code MachineScreen})
 * with the status bar, labels that fit and the linked-machine tabs. It hands tab lists from the
 * server to the open machine menu ({@code MachineMenu.setClientTabsListener}). The renderer base
 * also draws each near machine's status panel ({@code StatusDisplay}, cut with
 * {@code WorldNineSlice}), which the status display key ({@code MachineKeys}) switches.
 * <p>For a machine moving onto the framework, extend {@link MachineScreen} for its menu and
 * supply the machine-specific layout and content. Extend {@link MachineRenderer} and give it a
 * {@link MachineLook} with the GeckoLib model, normal texture, optional dark texture and
 * optional glow mask. The renderer draws the mask as a full-bright layer on an assembled,
 * powered machine outside the dark state. A machine with a {@link ScreenState} fades the mask
 * with the power motion. Override {@code glowBrightness()} to vary its brightness.
 * <p>To change a light shade, supply the lit and dark files through {@code shadeOverlays()}.
 * Return one complete mask for the chosen shade from {@code glowMask()}. For glass, give
 * {@code glassMask()} opaque pixels on both faces of each pane. Only the front side of each
 * face draws. {@code glassColour()} sets the opacity. Glass draws after all five screen orders
 * and writes no depth. Translucent items draw later and stay visible through the pane.
 * <p>Eggs stay visible through the Incubator dome. Clear the dome pixels in the base textures and
 * supply them separately through {@code seeThroughTexture()}. The glass pass draws that texture
 * in white while the glass has no dye. When the glass has dye, the pass draws the dyed mask.
 * {@code glintTexture()} supplies the highlights in the next pass. {@code glintColour(machine)}
 * sets their colour and opacity.
 * Use {@code submitInside()} for an item inside the machine, even without screens. See-through
 * geometry that belongs behind the glass goes to {@code INSIDE_ORDER} instead of an item draw.
 * <p>For the idle model, {@link MachineDyeTint} colours the body and glass and shows a light
 * overlay only when the body dye matches. The block model puts these overlays above the glow.
 * <p>For in-world displays, supply a {@link ScreenState} through {@code createScreenState()}.
 * It uses the synced power edge for the housing fade, display squeeze and meter load. It also
 * tracks the pulse and steers progress or level meters to their targets. Supply a lights-off
 * base with {@code lightsOffTexture()} so the glow can fade over unlit pixels. Use
 * {@code submitScreenLayer()} to draw after the glow. {@link ScreenLayer} locates model faces
 * and draws colour, textures, meters and squeezed pictures on them.
 * For a machine with a static look, supply the block model for the non-{@code ANIMATED} state, with
 * {@code "ambientocclusion": false} and the default face shade, so the game lights it as the
 * renderer lights the GeckoLib model ({@code BlockFaceLighting}), and use the model's visible
 * bounds for the render box. Register
 * the screen for the menu type and the renderer for the master block entity type on both loaders.
 * Use {@code TestMachineScreen} and {@code TestMachineRenderer} as examples.
 * <p>Renderers run on the client thread. Section builds can also read {@link MachineDyeTint}.
 */
package net.dumbcode.projectnublar.client.machine;
