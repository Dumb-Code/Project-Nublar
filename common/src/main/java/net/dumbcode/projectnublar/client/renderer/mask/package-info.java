/**
 * Which texels and which bones of an animal a texture draws: the sparse texels of a layer file, the
 * bones that a masked pass draws, the eyeshine mask and the patch masks of the pigment looks.
 *
 * <p>Plain maths on int arrays and on the cube faces of a model. A class here names JDK classes,
 * fastutil and the classes of {@code client.renderer.detail} only, so every other package may use
 * it.
 */
package net.dumbcode.projectnublar.client.renderer.mask;
