package net.dumbcode.projectnublar.gui.widget;

import net.dumbcode.projectnublar.gui.NublarGuiConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * A filterable dropdown: a filter line plus an expandable four-row entry list with a proportional
 * scroll bar. The filter line and the list are drawn in the Nublar text box frame
 * ({@link EditBox#FRAME_SPRITE}, {@link EditBox#FRAME_FOCUSED_SPRITE} while the filter has focus),
 * the row under the mouse in {@link #HOVERED_ROW_SPRITE}, and the scroll bar with the Nublar
 * scroll bar sprites of {@link ScrollingButtonListWidget} (D289).
 *
 * <p>The class intentionally keeps four tightly-coupled concerns in one place, because they share
 * mutable state ({@code value} drives the filtering, {@code insertText} resets the scroll):
 *
 * <ol>
 *   <li><b>Dropdown shell</b>: {@code extractWidgetRenderState}, {@code getHeight}, {@code mouseClicked},
 *       {@code mouseScrolled}, {@code getEntryAtPosition};
 *   <li><b>Filter box</b> (vendored fork of vanilla {@code EditBox}): the {@code value}/cursor/
 *       highlight state, {@code keyPressed}/{@code charTyped}, {@code renderFilter},
 *       {@code renderHighlight}, and the accessor block below them;
 *   <li><b>Entry list</b>: {@code entries}/{@code entriesFiltered}, add/remove/select;
 *   <li><b>{@link SelectionEntry}</b>: one row's data and rendering.
 * </ol>
 *
 */
public class FilteredSelectionWidget<T, E extends FilteredSelectionWidget.SelectionEntry<T>> extends AbstractWidget implements GuiEventListener {
    private static final int ARROW_WIDTH = 11;
    private static final int ARROW_HEIGHT = 7;
    // The vanilla arrows are the pixels of 1.20.1 resource_packs.png at u/v (114,5) and (82,20):
    // 26.2 split that sheet into 32x32 sprites, and those regions lie in move_up and move_down.
    private static final int VANILLA_SHEET_SIZE = 32;
    private static final int VANILLA_ARROW_U = 18;
    private static final int VANILLA_UP_V = 5;
    private static final int VANILLA_DOWN_V = 20;
    private static final int ENTRY_HEIGHT = 18;
    /**
     * The frame of the list row under the mouse: the Nublar highlighted button (D289), whose
     * second border line marks the row, not only its colour (D354).
     */
    public static final Identifier HOVERED_ROW_SPRITE =
            Identifier.fromNamespaceAndPath(NublarGuiConstants.MODID, "widget/button_highlighted");
    /** The rows that the open list shows at once; more rows add the scroll bar. */
    private static final int VISIBLE_ENTRIES = 4;

    private final Component title;
    private final Consumer<T> selectCallback;
    private final List<E> entries = new ArrayList<>();
    private final Font font;
    private final DropdownSprites arrows;
    private List<E> entriesFiltered = new ArrayList<>();
    private E selected = null;
    private boolean extended = false;
    private int scrollOffset = 0;
    /**
     * Has the current text being edited on the textbox.
     */
    private String value = "";
    private int maxLength = 32;
    private int frame;
    private boolean bordered = true;
    /**
     * if true the textbox can lose focus by clicking elsewhere on the screen
     */
    private boolean canLoseFocus = true;
    /**
     * If this value is true along with isFocused, keyTyped will process the keys.
     */
    private boolean isEditable = true;
    private boolean shiftPressed;
    /**
     * The current character index that should be used as start of the rendered text.
     */
    private int displayPos;
    private int cursorPos;
    /**
     * other selection position, maybe the same as the cursor
     */
    private int highlightPos;
    // ARGB with full alpha: 26.2 skips text whose colour has alpha 0 (1.20.1 made such colours opaque).
    private int textColor = 0xFFE0E0E0;
    private int textColorUneditable = 0xFF707070;
    @Nullable
    private String suggestion;
    @Nullable
    private Consumer<String> responder;
    /**
     * Called to check if the text is valid
     */
    private BiPredicate<String, E> filter;
    private BiFunction<String, Integer, FormattedCharSequence> formatter = (p_94147_, p_94148_) -> FormattedCharSequence.forward(p_94147_, Style.EMPTY);

    /** Creates a dropdown with the Nublar arrows ({@link DropdownSprites#NUBLAR}). */
    public FilteredSelectionWidget(int x, int y, int width, Component title, Consumer<T> selectCallback) {
        this(x, y, width, title, selectCallback, DropdownSprites.NUBLAR);
    }

    /**
     * Creates a dropdown that draws the given arrows.
     *
     * @param arrows the open and close arrows, for example {@link DropdownSprites#VANILLA}
     * @throws NullPointerException if {@code arrows} is {@code null}
     */
    public FilteredSelectionWidget(int x, int y, int width, Component title,
            Consumer<T> selectCallback, DropdownSprites arrows) {
        super(x, y, width, ENTRY_HEIGHT, Component.literal(""));
        this.title = title;
        this.selectCallback = selectCallback;
        this.font = Minecraft.getInstance().font;
        this.arrows = Objects.requireNonNull(arrows, "arrows");
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderFilter(guiGraphics, mouseX, mouseY, partialTick);
        entriesFiltered = entries.stream().filter(this::testFilter).toList();
        int x = this.getX();
        int y = this.getY();

        // TODO(DEAD): the collapsed-state title render (render(...)) was already commented out
        // in the original; only the filter line and the arrow icon are drawn.
        if (extended) {
            int boxHeight = Math.max(1,
                    ENTRY_HEIGHT * Math.min(entriesFiltered.size(), VISIBLE_ENTRIES)) + 2;

            // The open list must be drawn last by its screen: 26.2 has no z offset to lift it over later widgets.
            // The list box is the text box frame (D289), on the place of the old code-drawn box.
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, EditBox.FRAME_SPRITE,
                    x, y + ENTRY_HEIGHT - 1, width, boxHeight);

            extractArrow(guiGraphics, true, x + width - 14, y + 1);

            E hoverEntry = getEntryAtPosition(mouseX, mouseY);

            for (int i = 0; i < VISIBLE_ENTRIES; i++) {
                int idx = i + scrollOffset;
                if (idx < entriesFiltered.size()) {
                    int entryY = y + ((i + 1) * ENTRY_HEIGHT);

                    E entry = entriesFiltered.get(idx);
                    entry.render(guiGraphics, null, x + 1, entryY, width - 2, entry == hoverEntry, this.active ? 16777215 : 10526880, alpha);
                }
            }

            if (entriesFiltered.size() > VISIBLE_ENTRIES) {
                extractScrollBar(guiGraphics, mouseX, mouseY, boxHeight);
            }
        } else {
            extractArrow(guiGraphics, false, x + width - 14, y + 1);
        }
    }

    /**
     * Draws the Nublar scroll bar (D289) 1 px inside the right edge of the open list, as tall as
     * its four rows. The thumb's length and place are the old code-drawn bar's; the thumb is never
     * shorter than its two slanted ends. It is highlighted while the mouse is over the list,
     * because the wheel scrolls it from anywhere over the list.
     */
    private void extractScrollBar(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
            int boxHeight) {
        int x = this.getX() + this.width - ScrollingButtonListWidget.SCROLL_BAR_WIDTH - 1;
        int trackY = this.getY() + ENTRY_HEIGHT;
        int trackHeight = VISIBLE_ENTRIES * ENTRY_HEIGHT;
        int hiddenRows = entriesFiltered.size() - VISIBLE_ENTRIES;
        int thumbHeight = Mth.clamp(trackHeight * VISIBLE_ENTRIES / entriesFiltered.size(),
                ScrollingButtonListWidget.MIN_THUMB_HEIGHT, trackHeight);
        int thumbY = trackY + (trackHeight - thumbHeight) * Mth.clamp(scrollOffset, 0, hiddenRows)
                / hiddenRows;
        boolean overList = mouseX >= this.getX() && mouseX < this.getX() + this.width
                && mouseY >= trackY - 1 && mouseY < trackY - 1 + boxHeight;
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
                x, trackY, ScrollingButtonListWidget.SCROLL_BAR_WIDTH, trackHeight);
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, overList
                        ? ScrollingButtonListWidget.SCROLL_THUMB_HIGHLIGHTED_SPRITE
                        : ScrollingButtonListWidget.SCROLL_THUMB_SPRITE,
                x, thumbY, ScrollingButtonListWidget.SCROLL_BAR_WIDTH, thumbHeight);
    }

    /** Draws the up arrow of an open list or the down arrow of a closed one, 11 x 7 at x, y. */
    private void extractArrow(GuiGraphicsExtractor guiGraphics, boolean open, int x, int y) {
        Identifier sprite = open ? arrows.up() : arrows.down();
        if (arrows.equals(DropdownSprites.VANILLA)) {
            int v = open ? VANILLA_UP_V : VANILLA_DOWN_V;
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite,
                    VANILLA_SHEET_SIZE, VANILLA_SHEET_SIZE, VANILLA_ARROW_U, v,
                    x, y, ARROW_WIDTH, ARROW_HEIGHT);
        } else {
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite,
                    x, y, ARROW_WIDTH, ARROW_HEIGHT);
        }
    }

    protected void render(GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height) {
        if (selected != null) {
            selected.render(guiGraphics, title, x, y, width, false, this.active ? 16777215 : 10526880, alpha);
        } else {
            // 0xFFFFFFFF: 1.20.1 made the alpha-0 white opaque; 26.2 would skip it.
            guiGraphics.text(font, title, x + 6, y + (height - 8) / 2, this.active ? 0xFFFFFFFF : 10526880 | Mth.ceil(alpha * 255.0F) << 24, false);
        }
    }

    @Override
    public int getHeight() {
        if (extended) {
            return ENTRY_HEIGHT * (Math.min(entries.size(), 4) + 1) + 1;
        }
        return ENTRY_HEIGHT;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double pMouseX = event.x();
        double pMouseY = event.y();
        int pButton = event.button();
        int x = this.getX();
        int y = this.getY();
        if (visible && active && pMouseX >= (x + width - 17) && pMouseX <= x + width && pMouseY >= y && pMouseY <= y + getHeight()) {
            int maxX = x + width - (entries.size() > 4 ? 5 : 0);
            int maxY = y + ENTRY_HEIGHT * Math.min(entries.size() + 1, 5);

            if (pMouseX < maxX) {
                extended = !extended;
                scrollOffset = 0;
            }

            playDownSound(Minecraft.getInstance().getSoundManager());

            return true;
        }
        if (!this.isVisible()) {
            return false;
        } else {
            boolean flag = pMouseX >= (double) x && pMouseX < (double) (x + this.width - 17) && pMouseY >= (double) y && pMouseY < (double) (y + this.height);
            if (this.canLoseFocus) {
                this.setFocused(flag);
            }

            if (this.isFocused() && flag && pButton == 0) {
                int i = Mth.floor(pMouseX) - x;
                if (this.bordered) {
                    i -= 4;
                }

                String s = this.font.plainSubstrByWidth(this.value.substring(this.displayPos), this.getInnerWidth());
                this.moveCursorTo(this.font.plainSubstrByWidth(s, i).length() + this.displayPos);
                return true;
            } else if (visible && active && pMouseX >= x && pMouseX <= x + width && pMouseY >= y && pMouseY <= y + getHeight()) {
                int maxX = x + width - (entries.size() > 4 ? 1 : 0);
                int maxY = y + ENTRY_HEIGHT * Math.min(entries.size() + 1, 5);
                if (extended && pMouseX < maxX && pMouseY > (y + ENTRY_HEIGHT) && pMouseY < maxY) {
                    setSelected(getEntryAtPosition(pMouseX, pMouseY), true);


                    if (pMouseX < maxX) {
                        extended = !extended;
                        scrollOffset = 0;
                    }

                    playDownSound(Minecraft.getInstance().getSoundManager());
                }
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        int x = this.getX();
        int y = this.getY();
        int maxY = y + ENTRY_HEIGHT * Math.min(entriesFiltered.size() + 1, 5);
        if (extended && mouseX >= x && mouseX <= x + width && mouseY > y + ENTRY_HEIGHT && mouseY < maxY) {
            if (delta < 0 && scrollOffset < entriesFiltered.size() - 4) {
                scrollOffset++;
            } else if (delta > 0 && scrollOffset > 0) {
                scrollOffset--;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, delta);
    }

    @Override
    public boolean isMouseOver(double pMouseX, double pMouseY) {
        if (!active || !visible) {
            return false;
        }
        int x = this.getX();
        int y = this.getY();
        return pMouseX >= x && pMouseY >= y && pMouseX < (x + width) && pMouseY < (y + getHeight());
    }

    @Nullable
    private E getEntryAtPosition(double mouseX, double mouseY) {
        int x = this.getX();
        int y = this.getY();
        if (mouseX < x || mouseX > x + width || mouseY < (y + ENTRY_HEIGHT) || mouseY > (y + (ENTRY_HEIGHT * 5))) {
            return null;
        }

        double posY = mouseY - (y + ENTRY_HEIGHT);
        int idx = (int) (posY / ENTRY_HEIGHT) + scrollOffset;

        return idx < entriesFiltered.size() ? entriesFiltered.get(idx) : null;
    }

    public void addEntry(E entry) {
        entries.add(entry);
    }

    public void removeEntry(E entry) {
        entries.remove(entry);
    }

    public void clearEntries() {
        entries.clear();
    }

    public boolean isExtended() {
        return extended;
    }

    public void setExtended(boolean extended) {
        this.extended = extended;
    }

    public void setSelected(@Nullable E selected, boolean notify) {
        this.selected = selected;
        if (selected != null)
            this.value = selected.message().getString();
        else
            this.value = "";
        if (notify && selectCallback != null && selected != null) {
            selectCallback.accept(selected.object());
        }
    }

    public E getSelected() {
        return selected;
    }

    public Stream<E> stream() {
        return entries.stream();
    }

    public void setResponder(Consumer<String> pResponder) {
        this.responder = pResponder;
    }

    public void setFormatter(BiFunction<String, Integer, FormattedCharSequence> pTextFormatter) {
        this.formatter = pTextFormatter;
    }

    /**
     * Increments the cursor counter
     */
    public void tick() {
        ++this.frame;
    }

    protected MutableComponent createNarrationMessage() {
        Component component = this.getMessage();
        return Component.translatable("gui.narrate.editBox", component, this.value);
    }

    /**
     * Returns the contents of the textbox
     */
    public String getValue() {
        return this.value;
    }

    /**
     * Sets the text of the textbox, and moves the cursor to the end.
     */
    public void setValue(String pText) {
        if (pText.length() > this.maxLength) {
            this.value = pText.substring(0, this.maxLength);
        } else {
            this.value = pText;
        }

        this.moveCursorToEnd();
        this.setHighlightPos(this.cursorPos);
        this.onValueChange(pText);
    }

    /**
     * Returns the text between the cursor and selectionEnd.
     */
    public String getHighlighted() {
        int i = Math.min(this.cursorPos, this.highlightPos);
        int j = Math.max(this.cursorPos, this.highlightPos);
        return this.value.substring(i, j);
    }

    public void setFilter(BiPredicate<String, E> pValidator) {
        this.filter = pValidator;
    }

    /**
     * Adds the given text after the cursor, or replaces the currently selected text if there is a selection.
     */
    public void insertText(String pTextToWrite) {
        int i = Math.min(this.cursorPos, this.highlightPos);
        int j = Math.max(this.cursorPos, this.highlightPos);
        int k = this.maxLength - this.value.length() - (i - j);
        String s = StringUtil.filterText(pTextToWrite);
        int l = s.length();
        if (k < l) {
            s = s.substring(0, k);
            l = k;
        }

        String s1 = (new StringBuilder(this.value)).replace(i, j, s).toString();
        this.value = s1;
        scrollOffset = 0;
        this.setCursorPosition(i + l);
        this.setHighlightPos(this.cursorPos);
        this.onValueChange(this.value);

    }

    private void onValueChange(String pNewText) {
        if (this.responder != null) {
            this.responder.accept(pNewText);
        }

    }

    private void deleteText(int pCount, boolean wholeWord) {
        if (wholeWord) {
            this.deleteWords(pCount);
        } else {
            this.deleteChars(pCount);
        }

    }

    /**
     * Deletes the given number of words from the current cursor's position, unless there is currently a selection, in
     * which case the selection is deleted instead.
     */
    public void deleteWords(int pNum) {
        if (!this.value.isEmpty()) {
            if (this.highlightPos != this.cursorPos) {
                this.insertText("");
            } else {
                this.deleteChars(this.getWordPosition(pNum) - this.cursorPos);
            }
        }
    }

    /**
     * Deletes the given number of characters from the current cursor's position, unless there is currently a selection,
     * in which case the selection is deleted instead.
     */
    public void deleteChars(int pNum) {
        if (!this.value.isEmpty()) {
            if (this.highlightPos != this.cursorPos) {
                this.insertText("");
            } else {
                int i = this.getCursorPos(pNum);
                int j = Math.min(i, this.cursorPos);
                int k = Math.max(i, this.cursorPos);
                if (j != k) {
                    String s = (new StringBuilder(this.value)).delete(j, k).toString();
                    this.value = s;
                    this.moveCursorTo(j);
                }
            }
        }
    }

    /**
     * Gets the starting index of the word at the specified number of words away from the cursor position.
     */
    public int getWordPosition(int pNumWords) {
        return this.getWordPosition(pNumWords, this.getCursorPosition());
    }

    /**
     * Gets the starting index of the word at a distance of the specified number of words away from the given position.
     */
    private int getWordPosition(int pN, int pPos) {
        return this.getWordPosition(pN, pPos, true);
    }

    /**
     * Like getNthWordFromPos (which wraps this), but adds option for skipping consecutive spaces
     */
    private int getWordPosition(int pN, int pPos, boolean pSkipWs) {
        int i = pPos;
        boolean flag = pN < 0;
        int j = Math.abs(pN);

        for (int k = 0; k < j; ++k) {
            if (!flag) {
                int l = this.value.length();
                i = this.value.indexOf(32, i);
                if (i == -1) {
                    i = l;
                } else {
                    while (pSkipWs && i < l && this.value.charAt(i) == ' ') {
                        ++i;
                    }
                }
            } else {
                while (pSkipWs && i > 0 && this.value.charAt(i - 1) == ' ') {
                    --i;
                }

                while (i > 0 && this.value.charAt(i - 1) != ' ') {
                    --i;
                }
            }
        }

        return i;
    }

    /**
     * Moves the text cursor by a specified number of characters and clears the selection
     */
    public void moveCursor(int pDelta) {
        this.moveCursorTo(this.getCursorPos(pDelta));
    }

    private int getCursorPos(int pDelta) {
        return Util.offsetByCodepoints(this.value, this.cursorPos, pDelta);
    }

    /**
     * Sets the current position of the cursor.
     */
    public void moveCursorTo(int pPos) {
        this.setCursorPosition(pPos);
        if (!this.shiftPressed) {
            this.setHighlightPos(this.cursorPos);
        }

        this.onValueChange(this.value);
    }

    /**
     * Moves the cursor to the very start of this text box.
     */
    public void moveCursorToStart() {
        this.moveCursorTo(0);
    }

    /**
     * Moves the cursor to the very end of this text box.
     */
    public void moveCursorToEnd() {
        this.moveCursorTo(this.value.length());
    }

    public boolean keyPressed(KeyEvent event) {
        if (!this.canConsumeInput()) {
            return false;
        } else {
            this.shiftPressed = event.hasShiftDown();
            if (event.isSelectAll()) {
                this.moveCursorToEnd();
                this.setHighlightPos(0);
                return true;
            } else if (event.isCopy()) {
                Minecraft.getInstance().keyboardHandler.setClipboard(this.getHighlighted());
                return true;
            } else if (event.isPaste()) {
                if (this.isEditable) {
                    this.insertText(Minecraft.getInstance().keyboardHandler.getClipboard());
                }

                return true;
            } else if (event.isCut()) {
                Minecraft.getInstance().keyboardHandler.setClipboard(this.getHighlighted());
                if (this.isEditable) {
                    this.insertText("");
                }

                return true;
            } else {
                switch (event.key()) {
                    case 259:
                        if (this.isEditable) {
                            this.shiftPressed = false;
                            this.deleteText(-1, event.hasControlDownWithQuirk());
                            this.shiftPressed = event.hasShiftDown();
                        }

                        return true;
                    case 260:
                    case 264:
                    case 265:
                    case 266:
                    case 267:
                    default:
                        return false;
                    case 261:
                        if (this.isEditable) {
                            this.shiftPressed = false;
                            this.deleteText(1, event.hasControlDownWithQuirk());
                            this.shiftPressed = event.hasShiftDown();
                        }

                        return true;
                    case 262:
                        if (event.hasControlDownWithQuirk()) {
                            this.moveCursorTo(this.getWordPosition(1));
                        } else {
                            this.moveCursor(1);
                        }

                        return true;
                    case 263:
                        if (event.hasControlDownWithQuirk()) {
                            this.moveCursorTo(this.getWordPosition(-1));
                        } else {
                            this.moveCursor(-1);
                        }

                        return true;
                    case 268:
                        this.moveCursorToStart();
                        return true;
                    case 269:
                        this.moveCursorToEnd();
                        return true;
                }
            }
        }
    }

    public boolean canConsumeInput() {
        return this.isVisible() && this.isFocused() && this.isEditable();
    }

    public boolean charTyped(CharacterEvent event) {
        if (!this.canConsumeInput()) {
            return false;
        } else if (event.isAllowedChatCharacter()) {
            if (this.isEditable) {
                this.insertText(event.codepointAsString());
            }

            return true;
        } else {
            return false;
        }
    }

    public void renderFilter(GuiGraphicsExtractor guiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        int x = this.getX();
        int y = this.getY();
        if (this.isVisible()) {
            if (this.isBordered()) {
                // The Nublar text box frame (D289) covers the box and 1 px around it, as the old
                // code-drawn border did; a focused filter draws a second border line (D354).
                guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                        this.isFocused() ? EditBox.FRAME_FOCUSED_SPRITE : EditBox.FRAME_SPRITE,
                        x - 1, y - 1, this.width + 2, this.height + 2);
            }

            int i2 = this.isEditable ? this.textColor : this.textColorUneditable;
            int j = this.cursorPos - this.displayPos;
            int k = this.highlightPos - this.displayPos;
            String s = this.font.plainSubstrByWidth(this.value.substring(this.displayPos), this.getInnerWidth());
            boolean flag = j >= 0 && j <= s.length();
            boolean flag1 = this.isFocused() && this.frame / 6 % 2 == 0 && flag;
            int l = this.bordered ? x + 4 : x;
            int i1 = this.bordered ? y + (this.height - 8) / 2 : y;
            int j1 = l;
            if (k > s.length()) {
                k = s.length();
            }

            if (!s.isEmpty()) {
                String s1 = flag ? s.substring(0, j) : s;
                FormattedCharSequence head = this.formatter.apply(s1, this.displayPos);
                guiGraphics.text(this.font, head, l, i1, i2);
                // 1.20.1 drawString returned the end x: the advance plus 1 for the drop shadow.
                j1 = l + this.font.width(head) + 1;
            }

            boolean flag2 = this.cursorPos < this.value.length() || this.value.length() >= this.getMaxLength();
            int k1 = j1;
            if (!flag) {
                k1 = j > 0 ? l + this.width : l;
            } else if (flag2) {
                k1 = j1 - 1;
                --j1;
            }

            if (!s.isEmpty() && flag && j < s.length()) {
                guiGraphics.text(this.font, this.formatter.apply(s.substring(j), this.cursorPos), j1, i1, i2);
            }

            if (!flag2 && this.suggestion != null) {
                guiGraphics.text(this.font, this.suggestion, (k1 - 1), i1, 0xFF808080);
            }

            if (flag1) {
                if (flag2) {
                    guiGraphics.fill(k1, i1 - 1, k1 + 1, i1 + 1 + 9, 0xFFD0D0D0);
                } else {
                    guiGraphics.text(this.font, "_", k1, i1, i2);
                }
            }

            if (k != j) {
                int l1 = l + this.font.width(s.substring(0, k));
                this.renderHighlight(guiGraphics, k1, i1 - 1, l1 - 1, i1 + 1 + 9);
            }

        }
    }

    /**
     * Draws the blue selection box.
     */
    private void renderHighlight(GuiGraphicsExtractor guiGraphics, int pStartX, int pStartY, int pEndX, int pEndY) {
        if (pStartX < pEndX) {
            int i = pStartX;
            pStartX = pEndX;
            pEndX = i;
        }

        if (pStartY < pEndY) {
            int j = pStartY;
            pStartY = pEndY;
            pEndY = j;
        }

        int x = this.getX();
        int y = this.getY();

        if (pEndX > x + this.width) {
            pEndX = x + this.width;
        }

        if (pStartX > x + this.width) {
            pStartX = x + this.width;
        }

        // 26.2 vanilla's successor of the 1.20.1 blue OR_REVERSE logic-op quad: invert, then the blue highlight.
        guiGraphics.textHighlight(pStartX, pStartY, pEndX, pEndY, true);
    }

    /**
     * Returns the maximum number of character that can be contained in this textbox.
     */
    private int getMaxLength() {
        return this.maxLength;
    }

    /**
     * Sets the maximum length for the text in this text box. If the current text is longer than this length, the current
     * text will be trimmed.
     */
    public void setMaxLength(int pLength) {
        this.maxLength = pLength;
        if (this.value.length() > pLength) {
            this.value = this.value.substring(0, pLength);
            this.onValueChange(this.value);
        }

    }

    /**
     * Returns the current position of the cursor.
     */
    public int getCursorPosition() {
        return this.cursorPos;
    }

    public void setCursorPosition(int pPos) {
        this.cursorPos = Mth.clamp(pPos, 0, this.value.length());
    }

    /**
     * Gets whether the background and outline of this text box should be drawn (true if so).
     */
    private boolean isBordered() {
        return this.bordered;
    }

    /**
     * Sets whether the background and outline of this text box should be drawn.
     */
    public void setBordered(boolean pEnableBackgroundDrawing) {
        this.bordered = pEnableBackgroundDrawing;
    }

    /**
     * Sets the color to use when drawing this text box's text. A different color is used if this text box is disabled.
     */
    public void setTextColor(int pColor) {
        this.textColor = pColor;
    }

    /**
     * Sets the color to use for text in this text box when this text box is disabled.
     */
    public void setTextColorUneditable(int pColor) {
        this.textColorUneditable = pColor;
    }

    @Nullable
    @Override
    public ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return this.visible && this.isEditable ? super.nextFocusPath(event) : null;
    }

    public void setFocused(boolean focused) {
        if (this.canLoseFocus || focused) {
            super.setFocused(focused);
            if (focused) {
                this.frame = 0;
            }
        }
    }

    private boolean isEditable() {
        return this.isEditable;
    }

    /**
     * Sets whether this text box is enabled. Disabled text boxes cannot be typed in.
     */
    public void setEditable(boolean pEnabled) {
        this.isEditable = pEnabled;
    }

    /**
     * Returns the width of the textbox depending on if background drawing is enabled.
     */
    public int getInnerWidth() {
        return this.isBordered() ? this.width - 8 : this.width;
    }

    /**
     * Sets the position of the selection anchor (the selection anchor and the cursor position mark the edges of the
     * selection). If the anchor is set beyond the bounds of the current text, it will be put back inside.
     */
    public void setHighlightPos(int pPosition) {
        int i = this.value.length();
        this.highlightPos = Mth.clamp(pPosition, 0, i);
        if (this.font != null) {
            if (this.displayPos > i) {
                this.displayPos = i;
            }

            int j = this.getInnerWidth();
            String s = this.font.plainSubstrByWidth(this.value.substring(this.displayPos), j);
            int k = s.length() + this.displayPos;
            if (this.highlightPos == this.displayPos) {
                this.displayPos -= this.font.plainSubstrByWidth(this.value, j, true).length();
            }

            if (this.highlightPos > k) {
                this.displayPos += this.highlightPos - k;
            } else if (this.highlightPos <= this.displayPos) {
                this.displayPos -= this.displayPos - this.highlightPos;
            }

            this.displayPos = Mth.clamp(this.displayPos, 0, i);
        }

    }

    /**
     * Sets whether this text box loses focus when something other than it is clicked.
     */
    public void setCanLoseFocus(boolean pCanLoseFocus) {
        this.canLoseFocus = pCanLoseFocus;
    }

    /**
     * Returns {@code true} if this textbox is visible.
     */
    public boolean isVisible() {
        return this.visible;
    }

    /**
     * Sets whether this textbox is visible.
     */
    public void setVisible(boolean pIsVisible) {
        this.visible = pIsVisible;
    }

    public void setSuggestion(@Nullable String pSuggestion) {
        this.suggestion = pSuggestion;
    }

    public int getScreenX(int pCharNum) {
        return pCharNum > this.value.length() ? this.getX() : this.getX() + this.font.width(this.value.substring(0, pCharNum));
    }

    public void updateWidgetNarration(NarrationElementOutput pNarrationElementOutput) {
        pNarrationElementOutput.add(NarratedElementType.TITLE, Component.translatable("narration.edit_box", this.getValue()));
    }

    public boolean testFilter(E object) {
        if (filter == null)
            return true;
        return filter.test(value, object);
    }

    public record SelectionEntry<T>(T object, Component message,
                                    @Nullable Identifier icon) implements GuiEventListener {
        public SelectionEntry(T object, Component message) {
            this(object, message, null);
        }

        public void render(GuiGraphicsExtractor guiGraphics, @Nullable Component title, int x, int y, int width, boolean hovered, int fgColor, float alpha) {
            if (hovered) {
                guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOVERED_ROW_SPRITE,
                        x, y, width, ENTRY_HEIGHT);
            }

            Font font = Minecraft.getInstance().font;
            int titleWidth = title == null ? 0 : font.width(title);

            FormattedText formattedMessage = font.substrByWidth(this.message, width - titleWidth - 3);
            FormattedText composite = title == null ? FormattedText.composite(formattedMessage) : FormattedText.composite(title, formattedMessage);
            FormattedCharSequence text = Language.getInstance().getVisualOrder(composite);
            if (icon != null) {
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, icon, x + 1, y + 1, 0, 0, ENTRY_HEIGHT-2, ENTRY_HEIGHT-2, ENTRY_HEIGHT-2, ENTRY_HEIGHT-2);
            }
            guiGraphics.text(font, text, x + 1 + (icon == null ? 0 : ENTRY_HEIGHT-2), y + (ENTRY_HEIGHT - 8) / 2, fgColor | Mth.ceil(alpha * 255.0F) << 24);
        }

        @Override
        public void setFocused(boolean focused) {
        }

        @Override
        public boolean isFocused() {
            return false;
        }
    }
}
