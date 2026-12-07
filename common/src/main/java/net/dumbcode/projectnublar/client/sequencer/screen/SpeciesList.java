package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The species list of the Sequence tab: one {@link SpeciesRow} for each entry of the drive, sorted
 * by name. A click on a row, or the up and down keys, selects it. The mouse wheel and a drag of the
 * bar at the right edge scroll the list ({@link ListScroll}).
 *
 * <p>The first row is selected until the player picks one, as in the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. The choice stays while the drive has the
 * entry. {@link #show} builds the rows when the drive data changes; a frame only moves and draws
 * the rows that show. Client thread only.
 */
final class SpeciesList extends AbstractWidget {
    /** The size of the list: the inside of its panel. */
    static final int WIDTH = 148;

    /** The size of the list: the inside of its panel. */
    static final int HEIGHT = 100;

    private static final int ROW_X = 1;
    private static final int SCROLL_BAR_X = WIDTH - ScrollingButtonListWidget.SCROLL_BAR_WIDTH - 1;

    /** A press from here to the right edge takes the bar, which is thin, with 2 px of room. */
    private static final int SCROLL_BAR_HIT_X = SCROLL_BAR_X - 2;

    private static final Component TITLE =
            Component.translatable("gui." + Constants.MODID + ".sequencer.list");

    private static final Comparator<SpeciesRow> BY_NAME =
            Comparator.comparing(
                            (SpeciesRow row) -> row.name().getString(),
                            String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(SpeciesRow::id);

    private final ListScroll scroll = new ListScroll(HEIGHT);
    private List<SpeciesRow> rows = List.of();
    private @Nullable SpeciesRow selected;

    /** The row under the pointer at the last frame; null while the bar is dragged. */
    private @Nullable SpeciesRow hovered;

    private @Nullable String runningId;
    private boolean draggingBar;
    private SpeciesRow.Look look = SpeciesRow.Look.of(ContrastLevel.STANDARD);

    /** The frame that {@link #prepareFrame} set for the next draw. */
    private double nowSeconds;

    private double stepSeconds;
    private float artAlpha = 1;

    /** Makes an empty list at the top left corner. */
    SpeciesList() {
        super(0, 0, WIDTH, HEIGHT, TITLE);
    }

    /**
     * Places the list and takes the player's contrast level. Call it when the screen places its
     * parts, on open and on resize; the choice and the scroll place stay.
     *
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     * @param contrast the player's contrast level
     * @param textWidth the width of a text in the screen's font
     */
    void place(int x, int y, ContrastLevel contrast, ToIntFunction<String> textWidth) {
        setPosition(x, y);
        this.look = SpeciesRow.Look.of(contrast);
        for (SpeciesRow row : this.rows) {
            row.fitName(textWidth);
        }
    }

    /**
     * Builds the rows of a drive. An entry that had a row keeps it, so its bar moves to the new
     * percent.
     *
     * @param drive the drive's data; {@link DriveData#EMPTY} for no drive
     * @param textWidth the width of a text in the screen's font
     */
    void show(DriveData drive, ToIntFunction<String> textWidth) {
        Map<String, SpeciesRow> known = new HashMap<>();
        for (SpeciesRow row : this.rows) {
            known.put(row.id(), row);
        }
        List<SpeciesRow> built = new ArrayList<>(drive.ids().size());
        for (String id : drive.ids()) {
            DriveData.Entry entry = Objects.requireNonNull(drive.entry(id), id);
            SpeciesRow row = known.get(id);
            if (row == null) {
                row = new SpeciesRow(id, entry);
                row.fitName(textWidth);
            } else {
                row.update(entry);
            }
            built.add(row);
        }
        built.sort(BY_NAME);
        this.rows = Collections.unmodifiableList(built);
        this.scroll.setRowCount(built.size());
        this.hovered = null;
        if (this.selected == null || !built.contains(this.selected)) {
            this.selected = built.isEmpty() ? null : built.getFirst();
        }
    }

    /** Returns the rows from the top down, read only. */
    List<SpeciesRow> rows() {
        return this.rows;
    }

    /** Returns the selected row, or null when the drive has no entry. */
    @Nullable
    SpeciesRow selected() {
        return this.selected;
    }

    /** Selects a row of this list, which shows in the next frame. */
    void select(SpeciesRow row) {
        this.selected = row;
    }

    /** Returns the row that the info card shows: the one under the pointer, else the selected. */
    @Nullable
    SpeciesRow cardRow() {
        return this.hovered != null ? this.hovered : this.selected;
    }

    /** Returns the full name of the row under the pointer when the row cuts it, else null. */
    @Nullable
    Component tooltip() {
        return this.hovered != null && this.hovered.isNameCut() ? this.hovered.name() : null;
    }

    /** Sets the id of the entry whose sample runs; null for none. Its bar waves. */
    void setRunning(@Nullable String id) {
        this.runningId = id;
    }

    /**
     * Moves the list on by one frame and finds the row under the pointer. Call it once before the
     * list and the card are drawn.
     *
     * @param nowSeconds the frame time in seconds
     * @param stepSeconds the time since the last frame in seconds
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param artAlpha the alpha of the bars and fills, 0 to 1; the text keeps its full alpha
     */
    void prepareFrame(
            double nowSeconds, double stepSeconds, int mouseX, int mouseY, float artAlpha) {
        this.nowSeconds = nowSeconds;
        this.stepSeconds = stepSeconds;
        this.artAlpha = artAlpha;
        this.scroll.step(stepSeconds);
        this.hovered = this.draggingBar ? null : rowAt(mouseX, mouseY);
    }

    private @Nullable SpeciesRow rowAt(double mouseX, double mouseY) {
        double x = mouseX - getX() - ROW_X;
        if (!isActive() || x < 0 || x >= SpeciesRow.WIDTH) {
            return null;
        }
        int row = this.scroll.rowAt(mouseY - getY());
        return row < 0 ? null : this.rows.get(row);
    }

    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean keyboard = isFocused() && minecraft.getLastInputType().isKeyboard();
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        int end = this.scroll.endOfVisibleRows();
        for (int i = this.scroll.firstVisibleRow(); i < end; i++) {
            SpeciesRow row = this.rows.get(i);
            boolean isSelected = row == this.selected;
            row.step(
                    this.stepSeconds,
                    isSelected,
                    row == this.hovered || (keyboard && isSelected),
                    row.id().equals(this.runningId));
            graphics.pose().pushMatrix();
            graphics.pose().translate(getX() + ROW_X, getY() + this.scroll.rowTop(i));
            row.extract(graphics, minecraft.font, this.look, this.artAlpha, this.nowSeconds);
            graphics.pose().popMatrix();
        }
        graphics.disableScissor();
        if (this.scroll.canScroll()) {
            extractScrollBar(graphics);
        }
    }

    /** Draws the bar; its thumb is ribbed while the wheel or a drag moves the list. */
    private void extractScrollBar(GuiGraphicsExtractor graphics) {
        int x = getX() + SCROLL_BAR_X;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                x,
                getY() + 1,
                ScrollingButtonListWidget.SCROLL_BAR_WIDTH,
                this.scroll.trackHeight(),
                this.artAlpha);
        boolean inUse = this.draggingBar || (isActive() && isHovered());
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

    /** Takes the bar, or selects the row under the pointer. */
    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (this.scroll.canScroll() && event.x() >= getX() + SCROLL_BAR_HIT_X) {
            this.draggingBar = true;
            this.scroll.dragTo(event.y() - getY());
            return;
        }
        SpeciesRow row = rowAt(event.x(), event.y());
        if (row != null) {
            select(row);
            playButtonClickSound(Minecraft.getInstance().getSoundManager());
        }
    }

    /** Plays no sound for the bar or the free room; {@link #onClick} plays the sound of a row. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // Only a click on a row has a sound.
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
    void endDrag() {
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

    /**
     * Selects the row above or below with the up and down keys and shows it. At an end of the list
     * the key goes on to the screen, which moves the focus out of the list.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || !(event.isUp() || event.isDown())) {
            return false;
        }
        int next = this.rows.indexOf(this.selected) + (event.isDown() ? 1 : -1);
        if (next < 0 || next >= this.rows.size()) {
            return false;
        }
        select(this.rows.get(next));
        this.scroll.reveal(next);
        return true;
    }

    /** Narrates the row that the card shows, with its percent. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        SpeciesRow row = cardRow();
        if (row != null) {
            output.add(
                    NarratedElementType.HINT,
                    CommonComponents.joinForNarration(row.name(), row.percent()));
        }
    }
}
