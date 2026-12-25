package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The faces that an item icon draws in a slot, read from its submitted draw commands. */
final class ItemQuads extends SubmitNodeStorage {
    private static final int NO_TINT = 0xFFFFFFFF;

    private final List<Face> faces = new ArrayList<>();

    private ItemQuads() {}

    /**
     * Returns the faces of the stack's icon. Fails on an icon with no face or with a face that has
     * the missing texture. Client thread only.
     */
    static List<BakedQuad> of(Minecraft client, ItemStack stack) {
        return of(client, stack, ItemDisplayContext.GUI);
    }

    /**
     * Returns the faces that the stack draws in this display context, for example in hand. Fails
     * when it draws no face or a face that has the missing texture. Client thread only.
     */
    static List<BakedQuad> of(Minecraft client, ItemStack stack, ItemDisplayContext display) {
        return faces(client, stack, display).stream().map(Face::quad).toList();
    }

    /** Returns what {@link #of} returns, each face with the colour that the game tints it with. */
    static List<Face> faces(Minecraft client, ItemStack stack, ItemDisplayContext display) {
        ItemStackRenderState icon = new ItemStackRenderState();
        client.getItemModelResolver()
                .updateForTopItem(icon, stack, display, client.level, client.player, 0);
        ItemQuads drawn = new ItemQuads();
        icon.submit(new PoseStack(), drawn, 0, 0, 0);
        require(!drawn.faces.isEmpty(), stack + " draws nothing in " + display);
        require(
                drawn.faces.stream()
                        .noneMatch(face ->
                                face.sprite().equals(MissingTextureAtlasSprite.getLocation())),
                stack + " draws the missing texture in " + display);
        return List.copyOf(drawn.faces);
    }

    /** Returns the textures of the faces. */
    static Set<Identifier> sprites(List<BakedQuad> quads) {
        Set<Identifier> sprites = new HashSet<>();
        for (BakedQuad quad : quads) {
            sprites.add(quad.materialInfo().sprite().contents().name());
        }
        return Set.copyOf(sprites);
    }

    @Override
    public void submitItem(
            PoseStack pose,
            ItemDisplayContext display,
            int light,
            int overlay,
            int outlineColour,
            int[] tints,
            List<BakedQuad> submitted,
            ItemStackRenderState.FoilType foil) {
        for (BakedQuad quad : submitted) {
            int index = quad.materialInfo().tintIndex();
            this.faces.add(
                    new Face(quad, index >= 0 && index < tints.length ? tints[index] : NO_TINT));
        }
    }

    /**
     * A drawn face.
     *
     * @param quad the face
     * @param tint the ARGB colour that the game multiplies the texture with; white for none
     */
    record Face(BakedQuad quad, int tint) {
        /** Returns the texture of the face. */
        Identifier sprite() {
            return this.quad.materialInfo().sprite().contents().name();
        }
    }
}
