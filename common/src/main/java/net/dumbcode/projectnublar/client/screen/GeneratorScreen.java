package net.dumbcode.projectnublar.client.screen;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
 *   <li>The F1.10 green status bar outside the left edge ({@link StatusBarWidget}): the stored
 *       energy, the red tick while fuel burns; its tooltip and narration say "x / y FE".</li>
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
    /** The language key of the switch's tooltip while the engine starts and a click does nothing. */
    public static final String SWITCH_STARTING_HINT_KEY =
            "gui.projectnublar.generator.switch_starting_hint";

    private static final Identifier BACKGROUND = Constants.modLoc("container/basic_generator");
    static final Parts PARTS = new Parts(new ScreenPosition(29, 22), new ScreenPosition(62, 60));

    // The places and sizes of the T2b concept (make_texture_concepts.py), in GUI pixels from the
    // screen's top-left corner.
    private static final int WIDTH = 176;
    private static final int HEIGHT = 166;
    private static final int TITLE_X = 6;
    private static final int TITLE_Y = 6;
    /** The x-coordinate of the title box's right bevel. */
    private static final int TITLE_BOX_RIGHT = 104;
    private static final int TITLE_ROOM = TITLE_BOX_RIGHT - TITLE_X;
    private static final int CHIP_X = 110;
    private static final int CHIP_Y = 3;
    private static final int CHIP_WIDTH = 60;
    private static final int CHIP_HEIGHT = 20;
    private static final int CHIP_TEXT_X = 115;
    private static final int STATE_TEXT_Y = 4;
    private static final int FUEL_TEXT_Y = 14;
    private static final int CHIP_TEXT_ROOM = 54;
    private static final int SWITCH_X = 28;
    private static final int SWITCH_Y = 48;
    private static final int READOUT_X = 62;
    private static final int READOUT_LABEL_Y = 27;
    private static final int READOUT_ENERGY_Y = 37;
    private static final int READOUT_LOAD_Y = 50;
    /** The readout's room: up to the right edge of its bevelled well. */
    private static final int READOUT_ROOM = 108;
    private static final int WHITE = 0xFFFFFFFF;
    /** The readout label's colour, the concept's ivory. */
    private static final int IVORY = 0xFFD8D8CE;
    /** The colour of the vanilla container labels. */
    private static final int LABEL_COLOUR = 0xFF404040;

    /** The cut texts of the labels that do not fit, measured in this screen's font. */
    private final TextFit.CutCache cutLabels = new TextFit.CutCache(text -> this.font.width(text));
    private @Nullable StatusBarWidget energyBar;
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

    /**
     * Places the screen, then adds the status bar left of it and the On/Off switch. The game
     * calls this again after a window resize.
     */
    @Override
    protected void init() {
        super.init();
        // A resource reload lays the screen out again and can change the font, so cut again.
        this.cutLabels.clear();
        this.energyBar = addRenderableWidget(Parts.energyBar(
                this.leftPos - StatusBarWidget.WIDTH, this.topPos, this.imageHeight,
                this::energyPerMille, this::isBurning, () -> this.energyText));
        addRenderableWidget(Parts.switchButton(this.minecraft, this.menu, this.font, () -> false,
                this.leftPos + SWITCH_X, this.topPos + SWITCH_Y));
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
        GeneratorMenu.BoltLook bolt = GeneratorMenu.boltLook(value(GeneratorMenu.SWITCHED_ON) != 0,
                value(GeneratorMenu.TRIPPED) != 0, value(GeneratorMenu.BURNING) != 0);
        PARTS.drawMeters(graphics, left, top, this.minecraft.level, bolt,
                value(GeneratorMenu.LOAD_DEMAND), value(GeneratorMenu.LOAD_SUPPLY));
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
            return Parts.CHIP_BURNING;
        }
        return GeneratorBlockEntity.OVERLOAD_KEY.equals(stateKey)
                ? Parts.CHIP_OVERLOAD : Parts.CHIP_OFF;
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
        return Parts.hasClickedOutside(super.hasClickedOutside(mouseX, mouseY, left, top),
                this.energyBar, mouseX, mouseY);
    }

    /** Shared generator controls and meters. Each frame supplies its bolt and scale origins. */
    static final class Parts {
        static final Identifier CHIP_BURNING = sprite("chip_burning");
        static final Identifier CHIP_OFF = sprite("chip_off");
        static final Identifier CHIP_OVERLOAD = sprite("chip_overload");

        private static final Identifier[] boltPulse = {
            sprite("bolt_pulse_0"), sprite("bolt_pulse_1"), sprite("bolt_pulse_2"),
            sprite("bolt_pulse_3"), sprite("bolt_pulse_4")
        };
        private static final Identifier BOLT_UNLIT = sprite("bolt_unlit");
        private static final Identifier BOLT_OFF = sprite("bolt_off");
        private static final Identifier BOLT_OVERLOAD = sprite("bolt_overload");
        private static final Identifier LOAD_SCALE = sprite("load_scale");
        private static final Identifier LOAD_SCALE_FILL = sprite("load_scale_fill");
        private static final Identifier LOAD_MARKER = sprite("load_marker");
        // Using MachineSprites here would close a cycle with the machine client package.
        private static final Identifier STATUS_BAR = Constants.modLoc("machine/status_bar");
        private static final Identifier STATUS_BAR_FILL =
                Constants.modLoc("machine/status_bar_fill");
        private static final Identifier STATUS_BAR_TICK =
                Constants.modLoc("machine/status_bar_tick");

        final ScreenRectangle bolt;
        final ScreenRectangle scale;
        final ScreenRectangle fill;
        final ScreenRectangle marker;

        Parts(ScreenPosition boltOrigin, ScreenPosition scaleOrigin) {
            this.bolt = new ScreenRectangle(boltOrigin, GeneratorMenu.BOLT_ROWS,
                    GeneratorMenu.BOLT_ROWS);
            this.scale = new ScreenRectangle(scaleOrigin, 101, 4);
            // The end notches are 100 pixels apart. Centre the marker on the first at zero.
            this.fill = new ScreenRectangle(this.scale.left(), this.scale.top() + 2,
                    this.scale.width() - 1, 1);
            this.marker = new ScreenRectangle(this.scale.left() - 1, this.scale.top() - 1, 3, 5);
        }

        private static Identifier sprite(String name) {
            return Constants.modLoc("generator/" + name);
        }

        static StatusBarWidget energyBar(int x, int y, int height, IntSupplier energyPerMille,
                BooleanSupplier burning, Supplier<Component> text) {
            return new StatusBarWidget(x, y, height, STATUS_BAR, STATUS_BAR_FILL, STATUS_BAR_TICK,
                    energyPerMille, burning, text);
        }

        static GeneratorSwitchButton switchButton(Minecraft minecraft, GeneratorMenu menu,
                Font font, BooleanSupplier starting, int x, int y) {
            return new GeneratorSwitchButton(x, y, font,
                    () -> menu.value(GeneratorMenu.SWITCHED_ON) != 0, starting,
                    () -> pressSwitch(minecraft, menu));
        }

        private static void pressSwitch(Minecraft minecraft, GeneratorMenu menu) {
            if (minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        GeneratorMenu.SWITCH_BUTTON_ID);
            }
        }

        static boolean hasClickedOutside(boolean outsideFrame, @Nullable StatusBarWidget bar,
                double mouseX, double mouseY) {
            return outsideFrame && (bar == null || !bar.isMouseOver(mouseX, mouseY));
        }

        void drawMeters(GuiGraphicsExtractor graphics, int left, int top,
                @Nullable ClientLevel level, GeneratorMenu.BoltLook look, int demand, int supply) {
            drawBolt(graphics, left + this.bolt.left(), top + this.bolt.top(), level, look,
                    demand, supply);
            drawLoadScale(graphics, left, top,
                    GeneratorMenu.loadMarkerOffset(demand, supply, this.fill.width()));
        }

        private void drawBolt(GuiGraphicsExtractor graphics, int x, int y,
                @Nullable ClientLevel level, GeneratorMenu.BoltLook look, int demand, int supply) {
            Identifier base = switch (look) {
                case OFF -> BOLT_OFF;
                case OVERLOAD -> BOLT_OVERLOAD;
                case LIT -> BOLT_UNLIT;
            };
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, base, x, y, this.bolt.width(),
                    this.bolt.height());
            if (look != GeneratorMenu.BoltLook.LIT) {
                return;
            }
            int rows = GeneratorMenu.boltLitRows(demand, supply);
            if (rows > 0) {
                long tick = level == null ? 0L : ClientClock.ticks(level, 0);
                int frame = GeneratorMenu.pulseFrame(tick);
                int unlit = this.bolt.height() - rows;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, boltPulse[frame],
                        this.bolt.width(), this.bolt.height(), 0, unlit, x, y + unlit,
                        this.bolt.width(), rows);
            }
        }

        private void drawLoadScale(GuiGraphicsExtractor graphics, int left, int top, int offset) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOAD_SCALE, left + this.scale.left(),
                    top + this.scale.top(), this.scale.width(), this.scale.height());
            if (offset > 0) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOAD_SCALE_FILL,
                        left + this.fill.left(), top + this.fill.top(), offset, this.fill.height());
            }
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOAD_MARKER,
                    left + this.marker.left() + offset, top + this.marker.top(),
                    this.marker.width(), this.marker.height());
        }
    }
}
