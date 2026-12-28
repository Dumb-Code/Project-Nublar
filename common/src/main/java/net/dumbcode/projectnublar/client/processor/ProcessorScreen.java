package net.dumbcode.projectnublar.client.processor;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntUnaryOperator;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.processor.ProcessorScreenPlaces.InputPlace;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineUpgrade;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.rule.LabSpeed;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Processor inventory panel with live input guidance, its water tank and extraction results. */
public final class ProcessorScreen extends MachineScreen<ProcessorMenu> {
    private static final Identifier PANEL = Constants.modLoc("textures/gui/processor.png");
    private static final int PANEL_TEXTURE_SIZE = 256;
    private static final int ARROW_U = 176;
    private static final int ARROW_V = 49;
    private static final float PER_MILLE = 1000F;
    private static final double NANOS_PER_SECOND = 1.0e9;
    private static final String KEY = ProcessorWidgetLooks.KEY;
    private final long openedAt = System.nanoTime();
    private final int[] outputCounts = new int[ProcessorBlockEntity.OUTPUT_SLOT_COUNT];
    private final NextInputGlow[] outputGlows =
            new NextInputGlow[ProcessorBlockEntity.OUTPUT_SLOT_COUNT];
    private final Map<Kind, InputHint> inputHints = new EnumMap<>(Kind.class);
    private final UpgradeTooltip tankTooltip =
            new UpgradeTooltip(UpgradeKind.TANK, NublarConfig::processorTankMb);
    private final UpgradeTooltip chipTooltip =
            new UpgradeTooltip(
                    UpgradeKind.CHIP,
                    tier ->
                            LabSpeed.runTicks(
                                    NublarConfig.processorRunTimeTicks(tier),
                                    NublarConfig.labSpeed()));
    private final ProcessorMessages messages =
            new ProcessorMessages(
                    ProcessorWidgetLooks.SLIDE.motion().inSeconds(),
                    ProcessorWidgetLooks.SLIDE.motion().lifeSeconds());
    private WaterGaugeWidget gauge;
    private StatusChip chip;
    private EventMessage message;
    private NextInputGlow arrowGlow;
    private EmptySlotIcon fossilIcon;
    private @Nullable Kind shownKind;
    private int shownMinutes;
    private int shownSeconds;

    /** Creates the panel for the player's open Processor. */
    public ProcessorScreen(ProcessorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.gauge =
                addRenderableWidget(
                        new WaterGaugeWidget(
                                this.leftPos + ProcessorScreenPlaces.GAUGE_X,
                                this.topPos + ProcessorScreenPlaces.GAUGE_Y));
        this.chip = new StatusChip(ProcessorWidgetLooks.WARN);
        this.chip.place(
                this.leftPos + ProcessorScreenPlaces.CHIP_RIGHT,
                this.topPos + ProcessorScreenPlaces.CHIP_TOP);
        this.shownKind = null;
        if (this.message == null) {
            this.message =
                    new EventMessage(ProcessorWidgetLooks.MESSAGE, ProcessorWidgetLooks.SLIDE);
        }
        this.message.place(
                ProcessorWidgetLooks.MESSAGE,
                this.leftPos + ProcessorScreenPlaces.MESSAGE_CENTRE,
                this.topPos + ProcessorScreenPlaces.MESSAGE_TOP);
        this.arrowGlow = new NextInputGlow();
        this.arrowGlow.show(
                ProcessorWidgetLooks.ARROW,
                this.leftPos + ProcessorScreenPlaces.ARROW_X,
                this.topPos + ProcessorScreenPlaces.ARROW_Y,
                ProcessorScreenPlaces.ARROW_WIDTH,
                ProcessorScreenPlaces.ARROW_HEIGHT);
        placeInput(Kind.INSERT_FILTER, "filter");
        placeInput(Kind.ADD_WATER, "water");
        placeInput(Kind.INSERT_TEST_TUBE, "test_tube");
        InputHint fossil = placeInput(Kind.INSERT_FOSSIL, "fossil");
        this.fossilIcon =
                new EmptySlotIcon(
                        ProcessorWidgetLooks.sprite("slot_fossil"),
                        EmptySlotIcon.Shade.BAKED,
                        fossil.label());
        this.fossilIcon.place(fossil.x(), fossil.y());
        for (int i = 0; i < this.outputGlows.length; i++) {
            Slot slot = this.menu.getSlot(ProcessorBlockEntity.OUTPUT_SLOT_START + i);
            this.outputGlows[i] =
                    slotGlow(
                            ProcessorWidgetLooks.DONE_SLOT,
                            this.leftPos + slot.x,
                            this.topPos + slot.y);
        }
    }

    private InputHint placeInput(Kind kind, String labelKey) {
        InputPlace place = Objects.requireNonNull(ProcessorScreenPlaces.nextInput(kind));
        int x = this.leftPos + place.slotX();
        int y = this.topPos + place.slotY();
        InputHint hint =
                new InputHint(
                        slotGlow(ProcessorWidgetLooks.NEXT_SLOT, x, y),
                        ProcessorWidgetLooks.label(labelKey, place),
                        x,
                        y);
        this.inputHints.put(kind, hint);
        return hint;
    }

    private static NextInputGlow slotGlow(NextInputGlow.Look look, int x, int y) {
        NextInputGlow glow = new NextInputGlow();
        glow.show(
                look,
                x - ProcessorScreenPlaces.SLOT_BORDER,
                y - ProcessorScreenPlaces.SLOT_BORDER,
                ProcessorScreenPlaces.SLOT_BOX,
                ProcessorScreenPlaces.SLOT_BOX);
        return glow;
    }

    private record InputHint(NextInputGlow glow, EmptySlotIcon.Label label, int x, int y) {}

    private double frameSeconds() {
        return (System.nanoTime() - this.openedAt) / NANOS_PER_SECOND;
    }

    @Override
    protected void extractMachine(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                PANEL,
                this.leftPos,
                this.topPos,
                0,
                0,
                this.imageWidth,
                this.imageHeight,
                PANEL_TEXTURE_SIZE,
                PANEL_TEXTURE_SIZE);
        double now = frameSeconds();
        boolean working = machineRuns();
        float progress = this.menu.data(ProcessorMenu.DATA_FIRST_TASK) / PER_MILLE;
        this.gauge.update(
                this.menu.waterMb(), this.menu.tankMb(), this.menu.waterPerRunMb(), progress, now);
        extractStatus(graphics, working, now);
        extractArrow(graphics, showsArrowGlow(working, this.shownKind), progress, now);
    }

    /** The last paid tick can already show Done. Only the output glows then. */
    static boolean showsArrowGlow(boolean working, @Nullable Kind status) {
        return working && status != Kind.DONE;
    }

    private void extractArrow(
            GuiGraphicsExtractor graphics, boolean glow, float progress, double now) {
        if (glow) {
            this.arrowGlow.extract(graphics, now);
        }
        int rows = Mth.ceil(ProcessorScreenPlaces.ARROW_HEIGHT * progress);
        if (rows > 0) {
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    PANEL,
                    this.leftPos + ProcessorScreenPlaces.ARROW_X,
                    this.topPos + ProcessorScreenPlaces.ARROW_Y,
                    ARROW_U,
                    ARROW_V,
                    ProcessorScreenPlaces.ARROW_WIDTH,
                    rows,
                    PANEL_TEXTURE_SIZE,
                    PANEL_TEXTURE_SIZE);
        }
    }

    private void extractStatus(GuiGraphicsExtractor graphics, boolean working, double now) {
        int firstTube = updateReadings(now);
        boolean fossil = this.menu.getSlot(ProcessorBlockEntity.SLOT_INPUT).hasItem();
        if (!fossil) {
            this.fossilIcon.extract(graphics, this.font, false);
        }
        if (!this.messages.hasReadings()) {
            this.shownKind = null;
            return;
        }
        Kind kind =
                ProcessorStatus.of(
                        this.menu.getSlot(ProcessorBlockEntity.SLOT_FILTER).hasItem(),
                        this.menu.waterMb() >= this.menu.waterPerRunMb(),
                        this.menu.getSlot(ProcessorBlockEntity.SLOT_TEST_TUBE).hasItem(),
                        fossil,
                        firstTube >= 0,
                        this.menu.data(MachineMenu.DATA_ISSUES));
        updateChip(kind);
        InputHint hint = this.inputHints.get(kind);
        if (hint != null) {
            hint.glow().extract(graphics, now);
            hint.label().extract(graphics, this.font, hint.x(), hint.y());
        } else if (kind == Kind.DONE) {
            this.outputGlows[firstTube].extract(graphics, now);
        }
        this.chip.extract(graphics, this.font, now, working);
    }

    @Override
    public void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        // The slide travels over the inventory's first row, below the carried item and tooltips.
        this.message.extract(graphics, this.font, frameSeconds());
    }

    /**
     * Compares each output slot separately, so a new stack and a stacked tube both announce a gain.
     */
    private int updateReadings(double now) {
        int firstTube = -1;
        DNAData newTube = null;
        for (int i = 0; i < this.outputCounts.length; i++) {
            int slot = ProcessorBlockEntity.OUTPUT_SLOT_START + i;
            ItemStack stack = this.menu.getSlot(slot).getItem();
            DNAData sample =
                    stack.is(ItemInit.TEST_TUBE_ITEM.get())
                            ? stack.get(DataComponentInit.DNA_DATA.get())
                            : null;
            int count = sample == null ? 0 : stack.getCount();
            if (sample != null) {
                if (firstTube < 0) {
                    firstTube = i;
                }
                if (count > this.outputCounts[i]) {
                    newTube = sample;
                }
            }
            this.outputCounts[i] = count;
        }
        this.messages.settled(this.menu.settlements());
        switch (this.messages.read(this.menu.waterMb(), this.menu.tankMb(), newTube != null, now)) {
            case TUBE -> showTube(Objects.requireNonNull(newTube), now);
            case WATER ->
                    this.message.show(
                            Component.translatable(
                                    KEY + "message.water", this.messages.waterGainMb()),
                            ProcessorWidgetLooks.WATER_BAR,
                            this.messages.startedAtSeconds());
            case NONE -> {
                // Keep the current message and its motion.
            }
        }
        return firstTube;
    }

    private void showTube(DNAData sample, double now) {
        Component name =
                sample.getState() == DnaState.UNIDENTIFIED
                        ? Component.translatable("dna_state.projectnublar.unidentified")
                        : sample.getDonorLabel();
        Component text =
                ProcessorWidgetLooks.tubeMessage(
                        name,
                        DNAData.percentText(sample.getDnaPercentage()),
                        this.imageWidth,
                        this.font::width);
        this.message.show(text, ProcessorWidgetLooks.OK_BAR, now);
    }

    private int ticksLeft() {
        var machine = this.menu.machine();
        var clock = machine.clock(0);
        var level = machine.getLevel();
        long now = level == null ? clock.edgeGameTime() : ClientClock.ticks(level, 0);
        return clock.runTimeTicks() - clock.ticksAt(now);
    }

    private void updateChip(Kind kind) {
        int ticks = kind == Kind.PROCESSING ? ticksLeft() : 0;
        int minutes = ProcessorStatus.minutesLeft(ticks);
        int seconds = ProcessorStatus.secondsLeft(ticks);
        if (kind == this.shownKind
                && minutes == this.shownMinutes
                && seconds == this.shownSeconds) {
            return;
        }
        this.shownKind = kind;
        this.shownMinutes = minutes;
        this.shownSeconds = seconds;
        switch (kind) {
            case INSERT_FILTER ->
                    this.chip.show(
                            Component.translatable(KEY + "chip.filter"), ProcessorWidgetLooks.WARN);
            case ADD_WATER ->
                    this.chip.show(
                            Component.translatable(KEY + "chip.water"), ProcessorWidgetLooks.WARN);
            case INSERT_TEST_TUBE ->
                    this.chip.show(
                            Component.translatable(KEY + "chip.test_tube"),
                            ProcessorWidgetLooks.WARN);
            case INSERT_FOSSIL ->
                    this.chip.show(
                            Component.translatable(KEY + "chip.fossil"), ProcessorWidgetLooks.WARN);
            case PROCESSING ->
                    this.chip.show(
                            Component.translatable(KEY + "chip.processing", minutes, seconds),
                            ProcessorWidgetLooks.RUN);
            case DONE ->
                    this.chip.show(
                            Component.translatable(KEY + "chip.done"), ProcessorWidgetLooks.OK);
            case NO_POWER -> showFault(MachineIssue.NO_POWER);
            case OUTPUT_FULL -> showFault(MachineIssue.OUTPUT_FULL);
        }
    }

    /** Shows the issue's own words ("No power", "Output full") on the red chip (D531, D533). */
    private void showFault(MachineIssue issue) {
        this.chip.show(Component.translatable(issue.translationKey()), ProcessorWidgetLooks.FAULT);
    }

    @Override
    protected @Nullable Component contentTooltip(int mouseX, int mouseY) {
        if (this.gauge.isMouseOver(mouseX, mouseY)) {
            return this.gauge.getMessage();
        }
        if (this.hoveredSlot == null) {
            return null;
        }
        return switch (this.hoveredSlot.index) {
            case ProcessorBlockEntity.SLOT_TANK_UPGRADE ->
                    this.tankTooltip.text(this.hoveredSlot.getItem());
            case ProcessorBlockEntity.SLOT_CHIP_UPGRADE ->
                    this.chipTooltip.text(this.hoveredSlot.getItem());
            default -> null;
        };
    }

    /** Keeps one text per slot, including the stack's custom name if it has one. */
    static final class UpgradeTooltip {
        private final UpgradeKind kind;
        private final IntUnaryOperator setting;
        private ItemStack previous = ItemStack.EMPTY;
        private int previousSetting;
        private @Nullable Component text;

        UpgradeTooltip(UpgradeKind kind, IntUnaryOperator setting) {
            this.kind = kind;
            this.setting = setting;
        }

        Component text(ItemStack stack) {
            int tier =
                    stack.getItem() instanceof MachineUpgrade item && item.kind() == this.kind
                            ? item.tier()
                            : 0;
            return textForTier(stack, tier);
        }

        Component textForTier(ItemStack stack, int tier) {
            int value = tier == 0 ? 0 : this.setting.applyAsInt(tier);
            if (this.text != null
                    && this.previousSetting == value
                    && ItemStack.isSameItemSameComponents(this.previous, stack)) {
                return this.text;
            }
            ProcessorUpgradeText lines = ProcessorUpgradeText.forTier(this.kind, tier, value);
            this.text =
                    lines.amount() == null
                            ? Component.translatable(lines.key())
                            : Component.translatable(
                                    lines.key(), stack.getHoverName(), lines.amount());
            this.previous = stack.copy();
            this.previousSetting = value;
            return this.text;
        }
    }

    /** Returns the chip's text, and the event message while one shows. */
    @Override
    protected @Nullable Component stateNarration() {
        if (this.shownKind == null) {
            return null;
        }
        Component event = this.message.text();
        return event != null && this.message.isShowing(frameSeconds())
                ? CommonComponents.joinForNarration(this.chip.text(), event)
                : this.chip.text();
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The Processor panel has no title or inventory label.
    }
}
