package net.dumbcode.projectnublar.client.printer;

import static net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.EGG_HEIGHT;
import static net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.GAUGE_HEIGHT;
import static net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.KEY;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.EnumMap;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.Glow;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.Look;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.OutputHistory;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.TimeText;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.UpgradeText;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Print progress, the next slot to use and the result of the print. Client thread only. */
public final class EggPrinterScreen extends MachineScreen<EggPrinterMenu> {
    private static final Identifier FRAME = Constants.modLoc("textures/gui/egg_printer.png");
    private static final Identifier GAUGE = Constants.modLoc("textures/gui/bonemeal_bar.png");
    private static final Identifier EGG = Constants.modLoc("textures/gui/egg.png");
    private static final int GAUGE_X = 16;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_WIDTH = 14;
    private static final int EGG_X = 65;
    private static final int EGG_Y = 28;
    private static final int EGG_WIDTH = 43;
    private static final int CHIP_RIGHT = 171;
    private static final int CHIP_LEFT_LIMIT = 49;
    private static final int CHIP_TOP = 6;
    private static final int PLATE_END = 134;
    // StatusChip adds the icon and both margins to the measured text.
    private static final int CHIP_PADDING = 18;
    private static final int CHIP_TEXT_ROOM = CHIP_RIGHT - CHIP_LEFT_LIMIT - CHIP_PADDING;
    private static final int MESSAGE_TOP = 124;
    private static final double NANOS_PER_SECOND = 1.0e9;

    private final long openedAt = System.nanoTime();
    private final Map<PrintState, Status> states = new EnumMap<>(PrintState.class);
    private final EventMessage message =
            new EventMessage(EggPrinterWidgetLooks.MESSAGE, EggPrinterWidgetLooks.SLIDE);
    private final Component eggReady = Component.translatable(KEY + "message.egg_ready");
    private final UpgradeSlot chipSlot;
    private final UpgradeSlot sensorSlot;
    private final OutputHistory outputs = new OutputHistory();
    private boolean readyMessage;
    private boolean showTime;
    private @Nullable TimeText time;
    private @Nullable Component timeTooltip;

    /** Opens the printer with the framework tabs and status bar. */
    public EggPrinterScreen(EggPrinterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.chipSlot =
                new UpgradeSlot(
                        menu.getSlot(EggPrinterMachine.SLOT_CHIP), EggPrinterWidgetLooks.SLOT_CHIP);
        this.sensorSlot =
                new UpgradeSlot(
                        menu.getSlot(EggPrinterMachine.SLOT_SENSOR),
                        EggPrinterWidgetLooks.SLOT_SENSOR);
    }

    /** Fits all eight chips to the current font and places their glows on the menu slots. */
    @Override
    protected void init() {
        super.init();
        for (PrintState state : PrintState.values()) {
            this.states.put(state, placeStatus(state));
        }
        this.message.place(
                EggPrinterWidgetLooks.MESSAGE,
                this.leftPos + this.imageWidth / 2,
                this.topPos + MESSAGE_TOP + EggPrinterWidgetLooks.SLIDE.insets().top());
        updateTooltips();
    }

    private Status placeStatus(PrintState state) {
        var rule = EggPrinterScreenRules.chip(state);
        Component full = Component.translatable(rule.key());
        String text = full.getString();
        String fitted = TextFit.fit(text, CHIP_TEXT_ROOM, this.font::width);
        boolean cut = !fitted.equals(text);
        Component shown = cut ? Component.literal(fitted) : full;
        StatusChip.Look look = EggPrinterWidgetLooks.chip(rule.look());
        StatusChip chip = new StatusChip(look);
        chip.place(this.leftPos + CHIP_RIGHT, this.topPos + CHIP_TOP);
        chip.show(shown, look);

        NextInputGlow glow = new NextInputGlow();
        Glow target = EggPrinterScreenRules.glowSlot(state);
        if (target != null) {
            Slot slot = this.menu.getSlot(target.slot());
            glow.show(
                    target.look() == Look.OK
                            ? EggPrinterWidgetLooks.DONE_SLOT
                            : EggPrinterWidgetLooks.NEXT_SLOT,
                    this.leftPos + slot.x,
                    this.topPos + slot.y,
                    EmptySlotIcon.SIZE,
                    EmptySlotIcon.SIZE);
        }
        int left = CHIP_RIGHT - CHIP_PADDING - this.font.width(shown);
        Component withMessage = CommonComponents.joinForNarration(full, this.eggReady);
        return new Status(chip, full, withMessage, cut, left, glow);
    }

    private double frameSeconds() {
        return (System.nanoTime() - this.openedAt) / NANOS_PER_SECOND;
    }

    private double gameTime(float partialTick) {
        Level level = this.menu.machine().getLevel();
        return level == null ? partialTick : ClientClock.now(level, partialTick);
    }

    /** Draws the fill textures, upgrade frames and guidance behind the vanilla slot items. */
    @Override
    protected void extractMachine(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                FRAME,
                this.leftPos,
                this.topPos,
                0,
                0,
                this.imageWidth,
                this.imageHeight,
                this.imageWidth,
                this.imageHeight);
        extractGauge(graphics);
        restoreOccupiedWell(graphics, this.menu.getSlot(EggPrinterMachine.SLOT_SYRINGE));
        restoreOccupiedWell(graphics, this.menu.getSlot(EggPrinterMachine.SLOT_BONE_MEAL));
        EggOutput output = eggOutput();
        RunClock clock = this.menu.machine().clock(EggPrinterMachine.PRINT_TASK);
        float gamePart = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double shown = gameTime(gamePart);
        float printed = clock.fractionAt((long) shown, ClientClock.part(shown));
        float progress = EggPrinterScreenRules.eggProgress(output, printed);
        this.showTime = EggPrinterScreenRules.showTime(output, progress);
        extractEgg(graphics, EggPrinterScreenRules.eggFillPx(progress));
        extractUpgrade(graphics, this.chipSlot);
        extractUpgrade(graphics, this.sensorSlot);
        PrintState state = this.menu.printState();
        double now = frameSeconds();
        updateMessage(output, state, now);
        extractStatus(graphics, state, now);
    }

    private void extractGauge(GuiGraphicsExtractor graphics) {
        int fill = EggPrinterScreenRules.gaugeFillPx(this.menu.boneMeal());
        if (fill == 0) {
            return;
        }
        int start = GAUGE_HEIGHT - fill;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                GAUGE,
                this.leftPos + GAUGE_X,
                this.topPos + GAUGE_Y + start,
                0,
                start,
                GAUGE_WIDTH,
                fill,
                GAUGE_WIDTH,
                GAUGE_HEIGHT);
    }

    private EggOutput eggOutput() {
        ItemStack stack = this.menu.getSlot(EggPrinterMachine.SLOT_EGG_OUTPUT).getItem();
        if (stack.isEmpty()) {
            return EggOutput.EMPTY;
        }
        return stack.is(ItemInit.UNINCUBATED_EGG.get()) ? EggOutput.EGG : EggOutput.OTHER;
    }

    private void extractEgg(GuiGraphicsExtractor graphics, int fill) {
        if (fill == 0) {
            return;
        }
        int x = this.leftPos + EGG_X;
        int y = this.topPos + EGG_Y;
        int start = EGG_HEIGHT - fill;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                EGG,
                x,
                y + start,
                0,
                start,
                EGG_WIDTH,
                fill,
                EGG_WIDTH,
                EGG_HEIGHT);
        IntList rows = EggPrinterScreenRules.lineRows(fill);
        for (int i = 0; i < rows.size(); i++) {
            int row = rows.getInt(i);
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    EggPrinterWidgetLooks.EGG_LINES,
                    EGG_WIDTH,
                    EGG_HEIGHT,
                    0,
                    row,
                    x,
                    y + row,
                    EGG_WIDTH,
                    1);
        }
    }

    private void extractUpgrade(GuiGraphicsExtractor graphics, UpgradeSlot upgrade) {
        Slot slot = upgrade.slot;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                upgrade.frame,
                this.leftPos + EggPrinterScreenRules.frameStart(slot.x),
                this.topPos + EggPrinterScreenRules.frameStart(slot.y),
                UpgradeSlot.WIDTH,
                UpgradeSlot.HEIGHT);
        restoreOccupiedWell(graphics, slot);
    }

    /** Covers the painted icon with the egg output's blank well before vanilla draws the item. */
    private void restoreOccupiedWell(GuiGraphicsExtractor graphics, Slot slot) {
        if (!slot.hasItem()) {
            return;
        }
        Slot well = this.menu.getSlot(EggPrinterMachine.SLOT_EGG_OUTPUT);
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                FRAME,
                this.leftPos + slot.x,
                this.topPos + slot.y,
                well.x,
                well.y,
                EmptySlotIcon.SIZE,
                EmptySlotIcon.SIZE,
                this.imageWidth,
                this.imageHeight);
    }

    private void extractStatus(GuiGraphicsExtractor graphics, PrintState state, double now) {
        Status status = this.states.get(state);
        status.glow().extract(graphics, now);
        status.chip().extract(graphics, this.font, now, state == PrintState.PRINTING);
        if (status.left() < PLATE_END) {
            int x = this.leftPos + status.left();
            int y = this.topPos + CHIP_TOP;
            graphics.enableScissor(x, y, this.leftPos + PLATE_END, y + StatusChip.HEIGHT);
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    EggPrinterWidgetLooks.CHIP_EDGE,
                    x,
                    y,
                    CHIP_RIGHT - status.left(),
                    StatusChip.HEIGHT);
            graphics.disableScissor();
        }
    }

    private void updateMessage(EggOutput output, PrintState state, double now) {
        // The cost is positive once the menu has received its initial slot contents and data.
        if (this.menu.boneMealPerEgg() == 0) {
            return;
        }
        this.outputs.settled(this.menu.settlements());
        if (output == EggOutput.OTHER || state == PrintState.FAILED) {
            this.readyMessage = false;
            if (output == EggOutput.EGG) {
                // The new slot can reach the client before the new state.
                return;
            }
        } else if (this.outputs.eggArrived(output)) {
            this.message.show(this.eggReady, EggPrinterWidgetLooks.MESSAGE_BAR, now);
            this.readyMessage = true;
        }
        this.outputs.keep(output);
    }

    @Override
    public void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        if (this.readyMessage) {
            this.message.extract(graphics, this.font, frameSeconds());
        }
    }

    /** Checks for an arrival between frames and refreshes changed tooltip text. */
    @Override
    protected void containerTick() {
        super.containerTick();
        updateMessage(eggOutput(), this.menu.printState(), frameSeconds());
        updateTooltips();
    }

    private void updateTooltips() {
        RunClock clock = this.menu.machine().clock(EggPrinterMachine.PRINT_TASK);
        int done = clock.ticksAt((long) gameTime(0));
        int total = clock.runTimeTicks();
        this.chipSlot.update(total);
        this.sensorSlot.update(0);
        if (this.time != null && this.time.matches(done, total)) {
            return;
        }
        this.time = EggPrinterScreenRules.timeText(done, total);
        Object[] arguments = {
            Integer.toString(this.time.minutes()),
            Integer.toString(this.time.seconds()),
            Integer.toString(this.time.percent())
        };
        this.timeTooltip = Component.translatable(KEY + "time", arguments);
    }

    /** Supplies the full text of a cut chip, the countdown or the hovered upgrade. */
    @Override
    protected @Nullable Component contentTooltip(int mouseX, int mouseY) {
        int x = mouseX - this.leftPos;
        int y = mouseY - this.topPos;
        Status status = this.states.get(this.menu.printState());
        if (status.cut()
                && x >= status.left()
                && x < CHIP_RIGHT
                && y >= CHIP_TOP
                && y < CHIP_TOP + StatusChip.HEIGHT) {
            return status.full();
        }
        if (this.showTime
                && x >= EGG_X
                && x < EGG_X + EGG_WIDTH
                && y >= EGG_Y
                && y < EGG_Y + EGG_HEIGHT) {
            return this.timeTooltip;
        }
        if (this.hoveredSlot == this.chipSlot.slot) {
            return this.chipSlot.tooltip;
        }
        return this.hoveredSlot == this.sensorSlot.slot ? this.sensorSlot.tooltip : null;
    }

    /** Gives the full state and the message while it is visible. */
    @Override
    protected @Nullable Component stateNarration() {
        Status status = this.states.get(this.menu.printState());
        if (status == null) {
            return null;
        }
        return this.readyMessage && this.message.isShowing(frameSeconds())
                ? status.withMessage()
                : status.full();
    }

    /** Leaves the printer's own title marks clear. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The printer frame has no title or inventory label.
    }

    private record Status(
            StatusChip chip,
            Component full,
            Component withMessage,
            boolean cut,
            int left,
            NextInputGlow glow) {}

    /** Keeps the tooltip until the upgrade, its custom name or the print time changes. */
    private static final class UpgradeSlot {
        private static final int WIDTH = 22;
        private static final int HEIGHT = 27;
        private final Slot slot;
        private final Identifier frame;
        private ItemStack previous = ItemStack.EMPTY;
        private int previousTicks;
        private @Nullable Component tooltip;

        private UpgradeSlot(Slot slot, Identifier frame) {
            this.slot = slot;
            this.frame = frame;
        }

        private void update(int ticks) {
            ItemStack stack = this.slot.getItem();
            if (this.tooltip != null
                    && this.previousTicks == ticks
                    && ItemStack.isSameItemSameComponents(this.previous, stack)) {
                return;
            }
            UpgradeText text;
            if (this.slot.index == EggPrinterMachine.SLOT_CHIP) {
                text =
                        stack.isEmpty()
                                ? EggPrinterScreenRules.emptyChipText()
                                : EggPrinterScreenRules.installedChipText(ticks);
            } else {
                text = EggPrinterScreenRules.sensorText(!stack.isEmpty());
            }
            if (text == null) {
                this.tooltip = null;
                return;
            }
            Component effect =
                    text.minutes() == null
                            ? Component.translatable(text.key())
                            : Component.translatable(text.key(), new Object[] {text.minutes()});
            this.tooltip =
                    stack.isEmpty()
                            ? effect
                            : Component.empty()
                                    .append(stack.getHoverName())
                                    .append(CommonComponents.NEW_LINE)
                                    .append(effect);
            this.previous = stack.copy();
            this.previousTicks = ticks;
        }
    }
}
