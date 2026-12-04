package net.dumbcode.projectnublar.client.screen;

import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The screen of the Basic Generator and the Creative Generator (F1.11, D512): the approved "T2b
 * steel" concept ({@code build/concept/f1.11/texture-concepts/}), built at the concept's places,
 * sizes and colours. Every piece is a sprite drawn with {@code blitSprite}; the text is the
 * vanilla font.
 *
 * <ul>
 *   <li>The steel housing with the intake slats, the pipe and the fuel slot
 *       ({@code container/basic_generator}).</li>
 *   <li>The bolt meter in the window: lit from the bottom in whole rows by the output
 *       ({@link GeneratorMenu#boltLitRows}) and pulsing through 5 frames, about 2 s a cycle,
 *       while fuel burns; the grey bolt with a slash while the generator is off or has no fuel;
 *       the red bolt while it is tripped ({@link GeneratorMenu#boltLook}). It is the only glow
 *       of the screen (D355).</li>
 *   <li>The state chip: the state in words ("Burning", "Idle", "Off", "Overload") and the fuel
 *       time, "Fuel: 1:20", on a chip whose colour follows the state, so colour is not the only
 *       cue (D354). The Creative Generator has no fuel line.</li>
 *   <li>The readout: "Stored" ("Draining" while off), the stored energy "10,000 / 20,000 FE", the
 *       network's load "Load: 180 / 200 FE/t" and the load scale with its marker
 *       ({@link GeneratorMenu#loadMarkerOffset}).</li>
 *   <li>The On/Off switch: the vanilla menu-button click ({@link GeneratorMenu#SWITCH_BUTTON_ID}).
 *       Its face (a bar or a ring mark) and its word show the switch; its tooltip and narration
 *       say what a click does.</li>
 *   <li>The F1.10 green status bar outside the left edge: the stored energy, the red tick while
 *       fuel burns; its tooltip and narration say "x / y FE".</li>
 * </ul>
 *
 * <p>A text that does not fit its box is cut to end in "…" and shows whole on hover (D353). The
 * texts are made again only when a shown value changes. Client thread only.
 */
public class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    /** The language key of the readout's label, "Stored". */
    public static final String STORED_KEY = "gui.projectnublar.generator.stored";
    /** The language key of the readout's label while the generator is off, "Draining". */
    public static final String DRAINING_KEY = "gui.projectnublar.generator.draining";
    /** The language key of the stored energy, "%s / %s FE"; its arguments are the FE numbers. */
    public static final String ENERGY_READOUT_KEY = "gui.projectnublar.generator.energy_readout";
    /** The language key of the switch's word while it is on, "On". */
    public static final String ON_KEY = "gui.projectnublar.generator.on";
    /** The language key of the switch's tooltip while it is on. */
    public static final String SWITCH_OFF_HINT_KEY = "gui.projectnublar.generator.switch_off_hint";
    /** The language key of the switch's tooltip while it is off. */
    public static final String SWITCH_ON_HINT_KEY = "gui.projectnublar.generator.switch_on_hint";

    private static final Identifier BACKGROUND = Constants.modLoc("container/basic_generator");
    private static final Identifier[] BOLT_PULSE = {
        sprite("bolt_pulse_0"), sprite("bolt_pulse_1"), sprite("bolt_pulse_2"),
        sprite("bolt_pulse_3"), sprite("bolt_pulse_4")
    };
    private static final Identifier BOLT_UNLIT = sprite("bolt_unlit");
    private static final Identifier BOLT_OFF = sprite("bolt_off");
    private static final Identifier BOLT_OVERLOAD = sprite("bolt_overload");
    private static final Identifier CHIP_BURNING = sprite("chip_burning");
    private static final Identifier CHIP_OFF = sprite("chip_off");
    private static final Identifier CHIP_OVERLOAD = sprite("chip_overload");
    private static final Identifier SWITCH_ON = sprite("switch_on");
    private static final Identifier SWITCH_OFF = sprite("switch_off");
    private static final Identifier LOAD_SCALE = sprite("load_scale");
    private static final Identifier LOAD_SCALE_FILL = sprite("load_scale_fill");
    private static final Identifier LOAD_MARKER = sprite("load_marker");
    // The F1.10 status bar sprites (MachineSprites); named here, as the screen package may not
    // use the machine client package (it would close a package cycle).
    private static final Identifier STATUS_BAR = Constants.modLoc("machine/status_bar");
    private static final Identifier STATUS_BAR_FILL = Constants.modLoc("machine/status_bar_fill");
    private static final Identifier STATUS_BAR_TICK = Constants.modLoc("machine/status_bar_tick");

    // The places and sizes of the T2b concept (make_texture_concepts.py), in GUI pixels from the
    // screen's top-left corner.
    private static final int WIDTH = 176;
    private static final int HEIGHT = 166;
    private static final int TITLE_X = 9;
    private static final int TITLE_Y = 6;
    /** The title's room: up to the right edge of its bevelled box. */
    private static final int TITLE_ROOM = 94;
    private static final int CHIP_X = 110;
    private static final int CHIP_Y = 3;
    private static final int CHIP_WIDTH = 60;
    private static final int CHIP_HEIGHT = 20;
    private static final int CHIP_TEXT_X = 115;
    private static final int STATE_TEXT_Y = 4;
    private static final int FUEL_TEXT_Y = 14;
    private static final int CHIP_TEXT_ROOM = 54;
    private static final int BOLT_X = 29;
    private static final int BOLT_Y = 22;
    private static final int SWITCH_X = 28;
    private static final int SWITCH_Y = 48;
    private static final int SWITCH_WIDTH = 28;
    private static final int SWITCH_HEIGHT = 14;
    private static final int SWITCH_ON_TEXT_X = 10;
    private static final int SWITCH_OFF_TEXT_X = 9;
    private static final int SWITCH_TEXT_Y = 3;
    private static final int READOUT_X = 62;
    private static final int READOUT_LABEL_Y = 27;
    private static final int READOUT_ENERGY_Y = 37;
    private static final int READOUT_LOAD_Y = 50;
    /** The readout's room: up to the right edge of its bevelled well. */
    private static final int READOUT_ROOM = 108;
    private static final int SCALE_X = 62;
    private static final int SCALE_Y = 60;
    private static final int SCALE_WIDTH = 101;
    private static final int SCALE_HEIGHT = 4;
    /** The scale's length from its 0 notch to its end notch. */
    private static final int SCALE_LENGTH = 100;
    private static final int SCALE_FILL_Y = 62;
    private static final int MARKER_WIDTH = 3;
    private static final int MARKER_HEIGHT = 5;
    private static final int MARKER_Y = 59;
    private static final int WHITE = 0xFFFFFFFF;
    /** The readout label's colour, the concept's ivory. */
    private static final int IVORY = 0xFFD8D8CE;
    /** The colour of the vanilla container labels. */
    private static final int LABEL_COLOUR = 0xFF404040;

    /** The cut texts of the labels that do not fit, measured in this screen's font. */
    private final TextFit.CutCache cutLabels = new TextFit.CutCache(text -> this.font.width(text));
    private @Nullable EnergyBar energyBar;
    private int lastMouseX;
    private int lastMouseY;
    private int shownStored = -1;
    private int shownCapacity = -1;
    private Component energyText = Component.empty();
    private int shownDemand = -1;
    private int shownSupply = -1;
    private Component loadText = Component.empty();
    private long shownFuelSeconds = -1L;
    private @Nullable Component fuelText;
    private @Nullable String shownStateKey;
    private Component stateText = Component.empty();
    private Component readoutLabel = Component.empty();

    /**
     * Makes the screen, 176 × 166 GUI pixels; the status bar sits outside its left edge.
     *
     * @param menu      the generator's menu
     * @param inventory the player's inventory
     * @param title     the screen title, the generator's name
     */
    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        this.titleLabelX = TITLE_X;
        this.titleLabelY = TITLE_Y;
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc("generator/" + name);
    }

    /**
     * Places the screen, then adds the status bar left of it and the On/Off switch. The game
     * calls this again after a window resize.
     */
    @Override
    protected void init() {
        super.init();
        // A resource reload lays the screen out again and can change the font, so cut again.
        this.cutLabels.clear();
        this.energyBar = addRenderableWidget(new EnergyBar(this.leftPos - StatusBarWidget.WIDTH,
                this.topPos, this.imageHeight, this::energyPerMille, this::isBurning,
                () -> this.energyText));
        addRenderableWidget(new SwitchButton(this.leftPos + SWITCH_X, this.topPos + SWITCH_Y,
                this.font, () -> value(GeneratorMenu.SWITCHED_ON) != 0, this::pressSwitch));
    }

    /** Sends the switch click; the server switches the generator ({@link GeneratorMenu}). */
    private void pressSwitch() {
        if (this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                    GeneratorMenu.SWITCH_BUTTON_ID);
        }
    }

    /** The generator screen has no dimmed background (1.20.1 drew none), so the world stays undimmed behind it. */
    @Override
    public void extractTransparentBackground(GuiGraphicsExtractor pGuiGraphics) {
    }

    /** Keeps the mouse position for the cut labels and makes the texts of changed values. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        showValues();
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    /** Draws the housing, the state chip, the bolt meter and the load scale. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int left = this.leftPos;
        int top = this.topPos;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, WIDTH, HEIGHT);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, chipSprite(), left + CHIP_X,
                top + CHIP_Y, CHIP_WIDTH, CHIP_HEIGHT);
        extractBolt(graphics, left + BOLT_X, top + BOLT_Y);
        extractLoadScale(graphics, left, top);
    }

    /**
     * Draws the bolt meter: while fuel burns, the grey bolt with its lower rows lit in the pulse
     * frame of the moment; else the Off or the Overload frame.
     */
    private void extractBolt(GuiGraphicsExtractor graphics, int x, int y) {
        int size = GeneratorMenu.BOLT_ROWS;
        switch (GeneratorMenu.boltLook(value(GeneratorMenu.SWITCHED_ON) != 0,
                value(GeneratorMenu.TRIPPED) != 0, value(GeneratorMenu.BURNING) != 0)) {
            case OFF -> graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BOLT_OFF, x, y, size,
                    size);
            case OVERLOAD -> graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BOLT_OVERLOAD, x,
                    y, size, size);
            case LIT -> {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BOLT_UNLIT, x, y, size, size);
                int rows = GeneratorMenu.boltLitRows(value(GeneratorMenu.LOAD_DEMAND),
                        value(GeneratorMenu.LOAD_SUPPLY));
                if (rows > 0) {
                    ClientLevel level = this.minecraft.level;
                    int frame = GeneratorMenu.pulseFrame(level == null ? 0L : level.getGameTime());
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BOLT_PULSE[frame], size,
                            size, 0, size - rows, x, y + size - rows, size, rows);
                }
            }
        }
    }

    /**
     * Draws the load scale, its fill up to the marker, and the marker; {@code left} and
     * {@code top} are the screen's corner.
     */
    private void extractLoadScale(GuiGraphicsExtractor graphics, int left, int top) {
        int x = left + SCALE_X;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOAD_SCALE, x, top + SCALE_Y,
                SCALE_WIDTH, SCALE_HEIGHT);
        int offset = GeneratorMenu.loadMarkerOffset(value(GeneratorMenu.LOAD_DEMAND),
                value(GeneratorMenu.LOAD_SUPPLY), SCALE_LENGTH);
        if (offset > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOAD_SCALE_FILL, x,
                    top + SCALE_FILL_Y, offset, 1);
        }
        // The marker's middle column stands on the load; it reaches 1 px each side.
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOAD_MARKER, x + offset - 1,
                top + MARKER_Y, MARKER_WIDTH, MARKER_HEIGHT);
    }

    /** Draws the title, the chip's state and fuel lines, the readout and the inventory title. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        label(graphics, this.title, TITLE_X, TITLE_Y, TITLE_ROOM, WHITE, true);
        label(graphics, this.stateText, CHIP_TEXT_X, STATE_TEXT_Y, CHIP_TEXT_ROOM, WHITE, true);
        if (this.fuelText != null) {
            label(graphics, this.fuelText, CHIP_TEXT_X, FUEL_TEXT_Y, CHIP_TEXT_ROOM, WHITE, true);
        }
        label(graphics, this.readoutLabel, READOUT_X, READOUT_LABEL_Y, READOUT_ROOM, IVORY,
                false);
        label(graphics, this.energyText, READOUT_X, READOUT_ENERGY_Y, READOUT_ROOM, WHITE, true);
        label(graphics, this.loadText, READOUT_X, READOUT_LOAD_Y, READOUT_ROOM, WHITE, false);
        label(graphics, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY,
                WIDTH - 2 * this.inventoryLabelX, LABEL_COLOUR, false);
    }

    /**
     * Draws a label that fits its box (D353): a text that does not fit is cut to end in "…", and
     * the full text shows as a tooltip while the mouse is on the box. The position is relative to
     * the screen's top-left corner, as in {@code extractLabels}.
     */
    private void label(GuiGraphicsExtractor graphics, Component text, int x, int y, int maxWidth,
            int colour, boolean shadow) {
        if (this.font.width(text) <= maxWidth) {
            graphics.text(this.font, text, x, y, colour, shadow);
            return;
        }
        graphics.text(this.font, this.cutLabels.fit(text, maxWidth), x, y, colour, shadow);
        if (isHovering(x, y, maxWidth, this.font.lineHeight, this.lastMouseX, this.lastMouseY)) {
            graphics.setTooltipForNextFrame(this.font, text, this.lastMouseX, this.lastMouseY);
        }
    }

    /** Makes the texts of the values that changed since the last frame. */
    private void showValues() {
        int stored = value(GeneratorMenu.STORED_ENERGY);
        int capacity = value(GeneratorMenu.CAPACITY);
        if (stored != this.shownStored || capacity != this.shownCapacity) {
            this.shownStored = stored;
            this.shownCapacity = capacity;
            this.energyText = Component.translatable(ENERGY_READOUT_KEY, grouped(stored),
                    grouped(capacity));
        }
        int demand = value(GeneratorMenu.LOAD_DEMAND);
        int supply = value(GeneratorMenu.LOAD_SUPPLY);
        if (demand != this.shownDemand || supply != this.shownSupply) {
            this.shownDemand = demand;
            this.shownSupply = supply;
            this.loadText = Component.translatable(GeneratorBlockEntity.LOAD_KEY, demand, supply);
        }
        String stateKey = stateKey();
        if (!stateKey.equals(this.shownStateKey)) {
            this.shownStateKey = stateKey;
            this.stateText = Component.translatable(stateKey);
            this.readoutLabel = Component.translatable(
                    GeneratorBlockEntity.OFF_KEY.equals(stateKey) ? DRAINING_KEY : STORED_KEY);
        }
        showFuel();
    }

    /**
     * Makes the fuel line when its whole seconds change: the burn ticks left of the lit item and
     * the burn time of the fuel in the slot, as the hover box counts them. The Creative Generator
     * has no fuel line.
     */
    // NeoForge deprecates burnDuration in favour of its stack-aware extension, which common code
    // cannot call; for vanilla fuels both give the furnace's value.
    @SuppressWarnings("deprecation")
    private void showFuel() {
        ClientLevel level = this.minecraft.level;
        if (value(GeneratorMenu.CREATIVE) != 0 || level == null) {
            this.fuelText = null;
            this.shownFuelSeconds = -1L;
            return;
        }
        ItemStack fuel = this.menu.getSlot(0).getItem();
        long ticks = value(GeneratorMenu.BURN_TICKS_LEFT)
                + (long) level.fuelValues().burnDuration(fuel) * fuel.getCount();
        long seconds = ticks / SharedConstants.TICKS_PER_SECOND;
        if (seconds != this.shownFuelSeconds || this.fuelText == null) {
            this.shownFuelSeconds = seconds;
            this.fuelText = Component.translatable(GeneratorBlockEntity.FUEL_KEY,
                    GeneratorBlockEntity.fuelTimeText(ticks));
        }
    }

    /** Returns the state's language key, as the hover box picks it. */
    private String stateKey() {
        return GeneratorBlockEntity.stateKey(value(GeneratorMenu.SWITCHED_ON) == 0,
                value(GeneratorMenu.TRIPPED) != 0, value(GeneratorMenu.BURNING) != 0);
    }

    /** Returns the chip of the state: green for "Burning", red for "Overload", else grey. */
    private Identifier chipSprite() {
        String stateKey = stateKey();
        if (GeneratorBlockEntity.BURNING_KEY.equals(stateKey)) {
            return CHIP_BURNING;
        }
        return GeneratorBlockEntity.OVERLOAD_KEY.equals(stateKey) ? CHIP_OVERLOAD : CHIP_OFF;
    }

    /** Returns true while the state is "Burning": the status bar shows its red tick. */
    private boolean isBurning() {
        return GeneratorBlockEntity.BURNING_KEY.equals(stateKey());
    }

    private int energyPerMille() {
        return GeneratorMenu.energyPerMille(value(GeneratorMenu.STORED_ENERGY),
                value(GeneratorMenu.CAPACITY));
    }

    private int value(int index) {
        return this.menu.value(index);
    }

    /** Returns a number with thousands commas, "10,000", as the concept shows it. */
    private static String grouped(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    /**
     * Returns false for a click on the status bar, so a click there does not throw the carried
     * stack, as a click on the screen's own background does not.
     */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top)
                && (this.energyBar == null || !this.energyBar.isMouseOver(mouseX, mouseY));
    }

    /**
     * The F1.10 status bar outside the left edge, for the generator: the green fill of the stored
     * energy and the red tick while fuel burns, drawn as {@link StatusBarWidget} draws them. Its
     * tooltip and narration give the stored energy as "x / y FE". It is not clickable.
     */
    private static final class EnergyBar extends AbstractWidget {
        private final IntSupplier energyPerMille;
        private final BooleanSupplier running;
        private final Supplier<Component> text;
        private @Nullable Component shownText;

        EnergyBar(int x, int y, int height, IntSupplier energyPerMille, BooleanSupplier running,
                Supplier<Component> text) {
            super(x, y, StatusBarWidget.WIDTH, height, Component.empty());
            this.energyPerMille = Objects.requireNonNull(energyPerMille, "energyPerMille");
            this.running = Objects.requireNonNull(running, "running");
            this.text = Objects.requireNonNull(text, "text");
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX,
                int mouseY, float partialTick) {
            Component current = this.text.get();
            if (current != this.shownText) {
                this.shownText = current;
                setMessage(current);
                // The widget narrates its message, so the tooltip adds no narration of its own.
                setTooltip(Tooltip.create(current, null));
            }
            int left = getX();
            int top = getY();
            int inset = StatusBarWidget.TRACK_INSET;
            int trackWidth = StatusBarWidget.TRACK_WIDTH;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, STATUS_BAR, left, top,
                    getWidth(), getHeight());
            int track = Math.max(0, getHeight() - 2 * inset);
            int filled = StatusBarWidget.fillPixels(this.energyPerMille.getAsInt(), track);
            if (filled > 0) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, STATUS_BAR_FILL,
                        left + inset, top + inset + track - filled, trackWidth, filled);
            }
            if (this.running.getAsBoolean() && track >= StatusBarWidget.TICK_HEIGHT) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, STATUS_BAR_TICK,
                        left + inset, top + inset, trackWidth, StatusBarWidget.TICK_HEIGHT);
            }
        }

        /** Takes no click, so a click on the bar does nothing. */
        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            return false;
        }

        /** Narrates the stored energy, "x / y FE". */
        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }
    }

    /**
     * The On/Off switch, the concept's square switch: pressed in with a bar mark and "On" while
     * the generator is on, raised with a ring mark and "Off" while it is off. A click or the
     * keyboard sends the menu-button click. It shows the switch from the menu's data, as the
     * server last sent it.
     */
    private static final class SwitchButton extends AbstractButton {
        private final Font font;
        private final BooleanSupplier switchedOn;
        private final Runnable press;
        private boolean shownOn;
        private String shownWord = "";

        SwitchButton(int x, int y, Font font, BooleanSupplier switchedOn, Runnable press) {
            super(x, y, SWITCH_WIDTH, SWITCH_HEIGHT, Component.empty());
            this.font = Objects.requireNonNull(font, "font");
            this.switchedOn = Objects.requireNonNull(switchedOn, "switchedOn");
            this.press = Objects.requireNonNull(press, "press");
            show(switchedOn.getAsBoolean());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.press.run();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                float partialTick) {
            boolean on = this.switchedOn.getAsBoolean();
            if (on != this.shownOn) {
                show(on);
            }
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, on ? SWITCH_ON : SWITCH_OFF, getX(),
                    getY(), getWidth(), getHeight());
            int textX = on ? SWITCH_ON_TEXT_X : SWITCH_OFF_TEXT_X;
            graphics.text(this.font, this.shownWord, getX() + textX, getY() + SWITCH_TEXT_Y,
                    WHITE, true);
        }

        /** Makes the word, the tooltip and the narration of the switch's state. */
        private void show(boolean on) {
            this.shownOn = on;
            Component word = Component.translatable(on ? ON_KEY : GeneratorBlockEntity.OFF_KEY);
            int room = getWidth() - (on ? SWITCH_ON_TEXT_X : SWITCH_OFF_TEXT_X) - 1;
            this.shownWord = TextFit.fit(word.getString(), room, this.font::width);
            setMessage(word);
            setTooltip(Tooltip.create(
                    Component.translatable(on ? SWITCH_OFF_HINT_KEY : SWITCH_ON_HINT_KEY)));
        }

        /** Narrates the switch's state, then its tooltip says what a click does. */
        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
