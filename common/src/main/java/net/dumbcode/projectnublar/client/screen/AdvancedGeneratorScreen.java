package net.dumbcode.projectnublar.client.screen;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.client.screen.GeneratorScreen.Parts;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu.BoltLook;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.power.rule.BreakerRule;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

/**
 * The Advanced Generator's four-slot screen (F1.11b). All places are in GUI pixels from the
 * approved frame's top left. The menu places the fuel slots, inventory and hotbar. Client thread
 * only.
 */
public final class AdvancedGeneratorScreen extends AbstractContainerScreen<AdvancedGeneratorMenu> {
    /** The compact load line. Its tooltip uses the generator's full line with FE/t. */
    public static final String LOAD_READOUT_KEY =
            "gui.projectnublar.advanced_generator.load_readout";

    private static final int LINE_HEIGHT = 9;
    private static final int READOUT_X = 62;
    private static final int READOUT_ROOM = 108;
    static final ScreenRectangle FRAME = new ScreenRectangle(0, 0, 176, 182);
    static final ScreenRectangle TITLE = new ScreenRectangle(5, 6, 104, LINE_HEIGHT);
    static final ScreenRectangle CHIP = new ScreenRectangle(110, 3, 60, 20);
    static final ScreenRectangle STATE_LINE = new ScreenRectangle(115, 4, 54, LINE_HEIGHT);
    static final ScreenRectangle FUEL_LINE = new ScreenRectangle(115, 14, 54, LINE_HEIGHT);
    static final Parts PARTS = new Parts(new ScreenPosition(8, 63), new ScreenPosition(62, 76));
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
    static final ScreenRectangle INVENTORY_LABEL = new ScreenRectangle(8, 88, 160, LINE_HEIGHT);
    static final ScreenRectangle ENERGY_BAR =
            new ScreenRectangle(-StatusBarWidget.WIDTH, 0, StatusBarWidget.WIDTH, FRAME.height());

    private static final int WHITE = 0xFFFFFFFF;
    private static final int IVORY = 0xFFD8D8CE;
    private static final int LABEL_COLOUR = 0xFF404040;

    private static final Identifier BACKGROUND = Constants.modLoc("container/advanced_generator");

    private final Readout readout;
    private final TextFit.CutCache cutLabels = new TextFit.CutCache(font::width);
    private @Nullable StatusBarWidget energyBar;

    /** Opens the approved frame on the menu's synced values and the player's inventory. */
    public AdvancedGeneratorScreen(
            AdvancedGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, FRAME.width(), FRAME.height());
        readout = new Readout(menu::value);
    }

    /** Places the two shared widgets and forgets cuts measured before a font reload. */
    @Override
    protected void init() {
        super.init();
        cutLabels.clear();
        energyBar =
                addRenderableWidget(
                        Parts.energyBar(
                                leftPos + ENERGY_BAR.left(),
                                topPos + ENERGY_BAR.top(),
                                ENERGY_BAR.height(),
                                readout::energyPerMille,
                                readout::isBurning,
                                readout::energy));
        addRenderableWidget(
                Parts.switchButton(
                        minecraft,
                        menu,
                        font,
                        () -> menu.value(AdvancedGeneratorMenu.STARTING) != 0,
                        leftPos + SWITCH.left(),
                        topPos + SWITCH.top()));
    }

    /** Keeps a click on the outside bar from dropping the stack on the cursor. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return Parts.hasClickedOutside(
                super.hasClickedOutside(mouseX, mouseY, left, top), energyBar, mouseX, mouseY);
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
        PARTS.drawMeters(
                graphics, leftPos, topPos, level, readout.bolt, readout.demand, readout.supply);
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

    /** Draws the labels in the frame's coordinate system. Mouse coordinates are screen-relative. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        label(graphics, TITLE, title, WHITE, mouseX, mouseY);
        label(graphics, STATE_LINE, readout.word(), WHITE, mouseX, mouseY);
        label(graphics, FUEL_LINE, readout.fuel(), WHITE, mouseX, mouseY);
        label(graphics, LABEL, readout.label(), IVORY, mouseX, mouseY);
        label(graphics, ENERGY, readout.energy(), WHITE, mouseX, mouseY);
        label(graphics, LOAD, readout.load(), WHITE, mouseX, mouseY, readout.loadTooltip());
        label(graphics, INVENTORY_LABEL, playerInventoryTitle, LABEL_COLOUR, mouseX, mouseY);
    }

    /** Only the inventory title sits on the vanilla grey panel. */
    static boolean hasShadow(ScreenRectangle place) {
        return !INVENTORY_LABEL.equals(place);
    }

    private void label(
            GuiGraphicsExtractor graphics,
            ScreenRectangle place,
            Component text,
            int colour,
            int mouseX,
            int mouseY) {
        label(graphics, place, text, colour, mouseX, mouseY, null);
    }

    private void label(
            GuiGraphicsExtractor graphics,
            ScreenRectangle place,
            Component text,
            int colour,
            int mouseX,
            int mouseY,
            @Nullable Component tooltip) {
        boolean shadow = hasShadow(place);
        boolean cut = font.width(text) > place.width();
        if (cut) {
            graphics.text(
                    font,
                    cutLabels.fit(text, place.width()),
                    place.left(),
                    place.top(),
                    colour,
                    shadow);
        } else {
            graphics.text(font, text, place.left(), place.top(), colour, shadow);
        }
        if ((cut || tooltip != null) && place.containsPoint(mouseX - leftPos, mouseY - topPos)) {
            graphics.setTooltipForNextFrame(font, tooltip == null ? text : tooltip, mouseX, mouseY);
        }
    }

    /** One screen's cached text and meter values. The menu supplies the integers by index. */
    static final class Readout {
        private final IntUnaryOperator value;
        private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.US);
        private final Component storedLabel = Component.translatable(GeneratorScreen.STORED_KEY);
        private final Component drainingLabel =
                Component.translatable(GeneratorScreen.DRAINING_KEY);
        private int stored = -1;
        private int capacity = -1;
        private int demand = -1;
        private int supply = -1;
        private long shownSeconds = -1L;
        private boolean showingTrip;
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
            State state =
                    BreakerRule.state(
                            !flag(GeneratorMenu.SWITCHED_ON),
                            flag(AdvancedGeneratorMenu.STARTING),
                            flag(GeneratorMenu.TRIPPED));
            boolean fire = flag(GeneratorMenu.BURNING);
            boolean overloaded = flag(AdvancedGeneratorMenu.OVERLOADED);
            burning = state == State.ON && fire;
            bolt = AdvancedGeneratorMenu.boltLook(state, fire, overloaded);
            String key = AdvancedGeneratorDisplay.stateKey(state, fire, overloaded, demand);
            showFuelLine(fuelTicks, GeneratorBlockEntity.OVERLOAD_KEY.equals(key));
            if (!stateKey.equals(key)) {
                stateKey = key;
                word = Component.translatable(key);
            }
            boolean stopped = state == State.OFF || state == State.STARTING;
            label =
                    stopped && stored > 0 && !flag(AdvancedGeneratorMenu.HELD)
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

        private void showFuelLine(long ticks, boolean trip) {
            long seconds =
                    trip
                            ? value.applyAsInt(AdvancedGeneratorMenu.TRIP_SECONDS)
                            : ticks / SharedConstants.TICKS_PER_SECOND;
            if (trip == showingTrip && seconds == shownSeconds) {
                return;
            }
            showingTrip = trip;
            shownSeconds = seconds;
            String time =
                    trip ? Long.toString(seconds) : AdvancedGeneratorDisplay.fuelTimeText(ticks);
            fuel =
                    Component.translatable(
                            trip
                                    ? AdvancedGeneratorDisplay.TRIP_KEY
                                    : GeneratorBlockEntity.FUEL_KEY,
                            new Object[] {time});
        }

        Identifier chipSprite() {
            return switch (bolt) {
                case OFF -> Parts.CHIP_OFF;
                case LIT -> Parts.CHIP_BURNING;
                case OVERLOAD -> Parts.CHIP_OVERLOAD;
            };
        }

        private int energyPerMille() {
            return GeneratorMenu.energyPerMille(stored, capacity);
        }

        boolean isBurning() {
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
