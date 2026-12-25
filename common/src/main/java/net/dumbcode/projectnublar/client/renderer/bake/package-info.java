/**
 * Lays every layer of one look into one skin: what makes two animals share a skin ({@code
 * BakeKey}), how the texels are laid ({@code LayerCompositor}), and which skins are kept ({@code
 * BakeCache}). {@code DrawnSkin} is what one animal remembers of its skin. {@code SkinBaker} makes
 * the skins of the running client, from the layer files in {@code LayerSources}, into the textures
 * of {@code SkinSlots}.
 *
 * <p>A leaf package: its classes name the JDK, the game, {@code client.renderer.mask} and {@code
 * client.renderer.detail} only, so every package may name them. {@code BakeKey}, {@code DrawnSkin}
 * and what they hold name no client class of the game: the animal has them on both sides.
 */
package net.dumbcode.projectnublar.client.renderer.bake;
