package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.MARKER_HALF;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Answer;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Chip;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Cue;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Held;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.Message;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.MessageQueue;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.SpotCheck;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.TimeText;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreenRules.UpgradeText;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.item.EggTooltip;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.network.c2s.MoveIncubatorEggPacket;
import net.dumbcode.projectnublar.network.c2s.PlaceIncubatorEggPacket;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The bed with its eggs, the spot of a held egg, the plant matter and the state of the run. An egg
 * on the bed is its menu slot; the screen adds the drag to another spot. Client thread only.
 */
public final class IncubatorScreen extends MachineScreen<IncubatorMenu> {
    /** The frame, with the bare bed right of it. */
    private static final Identifier FRAME = Constants.modLoc("textures/gui/incubator.png");

    private static final int FRAME_FILE_WIDTH = 334;
    private static final int FRAME_FILE_HEIGHT = 222;
    private static final int BARE_BED_X = 176;

    private static final int CHIP_RIGHT = 160;
    private static final int CHIP_LEFT_LIMIT = 15;
    private static final int CHIP_TOP = 18;
    // StatusChip adds the icon and both margins to the measured text.
    private static final int CHIP_PADDING = 18;
    private static final int CHIP_TEXT_ROOM = CHIP_RIGHT - CHIP_LEFT_LIMIT - CHIP_PADDING;
    private static final int MESSAGE_TOP = 79;
    // The body of a message without a text is its margins.
    private static final int MESSAGE_TEXT_ROOM =
            IncubatorRules.PANE_WIDTH - EventMessage.bodyWidth(0);

    private static final int UNITS_X = 30;
    private static final int UNITS_Y = 111;
    private static final int BAR_X = 28;
    private static final int BAR_Y = 121;
    private static final int BAR_HEIGHT = 4;
    private static final int BAR_COLOUR = 0xFFA9E245;
    private static final int WHITE = 0xFFFFFFFF;

    /** Where the picture of the plant matter that went in ends its way from the slot. */
    private static final int ARRIVAL_X = 24;

    private static final int ARRIVAL_Y = 95;

    /** 8 ticks. */
    private static final double ARRIVAL_SECONDS = 0.4;

    private static final int CUE_SIZE = 2 * MARKER_HALF;
    private static final int CUE_MARK_X = 16;
    private static final int CUE_MARK_Y = 3;
    private static final int CUE_MARK_SIZE = 7;
    private static final int CUE_MARK_ABOVE_X = (CUE_SIZE - CUE_MARK_SIZE) / 2;
    private static final int CUE_MARK_ABOVE_Y = -CUE_MARK_SIZE - 1;

    /** Vanilla parks a slot that must not show here (CreativeModeInventoryScreen). */
    private static final int OFF_SCREEN = -2000;

    /** The left button's bit in {@link #spentButtons}. */
    private static final int LEFT_BUTTON = 1 << GLFW.GLFW_MOUSE_BUTTON_LEFT;

    private static final double NANOS_PER_SECOND = 1.0e9;
    private static final int NO_PLACE = -1;
    private static final int NO_SHAPE = -1;
    private static final int NO_READING = -1;

    private final long openedAt = System.nanoTime();

    private final Map<Chip, Status> statuses = new EnumMap<>(Chip.class);
    private final NextInputGlow plantGlow = new NextInputGlow();
    private final UpgradeSlot bulbSlot;
    private final UpgradeSlot containerSlot;

    private final EventMessage message =
            new EventMessage(IncubatorWidgetLooks.MESSAGE, IncubatorWidgetLooks.SLIDE);

    private final MessageQueue messages = new MessageQueue();

    /** The last seen {@code IncubatorBlockEntity.settlements}. */
    private int settlements;

    /** The whole text of the last message; {@link #message} can hold a cut one. */
    private @Nullable Component messageText;

    private int intakeCount = NO_READING;
    private @Nullable Arrival arrival;
    private @Nullable PlantBed plantBed;
    private int shownUnits = NO_READING;
    private String unitsText = "";

    private final SpotCheck spotCheck = new SpotCheck(ArmClearance::spotFits);

    /** Room for the spots of the eggs that stay; {@link #collectOthers} fills it. */
    private final EggSpot[] others = new EggSpot[EGG_PLACES];

    /** The egg whose {@link #shape} is known. */
    private ItemStack shapedEgg = ItemStack.EMPTY;

    private int shape = NO_SHAPE;

    /**
     * The mouse buttons whose release is no click any more, one bit for each button: the button
     * placed an egg, or the egg that it held is gone.
     */
    private int spentButtons;

    /** Whether the last press stayed in this screen, so that vanilla does not know of it. */
    private boolean tookLastPress;

    /** The placed egg that the left button holds, or null. */
    private @Nullable Press press;

    /** Whether the egg of {@link #press} follows the mouse. */
    private boolean dragging;

    /**
     * The square and the chip of this frame, by the place of the mouse. Null from a change of an
     * egg or of the drag until the next frame.
     */
    private @Nullable Answer answer;

    private @Nullable EggLines eggLines;

    /** Opens the Incubator with the framework tabs and status bar. */
    public IncubatorScreen(IncubatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.bulbSlot =
                new UpgradeSlot(
                        menu.getSlot(IncubatorMachine.SLOT_BULB),
                        IncubatorWidgetLooks.SLOT_BULB,
                        IncubatorScreenRules.emptyBulbText(),
                        IncubatorScreenRules::bulbText);
        this.containerSlot =
                new UpgradeSlot(
                        menu.getSlot(IncubatorMachine.SLOT_CONTAINER),
                        IncubatorWidgetLooks.SLOT_CONTAINER,
                        IncubatorScreenRules.emptyContainerText(),
                        IncubatorScreenRules::containerText);
        this.settlements = menu.incubator().settlements();
        lookAtEggs();
    }

    /** Fits each chip to the current font and places the glow on the plant matter slot. */
    @Override
    protected void init() {
        super.init();
        // A resource reload comes here too, and the art of the bed can be another one then.
        closePlantBed();
        for (Chip chip : Chip.values()) {
            statuses.put(chip, placeStatus(chip));
        }
        Slot plants = menu.getSlot(IncubatorMachine.SLOT_PLANT_MATTER);
        plantGlow.show(
                IncubatorWidgetLooks.NEXT_SLOT,
                leftPos + plants.x,
                topPos + plants.y,
                EmptySlotIcon.SIZE,
                EmptySlotIcon.SIZE);
        message.place(
                IncubatorWidgetLooks.MESSAGE,
                leftPos + imageWidth / 2,
                topPos + MESSAGE_TOP + IncubatorWidgetLooks.SLIDE.insets().top());
        updateUpgrades();
        EggTooltip.openIncubator(this::incubatingLines);
    }

    private Status placeStatus(Chip rule) {
        Component full = Component.translatable(rule.key());
        String text = full.getString();
        String fitted = TextFit.fit(text, CHIP_TEXT_ROOM, font::width);
        boolean cut = !fitted.equals(text);
        Component shown = cut ? Component.literal(fitted) : full;
        StatusChip.Look look = IncubatorWidgetLooks.chip(rule.look());
        StatusChip chip = new StatusChip(look);
        chip.place(leftPos + CHIP_RIGHT, topPos + CHIP_TOP);
        chip.show(shown, look);
        int left = CHIP_RIGHT - CHIP_PADDING - font.width(shown);
        return new Status(chip, full, cut, left);
    }

    private double frameSeconds() {
        return (System.nanoTime() - openedAt) / NANOS_PER_SECOND;
    }

    private long gameTime() {
        Level level = menu.incubator().getLevel();
        return level == null ? 0 : ClientClock.ticks(level, 0);
    }

    // The drawing.

    /** Draws the bed, the upgrade frames, the plant matter and the chip behind the slot items. */
    @Override
    protected void extractMachine(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        placeEggSlots();
        answer = answerAt(mouseX, mouseY);
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                FRAME,
                leftPos,
                topPos,
                0,
                0,
                imageWidth,
                imageHeight,
                FRAME_FILE_WIDTH,
                FRAME_FILE_HEIGHT);
        extractBed(graphics);
        extractUpgrade(graphics, bulbSlot);
        extractUpgrade(graphics, containerSlot);
        double now = frameSeconds();
        if (arrival != null && arrival.way().isDone(now)) {
            // Before the bar and the icon: with reduced motion neither shows.
            arrival = null;
        }
        Chip chip = answer.chip();
        if (chip == Chip.NO_PLANT_MATTER) {
            plantGlow.extract(graphics, now);
        }
        extractPlantMatter(graphics, now);
        statuses.get(chip).chip().extract(graphics, font, now, chip == Chip.INCUBATING);
    }

    /** Moves each egg slot to its egg. The slot of a dragged egg shows and takes nothing. */
    private void placeEggSlots() {
        menu.syncEggSlots();
        if (dragging) {
            Slot slot = menu.getSlot(press.place());
            slot.x = OFF_SCREEN;
            slot.y = OFF_SCREEN;
        }
    }

    private void extractBed(GuiGraphicsExtractor graphics) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                FRAME,
                leftPos + PANE_X,
                topPos + PANE_Y,
                BARE_BED_X,
                0,
                IncubatorRules.PANE_WIDTH,
                IncubatorRules.PANE_HEIGHT,
                FRAME_FILE_WIDTH,
                FRAME_FILE_HEIGHT);
        float share = IncubatorScreenRules.filled(menu.plantMatter(), menu.plantCapacity());
        if (share == 0) {
            return;
        }
        if (plantBed == null) {
            plantBed =
                    new PlantBed(
                            menu.incubator().getBlockPos(),
                            FRAME,
                            FRAME_FILE_WIDTH,
                            FRAME_FILE_HEIGHT,
                            BARE_BED_X);
        }
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                plantBed.show(share),
                leftPos + PANE_X,
                topPos + PANE_Y,
                0,
                0,
                IncubatorRules.PANE_WIDTH,
                IncubatorRules.PANE_HEIGHT,
                IncubatorRules.PANE_WIDTH,
                IncubatorRules.PANE_HEIGHT);
    }

    @Override
    public void removed() {
        EggTooltip.closeIncubator();
        super.removed();
        closePlantBed();
    }

    private void closePlantBed() {
        if (plantBed != null) {
            plantBed.close();
            plantBed = null;
        }
    }

    private void extractUpgrade(GuiGraphicsExtractor graphics, UpgradeSlot upgrade) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                upgrade.frame,
                leftPos + upgrade.slot.x,
                topPos + upgrade.slot.y,
                EmptySlotIcon.SIZE,
                EmptySlotIcon.SIZE);
    }

    /** Draws the number and the bar. The part of the bar that just came in is white. */
    private void extractPlantMatter(GuiGraphicsExtractor graphics, double now) {
        int units = menu.plantMatter();
        if (units != shownUnits) {
            shownUnits = units;
            unitsText = Integer.toString(units);
        }
        graphics.text(font, unitsText, leftPos + UNITS_X, topPos + UNITS_Y, WHITE, true);
        int left = leftPos + BAR_X;
        int top = topPos + BAR_Y;
        int filled = IncubatorScreenRules.barPx(units, menu.plantCapacity());
        int old = arrival == null ? filled : Math.min(arrival.oldBarPx(), filled);
        graphics.fill(left, top, left + old, top + BAR_HEIGHT, BAR_COLOUR);
        graphics.fill(left + old, top, left + filled, top + BAR_HEIGHT, WHITE);
    }

    /** Draws the plant matter that goes in and the message over the slots. */
    @Override
    public void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        double now = frameSeconds();
        extractArrival(graphics, now);
        message.extract(graphics, font, now);
    }

    private void extractArrival(GuiGraphicsExtractor graphics, double now) {
        if (arrival == null) {
            return;
        }
        float done = (float) arrival.way().progress(now);
        Slot slot = menu.getSlot(IncubatorMachine.SLOT_PLANT_MATTER);
        graphics.item(
                arrival.icon(),
                leftPos + Mth.lerpInt(done, slot.x, ARRIVAL_X),
                topPos + Mth.lerpInt(done, slot.y, ARRIVAL_Y));
    }

    /** Draws the cue under the egg that the player holds or drags. */
    @Override
    public void extractCarriedItem(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Cue cue = shownAnswer().cue();
        if (cue != Cue.NONE) {
            graphics.nextStratum();
            extractCue(graphics, cue, mouseX, mouseY);
        }
        if (dragging) {
            graphics.nextStratum();
            ItemStack egg = menu.getSlot(press.place()).getItem();
            graphics.item(egg, mouseX - MARKER_HALF, mouseY - MARKER_HALF);
        } else {
            super.extractCarriedItem(graphics, mouseX, mouseY);
        }
    }

    private void extractCue(GuiGraphicsExtractor graphics, Cue cue, int mouseX, int mouseY) {
        boolean ok = cue == Cue.OK;
        int x = leftPos + PANE_X + IncubatorScreenRules.cueX(paneX(mouseX)) - MARKER_HALF;
        int y = topPos + PANE_Y + IncubatorScreenRules.cueY(paneY(mouseY)) - MARKER_HALF;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                ok ? IncubatorWidgetLooks.CUE_OK : IncubatorWidgetLooks.CUE_FULL,
                x,
                y,
                CUE_SIZE,
                CUE_SIZE);
        boolean above =
                IncubatorScreenRules.markTouchesUnits(
                        x + CUE_MARK_X,
                        y + CUE_MARK_Y,
                        CUE_MARK_SIZE,
                        leftPos + UNITS_X,
                        topPos + UNITS_Y,
                        font.width(unitsText));
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                ok ? IncubatorWidgetLooks.CUE_CHECK : IncubatorWidgetLooks.CUE_CROSS,
                x + (above ? CUE_MARK_ABOVE_X : CUE_MARK_X),
                y + (above ? CUE_MARK_ABOVE_Y : CUE_MARK_Y),
                CUE_MARK_SIZE,
                CUE_MARK_SIZE);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The bed fills the place of the title.
    }

    // The state.

    /** Returns this frame's answer, or the one for a mouse that is not over the bed. */
    private Answer shownAnswer() {
        return answer == null ? answerFor(false, false, false) : answer;
    }

    private Answer answerFor(boolean overPane, boolean usable, boolean fits) {
        return IncubatorScreenRules.answer(
                menu.state(), held(), dragging, overPane, usable, fits, placesTaken());
    }

    private Held held() {
        ItemStack carried = menu.getCarried();
        if (carried.is(ItemInit.UNINCUBATED_EGG.get())) {
            return shapeOf(carried) == NO_SHAPE ? Held.UNKNOWN : Held.CAN_INCUBATE;
        }
        if (carried.is(ItemInit.INCUBATED_EGG.get())) {
            return Held.ALREADY_INCUBATED;
        }
        return carried.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()) ? Held.DEAD : Held.NOTHING;
    }

    private int placesTaken() {
        int taken = 0;
        for (int place = 0; place < EGG_PLACES; place++) {
            if (menu.getSlot(place).hasItem()) {
                taken++;
            }
        }
        return taken;
    }

    /** Looks for eggs that changed and for new plant matter, and refreshes the tooltips. */
    @Override
    protected void containerTick() {
        super.containerTick();
        if (press != null && !holdsSameEgg(press)) {
            endPress();
            spentButtons |= LEFT_BUTTON;
        }
        lookAtEggs();
        double now = frameSeconds();
        watchPlantMatter(now);
        showNextMessage(now);
        updateUpgrades();
    }

    private void lookAtEggs() {
        int settled = menu.incubator().settlements();
        if (settled != settlements) {
            settlements = settled;
            messages.forgetEggs();
        }
        for (int place = 0; place < EGG_PLACES; place++) {
            messages.look(place, menu.incubator().eggKind(place));
        }
    }

    private void watchPlantMatter(double now) {
        int capacity = menu.plantCapacity();
        // The capacity is above 0 once the menu has received its first data.
        if (capacity == 0) {
            return;
        }
        int count = menu.intakeCount();
        int units = intakeCount == NO_READING ? 0 : IncubatorScreenRules.intake(intakeCount, count);
        intakeCount = count;
        // A stack goes in unit by unit; the message names all of it at the first one. With no unit
        // too: the player can take back what the message named.
        int inSlot = menu.getSlot(IncubatorMachine.SLOT_PLANT_MATTER).getItem().getCount();
        messages.addUnits(units, IncubatorRules.intake(inSlot, menu.plantMatter(), capacity));
        if (units > 0 && arrival == null) {
            int before = Math.max(0, menu.plantMatter() - units);
            arrival =
                    new Arrival(
                            new ItemStack(menu.intakeItem()),
                            IncubatorScreenRules.barPx(before, capacity),
                            new Easing.Tween(now, ARRIVAL_SECONDS, Easing.STANDARD));
        }
    }

    /** Shows the next message, cut to the pane. The narration gives the whole text. */
    private void showNextMessage(double now) {
        Message next = messages.next(message.isShowing(now));
        if (next == null) {
            return;
        }
        messageText =
                next.units() == 0
                        ? Component.translatable(next.key())
                        : Component.translatable(next.key(), next.units());
        String shown = TextFit.fit(messageText.getString(), MESSAGE_TEXT_ROOM, font::width);
        message.show(Component.literal(shown), IncubatorWidgetLooks.messageBar(next.look()), now);
    }

    // The tooltips and the narration.

    private void updateUpgrades() {
        // The nine incubations share one run time.
        bulbSlot.update(menu.incubator().clock(0).runTimeTicks());
        containerSlot.update(menu.plantCapacity());
    }

    /**
     * Supplies the full text of a cut chip or the effect of the hovered upgrade. A held egg has the
     * cue there, which the effect would cover.
     */
    @Override
    protected @Nullable Component contentTooltip(int mouseX, int mouseY) {
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        Status status = statuses.get(shownAnswer().chip());
        if (status.cut()
                && x >= status.left()
                && x < CHIP_RIGHT
                && y >= CHIP_TOP
                && y < CHIP_TOP + StatusChip.HEIGHT) {
            return status.full();
        }
        if (held() != Held.NOTHING) {
            return null;
        }
        if (hoveredSlot == bulbSlot.slot) {
            return bulbSlot.tooltip;
        }
        return hoveredSlot == containerSlot.slot ? containerSlot.tooltip : null;
    }

    /** Shows no slot's tooltip beside a dragged egg. */
    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (dragging) {
            hoveredSlot = null;
        }
        super.extractTooltip(graphics, mouseX, mouseY);
    }

    /** Shows the species first, without the item name that vanilla normally adds above it. */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        Slot slot = hoveredSlot;
        if (slot == null || slot.index >= EGG_PLACES || !canMove(slot.index)) {
            return super.getTooltipFromContainerItem(stack);
        }
        return linesAt(stack, slot.index);
    }

    /** Matches the stack itself so two eggs with the same genome keep their own clocks. */
    private List<Component> incubatingLines(ItemStack stack) {
        for (int place = 0; place < EGG_PLACES; place++) {
            if (menu.getSlot(place).getItem() == stack && canMove(place)) {
                return linesAt(stack, place);
            }
        }
        return List.of();
    }

    private List<Component> linesAt(ItemStack stack, int place) {
        RunClock clock = menu.incubator().clock(place);
        int done = clock.ticksAt(gameTime());
        int total = clock.runTimeTicks();
        boolean withGenome = minecraft.hasShiftDown();
        if (eggLines == null || !eggLines.areFor(stack, withGenome, done, total)) {
            eggLines = EggLines.of(stack, withGenome, IncubatorScreenRules.timeText(done, total));
        }
        return eggLines.lines();
    }

    /** Gives the full state and the message while it is visible. */
    @Override
    protected @Nullable Component stateNarration() {
        Status status = statuses.get(shownAnswer().chip());
        if (status == null) {
            return null;
        }
        return messageText != null && message.isShowing(frameSeconds())
                ? CommonComponents.joinForNarration(status.full(), messageText)
                : status.full();
    }

    // The egg under the mouse.

    private int paneX(double mouseX) {
        return Mth.floor(mouseX) - leftPos - PANE_X;
    }

    private int paneY(double mouseY) {
        return Mth.floor(mouseY) - topPos - PANE_Y;
    }

    /** Returns the answer to the egg that the player holds or drags at this place of the screen. */
    private Answer answerAt(double mouseX, double mouseY) {
        int px = paneX(mouseX);
        int py = paneY(mouseY);
        boolean overPane = IncubatorScreenRules.overPane(px, py);
        boolean usable = IncubatorRules.inPane(px, py);
        boolean asksForRoom = usable && (dragging || held() == Held.CAN_INCUBATE);
        return answerFor(overPane, usable, asksForRoom && fitsAt(px, py));
    }

    private boolean fitsAt(int px, int py) {
        int moved = dragging ? press.place() : NO_PLACE;
        ItemStack egg = dragging ? menu.getSlot(moved).getItem() : menu.getCarried();
        int count = collectOthers(moved);
        ArmEvent move = menu.incubator().armEvent();
        return spotCheck.fits(px, py, shapeOf(egg), others, count, move, moved);
    }

    /** Writes the spots of the bed into {@link #others} with no gap and returns their count. */
    private int collectOthers(int movedPlace) {
        int count = 0;
        for (int place = 0; place < EGG_PLACES; place++) {
            EggSpot spot = menu.incubator().eggSpot(place);
            if (spot != null && place != movedPlace) {
                others[count++] = spot;
            }
        }
        return count;
    }

    /**
     * Returns the index of the egg's model by the synced species, or -1 when the bed refuses it.
     */
    private int shapeOf(ItemStack egg) {
        if (egg != shapedEgg) {
            shapedEgg = egg;
            shape = findShape(egg);
        }
        return shape;
    }

    private static int findShape(ItemStack egg) {
        var genome = EggHatch.validGenome(egg);
        if (genome.isEmpty()) {
            return NO_SHAPE;
        }
        var species = Dinosaur.speciesProjection(genome.get().getBaseDino());
        return species == null
                ? NO_SHAPE
                : EggShapes.byModelPath(EggModels.orDefault(species.eggModel()).getPath());
    }

    /** Returns whether the place has an egg that the player can drag: one that incubates. */
    private boolean canMove(int place) {
        return menu.incubator().eggKind(place) == EggKind.INCUBATING
                && menu.getSlot(place).hasItem();
    }

    /** Returns whether the egg of a press still lies there. */
    private boolean holdsSameEgg(Press held) {
        return canMove(held.place())
                && held.eggNumber() == menu.incubator().eggNumber(held.place());
    }

    private int eggPlaceAt(double mouseX, double mouseY) {
        for (int place = 0; place < EGG_PLACES; place++) {
            Slot slot = menu.getSlot(place);
            if (slot.isActive()
                    && isHovering(
                            slot.x,
                            slot.y,
                            EmptySlotIcon.SIZE,
                            EmptySlotIcon.SIZE,
                            mouseX,
                            mouseY)) {
                return place;
            }
        }
        return NO_PLACE;
    }

    /**
     * Places a held egg, or holds a plain left click on a placed egg back until the release:
     * vanilla would pick the egg up at once, and it could not be dragged. Any other click stays the
     * container's.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // The game counts a press that vanilla did not get here: the next one is no second click
        // on the slot that vanilla remembers.
        boolean secondClick = doubleClick && !tookLastPress;
        tookLastPress = takePress(event);
        return tookLastPress || super.mouseClicked(event, secondClick);
    }

    private boolean takePress(MouseButtonEvent event) {
        boolean left = event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT;
        if (press != null && !left) {
            return true;
        }
        // The release of an older press can be lost outside the window.
        spentButtons &= ~(1 << event.button());
        endPress();
        if (placeHeldEgg(event)) {
            return true;
        }
        if (!left || event.hasShiftDown() || !menu.getCarried().isEmpty()) {
            return false;
        }
        int place = eggPlaceAt(event.x(), event.y());
        if (place == NO_PLACE || !canMove(place)) {
            return false;
        }
        press = new Press(place, menu.incubator().eggNumber(place), event.x(), event.y());
        return true;
    }

    /**
     * Sends the place of a click on the bed with an egg on the cursor, where the cue is green. The
     * server checks it again. Where it is red, the click stays the container's: on the marker of a
     * placed egg it is one on that egg.
     */
    private boolean placeHeldEgg(MouseButtonEvent event) {
        if (answerAt(event.x(), event.y()).cue() != Cue.OK) {
            return false;
        }
        Services.NETWORK.sendToServer(
                new PlaceIncubatorEggPacket(menu.containerId, paneX(event.x()), paneY(event.y())));
        answer = null;
        spentButtons |= 1 << event.button();
        return true;
    }

    @Override
    protected void slotClicked(
            @Nullable Slot slot, int slotId, int button, ContainerInput containerInput) {
        super.slotClicked(slot, slotId, button, containerInput);
        answer = null;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (press == null) {
            return super.mouseDragged(event, dx, dy);
        }
        followPress(event);
        return true;
    }

    /** Lets the pressed egg follow the mouse once it is far enough from the press. */
    private void followPress(MouseButtonEvent event) {
        if (!dragging && IncubatorScreenRules.drag(press.x(), press.y(), event.x(), event.y())) {
            dragging = true;
            answer = null;
        }
    }

    private void endPress() {
        press = null;
        dragging = false;
        answer = null;
    }

    /**
     * Ends a drag or the click that placed an egg. By the release of that click the egg's slot can
     * lie under the pointer, and vanilla would take it for a click on the slot and pick the egg up
     * again.
     */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int button = 1 << event.button();
        if ((spentButtons & button) != 0) {
            spentButtons &= ~button;
            return true;
        }
        if (press == null || event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseReleased(event);
        }
        // A fast move can end before the game reports it as a drag.
        followPress(event);
        if (holdsSameEgg(press)) {
            releaseEgg(press, event);
        }
        endPress();
        return true;
    }

    /** Moves a dragged egg to a green spot, or does the pick-up that the press held back. */
    private void releaseEgg(Press held, MouseButtonEvent event) {
        if (!dragging) {
            Slot slot = menu.getSlot(held.place());
            slotClicked(slot, slot.index, event.button(), ContainerInput.PICKUP);
        } else if (answerAt(event.x(), event.y()).cue() == Cue.OK) {
            Services.NETWORK.sendToServer(
                    new MoveIncubatorEggPacket(
                            menu.containerId,
                            held.place(),
                            held.eggNumber(),
                            paneX(event.x()),
                            paneY(event.y())));
        }
    }

    /**
     * @param left the left edge of the chip from the frame's left edge
     */
    private record Status(StatusChip chip, Component full, boolean cut, int left) {}

    /**
     * The left button went down on a placed egg.
     *
     * @param eggNumber the number of the egg, by which this screen and the server know it again
     * @param x the mouse x in GUI pixels of the window
     * @param y the mouse y in GUI pixels of the window
     */
    private record Press(int place, int eggNumber, double x, double y) {}

    /**
     * Plant matter on its way from the slot to the bed.
     *
     * @param oldBarPx the length of the bar without the new units
     */
    private record Arrival(ItemStack icon, int oldBarPx, Easing.Tween way) {}

    /** The tooltip of one egg for one second and one state of the shift key. */
    private record EggLines(
            ItemStack egg, boolean withGenome, TimeText time, List<Component> lines) {
        private static EggLines of(ItemStack egg, boolean withGenome, TimeText time) {
            List<Component> lines = new ArrayList<>();
            EggTooltip.appendIncubating(
                    egg, time.percent(), time.ticksLeft(), withGenome, lines::add);
            return new EggLines(egg, withGenome, time, List.copyOf(lines));
        }

        private boolean areFor(ItemStack stack, boolean shift, int ticksDone, int runTicks) {
            return egg == stack && withGenome == shift && time.matches(ticksDone, runTicks);
        }
    }

    /** Keeps the tooltip until the upgrade or its value changes. */
    private static final class UpgradeSlot {
        private final Slot slot;
        private final Identifier frame;
        private final UpgradeText emptyText;
        private final IntFunction<@Nullable UpgradeText> installedText;
        private ItemStack shownStack = ItemStack.EMPTY;
        private int shownValue;
        private @Nullable Component tooltip;

        private UpgradeSlot(
                Slot slot,
                Identifier frame,
                UpgradeText emptyText,
                IntFunction<@Nullable UpgradeText> installedText) {
            this.slot = slot;
            this.frame = frame;
            this.emptyText = emptyText;
            this.installedText = installedText;
        }

        /**
         * Refreshes the tooltip.
         *
         * @param value the run time or the plant matter limit that the upgrade gives
         */
        private void update(int value) {
            ItemStack stack = slot.getItem();
            if (tooltip != null
                    && shownValue == value
                    && ItemStack.isSameItemSameComponents(shownStack, stack)) {
                return;
            }
            UpgradeText text = stack.isEmpty() ? emptyText : installedText.apply(value);
            if (text == null) {
                tooltip = null;
                return;
            }
            Component effect =
                    text.value() == null
                            ? Component.translatable(text.key())
                            : Component.translatable(text.key(), text.value());
            tooltip =
                    stack.isEmpty()
                            ? effect
                            : Component.empty()
                                    .append(stack.getHoverName())
                                    .append(CommonComponents.NEW_LINE)
                                    .append(effect);
            shownStack = stack.copy();
            shownValue = value;
        }
    }
}
