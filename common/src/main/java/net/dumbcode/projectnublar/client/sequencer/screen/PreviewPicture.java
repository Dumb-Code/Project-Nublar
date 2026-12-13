package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.jetbrains.annotations.Nullable;

/**
 * The picture of the Edit tab preview's models ({@link EditPreview}, F1.5 Task 17): the inside of a
 * place that keeps its size while the box moves (the wide box, the colour window's way or the
 * Inspect view), cut to the inside of the window by the group's scissor area. Vanilla's {@code
 * PictureInPictureRenderer.prepare} makes both of its textures again at each change of the
 * picture's size, so the place keeps them. The last cut stays while the window stays, so a still
 * window allocates no cut. Client thread only.
 */
final class PreviewPicture {
    private @Nullable ScreenRectangle cut;

    /**
     * Returns the group of the models in a frame: the inside of the place as the picture, and the
     * inside of the window as its cut, or no cut while the window is the whole place.
     *
     * @param models the animal and the player, placed in GUI pixels
     * @param scale GUI pixels per block, the same for both
     * @param place where the picture may draw, in page pixels
     * @param originX the page's left edge in GUI pixels, with its slide
     * @param originY the page's top edge in GUI pixels
     * @param window the window of this frame in page pixels, inside the place
     */
    GuiEntityGroupRenderState group(
            List<GuiEntityGroupRenderState.Entry> models,
            float scale,
            ScreenRectangle place,
            int originX,
            int originY,
            ScreenRectangle window) {
        return new GuiEntityGroupRenderState(
                models,
                originX + place.left() + 1,
                originY + place.top() + 1,
                originX + place.right() - 1,
                originY + place.bottom() - 1,
                scale,
                cut(place, originX, originY, window),
                null);
    }

    /**
     * Returns the inside of the window in GUI pixels, or null while the window is the whole place.
     * Makes a new cut only when the window or the page moved.
     */
    private @Nullable ScreenRectangle cut(
            ScreenRectangle place, int originX, int originY, ScreenRectangle window) {
        if (window.equals(place)) {
            this.cut = null;
            return null;
        }
        int left = originX + window.left() + 1;
        int top = originY + window.top() + 1;
        int width = window.width() - 2;
        int height = window.height() - 2;
        ScreenRectangle kept = this.cut;
        if (kept == null
                || kept.left() != left
                || kept.top() != top
                || kept.width() != width
                || kept.height() != height) {
            this.cut = new ScreenRectangle(left, top, width, height);
        }
        return this.cut;
    }
}
