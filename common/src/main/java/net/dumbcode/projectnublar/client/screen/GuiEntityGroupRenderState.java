package net.dumbcode.projectnublar.client.screen;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionfc;

import java.util.List;

/**
 * A screen element that draws several entities into one picture-in-picture texture with one depth
 * buffer, so they overlap and hide each other by depth, as entities drawn in a 1.20.1 screen did.
 * Vanilla's {@code GuiEntityRenderState} holds one entity, and the 26.2 GUI renderer keeps one
 * renderer, with one texture, per state class ({@code GuiRenderer.pictureInPictureRenderers}): two
 * {@code graphics.entity} calls in one frame draw into the same texture, and only the last entity
 * shows. The Sequencer edit tab uses this state for the dinosaur and the player.
 *
 * <p>The box ({@code x0} to {@code x1}, {@code y0} to {@code y1}) is the picture. A window that
 * changes its size keeps the picture's size and cuts it with the scissor area: vanilla's renderer
 * makes both of its textures again at each change of the picture's size
 * ({@code PictureInPictureRenderer.prepare}). The loaders register {@link GuiEntityGroupRenderer}
 * for this state. The Sequence tab's card uses it for its one animal, so that a still animal is
 * drawn once (F1.4b Task 16).
 *
 * @param entities     the entities, drawn in this order into the shared texture
 * @param scale        GUI pixels per block, the same for every entity
 * @param scissorArea  the part of the picture that shows, in GUI pixels, or null for all of it
 * @param stillPicture names the picture while it stays the same from frame to frame, or null for
 *                     a group that is drawn again in each frame. While a state's still picture
 *                     equals the one that the renderer's texture holds, the renderer shows that
 *                     texture again and draws no entity (vanilla's
 *                     {@code PictureInPictureRenderer.textureIsReadyToBlit}, which
 *                     {@code OversizedItemRenderer} uses for an item that does not move)
 */
public record GuiEntityGroupRenderState(List<Entry> entities, int x0, int y0, int x1, int y1,
                                        float scale, @Nullable ScreenRectangle scissorArea,
                                        @Nullable Object stillPicture)
        implements PictureInPictureRenderState {

    /** A group with no scissor area and no still picture: it is drawn whole, again in each frame. */
    public GuiEntityGroupRenderState(List<Entry> entities, int x0, int y0, int x1, int y1, float scale) {
        this(entities, x0, y0, x1, y1, scale, null, null);
    }

    /**
     * Returns true when a texture drawn for the still picture {@code drawnPicture} shows this group:
     * this group has a still picture, and it equals {@code drawnPicture}.
     */
    public boolean showsPicture(@Nullable Object drawnPicture) {
        return stillPicture != null && stillPicture.equals(drawnPicture);
    }

    @Override
    public @Nullable ScreenRectangle bounds() {
        return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea);
    }

    /**
     * One entity, placed as 1.20.1 {@code InventoryScreen.renderEntityInInventory} placed it: its feet
     * at GUI ({@code x}, {@code y}), {@code z} GUI units toward the viewer (1.20.1's pose z), and
     * turned by {@code rotation}. The place may fall between GUI pixels, so an entity can slide
     * smoothly.
     *
     * @param renderState the entity's render state; full light, no shadow, no outline
     */
    public record Entry(EntityRenderState renderState, float x, float y, float z, Quaternionfc rotation) {
    }
}
