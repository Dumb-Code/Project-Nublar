package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.client.machine.FocusTip;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * A list of the Sequence tab that scrolls by the mouse wheel and by a drag of the bar at its right
 * edge ({@link ListScroll}). A subclass builds the rows when its data changes; a frame only moves
 * and draws the rows that show. Client thread only.
 *
 * @param <R> the type of the rows
 */
abstract class ScrollingRows<R extends ScrollingRows.Row> extends AbstractWidget {
    private Layout layout;
    private final ListScroll scroll;
    private List<R> rows = List.of();

    /** The row under the pointer at the last frame; null while the bar is dragged. */
    private @Nullable R hovered;

    private boolean draggingBar;

    /** The frame that {@link #prepareFrame} set for the next draw. */
    private double nowSeconds;

    private double stepSeconds;
    private float artAlpha = 1;
    private boolean keyboard;
    private @Nullable FocusTip lastTip;

    /**
     * Makes an empty list at the top left corner.
     *
     * @param layout the sizes of the list and its rows until {@link #setLayout}
     * @param scroll the scroll state of a view with the height of the list
     * @param title what the screen reader calls the list
     */
    ScrollingRows(Layout layout, ListScroll scroll, Component title) {
        super(0, 0, layout.width(), layout.height(), title);
        this.layout = layout;
        this.scroll = scroll;
    }

    /**
     * Sets the sizes of the list and its rows. Call it when the screen places its parts; the list
     * stays at its scroll place.
     *
     * @param layout the sizes
     */
    protected final void setLayout(Layout layout) {
        this.layout = layout;
        setSize(layout.width(), layout.height());
        this.scroll.setViewHeight(layout.height());
    }

    /**
     * Moves one row on by one frame and draws it. The top left corner of the row is at the origin
     * of the pose.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param row the row
     */
    protected abstract void extractRow(GuiGraphicsExtractor graphics, Font font, R row);

    /** Takes a click on a row; does nothing here. */
    protected void clickRow(R row) {}

    /**
     * Sets the rows. The list stays where it is, or moves back when it is now scrolled past its
     * end.
     *
     * @param rows the rows from the top down
     */
    protected final void setRows(List<R> rows) {
        this.rows = List.copyOf(rows);
        this.scroll.setRowCount(this.rows.size());
        this.hovered = null;
    }

    /** Cuts the texts of every row again, because the font can be another one. */
    protected final void fitRows(ToIntFunction<String> textWidth) {
        for (R row : this.rows) {
            row.fit(textWidth);
        }
    }

    /** Returns the rows from the top down, read only. */
    final List<R> rows() {
        return this.rows;
    }

    /** Returns the scroll state of the list. */
    protected final ListScroll scroll() {
        return this.scroll;
    }

    /** Returns the time of this frame in seconds. */
    protected final double nowSeconds() {
        return this.nowSeconds;
    }

    /** Returns the time since the last frame in seconds. */
    protected final double stepSeconds() {
        return this.stepSeconds;
    }

    /** Returns the alpha of the bars and fills, 0 to 1; the text keeps its full alpha. */
    protected final float artAlpha() {
        return this.artAlpha;
    }

    /** Mouse movement changes the tooltip but leaves the keyboard cursor lit. */
    final void updateKeyboardFocus(InputType lastInput) {
        this.keyboard = lastInput.isKeyboard();
    }

    /** Returns true while the list has focus from Tab or an arrow key. */
    protected final boolean showsKeyboardFocus() {
        return this.keyboard && isFocused();
    }

    /**
     * Returns the row at the keyboard cursor, or null. {@link DonorList} and {@link
     * ColourRows.PresetList} have no row cursor and keep this default.
     */
    protected @Nullable R keyboardRow() {
        return null;
    }

    /** Anchors the full text to the visible part of the focused row. */
    final @Nullable FocusTip focusTip() {
        if (!isActive() || !showsKeyboardFocus()) {
            return null;
        }
        R row = keyboardRow();
        Component text = row == null ? null : row.cutText();
        if (text == null) {
            return null;
        }
        int index = this.rows.indexOf(row);
        if (index < 0) {
            return null;
        }
        int top = Math.max(getY(), getY() + Math.round(this.scroll.rowTop(index)));
        int bottom = Math.min(getBottom(), getY() + Math.round(this.scroll.rowTop(index + 1)));
        if (top >= bottom) {
            return null;
        }
        this.lastTip =
                FocusTip.at(
                        this.lastTip,
                        text,
                        getX() + this.layout.rowX(),
                        top,
                        this.layout.rowWidth(),
                        bottom - top);
        return this.lastTip;
    }

    /** Returns the row under the pointer at the last frame, or null. */
    @Nullable
    protected final R hovered() {
        return this.hovered;
    }

    /** Returns the whole text that the row under the pointer cuts, else null. */
    @Nullable
    final Component tooltip() {
        return this.hovered == null ? null : this.hovered.cutText();
    }

    /**
     * Moves the list on by one frame and finds the row under the pointer. Call it once before the
     * list is drawn.
     *
     * @param nowSeconds the frame time in seconds
     * @param stepSeconds the time since the last frame in seconds
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param artAlpha the alpha of the bars and fills, 0 to 1; the text keeps its full alpha
     */
    final void prepareFrame(
            double nowSeconds, double stepSeconds, int mouseX, int mouseY, float artAlpha) {
        this.nowSeconds = nowSeconds;
        this.stepSeconds = stepSeconds;
        this.artAlpha = artAlpha;
        this.scroll.step(stepSeconds);
        this.hovered = this.draggingBar ? null : rowAt(mouseX, mouseY);
    }

    private @Nullable R rowAt(double mouseX, double mouseY) {
        double x = mouseX - getX() - this.layout.rowX();
        if (!isActive() || x < 0 || x >= this.layout.rowWidth()) {
            return null;
        }
        int row = this.scroll.rowAt(mouseY - getY());
        return row < 0 ? null : this.rows.get(row);
    }

    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        updateKeyboardFocus(minecraft.getLastInputType());
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        int end = this.scroll.endOfVisibleRows();
        for (int i = this.scroll.firstVisibleRow(); i < end; i++) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(getX() + this.layout.rowX(), getY() + this.scroll.rowTop(i));
            extractRow(graphics, minecraft.font, this.rows.get(i));
            graphics.pose().popMatrix();
        }
        graphics.disableScissor();
        if (this.scroll.canScroll()) {
            extractScrollBar(graphics);
        }
    }

    private int scrollBarX() {
        return getRight() - ScrollingButtonListWidget.SCROLL_BAR_WIDTH - 1;
    }

    /** Draws the bar; its thumb is ribbed while the wheel, a drag or a key can move the list. */
    private void extractScrollBar(GuiGraphicsExtractor graphics) {
        int x = scrollBarX();
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                x,
                getY() + 1,
                ScrollingButtonListWidget.SCROLL_BAR_WIDTH,
                this.scroll.trackHeight(),
                this.artAlpha);
        boolean inUse = this.draggingBar || (isActive() && (isHovered() || showsKeyboardFocus()));
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                inUse
                        ? ScrollingButtonListWidget.SCROLL_THUMB_HIGHLIGHTED_SPRITE
                        : ScrollingButtonListWidget.SCROLL_THUMB_SPRITE,
                x,
                getY() + this.scroll.thumbTop(this.scroll.offset()),
                ScrollingButtonListWidget.SCROLL_BAR_WIDTH,
                this.scroll.thumbHeight(),
                this.artAlpha);
    }

    /** Takes the bar, which is thin, with 2 px of room, or clicks the row under the pointer. */
    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (this.scroll.canScroll() && event.x() >= scrollBarX() - 2) {
            this.draggingBar = true;
            this.scroll.dragTo(event.y() - getY());
            return;
        }
        R row = rowAt(event.x(), event.y());
        if (row != null) {
            clickRow(row);
        }
    }

    /** Plays no sound for the bar or the free room; {@link #clickRow} plays the sound of a row. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // Only a click on a row can have a sound.
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (this.draggingBar) {
            this.scroll.dragTo(event.y() - getY());
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        endDrag();
    }

    /** Lets the bar go, for example when the list is hidden. */
    final void endDrag() {
        this.draggingBar = false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isActive() || !this.scroll.canScroll()) {
            return false;
        }
        this.scroll.wheel(scrollY);
        return true;
    }

    /** A row of the list. */
    interface Row {
        /** Returns the whole name, also when the row shows a cut one. */
        Component name();

        /**
         * Returns the whole text that the row shows only the start of, or null for none. The same
         * object comes back until {@link #fit}.
         */
        @Nullable
        Component cutText();

        /**
         * Cuts the texts of the row to their boxes (D353). Called for a new row and when the font
         * can change.
         *
         * @param textWidth the width of a text in the font that draws the row
         */
        void fit(ToIntFunction<String> textWidth);
    }

    /**
     * The sizes of a list in GUI pixels.
     *
     * @param width the width of the list with its scroll bar
     * @param height the height of the list
     * @param rowX the left edge of the rows from the left of the list
     * @param rowWidth the width of a row
     */
    record Layout(int width, int height, int rowX, int rowWidth) {}
}
