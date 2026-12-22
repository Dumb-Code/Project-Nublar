package net.dumbcode.projectnublar.client.screen;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu.BoltLook;
import net.dumbcode.projectnublar.menutypes.LargeGeneratorMenu;
import net.dumbcode.projectnublar.power.rule.BreakerRule;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.LargeGeneratorDisplay;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

/**
 * The Large Generator's four-slot screen (F1.11b). All places are in GUI pixels from the approved
 * frame's top left. The menu places the fuel slots, inventory and hotbar. Client thread only.
 */
public final class LargeGeneratorScreen extends AbstractContainerScreen<LargeGeneratorMenu> {
    /** The compact load line. Its tooltip uses the generator's full line with FE/t. */
    public static final String LOAD_READOUT_KEY = "gui.projectnublar.large_generator.load_readout";

    private static final int LINE_HEIGHT = 9;
    private static final int READOUT_X = 62;
    private static final int READOUT_ROOM = 108;
    static final ScreenRectangle FRAME = new ScreenRectangle(0, 0, 176, 182);
    static final ScreenRectangle TITLE = new ScreenRectangle(6, 6, 98, LINE_HEIGHT);
    static final ScreenRectangle CHIP = new ScreenRectangle(110, 3, 60, 20);
    static final ScreenRectangle STATE_LINE = new ScreenRectangle(115, 4, 54, LINE_HEIGHT);
    static final ScreenRectangle FUEL_LINE = new ScreenRectangle(115, 14, 54, LINE_HEIGHT);
    static final ScreenRectangle BOLT =
            new ScreenRectangle(8, 63, GeneratorMenu.BOLT_ROWS, GeneratorMenu.BOLT_ROWS);
    static final ScreenRectangle SWITCH =
            new ScreenRectangle(
                    28,
                    64,
                    GeneratorSwitchButton.SWITCH_WIDTH,
                    GeneratorSwitchButton.SWITCH_HEIGHT);
    static final ScreenRectangle LABEL =
            new ScreenRectangle(READOUT_X, 32, READOUT_ROOM, LINE_HEIGHT);
    static final ScreenRectangle ENERGY =
            new ScreenRectangle(READOUT_X, 44, READOUT_ROOM, LINE_HEIGHT);
    static final ScreenRectangle LOAD =
            new ScreenRectangle(READOUT_X, 66, READOUT_ROOM, LINE_HEIGHT);
    static final ScreenRectangle SCALE = new ScreenRectangle(62, 76, 101, 4);
    static final ScreenRectangle FILL = new ScreenRectangle(62, 78, 100, 1);
    // The middle column stands on the first notch at zero load.
    static final ScreenRectangle MARKER = new ScreenRectangle(61, 75, 3, 5);
    static final ScreenRectangle INVENTORY_LABEL = new ScreenRectangle(8, 88, 160, LINE_HEIGHT);
    static final ScreenRectangle ENERGY_BAR =
            new ScreenRectangle(-StatusBarWidget.WIDTH, 0, StatusBarWidget.WIDTH, FRAME.height());

    private static final int WHITE = 0xFFFFFFFF;
    private static final int IVORY = 0xFFD8D8CE;
    private static final int LABEL_COLOUR = 0xFF404040;

    private static final Identifier BACKGROUND = Constants.modLoc("container/large_generator");
    private static final Identifier CHIP_BURNING = sprite("chip_burning");
    private static final Identifier CHIP_OFF = sprite("chip_off");
    private static final Identifier CHIP_OVERLOAD = sprite("chip_overload");
    private static final Identifier BOLT_UNLIT = sprite("bolt_unlit");
    private static final Identifier BOLT_OFF = sprite("bolt_off");
    private static final Identifier BOLT_OVERLOAD = sprite("bolt_overload");
    private static final Identifier[] boltPulse = {
        sprite("bolt_pulse_0"),
        sprite("bolt_pulse_1"),
        sprite("bolt_pulse_2"),
        sprite("bolt_pulse_3"),
        sprite("bolt_pulse_4")
    };
    private static final Identifier LOAD_SCALE = sprite("load_scale");
    private static final Identifier LOAD_SCALE_FILL = sprite("load_scale_fill");
    private static final Identifier LOAD_MARKER = sprite("load_marker");
    private static final Identifier STATUS_BAR = Constants.modLoc("machine/status_bar");
    private static final Identifier STATUS_BAR_FILL = Constants.modLoc("machine/status_bar_fill");
    private static final Identifier STATUS_BAR_TICK = Constants.modLoc("machine/status_bar_tick");

    private final Readout readout;
    private final ToIntFunction<String> textWidth = font::width;
    private final Line titleLine = new Line(TITLE, WHITE, true);
    private final Line stateLine = new Line(STATE_LINE, WHITE, true);
    private final Line fuelLine = new Line(FUEL_LINE, WHITE, true);
    private final Line labelLine = new Line(LABEL, IVORY, false);
    private final Line energyLine = new Line(ENERGY, WHITE, true);
    private final Line loadLine = new Line(LOAD, WHITE, false);
    private final Line inventoryLine = new Line(INVENTORY_LABEL, LABEL_COLOUR, false);
    private boolean refit;
    private @Nullable StatusBarWidget energyBar;

    /** Opens the approved frame on the menu's synced values and the player's inventory. */
    public LargeGeneratorScreen(LargeGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, FRAME.width(), FRAME.height());
        readout = new Readout(menu::value);
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc("generator/" + name);
    }

    /** Places the two shared widgets and forgets cuts measured before a font reload. */
    @Override
    protected void init() {
        super.init();
        refit = true;
        energyBar =
                addRenderableWidget(
                        new StatusBarWidget(
                                leftPos + ENERGY_BAR.left(),
                                topPos + ENERGY_BAR.top(),
                                ENERGY_BAR.height(),
                                STATUS_BAR,
                                STATUS_BAR_FILL,
                                STATUS_BAR_TICK,
                                readout::energyPerMille,
                                readout::isBurning,
                                readout::energy));
        addRenderableWidget(
                new GeneratorSwitchButton(
                        leftPos + SWITCH.left(),
                        topPos + SWITCH.top(),
                        font,
                        () -> menu.value(GeneratorMenu.SWITCHED_ON) != 0,
                        this::pressSwitch));
    }

    private void pressSwitch() {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(
                    menu.containerId, GeneratorMenu.SWITCH_BUTTON_ID);
        }
    }

    /** Keeps a click on the outside bar from dropping the stack on the cursor. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top)
                && (energyBar == null || !energyBar.isMouseOver(mouseX, mouseY));
    }

    /** Leaves the world undimmed like the Basic Generator. */
    @Override
    public void extractTransparentBackground(GuiGraphicsExtractor graphics) {}

    /** Reads the menu before the first draw so the sprites, widgets and words share one reading. */
    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        ClientLevel level = minecraft.level;
        readout.update(level == null ? 0L : menu.fuelTicks(level.fuelValues()));
        draw(graphics, BACKGROUND, FRAME);
        draw(graphics, readout.chipSprite(), CHIP);
        extractBolt(graphics, level);
        extractLoadScale(graphics);
    }

    private void draw(GuiGraphicsExtractor graphics, Identifier sprite, ScreenRectangle place) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                sprite,
                leftPos + place.left(),
                topPos + place.top(),
                place.width(),
                place.height());
    }

    private void extractBolt(GuiGraphicsExtractor graphics, @Nullable ClientLevel level) {
        switch (readout.bolt) {
            case OFF -> draw(graphics, BOLT_OFF, BOLT);
            case OVERLOAD -> draw(graphics, BOLT_OVERLOAD, BOLT);
            case LIT -> {
                draw(graphics, BOLT_UNLIT, BOLT);
                int rows = GeneratorMenu.boltLitRows(readout.demand, readout.supply);
                if (rows > 0) {
                    int frame = GeneratorMenu.pulseFrame(level == null ? 0L : level.getGameTime());
                    graphics.blitSprite(
                            RenderPipelines.GUI_TEXTURED,
                            boltPulse[frame],
                            BOLT.width(),
                            BOLT.height(),
                            0,
                            BOLT.height() - rows,
                            leftPos + BOLT.left(),
                            topPos + BOLT.bottom() - rows,
                            BOLT.width(),
                            rows);
                }
            }
        }
    }

    private void extractLoadScale(GuiGraphicsExtractor graphics) {
        draw(graphics, LOAD_SCALE, SCALE);
        int offset = GeneratorMenu.loadMarkerOffset(readout.demand, readout.supply, FILL.width());
        if (offset > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    LOAD_SCALE_FILL,
                    leftPos + FILL.left(),
                    topPos + FILL.top(),
                    offset,
                    FILL.height());
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                LOAD_MARKER,
                leftPos + MARKER.left() + offset,
                topPos + MARKER.top(),
                MARKER.width(),
                MARKER.height());
    }

    /** Draws the labels in the frame's coordinate system. Mouse coordinates are screen-relative. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        titleLine.draw(graphics, title, mouseX, mouseY);
        stateLine.draw(graphics, readout.word(), mouseX, mouseY);
        fuelLine.draw(graphics, readout.fuel(), mouseX, mouseY);
        labelLine.draw(graphics, readout.label(), mouseX, mouseY);
        energyLine.draw(graphics, readout.energy(), mouseX, mouseY);
        loadLine.draw(graphics, readout.load(), mouseX, mouseY, readout.loadTooltip());
        inventoryLine.draw(graphics, playerInventoryTitle, mouseX, mouseY);
        refit = false;
    }

    /**
     * Each line keeps its own fit so frequent load changes never evict a long title or fuel time.
     */
    private final class Line {
        private final ScreenRectangle place;
        private final int colour;
        private final boolean shadow;
        private @Nullable Component measured;
        private @Nullable String cut;

        Line(ScreenRectangle place, int colour, boolean shadow) {
            this.place = place;
            this.colour = colour;
            this.shadow = shadow;
        }

        void draw(GuiGraphicsExtractor graphics, Component text, int mouseX, int mouseY) {
            draw(graphics, text, mouseX, mouseY, null);
        }

        void draw(
                GuiGraphicsExtractor graphics,
                Component text,
                int mouseX,
                int mouseY,
                @Nullable Component tooltip) {
            if (refit || measured != text) {
                measured = text;
                cut =
                        font.width(text) > place.width()
                                ? TextFit.fit(text.getString(), place.width(), textWidth)
                                : null;
            }
            if (cut == null) {
                graphics.text(font, text, place.left(), place.top(), colour, shadow);
            } else {
                graphics.text(font, cut, place.left(), place.top(), colour, shadow);
            }
            if ((cut != null || tooltip != null)
                    && place.containsPoint(mouseX - leftPos, mouseY - topPos)) {
                graphics.setTooltipForNextFrame(
                        font, tooltip == null ? text : tooltip, mouseX, mouseY);
            }
        }
    }

    /** One screen's cached text and meter values. The menu supplies the integers by index. */
    static final class Readout {
        private static final long HOUR_TICKS = 3600L * SharedConstants.TICKS_PER_SECOND;
        private static final long TENTH_HOUR_TICKS = HOUR_TICKS / 10;
        private static final long WHOLE_HOURS_FROM = 10 * HOUR_TICKS;

        private final IntUnaryOperator value;
        private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.US);
        private final Component storedLabel = Component.translatable(GeneratorScreen.STORED_KEY);
        private final Component drainingLabel =
                Component.translatable(GeneratorScreen.DRAINING_KEY);
        private int stored = -1;
        private int capacity = -1;
        private int demand = -1;
        private int supply = -1;
        private long shownFuelTicks = -1;
        private String stateKey = "";
        private BoltLook bolt = BoltLook.OFF;
        private boolean burning;
        private Component word = Component.empty();
        private Component fuel = Component.empty();
        private Component label = storedLabel;
        private Component energy = Component.empty();
        private Component load = Component.empty();
        private Component loadTooltip = Component.empty();

        Readout(IntUnaryOperator value) {
            this.value = value;
        }

        void update(long fuelTicks) {
            showEnergy(
                    value.applyAsInt(GeneratorMenu.STORED_ENERGY),
                    value.applyAsInt(GeneratorMenu.CAPACITY));
            showLoad(
                    value.applyAsInt(GeneratorMenu.LOAD_DEMAND),
                    value.applyAsInt(GeneratorMenu.LOAD_SUPPLY));
            showFuel(fuelTicks);
            State state =
                    BreakerRule.state(
                            !flag(GeneratorMenu.SWITCHED_ON),
                            flag(LargeGeneratorMenu.STARTING),
                            flag(GeneratorMenu.TRIPPED));
            boolean fire = flag(GeneratorMenu.BURNING);
            boolean overloaded = flag(LargeGeneratorMenu.OVERLOADED);
            burning = state == State.ON && fire;
            bolt = LargeGeneratorMenu.boltLook(state, fire, overloaded);
            String key = LargeGeneratorDisplay.stateKey(state, fire, overloaded, demand);
            if (!stateKey.equals(key)) {
                stateKey = key;
                word = Component.translatable(key);
            }
            boolean stopped = state == State.OFF || state == State.STARTING;
            label =
                    stopped && stored > 0 && !flag(LargeGeneratorMenu.HELD)
                            ? drainingLabel
                            : storedLabel;
        }

        private boolean flag(int index) {
            return value.applyAsInt(index) != 0;
        }

        private void showEnergy(int storedFe, int capacityFe) {
            if (stored == storedFe && capacity == capacityFe) {
                return;
            }
            stored = storedFe;
            capacity = capacityFe;
            energy =
                    Component.translatable(
                            GeneratorScreen.ENERGY_READOUT_KEY,
                            new Object[] {numbers.format(stored), numbers.format(capacity)});
        }

        private void showLoad(int demandFe, int supplyFe) {
            if (demand == demandFe && supply == supplyFe) {
                return;
            }
            demand = demandFe;
            supply = supplyFe;
            Object[] amounts = {numbers.format(demand), numbers.format(supply)};
            load = Component.translatable(LOAD_READOUT_KEY, amounts);
            loadTooltip = Component.translatable(GeneratorBlockEntity.LOAD_KEY, amounts);
        }

        // Cache at the precision of fuelTimeText, including when a refill changes the time format.
        private void showFuel(long ticks) {
            long step = SharedConstants.TICKS_PER_SECOND;
            if (ticks >= WHOLE_HOURS_FROM) {
                step = HOUR_TICKS;
            } else if (ticks >= HOUR_TICKS) {
                step = TENTH_HOUR_TICKS;
            }
            long displayed = ticks / step * step;
            if (shownFuelTicks != displayed) {
                shownFuelTicks = displayed;
                fuel =
                        Component.translatable(
                                GeneratorBlockEntity.FUEL_KEY,
                                new Object[] {LargeGeneratorDisplay.fuelTimeText(ticks)});
            }
        }

        Identifier chipSprite() {
            return switch (bolt) {
                case OFF -> CHIP_OFF;
                case LIT -> CHIP_BURNING;
                case OVERLOAD -> CHIP_OVERLOAD;
            };
        }

        private int energyPerMille() {
            return GeneratorMenu.energyPerMille(stored, capacity);
        }

        private boolean isBurning() {
            return burning;
        }

        Component word() {
            return word;
        }

        Component fuel() {
            return fuel;
        }

        Component label() {
            return label;
        }

        Component energy() {
            return energy;
        }

        Component load() {
            return load;
        }

        Component loadTooltip() {
            return loadTooltip;
        }
    }
}
