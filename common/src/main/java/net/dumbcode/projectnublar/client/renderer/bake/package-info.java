/**
 * The rules that lay every layer of one look into one skin: what makes two animals share a skin
 * ({@code BakeKey}), how the texels are laid ({@code LayerCompositor}), and which skins are kept
 * ({@code BakeCache}). {@code DrawnSkin} is what one animal remembers of its skin.
 *
 * <p>A leaf package: its classes name the JDK, the game's libraries, {@code client.renderer.mask}
 * and {@code client.renderer.detail} only, so every package may name them.
 */
package net.dumbcode.projectnublar.client.renderer.bake;
